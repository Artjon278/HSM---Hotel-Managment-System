package com.hms.desktop.ui.kit;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Region;

/** Lays its children side by side, each taking a share of the width, all centred vertically. */
public final class WeightRow extends Region {

    private static final double GAP = 12;
    private final double[] weights;

    public WeightRow(double[] weights, Node... cells) {
        this.weights = weights;
        getChildren().addAll(cells);
        setMinWidth(0);
    }

    private double[] widths(double inner) {
        double total = 0;
        for (double w : weights) total += w;
        double free = inner - GAP * (weights.length - 1);
        double[] out = new double[weights.length];
        for (int i = 0; i < weights.length; i++) out[i] = Math.max(0, free * weights[i] / total);
        return out;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefWidth(double height) {
        return 600;
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets in = getInsets();
        double inner = (width > 0 ? width : 600) - in.getLeft() - in.getRight();
        double[] ws = widths(inner);
        double h = 0;
        var kids = getManagedChildren();
        for (int i = 0; i < kids.size() && i < ws.length; i++) h = Math.max(h, kids.get(i).prefHeight(ws[i]));
        return h + in.getTop() + in.getBottom();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        Insets in = getInsets();
        double inner = getWidth() - in.getLeft() - in.getRight();
        double innerH = getHeight() - in.getTop() - in.getBottom();
        double[] ws = widths(inner);
        double x = in.getLeft();
        var kids = getManagedChildren();
        for (int i = 0; i < kids.size() && i < ws.length; i++) {
            Node n = kids.get(i);
            double h = Math.min(n.prefHeight(ws[i]), innerH);
            n.resizeRelocate(x, in.getTop() + (innerH - h) / 2, ws[i], h);
            x += ws[i] + GAP;
        }
    }
}
