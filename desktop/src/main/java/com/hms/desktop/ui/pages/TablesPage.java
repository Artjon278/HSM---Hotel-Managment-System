package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.util.Duration;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.time.LocalTime;
import java.util.*;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Tavolinat: the floor drawn simply, each table with its chairs and coloured by state (green free,
 * yellow booked, red taken, grey to clean). For a restaurant, today's bookings run along the top
 * by time; clicking one lights its table. The selected table stays in view on the right.
 */
final class TablesPage {

    private TablesPage() {}

    enum State {
        FREE("E lirë", Tone.OK, "free"), RESERVED("E rezervuar", Tone.WARN, "reserved"),
        TAKEN("E zënë", Tone.DANGER, "occupied"), DIRTY("Për pastrim", Tone.NEUTRAL, "dirty");
        final String label, cls;
        final Tone tone;
        State(String label, Tone tone, String cls) { this.label = label; this.tone = tone; this.cls = cls; }
    }

    static final class Table {
        final String id, zone;
        final int seats;
        State state;
        String party;
        int people;
        LocalTime since;
        final List<Line> order = new ArrayList<>();
        Table(String id, String zone, int seats, State state, String party, int people, LocalTime since) {
            this.id = id; this.zone = zone; this.seats = seats; this.state = state; this.party = party; this.people = people; this.since = since;
        }
        long total() {
            return order.stream().mapToLong(l -> l.dish.price * l.qty).sum();
        }
    }

    /** Where one line of an order is: just added, being made, or on the table. */
    enum Step {
        NEW("E re", Tone.NEUTRAL), KITCHEN("Në kuzhinë", Tone.WARN), SERVED("U shërbye", Tone.OK);
        final String label;
        final Tone tone;
        Step(String label, Tone tone) { this.label = label; this.tone = tone; }
    }

    /** One line of a table's order: a dish from the menu, how many, and where it is. */
    static final class Line {
        final MenuPages.Dish dish;
        int qty;
        Step step;
        Line(MenuPages.Dish dish, int qty, Step step) { this.dish = dish; this.qty = qty; this.step = step; }
    }

    static final class Booking {
        final LocalTime time;
        final String name, phone, note;
        final int people;
        String table;
        boolean arrived, cancelled;
        Booking(String time, String name, int people, String table, String phone, String note) {
            this.time = LocalTime.parse(time); this.name = name; this.people = people; this.table = table; this.phone = phone; this.note = note;
        }
    }

    private static final Map<String, List<Table>> TABLES = new java.util.HashMap<>();
    private static final Map<String, List<Booking>> BOOKINGS = new java.util.HashMap<>();

    /** The open business, so each restaurant or café keeps its own tables. */
    private static com.hms.desktop.model.Business business(VenueType type) {
        com.hms.desktop.model.Business b = com.hms.desktop.data.Workspace.get().currentProperty().get();
        return b != null && b.type() == type ? b : com.hms.desktop.model.Business.blank(type);
    }

    private static String key(VenueType type) {
        com.hms.desktop.model.Business b = business(type);
        return b.type() + "|" + b.name() + "|" + b.units() + "|" + b.outside();
    }

    /** Kreu's "now" card for the open restaurant or café, from its own tables. */
    static com.hms.desktop.model.Dashboard.Occupancy occupancy(VenueType type) {
        List<Table> l = tables(type);
        java.util.function.ToIntFunction<State> n = st -> (int) l.stream().filter(t -> t.state == st).count();
        return new com.hms.desktop.model.Dashboard.Occupancy("Gjendja e tavolinave", l.size() + " tavolina", List.of(
                new com.hms.desktop.model.Dashboard.Segment("Të zëna", n.applyAsInt(State.TAKEN), com.hms.desktop.model.Dashboard.Tone.ACCENT),
                new com.hms.desktop.model.Dashboard.Segment(type == VenueType.CAFE_BAR ? "Presin porosinë" : "Të rezervuara", n.applyAsInt(State.RESERVED), com.hms.desktop.model.Dashboard.Tone.BUTTON),
                new com.hms.desktop.model.Dashboard.Segment("Të lira", n.applyAsInt(State.FREE), com.hms.desktop.model.Dashboard.Tone.FREE),
                new com.hms.desktop.model.Dashboard.Segment("Për pastrim", n.applyAsInt(State.DIRTY), com.hms.desktop.model.Dashboard.Tone.IDLE)));
    }

    /** The open business's tables, for the Ctrl K palette. */
    static List<Table> tablesOf(VenueType type) {
        return tables(type);
    }

