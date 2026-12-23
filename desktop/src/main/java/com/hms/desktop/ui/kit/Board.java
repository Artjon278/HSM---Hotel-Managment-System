package com.hms.desktop.ui.kit;

import com.hms.desktop.ui.Columns;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static com.hms.desktop.ui.Ui.*;

/**
 * Columns of cards by stage (kanban). Items know their own stage; after a card's button
 * moves an item, call {@link #refresh()}.
 */
public final class Board<T> extends StackPane {

    private final List<String> stages;
    private final List<Kit.Tone> tones;
    private final List<T> items;
    private final Function<T, Integer> stageOf;
    private final Function<T, Node> card;
    private Predicate<T> filter = t -> true;

    public Board(List<String> stages, List<Kit.Tone> tones, List<T> items,
                 Function<T, Integer> stageOf, Function<T, Node> card) {
        this.stages = stages;
        this.tones = tones;
        this.items = items;
        this.stageOf = stageOf;
        this.card = card;
        setMinWidth(0);
        refresh();
    }

    public void filter(Predicate<T> p) {
        filter = p;
        refresh();
    }

    public void refresh() {
        Node[] cols = new Node[stages.size()];
        double[] w = new double[stages.size()];
        for (int s = 0; s < stages.size(); s++) {
            final int stage = s;
            List<T> here = items.stream().filter(filter).filter(t -> stageOf.apply(t) == stage).toList();
            Region dot = new Region();
            dot.getStyleClass().addAll("stat-dot", "status-" + tones.get(s).name().toLowerCase());
            Label count = label(String.valueOf(here.size()), "pill");
            HBox head = new HBox(8, dot, label(stages.get(s), "board-title"), hgrow(), count);
            head.setAlignment(Pos.CENTER_LEFT);
            VBox col = new VBox(10, head);
            col.getStyleClass().add("board-col");
            col.setMinWidth(0);
            if (here.isEmpty()) {
                Label none = label("Asgjë këtu", "muted");
                none.getStyleClass().add("board-empty");
                none.setMaxWidth(Double.MAX_VALUE);
                none.setAlignment(Pos.CENTER);
                col.getChildren().add(none);
            }
            here.forEach(t -> col.getChildren().add(card.apply(t)));
            cols[s] = col;
            w[s] = 1;
        }
        getChildren().setAll(new Columns(720, w, cols));
    }
}
