package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

import static com.hms.desktop.ui.Ui.*;

/**
 * Vlerësimet from the connected platforms (Google, and Booking.com for a hotel): one card per
 * platform with its score, how the stars are spread (click a row to filter), the monthly average,
 * and every review with a reply box. Booking.com scores out of 10, so its reviews show that scale.
 */
final class ReviewsPage {

    private ReviewsPage() {}

    static final class Review {
        final String name, source, date, text;
        final int stars;
        String reply;
        Review(String name, String source, String date, int stars, String text, String reply) {
            this.name = name; this.source = source; this.date = date; this.stars = stars; this.text = text; this.reply = reply;
        }
    }

    static final class Platform {
        final String name, scale;
        final double score;
        final int count;
        boolean connected;
        Platform(String name, double score, String scale, int count, boolean connected) {
            this.name = name; this.score = score; this.scale = scale; this.count = count; this.connected = connected;
        }
    }

    static PageSpec create(Dashboard d) {
        boolean hotel = d.type() == VenueType.HOTEL;
        List<Review> reviews = new ArrayList<>(d.type() == VenueType.SERVICE ? List.of(
                new Review("Ardit K.", "Google", "21 dhj", 5, "Prerje shumë e mirë dhe në kohë. Do kthehem patjetër.", ""),
                new Review("Blerina S.", "Google", "19 dhj", 4, "Stafi i sjellshëm, por pritëm 15 minuta edhe pse kishim termin.", ""),
                new Review("Mario T.", "Google", "17 dhj", 5, "Vend i pastër, vegla të dezinfektuara. Rekomandoj.", "Faleminderit Mario!"),
                new Review("Klea D.", "Google", "14 dhj", 3, "Çmimi pak i lartë për një prerje të thjeshtë.", "")) : hotel ? List.of(
                new Review("Marco B.", "Booking.com", "20 dhj", 5, "Camera pulitissima e personale gentile. Colazione ottima, torneremo!", ""),
                new Review("Anna K.", "Google", "19 dhj", 4, "Great location by the sea. The room was quiet, but the Wi-Fi was slow in the evening.", ""),
                new Review("Dritan L.", "Google", "18 dhj", 5, "Shërbim shumë i mirë në recepsion. Dhoma e pastër dhe e ngrohtë.", "Faleminderit Dritan, ju presim përsëri!"),
                new Review("Paul M.", "Booking.com", "16 dhj", 3, "Nice hotel, but check-in took 30 minutes and the parking was full.", ""),
                new Review("Lea F.", "Booking.com", "14 dhj", 5, "Wunderschöne Suite mit Meerblick. Sehr empfehlenswert.", ""),
                new Review("Gent R.", "Google", "12 dhj", 2, "Ngrohja në dhomë nuk punonte mirë natën e parë.", "Na vjen keq, Gent. Sistemi u riparua të nesërmen."),
                new Review("Sofia R.", "Booking.com", "10 dhj", 4, "Bella vista, letti comodi. La colazione poteva essere più varia.", "")) : List.of(
                new Review("Ornela D.", "Google", "21 dhj", 5, d.type() == VenueType.CAFE_BAR ? "Kafeja më e mirë në qytet, shërbim i shpejtë." : "Peshku më i freskët në Durrës! Kamarierët shumë të sjellshëm.", ""),
                new Review("Klajdi M.", "Google", "20 dhj", 4, "Shumë e shijshme, por pritëm pak kur ishte plot.", ""),
                new Review("Sara L.", "Google", "18 dhj", 5, "Kishin opsione pa gluten dhe e kuptuan menjëherë kërkesën.", "Faleminderit Sara!"),
                new Review("Erion B.", "Google", "15 dhj", 3, "Ambient i bukur, muzika pak e lartë.", ""),
                new Review("Mira K.", "Google", "13 dhj", 5, "Vend i qetë dhe stafi shumë i sjellshëm.", "")));
        List<Platform> platforms = new ArrayList<>(hotel
                ? List.of(new Platform("Google", 4.6, "5", 312, true), new Platform("Booking.com", 8.9, "10", 540, true))
                : List.of(new Platform("Google", d.rating().score(), "5", 428, true), new Platform("Booking.com", 0, "10", 0, false)));

        VBox list = new VBox(12);
        String[] chip = {"Të gjitha"};
        int[] starFilter = {0};
        VBox distribution = new VBox(6);
        HBox platformRow = new HBox();
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            list.getChildren().clear();
            for (Review r : reviews) {
                boolean show = switch (chip[0]) {
                    case "Google", "Booking.com" -> r.source.equals(chip[0]);
                    case "Pa përgjigje" -> r.reply.isEmpty();
                    case "Të pakënaqur" -> r.stars <= 3;
                    default -> true;
                };
                if (starFilter[0] > 0 && r.stars != starFilter[0]) show = false;
                if (show) list.getChildren().add(reviewCard(r, render[0]));
            }
            if (list.getChildren().isEmpty()) list.getChildren().add(Kit.empty("Asnjë vlerësim", "Provo një filtër tjetër."));

            distribution.getChildren().clear();
            for (int s = 5; s >= 1; s--) {
                final int st = s;
                long n = reviews.stream().filter(r -> r.stars == st).count();
                VBox row = Kit.barRow(s + (s == 1 ? " yll" : " yje"), n, Math.max(1, reviews.size()), n + "", s >= 4 ? "fill-ok" : s == 3 ? "fill-warn" : "fill-danger");
                Button b = new Button(null, row);
                b.getStyleClass().add("bar-row");
                b.setMaxWidth(Double.MAX_VALUE);
                if (starFilter[0] == s) b.getStyleClass().add("bar-row-on");
                b.setOnAction(e -> { starFilter[0] = starFilter[0] == st ? 0 : st; render[0].run(); });
                distribution.getChildren().add(b);
            }
            platformRow.getChildren().setAll(platformCards(platforms, render[0]));
            HBox.setHgrow(platformRow.getChildren().get(0), Priority.ALWAYS);
        };
        render[0].run();

