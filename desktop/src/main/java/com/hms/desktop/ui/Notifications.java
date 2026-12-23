package com.hms.desktop.ui;

import com.hms.desktop.data.Workspace;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.model.VenueType;
import javafx.animation.*;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.*;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * The bell's panel: what happened, newest first, grouped by day. Each note has a coloured picture for
 * its kind, opens its page on click, and can be put away with ×. Opens under the bell with a short
 * drop; click outside or press Esc to close. Sample notes for now, per kind of business.
 */
public final class Notifications {

    enum Kind {
        BOOKING(Icon.CALENDAR, "note-green"), MESSAGE(Icon.MESSAGES, "note-violet"), CLEAN(Icon.HOUSEKEEPING, "note-amber"),
        STOCK(Icon.STOCK, "note-red"), REVIEW(Icon.STAR, "note-amber"), CANCEL(Icon.CLOSE, "note-red"),
        ORDER(Icon.ORDER, "note-violet"), KITCHEN(Icon.FLAME, "note-red"), MENU(Icon.MENU, "note-grey"), SHIFT(Icon.CLOCK, "note-blue");
        final Icon icon;
        final String style;
        Kind(Icon icon, String style) { this.icon = icon; this.style = style; }
    }

    static final class Note {
        final Kind kind;
        final String title, text, time, day;
        final Section page;
        boolean unread;
        Note(Kind kind, String title, String text, String time, String day, Section page, boolean unread) {
            this.kind = kind; this.title = title; this.text = text; this.time = time; this.day = day; this.page = page; this.unread = unread;
        }
    }

    private static final Map<VenueType, List<Note>> NOTES = new EnumMap<>(VenueType.class);
    private static final IntegerProperty UNREAD = new SimpleIntegerProperty();
    private static StackPane layer;

    private Notifications() {
    }

    /** How many unread notes the open business has; the bell's dot follows it. */
    public static IntegerProperty unread() {
        recount();
        return UNREAD;
    }

    private static List<Note> notes() {
        var b = Workspace.get().currentProperty().get();
        VenueType t = b == null ? VenueType.HOTEL : b.type();
        List<Note> all = NOTES.computeIfAbsent(t, Notifications::sample);
        return all.stream().filter(n -> n.page.visibleTo(Workspace.get().role()) && Workspace.get().isOn(n.page)).toList();
    }

    private static void recount() {
        UNREAD.set((int) notes().stream().filter(n -> n.unread).count());
    }

    private static List<Note> sample(VenueType t) {
        List<Note> l = new ArrayList<>();
        switch (t) {
            case HOTEL -> {
                l.add(new Note(Kind.BOOKING, "Rezervim i ri", "Marco Bianchi · dhoma 102, 3 netë nga Booking.com", "10 min", "Sot", Section.RESERVATIONS, true));
                l.add(new Note(Kind.MESSAGE, "Mesazh nga Sofia Müller", "We are 3 people with 2 big suitcases.", "25 min", "Sot", Section.MESSAGES, true));
                l.add(new Note(Kind.CLEAN, "Dhoma 213 duhet pastruar", "Mysafiri i ri mbërrin sot", "1 orë", "Sot", Section.HOUSEKEEPING, true));
                l.add(new Note(Kind.STOCK, "Shampo 30 ml po mbaron", "Kanë mbetur 36 copë, minimumi është 120", "2 orë", "Sot", Section.STOCK, false));
                l.add(new Note(Kind.REVIEW, "Vlerësim i ri në Google", "Anna K. dha 4 yje: \"Great location by the sea\"", "Dje", "Dje", Section.REVIEWS, false));
                l.add(new Note(Kind.CANCEL, "Rezervim i anuluar", "Grup Konference anuloi qëndrimin e javës tjetër", "Dje", "Dje", Section.RESERVATIONS, false));
            }
            case RESTAURANT -> {
                l.add(new Note(Kind.BOOKING, "Rezervim tavoline", "Familja Hoxha · 6 persona në 20:00, tavolina 14", "5 min", "Sot", Section.TABLES, true));
                l.add(new Note(Kind.KITCHEN, "Porosia e T4 po vonohet", "17 min në kuzhinë: 2× Biftek viçi, 3× Sallatë fshati", "8 min", "Sot", Section.KITCHEN, true));
                l.add(new Note(Kind.MENU, "Midhje me verë mbaroi", "U shënua \"E mbaruar\" në menu", "40 min", "Sot", Section.MENU, true));
                l.add(new Note(Kind.STOCK, "Birrë 0,33 L ka mbaruar", "Porosite te furnitori", "3 orë", "Sot", Section.STOCK, false));
                l.add(new Note(Kind.REVIEW, "Vlerësim i ri në Google", "Ornela D. dha 5 yje", "Dje", "Dje", Section.REVIEWS, false));
            }
            case SERVICE -> {
                l.add(new Note(Kind.SHIFT, "Turni i pasdites nis në 14:00", "Dea dhe Kevin", "1 orë", "Sot", Section.SHIFTS, true));
                l.add(new Note(Kind.STOCK, "Dezinfektuesi mbaroi", "Porosite te furnitori", "2 orë", "Sot", Section.STOCK, true));
                l.add(new Note(Kind.REVIEW, "Vlerësim i ri në Google", "Ardit K. dha 5 yje", "Dje", "Dje", Section.REVIEWS, false));
            }
            case CAFE_BAR -> {
                l.add(new Note(Kind.ORDER, "Porosi e re nga T7", "2× Kapuçino, 1× Kruasan", "2 min", "Sot", Section.ORDERS, true));
                l.add(new Note(Kind.MENU, "Lëng portokalli mbaroi", "U shënua \"E mbaruar\" në menu", "30 min", "Sot", Section.MENU, true));
                l.add(new Note(Kind.SHIFT, "Turni i pasdites nis në 15:00", "Ermal dhe Kejsi", "1 orë", "Sot", Section.SHIFTS, false));
                l.add(new Note(Kind.STOCK, "Qumësht po mbaron", "Kanë mbetur 4 litra", "2 orë", "Sot", Section.STOCK, false));
                l.add(new Note(Kind.REVIEW, "Vlerësim i ri në Google", "Klea M. dha 5 yje", "Dje", "Dje", Section.REVIEWS, false));
            }
        }
        return l;
    }

