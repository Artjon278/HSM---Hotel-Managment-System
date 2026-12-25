package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.kit.DataTable;
import com.hms.desktop.ui.kit.DataTable.Col;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import com.hms.desktop.ui.pages.HotelData.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.hms.desktop.ui.Ui.*;
import static com.hms.desktop.ui.pages.HotelData.TODAY;

/**
 * Rezervimet (hotel), read from the top: what happens today (who arrives, who is in, who leaves,
 * with the button for each), the coming week as charts, then every booking with the selected
 * one on the right, which stays in view while scrolling.
 */
final class ReservationsPage {

    private static final DateTimeFormatter DAY = RoomsPage.DAY;
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEE", Kit.SQ);

    private ReservationsPage() {}

    static PageSpec create(Consumer<Section> go) {
        HotelData h = HotelData.get();
        Layouts.Detail detail = new Layouts.Detail("Zgjidh një rezervim për ta parë.");
        List<Col<Stay>> cols = List.of(
                new Col<>("Mysafiri", 2.6, false, s -> Kit.withAvatar(s.guest, s.country + " · " + s.guests + (s.guests == 1 ? " person" : " persona"))),
                new Col<>("Dhoma", 1.0, false, s -> Kit.twoLine(s.room, s.code)),
                new Col<>("Datat", 1.5, false, s -> Kit.twoLine(DAY.format(s.from) + " – " + DAY.format(s.to), s.nights() + (s.nights() == 1 ? " natë" : " netë"))),
                new Col<>("Kanali", 1.3, false, s -> {
                    HBox c = new HBox(MessagesPage.channelBadge(s.channel));
                    c.setAlignment(Pos.CENTER_LEFT);
                    return c;
                }),
                Col.number("Shuma", 1.2, s -> Kit.lek(s.total)),
                new Col<>("Statusi", 1.3, false, s -> Kit.pill(s.state.label, s.state.tone)));
        DataTable<Stay> table = new DataTable<>(cols).emptyText("Asnjë rezervim");
        table.items(h.stays.stream().filter(s -> !s.to.isBefore(TODAY.minusDays(1))).toList());

        HBox today = new HBox();
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            table.refresh();
            paintToday(today, h, refresh[0]);
        };
        table.onSelect(s -> show(detail, s, go, refresh[0]));

        Predicate<Stay>[] chip = new Predicate[]{s -> true};
        String[] query = {""};
        Runnable apply = () -> table.filter(s -> chip[0].test(s) && Kit.matches(query[0], s.guest, s.room, s.code, s.channel));
        HBox chips = Kit.chips(List.of("Të gjitha", "Mbërrijnë sot", "Brenda", "Largohen sot", "Në pritje", "Të anuluara"), c -> {
            chip[0] = switch (c) {
                case "Mbërrijnë sot" -> Stay::arrivesToday;
                case "Brenda" -> s -> s.state == StayState.IN_HOUSE;
                case "Largohen sot" -> Stay::leavesToday;
                case "Në pritje" -> s -> s.state == StayState.PENDING;
                case "Të anuluara" -> s -> s.state == StayState.CANCELLED;
                default -> s -> true;
            };
            apply.run();
        });
        paintToday(today, h, refresh[0]);
        table.select(h.stays.stream().filter(Stay::arrivesToday).findFirst().orElse(table.first()));