        long waiting = reviews.stream().filter(r -> r.reply.isEmpty()).count();
        List<String> chips = new ArrayList<>(List.of("Të gjitha", "Google"));
        if (hotel) chips.add("Booking.com");
        chips.addAll(List.of("Pa përgjigje", "Të pakënaqur"));
        HBox filter = Kit.chips(chips, c -> { chip[0] = c; render[0].run(); });

        Bars trend = new Bars(List.of("Korr", "Gush", "Sht", "Tet", "Nën", "Dhj"),
                List.of(new Bars.Series("Mesatarja", "bar-a", hotel ? List.of(4.4, 4.5, 4.6, 4.5, 4.7, 4.6) : List.of(4.3, 4.4, 4.4, 4.6, 4.5, 4.5))),
                3, 5, List.of("5", "4,5", "4", "3,5", "3"), v -> Kit.num(v) + " / 5", 5);
        VBox stars = card(12, Kit.head("Si ndahen yjet"), label("Kliko një rresht për t'i parë vetëm ato", "muted-small"), distribution);
        VBox listCard = card(16, Layouts.toolbar(filter, Kit.pill(waiting + " presin përgjigje", waiting > 0 ? Tone.WARN : Tone.OK)), list);
        VBox side = new VBox(16, stars, new ChartCard("Mesatarja çdo muaj", "Nga të gjitha platformat", trend));
        VBox view = new VBox(24, platformRow, new Columns(HomePage.STACK, new double[]{8, 4.4}, listCard, side));
        return PageSpec.of("Vlerësimet", view)
                .search("Kërko në vlerësime…", q -> {
                    list.getChildren().forEach(n -> { n.setVisible(Kit.matches(q, String.valueOf(n.getUserData()))); n.setManaged(n.isVisible()); });
                })
                .action("Sinkronizo tani", () -> Kit.toast(view, "Vlerësimet u përditësuan nga platformat e lidhura"));
    }

    private static Node platformCards(List<Platform> platforms, Runnable render) {
        List<Node> cards = new ArrayList<>();
        for (Platform p : platforms) {
            Node mark = com.hms.desktop.ui.Logos.app(p.name.startsWith("Google") ? "Google" : p.name, 44);
            VBox title = new VBox(2, label(p.name, "card-title"),
                    p.connected ? Kit.pill("E lidhur · sinkronizuar sot 08:00", Tone.OK) : Kit.pill("Nuk është lidhur", Tone.NEUTRAL));
            HBox head = new HBox(12, mark, title);
            head.setAlignment(Pos.CENTER_LEFT);
            VBox body = new VBox(14, head);
            if (p.connected) {
                Label score = label(Kit.num(p.score), "platform-score");
                HBox scoreRow = new HBox(6, score, label("/ " + p.scale, "muted"), hgrow(), label(Kit.num(p.count) + " vlerësime", "muted-small"));
                scoreRow.setAlignment(Pos.BASELINE_LEFT);
                body.getChildren().addAll(scoreRow, starRow(p.scale.equals("5") ? p.score : p.score / 2, 18));
            } else {
                Label hint = label("Lidhe llogarinë që vlerësimet të vijnë këtu vetë dhe t'u përgjigjesh nga Astro System.", "muted-small");
                hint.setWrapText(true);
                Button connect = Kit.button("Lidh " + p.name, Icon.LINK, "soft-button");
                connect.setOnAction(e -> Kit.toast(connect, "Lidhja me " + p.name + " bëhet kur të jetë gati backend-i"));
                body.getChildren().addAll(hint, connect);
            }
            body.getStyleClass().addAll("card", "platform-card");
            body.setMinWidth(0);
            cards.add(body);
        }
        HBox logos = new HBox(8, com.hms.desktop.ui.Logos.app("TripAdvisor", 30), com.hms.desktop.ui.Logos.app("Airbnb", 30),
                com.hms.desktop.ui.Logos.app("Expedia", 30));
        logos.setAlignment(Pos.CENTER);
        VBox add = new VBox(10, logos, label("Shto platformë", "card-title"),
                label("TripAdvisor, Airbnb, Expedia…", "muted-small"));
        add.setAlignment(Pos.CENTER);
        add.getStyleClass().addAll("card", "platform-add");
        add.setOnMouseClicked(e -> Kit.toast(add, "Platformat e tjera lidhen në hapin tjetër"));
        cards.add(add);
        double[] w = new double[cards.size()];
        java.util.Arrays.fill(w, 1);
        w[w.length - 1] = 0.7;
        return new Columns(760, w, cards.toArray(Node[]::new));
    }

    /** Five stars, filled up to {@code value} (half stars rounded). */
    static HBox starRow(double value, double size) {
        HBox h = new HBox(2);
        for (int i = 1; i <= 5; i++) {
            Node s = Icons.of(Icon.STAR, size);
            s.getStyleClass().add(value >= i - 0.25 ? "star-full" : "star-empty");
            h.getChildren().add(s);
        }
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static Node reviewCard(Review r, Runnable render) {
        boolean booking = r.source.equals("Booking.com");
        Node score = booking
                ? label(Kit.num(r.stars * 2.0) + " / 10", "booking-score")
                : starRow(r.stars, 16);
        HBox top = new HBox(10, Kit.avatar(r.name, 38), new VBox(2, label(r.name, "td-strong"),
                new HBox(6, MessagesPage.channelBadge(r.source), label(r.date, "muted-small"))), hgrow(), score);
        top.setAlignment(Pos.CENTER_LEFT);
        Label text = label(r.text, "review-text");
        text.setWrapText(true);
        VBox v = new VBox(12, top, text);
        if (r.stars <= 2) v.getChildren().add(1, Kit.pill("Kërkon vëmendje", Tone.DANGER));

        if (!r.reply.isEmpty()) {
            Label reply = label(r.reply, "review-reply-text");
            reply.setWrapText(true);
            Button edit = Kit.button("Ndrysho", Icon.EDIT, "mini-button");
            edit.setOnAction(e -> { r.reply = ""; render.run(); });
            HBox rh = new HBox(8, label("Përgjigjja jote", "muted-small"), hgrow(), edit);
            rh.setAlignment(Pos.CENTER_LEFT);
            VBox box = new VBox(6, rh, reply);
            box.getStyleClass().add("review-reply");
            v.getChildren().add(box);
        } else {
            TextArea area = new TextArea();
            area.setPromptText("Shkruaj përgjigjen…");
            area.setPrefRowCount(2);
            area.setWrapText(true);
            area.getStyleClass().add("reply-area");
            FlowPane templates = new FlowPane(6, 6);
            String first = r.name.split(" ")[0];
            for (String t : r.stars >= 4
                    ? List.of("Faleminderit " + first + "! Ju presim përsëri.", "Na gëzon që ju pëlqeu qëndrimi.")
                    : List.of("Na vjen keq, " + first + ". E kemi rregulluar.", "Faleminderit për mendimin, do përmirësohemi.")) {
                Button b = new Button(t);
                b.getStyleClass().add("quick-reply");
                b.setOnAction(e -> area.setText(t));
                templates.getChildren().add(b);
            }
            Button send = Kit.button("Publiko në " + r.source, Icon.SEND, "primary-button");
            send.disableProperty().bind(area.textProperty().isEmpty());
            send.setOnAction(e -> {
                Kit.toast(send, "Përgjigjja u ruajt. Publikimi në " + r.source + " vjen me backend-in");
                r.reply = area.getText().trim();
                render.run();
            });
            HBox foot = new HBox(send);
            foot.setAlignment(Pos.CENTER_RIGHT);
            v.getChildren().addAll(templates, area, foot);
        }
        v.getStyleClass().add("review");
        v.setUserData(r.name + " " + r.text + " " + r.source);
        return v;
    }
}
