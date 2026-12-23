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

/** Today's and tomorrow's to-dos; ticking one strikes it through. */
public final class TasksCard extends VBox {

    private final VBox list = new VBox(12);

    public TasksCard(List<TaskItem> tasks) {
        super(12);
        getStyleClass().add("card");
        setMinWidth(0);

        Button add = new Button(null, Icons.of(Icon.PLUS, 18));
        add.getStyleClass().addAll("primary-button", "icon-button");
        add.setAccessibleText("Shto detyrë");
        add.setOnAction(e -> promptNewTask());
        HBox head = new HBox(label("Detyrat", "card-title"), hgrow(), add);
        head.setAlignment(Pos.CENTER_LEFT);

        tasks.forEach(this::addTask);
        getChildren().addAll(head, list);
    }

    private void addTask(TaskItem t) {
        int index = list.getChildren().size();
        CheckBox done = new CheckBox();
        done.setAccessibleText(t.text());
        HBox meta = new HBox(label(t.when(), "task-meta"), hgrow(), label(t.who(), "task-meta", "task-who"));
        Label text = label(t.text(), "task-text");
        text.setWrapText(true);
        VBox body = new VBox(4, meta, text);
        body.getStyleClass().addAll("task", index % 2 == 0 ? "task-soft" : "task-warm");
        HBox.setHgrow(body, Priority.ALWAYS);
        body.setOnMouseClicked(e -> done.setSelected(!done.isSelected()));
        done.selectedProperty().addListener((o, was, now) -> {
            if (now) body.getStyleClass().add("task-done");
            else body.getStyleClass().remove("task-done");
        });
        HBox row = new HBox(12, done, body);
        row.setAlignment(Pos.TOP_LEFT);
        list.getChildren().add(row);
    }

    private void promptNewTask() {
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Detyrë e re");
        d.setHeaderText("Shto një detyrë");
        d.setContentText("Detyra:");
        d.showAndWait().map(String::strip).filter(s -> !s.isEmpty())
                .ifPresent(s -> addTask(new TaskItem("Sot", "Admin", s)));
    }
}
