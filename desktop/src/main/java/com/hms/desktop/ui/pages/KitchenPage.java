package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.LocalTime;
import java.util.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * Kuzhina, in the order work moves: new tickets wait, the cook starts one and ticks off each dish,
 * and a finished ticket goes to "Të bëra". Serving it clears it from the screen. "Shto porosi" adds
 * a ticket. The minutes on each ticket count up; red after 15.
 */
final class KitchenPage {

    private KitchenPage() {}

    enum Stage { NEW, COOKING, DONE }

    static final class Line {
        final String dish;
        final int qty;
        boolean done;
        Line(int qty, String dish) { this.qty = qty; this.dish = dish; }
    }

    static final class Ticket {
        final int number;
        final String table, waiter, note;
        final LocalTime placed;
        final List<Line> lines;
        Stage stage;
        /** Set when the ticket came from a table's order: marks those dishes served there. */
        Runnable onServed;
        /** Puts back what {@code onServed} changed, for "Zhbëj". */
        Runnable onUnserve;
        Ticket(int number, String table, String waiter, int minutesAgo, String note, Stage stage, Line... lines) {
            this.number = number; this.table = table; this.waiter = waiter; this.note = note; this.stage = stage;
            this.placed = LocalTime.now().minusMinutes(minutesAgo).withSecond(0).withNano(0);
            this.lines = new ArrayList<>(List.of(lines));
        }
        long minutes() { return Math.max(0, java.time.Duration.between(placed, LocalTime.now()).toMinutes()); }
    }

    private static List<Ticket> tickets;
    private static int served = 23;

    /**
     * A table sent its new dishes from Tavolinat: they arrive here as a new ticket, and when the
     * kitchen serves it, {@code onServed} marks them served on the table.
     */
    static Ticket send(String table, List<String[]> dishes, String note, Runnable onServed) {
        List<Ticket> list = sample();
        int number = list.stream().mapToInt(t -> t.number).max().orElse(1045) + 1;
        Ticket t = new Ticket(number, table, "Ti", 0, note, Stage.NEW,
                dishes.stream().map(d -> new Line(Integer.parseInt(d[0]), d[1])).toArray(Line[]::new));
        t.onServed = onServed;
        list.add(t);
        return t;
    }

    /** The kitchen's tickets, for Porositë: one flow from the order to the table. */
    static List<Ticket> tickets() {
        return sample();
    }

    /** Minutes after which a ticket turns amber, and red. The owner sets the second on the page. */
    static int late = 15;

    static int warn() {
        return Math.max(1, late - 5);
    }

    /** The dishes went to the table: the ticket leaves the kitchen, and its order and table hear of it. */
    static void serve(Ticket t) {
        sample().remove(t);
        served++;
        if (t.onServed != null) t.onServed.run();
    }

    static void unserve(Ticket t, Runnable undoServed) {
        if (!sample().contains(t)) sample().add(t);
        served--;
        if (undoServed != null) undoServed.run();
    }

    private static List<Ticket> sample() {
        if (tickets != null) return tickets;
        tickets = new ArrayList<>(List.of(
                new Ticket(1043, "T12", "Kejsi", 2, "Ditëlindje: tortë në 14:30", Stage.NEW, new Line(6, "Menu fikse"), new Line(1, "Sallatë pa qepë")),
                new Ticket(1044, "T7", "Ermal", 4, "", Stage.NEW, new Line(2, "Fërgesë"), new Line(1, "Tavë kosi"), new Line(1, "Sallatë fshati")),
                new Ticket(1045, "Tarraca 3", "Ermal", 1, "Pa gluten", Stage.NEW, new Line(2, "Pastë pa gluten")),
                new Ticket(1040, "Tarraca 2", "Ermal", 9, "", Stage.COOKING, new Line(1, "Levrek në skarë"), new Line(2, "Karkaleca me hudhër")),
                new Ticket(1039, "T4", "Kejsi", 17, "Biftek mesatar", Stage.COOKING, new Line(2, "Biftek viçi"), new Line(3, "Sallatë fshati")),
                new Ticket(1037, "T9", "Ermal", 22, "", Stage.DONE, new Line(2, "Supë peshku"))));
        tickets.stream().filter(t -> t.stage == Stage.COOKING).findFirst().ifPresent(t -> t.lines.get(0).done = true);
        tickets.stream().filter(t -> t.stage == Stage.DONE).forEach(t -> t.lines.forEach(l -> l.done = true));
        return tickets;
    }

