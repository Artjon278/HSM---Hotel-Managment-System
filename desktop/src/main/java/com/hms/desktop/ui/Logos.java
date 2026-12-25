package com.hms.desktop.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * The Astro System mark, and simple app-icon marks for the apps Mesazhet gathers (WhatsApp,
 * Instagram...), each in its own colours so it is known at a glance. Drawn on a 24-unit grid.
 */
public final class Logos {

    private Logos() {}

    private static final String RAISIN = "#170714", SUGAR = "#F8DAFF", ILLICIT = "#C17CFF";

    /** Astro System: a star inside a tilted orbit, with a small planet on it. */
    public static Node astro(double size) {
        SVGPath orbit = stroke("M3.2 15.6 C1.6 12.6 6.4 7.6 12.6 5.4 C18.8 3.2 22.6 4.6 20.8 8.4 C19 12.2 13.6 16.6 8.6 18.4 C5.8 19.4 3.9 17.2 3.2 15.6 Z", ILLICIT, 1.5);
        SVGPath star = fill("M12 6.6 L13.25 10.75 L17.4 12 L13.25 13.25 L12 17.4 L10.75 13.25 L6.6 12 L10.75 10.75 Z", SUGAR);
        SVGPath planet = fill("M19.1 6.2 a1.45 1.45 0 1 0 0.01 0 Z", ILLICIT);
        return tile(size, "-fx-background-color: " + RAISIN + "; -fx-border-color: rgba(193,124,255,0.45); -fx-border-width: 1;",
                orbit, star, planet);
    }

    /** The mark of one app, by its name in Mesazhet; a letter tile when it has no mark. */
    public static Node app(String name, double size) {
        String phone = "M9.3 8.2c.3-.3.7-.3.9 0l.8 1.4c.1.3 0 .6-.2.8l-.5.5c.5 1 1.3 1.8 2.3 2.3l.5-.5c.2-.2.5-.3.8-.2l1.4.8c.3.2.3.6 0 .9l-.6.6c-.6.6-1.6.7-2.4.3a8 8 0 0 1-3.6-3.6c-.4-.8-.3-1.8.3-2.4z";
        return switch (name) {
            case "WhatsApp" -> tile(size, bg("#25D366"),
                    stroke("M12 3.6a8.4 8.4 0 0 0-7.2 12.7L3.6 20.4l4.2-1.1A8.4 8.4 0 1 0 12 3.6z", "white", 1.6),
                    fill(phone, "white"));
            case "Instagram" -> tile(size, bg("linear-gradient(to top right, #FEDA75 0%, #FA7E1E 25%, #D62976 55%, #962FBF 80%, #4F5BD5 100%)"),
                    stroke("M8 4.5h8A3.5 3.5 0 0 1 19.5 8v8a3.5 3.5 0 0 1-3.5 3.5H8A3.5 3.5 0 0 1 4.5 16V8A3.5 3.5 0 0 1 8 4.5z", "white", 1.7),
                    stroke("M12 8.6a3.4 3.4 0 1 0 .01 0z", "white", 1.7),
                    fill("M16.4 6.6a1 1 0 1 0 .01 0z", "white"));
            case "Messenger" -> tile(size, bg("linear-gradient(to top right, #0099FF 0%, #A033FF 60%, #FF5280 100%)"),
                    fill("M12 3.8c-4.6 0-8.2 3.4-8.2 7.8 0 2.3 1 4.3 2.6 5.8v2.8l2.5-1.4c1 .3 2 .4 3.1.4 4.6 0 8.2-3.4 8.2-7.6S16.6 3.8 12 3.8z", "white"),
                    strokeColor("M7.4 13.6 L10.2 10.6 L12.6 12.8 L16.6 10.2", "#7A3DFF", 1.8));
            case "Viber" -> tile(size, bg("#7360F2"),
                    stroke("M12 3.8c4.6 0 7.9 2.5 7.9 7.3s-3.3 7.3-7.9 7.3c-.7 0-1.3 0-1.9-.2L7.2 20.3v-2.9C5 16.2 4.1 13.9 4.1 11.1c0-4.8 3.3-7.3 7.9-7.3z", "white", 1.6),
                    fill(phone, "white"));
            case "Telegram" -> tile(size, bg("#2AABEE"),
                    fill("M4.3 11.5l14.3-5.5c.7-.3 1.3.2 1.1 1l-2.4 11.4c-.2.8-.9 1-1.5.6l-3.7-2.7-1.8 1.7c-.2.2-.4.3-.7.3l.3-3.8 6.9-6.2c.3-.3-.1-.4-.5-.2l-8.5 5.3-3.6-1.1c-.8-.3-.8-.8.1-1.1z", "white"));
            case "Email" -> tile(size, bg("#5F6B7A"),
                    stroke("M5 6.5h14a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-9a1 1 0 0 1 1-1z", "white", 1.6),
                    stroke("M4.6 7.4l7.4 5.6 7.4-5.6", "white", 1.6));
            case "SMS" -> tile(size, bg("#34C759"),
                    stroke("M5.5 5.5h13a1.8 1.8 0 0 1 1.8 1.8v7.4a1.8 1.8 0 0 1-1.8 1.8H10.5l-4 3v-3h-1a1.8 1.8 0 0 1-1.8-1.8V7.3a1.8 1.8 0 0 1 1.8-1.8z", "white", 1.6),
                    fill("M8.6 10a1.1 1.1 0 1 0 .01 0zM12 10a1.1 1.1 0 1 0 .01 0zM15.4 10a1.1 1.1 0 1 0 .01 0z", "white"));
            case "Booking.com" -> tile(size, bg("#003580"),
                    fill("M7.6 5.6h4.6c2.3 0 3.7 1.1 3.7 3 0 1.2-.7 2.1-1.7 2.5 1.4.4 2.2 1.4 2.2 2.8 0 2.1-1.6 3.4-4.1 3.4H7.6zm2.4 2v3h1.9c1.1 0 1.7-.5 1.7-1.5S13 7.6 11.9 7.6zm0 4.9v3.3h2.1c1.2 0 1.9-.6 1.9-1.7 0-1-.7-1.6-1.9-1.6z", "white"),
                    fill("M18.6 15.4a1.5 1.5 0 1 0 .01 0z", "#00A8E8"));
            case "Airbnb" -> tile(size, bg("#FF5A5F"),
                    stroke("M12 4.2c-1 0-1.6.7-2.2 1.9L5.6 15c-.9 1.9.3 4 2.3 4 1.4 0 2.6-1 4.1-2.7 1.5 1.7 2.7 2.7 4.1 2.7 2 0 3.2-2.1 2.3-4l-4.2-8.9c-.6-1.2-1.2-1.9-2.2-1.9z", "white", 1.6),
                    stroke("M12 16.3c-1.4-1.7-2.4-3.4-2.4-4.6 0-1.3 1-2.2 2.4-2.2s2.4.9 2.4 2.2c0 1.2-1 2.9-2.4 4.6z", "white", 1.6));
            case "Expedia" -> tile(size, bg("#FDDB32"),
                    strokeColor("M7 17 L16.6 7.4", "#1B2A4A", 2.4),
                    strokeColor("M9.6 7.2 H16.8 V14.4", "#1B2A4A", 2.4));
            case "Google" -> tile(size, bg("white") + " -fx-border-color: rgba(23,7,20,0.12);",
                    arc("M16.6 7.4 A6.5 6.5 0 0 0 5.89 9.78", "#EA4335"),
                    arc("M5.89 9.78 A6.5 6.5 0 0 0 6.68 15.73", "#FBBC05"),
                    arc("M6.68 15.73 A6.5 6.5 0 0 0 16.98 16.18", "#34A853"),
                    arc("M16.98 16.18 A6.5 6.5 0 0 0 18.5 12 H12.2", "#4285F4"));
            case "Direkt" -> astro(size);
            case "Telefon" -> tile(size, bg("#5F6B7A"),
                    stroke("M8.2 4.6h1.6c.4 0 .8.3.9.7l.7 2.9c.1.4 0 .8-.3 1l-1.4 1.1a10.5 10.5 0 0 0 4 4l1.1-1.4c.3-.3.7-.4 1-.3l2.9.7c.4.1.7.5.7.9v1.6c0 1-.8 1.8-1.8 1.8A12.6 12.6 0 0 1 6.4 6.4c0-1 .8-1.8 1.8-1.8z", "white", 1.6));
            case "TripAdvisor" -> tile(size, bg("#34E0A1"),
                    strokeColor("M5.6 12.6a3 3 0 1 0 6 0 3 3 0 1 0-6 0zM12.4 12.6a3 3 0 1 0 6 0 3 3 0 1 0-6 0zM4.6 9.2c4.6-3 10.2-3 14.8 0", "#170714", 1.7));
            default -> letter(size, "#5F6B7A", name.isEmpty() ? "?" : name.substring(0, 1), "white");
        };
    }