    /** Opens the panel under {@code bell}; {@code go} opens a note's page. A second click closes it. */
    public static void toggle(Node bell, Consumer<Section> go) {
        StackPane root = Focus.root();
        if (root == null) return;
        if (layer != null) { close(); return; }

        VBox panel = new VBox(0);
        panel.getStyleClass().add("notes-panel");
        panel.setPrefWidth(400);
        panel.setMaxWidth(400);
        panel.setMaxHeight(Region.USE_PREF_SIZE);

        Label count = label("", "notes-count");
        Button readAll = new Button("Shëno të gjitha si të lexuara");
        readAll.getStyleClass().add("link-button");
        HBox head = new HBox(10, label("Njoftimet", "notes-title"), count, hgrow(), readAll);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("notes-head");

        ToggleGroup tabs = new ToggleGroup();
        ToggleButton all = tab("Të gjitha", tabs), fresh = tab("Pa lexuar", tabs);
        all.setSelected(true);
        tabs.selectedToggleProperty().addListener((o, a, n) -> { if (n == null) a.setSelected(true); });
        HBox tabRow = new HBox(6, all, fresh);
        tabRow.getStyleClass().add("notes-tabs");

        VBox list = new VBox(2);
        list.getStyleClass().add("notes-list");
        ScrollPane sp = new ScrollPane(list);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("notes-scroll");
        sp.setMaxHeight(470);
        sp.setPrefViewportHeight(Math.min(470, 90 * notes().size() + 60));

        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            recount();
            count.setText(UNREAD.get() == 0 ? "" : UNREAD.get() + (UNREAD.get() == 1 ? " e re" : " të reja"));
            count.setVisible(UNREAD.get() > 0);
            readAll.setDisable(UNREAD.get() == 0);
            list.getChildren().clear();
            List<Note> shown = notes().stream().filter(n -> all.isSelected() || n.unread).toList();
            if (shown.isEmpty()) {
                Label bellIcon = new Label(null, Icons.of(Icon.BELL, 26));
                bellIcon.getStyleClass().add("notes-empty-icon");
                bellIcon.setMinSize(56, 56);
                bellIcon.setAlignment(Pos.CENTER);
                VBox empty = new VBox(8, bellIcon, label("Je në rregull", "kind-title"), label("Nuk ka njoftime të palexuara.", "muted-small"));
                empty.setAlignment(Pos.CENTER);
                empty.setPadding(new Insets(36, 0, 36, 0));
                list.getChildren().add(empty);
                return;
            }
            String day = null;
            int i = 0;
            for (Note n : shown) {
                if (!n.day.equals(day)) {
                    day = n.day;
                    Label d = label(day, "notes-day");
                    list.getChildren().add(d);
                }
                Node row = row(n, () -> { n.unread = false; close(); go.accept(n.page); }, r -> {
                    // put away: fade and fold, then drop it
                    FadeTransition f = new FadeTransition(Duration.millis(160), r);
                    f.setToValue(0);
                    f.setOnFinished(e -> { NOTES.values().forEach(v -> v.remove(n)); render[0].run(); });
                    f.play();
                });
                list.getChildren().add(row);
                row.setOpacity(0);
                row.setTranslateY(6);
                Timeline t = new Timeline(new KeyFrame(Duration.millis(40 + 35 * i++)),
                        new KeyFrame(Duration.millis(220 + 35 * i), new KeyValue(row.opacityProperty(), 1, Interpolator.EASE_OUT),
                                new KeyValue(row.translateYProperty(), 0, Interpolator.EASE_OUT)));
                t.play();
            }
        };
        readAll.setOnAction(e -> { notes().forEach(n -> n.unread = false); render[0].run(); });
        all.setOnAction(e -> render[0].run());
        fresh.setOnAction(e -> render[0].run());
        render[0].run();

