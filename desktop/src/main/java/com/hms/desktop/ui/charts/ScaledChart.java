package com.hms.desktop.ui.charts;

import javafx.geometry.Orientation;
import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/**
 * Draws a chart in a design-space box (like an SVG viewBox) and scales it to the available width.
 * The scale is capped, so on wide cards the chart is not blown up: it is drawn wider instead.
 * Subclasses draw in {@link #draw(double)}, using the given design-space width; the height
 * is always {@code designHeight}.
 */
public abstract class ScaledChart extends Region {

    private static final double MAX_SCALE = 1.1;

    private final double designWidth;
    private final double designHeight;
    private final Group content = new Group();
    private final Scale scale = new Scale(1, 1, 0, 0);
    private double drawnWidth = -1;

    protected ScaledChart(double designWidth, double designHeight) {
        this.designWidth = designWidth;
        this.designHeight = designHeight;
        content.getTransforms().add(scale);
        content.setManaged(false);
        getChildren().add(content);
        getStyleClass().add("chart");
        setMinWidth(0);
    }

    protected Group content() {
        return content;
    }

    /** Builds the chart for a design-space width of at least {@code designWidth}. */
    protected abstract void draw(double width);

    /** Draws again, e.g. after a colour change that CSS can't follow. */
    protected void redraw() {
        drawnWidth = -1;
        requestLayout();
    }

    /** Text and lines never shrink below this: a narrow card gets a narrower drawing instead. */
    private static final double MIN_SCALE = 0.86;

    private double scaleFor(double width) {
        return Math.max(MIN_SCALE, Math.min(width / designWidth, MAX_SCALE));
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computePrefWidth(double height) {
        return designWidth;
    }

    @Override
    protected double computePrefHeight(double width) {
        double w = width > 0 ? width : designWidth;
        return designHeight * scaleFor(w);
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        if (w <= 0) return;
        double k = scaleFor(w);
        double logical = Math.max(designWidth * 0.62, w / k);
        if (Math.abs(logical - drawnWidth) > 0.5) {
            content.getChildren().clear();
            draw(logical);
            drawnWidth = logical;
        }
        scale.setX(k);
        scale.setY(k);
    }
}
