package com.hms.api.account;

import java.util.UUID;

/** The signed-in person. Take it as a controller parameter to require a session. */
public record CurrentUser(UUID id, String name, String email) {
}
