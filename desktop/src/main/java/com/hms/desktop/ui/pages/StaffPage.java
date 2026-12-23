package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.Columns;
import com.hms.desktop.ui.cards.ChartCard;
import com.hms.desktop.ui.charts.Bars;
import com.hms.desktop.ui.charts.DonutChart;
import com.hms.desktop.ui.kit.DataTable;
import com.hms.desktop.ui.kit.DataTable.Col;
import com.hms.desktop.ui.kit.Kit;
import com.hms.desktop.ui.kit.Kit.Tone;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.hms.desktop.ui.Ui.*;

/**
 * Stafi, for the owner, in three tabs: Ekipi (who works here), Orari (the week's shifts; click a
 * shift to change it) and Rrogat (pay for the month, with overtime and bonus). Staff see only the
 * schedule, read-only, under "Orari" (see {@link #schedule}).
 */
final class StaffPage {

    private StaffPage() {}

    /** A shift and its hours. */
    enum Shift {
        MORNING("Mëngjes", "07–15", 8, "shift-morning"), AFTERNOON("Pasdite", "15–23", 8, "shift-afternoon"),
        NIGHT("Natë", "23–07", 8, "shift-night"), OFF("Pushim", "", 0, "shift-off");
        final String label, hours, cls;
        final int length;
        Shift(String label, String hours, int length, String cls) { this.label = label; this.hours = hours; this.length = length; this.cls = cls; }
        Shift next() { return values()[(ordinal() + 1) % values().length]; }
    }

    static final class Person {
        final String name, role, team, phone;
        final long base;
        final int overtime;
        long bonus;
        boolean paid;
        final Shift[] week;
        Person(String name, String role, String team, String phone, long base, int overtime, long bonus, boolean paid, String week) {
            this.name = name; this.role = role; this.team = team; this.phone = phone; this.base = base;
            this.overtime = overtime; this.bonus = bonus; this.paid = paid;
            this.week = new Shift[7];
            for (int i = 0; i < 7; i++) {
                this.week[i] = switch (week.charAt(i)) { case 'M' -> Shift.MORNING; case 'P' -> Shift.AFTERNOON; case 'N' -> Shift.NIGHT; default -> Shift.OFF; };
            }
        }
        int hours() { return Arrays.stream(week).mapToInt(s -> s.length).sum(); }
        long hourly() { return base / 176; }
        long overtimePay() { return Math.round(overtime * hourly() * 1.25); }
        long gross() { return base + overtimePay() + bonus; }
        /** A simple estimate: social and health insurance and income tax, about 20%. */
        long net() { return Math.round(gross() * 0.8); }
        Shift today() { return week[LocalDate.now().getDayOfWeek().getValue() - 1]; }
    }

    private static final Map<VenueType, List<Person>> TEAMS = new EnumMap<>(VenueType.class);

