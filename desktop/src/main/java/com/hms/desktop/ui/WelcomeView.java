package com.hms.desktop.ui;

import com.hms.desktop.data.Workspace;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** First start, or after the last business was removed: the user adds their own business to begin. */
public final class WelcomeView extends StackPane {

    public WelcomeView() {
        getStyleClass().add("welcome");
        Label logo = label("H", "logo-tile");
        logo.setMinSize(44, 44);
        logo.setAlignment(Pos.CENTER);
        HBox brand = new HBox(12, logo, new VBox(0, label("HMS", "brand"), label("Menaxhimi i biznesit tënd", "muted-small")));
        brand.setAlignment(Pos.CENTER_LEFT);
        Label title = label("Mirë se erdhe", "welcome-title");
        Label sub = label("Shto biznesin tënd për të filluar. Më vonë mund të shtosh të tjerë dhe kalon nga njëri "
                + "te tjetri në menynë majtas.", "muted");
        sub.setWrapText(true);
        sub.setMinHeight(Label.USE_PREF_SIZE);

        BusinessForm form = new BusinessForm(Workspace.get()::add, null);
        VBox card = new VBox(20, brand, new VBox(6, title, sub), form);
        card.getStyleClass().addAll("card", "welcome-card");
        card.setMaxWidth(660);
        card.setPrefWidth(660);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        // a tall step (many floors) scrolls instead of being cut off at the top
        StackPane holder = new StackPane(card);
        holder.setPadding(new javafx.geometry.Insets(24));
        javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(holder);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("welcome-scroll");
        holder.minHeightProperty().bind(sp.heightProperty().subtract(2));
        getChildren().add(sp);
        String kind = System.getProperty("hms.kind");
        if (kind != null) form.choose(kind);
        String step = System.getProperty("hms.step");
        if (kind != null && step != null) form.jump(Integer.parseInt(step));
    }
}
