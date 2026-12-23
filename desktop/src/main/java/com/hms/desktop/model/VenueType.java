package com.hms.desktop.model;

/** The kinds of business the dashboard adapts to. */
public enum VenueType {
    HOTEL("Hotel"),
    RESTAURANT("Restorant"),
    CAFE_BAR("Kafe & Bar"),
    /** A business that sells its own service (barber, salon, car wash): places and sales, no rooms or tables. */
    SERVICE("Shërbim");

    private final String label;

    VenueType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
