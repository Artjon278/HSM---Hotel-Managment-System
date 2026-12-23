package com.hms.desktop.ui.charts;

import com.hms.desktop.model.Dashboard.Revenue;
import com.hms.desktop.theme.Theme;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.*;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/** Smooth monthly revenue line with a soft fill and a callout on the best month. */
public final class RevenueChart extends ScaledChart {

    static final double LEFT = 44, TOP = 20, BASE = 200;
    private static final double W = 460, H = 230, FIRST_X = 70, END_PAD = 30;

    private final Revenue data;
    private Path area = new Path();
    private final InvalidationListener themeListener = o -> paintArea();
    private boolean drawnOnce;

    public RevenueChart(Revenue data) {
        super(W, H);
        this.data = data;
        Theme.get().paletteProperty().addListener(new WeakInvalidationListener(themeListener));
        Theme.get().darkProperty().addListener(new WeakInvalidationListener(themeListener));
    }

    @Override
    protected void draw(double w) {
        var g = content().getChildren();
        double right = w - 8;

        // grid + y labels
        int rows = data.axisLabels().size();
        double rowStep = (BASE - TOP) / rows;
        for (int i = 0; i < rows; i++) {
            double y = TOP + i * rowStep;
            g.add(gridLine(y, true, right));
            g.add(axisText(data.axisLabels().get(i), y + 4));
        }
        g.add(gridLine(BASE, false, right));
        g.add(axisText("0", BASE + 4));

        // points
        List<Double> values = data.values();
        int n = values.size();
        double step = (w - END_PAD - FIRST_X) / Math.max(1, n - 1);
        double[] xs = new double[n], ys = new double[n];
        int peak = 0;
        for (int i = 0; i < n; i++) {
            xs[i] = FIRST_X + i * step;
            ys[i] = BASE - values.get(i) / data.axisMax() * (BASE - TOP);
            if (values.get(i) > values.get(peak)) peak = i;
        }

        area = new Path();
        Path line = new Path();
        line.getStyleClass().add("rev-line");
        area.getElements().add(new MoveTo(xs[0], ys[0]));
        line.getElements().add(new MoveTo(xs[0], ys[0]));
        for (int i = 1; i < n; i++) {
            double mx = (xs[i - 1] + xs[i]) / 2;
            area.getElements().add(new CubicCurveTo(mx, ys[i - 1], mx, ys[i], xs[i], ys[i]));
            line.getElements().add(new CubicCurveTo(mx, ys[i - 1], mx, ys[i], xs[i], ys[i]));
        }
        area.getElements().addAll(new LineTo(xs[n - 1], BASE), new LineTo(xs[0], BASE), new ClosePath());
        area.setStroke(null);
        area.getStyleClass().add("rev-area");
        paintArea();
        g.addAll(area, line);

        // dots on every month; the callout sits on the best month and follows the mouse
        Line drop = new Line();
        drop.getStyleClass().add("rev-peak-line");
        Circle dot = new Circle(5);
        dot.getStyleClass().add("rev-dot");
        Rectangle box = new Rectangle(104, 40);
        box.setArcWidth(16);
        box.setArcHeight(16);
        box.getStyleClass().add("rev-callout");
        Text t1 = new Text();
        t1.getStyleClass().add("rev-callout-sub");
        Text t2 = new Text();
        t2.getStyleClass().add("rev-callout-value");
        javafx.scene.Group callout = new javafx.scene.Group(drop, dot, box, t1, t2);
        callout.setMouseTransparent(true);
        for (int i = 0; i < n; i++) {
            Circle small = new Circle(xs[i], ys[i], 3.2);
            small.getStyleClass().add("rev-point");
            small.setMouseTransparent(true);
            g.add(small);
        }
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("sq-AL"));
        nf.setMaximumFractionDigits(2);
        final int best = peak;
        java.util.function.IntConsumer place = i -> {
            drop.setStartX(xs[i]); drop.setEndX(xs[i]); drop.setStartY(ys[i]); drop.setEndY(BASE);
            dot.setCenterX(xs[i]); dot.setCenterY(ys[i]);
            double bx = xs[i] + 14 + box.getWidth() > right ? xs[i] - 14 - box.getWidth() : xs[i] + 14;
            double by = Math.max(ys[i] - 48, 2);
            box.setX(bx); box.setY(by);
            t1.setText(data.months().get(i) + (i == best ? " · kulmi" : ""));
            t2.setText(i == best ? data.peakLabel() : nf.format(values.get(i)) + " mln L");
            t1.setX(bx + 12); t1.setY(by + 16);
            t2.setX(bx + 12); t2.setY(by + 32);
        };
        place.accept(best);
        g.add(callout);

        // x labels + hover columns
        double colW = step;
        for (int i = 0; i < n; i++) {
            g.add(centered(data.months().get(i), xs[i], 222, "axis-text"));
            Rectangle hit = new Rectangle(xs[i] - colW / 2, TOP - 10, colW, BASE - TOP + 30);
            hit.setFill(Color.TRANSPARENT);
            hit.getStyleClass().add("hit");
            final int col = i;
            hit.setOnMouseEntered(e -> place.accept(col));
            hit.setOnMouseExited(e -> place.accept(best));
            g.add(hit);
        }

        // the line draws itself from left to right the first time
        if (!drawnOnce) {
            drawnOnce = true;
            Rectangle reveal = new Rectangle(0, 0, 0, H);
            javafx.scene.Group shapes = new javafx.scene.Group();
            g.remove(area);
            g.remove(line);
            shapes.getChildren().addAll(area, line);
            shapes.setClip(reveal);
            g.add(g.indexOf(callout) - n, shapes);
            new javafx.animation.Timeline(new javafx.animation.KeyFrame(Duration.millis(800),
                    new javafx.animation.KeyValue(reveal.widthProperty(), w, javafx.animation.Interpolator.EASE_OUT))).play();
        }
    }

    private void paintArea() {
        Color c = Theme.get().accent();
        double top = Theme.get().isDark() ? 0.24 : 0.16;
        area.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, c.deriveColor(0, 1, 1, top)), new Stop(1, c.deriveColor(0, 1, 1, 0))));
    }

    static Line gridLine(double y, boolean dashed, double right) {
        Line l = new Line(LEFT, y, right, y);
        l.getStyleClass().add(dashed ? "grid-line" : "base-line");
        return l;
    }

    static Text axisText(String s, double y) {
        Text t = new Text(s);
        t.getStyleClass().add("axis-text");
        t.setX(38 - t.getLayoutBounds().getWidth());
        t.setY(y);
        // right-align after CSS font is applied
        t.layoutBoundsProperty().addListener((o, a, b) -> t.setX(38 - b.getWidth()));
        return t;
    }

    static Text centered(String s, double cx, double y, String styleClass) {
        Text t = new Text(s);
        t.getStyleClass().add(styleClass);
        t.setTextAlignment(TextAlignment.CENTER);
        t.setY(y);
        t.setX(cx - t.getLayoutBounds().getWidth() / 2);
        t.layoutBoundsProperty().addListener((o, a, b) -> t.setX(cx - b.getWidth() / 2));
        return t;
    }
}
