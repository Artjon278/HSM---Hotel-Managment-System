package com.hms.desktop.ui.kit;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static com.hms.desktop.ui.Ui.label;

/**
 * A list of rows with fixed columns. Text left, numbers right. Click a row to select it.
 * Filter with {@link #filter}; when nothing matches it shows an empty message.
 */
public final class DataTable<T> extends VBox {

    /** One column: header text, share of the width, right-aligned for numbers, and how to draw a cell. */
    public record Col<T>(String title, double weight, boolean right, Function<T, Node> cell) {
        public static <T> Col<T> text(String title, double weight, Function<T, String> value) {
            return new Col<>(title, weight, false, t -> cellText(value.apply(t)));
        }
        public static <T> Col<T> number(String title, double weight, Function<T, String> value) {
            return new Col<>(title, weight, true, t -> cellText(value.apply(t), "num"));
        }
    }

    private final List<Col<T>> cols;
    private final double[] weights;
    private final VBox body = new VBox(2);
    private final List<T> items = new ArrayList<>();
    private Predicate<T> filter = t -> true;
    private Consumer<T> onSelect = t -> {};
    private T selected;
    private String emptyText = "Asgjë për të treguar";

    public DataTable(List<Col<T>> cols) {
        super(4);
        this.cols = cols;
        this.weights = cols.stream().mapToDouble(Col::weight).toArray();
        getStyleClass().add("table");
        setMinWidth(0);

        Node[] heads = cols.stream().map(c -> {
            Label l = label(c.title(), "th");
            l.setMaxWidth(Double.MAX_VALUE);
            l.setAlignment(c.right() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            return (Node) l;
        }).toArray(Node[]::new);
        WeightRow head = new WeightRow(weights, heads);
        head.getStyleClass().add("thead");
        getChildren().addAll(head, body);
    }

    public DataTable<T> items(List<T> list) {
        items.clear();
        items.addAll(list);
        render();
        return this;
    }

    public DataTable<T> onSelect(Consumer<T> c) {
        onSelect = c;
        return this;
    }

    public DataTable<T> emptyText(String text) {
        emptyText = text;
        return this;
    }

    public void filter(Predicate<T> p) {
        filter = p;
        render();
    }

    /** Draws the rows again, e.g. after an item changed state. */
    public void refresh() {
        render();
    }

    public void select(T t) {
        selected = t;
        render();
        if (t != null) onSelect.accept(t);
    }

    /** The first visible row, or null. */
    public T first() {
        return items.stream().filter(filter).findFirst().orElse(null);
    }

    private void render() {
        body.getChildren().clear();
        for (T t : items) {
            if (!filter.test(t)) continue;
            Node[] cells = cols.stream().map(c -> {
                Node n = c.cell().apply(t);
                if (n.getStyleClass().contains("status")) {
                    javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(n);
                    box.setAlignment(c.right() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                    n = box;
                }
                if (n instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
                if (n instanceof Label l) l.setAlignment(c.right() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                return n;
            }).toArray(Node[]::new);
            WeightRow row = new WeightRow(weights, cells);
            row.getStyleClass().add("trow");
            if (t == selected) row.getStyleClass().add("trow-selected");
            row.setOnMouseClicked(e -> select(t));
            body.getChildren().add(row);
        }
        if (body.getChildren().isEmpty()) body.getChildren().add(Kit.empty(emptyText, "Provo një filtër tjetër ose pastro kërkimin."));
    }

    static Label cellText(String s, String... extra) {
        Label l = label(s, "td");
        l.getStyleClass().addAll(extra);
        l.setMinWidth(0);
        return l;
    }
}
