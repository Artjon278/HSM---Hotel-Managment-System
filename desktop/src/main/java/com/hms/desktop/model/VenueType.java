package com.hms.desktop.model;

/** The kinds of business the dashboard adapts to. */
public enum VenueType {
    HOTEL("Hotel"),
    RESTAURANT("Restorant"),
    CAFE_BAR("Kafe & Bar");

    private final String label;

    VenueType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
