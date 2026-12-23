package com.hms.desktop.ui.charts;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import static com.hms.desktop.ui.charts.RevenueChart.*;

/**
 * Vertical bars per category, one bar per series side by side, with rounded tops.
 * Hovering a category lights its column and shows every series' value in a small box.
 * Bars grow from the base the first time the chart is drawn.
 * Negative values (a loss) hang below a zero line when {@code min} is below 0.
 */
public final class Bars extends ScaledChart {

    /** A series: its name for the hover box, the CSS class that colours it, and one value per category. */
    public record Series(String name, String styleClass, List<Double> values) {}

    private static final double FIRST_PAD = 34, END_PAD = 26;

    private final List<String> categories;
    private final List<Series> series;
    private final double min, max;
    private final List<String> axis;
    private final DoubleFunction<String> format;
    private final int highlight;
    private boolean animated;
    /** Series the user switched off in the legend, and the column they clicked to keep open. */
    private final java.util.Set<Integer> off = new java.util.HashSet<>();
    private int pinned = -1;
    private final List<List<Rectangle>> byCol = new ArrayList<>();
    private final List<List<Rectangle>> bySeries = new ArrayList<>();

    /**
     * @param axis      gridline labels from the top down; the last one sits on the base (or zero) line
     * @param highlight a category drawn stronger (e.g. today), or -1
     */
    public Bars(List<String> categories, List<Series> series, double min, double max, List<String> axis,
                DoubleFunction<String> format, int highlight) {
        super(460, 230);
        this.categories = categories;
        this.series = series;
        this.min = min;
        this.max = max;
        this.axis = axis;
        this.format = format;
        this.highlight = highlight;
    }

    private double y(double v) {
        return BASE - (v - min) / (max - min) * (BASE - TOP);
    }

    @Override
    protected void draw(double w) {
        var g = content().getChildren();
        double right = w - 8;

        int rows = axis.size() - 1;
        for (int i = 0; i <= rows; i++) {
            double y = TOP + i * (BASE - TOP) / Math.max(1, rows);
            boolean zero = min < 0 && Math.abs(y - y(0)) < 0.5;
            g.add(gridLine(y, i < rows && !zero, right));
            g.add(axisText(axis.get(i), y + 4));
        }

        int n = categories.size();
        int s = series.size();
        double slot = (right - LEFT - FIRST_PAD - END_PAD) / Math.max(1, n - 1);
        double barW = Math.max(8, Math.min(22, (slot * 0.62) / s));
        double group = barW * s + 4 * (s - 1);
        double zeroY = y(Math.max(0, min));

        byCol.clear();
        bySeries.clear();
        for (int k = 0; k < s; k++) bySeries.add(new ArrayList<>());
        List<Rectangle> grown = new ArrayList<>();
        List<Rectangle> bands = new ArrayList<>();
        List<Runnable> openCol = new ArrayList<>();
        List<double[]> targets = new ArrayList<>();
        Group hover = new Group();
        hover.setMouseTransparent(true);

        for (int i = 0; i < n; i++) {
            double cx = LEFT + FIRST_PAD + i * slot;

            Rectangle band = new Rectangle(cx - Math.max(group, 28) / 2 - 8, TOP - 8, Math.max(group, 28) + 16, BASE - TOP + 16);
            band.setArcWidth(14);
            band.setArcHeight(14);
            band.getStyleClass().add("bar-band");
            if (i == highlight) band.getStyleClass().add("bar-band-on");
            g.add(band);
            bands.add(band);
            List<Rectangle> colBars = new ArrayList<>();
            byCol.add(colBars);

            for (int k = 0; k < s; k++) {
                double v = series.get(k).values().get(i);
                double top = v >= 0 ? y(v) : zeroY;
                double h = Math.max(Math.abs(y(v) - zeroY), 3);
                if (v >= 0) top = zeroY - h;
                Rectangle r = new Rectangle(cx - group / 2 + k * (barW + 4), top, barW, h);
                r.setArcWidth(Math.min(barW, 10));
                r.setArcHeight(Math.min(barW, 10));
                r.getStyleClass().addAll("bar", series.get(k).styleClass(), v < 0 ? "bar-neg" : "bar-pos");
                r.setMouseTransparent(true);
                r.setOpacity(off.contains(k) ? 0.08 : 1);
                g.add(r);
                grown.add(r);
                colBars.add(r);
                bySeries.get(k).add(r);
                targets.add(new double[]{top, h, v >= 0 ? 1 : 0});
            }
            Text label = centered(categories.get(i), cx, 222, i == highlight ? "axis-strong" : "axis-text");
            g.add(label);

            // hover target: the whole column
            final int col = i;
            Rectangle hit = new Rectangle(cx - slot / 2, TOP - 10, slot, BASE - TOP + 30);
            hit.setFill(Color.TRANSPARENT);
            hit.getStyleClass().add("hit");
            hit.setCursor(javafx.scene.Cursor.HAND);
            Runnable focusCol = () -> {
                band.getStyleClass().add("bar-band-hover");
                showBox(hover, col, cx, right);
                dim(col);
            };
            openCol.add(focusCol);
            hit.setOnMouseEntered(e -> {
                if (pinned >= 0 && pinned != col) bands.get(pinned).getStyleClass().remove("bar-band-hover");
                focusCol.run();
            });
            hit.setOnMouseExited(e -> {
                band.getStyleClass().remove("bar-band-hover");
                hover.getChildren().clear();
                dim(-1);
                if (pinned >= 0) openCol.get(pinned).run();
            });
            // a click keeps this column open (and highlights it); a second click lets it go
            hit.setOnMouseClicked(e -> {
                if (pinned >= 0 && pinned < bands.size()) bands.get(pinned).getStyleClass().remove("bar-band-pin");
                pinned = pinned == col ? -1 : col;
                if (pinned >= 0) band.getStyleClass().add("bar-band-pin");
            });
            if (pinned == i) band.getStyleClass().add("bar-band-pin");
            g.add(hit);
        }
        if (min < 0) {
            Line zero = new Line(LEFT, zeroY, right, zeroY);
            zero.getStyleClass().add("base-line");
            g.add(zero);
        }
        g.add(hover);
        if (pinned >= 0 && pinned < openCol.size()) openCol.get(pinned).run();

        if (!animated) {
            animated = true;
            Timeline t = new Timeline();
            for (int i = 0; i < grown.size(); i++) {
                Rectangle r = grown.get(i);
                double[] tg = targets.get(i);
                double from = tg[2] == 1 ? zeroY : zeroY;
                r.setHeight(0.01);
                r.setY(from);
                Duration at = Duration.millis(520 + (i / Math.max(1, s)) * 45);
                t.getKeyFrames().add(new KeyFrame(at,
                        new KeyValue(r.heightProperty(), tg[1], Interpolator.EASE_OUT),
                        new KeyValue(r.yProperty(), tg[0], Interpolator.EASE_OUT)));
            }
            t.play();
        }
    }

