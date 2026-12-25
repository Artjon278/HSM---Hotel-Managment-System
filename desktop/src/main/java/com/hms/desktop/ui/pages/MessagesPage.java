package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.hms.desktop.ui.Ui.*;

/**
 * Mesazhet in three parts: the conversations (filter by platform, unread or done), the open
 * chat with ready answers, and who the guest is with their booking. Sending adds the message;
 * the guest "types" and answers a moment later, so the flow can be tried.
 */
final class MessagesPage {

    private MessagesPage() {}

    /** {@code mine} is true for messages the hotel sent; {@code day} starts a new day group. */
    record Msg(boolean mine, String text, String time, String day) {}

    static final class Thread {
        final String name, channel, room, dates, country, lang;
        final List<Msg> msgs;
        final String autoReply;
        int unread;
        boolean done, starred;
        Thread(String name, String channel, String room, String dates, String country, String lang, int unread,
               String autoReply, List<Msg> msgs) {
            this.name = name; this.channel = channel; this.room = room; this.dates = dates; this.country = country;
            this.lang = lang; this.unread = unread; this.autoReply = autoReply; this.msgs = new ArrayList<>(msgs);
        }
        Msg last() { return msgs.get(msgs.size() - 1); }
    }

    private static final String TODAY = "Sot", YESTERDAY = "Dje";

    private static List<Thread> sample() {
        return new ArrayList<>(List.of(
                new Thread("Sofia Müller", "Airbnb", "Suita 401", "23 – 27 dhj", "Gjermani", "Anglisht", 2,
                        "Perfect, thank you so much! See you tomorrow.", List.of(
                        new Msg(false, "Hello! We land in Tirana at 15:40. Is a late check-in after 19:00 possible?", "09:12", TODAY),
                        new Msg(true, "Hello Sofia, of course. Reception is open 24 hours.", "09:20", TODAY),
                        new Msg(false, "Great. Can you also arrange a transfer from the airport?", "09:41", TODAY),
                        new Msg(false, "We are 3 people with 2 big suitcases.", "09:42", TODAY))),
                new Thread("Arben Krasniqi", "WhatsApp", "Dhoma 105", "22 – 23 dhj", "Kosovë", "Shqip", 1,
                        "Faleminderit, shihemi në mbrëmje!", List.of(
                        new Msg(false, "Përshëndetje, a mund ta konfirmoni rezervimin për sonte?", "08:55", TODAY))),
                new Thread("Grupi Teknoplus", "Email", "6 dhoma", "24 – 26 dhj", "Shqipëri", "Shqip", 3,
                        "E morëm ofertën, do ju kthejmë përgjigje sot.", List.of(
                        new Msg(false, "Na duhet salla e konferencave B për 24 dhjetor, ora 10:00 – 16:00.", "17:10", YESTERDAY),
                        new Msg(false, "A përfshihet kafja dhe dreka për 12 persona?", "17:12", YESTERDAY),
                        new Msg(false, "Ju lutem na dërgoni ofertën përfundimtare.", "07:30", TODAY))),
                new Thread("Marco Bianchi", "Booking.com", "Dhoma 311", "22 – 24 dhj", "Itali", "Italisht", 0,
                        "Grazie mille!", List.of(
                        new Msg(false, "Buongiorno, is parking available at the hotel?", "18:02", YESTERDAY),
                        new Msg(true, "Yes, free private parking right next to the entrance.", "18:10", YESTERDAY),
                        new Msg(false, "Perfetto, grazie!", "18:11", YESTERDAY))),
                new Thread("Anna Kowalska", "Expedia", "Dhoma 302", "21 – 24 dhj", "Poloni", "Anglisht", 1,
                        "Thank you, that was quick!", List.of(
                        new Msg(false, "Could we get an extra pillow and towels, please?", "10:05", TODAY))),
                new Thread("Elira Hoxha", "Direkt", "Dhoma 204", "22 – 25 dhj", "Shqipëri", "Shqip", 0,
                        "Shumë mirë, faleminderit!", List.of(
                        new Msg(true, "Mirë se vini! Dhoma juaj do të jetë gati në ora 14:00.", "11:30", "E hënë"),
                        new Msg(false, "Faleminderit shumë!", "11:42", "E hënë")))));
    }

