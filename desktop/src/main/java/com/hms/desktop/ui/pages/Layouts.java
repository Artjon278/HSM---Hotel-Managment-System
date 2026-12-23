package com.hms.desktop.ui.pages;

import com.hms.desktop.ui.Columns;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** Page layouts shared by the sections. */
final class Layouts {

    private Layouts() {}

    /** Numbers on top, then a list with filters on the left and the selected item on the right. */
    static VBox listWithDetail(Node stats, Node toolbar, Node list, Detail detail) {
        VBox listCard = card(14, toolbar, list);
        return new VBox(16, stats, new Columns(HomePage.STACK, new double[]{8, 4}, listCard, detail));
    }

    /** Filters row: chips on the left, extra controls on the right. */
    static HBox toolbar(Node chips, Node... right) {
        HBox h = new HBox(10, chips, hgrow());
        h.getChildren().addAll(right);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /** The side card that shows one selected item; pages fill it with {@link #show}. */
    static final class Detail extends VBox {
        Detail(String emptyText) {
            super(14);
            getStyleClass().addAll("card", "detail");
            setMinWidth(0);
            com.hms.desktop.ui.Sticky.install(this);
            Label l = label(emptyText, "muted");
            l.setWrapText(true);
            getChildren().add(l);
        }

        void show(Node... nodes) {
            getChildren().setAll(nodes);
        }
    }
}
