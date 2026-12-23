package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.TaskItem;
import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Icons;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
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
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Detyrë e re");
        d.setHeaderText("Shto një detyrë");
        d.setContentText("Detyra:");
        if (getScene() != null) d.initOwner(getScene().getWindow());
        com.hms.desktop.ui.kit.Kit.styleDialog(d, this);
        d.showAndWait().map(String::strip).filter(s -> !s.isEmpty())
                .ifPresent(s -> {
                    addTask(new TaskItem("Sot", "Admin", s));
                    updateCount();
                });
    }
}
