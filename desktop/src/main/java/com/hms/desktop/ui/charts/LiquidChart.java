package com.hms.desktop.ui.charts;

import com.hms.desktop.theme.Theme;
import com.hms.desktop.ui.kit.Kit;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.*;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.List;
import java.util.function.DoubleFunction;

/**
 * A soft line chart: a smooth curve through the points with a glowing fill below it, a dashed
 * reference line (an average or a goal), and a dot that follows the mouse with the day and value.
 * Resizes with its parent. The curve draws in from the left the first time it appears.
 */
public final class LiquidChart extends Pane {

    private static final double LEFT = 64, RIGHT = 18, TOP = 18, BOTTOM = 30;

    private final List<String> labels;
    private final List<Double> values;
    private final double top;
    private final List<String> axis;
    private final DoubleFunction<String> format;
    private final Double reference;
    private final String referenceName;
    private final String seriesName;

    private final Rectangle reveal = new Rectangle();
    private boolean revealed;

    /**
     * @param top       value at the top line; the axis has three lines (top, 2/3, 1/3) and 0
     * @param axis      four labels, top to bottom
     * @param reference a dashed horizontal line, or null
     */
    public LiquidChart(List<String> labels, List<Double> values, double top, List<String> axis,
                       DoubleFunction<String> format, String seriesName, Double reference, String referenceName) {
        this.labels = labels;
        this.values = values;
        this.top = top <= 0 ? 1 : top;
        this.axis = axis;
        this.format = format;
        this.seriesName = seriesName;
        this.reference = reference;
        this.referenceName = referenceName;
        getStyleClass().add("liquid");
        setMinHeight(200);
        widthProperty().addListener(o -> draw());
        heightProperty().addListener(o -> draw());
    }

    private double x(int i, double w) {
        return LEFT + (w - LEFT - RIGHT) * (labels.size() == 1 ? 0.5 : (double) i / (labels.size() - 1));
    }

    private double y(double v, double h) {
        return TOP + (h - TOP - BOTTOM) * (1 - Math.max(0, Math.min(1.08, v / top)));
    }

