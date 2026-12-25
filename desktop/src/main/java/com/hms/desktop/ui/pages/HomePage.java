package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.cards.*;
import com.hms.desktop.ui.charts.RevenueChart;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * Kreu, read from top to bottom: "Sot" (today's numbers, rooms or tables, tasks),
 * then "Biznesi" (revenue and rating). Kept short on purpose.
 */
final class HomePage extends VBox {

    static final double STACK = 860;

    private final GridPane kpis = new GridPane();

    HomePage(Dashboard d, java.util.function.Consumer<com.hms.desktop.model.Section> go) {
        super(32);
        kpis.setHgap(24);
        kpis.setVgap(24);
        boolean owner = com.hms.desktop.data.Workspace.get().role() == com.hms.desktop.model.Role.OWNER;
        // staff do not see the money
        var shown = d.kpis().stream().filter(k -> owner || k.icon() != com.hms.desktop.model.Icon.CASH).toList();
        for (int i = 0; i < shown.size(); i++) {
            Dashboard.Kpi k = shown.get(i);
            Runnable openK = () -> com.hms.desktop.ui.cards.KpiDetail.show(k, d.activity().days());
            KpiCard kc = new KpiCard(k, i == 0);
            if (com.hms.desktop.ui.cards.KpiDetail.canOpen(k)) kc.onOpen(openK);
            kpis.add(kc, i, 0);
            // check flag: -Dhms.kpi=<index> opens that card's detail once the window is up
            if (String.valueOf(i).equals(System.getProperty("hms.kpi"))) {
                System.clearProperty("hms.kpi");
                var later = new javafx.animation.PauseTransition(javafx.util.Duration.millis(900));
                later.setOnFinished(e -> openK.run());
                later.play();
            }
        }
        int full = shown.size();
        layoutKpis(full);
        widthProperty().addListener((o, a, w) -> layoutKpis(w.doubleValue() >= 900 ? full : 2));

        var wsx = com.hms.desktop.data.Workspace.get();
        var bx = wsx.currentProperty().get();
        var main = d.type() == com.hms.desktop.model.VenueType.SERVICE && bx != null && !wsx.services(bx).isEmpty()
                ? wsx.services(bx).get(0) : null;
        Node occupancy = main != null
                ? new OccupancyCard(serviceOccupancy(bx.name(), main), "Hap " + main.name(), () -> {
                    wsx.openServiceProperty().set(main.name());
                    go.accept(com.hms.desktop.model.Section.SERVICE);
                })
                : d.type() == com.hms.desktop.model.VenueType.SERVICE
                ? new OccupancyCard(d.occupancy(), "Hap stafin", () -> go.accept(com.hms.desktop.model.Section.STAFF))
                : new OccupancyCard(liveOccupancy(d),
                        d.type() == com.hms.desktop.model.VenueType.HOTEL ? "Hap dhomat" : "Hap tavolinat",
                        () -> go.accept(d.type() == com.hms.desktop.model.VenueType.HOTEL
                                ? com.hms.desktop.model.Section.ROOMS : com.hms.desktop.model.Section.TABLES));
        Columns todayRow = new Columns(STACK, new double[]{5, 7}, occupancy, new TasksCard(d.tasks()));
        VBox today = new VBox(16, section("Sot"), kpis, todayRow);
        Node start = owner ? startCard(go) : null;
        if (start != null) getChildren().add(start);

        ChartCard revenue = new ChartCard("Të ardhurat", "6 muajt e fundit", new RevenueChart(d.revenue()));
        var act = activityChart(d.activity());
        ChartCard activity = new ChartCard(d.activity().title(), "7 ditët e fundit", act.legend(), act);
        if (!owner) {
            getChildren().addAll(today, new VBox(16, section("Java"), activity));
            return;
        }
        // one row only: how money is going and what guests think; details live on their own pages
        VBox business = new VBox(16, section("Biznesi"),
                new Columns(STACK, new double[]{8, 5}, revenue, new RatingCard(d.rating())));

        getChildren().addAll(today, business);
    }

    /** "Fillo këtu": the first three things to do for a new business; each row opens its page. */
    private Node startCard(java.util.function.Consumer<com.hms.desktop.model.Section> go) {
        var ws = com.hms.desktop.data.Workspace.get();
        var b = ws.currentProperty().get();
        if (b == null || ws.startHidden(b)) return null;
        var steps = com.hms.desktop.ui.BusinessForm.firstSteps(b.type(), ws.modules(b));
        int done = 0;
        for (int i = 0; i < steps.size(); i++) if (ws.stepDone(b, i)) done++;
        if (done == steps.size()) return null;

        VBox card = new VBox(14);
        card.getStyleClass().addAll("card", "start-card");
        Label title = label("Fillo këtu", "card-title");
        Label count = label(done + " nga " + steps.size() + " bërë", "muted-small");
        javafx.scene.control.ProgressBar bar = new javafx.scene.control.ProgressBar((double) done / steps.size());
        bar.getStyleClass().add("start-progress");
        bar.setPrefWidth(120);
        javafx.scene.control.Button close = new javafx.scene.control.Button(null, com.hms.desktop.ui.Icons.of(com.hms.desktop.model.Icon.CLOSE, 14));
        close.getStyleClass().add("note-x");
        close.setAccessibleText("Fshih kartën");
        close.setTooltip(new javafx.scene.control.Tooltip("Fshih kartën"));
        HBox head = new HBox(12, new VBox(2, title, label("Tre hapa për të nisur me " + b.name(), "muted-small")), hgrow(), count, bar, close);
        head.setAlignment(Pos.CENTER_LEFT);

        HBox rows = new HBox(12);
        for (int i = 0; i < steps.size(); i++) {
            String[] f = steps.get(i);
            int at = i;
            boolean ok = ws.stepDone(b, i);
            Label dot = new Label(ok ? null : String.valueOf(i + 1), ok ? com.hms.desktop.ui.Icons.of(com.hms.desktop.model.Icon.CHECK, 14) : null);
            dot.getStyleClass().addAll("start-dot", ok ? "start-dot-done" : "start-dot-todo");
            dot.setMinSize(28, 28);
            dot.setAlignment(Pos.CENTER);
            Label stepTitle = label(f[0], ok ? "start-title-done" : "start-title");
            stepTitle.setWrapText(true); // long steps go to a second line instead of ending in "…"
            stepTitle.setMinHeight(Region.USE_PREF_SIZE);
            VBox text = new VBox(2, stepTitle, label(ok ? "U bë" : "Hap " + f[1], "muted-small"));
            HBox.setHgrow(text, Priority.ALWAYS);
            text.setMinWidth(0);
            HBox row = new HBox(10, dot, text, hgrow(), com.hms.desktop.ui.Icons.of(com.hms.desktop.model.Icon.CHEVRON_RIGHT, 14));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("start-row");
            if (ok) row.getStyleClass().add("start-row-done");
            HBox.setHgrow(row, Priority.ALWAYS);
            row.setMaxWidth(Double.MAX_VALUE);
            row.setPrefWidth(0);
            row.setOnMouseClicked(e -> {
                ws.markStep(b, at);
                var sec = com.hms.desktop.model.Section.valueOf(f[2]);
                if (sec == com.hms.desktop.model.Section.SERVICE && !ws.services(b).isEmpty())
                    ws.openServiceProperty().set(ws.services(b).get(0).name());
                go.accept(sec);
            });
            rows.getChildren().add(row);
        }
        card.getChildren().addAll(head, rows);
        close.setOnAction(e -> {
            ws.hideStart(b);
            javafx.animation.FadeTransition out = new javafx.animation.FadeTransition(javafx.util.Duration.millis(com.hms.desktop.ui.kit.Kit.motion() ? 180 : 1), card);
            out.setToValue(0);
            out.setOnFinished(x -> getChildren().remove(card));
            out.play();
            com.hms.desktop.ui.kit.Kit.toast(this, "Karta u fsheh", () -> {
                ws.showStart(b);
                card.setOpacity(1);
                if (!getChildren().contains(card)) getChildren().add(0, card);
            });
        });
        return card;
    }

    /** The week's two daily series as paired bars; today (the last day) is drawn stronger. */
    static com.hms.desktop.ui.charts.Bars activityChart(com.hms.desktop.model.Dashboard.Activity a) {
        int max = a.axisMax();
        return new com.hms.desktop.ui.charts.Bars(a.days(), java.util.List.of(
                new com.hms.desktop.ui.charts.Bars.Series(a.seriesA(), "bar-a", a.a().stream().map(Integer::doubleValue).toList()),
                new com.hms.desktop.ui.charts.Bars.Series(a.seriesB(), "bar-b", a.b().stream().map(Integer::doubleValue).toList())),
                0, max, java.util.List.of(String.valueOf(max), String.valueOf(max * 2 / 3), String.valueOf(max / 3), "0"),
                v -> String.valueOf((int) v), a.days().size() - 1);
    }

    /** The places of the business's own service, as they are marked on its page. */
    private static com.hms.desktop.model.Dashboard.Occupancy serviceOccupancy(String business, com.hms.desktop.model.Service sv) {
        int taken = ServicePage.taken(business, sv);
        return new com.hms.desktop.model.Dashboard.Occupancy("Gjendja e vendeve", sv.places() + (sv.places() == 1 ? " vend" : " vende"), java.util.List.of(
                new com.hms.desktop.model.Dashboard.Segment("Të zëna", taken, com.hms.desktop.model.Dashboard.Tone.ACCENT),
                new com.hms.desktop.model.Dashboard.Segment("Të lira", sv.places() - taken, com.hms.desktop.model.Dashboard.Tone.FREE)));
    }

    /** The rooms or tables now, counted from the user's own business (its size comes from the form). */
    private static com.hms.desktop.model.Dashboard.Occupancy liveOccupancy(com.hms.desktop.model.Dashboard d) {
        if (d.type() != com.hms.desktop.model.VenueType.HOTEL) return TablesPage.occupancy(d.type());
        HotelData h = HotelData.get();
        return new com.hms.desktop.model.Dashboard.Occupancy("Disponueshmëria e dhomave", h.rooms.size() + " dhoma", java.util.List.of(
                new com.hms.desktop.model.Dashboard.Segment("Të zëna", (int) h.count(HotelData.RoomState.OCCUPIED), com.hms.desktop.model.Dashboard.Tone.ACCENT),
                new com.hms.desktop.model.Dashboard.Segment("Të rezervuara", (int) h.count(HotelData.RoomState.RESERVED), com.hms.desktop.model.Dashboard.Tone.BUTTON),
                new com.hms.desktop.model.Dashboard.Segment("Të lira", (int) h.count(HotelData.RoomState.FREE), com.hms.desktop.model.Dashboard.Tone.FREE),
                new com.hms.desktop.model.Dashboard.Segment("Jo gati", (int) h.count(HotelData.RoomState.DIRTY), com.hms.desktop.model.Dashboard.Tone.IDLE)));
    }

    static Node section(String title) {
        Node l = label(title, "section-title");
        VBox.setMargin(l, new Insets(8, 0, -12, 4));
        return l;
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

    static Node legendItem(String styleClass, String text) {
        Region sw = new Region();
        sw.getStyleClass().addAll("swatch", styleClass);
        HBox h = new HBox(6, sw, label(text, "legend-name"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
}
