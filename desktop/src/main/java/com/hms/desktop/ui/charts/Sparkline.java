package com.hms.desktop.ui.charts;

import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;

import java.util.List;

/** A small trend line with a soft fill that takes the full width it is given. Green when up, red when down. */
public final class Sparkline extends Region {

    private final List<Integer> values;
    private final String tone;
    private double drawnWidth = -1;

    public Sparkline(List<Integer> values, boolean positive, double height) {
        this.values = values == null ? List.of() : values;
        this.tone = positive ? "spark-up" : "spark-down";
        setMinSize(40, height);
        setPrefSize(160, height);
        setMaxSize(Double.MAX_VALUE, height);
        Tooltip.install(this, new Tooltip("7 ditët e fundit"));
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth(), h = getHeight();
        if (w <= 0 || Math.abs(w - drawnWidth) < 0.5 || values.size() < 2) return;
        drawnWidth = w;
        getChildren().clear();

        int min = values.stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = values.stream().mapToInt(Integer::intValue).max().orElse(1);
        double range = Math.max(1, max - min);
        double pad = 4, step = (w - 2 * pad) / (values.size() - 1);

        Polyline line = new Polyline();
        Polygon area = new Polygon();
        area.getPoints().addAll(pad, h);
        double x = 0, y = 0;
        for (int i = 0; i < values.size(); i++) {
            x = pad + i * step;
            y = pad + (h - 2 * pad) * (1 - (values.get(i) - min) / range);
            line.getPoints().addAll(x, y);
            area.getPoints().addAll(x, y);
        }
        area.getPoints().addAll(x, h);
        line.getStyleClass().addAll("spark-line", tone);
        area.getStyleClass().addAll("spark-area", tone);
        Circle end = new Circle(x, y, 3);
        end.getStyleClass().addAll("spark-dot", tone);
        getChildren().addAll(area, line, end);
    }
}