    private void draw() {
        double w = getWidth(), h = getHeight();
        if (w <= LEFT + RIGHT || h <= TOP + BOTTOM) return;
        getChildren().clear();
        boolean dark = Theme.get().darkProperty().get();
        Color accent = dark ? Color.web("#c17cff") : Color.web("#7b3bbf");

        // grid
        for (int i = 0; i < 4; i++) {
            double gy = TOP + (h - TOP - BOTTOM) * i / 3.0;
            Line l = new Line(LEFT, gy, w - RIGHT, gy);
            l.getStyleClass().add(i == 3 ? "liquid-base" : "liquid-grid");
            Text t = new Text(i < axis.size() ? axis.get(i) : "");
            t.getStyleClass().add("liquid-axis");
            t.setX(LEFT - 12 - t.getLayoutBounds().getWidth());
            t.setY(gy + 4);
            getChildren().addAll(l, t);
        }
        for (int i = 0; i < labels.size(); i++) {
            Text t = new Text(labels.get(i));
            t.getStyleClass().addAll("liquid-axis", i == labels.size() - 1 ? "liquid-axis-today" : "liquid-axis-day");
            t.setX(x(i, w) - t.getLayoutBounds().getWidth() / 2);
            t.setY(h - 8);
            getChildren().add(t);
        }

        // the curve: a monotone cubic through every point, so it never overshoots between days
        int n = values.size();
        double[] xs = new double[n], ys = new double[n];
        for (int i = 0; i < n; i++) { xs[i] = x(i, w); ys[i] = y(values.get(i), h); }
        Path line = new Path(), area = new Path();
        line.getElements().add(new MoveTo(xs[0], ys[0]));
        area.getElements().add(new MoveTo(xs[0], h - BOTTOM));
        area.getElements().add(new LineTo(xs[0], ys[0]));
        double[] m = slopes(xs, ys);
        for (int i = 1; i < n; i++) {
            double dx = (xs[i] - xs[i - 1]) / 3;
            CubicCurveTo c = new CubicCurveTo(xs[i - 1] + dx, ys[i - 1] + m[i - 1] * dx, xs[i] - dx, ys[i] - m[i] * dx, xs[i], ys[i]);
            line.getElements().add(c);
            area.getElements().add(new CubicCurveTo(c.getControlX1(), c.getControlY1(), c.getControlX2(), c.getControlY2(), c.getX(), c.getY()));
        }
        area.getElements().addAll(new LineTo(xs[n - 1], h - BOTTOM), new ClosePath());
        area.setStroke(null);
        area.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, accent.deriveColor(0, 1, 1, dark ? 0.42 : 0.40)),
                new Stop(0.65, accent.deriveColor(0, 1, 1, dark ? 0.10 : 0.10)),
                new Stop(1, accent.deriveColor(0, 1, 1, 0))));
        line.setStroke(accent);
        line.setStrokeWidth(3);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        line.setStrokeLineJoin(StrokeLineJoin.ROUND);
        line.setFill(null);
        line.setEffect(new javafx.scene.effect.DropShadow(14, accent.deriveColor(0, 1, 1, dark ? 0.55 : 0.35)));
        line.setMouseTransparent(true);
        area.setMouseTransparent(true);

        // the dashed reference: an average or a goal
        if (reference != null) {
            double ry = y(reference, h);
            Line r = new Line(LEFT, ry, w - RIGHT, ry);
            r.getStyleClass().add("liquid-ref");
            r.getStrokeDashArray().setAll(6.0, 6.0);
            Label rl = new Label(referenceName + " · " + format.apply(reference));
            rl.getStyleClass().add("liquid-ref-label");
            rl.setLayoutX(LEFT + 8);
            rl.setLayoutY(ry - 26);
            getChildren().addAll(r, rl);
        }
        getChildren().addAll(area, line);

        // today's point stays marked; another point follows the mouse
        Circle today = dot(xs[n - 1], ys[n - 1], accent, dark);
        Line guide = new Line();
        guide.getStyleClass().add("liquid-guide");
        guide.setVisible(false);
        Circle hover = dot(0, 0, accent, dark);
        hover.setVisible(false);
        Label dayL = new Label(), valL = new Label();
        dayL.getStyleClass().add("liquid-tip-day");
        valL.getStyleClass().add("liquid-tip-value");
        VBox tip = new VBox(1, dayL, valL);
        tip.getStyleClass().add("liquid-tip");
        tip.setAlignment(Pos.CENTER_LEFT);
        tip.setVisible(false);
        tip.setMouseTransparent(true);
        guide.setMouseTransparent(true);
        hover.setMouseTransparent(true);
        today.setMouseTransparent(true);
        getChildren().addAll(guide, today, hover, tip);

        Rectangle hit = new Rectangle(LEFT, 0, w - LEFT - RIGHT, h - BOTTOM + 4);
        hit.setFill(Color.TRANSPARENT);
        getChildren().add(getChildren().indexOf(guide), hit);
        hit.setOnMouseMoved(e -> {
            int i = 0;
            for (int k = 1; k < n; k++) if (Math.abs(xs[k] - e.getX()) < Math.abs(xs[i] - e.getX())) i = k;
            guide.setStartX(xs[i]); guide.setEndX(xs[i]); guide.setStartY(TOP); guide.setEndY(h - BOTTOM);
            hover.setCenterX(xs[i]); hover.setCenterY(ys[i]);
            dayL.setText(labels.get(i) + (i == n - 1 ? " (sot)" : ""));
            valL.setText(seriesName + "  " + format.apply(values.get(i)));
            tip.applyCss();
            tip.autosize();
            double tx = xs[i] + 12, tw = tip.prefWidth(-1);
            if (tx + tw > w - RIGHT) tx = xs[i] - 12 - tw;
            tip.relocate(tx, Math.max(0, ys[i] - 52));
            guide.setVisible(true); hover.setVisible(true); tip.setVisible(true);
        });
        hit.setOnMouseExited(e -> { guide.setVisible(false); hover.setVisible(false); tip.setVisible(false); });

        // draw in from the left, once
        reveal.setHeight(h);
        if (!revealed) {
            revealed = true;
            reveal.setWidth(Kit.motion() ? 0 : w);
            new Timeline(new KeyFrame(Duration.millis(Kit.motion() ? 900 : 1),
                    new KeyValue(reveal.widthProperty(), w, Interpolator.SPLINE(0.25, 0.1, 0.25, 1)))).play();
        } else {
            reveal.setWidth(w);
        }
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(reveal.widthProperty());
        clip.setHeight(h);
        line.setClip(clip);
        Rectangle clip2 = new Rectangle();
        clip2.widthProperty().bind(reveal.widthProperty());
        clip2.setHeight(h);
        area.setClip(clip2);
    }

    private static Circle dot(double cx, double cy, Color accent, boolean dark) {
        Circle c = new Circle(cx, cy, 5.5);
        c.setFill(dark ? Color.web("#170714") : Color.WHITE);
        c.setStroke(accent);
        c.setStrokeWidth(3);
        c.setEffect(new javafx.scene.effect.DropShadow(10, accent.deriveColor(0, 1, 1, 0.5)));
        return c;
    }

    /** Fritsch–Carlson slopes: smooth, and flat where the values turn, so the curve never swings past a point. */
    private static double[] slopes(double[] x, double[] y) {
        int n = x.length;
        double[] m = new double[n], d = new double[Math.max(1, n - 1)];
        if (n < 2) return m;
        for (int i = 0; i < n - 1; i++) d[i] = (y[i + 1] - y[i]) / (x[i + 1] - x[i]);
        m[0] = d[0];
        m[n - 1] = d[n - 2];
        for (int i = 1; i < n - 1; i++) m[i] = d[i - 1] * d[i] <= 0 ? 0 : (d[i - 1] + d[i]) / 2;
        for (int i = 0; i < n - 1; i++) {
            if (d[i] == 0) { m[i] = 0; m[i + 1] = 0; continue; }
            double a = m[i] / d[i], b = m[i + 1] / d[i], s = a * a + b * b;
            if (s > 9) { double t = 3 / Math.sqrt(s); m[i] = t * a * d[i]; m[i + 1] = t * b * d[i]; }
        }
        return m;
    }
}
