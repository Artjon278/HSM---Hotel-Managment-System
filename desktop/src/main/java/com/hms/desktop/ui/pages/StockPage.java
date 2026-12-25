package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.charts.DonutChart;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import com.hms.desktop.ui.kit.Picture;
import com.hms.desktop.ui.kit.Picture.Tint;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;

import java.util.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * Stoku: how much stock is worth by category (click a slice to show only that category), what is
 * running out, and every item as a card with its picture, level and +/- buttons. Clicking a card
 * shows its week of use; "Porosit" puts it on the order list on the right.
 */
public final class StockPage {

    private StockPage() {}

    static final class Item {
        final String name, category, unit;
        final Icon icon;
        final Tint tint;
        final long unitPrice;
        final int min, max;
        final List<Integer> week;
        int qty;
        Image photo;
        Item(String category, String name, Icon icon, Tint tint, int qty, int min, int max, String unit, long unitPrice, List<Integer> week) {
            this.category = category; this.name = name; this.icon = icon; this.tint = tint; this.qty = qty;
            this.min = min; this.max = max; this.unit = unit; this.unitPrice = unitPrice; this.week = week;
        }
        double level() { return Math.min(1, qty / (double) max); }
        boolean low() { return qty <= min; }
        Tone tone() { return qty == 0 ? Tone.DANGER : low() ? Tone.WARN : Tone.OK; }
        String state() { return qty == 0 ? "Mbaroi" : low() ? "Po mbaron" : "Mjafton"; }
    }

    private static List<Integer> w(int... v) {
        return Arrays.stream(v).boxed().toList();
    }

    /** Names the setup form offers as quick picks: name, category, unit. Names only, no amounts. */
    public static List<String[]> suggestions(VenueType type) {
        return sample(type).stream().map(i -> new String[]{i.name, i.category, i.unit}).toList();
    }

