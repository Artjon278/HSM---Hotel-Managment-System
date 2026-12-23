package com.hms.desktop.ui;

import com.hms.desktop.model.Icon;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;

/**
 * Opens a section large in the middle of the window, with the page behind it blurred.
 * Click a card's title (or its expand button) to open it; click outside, the × or press Esc to close.
 * The card itself moves into the large view, so everything in it keeps working, and goes back after.
 */
public final class Focus {

    private static final Duration IN = Duration.millis(240);
    private static StackPane root;
    private static StackPane layer;
    private static Runnable onClose;

    private Focus() {
    }

    /** Called once with the window's root: the first child is the app, later children are overlays. */
    public static void install(StackPane appRoot) {
        root = appRoot;
        appRoot.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (layer != null || e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
            Node n = e.getPickResult().getIntersectedNode();
            boolean opener = false;
            for (Node p = n; p != null; p = p.getParent()) {
                if (p.getStyleClass().contains("card-title") || p.getStyleClass().contains("expand-button")) opener = true;
                if (opener && p.getStyleClass().contains("card") && p instanceof Region card && !p.getStyleClass().contains("no-expand")) {
                    e.consume();
                    expand(card);
                    return;
                }
            }
        });
        appRoot.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (layer != null && e.getCode() == KeyCode.ESCAPE) { close(); e.consume(); }
        });
    }

    /** The window's root (app first, overlays after), for other layers such as the notifications. */
    public static StackPane root() {
        return root;
    }

    /** A small button for a card's title row that opens the card large. */
    public static Button button() {
        Button b = new Button(null, Icons.of(Icon.EXPAND, 15));
        b.getStyleClass().addAll("expand-button");
        b.setAccessibleText("Hape të madh");
        b.setTooltip(new javafx.scene.control.Tooltip("Hape të madh"));
        b.setFocusTraversable(false);
        return b;
    }

    /** Moves {@code card} into the large view; it goes back to its place on close. */
    public static void expand(Region card) {
        Parent parent = card.getParent();
        if (root == null || parent == null) return;
        Region hole = new Region();
        hole.setPrefSize(card.getWidth(), card.getHeight());
        hole.setMinSize(card.getWidth(), card.getHeight());
        Map<Object, Object> props = new HashMap<>(card.getProperties());
        hole.getProperties().putAll(props);
        if (!swap(parent, card, hole)) return;

        double ty = card.getTranslateY();
        card.setTranslateY(0);
        card.getStyleClass().add("in-focus");
        open(card, () -> {
            card.getStyleClass().remove("in-focus");
            swap(hole.getParent(), hole, card);
            card.setTranslateY(ty);
        });
    }

    /** Shows {@code content} (a new node, for example the full list behind "Shiko të gjitha") large. */
    public static void show(Node content) {
        if (root == null) return;
        VBox card = new VBox(content);
        card.getStyleClass().addAll("card", "in-focus");
        open(card, null);
    }

    private static void open(Region card, Runnable back) {
        Node app = root.getChildren().get(0);
        GaussianBlur blur = new GaussianBlur(0);
        app.setEffect(blur);

        ScrollPane scroll = new ScrollPane(card);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("focus-scroll");
        Button x = new Button(null, Icons.of(Icon.CLOSE, 18));
        x.getStyleClass().add("focus-close");
        x.setAccessibleText("Mbyll");
        x.setOnAction(e -> close());
        StackPane.setAlignment(x, Pos.TOP_RIGHT);
        StackPane.setMargin(x, new Insets(-14, -14, 0, 0));

        StackPane frame = new StackPane(scroll, x);
        frame.getStyleClass().add("focus-frame");
        frame.maxWidthProperty().bind(root.widthProperty().multiply(0.84).map(v -> Math.min(v.doubleValue(), 1240)));
        frame.maxHeightProperty().bind(root.heightProperty().multiply(0.86));
        card.minHeightProperty().bind(frame.maxHeightProperty().multiply(0.45));
        frame.setOnMouseClicked(MouseEvent::consume);

        layer = new StackPane(frame);
        layer.getStyleClass().add("focus-layer");
        layer.setOnMouseClicked(e -> close());
        root.getChildren().add(layer);
        onClose = () -> {
            card.minHeightProperty().unbind();
            card.setMinHeight(Region.USE_COMPUTED_SIZE);
            scroll.setContent(null);
            if (back != null) back.run();
        };

        layer.setOpacity(0);
        frame.setScaleX(0.94);
        frame.setScaleY(0.94);
        new Timeline(new KeyFrame(com.hms.desktop.ui.kit.Kit.motion() ? IN : Duration.millis(1),
                new KeyValue(layer.opacityProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(frame.scaleXProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(frame.scaleYProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(blur.radiusProperty(), 14, Interpolator.EASE_OUT))).play();
        x.requestFocus();
    }

    public static boolean isOpen() {
        return layer != null;
    }

    /** Closes the large view, if one is open. */
    public static void close() {
        if (layer == null) return;
        StackPane l = layer;
        layer = null;
        Node app = root.getChildren().get(0);
        GaussianBlur blur = app.getEffect() instanceof GaussianBlur g ? g : new GaussianBlur(0);
        Node frame = l.getChildren().get(0);
        Timeline t = new Timeline(new KeyFrame(Duration.millis(com.hms.desktop.ui.kit.Kit.motion() ? 180 : 1),
                new KeyValue(l.opacityProperty(), 0, Interpolator.EASE_IN),
                new KeyValue(frame.scaleXProperty(), 0.96, Interpolator.EASE_IN),
                new KeyValue(frame.scaleYProperty(), 0.96, Interpolator.EASE_IN),
                new KeyValue(blur.radiusProperty(), 0, Interpolator.EASE_IN)));
        t.setOnFinished(e -> {
            root.getChildren().remove(l);
            app.setEffect(null);
            Runnable r = onClose;
            onClose = null;
            if (r != null) r.run();
        });
        t.play();
    }

    private static boolean swap(Parent parent, Node old, Node now) {
        if (parent instanceof Columns c) {
            c.swap(old, now);
            return true;
        }
        if (parent instanceof Pane p) {
            int i = p.getChildren().indexOf(old);
            if (i < 0) return false;
            p.getChildren().set(i, now);
            return true;
        }
        return false;
    }
}
