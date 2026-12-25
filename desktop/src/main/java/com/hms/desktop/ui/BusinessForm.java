package com.hms.desktop.ui;

import com.hms.desktop.model.Business;
import com.hms.desktop.model.BusinessKind;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Module;
import com.hms.desktop.model.Section;
import com.hms.desktop.data.Workspace;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.kit.Kit;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Adding a business in two steps. First the user picks what they run from about twenty kinds in three
 * groups (or names their own),
 * then gives its details: name, town, phone, address, and its size, with a live picture of the
 * rooms or tables that grows as they change the numbers. Used by the welcome screen and the
 * "Shto biznes" dialog.
 */
public final class BusinessForm extends StackPane {

    private final Consumer<Business> onDone;
    private final Runnable onCancel;
    private final TextField name = input("");
    private final TextField city = input("p.sh. Sarandë");
    private final TextField phone = input("p.sh. +355 69 123 4567");
    private final TextField address = input("p.sh. Rruga Butrinti 12");
    private final IntegerProperty floors = new SimpleIntegerProperty();
    private final IntegerProperty units = new SimpleIntegerProperty();
    private final IntegerProperty outside = new SimpleIntegerProperty();
    private final TextField customKind = input("p.sh. Kamping, Furrë buke, Catering");
    private final TextField search = input("Kërko llojin, p.sh. piceri");
    private BusinessKind kind;
    private VenueType type;
    private VenueType otherWorks = VenueType.RESTAURANT;
    private java.util.EnumSet<Module> modules;
    private VenueType modulesFor;
    private java.util.List<com.hms.desktop.model.Service> extra = new java.util.ArrayList<>();
    private String mainService;
    /** Rooms on each floor, one entry per floor; follows {@code floors}. */
    private final java.util.List<IntegerProperty> perFloor = new java.util.ArrayList<>();
    private Runnable onPlanChange = () -> {};
    /** What the user sets up in step 4; kept while they go back and forth. */
    private com.hms.desktop.model.Setup setup = new com.hms.desktop.model.Setup();

    /** {@code onCancel} null: no way back out (the welcome screen). */
    public BusinessForm(Consumer<Business> onDone, Runnable onCancel) {
        this.onDone = onDone;
        this.onCancel = onCancel;
        getStyleClass().add("business-form");
        showKinds();
    }

    /** Goes straight to the details (used by the -Dhms.kind check flag): a kind or a type name. */
    public void choose(String name) {
        String n = name.trim().toUpperCase();
        for (BusinessKind k : BusinessKind.values()) if (k.name().equals(n)) { showDetails(k); return; }
        showDetails(BusinessKind.of(VenueType.valueOf(n)).get(0));
    }

    // ---------- step 1: what kind ----------

    private void showKinds() {
        Label title = label("Çfarë biznesi do shtosh?", "form-step-title");
        Label sub = label("Zgjidh llojin. Nëse nuk e gjen, zgjidh \u201cTjetër\u201d dhe shkruaje vetë.", "muted");
        sub.setWrapText(true);

        search.getStyleClass().add("kind-search");
        HBox searchBox = new HBox(8, Icons.of(Icon.SEARCH, 16), search);
        HBox.setHgrow(search, Priority.ALWAYS);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("kind-search-box");

        VBox groups = new VBox(18);
        groups.getStyleClass().add("kind-groups");
        Label none = label("Asnjë lloj me këtë emër. Zgjidh \u201cTjetër\u201d poshtë dhe shkruaje vetë.", "muted");
        none.setWrapText(true);
        Runnable filter = () -> {
            String q = norm(search.getText());
            groups.getChildren().clear();
            for (VenueType t : VenueType.values()) {
                GridPane tiles = new GridPane();
                tiles.setHgap(10);
                tiles.setVgap(10);
                for (int c = 0; c < 4; c++) {
                    ColumnConstraints cc = new ColumnConstraints();
                    cc.setPercentWidth(25);
                    tiles.getColumnConstraints().add(cc);
                }
                int i = 0;
                for (BusinessKind k : BusinessKind.of(t))
                    if (q.isEmpty() || norm(k.label()).contains(q)) { tiles.add(kindTile(k), i % 4, i / 4); i++; }
                if (tiles.getChildren().isEmpty()) continue;
                Label head = label(BusinessKind.group(t), "kind-group");
                Label gets = label(BusinessKind.gets(t), "muted-small");
                HBox top = new HBox(10, head, gets);
                top.setAlignment(Pos.BASELINE_LEFT);
                groups.getChildren().add(new VBox(10, top, tiles));
            }
            if (groups.getChildren().isEmpty()) groups.getChildren().add(none);
            groups.getChildren().add(otherCard());
        };
        search.textProperty().addListener((o, a, b) -> filter.run());
        filter.run();

        ScrollPane scroll = new ScrollPane(groups);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("kind-scroll");
        scroll.setPrefViewportHeight(440);
        scroll.setMaxHeight(470);

        VBox step = new VBox(14, steps(1), new VBox(4, title, sub), searchBox, scroll);
        if (onCancel != null) {
            Button cancel = Kit.button("Anulo", null, "ghost-button");
            cancel.setOnAction(e -> onCancel.run());
            HBox foot = new HBox(cancel);
            foot.setAlignment(Pos.CENTER_RIGHT);
            step.getChildren().add(foot);
        }
        swap(step, -1);
        javafx.application.Platform.runLater(search::requestFocus);
    }

