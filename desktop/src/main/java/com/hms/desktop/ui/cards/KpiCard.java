package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Kpi;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.hms.desktop.ui.Ui.*;

/** One headline number and how it changed versus the previous period. Nothing else. */
public final class KpiCard extends VBox {

    /** {@code highlighted} is kept for callers; the minimal style shows every card the same. */
    public KpiCard(Kpi kpi, boolean highlighted) {
        super(6);
        getStyleClass().addAll("card", "kpi");
        setMinWidth(0);

        Label title = label(kpi.label(), "kpi-label");
        title.setTextOverrun(OverrunStyle.ELLIPSIS);
        title.setMinWidth(0);
        title.setTooltip(new Tooltip(kpi.label()));

        Label value = com.hms.desktop.ui.kit.Kit.countUp(com.hms.desktop.ui.kit.Kit.fit(label(kpi.value(), "kpi-value")), kpi.label());
        value.setMinWidth(0);
        value.setMaxWidth(Double.MAX_VALUE);

        Label trend = label(kpi.trend().text(), "kpi-change", kpi.trend().positive() ? "up" : "down");
        trend.setMinWidth(Label.USE_PREF_SIZE);
        Label note = label(kpi.note(), "kpi-note");
        note.setTextOverrun(OverrunStyle.ELLIPSIS);
        note.setMinWidth(0);
        HBox bottom = new HBox(6, trend, note);
        bottom.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(title, value, bottom);
    }

    /** Makes the card open its detail window: click, Enter or Space. */
    public KpiCard onOpen(Runnable action) {
        getStyleClass().add("kpi-clickable");
        getChildren().add(label("Shiko analizën  →", "kpi-open"));
        setFocusTraversable(true);
        setOnMouseClicked(e -> action.run());
        setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ENTER, SPACE -> { action.run(); e.consume(); }
                default -> { }
            }
        });
        setAccessibleText(getAccessibleText() + " — hap analizën");
        return this;
    }
}
