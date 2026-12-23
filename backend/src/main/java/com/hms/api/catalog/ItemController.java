package com.hms.api.catalog;

import com.hms.api.account.CurrentUser;
import com.hms.api.business.Permission;
import com.hms.api.business.Tenant;
import com.hms.api.common.ApiException;
import com.hms.api.common.Text;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Goods and services. PUT with an id made on the device adds or changes one, so a retry is safe. */
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/items")
class ItemController {

    /** The names match the values in the database. */
    enum Kind { mall, sherbim }

    /** price is a whole number: cents for EUR, lek for ALL. */
    record ItemBody(
            @NotNull(message = "Zgjidh mall ose shërbim.") Kind kind,
            @NotBlank(message = "Shkruaj emrin.") @Size(max = 120, message = "Emri është shumë i gjatë.") String name,
            @Size(max = 60, message = "Kategoria është shumë e gjatë.") String category,
            @NotNull(message = "Shkruaj çmimin.") @Min(value = 0, message = "Çmimi nuk mund të jetë nën zero.")
            @Max(value = 100_000_000_000L, message = "Çmimi është shumë i madh.") Long price,
            @Min(value = 5, message = "Të paktën 5 minuta.") @Max(value = 1440, message = "Jo më shumë se një ditë.")
            Integer durationMinutes,
            @Size(max = 40, message = "Barkodi është shumë i gjatë.") String barcode) {
    }

    record Item(UUID id, Kind kind, String name, String category, long price, Integer durationMinutes, String barcode) {
    }

    private record Existing(Kind kind, long price) {
    }

    private final Tenant tenant;

    ItemController(Tenant tenant) {
        this.tenant = tenant;
    }

    @GetMapping
    List<Item> list(CurrentUser user, @PathVariable UUID businessId) {
        return tenant.in(businessId, user, scope -> scope.sql("""
                        SELECT a.id, a.lloji, a.emri, k.emri AS kategoria, a.cmimi, a.kohezgjatja_min, a.barkodi
                        FROM artikulli a
                        LEFT JOIN kategoria k ON k.id = a.kategoria_id AND k.biznesi_id = a.biznesi_id
                        WHERE a.biznesi_id = :business AND a.aktiv
                        ORDER BY lower(k.emri) NULLS LAST, lower(a.emri), a.id""")
                .query((rs, i) -> new Item(rs.getObject("id", UUID.class), Kind.valueOf(rs.getString("lloji")),
                        rs.getString("emri"), rs.getString("kategoria"), rs.getLong("cmimi"),
                        rs.getObject("kohezgjatja_min", Integer.class), rs.getString("barkodi")))
                .list());
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id,
              @Valid @RequestBody ItemBody body) {
        try {
            tenant.in(businessId, user, Permission.CATALOG, scope -> {
                save(scope, id, body);
                return null;
            });
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("barcode_taken", "barcode", "Një mall tjetër e ka këtë barkod.");
        }
    }

    private void save(Tenant.Scope scope, UUID id, ItemBody body) {
        UUID category = categoryId(scope, Text.orNull(body.category()));
        int added = write(scope, id, category, body, """
                INSERT INTO artikulli (id, biznesi_id, kategoria_id, lloji, emri, cmimi, kohezgjatja_min, barkodi)
                VALUES (:id, :business, :category, :kind, :name, :price, :duration, :barcode)
                ON CONFLICT (id) DO NOTHING""");
        if (added == 1) {
            scope.log("artikulli.shtuar", id, Map.of("cmimi", body.price()));
            return;
        }
        Existing before = scope.sql("""
                        SELECT lloji, cmimi FROM artikulli
                        WHERE id = :id AND biznesi_id = :business AND aktiv FOR UPDATE""")
                .param("id", id)
                .query((rs, i) -> new Existing(Kind.valueOf(rs.getString(1)), rs.getLong(2)))
                .optional().orElseThrow(ApiException::notFound);
        if (before.kind() != body.kind()) {
            throw ApiException.badRequest("invalid", "kind", "Lloji nuk ndryshohet. Shto një artikull të ri.");
        }
        write(scope, id, category, body, """
                UPDATE artikulli SET kategoria_id = :category, emri = :name, cmimi = :price,
                       kohezgjatja_min = :duration, barkodi = :barcode
                WHERE id = :id AND biznesi_id = :business AND lloji = :kind""");
        scope.log("artikulli.ndryshuar", id, Map.of("cmimi_para", before.price(), "cmimi", body.price()));
    }

    /** Archives the item: it leaves the catalogue, but old sales will still show it. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id) {
        tenant.in(businessId, user, Permission.CATALOG, scope -> {
            if (scope.sql("UPDATE artikulli SET aktiv = false WHERE id = :id AND biznesi_id = :business AND aktiv")
                    .param("id", id).update() > 0) {
                scope.log("artikulli.arkivuar", id, Map.of());
            }
            return null;
        });
    }

    private static int write(Tenant.Scope scope, UUID id, UUID category, ItemBody body, String sql) {
        return scope.sql(sql).param("id", id).param("category", category).param("kind", body.kind().name())
                .param("name", body.name().trim()).param("price", body.price())
                .param("duration", body.kind() == Kind.sherbim ? body.durationMinutes() : null)
                .param("barcode", body.kind() == Kind.mall ? Text.orNull(body.barcode()) : null)
                .update();
    }

    private static UUID categoryId(Tenant.Scope scope, String name) {
        if (name == null) {
            return null;
        }
        scope.sql("INSERT INTO kategoria (biznesi_id, emri) VALUES (:business, :name) ON CONFLICT DO NOTHING")
                .param("name", name).update();
        return scope.sql("SELECT id FROM kategoria WHERE biznesi_id = :business AND lower(emri) = lower(:name)")
                .param("name", name).query(UUID.class).single();
    }
}
