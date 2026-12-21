package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Icons;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** Card with a title, a period picker and a chart body. */
public final class ChartCard extends VBox {

    public ChartCard(String title, String period, Node... body) {
        super(10);
        getStyleClass().add("card");
        setMinWidth(0);

        Button picker = new Button(period, Icons.of(Icon.CHEVRON_DOWN, 14));
        picker.setContentDisplay(ContentDisplay.RIGHT);
        picker.getStyleClass().add("soft-button");
        ContextMenu menu = new ContextMenu(
                new MenuItem("7 ditët e fundit"), new MenuItem("30 ditët e fundit"),
                new MenuItem("6 muajt e fundit"), new MenuItem("12 muajt e fundit"));
        menu.getItems().forEach(mi -> mi.setOnAction(e -> picker.setText(mi.getText())));
        picker.setOnAction(e -> menu.show(picker, javafx.geometry.Side.BOTTOM, 0, 4));

        HBox head = new HBox(12, label(title, "card-title"), hgrow(), picker);
        head.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(head);
        getChildren().addAll(body);
    }
}