    static List<Person> team(VenueType type) {
        return TEAMS.computeIfAbsent(type, t -> new ArrayList<>(switch (t) {
            case HOTEL -> List.of(
                    new Person("Elona Shehu", "Menaxhere recepsioni", "Recepsioni", "+355 69 412 3301", 95_000, 6, 10_000, true, "MMMMM--"),
                    new Person("Erion Basha", "Recepsionist", "Recepsioni", "+355 68 220 1190", 65_000, 4, 0, false, "PPP--PP"),
                    new Person("Klea Duka", "Recepsioniste", "Recepsioni", "+355 67 301 4471", 65_000, 0, 0, false, "--NNNNN"),
                    new Person("Mira Gjoka", "Pastruese", "Pastrimi", "+355 69 551 0023", 52_000, 8, 5_000, false, "MMM-MMM"),
                    new Person("Teuta Leka", "Pastruese", "Pastrimi", "+355 68 774 2210", 52_000, 2, 0, true, "MM-MMM-"),
                    new Person("Arta Hysa", "Pastruese", "Pastrimi", "+355 67 109 8834", 52_000, 0, 0, false, "-MMMM-M"),
                    new Person("Besnik Kola", "Mirëmbajtje", "Mirëmbajtja", "+355 69 880 4412", 70_000, 5, 0, false, "MMMMM--"),
                    new Person("Ardit Muça", "Kuzhinier", "Restoranti", "+355 68 662 3317", 80_000, 10, 8_000, false, "PPPPP--"));
            case RESTAURANT -> List.of(
                    new Person("Ermal Prifti", "Kamarier", "Salla", "+355 69 201 4471", 60_000, 6, 6_000, false, "PPPP--P"),
                    new Person("Kejsi Rama", "Kamariere", "Salla", "+355 68 331 0290", 60_000, 4, 6_000, true, "-PPPPP-"),
                    new Person("Dorian Kaçi", "Shef kuzhine", "Kuzhina", "+355 67 442 1182", 120_000, 12, 15_000, false, "MPPPP--"),
                    new Person("Alba Topi", "Ndihmëse kuzhine", "Kuzhina", "+355 69 553 7712", 55_000, 2, 0, false, "PPP-PP-"),
                    new Person("Gerti Lami", "Banakier", "Salla", "+355 68 664 9921", 58_000, 0, 0, false, "--PPPPP"),
                    new Person("Iris Daja", "Pritëse", "Salla", "+355 67 775 3349", 55_000, 3, 0, false, "PP--PPP"));
            case SERVICE -> List.of(
                    new Person("Arti Basha", "Berber", "Salloni", "+355 69 210 4471", 70_000, 8, 10_000, false, "MMMMMM-"),
                    new Person("Dea Leka", "Stiliste", "Salloni", "+355 68 331 2290", 60_000, 3, 0, false, "PPPPPP-"),
                    new Person("Kevin Hasa", "Berber", "Salloni", "+355 67 442 1185", 55_000, 1, 0, false, "--PPPPP"),
                    new Person("Elsa Mema", "Recepsioniste", "Recepsioni", "+355 69 553 7702", 45_000, 0, 0, true, "MMMMM--"));
            case CAFE_BAR -> List.of(
                    new Person("Ina Marku", "Banakiere", "Banaku", "+355 69 112 9087", 55_000, 6, 5_000, false, "MMMMM--"),
                    new Person("Ardi Leka", "Kamarier", "Salla", "+355 68 223 7765", 50_000, 4, 0, false, "PPPPP--"),
                    new Person("Sara Hoxha", "Banakiere", "Banaku", "+355 67 334 1123", 55_000, 0, 0, true, "--MMMMM"),
                    new Person("Luan Dervishi", "Kamarier", "Salla", "+355 69 445 6610", 50_000, 2, 0, false, "--PPPPP"));
        }));
    }

    static PageSpec create(VenueType type) {
        List<Person> people = team(type);
        StackPane body = new StackPane();
        String[] tab = {"Ekipi"};
        Runnable[] render = new Runnable[1];
        render[0] = () -> body.getChildren().setAll(switch (tab[0]) {
            case "Orari" -> scheduleView(people, true, render[0]);
            case "Rrogat" -> payView(people, render[0]);
            default -> teamView(people, render[0]);
        });

        ToggleGroup g = new ToggleGroup();
        HBox tabs = new HBox(4);
        tabs.getStyleClass().add("tabs-big");
        for (String t : List.of("Ekipi", "Orari", "Rrogat")) {
            ToggleButton b = new ToggleButton(t);
            b.getStyleClass().add("tab");
            b.setToggleGroup(g);
            b.setSelected(t.equals(tab[0]));
            b.setOnAction(e -> { if (!b.isSelected()) b.setSelected(true); tab[0] = t; render[0].run(); });
            tabs.getChildren().add(b);
        }
        render[0].run();
        long working = people.stream().filter(p -> p.today() != Shift.OFF).count();
        long payroll = people.stream().mapToLong(Person::gross).sum();
        Node stats = Kit.stats(Kit.stat("Në ekip", String.valueOf(people.size()), "persona", Tone.ACCENT),
                Kit.stat("Punojnë sot", String.valueOf(working), (people.size() - working) + " me pushim", Tone.OK),
                Kit.stat("Rrogat e muajit", Kit.lek(payroll), "Bruto, me orët shtesë", Tone.INFO),
                Kit.stat("Pa paguar", String.valueOf(people.stream().filter(p -> !p.paid).count()), "Paguhen më 30 dhj", Tone.WARN));
        VBox view = new VBox(16, stats, tabs, body);
        return PageSpec.of("Stafi", view)
                .search("Kërko punonjës…", q -> body.lookupAll(".person-card").forEach(n -> {
                    n.setVisible(Kit.matches(q, String.valueOf(n.getUserData())));
                    n.setManaged(n.isVisible());
                }))
                .action("Punonjës i ri", () -> addPerson(view, people, render[0]));
    }

