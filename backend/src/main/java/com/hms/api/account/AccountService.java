package com.hms.api.account;

import com.hms.api.common.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountService {

    private static final int CODE_MINUTES = 15;
    private static final int TRIES_PER_CODE = 5;
    private static final int CODES_PER_HOUR = 5;
    private static final int FAILED_SIGN_INS = 10;
    /** bcrypt reads no further than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final CodeMailer mailer;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    /** Compared against when the email is unknown, so that both cases take as long. */
    private final String unknownHash = encoder.encode(Tokens.newSessionToken());

    AccountService(JdbcClient jdbc, TransactionTemplate tx, CodeMailer mailer) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.mailer = mailer;
    }

    /** Keeps the signup aside and emails a code. The account does not exist until {@link #confirm}. */
    void register(UUID id, String name, String rawEmail, String password) {
        String email = normalise(rawEmail);
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw ApiException.badRequest("invalid", "password", "Fjalëkalimi është shumë i gjatë.");
        }
        String code = Tokens.newEmailCode();
        String passwordHash = encoder.encode(password);
        String codeHash = encoder.encode(code);

        boolean added = Boolean.TRUE.equals(tx.execute(status -> {
            // One signup at a time per email, so the limit below holds.
            jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:email, 0))")
                    .param("email", email).query((rs, i) -> true).single();
            if (jdbc.sql("SELECT count(*) FROM perdoruesi WHERE email = :email")
                    .param("email", email).query(Integer.class).single() > 0) {
                throw emailTaken();
            }
            jdbc.sql("DELETE FROM kerkesa_regjistrimit WHERE krijuar_me < now() - interval '1 day'").update();
            // The same request sent twice sends one code.
            if (jdbc.sql("SELECT count(*) FROM kerkesa_regjistrimit WHERE id = :id")
                    .param("id", id).query(Integer.class).single() > 0) {
                return false;
            }
            int recent = jdbc.sql("""
                            SELECT count(*) FROM kerkesa_regjistrimit
                            WHERE email = :email AND krijuar_me > now() - interval '1 hour'""")
                    .param("email", email).query(Integer.class).single();
            if (recent >= CODES_PER_HOUR) {
                throw ApiException.tooMany("Kërkove shumë kode. Provo përsëri pas një ore.");
            }
            jdbc.sql("""
                            INSERT INTO kerkesa_regjistrimit (id, emri, email, fjalekalimi_hash, kodi_hash, skadon_me)
                            VALUES (:id, :name, :email, :password, :code, now() + make_interval(mins => :minutes))""")
                    .param("id", id).param("name", name.trim()).param("email", email)
                    .param("password", passwordHash).param("code", codeHash).param("minutes", CODE_MINUTES)
                    .update();
            return true;
        }));
        if (added) {
            mailer.send(email, code);
        }
    }

    private record Pending(String name, String email, String passwordHash, String codeHash) {
    }

    UUID confirm(UUID registrationId, String code) {
        // Counted in its own statement, so a wrong code uses up a try even when requests race.
        Pending pending = jdbc.sql("""
                        UPDATE kerkesa_regjistrimit SET provat = provat + 1
                        WHERE id = :id AND perdorur_me IS NULL AND skadon_me > now() AND provat < :tries
                        RETURNING emri, email, fjalekalimi_hash, kodi_hash""")
                .param("id", registrationId).param("tries", TRIES_PER_CODE)
                .query((rs, i) -> new Pending(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)))
                .optional()
                .orElseThrow(() -> ApiException.badRequest("code_expired", "code",
                        "Kodi nuk vlen më. Kërko një kod të ri."));
        if (!encoder.matches(code, pending.codeHash())) {
            throw ApiException.badRequest("code_wrong", "code", "Kodi nuk është i saktë.");
        }
        UUID userId = UUID.randomUUID();
        try {
            tx.executeWithoutResult(status -> {
                jdbc.sql("""
                                INSERT INTO perdoruesi (id, emri, email, fjalekalimi_hash)
                                VALUES (:id, :name, :email, :password)""")
                        .param("id", userId).param("name", pending.name()).param("email", pending.email())
                        .param("password", pending.passwordHash())
                        .update();
                jdbc.sql("UPDATE kerkesa_regjistrimit SET perdorur_me = now() WHERE id = :id")
                        .param("id", registrationId).update();
            });
        } catch (DuplicateKeyException e) {
            throw emailTaken();
        }
        return userId;
    }

    private record Login(UUID id, String passwordHash) {
    }

    UUID signIn(String rawEmail, String password) {
        String email = normalise(rawEmail);
        jdbc.sql("DELETE FROM hyrje_e_deshtuar WHERE koha < now() - interval '15 minutes'").update();
        int failed = jdbc.sql("SELECT count(*) FROM hyrje_e_deshtuar WHERE email = :email")
                .param("email", email).query(Integer.class).single();
        if (failed >= FAILED_SIGN_INS) {
            throw ApiException.tooMany("Shumë prova të gabuara. Provo përsëri pas 15 minutash.");
        }
        Login login = jdbc.sql("SELECT id, fjalekalimi_hash FROM perdoruesi WHERE email = :email")
                .param("email", email)
                .query((rs, i) -> new Login(rs.getObject(1, UUID.class), rs.getString(2)))
                .optional().orElse(null);
        boolean tooLong = password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
        boolean matches = !tooLong && encoder.matches(password, login == null ? unknownHash : login.passwordHash());
        if (login == null || !matches) {
            jdbc.sql("INSERT INTO hyrje_e_deshtuar (email) VALUES (:email)").param("email", email).update();
            throw new ApiException(HttpStatus.UNAUTHORIZED, "bad_login", "password",
                    "Email-i ose fjalëkalimi nuk është i saktë.");
        }
        jdbc.sql("DELETE FROM hyrje_e_deshtuar WHERE email = :email").param("email", email).update();
        return login.id();
    }

    private static ApiException emailTaken() {
        return ApiException.conflict("email_taken", "email", "Ky email ka tashmë një llogari. Hyr me të.");
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
