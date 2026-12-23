package com.hms.desktop.ui.charts;

import com.hms.desktop.model.Dashboard.Channels;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.List;

/**
 * Share-of-total ring. The middle shows the total; hovering a slice thickens it and shows its
 * name and share instead. Slice colours: .slice-0 … .slice-5 in CSS. The ring sweeps in once.
 */
public final class DonutChart extends StackPane {

    private static final double GAP_DEG = 2.2;
    private final java.util.List<Arc> arcs = new java.util.ArrayList<>();
    private java.util.function.IntConsumer onPick;
    private int picked = -1;

    /** Clicking a slice picks it (and dims the others); clicking it again picks nothing (-1). */
    public DonutChart onPick(java.util.function.IntConsumer c) {
        onPick = c;
        arcs.forEach(a -> a.setCursor(javafx.scene.Cursor.HAND));
        return this;
    }

    public void pick(int i) {
        picked = i;
        for (int k = 0; k < arcs.size(); k++) {
            arcs.get(k).setOpacity(i < 0 || k == i ? 1 : 0.35);
        }
    }

    public DonutChart(Channels data) {
        this(data.shares().stream().map(s -> s.name()).toList(),
                data.shares().stream().map(s -> (double) s.percent()).toList(), data.total(), data.unit(), 150);
    }

    public DonutChart(List<String> names, List<Double> values, String total, String unit, double size) {
        double r = size / 2 - 14, stroke = Math.max(14, size * 0.13);
        double c = size / 2;
        double sum = values.stream().mapToDouble(Double::doubleValue).sum();
        Group ring = new Group();
        Text big = new Text(total);
        big.getStyleClass().add("donut-total");
        Text small = new Text(unit);
        small.getStyleClass().add("donut-unit");
        Timeline sweepIn = new Timeline();

        double start = 90;
        for (int i = 0; i < values.size(); i++) {
            double share = values.get(i) / Math.max(1e-9, sum);
            double sweep = 360.0 * share;
            Arc arc = new Arc(c, c, r, r, start, 0);
            arc.setType(ArcType.OPEN);
            arc.setStrokeWidth(stroke);
            arc.setStrokeLineCap(StrokeLineCap.BUTT);
            arc.getStyleClass().addAll("slice", "slice-" + Math.min(i, 5));
            String name = names.get(i);
            int pct = (int) Math.round(share * 100);
            arc.setOnMouseEntered(e -> {
                arc.setStrokeWidth(stroke + 6);
                big.setText(pct + "%");
                small.setText(name);
            });
            arc.setOnMouseExited(e -> {
                arc.setStrokeWidth(stroke);
                big.setText(total);
                small.setText(unit);
            });
            arc.setAccessibleText(name + ": " + pct + "%");
            final int idx = i;
            arc.setOnMouseClicked(e -> {
                if (onPick == null) return;
                pick(picked == idx ? -1 : idx);
                onPick.accept(picked);
            });
            arcs.add(arc);
            ring.getChildren().add(arc);
            sweepIn.getKeyFrames().add(new KeyFrame(Duration.millis(650),
                    new KeyValue(arc.lengthProperty(), -(sweep - GAP_DEG), javafx.animation.Interpolator.EASE_OUT)));
            start -= sweep;
        }
        // a square box so the ring stays centred when a slice thickens
        javafx.scene.shape.Rectangle box = new javafx.scene.shape.Rectangle(size, size);
        box.setFill(javafx.scene.paint.Color.TRANSPARENT);
        box.setMouseTransparent(true);
        ring.getChildren().add(0, box);
        ring.setAutoSizeChildren(false);

        VBox center = new VBox(0, big, small);
        center.setAlignment(Pos.CENTER);
        center.setMouseTransparent(true);
        getChildren().addAll(ring, center);
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        sweepIn.play();
    }
}
