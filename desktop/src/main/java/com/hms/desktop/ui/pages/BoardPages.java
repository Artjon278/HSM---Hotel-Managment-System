package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.kit.Board;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.hms.desktop.ui.Ui.*;

/**
 * Porositë: orders moving through stages, one column per stage. In a restaurant this is one flow
 * with Kuzhina: "Prano" sends the order to the kitchen, the kitchen's "Gati" moves it to "Gati"
 * here, and "Shërbeje" here takes it off the kitchen's screen.
 */
final class BoardPages {

    private BoardPages() {}

    /** One card on a board. {@code lines} are the dishes for kitchen tickets. */
    static final class Job {
        final String title, sub, who, meta;
        final List<String> lines;
        final boolean urgent;
        final int minutes;
        int stage;
        /** The kitchen ticket while the order is in the kitchen (restaurant only). */
        KitchenPage.Ticket ticket;
        Job(String title, String sub, String who, String meta, List<String> lines, boolean urgent, int minutes, int stage) {
            this.title = title; this.sub = sub; this.who = who; this.meta = meta; this.lines = lines;
            this.urgent = urgent; this.minutes = minutes; this.stage = stage;
        }
    }

    /** The restaurant's orders live as long as the app: the kitchen holds the same ones. */
    private static List<Job> restaurant;

    private static int stageOf(Job j) {
        if (j.ticket != null) return j.ticket.stage == KitchenPage.Stage.DONE ? 2 : 1;
        return j.stage;
    }

    private static Job fromTicket(KitchenPage.Ticket t) {
        List<String> lines = t.lines.stream().map(l -> l.qty + "× " + l.dish).toList();
        int n = t.lines.stream().mapToInt(l -> l.qty).sum();
        Job j = new Job("#" + t.number + " · " + t.table, n + (n == 1 ? " pjatë" : " pjata"), t.waiter, t.note, lines, false, (int) t.minutes(), 1);
        link(j, t);
        return j;
    }

    private static void link(Job j, KitchenPage.Ticket t) {
        j.ticket = t;
        Runnable served = t.onServed, unserved = t.onUnserve;
        t.onServed = () -> { if (served != null) served.run(); j.ticket = null; j.stage = 3; };
        t.onUnserve = () -> { if (unserved != null) unserved.run(); j.ticket = t; };
    }

    private static List<Job> restaurantJobs() {
        if (restaurant == null) {
            restaurant = new ArrayList<>(List.of(
                    new Job("#1046 · T3", "3 pjata", "Ermal", "", List.of("2× Fërgesë", "1× Sallatë fshati"), false, 1, 0),
                    new Job("#1047 · VIP 1", "8 pjata", "Kejsi", "Darkë pune", List.of("4× Biftek viçi", "4× Sallatë fshati"), true, 0, 0),
                    new Job("#1033 · T1", "4 pjata", "Kejsi", "", List.of("4× Biftek viçi"), false, 25, 3)));
        }
        // every ticket in the kitchen is an order here, also those sent from Tavolinat
        for (KitchenPage.Ticket t : KitchenPage.tickets())
            if (restaurant.stream().noneMatch(j -> j.ticket == t)) restaurant.add(restaurant.size() - 1, fromTicket(t));
        return restaurant;
    }

