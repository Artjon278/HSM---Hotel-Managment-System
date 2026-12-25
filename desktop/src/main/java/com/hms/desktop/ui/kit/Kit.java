package com.hms.desktop.ui.kit;

import com.hms.desktop.model.Icon;
import com.hms.desktop.theme.Theme;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/** Building blocks shared by the section pages: status pills, filter chips, stat tiles, toasts. */
public final class Kit {

    public static final Locale SQ = Locale.forLanguageTag("sq-AL");
    /** Whole numbers grouped with a dot, as on Kreu: 12.500. */
    private static final java.text.DecimalFormat WHOLE = new java.text.DecimalFormat("#,##0",
            new java.text.DecimalFormatSymbols(SQ) {{ setGroupingSeparator('.'); setDecimalSeparator(','); }});
    private static final java.text.DecimalFormat ONE_DECIMAL = new java.text.DecimalFormat("#,##0.#",
            new java.text.DecimalFormatSymbols(SQ) {{ setGroupingSeparator('.'); setDecimalSeparator(','); }});

    private Kit() {}

    /** Status colours: always shown with text, never colour alone. */
    public enum Tone { OK, WARN, DANGER, INFO, ACCENT, NEUTRAL }

    public static Label pill(String text, Tone tone) {
        Label l = label(text, "status", "status-" + tone.name().toLowerCase());
        l.setMinWidth(Label.USE_PREF_SIZE);
        return l;
    }

    /** "12.500 L". */
    public static String lek(long amount) {
        return WHOLE.format(amount) + " L";
    }

    /** 1.400 or 4,5. */
    public static String num(double v) {
        return ONE_DECIMAL.format(v);
    }

    /** Lets a tile grid fill its width: as many columns of at least {@code minWidth} as fit. */
    public static void fillTiles(TilePane tiles, double minWidth) {
        tiles.widthProperty().addListener((o, a, w) -> {
            double gap = tiles.getHgap();
            int cols = Math.max(1, (int) ((w.doubleValue() + gap) / (minWidth + gap)));
            tiles.setPrefTileWidth(Math.floor((w.doubleValue() - gap * (cols - 1)) / cols) - 0.5);
        });
        tiles.setPrefColumns(1);
        tiles.setMinWidth(0);
    }

    /** One choice of several, e.g. "Të gjitha · Në pritje · Anuluara". The first is selected. */
    public static HBox chips(List<String> options, Consumer<String> onPick) {
        HBox box = new HBox(6);
        box.setAlignment(Pos.CENTER_LEFT);
        ToggleGroup g = new ToggleGroup();
        for (int i = 0; i < options.size(); i++) {
            String o = options.get(i);
            ToggleButton b = new ToggleButton(o);
            b.getStyleClass().add("chip");
            b.setToggleGroup(g);
            b.setMinWidth(Region.USE_PREF_SIZE);
            if (i == 0) b.setSelected(true);
            b.setOnAction(e -> {
                if (!b.isSelected()) b.setSelected(true);
                onPick.accept(o);
            });
            box.getChildren().add(b);
        }
        return box;
    }

    private static final java.util.prefs.Preferences PREFS = java.util.prefs.Preferences.userNodeForPackage(Kit.class);
    private static final javafx.beans.property.BooleanProperty MOTION =
            new javafx.beans.property.SimpleBooleanProperty(PREFS.getBoolean("motion", true));
    static {
        MOTION.addListener((o, a, b) -> PREFS.putBoolean("motion", b));
    }

    /** "Pa lëvizje" off: true while the app may animate state changes. */
    public static javafx.beans.property.BooleanProperty motionProperty() {
        return MOTION;
    }

    public static boolean motion() {
        return MOTION.get();
    }

    /** Which page is open ("Hotel Vjosa/ROOMS"): numbers remember their last value per page. */
    private static String scope = "";
    private static final java.util.Map<String, String> LAST = new java.util.HashMap<>();

    public static void pageOpened(String where) {
        scope = where;
    }

    private static final java.util.regex.Pattern NUMBER = java.util.regex.Pattern.compile("(\\d{1,3}(?:\\.\\d{3})+|\\d+)(,(\\d+))?");