    static List<Item> sample(VenueType type) {
        return new ArrayList<>(switch (type) {
            case HOTEL -> List.of(
                    new Item("Tekstile", "Peshqirë banje", Icon.TOWEL, Tint.BLUE, 140, 80, 300, "copë", 900, w(40, 38, 42, 45, 50, 62, 58)),
                    new Item("Tekstile", "Çarçafë dyshe", Icon.TOWEL, Tint.BLUE, 64, 60, 180, "copë", 2_400, w(18, 20, 19, 22, 24, 30, 28)),
                    new Item("Higjienë", "Shampo 30 ml", Icon.SOAP, Tint.GREEN, 36, 120, 600, "copë", 60, w(52, 55, 50, 58, 60, 72, 70)),
                    new Item("Higjienë", "Sapun 20 g", Icon.SOAP, Tint.GREEN, 410, 120, 600, "copë", 45, w(48, 50, 47, 55, 58, 66, 61)),
                    new Item("Higjienë", "Letër higjienike", Icon.BOX, Tint.GREY, 220, 100, 500, "rrotull", 70, w(30, 32, 31, 35, 36, 44, 40)),
                    new Item("Pastrim", "Detergjent dyshemeje", Icon.SPRAY, Tint.VIOLET, 6, 8, 30, "bidon", 1_100, w(2, 1, 2, 2, 1, 3, 2)),
                    new Item("Pastrim", "Spraj xhamash", Icon.SPRAY, Tint.VIOLET, 14, 6, 24, "shishe", 480, w(1, 2, 1, 1, 2, 2, 1)),
                    new Item("Minibar", "Ujë 0,5 L", Icon.GLASS, Tint.BLUE, 260, 120, 480, "shishe", 40, w(28, 30, 26, 34, 38, 46, 42)),
                    new Item("Minibar", "Birrë 0,33 L", Icon.BEER, Tint.AMBER, 0, 48, 240, "kanaçe", 110, w(10, 12, 9, 14, 16, 22, 19)),
                    new Item("Minibar", "Verë e kuqe", Icon.WINE, Tint.RED, 22, 12, 60, "shishe", 900, w(2, 3, 1, 3, 4, 6, 5)),
                    new Item("Mëngjesi", "Kafe në kokrra", Icon.COFFEE, Tint.AMBER, 9, 6, 30, "kg", 2_200, w(2, 2, 2, 3, 3, 4, 3)),
                    new Item("Mëngjesi", "Qumësht", Icon.MILK, Tint.GREY, 38, 24, 90, "litër", 130, w(12, 13, 12, 14, 15, 18, 17)));
            case RESTAURANT -> List.of(
                    new Item("Peshk", "Levrek i freskët", Icon.FISH, Tint.BLUE, 14, 10, 40, "kg", 1_600, w(6, 8, 5, 9, 11, 14, 12)),
                    new Item("Peshk", "Karkaleca", Icon.FISH, Tint.RED, 4, 5, 20, "kg", 2_400, w(2, 3, 2, 3, 4, 5, 4)),
                    new Item("Mish", "Mish qengji", Icon.MEAT, Tint.RED, 18, 8, 30, "kg", 1_400, w(3, 4, 3, 4, 5, 7, 6)),
                    new Item("Mish", "Fileto viçi", Icon.MEAT, Tint.RED, 9, 6, 25, "kg", 2_100, w(2, 3, 2, 3, 4, 6, 5)),
                    new Item("Perime", "Domate", Icon.APPLE, Tint.RED, 26, 15, 60, "kg", 120, w(8, 9, 8, 10, 12, 15, 13)),
                    new Item("Perime", "Sallatë jeshile", Icon.LEAF, Tint.GREEN, 6, 8, 30, "kokë", 90, w(5, 6, 5, 7, 8, 10, 9)),
                    new Item("Perime", "Patate", Icon.APPLE, Tint.AMBER, 80, 30, 150, "kg", 70, w(14, 15, 13, 16, 18, 24, 21)),
                    new Item("Bulmet", "Djathë i bardhë", Icon.CHEESE, Tint.AMBER, 12, 6, 30, "kg", 900, w(2, 2, 2, 3, 3, 4, 4)),
                    new Item("Bulmet", "Kos", Icon.MILK, Tint.GREY, 20, 10, 40, "kg", 220, w(3, 3, 3, 4, 4, 6, 5)),
                    new Item("Furra", "Bukë e shtëpisë", Icon.BREAD, Tint.AMBER, 40, 30, 120, "copë", 60, w(30, 32, 28, 34, 38, 46, 42)),
                    new Item("Pije", "Verë e kuqe e shtëpisë", Icon.WINE, Tint.VIOLET, 0, 10, 50, "litër", 500, w(4, 5, 4, 6, 7, 9, 8)),
                    new Item("Pije", "Ujë mineral", Icon.GLASS, Tint.BLUE, 140, 60, 300, "shishe", 40, w(20, 22, 21, 24, 26, 34, 30)));
            case SERVICE -> List.of(
                    new Item("Flokët", "Shampo profesionale", Icon.SOAP, Tint.GREEN, 12, 6, 30, "shishe", 900, w(1, 2, 1, 2, 2, 3, 2)),
                    new Item("Flokët", "Xhel flokësh", Icon.SOAP, Tint.BLUE, 4, 5, 20, "kuti", 700, w(1, 1, 1, 1, 2, 2, 1)),
                    new Item("Rroja", "Brisqe njëpërdorimshe", Icon.BOX, Tint.GREY, 150, 100, 500, "copë", 25, w(20, 22, 21, 24, 26, 30, 28)),
                    new Item("Rroja", "Shkumë rroje", Icon.SPRAY, Tint.BLUE, 9, 4, 20, "shishe", 450, w(1, 1, 1, 1, 1, 2, 1)),
                    new Item("Higjienë", "Peshqirë të vegjël", Icon.TOWEL, Tint.BLUE, 40, 30, 80, "copë", 300, w(12, 13, 12, 14, 15, 18, 16)),
                    new Item("Higjienë", "Dezinfektues veglash", Icon.SPRAY, Tint.GREEN, 0, 2, 10, "litër", 800, w(0, 1, 0, 1, 0, 1, 1)));
            case CAFE_BAR -> List.of(
                    new Item("Kafe", "Kafe espresso", Icon.COFFEE, Tint.AMBER, 7, 5, 25, "kg", 2_400, w(2, 2, 2, 3, 3, 4, 3)),
                    new Item("Kafe", "Kafe turke", Icon.COFFEE, Tint.AMBER, 3, 2, 10, "kg", 1_800, w(1, 1, 1, 1, 1, 2, 1)),
                    new Item("Bulmet", "Qumësht", Icon.MILK, Tint.GREY, 14, 20, 80, "litër", 130, w(10, 11, 10, 12, 13, 16, 15)),
                    new Item("Pije", "Birrë Korça 0,33", Icon.BEER, Tint.AMBER, 96, 48, 240, "shishe", 100, w(14, 16, 12, 18, 22, 34, 30)),
                    new Item("Pije", "Ujë 0,5 L", Icon.GLASS, Tint.BLUE, 180, 60, 300, "shishe", 30, w(24, 26, 22, 28, 30, 38, 34)),
                    new Item("Pije", "Lëng portokalli", Icon.APPLE, Tint.AMBER, 0, 12, 60, "litër", 260, w(3, 4, 3, 4, 5, 7, 6)),
                    new Item("Pije", "Çaj mali", Icon.LEAF, Tint.GREEN, 4, 2, 10, "kg", 900, w(1, 1, 1, 1, 1, 1, 1)),
                    new Item("Ëmbëlsira", "Kruasan", Icon.BREAD, Tint.AMBER, 18, 20, 60, "copë", 70, w(18, 20, 17, 21, 24, 30, 28)),
                    new Item("Ëmbëlsira", "Trileçe", Icon.CAKE, Tint.VIOLET, 10, 6, 24, "porcion", 180, w(4, 5, 4, 5, 6, 8, 7)),
                    new Item("Të tjera", "Gota letre", Icon.BOX, Tint.GREY, 400, 200, 1000, "copë", 8, w(40, 42, 38, 46, 50, 62, 58)),
                    new Item("Të tjera", "Sheqer në qese", Icon.BOX, Tint.GREY, 900, 300, 2000, "qese", 3, w(110, 120, 100, 130, 140, 170, 160)));
        });
    }

