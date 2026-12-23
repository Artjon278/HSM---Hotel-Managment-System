package com.hms.desktop.ui;

import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.kit.Kit;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import static com.hms.desktop.ui.Ui.*;

/**
 * Ctrl K: one field in the middle of the window that finds everything. Pages, actions, and what
 * is inside the business (a room, a guest, a table, a dish). The best match is on top, every
 * action shows its key next to it so people learn the shortcuts, ↑ ↓ choose, Enter opens, Esc closes.
 */
public final class Palette {

    /** One row: where it is listed, what it shows, its shortcut (may be null) and what it does. */
    public record Item(String group, Icon icon, String title, String sub, String keys, Runnable run) {}

    private static StackPane layer;

    private Palette() {}

    public static boolean isOpen() {
        return layer != null;
    }

    /** {@code fixed}: pages and actions, shown with no text typed; {@code find}: matches inside the business. */
    public static void open(List<Item> fixed, Function<String, List<Item>> find, String start) {
        StackPane root = Focus.root();
        if (root == null || layer != null) return;
        Notifications.close();

        TextField field = new TextField(start == null ? "" : start);
        field.setPromptText("Kërko dhomë, mysafir, faqe ose veprim…");
        field.getStyleClass().add("palette-input");
        HBox.setHgrow(field, Priority.ALWAYS);
        HBox top = new HBox(10, Icons.of(Icon.SEARCH, 18), field, kbd("Esc"));
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("palette-top");

        VBox list = new VBox(2);
        list.getStyleClass().add("palette-list");
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("palette-scroll");
        scroll.setPrefViewportHeight(380);
        scroll.setMaxHeight(400);

        HBox foot = new HBox(14, hint("↑ ↓", "zgjidh"), hint("Enter", "hap"), hint("Esc", "mbyll"), hgrow(), hint("?", "të gjitha shkurtesat"));
        foot.setAlignment(Pos.CENTER_LEFT);
        foot.getStyleClass().add("palette-foot");

        VBox panel = new VBox(0, top, scroll, foot);
        panel.getStyleClass().add("palette");
        panel.setMaxWidth(640);
        panel.setPrefWidth(640);
        panel.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane l = new StackPane(panel);
        l.getStyleClass().add("palette-layer");
        StackPane.setAlignment(panel, Pos.TOP_CENTER);
        StackPane.setMargin(panel, new Insets(84, 0, 0, 0));
        l.setOnMouseClicked(e -> { if (e.getTarget() == l) close(); });

        List<Item> shown = new ArrayList<>();
        int[] at = {0};
        List<Node> rows = new ArrayList<>();
        Runnable paint = () -> {
            for (int i = 0; i < rows.size(); i++) rows.get(i).pseudoClassStateChanged(SELECTED, i == at[0]);
            if (!rows.isEmpty()) ensureVisible(scroll, rows.get(at[0]));
        };
        Runnable fill = () -> {
            String q = field.getText().trim();
            shown.clear();
            List<Item> fixedHits = fixed.stream().filter(i -> Kit.matches(q, i.title(), i.group(), i.sub() == null ? "" : i.sub())).toList();
            List<Item> inside = q.isEmpty() ? List.of() : find.apply(q);
            // the best result first, whatever its group: a title that starts with what was typed
            List<Item> all = new ArrayList<>(inside);
            all.addAll(fixedHits);
            if (!q.isEmpty()) {
                String f = q.toLowerCase(Kit.SQ);
                all.sort(Comparator.comparingInt(i -> i.title().toLowerCase(Kit.SQ).startsWith(f)
                        || i.title().toLowerCase(Kit.SQ).contains(" " + f) ? 0 : 1));
            }
            shown.addAll(all);
            list.getChildren().clear();
            rows.clear();
            String group = null;
            for (int i = 0; i < shown.size(); i++) {
                Item it = shown.get(i);
                String g = i == 0 && !q.isEmpty() ? "Më e mira" : it.group();
                if (!g.equals(group)) {
                    list.getChildren().add(label(g, "palette-group"));
                    group = g;
                }
                int index = i;
                Node row = row(it);
                row.setOnMouseEntered(e -> { at[0] = index; paint.run(); });
                row.setOnMouseClicked(e -> run(it));
                rows.add(row);
                list.getChildren().add(row);
            }
            if (shown.isEmpty()) {
                VBox none = new VBox(4, label("Asnjë rezultat për \u201c" + q + "\u201d", "palette-empty-title"),
                        label("Provo numrin e dhomës, emrin e mysafirit ose emrin e faqes.", "muted-small"));
                none.setPadding(new Insets(18, 12, 18, 12));
                list.getChildren().add(none);
            }
            at[0] = 0;
            paint.run();
        };
        field.textProperty().addListener((o, a, b) -> fill.run());
        field.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.DOWN && !shown.isEmpty()) { at[0] = (at[0] + 1) % shown.size(); paint.run(); e.consume(); }
            else if (e.getCode() == KeyCode.UP && !shown.isEmpty()) { at[0] = (at[0] - 1 + shown.size()) % shown.size(); paint.run(); e.consume(); }
            else if (e.getCode() == KeyCode.ENTER && !shown.isEmpty()) { run(shown.get(at[0])); e.consume(); }
            else if (e.getCode() == KeyCode.ESCAPE) { close(); e.consume(); }
        });
        fill.run();

        layer = l;
        root.getChildren().add(l);
        field.requestFocus();
        field.end();
        if (Kit.motion()) {
            l.setOpacity(0);
            panel.setTranslateY(-8);
            Timeline t = new Timeline(new KeyFrame(Duration.millis(150),
                    new KeyValue(l.opacityProperty(), 1, Interpolator.EASE_OUT),
                    new KeyValue(panel.translateYProperty(), 0, Interpolator.EASE_OUT)));
            t.play();
        }
    }

    public static void close() {
        if (layer == null) return;
        StackPane l = layer;
        layer = null;
        Focus.root().getChildren().remove(l);
    }

    private static void run(Item it) {
        close();
        it.run().run();
    }

    private static final javafx.css.PseudoClass SELECTED = javafx.css.PseudoClass.getPseudoClass("selected");

    private static Node row(Item it) {
        Label pic = new Label(null, Icons.of(it.icon(), 16));
        pic.getStyleClass().add("palette-icon");
        pic.setMinSize(30, 30);
        pic.setAlignment(Pos.CENTER);
        VBox text = new VBox(1, label(it.title(), "palette-title"));
        if (it.sub() != null && !it.sub().isBlank()) text.getChildren().add(label(it.sub(), "muted-small"));
        HBox row = new HBox(12, pic, text, hgrow());
        if (it.keys() != null) {
            HBox keys = new HBox(4);
            keys.setAlignment(Pos.CENTER_RIGHT);
            for (String k : it.keys().split(" ")) keys.getChildren().add(kbd(k));
            row.getChildren().add(keys);
        }
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("palette-row");
        return row;
    }

    /** A key cap: "Ctrl", "K", "G". */
    public static Label kbd(String k) {
        Label l = label(k, "kbd");
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private static Node hint(String key, String what) {
        HBox h = new HBox(6, kbd(key), label(what, "muted-small"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static void ensureVisible(ScrollPane sp, Node n) {
        javafx.application.Platform.runLater(() -> {
            double content = sp.getContent().getBoundsInLocal().getHeight();
            double view = sp.getViewportBounds().getHeight();
            if (content <= view) return;
            double y = n.getBoundsInParent().getMinY(), h = n.getBoundsInParent().getHeight();
            double top = sp.getVvalue() * (content - view);
            if (y < top) sp.setVvalue(y / (content - view));
            else if (y + h > top + view) sp.setVvalue((y + h - view) / (content - view));
        });
    }

    /** "?": every shortcut, in a large card: what works everywhere on the left, the pages on the right. */
    public static Node sheet(List<String[]> everywhere, List<String[]> pages) {
        HBox cols = new HBox(40, column("Kudo", everywhere), column("Hap një faqe", pages));
        for (Node n : cols.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        VBox v = new VBox(14, Kit.head("Shkurtesat e tastierës"),
                label("Punojnë kur kursori nuk është në një fushë teksti. Ctrl K punon kudo.", "muted"), cols);
        v.setPadding(new Insets(4, 4, 8, 4));
        return v;
    }

    private static Node column(String title, List<String[]> rows) {
        VBox v = new VBox(0, label(title, "palette-group"));
        for (String[] r : rows) {
            HBox keys = new HBox(4);
            for (String k : r[0].split(" ")) keys.getChildren().add(kbd(k));
            keys.setMinWidth(110);
            keys.setAlignment(Pos.CENTER_LEFT);
            HBox row = new HBox(16, keys, label(r[1], "sheet-text"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("sheet-row");
            v.getChildren().add(row);
        }
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }
}
