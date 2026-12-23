package com.hms.desktop.ui.charts;

import com.hms.desktop.model.Dashboard.Activity;
import javafx.scene.control.Tooltip;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import static com.hms.desktop.ui.charts.RevenueChart.*;

/** Paired daily bars, e.g. booked vs cancelled for the last 7 days. */
public final class ActivityChart extends ScaledChart {

    private static final double TOP = 20, BASE = 200;

    public ActivityChart(Activity data) {
        super(460, 230);
        var g = content().getChildren();
        int max = data.axisMax();
        for (int i = 0; i < 3; i++) {
            double y = TOP + i * (BASE - TOP) / 3;
            g.add(gridLine(y, true));
            g.add(axisText(String.valueOf(max - i * max / 3), y + 4));
        }
        g.add(gridLine(BASE, false));
        g.add(axisText("0", BASE + 4));

        for (int i = 0; i < data.days().size(); i++) {
            double cx = 80 + i * 58;
            int a = data.a().get(i), b = data.b().get(i);
            g.add(bar(cx - 18, a, max, "bar-a", data.days().get(i) + " · " + data.seriesA() + ": " + a));
            g.add(bar(cx + 2, b, max, "bar-b", data.days().get(i) + " · " + data.seriesB() + ": " + b));
            g.add(centered(data.days().get(i), cx - 2 + 2, 222, "axis-text"));
        }
    }

    private static Rectangle bar(double x, int v, int max, String styleClass, String tip) {
        double h = Math.max(v / (double) max * (BASE - TOP), 6);
        Rectangle r = new Rectangle(x, BASE - h, 16, h);
        r.setArcWidth(8);
        r.setArcHeight(8);
        r.getStyleClass().add(styleClass);
        Tooltip t = new Tooltip(tip);
        t.setShowDelay(Duration.millis(80));
        Tooltip.install(r, t);
        return r;
    }
}
