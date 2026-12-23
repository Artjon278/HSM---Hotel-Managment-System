package com.hms.api;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the whole backend against a real PostgreSQL, over HTTP, with the same two roles as production. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
abstract class ApiTest {

    static final String PASSWORD = "fjalekalim-prove";
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @LocalServerPort
    int port;
    @Autowired
    ObjectMapper json;

    private static EmbeddedPostgres startPostgres() {
        try {
            EmbeddedPostgres postgres = EmbeddedPostgres.start();
            try (Connection db = postgres.getPostgresDatabase().getConnection(); var statement = db.createStatement()) {
                String sql = Files.readString(Path.of("baza/rolet.sql")).replaceAll("(?m)^--.*$", "");
                for (String part : sql.split(";")) {
                    if (!part.isBlank()) {
                        statement.execute(part);
                    }
                }
            }
            return postgres;
        } catch (IOException | SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String url() {
        return "jdbc:postgresql://localhost:" + POSTGRES.getPort() + "/klientet";
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", ApiTest::url);
        registry.add("spring.datasource.password", () -> "hms_app");
        registry.add("spring.flyway.password", () -> "hms_pronar");
    }

    /** The role the backend uses. Row level security applies. */
    static Connection asApp() throws SQLException {
        return DriverManager.getConnection(url(), "hms_app", "hms_app");
    }

    /** The owner of the tables, for looking behind the scenes. */
    static Connection asOwner() throws SQLException {
        return DriverManager.getConnection(url(), "hms_pronar", "hms_pronar");
    }

    static long count(Connection db, String sql) throws SQLException {
        try (var statement = db.createStatement(); var rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    record Reply(int status, JsonNode body) {
        String code() {
            return body.path("code").asString();
        }
    }

    /** One browser, with its own cookies. */
    final class Browser {
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        Reply send(String method, String path, Object body) {
            try {
                var publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
                HttpResponse<String> response = http.send(
                        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                                .header("Content-Type", "application/json").method(method, publisher).build(),
                        HttpResponse.BodyHandlers.ofString());
                return new Reply(response.statusCode(),
                        json.readTree(response.body().isEmpty() ? "{}" : response.body()));
            } catch (IOException | InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }

        Reply get(String path) {
            return send("GET", path, null);
        }

        Reply post(String path, Object body) {
            return send("POST", path, body);
        }

        Reply put(String path, Object body) {
            return send("PUT", path, body);
        }
    }

    static String newEmail() {
        return "prove-" + UUID.randomUUID() + "@shembull.com";
    }

    static Map<String, Object> registration(UUID id, String email) {
        return Map.of("id", id, "name", "Ana Shembull", "email", email, "password", PASSWORD);
    }

    static String codeFor(String email, CapturedOutput output) {
        Matcher matcher = Pattern.compile("për " + Pattern.quote(email) + ": (\\d{6})").matcher(output.getOut());
        String code = null;
        while (matcher.find()) {
            code = matcher.group(1);
        }
        assertThat(code).as("code sent to " + email).isNotNull();
        return code;
    }

    Browser signedUp(String email, CapturedOutput output) {
        var browser = new Browser();
        UUID id = UUID.randomUUID();
        assertThat(browser.post("/registrations", registration(id, email)).status()).isEqualTo(202);
        Map<String, Object> confirmation = Map.of("id", id, "code", codeFor(email, output));
        assertThat(browser.post("/registrations/confirm", confirmation).status()).isEqualTo(204);
        return browser;
    }

    static Map<String, Object> business(UUID id, String type, String... modules) {
        return Map.of("id", id, "name", "Biznesi Shembull", "country", type.equals("sallon") ? "XK" : "AL",
                "city", "Prishtinë", "type", type, "modules", List.of(modules));
    }

    UUID newBusiness(Browser browser, String type, String... modules) {
        UUID id = UUID.randomUUID();
        assertThat(browser.post("/businesses", business(id, type, modules)).status()).isEqualTo(201);
        return id;
    }
}