    private static final List<String> DISHES = List.of("Sallatë fshati", "Fërgesë", "Karkaleca me hudhër", "Supë peshku",
            "Levrek në skarë", "Tavë kosi", "Biftek viçi", "Pastë me fruta deti", "Trileçe", "Bakllava");

    static PageSpec create() {
        List<Ticket> list = sample();
        HBox stats = new HBox();
        StackPane board = new StackPane();
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            // keys 1–9 move the n-th ticket in reading order: waiting first, then cooking
            order.clear();
            list.stream().filter(t -> t.stage == Stage.NEW).sorted(Comparator.comparing(t -> t.placed)).forEach(order::add);
            list.stream().filter(t -> t.stage == Stage.COOKING).sorted(Comparator.comparing(t -> t.placed)).forEach(order::add);
            Node waiting = column("Në pritje", "Porosi të reja", Stage.NEW, list, "col-queue", Icon.CLOCK, render[0]);
            Node cooking = column("Po gatuhen", "Shëno çdo pjatë kur del", Stage.COOKING, list, "col-working", Icon.FLAME, render[0]);
            Node done = column("Të bëra", "Gati për t'u shërbyer", Stage.DONE, list, "col-done", Icon.CHECK, render[0]);
            board.getChildren().setAll(new Columns(900, new double[]{1, 1, 1}, waiting, cooking, done));
            long oldest = list.stream().filter(t -> t.stage != Stage.DONE).mapToLong(Ticket::minutes).max().orElse(0);
            stats.getChildren().setAll(Kit.stats(
                    Kit.stat("Në pritje", String.valueOf(count(list, Stage.NEW)), null, Tone.INFO),
                    Kit.stat("Po gatuhen", String.valueOf(count(list, Stage.COOKING)), null, Tone.WARN),
                    Kit.stat("Më e vjetra", oldest + " min", oldest >= late ? "Vonohet" : oldest >= warn() ? "Kujdes" : "Në kohë",
                            oldest >= late ? Tone.DANGER : oldest >= warn() ? Tone.WARN : Tone.OK),
                    Kit.stat("Të shërbyera sot", String.valueOf(served), "Koha mesatare 14 min", Tone.ACCENT)));
            HBox.setHgrow(stats.getChildren().get(0), Priority.ALWAYS);
        };
        render[0].run();

        // the minutes on the tickets move on by themselves while the page is open
        Timeline tick = new Timeline(new KeyFrame(Duration.seconds(30), e -> render[0].run()));
        tick.setCycleCount(Timeline.INDEFINITE);
        board.sceneProperty().addListener((o, a, s) -> { if (s == null) tick.stop(); else tick.play(); });

