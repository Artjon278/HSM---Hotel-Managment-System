package com.hms.desktop.ui;

import com.hms.desktop.model.Icon;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Builds stroke icons; their colour comes from CSS ({@code .icon} and context rules). */
public final class Icons {

    private Icons() {}

    public static Node of(Icon icon, double size) {
        SVGPath path = new SVGPath();
        path.setContent(icon.path());
        path.getStyleClass().add("icon");
        Group g = new Group(path);
        double s = size / 24.0;
        g.setScaleX(s);
        g.setScaleY(s);
        StackPane box = new StackPane(new Group(g));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }
}
