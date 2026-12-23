package com.hms.desktop.model;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A part of the app the owner turns on or off for one business ("Si punon?"). Kreu and the
 * main page of each kind (rooms and bookings for a hotel, tables for a restaurant or café, the
 * till for a café) are always on; everything else is a module. Turning one off hides its pages
 * from the menu and from Ctrl K; nothing is deleted.
 */
public enum Module {
    CALENDAR("Kalendari", "Dhomat ditë pas dite; lëviz rezervimet me tërheqje", Icon.CALENDAR, Set.of(VenueType.HOTEL), Section.CALENDAR),
    MESSAGES("Mesazhet", "Bisedat me mysafirët nga Booking, Airbnb, WhatsApp", Icon.MESSAGES, Set.of(VenueType.HOTEL), Section.MESSAGES),
    CLEANING("Pastrimi", "Radha e dhomave për pastrim, sipas mbërritjeve", Icon.HOUSEKEEPING, Set.of(VenueType.HOTEL), Section.HOUSEKEEPING),
    ORDERS("Porositë", "Porositë nga tavolinat dhe me marrje", Icon.ORDER, Set.of(VenueType.RESTAURANT, VenueType.CAFE_BAR), Section.ORDERS),
    KITCHEN("Kuzhina", "Ekrani i kuzhinës, me kohën e çdo porosie", Icon.KITCHEN, Set.of(VenueType.RESTAURANT), Section.KITCHEN),
    MENU("Menuja", "Pjatat, pijet dhe çmimet", Icon.MENU, Set.of(VenueType.RESTAURANT, VenueType.CAFE_BAR), Section.MENU),
    STOCK("Stoku", "Sasitë, çfarë po mbaron, porositë te furnitori", Icon.STOCK, EnumSet.allOf(VenueType.class), Section.STOCK),
    STAFF("Stafi dhe orari", "Punonjësit, turnet dhe rrogat", Icon.STAFF, EnumSet.allOf(VenueType.class), Section.STAFF, Section.SHIFTS),
    FINANCE("Financat", "Të ardhurat, shpenzimet dhe fitimi", Icon.CASH, EnumSet.allOf(VenueType.class), Section.FINANCE),
    REVIEWS("Vlerësimet", "Komentet nga Google dhe Booking.com", Icon.STAR, EnumSet.allOf(VenueType.class), Section.REVIEWS);

    private final String label, hint;
    private final Icon icon;
    private final Set<VenueType> types;
    private final List<Section> sections;

    Module(String label, String hint, Icon icon, Set<VenueType> types, Section... sections) {
        this.label = label;
        this.hint = hint;
        this.icon = icon;
        this.types = types;
        this.sections = List.of(sections);
    }

    public String label() { return label; }
    public String hint() { return hint; }
    public Icon icon() { return icon; }
    public List<Section> sections() { return sections; }

    /** The modules a business of this type can turn on. */
    public static List<Module> of(VenueType t) {
        return EnumSet.allOf(Module.class).stream().filter(m -> m.types.contains(t)).toList();
    }

    /** The module a section belongs to, or null when the section is always on. */
    public static Module owning(Section s) {
        for (Module m : values()) if (m.sections.contains(s)) return m;
        return null;
    }

    /** What is always on, in words, for the form. */
    public static String always(VenueType t) {
        return switch (t) {
            case HOTEL -> "Kreu, Rezervimet, Dhomat";
            case RESTAURANT -> "Kreu, Tavolinat";
            case CAFE_BAR -> "Kreu, Tavolinat, Arka";
            case SERVICE -> "Kreu dhe faqja e shërbimit tënd";
        };
    }

    /** What the form turns on by itself for a kind; the owner changes it at any time. */
    public static EnumSet<Module> suggested(BusinessKind k, VenueType t) {
        EnumSet<Module> on = EnumSet.noneOf(Module.class);
        on.addAll(of(t));
        if (k == null) return on;
        switch (k) {
            case GUEST_HOUSE, VILLA, APARTMENTS -> on.removeAll(EnumSet.of(STOCK, STAFF));
            case HOSTEL, MOTEL -> on.remove(REVIEWS);
            case FAST_FOOD, BYREK -> on.removeAll(EnumSet.of(REVIEWS));
            case BEACH_BAR, CLUB -> on.remove(REVIEWS);
            case PASTRY -> on.remove(ORDERS);
            default -> { }
        }
        return on;
    }
}
