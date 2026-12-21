package com.hms.desktop.ui;

import com.hms.desktop.model.Dashboard.NavItem;
import com.hms.desktop.theme.Palette;
import com.hms.desktop.theme.Theme;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

import static com.hms.desktop.ui.Ui.*;

/** Left menu: logo, venue name, sections and the signed-in user (click for colour options). */
public final class Sidebar extends VBox {

    private final Label venueName = label("", "brand-sub");
    private final VBox navBox = new VBox(4);
    private final ToggleGroup navGroup = new ToggleGroup();

    public Sidebar(String userName, String role) {
        getStyleClass().add("sidebar");
        setMinWidth(232);
        setPrefWidth(232);
        setMaxWidth(232);

        Label logo = label("H", "logo-tile");
        logo.setMinSize(34, 34);
        logo.setAlignment(Pos.CENTER);
        HBox brand = new HBox(10, logo, new VBox(label("HMS", "brand"), venueName));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand-row");

        // keep one section selected at all times
        navGroup.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });

        getChildren().addAll(brand, navBox, vgrow(), userCard(userName, role));
    }

    public void show(String venue, List<NavItem> items) {
        venueName.setText(venue);
        navBox.getChildren().clear();
        navGroup.getToggles().clear();
        for (int i = 0; i < items.size(); i++) {
            NavItem item = items.get(i);
            ToggleButton b = new ToggleButton(item.label(), Icons.of(item.icon(), 20));
            b.setToggleGroup(navGroup);
            b.getStyleClass().add("nav-item");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setGraphicTextGap(12);
            if (item.badge() > 0) {
                Label badge = label(String.valueOf(item.badge()), "badge");
                badge.setMinSize(22, 22);
                badge.setAlignment(Pos.CENTER);
                HBox inner = new HBox(12, Icons.of(item.icon(), 20), label(item.label(), "nav-text"), hgrow(), badge);
                inner.setAlignment(Pos.CENTER_LEFT);
                b.setText(null);
                b.setGraphic(inner);
                b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                b.setAccessibleText(item.label() + ", " + item.badge() + " të reja");
                inner.prefWidthProperty().bind(b.widthProperty().subtract(24));
            }
            if (i == 0) b.setSelected(true);
            navBox.getChildren().add(b);
        }
    }

    private javafx.scene.Node userCard(String name, String role) {
        Label avatar = label(name.substring(0, 1).toUpperCase(), "avatar");
        avatar.setMinSize(38, 38);
        avatar.setAlignment(Pos.CENTER);
        HBox card = new HBox(10, avatar, new VBox(label(name, "user-name"), label(role, "muted-small")));
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("user-card");

        ContextMenu menu = new ContextMenu();
        ToggleGroup group = new ToggleGroup();
        CustomMenuItem header = new CustomMenuItem(label("Ngjyrat", "menu-header"), false);
        menu.getItems().add(header);
        for (Palette p : Palette.values()) {
            RadioMenuItem mi = new RadioMenuItem(p.label());
            mi.setToggleGroup(group);
            mi.setSelected(p == Theme.get().palette());
            mi.setOnAction(e -> Theme.get().paletteProperty().set(p));
            menu.getItems().add(mi);
        }
        card.setOnMouseClicked(e -> menu.show(card, Side.TOP, 0, -4));
        Tooltip.install(card, new Tooltip("Ndrysho ngjyrat"));
        return card;
    }

}