    /**
     * Numbers do not move when a page opens. When the number under {@code key} on this page
     * changes (a check-in lowers "Mbërrijnë sot"), it rolls from the old value to the new one
     * in 280 ms, so the eye sees what changed.
     */
    public static Label countUp(Label l, String key) {
        if (l.textProperty().isBound()) return l;
        String text = l.getText() == null ? "" : l.getText();
        String k = scope + "/" + key;
        String before = LAST.put(k, text);
        if (before == null || before.equals(text) || !motion()) return l;
        double from = value(before), to = value(text);
        if (Double.isNaN(from) || Double.isNaN(to)) return l;
        java.util.regex.Matcher m = NUMBER.matcher(text);
        m.find();
        String whole = m.group(1);
        boolean grouped = whole.contains(".");
        int decimals = m.group(3) == null ? 0 : m.group(3).length();
        String pre = text.substring(0, m.start()), post = text.substring(m.end());
        javafx.beans.property.DoubleProperty v = new javafx.beans.property.SimpleDoubleProperty(from);
        java.util.function.DoubleFunction<String> fmt = x -> {
            String n;
            if (decimals > 0) {
                n = String.format(java.util.Locale.ROOT, "%." + decimals + "f", x).replace('.', ',');
            } else {
                long r = Math.round(x);
                n = grouped ? String.format(java.util.Locale.ROOT, "%,d", r).replace(',', '.') : String.valueOf(r);
            }
            return pre + n + post;
        };
        v.addListener((o, a, b) -> l.setText(fmt.apply(b.doubleValue())));
        l.setText(fmt.apply(from));
        l.getStyleClass().add(to > from ? "num-up" : "num-down");
        javafx.animation.Timeline t = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.millis(280),
                        new javafx.animation.KeyValue(v, to, javafx.animation.Interpolator.EASE_OUT)));
        t.setOnFinished(e -> {
            l.setText(text);
            PauseTransition hold = new PauseTransition(javafx.util.Duration.millis(600));
            hold.setOnFinished(x -> l.getStyleClass().removeAll("num-up", "num-down"));
            hold.play();
        });
        t.play();
        return l;
    }

    private static double value(String text) {
        java.util.regex.Matcher m = NUMBER.matcher(text);
        if (!m.find()) return Double.NaN;
        return Double.parseDouble(m.group(1).replace(".", "") + (m.group(3) == null ? "" : "." + m.group(3)));
    }

    /**
     * A big number that never gets cut: when its card is too narrow the text shrinks (down to 60%)
     * instead of ending in "…". Figures must always be read whole.
     */
    public static Label fit(Label l) {
        double[] base = {-1};
        Runnable f = () -> {
            double w = l.getWidth() - l.snappedLeftInset() - l.snappedRightInset();
            if (w <= 0 || l.getText() == null) return;
            if (base[0] < 0) base[0] = l.getFont().getSize();
            javafx.scene.text.Text t = new javafx.scene.text.Text(l.getText());
            t.setFont(javafx.scene.text.Font.font(l.getFont().getFamily(), base[0]));
            double need = t.getLayoutBounds().getWidth() + 2;
            double size = need <= w ? base[0] : Math.max(base[0] * 0.6, Math.floor(base[0] * w / need));
            if (Math.abs(size - l.getFont().getSize()) > 0.4) l.setStyle("-fx-font-size: " + size + "px;");
        };
        l.widthProperty().addListener((o, x, y) -> f.run());
        l.textProperty().addListener((o, x, y) -> f.run());
        l.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        return l;
    }

    public static VBox stat(String label, String value, String note, Tone tone) {
        Region dot = new Region();
        dot.getStyleClass().addAll("stat-dot", "status-" + tone.name().toLowerCase());
        HBox top = new HBox(8, dot, label(label, "stat-label"));
        top.setAlignment(Pos.CENTER_LEFT);
        Label big = fit(label(value, "stat-value"));
        big.setMinWidth(0);
        big.setMaxWidth(Double.MAX_VALUE);
        VBox v = new VBox(6, top, countUp(big, label));
        if (note != null) {
            Label n = label(note, "muted-small");
            n.setWrapText(true);
            n.setMinHeight(Region.USE_PREF_SIZE);
            v.getChildren().add(n);
        }
        v.getStyleClass().addAll("card", "stat");
        v.setMinWidth(0);
        return v;
    }

    public static Columns stats(VBox... tiles) {
        double[] w = new double[tiles.length];
        java.util.Arrays.fill(w, 1);
        return new Columns(560, w, tiles);
    }

    public static Button button(String text, Icon icon, String style) {
        Button b = new Button(text, icon == null ? null : Icons.of(icon, 16));
        b.getStyleClass().add(style);
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    public static Label avatar(String name, double size) {
        String[] parts = java.util.Arrays.stream(name.trim().split("\\s+"))
                .filter(p -> !p.isEmpty() && Character.isLetter(p.charAt(0))).toArray(String[]::new);
        if (parts.length == 0) parts = new String[]{"?"};
        String initials = parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "");
        Label a = label(initials.toUpperCase(SQ), "avatar");
        a.setMinSize(size, size);
        a.setPrefSize(size, size);
        a.setMaxSize(size, size);
        a.setAlignment(Pos.CENTER);
        a.setStyle("-fx-background-radius: " + size / 2 + ";");
        return a;
    }

    /** Card title with optional controls on the right. */
    public static HBox head(String title, Node... right) {
        HBox h = new HBox(10, label(title, "card-title"), hgrow());
        h.getChildren().addAll(right);
        h.getChildren().add(com.hms.desktop.ui.Focus.button());
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /** "Label ...... value" row for detail panels. */
    public static HBox kv(String key, String value) {
        Label v = label(value, "kv-value");
        v.setWrapText(true);
        v.setMinWidth(0);
        HBox h = new HBox(12, label(key, "kv-key"), hgrow(), v);
        h.setAlignment(Pos.TOP_LEFT);
        h.getStyleClass().add("kv");
        return h;
    }

    public static VBox empty(String title, String hint) {
        VBox v = new VBox(6, label(title, "empty-title"), label(hint, "muted"));
        v.setAlignment(Pos.CENTER);
        v.setPadding(new Insets(36, 12, 36, 12));
        return v;
    }

    /** A short message at the bottom of the window that fades out by itself. */
    public static void toast(Node from, String text) {
        toast(from, text, null);
    }

    /**
     * A short message at the bottom of the window. With {@code undo} it gets a "Zhbëj" button,
     * stays 6 seconds and waits while the mouse is over it; pressing the button runs {@code undo}.
     */
    public static void toast(Node from, String text, Runnable undo) {
        if (from == null || from.getScene() == null || !(from.getScene().getRoot() instanceof StackPane root)) return;
        Label msg = label(text, "toast-text");
        HBox t = new HBox(14, msg);
        t.setAlignment(Pos.CENTER_LEFT);
        t.getStyleClass().add("toast");
        t.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(t, Pos.BOTTOM_CENTER);
        StackPane.setMargin(t, new Insets(0, 0, 28, 0));
        root.getChildren().removeIf(n -> n.getStyleClass().contains("toast"));
        root.getChildren().add(t);
        FadeTransition out = new FadeTransition(Duration.millis(220), t);
        out.setToValue(0);
        out.setOnFinished(e -> root.getChildren().remove(t));
        PauseTransition wait = new PauseTransition(Duration.seconds(undo == null ? 2.2 : 6));
        wait.setOnFinished(e -> out.play());
        if (undo == null) {
            t.setMouseTransparent(true);
        } else {
            Button b = new Button("Zhbëj");
            b.getStyleClass().add("toast-undo");
            b.setOnAction(e -> {
                wait.stop();
                root.getChildren().remove(t);
                undo.run();
                toast(from.getScene() == null ? root : from, "U zhbë");
            });
            t.getChildren().add(b);
            t.setOnMouseEntered(e -> wait.pause());
            t.setOnMouseExited(e -> wait.play());
        }
        t.setOpacity(0);
        t.setTranslateY(8);
        FadeTransition in = new FadeTransition(Duration.millis(140), t);
        in.setToValue(1);
        TranslateTransition up = new TranslateTransition(Duration.millis(160), t);
        up.setToY(0);
        in.play();
        up.play();
        wait.play();
    }

    /**
     * Runs {@code render} and slides every card marked {@code flip(node, id)} from where it was to
     * where it is now (220 ms), so the eye follows a card that changed column. New cards fade in.
     */
    public static void flip(Node from, Runnable render) {
        if (from == null || from.getScene() == null || !motion()) { render.run(); return; }
        Parent root = from.getScene().getRoot();
        java.util.Map<Object, javafx.geometry.Bounds> before = new java.util.HashMap<>();
        walk(root, n -> before.put(n.getProperties().get("flip"), n.localToScene(n.getLayoutBounds())));
        render.run();
        root.applyCss();
        root.layout();
        walk(root, n -> {
            javafx.geometry.Bounds old = before.get(n.getProperties().get("flip"));
            if (old == null) {
                if (before.isEmpty()) return;
                n.setOpacity(0);
                FadeTransition f = new FadeTransition(Duration.millis(200), n);
                f.setToValue(1);
                f.play();
                return;
            }
            javafx.geometry.Bounds now = n.localToScene(n.getLayoutBounds());
            double dx = old.getMinX() - now.getMinX(), dy = old.getMinY() - now.getMinY();
            if (Math.abs(dx) < 1 && Math.abs(dy) < 1) return;
            Node col = n.getParent();
            if (col != null) col.setViewOrder(-1);
            n.setTranslateX(dx);
            n.setTranslateY(dy);
            TranslateTransition t = new TranslateTransition(Duration.millis(220), n);
            t.setToX(0);
            t.setToY(0);
            t.setInterpolator(javafx.animation.Interpolator.SPLINE(0.2, 0.8, 0.2, 1));
            t.setOnFinished(e -> { if (col != null) col.setViewOrder(0); });
            t.play();
        });
    }

    /** Marks a card that {@link #flip} follows across redraws. */
    public static <T extends Node> T flipId(T n, Object id) {
        n.getProperties().put("flip", id);
        return n;
    }

    private static void walk(Node n, Consumer<Node> f) {
        if (n.getProperties().containsKey("flip")) f.accept(n);
        if (n instanceof Parent p) for (Node c : p.getChildrenUnmodifiable()) walk(c, f);
    }

    /** A question before an action that touches money or a guest; the button says what will happen. */
    public static boolean confirm(Node owner, String title, String consequence, String okText) {
        Label body = label(consequence, "confirm-text");
        body.setWrapText(true);
        body.setMaxWidth(380);
        return ask(owner, title, null, body, okText);
    }

    /** True when every word of {@code query} is found in one of the texts (case and ë/ç ignored). */
    public static boolean matches(String query, String... texts) {
        if (query == null || query.isBlank()) return true;
        String all = fold(String.join(" ", texts));
        for (String w : fold(query).split("\\s+")) if (!all.contains(w)) return false;
        return true;
    }

    private static String fold(String s) {
        return java.text.Normalizer.normalize(s.toLowerCase(SQ), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** A dialog with the app's look, the given content and an OK button; true when OK was pressed. */
    public static boolean ask(Node owner, String title, String header, Node content, String okText) {
        return ask(owner, title, header, content, okText, null);
    }

    /** As {@link #ask}, with the OK button off while {@code valid} is false. */
    public static boolean ask(Node owner, String title, String header, Node content, String okText,
                              javafx.beans.value.ObservableBooleanValue valid) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(header);
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(new ButtonType("Anulo", ButtonBar.ButtonData.CANCEL_CLOSE), ok);
        d.getDialogPane().setContent(content);
        if (valid != null) d.getDialogPane().lookupButton(ok).disableProperty().bind(javafx.beans.binding.Bindings.not(valid));
        if (owner.getScene() != null) d.initOwner(owner.getScene().getWindow());
        styleDialog(d, owner);
        return d.showAndWait().filter(b -> b == ok).isPresent();
    }

    /** A labelled field for dialogs. */
    public static VBox field(String title, Node input) {
        input.getStyleClass().add("form-input");
        return new VBox(6, label(title, "form-label"), input);
    }

    /** Whole lekë typed by the user ("12.500", "12500 L"); -1 when it is not a number. */
    public static long parseLek(String s) {
        String digits = s == null ? "" : s.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 12) return -1;
        return Long.parseLong(digits);
    }

    /** Horizontal bar rows: name, a filled track and the value, for breakdowns. */
    public static VBox barList(List<String> names, List<Double> values, List<String> shown, String fillClass) {
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(1);
        VBox box = new VBox(12);
        for (int i = 0; i < names.size(); i++) box.getChildren().add(barRow(names.get(i), values.get(i), max, shown.get(i), fillClass));
        return box;
    }

    /** One bar row; the track's full width stands for {@code max}. */
    public static VBox barRow(String name, double value, double max, String shown, String fillClass) {
        Region fill = new Region();
        fill.getStyleClass().addAll("hbar-fill", fillClass);
        StackPane track = new StackPane(fill);
        track.getStyleClass().add("hbar-track");
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.02, value / Math.max(1e-9, max))));
        fill.setMinWidth(0);
        Label n = label(name, "hbar-name");
        Label v = label(shown, "hbar-value");
        v.setMinWidth(Label.USE_PREF_SIZE);
        HBox top = new HBox(8, n, hgrow(), v);
        top.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, top, track);
    }

    /** A bold first line over a small grey second line, for table cells. */
    public static VBox twoLine(String main, String sub) {
        Label a = label(main, "td", "td-strong");
        a.setMinWidth(0);
        Label b = label(sub, "muted-small");
        b.setMinWidth(0);
        return new VBox(3, a, b);
    }

    /** Avatar with a name and a second line. */
    public static HBox withAvatar(String name, String sub) {
        HBox h = new HBox(10, avatar(name, 32), twoLine(name, sub));
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMinWidth(0);
        return h;
    }

    /** Gives a dialog the app's stylesheet and the current light or dark mode. */
    public static void styleDialog(Dialog<?> d, Node owner) {
        DialogPane p = d.getDialogPane();
        if (owner.getScene() != null) {
            p.getStylesheets().setAll(owner.getScene().getStylesheets());
            p.setStyle(owner.getScene().getRoot().getStyle());
        }
        if (Theme.get().isDark()) p.getStyleClass().add("dark");
        // no Windows title bar: a rounded card of the app, the page behind it blurred and dimmed
        p.getStyleClass().add("app-dialog");
        p.setGraphic(null);
        if (!d.isShowing()) {
            try { d.initStyle(javafx.stage.StageStyle.TRANSPARENT); } catch (IllegalStateException ignored) { }
        }
        // the title was in the Windows bar; without it, show it as the heading (the business form has its own)
        boolean ownHeading = p.getContent() != null && p.getContent().getClass().getSimpleName().equals("BusinessForm");
        if (d.getHeaderText() == null && d.getTitle() != null && !d.getTitle().isBlank() && !ownHeading) d.setHeaderText(d.getTitle());
        Parent behind = owner.getScene() == null ? null : owner.getScene().getRoot();
        javafx.scene.effect.Effect before = behind == null ? null : behind.getEffect();
        d.setOnShowing(e -> {
            if (p.getScene() != null) p.getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
            // "Anulo" first, the main action last on the right
            if (p.lookup(".button-bar") instanceof ButtonBar bb) bb.setButtonOrder(ButtonBar.BUTTON_ORDER_MAC_OS);
            if (behind != null) {
                javafx.scene.effect.ColorAdjust dim = new javafx.scene.effect.ColorAdjust(0, 0, Theme.get().isDark() ? -0.25 : -0.12, 0);
                dim.setInput(new javafx.scene.effect.GaussianBlur(10));
                behind.setEffect(dim);
            }
        });
        d.setOnHidden(e -> { if (behind != null) behind.setEffect(before); });
        // drag the card to move it
        double[] at = new double[2];
        p.setOnMousePressed(e -> { at[0] = e.getScreenX() - p.getScene().getWindow().getX(); at[1] = e.getScreenY() - p.getScene().getWindow().getY(); });
        p.setOnMouseDragged(e -> {
            if (!(e.getTarget() instanceof Node n) || n.getStyleClass().contains("header-panel") || n == p || n.getParent() != null && n.getParent().getStyleClass().contains("header-panel")) {
                p.getScene().getWindow().setX(e.getScreenX() - at[0]);
                p.getScene().getWindow().setY(e.getScreenY() - at[1]);
            }
        });
    }

}
