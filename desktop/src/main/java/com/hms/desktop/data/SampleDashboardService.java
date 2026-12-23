package com.hms.desktop.data;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.Dashboard.*;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.VenueType;

import java.util.List;

import static com.hms.desktop.model.Dashboard.Trend.down;
import static com.hms.desktop.model.Dashboard.Trend.up;

/** The sample numbers from the admin dashboard design. Amounts are in lekë. */
public final class SampleDashboardService implements DashboardService {

    private static final List<String> MONTHS = List.of("Korr", "Gush", "Sht", "Tet", "Nën", "Dhj");
    private static final List<String> DAYS = List.of("Hën", "Mar", "Mër", "Enj", "Pre", "Sht", "Die");
    private static final String VS_LAST_WEEK = "nga java e kaluar";
    private static final String VS_LAST_MONDAY = "nga e hëna e kaluar";

    @Override
    public Dashboard load(VenueType type) {
        return switch (type) {
            case HOTEL -> hotel();
            case RESTAURANT -> restaurant();
            case CAFE_BAR -> cafeBar();
        };
    }

    private static Dashboard hotel() {
        return new Dashboard(
                VenueType.HOTEL,
                "Hotel Vjosa · Vlorë",
                "Kërko dhomë, mysafir, rezervim…",
                "Rezervim i ri",
                List.of(nav("Kreu", Icon.HOME), nav("Rezervimet", Icon.RESERVATIONS), nav("Dhomat", Icon.ROOMS),
                        nav("Mesazhet", Icon.MESSAGES, 7), nav("Pastrimi", Icon.HOUSEKEEPING), nav("Stoku", Icon.STOCK),
                        nav("Kalendari", Icon.CALENDAR), nav("Financat", Icon.CASH), nav("Vlerësimet", Icon.STAR),
                        nav("Stafi", Icon.STAFF)),
                List.of(new Kpi("Rezervime të reja", "296", Icon.CALENDAR, up("8,7%"), VS_LAST_WEEK),
                        new Kpi("Check-in", "84", Icon.CHECK_IN, up("3,6%"), VS_LAST_WEEK),
                        new Kpi("Check-out", "71", Icon.CHECK_OUT, down("1,1%"), VS_LAST_WEEK),
                        new Kpi("Të ardhurat totale", "2,31 mln L", Icon.CASH, up("5,7%"), VS_LAST_WEEK)),
                new Occupancy("Disponueshmëria e dhomave", "62 dhoma", List.of(
                        new Segment("Të zëna", 38, Tone.ACCENT), new Segment("Të rezervuara", 9, Tone.BUTTON),
                        new Segment("Të lira", 11, Tone.FREE), new Segment("Jo gati", 4, Tone.IDLE))),
                new Revenue(MONTHS, List.of(5.8, 6.4, 4.1, 2.6, 1.9, 2.3), 8,
                        List.of("8 mln", "6 mln", "4 mln", "2 mln"), "6,4 mln L"),
                new Activity("Rezervimet", "Të rezervuara", "Të anuluara", DAYS,
                        List.of(32, 41, 28, 45, 52, 60, 38), List.of(3, 5, 2, 4, 6, 3, 4), 60),
                new Channels("Rezervimet sipas platformës", "296", "rezervime", List.of(
                        new Share("Direkt", 48), new Share("Booking.com", 27), new Share("Airbnb", 14),
                        new Share("Expedia", 7), new Share("Të tjera", 4))),
                new RatingSummary(4.6, "Shumë mirë", "nga 1.248 vlerësime", List.of(
                        new Rating("Ambientet", 4.4), new Rating("Pastërtia", 4.7), new Rating("Shërbimi", 4.6),
                        new Rating("Komoditeti", 4.8), new Rating("Vendndodhja", 4.5))),
                List.of(new TaskItem("Sot, 09:30", "Recepsioni", "Përgatit sallën e konferencave B për takimin e orës 10:00"),
                        new TaskItem("Sot, 12:00", "Pastrimi", "Rimbush furnizimet e pastrimit në katin e 3-të"),
                        new TaskItem("Nesër, 08:00", "Mirëmbajtja", "Kontrollo dhe pastro pishinën"),
                        new TaskItem("Nesër, 14:00", "Recepsioni", "Konfirmo grupin prej 12 mysafirësh për 24 dhjetor")));
    }

