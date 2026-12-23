package com.hms.desktop.theme;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Parent;
import javafx.scene.paint.Color;

import java.util.prefs.Preferences;

/**
 * Holds the active palette and light or dark mode, applies them to the scene root and
 * remembers both between runs. Dark mode adds the {@code dark} style class to the root,
 * which switches the neutral colours in dashboard.css.
 */
public final class Theme {

    private static final String PREF_KEY = "palette";
    private static final String DARK_KEY = "dark";
    private static final Theme INSTANCE = new Theme();

    private final Preferences prefs = Preferences.userNodeForPackage(Theme.class);
    private final ObjectProperty<Palette> palette = new SimpleObjectProperty<>(loadSaved());
    private final BooleanProperty dark = new SimpleBooleanProperty(loadDark());

    private Theme() {
        palette.addListener((obs, old, now) -> prefs.put(PREF_KEY, now.name()));
        dark.addListener((obs, old, now) -> prefs.putBoolean(DARK_KEY, now));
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

    public BooleanProperty darkProperty() {
        return dark;
    }

    public boolean isDark() {
        return dark.get();
    }

    /** The accent for the current mode, for code that paints directly (chart fills). */
    public Color accent() {
        return palette.get().accent(dark.get());
    }

    /** Keeps {@code root}'s colours in step with the active palette and mode. */
    public void bind(Parent root) {
        Runnable apply = () -> {
            root.setStyle(palette.get().toCss(dark.get()));
            if (dark.get()) {
                if (!root.getStyleClass().contains("dark")) root.getStyleClass().add("dark");
            } else {
                root.getStyleClass().remove("dark");
            }
        };
        apply.run();
        palette.addListener((obs, old, now) -> apply.run());
        dark.addListener((obs, old, now) -> apply.run());
    }

    private Palette loadSaved() {
        String forced = System.getProperty("hms.palette");
        String name = forced != null ? forced : prefs.get(PREF_KEY, Palette.VIOLET.name());
        try {
            return Palette.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Palette.VIOLET; // also for the old A/B/C choices saved by earlier versions
        }
    }

    private boolean loadDark() {
        String forced = System.getProperty("hms.dark");
        return forced != null ? Boolean.parseBoolean(forced) : prefs.getBoolean(DARK_KEY, false);
    }
}
