package com.hms.desktop.ui;

import com.hms.desktop.data.Workspace;
import com.hms.desktop.model.Business;
import com.hms.desktop.model.Dashboard.NavItem;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Role;
import com.hms.desktop.model.Section;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.kit.Kit;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;

import static com.hms.desktop.ui.Ui.*;

/**
 * Left menu: logo, the business picker (the user's own businesses, plus "Shto biznes"),
 * the sections grouped under a heading each, and the signed-in person with the
 * owner / staff switch.
 */
public final class Sidebar extends VBox {

    private final Workspace ws = Workspace.get();
    private final Label venueKind = label("", "venue-kind");
    private final Label venueName = label("", "venue-name");
    private final Label kindIcon = new Label();
    private final VBox navBox = new VBox(2);
    private final ToggleGroup navGroup = new ToggleGroup();
    private final ObjectProperty<Section> section = new SimpleObjectProperty<>(Section.HOME);
    private final Label roleLabel = label("", "muted-small");
    private boolean rebuilding;
    private Runnable onReopen;

    /** Called when another service is picked while a service page is already open. */
    public void setOnReopen(Runnable r) {
        onReopen = r;
    }

    public Sidebar(String userName) {
        getStyleClass().add("sidebar");
        setMinWidth(240);
        setPrefWidth(240);
        setMaxWidth(240);

        Label logo = label("H", "logo-tile");
        logo.setMinSize(34, 34);
        logo.setAlignment(Pos.CENTER);
        HBox brand = new HBox(10, logo, label("HMS", "brand"));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand-row");

        // keep one section selected at all times
        navGroup.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null && old != null) { old.setSelected(true); return; }
            if (now == null || rebuilding) return;
            if (now.getUserData() instanceof String key) {
                // one of the owner's own services: they all share the SERVICE page
                ws.openServiceProperty().set(key.substring(4));
                if (section.get() == Section.SERVICE) { if (onReopen != null) onReopen.run(); }
                else section.set(Section.SERVICE);
            } else section.set((Section) now.getUserData());
        });
        // opening a page from elsewhere (a link on Kreu) also selects it here
        section.addListener((o, old, now) -> navGroup.getToggles().stream()
                .filter(t -> now == Section.SERVICE ? ("svc:" + ws.openServiceProperty().get()).equals(t.getUserData()) : t.getUserData() == now)
                .findFirst().ifPresent(t -> t.setSelected(true)));

        // the menu scrolls when the window is too short, so the page never gets pushed off screen
        ScrollPane navScroll = new ScrollPane(navBox);
        navScroll.setFitToWidth(true);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navScroll.getStyleClass().addAll("page-scroll", "nav-scroll");
        navScroll.setMinHeight(0);
        VBox.setVgrow(navScroll, Priority.ALWAYS);
        VBox.setMargin(navScroll, new Insets(0, 0, 8, 0));
        getChildren().addAll(brand, businessPicker(), navScroll, userCard(userName));
    }

    /** The open page. Set it to open another one. */
    public ObjectProperty<Section> sectionProperty() {
        return section;
    }

    /**
     * Shows a business's menu for the signed-in role. The open section stays open if it is
     * still in the menu; otherwise Kreu opens.
     */
    public void show(Business business, List<NavItem> all) {
        Role role = ws.role();
        List<NavItem> items = all.stream().filter(i -> i.section().visibleTo(role) && ws.isOn(i.section())).toList();
        var services = ws.services(business);
        boolean serviceOpen = section.get() == Section.SERVICE
                && services.stream().anyMatch(x -> x.name().equals(ws.openServiceProperty().get()));
        Section keep = serviceOpen ? Section.SERVICE
                : section.get() != Section.SERVICE && items.stream().anyMatch(i -> i.section() == section.get()) ? section.get() : Section.HOME;
        rebuilding = true;
        venueKind.setText(business.name());
        venueName.setText(business.kindAndCity());
        kindIcon.setGraphic(Icons.of(kindIcon(business.type()), 18));
        roleLabel.setText(role.label());

        navBox.getChildren().clear();
        navGroup.getToggles().clear();
        String group = null;
        for (NavItem item : items) {
            if (!Objects.equals(group, item.group())) {
                group = item.group();
                navBox.getChildren().add(label(group, "nav-group"));
            }
            if (item.section() == Section.SERVICE) {
                // a service business: its own services sit here, in the day's work
                for (var sv : services) navBox.getChildren().add(serviceButton(sv, keep));
                continue;
            }
            navBox.getChildren().add(navButton(item, item.section() == keep));
        }
        boolean inline = items.stream().anyMatch(i -> i.section() == Section.SERVICE);
        if (!services.isEmpty() && !inline) {
            navBox.getChildren().add(label("Shërbimet", "nav-group"));
            for (var sv : services) navBox.getChildren().add(serviceButton(sv, keep));
        }
        rebuilding = false;
        section.set(keep);
    }

    private ToggleButton serviceButton(com.hms.desktop.model.Service sv, Section keep) {
        {
            {
                ToggleButton b = new ToggleButton(sv.name(), Icons.of(Icon.PIN, 20));
                b.setToggleGroup(navGroup);
                b.setUserData("svc:" + sv.name());
                b.getStyleClass().add("nav-item");
                b.setMaxWidth(Double.MAX_VALUE);
                b.setAlignment(Pos.CENTER_LEFT);
                b.setGraphicTextGap(12);
                b.setSelected(keep == Section.SERVICE && sv.name().equals(ws.openServiceProperty().get()));
                return b;
            }
        }
    }

    static Icon kindIcon(VenueType t) {
        return switch (t) {
            case HOTEL -> Icon.ROOMS;
            case RESTAURANT -> Icon.KITCHEN;
            case CAFE_BAR -> Icon.COFFEE;
            case SERVICE -> Icon.SCISSORS;
        };
    }

    private ToggleButton navButton(NavItem item, boolean selected) {
        ToggleButton b = new ToggleButton(item.label(), Icons.of(item.icon(), 20));
        b.setToggleGroup(navGroup);
        b.setUserData(item.section());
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
        b.setSelected(selected);
        return b;
    }

    /** The business card under the logo; clicking it lists the user's businesses and "Shto biznes". */
    private Node businessPicker() {
        venueKind.setWrapText(true);
        kindIcon.getStyleClass().add("kind-icon-small");
        kindIcon.setMinSize(34, 34);
        kindIcon.setAlignment(Pos.CENTER);
        VBox text = new VBox(1, venueKind, venueName);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox card = new HBox(10, kindIcon, text, Icons.of(Icon.CHEVRON_DOWN, 16));
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("venue-card");
        card.setFocusTraversable(true);
        card.setAccessibleRole(AccessibleRole.BUTTON);
        card.setAccessibleText("Ndrysho biznesin");

        ContextMenu menu = new ContextMenu();
        Runnable open = () -> {
            menu.getItems().setAll(new CustomMenuItem(label("Bizneset e mia", "menu-header"), false));
            ToggleGroup group = new ToggleGroup();
            for (Business b : ws.businesses()) {
                RadioMenuItem mi = new RadioMenuItem(b.name() + "  ·  " + b.kind());
                mi.setToggleGroup(group);
                mi.setSelected(b.equals(ws.currentProperty().get()));
                mi.setOnAction(e -> ws.currentProperty().set(b));
                menu.getItems().add(mi);
            }
            MenuItem add = new MenuItem("Shto biznes", Icons.of(Icon.PLUS, 16));
            add.setOnAction(e -> BusinessForm.ask(card).ifPresent(b -> {
                ws.add(b);
                Kit.toast(card, b.name() + " u shtua");
            }));
            menu.getItems().addAll(new SeparatorMenuItem(), add);
            Business cur = ws.currentProperty().get();
            if (cur != null && ws.role() == Role.OWNER) {
                MenuItem mods = new MenuItem("Modulet e " + cur.name(), Icons.of(Icon.FILTER, 16));
                mods.setOnAction(e -> ModulePicker.edit(card, cur));
                menu.getItems().add(mods);
                MenuItem remove = new MenuItem("Hiq " + cur.name(), Icons.of(Icon.TRASH, 16));
                remove.setOnAction(e -> confirmRemove(card, cur));
                menu.getItems().add(remove);
            }
            menu.show(card, Side.BOTTOM, 0, 4);
        };
        card.setOnMouseClicked(e -> open.run());
        card.setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ENTER, SPACE, DOWN -> open.run();
                default -> { }
            }
        });
        Tooltip.install(card, new Tooltip("Ndrysho ose shto biznes"));
        return card;
    }

    private void confirmRemove(Node owner, Business b) {
        Alert a = new Alert(Alert.AlertType.NONE);
        a.setTitle("Hiq biznesin");
        a.setHeaderText("Ta heq " + b.name() + "?");
        a.setContentText("Biznesi hiqet nga lista. Mund ta shtosh përsëri kur të duash.");
        ButtonType yes = new ButtonType("Hiqe", ButtonBar.ButtonData.OK_DONE);
        a.getButtonTypes().setAll(new ButtonType("Anulo", ButtonBar.ButtonData.CANCEL_CLOSE), yes);
        if (owner.getScene() != null) a.initOwner(owner.getScene().getWindow());
        Kit.styleDialog(a, owner);
        a.showAndWait().filter(r -> r == yes).ifPresent(r -> ws.remove(b));
    }

    /** The signed-in person. Clicking it switches between the owner's and the staff's view. */
    private Node userCard(String name) {
        Label avatar = label(name.substring(0, 1).toUpperCase(), "avatar");
        avatar.setMinSize(38, 38);
        avatar.setAlignment(Pos.CENTER);
        VBox who = new VBox(label(name, "user-name"), roleLabel);
        HBox.setHgrow(who, Priority.ALWAYS);
        HBox card = new HBox(10, avatar, who, Icons.of(Icon.SWAP, 16));
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("user-card");
        card.setFocusTraversable(true);
        card.setAccessibleRole(AccessibleRole.BUTTON);
        card.setAccessibleText("Ndrysho pamjen: pronar ose punonjës");
        roleLabel.setText(ws.role().label());

        ContextMenu menu = new ContextMenu();
        Runnable open = () -> {
            menu.getItems().setAll(new CustomMenuItem(label("Hyr si", "menu-header"), false));
            ToggleGroup g = new ToggleGroup();
            for (Role r : Role.values()) {
                RadioMenuItem mi = new RadioMenuItem(r == Role.OWNER ? "Pronar · sheh gjithçka" : "Punonjës · puna e ditës");
                mi.setToggleGroup(g);
                mi.setSelected(r == ws.role());
                mi.setOnAction(e -> ws.roleProperty().set(r));
                menu.getItems().add(mi);
            }
            menu.show(card, Side.TOP, 0, -4);
        };
        card.setOnMouseClicked(e -> open.run());
        card.setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ENTER, SPACE -> open.run();
                default -> { }
            }
        });
        Tooltip.install(card, new Tooltip("Kalo te pamja e pronarit ose e punonjësit"));
        return card;
    }
}