    /** Staff's "Orari": the same week, without changing it. */
    static PageSpec schedule(VenueType type) {
        List<Person> people = team(type);
        Label note = label("Orarin e cakton pronari. Për ndryshime, fol me të.", "muted");
        VBox view = new VBox(16, card(0, Layouts.toolbar(Kit.pill("Java " + weekLabel(), Tone.ACCENT), note)), scheduleView(people, false, () -> {}));
        return PageSpec.of("Orari", view);
    }

    private static String weekLabel() {
        LocalDate mon = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("d MMM", Kit.SQ);
        return f.format(mon) + " – " + f.format(mon.plusDays(6));
    }

    // ------------------------------------------------------------ Ekipi

    private static Node teamView(List<Person> people, Runnable render) {
        TilePane grid = new TilePane(12, 12);
        Kit.fillTiles(grid, 250);
        grid.setTileAlignment(Pos.TOP_LEFT);
        for (Person p : people) {
            Shift s = p.today();
            HBox top = new HBox(12, Kit.avatar(p.name, 52), new VBox(2, label(p.name, "td-strong"), label(p.role, "muted-small"), label(p.team, "muted-small")));
            top.setAlignment(Pos.CENTER_LEFT);
            Label shift = label(s == Shift.OFF ? "Sot me pushim" : "Sot · " + s.label + " " + s.hours, "shift-chip", s.cls);
            VBox v = new VBox(12, top, shift, Kit.kv("Telefoni", p.phone), Kit.kv("Orë këtë javë", p.hours() + " orë"));
            Button edit = RoomsPage.wide(Kit.button("Shih orarin", Icon.SHIFTS, "soft-button"), b -> Kit.toast(b, "Hap skedën Orari për të ndryshuar turnet e " + p.name.split(" ")[0]));
            v.getChildren().add(edit);
            v.getStyleClass().addAll("card", "person-card");
            v.setUserData(p.name + " " + p.role + " " + p.team);
            grid.getChildren().add(v);
        }
        List<String> teams = people.stream().map(p -> p.team).distinct().toList();
        List<Double> counts = teams.stream().map(t -> (double) people.stream().filter(p -> p.team.equals(t)).count()).toList();
        DonutChart ring = new DonutChart(teams, counts, String.valueOf(people.size()), "persona", 150);
        VBox legend = new VBox(8);
        for (int i = 0; i < teams.size(); i++) {
            Region sw = new Region();
            sw.getStyleClass().addAll("swatch", "slice-" + Math.min(i, 5));
            HBox r = new HBox(8, sw, label(teams.get(i), "legend-name"), hgrow(), label(String.valueOf(counts.get(i).intValue()), "legend-pct"));
            r.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(r);
        }
        VBox side = card(14, Kit.head("Ekipi sipas sektorit"), new HBox(16, ring), legend);
        ((HBox) side.getChildren().get(1)).setAlignment(Pos.CENTER);
        return new Columns(HomePage.STACK, new double[]{8.6, 3.4}, card(0, grid), side);
    }

    // ------------------------------------------------------------ Orari

