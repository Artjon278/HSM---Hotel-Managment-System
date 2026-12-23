package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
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
 * Menuja: dishes and drinks as cards with a picture (the owner's photo, or a drawn one), price,
 * and a switch for "in sale / sold out"; the best sellers on top, click one to find it.
 * Arka: tap products into a bill and take payment.
 */
final class MenuPages {

    private MenuPages() {}

    static final class Dish {
        String name, desc;
        final String category;
        final Icon icon;
        final Tint tint;
        long price;
        boolean available;
        final int soldToday;
        Image photo;
        Dish(String category, String name, String desc, long price, Icon icon, Tint tint, int soldToday, boolean available) {
            this.category = category; this.name = name; this.desc = desc; this.price = price; this.icon = icon;
            this.tint = tint; this.soldToday = soldToday; this.available = available;
        }
    }

    private static final Map<VenueType, List<Dish>> MENUS = new EnumMap<>(VenueType.class);

    static List<Dish> menu(VenueType type) {
        return MENUS.computeIfAbsent(type, t -> new ArrayList<>(t == VenueType.CAFE_BAR ? List.of(
                new Dish("Kafe", "Espresso", "E fortë, me kokrra të pjekura në vend", 100, Icon.COFFEE, Tint.AMBER, 148, true),
                new Dish("Kafe", "Makiato", "Espresso me pak qumësht të shkumëzuar", 120, Icon.COFFEE, Tint.AMBER, 96, true),
                new Dish("Kafe", "Kapuçino", "", 180, Icon.COFFEE, Tint.AMBER, 41, true),
                new Dish("Kafe", "Frapé", "Me qumësht dhe akull", 250, Icon.GLASS, Tint.BLUE, 22, true),
                new Dish("Kafe", "Kafe turke", "", 100, Icon.COFFEE, Tint.AMBER, 18, true),
                new Dish("Pije", "Çaj mali", "", 120, Icon.LEAF, Tint.GREEN, 15, true),
                new Dish("Pije", "Lëng portokalli", "I shtrydhur", 250, Icon.APPLE, Tint.AMBER, 0, false),
                new Dish("Pije", "Ujë 0,5 L", "", 80, Icon.GLASS, Tint.BLUE, 37, true),
                new Dish("Pije", "Birrë Korça", "0,33 L", 220, Icon.BEER, Tint.AMBER, 29, true),
                new Dish("Ëmbëlsira", "Kruasan", "Me çokollatë", 150, Icon.BREAD, Tint.AMBER, 24, true),
                new Dish("Ëmbëlsira", "Trileçe", "", 300, Icon.CAKE, Tint.VIOLET, 12, true),
                new Dish("Ushqim", "Sanduiç", "Proshutë, djathë", 350, Icon.BREAD, Tint.GREEN, 14, true),
                new Dish("Ushqim", "Tost", "", 250, Icon.BREAD, Tint.GREY, 9, true)) : List.of(
                new Dish("Antipasta", "Sallatë fshati", "Domate, kastravec, djathë i bardhë, ullinj", 650, Icon.LEAF, Tint.GREEN, 31, true),
                new Dish("Antipasta", "Karkaleca me hudhër", "Në tavë balte, me bukë të pjekur", 1_400, Icon.FISH, Tint.RED, 18, true),
                new Dish("Antipasta", "Fërgesë Tirane", "Speca, domate, gjizë", 750, Icon.SOUP, Tint.RED, 22, true),
                new Dish("Peshk", "Levrek në skarë", "Me perime të ziera dhe limon", 1_900, Icon.FISH, Tint.BLUE, 27, true),
                new Dish("Peshk", "Supë peshku", "Receta e shtëpisë", 800, Icon.SOUP, Tint.AMBER, 15, true),
                new Dish("Peshk", "Midhje me verë", "Verë e bardhë, majdanoz", 1_200, Icon.FISH, Tint.VIOLET, 0, false),
                new Dish("Mish", "Tavë kosi", "Qengj, kos, oriz", 1_300, Icon.MEAT, Tint.AMBER, 19, true),
                new Dish("Mish", "Biftek viçi", "300 g, me patate", 2_200, Icon.MEAT, Tint.RED, 14, true),
                new Dish("Ëmbëlsira", "Trileçe", "Me karamel", 450, Icon.CAKE, Tint.VIOLET, 25, true),
                new Dish("Ëmbëlsira", "Bakllava", "Me arra", 400, Icon.CAKE, Tint.AMBER, 11, true),
                new Dish("Pije", "Verë e kuqe e shtëpisë", "Gota", 350, Icon.WINE, Tint.RED, 34, true),
                new Dish("Pije", "Ujë mineral", "0,5 L", 150, Icon.GLASS, Tint.BLUE, 40, true))));
    }

    static PageSpec menuPage(VenueType type) {
        List<Dish> dishes = menu(type);
        TilePane grid = new TilePane(14, 14);
        Kit.fillTiles(grid, 230);
        grid.setTileAlignment(Pos.TOP_LEFT);
        String[] cat = {"Të gjitha"};
        String[] query = {""};
        Dish[] focus = {null};
        HBox catTabs = new HBox(4);
        VBox best = new VBox(4);
        Label offCount = label("", "pill");
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            List<String> cats = new ArrayList<>(List.of("Të gjitha"));
            dishes.stream().map(d -> d.category).distinct().forEach(cats::add);
            catTabs.getChildren().clear();
            ToggleGroup g = new ToggleGroup();
            for (String c : cats) {
                long n = c.equals("Të gjitha") ? dishes.size() : dishes.stream().filter(d -> d.category.equals(c)).count();
                ToggleButton b = new ToggleButton(c + "  " + n);
                b.getStyleClass().add("tab");
                b.setToggleGroup(g);
                b.setSelected(c.equals(cat[0]));
                b.setOnAction(e -> { cat[0] = c; focus[0] = null; render[0].run(); });
                catTabs.getChildren().add(b);
            }
            grid.getChildren().clear();
            for (Dish d : dishes) {
                if (!cat[0].equals("Të gjitha") && !d.category.equals(cat[0])) continue;
                if (!Kit.matches(query[0], d.name, d.desc, d.category)) continue;
                grid.getChildren().add(dishCard(d, d == focus[0], dishes, render[0]));
            }
            if (grid.getChildren().isEmpty()) grid.getChildren().add(Kit.empty("Asnjë artikull", "Provo një kategori tjetër."));
            long off = dishes.stream().filter(d -> !d.available).count();
            offCount.setText(off == 0 ? "Të gjitha në shitje" : off + " të mbaruara sot");

            best.getChildren().clear();
            List<Dish> top = dishes.stream().sorted(Comparator.comparingInt((Dish d) -> d.soldToday).reversed()).limit(5).toList();
            int max = Math.max(1, top.get(0).soldToday);
            for (int i = 0; i < top.size(); i++) {
                Dish d = top.get(i);
                VBox row = Kit.barRow((i + 1) + ". " + d.name, d.soldToday, max, d.soldToday + " sot", "fill-accent");
                HBox line = new HBox(10, Picture.of(d.icon, d.tint, 34, 34), row);
                HBox.setHgrow(row, Priority.ALWAYS);
                line.setAlignment(Pos.CENTER_LEFT);
                Button b = new Button(null, line);
                b.getStyleClass().add("bar-row");
                if (d == focus[0]) b.getStyleClass().add("bar-row-on");
                b.setMaxWidth(Double.MAX_VALUE);
                b.setOnAction(e -> { cat[0] = "Të gjitha"; focus[0] = focus[0] == d ? null : d; render[0].run(); });
                best.getChildren().add(b);
            }
        };
        render[0].run();

        long sales = dishes.stream().mapToLong(d -> d.price * d.soldToday).sum();
        VBox side = card(14, Kit.head("Më të shiturat sot"), label("Kliko një për ta gjetur në menu", "muted-small"), best,
                new Separator(), Kit.kv("Shitje nga menuja sot", Kit.lek(sales)), Kit.kv("Artikuj në menu", String.valueOf(dishes.size())));
        VBox main = card(16, Layouts.toolbar(catTabs, offCount), grid);
        VBox view = new VBox(16, new Columns(HomePage.STACK, new double[]{8.6, 3.6}, main, side));
        return PageSpec.of("Menuja", view)
                .search("Kërko pjatë, pije…", q -> { query[0] = q; render[0].run(); })
                .action("Artikull i ri", () -> editDish(view, null, dishes, render[0]));
    }

    private static Node dishCard(Dish d, boolean focused, List<Dish> all, Runnable render) {
        StackPane pic = Picture.wide(d.icon, d.tint, d.photo, 112);
        if (d.soldToday >= 25) {
            Label hot = label("Më e kërkuara", "pic-badge");
            StackPane.setAlignment(hot, Pos.TOP_LEFT);
            StackPane.setMargin(hot, new javafx.geometry.Insets(10));
            pic.getChildren().add(hot);
        }
        if (!d.available) {
            Label off = label("E mbaruar", "pic-badge", "pic-badge-off");
            StackPane.setAlignment(off, Pos.TOP_RIGHT);
            StackPane.setMargin(off, new javafx.geometry.Insets(10));
            pic.getChildren().add(off);
        }
        Label name = label(d.name, "dish-name");
        name.setWrapText(true);
        Label price = label(Kit.lek(d.price), "dish-price");
        price.setMinWidth(Label.USE_PREF_SIZE);
        HBox top = new HBox(8, name, hgrow(), price);
        top.setAlignment(Pos.TOP_LEFT);
        Label desc = label(d.desc.isEmpty() ? d.category : d.desc, "muted-small");
        desc.setWrapText(true);

        ToggleButton sale = new ToggleButton(d.available ? "Në shitje" : "E mbaruar");
        sale.setSelected(d.available);
        sale.getStyleClass().add("switch");
        sale.setOnAction(e -> {
            d.available = sale.isSelected();
            Kit.toast(sale, d.name + (d.available ? " u kthye në shitje" : " u shënua e mbaruar"));
            render.run();
        });
        Button edit = Kit.button("Ndrysho", Icon.EDIT, "mini-button");
        edit.setOnAction(e -> editDish(edit, d, all, render));
        Label sold = label(d.soldToday + " sot", "muted-small");
        for (javafx.scene.layout.Region r : new javafx.scene.layout.Region[] {sale, sold, edit}) r.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        HBox foot = new HBox(8, sale, hgrow(), sold, edit);
        foot.setAlignment(Pos.CENTER_LEFT);

        VBox text = new VBox(8, top, desc, vgrow(), foot);
        text.setPadding(new javafx.geometry.Insets(12, 14, 14, 14));
        VBox.setVgrow(text, Priority.ALWAYS);
        VBox v = new VBox(0, pic, text);
        v.getStyleClass().add("dish");
        if (!d.available) v.getStyleClass().add("dish-off");
        if (focused) v.getStyleClass().add("dish-focus");
        v.setPrefHeight(252);
        return v;
    }

    /** New dish ({@code d} null) or change one: name, category, price, description and photo. */
    private static void editDish(Node owner, Dish d, List<Dish> all, Runnable render) {
        TextField name = new TextField(d == null ? "" : d.name);
        name.setPromptText("p.sh. Pastë me fruta deti");
        ComboBox<String> cat = new ComboBox<>();
        all.stream().map(x -> x.category).distinct().forEach(cat.getItems()::add);
        cat.setEditable(true);
        cat.setValue(d == null ? cat.getItems().get(0) : d.category);
        cat.setDisable(d != null);
        TextField price = new TextField(d == null ? "" : String.valueOf(d.price));
        price.setPromptText("Çmimi në lekë");
        TextField desc = new TextField(d == null ? "" : d.desc);
        desc.setPromptText("Përbërësit ose një fjali e shkurtër");
        Image[] photo = {d == null ? null : d.photo};
        Button choose = Kit.button(photo[0] == null ? "Shto foto" : "Ndrysho foton", Icon.CAMERA, "soft-button");
        choose.setOnAction(e -> Picture.choose(choose).ifPresent(img -> { photo[0] = img; choose.setText("Foto u zgjodh"); }));
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.add(Kit.field("Emri", name), 0, 0, 2, 1);
        g.add(Kit.field("Kategoria", cat), 0, 1);
        g.add(Kit.field("Çmimi", price), 1, 1);
        g.add(Kit.field("Përshkrimi", desc), 0, 2, 2, 1);
        g.add(Kit.field("Foto", choose), 0, 3, 2, 1);
        if (!Kit.ask(owner, d == null ? "Artikull i ri" : "Ndrysho artikullin", d == null ? "Shto në menu" : d.name, g, "Ruaj")) return;
        long p = Kit.parseLek(price.getText());
        if (name.getText().isBlank() || p <= 0) { Kit.toast(owner, "Shkruaj emrin dhe çmimin"); return; }
        if (d == null) {
            Dish n = new Dish(cat.getValue() == null || cat.getValue().isBlank() ? "Të tjera" : cat.getValue().trim(), name.getText().trim(),
                    desc.getText().trim(), p, Icon.MENU, Tint.VIOLET, 0, true);
            n.photo = photo[0];
            all.add(0, n);
            Kit.toast(owner, n.name + " u shtua në menu");
        } else {
            d.name = name.getText().trim();
            d.price = p;
            d.desc = desc.getText().trim();
            d.photo = photo[0];
            Kit.toast(owner, d.name + " u ruajt");
        }
        render.run();
    }

    // ---------------------------------------------------------------- Arka

    static PageSpec register() {
        List<Dish> dishes = menu(VenueType.CAFE_BAR);
        Map<Dish, Integer> bill = new LinkedHashMap<>();
        List<String> cats = new ArrayList<>(List.of("Të gjitha"));
        dishes.stream().map(d -> d.category).distinct().forEach(cats::add);

        TilePane products = new TilePane(10, 10);
        Kit.fillTiles(products, 140);
        VBox lines = new VBox(6);
        Label total = label("", "bill-total");
        Label count = label("", "muted-small");
        String[] cat = {"Të gjitha"};
        String[] table = {"Banaku"};
        int[] times = {1};
        Label timesPill = label("", "times-pill");
        timesPill.setVisible(false);
        timesPill.managedProperty().bind(timesPill.visibleProperty());
        Runnable[] renderBill = new Runnable[1];

        Runnable renderProducts = () -> {
            products.getChildren().clear();
            for (Dish d : dishes) {
                if (!cat[0].equals("Të gjitha") && !d.category.equals(cat[0])) continue;
                Button b = new Button();
                StackPane pic = d.photo != null ? Picture.photo(d.photo, 44, 44) : Picture.of(d.icon, d.tint, 44, 44);
                HBox picRow = new HBox(8, pic);
                picRow.setAlignment(Pos.CENTER_LEFT);
                if (!d.available) picRow.getChildren().add(label("E mbaruar", "pic-badge", "pic-badge-off"));
                VBox g = new VBox(8, picRow, label(d.name, "product-name"), label(Kit.lek(d.price), "muted-small"));
                g.setAlignment(Pos.TOP_LEFT);
                b.setGraphic(g);
                b.getStyleClass().add("product");
                b.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                b.setAlignment(Pos.TOP_LEFT);
                b.setDisable(!d.available);
                if (!d.available) b.getStyleClass().add("product-off");
                b.setOnAction(e -> {
                    bill.merge(d, times[0], Integer::sum);
                    times[0] = 1;
                    timesPill.setVisible(false);
                    renderBill[0].run();
                });
                products.getChildren().add(b);
            }
        };
        renderBill[0] = () -> {
            lines.getChildren().clear();
            long sum = 0;
            int n = 0;
            for (var e : bill.entrySet()) {
                Dish d = e.getKey();
                int q = e.getValue();
                sum += d.price * q;
                n += q;
                Button minus = Kit.button(null, Icon.MINUS, "qty-button");
                minus.setAccessibleText("Një më pak " + d.name);
                minus.setOnAction(x -> { bill.computeIfPresent(d, (k, v) -> v > 1 ? v - 1 : null); renderBill[0].run(); });
                Button plus = Kit.button(null, Icon.PLUS, "qty-button");
                plus.setAccessibleText("Një më shumë " + d.name);
                plus.setOnAction(x -> { bill.merge(d, 1, Integer::sum); renderBill[0].run(); });
                Label name = label(d.name, "td", "td-strong");
                name.setMinWidth(0);
                HBox row = new HBox(8, Picture.of(d.icon, d.tint, 30, 30), name, hgrow(), minus, label(String.valueOf(q), "qty"), plus,
                        label(Kit.lek(d.price * q), "td", "num"));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("bill-line");
                lines.getChildren().add(row);
            }
            if (bill.isEmpty()) lines.getChildren().add(Kit.empty("Fatura është bosh", "Kliko artikujt majtas për t'i shtuar."));
            total.setText(Kit.lek(sum));
            count.setText(n == 0 ? "" : n + " artikuj");
        };
        renderProducts.run();
        renderBill[0].run();

        HBox catChips = Kit.chips(cats, c -> { cat[0] = c; renderProducts.run(); });
        VBox left = card(14, Kit.head("Artikujt", timesPill, label("Shtyp 2–9 pastaj artikullin për disa copë", "muted-small")), catChips, products);

        HBox tables = Kit.chips(List.of("Banaku", "T2", "T4", "T9", "Me marrje"), t -> table[0] = t);
        Button cash = Kit.button("Para në dorë", Icon.CASH, "primary-button");
        Button cardPay = Kit.button("Me kartë", Icon.WALLET, "soft-button");
        Button clear = Kit.button("Pastro", null, "ghost-danger");
        for (Button b : List.of(cash, cardPay)) {
            b.setMaxWidth(Double.MAX_VALUE);
            b.setPrefWidth(0);
            b.setMinHeight(44);
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setOnAction(e -> {
                if (bill.isEmpty()) { Kit.toast(b, "Shto të paktën një artikull"); return; }
                Map<Dish, Integer> paid = new LinkedHashMap<>(bill);
                Kit.toast(b, table[0] + ": u pagua " + total.getText() + (b == cash ? " me para në dorë" : " me kartë"),
                        () -> { bill.clear(); bill.putAll(paid); renderBill[0].run(); });
                bill.clear();
                renderBill[0].run();
            });
        }
        clear.setOnAction(e -> { bill.clear(); renderBill[0].run(); });
        HBox totalRow = new HBox(8, new VBox(2, label("Totali", "muted"), count), hgrow(), total);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        totalRow.getStyleClass().add("bill-total-row");
        Layouts.Detail right = new Layouts.Detail("");
        right.show(Kit.head("Fatura", clear), tables, lines, vgrow(), totalRow, new HBox(8, cash, cardPay));

        Node stats = Kit.stats(Kit.stat("Turni", "Ina Marku", "Hapur nga 07:00", Tone.OK),
                Kit.stat("Në arkë", "48.200 L", "Para në dorë", Tone.ACCENT),
                Kit.stat("Fatura sot", "186", null, Tone.INFO));
        VBox view = new VBox(16, stats, new Columns(HomePage.STACK, new double[]{7, 4.4}, left, right));
        PageSpec spec = PageSpec.of("Arka", view)
                .action("Mbyll turnin", () -> Kit.toast(view, "Raporti i turnit u përgatit"));
        for (int i = 2; i <= 9; i++) {
            int n = i;
            Runnable set = () -> { times[0] = n; timesPill.setText("× " + n + " te artikulli tjetër"); timesPill.setVisible(true); };
            spec = spec.key("DIGIT" + i, set).key("NUMPAD" + i, set);
        }
        return spec;
    }
}
