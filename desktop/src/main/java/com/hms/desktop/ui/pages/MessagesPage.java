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

    /** An app whose messages can be gathered here; {@code how} is what the owner types to link it. */
    record App(String name, String letter, String tint, String how, String prompt) {}

    static final List<App> APPS = List.of(
            new App("WhatsApp", "W", "ch-green", "Numri i telefonit", "+355 6X XXX XXXX"),
            new App("Instagram", "I", "ch-red", "Llogaria", "@emri_i_biznesit"),
            new App("Messenger", "M", "ch-blue", "Faqja në Facebook", "Emri i faqes"),
            new App("Viber", "V", "ch-violet", "Numri i telefonit", "+355 6X XXX XXXX"),
            new App("Telegram", "T", "ch-blue", "Llogaria", "@emri_i_biznesit"),
            new App("Email", "@", "ch-grey", "Adresa e email-it", "info@biznesi.al"),
            new App("SMS", "S", "ch-grey", "Numri i telefonit", "+355 6X XXX XXXX"),
            new App("Booking.com", "B", "ch-blue", "ID e pronës", "p.sh. 1234567"),
            new App("Airbnb", "A", "ch-red", "Llogaria e pritësit", "Email-i i llogarisë"),
            new App("Expedia", "E", "ch-amber", "ID e pronës", "p.sh. 7654321"));

    /** Linked apps and the account each was linked with ("" when it came with the sample chats). Kept while the app runs. */
    private static java.util.LinkedHashMap<String, String> linked;

    private static java.util.LinkedHashMap<String, String> linked(List<Thread> threads) {
        if (linked == null) {
            linked = new java.util.LinkedHashMap<>();
            for (App a : APPS)
                if (threads.stream().anyMatch(t -> t.channel.equals(a.name()))) linked.put(a.name(), "");
        }
        return linked;
    }

    /** "Direkt" are chats from the business's own page; they need no app. */
    private static boolean shown(Thread t) { return t.channel.equals("Direkt") || linked.containsKey(t.channel); }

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
        String[] app = {null};
        linked(threads);
        String[] query = {""};
        Runnable[] renderList = new Runnable[1];
        Consumer<Thread>[] openThread = new Consumer[1];
        Runnable[] afterOpen = {() -> { }};

        renderList[0] = () -> {
            list.getChildren().clear();
            for (Thread t : threads) {
                boolean ok = switch (filter[0]) {
                    case "Pa lexuar" -> t.unread > 0;
                    case "Me yll" -> t.starred;
                    case "Të zgjidhura" -> t.done;
                    default -> !t.done;
                };
                if (!shown(t) || app[0] != null && !t.channel.equals(app[0])) continue;
                if (!ok || !Kit.matches(query[0], t.name, t.room, t.channel)) continue;
                list.getChildren().add(convRow(t, t == open[0], () -> openThread[0].accept(t)));
            }
            if (list.getChildren().isEmpty()) list.getChildren().add(app[0] != null
                    ? Kit.empty("Asnjë bisedë nga " + app[0], "Mesazhet e reja nga " + app[0] + " do të dalin këtu.")
                    : Kit.empty("Asnjë bisedë", "Provo një filtër tjetër."));
        };
        openThread[0] = t -> {
            open[0] = t;
            t.unread = 0;
            renderList[0].run();
            renderChat(chat, t, threads, renderList[0], openThread[0]);
            renderGuest(guest, t, go);
            afterOpen[0].run();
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
        long unread = threads.stream().filter(t -> t.unread > 0 && shown(t)).count();
        ScrollPane listScroll = new ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.getStyleClass().add("page-scroll");
        listScroll.setPrefViewportHeight(520);
        VBox left = card(12, Kit.head("Bisedat", Kit.pill(unread + (unread == 1 ? " bisedë e re" : " biseda të reja"), Tone.ACCENT)), tabRow, listScroll);
        openThread[0].accept(threads.get(0));

        StackPane statsBox = new StackPane();
        VBox appsCard = card(14);
        appsCard.getStyleClass().add("apps-card");
        Runnable[] renderApps = new Runnable[1];
        renderApps[0] = () -> {
            statsBox.getChildren().setAll(stats(threads));
            appsCard.getChildren().setAll(appsCard(threads, app, () -> { renderList[0].run(); renderApps[0].run(); }, appsCard));
        };
        renderApps[0].run();
        afterOpen[0] = renderApps[0];

        VBox view = new VBox(24, statsBox, appsCard);
        Node ch = channels();
        if (ch != null) view.getChildren().add(ch);
        view.getChildren().add(new Columns(1100, new double[]{4.4, 5.6, 3.4}, left, chat, guest));
        if (Boolean.getBoolean("hms.appconnect"))   // check runs only
            javafx.application.Platform.runLater(() -> connect(view, APPS.get(1)));
        if (Boolean.getBoolean("hms.appmanage"))
            javafx.application.Platform.runLater(() -> manage(view, threads, renderApps[0]));
        if (System.getProperty("hms.apppick") != null) { app[0] = System.getProperty("hms.apppick"); renderList[0].run(); renderApps[0].run(); }
        return PageSpec.of("Mesazhet", view)
                .search("Kërko mysafir, dhomë…", q -> { query[0] = q; renderList[0].run(); })
                .action("Mesazh i ri", () -> Kit.toast(view, "Zgjidh një mysafir nga Rezervimet për t'i shkruar"));
    }

    private static Node stats(List<Thread> threads) {
        List<String> on = new ArrayList<>(linked.keySet());
        String names = on.isEmpty() ? "Asnjë aplikacion i lidhur" : on.size() <= 4 ? String.join(", ", on)
                : String.join(", ", on.subList(0, 3)) + " dhe " + (on.size() - 3) + " të tjera";
        int unread = threads.stream().filter(MessagesPage::shown).mapToInt(t -> t.unread).sum();
        return Kit.stats(
                Kit.stat("Pa lexuar", String.valueOf(unread), "Mesazhe të reja", Tone.ACCENT),
                Kit.stat("Koha e përgjigjes", "12 min", "Mesatarja e sotme", Tone.OK),
                Kit.stat("Aplikacione të lidhura", String.valueOf(on.size()), names, Tone.INFO));
    }

    /** "Aplikacionet": every app in one row; a linked one filters the chats, the others open "Lidh". */
    private static List<Node> appsCard(List<Thread> threads, String[] app, Runnable changed, Node owner) {
        Button manage = Kit.button("Menaxho", Icon.EDIT, "white-button");
        manage.setOnAction(e -> manage(owner, threads, changed));
        Label count = Kit.pill(linked.size() + " të lidhura", Tone.ACCENT);
        HBox head = Kit.head("Aplikacionet", count, hgrow(), manage);
        Label sub = label(app[0] == null
                ? "Të gjitha mesazhet vijnë këtu, në një vend. Kliko një aplikacion për të parë vetëm bisedat e tij."
                : "Po shfaqen vetëm bisedat nga " + app[0] + ". Kliko sërish për t'i parë të gjitha.", "muted-small");
        sub.setWrapText(true);

        List<Node> tileList = new ArrayList<>();
        for (App a : APPS) {
            boolean on = linked.containsKey(a.name());
            int unread = threads.stream().filter(t -> t.channel.equals(a.name())).mapToInt(t -> t.unread).sum();
            long chats = threads.stream().filter(t -> t.channel.equals(a.name())).count();
            Node mono = com.hms.desktop.ui.Logos.app(a.name(), 38);
            Label state = label(!on ? "Lidh" : unread > 0 ? unread + " të reja" : chats > 0 ? chats + (chats == 1 ? " bisedë" : " biseda") : "E lidhur",
                    on ? (unread > 0 ? "app-state-new" : "app-state") : "app-state-link");
            VBox text = new VBox(2, label(a.name(), "app-name"), state);
            HBox tile = new HBox(10, mono, text);
            if (!on) tile.getChildren().add(Icons.of(Icon.PLUS, 15));
            tile.setAlignment(Pos.CENTER_LEFT);
            tile.getStyleClass().add("app-tile");
            if (!on) tile.getStyleClass().add("app-tile-off");
            if (a.name().equals(app[0])) tile.getStyleClass().add("app-tile-picked");
            tile.setFocusTraversable(true);
            tile.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
            tile.setAccessibleText(on ? "Shfaq vetëm " + a.name() : "Lidh " + a.name());
            Runnable act = () -> {
                if (on) { app[0] = a.name().equals(app[0]) ? null : a.name(); changed.run(); }
                else if (connect(owner, a)) {
                    Kit.toast(owner, a.name() + " u lidh: mesazhet e tij do të vijnë këtu");
                    changed.run();
                }
            };
            tile.setOnMouseClicked(e -> act.run());
            tile.setOnKeyPressed(e -> { if (e.getCode() == javafx.scene.input.KeyCode.ENTER || e.getCode() == javafx.scene.input.KeyCode.SPACE) act.run(); });
            tile.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(text, Priority.ALWAYS);
            tileList.add(tile);
        }
        GridPane tiles = new GridPane();
        tiles.setHgap(10);
        tiles.setVgap(10);
        tiles.setMaxWidth(Double.MAX_VALUE);
        int[] cols = {0};
        Runnable lay = () -> {
            int n = Math.max(2, Math.min(5, (int) ((tiles.getWidth() + 10) / 190)));
            if (n == cols[0]) return;
            cols[0] = n;
            tiles.getChildren().clear();
            tiles.getColumnConstraints().clear();
            for (int c = 0; c < n; c++) {
                ColumnConstraints cc = new ColumnConstraints();
                cc.setPercentWidth(100.0 / n);
                cc.setFillWidth(true);
                tiles.getColumnConstraints().add(cc);
            }
            for (int i = 0; i < tileList.size(); i++) tiles.add(tileList.get(i), i % n, i / n);
        };
        tiles.widthProperty().addListener((o, w0, w1) -> lay.run());
        lay.run();
        return List.of(head, sub, tiles);
    }

    /** "Lidh WhatsApp": the account to link; true when linked. */
    private static boolean connect(Node owner, App a) {
        TextField acc = new TextField();
        acc.setPromptText(a.prompt());
        var set = setup();
        if (set != null) for (var c : set.channels) {
            boolean same = c.name().equalsIgnoreCase(a.name()) || a.name().equals("SMS") && c.name().equals("Telefon");
            if (same && !c.value().isBlank()) acc.setText(c.value());
        }
        Label what = label("Mesazhet nga " + a.name() + " do të vijnë te Mesazhet, bashkë me të gjitha të tjerat. Përgjigjesh nga këtu dhe klienti e merr te " + a.name() + ".", "muted");
        what.setWrapText(true);
        what.setPrefWidth(420);
        what.setMinHeight(Region.USE_PREF_SIZE);
        VBox form = new VBox(16, what, Kit.field(a.how(), acc));
        form.setPrefWidth(440);
        form.setPadding(new javafx.geometry.Insets(2, 6, 2, 6));
        javafx.application.Platform.runLater(acc::requestFocus);
        var valid = javafx.beans.binding.Bindings.createBooleanBinding(() -> !acc.getText().isBlank(), acc.textProperty());
        if (!Kit.ask(owner, "Lidh " + a.name(), "Lidh " + a.name(), form, "Lidh", valid)) return false;
        linked.put(a.name(), acc.getText().strip());
        return true;
    }

    /** "Menaxho": every app with its account, to link or unlink. */
    private static void manage(Node owner, List<Thread> threads, Runnable changed) {
        VBox rows = new VBox(8);
        Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            rows.getChildren().clear();
            for (App a : APPS) {
                boolean on = linked.containsKey(a.name());
                Node mono = com.hms.desktop.ui.Logos.app(a.name(), 34);
                String acc = linked.getOrDefault(a.name(), "");
                VBox text = new VBox(2, label(a.name(), "app-name"),
                        label(on ? (acc.isBlank() ? "E lidhur" : "E lidhur · " + acc) : "Nuk është e lidhur", on ? "app-state" : "muted-small"));
                Button b = Kit.button(on ? "Shkëput" : "Lidh", on ? Icon.CLOSE : Icon.PLUS, on ? "white-button" : "soft-button");
                b.setOnAction(e -> {
                    if (on) linked.remove(a.name());
                    else connect(owner, a);
                    fill[0].run();
                });
                HBox row = new HBox(12, mono, text, hgrow(), b);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("app-row");
                rows.getChildren().add(row);
            }
        };
        fill[0].run();
        ScrollPane sc = new ScrollPane(rows);
        sc.setFitToWidth(true);
        sc.setPrefViewportHeight(420);
        sc.getStyleClass().add("kind-scroll");
        sc.setPrefWidth(480);
        java.util.LinkedHashMap<String, String> before = new java.util.LinkedHashMap<>(linked);
        if (!Kit.ask(owner, "Aplikacionet", "Aplikacionet e lidhura", sc, "Ruaj")) { linked.clear(); linked.putAll(before); }
        changed.run();
    }

    static Label channelBadge(String channel) {
        String cls = switch (channel) {
            case "Booking.com" -> "ch-blue";
            case "Airbnb" -> "ch-red";
            case "WhatsApp" -> "ch-green";
            case "Expedia" -> "ch-amber";
            case "Instagram" -> "ch-red";
            case "Messenger", "Telegram" -> "ch-blue";
            case "Viber" -> "ch-violet";
            case "Google" -> "ch-blue";
            default -> "ch-grey";
        };
        Label l = label(channel, "channel", cls);
        l.setGraphic(com.hms.desktop.ui.Logos.app(channel, 15));
        l.setGraphicTextGap(5);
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
