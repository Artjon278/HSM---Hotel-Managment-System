package com.hms.desktop;

import com.hms.desktop.data.SampleDashboardService;
import com.hms.desktop.theme.Theme;
import com.hms.desktop.ui.DashboardView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.util.Objects;

/** HMS admin desktop app. Opens on the home dashboard ("Kreu"). */
public class HmsApp extends Application {

    @Override
    public void start(Stage stage) {
        for (String w : new String[]{"Regular", "Medium", "SemiBold", "Bold"}) {
            Font.loadFont(HmsApp.class.getResourceAsStream("fonts/Figtree-" + w + ".ttf"), 14);
        }

        DashboardView view = new DashboardView(new SampleDashboardService());
        StackPane root = new StackPane(view); // the extra layer holds short messages (Kit.toast)
        Theme.get().bind(root);
        com.hms.desktop.ui.Focus.install(root);

        int w = Integer.getInteger("hms.width", 1440), h = Integer.getInteger("hms.height", 900);
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(Objects.requireNonNull(
                HmsApp.class.getResource("styles/dashboard.css")).toExternalForm());

        stage.titleProperty().bind(view.titleProperty().map(t -> "HMS · " + t));
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
