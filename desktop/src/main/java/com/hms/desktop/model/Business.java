package com.hms.desktop.model;

/**
 * One business the user runs, as they described it when adding it: what kind it is, its name,
 * town, phone and address, and its size. A hotel has {@code floors} × {@code units} rooms;
 * a restaurant or café has {@code units} tables inside and {@code outside} tables outside.
 */
public record Business(String name, VenueType type, String city, String phone, String address,
                       int floors, int units, int outside, String kind) {

    public Business {
        kind = kind == null || kind.isBlank() ? type.label() : kind.trim();
        floors = Math.max(1, Math.min(floors, 20));
        units = Math.max(1, Math.min(units, 40));
        outside = Math.max(0, Math.min(outside, 40));
    }

    /** A business whose kind is just its type ("Hotel", "Restorant", "Kafe & Bar"). */
    public Business(String name, VenueType type, String city, String phone, String address,
                    int floors, int units, int outside) {
        this(name, type, city, phone, address, floors, units, outside, null);
    }

    /** The defaults the form starts from for each kind. */
    public static Business blank(VenueType type) {
        return switch (type) {
            case HOTEL -> new Business("", type, "", "", "", 4, 12, 0);
            case RESTAURANT -> new Business("", type, "", "", "", 1, 14, 8);
            case CAFE_BAR -> new Business("", type, "", "", "", 1, 10, 6);
            case SERVICE -> new Business("", type, "", "", "", 1, 4, 0);
        };
    }

    public int rooms() {
        return floors * units;
    }

    public int tables() {
        return units + outside;
    }

    /** "40 dhoma · 4 kate" or "14 tavolina brenda · 8 jashtë". */
    public String size() {
        if (type == VenueType.HOTEL) return rooms() + " dhoma · " + floors + (floors == 1 ? " kat" : " kate");
        return units + " tavolina brenda" + (outside > 0 ? " · " + outside + " jashtë" : "");
    }

    /** The tab and menu line: "Motel · Vlorë", or just the kind with no town. */
    public String kindAndCity() {
        return city == null || city.isBlank() ? kind : kind + " · " + city;
    }

    /** "Hotel Vjosa · Vlorë" (no town: just the name). */
    public String fullName() {
        return city == null || city.isBlank() ? name : name + " · " + city;
    }
}
