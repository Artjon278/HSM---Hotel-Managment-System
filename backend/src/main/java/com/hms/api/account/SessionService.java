package com.hms.api.account;

import com.hms.api.HmsProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Sessions live in the database, so signing out ends them at once.
 * The cookie is HttpOnly and SameSite=Lax, which keeps it from other sites' requests.
 */
@Service
public class SessionService {

    static final String COOKIE = "hms_sesioni";
    private static final Duration LIFETIME = Duration.ofDays(30);

    private final JdbcClient jdbc;
    private final boolean secure;

    SessionService(JdbcClient jdbc, HmsProperties properties) {
        this.jdbc = jdbc;
        this.secure = properties.secureCookies();
    }

    ResponseCookie start(UUID userId) {
        jdbc.sql("DELETE FROM sesioni WHERE skadon_me < now()").update();
        String token = Tokens.newSessionToken();
        jdbc.sql("""
                        INSERT INTO sesioni (token_hash, perdoruesi_id, skadon_me)
                        VALUES (:hash, :user, now() + make_interval(days => :days))""")
                .param("hash", Tokens.hash(token))
                .param("user", userId)
                .param("days", (int) LIFETIME.toDays())
                .update();
        return cookie(token, LIFETIME);
    }

    ResponseCookie end(HttpServletRequest request) {
        token(request).ifPresent(token -> jdbc.sql("DELETE FROM sesioni WHERE token_hash = :hash")
                .param("hash", Tokens.hash(token))
                .update());
        return cookie("", Duration.ZERO);
    }

    Optional<CurrentUser> find(HttpServletRequest request) {
        return token(request).flatMap(token -> jdbc.sql("""
                        SELECT p.id, p.emri, p.email
                        FROM sesioni s JOIN perdoruesi p ON p.id = s.perdoruesi_id
                        WHERE s.token_hash = :hash AND s.skadon_me > now()""")
                .param("hash", Tokens.hash(token))
                .query((rs, i) -> new CurrentUser(
                        rs.getObject("id", UUID.class), rs.getString("emri"), rs.getString("email")))
                .optional());
    }

    private Optional<String> token(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (COOKIE.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                    return Optional.of(cookie.getValue());
                }
            }
        }
        return Optional.empty();
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true).secure(secure).sameSite("Lax").path("/api").maxAge(maxAge).build();
    }
}
