package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Occupancy;
import com.hms.desktop.model.Dashboard.Segment;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;

import static com.hms.desktop.ui.Ui.*;

/**
 * Rooms or tables by state: the share taken now in large type, one stacked bar,
 * and each state with its count. The first segment is the "taken" one.
 */
public final class OccupancyCard extends VBox {

    public OccupancyCard(Occupancy data, String linkText, Runnable onOpen) {
        super(18);
        getStyleClass().add("card");
        setMinWidth(0);

        Label title = label(data.title(), "card-title");
        title.setWrapText(true);
        Label totalLabel = label(data.total(), "pill");
        totalLabel.setMinWidth(Label.USE_PREF_SIZE);
        HBox head = new HBox(12, title, hgrow(), totalLabel);
        head.setAlignment(Pos.CENTER_LEFT);

        int total = data.segments().stream().mapToInt(Segment::count).sum();
        Segment taken = data.segments().get(0);
        int pct = Math.round(100f * taken.count() / Math.max(1, total));
        Label big = label(pct + "%", "occ-pct");
        Label caption = label(taken.label().toLowerCase() + " tani", "muted");
        HBox headline = new HBox(10, big, caption);
        headline.setAlignment(Pos.BASELINE_LEFT);

        GridPane bar = new GridPane();
        bar.setHgap(3);
        bar.setPrefHeight(22);
        bar.setMinHeight(22);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        clip.widthProperty().bind(bar.widthProperty());
        clip.heightProperty().bind(bar.heightProperty());
        bar.setClip(clip);

        GridPane legend = new GridPane();
        legend.setHgap(12);
        legend.setVgap(10);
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

            Region dot = new Region();
            dot.getStyleClass().addAll("seg-dot", tone);
            Label name = label(s.label(), "seg-name");
            name.setMinWidth(0);
            Label count = label(String.valueOf(s.count()), "seg-count");
            count.setMinWidth(Label.USE_PREF_SIZE);
            HBox item = new HBox(8, dot, name, hgrow(), count);
            item.setAlignment(Pos.CENTER_LEFT);
            item.getStyleClass().add("seg-item");
            legend.add(item, i % 2, i / 2);
        }
        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        bar.getRowConstraints().add(rc);

        javafx.scene.control.Button open = new javafx.scene.control.Button(linkText,
                com.hms.desktop.ui.Icons.of(com.hms.desktop.model.Icon.CHEVRON_RIGHT, 14));
        open.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        open.getStyleClass().add("soft-button");
        open.setOnAction(e -> onOpen.run());
        HBox foot = new HBox(open);
        foot.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(head, headline, bar, legend, vgrow(), foot);
    }

    private static ColumnConstraints half() {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(50);
        return c;
    }
}
