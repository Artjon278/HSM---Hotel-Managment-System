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
        // date pickers and other built-in controls speak Albanian: "dhjetor", week from Monday
        java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, com.hms.desktop.ui.kit.Kit.SQ);
        // Aileron (CC0): the app's typeface, Regular, SemiBold and Bold
        for (String w : new String[]{"Regular", "Light", "SemiBold", "Bold"}) {
            Font.loadFont(HmsApp.class.getResourceAsStream("fonts/Aileron-" + w + ".otf"), 14);
        }

        DashboardView view = new DashboardView(new SampleDashboardService());
        StackPane root = new StackPane(view); // the extra layer holds short messages (Kit.toast)
        Theme.get().bind(root);
        com.hms.desktop.ui.Focus.install(root);

        // a normal window, not the whole screen: about 82% of the free screen area, centred, at most 1440 x 900
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
        int fitW = (int) Math.min(1440, Math.max(1100, screen.getWidth() * 0.82));
        int fitH = (int) Math.min(900, Math.max(700, screen.getHeight() * 0.82));
        int w = Integer.getInteger("hms.width", fitW), h = Integer.getInteger("hms.height", fitH);
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(Objects.requireNonNull(
                HmsApp.class.getResource("styles/dashboard.css")).toExternalForm());

        stage.titleProperty().bind(view.titleProperty().map(t -> "Astro System · " + t));
        // the Astro mark on the window and the taskbar
        for (int px : new int[]{16, 24, 32, 48, 64, 128, 256}) {
            javafx.scene.Node mark = com.hms.desktop.ui.Logos.astro(px);
            javafx.scene.SnapshotParameters sp = new javafx.scene.SnapshotParameters();
            sp.setFill(javafx.scene.paint.Color.TRANSPARENT);
            javafx.scene.Group holder = new javafx.scene.Group(mark);
            new Scene(holder, px, px, javafx.scene.paint.Color.TRANSPARENT);
            holder.applyCss();
            holder.layout();
            javafx.scene.image.WritableImage img = mark.snapshot(sp, null);
            stage.getIcons().add(img);
        }
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.setMaximized(false);
        stage.setFullScreen(false);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