    /** Ready answers in the guest's language; the Albanian line shows under each one. */
    private static final List<String> QUICK = List.of(
            "Mirë se vini! Dhoma do jetë gati në 14:00.",
            "Recepsioni është hapur 24 orë.",
            "Parkimi është falas për mysafirët.",
            "Mëngjesi shërbehet 07:00 – 10:30.",
            "Po e rregullojmë menjëherë.");
    private static final java.util.Map<String, List<String>> QUICK_IN = java.util.Map.of(
            "Anglisht", List.of("Welcome! Your room will be ready at 14:00.", "Reception is open 24 hours.",
                    "Parking is free for guests.", "Breakfast is served 07:00 – 10:30.", "We are fixing it right away."),
            "Italisht", List.of("Benvenuti! La camera sarà pronta alle 14:00.", "La reception è aperta 24 ore su 24.",
                    "Il parcheggio è gratuito per gli ospiti.", "La colazione è servita dalle 07:00 alle 10:30.", "Lo sistemiamo subito."));

    private static com.hms.desktop.model.Setup setup() {
        var b = com.hms.desktop.data.Workspace.get().currentProperty().get();
        return b == null ? null : com.hms.desktop.data.Workspace.get().setup(b);
    }

    private static List<String> ownReplies() {
        var s = setup();
        if (s == null) return null;
        List<String> l = s.replies.stream().filter(x -> !x.isBlank()).toList();
        return l.isEmpty() ? null : l;
    }

    /** "Klientët të gjejnë te": the channels the owner gave in the setup step. */
    private static Node channels() {
        var s = setup();
        if (s == null || s.channels.stream().allMatch(c -> c.value().isBlank())) return null;
        FlowPane chips = new FlowPane(10, 8);
        for (var c : s.channels) {
            if (c.value().isBlank()) continue;
            HBox chip = new HBox(8, label(c.name(), "legend-name"), label(c.value(), "channel-value"));
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("channel-chip");
            chips.getChildren().add(chip);
        }
        HBox row = new HBox(16, label("Klientët të gjejnë te", "card-title"), chips);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(chips, javafx.scene.layout.Priority.ALWAYS);
        VBox card = card(0, row);
        card.getStyleClass().add("channels-card");
        return card;
    }

