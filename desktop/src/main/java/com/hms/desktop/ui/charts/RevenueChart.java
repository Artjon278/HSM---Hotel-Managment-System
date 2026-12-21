package com.hms.desktop.ui.charts;

import com.hms.desktop.model.Dashboard.Revenue;
import com.hms.desktop.theme.Palette;
import com.hms.desktop.theme.Theme;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.scene.control.Tooltip;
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

    private static final double W = 460, H = 230;
    private static final double LEFT = 44, RIGHT = 452, TOP = 20, BASE = 200;
    private static final double FIRST_X = 70, STEP_X = 72;

    private final Path area = new Path();
    private final ChangeListener<Palette> paletteListener = (o, a, p) -> paintArea(p);

    public RevenueChart(Revenue data) {
        super(W, H);
        var g = content().getChildren();

        // grid + y labels
        int rows = data.axisLabels().size();
        double rowStep = (BASE - TOP) / rows;
        for (int i = 0; i < rows; i++) {
            double y = TOP + i * rowStep;
            g.add(gridLine(y, true));
            g.add(axisText(data.axisLabels().get(i), y + 4));
        }
        g.add(gridLine(BASE, false));
        g.add(axisText("0", BASE + 4));

        // points
        List<Double> values = data.values();
        int n = values.size();
        double[] xs = new double[n], ys = new double[n];
        int peak = 0;
        for (int i = 0; i < n; i++) {
            xs[i] = FIRST_X + i * STEP_X;
            ys[i] = BASE - values.get(i) / data.axisMax() * (BASE - TOP);
            if (values.get(i) > values.get(peak)) peak = i;
        }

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
        paintArea(Theme.get().palette());
        Theme.get().paletteProperty().addListener(new WeakChangeListener<>(paletteListener));
        g.addAll(area, line);

        // peak marker + callout
        Line drop = new Line(xs[peak], ys[peak], xs[peak], BASE);
        drop.getStyleClass().add("rev-peak-line");
        Circle dot = new Circle(xs[peak], ys[peak], 5);
        dot.getStyleClass().add("rev-dot");
        double boxW = 96, boxH = 38;
        double boxX = Math.min(xs[peak] + 16, RIGHT - boxW);
        double boxY = Math.max(ys[peak] - 46, 2);
        Rectangle box = new Rectangle(boxX, boxY, boxW, boxH);
        box.setArcWidth(16);
        box.setArcHeight(16);
        box.getStyleClass().add("rev-callout");
        Text t1 = centered(data.months().get(peak) + " · kulmi", boxX + boxW / 2, boxY + 15, "rev-callout-sub");
        Text t2 = centered(data.peakLabel(), boxX + boxW / 2, boxY + 30, "rev-callout-value");
        g.addAll(drop, dot, box, t1, t2);

        // x labels + hover targets
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("sq-AL"));
        nf.setMaximumFractionDigits(2);
        for (int i = 0; i < n; i++) {
            g.add(centered(data.months().get(i), xs[i], 222, "axis-text"));
            Circle hit = new Circle(xs[i], ys[i], 12, Color.TRANSPARENT);
            hit.getStyleClass().add("hit");
            Tooltip tip = new Tooltip(data.months().get(i) + ": " + nf.format(values.get(i)) + " mln L");
            tip.setShowDelay(Duration.millis(80));
            Tooltip.install(hit, tip);
            g.add(hit);
        }
    }

    private void paintArea(Palette p) {
        Color c = p.accent();
        area.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, c.deriveColor(0, 1, 1, 0.16)), new Stop(1, c.deriveColor(0, 1, 1, 0))));
    }

    static Line gridLine(double y, boolean dashed) {
        Line l = new Line(LEFT, y, RIGHT, y);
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
