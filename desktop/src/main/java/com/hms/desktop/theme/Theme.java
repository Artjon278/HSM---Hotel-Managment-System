package com.hms.desktop.theme;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Parent;

import java.util.prefs.Preferences;

/** Holds the active palette, applies it to the scene root and remembers it between runs. */
public final class Theme {

    private static final String PREF_KEY = "palette";
    private static final Theme INSTANCE = new Theme();

    private final Preferences prefs = Preferences.userNodeForPackage(Theme.class);
    private final ObjectProperty<Palette> palette = new SimpleObjectProperty<>(loadSaved());

    private Theme() {
        palette.addListener((obs, old, now) -> prefs.put(PREF_KEY, now.name()));
    }

    public static Theme get() {
        return INSTANCE;
    }

    public ObjectProperty<Palette> paletteProperty() {
        return palette;
    }

    public Palette palette() {
        return palette.get();
    }

    /** Keeps {@code root}'s colours in step with the active palette. */
    public void bind(Parent root) {
        root.setStyle(palette.get().toCss());
        palette.addListener((obs, old, now) -> root.setStyle(now.toCss()));
    }

    private Palette loadSaved() {
        String forced = System.getProperty("hms.palette");
        String name = forced != null ? forced : prefs.get(PREF_KEY, Palette.HONEY_PLUM.name());
        try {
            return Palette.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Palette.HONEY_PLUM;
        }
    }
}