        // a search right on the list: type a guest's name, a room or a booking code
        TextField find = new TextField();
        find.setPromptText("Kërko emrin e rezervimit…");
        find.getStyleClass().add("search-input");
        HBox.setHgrow(find, Priority.ALWAYS);
        Label found = label("", "muted-small");
        Button clear = new Button(null, com.hms.desktop.ui.Icons.of(Icon.CLOSE, 13));
        clear.getStyleClass().add("note-x");
        clear.visibleProperty().bind(find.textProperty().isNotEmpty());
        clear.setOnAction(e -> find.clear());
        HBox findBox = new HBox(8, com.hms.desktop.ui.Icons.of(Icon.SEARCH, 17), find, clear);
        findBox.getStyleClass().addAll("search", "list-search");
        findBox.setAlignment(Pos.CENTER_LEFT);
        findBox.setOnMouseClicked(e -> find.requestFocus());
        find.textProperty().addListener((o, a, q) -> {
            query[0] = q;
            apply.run();
            long n = h.stays.stream().filter(x -> !x.to.isBefore(TODAY.minusDays(1)))
                    .filter(x -> chip[0].test(x) && Kit.matches(q, x.guest, x.room, x.code, x.channel)).count();
            found.setText(q.isBlank() ? "" : n == 1 ? "1 rezervim" : n + " rezervime");
            if (!q.isBlank()) h.stays.stream().filter(x -> Kit.matches(q, x.guest, x.room, x.code)).findFirst().ifPresent(table::select);
        });
        // the list scrolls inside its card, so the search and filters stay right above it
        ScrollPane tableScroll = new ScrollPane(table);
        tableScroll.setFitToWidth(true);
        tableScroll.setPrefViewportHeight(560);
        tableScroll.getStyleClass().addAll("focus-scroll", "inner-scroll");
        VBox listCard = card(14, Kit.head("Lista e rezervimeve", found), findBox, Layouts.toolbar(chips), tableScroll);
        listCard.getStyleClass().addListener((javafx.collections.ListChangeListener<String>) c ->
                tableScroll.setPrefViewportHeight(listCard.getStyleClass().contains("in-focus") ? 620 : 560));
        VBox view = new VBox(24, HomePage.section("Sot"), today,
                HomePage.section("Java që vjen"), charts(h),
                new Columns(HomePage.STACK, new double[]{8, 4}, listCard, detail));
        return PageSpec.of("Rezervimet", view)
                .search("Kërko mysafir, dhomë, kod…", q -> { query[0] = q; apply.run(); })
                .action("Rezervim i ri", () -> newBooking(view, h, table, refresh[0]));
    }

    /** Three columns for today: arriving (green), in the house (yellow), leaving (red). */
    private static void paintToday(HBox box, HotelData h, Runnable refresh) {
        List<Stay> arriving = h.stays.stream().filter(Stay::arrivesToday).toList();
        List<Stay> inHouse = h.stays.stream().filter(s -> s.state == StayState.IN_HOUSE && !s.leavesToday()).toList();
        List<Stay> leaving = h.stays.stream().filter(Stay::leavesToday).toList();
        box.getChildren().setAll(new Columns(860, new double[]{1, 1, 1},
                todayCard("Mbërrijnë sot", "Do vijnë", arriving, "today-green", Icon.CHECK_IN, "Check-in", s -> h.checkIn(s), refresh),
                todayCard("Janë brenda", "Qëndrojnë", inHouse, "today-yellow", Icon.BED, null, null, refresh),
                todayCard("Largohen sot", "Do ikin", leaving, "today-red", Icon.CHECK_OUT, "Check-out", s -> h.checkOut(s), refresh)));
        HBox.setHgrow(box.getChildren().get(0), Priority.ALWAYS);
    }

    private static Node todayCard(String title, String sub, List<Stay> list, String tone, Icon icon,
                                  String action, Consumer<Stay> act, Runnable refresh) {
        Label count = Kit.countUp(label(String.valueOf(list.size()), "today-count"), "today:" + title);
        Label ic = new Label(null, com.hms.desktop.ui.Icons.of(icon, 22));
        ic.getStyleClass().add("today-icon");
        ic.setMinSize(44, 44);
        ic.setAlignment(Pos.CENTER);
        HBox head = new HBox(12, ic, new VBox(0, label(title, "card-title"), label(sub, "muted-small")), hgrow(), count);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox rows = new VBox(6);
        VBox card = card(14, head, rows);
        TextField find = new TextField();
        find.setPromptText("Kërko emrin…");
        find.getStyleClass().addAll("search-input");
        HBox findBox = new HBox(8, com.hms.desktop.ui.Icons.of(Icon.SEARCH, 16), find);
        findBox.getStyleClass().addAll("search", "list-search");
        findBox.setAlignment(Pos.CENTER_LEFT);
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            boolean big = card.getStyleClass().contains("in-focus");
            rows.getChildren().clear();
            if (big && list.size() > 4) rows.getChildren().add(findBox);
            List<Stay> pick = list.stream().filter(s -> !big || Kit.matches(find.getText(), s.guest, s.room, s.channel)).toList();
            int limit = big ? Integer.MAX_VALUE : 4;
            FlowPane grid = new FlowPane(8, 8);
            for (Stay s : pick.stream().limit(limit).toList()) {
                Label who = label(s.guest, "td-strong");
                who.setMinWidth(0);
                HBox ch = new HBox(MessagesPage.channelBadge(s.channel));
                VBox twoLine = new VBox(4, who, ch);
                twoLine.setMinWidth(0);
                HBox row = new HBox(10, label(s.room, "room-chip"), twoLine, hgrow());
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("today-row");
                if (action != null) {
                    Button b = Kit.button(action, null, "mini-button");
                    b.setOnAction(e -> {
                        Runnable undo = HotelData.get().snapshot(s);
                        Kit.toast(b, s.guest + (action.equals("Check-in") ? " hyri në dhomën " + s.room : " u largua"),
                                () -> { undo.run(); refresh.run(); });
                        act.accept(s);
                        if (big) com.hms.desktop.ui.Focus.close();
                        refresh.run();
                    });
                    row.getChildren().add(b);
                }
                if (big) { row.setPrefWidth(340); grid.getChildren().add(row); } else rows.getChildren().add(row);
            }
            if (big) rows.getChildren().add(grid);
            if (list.isEmpty()) rows.getChildren().add(label("Asnjë për sot", "muted"));
            if (big && pick.isEmpty() && !list.isEmpty()) rows.getChildren().add(label("Asnjë emër i tillë", "muted"));
            if (!big && list.size() > 4) {
                Button more = Kit.button("Shiko të gjitha " + list.size(), Icon.EXPAND, "more-button");
                more.setMaxWidth(Double.MAX_VALUE);
                more.setOnAction(e -> com.hms.desktop.ui.Focus.expand(card));
                rows.getChildren().add(more);
            }
        };
        find.textProperty().addListener((o, x, y) -> paint[0].run());
        card.getStyleClass().addListener((javafx.collections.ListChangeListener<String>) c -> paint[0].run());
        paint[0].run();
        card.getStyleClass().addAll("today-card", tone);
        return card;
    }

    /** Arrivals against departures for the next seven days, and how full the hotel will be. */
    private static Node charts(HotelData h) {
        List<String> days = new ArrayList<>();
        List<Double> in = new ArrayList<>(), out = new ArrayList<>(), occ = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = TODAY.plusDays(i);
            String w = i == 0 ? "Sot" : WEEKDAY.format(d);
            days.add(w.substring(0, 1).toUpperCase(Kit.SQ) + w.substring(1));
            in.add((double) h.arrivalsOn(d));
            out.add((double) h.departuresOn(d));
            occ.add(Math.round(100.0 * h.occupiedOn(d) / h.rooms.size()) * 1.0);
        }
        double max = Math.max(4, Math.ceil(java.util.stream.Stream.concat(in.stream(), out.stream()).mapToDouble(Double::doubleValue).max().orElse(4) / 4) * 4);
        Bars moves = new Bars(days, List.of(new Bars.Series("Mbërritje", "bar-ok", in), new Bars.Series("Largime", "bar-danger", out)),
                0, max, List.of(fmt(max), fmt(max * 3 / 4), fmt(max / 2), fmt(max / 4), "0"), v -> fmt(v), 0);
        HBox legend = moves.legend();
        Bars full = new Bars(days, List.of(new Bars.Series("Të zëna", "bar-a", occ)), 0, 100,
                List.of("100%", "75%", "50%", "25%", "0"), v -> fmt(v) + "%", 0);
        return new Columns(HomePage.STACK, new double[]{1, 1},
                new ChartCard("Kush vjen e kush ikën", "7 ditët e ardhshme", legend, moves),
                new ChartCard("Sa plot do jetë hoteli", "Dhomat e zëna çdo natë", full));
    }

    private static String fmt(double v) {
        return String.valueOf((int) Math.round(v));
    }

    static void show(Layouts.Detail detail, Stay s, Consumer<Section> go, Runnable refresh) {
        HotelData h = HotelData.get();
        HBox top = new HBox(10, label(s.code, "detail-title"), hgrow(), Kit.pill(s.state.label, s.state.tone));
        top.setAlignment(Pos.CENTER_LEFT);
        List<Node> nodes = new ArrayList<>(List.of(top, RoomsPage.guestBlock(s), Kit.kv("Dhoma", s.room)));
        h.room(s.room).ifPresent(r -> nodes.add(Kit.kv("Lloji", r.kind + " · " + Kit.lek(r.price) + " nata")));

        VBox actions = new VBox(8);
        Runnable after = () -> { refresh.run(); show(detail, s, go, refresh); };
        switch (s.state) {
            case PENDING -> {
                actions.getChildren().add(RoomsPage.wide(Kit.button("Konfirmo", Icon.CHECK, "primary-button"), b -> {
                    s.state = StayState.CONFIRMED;
                    Kit.toast(b, "Rezervimi " + s.code + " u konfirmua", () -> { s.state = StayState.PENDING; after.run(); });
                    after.run();
                }));
                actions.getChildren().add(cancelButton(s, h, after));
            }
            case CONFIRMED -> {
                if (s.from.equals(TODAY)) {
                    actions.getChildren().add(RoomsPage.wide(Kit.button("Bëj check-in", Icon.CHECK_IN, "primary-button"), b -> {
                        Runnable undo = h.snapshot(s);
                        Kit.toast(b, s.guest + " hyri në dhomën " + s.room, () -> { undo.run(); after.run(); });
                        h.checkIn(s);
                        after.run();
                    }));
                } else {
                    nodes.add(RoomsPage.statusLine(Icon.CALENDAR, "Mbërrin më " + DAY.format(s.from)));
                }
                actions.getChildren().add(cancelButton(s, h, after));
            }
            case IN_HOUSE -> {
                actions.getChildren().add(RoomsPage.wide(Kit.button("Bëj check-out", Icon.CHECK_OUT, "primary-button"), b -> {
                    Runnable undo = h.snapshot(s);
                    Kit.toast(b, s.guest + " u largua. Dhoma " + s.room + " shkoi te Pastrimi", () -> { undo.run(); after.run(); });
                    h.checkOut(s);
                    after.run();
                }));
                actions.getChildren().add(RoomsPage.wide(Kit.button("Shkruaji mysafirit", Icon.MESSAGES, "soft-button"), b -> go.accept(Section.MESSAGES)));
            }
            case LEFT -> nodes.add(RoomsPage.statusLine(Icon.CHECK_OUT, "U largua më " + DAY.format(s.to)));
            case CANCELLED -> nodes.add(RoomsPage.statusLine(Icon.CLOSE, "Ky rezervim është anuluar"));
        }
        actions.getChildren().add(RoomsPage.wide(Kit.button("Shih në kalendar", Icon.CALENDAR, "soft-button"), b -> go.accept(Section.CALENDAR)));
        nodes.add(vgrow());
        nodes.add(actions);
        detail.show(nodes.toArray(Node[]::new));
    }

    private static Button cancelButton(Stay s, HotelData h, Runnable after) {
        return RoomsPage.wide(Kit.button("Anulo rezervimin", null, "ghost-danger"), b -> {
            if (!Kit.confirm(b, "Anulo rezervimin", s.guest + " · " + s.code + ", " + s.nights() + " netë në dhomën " + s.room
                    + ".\nMysafiri njoftohet dhe dhoma lirohet. Kjo nuk zhbëhet.", "Anulo, kthe " + Kit.lek(s.total))) return;
            Kit.toast(b, "Rezervimi i " + s.guest + " u anulua");
            h.cancel(s);
            after.run();
        });
    }

    /** A short form: guest, room (only free ones), arrival and nights. */
    private static void newBooking(Node owner, HotelData h, DataTable<Stay> table, Runnable refresh) {
        TextField name = new TextField();
        name.setPromptText("Emri dhe mbiemri");
        ComboBox<String> room = new ComboBox<>();
        h.rooms.stream().filter(r -> r.state == RoomState.FREE).forEach(r -> room.getItems().add(r.number + " · " + r.kind));
        room.getSelectionModel().selectFirst();
        DatePicker from = new DatePicker(TODAY);
        Spinner<Integer> nights = new Spinner<>(1, 30, 2);
        nights.setEditable(true);
        ComboBox<String> channel = new ComboBox<>();
        channel.getItems().addAll("Direkt", "Telefon", "Booking.com", "Airbnb", "Expedia");
        channel.getSelectionModel().selectFirst();
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.add(Kit.field("Mysafiri", name), 0, 0, 2, 1);
        g.add(Kit.field("Dhoma", room), 0, 1);
        g.add(Kit.field("Kanali", channel), 1, 1);
        g.add(Kit.field("Mbërrin", from), 0, 2);
        g.add(Kit.field("Netë", nights), 1, 2);
        if (!Kit.ask(owner, "Rezervim i ri", "Rezervim i ri", g, "Ruaj rezervimin")) return;
        if (name.getText().isBlank() || room.getValue() == null || from.getValue() == null) {
            Kit.toast(owner, "Plotëso emrin, dhomën dhe datën");
            return;
        }
        Room r = h.room(room.getValue().split(" ")[0]).orElseThrow();
        Stay s = new Stay("R-" + (5000 + h.stays.size()), name.getText().trim(), "Shqipëri", r.number, from.getValue(),
                from.getValue().plusDays(nights.getValue()), Math.min(2, r.beds), channel.getValue(),
                r.price * nights.getValue(), StayState.CONFIRMED, "", "");
        h.stays.add(0, s);
        if (s.from.equals(TODAY)) r.state = RoomState.RESERVED;
        table.items(h.stays.stream().filter(x -> !x.to.isBefore(TODAY.minusDays(1))).toList());
        refresh.run();
        table.select(s);
        Kit.toast(owner, "Rezervimi për " + s.guest + " u ruajt");
    }
}
