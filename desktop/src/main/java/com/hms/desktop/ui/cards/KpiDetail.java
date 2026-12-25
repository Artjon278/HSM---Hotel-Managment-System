package com.hms.desktop.ui.cards;

import com.hms.desktop.model.Dashboard.Kpi;
import com.hms.desktop.model.Icon;
import com.hms.desktop.ui.Focus;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.charts.LiquidChart;
import com.hms.desktop.ui.kit.Kit;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.hms.desktop.ui.Ui.*;

/**
 * A headline number opened large over the blurred page: the seven days it is made of, the week
 * adding up towards a goal the owner sets, and three short facts. Every figure here comes from the
 * card's own seven daily values, which add up to the number on the card.
 */
public final class KpiDetail {

    private KpiDetail() {}

    /** The owner's goal per number, while the app is open. */
    private static final Map<String, Double> GOALS = new HashMap<>();

    private static final double[] UNITS = {1, 10, 100, 500, 1_000, 10_000, 100_000};

    /** How the card's number relates to its seven days: their sum (a week), or the last of them (today). */
    enum Kind { WEEK, TODAY }

    /** WEEK or TODAY when the seven days add up to, or end on, the number on the card; null otherwise. */
    static Kind kind(Kpi kpi) {
        double total = parse(kpi.value());
        if (Double.isNaN(total) || kpi.week().size() != 7) return null;
        double sum = kpi.week().stream().mapToInt(Integer::intValue).sum();
        int last = kpi.week().get(6);
        for (double u : UNITS) if (Math.abs(sum * u - total) < 0.5) return Kind.WEEK;
        for (double u : UNITS) if (Math.abs(last * u - total) < 0.5) return Kind.TODAY;
        return null;
    }

    /** Whether the card can open its analysis: only when its days match its number. */
    public static boolean canOpen(Kpi kpi) {
        return kind(kpi) != null;
    }

