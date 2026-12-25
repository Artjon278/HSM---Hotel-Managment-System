package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.pages.HotelData.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;
import static com.hms.desktop.ui.pages.HotelData.TODAY;

/**
 * Kalendari: one row per room, one column per day, each stay a bar across its nights.
 * Grey: the guest has left. Yellow: in the house now. Green: coming. Today has its own column line.
 * Click a bar to see the booking on the right. Drag a bar up or down to move it to another room,
 * sideways to move its dates, or drag its right edge to make the stay longer or shorter; while
 * dragging, the row it would land in turns green (free) or red (taken). A toast offers "Zhbëj".
 */
final class CalendarPage {

    private static final int DAYS = 14;
    private static final double NAME_W = 92;
    private static final DateTimeFormatter WD = DateTimeFormatter.ofPattern("EEE", Kit.SQ);
    private static final DateTimeFormatter RANGE = DateTimeFormatter.ofPattern("d MMMM", Kit.SQ);

    private CalendarPage() {}

    static PageSpec create(Consumer<Section> go) {
        HotelData h = HotelData.get();
        LocalDate[] start = {TODAY.minusDays(3)};
        int[] floor = {1};
        String[] query = {""};
        Stay[] picked = {null};
        VBox grid = new VBox(0);
        Label range = label("", "week-range");
        Layouts.Detail detail = new Layouts.Detail("Kliko një rezervim në kalendar për ta parë.");
        Runnable[] render = new Runnable[1];

        List<HBox> rows = new ArrayList<>();
        StackPane summaryBox = new StackPane();
        render[0] = () -> {
            summaryBox.getChildren().setAll(summary(h));
            range.setText(RANGE.format(start[0]) + " – " + RANGE.format(start[0].plusDays(DAYS - 1)));
            grid.getChildren().setAll(header(h, start[0]));
            rows.clear();
            for (Room r : h.rooms) {
                if (floor[0] != 0 && r.floor != floor[0]) continue;
                List<Stay> mine = h.stays.stream().filter(s -> s.room.equals(r.number) && s.state != StayState.CANCELLED).toList();
                if (!query[0].isBlank() && !Kit.matches(query[0], r.number) && mine.stream().noneMatch(s -> Kit.matches(query[0], s.guest))) continue;
                HBox row = row(r, mine, start[0], picked[0], s -> {
                    picked[0] = s;
                    ReservationsPage.show(detail, s, go, render[0]);
                    render[0].run();
                }, new Drag(h, rows, start[0], render[0]), (from, to) -> book(grid, h, r, from, to, made -> {
                    picked[0] = made;
                    render[0].run();
                    if (made != null) ReservationsPage.show(detail, made, go, render[0]);
                }));
                rows.add(row);
                grid.getChildren().add(row);
            }
            if (grid.getChildren().size() == 1) grid.getChildren().add(Kit.empty("Asnjë dhomë", "Provo një kat tjetër."));
        };
        render[0].run();
        String calCheck = System.getProperty("hms.calcheck", "");
        if (!calCheck.isEmpty()) {
            javafx.animation.PauseTransition t = new javafx.animation.PauseTransition(javafx.util.Duration.millis(900));
            t.setOnFinished(ev -> {
                for (HBox rw : rows) {
                    Room r = (Room) rw.getProperties().get("room");
                    if (!freeFor(h, r.number, TODAY.plusDays(1), TODAY.plusDays(calCheck.equals("bad") ? 9 : 4))) {
                        if (!calCheck.equals("bad")) continue;
                    } else if (calCheck.equals("bad")) continue;
                    if (calCheck.equals("form")) {
                        javafx.application.Platform.runLater(() -> book(grid, h, r, TODAY.plusDays(1), TODAY.plusDays(4), m -> render[0].run()));
                    } else {
                        Node d = rw.getChildren().get(1);
                        @SuppressWarnings("unchecked") var pick = (java.util.function.BiConsumer<Integer, Integer>) d.getProperties().get("pick");
                        pick.accept(4, calCheck.equals("bad") ? 11 : 6);
                    }
                    break;
                }
            });
            t.play();
        }

        Button prev = Kit.button(null, Icon.CHEVRON_LEFT, "white-button");
        prev.getStyleClass().add("icon-button");
        prev.setAccessibleText("Java e kaluar");
        prev.setOnAction(e -> { start[0] = start[0].minusDays(7); render[0].run(); });
        Button next = Kit.button(null, Icon.CHEVRON_RIGHT, "white-button");
        next.getStyleClass().add("icon-button");
        next.setAccessibleText("Java tjetër");
        next.setOnAction(e -> { start[0] = start[0].plusDays(7); render[0].run(); });
        Button today = Kit.button("Sot", null, "soft-button");
        today.setOnAction(e -> { start[0] = TODAY.minusDays(3); render[0].run(); });
        DatePicker jump = datePicker(null);
        jump.setPromptText("Shko te data…");
        jump.getStyleClass().add("date-pick");
        jump.setPrefWidth(150);
        jump.setOnAction(e -> {
            if (jump.getValue() == null) return;
            start[0] = jump.getValue().minusDays(3);
            render[0].run();
        });
        range.setMinWidth(Region.USE_PREF_SIZE);
        HBox nav = new HBox(8, prev, range, next, today);
        nav.setAlignment(Pos.CENTER_LEFT);

        HBox floors = Kit.chips(List.of("Kati 1", "Kati 2", "Kati 3", "Kati 4", "Të gjitha"), c -> {
            floor[0] = c.startsWith("Kati") ? Integer.parseInt(c.substring(5)) : 0;
            render[0].run();
        });
        HBox legend = new HBox(16, legendItem("stay-left", "Mbaruar"), legendItem("stay-in", "Brenda"), legendItem("stay-coming", "Rezervuar"));
        legend.setAlignment(Pos.CENTER_LEFT);

        HBox bar = new HBox(16, nav, hgrow(), jump);
        bar.setAlignment(Pos.CENTER_LEFT);
        HBox floorRow = new HBox(12, floors, hgrow(), legend);
        floorRow.setAlignment(Pos.CENTER_LEFT);
        Label hint = label("Kliko ose tërhiq mbi ditët e lira të një dhome për rezervim të ri. Tërhiq një rezervim për ta lëvizur, skajin për ta zgjatur.", "muted-small");
        hint.setWrapText(true);
        VBox calendar = card(16, bar, floorRow, hint, grid);
        // the calendar takes the whole width; the booking panel opens on the right only when one is picked
        Button hide = Kit.button("Mbyll panelin", Icon.CLOSE, "link-button");
        HBox hideRow = new HBox(hgrow(), hide);
        hideRow.setAlignment(Pos.CENTER_RIGHT);
        VBox side = new VBox(8, hideRow, detail);
        side.setMinWidth(0);
        StackPane area = new StackPane();
        Runnable place = () -> {
            boolean open = !(detail.getChildren().size() == 1 && detail.getChildren().get(0) instanceof Label l && l.getStyleClass().contains("muted"));
            Node want = open ? new Columns(1100, new double[]{9, 3.4}, calendar, side) : calendar;
            if (area.getChildren().isEmpty() || (open != (area.getChildren().get(0) != calendar))) area.getChildren().setAll(want);
        };
        detail.getChildren().addListener((javafx.collections.ListChangeListener<Node>) c -> place.run());
        hide.setOnAction(e -> {
            Label empty = label("Kliko një rezervim në kalendar për ta parë.", "muted");
            empty.setWrapText(true);
            detail.show(empty);
        });
        place.run();
        if (Boolean.getBoolean("hms.calshow"))   // check runs only: open the panel with a booking
            javafx.application.Platform.runLater(() -> h.stays.stream().filter(x -> x.state == StayState.CONFIRMED).findFirst()
                    .ifPresent(x -> ReservationsPage.show(detail, x, go, render[0])));
        VBox view = new VBox(24, summaryBox, area);
        return PageSpec.of("Kalendari", view)
                .search("Kërko mysafir ose dhomë…", q -> { query[0] = q; render[0].run(); })
                .action("Rezervim i ri", () -> book(grid, h, null, TODAY, TODAY.plusDays(1), made -> {
                    picked[0] = made;
                    if (made != null) start[0] = made.from.minusDays(3);
                    render[0].run();
                    if (made != null) ReservationsPage.show(detail, made, go, render[0]);
                }))
                .key("LEFT", prev::fire)
                .key("RIGHT", next::fire)
                .key("T", today::fire);
    }

