package com.hms.api.client;

import com.hms.api.account.CurrentUser;
import com.hms.api.business.Permission;
import com.hms.api.business.Tenant;
import com.hms.api.common.ApiException;
import com.hms.api.common.Text;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The customers of a business. PUT with an id made on the device adds or changes one, so a retry is safe. */
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/clients")
class ClientController {

    record ClientBody(
            @NotBlank(message = "Shkruaj emrin.") @Size(max = 100, message = "Emri është shumë i gjatë.") String name,
            @Size(max = 40, message = "Numri është shumë i gjatë.") String phone,
            @Email(message = "Email-i nuk duket i saktë.") @Size(max = 254) String email,
            @Size(max = 1000, message = "Shënimi është shumë i gjatë.") String notes) {
    }

    record Client(UUID id, String name, String phone, String email, String notes) {
    }

    private final Tenant tenant;

    ClientController(Tenant tenant) {
        this.tenant = tenant;
    }

    @GetMapping
    List<Client> list(CurrentUser user, @PathVariable UUID businessId, @RequestParam(defaultValue = "") String q) {
        return tenant.in(businessId, user, Permission.CLIENTS, scope -> scope.sql("""
                        SELECT id, emri, telefoni, email, shenime FROM klienti
                        WHERE biznesi_id = :business
                          AND (:q = '' OR strpos(lower(emri), lower(:q)) > 0 OR strpos(telefoni, :q) > 0)
                        ORDER BY lower(emri), id LIMIT 200""")
                .param("q", q.trim())
                .query((rs, i) -> new Client(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5)))
                .list());
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id,
              @Valid @RequestBody ClientBody body) {
        tenant.in(businessId, user, Permission.CLIENTS, scope -> {
            int added = write(scope, id, body, """
                    INSERT INTO klienti (id, biznesi_id, emri, telefoni, email, shenime)
                    VALUES (:id, :business, :name, :phone, :email, :notes) ON CONFLICT (id) DO NOTHING""");
            if (added == 0 && write(scope, id, body, """
                    UPDATE klienti SET emri = :name, telefoni = :phone, email = :email, shenime = :notes
                    WHERE id = :id AND biznesi_id = :business""") == 0) {
                throw ApiException.notFound();
            }
            scope.log(added == 1 ? "klienti.shtuar" : "klienti.ndryshuar", id, Map.of());
            return null;
        });
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id) {
        tenant.in(businessId, user, Permission.CLIENTS, scope -> {
            if (scope.sql("DELETE FROM klienti WHERE id = :id AND biznesi_id = :business").param("id", id).update() > 0) {
                scope.log("klienti.fshire", id, Map.of());
            }
            return null;
        });
    }

    private static int write(Tenant.Scope scope, UUID id, ClientBody body, String sql) {
        return scope.sql(sql).param("id", id).param("name", body.name().trim())
                .param("phone", Text.orNull(body.phone())).param("email", Text.orNull(body.email()))
                .param("notes", Text.orNull(body.notes())).update();
    }
}
