package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Service;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * A service the owner added by name ("Spa", "Transport"). Kept simple on purpose: its places
 * (click one to mark it taken or free) and today's sales with a total. Nothing is saved.
 */
final class ServicePage {

    private ServicePage() {}

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private record Sale(String time, String what, long price) {}

    /** What each service holds while the app is open, by business and service name. */
    private static final class State {
        final boolean[] taken;
        final List<Sale> sales = new ArrayList<>();
        State(int places) { taken = new boolean[places]; }
    }

    private static final Map<String, State> STATES = new HashMap<>();

    /** How many of the service's places are taken now (for Kreu). */
    static int taken(String business, Service sv) {
        int n = 0;
        for (boolean b : state(business, sv).taken) if (b) n++;
        return n;
    }

    private static State state(String business, Service sv) {
        return STATES.computeIfAbsent(business + "|" + sv.name() + "|" + sv.places(), k -> new State(sv.places()));
    }

    static PageSpec create(String business, Service sv) {
        State st = state(business, sv);
        VBox view = new VBox(24);
        TextField what = new TextField();
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            int taken = 0;
            for (boolean b : st.taken) if (b) taken++;
            long total = st.sales.stream().mapToLong(Sale::price).sum();
            List<VBox> tiles = new ArrayList<>();
            if (sv.places() > 0) {
                tiles.add(Kit.stat("Të zëna tani", taken + " nga " + sv.places(), "Kliko një vend për ta ndryshuar", taken == sv.places() ? Tone.DANGER : Tone.WARN));
                tiles.add(Kit.stat("Të lira", String.valueOf(sv.places() - taken), null, Tone.OK));
            }
            tiles.add(Kit.stat("Shitje sot", Kit.lek(total), st.sales.size() + (st.sales.size() == 1 ? " shitje" : " shitje"), Tone.ACCENT));
            view.getChildren().setAll(Kit.stats(tiles.toArray(VBox[]::new)));

            Node salesCard = salesCard(st, what, render);
            if (sv.places() > 0) view.getChildren().add(new Columns(860, new double[]{6, 5}, placesCard(sv, st, render), salesCard));
            else view.getChildren().add(salesCard);
        };
        render[0].run();
        return PageSpec.of(sv.name(), view).action("Shitje e re", what::requestFocus);
    }

    private static Node placesCard(Service sv, State st, Runnable[] render) {
        FlowPane grid = new FlowPane(10, 10);
        for (int i = 0; i < st.taken.length; i++) {
            int at = i;
            boolean on = st.taken[i];
            Label n = label(String.valueOf(i + 1), "place-num");
            Label s = label(on ? "E zënë" : "E lirë", "place-state");
            VBox tile = new VBox(2, n, s);
            tile.setAlignment(Pos.CENTER);
            tile.getStyleClass().addAll("place", on ? "place-taken" : "place-free");
            tile.setMinSize(84, 72);
            tile.setPrefSize(84, 72);
            tile.setFocusTraversable(true);
            tile.setAccessibleText("Vendi " + (i + 1) + ", " + (on ? "e zënë" : "e lirë"));
            Runnable flip = () -> {
                st.taken[at] = !st.taken[at];
                render[0].run();
            };
            tile.setOnMouseClicked(e -> flip.run());
            tile.setOnKeyPressed(e -> { if (e.getCode() == javafx.scene.input.KeyCode.SPACE || e.getCode() == javafx.scene.input.KeyCode.ENTER) flip.run(); });
            grid.getChildren().add(tile);
        }
        HBox legend = new HBox(14, dot("place-dot-free", "E lirë"), dot("place-dot-taken", "E zënë"));
        legend.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(14, Kit.head("Vendet", legend), grid);
        card.getStyleClass().add("card");
        return card;
    }

    private static Node dot(String style, String text) {
        Region d = new Region();
        d.getStyleClass().addAll("place-dot", style);
        HBox h = new HBox(6, d, label(text, "muted-small"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static Node salesCard(State st, TextField what, Runnable[] render) {
        what.setPromptText("Çfarë u shit? p.sh. Prerje flokësh");
        what.getStyleClass().add("form-input");
        TextField price = new TextField();
        price.setPromptText("Çmimi, L");
        price.getStyleClass().add("form-input");
        price.setPrefWidth(110);
        Button add = Kit.button("Shto", Icon.PLUS, "primary-button");
        add.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> what.getText().isBlank() || Kit.parseLek(price.getText()) <= 0, what.textProperty(), price.textProperty()));
        Runnable doAdd = () -> {
            long p = Kit.parseLek(price.getText());
            if (what.getText().isBlank() || p <= 0) return;
            st.sales.add(0, new Sale(LocalTime.now().format(HM), what.getText().trim(), p));
            what.clear();
            price.clear();
            render[0].run();
            what.requestFocus();
        };
        add.setOnAction(e -> doAdd.run());
        what.setOnAction(e -> price.requestFocus());
        price.setOnAction(e -> doAdd.run());
        HBox.setHgrow(what, Priority.ALWAYS);
        HBox form = new HBox(8, what, price, add);
        form.setAlignment(Pos.CENTER_LEFT);

        VBox list = new VBox(0);
        if (st.sales.isEmpty()) {
            Label none = label("Ende asnjë shitje sot. Shkruaj çfarë u shit dhe çmimin, pastaj Enter.", "muted");
            none.setWrapText(true);
            none.getStyleClass().add("service-empty");
            list.getChildren().add(none);
        }
        for (Sale s : st.sales) {
            Button x = new Button(null, com.hms.desktop.ui.Icons.of(Icon.TRASH, 14));
            x.getStyleClass().add("note-x");
            x.setAccessibleText("Hiq " + s.what());
            x.setOnAction(e -> {
                int i = st.sales.indexOf(s);
                st.sales.remove(s);
                render[0].run();
                Kit.toast(what, s.what() + " u hoq", () -> { st.sales.add(Math.min(i, st.sales.size()), s); render[0].run(); });
            });
            HBox row = new HBox(12, label(s.time(), "muted-small"), label(s.what(), "sale-what"), hgrow(), label(Kit.lek(s.price()), "sale-price"), x);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("sale-row");
            list.getChildren().add(row);
        }
        long total = st.sales.stream().mapToLong(Sale::price).sum();
        HBox sum = new HBox(8, label("Totali i sotëm", "kv-key"), hgrow(), label(Kit.lek(total), "order-total"));
        sum.setAlignment(Pos.CENTER_LEFT);
        sum.getStyleClass().add("order-total-row");
        VBox card = new VBox(14, Kit.head("Shitjet e sotme"), form, list, sum);
        card.getStyleClass().add("card");
        return card;
    }
}
