package com.hms.desktop.ui;

import com.hms.desktop.data.Workspace;
import com.hms.desktop.model.Business;
import com.hms.desktop.model.BusinessKind;
import com.hms.desktop.model.Module;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.kit.Kit;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.EnumSet;
import java.util.Set;

import static com.hms.desktop.ui.Ui.*;

/**
 * "Si punon?": one switch per module, with the ones that suit the kind marked "Sugjerohet".
 * Used when adding a business and later from the business menu ("Modulet").
 */
public final class ModulePicker extends VBox {

    private final EnumSet<Module> on;
    private final java.util.List<com.hms.desktop.model.Service> services = new java.util.ArrayList<>();
    private final VBox serviceList = new VBox(8);

    public ModulePicker(VenueType type, Set<Module> start, Set<Module> suggested) {
        this(type, start, suggested, java.util.List.of());
    }

    public ModulePicker(VenueType type, Set<Module> start, Set<Module> suggested, java.util.List<com.hms.desktop.model.Service> have) {
        super(8);
        on = EnumSet.noneOf(Module.class);
        on.addAll(start);
        getStyleClass().add("module-picker");
        HBox always = new HBox(8, label("Gjithmonë të ndezura:", "muted-small"), label(Module.always(type), "always-on"));
        always.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(always);
        for (Module m : Module.of(type)) getChildren().add(row(m, suggested.contains(m)));
        services.addAll(have);
        Label head = label("Shërbime të tjera", "form-label");
        Label why = label("Ke diçka që nuk është në listë? Shkruaj emrin dhe sa vende ka. Del në meny me faqen e vet.", "muted-small");
        why.setWrapText(true);
        VBox block = new VBox(8, new VBox(2, head, why), serviceList, addRow());
        block.setPadding(new javafx.geometry.Insets(10, 0, 0, 0));
        getChildren().add(block);
        paintServices();
    }

    public java.util.List<com.hms.desktop.model.Service> services() {
        return java.util.List.copyOf(services);
    }

    private void paintServices() {
        serviceList.getChildren().clear();
        for (com.hms.desktop.model.Service sv : services) {
            Label pic = new Label(null, Icons.of(com.hms.desktop.model.Icon.PIN, 18));
            pic.getStyleClass().add("module-icon");
            pic.setMinSize(36, 36);
            pic.setAlignment(Pos.CENTER);
            VBox text = new VBox(2, label(sv.name(), "module-name"),
                    label(sv.places() == 0 ? "Pa vende" : sv.places() + (sv.places() == 1 ? " vend" : " vende"), "muted-small"));
            HBox.setHgrow(text, Priority.ALWAYS);
            javafx.scene.control.Button x = new javafx.scene.control.Button(null, Icons.of(com.hms.desktop.model.Icon.TRASH, 15));
            x.getStyleClass().add("note-x");
            x.setAccessibleText("Hiq " + sv.name());
            x.setTooltip(new javafx.scene.control.Tooltip("Hiq shërbimin"));
            x.setOnAction(e -> { services.remove(sv); paintServices(); });
            HBox row = new HBox(12, pic, text, x);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().addAll("module-row", "service-row");
            serviceList.getChildren().add(row);
        }
    }

