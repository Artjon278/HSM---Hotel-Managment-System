package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import com.hms.desktop.ui.pages.HotelData.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Dhomat: every room is a plain tile with a small state dot (green free, red taken, yellow booked
 * for today, grey waiting for a clean), floor by floor.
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

        render[0] = () -> {
            floors.getChildren().clear();
            for (int f = 1; f <= 4; f++) {
                if (floor[0] != 0 && floor[0] != f) continue;
                final int fl = f;
                List<Room> here = h.rooms.stream().filter(r -> r.floor == fl && shown.contains(r.state)
                        && Kit.matches(query[0], r.number, r.kind, h.current(r).map(s -> s.guest).orElse(""))).toList();
                if (here.isEmpty()) continue;
                long free = h.rooms.stream().filter(r -> r.floor == fl && r.state == RoomState.FREE).count();
                FlowPane doors = new FlowPane(14, 16);
                for (Room r : here) {
                    doors.getChildren().add(door(r, r == selected[0], () -> {
                        selected[0] = r;
                        show(detail, r, go, render[0]);
                        render[0].run();
                    }));
                }
                HBox head = new HBox(10, label("Kati " + f, "floor-title"), Kit.pill(free + " të lira", free > 0 ? Tone.OK : Tone.NEUTRAL));
                head.setAlignment(Pos.CENTER_LEFT);
                floors.getChildren().add(new VBox(12, head, doors));
            }
            if (floors.getChildren().isEmpty()) floors.getChildren().add(Kit.empty("Asnjë dhomë", "Provo një filtër tjetër."));
            paintStateCards(stateCards, h, shown, render[0]);
            if (selected[0] != null) show(detail, selected[0], go, render[0]);
        };
        render[0].run();

        HBox floorChips = Kit.chips(List.of("Të gjitha katet", "Kati 1", "Kati 2", "Kati 3", "Kati 4"), c -> {
            floor[0] = c.startsWith("Kati") ? Integer.parseInt(c.substring(5)) : 0;
            render[0].run();
        });
        VBox left = card(18, Layouts.toolbar(floorChips, legend()), floors);
        VBox view = new VBox(16, stateCards, new Columns(HomePage.STACK, new double[]{8, 4}, left, detail));
        return PageSpec.of("Dhomat", view)
                .search("Kërko dhomë ose mysafir…", q -> { query[0] = q; render[0].run(); })
                .action("Rezervim i ri", () -> go.accept(Section.RESERVATIONS));
    }

    /** The four states as large toggles: count, a small door, and a click shows or hides them. */
    private static void paintStateCards(HBox box, HotelData h, Set<RoomState> shown, Runnable render) {
        box.getChildren().clear();
        for (RoomState st : RoomState.values()) {
            Region mini = new Region();
            mini.getStyleClass().addAll("room-dot", "door-" + st.name().toLowerCase());
            VBox text = new VBox(2, label(st.label, "stat-label"), Kit.countUp(label(String.valueOf(h.count(st)), "stat-value"), "rooms:" + st.label));
            HBox g = new HBox(14, mini, text);
            g.setAlignment(Pos.CENTER_LEFT);
            ToggleButton b = new ToggleButton(null, g);
            b.getStyleClass().addAll("state-card");
            b.setSelected(shown.contains(st));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setAccessibleText(st.label + ": " + h.count(st) + (b.isSelected() ? ", shfaqen" : ", fshehur"));
            Tooltip.install(b, new Tooltip(b.isSelected() ? "Kliko për t'i fshehur" : "Kliko për t'i shfaqur"));
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setOnAction(e -> {
                if (b.isSelected()) shown.add(st); else if (shown.size() > 1) shown.remove(st); else b.setSelected(true);
                render.run();
            });
            box.getChildren().add(b);
        }
    }

    private static Node legend() {
        HBox l = new HBox(14);
        for (RoomState st : RoomState.values()) {
            Region d = new Region();
            d.getStyleClass().addAll("room-dot", "door-" + st.name().toLowerCase());
            HBox item = new HBox(6, d, label(st.label, "muted-small"));
            item.setAlignment(Pos.CENTER_LEFT);
            l.getChildren().add(item);
        }
        l.setAlignment(Pos.CENTER_RIGHT);
        return l;
    }

    /**
     * A room as a plain tile: the number, a small dot and word for its state, and its type.
     * The tooltip says who is in it or what it costs.
     */
    static Node door(Room r, boolean selected, Runnable onClick) {
        String st = r.state.name().toLowerCase();
        Region dot = new Region();
        dot.getStyleClass().addAll("room-dot", "door-" + st);
        Label number = label(r.number, "room-number");
        HBox state = new HBox(6, dot, label(r.state.label, "room-state"));
        state.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(6, number, state, label(r.kind, "muted-small"));
        box.getStyleClass().add("room-tile");
        if (selected) box.getStyleClass().add("room-selected");
        box.setFocusTraversable(true);
        box.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        box.setAccessibleText("Dhoma " + r.number + ", " + r.state.label);
        box.setPrefWidth(112);
        box.setMinWidth(112);
        box.setOnMouseClicked(e -> { box.requestFocus(); onClick.run(); });
        box.setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ENTER, SPACE -> onClick.run();
                default -> { }
            }
        });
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
