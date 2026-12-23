package com.hms.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.system.CapturedOutput;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SignupTest extends ApiTest {

    @Test
    void aSalonSignsUpAndGetsItsOwnPanel(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        assertThat(ana.get("/me").body().path("businesses").size()).isZero();

        UUID id = newBusiness(ana, "sallon", "terminet");

        var panel = ana.get("/businesses/" + id).body();
        assertThat(panel.path("currency").asString()).isEqualTo("EUR");
        assertThat(panel.path("itemKind").asString()).isEqualTo("sherbim");
        assertThat(panel.path("role").asString()).isEqualTo("pronar");
        assertThat(panel.path("modules").toString()).isEqualTo("[\"terminet\"]");
        assertThat(panel.path("steps").toString()).isEqualTo(
                "[{\"code\":\"artikulli\",\"done\":false},{\"code\":\"punonjesi\",\"done\":false},"
                        + "{\"code\":\"termini\",\"done\":null}]");
        assertThat(ana.get("/me").body().path("businesses").get(0).path("id").asString()).isEqualTo(id.toString());
        try (var db = asOwner()) {
            assertThat(count(db, "SELECT count(*) FROM dega WHERE biznesi_id = '" + id + "'")).isOne();
            assertThat(count(db, "SELECT count(*) FROM dergesa WHERE biznesi_id = '" + id + "'")).isOne();
        }
    }

    @Test
    void creatingTheSameBusinessTwiceMakesOne(CapturedOutput output) throws Exception {
        var ana = signedUp(newEmail(), output);
        UUID id = UUID.randomUUID();
        assertThat(ana.post("/businesses", business(id, "dyqan", "stoku")).status()).isEqualTo(201);
        assertThat(ana.post("/businesses", business(id, "dyqan", "stoku")).status()).isEqualTo(201);
        try (var db = asOwner()) {
            assertThat(count(db, "SELECT count(*) FROM dega WHERE biznesi_id = '" + id + "'")).isOne();
        }
        var bora = signedUp(newEmail(), output);
        assertThat(bora.post("/businesses", business(id, "dyqan")).status()).isEqualTo(409);
        assertThat(bora.get("/businesses/" + id).status()).isEqualTo(404);
    }

    @Test
    void typesAndModulesThatAreNotOpenAreRefused(CapturedOutput output) {
        var ana = signedUp(newEmail(), output);
        assertThat(ana.post("/businesses", business(UUID.randomUUID(), "klinike")).status()).isEqualTo(400);
        assertThat(ana.post("/businesses", business(UUID.randomUUID(), "sallon", "qiraja")).status()).isEqualTo(400);
    }

    @Test
    void fiveWrongCodesUseUpTheCode(CapturedOutput output) throws Exception {
        String email = newEmail();
        var browser = new Browser();
        UUID id = UUID.randomUUID();
        browser.post("/registrations", registration(id, email));
        String right = codeFor(email, output);
        String wrong = right.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            assertThat(browser.post("/registrations/confirm", Map.of("id", id, "code", wrong)).code())
                    .isEqualTo("code_wrong");
        }
        assertThat(browser.post("/registrations/confirm", Map.of("id", id, "code", right)).code())
                .isEqualTo("code_expired");
        try (var db = asOwner()) {
            assertThat(count(db, "SELECT count(*) FROM perdoruesi WHERE email = '" + email + "'")).isZero();
        }
    }

    @Test
    void codesPerEmailAreLimited() {
        String email = newEmail();
        var browser = new Browser();
        for (int i = 0; i < 5; i++) {
            assertThat(browser.post("/registrations", registration(UUID.randomUUID(), email)).status()).isEqualTo(202);
        }
        assertThat(browser.post("/registrations", registration(UUID.randomUUID(), email)).status()).isEqualTo(429);
    }

    @Test
    void signsInAndOut(CapturedOutput output) {
        String email = newEmail();
        signedUp(email, output);
        var browser = new Browser();
        assertThat(browser.get("/me").status()).isEqualTo(401);
        assertThat(browser.post("/session", Map.of("email", email, "password", "gabim-gabim")).status()).isEqualTo(401);
        assertThat(browser.post("/session", Map.of("email", email.toUpperCase(), "password", PASSWORD)).status())
                .isEqualTo(204);
        assertThat(browser.get("/me").body().path("email").asString()).isEqualTo(email);
        assertThat(browser.post("/session/end", null).status()).isEqualTo(204);
        assertThat(browser.get("/me").status()).isEqualTo(401);
        assertThat(browser.post("/registrations", registration(UUID.randomUUID(), email)).code())
                .isEqualTo("email_taken");
    }

    @Test
    void tenWrongPasswordsPauseSignIn(CapturedOutput output) {
        String email = newEmail();
        signedUp(email, output);
        var browser = new Browser();
        for (int i = 0; i < 10; i++) {
            assertThat(browser.post("/session", Map.of("email", email, "password", "gabim-gabim")).status())
                    .isEqualTo(401);
        }
        assertThat(browser.post("/session", Map.of("email", email, "password", PASSWORD)).status()).isEqualTo(429);
    }
}