    static Node scheduleView(List<Person> people, boolean editable, Runnable render) {
        LocalDate mon = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1);
        DateTimeFormatter wd = DateTimeFormatter.ofPattern("EEE d", Kit.SQ);
        GridPane g = new GridPane();
        g.setHgap(6);
        g.setVgap(6);
        g.getStyleClass().add("schedule");
        ColumnConstraints nameCol = new ColumnConstraints(170);
        nameCol.setMinWidth(140);
        g.getColumnConstraints().add(nameCol);
        for (int d = 0; d < 7; d++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setHgrow(Priority.ALWAYS);
            c.setPercentWidth(-1);
            c.setMinWidth(70);
            c.setFillWidth(true);
            g.getColumnConstraints().add(c);
        }
        g.getColumnConstraints().add(new ColumnConstraints(64));
        int today = LocalDate.now().getDayOfWeek().getValue() - 1;
        for (int d = 0; d < 7; d++) {
            String t = wd.format(mon.plusDays(d));
            Label h = label(t.substring(0, 1).toUpperCase(Kit.SQ) + t.substring(1), "th");
            if (d == today) h.getStyleClass().add("th-today");
            h.setMaxWidth(Double.MAX_VALUE);
            h.setAlignment(Pos.CENTER);
            g.add(h, d + 1, 0);
        }
        Label hh = label("Orë", "th");
        hh.setMaxWidth(Double.MAX_VALUE);
        hh.setAlignment(Pos.CENTER_RIGHT);
        g.add(hh, 8, 0);

