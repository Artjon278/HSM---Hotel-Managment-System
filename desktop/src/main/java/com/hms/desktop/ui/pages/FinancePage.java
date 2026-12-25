package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.Icons;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.charts.DonutChart;
import com.hms.desktop.ui.kit.DataTable;
import com.hms.desktop.ui.kit.DataTable.Col;
import com.hms.desktop.ui.kit.Kit;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * Financat in three parts that add up: what came in (by source), what went out (by category,
 * with every expense listed and a form to add one), and the result: profit or loss, month by month.
 * Adding or removing an expense changes every number and chart at once.
 */
final class FinancePage {

    private FinancePage() {}

    record Expense(String day, String name, String category, long amount) {}

    private static final List<String> MONTHS = List.of("Korr", "Gush", "Sht", "Tet", "Nën", "Dhj");
    private static final List<String> EXPENSE_CATS = List.of("Rrogat", "Furnizime", "Energjia", "Qiraja", "Mirëmbajtja", "Marketingu", "Taksat", "Të tjera");

    /** Sample figures, in lekë: monthly income and expenses before this month's list. */
    private record Book(long[] income, long[] pastExpenses, List<String> sources, List<Double> sourceShare, List<Expense> month) {}

    private static Book book(VenueType type) {
        return switch (type) {
            case HOTEL -> new Book(new long[]{5_800_000, 6_400_000, 4_100_000, 2_600_000, 1_900_000, 2_310_000},
                    new long[]{3_100_000, 3_400_000, 2_900_000, 2_400_000, 2_100_000},
                    List.of("Dhomat", "Restoranti", "Mëngjesi", "Eventet", "Minibari"), List.of(62.0, 17.0, 9.0, 8.0, 4.0),
                    List.of(new Expense("20 dhj", "Rrogat e dhjetorit", "Rrogat", 980_000),
                            new Expense("18 dhj", "Furnizim ushqimor për mëngjesin", "Furnizime", 210_000),
                            new Expense("15 dhj", "Fatura e energjisë", "Energjia", 185_000),
                            new Expense("12 dhj", "Tekstile dhe produkte higjiene", "Furnizime", 140_000),
                            new Expense("10 dhj", "Riparim i ashensorit", "Mirëmbajtja", 95_000),
                            new Expense("05 dhj", "Komisioni i Booking.com", "Marketingu", 160_000),
                            new Expense("01 dhj", "Qiraja e parkimit", "Qiraja", 120_000),
                            new Expense("01 dhj", "Tatimi mbi pasurinë", "Taksat", 70_000)));
            case RESTAURANT -> new Book(new long[]{11_600_000, 12_800_000, 8_200_000, 5_200_000, 3_800_000, 4_600_000},
                    new long[]{6_900_000, 7_400_000, 5_800_000, 4_300_000, 3_900_000},
                    List.of("Salla", "Tarraca", "Eventet", "Me marrje"), List.of(54.0, 22.0, 16.0, 8.0),
                    List.of(new Expense("20 dhj", "Rrogat e dhjetorit", "Rrogat", 1_450_000),
                            new Expense("19 dhj", "Peshk dhe fruta deti", "Furnizime", 620_000),
                            new Expense("16 dhj", "Mish dhe bulmet", "Furnizime", 480_000),
                            new Expense("15 dhj", "Fatura e energjisë dhe gazit", "Energjia", 310_000),
                            new Expense("01 dhj", "Qiraja e lokalit", "Qiraja", 400_000),
                            new Expense("08 dhj", "Servis i furrës", "Mirëmbajtja", 60_000),
                            new Expense("03 dhj", "Reklamë në Instagram", "Marketingu", 45_000)));
            case SERVICE -> new Book(new long[]{900_000, 1_000_000, 1_100_000, 1_050_000, 1_200_000, 1_350_000},
                    new long[]{520_000, 560_000, 600_000, 580_000, 640_000},
                    List.of("Shërbimet", "Produktet", "Dhuratat"), List.of(78.0, 17.0, 5.0),
                    List.of(new Expense("20 dhj", "Rrogat e dhjetorit", "Rrogat", 320_000),
                            new Expense("15 dhj", "Produkte dhe vegla", "Furnizime", 85_000),
                            new Expense("15 dhj", "Fatura e energjisë", "Energjia", 30_000),
                            new Expense("01 dhj", "Qiraja e lokalit", "Qiraja", 120_000),
                            new Expense("06 dhj", "Reklamë në Instagram", "Marketingu", 20_000)));
            case CAFE_BAR -> new Book(new long[]{2_900_000, 3_200_000, 2_050_000, 1_300_000, 950_000, 1_150_000},
                    new long[]{1_700_000, 1_800_000, 1_450_000, 1_150_000, 1_020_000},
                    List.of("Kafeja", "Pijet", "Ëmbëlsirat", "Me marrje"), List.of(48.0, 30.0, 12.0, 10.0),
                    List.of(new Expense("20 dhj", "Rrogat e dhjetorit", "Rrogat", 520_000),
                            new Expense("17 dhj", "Kafe dhe qumësht", "Furnizime", 190_000),
                            new Expense("14 dhj", "Pije dhe birra", "Furnizime", 140_000),
                            new Expense("15 dhj", "Fatura e energjisë", "Energjia", 70_000),
                            new Expense("01 dhj", "Qiraja e lokalit", "Qiraja", 150_000),
                            new Expense("09 dhj", "Servis i makinës së kafesë", "Mirëmbajtja", 25_000)));
        };
    }