    private static List<Table> tables(VenueType type) {
        com.hms.desktop.model.Business biz = business(type);
        return TABLES.computeIfAbsent(key(type), kk -> {
            VenueType t = type;
            List<Table> l = new ArrayList<>();
            boolean cafe = t == VenueType.CAFE_BAR;
            // the user's own numbers: inside and outside; a restaurant with 12+ tables inside also gets a small VIP room
            int in = biz.units(), out = biz.outside();
            int vip = !cafe && in >= 12 ? 2 : 0;
            List<String[]> zl = new ArrayList<>();
            zl.add(new String[]{cafe ? "Brenda" : "Salla", String.valueOf(in - vip)});
            if (out > 0) zl.add(new String[]{cafe ? "Jashtë" : "Tarraca", String.valueOf(out)});
            if (vip > 0) zl.add(new String[]{"Salla VIP", String.valueOf(vip)});
            String[][] zones = zl.toArray(String[][]::new);
            String[] parties = {"Familja Gjoni", "Klajdi M.", "Grupi i zyrës", "Sara L.", "Erion B.", "Mira K.", "Ana dhe Dritani", "Turistët"};
            int k = 0;
            for (String[] z : zones) {
                int n = Integer.parseInt(z[1]);
                for (int i = 1; i <= n; i++) {
                    int seats = z[0].equals("Salla VIP") ? 10 : i % 5 == 0 ? 6 : i % 3 == 0 ? 2 : 4;
                    State st = switch ((k * 7 + 3) % 10) { case 0, 1, 2, 3 -> State.TAKEN; case 4, 5 -> State.RESERVED; case 9 -> State.DIRTY; default -> State.FREE; };
                    String id = (z[0].equals("Tarraca") ? "T" : z[0].equals("Jashtë") ? "J" : z[0].equals("Salla VIP") ? "VIP" : "") + i;
                    Table tb = new Table(id, z[0], seats, st, st == State.TAKEN ? parties[k % parties.length] : "",
                            st == State.TAKEN ? Math.max(1, seats - k % 2) : 0, st == State.TAKEN ? LocalTime.of(12 + k % 8, (k * 13) % 60) : null);
                    l.add(tb);
                    k++;
                }
            }
            // what the taken tables have ordered so far
            List<MenuPages.Dish> menu = MenuPages.menu(t).stream().filter(d -> d.available).toList();
            int seed = 0;
            for (Table tb : l) {
                if (tb.state != State.TAKEN || menu.isEmpty()) continue;
                int lines = 2 + seed % 3;
                for (int j = 0; j < lines; j++) {
                    MenuPages.Dish d = menu.get((seed * 5 + j * 3) % menu.size());
                    if (tb.order.stream().anyMatch(x -> x.dish == d)) continue;
                    int qty = Math.max(1, j == 0 ? tb.people : 1 + (seed + j) % 2);
                    Step st = j == lines - 1 && seed % 2 == 0 ? Step.KITCHEN : Step.SERVED;
                    tb.order.add(new Line(d, qty, st));
                }
                seed++;
            }
            return l;
        });
    }

    private static List<Booking> bookings(VenueType type, List<Table> tables) {
        return BOOKINGS.computeIfAbsent(key(type), kk -> {
            VenueType t = type;
            if (t == VenueType.CAFE_BAR) return new ArrayList<>();
            List<Booking> b = new ArrayList<>(List.of(
                    new Booking("13:00", "Dritan Leka", 4, "", "+355 69 200 1144", ""),
                    new Booking("19:30", "Ornela Duka", 2, "", "+355 68 331 2200", "Tavolinë pranë dritares"),
                    new Booking("20:00", "Familja Hoxha", 6, "", "+355 67 442 9910", "Karrige për fëmijë"),
                    new Booking("20:30", "Marco Bianchi", 2, "", "+39 333 120 4455", ""),
                    new Booking("21:00", "Grupi i zyrës", 10, "VIP1", "+355 69 887 1200", "Ditëlindje, tortë në 22:00"),
                    new Booking("21:30", "Elira H.", 4, "", "+355 68 221 7781", "Pa gluten")));
            // put each booking on a booked table that fits
            Iterator<Table> free = tables.stream().filter(x -> x.state == State.RESERVED).iterator();
            for (Booking bk : b) {
                if (!bk.table.isEmpty()) {
                    tables.stream().filter(x -> x.id.equals(bk.table)).findFirst().ifPresent(x -> x.state = State.RESERVED);
                    continue;
                }
                if (free.hasNext()) bk.table = free.next().id;
            }
            b.get(0).arrived = true;
            return b;
        });
    }