    // ---------------------------------------------------------------- helpers

    private static String bg(String paint) { return "-fx-background-color: " + paint + ";"; }

    private static SVGPath arc(String d, String color) {
        SVGPath p = strokeColor(d, color, 2.9);
        p.setStrokeLineCap(StrokeLineCap.BUTT);
        return p;
    }

    private static SVGPath stroke(String d, String color, double width) { return strokeColor(d, color, width); }

    private static SVGPath strokeColor(String d, String color, double width) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.setFill(Color.TRANSPARENT);
        p.setStroke(Color.web(color));
        p.setStrokeWidth(width);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return p;
    }

    private static SVGPath fill(String d, String color) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        p.setFill(Color.web(color));
        return p;
    }

    /** A rounded square of the given style with the marks drawn on a 24-unit grid inside it. */
    private static StackPane tile(double size, String style, SVGPath... marks) {
        // a clear 24x24 frame keeps every mark in the same place whatever its own bounds
        javafx.scene.shape.Rectangle frame = new javafx.scene.shape.Rectangle(24, 24, Color.TRANSPARENT);
        Group art = new Group(frame);
        art.getChildren().addAll(marks);
        double s = size * 0.78 / 24.0;
        art.setScaleX(s);
        art.setScaleY(s);
        StackPane box = new StackPane(new Group(art));
        box.setStyle(style + " -fx-background-radius: " + size * 0.28 + "; -fx-border-radius: " + size * 0.28 + ";");
        fix(box, size);
        return box;
    }

    private static StackPane letter(double size, String bgColor, String text, String color) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + color + "; -fx-font-family: \"Aileron Bold\"; -fx-font-size: " + Math.round(size * 0.42) + "px;");
        StackPane box = new StackPane(l);
        box.setAlignment(Pos.CENTER);
        box.setStyle(bg(bgColor) + " -fx-background-radius: " + size * 0.28 + ";");
        fix(box, size);
        return box;
    }

    private static void fix(Region r, double size) {
        r.setMinSize(size, size);
        r.setPrefSize(size, size);
        r.setMaxSize(size, size);
        r.setMouseTransparent(true);
    }
}
