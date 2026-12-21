package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Kpi;
import com.hms.desktop.ui.Icons;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** One headline number with its trend versus the previous period. */
public final class KpiCard extends VBox {

    public KpiCard(Kpi kpi, boolean highlighted) {
        super(14);
        getStyleClass().addAll("card", "kpi");
        if (highlighted) getStyleClass().add("kpi-highlight");
        setMinWidth(0);

        Label title = label(kpi.label(), "kpi-label");
        title.setWrapText(true);
        StackPane iconTile = new StackPane(Icons.of(kpi.icon(), 18));
        iconTile.getStyleClass().add("kpi-icon");
        HBox top = new HBox(8, title, hgrow(), iconTile);
        top.setAlignment(Pos.TOP_LEFT);

        Label value = label(kpi.value(), "kpi-value");
        value.setMinWidth(Label.USE_PREF_SIZE);

        Label trend = label(kpi.trend().text(), "trend", kpi.trend().positive() ? "trend-up" : "trend-down");
        trend.setMinWidth(Label.USE_PREF_SIZE);
        Label note = label(kpi.note(), "kpi-note");
        note.setWrapText(true);
        HBox bottom = new HBox(8, trend, note);
        bottom.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(top, value, bottom);
    }
}