    static PageSpec create(Consumer<Section> go) {
        List<Thread> threads = sample();
        VBox list = new VBox(4);
        VBox chat = new VBox(12);
        chat.getStyleClass().addAll("card", "chat");
        chat.setMinWidth(0);
        VBox guest = new VBox(14);
        guest.getStyleClass().addAll("card", "detail");
        guest.setMinWidth(0);
        Thread[] open = {threads.get(0)};
        String[] filter = {"Të gjitha"};
        String[] query = {""};
        Runnable[] renderList = new Runnable[1];
        Consumer<Thread>[] openThread = new Consumer[1];

        renderList[0] = () -> {
            list.getChildren().clear();
            for (Thread t : threads) {
                boolean ok = switch (filter[0]) {
                    case "Pa lexuar" -> t.unread > 0;
                    case "Me yll" -> t.starred;
                    case "Të zgjidhura" -> t.done;
                    default -> !t.done;
                };
                if (!ok || !Kit.matches(query[0], t.name, t.room, t.channel)) continue;
                list.getChildren().add(convRow(t, t == open[0], () -> openThread[0].accept(t)));
            }
            if (list.getChildren().isEmpty()) list.getChildren().add(Kit.empty("Asnjë bisedë", "Provo një filtër tjetër."));
        };
        openThread[0] = t -> {
            open[0] = t;
            t.unread = 0;
            renderList[0].run();
            renderChat(chat, t, threads, renderList[0], openThread[0]);
            renderGuest(guest, t, go);
        };

        ToggleGroup tabs = new ToggleGroup();
        javafx.scene.layout.FlowPane tabRow = new javafx.scene.layout.FlowPane(4, 4);
        for (String f : List.of("Të gjitha", "Pa lexuar", "Me yll", "Të zgjidhura")) {
            ToggleButton b = new ToggleButton(f);
            b.getStyleClass().add("tab");
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setToggleGroup(tabs);
            b.setSelected(f.equals(filter[0]));
            b.setOnAction(e -> { if (!b.isSelected()) b.setSelected(true); filter[0] = f; renderList[0].run(); });
            tabRow.getChildren().add(b);
        }
        long unread = threads.stream().filter(t -> t.unread > 0).count();
        ScrollPane listScroll = new ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.getStyleClass().add("page-scroll");
        listScroll.setPrefViewportHeight(520);
        VBox left = card(12, Kit.head("Bisedat", Kit.pill(unread + (unread == 1 ? " bisedë e re" : " biseda të reja"), Tone.ACCENT)), tabRow, listScroll);
        openThread[0].accept(threads.get(0));

        Node stats = Kit.stats(
                Kit.stat("Pa lexuar", String.valueOf(threads.stream().mapToInt(t -> t.unread).sum()), "Mesazhe të reja", Tone.ACCENT),
                Kit.stat("Koha e përgjigjes", "12 min", "Mesatarja e sotme", Tone.OK),
                Kit.stat("Nga platformat", "4", "Booking, Airbnb, Expedia, WhatsApp", Tone.INFO));
        VBox view = new VBox(24, stats);
        Node ch = channels();
        if (ch != null) view.getChildren().add(ch);
        view.getChildren().add(new Columns(1100, new double[]{4.4, 5.6, 3.4}, left, chat, guest));
        return PageSpec.of("Mesazhet", view)
                .search("Kërko mysafir, dhomë…", q -> { query[0] = q; renderList[0].run(); })
                .action("Mesazh i ri", () -> Kit.toast(view, "Zgjidh një mysafir nga Rezervimet për t'i shkruar"));
    }

    static Label channelBadge(String channel) {
        String cls = switch (channel) {
            case "Booking.com" -> "ch-blue";
            case "Airbnb" -> "ch-red";
            case "WhatsApp" -> "ch-green";
            case "Expedia" -> "ch-amber";
            case "Google" -> "ch-blue";
            default -> "ch-grey";
        };
        Label l = label(channel, "channel", cls);
        l.setMinWidth(Label.USE_PREF_SIZE);
        return l;
    }

