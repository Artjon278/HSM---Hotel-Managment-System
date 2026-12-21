package com.hms.desktop.theme;

import javafx.scene.paint.Color;

/**
 * Brand colour options. The final palette is not decided yet, so every brand colour in the
 * app comes from here: add or edit an entry and the whole UI follows.
 *
 * <ul>
 *   <li>{@code button}: main buttons, logo tile, rating bars</li>
 *   <li>{@code buttonText}: text and icons on {@code button}</li>
 *   <li>{@code accent}: selection, active menu item, chart lines</li>
 *   <li>{@code soft}: light tint behind selected items and the first KPI card</li>
 * </ul>
 */
public enum Palette {
    HONEY_PLUM("A · Mjaltë + Kumbull", "#f4c43a", "#241b13", "#7c2c66", "#f4e9f1"),
    HONEY_NAVY("B · Mjaltë + Blu", "#f4c43a", "#241b13", "#23345c", "#e7ebf3"),
    ADRIATIC_BLUE("C · Blu", "#1f5fbf", "#ffffff", "#1f5fbf", "#e6eefa"),
    VIOLET("D · Vjollcë", "#c17cff", "#170714", "#6a2a9e", "#f8daff");

    private final String label;
    private final String button;
    private final String buttonText;
    private final String accent;
    private final String soft;

    Palette(String label, String button, String buttonText, String accent, String soft) {
        this.label = label;
        this.button = button;
        this.buttonText = buttonText;
        this.accent = accent;
        this.soft = soft;
    }

    public String label() { return label; }
    public Color button() { return Color.web(button); }
    public Color accent() { return Color.web(accent); }

    /** Looked-up colours consumed by dashboard.css. */
    String toCss() {
        return "-hms-btn: " + button + "; -hms-btn-text: " + buttonText
                + "; -hms-accent: " + accent + "; -hms-soft: " + soft + ";";
    }
}