    /** The owner's own stock from the setup step, when they entered some; otherwise the examples. */
    private static List<Item> items(VenueType type) {
        var b = com.hms.desktop.data.Workspace.get().currentProperty().get();
        var set = b == null ? null : com.hms.desktop.data.Workspace.get().setup(b);
        if (set == null || set.stock.isEmpty()) return sample(type);
        List<Item> known = sample(type);
        List<Item> out = new java.util.ArrayList<>();
        for (var x : set.stock) {
            Item like = known.stream().filter(k -> k.name.equalsIgnoreCase(x.name())).findFirst().orElse(null);
            int min = Math.max(0, x.min());
            // max only sets how full the bar looks: twice the larger of what is there and the minimum
            int max = Math.max(1, Math.max(x.qty(), min) * 2);
            out.add(new Item(x.category() == null || x.category().isBlank() ? "Të tjera" : x.category(), x.name(),
                    like != null ? like.icon : Icon.BOX, like != null ? like.tint : Tint.GREY, x.qty(), min, max, x.unit(),
                    Math.max(0, x.price()), List.of(0, 0, 0, 0, 0, 0, 0)));
        }
        return out;
    }

    static PageSpec create(VenueType type) {
        List<Item> items = items(type);
        Map<Item, Integer> order = new LinkedHashMap<>();
        List<String> cats = items.stream().map(i -> i.category).distinct().toList();
        String[] cat = {null};
        String[] query = {""};
        boolean[] onlyLow = {false};
        Item[] focus = {items.stream().filter(Item::low).findFirst().orElse(items.get(0))};

        TilePane grid = new TilePane(12, 12);
        Kit.fillTiles(grid, 210);
        grid.setTileAlignment(Pos.TOP_LEFT);
        Layouts.Detail cart = new Layouts.Detail("");
        StackPane usage = new StackPane();
        VBox lowList = new VBox(8);
        HBox stats = new HBox();
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            grid.getChildren().clear();
            for (Item it : items) {
                if (cat[0] != null && !it.category.equals(cat[0])) continue;
                if (onlyLow[0] && !it.low()) continue;
                if (!Kit.matches(query[0], it.name, it.category)) continue;
                grid.getChildren().add(itemCard(it, it == focus[0], order, () -> { focus[0] = it; render[0].run(); }, render[0]));
            }
            if (grid.getChildren().isEmpty()) grid.getChildren().add(Kit.empty("Asnjë artikull", "Provo një filtër tjetër."));

            // the week of use for the item in focus
            Item f = focus[0];
            List<Double> used = f.week.stream().map(Integer::doubleValue).toList();
            double max = Math.max(3, Math.ceil(used.stream().mapToDouble(Double::doubleValue).max().orElse(3) * 1.15 / 3) * 3);
            if (used.stream().allMatch(v -> v == 0)) {
                usage.getChildren().setAll(card(14, Kit.head("Përdorimi i javës: " + f.name),
                        Kit.empty("Ende pa përdorim", "Shëno sasitë që dalin çdo ditë.")));
            } else
            usage.getChildren().setAll(new ChartCard("Përdorimi i javës: " + f.name, "Sa " + f.unit + " dolën çdo ditë",
                    new Bars(List.of("Hën", "Mar", "Mër", "Enj", "Pre", "Sht", "Die"),
                            List.of(new Bars.Series("Të përdorura", "bar-a", used)), 0, max,
                            List.of(n(max), n(max * 2 / 3), n(max / 3), "0"), v -> n(v) + " " + f.unit, 6)));

            lowList.getChildren().clear();
            items.stream().filter(Item::low).sorted(Comparator.comparingDouble(Item::level)).limit(5).forEach(it -> {
                Button add = Kit.button(order.containsKey(it) ? "Në listë" : "Porosit", null, "mini-button");
                add.setDisable(order.containsKey(it));
                add.setOnAction(e -> { order.put(it, it.max - it.qty); render[0].run(); });
                HBox row = new HBox(10, pic(it, 36), Kit.twoLine(it.name, it.qty + " " + it.unit + " · min " + it.min), hgrow(), add);
                row.setAlignment(Pos.CENTER_LEFT);
                lowList.getChildren().add(row);
            });
            if (lowList.getChildren().isEmpty()) lowList.getChildren().add(label("Gjithçka mjafton.", "muted"));

            long value = items.stream().mapToLong(i -> i.qty * i.unitPrice).sum();
            long low = items.stream().filter(Item::low).count();
            stats.getChildren().setAll(Kit.stats(
                    Kit.stat("Vlera e stokut", Kit.lek(value), items.size() + " artikuj"
                            + (items.stream().anyMatch(i -> i.unitPrice == 0) ? " · " + items.stream().filter(i -> i.unitPrice == 0).count() + " pa çmim" : ""), Tone.ACCENT),
                    Kit.stat("Po mbarojnë", String.valueOf(low), "Nën sasinë minimale", low > 0 ? Tone.WARN : Tone.OK),
                    Kit.stat("Kanë mbaruar", String.valueOf(items.stream().filter(i -> i.qty == 0).count()), "Porositi sot", Tone.DANGER),
                    Kit.stat("Lista e porosisë", String.valueOf(order.size()), order.isEmpty() ? "Bosh" : Kit.lek(orderTotal(order)), Tone.INFO)));
            HBox.setHgrow(stats.getChildren().get(0), Priority.ALWAYS);
            paintCart(cart, order, render[0]);
        };

