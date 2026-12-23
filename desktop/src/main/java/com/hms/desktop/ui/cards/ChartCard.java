package com.hms.desktop.ui.cards;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** Card with a title, a short line under it saying what the chart covers, and the chart. */
public final class ChartCard extends VBox {

    public ChartCard(String title, String subtitle, Node... body) {
        super(10);
        getStyleClass().add("card");
        setMinWidth(0);
        VBox titles = new VBox(2, label(title, "card-title"), label(subtitle, "muted-small"));
        HBox head = new HBox(12, titles, hgrow(), com.hms.desktop.ui.Focus.button());
        head.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(head);
        getChildren().addAll(body);
    }
}
