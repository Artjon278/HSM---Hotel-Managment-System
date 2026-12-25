package com.hms.desktop.ui;

import com.hms.desktop.data.DashboardService;
import com.hms.desktop.data.Workspace;
import com.hms.desktop.model.Business;
import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.pages.PageSpec;
import com.hms.desktop.ui.pages.Pages;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * The app shell: sidebar on the left, and on the right the header over the open page.
 * Clicking a section opens its page; switching business or role reloads the menu and data.
 * With no business yet it shows the welcome screen instead.
 * Start-up flags: {@code -Dhms.page=ROOMS} (a Section name), {@code -Dhms.scroll=0.6}
 * (scrolls the page after it opens, for screenshots), and those in {@link Workspace}.
 */
public final class DashboardView extends BorderPane {

    private final DashboardService service;
    private final Workspace ws = Workspace.get();
    private final Sidebar sidebar = new Sidebar("Artjon");
    private final HeaderBar header = new HeaderBar();
    private final VBox page = new VBox(24);
    private final ScrollPane scroll = new ScrollPane(page);
    private final ReadOnlyStringWrapper title = new ReadOnlyStringWrapper("Kreu");
    private Dashboard data;
    /** True right after a page opens: keep it at the top while it settles, until the user scrolls. */
    private boolean pinTop;
    private boolean firstOpen = true;
    private PageSpec spec;
    /** "G" was pressed at this time: the next letter opens a page. */
    private long gAt;
    private final java.util.Map<Character, Section> goKeys = new java.util.LinkedHashMap<>();
    private final javafx.event.EventHandler<KeyEvent> onKey = this::key;
    private final javafx.event.EventHandler<KeyEvent> onTyped = this::typed;

    public DashboardView(DashboardService service) {
        this.service = service;
        getStyleClass().add("app");

        page.setPadding(new Insets(24, 28, 40, 8));
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        // a new page grows while it lays out (tile grids, charts) and focus can pull the view down
        page.heightProperty().addListener((o, a, h) -> { if (pinTop) scroll.setVvalue(0); });
        scroll.vvalueProperty().addListener((o, a, v) -> { if (pinTop && v.doubleValue() != 0) scroll.setVvalue(0); });
        scroll.addEventFilter(ScrollEvent.SCROLL, e -> pinTop = false);
        scroll.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> pinTop = false);
        scroll.addEventFilter(KeyEvent.KEY_PRESSED, e -> pinTop = false);
        BorderPane.setMargin(sidebar, new Insets(20));