    public static void show(Kpi kpi, List<String> ignored) {
        if (!canOpen(kpi)) return;
        // the last seven calendar days, today last
        java.time.format.DateTimeFormatter wd = java.time.format.DateTimeFormatter.ofPattern("EEE", Kit.SQ);
        java.time.LocalDate now = java.time.LocalDate.now();
        List<String> days = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String w = wd.format(now.minusDays(i)).replace(".", "");
            days.add(w.substring(0, 1).toUpperCase(Kit.SQ) + w.substring(1));
        }
        Focus.show(build(kpi, days));
    }

    static Node build(Kpi kpi, List<String> days) {
        Kind kind = kind(kpi);
        boolean week7 = kind == Kind.WEEK;
        List<Integer> week = kpi.week();
        double sum = week.stream().mapToInt(Integer::intValue).sum();
        double total = parse(kpi.value());
        // the daily values are in the card's own unit (e.g. tens of thousands of lekë): bring them to it
        double unit = week7 ? total / sum : total / week.get(6);
        boolean money = kpi.icon() == Icon.CASH;
        List<Double> daily = week.stream().map(v -> v * unit).toList();
        // WEEK: the number is the seven days together; TODAY: it is today's figure
        double value = week7 ? daily.stream().mapToDouble(Double::doubleValue).sum() : daily.get(6);

        Double pct = percent(kpi.trend().text());
        Double previous = pct == null ? null : value / (1 + (kpi.trend().positive() ? pct : -pct) / 100.0);

        // ---- head
        Label icon = new Label(null, Icons.of(kpi.icon(), 20));
        icon.getStyleClass().add("kd-icon");
        icon.setMinSize(40, 40);
        icon.setAlignment(Pos.CENTER);
        Label title = label(kpi.label(), "kd-title");
        Label sub = label((week7 ? "Shuma e 7 ditëve të fundit · " : "Sot, krahasuar me 6 ditët para · ")
                + days.get(0) + " – " + days.get(days.size() - 1) + " (sot)", "muted-small");
        Label big = label(fmt(value, money), "kd-value");
        Label trend = label(kpi.trend().text(), "kpi-change", kpi.trend().positive() ? "up" : "down");
        HBox trendRow = new HBox(6, trend, label(kpi.note(), "kpi-note"));
        trendRow.setAlignment(Pos.CENTER_LEFT);
        HBox head = new HBox(14, icon, new VBox(2, title, sub), hgrow(), new VBox(2, big, trendRow));
        head.setAlignment(Pos.CENTER_LEFT);
        ((VBox) head.getChildren().get(3)).setAlignment(Pos.CENTER_RIGHT);

        // ---- goal
        double goal0 = GOALS.computeIfAbsent(kpi.label(), k -> nice(previous != null ? previous * 1.10 : value * 1.10));
        DoubleProperty goal = new SimpleDoubleProperty(goal0);

        // ---- chart, with "Çdo ditë" / "Rritja e javës"
        StackPane chartBox = new StackPane();
        chartBox.setMinHeight(270);
        chartBox.setPrefHeight(270);
        boolean[] cumulative = {false};
        double avgDay = daily.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        Runnable drawChart = () -> {
            List<Double> vals;
            double top;
            if (cumulative[0]) {
                vals = new ArrayList<>();
                double run = 0;
                for (double v : daily) { run += v; vals.add(run); }
                top = niceThird(Math.max(goal.get(), value) * 1.05);
            } else {
                vals = daily;
                top = niceThird(daily.stream().mapToDouble(Double::doubleValue).max().orElse(1) * 1.15);
            }
            List<String> axis = List.of(fmtShort(top, money), fmtShort(top * 2 / 3, money), fmtShort(top / 3, money), "0");
            LiquidChart chart = new LiquidChart(days, vals, top, axis, v -> fmt(v, money),
                    cumulative[0] ? "Deri këtu" : kpi.label(),
                    cumulative[0] ? goal.get() : avgDay, cumulative[0] ? "Objektivi" : "Mesatarja");
            chartBox.getChildren().setAll(chart);
        };
        Node chips = week7
                ? Kit.chips(List.of("Çdo ditë", "Rritja e javës"), c -> { cumulative[0] = c.equals("Rritja e javës"); drawChart.run(); })
                : new Region();
        HBox chartHead = new HBox(10, new VBox(2, label("Ditë pas dite", "card-title"),
                label(week7 ? "Vija me pika: mesatarja ditore, ose objektivi te \u201cRritja e javës\u201d" : "Vija me pika: mesatarja e 7 ditëve", "muted-small")),
                hgrow(), chips);
        chartHead.setAlignment(Pos.CENTER_LEFT);
        drawChart.run();
        VBox chartCard = new VBox(12, chartHead, chartBox, label("Kalo miun mbi vijë për vlerën e çdo dite.", "muted-small"));
        chartCard.getStyleClass().add("kd-panel");

        // ---- progress towards the goal
        Label goalValue = label("", "kd-goal-value");
        Region fill = new Region();
        fill.getStyleClass().add("kd-progress-fill");
        Region track = new Region();
        track.getStyleClass().add("kd-progress-track");
        StackPane bar = new StackPane(track, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        bar.setMinHeight(12);
        bar.setMaxHeight(12);
        Label progressText = label("", "kd-progress-text");
        Label left = label("", "muted-small");
        DoubleProperty shown = new SimpleDoubleProperty(0);
        fill.maxWidthProperty().bind(bar.widthProperty().multiply(shown));
        fill.prefWidthProperty().bind(fill.maxWidthProperty());
        Timeline[] anim = {null};
        Runnable paintGoal = () -> {
            double p = Math.min(1, value / goal.get());
            goalValue.setText(fmt(goal.get(), money));
            progressText.setText(fmt(value, money) + " nga " + fmt(goal.get(), money) + " · " + Math.round(value / goal.get() * 100) + "%");
            left.setText(value >= goal.get() ? (week7 ? "Objektivi u arrit këtë javë" : "Objektivi u arrit sot") : "Mungojnë " + fmt(goal.get() - value, money) + " deri te objektivi");
            fill.getStyleClass().removeAll("kd-done");
            if (value >= goal.get()) fill.getStyleClass().add("kd-done");
            if (anim[0] != null) anim[0].stop();
            anim[0] = new Timeline(new KeyFrame(Duration.millis(Kit.motion() ? 520 : 1), new KeyValue(shown, p, javafx.animation.Interpolator.SPLINE(0.2, 0.8, 0.2, 1))));
            anim[0].play();
            GOALS.put(kpi.label(), goal.get());
        };
        double step = nice(goal0 * 0.05);
        Button minus = Kit.button(null, Icon.MINUS, "stepper-button");
        Button plus = Kit.button(null, Icon.PLUS, "stepper-button");
        minus.setAccessibleText("Ul objektivin");
        plus.setAccessibleText("Ngri objektivin");
        minus.setOnAction(e -> { goal.set(Math.max(step, goal.get() - step)); paintGoal.run(); if (cumulative[0]) drawChart.run(); });
        plus.setOnAction(e -> { goal.set(goal.get() + step); paintGoal.run(); if (cumulative[0]) drawChart.run(); });
        HBox stepper = new HBox(4, minus, goalValue, plus);
        stepper.setAlignment(Pos.CENTER);
        stepper.getStyleClass().add("stepper");
        goalValue.setMinWidth(96);
        goalValue.setAlignment(Pos.CENTER);
        HBox goalHead = new HBox(10, new VBox(2, label(week7 ? "Objektivi i javës" : "Objektivi për sot", "card-title"),
                label("E vendos ti. Ndryshoje me − dhe +", "muted-small")), hgrow(), stepper);
        goalHead.setAlignment(Pos.CENTER_LEFT);
        VBox goalCard = new VBox(12, goalHead, bar, new VBox(4, progressText, left));
        goalCard.getStyleClass().add("kd-panel");
        paintGoal.run();

        // ---- three facts
        int best = 0;
        for (int i = 1; i < daily.size(); i++) if (daily.get(i) > daily.get(best)) best = i;
        double avg = avgDay;
        double today = daily.get(daily.size() - 1);
        HBox facts = new HBox(12,
                fact(week7 ? "Mesatarja ditore" : "Mesatarja 7 ditë", fmt(avg, money), "7 ditë"),
                fact("Dita më e mirë", days.get(best), fmt(daily.get(best), money)),
                fact("Sot", fmt(today, money), today >= avg ? "mbi mesataren" : "nën mesataren"),
                previous == null ? fact("Ndryshimi", kpi.trend().text(), kpi.note())
                        : fact(week7 ? "Java e kaluar" : "Para 7 ditësh", "≈ " + fmt(money ? Math.round(previous / 1000) * 1000 : previous, money), kpi.trend().text() + " " + (kpi.trend().positive() ? "më shumë" : "më pak") + (week7 ? " këtë javë" : " sot")));
        for (Node n : facts.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        // ---- ranking: which days carry the week (share of the total, best first)
        VBox rank = new VBox(8);
        Integer[] order = new Integer[daily.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Double.compare(daily.get(b), daily.get(a)));
        double maxDay = daily.get(order[0]);
        int above = 0;
        for (double v : daily) if (v > avg) above++;
        for (int i : order) {
            double v = daily.get(i);
            Label day = label(days.get(i) + (i == daily.size() - 1 ? " (sot)" : ""), "kd-rank-day");
            day.setMinWidth(78);
            Region f = new Region();
            f.getStyleClass().addAll("kd-rank-fill", v > avg ? "kd-rank-above" : "kd-rank-below");
            Region t = new Region();
            t.getStyleClass().add("kd-rank-track");
            StackPane b = new StackPane(t, f);
            StackPane.setAlignment(f, Pos.CENTER_LEFT);
            b.setMinHeight(10);
            b.setMaxHeight(10);
            f.maxWidthProperty().bind(b.widthProperty().multiply(maxDay > 0 ? v / maxDay : 0));
            f.prefWidthProperty().bind(f.maxWidthProperty());
            HBox.setHgrow(b, Priority.ALWAYS);
            Label val = label(fmt(v, money), "kd-rank-value");
            val.setMinWidth(110);
            val.setAlignment(Pos.CENTER_RIGHT);
            Label share = label(week7 ? Math.round(value > 0 ? v / value * 100 : 0) + "%" : "", "muted-small");
            share.setMinWidth(38);
            share.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(12, day, b, val, share);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("kd-rank-row");
            rank.getChildren().add(row);
        }
        VBox rankCard = new VBox(12, new HBox(10, new VBox(2, label("Ditët sipas vlerës", "card-title"),
                label(above + " nga " + daily.size() + " ditë mbi mesataren" + (week7 ? " · % = pjesa e javës" : ""), "muted-small"))), rank);
        rankCard.getStyleClass().add("kd-panel");

        HBox lower = new HBox(18, goalCard, rankCard);
        HBox.setHgrow(goalCard, Priority.ALWAYS);
        HBox.setHgrow(rankCard, Priority.ALWAYS);
        goalCard.setPrefWidth(1);
        rankCard.setPrefWidth(1);

        VBox view = new VBox(18, head, facts, chartCard, lower);
        view.getStyleClass().add("kd");
        return view;
    }

    private static VBox fact(String label, String value, String note) {
        VBox v = new VBox(4, label(label, "kpi-label"), label(value, "kd-fact-value"), label(note, "muted-small"));
        v.getStyleClass().add("kd-fact");
        v.setMaxWidth(Double.MAX_VALUE);
        return v;
    }

    // ---------- numbers ----------

    private static final Pattern NUM = Pattern.compile("([0-9][0-9.]*)(,([0-9]+))?");

    /** "296" → 296, "2,31 mln L" → 2 310 000, "486.000 L" → 486 000. */
    static double parse(String s) {
        Matcher m = NUM.matcher(s);
        if (!m.find()) return Double.NaN;
        double v = Double.parseDouble(m.group(1).replace(".", "") + (m.group(3) == null ? "" : "." + m.group(3)));
        if (s.contains("mln")) v *= 1_000_000;
        else if (s.contains("mijë")) v *= 1_000;
        return v;
    }

    /** "8,7%" → 8.7; null when the change is not a percentage ("+2"). */
    static Double percent(String s) {
        if (!s.contains("%")) return null;
        Matcher m = NUM.matcher(s);
        if (!m.find()) return null;
        return Double.parseDouble(m.group(1).replace(".", "") + (m.group(3) == null ? "" : "." + m.group(3)));
    }

    static String fmt(double v, boolean money) {
        return money ? Kit.lek(Math.round(v)) : String.valueOf(Math.round(v));
    }

    static String fmtShort(double v, boolean money) {
        if (!money) return String.valueOf(Math.round(v));
        if (v >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1f", v / 1_000_000).replace('.', ',') + " mln";
        if (v >= 1_000) return Math.round(v / 1_000) + " mijë";
        return String.valueOf(Math.round(v));
    }

    /** A round number at or above {@code v} whose thirds are round too (the chart has three lines). */
    static double niceThird(double v) {
        if (v <= 0) return 3;
        double p = Math.pow(10, Math.floor(Math.log10(v / 3)));
        for (double m : new double[]{1, 2, 2.5, 5, 10}) if (3 * m * p >= v) return 3 * m * p;
        return 30 * p;
    }

    /** A round number at or above {@code v}: 1, 2, 2.5 or 5 times a power of ten. */
    static double nice(double v) {
        if (v <= 0) return 1;
        double p = Math.pow(10, Math.floor(Math.log10(v)));
        for (double m : new double[]{1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10}) if (m * p >= v) return m * p;
        return 10 * p;
    }
}
