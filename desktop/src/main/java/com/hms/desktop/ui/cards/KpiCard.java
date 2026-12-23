package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Kpi;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.charts.Sparkline;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** One headline number, the last seven days as a small line, and the trend versus the previous period. */
public final class KpiCard extends VBox {

    public KpiCard(Kpi kpi, boolean highlighted) {
        super(10);
        getStyleClass().addAll("card", "kpi");
        if (highlighted) getStyleClass().add("kpi-highlight");
        setMinWidth(0);

        StackPane iconTile = new StackPane(Icons.of(kpi.icon(), 18));
        iconTile.getStyleClass().add("kpi-icon");
        Label title = label(kpi.label(), "kpi-label");
        title.setTextOverrun(OverrunStyle.ELLIPSIS);
        title.setMinWidth(0);
        title.setTooltip(new Tooltip(kpi.label()));
        HBox top = new HBox(10, iconTile, title);
        top.setAlignment(Pos.CENTER_LEFT);

        Label value = com.hms.desktop.ui.kit.Kit.countUp(label(kpi.value(), "kpi-value"), kpi.label());
        value.setMinWidth(0);
        value.setTextOverrun(OverrunStyle.CLIP);

        Sparkline spark = new Sparkline(kpi.week(), kpi.trend().positive(), 34);

        Label trend = label(kpi.trend().text(), "trend", kpi.trend().positive() ? "trend-up" : "trend-down");
        trend.setMinWidth(Label.USE_PREF_SIZE);
        Label note = label(kpi.note(), "kpi-note");
        note.setTextOverrun(OverrunStyle.ELLIPSIS);
        note.setMinWidth(0);
        HBox bottom = new HBox(8, trend, note);
        bottom.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(top, value, spark, bottom);
    }
}
