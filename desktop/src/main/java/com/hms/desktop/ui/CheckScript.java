package com.hms.desktop.ui;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/**
 * Check flag {@code -Dhms.script=drag|drag-hold|resize}: moves the first coming stay on the
 * calendar one row down (or longer by two days) with synthetic mouse events, so a screenshot can
 * show what a real drag does. The user's mouse is never touched.
 */
final class CheckScript {

    private CheckScript() {}

    static void run(String name, Parent page) {
        Node bar = page.lookupAll(".stay-coming").stream().filter(n -> n.getBoundsInLocal().getWidth() > 60).findFirst().orElse(null);
        if (bar == null) return;
        Bounds b = bar.localToScene(bar.getBoundsInLocal());
        boolean resize = name.equals("resize");
        double x = resize ? b.getMaxX() - 4 : b.getMinX() + b.getWidth() / 2, y = b.getMinY() + b.getHeight() / 2;
        fire(bar, MouseEvent.MOUSE_PRESSED, x, y);
        double cell = bar.getParent().getBoundsInLocal().getWidth() / 14;
        double tx = resize ? x + cell * 2 : x, ty = resize ? y : y + 46;
        for (int i = 1; i <= 6; i++) fire(bar, MouseEvent.MOUSE_DRAGGED, x + (tx - x) * i / 6, y + (ty - y) * i / 6);
        if (!name.equals("drag-hold")) fire(bar, MouseEvent.MOUSE_RELEASED, tx, ty);
    }

    private static void fire(Node target, javafx.event.EventType<MouseEvent> type, double sx, double sy) {
        MouseEvent e = new MouseEvent(type, sx, sy, sx, sy, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null);
        Event.fireEvent(target, e.copyFor(target, target));
    }
}
