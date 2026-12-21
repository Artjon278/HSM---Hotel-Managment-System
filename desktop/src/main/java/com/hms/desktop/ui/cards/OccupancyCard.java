package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Occupancy;
import com.hms.desktop.model.Dashboard.Segment;
import javafx.geometry.Pos;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;

import static com.hms.desktop.ui.Ui.*;

/** Rooms or tables by state: one stacked bar plus the counts. */
public final class OccupancyCard extends VBox {

    public OccupancyCard(Occupancy data) {
        super(18);
        getStyleClass().add("card");
        setMinWidth(0);

        javafx.scene.control.Label title = label(data.title(), "card-title");
        title.setWrapText(true);
        javafx.scene.control.Label totalLabel = label(data.total(), "muted");
        totalLabel.setMinWidth(javafx.scene.control.Label.USE_PREF_SIZE);
        HBox head = new HBox(12, title, hgrow(), totalLabel);
        head.setAlignment(Pos.TOP_LEFT);

        int total = data.segments().stream().mapToInt(Segment::count).sum();
        GridPane bar = new GridPane();
        bar.setHgap(3);
        bar.setPrefHeight(64);
        bar.setMinHeight(64);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        clip.widthProperty().bind(bar.widthProperty());
        clip.heightProperty().bind(bar.heightProperty());
        bar.setClip(clip);

        GridPane legend = new GridPane();
        legend.setHgap(16);
        legend.setVgap(16);
        legend.getColumnConstraints().addAll(half(), half());

        for (int i = 0; i < data.segments().size(); i++) {
            Segment s = data.segments().get(i);
            String tone = "tone-" + s.tone().name().toLowerCase();

            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 * s.count() / total);
            bar.getColumnConstraints().add(cc);
            Region seg = new Region();
            seg.getStyleClass().addAll("seg", tone);
            seg.setMaxHeight(Double.MAX_VALUE);
            seg.setMinWidth(0);
            Tooltip.install(seg, new Tooltip(s.label() + ": " + s.count()));
            bar.add(seg, i, 0);

            VBox item = new VBox(2, label(s.label(), "muted"), label(String.valueOf(s.count()), "seg-count"));
            item.getStyleClass().addAll("seg-legend", tone);
            legend.add(item, i % 2, i / 2);
        }
        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        bar.getRowConstraints().add(rc);

        getChildren().addAll(head, bar, legend);
    }

    private static ColumnConstraints half() {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(50);
        return c;
    }
}
