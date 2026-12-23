package com.hms.desktop.theme;

import javafx.scene.paint.Color;

/**
 * The brand colours. Every brand colour in the app comes from here, in light and dark mode.
 *
 * <p>VIOLET is the chosen palette:
 * Raisin Blue {@code #170714} (text, dark background), Sugar Pill Violet {@code #F8DAFF} (soft tint),
 * Illicit Purple {@code #C17CFF} (buttons). The accent is a deeper violet so text in it stays readable
 * on white; in dark mode Illicit Purple itself is the accent.
 *
 * <ul>
 *   <li>{@code button}: main buttons, logo tile, rating bars</li>
 *   <li>{@code buttonText}: text and icons on {@code button}</li>
 *   <li>{@code accent}: selection, active menu item, chart lines (light mode)</li>
 *   <li>{@code darkAccent}: the same in dark mode</li>
 *   <li>{@code soft}: light tint behind selected items and the first KPI card</li>
 * </ul>
 */
public enum Palette {
    VIOLET("Vjollcë", "#c17cff", "#170714", "#6a2a9e", "#c17cff", "#f8daff");

    /** Card colour in dark mode; keep in step with -hms-surface in .root.dark (dashboard.css). */
    private static final Color DARK_SURFACE = Color.web("#221220");

    private final String label;
    private final String button;
    private final String buttonText;
    private final String accent;
    private final String darkAccent;
    private final String soft;

    Palette(String label, String button, String buttonText, String accent, String darkAccent, String soft) {
        this.label = label;
        this.button = button;
        this.buttonText = buttonText;
        this.accent = accent;
        this.darkAccent = darkAccent;
        this.soft = soft;
    }

    public String label() { return label; }
    public Color button() { return Color.web(button); }

    public Color accent(boolean dark) {
        return Color.web(dark ? darkAccent : accent);
    }

    private Color soft(boolean dark) {
        return dark ? DARK_SURFACE.interpolate(accent(true), 0.22) : Color.web(soft);
    }

    /** Looked-up colours consumed by dashboard.css. */
    String toCss(boolean dark) {
        return "-hms-btn: " + button + "; -hms-btn-text: " + buttonText
                + "; -hms-accent: " + hex(accent(dark)) + "; -hms-soft: " + hex(soft(dark)) + ";";
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x",
                Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }
}
