package com.hms.api.account;

import com.hms.api.HmsProperties;
import com.hms.api.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class CodeMailer {

    private static final Logger log = LoggerFactory.getLogger(CodeMailer.class);

    private final HmsProperties properties;
    private final JavaMailSender sender;

    CodeMailer(HmsProperties properties, ObjectProvider<JavaMailSender> sender,
               @Value("${spring.mail.host:}") String host) {
        this.properties = properties;
        this.sender = sender.getIfAvailable();
        if (properties.mail().mode() == HmsProperties.Mail.Mode.SMTP
                && (host.isBlank() || properties.mail().from().isBlank())) {
            throw new IllegalStateException("Set HMS_SMTP_HOST and HMS_MAIL_FROM, or use hms.mail.mode=log for local work");
        }
    }

    void send(String email, String code) {
        if (properties.mail().mode() == HmsProperties.Mail.Mode.LOG) {
            log.info("Kodi i konfirmimit për {}: {}", email, code);
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(properties.mail().from());
        message.setTo(email);
        message.setSubject("Kodi yt: " + code);
        message.setText("""
                Kodi për të konfirmuar email-in te %s është %s.
                Vlen 15 minuta.

                Nëse nuk e kërkove ti, mos bëj asgjë.
                """.formatted(properties.productName(), code));
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("Could not send the confirmation code", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail", "email",
                    "Nuk e dërguam dot kodin. Kontrollo email-in dhe provo përsëri.");
        }
    }
}
