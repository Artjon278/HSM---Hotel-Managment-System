package com.hms.api.common;

public final class Text {

    private Text() {
    }

    /** Trims optional input, and turns an empty field into null. */
    public static String orNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