    static PageSpec create(VenueType type, Consumer<Section> go) {
        boolean cafe = type == VenueType.CAFE_BAR;
        List<Table> tables = tables(type);
        List<Booking> books = bookings(type, tables);
        Table[] selected = {tables.stream().filter(t -> t.state == State.TAKEN).findFirst()
                .or(() -> tables.stream().filter(t -> t.state == State.RESERVED).findFirst()).orElse(null)};
        Set<State> shown = EnumSet.allOf(State.class);
        VBox floor = new VBox(18);
        HBox stateCards = new HBox(12);
        HBox strip = new HBox(10);
        Layouts.Detail detail = new Layouts.Detail("Kliko një tavolinë për ta parë.");
        Runnable[] render = new Runnable[1];
        Consumer<Table> select = t -> { selected[0] = t; render[0].run(); };

        render[0] = () -> {
            floor.getChildren().clear();
            for (String zone : tables.stream().map(t -> t.zone).distinct().toList()) {
                List<Table> here = tables.stream().filter(t -> t.zone.equals(zone) && shown.contains(t.state)).toList();
                if (here.isEmpty()) continue;
                long free = tables.stream().filter(t -> t.zone.equals(zone) && t.state == State.FREE).count();
                FlowPane pane = new FlowPane(18, 18);
                for (Table t : here) pane.getChildren().add(tableNode(t, t == selected[0], nextBooking(books, t), cafe, () -> select.accept(t)));
                HBox head = new HBox(10, label(zone, "floor-title"), Kit.pill(free + " të lira", free > 0 ? Tone.OK : Tone.NEUTRAL));
                head.setAlignment(Pos.CENTER_LEFT);
                VBox zoneBox = new VBox(14, head, pane);
                zoneBox.getStyleClass().add("zone");
                floor.getChildren().add(zoneBox);
            }
            if (floor.getChildren().isEmpty()) floor.getChildren().add(Kit.empty("Asnjë tavolinë", "Provo një filtër tjetër."));

            stateCards.getChildren().clear();
            for (State st : State.values()) {
                long n = tables.stream().filter(t -> t.state == st).count();
                Region mini = new Region();
                mini.getStyleClass().addAll("table-mini", "tbl-" + st.cls);
                HBox g = new HBox(14, mini, new VBox(2, label(cafe && st == State.RESERVED ? "Presin porosinë" : st.label, "stat-label"), Kit.countUp(label(String.valueOf(n), "stat-value"), "tables:" + st.label)));
                g.setAlignment(Pos.CENTER_LEFT);
                ToggleButton b = new ToggleButton(null, g);
                b.getStyleClass().add("state-card");
                b.setSelected(shown.contains(st));
                b.setMaxWidth(Double.MAX_VALUE);
                b.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(b, Priority.ALWAYS);
                b.setOnAction(e -> {
                    if (b.isSelected()) shown.add(st); else if (shown.size() > 1) shown.remove(st); else b.setSelected(true);
                    render[0].run();
                });
                stateCards.getChildren().add(b);
            }

            strip.getChildren().clear();
            books.stream().filter(b -> !b.cancelled).sorted(Comparator.comparing(b -> b.time)).forEach(b -> {
                Label time = label(b.time.toString(), "book-time");
                VBox v = new VBox(4, time, label(b.name, "td-strong"),
                        label(b.people + " persona · " + (b.table.isEmpty() ? "pa tavolinë" : "tavolina " + b.table), "muted-small"));
                v.getStyleClass().add("book-card");
                if (b.arrived) v.getStyleClass().add("book-arrived");
                if (selected[0] != null && b.table.equals(selected[0].id)) v.getStyleClass().add("book-on");
                v.getChildren().add(b.arrived ? Kit.pill("Erdhën", Tone.DANGER) : Kit.pill("Pritet", Tone.WARN));
                v.setOnMouseClicked(e -> tables.stream().filter(t -> t.id.equals(b.table)).findFirst().ifPresent(select));
                strip.getChildren().add(v);
            });
            if (selected[0] != null) show(detail, selected[0], books, cafe, go, render[0]);
        };
        render[0].run();

        HBox legend = new HBox(14);
        for (State st : State.values()) {
            Region d = new Region();
            d.getStyleClass().addAll("legend-door", "tbl-" + st.cls);
            HBox it = new HBox(6, d, label(cafe && st == State.RESERVED ? "Presin porosinë" : st.label, "muted-small"));
            it.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(it);
        }
        VBox floorCard = card(18, Kit.head("Salla", legend), floor);
        VBox view = new VBox(16, stateCards);
        if (!cafe) {
            ScrollPane s = new ScrollPane(strip);
            s.getStyleClass().add("page-scroll");
            s.setFitToHeight(true);
            s.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            view.getChildren().add(card(12, Kit.head("Rezervimet e sotme", label("Kliko një rezervim për të parë tavolinën", "muted-small")), s));
        }
        view.getChildren().add(new Columns(HomePage.STACK, new double[]{8, 4}, floorCard, detail));
        PageSpec spec = PageSpec.of("Tavolinat", view)
                .search("Kërko tavolinë ose emër…", q -> floor.lookupAll(".dining-table").forEach(n -> {
                    n.setOpacity(q.isBlank() || Kit.matches(q, String.valueOf(n.getUserData())) ? 1 : 0.25);
                }));
        return cafe ? spec.action("Porosi e re", () -> go.accept(Section.REGISTER))
                : spec.action("Rezervim i ri", () -> newBooking(view, tables, books, render[0]));
    }