    static PageSpec orders(VenueType type) {
        boolean cafe = type == VenueType.CAFE_BAR;
        if (!cafe) {
            List<Job> jobs = restaurantJobs();
            return boardPage("Porositë", List.of("Të reja", "Në kuzhinë", "Gati", "Të shërbyera"),
                    List.of(Tone.INFO, Tone.WARN, Tone.OK, Tone.NEUTRAL), List.of("Prano · dërgo në kuzhinë",
                            com.hms.desktop.data.Workspace.get().isOn(com.hms.desktop.model.Section.KITCHEN) ? "" : "Gati", "Shërbeje", ""), jobs,
                    List.of("Të gjithë", "Ermal", "Kejsi"), "Kërko porosi, tavolinë…", "Porosi e re",
                    Kit.stats(Kit.stat("Të reja", String.valueOf(jobs.stream().filter(j -> stageOf(j) == 0).count()), "Presin pranimin", Tone.INFO),
                            Kit.stat("Në kuzhinë", String.valueOf(jobs.stream().filter(j -> stageOf(j) == 1).count()), "I sheh edhe kuzhina", Tone.WARN),
                            Kit.stat("Gati", String.valueOf(jobs.stream().filter(j -> stageOf(j) == 2).count()), "Për t'u shërbyer", Tone.OK),
                            Kit.stat("Shitje sot", "486.000 L", null, Tone.ACCENT)));
        }
        List<String> stages = List.of("Të reja", "Në përgatitje", "Gati", "Të shërbyera");
        List<String> moves = List.of("Prano", "Gati", "Shërbeje", "");
        List<Job> jobs = new ArrayList<>(cafe ? List.of(
                new Job("#2041 · Tavolina 4", "2 artikuj · 520 L", "Ardi", "", List.of("2× Espresso", "1× Kruasan"), false, 2, 0),
                new Job("#2042 · Banaku", "3 artikuj · 780 L", "Ina", "", List.of("1× Kapuçino", "1× Çaj mali", "1× Ujë"), false, 1, 0),
                new Job("#2043 · Me marrje", "2 artikuj · 650 L", "Ina", "Wolt", List.of("2× Frapé"), true, 4, 0),
                new Job("#2038 · Tavolina 9", "4 artikuj · 1.200 L", "Ardi", "", List.of("2× Makiato", "2× Sanduiç"), false, 6, 1),
                new Job("#2036 · Tavolina 2", "1 artikull · 180 L", "Ardi", "", List.of("1× Espresso"), false, 3, 2),
                new Job("#2031 · Tavolina 12", "5 artikuj · 1.650 L", "Ina", "", List.of("3× Birrë", "2× Patatina"), false, 12, 3)) : List.of(
                new Job("#1042 · T7", "4 pjata · 6.400 L", "Ermal", "", List.of("2× Fërgesë", "1× Tavë kosi", "1× Sallatë"), false, 3, 0),
                new Job("#1043 · T12", "6 pjata · 11.200 L", "Kejsi", "Ditëlindje", List.of("6× Menu fikse"), true, 1, 0),
                new Job("#1040 · Tarraca 2", "3 pjata · 5.900 L", "Ermal", "", List.of("1× Levrek", "2× Karkaleca"), false, 9, 1),
                new Job("#1039 · T4", "5 pjata · 7.300 L", "Kejsi", "Pa gluten", List.of("2× Pastë", "3× Sallatë"), false, 14, 1),
                new Job("#1037 · T9", "2 pjata · 3.100 L", "Ermal", "", List.of("2× Supë peshku"), false, 2, 2),
                new Job("#1033 · T1", "4 pjata · 6.800 L", "Kejsi", "", List.of("4× Biftek"), false, 25, 3)));
        return boardPage("Porositë", stages, List.of(Tone.INFO, Tone.WARN, Tone.OK, Tone.NEUTRAL), moves, jobs,
                cafe ? List.of("Të gjithë", "Ardi", "Ina") : List.of("Të gjithë", "Ermal", "Kejsi"),
                "Kërko porosi, tavolinë…", "Porosi e re",
                Kit.stats(Kit.stat("Porosi sot", cafe ? "412" : "142", null, Tone.INFO),
                        Kit.stat("Në pritje", "3", "Më e vjetra 4 min", Tone.WARN),
                        Kit.stat("Koha mesatare", cafe ? "6 min" : "18 min", "Nga porosia te tavolina", Tone.ACCENT),
                        Kit.stat("Shitje sot", cafe ? "214.000 L" : "486.000 L", null, Tone.OK)));
    }

    private static PageSpec boardPage(String title, List<String> stages, List<Tone> tones, List<String> moves,
                                      List<Job> jobs, List<String> people, String hint, String action, Node stats) {
        @SuppressWarnings("unchecked") Board<Job>[] board = new Board[1];
        String[] person = {people.get(0)};
        String[] query = {""};
        board[0] = new Board<>(stages, tones, jobs, BoardPages::stageOf, j -> jobCard(j, moves, stages.size(), board));
        Runnable apply = () -> board[0].filter(j ->
                (person[0].equals(people.get(0)) || j.who.equals(person[0]) || j.sub.equals(person[0]))
                        && (query[0].isBlank() || j.title.toLowerCase(Locale.ROOT).contains(query[0].toLowerCase(Locale.ROOT))));
        HBox chips = Kit.chips(people, p -> { person[0] = p; apply.run(); });
        VBox view = new VBox(16, stats, card(0, Layouts.toolbar(chips, label(jobs == restaurant
                ? (com.hms.desktop.data.Workspace.get().isOn(com.hms.desktop.model.Section.KITCHEN)
                    ? "\u201cPrano\u201d e çon porosinë te Kuzhina. Kur kuzhina e bën gati, del te \u201cGati\u201d."
                    : "Ekrani i kuzhinës është i fikur: kliko \u201cGati\u201d te karta kur pjatat dalin.")
                : "Kliko butonin në kartë për ta çuar më tej", "muted-small"))), board[0]);
        PageSpec spec = PageSpec.of(title, view);
        if (hint != null) spec = spec.search(hint, q -> { query[0] = q; apply.run(); });
        if (action != null) spec = spec.action(action, () -> Kit.toast(view, "Formulari vjen në hapin tjetër"));
        return spec;
    }

