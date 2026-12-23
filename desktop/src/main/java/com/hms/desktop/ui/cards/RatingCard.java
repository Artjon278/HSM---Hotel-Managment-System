package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Rating;
import com.hms.desktop.model.Dashboard.RatingSummary;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.text.NumberFormat;
import java.util.Locale;

import static com.hms.desktop.ui.Ui.*;

/** Overall score out of 5 and the score per category. */
public final class RatingCard extends VBox {

    private static final NumberFormat ONE_DECIMAL = NumberFormat.getNumberInstance(Locale.forLanguageTag("sq-AL"));
    static {
        ONE_DECIMAL.setMinimumFractionDigits(1);
        ONE_DECIMAL.setMaximumFractionDigits(1);
    }

    public RatingCard(RatingSummary data) {
        super(16);
        getStyleClass().add("card");
        setMinWidth(0);

        Label score = label(ONE_DECIMAL.format(data.score()), "score-value");
        HBox scoreBox = new HBox(2, score, label("/5", "score-of"));
        scoreBox.setAlignment(Pos.BASELINE_LEFT);
        scoreBox.getStyleClass().add("score-box");
        VBox verdict = new VBox(2, label(data.verdict(), "verdict"), label(data.reviews(), "muted-small"));
        HBox head = new HBox(14, scoreBox, verdict);
        head.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(label("Vlerësimi i përgjithshëm", "card-title"), head);
        for (Rating r : data.parts()) {
            Label name = label(r.label(), "rating-name");
            name.setMinWidth(100);
            name.setPrefWidth(100);
            Region fill = new Region();
            fill.getStyleClass().add("rating-fill");
            StackPane track = new StackPane(fill);
            track.getStyleClass().add("rating-track");
            track.setAlignment(Pos.CENTER_LEFT);
            fill.maxWidthProperty().bind(track.widthProperty().multiply(r.value() / 5.0));
            fill.prefWidthProperty().bind(fill.maxWidthProperty());
            HBox.setHgrow(track, Priority.ALWAYS);
            Label val = label(ONE_DECIMAL.format(r.value()), "rating-val");
            val.setMinWidth(28);
            val.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(12, name, track, val);
            row.setAlignment(Pos.CENTER_LEFT);
            getChildren().add(row);
        }
    }
}