    private static Booking nextBooking(List<Booking> books, Table t) {
        return books.stream().filter(b -> !b.cancelled && !b.arrived && b.table.equals(t.id)).min(Comparator.comparing(b -> b.time)).orElse(null);
    }

    /** A table seen from above: the top, chairs around it, its number and seats. */
    /**
     * A table seen from above: a calm surface with a ring in the state colour, real chairs with a
     * backrest facing the table, people sitting at a taken table, a small card on a booked one and
     * crumbs on one that waits for a clean. Under the mouse the chairs pull out a little.
     */
    private static Node tableNode(Table t, boolean selected, Booking next, boolean cafe, Runnable onClick) {
        boolean round = t.seats <= 4;
        double w = round ? 68 : 44 + t.seats * 12, h = round ? 68 : 60;
        double pad = 22;
        Pane pane = new Pane();
        pane.setPrefSize(w + pad * 2, h + pad * 2);
        pane.setMinSize(w + pad * 2, h + pad * 2);
        pane.setMaxSize(w + pad * 2, h + pad * 2);

        java.util.List<javafx.scene.Group> chairs = new ArrayList<>();
        java.util.List<double[]> outward = new ArrayList<>();
        for (int i = 0; i < t.seats; i++) {
            double cx, cy, angle;
            if (round) {
                double a = Math.PI * 2 * i / t.seats - Math.PI / 2;
                cx = pad + w / 2 + Math.cos(a) * (w / 2 + 10);
                cy = pad + h / 2 + Math.sin(a) * (h / 2 + 10);
                angle = Math.toDegrees(a) + 90;
            } else {
                int perSide = (t.seats + 1) / 2;
                int side = i < perSide ? 0 : 1;
                int idx = side == 0 ? i : i - perSide;
                int count = side == 0 ? perSide : t.seats - perSide;
                cx = pad + w * (idx + 1) / (count + 1);
                cy = side == 0 ? pad - 10 : pad + h + 10;
                angle = side == 0 ? 0 : 180;
            }
            Rectangle seat = new Rectangle(-8, -6, 16, 13);
            seat.setArcWidth(6);
            seat.setArcHeight(6);
            seat.getStyleClass().addAll("chair", "chair-" + t.state.cls);
            Rectangle back = new Rectangle(-8, -9, 16, 4);
            back.setArcWidth(4);
            back.setArcHeight(4);
            back.getStyleClass().addAll("chair-back", "chair-back-" + t.state.cls);
            javafx.scene.Group chair = new javafx.scene.Group(seat, back);
            if (t.state == State.TAKEN && i < t.people) {
                Circle person = new Circle(0, 0.5, 4.6);
                person.getStyleClass().add("chair-person");
                chair.getChildren().add(person);
            }
            chair.setRotate(angle);
            chair.setLayoutX(cx);
            chair.setLayoutY(cy);
            double rad = Math.toRadians(angle - 90);
            outward.add(new double[]{Math.cos(rad), Math.sin(rad)});
            chairs.add(chair);
            pane.getChildren().add(chair);
        }

        javafx.scene.shape.Shape top;
        if (round) {
            top = new Circle(pad + w / 2, pad + h / 2, w / 2);
        } else {
            Rectangle r = new Rectangle(pad, pad, w, h);
            r.setArcWidth(16);
            r.setArcHeight(16);
            top = r;
        }
        top.getStyleClass().addAll("table-top", "tbl-" + t.state.cls);
        pane.getChildren().add(top);

        // what sits on the table
        if (t.state == State.DIRTY) {
            java.util.Random rnd = new java.util.Random(t.id.hashCode());
            for (int i = 0; i < 6; i++) {
                Circle crumb = new Circle(pad + w * (0.25 + rnd.nextDouble() * 0.5), pad + h * (0.62 + rnd.nextDouble() * 0.2), 1.6);
                crumb.getStyleClass().add("table-crumb");
                pane.getChildren().add(crumb);
            }
        }
        Label id = label(t.id, "table-id", "table-id-" + t.state.cls);
        Label mark = null;
        if (t.state == State.RESERVED) mark = label(cafe ? "Porosi" : next != null ? String.valueOf(next.time) : "Rez.", "table-tent");
        else if (t.state == State.TAKEN) mark = label(t.people + "/" + t.seats, "table-count");
        VBox text = mark == null ? new VBox(0, id) : new VBox(2, id, mark);
        text.setAlignment(Pos.CENTER);
        text.setMouseTransparent(true);
        text.setPrefSize(w, h);
        text.setLayoutX(pad);
        text.setLayoutY(pad);
        pane.getChildren().add(text);
        if (selected) {
            Rectangle ring = new Rectangle(1, 1, w + pad * 2 - 2, h + pad * 2 - 2);
            ring.setArcWidth(26);
            ring.setArcHeight(26);
            ring.getStyleClass().add("table-ring");
            ring.setMouseTransparent(true);
            pane.getChildren().add(0, ring);
        }

        // the chairs pull out a little under the mouse
        Timeline[] pull = {null};
        java.util.function.DoubleConsumer slide = d -> {
            if (pull[0] != null) pull[0].stop();
            java.util.List<KeyValue> kv = new ArrayList<>();
            for (int i = 0; i < chairs.size(); i++) {
                kv.add(new KeyValue(chairs.get(i).translateXProperty(), outward.get(i)[0] * d, Interpolator.EASE_OUT));
                kv.add(new KeyValue(chairs.get(i).translateYProperty(), outward.get(i)[1] * d, Interpolator.EASE_OUT));
            }
            kv.add(new KeyValue(top.scaleXProperty(), d > 0 ? 1.03 : 1, Interpolator.EASE_OUT));
            kv.add(new KeyValue(top.scaleYProperty(), d > 0 ? 1.03 : 1, Interpolator.EASE_OUT));
            pull[0] = new Timeline(new KeyFrame(Duration.millis(220), kv.toArray(KeyValue[]::new)));
            pull[0].play();
        };
        pane.setOnMouseEntered(e -> slide.accept(t.state == State.FREE ? 5 : 3));
        pane.setOnMouseExited(e -> slide.accept(0));

        String sub = switch (t.state) {
            case TAKEN -> t.people + " persona" + (t.order.isEmpty() ? (t.since == null ? "" : " · nga " + t.since) : " · " + Kit.lek(t.total()));
            case RESERVED -> cafe ? "Presin porosinë" : next != null ? "Rezervuar " + next.time : "E rezervuar";
            case DIRTY -> "Për pastrim";
            default -> "E lirë";
        };
        Label s = label(sub, "table-sub", "table-sub-" + t.state.cls);
        VBox box = new VBox(4, pane, s);
        box.setAlignment(Pos.TOP_CENTER);
        box.getStyleClass().add("dining-table");
        box.setFocusTraversable(true);
        box.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        box.setAccessibleText("Tavolina " + t.id + ", " + t.seats + " vende, " + t.state.label);
        box.setUserData(t.id + " " + t.party + (next == null ? "" : " " + next.name));
        box.setOnMouseClicked(e -> { box.requestFocus(); onClick.run(); });
        box.setOnKeyPressed(e -> { if (e.getCode() == javafx.scene.input.KeyCode.ENTER || e.getCode() == javafx.scene.input.KeyCode.SPACE) onClick.run(); });
        return box;
    }