    private void showBox(Group hover, int col, double cx, double right) {
        hover.getChildren().clear();
        List<Node> rows = new ArrayList<>();
        Text title = new Text(categories.get(col));
        title.getStyleClass().add("rev-callout-sub");
        List<Integer> on = new ArrayList<>();
        for (int k = 0; k < series.size(); k++) if (!off.contains(k)) on.add(k);
        double boxW = 132, lineH = 16, boxH = 22 + lineH * on.size();
        double x = Math.min(Math.max(cx - boxW / 2, LEFT), right - boxW);
        double y = 0;
        Rectangle box = new Rectangle(x, y, boxW, boxH);
        box.setArcWidth(14);
        box.setArcHeight(14);
        box.getStyleClass().add("rev-callout");
        title.setX(x + 10);
        title.setY(y + 15);
        rows.add(box);
        rows.add(title);
        for (int j = 0; j < on.size(); j++) {
            int k = on.get(j);
            Series sr = series.get(k);
            double ly = y + 15 + lineH * (j + 1);
            Circle dot = new Circle(x + 14, ly - 4, 4);
            dot.getStyleClass().addAll("bar", sr.styleClass());
            Text name = new Text(sr.name());
            name.getStyleClass().add("rev-callout-sub");
            name.setX(x + 24);
            name.setY(ly);
            Text val = new Text(format.apply(sr.values().get(col)));
            val.getStyleClass().add("rev-callout-value-small");
            val.setY(ly);
            val.setX(x + boxW - 10 - val.getLayoutBounds().getWidth());
            val.layoutBoundsProperty().addListener((o, a, b) -> val.setX(x + boxW - 10 - b.getWidth()));
            rows.add(dot);
            rows.add(name);
            rows.add(val);
        }
        hover.getChildren().addAll(rows);
    }

    /** Other columns fade while one is looked at; -1 brings them all back. */
    private void dim(int col) {
        for (int i = 0; i < byCol.size(); i++) {
            for (int k = 0; k < byCol.get(i).size(); k++) {
                Rectangle r = byCol.get(i).get(k);
                double base = off.contains(k) ? 0.08 : 1;
                r.setOpacity(col < 0 || i == col ? base : base * 0.4);
            }
        }
    }

    /**
     * The legend for this chart: one chip per series; a click hides or shows that series
     * (at least one stays on). Use it instead of a plain legend so the user can compare.
     */
    public javafx.scene.layout.HBox legend() {
        javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(8);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        for (int k = 0; k < series.size(); k++) {
            int idx = k;
            javafx.scene.layout.Region sw = new javafx.scene.layout.Region();
            sw.getStyleClass().addAll("swatch", series.get(k).styleClass());
            javafx.scene.control.ToggleButton chip = new javafx.scene.control.ToggleButton(series.get(k).name(), sw);
            chip.getStyleClass().add("legend-chip");
            chip.setSelected(true);
            chip.setTooltip(new javafx.scene.control.Tooltip("Kliko për ta fshehur ose shfaqur"));
            chip.setOnAction(e -> {
                if (!chip.isSelected() && off.size() == series.size() - 1) { chip.setSelected(true); return; }
                if (chip.isSelected()) off.remove(idx); else off.add(idx);
                for (Rectangle r : bySeries.get(idx)) {
                    new Timeline(new KeyFrame(Duration.millis(200),
                            new KeyValue(r.opacityProperty(), chip.isSelected() ? 1 : 0.08, Interpolator.EASE_OUT))).play();
                }
            });
            box.getChildren().add(chip);
        }
        return box;
    }
}