    /** One kind: its picture and its name. */
    private Node kindTile(BusinessKind k) {
        Label pic = new Label(null, Icons.of(k.icon(), 20));
        pic.getStyleClass().add("kind-icon");
        pic.setMinSize(38, 38);
        pic.setMaxSize(38, 38);
        pic.setAlignment(Pos.CENTER);
        Label n = label(k.label(), "kind-tile-name");
        n.setWrapText(true);
        n.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        VBox box = new VBox(7, pic, n);
        box.setAlignment(Pos.CENTER);
        Button b = new Button(null, box);
        b.getStyleClass().add("kind-tile");
        if (k == kind) b.getStyleClass().add("kind-last");
        b.setMinHeight(84);
        b.setPrefHeight(84);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAccessibleText(k.label());
        b.setOnAction(e -> showDetails(k));
        return b;
    }

    /** The way out of the list: a kind the user names. */
    private Node otherCard() {
        Label pic = new Label(null, Icons.of(Icon.EDIT, 18));
        pic.getStyleClass().add("kind-icon");
        pic.setMinSize(38, 38);
        pic.setAlignment(Pos.CENTER);
        VBox text = new VBox(2, label("Tjetër", "kind-title"), label("Shkruaj vetë llojin dhe zgjidh si punon", "muted-small"));
        HBox row = new HBox(12, pic, text, hgrow(), Icons.of(Icon.CHEVRON_RIGHT, 16));
        row.setAlignment(Pos.CENTER_LEFT);
        Button b = new Button(null, row);
        b.getStyleClass().addAll("kind-card", "kind-other");
        if (kind == BusinessKind.OTHER) b.getStyleClass().add("kind-last");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAccessibleText("Tjetër: shkruaj vetë llojin");
        b.setOnAction(e -> showDetails(BusinessKind.OTHER));
        return b;
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase().replace('ë', 'e').replace('ç', 'c');
    }

    // ---------- step 2: the details ----------