    private static Node jobCard(Job j, List<String> moves, int stageCount, Board<Job>[] board) {
        Label title = label(j.title, "bcard-title");
        title.setWrapText(true);
        HBox top = new HBox(8, title, hgrow());
        top.setAlignment(Pos.TOP_LEFT);
        if (j.urgent) top.getChildren().add(Kit.pill("Urgjent", Tone.DANGER));
        VBox v = new VBox(6, top, label(j.sub, "muted-small"));

        if (!j.lines.isEmpty()) {
            VBox lines = new VBox(2);
            j.lines.forEach(l -> lines.getChildren().add(label(l, "bcard-line")));
            lines.getStyleClass().add("bcard-lines");
            v.getChildren().add(lines);
        }
        if (!j.meta.isEmpty()) v.getChildren().add(label(j.meta, "bcard-note"));

        HBox foot = new HBox(8, Kit.avatar(j.who, 24), label(j.who, "muted-small"), hgrow());
        foot.setAlignment(Pos.CENTER_LEFT);
        if (j.minutes > 0) {
            HBox time = new HBox(4, Icons.of(Icon.CLOCK, 14), label(j.minutes + " min", j.minutes >= 15 ? "time-late" : "muted-small"));
            time.setAlignment(Pos.CENTER_LEFT);
            foot.getChildren().add(time);
        }
        v.getChildren().add(foot);

        int at = stageOf(j);
        boolean screen = com.hms.desktop.data.Workspace.get().isOn(com.hms.desktop.model.Section.KITCHEN);
        if (j.ticket != null && at == 1 && screen) {
            long done = j.ticket.lines.stream().filter(l -> l.done).count();
            String state = j.ticket.stage == KitchenPage.Stage.NEW ? "Pret te kuzhina" : "Po gatuhet · " + done + "/" + j.ticket.lines.size() + " pjata";
            HBox st = new HBox(6, Icons.of(Icon.KITCHEN, 14), label(state, "muted-small"));
            st.setAlignment(Pos.CENTER_LEFT);
            st.getStyleClass().add("bcard-kitchen");
            v.getChildren().add(st);
        }
        String move = at < 0 ? "" : moves.get(at);
        if (!move.isEmpty()) {
            Button b = Kit.button(move, Icon.CHEVRON_RIGHT, "soft-button");
            b.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> {
                if (j == null) return;
                if (restaurant != null && restaurant.contains(j) && at == 0) {
                    // the order goes to the kitchen's screen
                    List<String[]> dishes = j.lines.stream().map(l -> {
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)× (.*)").matcher(l);
                        return m.matches() ? new String[]{m.group(1), m.group(2)} : new String[]{"1", l};
                    }).toList();
                    KitchenPage.Ticket t = KitchenPage.send(j.title.substring(j.title.indexOf("·") + 2), dishes, j.meta, null);
                    link(j, t);
                    Kit.toast(b, screen ? j.title + " shkoi te Kuzhina" : j.title + " u dërgua në kuzhinë");
                } else if (j.ticket != null && at == 1) {
                    // no kitchen screen: the waiter marks it ready here
                    j.ticket.lines.forEach(l -> l.done = true);
                    j.ticket.stage = KitchenPage.Stage.DONE;
                } else if (j.ticket != null && at == 2) {
                    KitchenPage.Ticket t = j.ticket;
                    Kit.toast(b, j.title + " u shërbye", () -> { KitchenPage.unserve(t, t.onUnserve); board[0].refresh(); });
                    KitchenPage.serve(t);
                } else if (j.stage + 1 >= stageCount) {
                    int was = j.stage;
                    j.stage = -1; // done: leaves the board
                    Kit.toast(b, j.title + " u mbyll", () -> { j.stage = was; board[0].refresh(); });
                } else {
                    j.stage++;
                }
                Kit.flip(b, board[0]::refresh);
            });
            v.getChildren().add(b);
        }
        v.getStyleClass().add("bcard");
        Kit.flipId(v, "job-" + j.title);
        return v;
    }
}
