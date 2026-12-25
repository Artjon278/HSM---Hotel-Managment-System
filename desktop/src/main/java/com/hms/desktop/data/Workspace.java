package com.hms.desktop.data;

import com.hms.desktop.model.Business;
import com.hms.desktop.model.Role;
import com.hms.desktop.model.VenueType;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * The user's businesses, the one that is open, and who is signed in (owner or staff).
 * Kept on this computer between runs; the backend will hold them later.
 * Flags for screenshots: {@code -Dhms.venue=HOTEL} opens the first business of that type,
 * {@code -Dhms.role=STAFF} signs in as staff, {@code -Dhms.fresh=true} starts with no businesses.
 */
public final class Workspace {

    private static final String BUSINESSES = "businesses";
    private static final String ROLE = "role";
    private static final Workspace INSTANCE = new Workspace();

    private final Preferences prefs = Preferences.userNodeForPackage(Workspace.class);
    private final ObservableList<Business> businesses = FXCollections.observableArrayList();
    private final ObjectProperty<Business> current = new SimpleObjectProperty<>();
    private final ObjectProperty<Role> role = new SimpleObjectProperty<>(Role.OWNER);
    /** Each business's modules; missing means the kind's suggestion. Kept apart from the record, which pages use as a key. */
    private final java.util.Map<Business, java.util.EnumSet<com.hms.desktop.model.Module>> modules = new java.util.HashMap<>();
    /** Goes up when a business's modules change, so the menu reloads. */
    private final javafx.beans.property.IntegerProperty modulesChanged = new javafx.beans.property.SimpleIntegerProperty();
    private final boolean flagged;

