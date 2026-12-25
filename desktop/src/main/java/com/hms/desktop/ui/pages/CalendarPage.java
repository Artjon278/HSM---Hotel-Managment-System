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
        render[0] = () -> {
            range.setText(RANGE.format(start[0]) + " – " + RANGE.format(start[0].plusDays(DAYS - 1)));
            grid.getChildren().setAll(header(start[0]));
            rows.clear();
            for (Room r : h.rooms) {
                if (floor[0] != 0 && r.floor != floor[0]) continue;
                List<Stay> mine = h.stays.stream().filter(s -> s.room.equals(r.number) && s.state != StayState.CANCELLED).toList();
                if (!query[0].isBlank() && !Kit.matches(query[0], r.number) && mine.stream().noneMatch(s -> Kit.matches(query[0], s.guest))) continue;
                HBox row = row(r, mine, start[0], picked[0], s -> {
                    picked[0] = s;
                    ReservationsPage.show(detail, s, go, render[0]);
                    render[0].run();
                }, new Drag(h, rows, start[0], render[0]));
                rows.add(row);
                grid.getChildren().add(row);
            }
            if (grid.getChildren().size() == 1) grid.getChildren().add(Kit.empty("Asnjë dhomë", "Provo një kat tjetër."));
        };
        render[0].run();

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
        HBox nav = new HBox(8, prev, range, next, today);
        nav.setAlignment(Pos.CENTER_LEFT);

        HBox floors = Kit.chips(List.of("Kati 1", "Kati 2", "Kati 3", "Kati 4", "Të gjitha"), c -> {
            floor[0] = c.startsWith("Kati") ? Integer.parseInt(c.substring(5)) : 0;
            render[0].run();
        });
        HBox legend = new HBox(16, legendItem("stay-left", "Mbaruar"), legendItem("stay-in", "Brenda"), legendItem("stay-coming", "Rezervuar"));
        legend.setAlignment(Pos.CENTER_LEFT);

        HBox bar = new HBox(16, nav, hgrow(), legend);
        bar.setAlignment(Pos.CENTER_LEFT);
        HBox floorRow = new HBox(12, floors, hgrow(), label("Tërhiq rezervimin për ta lëvizur, skajin për ta zgjatur", "muted-small"));
        floorRow.setAlignment(Pos.CENTER_LEFT);
        VBox calendar = card(16, bar, floorRow, grid);
        VBox view = new VBox(24, summary(h), new Columns(1100, new double[]{9, 3.4}, calendar, detail));
        return PageSpec.of("Kalendari", view)
                .search("Kërko mysafir ose dhomë…", q -> { query[0] = q; render[0].run(); })
                .action("Rezervim i ri", () -> go.accept(Section.RESERVATIONS))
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

    private static Node header(LocalDate start) {
        Days days = new Days();
        for (int i = 0; i < DAYS; i++) {
            LocalDate d = start.plusDays(i);
            String wd = WD.format(d);
            VBox cell = new VBox(0, label(wd.substring(0, 1).toUpperCase(Kit.SQ) + wd.substring(1), "week-day"), label(String.valueOf(d.getDayOfMonth()), "week-num"));
            cell.setAlignment(Pos.CENTER);
            cell.getStyleClass().add("cal-head");
            if (d.equals(TODAY)) cell.getStyleClass().add("cal-today-head");
            if (d.getDayOfWeek().getValue() >= 6) cell.getStyleClass().add("cal-weekend");
            days.add(i, 1, cell);
        }
        Label corner = label("Dhoma", "th");
        corner.setMinWidth(NAME_W);
        corner.setPrefWidth(NAME_W);
        HBox.setHgrow(days, Priority.ALWAYS);
        HBox h = new HBox(corner, days);
        h.setAlignment(Pos.BOTTOM_LEFT);
        h.getStyleClass().add("cal-header");
        return h;
    }

    private static HBox row(Room r, List<Stay> stays, LocalDate start, Stay picked, Consumer<Stay> onPick, Drag drag) {
        Days days = new Days();
        for (int i = 0; i < DAYS; i++) {
            Region cell = new Region();
            cell.getStyleClass().add("cal-cell");
            LocalDate d = start.plusDays(i);
            if (d.equals(TODAY)) cell.getStyleClass().add("cal-today");
            if (d.getDayOfWeek().getValue() >= 6) cell.getStyleClass().add("cal-weekend");
            days.add(i, 1, cell);
        }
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
            word.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
            VBox lines = new VBox(1, nameL, word);
            lines.setAlignment(Pos.CENTER_LEFT);
            lines.setMinWidth(0);
            bar.setGraphic(lines);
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
        row.getProperties().put("room", r);
        return row;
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
                boolean bar = n.getStyleClass().contains("stay-bar");
                double pad = bar ? 6 : 0;
                n.resizeRelocate(s[0] * w + (bar ? 2 : 0), pad, s[1] * w - (bar ? 4 : 0), h - pad * 2);
                // a short stay shows initials ("E.H."); the full name is in the tooltip
                if (bar && n instanceof Label l && l.getProperties().get("full") instanceof String full)
                {
                    boolean narrow = s[1] * w - 4 < 74;
                    if (l.getProperties().get("name") instanceof Label nl) nl.setText(narrow ? initials(full) : full);
                    if (l.getProperties().get("word") instanceof Label wl) { wl.setVisible(!narrow); wl.setManaged(!narrow); }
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
