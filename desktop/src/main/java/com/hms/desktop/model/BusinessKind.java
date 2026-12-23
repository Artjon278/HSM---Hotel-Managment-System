package com.hms.desktop.model;

import java.util.Arrays;
import java.util.List;

/**
 * What the user says they run. Each kind works like one of the three {@link VenueType}s (which
 * decides the pages it gets) and starts the form at a size that fits it. {@link #OTHER} lets the
 * user type a kind that is not in the list and pick which of the three it works like.
 */
public enum BusinessKind {
    HOTEL("Hotel", VenueType.HOTEL, Icon.BED, "p.sh. Hotel Riviera", 4, 12, 0),
    BOUTIQUE("Hotel butik", VenueType.HOTEL, Icon.STAR, "p.sh. Butik Kalaja", 3, 6, 0),
    MOTEL("Motel", VenueType.HOTEL, Icon.PIN, "p.sh. Motel Rruga e Kombit", 2, 10, 0),
    RESORT("Resort", VenueType.HOTEL, Icon.SUN, "p.sh. Resort Gjiri", 5, 20, 0),
    GUEST_HOUSE("Bujtinë", VenueType.HOTEL, Icon.HOME, "p.sh. Bujtina Theth", 2, 5, 0),
    HOSTEL("Hostel", VenueType.HOTEL, Icon.STAFF, "p.sh. Hostel Qendra", 3, 8, 0),
    APARTMENTS("Apartamente", VenueType.HOTEL, Icon.BUILDING, "p.sh. Apartamentet Lungomare", 4, 4, 0),
    VILLA("Vila", VenueType.HOTEL, Icon.LEAF, "p.sh. Vilat e Ullinjve", 2, 4, 0),

    RESTAURANT("Restorant", VenueType.RESTAURANT, Icon.KITCHEN, "p.sh. Restorant Bregu", 1, 14, 8),
    FISH("Restorant peshku", VenueType.RESTAURANT, Icon.FISH, "p.sh. Peshku i Detit", 1, 14, 10),
    GRILL("Skarë", VenueType.RESTAURANT, Icon.MEAT, "p.sh. Skara e Lagjes", 1, 10, 6),
    PIZZA("Piceri", VenueType.RESTAURANT, Icon.CHEESE, "p.sh. Piceria Napoli", 1, 12, 6),
    FAST_FOOD("Fast food", VenueType.RESTAURANT, Icon.FLAME, "p.sh. Fast Food Sheshi", 1, 8, 4),
    AGRO("Agroturizëm", VenueType.RESTAURANT, Icon.APPLE, "p.sh. Agroturizmi Mrizi", 1, 12, 14),
    BYREK("Byrektore", VenueType.RESTAURANT, Icon.BREAD, "p.sh. Byrektorja e Gjyshes", 1, 6, 2),

    CAFE_BAR("Kafe & Bar", VenueType.CAFE_BAR, Icon.COFFEE, "p.sh. Kafe Qendra", 1, 10, 6),
    PASTRY("Pastiçeri", VenueType.CAFE_BAR, Icon.CAKE, "p.sh. Pastiçeri Ëmbëlsira", 1, 8, 4),
    LOUNGE("Lounge bar", VenueType.CAFE_BAR, Icon.GLASS, "p.sh. Lounge Panorama", 1, 12, 8),
    PUB("Pub", VenueType.CAFE_BAR, Icon.BEER, "p.sh. Pub i Vjetër", 1, 10, 4),
    BEACH_BAR("Bar plazhi", VenueType.CAFE_BAR, Icon.SUN, "p.sh. Beach Bar Ksamil", 1, 6, 16),
    CLUB("Klub nate", VenueType.CAFE_BAR, Icon.MOON, "p.sh. Klub Mesnata", 1, 12, 0),
    WINE("Bar vere", VenueType.CAFE_BAR, Icon.WINE, "p.sh. Vinoteka Berati", 1, 8, 4),

    OTHER("Tjetër", null, Icon.PLUS, "p.sh. Kampingu Lumi", 1, 10, 4);

    private final String label;
    private final VenueType works;
    private final Icon icon;
    private final String example;
    private final int floors, units, outside;

    BusinessKind(String label, VenueType works, Icon icon, String example, int floors, int units, int outside) {
        this.label = label;
        this.works = works;
        this.icon = icon;
        this.example = example;
        this.floors = floors;
        this.units = units;
        this.outside = outside;
    }

    public String label() { return label; }
    /** The pages it gets; null for {@link #OTHER}, where the user chooses. */
    public VenueType works() { return works; }
    public Icon icon() { return icon; }
    public String example() { return example; }
    public int floors() { return floors; }
    public int units() { return units; }
    public int outside() { return outside; }

    /** The kind with this label ("Motel"), or null for one the user typed. */
    public static BusinessKind byLabel(String label) {
        for (BusinessKind k : values()) if (k.label.equals(label)) return k;
        return null;
    }

    /** The kinds that work like {@code t}, in the order the form shows them. */
    public static List<BusinessKind> of(VenueType t) {
        return Arrays.stream(values()).filter(k -> k.works == t).toList();
    }

    /** The heading of each group in the form. */
    public static String group(VenueType t) {
        return switch (t) {
            case HOTEL -> "Akomodim";
            case RESTAURANT -> "Ushqim";
            case CAFE_BAR -> "Pije & kafe";
            case SERVICE -> "Shërbim";
        };
    }

    /** What a group gets, in one line. */
    public static String gets(VenueType t) {
        return switch (t) {
            case HOTEL -> "Dhoma, rezervime, kalendar, pastrim";
            case RESTAURANT -> "Tavolina, kuzhinë, menu, porosi";
            case CAFE_BAR -> "Arkë, tavolina, porosi, menu";
            case SERVICE -> "Vendet e tua, shitjet e ditës, stafi";
        };
    }
}