        Label foot = label("Njoftimet ruhen 30 ditë", "muted-small");
        HBox footer = new HBox(foot);
        footer.getStyleClass().add("notes-foot");
        footer.setAlignment(Pos.CENTER);
        panel.getChildren().addAll(head, tabRow, sp, footer);
        panel.setOnMouseClicked(javafx.scene.input.MouseEvent::consume);

        layer = new StackPane(panel);
        layer.getStyleClass().add("notes-layer");
        layer.setOnMouseClicked(e -> close());
        StackPane.setAlignment(panel, Pos.TOP_RIGHT);
        Bounds b = bell.localToScene(bell.getBoundsInLocal());
        StackPane.setMargin(panel, new Insets(b.getMaxY() + 10, Math.max(12, root.getWidth() - b.getMaxX() - 8), 0, 0));
        root.getChildren().add(layer);
        layer.setFocusTraversable(true);
        layer.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ESCAPE) close(); });
        layer.requestFocus();

        panel.setOpacity(0);
        panel.setTranslateY(-10);
        panel.setScaleX(0.97);
        panel.setScaleY(0.97);
        new Timeline(new KeyFrame(Duration.millis(220),
                new KeyValue(panel.opacityProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(panel.translateYProperty(), 0, Interpolator.EASE_OUT),
                new KeyValue(panel.scaleXProperty(), 1, Interpolator.EASE_OUT),
                new KeyValue(panel.scaleYProperty(), 1, Interpolator.EASE_OUT))).play();
    }

    private static Node row(Note n, Runnable open, Consumer<Node> dismiss) {
        Label pic = new Label(null, Icons.of(n.kind.icon, 18));
        pic.getStyleClass().addAll("note-pic", n.kind.style);
        pic.setMinSize(40, 40);
        pic.setMaxSize(40, 40);
        pic.setAlignment(Pos.CENTER);
        Label title = label(n.title, "note-title");
        Label text = label(n.text, "muted-small");
        text.setWrapText(true);
        text.setMinHeight(Label.USE_PREF_SIZE);
        Label time = label(n.time, "note-time");
        VBox words = new VBox(2, title, text, time);
        HBox.setHgrow(words, Priority.ALWAYS);
        words.setMaxWidth(Double.MAX_VALUE);
        Region dot = new Region();
        dot.getStyleClass().add("note-dot");
        dot.setMinSize(8, 8);
        dot.setMaxSize(8, 8);
        dot.setVisible(n.unread);
        Button x = new Button(null, Icons.of(Icon.CLOSE, 13));
        x.getStyleClass().add("note-x");
        x.setAccessibleText("Hiqe njoftimin");
        x.setOpacity(0);
        VBox side = new VBox(10, dot, x);
        side.setAlignment(Pos.TOP_CENTER);
        HBox row = new HBox(12, pic, words, side);
        row.getStyleClass().add("note-row");
        if (n.unread) row.getStyleClass().add("note-unread");
        row.setAlignment(Pos.TOP_LEFT);
        row.setOnMouseEntered(e -> x.setOpacity(1));
        row.setOnMouseExited(e -> x.setOpacity(0));
        row.setOnMouseClicked(e -> open.run());
        x.setOnAction(e -> dismiss.accept(row));
        x.setOnMouseClicked(javafx.scene.input.MouseEvent::consume);
        return row;
    }

    private static ToggleButton tab(String text, ToggleGroup g) {
        ToggleButton b = new ToggleButton(text);
        b.setToggleGroup(g);
        b.getStyleClass().add("notes-tab");
        return b;
    }

    public static boolean isOpen() {
        return layer != null;
    }

    public static void close() {
        if (layer == null) return;
        StackPane l = layer;
        layer = null;
        Node panel = l.getChildren().get(0);
        Timeline t = new Timeline(new KeyFrame(Duration.millis(150),
                new KeyValue(panel.opacityProperty(), 0, Interpolator.EASE_IN),
                new KeyValue(panel.translateYProperty(), -6, Interpolator.EASE_IN)));
        t.setOnFinished(e -> Focus.root().getChildren().remove(l));
        t.play();
        recount();
    }
}