    /**
     * With fixed costs from the setup step the page shows only what the owner entered: those costs
     * this month, and no income until sales are recorded. Without them it keeps the examples.
     */
    private static Book bookFor(VenueType type) {
        var biz = com.hms.desktop.data.Workspace.get().currentProperty().get();
        var set = biz == null ? null : com.hms.desktop.data.Workspace.get().setup(biz);
        if (set == null || set.costs.isEmpty()) return book(type);
        List<Expense> month = set.costs.stream().map(c -> new Expense("01 dhj", c.name(), category(c.name()), c.amount())).toList();
        return new Book(new long[6], new long[6], List.of(), List.of(), month);
    }

    private static String category(String cost) {
        return switch (cost) {
            case "Qiraja" -> "Qiraja";
            case "Rrogat" -> "Rrogat";
            case "Energjia", "Uji", "Interneti" -> "Energjia dhe shërbimet";
            case "Taksat" -> "Taksat";
            default -> "Të tjera";
        };
    }

    static PageSpec create(VenueType type) {
        Book b = bookFor(type);
        List<Expense> month = new ArrayList<>(b.month());
        boolean[] half = {false};
        VBox summary = new VBox();
        VBox charts = new VBox();
        VBox breakdown = new VBox();
        String[] catFilter = {null};
        Runnable[] render = new Runnable[1];

        render[0] = () -> {
            long monthOut = month.stream().mapToLong(Expense::amount).sum();
            long[] out = Arrays.copyOf(b.pastExpenses(), 6);
            out[5] = monthOut;
            long[] in = b.income();
            int from = half[0] ? 0 : 5;
            long income = 0, expenses = 0;
            for (int i = from; i < 6; i++) { income += in[i]; expenses += out[i]; }
            long result = income - expenses;
            summary.getChildren().setAll(summaryRow(income, expenses, result, half[0] ? "6 muajt e fundit" : "Dhjetor"));

            // month by month
            List<Double> inM = new ArrayList<>(), outM = new ArrayList<>(), profit = new ArrayList<>();
            double top = 0, low = 0;
            for (int i = 0; i < 6; i++) {
                inM.add(in[i] / 1e6);
                outM.add(out[i] / 1e6);
                profit.add((in[i] - out[i]) / 1e6);
                top = Math.max(top, Math.max(in[i], out[i]) / 1e6);
                low = Math.min(low, (in[i] - out[i]) / 1e6);
            }
            double axisTop = niceCeil(top);
            Bars flow = new Bars(MONTHS, List.of(new Bars.Series("Të ardhurat", "bar-ok", inM), new Bars.Series("Shpenzimet", "bar-danger", outM)),
                    0, axisTop, List.of(mln(axisTop), mln(axisTop * 3 / 4), mln(axisTop / 2), mln(axisTop / 4), "0"), FinancePage::mlnL, 5);
            double pTop = niceCeil(profit.stream().mapToDouble(Double::doubleValue).max().orElse(1));
            // equal steps above and below zero, so the zero line sits where its label says
            double step = pTop / 2;
            double pLow = low < 0 ? -step * Math.ceil(-low / step) : 0;
            List<String> pAxis = new ArrayList<>();
            for (double v = pTop; v >= pLow - 1e-9; v -= step) pAxis.add(Math.abs(v) < 1e-9 ? "0" : mln(v));
            Bars net = new Bars(MONTHS, List.of(new Bars.Series("Fitimi", "bar-profit", profit)), pLow, pTop, pAxis, FinancePage::signed, 5);
            HBox flowLegend = flow.legend();
            HBox netLegend = new HBox(16, HomePage.legendItem("bar-ok", "Fitim"), HomePage.legendItem("bar-loss", "Humbje"));
            charts.getChildren().setAll(new Columns(HomePage.STACK, new double[]{1, 1},
                    new ChartCard("Hyrje dhe dalje", "6 muajt e fundit, në milionë lekë", flowLegend, flow),
                    new ChartCard("Fitimi ose humbja", "Çdo muaj: të ardhurat minus shpenzimet", netLegend, net)));

            // where it came from, where it went
            long monthIn = in[5];
            List<Double> srcAmounts = b.sourceShare().stream().map(s -> s * monthIn / 100.0).toList();
            DonutChart ring = new DonutChart(b.sources(), srcAmounts, mlnShort(monthIn), "të ardhura", 170);
            VBox srcLegend = new VBox(8);
            for (int i = 0; i < b.sources().size(); i++) {
                Region sw = new Region();
                sw.getStyleClass().addAll("swatch", "slice-" + Math.min(i, 5));
                HBox r = new HBox(8, sw, label(b.sources().get(i), "legend-name"), hgrow(), label(Kit.lek(Math.round(srcAmounts.get(i))), "legend-pct"));
                r.setAlignment(Pos.CENTER_LEFT);
                srcLegend.getChildren().add(r);
            }
            HBox.setHgrow(srcLegend, Priority.ALWAYS);
            HBox srcBody = new HBox(20, ring, srcLegend);
            srcBody.setAlignment(Pos.CENTER_LEFT);
            VBox incomeCard = monthIn == 0
                    ? card(16, Kit.head("Nga vijnë paratë", label("Dhjetor", "pill")), Kit.empty("Ende pa të ardhura", "Do dalin këtu kur të shënosh shitjet e para."))
                    : card(16, Kit.head("Nga vijnë paratë", label("Dhjetor", "pill")), srcBody);
            incomeCard.getStyleClass().add("money-card-in");

            Map<String, Long> byCat = new LinkedHashMap<>();
            for (Expense e : month) byCat.merge(e.category(), e.amount(), Long::sum);
            List<Map.Entry<String, Long>> sorted = byCat.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).toList();
            VBox bars = new VBox(4);
            for (var en : sorted) {
                VBox row = Kit.barRow(en.getKey(), en.getValue(), sorted.get(0).getValue(), Kit.lek(en.getValue()), "fill-danger");
                Button pick = new Button(null, row);
                pick.getStyleClass().add("bar-row");
                pick.setMaxWidth(Double.MAX_VALUE);
                if (en.getKey().equals(catFilter[0])) pick.getStyleClass().add("bar-row-on");
                pick.setOnAction(x -> { catFilter[0] = en.getKey().equals(catFilter[0]) ? null : en.getKey(); render[0].run(); });
                bars.getChildren().add(pick);
            }
            Button add = Kit.button("Shto shpenzim", Icon.PLUS, "soft-button");
            add.setOnAction(e -> addExpense(add, month, render[0]));
            VBox outCard = card(14, Kit.head("Ku shkojnë paratë", add), label("Kliko një kategori për të parë shpenzimet e saj", "muted-small"), bars);
            outCard.getStyleClass().add("money-card-out");
            breakdown.getChildren().setAll(new Columns(HomePage.STACK, new double[]{1, 1}, incomeCard, outCard));

        };