    private Workspace() {
        flagged = System.getProperty("hms.venue") != null || System.getProperty("hms.role") != null
                || Boolean.getBoolean("hms.fresh");
        // screenshot runs that name a venue get the three examples; a normal run starts from what the user added
        if (Boolean.getBoolean("hms.fresh")) businesses.clear();
        else if (System.getProperty("hms.venue") != null) businesses.setAll(samples());
        else businesses.setAll(load());

        String venue = System.getProperty("hms.venue");
        Business open = businesses.isEmpty() ? null : businesses.get(0);
        if (venue != null) {
            for (Business b : businesses) {
                if (b.type().name().equalsIgnoreCase(venue.trim())) { open = b; break; }
            }
        }
        current.set(open);

        String forced = System.getProperty("hms.role");
        String saved = forced != null ? forced : prefs.get(ROLE, Role.OWNER.name());
        try {
            role.set(Role.valueOf(saved.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            role.set(Role.OWNER);
        }

        // runs started with flags are for checking, so they do not change what the user saved
        role.addListener((o, a, r) -> { if (!flagged) prefs.put(ROLE, r.name()); });
        businesses.addListener((javafx.collections.ListChangeListener<Business>) c -> { if (!flagged) save(); });
    }

    public static Workspace get() {
        return INSTANCE;
    }

    public ObservableList<Business> businesses() {
        return businesses;
    }

    /** The open business; null when the user has not added any yet. */
    public ObjectProperty<Business> currentProperty() {
        return current;
    }

    public ObjectProperty<Role> roleProperty() {
        return role;
    }

    public Role role() {
        return role.get();
    }

    public java.util.EnumSet<com.hms.desktop.model.Module> modules(Business b) {
        java.util.EnumSet<com.hms.desktop.model.Module> m = modules.get(b);
        String off = System.getProperty("hms.off");   // check flag: modules to show as off
        if (m == null && off != null) {
            m = com.hms.desktop.model.Module.suggested(com.hms.desktop.model.BusinessKind.byLabel(b.kind()), b.type());
            for (String o : off.split(",")) m.remove(com.hms.desktop.model.Module.valueOf(o.trim()));
        }
        return m != null ? java.util.EnumSet.copyOf(m)
                : com.hms.desktop.model.Module.suggested(com.hms.desktop.model.BusinessKind.byLabel(b.kind()), b.type());
    }

    public void setModules(Business b, java.util.Set<com.hms.desktop.model.Module> m) {
        java.util.EnumSet<com.hms.desktop.model.Module> set = java.util.EnumSet.noneOf(com.hms.desktop.model.Module.class);
        set.addAll(m);
        modules.put(b, set);
        if (businesses.contains(b) && !flagged) save();
        modulesChanged.set(modulesChanged.get() + 1);
    }

    /** Rooms on each floor, per hotel ("Kati 1: 10, Kati 2: 5"). */
    private final java.util.Map<Business, int[]> floorPlans = new java.util.HashMap<>();

    /** Rooms on each floor; a hotel saved before this existed has the same number on every floor. */
    public int[] floorPlan(Business b) {
        int[] p = floorPlans.get(b);
        if (p == null && flagged && System.getProperty("hms.floors") != null)
            p = java.util.Arrays.stream(System.getProperty("hms.floors").split(",")).mapToInt(x -> Integer.parseInt(x.trim())).toArray();
        if (p != null) return p.clone();
        int[] same = new int[Math.max(1, b.floors())];
        java.util.Arrays.fill(same, Math.max(1, b.units()));
        return same;
    }

    /** For a hotel about to be added: kept here, saved by add(). */
    public void presetFloorPlan(Business b, int[] plan) {
        floorPlans.put(b, plan.clone());
    }

    /** Services the owner added by name, per business. */
    private final java.util.Map<Business, java.util.List<com.hms.desktop.model.Service>> services = new java.util.HashMap<>();
    private final javafx.beans.property.StringProperty openService = new javafx.beans.property.SimpleStringProperty("");

    public java.util.List<com.hms.desktop.model.Service> services(Business b) {
        java.util.List<com.hms.desktop.model.Service> l = services.get(b);
        if (l == null && flagged && System.getProperty("hms.services") != null) {
            l = new java.util.ArrayList<>();
            for (String x : System.getProperty("hms.services").split(",")) {
                String[] p = x.split(":");
                l.add(new com.hms.desktop.model.Service(p[0], p.length > 1 ? Integer.parseInt(p[1]) : 0));
            }
            services.put(b, l);
        }
        return l == null ? java.util.List.of() : java.util.List.copyOf(l);
    }

    /** Stores the services; {@code quiet} for a business not added yet (add() saves). */
    public void setServices(Business b, java.util.List<com.hms.desktop.model.Service> l, boolean quiet) {
        services.put(b, new java.util.ArrayList<>(l));
        if (quiet) return;
        if (businesses.contains(b) && !flagged) save();
        modulesChanged.set(modulesChanged.get() + 1);
    }

    /** The name of the service whose page is open. */
    public javafx.beans.property.StringProperty openServiceProperty() {
        return openService;
    }

    /** For a business that is about to be added: no save and no reload yet (add() saves). */
    public void presetModules(Business b, java.util.Set<com.hms.desktop.model.Module> m) {
        java.util.EnumSet<com.hms.desktop.model.Module> set = java.util.EnumSet.noneOf(com.hms.desktop.model.Module.class);
        set.addAll(m);
        modules.put(b, set);
    }

    public javafx.beans.property.IntegerProperty modulesChangedProperty() {
        return modulesChanged;
    }

    /** True when the open business shows this page: it is always on, or its module is on. */
    public boolean isOn(com.hms.desktop.model.Section s) {
        Business b = current.get();
        com.hms.desktop.model.Module m = com.hms.desktop.model.Module.owning(s);
        return b == null || m == null || !com.hms.desktop.model.Module.of(b.type()).contains(m) || modules(b).contains(m);
    }

    /** "Fillo këtu" on Kreu: which of the first three steps the user has opened, per business. */
    private final java.util.Set<String> marks = new java.util.HashSet<>();

    private boolean mark(String key) {
        return marks.contains(key) || (!flagged && prefs.getBoolean(key, false));
    }

    private void setMark(String key) {
        marks.add(key);
        if (!flagged) prefs.putBoolean(key, true);
    }

    public boolean stepDone(Business b, int i) {
        return mark("step:" + b.name() + ":" + i);
    }

    public void markStep(Business b, int i) {
        setMark("step:" + b.name() + ":" + i);
    }

    public boolean startHidden(Business b) {
        return mark("start-hidden:" + b.name());
    }

    public void hideStart(Business b) {
        setMark("start-hidden:" + b.name());
    }

    /** What the owner set up after adding the business (stock, contact, fixed costs); null when skipped. */
    private final java.util.Map<Business, com.hms.desktop.model.Setup> setups = new java.util.HashMap<>();

    public com.hms.desktop.model.Setup setup(Business b) {
        com.hms.desktop.model.Setup s = setups.get(b);
        if (s == null && !flagged) {
            String raw = prefs.get("setup:" + b.name(), null);
            if (raw != null) { s = com.hms.desktop.model.Setup.decode(raw); setups.put(b, s); }
        }
        if (s == null && flagged && Boolean.getBoolean("hms.setupdemo")) { s = demoSetup(b); setups.put(b, s); }
        return s;
    }

    /** For a business about to be added; saved with it by add(). */
    public void presetSetup(Business b, com.hms.desktop.model.Setup s) {
        if (s == null || s.isEmpty()) setups.remove(b); else setups.put(b, s.copy());
    }

    /** "Konfigurimi" from the business menu: keep the new setup and reload the pages that use it. */
    public void saveSetup(Business b, com.hms.desktop.model.Setup s) {
        if (s == null || s.isEmpty()) setups.put(b, new com.hms.desktop.model.Setup()); else setups.put(b, s.copy());
        if (!flagged) {
            if (s == null || s.isEmpty()) prefs.remove("setup:" + b.name());
            else prefs.put("setup:" + b.name(), s.encode());
        }
        modulesChanged.set(modulesChanged.get() + 1);
    }

    /** Check runs only ({@code -Dhms.setupdemo=true}): what a user might type, to see the pages with it. */
    private static com.hms.desktop.model.Setup demoSetup(Business b) {
        com.hms.desktop.model.Setup s = new com.hms.desktop.model.Setup();
        s.stock.add(new com.hms.desktop.model.Setup.Stock("Peshqirë banje", "Tekstile", "copë", 120, 60, 900));
        s.stock.add(new com.hms.desktop.model.Setup.Stock("Shampo 30 ml", "Higjienë", "copë", 40, 100, -1));
        s.stock.add(new com.hms.desktop.model.Setup.Stock("Kafe në kokrra", "Mëngjesi", "kg", 8, -1, 2200));
        s.channels.add(new com.hms.desktop.model.Setup.Channel("WhatsApp", "+355 69 400 1200"));
        s.channels.add(new com.hms.desktop.model.Setup.Channel("Email", "info@hotelvjosa.al"));
        s.replies.add("Mirë se vini! Dhoma do jetë gati në 14:00.");
        s.replies.add("Faleminderit për mesazhin, ju shkruajmë së shpejti.");
        s.costs.add(new com.hms.desktop.model.Setup.Cost("Qiraja", 150_000));
        s.costs.add(new com.hms.desktop.model.Setup.Cost("Rrogat", 640_000));
        s.costs.add(new com.hms.desktop.model.Setup.Cost("Energjia", 90_000));
        return s;
    }

    public void showStart(Business b) {
        String k = "start-hidden:" + b.name();
        marks.remove(k);
        if (!flagged) prefs.remove(k);
    }

    public void add(Business b) {
        if (!flagged && setups.containsKey(b)) prefs.put("setup:" + b.name(), setups.get(b).encode());
        businesses.add(b);
        current.set(b);
    }

    public void remove(Business b) {
        if (!flagged) prefs.remove("setup:" + b.name());
        setups.remove(b);
        int i = businesses.indexOf(b);
        businesses.remove(b);
        if (current.get() == b) current.set(businesses.isEmpty() ? null : businesses.get(Math.max(0, i - 1)));
    }

    private List<Business> load() {
        String raw = prefs.get(BUSINESSES, null);
        if (raw == null) return new ArrayList<>();
        List<Business> out = new ArrayList<>();
        for (String line : raw.split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length < 3) continue;
            try {
                VenueType t = VenueType.valueOf(p[1]);
                Business d = Business.blank(t);
                Business b = new Business(p[0], t, p[2], at(p, 3), at(p, 4), num(p, 5, d.floors()), num(p, 6, d.units()), num(p, 7, d.outside()), at(p, 8));
                out.add(b);
                if (!at(p, 9).isBlank()) {
                    java.util.EnumSet<com.hms.desktop.model.Module> m = java.util.EnumSet.noneOf(com.hms.desktop.model.Module.class);
                    for (String n : at(p, 9).split(",")) {
                        try { if (!n.equals("-")) m.add(com.hms.desktop.model.Module.valueOf(n)); } catch (IllegalArgumentException ignored) { }
                    }
                    modules.put(b, m);
                }
                if (!at(p, 11).isBlank()) {
                    try {
                        floorPlans.put(b, java.util.Arrays.stream(at(p, 11).split(",")).mapToInt(x -> Integer.parseInt(x.trim())).toArray());
                    } catch (NumberFormatException ignored) { }
                }
                if (!at(p, 10).isBlank()) {
                    java.util.List<com.hms.desktop.model.Service> l = new java.util.ArrayList<>();
                    for (String x : at(p, 10).split(";")) {
                        int c = x.lastIndexOf('~');
                        if (c > 0) l.add(new com.hms.desktop.model.Service(x.substring(0, c), num(new String[]{x.substring(c + 1)}, 0, 0)));
                    }
                    services.put(b, l);
                }
            } catch (IllegalArgumentException ignored) {
                // a type removed in a later version: skip it
            }
        }
        return out;
    }

    private void save() {
        StringBuilder sb = new StringBuilder();
        for (Business b : businesses) {
            sb.append(clean(b.name())).append('\t').append(b.type().name()).append('\t').append(clean(b.city()))
                    .append('\t').append(clean(b.phone())).append('\t').append(clean(b.address()))
                    .append('\t').append(b.floors()).append('\t').append(b.units()).append('\t').append(b.outside()).append('\t').append(clean(b.kind()))
                    .append('\t').append(modules.containsKey(b) ? (modules.get(b).isEmpty() ? "-"
                            : String.join(",", modules.get(b).stream().map(Enum::name).toList())) : "")
                    .append('\t').append(String.join(";", services.getOrDefault(b, java.util.List.of()).stream()
                            .map(x -> clean(x.name()).replace(";", ",").replace("~", "-") + "~" + x.places()).toList()))
                    .append('\t').append(floorPlans.containsKey(b)
                            ? String.join(",", java.util.Arrays.stream(floorPlans.get(b)).mapToObj(String::valueOf).toList()) : "")
                    .append('\n');
        }
        prefs.put(BUSINESSES, sb.toString());
    }

    private static String at(String[] p, int i) {
        return i < p.length ? p[i] : "";
    }

    private static int num(String[] p, int i, int fallback) {
        try {
            return i < p.length ? Integer.parseInt(p[i].trim()) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').trim();
    }

    /** Three example businesses, only for screenshot runs ({@code -Dhms.venue=...}). */
    private static List<Business> samples() {
        return List.of(new Business("Hotel Vjosa", VenueType.HOTEL, "Vlorë", "+355 69 400 1200", "Rruga Lungomare", 4, 14, 0),
                new Business("Restorant Deti", VenueType.RESTAURANT, "Durrës", "+355 68 300 4500", "Shëtitorja e plazhit", 1, 14, 8),
                new Business("Kafe Agimi", VenueType.CAFE_BAR, "Shkodër", "+355 67 220 3300", "Pedonalja", 1, 12, 8),
                new Business("Berber Arti", VenueType.SERVICE, "Tiranë", "+355 69 510 2200", "Rruga e Durrësit", 1, 4, 0, "Berber"));
    }
}
