package com.hms.desktop.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;

/**
 * Keeps a side card (the selected room, reservation…) in view while the page scrolls past
 * the list next to it: it slides down inside its row and stops at the row's end.
 * Does nothing when the row is stacked, because then the card sits under the list.
 */
public final class Sticky {

    private static final double TOP = 16;

    private Sticky() {}

    public static void install(Region card) {
        card.getProperties().put(Columns.OWN_HEIGHT, Boolean.TRUE);
        Runnable[] update = new Runnable[1];
        ScrollPane[] scroll = new ScrollPane[1];
        update[0] = () -> {
            if (card.getScene() == null) return; // page closed
            if (!(card.getParent() instanceof Columns row) || scroll[0] == null || row.isStacked()) {
                card.setTranslateY(0);
                return;
            }
            Node content = scroll[0].getContent();
            double contentH = content.getLayoutBounds().getHeight();
            double viewH = scroll[0].getViewportBounds().getHeight();
            double offset = Math.max(0, contentH - viewH) * scroll[0].getVvalue();
            double rowTop = content.sceneToLocal(row.localToScene(0, 0)).getY();
            double want = offset + TOP - rowTop;
            double max = row.getHeight() - card.getHeight();
            card.setTranslateY(Math.max(0, Math.min(want, max)));
        };
        card.sceneProperty().addListener((o, a, s) -> {
            if (s == null || scroll[0] != null) return;
            for (Parent p = card.getParent(); p != null; p = p.getParent()) {
                if (p instanceof ScrollPane sp) { scroll[0] = sp; break; }
            }
            if (scroll[0] == null) return;
            scroll[0].vvalueProperty().addListener((x, y, z) -> update[0].run());
            scroll[0].viewportBoundsProperty().addListener((x, y, z) -> update[0].run());
            card.heightProperty().addListener((x, y, z) -> update[0].run());
            card.parentProperty().addListener((x, y, z) -> update[0].run());
            if (card.getParent() instanceof Region r) {
                r.heightProperty().addListener((x, y, z) -> update[0].run());
                r.widthProperty().addListener((x, y, z) -> update[0].run());
            }
        });
    }
}