    private static Node summary(HotelData h) {
        long left = h.stays.stream().filter(s -> s.state == StayState.LEFT && !s.to.isBefore(TODAY.minusDays(3))).count();
        long in = h.stays.stream().filter(s -> s.state == StayState.IN_HOUSE).count();
        long coming = h.stays.stream().filter(s -> (s.state == StayState.CONFIRMED || s.state == StayState.PENDING) && !s.from.isAfter(TODAY.plusDays(7))).count();
        return Kit.stats(Kit.stat("U larguan (3 ditë)", String.valueOf(left), "Me gri në kalendar", Kit.Tone.NEUTRAL),
                Kit.stat("Brenda tani", String.valueOf(in), "Me të verdhë", Kit.Tone.WARN),
                Kit.stat("Vijnë këtë javë", String.valueOf(coming), "Me jeshile", Kit.Tone.OK),
                Kit.stat("E zënë sonte", Math.round(100.0 * h.occupiedOn(TODAY) / h.rooms.size()) + "%", h.occupiedOn(TODAY) + " nga " + h.rooms.size() + " dhoma", Kit.Tone.ACCENT));
    }

    private static Node legendItem(String cls, String text) {
        Region sw = new Region();
        sw.getStyleClass().addAll("stay-swatch", cls);
        HBox b = new HBox(6, sw, label(text, "legend-name"));
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL yyyy", Kit.SQ);

    /** Months on top, then each day with how full the hotel is that night (a small bar and the share). */
    private static Node header(HotelData h, LocalDate start) {
        Days months = new Days();
        months.setMinHeight(26);
        months.setPrefHeight(26);
        int i0 = 0;
        for (int i = 1; i <= DAYS; i++) {
            if (i == DAYS || start.plusDays(i).getMonthValue() != start.plusDays(i0).getMonthValue()) {
                String m = MONTH.format(start.plusDays(i0));
                Label l = label(m.substring(0, 1).toUpperCase(Kit.SQ) + m.substring(1), "cal-month");
                l.setMinWidth(0);
                l.setMaxWidth(Double.MAX_VALUE);
                l.setMaxHeight(Double.MAX_VALUE);
                months.add(i0, i - i0, l);
                i0 = i;
            }
        }
        Days days = new Days();
        days.setMinHeight(84);
        days.setPrefHeight(84);
        int total = Math.max(1, h.rooms.size());
        for (int i = 0; i < DAYS; i++) {
            LocalDate d = start.plusDays(i);
            String wd = WD.format(d);
            long taken = h.occupiedOn(d);
            int pct = (int) Math.round(100.0 * taken / total);
            Region fill = new Region();
            fill.getStyleClass().addAll("cal-load-fill", pct >= 90 ? "cal-load-high" : pct >= 60 ? "cal-load-mid" : "cal-load-low");
            fill.setMaxWidth(Region.USE_PREF_SIZE);
            Region track = new Region();
            track.getStyleClass().add("cal-load-track");
            StackPane load = new StackPane(track, fill);
            load.setAlignment(Pos.CENTER_LEFT);
            load.setMaxWidth(30);
            load.setPrefWidth(30);
            fill.prefWidthProperty().bind(load.widthProperty().multiply(Math.min(1, pct / 100.0)));
            Label share = label(pct + "%", "cal-load-pct");
            VBox cell = new VBox(1, label(wd.substring(0, 1).toUpperCase(Kit.SQ) + wd.substring(1), "week-day"),
                    label(String.valueOf(d.getDayOfMonth()), "week-num"), load, share);
            VBox.setMargin(load, new javafx.geometry.Insets(5, 0, 0, 0));
            cell.setAlignment(Pos.CENTER);
            cell.getStyleClass().add("cal-head");
            Tooltip t = new Tooltip(RoomsPage.DAY.format(d) + " · " + taken + " nga " + total + " dhoma të zëna");
            t.setShowDelay(javafx.util.Duration.millis(120));
            Tooltip.install(cell, t);
            if (d.equals(TODAY)) cell.getStyleClass().add("cal-today-head");
            if (d.getDayOfWeek().getValue() >= 6) cell.getStyleClass().add("cal-weekend");
            days.add(i, 1, cell);
        }
        Label corner = label("Dhoma", "th");
        Label load = label("E zënë", "muted-small");
        VBox cornerBox = new VBox(2, corner, load);
        cornerBox.setAlignment(Pos.BOTTOM_LEFT);
        cornerBox.setPadding(new javafx.geometry.Insets(0, 0, 8, 0));
        cornerBox.setMinWidth(NAME_W);
        cornerBox.setPrefWidth(NAME_W);
        HBox.setHgrow(days, Priority.ALWAYS);
        HBox.setHgrow(months, Priority.ALWAYS);
        Region pad = new Region();
        pad.setMinWidth(NAME_W);
        HBox top = new HBox(pad, months);
        HBox row = new HBox(cornerBox, days);
        row.setAlignment(Pos.BOTTOM_LEFT);
        VBox head = new VBox(4, top, row);
        head.getStyleClass().add("cal-header");
        return head;
    }

    private static HBox row(Room r, List<Stay> stays, LocalDate start, Stay picked, Consumer<Stay> onPick, Drag drag,
                            java.util.function.BiConsumer<LocalDate, LocalDate> onBook) {
        Days days = new Days();
        for (int i = 0; i < DAYS; i++) {
            Region cell = new Region();
            cell.getStyleClass().add("cal-cell");
            LocalDate d = start.plusDays(i);
            if (d.equals(TODAY)) cell.getStyleClass().add("cal-today");
            if (d.getDayOfWeek().getValue() >= 6) cell.getStyleClass().add("cal-weekend");
            if (d.isBefore(TODAY)) cell.getStyleClass().add("cal-past");
            days.add(i, 1, cell);
        }
        // click a free day, or drag across free days, to book this room for those nights
        Label band = label("", "cal-pick");
        band.setMouseTransparent(true);
        band.setVisible(false);
        band.setMinWidth(0);
        band.setMaxWidth(Double.MAX_VALUE);
        band.setMaxHeight(Double.MAX_VALUE);
        band.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        int[] sel = {-1, -1};
        java.util.function.ToIntFunction<javafx.scene.input.MouseEvent> dayAt = e -> {
            double x = days.sceneToLocal(e.getSceneX(), e.getSceneY()).getX();
            return (int) Math.max(0, Math.min(DAYS - 1, Math.floor(x / days.dayWidth())));
        };
        Runnable paint = () -> {
            int a = Math.min(sel[0], sel[1]), b = Math.max(sel[0], sel[1]);
            LocalDate from = start.plusDays(a), to = start.plusDays(b + 1);
            boolean clash = from.isBefore(TODAY) || stays.stream().anyMatch(x -> x.from.isBefore(to) && x.to.isAfter(from));
            double[] span = (double[]) band.getProperties().get("span");
            span[0] = a + 0.5;
            span[1] = Math.min(DAYS, b + 1.5) - span[0];
            int n = b - a + 1;
            band.setText(clash ? (from.isBefore(TODAY) ? "Data ka kaluar" : "E zënë") : n + (n == 1 ? " natë" : " netë"));
            band.getStyleClass().setAll("label", "cal-pick", clash ? "cal-pick-bad" : "cal-pick-ok");
            band.setVisible(true);
            days.requestLayout();
        };
        // check flag hms.calcheck: shows the band as if the user dragged over these days
        days.getProperties().put("pick", (java.util.function.BiConsumer<Integer, Integer>) (a, b) -> { sel[0] = a; sel[1] = b; paint.run(); });
        days.setOnMousePressed(e -> {
            if (insideBar(e) || e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            sel[0] = sel[1] = dayAt.applyAsInt(e);
            paint.run();
        });
        days.setOnMouseDragged(e -> {
            if (sel[0] < 0) return;
            sel[1] = dayAt.applyAsInt(e);
            paint.run();
        });
        days.setOnMouseReleased(e -> {
            if (sel[0] < 0) return;
            int a = Math.min(sel[0], sel[1]), b = Math.max(sel[0], sel[1]);
            sel[0] = sel[1] = -1;
            band.setVisible(false);
            onBook.accept(start.plusDays(a), start.plusDays(b + 1));
        });
        LocalDate end = start.plusDays(DAYS);
        for (Stay s : stays) {
            if (!s.to.isAfter(start) || !s.from.isBefore(end)) continue;
            // a bar runs from the afternoon of arrival to the morning of departure
            double a = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(start, s.from) + 0.5);
            double b = Math.min(DAYS, java.time.temporal.ChronoUnit.DAYS.between(start, s.to) + 0.5);
            String cls = switch (s.state) {
                case LEFT -> "stay-left";
                case IN_HOUSE -> "stay-in";
                default -> "stay-coming";
            };
            Label bar = label(null, "stay-bar", cls);
            Label nameL = label(s.guest, "stay-name");
            nameL.setMinWidth(0);
            nameL.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
            // the state is written on the bar too, under the name
            Label word = label(switch (s.state) {
                case LEFT -> "Mbaruar";
                case IN_HOUSE -> "Brenda";
                case PENDING -> "Pa konfirmuar";
                default -> "Rezervuar";
            }, "stay-word");
            word.setMinWidth(0);
            word.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
            VBox lines = new VBox(1, nameL, word);
            lines.setAlignment(Pos.CENTER_LEFT);
            lines.setMinWidth(0);
            Label avatar = label(initials(s.guest).replace(".", ""), "stay-avatar");
            avatar.setMinSize(26, 26);
            avatar.setMaxSize(26, 26);
            avatar.setAlignment(Pos.CENTER);
            HBox inner = new HBox(8, avatar, lines);
            inner.setAlignment(Pos.CENTER_LEFT);
            inner.setMinWidth(0);
            bar.getProperties().put("avatar", avatar);
            bar.setGraphic(inner);
            bar.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
            bar.setAlignment(Pos.CENTER_LEFT);
            bar.getProperties().put("name", nameL);
            bar.getProperties().put("word", word);
            if (s == picked) bar.getStyleClass().add("stay-picked");
            if (s.state == StayState.PENDING) bar.getStyleClass().add("stay-pending");
            bar.setMinWidth(0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setMaxHeight(Double.MAX_VALUE);
            Tooltip t = new Tooltip(s.guest + " · " + s.state.label + "\n" + RoomsPage.DAY.format(s.from) + " – " + RoomsPage.DAY.format(s.to) + " · " + s.channel);
            t.setShowDelay(javafx.util.Duration.millis(120));
            bar.setTooltip(t);
            bar.getProperties().put("full", s.guest);
            days.add(a, b - a, bar);
            drag.attach(bar, s, days, onPick);
        }
        days.add(0, 0, band); // last, so the band shows over the bookings it would clash with
        Label name = label(r.number, "cal-room");
        Region dot = new Region();
        dot.getStyleClass().addAll("legend-door", "door-" + r.state.name().toLowerCase());
        HBox nameBox = new HBox(8, dot, new VBox(0, name, label(r.kind, "muted-small")));
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setMinWidth(NAME_W);
        nameBox.setPrefWidth(NAME_W);
        HBox.setHgrow(days, Priority.ALWAYS);
        HBox row = new HBox(nameBox, days);
        row.getStyleClass().add("cal-row");
        days.getStyleClass().add("cal-days");
        row.getProperties().put("room", r);
        return row;
    }

    private static boolean insideBar(javafx.scene.input.MouseEvent e) {
        for (Node n = e.getPickResult().getIntersectedNode(); n != null; n = n.getParent())
            if (n.getStyleClass().contains("stay-bar")) return true;
        return false;
    }

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("d.M.yyyy");

    static DatePicker datePicker(LocalDate value) {
        DatePicker p = new DatePicker(value);
        p.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(LocalDate d) { return d == null ? "" : DMY.format(d); }
            @Override public LocalDate fromString(String t) {
                try { return t == null || t.isBlank() ? null : LocalDate.parse(t.trim(), DMY); }
                catch (java.time.format.DateTimeParseException ex) { return null; }
            }
        });
        p.setPromptText("d.M.vvvv");
        return p;
    }

