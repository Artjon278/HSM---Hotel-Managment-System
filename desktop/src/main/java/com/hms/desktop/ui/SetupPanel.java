package com.hms.desktop.ui;

import com.hms.desktop.model.Business;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Module;
import com.hms.desktop.model.Setup;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.kit.Kit;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

import static com.hms.desktop.ui.Ui.*;

/**
 * The "Konfigurimi" step of adding a business, in up to three tabs: the first stock, how clients
 * reach the business and the ready replies, and the fixed costs of the month. Only what the user
 * types is kept; a blank number stays blank and is never filled with a guess.
 */
final class SetupPanel extends VBox {

    enum Tab {
        STOCK("Stoku", Icon.STOCK), CONTACT("Kontakti me klientët", Icon.MESSAGES), FINANCE("Financat", Icon.CASH);
        final String title; final Icon icon;
        Tab(String title, Icon icon) { this.title = title; this.icon = icon; }
    }

    private final Business b;
    private final VenueType type;
    private final Setup setup;
    private final List<Tab> tabs = new ArrayList<>();
    private final HBox tabBar = new HBox(6);
    private final VBox body = new VBox(16);
    private int at;

    SetupPanel(Business b, VenueType type, java.util.Set<Module> on, Setup setup) {
        super(16);
        this.b = b;
        this.type = type;
        this.setup = setup;
        if (on.contains(Module.STOCK)) tabs.add(Tab.STOCK);
        tabs.add(Tab.CONTACT);
        if (on.contains(Module.FINANCE)) tabs.add(Tab.FINANCE);
        // the business's own phone is the first way to reach it
        if (setup.channels.isEmpty() && b.phone() != null && !b.phone().isBlank())
            setup.channels.add(new Setup.Channel("Telefon", b.phone()));
        if (setup.replies.isEmpty()) setup.replies.addAll(defaultReplies(type));
        tabBar.getStyleClass().add("works-like");
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("kind-scroll");
        scroll.setPrefViewportHeight(330);
        getChildren().addAll(tabBar, scroll);
        show(0);
    }

    /** "Konfigurimi" from the business menu: change the stock, contact and costs after adding the business. */
    static void edit(Node owner, Business b) {
        com.hms.desktop.data.Workspace ws = com.hms.desktop.data.Workspace.get();
        Setup now = ws.setup(b);
        Setup work = now == null ? new Setup() : now.copy();
        SetupPanel p = new SetupPanel(b, b.type(), ws.modules(b), work);
        p.setPrefWidth(620);
        p.setPadding(new javafx.geometry.Insets(6, 10, 4, 10));
        if (!Kit.ask(owner, "Konfigurimi", "Stoku, kontakti dhe kostot e " + b.name(), p, "Ruaj")) return;
        work.replies.removeIf(String::isBlank);
        ws.saveSetup(b, work);
        Kit.toast(owner, "Konfigurimi u ruajt");
    }

    int count() { return tabs.size(); }
    int index() { return at; }
    boolean isLast() { return at == tabs.size() - 1; }

    void show(int i) {
        at = Math.max(0, Math.min(tabs.size() - 1, i));
        paintTabs();
        body.getChildren().setAll(switch (tabs.get(at)) {
            case STOCK -> stockTab();
            case CONTACT -> contactTab();
            case FINANCE -> financeTab();
        });
    }

