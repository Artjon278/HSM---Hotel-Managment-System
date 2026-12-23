package com.hms.api.business;

import com.hms.api.account.CurrentUser;
import com.hms.api.common.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * The only way to work with a business's data. Opens a transaction, checks that the person belongs
 * to the business and may do this, then tells PostgreSQL which business it is, so row level security
 * hides all others until the transaction ends.
 */
@Component
public class Tenant {

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final ObjectMapper json;

    Tenant(JdbcClient jdbc, TransactionTemplate tx, ObjectMapper json) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.json = json;
    }

    public final class Scope {
        private final UUID businessId;
        private final UUID memberId;
        private final Role role;

        private Scope(UUID businessId, UUID memberId, Role role) {
            this.businessId = businessId;
            this.memberId = memberId;
            this.role = role;
        }

        public UUID businessId() {
            return businessId;
        }

        public UUID memberId() {
            return memberId;
        }

        public Role role() {
            return role;
        }

        /** A statement with :business already set. */
        public JdbcClient.StatementSpec sql(String sql) {
            return jdbc.sql(sql).param("business", businessId);
        }

        /** Leaves a trace of what was done. Keep personal data out of the details. */
        public void log(String action, UUID objectId, Map<String, ?> details) {
            sql("""
                    INSERT INTO regjistri (biznesi_id, anetari_id, veprimi, objekti_id, detajet)
                    VALUES (:business, :member, :action, :object, CAST(:details AS jsonb))""")
                    .param("member", memberId).param("action", action).param("object", objectId)
                    .param("details", json.writeValueAsString(details))
                    .update();
        }
    }

    /** Any active member may do this. */
    public <T> T in(UUID businessId, CurrentUser user, Function<Scope, T> work) {
        return in(businessId, user, null, work);
    }

    public <T> T in(UUID businessId, CurrentUser user, Permission permission, Function<Scope, T> work) {
        return tx.execute(status -> {
            set("app.perdoruesi_id", user.id());
            Scope scope = jdbc.sql("""
                            SELECT id, roli FROM anetari
                            WHERE biznesi_id = :business AND perdoruesi_id = :user AND aktiv""")
                    .param("business", businessId).param("user", user.id())
                    .query((rs, i) -> new Scope(businessId, rs.getObject(1, UUID.class), Role.of(rs.getString(2))))
                    .optional()
                    // The same answer whether the business exists or not.
                    .orElseThrow(ApiException::notFound);
            if (permission != null && !scope.role().permissions().contains(permission)) {
                throw ApiException.forbidden();
            }
            set("app.biznesi_id", businessId);
            return work.apply(scope);
        });
    }

    /** For a business that is being created: its first member is the owner. */
    <T> T create(UUID businessId, UUID ownerMemberId, Function<Scope, T> work) {
        return tx.execute(status -> {
            set("app.biznesi_id", businessId);
            return work.apply(new Scope(businessId, ownerMemberId, Role.PRONAR));
        });
    }

    /** For questions a person asks before choosing a business. */
    <T> T asUser(CurrentUser user, Function<JdbcClient, T> work) {
        return tx.execute(status -> {
            set("app.perdoruesi_id", user.id());
            return work.apply(jdbc);
        });
    }

    /** Lasts until the end of the transaction, so a pooled connection never carries it over. */
    private void set(String name, UUID value) {
        jdbc.sql("SELECT set_config(:name, :value, true)")
                .param("name", name).param("value", value.toString())
                .query(String.class).single();
    }
}