        // the last column holds a remove button; it needs the list, so it is set here
        DataTable<Expense> list = new DataTable<>(List.of(
                Col.text("Data", 0.8, Expense::day),
                new Col<>("Shpenzimi", 2.6, false, e -> Kit.twoLine(e.name(), e.category())),
                Col.number("Shuma", 1.2, e -> "− " + Kit.lek(e.amount())),
                new Col<>("", 0.6, true, e -> {
                    Button rm = Kit.button(null, Icon.TRASH, "qty-button");
                    rm.setAccessibleText("Fshi " + e.name());
                    rm.setTooltip(new Tooltip("Fshi"));
                    rm.setOnAction(x -> {
                        int at = month.indexOf(e);
                        Kit.toast(rm, e.name() + " u hoq", () -> { month.add(Math.min(at, month.size()), e); render[0].run(); });
                        month.remove(e);
                        render[0].run();
                    });
                    return rm;
                }))).emptyText("Asnjë shpenzim në këtë kategori");
        Runnable base = render[0];
        render[0] = () -> {
            base.run();
            list.items(month.stream().filter(e -> catFilter[0] == null || e.category().equals(catFilter[0])).toList());
        };
        render[0].run();

        HBox period = Kit.chips(List.of("Ky muaj", "6 muajt e fundit"), p -> { half[0] = p.startsWith("6"); render[0].run(); });
        VBox expensesCard = card(14, Kit.head("Shpenzimet e dhjetorit", label("Shuma me minus del nga fitimi", "muted-small")), list);
        VBox view = new VBox(24, card(0, Layouts.toolbar(period, label("Të gjitha shumat janë në lekë", "muted-small"))),
                summary, HomePage.section("Muaj pas muaji"), charts,
                HomePage.section("Të ardhurat dhe shpenzimet"), breakdown, expensesCard);
        return PageSpec.of("Financat", view)
                .action("Shto shpenzim", () -> addExpense(view, month, render[0]));
    }

    /** The three numbers, written as a sum: income − expenses = result. */
    private static Node summaryRow(long income, long expenses, long result, String period) {
        Node in = moneyCard("Të ardhurat", Kit.lek(income), period, "money-in-card", Icon.TREND_UP);
        Node out = moneyCard("Shpenzimet", Kit.lek(expenses), period, "money-out-card", Icon.TREND_DOWN);
        boolean profit = result >= 0;
        Node net = moneyCard(profit ? "Fitimi" : "Humbja", (profit ? "+ " : "− ") + Kit.lek(Math.abs(result)),
                profit ? "Fitove " + Math.round(100.0 * result / Math.max(1, income)) + "% të të ardhurave" : "Shpenzove më shumë se sa hyri",
                profit ? "money-profit-card" : "money-loss-card", profit ? Icon.WALLET : Icon.ALERT);
        Label minus = label("−", "math-sign");
        Label equals = label("=", "math-sign");
        HBox row = new HBox(10, in, minus, out, equals, net);
        row.setAlignment(Pos.CENTER);
        for (Node n : List.of(in, out, net)) HBox.setHgrow(n, Priority.ALWAYS);
        return row;
    }

    private static Node moneyCard(String title, String value, String note, String cls, Icon icon) {
        Label ic = new Label(null, Icons.of(icon, 22));
        ic.getStyleClass().add("money-icon");
        ic.setMinSize(44, 44);
        ic.setAlignment(Pos.CENTER);
        Label v = label(value, "money-value");
        v.setMinWidth(0);
        Label n = label(note, "muted-small");
        n.setWrapText(true);
        VBox box = new VBox(10, new HBox(10, ic, label(title, "card-title")), v, n);
        ((HBox) box.getChildren().get(0)).setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().addAll("card", "money-card", cls);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setMinWidth(0);
        return box;
    }

    private static void addExpense(Node owner, List<Expense> month, Runnable render) {
        TextField name = new TextField();
        name.setPromptText("p.sh. Fatura e ujit");
        ComboBox<String> cat = new ComboBox<>();
        cat.getItems().addAll(EXPENSE_CATS);
        cat.getSelectionModel().selectFirst();
        TextField amount = new TextField();
        amount.setPromptText("Shuma në lekë");
        VBox form = new VBox(12, Kit.field("Çfarë pagove", name), Kit.field("Kategoria", cat), Kit.field("Shuma", amount));
        if (!Kit.ask(owner, "Shto shpenzim", "Shpenzim i ri", form, "Shto")) return;
        long a = Kit.parseLek(amount.getText());
        if (name.getText().isBlank() || a <= 0) { Kit.toast(owner, "Shkruaj emrin dhe një shumë më të madhe se 0"); return; }
        month.add(0, new Expense(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM", Kit.SQ)),
                name.getText().trim(), cat.getValue(), a));
        Kit.toast(owner, "U shtua: " + name.getText().trim() + " · " + Kit.lek(a));
        render.run();
    }

    private static double niceCeil(double v) {
        if (v <= 0) return 1;
        double step = v > 8 ? 4 : v > 4 ? 2 : v > 2 ? 1 : 0.5;
        return Math.ceil(v / step) * step;
    }

    private static String mln(double v) {
        return Kit.num(Math.round(v * 10) / 10.0) + " mln";
    }

    private static String mlnL(double v) {
        return Kit.num(Math.round(v * 100) / 100.0) + " mln L";
    }

    private static String mlnShort(long lek) {
        return Kit.num(Math.round(lek / 1e5) / 10.0) + " mln";
    }

    private static String signed(double v) {
        return (v >= 0 ? "+ " : "− ") + mlnL(Math.abs(v));
    }
}