    private void paintTabs() {
        tabBar.getChildren().clear();
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            int n = switch (t) {
                case STOCK -> setup.stock.size();
                case CONTACT -> (int) setup.channels.stream().filter(c -> !c.value().isBlank()).count();
                case FINANCE -> setup.costs.size();
            };
            ToggleButton tb = new ToggleButton(t.title + (n > 0 ? "  · " + n : ""), Icons.of(t.icon, 15));
            tb.getStyleClass().add("works-option");
            tb.setSelected(i == at);
            tb.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(tb, Priority.ALWAYS);
            int to = i;
            tb.setOnAction(e -> show(to));
            tabBar.getChildren().add(tb);
        }
    }

    // ---------------- Stoku ----------------

    private List<Node> stockTab() {
        List<Node> out = new ArrayList<>();
        out.add(intro("Çfarë ke në magazinë tani?", "Shkruaj sasinë që ke sot. Minimumi është kur do të njoftojmë që po mbaron. Çmimin mund ta lësh bosh."));

        List<String[]> usual = com.hms.desktop.ui.pages.StockPage.suggestions(type);
        TextField name = field(usual.isEmpty() ? "Emri i artikullit" : "p.sh. " + usual.get(0)[0]);
        TextField qty = number("Sasia");
        ComboBox<String> unit = new ComboBox<>();
        unit.getItems().addAll("copë", "kg", "litër", "shishe", "kuti", "pako", "rrotull", "bidon");
        unit.setEditable(true);
        unit.setValue("copë");
        unit.setPrefWidth(110);
        TextField min = number("Minimumi");
        TextField price = number("Çmimi / njësi");
        String[] category = {"Të tjera"};

        Button add = Kit.button("Shto", Icon.PLUS, "soft-button");
        Label err = label("", "book-warn");
        err.managedProperty().bind(err.textProperty().isNotEmpty());
        Runnable addIt = () -> {
            int q = (int) Math.min(Integer.MAX_VALUE, Kit.parseLek(qty.getText()));
            if (name.getText().isBlank()) { err.setText("Shkruaj emrin e artikullit."); name.requestFocus(); return; }
            if (q < 0) { err.setText("Shkruaj sasinë që ke tani, edhe 0."); qty.requestFocus(); return; }
            long m = Kit.parseLek(min.getText()), p = Kit.parseLek(price.getText());
            setup.stock.add(new Setup.Stock(name.getText().trim(), category[0],
                    unit.getEditor().getText().isBlank() ? "copë" : unit.getEditor().getText().trim(), q, (int) Math.min(m, Integer.MAX_VALUE), p));
            show(at);
        };
        add.setOnAction(e -> addIt.run());
        qty.setOnAction(e -> addIt.run());
        min.setOnAction(e -> addIt.run());
        price.setOnAction(e -> addIt.run());
        name.setOnAction(e -> qty.requestFocus());

        // two lines, so every field has room for its words
        VBox nameBox = labelled("Artikulli", name);
        HBox.setHgrow(nameBox, Priority.ALWAYS);
        qty.setPrefWidth(110);
        HBox line1 = new HBox(12, nameBox, labelled("Sasia tani", qty), labelled("Njësia", unit));
        min.setPrefWidth(130);
        price.setPrefWidth(150);
        min.setPromptText("Nuk ka");
        price.setPromptText("Pa çmim");
        HBox line2 = new HBox(12, labelled("Minimumi", min), labelled("Çmimi për njësi (L)", price), hgrow(), add);
        line2.setAlignment(Pos.BOTTOM_LEFT);
        VBox form = new VBox(12, line1, line2, err);
        form.getStyleClass().add("setup-form");
        out.add(form);

        // quick picks: the usual items for this kind of business, names only
        FlowPane picks = new FlowPane(6, 6);
        for (String[] s : usual) {
            if (setup.stock.stream().anyMatch(x -> x.name().equalsIgnoreCase(s[0]))) continue;
            Button chip = new Button(s[0]);
            chip.getStyleClass().add("quick-reply");
            chip.setOnAction(e -> {
                name.setText(s[0]);
                category[0] = s[1];
                unit.setValue(s[2]);
                unit.getEditor().setText(s[2]);
                err.setText("");
                qty.requestFocus();
            });
            picks.getChildren().add(chip);
        }
        if (!picks.getChildren().isEmpty()) out.add(new VBox(8, label("Shto shpejt", "muted-small"), picks));

        if (setup.stock.isEmpty()) {
            out.add(note("Ende asnjë artikull. Mund ta bësh edhe më vonë te faqja Stoku."));
        } else {
            VBox list = new VBox(6);
            for (Setup.Stock s : List.copyOf(setup.stock)) {
                String more = (s.min() >= 0 ? " · minimumi " + s.min() : "") + (s.price() >= 0 ? " · " + Kit.lek(s.price()) + " / " + s.unit() : "");
                list.getChildren().add(row(s.name(), Kit.num(s.qty()) + " " + s.unit() + more, () -> { setup.stock.remove(s); show(at); }));
            }
            out.add(new VBox(8, label("Në stok (" + setup.stock.size() + ")", "form-label"), list));
        }
        javafx.application.Platform.runLater(name::requestFocus);
        return out;
    }

    // ---------------- Kontakti ----------------

    private static final List<String[]> CHANNELS = List.of(
            new String[]{"Telefon", "p.sh. +355 69 123 4567"},
            new String[]{"WhatsApp", "p.sh. +355 69 123 4567"},
            new String[]{"Email", "p.sh. info@biznesi.al"},
            new String[]{"Viber", "p.sh. +355 69 123 4567"},
            new String[]{"Instagram", "p.sh. @biznesi"},
            new String[]{"Faqja e internetit", "p.sh. www.biznesi.al"});

    private List<Node> contactTab() {
        List<Node> out = new ArrayList<>();
        out.add(intro("Ku të shkruajnë klientët?", "Plotëso vetëm ato që përdor. Do dalin te Mesazhet dhe në mesazhet që u dërgon klientëve."));
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        int r = 0;
        for (String[] c : CHANNELS) {
            TextField f = field(c[1]);
            setup.channels.stream().filter(x -> x.name().equals(c[0])).findFirst().ifPresent(x -> f.setText(x.value()));
            f.textProperty().addListener((o, a, v) -> {
                setup.channels.removeIf(x -> x.name().equals(c[0]));
                if (!v.isBlank()) setup.channels.add(new Setup.Channel(c[0], v.trim()));
                paintTabs();
            });
            Label l = new Label(c[0], Icons.of(channelIcon(c[0]), 15));
            l.getStyleClass().add("form-label");
            l.setMinWidth(150);
            g.addRow(r++, l, f);
            GridPane.setHgrow(f, Priority.ALWAYS);
        }
        out.add(g);

        VBox replies = new VBox(8);
        for (int i = 0; i < setup.replies.size(); i++) {
            int at2 = i;
            TextField f = field("Shkruaj përgjigjen");
            f.setText(setup.replies.get(i));
            f.textProperty().addListener((o, a, v) -> setup.replies.set(at2, v));
            Button rm = Kit.button(null, Icon.TRASH, "qty-button");
            rm.setAccessibleText("Hiq përgjigjen");
            rm.setTooltip(new Tooltip("Hiq"));
            rm.setOnAction(e -> { setup.replies.remove(at2); show(at); });
            HBox line = new HBox(8, f, rm);
            line.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(f, Priority.ALWAYS);
            replies.getChildren().add(line);
        }
        Button more = Kit.button("Shto përgjigje", Icon.PLUS, "soft-button");
        more.setOnAction(e -> { setup.replies.add(""); show(at); });
        out.add(new VBox(8, label("Përgjigje të gatshme", "form-label"),
                label("Dalin si butona te Mesazhet: një klik dhe përgjigja shkon.", "muted-small"), replies, more));
        return out;
    }

    private static Icon channelIcon(String name) {
        return switch (name) {
            case "Email" -> Icon.SEND;
            case "Instagram" -> Icon.CAMERA;
            case "Faqja e internetit" -> Icon.LINK;
            default -> Icon.PHONE;
        };
    }

    private static List<String> defaultReplies(VenueType t) {
        return switch (t) {
            case HOTEL -> List.of("Mirë se vini! Ju presim me kënaqësi.", "Rezervimi juaj u konfirmua. Faleminderit!",
                    "Faleminderit për mesazhin, ju përgjigjemi së shpejti.");
            case SERVICE -> List.of("Termini juaj u konfirmua. Ju presim!", "Faleminderit për mesazhin, ju përgjigjemi së shpejti.");
            default -> List.of("Rezervimi i tavolinës u konfirmua. Ju presim!", "Faleminderit për mesazhin, ju përgjigjemi së shpejti.");
        };
    }

    // ---------------- Financat ----------------

    private static final List<String> COSTS = List.of("Qiraja", "Rrogat", "Energjia", "Uji", "Interneti", "Taksat");

    private List<Node> financeTab() {
        List<Node> out = new ArrayList<>();
        out.add(intro("Sa shpenzon çdo muaj?", "Shkruaj kostot fikse të muajit, në lekë. Lëri bosh ato që nuk i ke. Fitimin e llogarisim nga këto dhe nga shitjet që shënon."));
        Label total = label("", "book-sum");
        Runnable sum = () -> {
            long t = setup.costs.stream().mapToLong(Setup.Cost::amount).sum();
            total.setText(setup.costs.isEmpty() ? "—" : Kit.lek(t));
            paintTabs();
        };
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        List<String> names = new ArrayList<>(COSTS);
        for (Setup.Cost c : setup.costs) if (!names.contains(c.name())) names.add(c.name());
        int r = 0;
        for (String n : names) {
            TextField f = number("Shuma");
            f.setPrefWidth(160);
            setup.costs.stream().filter(x -> x.name().equals(n)).findFirst().ifPresent(x -> f.setText(Kit.num(x.amount())));
            f.textProperty().addListener((o, a, v) -> {
                long amount = Kit.parseLek(v);
                int i = indexOf(n);
                if (amount <= 0) { if (i >= 0) setup.costs.remove(i); }
                else if (i >= 0) setup.costs.set(i, new Setup.Cost(n, amount));
                else setup.costs.add(new Setup.Cost(n, amount));
                sum.run();
            });
            Label l = label(n, "form-label");
            l.setMinWidth(150);
            g.addRow(r++, l, f, label("L", "muted-small"));
        }
        out.add(g);

        TextField other = field("Kosto tjetër, p.sh. Sigurimi");
        Button add = Kit.button("Shto", Icon.PLUS, "soft-button");
        add.setOnAction(e -> {
            String n = other.getText().trim();
            if (n.isEmpty() || indexOf(n) >= 0 || COSTS.contains(n)) return;
            // a new name gets its own row; it is kept only once an amount is written
            setup.costs.add(new Setup.Cost(n, 0));
            show(at);
            setup.costs.removeIf(x -> x.name().equals(n) && x.amount() == 0);
        });
        other.setOnAction(e -> add.fire());
        HBox otherRow = new HBox(8, other, add);
        HBox.setHgrow(other, Priority.ALWAYS);
        out.add(otherRow);

        HBox totalRow = new HBox(10, label("Gjithsej në muaj", "muted-small"), hgrow(), total);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        totalRow.getStyleClass().add("book-total");
        out.add(totalRow);
        sum.run();
        return out;
    }

    private int indexOf(String name) {
        for (int i = 0; i < setup.costs.size(); i++) if (setup.costs.get(i).name().equals(name)) return i;
        return -1;
    }

    // ---------------- pieces ----------------

    private static Node intro(String title, String text) {
        Label t = label(title, "setup-title");
        Label s = label(text, "muted-small");
        s.setWrapText(true);
        s.setMinHeight(Label.USE_PREF_SIZE);
        return new VBox(4, t, s);
    }

    private static Node note(String text) {
        Label l = label(text, "muted-small");
        l.setWrapText(true);
        l.getStyleClass().add("setup-note");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private static Node row(String title, String sub, Runnable remove) {
        Button rm = Kit.button(null, Icon.TRASH, "qty-button");
        rm.setAccessibleText("Hiq " + title);
        rm.setTooltip(new Tooltip("Hiq"));
        rm.setOnAction(e -> remove.run());
        HBox h = new HBox(12, new VBox(2, label(title, "ready-title"), label(sub, "muted-small")), hgrow(), rm);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("ready-row");
        return h;
    }

    private static VBox labelled(String title, Node input) {
        return new VBox(6, label(title, "form-label"), input);
    }

    private static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.getStyleClass().add("form-input");
        return f;
    }

    private static TextField number(String prompt) {
        TextField f = field(prompt);
        f.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9 .]*") ? c : null));
        return f;
    }

    /** One line for the "Gati" step: what was set up. */
    static String summary(Setup s) {
        List<String> parts = new ArrayList<>();
        if (!s.stock.isEmpty()) parts.add(s.stock.size() + (s.stock.size() == 1 ? " artikull në stok" : " artikuj në stok"));
        long ch = s.channels.stream().filter(c -> !c.value().isBlank()).count();
        if (ch > 0) parts.add(ch + (ch == 1 ? " kanal kontakti" : " kanale kontakti"));
        if (!s.costs.isEmpty()) parts.add(s.costs.size() + (s.costs.size() == 1 ? " kosto fikse" : " kosto fikse"));
        return String.join(" · ", parts);
    }
}