        int row = 1;
        for (Person p : people) {
            g.add(Kit.withAvatar(p.name, p.role), 0, row);
            for (int d = 0; d < 7; d++) {
                Shift s = p.week[d];
                final int day = d;
                Button cell = new Button(s == Shift.OFF ? "Pushim" : s.label + "\n" + s.hours);
                cell.getStyleClass().addAll("shift-cell", s.cls);
                if (d == today) cell.getStyleClass().add("shift-today");
                cell.setMaxWidth(Double.MAX_VALUE);
                cell.setMaxHeight(Double.MAX_VALUE);
                cell.setAccessibleText(p.name + ", " + mon.plusDays(d).getDayOfMonth() + ": " + s.label);
                if (editable) {
                    cell.setTooltip(new Tooltip("Kliko për ta ndërruar turnin"));
                    cell.setOnAction(e -> { p.week[day] = p.week[day].next(); render.run(); });
                } else {
                    cell.setFocusTraversable(false);
                    cell.setMouseTransparent(true);
                }
                g.add(cell, d + 1, row);
            }
            Label hours = label(p.hours() + "", p.hours() > 40 ? "hours-over" : "td-strong");
            hours.setMaxWidth(Double.MAX_VALUE);
            hours.setAlignment(Pos.CENTER_RIGHT);
            if (p.hours() > 40) hours.setTooltip(new Tooltip("Më shumë se 40 orë: orët shtesë paguhen më shumë"));
            g.add(hours, 8, row);
            row++;
        }
        // how many people on each shift, so a gap is seen at once
        Label cov = label("Mbulimi", "th");
        g.add(cov, 0, row);
        List<Double> perDay = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            final int day = d;
            long m = people.stream().filter(p -> p.week[day] == Shift.MORNING).count();
            long a = people.stream().filter(p -> p.week[day] == Shift.AFTERNOON).count();
            long n = people.stream().filter(p -> p.week[day] == Shift.NIGHT).count();
            perDay.add((double) (m + a + n));
            boolean gap = m == 0 || a == 0;
            Label c = label(m + " · " + a + " · " + n, gap ? "coverage-gap" : "coverage-ok");
            c.setMaxWidth(Double.MAX_VALUE);
            c.setAlignment(Pos.CENTER);
            c.setTooltip(new Tooltip("Mëngjes " + m + " · Pasdite " + a + " · Natë " + n + (gap ? "\nMungon dikush në një turn" : "")));
            g.add(c, d + 1, row);
        }

        HBox legend = new HBox(14);
        for (Shift s : Shift.values()) {
            Region sw = new Region();
            sw.getStyleClass().addAll("shift-swatch", s.cls);
            HBox it = new HBox(6, sw, label(s.label + (s.hours.isEmpty() ? "" : " " + s.hours), "muted-small"));
            it.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(it);
        }
        Node actions = editable ? Kit.button("Publiko orarin", Icon.SEND, "primary-button") : new Region();
        if (actions instanceof Button b) b.setOnAction(e -> Kit.toast(b, "Orari u dërgua te " + people.size() + " punonjës"));
        VBox table = card(16, Layouts.toolbar(legend, editable ? label("Kliko një turn për ta ndërruar", "muted-small") : new Region(), actions),
                new ScrollPane(g) {{ setFitToWidth(true); getStyleClass().add("page-scroll"); setVbarPolicy(ScrollBarPolicy.NEVER); }},
                label("Mbulimi: sa veta në mëngjes · pasdite · natë. E kuqe kur një turn ditor mbetet bosh.", "muted-small"));
        if (!editable) return table;

        List<String> days = List.of("Hën", "Mar", "Mër", "Enj", "Pre", "Sht", "Die");
        Bars chart = new Bars(days, List.of(new Bars.Series("Në punë", "bar-a", perDay)), 0, Math.max(4, people.size()),
                List.of(String.valueOf(Math.max(4, people.size())), String.valueOf(Math.max(4, people.size()) / 2), "0"), v -> (int) v + " veta", today);
        List<String> names = people.stream().map(p -> p.name.split(" ")[0]).toList();
        Bars hours = new Bars(names, List.of(new Bars.Series("Orë", "bar-b", people.stream().map(p -> (double) p.hours()).toList())),
                0, 56, List.of("56", "40", "24", "8", "0"), v -> (int) v + " orë", -1);
        return new VBox(16, table, new Columns(HomePage.STACK, new double[]{1, 1},
                new ChartCard("Sa veta punojnë çdo ditë", "Kjo javë", chart), new ChartCard("Orët e secilit", "Kjo javë", hours)));
    }

    // ------------------------------------------------------------ Rrogat

    private static Node payView(List<Person> people, Runnable render) {
        DataTable<Person> t = new DataTable<>(List.of(
                new Col<>("Punonjësi", 2.4, false, p -> Kit.withAvatar(p.name, p.role)),
                Col.number("Rroga bazë", 1.2, p -> Kit.lek(p.base)),
                Col.number("Orë shtesë", 1.1, p -> p.overtime == 0 ? "–" : p.overtime + " orë · " + Kit.lek(p.overtimePay())),
                Col.number("Bonus", 1.0, p -> p.bonus == 0 ? "–" : Kit.lek(p.bonus)),
                Col.number("Neto (afërsisht)", 1.3, p -> Kit.lek(p.net())),
                new Col<>("Pagesa", 1.3, true, p -> {
                    if (p.paid) return Kit.pill("E paguar", Tone.OK);
                    Button b = Kit.button("Paguaj", null, "mini-button");
                    b.setOnAction(e -> {
                        Kit.toast(b, "Rroga e " + p.name.split(" ")[0] + " u shënua e paguar", () -> { p.paid = false; render.run(); });
                        p.paid = true;
                        render.run();
                    });
                    return b;
                })));
        t.items(people);
        long gross = people.stream().mapToLong(Person::gross).sum();
        long net = people.stream().mapToLong(Person::net).sum();
        long extra = people.stream().mapToLong(p -> p.overtimePay() + p.bonus).sum();
        long paid = people.stream().filter(p -> p.paid).mapToLong(Person::gross).sum();

        List<String> teams = people.stream().map(p -> p.team).distinct().toList();
        List<Double> perTeam = teams.stream().map(tm -> (double) people.stream().filter(p -> p.team.equals(tm)).mapToLong(Person::gross).sum()).toList();
        DonutChart ring = new DonutChart(teams, perTeam, Kit.num(Math.round(gross / 1e5) / 10.0) + " mln", "bruto", 150);
        VBox legend = new VBox(8);
        for (int i = 0; i < teams.size(); i++) {
            Region sw = new Region();
            sw.getStyleClass().addAll("swatch", "slice-" + Math.min(i, 5));
            HBox r = new HBox(8, sw, label(teams.get(i), "legend-name"), hgrow(), label(Kit.lek(perTeam.get(i).longValue()), "legend-pct"));
            r.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(r);
        }
        Region fill = new Region();
        fill.getStyleClass().addAll("hbar-fill", "fill-ok");
        StackPane track = new StackPane(fill);
        track.getStyleClass().addAll("hbar-track", "hbar-big");
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(0.02, paid / (double) Math.max(1, gross))));
        VBox side = card(14, Kit.head("Rrogat e dhjetorit"), new HBox(ring), legend, new Separator(),
                Kit.kv("Bruto", Kit.lek(gross)), Kit.kv("Neto (afërsisht)", Kit.lek(net)), Kit.kv("Shtesa dhe bonuse", Kit.lek(extra)),
                label("Paguar " + Kit.lek(paid) + " nga " + Kit.lek(gross), "muted-small"), track);
        ((HBox) side.getChildren().get(1)).setAlignment(Pos.CENTER);
        Button all = Kit.button("Paguaj të gjithë", Icon.WALLET, "primary-button");
        all.setOnAction(e -> {
            List<Person> unpaid = people.stream().filter(p -> !p.paid).toList();
            if (unpaid.isEmpty()) { Kit.toast(all, "Të gjitha rrogat janë paguar"); return; }
            long sum = unpaid.stream().mapToLong(Person::net).sum();
            if (!Kit.confirm(all, "Paguaj rrogat", unpaid.size() + " punonjës marrin rrogën e muajit, gjithsej rreth " + Kit.lek(sum) + " neto.",
                    "Paguaj " + Kit.lek(sum))) return;
            Kit.toast(all, unpaid.size() + " rroga u shënuan të paguara", () -> { unpaid.forEach(p -> p.paid = false); render.run(); });
            unpaid.forEach(p -> p.paid = true);
            render.run();
        });
        VBox left = card(14, Kit.head("Pagat e muajit", all), t,
                label("Neto është një vlerësim (rreth 20% sigurime dhe tatim). Llogaritja e saktë vjen me backend-in.", "muted-small"));
        return new Columns(HomePage.STACK, new double[]{8.4, 3.6}, left, side);
    }

    private static void addPerson(Node owner, List<Person> people, Runnable render) {
        TextField name = new TextField();
        name.setPromptText("Emri dhe mbiemri");
        TextField role = new TextField();
        role.setPromptText("p.sh. Kamarier");
        ComboBox<String> team = new ComboBox<>();
        people.stream().map(p -> p.team).distinct().forEach(team.getItems()::add);
        team.setEditable(true);
        team.getSelectionModel().selectFirst();
        TextField phone = new TextField();
        phone.setPromptText("+355 6x xxx xxxx");
        TextField pay = new TextField();
        pay.setPromptText("Rroga bazë në muaj");
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(12);
        g.add(Kit.field("Emri", name), 0, 0, 2, 1);
        g.add(Kit.field("Detyra", role), 0, 1);
        g.add(Kit.field("Sektori", team), 1, 1);
        g.add(Kit.field("Telefoni", phone), 0, 2);
        g.add(Kit.field("Rroga", pay), 1, 2);
        if (!Kit.ask(owner, "Punonjës i ri", "Shto punonjës", g, "Shto")) return;
        long base = Kit.parseLek(pay.getText());
        if (name.getText().isBlank() || base <= 0) { Kit.toast(owner, "Shkruaj emrin dhe rrogën"); return; }
        people.add(new Person(name.getText().trim(), role.getText().isBlank() ? "Punonjës" : role.getText().trim(),
                team.getValue() == null ? "Të tjerë" : team.getValue(), phone.getText().trim(), base, 0, 0, false, "MMMMM--"));
        Kit.toast(owner, name.getText().trim() + " u shtua në ekip");
        render.run();
    }
}
