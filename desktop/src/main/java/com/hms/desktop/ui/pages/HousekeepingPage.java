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

import java.time.Duration;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Pastrimi, in three parts: whose turn it is (the queue, built from the rooms: after a check-out
 * with a guest arriving today first, then other check-outs, then daily cleans of taken rooms),
 * what is being cleaned now and by whom, and what is finished today.
 */
final class HousekeepingPage {

    private HousekeepingPage() {}

    /** Why a room needs cleaning, and how urgent: lower comes first. */
    record Reason(String text, Tone tone, int rank) {}

    static Reason reason(HotelData h, Room r) {
        if (r.daily) return new Reason("Pastrim ditor", Tone.INFO, 3);
        boolean arriving = h.current(r).filter(Stay::arrivesToday).isPresent()
                || h.stays.stream().anyMatch(s -> s.room.equals(r.number) && s.arrivesToday());
        return arriving ? new Reason("Vjen mysafir sot", Tone.DANGER, 1) : new Reason("Pas largimit", Tone.WARN, 2);
    }

    static PageSpec create(Consumer<Section> go) {
        HotelData h = HotelData.get();
        String[] person = {"Të gjithë"};
        VBox body = new VBox(16);
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            List<Room> queue = h.rooms.stream().filter(r -> r.clean == Clean.QUEUE)
                    .sorted(Comparator.comparingInt((Room r) -> reason(h, r).rank()).thenComparing(r -> r.number)).toList();
            List<Room> working = h.rooms.stream().filter(r -> r.clean == Clean.WORKING && mine(r, person[0])).toList();
            List<Room> done = h.rooms.stream().filter(r -> r.clean == Clean.DONE && mine(r, person[0])).toList();
            long total = queue.size() + h.rooms.stream().filter(r -> r.clean == Clean.WORKING || r.clean == Clean.DONE).count();
            long finished = h.rooms.stream().filter(r -> r.clean == Clean.DONE).count();

            // progress for the day and each cleaner's load
            Region fill = new Region();
            fill.getStyleClass().addAll("hbar-fill", "fill-ok");
            StackPane track = new StackPane(fill);
            track.getStyleClass().addAll("hbar-track", "hbar-big");
            StackPane.setAlignment(fill, Pos.CENTER_LEFT);
            fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.02, finished / (double) Math.max(1, total))));
            HBox people = new HBox(10);
            for (String c : HotelData.CLEANERS) {
                long w = h.rooms.stream().filter(r -> c.equals(r.cleaner) && r.clean == Clean.WORKING).count();
                long d = h.rooms.stream().filter(r -> c.equals(r.cleaner) && r.clean == Clean.DONE).count();
                HBox p = new HBox(10, Kit.avatar(c, 34), new VBox(1, label(c, "td-strong"),
                        label(w > 0 ? "Po pastron · " + d + " gati" : d + " gati · e lirë", "muted-small")));
                p.setAlignment(Pos.CENTER_LEFT);
                p.getStyleClass().add("person-chip");
                if (w > 0) p.getStyleClass().add("person-busy");
                people.getChildren().add(p);
            }
            VBox progress = card(14, Kit.head("Sot", label(finished + " nga " + total + " dhoma gati", "pill")), track, people);

            Node queueCol = column("Radha", "Kush e ka radhën, sipas dhomave", queue.size(), "col-queue", Icon.CLOCK,
                    queue.stream().map(r -> queueCard(h, r, render[0])).toList(), "Asnjë dhomë në radhë");
            Node workCol = column("Po pastrohen", "Filluan", working.size(), "col-working", Icon.HOUSEKEEPING,
                    working.stream().map(r -> workingCard(h, r, render[0])).toList(), "Askush nuk po pastron tani");
            Node doneCol = column("Mbaruan", "Gati për mysafirin", done.size(), "col-done", Icon.CHECK,
                    done.stream().map(r -> doneCard(h, r, render[0])).toList(), "Ende asnjë sot");
            body.getChildren().setAll(progress, new Columns(900, new double[]{1, 1, 1}, queueCol, workCol, doneCol));
        };
        render[0].run();

        HBox chips = Kit.chips(List.of("Të gjithë", "Mira", "Teuta", "Arta"), p -> { person[0] = p; render[0].run(); });
        VBox view = new VBox(24, card(0, Layouts.toolbar(chips, label("Radha rregullohet vetë nga dhomat e zëna dhe largimet", "muted-small"))), body);
        return PageSpec.of("Pastrimi", view)
                .action("Hap dhomat", () -> go.accept(Section.ROOMS));
    }

    private static boolean mine(Room r, String person) {
        return person.equals("Të gjithë") || person.equals(r.cleaner);
    }

    private static Node column(String title, String sub, int count, String tone, Icon icon, List<Node> cards, String empty) {
        Label ic = new Label(null, Icons.of(icon, 18));
        ic.getStyleClass().add("col-icon");
        ic.setMinSize(36, 36);
        ic.setAlignment(Pos.CENTER);
        HBox head = new HBox(10, ic, new VBox(0, label(title, "board-title"), label(sub, "muted-small")), hgrow(), label(String.valueOf(count), "col-count"));
        head.setAlignment(Pos.CENTER_LEFT);
        VBox col = new VBox(10, head);
        col.getStyleClass().addAll("board-col", tone);
        col.setMinWidth(0);
        if (cards.isEmpty()) {
            Label none = label(empty, "muted");
            none.getStyleClass().add("board-empty");
            none.setMaxWidth(Double.MAX_VALUE);
            none.setAlignment(Pos.CENTER);
            col.getChildren().add(none);
        }
        col.getChildren().addAll(cards);
        return col;
    }

    private static HBox roomHead(Room r, Node right) {
        Label num = label(r.number, "clean-room");
        HBox top = new HBox(10, num, new VBox(1, label(r.kind, "td-strong"), label("Kati " + r.floor, "muted-small")), hgrow(), right);
        top.setAlignment(Pos.CENTER_LEFT);
        return top;
    }

    private static Node queueCard(HotelData h, Room r, Runnable render) {
        Reason why = reason(h, r);
        VBox v = new VBox(10, roomHead(r, Kit.pill(why.text(), why.tone())));
        h.stays.stream().filter(s -> s.room.equals(r.number) && s.arrivesToday()).findFirst()
                .ifPresent(s -> v.getChildren().add(RoomsPage.statusLine(Icon.CHECK_IN, s.guest + " mbërrin sot")));
        MenuButton start = new MenuButton("Fillo pastrimin");
        start.getStyleClass().addAll("soft-button", "menu-soft");
        start.setMaxWidth(Double.MAX_VALUE);
        for (String c : HotelData.CLEANERS) {
            MenuItem mi = new MenuItem(c);
            mi.setOnAction(e -> {
                Runnable undo = h.snapshot(r);
                Kit.toast(start, c + " filloi dhomën " + r.number, () -> { undo.run(); render.run(); });
                h.startClean(r, c);
                Kit.flip(start, render);
            });
            start.getItems().add(mi);
        }
        v.getChildren().add(start);
        v.getStyleClass().addAll("bcard", "clean-card");
        return Kit.flipId(v, "clean-" + r.number);
    }

    private static Node workingCard(HotelData h, Room r, Runnable render) {
        long mins = r.cleanStart == null ? 0 : Math.max(0, Duration.between(r.cleanStart, LocalTime.now()).toMinutes());
        Label time = label(r.cleanStart == null ? "" : "Nga " + r.cleanStart + " · " + mins + " min", mins > 45 ? "time-late" : "muted-small");
        HBox who = new HBox(8, Kit.avatar(r.cleaner, 24), label(r.cleaner, "muted-small"), hgrow(), Icons.of(Icon.CLOCK, 14), time);
        who.setAlignment(Pos.CENTER_LEFT);
        Button done = RoomsPage.wide(Kit.button("Mbaroi", Icon.CHECK, "primary-button"), b -> {
            Runnable undo = h.snapshot(r);
            Kit.toast(b, "Dhoma " + r.number + " është gati", () -> { undo.run(); render.run(); });
            h.finishClean(r);
            Kit.flip(b, render);
        });
        VBox v = new VBox(10, roomHead(r, Kit.pill(reason(h, r).text(), reason(h, r).tone())), who, done);
        v.getStyleClass().addAll("bcard", "clean-card", "clean-working");
        return Kit.flipId(v, "clean-" + r.number);
    }

    private static Node doneCard(HotelData h, Room r, Runnable render) {
        Button undo = Kit.button("Kthe", null, "mini-button");
        undo.setOnAction(e -> {
            r.clean = Clean.WORKING;
            if (r.cleanStart == null) r.cleanStart = LocalTime.now().withSecond(0).withNano(0);
            Kit.flip(undo, render);
        });
        HBox who = new HBox(8, Kit.avatar(r.cleaner == null ? "?" : r.cleaner, 24),
                label(r.cleaner == null ? "" : r.cleaner, "muted-small"), hgrow(), Kit.pill(r.state.label, r.state.tone));
        who.setAlignment(Pos.CENTER_LEFT);
        VBox v = new VBox(10, roomHead(r, undo), who);
        v.getStyleClass().addAll("bcard", "clean-card", "clean-done");
        return Kit.flipId(v, "clean-" + r.number);
    }
}