    private static void show(Layouts.Detail detail, Table t, List<Booking> books, boolean cafe, Consumer<Section> go, Runnable render) {
        String stateText = cafe && t.state == State.RESERVED ? "Presin porosinë" : t.state.label;
        HBox top = new HBox(10, label("Tavolina " + t.id, "detail-title"), hgrow(), Kit.pill(stateText, t.state.tone));
        top.setAlignment(Pos.CENTER_LEFT);
        List<Node> nodes = new ArrayList<>(List.of(top, Kit.kv("Zona", t.zone), Kit.kv("Vende", String.valueOf(t.seats))));
        if (t.state == State.TAKEN) {
            nodes.add(new Separator());
            nodes.add(label("Tani në tavolinë", "group-title"));
            nodes.add(Kit.withAvatar(t.party.isEmpty() ? "Mysafirë" : t.party, t.people + " persona" + (t.since == null ? "" : " · ulur nga " + t.since)));
        }
        if (t.state == State.TAKEN) {
            nodes.add(new Separator());
            nodes.add(orderBlock(t, cafe, render));
        }
        List<Booking> mine = books.stream().filter(b -> !b.cancelled && b.table.equals(t.id)).sorted(Comparator.comparing(b -> b.time)).toList();
        if (!mine.isEmpty()) {
            nodes.add(new Separator());
            nodes.add(label("Rezervimet e sotme", "group-title"));
            for (Booking b : mine) {
                HBox row = new HBox(10, label(b.time.toString(), "book-time"), Kit.twoLine(b.name, b.people + " persona" + (b.note.isEmpty() ? "" : " · " + b.note)));
                row.setAlignment(Pos.CENTER_LEFT);
                nodes.add(row);
            }
        }

        VBox actions = new VBox(8);
        Booking next = nextBooking(books, t);
        switch (t.state) {
            case FREE -> {
                actions.getChildren().add(RoomsPage.wide(Kit.button("Ul mysafirë", Icon.PLUS, "primary-button"), b -> {
                    Spinner<Integer> n = new Spinner<>(1, t.seats, Math.min(2, t.seats));
                    TextField name = new TextField();
                    name.setPromptText("Emri (s'është i detyrueshëm)");
                    if (!Kit.ask(b, "Ul mysafirë", "Tavolina " + t.id, new VBox(12, Kit.field("Sa veta?", n), Kit.field("Emri", name)), "Uli")) return;
                    t.state = State.TAKEN;
                    t.people = n.getValue();
                    t.party = name.getText().isBlank() ? "Mysafirë" : name.getText().trim();
                    t.since = LocalTime.now().withSecond(0).withNano(0);
                    Kit.toast(b, "Tavolina " + t.id + " u zu");
                    render.run();
                }));
            }
            case RESERVED -> {
                actions.getChildren().add(RoomsPage.wide(Kit.button(cafe ? "Merr porosinë" : "Mbërritën", Icon.CHECK_IN, "primary-button"), b -> {
                    t.state = State.TAKEN;
                    if (next != null) { next.arrived = true; t.party = next.name; t.people = next.people; }
                    t.since = LocalTime.now().withSecond(0).withNano(0);
                    Kit.toast(b, cafe ? "Porosia u mor" : (next == null ? "Mysafirët" : next.name) + " u ulën te " + t.id);
                    if (cafe) go.accept(Section.ORDERS); else render.run();
                }));
                if (next != null) actions.getChildren().add(RoomsPage.wide(Kit.button("Anulo rezervimin", null, "ghost-danger"), b -> {
                    next.cancelled = true;
                    t.state = State.FREE;
                    Kit.toast(b, "Rezervimi i " + next.name + " u anulua");
                    render.run();
                }));
            }
            case TAKEN -> {
                actions.getChildren().add(RoomsPage.wide(Kit.button("Mbyll llogarinë" + (t.order.isEmpty() ? "" : " · " + Kit.lek(t.total())),
                        Icon.CASH, "primary-button"), b -> {
                    String party = t.party;
                    List<Line> lines = new ArrayList<>(t.order);
                    Kit.toast(b, "Llogaria e tavolinës " + t.id + " u mbyll" + (t.order.isEmpty() ? "" : ": " + Kit.lek(t.total())), () -> {
                        t.state = State.TAKEN;
                        t.party = party;
                        t.order.addAll(lines);
                        render.run();
                    });
                    t.state = State.DIRTY;
                    t.party = "";
                    t.order.clear();
                    render.run();
                }));
            }
            case DIRTY -> actions.getChildren().add(RoomsPage.wide(Kit.button("Shëno si gati", Icon.CHECK, "primary-button"), b -> {
                t.state = next != null ? State.RESERVED : State.FREE;
                Kit.toast(b, "Tavolina " + t.id + " është gati");
                render.run();
            }));
        }
        nodes.add(vgrow());
        nodes.add(actions);
        detail.show(nodes.toArray(Node[]::new));
    }

