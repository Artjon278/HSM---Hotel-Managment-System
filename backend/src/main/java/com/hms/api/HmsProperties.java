package com.hms.api;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hms")
public record HmsProperties(String productName, int trialDays, boolean secureCookies, Mail mail) {

    public record Mail(Mode mode, String from) {
        public enum Mode { SMTP, LOG }
    }
}