    private static boolean freeFor(HotelData h, String room, LocalDate from, LocalDate to) {
        return h.stays.stream().noneMatch(x -> x.room.equals(room) && x.state != StayState.CANCELLED
                && x.from.isBefore(to) && x.to.isAfter(from));
    }

    /**
     * The booking form opened from the calendar: the room and the dates come from where the user
     * clicked or dragged, and can still be changed here. Nights and price update as they change.
     */
    private static void book(Node owner, HotelData h, Room clicked, LocalDate from0, LocalDate to0, Consumer<Stay> done) {
        if (from0.isBefore(TODAY)) {
            Kit.toast(owner, "Nuk bëhet rezervim për një datë që ka kaluar");
            return;
        }
        if (clicked != null && !freeFor(h, clicked.number, from0, to0)) {
            Kit.toast(owner, "Dhoma " + clicked.number + " është e zënë në këto data. Zgjidh ditë të lira.");
            return;
        }
        javafx.scene.control.TextField name = new javafx.scene.control.TextField();
        name.setPromptText("Emri dhe mbiemri");
        javafx.scene.control.ComboBox<Room> room = new javafx.scene.control.ComboBox<>();
        room.getItems().setAll(h.rooms);
        room.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Room r) { return r == null ? "" : r.number + " · " + r.kind; }
            @Override public Room fromString(String t) { return null; }
        });
        room.setValue(clicked != null ? clicked : h.rooms.stream()
                .filter(x -> freeFor(h, x.number, from0, to0)).findFirst().orElse(h.rooms.get(0)));
        DatePicker from = datePicker(from0), to = datePicker(to0);
        javafx.scene.control.Spinner<Integer> people = new javafx.scene.control.Spinner<>(1, 12, Math.min(2, room.getValue().beds));
        javafx.scene.control.ComboBox<String> channel = new javafx.scene.control.ComboBox<>();
        channel.getItems().addAll("Direkt", "Telefon", "Booking.com", "Airbnb", "Expedia");
        channel.getSelectionModel().selectFirst();
        javafx.scene.control.ComboBox<String> state = new javafx.scene.control.ComboBox<>();
        state.getItems().addAll("Rezervuar", "Pa konfirmuar");
        state.getSelectionModel().selectFirst();
        Label sum = label("", "book-sum");
        Label warn = label("", "book-warn");
        warn.setWrapText(true);
        Runnable update = () -> {
            Room r = room.getValue();
            LocalDate a = from.getValue(), b = to.getValue();
            if (r == null || a == null || b == null || !b.isAfter(a)) {
                sum.setText("—");
                warn.setText("Data e largimit duhet të jetë pas mbërritjes.");
                return;
            }
            long n = java.time.temporal.ChronoUnit.DAYS.between(a, b);
            sum.setText(n + (n == 1 ? " natë" : " netë") + "  ·  " + Kit.lek(r.price * n));
            warn.setText(a.isBefore(TODAY) ? "Mbërritja ka kaluar."
                    : freeFor(h, r.number, a, b) ? "" : "Dhoma " + r.number + " është e zënë në këto data.");
        };
        room.valueProperty().addListener((o, x, y) -> update.run());
        from.valueProperty().addListener((o, x, y) -> {
            if (y != null && to.getValue() != null && !to.getValue().isAfter(y)) to.setValue(y.plusDays(1));
            update.run();
        });
        to.valueProperty().addListener((o, x, y) -> update.run());
        update.run();

        javafx.scene.layout.GridPane g = new javafx.scene.layout.GridPane();
        g.setHgap(14);
        g.setVgap(14);
        g.add(Kit.field("Mysafiri", name), 0, 0, 2, 1);
        g.add(Kit.field("Dhoma", room), 0, 1);
        g.add(Kit.field("Persona", people), 1, 1);
        g.add(Kit.field("Mbërrin", from), 0, 2);
        g.add(Kit.field("Largohet", to), 1, 2);
        g.add(Kit.field("Kanali", channel), 0, 3);
        g.add(Kit.field("Gjendja", state), 1, 3);
        HBox total = new HBox(10, label("Gjithsej", "muted-small"), hgrow(), sum);
        total.setAlignment(Pos.CENTER_LEFT);
        total.getStyleClass().add("book-total");
        g.add(new VBox(8, total, warn), 0, 4, 2, 1);
        javafx.application.Platform.runLater(name::requestFocus);

        // check flag hms.popup=date|combo|spin: opens that control's popup once the form is up
        String pop = System.getProperty("hms.popup", "");
        if (!pop.isEmpty()) {
            javafx.animation.PauseTransition t = new javafx.animation.PauseTransition(javafx.util.Duration.millis(900));
            t.setOnFinished(ev -> { if (pop.equals("date")) from.show(); else if (pop.equals("combo")) channel.show(); else room.show(); });
            t.play();
        }
        String head = "Rezervim i ri · Dhoma " + room.getValue().number;
        if (!Kit.ask(owner, "Rezervim i ri", head, g, "Ruaj rezervimin")) return;
        Room r = room.getValue();
        LocalDate a = from.getValue(), b = to.getValue();
        if (name.getText().isBlank() || r == null || a == null || b == null || !b.isAfter(a)) {
            Kit.toast(owner, "Plotëso emrin dhe datat");
            return;
        }
        if (a.isBefore(TODAY) || !freeFor(h, r.number, a, b)) {
            Kit.toast(owner, "Dhoma " + r.number + " nuk është e lirë në këto data. Rezervimi nuk u ruajt.");
            return;
        }
        long n = java.time.temporal.ChronoUnit.DAYS.between(a, b);
        Stay s = new Stay("R-" + (5000 + h.stays.size()), name.getText().trim(), "Shqipëri", r.number, a, b,
                people.getValue(), channel.getValue(), r.price * n,
                state.getValue().equals("Rezervuar") ? StayState.CONFIRMED : StayState.PENDING, "", "");
        h.stays.add(0, s);
        RoomState before = r.state;
        // same rule as the booking form on Rezervimet: arriving tonight makes the door "E rezervuar"
        if (a.equals(TODAY) && r.state == RoomState.FREE) r.state = RoomState.RESERVED;
        done.accept(s);
        Kit.toast(owner, "Rezervimi për " + s.guest + " u ruajt · Dhoma " + r.number + ", " + DMY.format(a) + " – " + DMY.format(b), () -> {
            h.stays.remove(s);
            r.state = before;
            done.accept(null);
        });
    }

    /** Lays children over day columns: each child has a start (in days) and a length. */
    private static final class Days extends Region {
        private final List<double[]> spans = new ArrayList<>();

        void add(double from, double len, Region n) {
            double[] span = {from, len};
            spans.add(span);
            n.getProperties().put("span", span);
            getChildren().add(n);
        }

        double dayWidth() {
            return getWidth() / DAYS;
        }

        Days() {
            setMinWidth(0);
            setPrefHeight(56);
            setMinHeight(56);
        }

        @Override
        protected void layoutChildren() {
            double w = getWidth() / DAYS, h = getHeight();
            for (int i = 0; i < getChildren().size(); i++) {
                Node n = getChildren().get(i);
                double[] s = spans.get(i);
                boolean bar = n.getStyleClass().contains("stay-bar") || n.getStyleClass().contains("cal-pick");
                double pad = bar ? 6 : 0;
                n.resizeRelocate(s[0] * w + (bar ? 2 : 0), pad, s[1] * w - (bar ? 4 : 0), h - pad * 2);
                // a short stay shows initials ("E.H."); the full name is in the tooltip
                if (bar && n instanceof Label l && l.getProperties().get("full") instanceof String full)
                {
                    boolean narrow = s[1] * w - 4 < 74;
                    if (l.getProperties().get("name") instanceof Label nl) nl.setText(narrow ? initials(full) : full);
                    if (l.getProperties().get("word") instanceof Label wl) { wl.setVisible(!narrow); wl.setManaged(!narrow); }
                    // the round initials only where the full name still has room beside them
                    if (l.getProperties().get("avatar") instanceof Label av) { boolean room = s[1] * w - 4 >= 120; av.setVisible(room); av.setManaged(room); }
                }
            }
        }
    }

    private static String initials(String name) {
        StringBuilder b = new StringBuilder();
        for (String w : name.trim().split("\\s+")) if (!w.isEmpty()) b.append(Character.toUpperCase(w.charAt(0))).append('.');
        return b.toString();
    }

    /**
     * Moving a stay with the mouse. Pressing and letting go without moving still opens the
     * booking. A stay that has ended cannot move; a guest in the house can change room but not
     * the night they arrived.
     */
    private static final class Drag {
        private final HotelData h;
        private final List<HBox> rows;
        private final LocalDate start;
        private final Runnable render;

        Drag(HotelData h, List<HBox> rows, LocalDate start, Runnable render) {
            this.h = h; this.rows = rows; this.start = start; this.render = render;
        }

        void attach(Label bar, Stay s, Days days, Consumer<Stay> onPick) {
            boolean locked = s.state == StayState.LEFT;
            double[] press = new double[2];
            boolean[] moved = {false}, resize = {false};
            double[] span = (double[]) bar.getProperties().get("span");
            double[] origLen = {0};
            Object[] target = {null};
            int[] shift = {0};
            if (!locked) {
                bar.setOnMouseMoved(e -> bar.setCursor(e.getX() > bar.getWidth() - 9 ? javafx.scene.Cursor.E_RESIZE : javafx.scene.Cursor.OPEN_HAND));
            }
            bar.setOnMousePressed(e -> {
                press[0] = e.getSceneX();
                press[1] = e.getSceneY();
                moved[0] = false;
                resize[0] = !locked && e.getX() > bar.getWidth() - 9;
                origLen[0] = span[1];
                target[0] = null;
                shift[0] = 0;
            });
            bar.setOnMouseDragged(e -> {
                if (locked) return;
                double dx = e.getSceneX() - press[0], dy = e.getSceneY() - press[1];
                if (!moved[0] && Math.hypot(dx, dy) < 4) return;
                moved[0] = true;
                double w = days.dayWidth();
                if (resize[0]) {
                    int add = (int) Math.round(dx / w);
                    long nights = s.nights() + add;
                    if (nights < 1) add = 1 - s.nights();
                    span[1] = origLen[0] + add;
                    shift[0] = add;
                    days.requestLayout();
                    mark(roomRow(s.room), free(s.room, s.from, s.to.plusDays(add), s));
                    return;
                }
                bar.setCursor(javafx.scene.Cursor.CLOSED_HAND);
                bar.setTranslateX(s.state == StayState.IN_HOUSE ? 0 : dx);
                bar.setTranslateY(dy);
                bar.toFront();
                bar.getStyleClass().add("stay-dragging");
                int d = s.state == StayState.IN_HOUSE ? 0 : (int) Math.round(dx / w);
                if (s.from.plusDays(d).isBefore(HotelData.TODAY) && s.state != StayState.IN_HOUSE) d = (int) java.time.temporal.ChronoUnit.DAYS.between(s.from, HotelData.TODAY);
                shift[0] = d;
                HBox over = rowAt(e.getSceneY());
                target[0] = over;
                if (over != null) {
                    Room r = (Room) over.getProperties().get("room");
                    mark(over, free(r.number, s.from.plusDays(d), s.to.plusDays(d), s));
                } else {
                    mark(null, false);
                }
            });
            bar.setOnMouseReleased(e -> {
                bar.setCursor(locked ? javafx.scene.Cursor.DEFAULT : javafx.scene.Cursor.OPEN_HAND);
                if (!moved[0]) { onPick.accept(s); return; }
                mark(null, false);
                if (resize[0]) {
                    int add = shift[0];
                    if (add == 0 || !free(s.room, s.from, s.to.plusDays(add), s)) { back(bar, span, origLen[0], days, add != 0, s.room); return; }
                    Runnable undo = h.snapshot(s);
                    LocalDate oldTo = s.to;
                    s.to = s.to.plusDays(add);
                    Kit.toast(bar, s.guest + (add > 0 ? " qëndron " : " ikën ") + "deri më " + RoomsPage.DAY.format(s.to)
                            + " (" + s.nights() + (s.nights() == 1 ? " natë)" : " netë)"), () -> { undo.run(); s.to = oldTo; render.run(); });
                    render.run();
                    return;
                }
                HBox over = (HBox) target[0];
                Room to = over == null ? null : (Room) over.getProperties().get("room");
                int d = shift[0];
                if (to == null || (to.number.equals(s.room) && d == 0)) { back(bar, span, origLen[0], days, false, null); return; }
                if (!free(to.number, s.from.plusDays(d), s.to.plusDays(d), s)) { back(bar, span, origLen[0], days, true, to.number); return; }
                Runnable undoStay = h.snapshot(s);
                Runnable undoTo = h.snapshot(to);
                Room from = h.room(s.room).orElse(null);
                boolean today = s.state == StayState.IN_HOUSE || (s.from.equals(HotelData.TODAY) && (s.state == StayState.CONFIRMED || s.state == StayState.PENDING));
                if (today && from != null && from != to) {
                    if (s.state == StayState.IN_HOUSE) { from.state = RoomState.DIRTY; from.clean = Clean.QUEUE; to.state = RoomState.OCCUPIED; }
                    else { if (from.state == RoomState.RESERVED) from.state = RoomState.FREE; if (to.state == RoomState.FREE) to.state = RoomState.RESERVED; }
                }
                String was = s.room;
                s.room = to.number;
                s.from = s.from.plusDays(d);
                s.to = s.to.plusDays(d);
                String what = !was.equals(to.number) ? s.guest + " u kalua në " + to.number : s.guest + " vjen më " + RoomsPage.DAY.format(s.from);
                Kit.toast(bar, what, () -> { undoTo.run(); undoStay.run(); render.run(); });
                render.run();
            });
        }

        /** True when nobody else sleeps in {@code room} on any night from {@code a} to {@code b}. */
        private boolean free(String room, LocalDate a, LocalDate b, Stay self) {
            if (!b.isAfter(a)) return false;
            return h.stays.stream().noneMatch(o -> o != self && o.room.equals(room) && o.state != StayState.CANCELLED
                    && o.from.isBefore(b) && a.isBefore(o.to));
        }

        private HBox rowAt(double sceneY) {
            for (HBox r : rows) {
                javafx.geometry.Bounds b = r.localToScene(r.getLayoutBounds());
                if (sceneY >= b.getMinY() && sceneY < b.getMaxY()) return r;
            }
            return null;
        }

        private HBox roomRow(String number) {
            return rows.stream().filter(r -> ((Room) r.getProperties().get("room")).number.equals(number)).findFirst().orElse(null);
        }

        private void mark(HBox row, boolean ok) {
            for (HBox r : rows) r.getStyleClass().removeAll("cal-drop-ok", "cal-drop-bad");
            if (row != null) row.getStyleClass().add(ok ? "cal-drop-ok" : "cal-drop-bad");
        }

        /** The drop was not allowed: the bar slides back and the toast says why. */
        private void back(Label bar, double[] span, double len, Days days, boolean taken, String room) {
            bar.getStyleClass().remove("stay-dragging");
            span[1] = len;
            days.requestLayout();
            javafx.animation.TranslateTransition t = new javafx.animation.TranslateTransition(javafx.util.Duration.millis(Kit.motion() ? 180 : 1), bar);
            t.setToX(0);
            t.setToY(0);
            t.play();
            if (taken) Kit.toast(bar, room == null ? "Ato data nuk janë të lira" : "Dhoma " + room + " është e zënë në ato data");
        }
    }
}