    /**
     * What the table ordered: each dish with its picture, − and + for the amount, and where it is
     * (click the label: E re → Në kuzhinë → U shërbye). Below: the total, the dishes people order
     * most as one-click chips, the whole menu, and "Dërgo në kuzhinë" for what was just added.
     */
    private static boolean pickerShown;

    private static Node orderBlock(Table t, boolean cafe, Runnable render) {
        VBox box = new VBox(10);
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            box.getChildren().clear();
            long n = t.order.stream().mapToInt(l -> l.qty).sum();
            HBox head = new HBox(8, label("Porosia", "group-title"), Kit.pill(n + (n == 1 ? " artikull" : " artikuj"), Tone.NEUTRAL), hgrow());
            head.setAlignment(Pos.CENTER_LEFT);
            box.getChildren().add(head);
            if (t.order.isEmpty()) {
                Label empty = label("Ende pa porosi. Shto nga menuja më poshtë.", "muted");
                empty.setWrapText(true);
                box.getChildren().add(empty);
            }
            for (Line l : t.order) box.getChildren().add(lineRow(t, l, paint[0], render));

            if (!t.order.isEmpty()) {
                long fresh = t.order.stream().filter(l -> l.step == Step.NEW).count();
                HBox total = new HBox(8, label("Totali", "kv-key"), hgrow(), label(Kit.lek(t.total()), "order-total"));
                total.setAlignment(Pos.CENTER_LEFT);
                total.getStyleClass().add("order-total-row");
                box.getChildren().add(total);
                if (fresh > 0) {
                    Button send = Kit.button((cafe ? "Dërgo në banak · " : "Dërgo në kuzhinë · ") + fresh, Icon.FLAME, "primary-button");
                    send.setMaxWidth(Double.MAX_VALUE);
                    send.setOnAction(e -> {
                        List<Line> sent = t.order.stream().filter(l -> l.step == Step.NEW).toList();
                        sent.forEach(l -> l.step = Step.KITCHEN);
                        if (!cafe) {
                            // the dishes show up in Kuzhina as a new ticket; served there = served here
                            KitchenPage.send(kitchenName(t.id), sent.stream().map(l -> new String[]{String.valueOf(l.qty), l.dish.name}).toList(),
                                    "", () -> sent.forEach(l -> l.step = Step.SERVED));
                        }
                        Kit.toast(send, cafe ? "U dërgua në banak" : com.hms.desktop.data.Workspace.get().isOn(Section.KITCHEN)
                                ? "U dërgua në kuzhinë · e sheh te Kuzhina" : "U dërgua në kuzhinë");
                        paint[0].run();
                        render.run();
                    });
                    box.getChildren().add(send);
                }
            }

            // quick add: what people order most here
            VenueType type = cafe ? VenueType.CAFE_BAR : VenueType.RESTAURANT;
            List<MenuPages.Dish> menu = MenuPages.menu(type);
            FlowPane quick = new FlowPane(6, 6);
            menu.stream().filter(d -> d.available).sorted(Comparator.comparingInt((MenuPages.Dish d) -> -d.soldToday)).limit(6).forEach(d -> {
                Button chip = Kit.button(d.name, Icon.PLUS, "add-chip");
                chip.setOnAction(e -> { add(t, d); paint[0].run(); render.run(); });
                quick.getChildren().add(chip);
            });
            Button all = Kit.button("Gjithë menuja", Icon.MENU, "more-button");
            all.setMaxWidth(Double.MAX_VALUE);
            all.setOnAction(e -> com.hms.desktop.ui.Focus.show(menuPicker(t, menu, () -> { paint[0].run(); render.run(); })));
            if (Boolean.getBoolean("hms.picker") && !pickerShown) { // check flag: open the menu as if clicked
                pickerShown = true;
                javafx.animation.PauseTransition later = new javafx.animation.PauseTransition(Duration.millis(1200));
                later.setOnFinished(x -> all.fire());
                later.play();
            }
            box.getChildren().addAll(label("Shto shpejt", "muted-small"), quick, all);
        };
        paint[0].run();
        return box;
    }

    private static Node lineRow(Table t, Line l, Runnable paint, Runnable render) {
        StackPane pic = l.dish.photo != null ? com.hms.desktop.ui.kit.Picture.photo(l.dish.photo, 38, 38)
                : com.hms.desktop.ui.kit.Picture.of(l.dish.icon, l.dish.tint, 38, 38);
        Label name = label(l.dish.name, "order-name");
        Label price = label(Kit.lek(l.dish.price * l.qty), "muted-small");
        Button step = new Button(l.step.label);
        step.getStyleClass().addAll("step-pill", "step-" + l.step.name().toLowerCase());
        step.setTooltip(new Tooltip("Kliko për hapin tjetër"));
        step.setOnAction(e -> {
            l.step = l.step == Step.NEW ? Step.KITCHEN : l.step == Step.KITCHEN ? Step.SERVED : Step.NEW;
            paint.run();
        });
        VBox words = new VBox(3, name, new HBox(8, price, step));
        ((HBox) words.getChildren().get(1)).setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(words, Priority.ALWAYS);
        words.setMaxWidth(Double.MAX_VALUE);
        Button minus = Kit.button(null, l.qty == 1 ? Icon.TRASH : Icon.MINUS, "qty-button");
        Button plus = Kit.button(null, Icon.PLUS, "qty-button");
        minus.setAccessibleText(l.qty == 1 ? "Hiqe" : "Një më pak");
        plus.setAccessibleText("Një më shumë");
        Label qty = label(String.valueOf(l.qty), "qty-value");
        qty.setMinWidth(22);
        qty.setAlignment(Pos.CENTER);
        minus.setOnAction(e -> {
            if (l.qty > 1) l.qty--; else t.order.remove(l);
            paint.run();
            render.run();
        });
        plus.setOnAction(e -> { l.qty++; paint.run(); render.run(); });
        HBox amount = new HBox(2, minus, qty, plus);
        amount.setAlignment(Pos.CENTER);
        amount.getStyleClass().add("qty-box");
        HBox row = new HBox(10, pic, words, amount);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("order-line");
        return row;
    }

    /** How the kitchen writes a table: "T4" for table 4 in the hall, "Tarraca 2", "VIP1". */
    private static String kitchenName(String id) {
        if (id.startsWith("VIP")) return id;
        if (id.startsWith("T")) return "Tarraca " + id.substring(1);
        if (id.startsWith("J")) return "Jashtë " + id.substring(1);
        return "T" + id;
    }

    private static void add(Table t, MenuPages.Dish d) {
        t.order.stream().filter(l -> l.dish == d && l.step == Step.NEW).findFirst()
                .ifPresentOrElse(l -> l.qty++, () -> t.order.add(new Line(d, 1, Step.NEW)));
    }

    /** The whole menu, large: categories on top, a tile per dish; a click adds one to the table. */
    private static Node menuPicker(Table t, List<MenuPages.Dish> menu, Runnable changed) {
        Label title = label("Shto në tavolinën " + t.id, "card-title");
        Label sum = label("", "order-total");
        Runnable paintSum = () -> sum.setText(Kit.lek(t.total()));
        paintSum.run();
        HBox head = new HBox(12, title, hgrow(), label("Totali", "muted"), sum);
        head.setAlignment(Pos.CENTER_LEFT);
        FlowPane tiles = new FlowPane(12, 12);
        String[] cat = {"Të gjitha"};
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            tiles.getChildren().clear();
            for (MenuPages.Dish d : menu) {
                if (!cat[0].equals("Të gjitha") && !d.category.equals(cat[0])) continue;
                StackPane pic = d.photo != null ? com.hms.desktop.ui.kit.Picture.photo(d.photo, 150, 84)
                        : com.hms.desktop.ui.kit.Picture.of(d.icon, d.tint, 150, 84);
                long inOrder = t.order.stream().filter(l -> l.dish == d).mapToInt(l -> l.qty).sum();
                if (inOrder > 0) {
                    Label badge = label("× " + inOrder, "pick-badge");
                    StackPane.setAlignment(badge, Pos.TOP_RIGHT);
                    StackPane.setMargin(badge, new javafx.geometry.Insets(6));
                    pic.getChildren().add(badge);
                }
                VBox tile = new VBox(6, pic, label(d.name, "order-name"), label(d.available ? Kit.lek(d.price) : "E mbaruar", "muted-small"));
                tile.getStyleClass().add("pick-tile");
                if (!d.available) tile.getStyleClass().add("pick-off");
                tile.setPrefWidth(166);
                tile.setOnMouseClicked(e -> {
                    if (!d.available) return;
                    add(t, d);
                    paintSum.run();
                    changed.run();
                    paint[0].run();
                    Kit.toast(tiles, "+1 " + d.name);
                });
                tiles.getChildren().add(tile);
            }
        };
        List<String> cats = new ArrayList<>(List.of("Të gjitha"));
        menu.stream().map(d -> d.category).distinct().forEach(cats::add);
        HBox chips = Kit.chips(cats, c -> { cat[0] = c; paint[0].run(); });
        paint[0].run();
        Button done = Kit.button("Mbaro", Icon.CHECK, "primary-button");
        done.setOnAction(e -> com.hms.desktop.ui.Focus.close());
        HBox foot = new HBox(hgrow(), done);
        return new VBox(16, head, chips, tiles, foot);
    }

    private static void newBooking(Node owner, List<Table> tables, List<Booking> books, Runnable render) {
        TextField name = new TextField();
        name.setPromptText("Emri");
        TextField phone = new TextField();
        phone.setPromptText("Telefoni");
        Spinner<Integer> people = new Spinner<>(1, 20, 2);
        ComboBox<String> time = new ComboBox<>();
        for (int hh = 12; hh <= 23; hh++) { time.getItems().add(String.format("%02d:00", hh)); time.getItems().add(String.format("%02d:30", hh)); }
        time.setValue("20:00");
        ComboBox<String> table = new ComboBox<>();
        Runnable fill = () -> {
            table.getItems().setAll(tables.stream().filter(t -> t.state == State.FREE && t.seats >= people.getValue()).map(t -> t.id + " · " + t.zone + " · " + t.seats + " vende").toList());
            table.getSelectionModel().selectFirst();
        };
        people.valueProperty().addListener((o, a, b) -> fill.run());
        fill.run();
        TextField note = new TextField();
        note.setPromptText("Shënim, p.sh. ditëlindje");
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.add(Kit.field("Emri", name), 0, 0);
        g.add(Kit.field("Telefoni", phone), 1, 0);
        g.add(Kit.field("Sa veta", people), 0, 1);
        g.add(Kit.field("Ora", time), 1, 1);
        g.add(Kit.field("Tavolina (vetëm të lirat që nxënë)", table), 0, 2, 2, 1);
        g.add(Kit.field("Shënim", note), 0, 3, 2, 1);
        if (!Kit.ask(owner, "Rezervim i ri", "Rezervo tavolinë", g, "Rezervo")) return;
        if (name.getText().isBlank() || table.getValue() == null) { Kit.toast(owner, "Shkruaj emrin dhe zgjidh tavolinën"); return; }
        String id = table.getValue().split(" ")[0];
        Booking b = new Booking(time.getValue(), name.getText().trim(), people.getValue(), id, phone.getText().trim(), note.getText().trim());
        books.add(b);
        tables.stream().filter(t -> t.id.equals(id)).findFirst().ifPresent(t -> t.state = State.RESERVED);
        Kit.toast(owner, "Tavolina " + id + " u rezervua për " + b.name + " në " + b.time);
        render.run();
    }
}
