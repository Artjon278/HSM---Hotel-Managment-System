package com.hms.desktop.ui.pages;

import javafx.scene.Node;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What the shell needs to show a page: the header's title and main button, the search hint
 * (null hides the search), what typing in the search does, the page itself, and the page's own
 * keys ("LEFT", "T", "1"…) with what they do.
 */
public record PageSpec(String title, String searchHint, String primaryAction,
                       Runnable onPrimary, Consumer<String> onSearch, Node view, Map<String, Runnable> keys) {

    public static PageSpec of(String title, Node view) {
        return new PageSpec(title, null, null, null, q -> {}, view, Map.of());
    }

    public PageSpec search(String hint, Consumer<String> handler) {
        return new PageSpec(title, hint, primaryAction, onPrimary, handler, view, keys);
    }

    public PageSpec action(String text, Runnable handler) {
        return new PageSpec(title, searchHint, text, handler, onSearch, view, keys);
    }

    /** A key that works on this page only, e.g. {@code key("LEFT", prevWeek)}; names are KeyCode names. */
    public PageSpec key(String name, Runnable handler) {
        Map<String, Runnable> k = new LinkedHashMap<>(keys);
        k.put(name, handler);
        return new PageSpec(title, searchHint, primaryAction, onPrimary, onSearch, view, k);
    }
}
