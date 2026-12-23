package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Channels;
import com.hms.desktop.ui.charts.DonutChart;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** Bookings or orders by channel: donut plus legend. */
public final class ChannelsCard extends VBox {

    public ChannelsCard(Channels data) {
        super(16);
        getStyleClass().add("card");
        setMinWidth(0);

        VBox legend = new VBox(10);
        for (int i = 0; i < data.shares().size(); i++) {
            var s = data.shares().get(i);
            Region sw = new Region();
            sw.getStyleClass().addAll("swatch", "slice-" + i);
            Label pct = label(s.percent() + "%", "legend-pct");
            pct.setMinWidth(40);
            Label name = label(s.name(), "legend-name");
            name.setMinWidth(Label.USE_PREF_SIZE);
            HBox row = new HBox(8, sw, pct, name);
            row.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(row);
        }
        HBox.setHgrow(legend, Priority.ALWAYS);
        legend.setAlignment(Pos.CENTER_LEFT);
        HBox body = new HBox(24, new DonutChart(data), legend);
        body.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(body, Priority.ALWAYS);

        Label title = label(data.title(), "card-title");
        title.setWrapText(true);
        getChildren().addAll(title, body);
    }
}