    /** Name, places (−/+) and "Shto". */
    private Node addRow() {
        javafx.scene.control.TextField name = new javafx.scene.control.TextField();
        name.setPromptText("p.sh. Spa, Transport, Lavanteri");
        name.getStyleClass().add("form-input");
        HBox.setHgrow(name, Priority.ALWAYS);
        javafx.beans.property.IntegerProperty places = new javafx.beans.property.SimpleIntegerProperty(4);
        Node placesBox = BusinessForm.stepper("Vende", places, 0, 200);
        ((Region) placesBox).setMaxWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(placesBox, Priority.NEVER);
        javafx.scene.control.Button add = Kit.button("Shto", com.hms.desktop.model.Icon.PLUS, "soft-button");
        add.disableProperty().bind(name.textProperty().map(t -> t.isBlank()));
        Runnable doAdd = () -> {
            String t = name.getText().trim();
            if (t.isEmpty()) return;
            if (services.stream().anyMatch(x -> x.name().equalsIgnoreCase(t))) {
                Kit.toast(this, "\u201c" + t + "\u201d është shtuar tashmë");
                return;
            }
            services.add(new com.hms.desktop.model.Service(t, places.get()));
            name.clear();
            paintServices();
        };
        add.setOnAction(e -> doAdd.run());
        name.setOnAction(e -> doAdd.run());
        VBox nameBox = new VBox(6, label("Emri i shërbimit", "muted-small"), name);
        HBox.setHgrow(nameBox, Priority.ALWAYS);
        HBox row = new HBox(10, nameBox, placesBox, add);
        row.setAlignment(Pos.BOTTOM_LEFT);
        row.getStyleClass().add("service-add");
        return row;
    }

    public EnumSet<Module> selected() {
        return EnumSet.copyOf(on.isEmpty() ? EnumSet.noneOf(Module.class) : on);
    }

    private Node row(Module m, boolean suggested) {
        Label pic = new Label(null, Icons.of(m.icon(), 18));
        pic.getStyleClass().add("module-icon");
        pic.setMinSize(36, 36);
        pic.setAlignment(Pos.CENTER);
        HBox name = new HBox(8, label(m.label(), "module-name"));
        name.setAlignment(Pos.CENTER_LEFT);
        if (suggested) name.getChildren().add(label("Sugjerohet", "module-tag"));
        Label hint = label(m.hint(), "muted-small");
        hint.setWrapText(true);
        VBox text = new VBox(2, name, hint);
        HBox.setHgrow(text, Priority.ALWAYS);
        ToggleButton sw = toggle(on.contains(m), v -> { if (v) on.add(m); else on.remove(m); });
        sw.setAccessibleText(m.label());
        HBox row = new HBox(12, pic, text, sw);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("module-row");
        row.setOnMouseClicked(e -> { if (e.getTarget() != sw) sw.fire(); });
        sw.selectedProperty().addListener((o, a, b) -> row.pseudoClassStateChanged(OFF, !b));
        row.pseudoClassStateChanged(OFF, !sw.isSelected());
        return row;
    }

    private static final javafx.css.PseudoClass OFF = javafx.css.PseudoClass.getPseudoClass("off");

    /** An on/off switch whose knob slides. */
    static ToggleButton toggle(boolean start, java.util.function.Consumer<Boolean> onChange) {
        Region track = new Region();
        track.getStyleClass().add("switch-track");
        Region knob = new Region();
        knob.getStyleClass().add("switch-knob");
        StackPane g = new StackPane(track, knob);
        StackPane.setAlignment(knob, Pos.CENTER_LEFT);
        g.setMinSize(40, 22);
        g.setMaxSize(40, 22);
        ToggleButton b = new ToggleButton(null, g);
        b.getStyleClass().add("switch");
        b.setSelected(start);
        knob.setTranslateX(start ? 18 : 0);
        b.selectedProperty().addListener((o, a, v) -> {
            TranslateTransition t = new TranslateTransition(Duration.millis(Kit.motion() ? 140 : 1), knob);
            t.setToX(v ? 18 : 0);
            t.play();
            onChange.accept(v);
        });
        return b;
    }

    /** "Modulet" from the business menu: change what this business uses. */
    public static void edit(Node owner, Business b) {
        Workspace ws = Workspace.get();
        ModulePicker p = new ModulePicker(b.type(), ws.modules(b), Module.suggested(BusinessKind.byLabel(b.kind()), b.type()), ws.services(b));
        p.setPrefWidth(480);
        p.setPadding(new javafx.geometry.Insets(6, 10, 4, 10));
        if (!Kit.ask(owner, "Modulet", "Çfarë përdor " + b.name() + "?", p, "Ruaj")) return;
        ws.setServices(b, p.services(), true);
        ws.setModules(b, p.selected());
        Kit.toast(owner, "Menyja u përditësua");
    }
}
