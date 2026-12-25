package com.hms.desktop.ui.kit;

import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Icons;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.Optional;

/**
 * The picture of a product, dish or stock item: the owner's own photo when they added one,
 * otherwise a drawn picture of its kind on a tinted tile.
 */
public final class Picture {

    /** Tile colours: each has a light and a dark variant in CSS (.pic-violet …). */
    public enum Tint { VIOLET, GREEN, AMBER, BLUE, RED, GREY }

    private Picture() {}

    public static StackPane of(Icon icon, Tint tint, double w, double h) {
        StackPane p = new StackPane(Icons.of(icon, Math.min(w, h) * 0.46));
        p.getStyleClass().addAll("pic", "pic-" + tint.name().toLowerCase());
        size(p, w, h);
        return p;
    }

    public static StackPane photo(Image img, double w, double h) {
        ImageView v = new ImageView(img);
        double scale = Math.max(w / img.getWidth(), h / img.getHeight());
        v.setFitWidth(img.getWidth() * scale);
        v.setFitHeight(img.getHeight() * scale);
        v.setSmooth(true);
        StackPane p = new StackPane(v);
        p.getStyleClass().add("pic");
        size(p, w, h);
        Rectangle clip = new Rectangle(w, h);
        clip.setArcWidth(Math.min(24, w / 3));
        clip.setArcHeight(Math.min(24, w / 3));
        p.setClip(clip);
        return p;
    }

    /** A picture as wide as its card and {@code h} high: the photo cropped to fill, or the drawn picture. */
    public static StackPane wide(Icon icon, Tint tint, Image img, double h) {
        StackPane p = new StackPane();
        p.getStyleClass().addAll("pic", "pic-wide", "pic-" + tint.name().toLowerCase());
        p.setMinHeight(h);
        p.setPrefHeight(h);
        p.setMaxHeight(h);
        p.setMinWidth(0);
        p.setMaxWidth(Double.MAX_VALUE);
        if (img == null) {
            p.getChildren().add(Icons.of(icon, h * 0.5));
        } else {
            ImageView v = new ImageView(img);
            v.setPreserveRatio(true);
            v.setSmooth(true);
            p.getChildren().add(v);
            Rectangle clip = new Rectangle();
            clip.setArcWidth(24);
            clip.setArcHeight(24);
            clip.widthProperty().bind(p.widthProperty());
            clip.heightProperty().bind(p.heightProperty());
            p.setClip(clip);
            p.widthProperty().addListener((o, a, w) -> {
                double scale = Math.max(w.doubleValue() / img.getWidth(), h / img.getHeight());
                v.setFitWidth(img.getWidth() * scale);
            });
        }
        return p;
    }

    /** Lets the user pick a photo from this computer. */
    public static Optional<Image> choose(Node owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Zgjidh një foto");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Foto", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File f = fc.showOpenDialog(owner.getScene() == null ? null : owner.getScene().getWindow());
        if (f == null) return Optional.empty();
        Image img = new Image(f.toURI().toString(), 2048, 2048, true, true); // sharp on 4K screens (2x and 3x scale)
        return img.isError() ? Optional.empty() : Optional.of(img);
    }

    private static void size(StackPane p, double w, double h) {
        p.setMinSize(w, h);
        p.setPrefSize(w, h);
        p.setMaxSize(w, h);
    }
}