        // value by category: a ring whose slices filter the cards
        List<Double> byCat = cats.stream().map(c -> (double) items.stream().filter(i -> i.category.equals(c)).mapToLong(i -> i.qty * i.unitPrice).sum()).toList();
        long worth = byCat.stream().mapToLong(Double::longValue).sum();
        DonutChart ring = new DonutChart(cats, byCat, Kit.num(Math.round(worth / 1000.0)) + " mijë", "lekë", 168);
        HBox catChips = Kit.chips(concat("Të gjitha", cats), c -> { cat[0] = c.equals("Të gjitha") ? null : c; ring.pick(cat[0] == null ? -1 : cats.indexOf(cat[0])); render[0].run(); });
        ring.onPick(i -> {
            cat[0] = i < 0 ? null : cats.get(i);
            selectChip(catChips, cat[0] == null ? "Të gjitha" : cat[0]);
            render[0].run();
        });
        VBox legend = new VBox(8);
        long total = byCat.stream().mapToLong(Double::longValue).sum();
        for (int i = 0; i < cats.size(); i++) {
            Region sw = new Region();
            sw.getStyleClass().addAll("swatch", "slice-" + Math.min(i, 5));
            HBox row = new HBox(8, sw, label(cats.get(i), "legend-name"), hgrow(), label(Math.round(100.0 * byCat.get(i) / Math.max(1, total)) + "%", "legend-pct"));
            row.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(row);
        }
        HBox.setHgrow(legend, Priority.ALWAYS);
        HBox ringBody = new HBox(18, ring, legend);
        ringBody.setAlignment(Pos.CENTER_LEFT);
        VBox valueCard = worth == 0
                ? card(14, Kit.head("Vlera sipas kategorisë"), Kit.empty("Pa çmime ende", "Shto çmimin e artikujve për të parë vlerën e stokut."))
                : card(14, Kit.head("Vlera sipas kategorisë"), label("Kliko një pjesë për të parë vetëm atë", "muted-small"), ringBody);
        VBox lowCard = card(14, Kit.head("Po mbarojnë"), lowList);

