package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.TaskItem;
import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Icons;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

import static com.hms.desktop.ui.Ui.*;

/** Today's and tomorrow's to-dos; ticking one strikes it through and updates the count left. */
public final class TasksCard extends VBox {

    private final VBox list = new VBox(8);
    private final Label left = label("", "pill");

    public TasksCard(List<TaskItem> tasks) {
        super(14);
        getStyleClass().add("card");
        setMinWidth(0);

        Button add = new Button("Shto", Icons.of(Icon.PLUS, 16));
        add.getStyleClass().add("soft-button");
        add.setAccessibleText("Shto detyrë");
        add.setOnAction(e -> promptNewTask());
        HBox head = new HBox(10, label("Detyrat", "card-title"), left, hgrow(), add);
        head.setAlignment(Pos.CENTER_LEFT);

        tasks.forEach(this::addTask);
        getChildren().addAll(head, list);
        updateCount();
        if (Boolean.getBoolean("hms.taskform"))   // check runs only: open the form once the card is on screen
            sceneProperty().addListener((o, was, now) -> {
                if (now != null && was == null) javafx.animation.PauseTransition.class.cast(pause(this::promptNewTask)).play();
            });
    }

    private void addTask(TaskItem t) {
        CheckBox done = new CheckBox();
        done.setAccessibleText(t.text());
        Label text = label(t.text(), "task-text");
        text.setWrapText(true);
        Label when = label(t.when(), "task-meta");
        Label who = label(t.who(), "task-who");
        HBox meta = new HBox(8, when, who);
        meta.setAlignment(Pos.CENTER_LEFT);
        VBox body = new VBox(4, text, meta);
        if (t.note() != null && !t.note().isBlank()) {
            Label note = label(t.note(), "task-note");
            note.setWrapText(true);
            body.getChildren().add(1, note);
        }
        HBox.setHgrow(body, Priority.ALWAYS);

        HBox row = new HBox(12, done, body);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("task");
        done.setOnMouseClicked(e -> e.consume()); // the box toggles itself; don't toggle it twice
        row.setOnMouseClicked(e -> done.setSelected(!done.isSelected()));
        done.selectedProperty().addListener((o, was, now) -> {
            if (now) row.getStyleClass().add("task-done");
            else row.getStyleClass().remove("task-done");
            updateCount();
        });
        list.getChildren().add(row);
    }

    private void updateCount() {
        long open = list.getChildren().stream().filter(n -> !n.getStyleClass().contains("task-done")).count();
        left.setText(open == 0 ? "Të gjitha u kryen" : open + " të mbetura");
    }

    private void promptNewTask() {
        java.time.LocalDate today = java.time.LocalDate.now();

        TextField name = new TextField();
        name.setPromptText("p.sh. Kontrollo minibarin në dhomën 204");
        TextArea note = new TextArea();
        note.setPromptText("Shënime për atë që e bën (nuk është e detyrueshme)");
        note.setWrapText(true);
        note.setPrefRowCount(3);

        DatePicker date = new DatePicker(today);
        date.setEditable(false);
        date.setMaxWidth(Double.MAX_VALUE);
        date.setDayCellFactory(dp -> new DateCell() {
            @Override public void updateItem(java.time.LocalDate d, boolean empty) {
                super.updateItem(d, empty);
                setDisable(empty || d.isBefore(today));
            }
        });
        date.setConverter(new javafx.util.StringConverter<>() {
            final java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy", com.hms.desktop.ui.kit.Kit.SQ);
            @Override public String toString(java.time.LocalDate d) { return d == null ? "" : f.format(d); }
            @Override public java.time.LocalDate fromString(String s) { return date.getValue(); }
        });

        ComboBox<String> time = new ComboBox<>();
        for (int m = 7 * 60; m <= 22 * 60; m += 30) time.getItems().add(String.format("%02d:%02d", m / 60, m % 60));
        time.setValue("09:00");
        time.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> who = new ComboBox<>();
        java.util.LinkedHashSet<String> teams = new java.util.LinkedHashSet<>();
        list.getChildren().forEach(n -> n.lookupAll(".task-who").forEach(l -> teams.add(((Label) l).getText())));
        if (teams.isEmpty()) teams.addAll(List.of("Recepsioni", "Pastrimi", "Mirëmbajtja"));
        who.getItems().addAll(teams);
        who.setValue(who.getItems().get(0));
        who.setEditable(true);
        who.setMaxWidth(Double.MAX_VALUE);

        GridPane twoCols = new GridPane();
        twoCols.setHgap(14);
        twoCols.setVgap(14);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(50);
        twoCols.getColumnConstraints().addAll(c1, c2);
        twoCols.add(com.hms.desktop.ui.kit.Kit.field("Data", date), 0, 0);
        twoCols.add(com.hms.desktop.ui.kit.Kit.field("Ora", time), 1, 0);
        twoCols.add(com.hms.desktop.ui.kit.Kit.field("Kush e bën", who), 0, 1, 2, 1);

        VBox form = new VBox(16,
                com.hms.desktop.ui.kit.Kit.field("Emri i detyrës", name),
                com.hms.desktop.ui.kit.Kit.field("Përshkrimi", note),
                twoCols);
        form.setPrefWidth(460);
        form.setPadding(new javafx.geometry.Insets(4, 6, 2, 6));
        javafx.application.Platform.runLater(name::requestFocus);

        var valid = javafx.beans.binding.Bindings.createBooleanBinding(() -> !name.getText().isBlank(), name.textProperty());
        if (!com.hms.desktop.ui.kit.Kit.ask(this, "Detyrë e re", "Detyrë e re", form, "Shto detyrën", valid)) return;

        java.time.LocalDate d = date.getValue() == null ? today : date.getValue();
        String day = d.equals(today) ? "Sot" : d.equals(today.plusDays(1)) ? "Nesër"
                : java.time.format.DateTimeFormatter.ofPattern("d MMM", com.hms.desktop.ui.kit.Kit.SQ).format(d);
        String team = who.getEditor().getText() == null || who.getEditor().getText().isBlank() ? who.getValue() : who.getEditor().getText().strip();
        addTask(new TaskItem(day + ", " + time.getValue(), team, name.getText().strip(), note.getText().strip()));
        updateCount();
    }

    private static javafx.animation.PauseTransition pause(Runnable r) {
        javafx.animation.PauseTransition t = new javafx.animation.PauseTransition(javafx.util.Duration.millis(900));
        t.setOnFinished(e -> javafx.application.Platform.runLater(r));
        return t;
    }
}
