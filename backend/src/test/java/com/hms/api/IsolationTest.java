package com.hms.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** No business may ever see or change another's data. Must pass before every release. */
class IsolationTest extends ApiTest {

    @Test
    void aStrangerGetsNothingFromTheApi(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        var bora = signedUp(newEmail(), output);
        String hers = "/businesses/" + newBusiness(ana, "sallon", "terminet");
        for (String path : List.of("", "/details", "/clients", "/items", "/people")) {
            assertThat(bora.get(hers + path).status()).as(path).isEqualTo(404);
            assertThat(new Browser().get(hers + path).status()).as(path).isEqualTo(401);
        }
        assertThat(bora.put(hers + "/modules", Map.of("modules", List.of())).status()).isEqualTo(404);
    }

    @Test
    void anIdFromAnotherBusinessCannotBeUsed(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        var bora = signedUp(newEmail(), output);
        String hers = "/businesses/" + newBusiness(ana, "sallon", "terminet");
        String other = "/businesses/" + newBusiness(bora, "sallon", "terminet");
        UUID client = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        ana.put(hers + "/clients/" + client, Map.of("name", "Klientja"));
        ana.put(hers + "/items/" + item, Map.of("kind", "sherbim", "name", "Qethje", "price", 1000));

        assertThat(bora.put(other + "/clients/" + client, Map.of("name", "Tjetër")).status()).isEqualTo(404);
        assertThat(bora.put(other + "/items/" + item, Map.of("kind", "sherbim", "name", "Tjetër", "price", 1)).status())
                .isEqualTo(404);
        bora.send("DELETE", other + "/clients/" + client, null);
        bora.send("DELETE", other + "/items/" + item, null);
        assertThat(ana.get(hers + "/clients").body().get(0).path("name").asString()).isEqualTo("Klientja");
        assertThat(ana.get(hers + "/items").body().get(0).path("price").asLong()).isEqualTo(1000);
    }

    /** The second wall: even a query that forgets biznesi_id sees one business only. */
    @ParameterizedTest
    @ValueSource(strings = {"biznesi", "dega", "anetari", "biznesi_moduli", "regjistri", "klienti", "kategoria", "artikulli"})
    void theDatabaseHidesOtherBusinesses(String table, CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        var bora = signedUp(newEmail(), output);
        UUID hers = newBusiness(ana, "sallon", "terminet");
        UUID other = newBusiness(bora, "sallon", "terminet");
        for (var entry : Map.of(ana, hers, bora, other).entrySet()) {
            String path = "/businesses/" + entry.getValue();
            entry.getKey().put(path + "/clients/" + UUID.randomUUID(), Map.of("name", "K"));
            entry.getKey().put(path + "/items/" + UUID.randomUUID(),
                    Map.of("kind", "sherbim", "name", "A", "category", "C", "price", 1));
        }
        String key = table.equals("biznesi") ? "id" : "biznesi_id";
        try (Connection db = asApp()) {
            assertThat(count(db, "SELECT count(*) FROM " + table)).as("no business chosen").isZero();
            choose(db, hers);
            assertThat(count(db, "SELECT count(*) FROM " + table)).isPositive();
            assertThat(count(db, "SELECT count(*) FROM " + table + " WHERE " + key + " <> '" + hers + "'")).isZero();
        }
    }

    @Test
    void theDatabaseRefusesWhatABusinessMustNotDo(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        var bora = signedUp(newEmail(), output);
        UUID hers = newBusiness(ana, "sallon", "terminet");
        UUID other = newBusiness(bora, "sallon", "terminet");
        try (Connection db = asApp()) {
            assertThat(count(db, "SELECT count(*) FROM perdoruesi")).isPositive();
            choose(db, hers);
            assertThat(count(db, "SELECT count(*) FROM perdoruesi")).as("accounts").isZero();
            assertThat(count(db, "SELECT count(*) FROM sesioni")).as("sessions").isZero();
            refused(db, "INSERT INTO klienti (id, biznesi_id, emri) VALUES (gen_random_uuid(), '" + other + "', 'X')");
            refused(db, "UPDATE biznesi SET numri_tatimor_verifikuar_me = now()");
            refused(db, "UPDATE biznesi SET prova_deri = now() + interval '9 years'");
            refused(db, "UPDATE anetari SET roli = 'pronar'");
            refused(db, "UPDATE regjistri SET veprimi = 'x'");
            refused(db, "DELETE FROM regjistri");
            refused(db, "SELECT * FROM dergesa");
        }
    }

    /** The other roles have no invitation yet, so the test gives them directly. */
    @Test
    void rolesLimitWhatAMemberCanDo(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        String email = newEmail();
        var member = signedUp(email, output);
        UUID id = newBusiness(ana, "sallon", "terminet");
        String path = "/businesses/" + id;
        try (Connection db = asOwner(); var statement = db.createStatement()) {
            statement.execute("INSERT INTO anetari (id, biznesi_id, perdoruesi_id, emri, roli) SELECT gen_random_uuid(), '"
                    + id + "', id, emri, 'punonjes' FROM perdoruesi WHERE email = '" + email + "'");
            Map<String, Object> item = Map.of("kind", "sherbim", "name", "Qethje", "price", 1000);

            assertThat(member.get(path + "/clients").status()).isEqualTo(200);
            assertThat(member.put(path + "/items/" + UUID.randomUUID(), item).status()).isEqualTo(403);
            assertThat(member.get(path + "/people").status()).isEqualTo(403);

            statement.execute("UPDATE anetari SET roli = 'menaxher' WHERE roli = 'punonjes' AND biznesi_id = '" + id + "'");
            assertThat(member.put(path + "/items/" + UUID.randomUUID(), item).status()).isEqualTo(204);
            assertThat(member.put(path + "/modules", Map.of("modules", List.of())).status()).isEqualTo(403);

            statement.execute("UPDATE anetari SET roli = 'kontabilist' WHERE roli = 'menaxher' AND biznesi_id = '" + id + "'");
            assertThat(member.get(path + "/clients").status()).isEqualTo(403);

            statement.execute("UPDATE anetari SET aktiv = false WHERE roli = 'kontabilist' AND biznesi_id = '" + id + "'");
            assertThat(member.get(path).status()).isEqualTo(404);
            assertThat(member.get("/me").body().path("businesses").size()).isZero();
        }
    }

    private static void choose(Connection db, UUID business) throws SQLException {
        try (var statement = db.createStatement()) {
            statement.execute("SELECT set_config('app.biznesi_id', '" + business + "', false)");
        }
    }

    private static void refused(Connection db, String sql) {
        assertThatThrownBy(() -> {
            try (var statement = db.createStatement()) {
                statement.execute(sql);
            }
        }).as(sql).isInstanceOf(SQLException.class)
                .extracting(e -> ((SQLException) e).getSQLState()).isEqualTo("42501");
    }
}
