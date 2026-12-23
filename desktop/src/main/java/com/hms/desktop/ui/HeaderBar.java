package com.hms.desktop.ui;

import com.hms.desktop.model.Icon;
import com.hms.desktop.theme.Theme;
import com.hms.desktop.ui.pages.PageSpec;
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
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/** Page title and date, search, light or dark mode, notifications and the page's main action. */
public final class HeaderBar extends HBox {

    private static final Locale SQ = Locale.forLanguageTag("sq-AL");

    private final Label title = label("", "page-title");
    private final TextField search = new TextField();
    private final HBox searchBox;
    private final Button primary = new Button();
    private Consumer<String> onSearch = q -> {};
    private Consumer<com.hms.desktop.model.Section> go = s -> {};
    private Runnable openNotes = () -> {};

    /** Opens the notifications as if the bell was clicked (used by the -Dhms.notes check flag). */
    public void openNotes() {
        openNotes.run();
    }

    /** Where a notification sends the user. */
    public void onGo(Consumer<com.hms.desktop.model.Section> go) {
        this.go = go;
    }

    public HeaderBar() {
        super(12);
        getStyleClass().add("header");
        setAlignment(Pos.CENTER_LEFT);

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", SQ));
        date = date.substring(0, 1).toUpperCase(SQ) + date.substring(1);
        VBox titleBox = new VBox(2, title, label(date, "muted"));
        titleBox.setMinWidth(Region.USE_PREF_SIZE);

        search.getStyleClass().add("search-input");
        search.setAccessibleText("Kërko");
        search.textProperty().addListener((o, a, q) -> onSearch.accept(q));
        HBox.setHgrow(search, Priority.ALWAYS);
        searchBox = new HBox(8, Icons.of(Icon.SEARCH, 18), search);
        searchBox.getStyleClass().add("search");
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPrefWidth(320);
        searchBox.setMinWidth(180);
        searchBox.setMaxWidth(380);
        searchBox.setOnMouseClicked(e -> search.requestFocus());
        searchBox.managedProperty().bind(searchBox.visibleProperty());

        Button mode = new Button();
        mode.getStyleClass().addAll("white-button", "icon-button");
        Runnable paintMode = () -> {
            boolean dark = Theme.get().isDark();
            mode.setGraphic(Icons.of(dark ? Icon.SUN : Icon.MOON, 20));
            String tip = dark ? "Kalo në pamjen e çelët" : "Kalo në pamjen e errët";
            mode.setTooltip(new Tooltip(tip));
            mode.setAccessibleText(tip);
        };
        paintMode.run();
        Theme.get().darkProperty().addListener((o, a, b) -> paintMode.run());
        mode.setOnAction(e -> Theme.get().darkProperty().set(!Theme.get().isDark()));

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
        bell.setOnAction(e -> Notifications.toggle(bell, go));
        openNotes = () -> Notifications.toggle(bell, go);
        dot.visibleProperty().bind(Notifications.unread().greaterThan(0));

        primary.setGraphic(Icons.of(Icon.PLUS, 18));
        primary.getStyleClass().add("primary-button");
        primary.setMinWidth(Region.USE_PREF_SIZE);
        primary.managedProperty().bind(primary.visibleProperty());

        getChildren().addAll(titleBox, hgrow(), searchBox, mode, bell, primary);
    }

    /** "/" from the keyboard: the cursor goes to this page's search. */
    public boolean focusSearch() {
        if (!searchBox.isVisible()) return false;
        search.requestFocus();
        search.selectAll();
        return true;
    }

    /** Fills this page's search, as if typed (from the Ctrl K palette). */
    public void searchFor(String q) {
        if (searchBox.isVisible()) search.setText(q);
    }

    /** "N" from the keyboard: the page's main button. */
    public void firePrimary() {
        if (primary.isVisible()) primary.fire();
    }

    public void show(PageSpec page) {
        Notifications.unread(); // recount for the open business and role
        title.setText(page.title());
        onSearch = q -> {};
        search.clear();
        onSearch = page.onSearch();
        searchBox.setVisible(page.searchHint() != null);
        search.setPromptText(page.searchHint());
        primary.setVisible(page.primaryAction() != null);
        primary.setText(page.primaryAction());
        primary.setOnAction(e -> { if (page.onPrimary() != null) page.onPrimary().run(); });
    }
}
