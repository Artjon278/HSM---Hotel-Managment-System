package com.hms.desktop.ui;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static com.hms.desktop.ui.Ui.*;

/** Page title and date, venue-type switch, search, notifications and the main action. */
public final class HeaderBar extends HBox {

    private static final Locale SQ = Locale.forLanguageTag("sq-AL");

    private final ObjectProperty<VenueType> venueType = new SimpleObjectProperty<>(VenueType.HOTEL);
    private final TextField search = new TextField();
    private final Button primary = new Button();

    public HeaderBar() {
        super(12);
        getStyleClass().add("header");
        setAlignment(Pos.CENTER_LEFT);

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", SQ));
        date = date.substring(0, 1).toUpperCase(SQ) + date.substring(1);
        VBox title = new VBox(2, label("Kreu", "page-title"), label(date, "muted"));
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMinWidth(Region.USE_PREF_SIZE);

        HBox types = new HBox(4);
        types.getStyleClass().add("segmented");
        types.setAccessibleText("Lloji i lokalit");
        ToggleGroup g = new ToggleGroup();
        for (VenueType t : VenueType.values()) {
            ToggleButton b = new ToggleButton(t.label());
            b.setUserData(t);
            b.setToggleGroup(g);
            b.getStyleClass().add("segment");
            b.setMinWidth(Region.USE_PREF_SIZE);
            if (t == venueType.get()) b.setSelected(true);
            types.getChildren().add(b);
        }
        g.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) { old.setSelected(true); return; }
            venueType.set((VenueType) now.getUserData());
        });

        search.getStyleClass().add("search-input");
        search.setAccessibleText("Kërko");
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox searchBox = new HBox(8, Icons.of(Icon.SEARCH, 18), search);
        searchBox.getStyleClass().add("search");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPrefWidth(280);
        searchBox.setMinWidth(110);
        searchBox.setMaxWidth(300);
        searchBox.setOnMouseClicked(e -> search.requestFocus());

        Region dot = new Region();
        dot.getStyleClass().add("notify-dot");
        dot.setMaxSize(8, 8);
        StackPane bellGraphic = new StackPane(Icons.of(Icon.BELL, 20), dot);
        StackPane.setAlignment(dot, Pos.TOP_RIGHT);
        bellGraphic.setMaxSize(22, 22);
        Button bell = new Button(null, bellGraphic);
        bell.getStyleClass().addAll("white-button", "icon-button");
        bell.setAccessibleText("Njoftimet");
        bell.setTooltip(new Tooltip("Njoftimet"));

        primary.setGraphic(Icons.of(Icon.PLUS, 18));
        primary.getStyleClass().add("primary-button");
        primary.setMinWidth(Region.USE_PREF_SIZE);

        getChildren().addAll(title, types, searchBox, bell, primary);
    }

    public ObjectProperty<VenueType> venueTypeProperty() {
        return venueType;
    }

    public void show(String searchHint, String primaryAction) {
        search.setPromptText(searchHint);
        primary.setText(primaryAction);
    }
}
