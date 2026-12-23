package com.hms.api.people;

import com.hms.api.account.CurrentUser;
import com.hms.api.business.Permission;
import com.hms.api.business.Tenant;
import com.hms.api.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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

/**
 * The people of a business. For now only employees without an account can be added here.
 * Invitations by email, for the other roles, and PIN sign-in come next.
 */
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/people")
class PeopleController {

    record PersonBody(
            @NotBlank(message = "Shkruaj emrin.") @Size(max = 100, message = "Emri është shumë i gjatë.") String name) {
    }

    record Person(UUID id, String name, String role, boolean hasAccount) {
    }

    private final Tenant tenant;

    PeopleController(Tenant tenant) {
        this.tenant = tenant;
    }

    @GetMapping
    List<Person> list(CurrentUser user, @PathVariable UUID businessId) {
        return tenant.in(businessId, user, Permission.PEOPLE, scope -> scope.sql("""
                        SELECT id, emri, roli, perdoruesi_id IS NOT NULL FROM anetari
                        WHERE biznesi_id = :business AND aktiv ORDER BY krijuar_me, id""")
                .query((rs, i) -> new Person(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                        rs.getBoolean(4)))
                .list());
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id,
              @Valid @RequestBody PersonBody body) {
        tenant.in(businessId, user, Permission.PEOPLE, scope -> {
            int added = scope.sql("""
                            INSERT INTO anetari (id, biznesi_id, emri, roli) VALUES (:id, :business, :name, 'punonjes')
                            ON CONFLICT (id) DO NOTHING""")
                    .param("id", id).param("name", body.name().trim()).update();
            if (added == 0 && scope.sql("""
                            UPDATE anetari SET emri = :name WHERE id = :id AND biznesi_id = :business AND aktiv""")
                    .param("id", id).param("name", body.name().trim()).update() == 0) {
                throw ApiException.notFound();
            }
            scope.log(added == 1 ? "anetari.shtuar" : "anetari.ndryshuar", id, Map.of());
            return null;
        });
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(CurrentUser user, @PathVariable UUID businessId, @PathVariable UUID id) {
        tenant.in(businessId, user, Permission.PEOPLE, scope -> {
            // The owner cannot be removed, so a business is never left without one.
            if (scope.sql("""
                            UPDATE anetari SET aktiv = false
                            WHERE id = :id AND biznesi_id = :business AND aktiv AND roli <> 'pronar'""")
                    .param("id", id).update() > 0) {
                scope.log("anetari.hequr", id, Map.of());
            }
            return null;
        });
    }
}
