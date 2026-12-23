package com.hms.desktop.ui;

import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Region;

/**
 * A row of cards that share the width by weight and stretch to the tallest one.
 * Below {@code stackBelow} pixels of width the cards go under each other instead.
 */
public final class Columns extends Region {

    private static final double GAP = 16;
    /** Put this key in a card's properties to keep it at its own height instead of the row's. */
    public static final String OWN_HEIGHT = "columns.ownHeight";

    private final double[] weights;
    private final double stackBelow;

    public Columns(double stackBelow, double[] weights, Node... cards) {
        if (weights.length != cards.length) throw new IllegalArgumentException("one weight per card");
        this.weights = weights;
        this.stackBelow = stackBelow;
        getChildren().addAll(cards);
        setMinWidth(0);
    }

    /** Puts {@code now} where {@code old} is (used when a card opens large and comes back). */
    public void swap(Node old, Node now) {
        int i = getChildren().indexOf(old);
        if (i >= 0) getChildren().set(i, now);
    }

    public boolean isStacked() {
        return stacked(getWidth());
    }

    private boolean stacked(double width) {
        return width < stackBelow;
    }

    private double[] widths(double width) {
        double total = 0;
        for (double w : weights) total += w;
        double free = width - GAP * (weights.length - 1);
        double[] out = new double[weights.length];
        for (int i = 0; i < weights.length; i++) out[i] = free * weights[i] / total;
        return out;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefWidth(double height) {
        return stackBelow;
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected double computePrefHeight(double width) {
        double w = width > 0 ? width : stackBelow;
        var kids = getManagedChildren();
        if (stacked(w)) {
            double h = 0;
            for (Node n : kids) h += n.prefHeight(w);
            return h + GAP * Math.max(0, kids.size() - 1);
        }
        double[] ws = widths(w);
        double h = 0;
        for (int i = 0; i < kids.size(); i++) h = Math.max(h, kids.get(i).prefHeight(ws[i]));
        return h;
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        var kids = getManagedChildren();
        if (stacked(w)) {
            double y = 0;
            for (Node n : kids) {
                double h = n.prefHeight(w);
                n.resizeRelocate(0, y, w, h);
                y += h + GAP;
            }
            return;
        }
        double[] ws = widths(w);
        double h = getHeight();
        double x = 0;
        for (int i = 0; i < kids.size(); i++) {
            Node n = kids.get(i);
            double ch = n.getProperties().containsKey(OWN_HEIGHT) ? Math.min(h, n.prefHeight(ws[i])) : h;
            n.resizeRelocate(x, 0, ws[i], ch);
            x += ws[i] + GAP;
        }
    }
}