        Bars perHour = new Bars(List.of("12", "13", "14", "15", "16", "17", "18", "19", "20", "21"),
                List.of(new Bars.Series("Porosi", "bar-a", List.of(4.0, 9.0, 7.0, 3.0, 2.0, 2.0, 5.0, 8.0, 11.0, 6.0))), 0, 12,
                List.of("12", "8", "4", "0"), v -> (int) v + " porosi", 1);
        HBox limit = Kit.chips(List.of("10 min", "15 min", "20 min", "30 min"), c -> {
            late = Integer.parseInt(c.replaceAll("\\D", ""));
            render[0].run();
        });
        limit.getChildren().forEach(n -> ((ToggleButton) n).setSelected(((ToggleButton) n).getText().equals(late + " min")));
        limit.getChildren().add(0, label("Vonë pas", "muted-small"));
        HBox legend = new HBox(14, label("Koha e porosisë:", "muted-small"), timeDot("time-ok", "normale"),
                timeDot("time-warn", "kujdes"), timeDot("time-late-dot", "vonë"), hgrow(), label("Tastet 1–9 çojnë porosinë përpara", "muted-small"));
        legend.setAlignment(Pos.CENTER_LEFT);
        VBox view = new VBox(16, stats, card(12, Layouts.toolbar(limit, legend)), board, new ChartCard("Porositë sipas orës", "Sot, në kuzhinë", perHour));
        PageSpec spec = PageSpec.of("Kuzhina", view)
                .action("Shto porosi", () -> addTicket(view, list, render[0]));
        for (int i = 1; i <= 9; i++) {
            int n = i;
            spec = spec.key("DIGIT" + i, () -> { if (n <= order.size()) advance(view, order.get(n - 1), list, render[0]); })
                    .key("NUMPAD" + i, () -> { if (n <= order.size()) advance(view, order.get(n - 1), list, render[0]); });
        }
        return spec;
    }

    private static final List<Ticket> order = new ArrayList<>();

    private static Node timeDot(String cls, String text) {
        Region d = new Region();
        d.getStyleClass().addAll("time-dot", cls);
        HBox h = new HBox(6, d, label(text, "muted-small"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /** Moves a ticket one step: start cooking, all dishes ready, or served (with "Zhbëj"). */
    private static void advance(Node from, Ticket t, List<Ticket> list, Runnable render) {
        switch (t.stage) {
            case NEW -> { t.stage = Stage.COOKING; Kit.flip(from, render); }
            case COOKING -> {
                t.lines.forEach(l -> l.done = true);
                t.stage = Stage.DONE;
                Kit.toast(from, t.table + " është gati për t'u shërbyer");
                Kit.flip(from, render);
            }
            case DONE -> {
                Kit.toast(from, t.table + " u shërbye", () -> { unserve(t, t.onUnserve); render.run(); });
                serve(t);
                Kit.flip(from, render);
            }
        }
    }

    private static long count(List<Ticket> l, Stage s) {
        return l.stream().filter(t -> t.stage == s).count();
    }

    private static Node column(String title, String sub, Stage stage, List<Ticket> list, String tone, Icon icon, Runnable render) {
        List<Ticket> here = list.stream().filter(t -> t.stage == stage).sorted(Comparator.comparing(t -> t.placed)).toList();
        Label ic = new Label(null, Icons.of(icon, 18));
        ic.getStyleClass().add("col-icon");
        ic.setMinSize(36, 36);
        ic.setAlignment(Pos.CENTER);
        HBox head = new HBox(10, ic, new VBox(0, label(title, "board-title"), label(sub, "muted-small")), hgrow(), label(String.valueOf(here.size()), "col-count"));
        head.setAlignment(Pos.CENTER_LEFT);
        VBox col = new VBox(10, head);
        col.getStyleClass().addAll("board-col", tone);
        col.setMinWidth(0);
        if (here.isEmpty()) {
            Label none = label(stage == Stage.DONE ? "Asgjë për të shërbyer" : "Asnjë porosi këtu", "muted");
            none.getStyleClass().add("board-empty");
            none.setMaxWidth(Double.MAX_VALUE);
            none.setAlignment(Pos.CENTER);
            col.getChildren().add(none);
        }
        here.forEach(t -> col.getChildren().add(ticket(t, list, render)));
        return col;
    }

    private static Node ticket(Ticket t, List<Ticket> list, Runnable render) {
        long m = t.minutes();
        Label table = label(t.table, "ticket-table");
        boolean open = t.stage != Stage.DONE;
        Label time = label(m + " min", open && m >= late ? "ticket-late" : open && m >= warn() ? "ticket-warn" : "ticket-time");
        HBox top = new HBox(10, table, new VBox(1, label("#" + t.number, "muted-small"), label(t.waiter + " · " + t.placed, "muted-small")), hgrow(), time);
        int key = order.indexOf(t) + 1;
        if (key >= 1 && key <= 9) top.getChildren().add(com.hms.desktop.ui.Palette.kbd(String.valueOf(key)));
        top.setAlignment(Pos.CENTER_LEFT);
        VBox lines = new VBox(4);
        for (Line l : t.lines) {
            CheckBox c = new CheckBox(l.qty + "× " + l.dish);
            c.getStyleClass().add("ticket-line");
            c.setSelected(l.done);
            c.setDisable(t.stage == Stage.NEW || t.stage == Stage.DONE);
            c.setOnAction(e -> {
                l.done = c.isSelected();
                if (t.lines.stream().allMatch(x -> x.done)) {
                    t.stage = Stage.DONE;
                    Kit.toast(c, t.table + " është gati për t'u shërbyer");
                    Kit.flip(c, render);
                    return;
                }
                render.run();
            });
            lines.getChildren().add(c);
        }
        VBox v = new VBox(10, top, lines);
        if (!t.note.isEmpty()) v.getChildren().add(RoomsPage.statusLine(Icon.ALERT, t.note));
        long doneCount = t.lines.stream().filter(l -> l.done).count();
        if (t.stage == Stage.COOKING) {
            ProgressBar p = new ProgressBar(doneCount / (double) t.lines.size());
            p.setMaxWidth(Double.MAX_VALUE);
            p.getStyleClass().add("ticket-progress");
            v.getChildren().add(p);
        }
        Button move = switch (t.stage) {
            case NEW -> Kit.button("Fillo gatimin", Icon.FLAME, "primary-button");
            case COOKING -> Kit.button("Gati të gjitha", Icon.CHECK, "soft-button");
            case DONE -> Kit.button("U shërbye · hiqe", Icon.CHECK_OUT, "soft-button");
        };
        move.setMaxWidth(Double.MAX_VALUE);
        move.setOnAction(e -> advance(move, t, list, render));
        v.getChildren().add(move);
        if (t.stage != Stage.NEW) {
            Button back = Kit.button("Kthe pas", null, "mini-button");
            back.setOnAction(e -> {
                t.stage = t.stage == Stage.DONE ? Stage.COOKING : Stage.NEW;
                if (t.stage == Stage.COOKING) t.lines.get(t.lines.size() - 1).done = false;
                Kit.flip(back, render);
            });
            HBox b = new HBox(back);
            b.setAlignment(Pos.CENTER_RIGHT);
            v.getChildren().add(b);
        }
        v.getStyleClass().addAll("bcard", "ticket", "ticket-" + t.stage.name().toLowerCase());
        if (open && m >= late) v.getStyleClass().add("ticket-urgent");
        Kit.flipId(v, "ticket-" + t.number);
        return v;
    }

    private static void addTicket(Node owner, List<Ticket> list, Runnable render) {
        ComboBox<String> table = new ComboBox<>();
        for (int i = 1; i <= 14; i++) table.getItems().add("T" + i);
        for (int i = 1; i <= 8; i++) table.getItems().add("Tarraca " + i);
        table.getSelectionModel().selectFirst();
        GridPane dishes = new GridPane();
        dishes.setHgap(12);
        dishes.setVgap(8);
        List<Spinner<Integer>> qty = new ArrayList<>();
        for (int i = 0; i < DISHES.size(); i++) {
            Spinner<Integer> s = new Spinner<>(0, 20, 0);
            s.setPrefWidth(80);
            qty.add(s);
            dishes.add(label(DISHES.get(i), "td"), (i % 2) * 2, i / 2);
            dishes.add(s, (i % 2) * 2 + 1, i / 2);
        }
        TextField note = new TextField();
        note.setPromptText("Shënim për kuzhinën");
        VBox form = new VBox(12, Kit.field("Tavolina", table), new VBox(6, label("Pjatat", "form-label"), dishes), Kit.field("Shënim", note));
        if (!Kit.ask(owner, "Shto porosi", "Porosi e re për kuzhinën", form, "Dërgo në kuzhinë")) return;
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < DISHES.size(); i++) if (qty.get(i).getValue() > 0) lines.add(new Line(qty.get(i).getValue(), DISHES.get(i)));
        if (lines.isEmpty()) { Kit.toast(owner, "Zgjidh të paktën një pjatë"); return; }
        int number = list.stream().mapToInt(t -> t.number).max().orElse(1000) + 1;
        list.add(new Ticket(number, table.getValue(), "Ti", 0, note.getText().trim(), Stage.NEW, lines.toArray(Line[]::new)));
        Kit.toast(owner, "Porosia #" + number + " shkoi në kuzhinë");
        render.run();
    }
}
