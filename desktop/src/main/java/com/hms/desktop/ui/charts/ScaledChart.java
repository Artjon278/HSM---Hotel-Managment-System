package com.hms.desktop.ui.charts;

import javafx.geometry.Orientation;
import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/**
 * Draws content in a fixed design-space box (like an SVG viewBox) and scales it to the
 * available width, keeping the aspect ratio.
 */
public class ScaledChart extends Region {

    private final double designWidth;
    private final double designHeight;
    private final Group content = new Group();
    private final Scale scale = new Scale(1, 1, 0, 0);

    public ScaledChart(double designWidth, double designHeight) {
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
        return w * designHeight / designWidth;
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        double k = getWidth() / designWidth;
        scale.setX(k);
        scale.setY(k);
    }
}
