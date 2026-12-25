package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import com.hms.desktop.ui.pages.HotelData.*;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Dhomat: every room is a door, coloured by its state (green free, red taken, yellow booked
 * for today, grey waiting for a clean), floor by floor. A door opens a little under the mouse.
 * Click one to see the guest and what to do next; that card stays in view while scrolling.
 */
final class RoomsPage {

    static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Kit.SQ);

    private RoomsPage() {}

    static PageSpec create(Consumer<Section> go) {
        HotelData h = HotelData.get();
        VBox floors = new VBox(18);
        Layouts.Detail detail = new Layouts.Detail("Kliko një derë për të parë dhomën.");
        Set<RoomState> shown = EnumSet.allOf(RoomState.class);
        int[] floor = {0};
        String[] query = {""};
        Room[] selected = {h.rooms.stream().filter(r -> r.state == RoomState.RESERVED).findFirst().orElse(null)};
        Runnable[] render = new Runnable[1];
        HBox stateCards = new HBox(12);
        // the day the doors show: today by default, any day ahead or behind from the ribbon
        java.time.LocalDate[] date = {HotelData.TODAY};
        java.time.LocalDate[] ribbonStart = {HotelData.TODAY};
        if (Integer.getInteger("hms.roomday") != null) date[0] = HotelData.TODAY.plusDays(Integer.getInteger("hms.roomday")); // check flag
        HBox ribbon = new HBox(8);
        Label dayNote = label("", "date-note");
        boolean[] syncing = {false};
        DatePicker[] pickRef = {null};
        dayNote.setWrapText(true);

        render[0] = () -> {
            floors.getChildren().clear();
            for (int f = 1; f <= 4; f++) {
                if (floor[0] != 0 && floor[0] != f) continue;
                final int fl = f;
                java.time.LocalDate d = date[0];
                List<Room> here = h.rooms.stream().filter(r -> r.floor == fl && shown.contains(stateOn(h, r, d))
                        && Kit.matches(query[0], r.number, r.kind, guestOn(h, r, d))).toList();
                if (here.isEmpty()) continue;
                long free = h.rooms.stream().filter(r -> r.floor == fl && stateOn(h, r, d) == RoomState.FREE).count();
                FlowPane doors = new FlowPane(14, 16);
                for (Room r : here) {
                    Room shownRoom = d.equals(HotelData.TODAY) ? r : new Room(r.number, r.kind, r.floor, r.beds, r.price, stateOn(h, r, d));
                    Node dn = door(shownRoom, r == selected[0], () -> {
                        selected[0] = r;
                        render[0].run();
                    });
                    if (!d.equals(HotelData.TODAY)) {
                        Stay on = stayOn(h, r, d);
                        Tooltip t = new Tooltip(on != null ? on.guest + " · " + DAY.format(on.from) + " – " + DAY.format(on.to)
                                : "E lirë më " + DAY.format(d) + " · " + Kit.lek(r.price) + " nata");
                        t.setShowDelay(Duration.millis(350));
                        Tooltip.install(dn, t);
                    }
                    doors.getChildren().add(dn);
                }
                HBox head = new HBox(10, label("Kati " + f, "floor-title"), Kit.pill(free + " të lira", free > 0 ? Tone.OK : Tone.NEUTRAL));
                head.setAlignment(Pos.CENTER_LEFT);
                floors.getChildren().add(new VBox(12, head, doors));
            }
            if (floors.getChildren().isEmpty()) floors.getChildren().add(Kit.empty("Asnjë dhomë", "Provo një filtër tjetër."));
            paintStateCards(stateCards, h, shown, render[0], date[0]);
            paintRibbon(ribbon, h, date, ribbonStart, render[0]);
            boolean today = date[0].equals(HotelData.TODAY);
            dayNote.setText(today ? "" : "Po shikon dhomat për " + LONG.format(date[0])
                    + ". Check-in, check-out dhe pastrimi bëhen te “Sot”.");
            if (pickRef[0] != null && !date[0].equals(pickRef[0].getValue())) {
                syncing[0] = true;
                pickRef[0].setValue(date[0]);
                syncing[0] = false;
            }
            dayNote.setVisible(!today);
            dayNote.setManaged(!today);
            if (selected[0] != null) {
                if (today) show(detail, selected[0], go, render[0]);
                else showOn(detail, selected[0], date[0], () -> { date[0] = HotelData.TODAY; ribbonStart[0] = HotelData.TODAY; render[0].run(); });
            }
        };
        render[0].run();

        HBox floorChips = Kit.chips(List.of("Të gjitha katet", "Kati 1", "Kati 2", "Kati 3", "Kati 4"), c -> {
            floor[0] = c.startsWith("Kati") ? Integer.parseInt(c.substring(5)) : 0;
            render[0].run();
        });
        Button back = Kit.button(null, Icon.CHEVRON_LEFT, "white-button");
        back.getStyleClass().add("icon-button");
        back.setAccessibleText("Ditët para");
        back.setOnAction(e -> { ribbonStart[0] = ribbonStart[0].minusDays(7); render[0].run(); });
        Button fwd = Kit.button(null, Icon.CHEVRON_RIGHT, "white-button");
        fwd.getStyleClass().add("icon-button");
        fwd.setAccessibleText("Ditët pas");
        fwd.setOnAction(e -> { ribbonStart[0] = ribbonStart[0].plusDays(7); render[0].run(); });
        Button todayBtn = Kit.button("Sot", null, "soft-button");
        todayBtn.setOnAction(e -> { date[0] = HotelData.TODAY; ribbonStart[0] = HotelData.TODAY; render[0].run(); });
        DatePicker pick = new DatePicker(date[0]);
        pick.getStyleClass().add("date-pick");
        pick.setPrefWidth(140);
        DateTimeFormatter dmy = DateTimeFormatter.ofPattern("d.M.yyyy");
        pick.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(java.time.LocalDate d) { return d == null ? "" : dmy.format(d); }
            @Override public java.time.LocalDate fromString(String t) {
                try { return t == null || t.isBlank() ? null : java.time.LocalDate.parse(t.trim(), dmy); }
                catch (java.time.format.DateTimeParseException ex) { return null; }
            }
        });
        pick.setPromptText("Zgjidh datën");
        pickRef[0] = pick;
        pick.setOnAction(e -> {
            if (syncing[0] || pick.getValue() == null) return;
            date[0] = pick.getValue();
            ribbonStart[0] = date[0];
            render[0].run();
        });
        for (Node n : ribbon.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        HBox.setHgrow(ribbon, Priority.ALWAYS);
        HBox dateHead = new HBox(8, new VBox(2, label("Data", "card-title"), label("Dyert tregojnë gjendjen për ditën që zgjedh", "muted-small")),
                hgrow(), back, fwd, todayBtn, pick);
        dateHead.setAlignment(Pos.CENTER_LEFT);
        VBox dateBox = new VBox(12, dateHead, ribbon, dayNote);
        HBox legendRow = (HBox) legend();
        legendRow.setAlignment(Pos.CENTER_LEFT);
        VBox left = card(18, dateBox, new Separator(), new VBox(12, floorChips, legendRow), floors);
        VBox view = new VBox(24, stateCards, new Columns(HomePage.STACK, new double[]{8, 4}, left, detail));
        return PageSpec.of("Dhomat", view)
                .search("Kërko dhomë ose mysafir…", q -> { query[0] = q; render[0].run(); })
                .action("Rezervim i ri", () -> go.accept(Section.RESERVATIONS));
    }

    static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("EEEE, d MMMM", Kit.SQ);

    /** The stay that holds the room on the night of {@code d}, if any. */
    static Stay stayOn(HotelData h, Room r, java.time.LocalDate d) {
        return h.stays.stream().filter(s -> s.room.equals(r.number) && s.state != StayState.CANCELLED
                && !s.from.isAfter(d) && s.to.isAfter(d)).findFirst().orElse(null);
    }

    /** Today: the room's live state. Another day: taken if a guest is (or was) in it, booked if one is coming, else free. */
    static RoomState stateOn(HotelData h, Room r, java.time.LocalDate d) {
        if (d.equals(HotelData.TODAY)) return r.state;
        Stay s = stayOn(h, r, d);
        if (s == null) return RoomState.FREE;
        return s.state == StayState.IN_HOUSE || s.state == StayState.LEFT ? RoomState.OCCUPIED : RoomState.RESERVED;
    }

    private static String guestOn(HotelData h, Room r, java.time.LocalDate d) {
        if (d.equals(HotelData.TODAY)) return h.current(r).map(s -> s.guest).orElse("");
        Stay s = stayOn(h, r, d);
        return s == null ? "" : s.guest;
    }

    /** Seven days as chips: weekday, date and how many rooms are free that night. */
    private static void paintRibbon(HBox ribbon, HotelData h, java.time.LocalDate[] date, java.time.LocalDate[] start, Runnable render) {
        ribbon.getChildren().clear();
        DateTimeFormatter wd = DateTimeFormatter.ofPattern("EEE", Kit.SQ);
        for (int i = 0; i < 7; i++) {
            java.time.LocalDate d = start[0].plusDays(i);
            long free = h.rooms.stream().filter(r -> stateOn(h, r, d) == RoomState.FREE).count();
            String w = wd.format(d);
            Label top = label(d.equals(HotelData.TODAY) ? "Sot" : w.substring(0, 1).toUpperCase(Kit.SQ) + w.substring(1).replace(".", ""), "day-chip-week");
            Label num = label(d.getDayOfMonth() + " " + DateTimeFormatter.ofPattern("MMM", Kit.SQ).format(d).replace(".", ""), "day-chip-num");
            Label f = label(free + " të lira", "day-chip-free", free == 0 ? "day-chip-full" : "day-chip-open");
            VBox c = new VBox(1, top, num, f);
            c.setAlignment(Pos.CENTER_LEFT);
            c.setMinWidth(Region.USE_PREF_SIZE);
            ToggleButton b = new ToggleButton(null, c);
            b.getStyleClass().add("day-chip");
            if (d.equals(HotelData.TODAY)) b.getStyleClass().add("day-chip-today");
            b.setSelected(d.equals(date[0]));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setAccessibleText(LONG.format(d) + ", " + free + " dhoma të lira");
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setOnAction(e -> { date[0] = d; render.run(); });
            ribbon.getChildren().add(b);
        }
    }

    /** The room on another day: who holds it then, or that it is free, and when it is taken next. */
    static void showOn(Layouts.Detail detail, Room r, java.time.LocalDate d, Runnable backToToday) {
        HotelData h = HotelData.get();
        RoomState st = stateOn(h, r, d);
        HBox top = new HBox(10, label("Dhoma " + r.number, "detail-title"), hgrow(), Kit.pill(st.label, st.tone));
        top.setAlignment(Pos.CENTER_LEFT);
        Label when = label(LONG.format(d).substring(0, 1).toUpperCase(Kit.SQ) + LONG.format(d).substring(1), "muted");
        VBox info = new VBox(8, Kit.kv("Lloji", r.kind + " · " + r.beds + (r.beds == 1 ? " shtrat" : " shtretër")),
                Kit.kv("Çmimi për natë", Kit.lek(r.price)), Kit.kv("Kati", String.valueOf(r.floor)));
        List<Node> nodes = new ArrayList<>(List.of(top, when, info, new Separator()));
        Stay s = stayOn(h, r, d);
        if (s != null) {
            nodes.add(guestBlock(s));
        } else {
            Optional<Stay> after = h.stays.stream().filter(x -> x.room.equals(r.number) && x.state != StayState.CANCELLED && x.from.isAfter(d))
                    .min(Comparator.comparing(x -> x.from));
            nodes.add(statusLine(Icon.CHECK, after.map(x -> "E lirë deri më " + DAY.format(x.from) + " (" + x.guest + ")")
                    .orElse("E lirë, pa rezervime më pas")));
        }
        nodes.add(wide(Kit.button("Kthehu te sot", Icon.CALENDAR, "soft-button"), b -> backToToday.run()));
        detail.show(nodes.toArray(Node[]::new));
    }

    /** The four states as large toggles: count, a small door, and a click shows or hides them. */
    private static void paintStateCards(HBox box, HotelData h, Set<RoomState> shown, Runnable render, java.time.LocalDate d) {
        box.getChildren().clear();
        for (RoomState st : RoomState.values()) {
            Region mini = new Region();
            mini.getStyleClass().addAll("door-mini", "door-" + st.name().toLowerCase());
            VBox text = new VBox(2, label(st.label, "stat-label"), Kit.countUp(label(String.valueOf(count(h, st, d)), "stat-value"), "rooms:" + st.label));
            HBox g = new HBox(14, mini, text);
            g.setAlignment(Pos.CENTER_LEFT);
            ToggleButton b = new ToggleButton(null, g);
            b.getStyleClass().addAll("state-card");
            b.setSelected(shown.contains(st));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setAccessibleText(st.label + ": " + count(h, st, d) + (b.isSelected() ? ", shfaqen" : ", fshehur"));
            Tooltip.install(b, new Tooltip(b.isSelected() ? "Kliko për t'i fshehur" : "Kliko për t'i shfaqur"));
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setOnAction(e -> {
                if (b.isSelected()) shown.add(st); else if (shown.size() > 1) shown.remove(st); else b.setSelected(true);
                render.run();
            });
            box.getChildren().add(b);
        }
    }

    private static long count(HotelData h, RoomState st, java.time.LocalDate d) {
        return h.rooms.stream().filter(r -> stateOn(h, r, d) == st).count();
    }

    private static Node legend() {
        HBox l = new HBox(14);
        for (RoomState st : RoomState.values()) {
            Region d = new Region();
            d.getStyleClass().addAll("legend-door", "door-" + st.name().toLowerCase());
            HBox item = new HBox(6, d, label(st.label, "muted-small"));
            item.setAlignment(Pos.CENTER_LEFT);
            l.getChildren().add(item);
        }
        l.setAlignment(Pos.CENTER_RIGHT);
        return l;
    }

    private static final double LEAF_W = 54, LEAF_H = 80;

    /**
     * A modern flat door: a slim frame, the room behind, a leaf with two grooves, a bar handle and a
     * number plate, and a small light above that shows the state. Under the mouse it answers by state:
     * a free room opens wide (the room is lit), a booked one opens half, a taken one stays shut and its
     * "Mos shqetëso" tag swings, a room waiting for a clean stays shut and its tag swings too.
     */
    static Node door(Room r, boolean selected, Runnable onClick) {
        String st = r.state.name().toLowerCase();

        Region inside = new Region();
        inside.getStyleClass().addAll("door-inside", "door-inside-" + st);
        Region floorLight = new Region();
        floorLight.getStyleClass().add("door-floor-light");
        floorLight.setMaxHeight(14);
        StackPane.setAlignment(floorLight, Pos.BOTTOM_CENTER);
        floorLight.setOpacity(0);
        StackPane room = new StackPane(inside, floorLight);

        // the leaf
        Region groove1 = new Region(), groove2 = new Region();
        groove1.getStyleClass().add("door-groove");
        groove2.getStyleClass().add("door-groove");
        groove1.setPrefSize(LEAF_W - 18, 26);
        groove2.setPrefSize(LEAF_W - 18, 26);
        groove1.setMaxSize(LEAF_W - 18, 26);
        groove2.setMaxSize(LEAF_W - 18, 26);
        StackPane.setAlignment(groove1, Pos.TOP_CENTER);
        StackPane.setAlignment(groove2, Pos.BOTTOM_CENTER);
        StackPane.setMargin(groove1, new javafx.geometry.Insets(24, 0, 0, 0));
        StackPane.setMargin(groove2, new javafx.geometry.Insets(0, 0, 8, 0));
        Label plate = label(r.number, "door-number");
        StackPane.setAlignment(plate, Pos.TOP_CENTER);
        StackPane.setMargin(plate, new javafx.geometry.Insets(6, 0, 0, 0));
        Region handle = new Region();
        handle.getStyleClass().add("door-handle");
        handle.setMaxSize(3, 18);
        handle.setPrefSize(3, 18);
        StackPane.setAlignment(handle, Pos.CENTER_RIGHT);
        StackPane.setMargin(handle, new javafx.geometry.Insets(5, 6, 0, 0));
        StackPane leaf = new StackPane(groove1, groove2, plate, handle);
        leaf.getStyleClass().addAll("door-leaf", "door-" + st);
        leaf.setMinSize(LEAF_W, LEAF_H);
        leaf.setPrefSize(LEAF_W, LEAF_H);
        leaf.setMaxSize(LEAF_W, LEAF_H);
        StackPane.setAlignment(leaf, Pos.TOP_LEFT);

        // the tag on the handle, for rooms that should stay closed
        Label tag = null;
        if (r.state == RoomState.OCCUPIED || r.state == RoomState.DIRTY) {
            tag = label(r.state == RoomState.OCCUPIED ? "Mos\nshqetëso" : "Për\npastrim", "door-tag", "door-tag-" + st);
            tag.setAlignment(Pos.CENTER);
            tag.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            tag.setMinSize(30, 22);
            tag.setMaxSize(30, 22);
            StackPane.setAlignment(tag, Pos.CENTER_RIGHT);
            StackPane.setMargin(tag, new javafx.geometry.Insets(32, -9, 0, 0));
        }

        StackPane frame = new StackPane(room, leaf);
        if (tag != null) frame.getChildren().add(tag);
        frame.getStyleClass().add("door-frame");
        if (selected) frame.getStyleClass().add("door-selected");
        frame.setMinSize(LEAF_W + 8, LEAF_H + 8);
        frame.setPrefSize(LEAF_W + 8, LEAF_H + 8);
        frame.setMaxSize(LEAF_W + 8, LEAF_H + 8);

        Region lamp = new Region();
        lamp.getStyleClass().addAll("door-lamp", "door-lamp-" + st);
        lamp.setMinSize(14, 3);
        lamp.setMaxSize(14, 3);

        Label state = label(r.state.label, "door-state", "door-state-" + st);
        Label kind = label(r.kind, "muted-small");
        VBox box = new VBox(5, lamp, frame, state, kind);
        box.setAlignment(Pos.TOP_CENTER);
        box.getStyleClass().add("door");
        box.setFocusTraversable(true);
        box.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        box.setAccessibleText("Dhoma " + r.number + ", " + r.state.label);
        box.setPrefWidth(80);

        // the swing: a perspective so the leaf comes towards you as it opens
        javafx.beans.property.DoubleProperty open = new javafx.beans.property.SimpleDoubleProperty(0);
        javafx.scene.effect.ColorAdjust shade = new javafx.scene.effect.ColorAdjust();
        javafx.scene.effect.PerspectiveTransform pt = new javafx.scene.effect.PerspectiveTransform();
        pt.setInput(shade);
        Runnable apply = () -> {
            double p = open.get();
            if (p <= 0.001) { leaf.setEffect(null); floorLight.setOpacity(0); return; }
            double right = LEAF_W * (1 - 0.86 * p);
            double lift = 7 * p;
            pt.setUlx(0); pt.setUly(0);
            pt.setLlx(0); pt.setLly(LEAF_H);
            pt.setUrx(right); pt.setUry(-lift);
            pt.setLrx(right); pt.setLry(LEAF_H + lift);
            shade.setBrightness(-0.28 * p);
            leaf.setEffect(pt);
            floorLight.setOpacity(p);
        };
        open.addListener((o, x, y) -> apply.run());

        double target = switch (r.state) { case FREE -> 1.0; case RESERVED -> 0.5; default -> 0; };
        Timeline[] anim = {null};
        Label swingTag = tag;
        javafx.scene.transform.Rotate tagTurn = new javafx.scene.transform.Rotate(0, 15, 0);
        if (swingTag != null) swingTag.getTransforms().add(tagTurn);
        box.setOnMouseEntered(e -> {
            if (anim[0] != null) anim[0].stop();
            if (target > 0) {
                anim[0] = new Timeline(new KeyFrame(Duration.millis(380), new KeyValue(open, target, Interpolator.SPLINE(0.2, 0.8, 0.2, 1))));
            } else {
                // stays shut: the tag swings and the door gives a small locked shake
                anim[0] = new Timeline(
                        new KeyFrame(Duration.ZERO, new KeyValue(tagTurn.angleProperty(), 0), new KeyValue(frame.translateXProperty(), 0)),
                        new KeyFrame(Duration.millis(90), new KeyValue(tagTurn.angleProperty(), 14), new KeyValue(frame.translateXProperty(), 1.5)),
                        new KeyFrame(Duration.millis(200), new KeyValue(tagTurn.angleProperty(), -10), new KeyValue(frame.translateXProperty(), -1.5)),
                        new KeyFrame(Duration.millis(320), new KeyValue(tagTurn.angleProperty(), 6), new KeyValue(frame.translateXProperty(), 0.8)),
                        new KeyFrame(Duration.millis(460), new KeyValue(tagTurn.angleProperty(), 0, Interpolator.EASE_OUT), new KeyValue(frame.translateXProperty(), 0)));
            }
            anim[0].play();
        });
        box.setOnMouseExited(e -> {
            if (target <= 0) return;
            if (anim[0] != null) anim[0].stop();
            anim[0] = new Timeline(new KeyFrame(Duration.millis(260), new KeyValue(open, 0, Interpolator.EASE_IN)));
            anim[0].play();
        });
        box.setOnMouseClicked(e -> { box.requestFocus(); onClick.run(); });
        box.setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ENTER, SPACE -> onClick.run();
                default -> { }
            }
        });
        if (Boolean.getBoolean("hms.doors")) open.set(target); // check flag: show every door as under the mouse
        String tip = HotelData.get().current(r).map(s -> s.guest + " · " + DAY.format(s.from) + " – " + DAY.format(s.to))
                .orElse(r.state == RoomState.FREE ? "E lirë · " + Kit.lek(r.price) + " nata" : r.state.label);
        Tooltip t = new Tooltip(tip);
        t.setShowDelay(Duration.millis(350));
        Tooltip.install(box, t);
        return box;
    }

    static void show(Layouts.Detail detail, Room r, Consumer<Section> go, Runnable render) {
        HotelData h = HotelData.get();
        Label title = label("Dhoma " + r.number, "detail-title");
        HBox top = new HBox(10, title, hgrow(), Kit.pill(r.state.label, r.state.tone));
        top.setAlignment(Pos.CENTER_LEFT);
        VBox info = new VBox(8, Kit.kv("Lloji", r.kind + " · " + r.beds + (r.beds == 1 ? " shtrat" : " shtretër")),
                Kit.kv("Çmimi për natë", Kit.lek(r.price)), Kit.kv("Kati", String.valueOf(r.floor)));
        List<Node> nodes = new ArrayList<>(List.of(top, info, new Separator()));

        Optional<Stay> cur = h.current(r);
        if (cur.isPresent()) {
            Stay s = cur.get();
            nodes.add(guestBlock(s));
        } else {
            h.next(r).ifPresentOrElse(
                    n -> nodes.add(new VBox(6, label("Mysafiri i radhës", "group-title"), label(n.guest + " · mbërrin " + DAY.format(n.from), "muted"))),
                    () -> nodes.add(label("Asnjë rezervim këtë javë.", "muted")));
        }
        if (r.state == RoomState.DIRTY || r.clean == Clean.WORKING || r.clean == Clean.QUEUE) {
            String c = switch (r.clean) {
                case WORKING -> "Po pastrohet nga " + r.cleaner;
                case QUEUE -> r.daily ? "Në radhë për pastrimin ditor" : "Në radhë për pastrim";
                case DONE -> "U pastrua sot";
                default -> "";
            };
            if (!c.isEmpty()) nodes.add(statusLine(Icon.HOUSEKEEPING, c));
        }

        VBox actions = new VBox(8);
        switch (r.state) {
            case OCCUPIED -> cur.ifPresent(s -> {
                actions.getChildren().add(wide(Kit.button("Bëj check-out", Icon.CHECK_OUT, "primary-button"), b -> {
                    Runnable undo = h.snapshot(s);
                    Kit.toast(b, s.guest + " u largua. Dhoma " + r.number + " shkoi te Pastrimi", () -> { undo.run(); render.run(); });
                    h.checkOut(s);
                    render.run();
                }));
                actions.getChildren().add(wide(Kit.button("Shkruaji mysafirit", Icon.MESSAGES, "soft-button"), b -> go.accept(Section.MESSAGES)));
            });
            case RESERVED -> cur.ifPresent(s -> {
                actions.getChildren().add(wide(Kit.button("Bëj check-in", Icon.CHECK_IN, "primary-button"), b -> {
                    Runnable undo = h.snapshot(s);
                    Kit.toast(b, s.guest + " hyri në dhomën " + r.number, () -> { undo.run(); render.run(); });
                    h.checkIn(s);
                    render.run();
                }));
                actions.getChildren().add(wide(Kit.button("Anulo rezervimin", null, "ghost-danger"), b -> {
                    if (!Kit.confirm(b, "Anulo rezervimin", s.guest + " · " + s.code + ", " + s.nights() + " netë në dhomën " + r.number
                            + ".\nMysafiri njoftohet dhe dhoma lirohet. Kjo nuk zhbëhet.", "Anulo, kthe " + Kit.lek(s.total))) return;
                    h.cancel(s);
                    Kit.toast(b, "Rezervimi i " + s.guest + " u anulua");
                    render.run();
                }));
            });
            case FREE -> actions.getChildren().add(wide(Kit.button("Vendos mysafir tani", Icon.PLUS, "primary-button"), b -> {
                TextField name = new TextField();
                name.setPromptText("Emri dhe mbiemri");
                Spinner<Integer> nights = new Spinner<>(1, 30, 2);
                nights.setEditable(true);
                VBox form = new VBox(12, Kit.field("Mysafiri", name), Kit.field("Netë", nights));
                if (Kit.ask(b, "Mysafir pa rezervim", "Dhoma " + r.number, form, "Bëj check-in") && !name.getText().isBlank()) {
                    Stay s = new Stay("R-" + (5000 + h.stays.size()), name.getText().trim(), "Shqipëri", r.number,
                            HotelData.TODAY, HotelData.TODAY.plusDays(nights.getValue()), Math.min(r.beds, 2), "Në recepsion",
                            r.price * nights.getValue(), StayState.IN_HOUSE, "", "");
                    Runnable undoRoom = h.snapshot(r);
                    h.stays.add(s);
                    h.checkIn(s);
                    Kit.toast(b, s.guest + " hyri në dhomën " + r.number, () -> { h.stays.remove(s); undoRoom.run(); render.run(); });
                    render.run();
                }
            }));
            case DIRTY -> {
                actions.getChildren().add(wide(Kit.button("Hap Pastrimin", Icon.HOUSEKEEPING, "primary-button"), b -> go.accept(Section.HOUSEKEEPING)));
                actions.getChildren().add(wide(Kit.button("Shëno si të pastër", Icon.CHECK, "soft-button"), b -> {
                    Runnable undo = h.snapshot(r);
                    h.finishClean(r);
                    Kit.toast(b, "Dhoma " + r.number + " është gati", () -> { undo.run(); render.run(); });
                    render.run();
                }));
            }
        }
        nodes.add(vgrow());
        nodes.add(actions);
        detail.show(nodes.toArray(Node[]::new));
    }

    /** Guest, dates and how far into the stay we are. */
    static VBox guestBlock(Stay s) {
        HBox who = new HBox(10, Kit.avatar(s.guest, 40),
                new VBox(2, label(s.guest, "td-strong"), label(s.country + " · " + s.guests + (s.guests == 1 ? " person" : " persona"), "muted-small")));
        who.setAlignment(Pos.CENTER_LEFT);
        int nights = Math.max(1, s.nights());
        long gone = Math.max(0, Math.min(nights, java.time.temporal.ChronoUnit.DAYS.between(s.from, HotelData.TODAY)));
        Region fill = new Region();
        fill.getStyleClass().addAll("hbar-fill", "fill-warn");
        StackPane track = new StackPane(fill);
        track.getStyleClass().add("hbar-track");
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.04, gone / (double) nights)));
        HBox dates = new HBox(label(DAY.format(s.from), "muted-small"), hgrow(), label(nights + (nights == 1 ? " natë" : " netë"), "muted-small"), hgrow(), label(DAY.format(s.to), "muted-small"));
        VBox v = new VBox(10, label("Mysafiri", "group-title"), who, new VBox(6, track, dates),
                Kit.kv("Rezervimi", s.code + " · " + s.channel), Kit.kv("Totali", Kit.lek(s.total)));
        if (!s.phone.isEmpty()) v.getChildren().add(Kit.kv("Telefoni", s.phone));
        if (!s.note.isEmpty()) v.getChildren().add(statusLine(Icon.ALERT, s.note));
        return v;
    }

    static HBox statusLine(Icon icon, String text) {
        Label l = label(text, "note-text");
        l.setWrapText(true);
        HBox h = new HBox(8, Icons.of(icon, 16), l);
        h.setAlignment(Pos.TOP_LEFT);
        h.getStyleClass().add("note-line");
        return h;
    }

    static Button wide(Button b, Consumer<Button> onClick) {
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> onClick.accept(b));
        return b;
    }
}
