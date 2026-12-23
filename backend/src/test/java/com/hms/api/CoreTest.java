package com.hms.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.system.CapturedOutput;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CoreTest extends ApiTest {

    @Test
    void catalogueKeepsPricesHistoryAndUniqueBarcodes(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        String shop = "/businesses/" + newBusiness(ana, "dyqan", "stoku");
        UUID water = UUID.randomUUID();
        Map<String, Object> body = Map.of("kind", "mall", "name", "Ujë 0,5 l", "category", "Pije", "price", 50, "barcode", "123");
        assertThat(ana.put(shop + "/items/" + water, body).status()).isEqualTo(204);
        assertThat(ana.put(shop + "/items/" + water, body).status()).isEqualTo(204);
        assertThat(ana.put(shop + "/items/" + UUID.randomUUID(), body).code()).isEqualTo("barcode_taken");
        assertThat(ana.put(shop + "/items/" + water,
                Map.of("kind", "mall", "name", "Ujë 0,5 l", "category", "pije", "price", 60)).status()).isEqualTo(204);

        var items = ana.get(shop + "/items").body();
        assertThat(items.size()).isOne();
        assertThat(items.get(0).path("price").asLong()).isEqualTo(60);
        assertThat(items.get(0).path("category").asString()).isEqualTo("Pije");

        assertThat(ana.send("DELETE", shop + "/items/" + water, null).status()).isEqualTo(204);
        assertThat(ana.get(shop + "/items").body().size()).isZero();
        try (var db = asOwner()) {
            assertThat(count(db, "SELECT count(*) FROM regjistri WHERE objekti_id = '" + water
                    + "' AND detajet->>'cmimi_para' = '50' AND detajet->>'cmimi' = '60'")).isOne();
        }
    }

    @Test
    void clientsAreAddedFoundChangedAndDeleted(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        String salon = "/businesses/" + newBusiness(ana, "sallon", "terminet");
        UUID id = UUID.randomUUID();
        ana.put(salon + "/clients/" + id, Map.of("name", "Bora", "phone", "044 123"));
        ana.put(salon + "/clients/" + UUID.randomUUID(), Map.of("name", "Drini"));
        assertThat(ana.get(salon + "/clients?q=bor").body().size()).isOne();
        assertThat(ana.get(salon + "/clients?q=044").body().size()).isOne();
        ana.put(salon + "/clients/" + id, Map.of("name", "Bora K."));
        assertThat(ana.get(salon + "/clients?q=bora").body().get(0).path("phone").isNull()).isTrue();
        ana.send("DELETE", salon + "/clients/" + id, null);
        assertThat(ana.get(salon + "/clients").body().size()).isOne();
        assertThat(ana.put(salon + "/clients/" + id, Map.of("name", " ")).body().path("field").asString())
                .isEqualTo("name");
    }

    @Test
    void ownerAddsPeopleButCannotBeRemoved(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        String salon = "/businesses/" + newBusiness(ana, "sallon", "terminet");
        UUID id = UUID.randomUUID();
        assertThat(ana.put(salon + "/people/" + id, Map.of("name", "Drita")).status()).isEqualTo(204);
        var people = ana.get(salon + "/people").body();
        assertThat(people.size()).isEqualTo(2);
        assertThat(ana.get(salon).body().path("steps").get(1).path("done").asBoolean()).isTrue();
        ana.send("DELETE", salon + "/people/" + people.get(0).path("id").asString(), null);
        ana.send("DELETE", salon + "/people/" + id, null);
        people = ana.get(salon + "/people").body();
        assertThat(people.size()).isOne();
        assertThat(people.get(0).path("role").asString()).isEqualTo("pronar");
    }

    @Test
    void modulesTurnOffAndOnAgain(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        String salon = "/businesses/" + newBusiness(ana, "sallon", "terminet");
        ana.put(salon + "/modules", Map.of("modules", List.of("stoku")));
        assertThat(ana.get(salon).body().path("modules").toString()).isEqualTo("[\"stoku\"]");
        ana.put(salon + "/modules", Map.of("modules", List.of("stoku", "terminet")));
        assertThat(ana.get(salon).body().path("modules").toString()).isEqualTo("[\"terminet\",\"stoku\"]");
    }

    @Test
    void taxNumberIsCheckedAndLosesVerificationWhenChanged(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        UUID id = newBusiness(ana, "sallon");
        String details = "/businesses/" + id + "/details";
        assertThat(ana.put(details, Map.of("name", "Salloni", "city", "Prishtinë", "taxNumber", "12")).body()
                .path("field").asString()).isEqualTo("taxNumber");
        assertThat(ana.put(details, Map.of("name", "Salloni", "city", "Prishtinë", "taxNumber", "812345678")).body()
                .path("taxNumberVerified").asBoolean()).isFalse();
        try (var db = asOwner(); var statement = db.createStatement()) {
            statement.execute("UPDATE biznesi SET numri_tatimor_verifikuar_me = now() WHERE id = '" + id + "'");
        }
        assertThat(ana.get(details).body().path("taxNumberVerified").asBoolean()).isTrue();
        assertThat(ana.put(details, Map.of("name", "Salloni", "city", "Prishtinë", "taxNumber", "812345679")).body()
                .path("taxNumberVerified").asBoolean()).isFalse();
    }
}