    private void showDetails(BusinessKind k) {
        VenueType t = k == BusinessKind.OTHER ? otherWorks : k.works();
        boolean changed = kind != k || type != t;
        kind = k;
        type = t;
        if (changed) {
            int[] d = k == BusinessKind.OTHER ? defaults(t) : new int[]{k.floors(), k.units(), k.outside()};
            perFloor.clear();
            floors.set(d[0]);
            units.set(d[1]);
            outside.set(d[2]);
            fitFloors();
            for (IntegerProperty p : perFloor) p.set(d[1]);
            name.setPromptText(k.example());
        }

        Label chosenIcon = new Label(null, Icons.of(k == BusinessKind.OTHER ? Icon.EDIT : k.icon(), 18));
        chosenIcon.getStyleClass().add("kind-icon-small");
        chosenIcon.setMinSize(34, 34);
        chosenIcon.setAlignment(Pos.CENTER);
        Button change = Kit.button("Ndrysho llojin", null, "link-button");
        change.setOnAction(e -> showKinds());
        VBox chosenText = new VBox(1, label(k.label(), "kind-title"), label(BusinessKind.gets(t), "muted-small"));
        HBox chosen = new HBox(10, chosenIcon, chosenText, hgrow(), change);
        chosen.setAlignment(Pos.CENTER_LEFT);
        chosen.getStyleClass().add("kind-chosen");

        GridPane info = new GridPane();
        info.setHgap(12);
        info.setVgap(12);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        info.getColumnConstraints().addAll(half, half);
        info.add(field("Emri i biznesit *", name), 0, 0, 2, 1);
        info.add(field("Qyteti", city), 0, 1);
        info.add(field("Telefoni", phone), 1, 1);
        info.add(field("Adresa", address), 0, 2, 2, 1);

        StackPane previewBox = new StackPane();
        previewBox.getStyleClass().add("size-preview");
        previewBox.setMinHeight(130);
        Label total = label("", "size-total");
        Runnable redraw = () -> {
            previewBox.getChildren().setAll(t == VenueType.HOTEL ? roomsPicture() : t == VenueType.SERVICE ? placesPicture() : tablesPicture());
            total.setText(t == VenueType.HOTEL
                    ? rooms() + " dhoma gjithsej në " + floors.get() + (floors.get() == 1 ? " kat" : " kate")
                    : t == VenueType.SERVICE ? (units.get() == 1 ? "1 vend" : units.get() + " vende")
                    : units.get() + outside.get() + " tavolina gjithsej");
        };
        Node steppers = t == VenueType.HOTEL
                ? floorsBlock()
                : t == VenueType.SERVICE ? placesBlock()
                : new HBox(12, stepper("Tavolina brenda", units, 1, 40), stepper("Tavolina jashtë", outside, 0, 40));
        onPlanChange = redraw;
        VBox size = new VBox(10, label(t == VenueType.HOTEL ? "Sa i madh është?" : t == VenueType.SERVICE ? "Sa vende ke?" : "Sa tavolina ke?", "form-label"), steppers);
        floors.addListener((o, a, b) -> redraw.run());
        units.addListener((o, a, b) -> redraw.run());
        outside.addListener((o, a, b) -> redraw.run());
        redraw.run();
        HBox totalRow = new HBox(8, total, hgrow(), label("Mund ta ndryshosh më vonë", "muted-small"));
        totalRow.setAlignment(Pos.CENTER_LEFT);
        size.getChildren().addAll(previewBox, totalRow);

        Button back = Kit.button("Kthehu", Icon.CHEVRON_LEFT, "ghost-button");
        back.setOnAction(e -> showKinds());
        Button add = Kit.button("Vazhdo", Icon.CHEVRON_RIGHT, "primary-button");
        add.setDefaultButton(true);
        if (k == BusinessKind.OTHER)
            add.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                    () -> name.getText().isBlank() || customKind.getText().isBlank(), name.textProperty(), customKind.textProperty()));
        else add.disableProperty().bind(name.textProperty().map(String::isBlank));
        add.setOnAction(e -> result().ifPresent(this::showHow));
        HBox foot = new HBox(10, back, hgrow(), add);
        foot.setAlignment(Pos.CENTER_LEFT);
        if (onCancel != null) {
            Button cancel = Kit.button("Anulo", null, "ghost-button");
            cancel.setOnAction(e -> onCancel.run());
            foot.getChildren().add(2, cancel);
        }

        VBox step = new VBox(16, steps(2), chosen);
        if (k == BusinessKind.OTHER) step.getChildren().add(otherBlock());
        step.getChildren().addAll(info, size, foot);
        swap(step, 1);
        javafx.application.Platform.runLater(k == BusinessKind.OTHER ? customKind::requestFocus : name::requestFocus);
    }

    // ---------- step 3: how it works ----------

    /** Goes straight to step 3 or 4 (used by the -Dhms.step check flag). */
    public void jump(int step) {
        if (name.getText().isBlank()) name.setText(kind == null ? "Hotel Drita" : kind.example().replace("p.sh. ", ""));
        if (city.getText().isBlank()) city.setText("Sarandë");
        result().ifPresent(b -> {
            showHow(b);
            if (step == 4) showSetup(b, Integer.getInteger("hms.setuptab", 0));
            if (step >= 5) showReady(b);
        });
    }

    private void showHow(Business b) {
        if (type == VenueType.SERVICE) {
            // the business's own service is its main page: named after the kind, with the places given
            if (mainService != null) extra.removeIf(x -> x.name().equals(mainService));
            mainService = b.kind();
            extra.removeIf(x -> x.name().equalsIgnoreCase(b.kind()));
            extra.add(0, new com.hms.desktop.model.Service(b.kind(), b.units()));
        } else if (mainService != null) {
            extra.removeIf(x -> x.name().equals(mainService));
            mainService = null;
        }
        if (modules == null || modulesFor != type) {
            modules = Module.suggested(kind, type);
            modulesFor = type;
        }
        Label title = label("Si punon " + b.name() + "?", "form-step-title");
        Label sub = label("Ndiz vetëm ato që përdor. Menyja do tregojë vetëm këto, dhe mund t'i ndryshosh kur të duash.", "muted");
        sub.setWrapText(true);
        ModulePicker picker = new ModulePicker(type, modules, Module.suggested(kind, type), extra);
        ScrollPane scroll = new ScrollPane(picker);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("kind-scroll");
        scroll.setPrefViewportHeight(330);

        Button back = Kit.button("Kthehu", Icon.CHEVRON_LEFT, "ghost-button");
        back.setOnAction(e -> { modules = picker.selected(); extra = new java.util.ArrayList<>(picker.services()); showDetails(kind); });
        Button go = Kit.button("Vazhdo", Icon.CHEVRON_RIGHT, "primary-button");
        go.setDefaultButton(true);
        go.setOnAction(e -> { modules = picker.selected(); extra = new java.util.ArrayList<>(picker.services()); showSetup(b, 0); });
        HBox foot = new HBox(10, back, hgrow(), go);
        foot.setAlignment(Pos.CENTER_LEFT);
        VBox step = new VBox(14, steps(3), new VBox(4, title, sub), scroll, foot);
        swap(step, 1);
    }

    // ---------- step 4: set up (stock, contact, fixed costs) ----------

    private void showSetup(Business b, int tab) {
        Label title = label("Konfiguro " + b.name(), "form-step-title");
        Label sub = label("Plotëso tani sa di. Çdo pjesë mund ta lësh për më vonë dhe ta bësh nga faqja e saj.", "muted");
        sub.setWrapText(true);
        SetupPanel panel = new SetupPanel(b, type, modules, setup);
        panel.show(tab);

        Button back = Kit.button("Kthehu", Icon.CHEVRON_LEFT, "ghost-button");
        Button later = Kit.button("Më vonë", null, "ghost-button");
        later.setTooltip(new Tooltip("Kalo te hapi i fundit; çfarë ke shkruar ruhet"));
        Button go = Kit.button("", Icon.CHEVRON_RIGHT, "primary-button");
        go.setDefaultButton(true);
        Runnable label = () -> go.setText(panel.isLast() ? "Krijo biznesin" : "Vazhdo");
        label.run();
        back.setOnAction(e -> {
            if (panel.index() > 0) { panel.show(panel.index() - 1); label.run(); }
            else showHow(b);
        });
        later.setOnAction(e -> showReady(b));
        go.setOnAction(e -> {
            if (panel.isLast()) showReady(b);
            else { panel.show(panel.index() + 1); label.run(); }
        });
        // a tab clicked at the top changes the button too
        panel.getChildren().get(0).addEventHandler(javafx.event.ActionEvent.ACTION, e -> label.run());
        HBox foot = new HBox(10, back, hgrow(), later, go);
        foot.setAlignment(Pos.CENTER_LEFT);
        VBox step = new VBox(14, steps(4), new VBox(4, title, sub), panel, foot);
        swap(step, 1);
    }

    // ---------- step 5: ready ----------

    private void showReady(Business b) {
        Label mark = new Label(null, Icons.of(Icon.CHECK, 26));
        mark.getStyleClass().add("ready-mark");
        mark.setMinSize(56, 56);
        mark.setAlignment(Pos.CENTER);
        Label title = label(b.name() + " është gati", "form-step-title");
        String set = SetupPanel.summary(setup);
        Label sub = label(b.kindAndCity() + " · " + modules.size() + (modules.size() == 1 ? " modul i ndezur" : " module të ndezura")
                + (extra.isEmpty() ? "" : " · " + extra.size() + (extra.size() == 1 ? " shërbim" : " shërbime"))
                + (set.isEmpty() ? "" : "\n" + set), "muted");
        sub.setWrapText(true);
        sub.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        VBox words = new VBox(4, title, sub);
        words.setAlignment(Pos.CENTER);
        VBox head = new VBox(10, mark, words);
        head.setAlignment(Pos.CENTER);
        title.setAlignment(Pos.CENTER);

        VBox list = new VBox(8, label("Tre hapat e parë", "form-label"));
        int i = 1;
        for (String[] f : firstSteps(type, modules)) {
            Label n = label(String.valueOf(i++), "ready-num");
            n.setMinSize(26, 26);
            n.setAlignment(Pos.CENTER);
            HBox row = new HBox(12, n, new VBox(1, label(f[0], "ready-title"), label(f[1], "muted-small")));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("ready-row");
            list.getChildren().add(row);
        }
        Label later = label("Do t'i gjesh edhe te Kreu, te karta \"Fillo këtu\".", "muted-small");

        Button back = Kit.button("Kthehu", Icon.CHEVRON_LEFT, "ghost-button");
        back.setOnAction(e -> showSetup(b, 0));
        Button open = Kit.button("Hap panelin", Icon.CHEVRON_RIGHT, "primary-button");
        open.setDefaultButton(true);
        open.setOnAction(e -> {
            Workspace.get().presetModules(b, modules);
            if (type == VenueType.HOTEL) Workspace.get().presetFloorPlan(b, plan());
            Workspace.get().setServices(b, extra, true);
            // keep only replies with words in them, then save the setup with the business
            setup.replies.removeIf(String::isBlank);
            Workspace.get().presetSetup(b, setup);
            List<String[]> first = firstSteps(type, modules);
            for (int k = 0; k < first.size(); k++) {
                String sec = first.get(k)[2];
                if ((sec.equals(Section.STOCK.name()) && !setup.stock.isEmpty())
                        || (sec.equals(Section.FINANCE.name()) && !setup.costs.isEmpty())) Workspace.get().markStep(b, k);
            }
            onDone.accept(b);
        });
        HBox foot = new HBox(10, back, hgrow(), open);
        foot.setAlignment(Pos.CENTER_LEFT);
        VBox step = new VBox(18, steps(5), head, list, later, foot);
        swap(step, 1);
        if (Kit.motion()) {
            mark.setScaleX(0.6);
            mark.setScaleY(0.6);
            javafx.animation.ScaleTransition pop = new javafx.animation.ScaleTransition(Duration.millis(260), mark);
            pop.setToX(1);
            pop.setToY(1);
            pop.setInterpolator(javafx.animation.Interpolator.SPLINE(0.2, 0.9, 0.3, 1.0));
            pop.play();
        }
    }

    /** The first three things to do: title, page name, section. Skips pages of modules that are off. */
    public static List<String[]> firstSteps(VenueType t, java.util.Set<Module> on) {
        List<String[]> all = switch (t) {
            case SERVICE -> List.of(
                    new String[]{"Shëno shitjen e parë", "Shërbimi", Section.SERVICE.name()},
                    new String[]{"Shto një punonjës", "Stafi", Section.STAFF.name()},
                    new String[]{"Shto produktet në stok", "Stoku", Section.STOCK.name()},
                    new String[]{"Shto shpenzimet e muajit", "Financat", Section.FINANCE.name()});
            case HOTEL -> List.of(
                    new String[]{"Kontrollo dhomat dhe çmimet", "Dhomat", Section.ROOMS.name()},
                    new String[]{"Shto rezervimin e parë", "Rezervimet", Section.RESERVATIONS.name()},
                    new String[]{"Shto një punonjës", "Stafi", Section.STAFF.name()},
                    new String[]{"Shiko javën në kalendar", "Kalendari", Section.CALENDAR.name()},
                    new String[]{"Shto shpenzimet e muajit", "Financat", Section.FINANCE.name()});
            case RESTAURANT -> List.of(
                    new String[]{"Rregullo tavolinat", "Tavolinat", Section.TABLES.name()},
                    new String[]{"Shto pjatat në menu", "Menuja", Section.MENU.name()},
                    new String[]{"Shto një punonjës", "Stafi", Section.STAFF.name()},
                    new String[]{"Shto produktet në stok", "Stoku", Section.STOCK.name()},
                    new String[]{"Shto shpenzimet e muajit", "Financat", Section.FINANCE.name()});
            case CAFE_BAR -> List.of(
                    new String[]{"Shto artikujt në menu", "Menuja", Section.MENU.name()},
                    new String[]{"Bëj shitjen e parë në arkë", "Arka", Section.REGISTER.name()},
                    new String[]{"Shto një punonjës", "Stafi", Section.STAFF.name()},
                    new String[]{"Shto produktet në stok", "Stoku", Section.STOCK.name()},
                    new String[]{"Rregullo tavolinat", "Tavolinat", Section.TABLES.name()});
        };
        return all.stream().filter(f -> {
            Module m = Module.owning(Section.valueOf(f[2]));
            return m == null || on.contains(m);
        }).limit(3).toList();
    }

    /** "Tjetër": the name of the kind and which of the three it works like. */
    private Node otherBlock() {
        ToggleGroup g = new ToggleGroup();
        HBox seg = new HBox(6);
        seg.getStyleClass().add("works-like");
        for (VenueType v : VenueType.values()) {
            ToggleButton tb = new ToggleButton(BusinessKind.group(v));
            tb.setGraphic(Icons.of(v == VenueType.HOTEL ? Icon.BED : v == VenueType.RESTAURANT ? Icon.KITCHEN
                    : v == VenueType.SERVICE ? Icon.SCISSORS : Icon.COFFEE, 15));
            tb.setToggleGroup(g);
            tb.getStyleClass().add("works-option");
            tb.setSelected(v == otherWorks);
            tb.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(tb, Priority.ALWAYS);
            tb.setOnAction(e -> {
                if (!tb.isSelected()) { tb.setSelected(true); return; }
                if (otherWorks == v) return;
                otherWorks = v;
                showDetails(BusinessKind.OTHER);
            });
            seg.getChildren().add(tb);
        }
        Label hint = label("Kjo zgjedh faqet që merr: " + BusinessKind.gets(otherWorks).toLowerCase() + ".", "muted-small");
        return new VBox(12, field("Si quhet lloji yt? *", customKind), new VBox(6, label("Punon si", "form-label"), seg, hint));
    }

    private static int[] defaults(VenueType t) {
        Business d = Business.blank(t);
        return new int[]{d.floors(), d.units(), d.outside()};
    }

    /** Small grid of doors, one row per floor: the hotel as the user described it. */
    /** Floors (−/+), then one row per floor with its own number of rooms, in two columns. */
    private Node floorsBlock() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        Runnable paint = () -> {
            grid.getChildren().clear();
            for (int i = 0; i < perFloor.size(); i++) {
                Label name = label("Kati " + (i + 1), "floor-name");
                name.setMinWidth(56);
                HBox row = new HBox(10, name, hgrow(), stepperRow("Kati " + (i + 1), perFloor.get(i), 1, 60));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("floor-row");
                grid.add(row, i % 2, i / 2);
            }
        };
        Button same = Kit.button("Njësoj si kati 1", null, "link-button");
        same.setOnAction(e -> {
            int first = perFloor.get(0).get();
            for (IntegerProperty p : perFloor) p.set(first);
        });
        same.visibleProperty().bind(floors.greaterThan(1));
        floors.addListener((o, a, b) -> { fitFloors(); paint.run(); onPlanChange.run(); });
        paint.run();
        Region kate = (Region) stepper("Kate", floors, 1, 12);
        HBox.setHgrow(kate, Priority.NEVER);
        kate.setMaxWidth(200);
        kate.setPrefWidth(200);
        HBox top = new HBox(12, kate, hgrow(), same);
        top.setAlignment(Pos.BOTTOM_LEFT);
        Label hint = label("Sa dhoma ka çdo kat? Numrat e dhomave nisin me katin: 101, 201…", "muted-small");
        hint.setWrapText(true);
        return new VBox(10, top, hint, grid);
    }

    /** Adds or drops floors so there is one entry per floor; a new floor copies the one below. */
    private void fitFloors() {
        int want = Math.max(1, floors.get());
        while (perFloor.size() > want) perFloor.remove(perFloor.size() - 1);
        while (perFloor.size() < want) {
            IntegerProperty p = new SimpleIntegerProperty(perFloor.isEmpty() ? Math.max(1, units.get()) : perFloor.get(perFloor.size() - 1).get());
            p.addListener((o, a, b) -> onPlanChange.run());
            perFloor.add(p);
        }
    }

    private int rooms() {
        return perFloor.stream().mapToInt(IntegerProperty::get).sum();
    }

    private int[] plan() {
        return perFloor.stream().mapToInt(IntegerProperty::get).toArray();
    }

    private Node roomsPicture() {
        VBox rows = new VBox(4);
        rows.setAlignment(Pos.CENTER);
        int f = perFloor.size();
        int most = perFloor.stream().mapToInt(IntegerProperty::get).max().orElse(1);
        double w = Math.max(5, Math.min(16, 400.0 / most - 3));
        double h = Math.max(5, Math.min(18, 104.0 / Math.max(1, f) - 4));
        for (int i = f; i >= 1; i--) {
            int u = perFloor.get(i - 1).get();
            HBox row = new HBox(Math.max(1, Math.min(3, w / 4)));
            row.setAlignment(Pos.CENTER_LEFT);
            for (int j = 0; j < u; j++) {
                Rectangle door = new Rectangle(w, h);
                door.setArcWidth(3);
                door.setArcHeight(3);
                door.getStyleClass().add("preview-door");
                row.getChildren().add(door);
            }
            Label n = label("K" + i, "preview-floor");
            n.setMinWidth(26);
            HBox line = new HBox(8, n, row);
            line.setAlignment(Pos.CENTER);
            rows.getChildren().add(line);
        }
        return rows;
    }

    /** "Vende" for a service business: chairs, beds, bays — one number, no inside or outside. */
    private Node placesBlock() {
        Region st = (Region) stepper("Vende", units, 1, 60);
        HBox.setHgrow(st, Priority.NEVER);
        st.setMaxWidth(200);
        st.setPrefWidth(200);
        Label hint = label("Sa klientë mund të shërbesh njëherësh: karriget e berberit, shtretërit e masazhit, vendet e lavazhit.", "muted-small");
        hint.setWrapText(true);
        HBox.setHgrow(hint, Priority.ALWAYS);
        HBox row = new HBox(16, st, hint);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** One square per place. */
    private Node placesPicture() {
        FlowPane f = new FlowPane(8, 8);
        f.setAlignment(Pos.CENTER);
        f.setMaxWidth(440);
        double size = units.get() > 24 ? 22 : 34;
        for (int i = 1; i <= units.get(); i++) {
            Label p = label(units.get() > 24 ? "" : String.valueOf(i), "preview-place");
            p.setMinSize(size, size);
            p.setPrefSize(size, size);
            p.setAlignment(Pos.CENTER);
            f.getChildren().add(p);
        }
        return f;
    }

    /** Small round tables for inside and outside. */
    private Node tablesPicture() {
        HBox zones = new HBox(28);
        zones.setAlignment(Pos.CENTER);
        zones.getChildren().add(zone("Brenda", units.get()));
        if (outside.get() > 0) zones.getChildren().add(zone("Jashtë", outside.get()));
        return zones;
    }

    private Node zone(String title, int n) {
        FlowPane dots = new FlowPane(7, 7);
        dots.setPrefWrapLength(n > 20 ? 230 : 170);
        for (int i = 0; i < n; i++) {
            Circle c = new Circle(i % 5 == 4 ? 8 : 6);
            c.getStyleClass().add("preview-table");
            dots.getChildren().add(c);
        }
        dots.setAlignment(Pos.CENTER);
        VBox z = new VBox(8, label(title, "preview-floor"), dots);
        z.setAlignment(Pos.TOP_CENTER);
        return z;
    }

    static Node stepper(String title, IntegerProperty value, int min, int max) {
        VBox box = new VBox(6, label(title, "muted-small"), stepperRow(title, value, min, max));
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    /** Just − value +, for rows that carry their own name. */
    static HBox stepperRow(String title, IntegerProperty value, int min, int max) {
        Button minus = Kit.button(null, Icon.MINUS, "stepper-button");
        Button plus = Kit.button(null, Icon.PLUS, "stepper-button");
        minus.setAccessibleText("Më pak: " + title);
        plus.setAccessibleText("Më shumë: " + title);
        Label v = label("", "stepper-value");
        v.textProperty().bind(value.asString());
        v.setMinWidth(40);
        v.setAlignment(Pos.CENTER);
        minus.setOnAction(e -> value.set(Math.max(min, value.get() - 1)));
        plus.setOnAction(e -> value.set(Math.min(max, value.get() + 1)));
        minus.disableProperty().bind(value.lessThanOrEqualTo(min));
        plus.disableProperty().bind(value.greaterThanOrEqualTo(max));
        HBox row = new HBox(4, minus, v, plus);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("stepper");
        row.setOnScroll(e -> value.set(Math.max(min, Math.min(max, value.get() + (e.getDeltaY() > 0 ? 1 : -1)))));
        return row;
    }

    /** "1 Lloji — 2 Detajet": where the user is. */
    private Node steps(int at) {
        HBox h = new HBox(8);
        h.setAlignment(Pos.CENTER_LEFT);
        List<String> names = List.of("Lloji", "Detajet", "Si punon?", "Konfigurimi", "Gati");
        for (int i = 0; i < names.size(); i++) {
            Label n = label(i + 1 < at ? "✓" : String.valueOf(i + 1), "step-dot", i + 1 <= at ? "step-on" : "step-off");
            n.setMinSize(24, 24);
            n.setAlignment(Pos.CENTER);
            h.getChildren().addAll(n, label(names.get(i), i + 1 == at ? "step-name-on" : "muted-small"));
            if (i < names.size() - 1) {
                Region bar = new Region();
                bar.getStyleClass().addAll("step-bar", i + 1 < at ? "step-on" : "step-off");
                bar.setMinSize(24, 2);
                bar.setPrefSize(28, 2);
                bar.setMaxHeight(2);
                h.getChildren().add(bar);
            }
        }
        return h;
    }

    /** Replaces the step with a short slide: forward from the right, back from the left. */
    private void swap(Node step, int dir) {
        boolean first = getChildren().isEmpty();
        getChildren().setAll(step);
        if (first) return;
        step.setOpacity(0);
        step.setTranslateX(24 * dir);
        FadeTransition f = new FadeTransition(Duration.millis(200), step);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(220), step);
        t.setToX(0);
        f.play();
        t.play();
    }

    private Optional<Business> result() {
        if (type == null || name.getText().isBlank()) return Optional.empty();
        return Optional.of(new Business(name.getText().trim(), type, city.getText().trim(), phone.getText().trim(),
                address.getText().trim(), type == VenueType.HOTEL ? floors.get() : 1, units.get(),
                type == VenueType.HOTEL || type == VenueType.SERVICE ? 0 : outside.get(),
                kind == BusinessKind.OTHER ? customKind.getText().trim() : kind.label()));
    }

    private static TextField input(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.getStyleClass().add("form-input");
        return f;
    }

    private static Node field(String title, Node input) {
        return new VBox(6, label(title, "form-label"), input);
    }

    /** Opens the two steps in a window over {@code owner}. */
    public static Optional<Business> ask(Node owner) {
        Dialog<Business> d = new Dialog<>();
        d.setTitle("Shto biznes");
        BusinessForm form = new BusinessForm(b -> { d.setResult(b); d.close(); }, () -> { d.setResult(null); d.close(); });
        form.setPrefWidth(600);
        d.getDialogPane().setContent(form);
        // the form has its own buttons; this hidden one lets the window's × close it
        d.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        Node cancel = d.getDialogPane().lookupButton(ButtonType.CANCEL);
        cancel.setVisible(false);
        cancel.setManaged(false);
        d.setResultConverter(bt -> null);
        if (owner.getScene() != null) d.initOwner(owner.getScene().getWindow());
        Kit.styleDialog(d, owner);
        return d.showAndWait();
    }
}