        String start = System.getProperty("hms.page");
        if (start != null) {
            try {
                sidebar.sectionProperty().set(Section.valueOf(start.trim().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                // unknown name: stay on Kreu
            }
        }
        sidebar.sectionProperty().addListener((o, a, s) -> open(s));
        sidebar.setOnReopen(() -> open(Section.SERVICE));
        String svc = System.getProperty("hms.service");   // check flag: open this service's page
        if (svc != null) { ws.openServiceProperty().set(svc); sidebar.sectionProperty().set(Section.SERVICE); }
        header.onGo(s -> {
            if (sidebar.sectionProperty().get() == s) open(s); else sidebar.sectionProperty().set(s);
        });
        sceneProperty().addListener((o, a, b) -> {
            if (a != null) { a.removeEventFilter(KeyEvent.KEY_PRESSED, onKey); a.removeEventFilter(KeyEvent.KEY_TYPED, onTyped); }
            if (b != null) { b.addEventFilter(KeyEvent.KEY_PRESSED, onKey); b.addEventFilter(KeyEvent.KEY_TYPED, onTyped); }
        });
        ws.currentProperty().addListener((o, a, b) -> load());
        ws.roleProperty().addListener((o, a, r) -> load());
        ws.modulesChangedProperty().addListener((o, a, b) -> load());
        load();
    }

    /** "Kreu", "Dhomat"…, for the window title. */
    public ReadOnlyStringProperty titleProperty() {
        return title.getReadOnlyProperty();
    }

    private void load() {
        Business b = ws.currentProperty().get();
        if (b == null) {
            data = null;
            setLeft(null);
            setCenter(new WelcomeView());
            title.set("Mirë se erdhe");
            return;
        }
        setLeft(sidebar);
        setCenter(scroll);
        data = service.load(b.type()).named(b.fullName());
        sidebar.show(b, data.nav());
        assignGoKeys();
        open(sidebar.sectionProperty().get());
    }

    private void open(Section s) {
        if (data == null) return;
        if (!ws.isOn(s)) {
            // a link to a page whose module is off: say so, and stay where we are
            com.hms.desktop.model.Module m = com.hms.desktop.model.Module.owning(s);
            com.hms.desktop.ui.kit.Kit.toast(this, m.label() + " është e fikur për këtë biznes. E ndez te menyja e biznesit, \u201cModulet\u201d.");
            Section back = spec == null ? Section.HOME : java.util.Arrays.stream(Section.values())
                    .filter(x -> x.label().equals(spec.title())).findFirst().orElse(Section.HOME);
            if (sidebar.sectionProperty().get() != back) sidebar.sectionProperty().set(back);
            return;
        }
        com.hms.desktop.ui.kit.Kit.pageOpened(ws.currentProperty().get().name() + "/" + s.name());
        spec = Pages.create(s, data, sidebar.sectionProperty()::set);
        header.show(spec);
        page.getChildren().setAll(header, spec.view());
        title.set(spec.title());
        pinTop = true;
        scroll.setVvalue(0);
        PauseTransition settle = new PauseTransition(Duration.millis(800));
        settle.setOnFinished(e -> {
            pinTop = false;
            String to = System.getProperty("hms.scroll");
            if (firstOpen && to != null) scroll.setVvalue(Double.parseDouble(to));
            // check flags: open the bell, or open the n-th titled section large
            if (firstOpen && Boolean.getBoolean("hms.notes")) header.openNotes();
            String pal = System.getProperty("hms.cmdk");
            if (firstOpen && pal != null) openPalette(pal);
            if (firstOpen && Boolean.getBoolean("hms.sheet")) showShortcuts();
            if (firstOpen && Boolean.getBoolean("hms.setupedit")) javafx.application.Platform.runLater(() -> SetupPanel.edit(this, ws.currentProperty().get()));
            if (firstOpen && Boolean.getBoolean("hms.modules")) javafx.application.Platform.runLater(() -> ModulePicker.edit(this, ws.currentProperty().get()));
            String script = System.getProperty("hms.script");
            if (firstOpen && script != null) CheckScript.run(script, page);
            Integer n = Integer.getInteger("hms.expand");
            if (firstOpen && n != null) {
                var cards = page.lookupAll(".card").stream()
                        .filter(c -> c.lookup(".card-title") != null && c instanceof javafx.scene.layout.Region).toList();
                if (n < cards.size()) Focus.expand((javafx.scene.layout.Region) cards.get(n));
            }
            firstOpen = false;
        });
        settle.play();
    }

    // ---------- keyboard ----------

    private java.util.Set<Section> openSections() {
        java.util.Set<Section> set = java.util.EnumSet.noneOf(Section.class);
        if (data != null) data.nav().forEach(n -> { if (n.section().visibleTo(ws.role()) && ws.isOn(n.section())) set.add(n.section()); });
        return set;
    }

    /** G then a letter: the first letter of the page's name, or the next free one. */
    private void assignGoKeys() {
        goKeys.clear();
        java.util.Map<Section, String> prefer = java.util.Map.of(Section.HOME, "H", Section.RESERVATIONS, "R", Section.ROOMS, "D",
                Section.CALENDAR, "K", Section.KITCHEN, "K", Section.HOUSEKEEPING, "P", Section.REGISTER, "A", Section.ORDERS, "O");
        for (Section s : openSections()) {
            String want = prefer.getOrDefault(s, "") + s.label().toUpperCase(com.hms.desktop.ui.kit.Kit.SQ).replaceAll("[^A-Z]", "");
            for (char c : want.toCharArray()) if (!goKeys.containsKey(c)) { goKeys.put(c, s); break; }
        }
    }

    private String goKeyOf(Section s) {
        return goKeys.entrySet().stream().filter(e -> e.getValue() == s).map(e -> "G " + e.getKey()).findFirst().orElse(null);
    }

    private void go(Section s) {
        if (sidebar.sectionProperty().get() == s) open(s); else sidebar.sectionProperty().set(s);
    }

    private boolean busy() {
        return Palette.isOpen() || Focus.isOpen() || Notifications.isOpen() || data == null;
    }

    private boolean typing(KeyEvent e) {
        return getScene() != null && getScene().getFocusOwner() instanceof javafx.scene.control.TextInputControl;
    }

    private void key(KeyEvent e) {
        if (e.getCode() == javafx.scene.input.KeyCode.K && e.isShortcutDown()) {
            if (Palette.isOpen()) Palette.close(); else if (data != null) openPalette("");
            e.consume();
            return;
        }
        if (busy() || typing(e) || e.isShortcutDown() || e.isAltDown() || e.isMetaDown()) return;
        String code = e.getCode().name();
        if (System.currentTimeMillis() - gAt < 1500 && code.length() == 1) {
            gAt = 0;
            Section s = goKeys.get(code.charAt(0));
            if (s != null) go(s);
            e.consume();
            return;
        }
        if (code.equals("G")) { gAt = System.currentTimeMillis(); e.consume(); return; }
        if (code.equals("N") && spec != null && spec.primaryAction() != null) { header.firePrimary(); e.consume(); return; }
        Runnable own = spec == null ? null : spec.keys().get(code);
        if (own != null) { own.run(); e.consume(); }
    }

    private void typed(KeyEvent e) {
        if (busy() || typing(e)) return;
        if ("/".equals(e.getCharacter())) { if (header.focusSearch()) e.consume(); }
        else if ("?".equals(e.getCharacter())) { showShortcuts(); e.consume(); }
    }

    private void openPalette(String start) {
        java.util.List<Palette.Item> fixed = new java.util.ArrayList<>();
        if (spec != null && spec.primaryAction() != null)
            fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.PLUS, spec.primaryAction(), "Veprimi kryesor i kësaj faqeje", "N", header::firePrimary));
        boolean dark = com.hms.desktop.theme.Theme.get().isDark();
        fixed.add(new Palette.Item("Veprime", dark ? com.hms.desktop.model.Icon.SUN : com.hms.desktop.model.Icon.MOON,
                dark ? "Pamja e çelët" : "Pamja e errët", "Ndrysho ngjyrat e app-it", null,
                () -> com.hms.desktop.theme.Theme.get().darkProperty().set(!dark)));
        boolean motion = com.hms.desktop.ui.kit.Kit.motion();
        fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.PLAY, motion ? "Pa lëvizje" : "Me lëvizje",
                motion ? "Ndalo animacionet kur ndryshon gjendja" : "Kthe animacionet", null,
                () -> com.hms.desktop.ui.kit.Kit.motionProperty().set(!motion)));
        fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.BUILDING, "Shto biznes", "Një biznes tjetër në të njëjtin app", null,
                () -> BusinessForm.ask(this).ifPresent(ws::add)));
        if (ws.role() == com.hms.desktop.model.Role.OWNER) {
            fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.FILTER, "Modulet e biznesit", "Ndiz ose fik faqet që përdor", null,
                    () -> ModulePicker.edit(this, ws.currentProperty().get())));
            fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.EDIT, "Konfigurimi", "Stoku, kontakti me klientët dhe kostot", null,
                    () -> SetupPanel.edit(this, ws.currentProperty().get())));
        }
        fixed.add(new Palette.Item("Veprime", com.hms.desktop.model.Icon.SEARCH, "Shkurtesat e tastierës", "Lista e plotë", "?", this::showShortcuts));
        for (Section s : openSections())
            fixed.add(new Palette.Item("Faqet", s.icon(), s.label(), null, goKeyOf(s), () -> go(s)));
        java.util.Set<Section> open = openSections();
        Palette.open(fixed, q -> com.hms.desktop.ui.pages.Finder.find(data.type(), open, q).stream()
                .map(h -> new Palette.Item(h.group(), h.icon(), h.title(), h.sub(), null, () -> {
                    go(h.section());
                    header.searchFor(h.query());
                })).toList(), start);
    }

    private void showShortcuts() {
        java.util.List<String[]> rows = new java.util.ArrayList<>(java.util.List.of(
                new String[]{"Ctrl K", "Kërko ose bëj diçka, nga çdo faqe"},
                new String[]{"N", "Veprimi kryesor i faqes" + (spec != null && spec.primaryAction() != null ? " (" + spec.primaryAction() + ")" : "")},
                new String[]{"/", "Kërkimi i faqes"},
                new String[]{"Esc", "Mbyll dritaren e hapur"}));
        if (spec != null && spec.keys().containsKey("LEFT")) rows.add(new String[]{"← →", "Java e kaluar / tjetër"});
        if (spec != null && spec.keys().containsKey("T")) rows.add(new String[]{"T", "Kthehu te sot"});
        if (spec != null && spec.keys().containsKey("DIGIT1")) rows.add(new String[]{"1 … 9", "Kalo porosinë e n-të te hapi tjetër"});
        rows.add(new String[]{"?", "Kjo listë"});
        java.util.List<String[]> pages = new java.util.ArrayList<>();
        for (var en : goKeys.entrySet()) pages.add(new String[]{"G " + en.getKey(), en.getValue().label()});
        Focus.show(Palette.sheet(rows, pages));
    }
}