    private static Dashboard restaurant() {
        return new Dashboard(
                VenueType.RESTAURANT,
                "Restorant Deti · Durrës",
                "Kërko tavolinë, rezervim, pjatë…",
                "Rezervim i ri",
                List.of(nav("Kreu", Icon.HOME), nav("Rezervimet", Icon.RESERVATIONS, 4), nav("Tavolinat", Icon.TABLE),
                        nav("Porositë", Icon.ORDER), nav("Kuzhina", Icon.KITCHEN), nav("Menuja", Icon.MENU),
                        nav("Stoku", Icon.STOCK), nav("Stafi", Icon.STAFF), nav("Financat", Icon.CASH),
                        nav("Vlerësimet", Icon.STAR)),
                List.of(new Kpi("Rezervime të reja", "184", Icon.CALENDAR, up("6,2%"), VS_LAST_WEEK),
                        new Kpi("Mysafirë sot", "236", Icon.CHECK_IN, up("4,1%"), VS_LAST_MONDAY),
                        new Kpi("Llogari të mbyllura", "142", Icon.CHECK_OUT, down("2,3%"), VS_LAST_MONDAY),
                        new Kpi("Të ardhurat totale", "486.000 L", Icon.CASH, up("5,7%"), VS_LAST_WEEK)),
                new Occupancy("Gjendja e tavolinave", "36 tavolina", List.of(
                        new Segment("Të zëna", 18, Tone.ACCENT), new Segment("Të rezervuara", 6, Tone.BUTTON),
                        new Segment("Të lira", 10, Tone.FREE), new Segment("Për pastrim", 2, Tone.IDLE))),
                new Revenue(MONTHS, List.of(11.6, 12.8, 8.2, 5.2, 3.8, 4.6), 16,
                        List.of("16 mln", "12 mln", "8 mln", "4 mln"), "12,8 mln L"),
                new Activity("Rezervimet e tavolinave", "Të rezervuara", "Të anuluara", DAYS,
                        List.of(32, 41, 28, 45, 52, 60, 38), List.of(3, 5, 2, 4, 6, 3, 4), 60),
                new Channels("Rezervimet sipas kanalit", "184", "rezervime", List.of(
                        new Share("Telefon", 41), new Share("Pa rezervim", 27), new Share("Instagram", 14),
                        new Share("Google", 11), new Share("Faqja", 7))),
                new RatingSummary(4.5, "Shumë mirë", "nga 862 vlerësime", List.of(
                        new Rating("Ushqimi", 4.7), new Rating("Shërbimi", 4.5), new Rating("Ambienti", 4.6),
                        new Rating("Pastërtia", 4.4), new Rating("Vlera", 4.2))),
                List.of(new TaskItem("Sot, 10:00", "Kuzhina", "Porosit peshk dhe perime të freskëta për fundjavën"),
                        new TaskItem("Sot, 16:00", "Salla", "Përgatit tavolinën për 12 persona, ora 20:00"),
                        new TaskItem("Sot, 23:00", "Kuzhina", "Kontrollo temperaturën e frigoriferëve"),
                        new TaskItem("Nesër, 11:00", "Menaxheri", "Trajno kamarierin e ri në app-in e porosive")));
    }

    private static Dashboard cafeBar() {
        return new Dashboard(
                VenueType.CAFE_BAR,
                "Kafe Agimi · Shkodër",
                "Kërko tavolinë, porosi, artikull…",
                "Porosi e re",
                List.of(nav("Kreu", Icon.HOME), nav("Tavolinat", Icon.TABLE), nav("Porositë", Icon.ORDER, 3),
                        nav("Arka", Icon.CASH), nav("Menuja", Icon.MENU), nav("Stoku", Icon.STOCK),
                        nav("Turnet", Icon.SHIFTS), nav("Stafi", Icon.STAFF), nav("Financat", Icon.CASH),
                        nav("Vlerësimet", Icon.STAR)),
                List.of(new Kpi("Porosi të reja", "412", Icon.ORDER, up("9,4%"), VS_LAST_MONDAY),
                        new Kpi("Tavolina të hapura", "14", Icon.CHECK_IN, new Trend("+2", true), "më shumë se dje"),
                        new Kpi("Llogari të mbyllura", "388", Icon.CHECK_OUT, up("7,8%"), VS_LAST_MONDAY),
                        new Kpi("Të ardhurat totale", "214.000 L", Icon.CASH, down("1,9%"), VS_LAST_WEEK)),
                new Occupancy("Gjendja e tavolinave", "28 tavolina", List.of(
                        new Segment("Të zëna", 14, Tone.ACCENT), new Segment("Presin porosinë", 3, Tone.BUTTON),
                        new Segment("Të lira", 9, Tone.FREE), new Segment("Për pastrim", 2, Tone.IDLE))),
                new Revenue(MONTHS, List.of(2.9, 3.2, 2.05, 1.3, 0.95, 1.15), 4,
                        List.of("4 mln", "3 mln", "2 mln", "1 mln"), "3,2 mln L"),
                new Activity("Porositë", "Në lokal", "Me marrje", DAYS,
                        List.of(64, 82, 56, 90, 104, 120, 76), List.of(6, 10, 4, 8, 12, 6, 8), 120),
                new Channels("Porositë sipas kanalit", "412", "porosi", List.of(
                        new Share("Në tavolinë", 58), new Share("Në banak", 22), new Share("Me marrje", 12),
                        new Share("Wolt", 6), new Share("Të tjera", 2))),
                new RatingSummary(4.7, "Shkëlqyer", "nga 534 vlerësime", List.of(
                        new Rating("Kafeja, pijet", 4.8), new Rating("Shërbimi", 4.7), new Rating("Ambienti", 4.6),
                        new Rating("Pastërtia", 4.5), new Rating("Shpejtësia", 4.7))),
                List.of(new TaskItem("Sot, 07:00", "Banaku", "Ndërro filtrin e makinës së kafesë"),
                        new TaskItem("Sot, 11:00", "Menaxheri", "Porosit qumësht dhe kokrra kafeje për javën"),
                        new TaskItem("Sot, 15:00", "Arka", "Mbyll turnin e mëngjesit dhe numëro arkën"),
                        new TaskItem("Nesër, 09:00", "Banaku", "Kontrollo printerin e banakut")));
    }

    private static NavItem nav(String label, Icon icon) {
        return new NavItem(label, icon, 0);
    }

    private static NavItem nav(String label, Icon icon, int badge) {
        return new NavItem(label, icon, badge);
    }
}