    private static Node convRow(Thread t, boolean selected, Runnable onClick) {
        Label name = label(t.name, "conv-name");
        name.setMinWidth(0);
        Label time = label(t.last().day().equals(TODAY) ? t.last().time() : t.last().day(), "muted-small");
        time.setMinWidth(Label.USE_PREF_SIZE);
        HBox top = new HBox(6, name, hgrow(), time);
        top.setAlignment(Pos.CENTER_LEFT);
        Label preview = label((t.last().mine() ? "Ti: " : "") + t.last().text(), "conv-preview");
        preview.setMinWidth(0);
        HBox bottom = new HBox(6, channelBadge(t.channel), preview, hgrow());
        bottom.setAlignment(Pos.CENTER_LEFT);
        if (t.starred) bottom.getChildren().add(Icons.of(Icon.STAR, 14));
        if (t.unread > 0) {
            Label b = label(String.valueOf(t.unread), "badge");
            b.setMinSize(20, 20);
            b.setAlignment(Pos.CENTER);
            bottom.getChildren().add(b);
        }
        VBox text = new VBox(4, top, bottom);
        HBox.setHgrow(text, Priority.ALWAYS);
        text.setMinWidth(0);
        StackPane av = new StackPane(Kit.avatar(t.name, 40));
        if (t.unread > 0) {
            Region dot = new Region();
            dot.getStyleClass().add("online-dot");
            dot.setMaxSize(10, 10);
            StackPane.setAlignment(dot, Pos.TOP_RIGHT);
            av.getChildren().add(dot);
        }
        HBox row = new HBox(10, av, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("conv");
        if (selected) row.getStyleClass().add("conv-selected");
        if (t.unread > 0) row.getStyleClass().add("conv-unread");
        row.setOnMouseClicked(e -> onClick.run());
        return row;
    }

    private static void renderChat(VBox chat, Thread t, List<Thread> all, Runnable renderList, Consumer<Thread> reopen) {
        Button star = Kit.button(null, Icon.STAR, "white-button");
        star.getStyleClass().addAll("icon-button", t.starred ? "star-on" : "star-off");
        star.setAccessibleText(t.starred ? "Hiq yllin" : "Shëno me yll");
        star.setTooltip(new Tooltip(t.starred ? "Hiq yllin" : "Shëno me yll"));
        star.setOnAction(e -> { t.starred = !t.starred; reopen.accept(t); });
        Button done = Kit.button(t.done ? "Rihap" : "E zgjidhur", Icon.CHECK, "soft-button");
        done.setOnAction(e -> {
            t.done = !t.done;
            Kit.toast(done, t.done ? "Biseda me " + t.name + " u shënua e zgjidhur" : "Biseda u rihap");
            reopen.accept(t);
        });
        HBox head = new HBox(12, Kit.avatar(t.name, 44),
                new VBox(2, label(t.name, "card-title"), new HBox(6, channelBadge(t.channel), label(t.room + " · " + t.dates, "muted-small"))),
                hgrow(), star, done);
        head.setAlignment(Pos.CENTER_LEFT);

        VBox bubbles = new VBox(8);
        bubbles.getStyleClass().add("bubbles");
        String day = null;
        for (Msg m : t.msgs) {
            if (!m.day().equals(day)) {
                day = m.day();
                Label sep = label(day, "day-sep");
                HBox s = new HBox(sep);
                s.setAlignment(Pos.CENTER);
                bubbles.getChildren().add(s);
            }
            bubbles.getChildren().add(bubble(m));
        }
        ScrollPane scroll = new ScrollPane(bubbles);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("chat-scroll");
        scroll.setPrefViewportHeight(360);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        Platform.runLater(() -> scroll.setVvalue(1));

        TextField input = new TextField();
        input.setPromptText("Shkruaj një mesazh për " + t.name.split(" ")[0] + "…");
        input.getStyleClass().add("chat-input");
        HBox.setHgrow(input, Priority.ALWAYS);
        Button send = Kit.button("Dërgo", Icon.SEND, "primary-button");
        Runnable doSend = () -> {
            String text = input.getText().trim();
            if (text.isEmpty()) return;
            String now = LocalTime.now().withSecond(0).withNano(0).toString();
            t.msgs.add(new Msg(true, text, now, TODAY));
            t.done = false;
            if (!bubbles.getChildren().isEmpty() && !TODAY.equals(t.msgs.size() > 1 ? t.msgs.get(t.msgs.size() - 2).day() : "")) {
                Label sep = label(TODAY, "day-sep");
                HBox s = new HBox(sep);
                s.setAlignment(Pos.CENTER);
                bubbles.getChildren().add(s);
            }
            bubbles.getChildren().add(bubble(t.last()));
            input.clear();
            renderList.run();
            Platform.runLater(() -> scroll.setVvalue(1));

            // the guest "types" and answers, once per conversation
            if (t.msgs.stream().noneMatch(m -> m.text().equals(t.autoReply))) {
                Label typing = label(t.name.split(" ")[0] + " po shkruan…", "typing");
                bubbles.getChildren().add(typing);
                Platform.runLater(() -> scroll.setVvalue(1));
                PauseTransition p = new PauseTransition(Duration.seconds(1.8));
                p.setOnFinished(e -> {
                    bubbles.getChildren().remove(typing);
                    t.msgs.add(new Msg(false, t.autoReply, LocalTime.now().withSecond(0).withNano(0).toString(), TODAY));
                    bubbles.getChildren().add(bubble(t.last()));
                    renderList.run();
                    Platform.runLater(() -> scroll.setVvalue(1));
                });
                p.play();
            }
        };
        send.setOnAction(e -> doSend.run());
        input.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) doSend.run(); });
        send.disableProperty().bind(input.textProperty().isEmpty());

        FlowPane quick = new FlowPane(6, 6);
        List<String> own = ownReplies();
        // the owner's own replies (from the setup step) replace the examples; they are in their words, not translated
        List<String> inLang = own != null ? own : QUICK_IN.getOrDefault(t.lang, QUICK);
        for (int qi = 0; qi < inLang.size(); qi++) {
            String q = inLang.get(qi);
            Button b = new Button(q);
            b.getStyleClass().add("quick-reply");
            if (own == null && inLang != QUICK) {
                Tooltip tip = new Tooltip("Shqip: " + QUICK.get(qi));
                tip.setShowDelay(javafx.util.Duration.millis(200));
                b.setTooltip(tip);
            }
            b.setOnAction(e -> { input.setText(q); input.requestFocus(); input.end(); });
            quick.getChildren().add(b);
        }
        HBox composer = new HBox(8, input, send);
        composer.setAlignment(Pos.CENTER_LEFT);
        chat.getChildren().setAll(head, new Separator(), scroll, new VBox(6, label(own != null || inLang == QUICK ? "Përgjigje të gatshme" : "Përgjigje të gatshme në " + t.lang.toLowerCase(Kit.SQ) + " · kalo miun për shqipen", "muted-small"), quick), composer);
        Platform.runLater(input::requestFocus);
    }

    private static Node bubble(Msg m) {
        Label text = label(m.text(), "bubble-text");
        text.setWrapText(true);
        Label time = label(m.time() + (m.mine() ? " · u dërgua" : ""), "bubble-time");
        VBox b = new VBox(4, text, time);
        b.getStyleClass().addAll("bubble", m.mine() ? "bubble-mine" : "bubble-theirs");
        b.setMaxWidth(420);
        HBox row = new HBox(b);
        row.setAlignment(m.mine() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private static void renderGuest(VBox box, Thread t, Consumer<Section> go) {
        VBox who = new VBox(8, Kit.avatar(t.name, 64), label(t.name, "detail-title"), channelBadge(t.channel));
        who.setAlignment(Pos.CENTER);
        VBox facts = new VBox(8, Kit.kv("Rezervimi", t.room), Kit.kv("Datat", t.dates), Kit.kv("Vendi", t.country), Kit.kv("Gjuha", t.lang),
                Kit.kv("Mesazhe", String.valueOf(t.msgs.size())));
        Button res = RoomsPage.wide(Kit.button("Hap rezervimin", Icon.RESERVATIONS, "soft-button"), b -> go.accept(Section.RESERVATIONS));
        Button room = RoomsPage.wide(Kit.button("Shih dhomën", Icon.ROOMS, "soft-button"), b -> go.accept(Section.ROOMS));
        Button call = RoomsPage.wide(Kit.button("Telefono", Icon.PHONE, "soft-button"), b -> Kit.toast(b, "Thirrja nis nga telefoni i recepsionit"));
        box.getChildren().setAll(who, new Separator(), label("Për mysafirin", "group-title"), facts, vgrow(), res, room, call);
    }
}