        render[0].run();
        CheckBox lowOnly = new CheckBox("Vetëm ato që po mbarojnë");
        lowOnly.setMinWidth(Region.USE_PREF_SIZE);
        lowOnly.setOnAction(e -> { onlyLow[0] = lowOnly.isSelected(); render[0].run(); });
        VBox gridCard = card(16, Layouts.toolbar(catChips, lowOnly), grid);
        VBox view = new VBox(24, stats,
                new Columns(HomePage.STACK, new double[]{4.2, 4.4, 3.6}, valueCard, usage, lowCard),
                new Columns(HomePage.STACK, new double[]{8.4, 3.6}, gridCard, cart));
        return PageSpec.of("Stoku", view)
                .search("Kërko artikull…", q -> { query[0] = q; render[0].run(); })
                .action("Artikull i ri", () -> newItem(view, items, cats, render[0]));
    }

    private static List<String> concat(String first, List<String> rest) {
        List<String> l = new ArrayList<>(List.of(first));
        l.addAll(rest);
        return l;
    }

    private static void selectChip(HBox chips, String text) {
        chips.getChildren().forEach(n -> { if (n instanceof ToggleButton b) b.setSelected(b.getText().equals(text)); });
    }

    private static String n(double v) {
        return Kit.num(Math.round(v));
    }

    static StackPane pic(Item it, double size) {
        return it.photo != null ? Picture.photo(it.photo, size, size) : Picture.of(it.icon, it.tint, size, size);
    }

    private static Node itemCard(Item it, boolean focused, Map<Item, Integer> order, Runnable onFocus, Runnable render) {
        StackPane photo = it.photo != null ? Picture.photo(it.photo, 64, 64) : Picture.of(it.icon, it.tint, 64, 64);
        Button addPhoto = Kit.button(null, Icon.CAMERA, "photo-button");
        addPhoto.setAccessibleText("Shto foto për " + it.name);
        addPhoto.setTooltip(new Tooltip("Shto foton tënde"));
        addPhoto.setOnAction(e -> Picture.choose(addPhoto).ifPresent(img -> { it.photo = img; render.run(); }));
        StackPane picBox = new StackPane(photo, addPhoto);
        StackPane.setAlignment(addPhoto, Pos.BOTTOM_RIGHT);
        picBox.setMaxSize(70, 70);
        picBox.setMinSize(70, 70);

        Label name = label(it.name, "td-strong");
        name.setWrapText(true);
        VBox head = new VBox(4, name, label(it.category, "muted-small"), Kit.pill(it.state(), it.tone()));
        HBox top = new HBox(12, picBox, head);
        top.setAlignment(Pos.TOP_LEFT);

        Region fill = new Region();
        fill.getStyleClass().addAll("hbar-fill", it.qty == 0 ? "fill-danger" : it.low() ? "fill-warn" : "fill-ok");
        StackPane track = new StackPane(fill);
        track.getStyleClass().add("hbar-track");
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.02, it.level())));
        Region minMark = new Region();
        minMark.getStyleClass().add("min-mark");
        minMark.setMaxWidth(2);
        StackPane.setAlignment(minMark, Pos.CENTER_LEFT);
        minMark.translateXProperty().bind(track.widthProperty().multiply(it.min / (double) it.max));
        track.getChildren().add(minMark);

        Button minus = Kit.button(null, Icon.MINUS, "qty-button");
        minus.setAccessibleText("Një më pak");
        minus.setOnAction(e -> { if (it.qty > 0) it.qty--; render.run(); });
        Button plus = Kit.button(null, Icon.PLUS, "qty-button");
        plus.setAccessibleText("Një më shumë");
        plus.setOnAction(e -> { it.qty++; render.run(); });
        Label qty = label(Kit.num(it.qty) + " " + it.unit, "qty-big");
        HBox amount = new HBox(8, minus, qty, plus, hgrow());
        amount.setAlignment(Pos.CENTER_LEFT);

        Button orderBtn = Kit.button(order.containsKey(it) ? "Në listë · " + order.get(it) : "Porosit", order.containsKey(it) ? Icon.CHECK : Icon.PLUS,
                order.containsKey(it) ? "soft-button" : "white-button");
        orderBtn.setMaxWidth(Double.MAX_VALUE);
        orderBtn.setOnAction(e -> {
            if (order.containsKey(it)) order.remove(it); else order.put(it, Math.max(1, it.max - it.qty));
            render.run();
        });

        VBox v = new VBox(12, top, new VBox(6, track, new HBox(label("min " + it.min, "muted-small"), hgrow(), label("max " + it.max, "muted-small"))), amount, orderBtn);
        v.getStyleClass().add("stock-card");
        if (focused) v.getStyleClass().add("stock-card-on");
        v.setOnMouseClicked(e -> { if (!(e.getTarget() instanceof javafx.scene.control.ButtonBase)) onFocus.run(); });
        return v;
    }

    private static long orderTotal(Map<Item, Integer> order) {
        return order.entrySet().stream().mapToLong(e -> e.getKey().unitPrice * e.getValue()).sum();
    }

    private static void paintCart(Layouts.Detail cart, Map<Item, Integer> order, Runnable render) {
        List<Node> nodes = new ArrayList<>(List.of(Kit.head("Lista e porosisë", label(order.size() + " artikuj", "pill"))));
        if (order.isEmpty()) {
            nodes.add(Kit.empty("Lista është bosh", "Kliko \"Porosit\" në një artikull."));
        }
        for (var e : order.entrySet()) {
            Item it = e.getKey();
            Spinner<Integer> q = new Spinner<>(1, 9999, e.getValue());
            q.setEditable(true);
            q.setPrefWidth(92);
            q.valueProperty().addListener((o, a, b) -> { order.put(it, b); render.run(); });
            Button rm = Kit.button(null, Icon.CLOSE, "qty-button");
            rm.setAccessibleText("Hiq nga lista");
            rm.setOnAction(x -> { order.remove(it); render.run(); });
            HBox row = new HBox(10, pic(it, 34), Kit.twoLine(it.name, it.unit + " · " + Kit.lek(it.unitPrice)), hgrow(), q, rm);
            row.setAlignment(Pos.CENTER_LEFT);
            nodes.add(row);
        }
        HBox total = new HBox(label("Totali", "muted"), hgrow(), label(Kit.lek(orderTotal(order)), "bill-total"));
        total.getStyleClass().add("bill-total-row");
        total.setAlignment(Pos.CENTER_LEFT);
        Button send = RoomsPage.wide(Kit.button("Dërgo te furnitori", Icon.SEND, "primary-button"), b -> {
            if (order.isEmpty()) { Kit.toast(b, "Shto të paktën një artikull"); return; }
            Kit.toast(b, "Porosia me " + order.size() + " artikuj u dërgua");
            order.forEach((it, qn) -> it.qty += qn);
            order.clear();
            render.run();
        });
        send.setDisable(order.isEmpty());
        nodes.add(vgrow());
        nodes.add(total);
        nodes.add(send);
        cart.show(nodes.toArray(Node[]::new));
    }

    private static void newItem(Node owner, List<Item> items, List<String> cats, Runnable render) {
        TextField name = new TextField();
        name.setPromptText("p.sh. Peshqirë duarsh");
        ComboBox<String> cat = new ComboBox<>();
        cat.getItems().addAll(cats);
        cat.setEditable(true);
        cat.getSelectionModel().selectFirst();
        TextField qty = new TextField("10");
        TextField min = new TextField("5");
        TextField unit = new TextField("copë");
        TextField price = new TextField();
        price.setPromptText("Çmimi për njësi, në lekë");
        Image[] photo = {null};
        Button choose = Kit.button("Zgjidh foto", Icon.CAMERA, "soft-button");
        choose.setOnAction(e -> Picture.choose(choose).ifPresent(img -> { photo[0] = img; choose.setText("Foto u zgjodh"); }));
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.add(Kit.field("Emri", name), 0, 0, 2, 1);
        g.add(Kit.field("Kategoria", cat), 0, 1);
        g.add(Kit.field("Njësia", unit), 1, 1);
        g.add(Kit.field("Sasia tani", qty), 0, 2);
        g.add(Kit.field("Sasia minimale", min), 1, 2);
        g.add(Kit.field("Çmimi", price), 0, 3);
        g.add(Kit.field("Foto (s'është e detyrueshme)", choose), 1, 3);
        if (!Kit.ask(owner, "Artikull i ri", "Shto artikull në stok", g, "Shto")) return;
        long q = Kit.parseLek(qty.getText()), m = Kit.parseLek(min.getText()), p = Math.max(0, Kit.parseLek(price.getText()));
        if (name.getText().isBlank() || q < 0 || m < 0) { Kit.toast(owner, "Plotëso emrin dhe sasitë me numra"); return; }
        Item it = new Item(cat.getValue() == null || cat.getValue().isBlank() ? "Të tjera" : cat.getValue(), name.getText().trim(), Icon.BOX, Tint.VIOLET,
                (int) q, (int) m, (int) Math.max(q, m * 3), unit.getText().isBlank() ? "copë" : unit.getText().trim(), p, w(0, 0, 0, 0, 0, 0, 0));
        it.photo = photo[0];
        items.add(0, it);
        Kit.toast(owner, it.name + " u shtua në stok");
        render.run();
    }
}
