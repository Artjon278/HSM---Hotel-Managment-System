package com.hms.desktop.ui;

import com.hms.desktop.data.DashboardService;
import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.cards.*;
import com.hms.desktop.ui.charts.ActivityChart;
import com.hms.desktop.ui.charts.RevenueChart;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * The admin home ("Kreu"). Lays out like the design: sidebar, main column of KPIs and charts,
 * and a right column with rating and tasks. Below 1080 px of content width the right column drops under the main one.
 */
public final class DashboardView extends BorderPane {

    private static final double WIDE = 1080;

    private final DashboardService service;
    private final Sidebar sidebar = new Sidebar("Artjon", "Admin");
    private final HeaderBar header = new HeaderBar();
    private final GridPane kpis = new GridPane();
    private final GridPane rowOne = new GridPane();
    private final GridPane rowTwo = new GridPane();
    private final VBox aside = new VBox(16);
    private final VBox main = new VBox(16, header, kpis, rowOne, rowTwo);
    private final Pane body = new Pane();
    private final HBox wideLayout = new HBox(16);
    private final VBox narrowLayout = new VBox(16);

    public DashboardView(DashboardService service) {
        this.service = service;
        getStyleClass().add("app");

        for (GridPane g : new GridPane[]{kpis, rowOne, rowTwo}) {
            g.setHgap(16);
            g.setVgap(16);
        }
        split(rowOne, 34);
        split(rowTwo, 60);
        HBox.setHgrow(main, Priority.ALWAYS);
        main.setMinWidth(0);
        aside.setMinWidth(300);
        aside.setPrefWidth(320);
        aside.setMaxWidth(360);

        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        StackPane content = new StackPane();
        content.setPadding(new Insets(16, 16, 16, 0));
        scroll.setContent(content);

        scroll.viewportBoundsProperty().addListener((o, a, b) -> arrange(content, b.getWidth()));

        BorderPane.setMargin(sidebar, new Insets(16));
        setLeft(sidebar);
        setCenter(scroll);

        header.venueTypeProperty().addListener((o, a, t) -> load(t));
        load(header.venueTypeProperty().get());
        arrange(content, 1200);
    }

    private void load(VenueType type) {
        Dashboard d = service.load(type);
        sidebar.show(d.venueName(), d.nav());
        header.show(d.searchHint(), d.primaryAction());

        kpis.getChildren().clear();
        for (int i = 0; i < d.kpis().size(); i++) {
            kpis.add(new KpiCard(d.kpis().get(i), i == 0), i, 0);
        }
        layoutKpis(kpis.getColumnConstraints().isEmpty() ? 4 : kpis.getColumnConstraints().size());

        OccupancyCard occupancy = new OccupancyCard(d.occupancy());
        ChartCard revenue = new ChartCard("Të ardhurat", "6 muajt e fundit", new RevenueChart(d.revenue()));
        rowOne.getChildren().clear();
        rowOne.addRow(0, occupancy, revenue);

        HBox legend = new HBox(16, legendItem("bar-a", d.activity().seriesA()), legendItem("bar-b", d.activity().seriesB()));
        ChartCard activity = new ChartCard(d.activity().title(), "7 ditët e fundit", legend, new ActivityChart(d.activity()));
        ChannelsCard channels = new ChannelsCard(d.channels());
        rowTwo.getChildren().clear();
        rowTwo.addRow(0, activity, channels);

        aside.getChildren().setAll(new RatingCard(d.rating()), new TasksCard(d.tasks()));
    }

    private void arrange(StackPane content, double width) {
        boolean wide = width >= WIDE;
        layoutKpis(width >= 900 ? 4 : 2);
        if (wide && content.getChildren().contains(wideLayout)) return;
        if (!wide && content.getChildren().contains(narrowLayout)) return;
        wideLayout.getChildren().clear();
        narrowLayout.getChildren().clear();
        if (wide) {
            aside.setMaxWidth(360);
            wideLayout.getChildren().addAll(main, aside);
            content.getChildren().setAll(wideLayout);
        } else {
            aside.setMaxWidth(Double.MAX_VALUE);
            narrowLayout.getChildren().addAll(main, aside);
            content.getChildren().setAll(narrowLayout);
        }
    }

    private void layoutKpis(int columns) {
        kpis.getColumnConstraints().clear();
        for (int c = 0; c < columns; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / columns);
            cc.setHgrow(Priority.ALWAYS);
            kpis.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < kpis.getChildren().size(); i++) {
            Node n = kpis.getChildren().get(i);
            GridPane.setConstraints(n, i % columns, i / columns);
            GridPane.setFillHeight(n, true);
            ((Region) n).setMaxHeight(Double.MAX_VALUE);
        }
    }

    /** Two columns, the first taking {@code firstPercent} of the width; cards stretch to equal height. */
    private static void split(GridPane g, double firstPercent) {
        ColumnConstraints a = new ColumnConstraints();
        a.setPercentWidth(firstPercent);
        ColumnConstraints b = new ColumnConstraints();
        b.setPercentWidth(100 - firstPercent);
        RowConstraints r = new RowConstraints();
        r.setFillHeight(true);
        r.setValignment(javafx.geometry.VPos.TOP);
        g.getColumnConstraints().setAll(a, b);
        g.getRowConstraints().setAll(r);
    }

    private static Node legendItem(String styleClass, String text) {
        Region sw = new Region();
        sw.getStyleClass().addAll("swatch", styleClass);
        HBox h = new HBox(6, sw, label(text, "legend-name"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
}
