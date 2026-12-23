package com.hms.desktop.ui.charts;

import com.hms.desktop.model.Dashboard.Channels;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Text;
import javafx.util.Duration;

/** Share-of-total ring with the total in the middle. Slice colours: .slice-0 … .slice-4 in CSS. */
public final class DonutChart extends StackPane {

    private static final double R = 50, STROKE = 20, GAP_DEG = 1.7;

    public DonutChart(Channels data) {
        Group ring = new Group();
        double start = 90;
        for (int i = 0; i < data.shares().size(); i++) {
            var s = data.shares().get(i);
            double sweep = 360.0 * s.percent() / 100.0;
            Arc arc = new Arc(70, 70, R, R, start, -(sweep - GAP_DEG));
            arc.setType(ArcType.OPEN);
            arc.setStrokeWidth(STROKE);
            arc.getStyleClass().addAll("slice", "slice-" + i);
            Tooltip t = new Tooltip(s.name() + ": " + s.percent() + "%");
            t.setShowDelay(Duration.millis(80));
            Tooltip.install(arc, t);
            ring.getChildren().add(arc);
            start -= sweep;
        }
        Text total = new Text(data.total());
        total.getStyleClass().add("donut-total");
        Text unit = new Text(data.unit());
        unit.getStyleClass().add("donut-unit");
        VBox center = new VBox(-2, total, unit);
        center.setAlignment(javafx.geometry.Pos.CENTER);
        center.setMouseTransparent(true);
        getChildren().addAll(ring, center);
        setMinSize(140, 140);
        setPrefSize(140, 140);
        setMaxSize(140, 140);
    }
}
