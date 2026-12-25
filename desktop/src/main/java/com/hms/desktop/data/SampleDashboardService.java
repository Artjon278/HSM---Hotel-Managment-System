package com.hms.desktop.data;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.Dashboard.*;
import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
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
            case SERVICE -> service();
        };
    }

    private static Dashboard hotel() {
        return new Dashboard(
                VenueType.HOTEL,
                "Hotel Vjosa · Vlorë",
                "Kërko dhomë, mysafir, rezervim…",
                "Rezervim i ri",
                List.of(nav(Section.HOME), nav(Section.RESERVATIONS), nav(Section.ROOMS),
                        nav(Section.CALENDAR), nav(Section.MESSAGES, 5), nav(Section.HOUSEKEEPING), nav(Section.SHIFTS),
                        manage(Section.STOCK), manage(Section.FINANCE), manage(Section.REVIEWS),
                        manage(Section.STAFF)),
                List.of(new Kpi("Rezervime të reja", "296", Icon.CALENDAR, up("8,7%"), VS_LAST_WEEK, List.of(34, 38, 36, 41, 40, 47, 60)),
                        new Kpi("Check-in", "84", Icon.CHECK_IN, up("3,6%"), VS_LAST_WEEK, List.of(10, 12, 11, 9, 13, 14, 15)),
                        new Kpi("Check-out", "71", Icon.CHECK_OUT, down("1,1%"), VS_LAST_WEEK, List.of(12, 11, 10, 11, 9, 9, 9)),
                        new Kpi("Të ardhurat", "2,31 mln L", Icon.CASH, up("5,7%"), VS_LAST_WEEK, List.of(28, 30, 29, 33, 34, 37, 40))),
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
                List.of(nav(Section.HOME), nav(Section.TABLES, 4),
                        nav(Section.ORDERS), nav(Section.KITCHEN), nav(Section.SHIFTS), manage(Section.MENU),
                        manage(Section.STOCK), manage(Section.STAFF), manage(Section.FINANCE),
                        manage(Section.REVIEWS)),
                List.of(new Kpi("Rezervime të reja", "184", Icon.CALENDAR, up("6,2%"), VS_LAST_WEEK, List.of(20, 22, 21, 25, 24, 30, 42)),
                        new Kpi("Mysafirë sot", "236", Icon.CHECK_IN, up("4,1%"), VS_LAST_MONDAY, List.of(180, 196, 170, 210, 228, 260, 236)),
                        new Kpi("Llogari të mbyllura", "142", Icon.CHECK_OUT, down("2,3%"), VS_LAST_MONDAY, List.of(150, 148, 151, 146, 145, 143, 142)),
                        new Kpi("Të ardhurat", "486.000 L", Icon.CASH, up("5,7%"), VS_LAST_WEEK, List.of(61, 65, 63, 69, 71, 76, 81))),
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
                List.of(nav(Section.HOME), nav(Section.TABLES), nav(Section.ORDERS, 3),
                        nav(Section.REGISTER), nav(Section.SHIFTS), manage(Section.MENU),
                        manage(Section.STOCK), manage(Section.STAFF), manage(Section.FINANCE),
                        manage(Section.REVIEWS)),
                List.of(new Kpi("Porosi të reja", "412", Icon.ORDER, up("9,4%"), VS_LAST_MONDAY, List.of(352, 371, 365, 388, 379, 401, 412)),
                        new Kpi("Tavolina të hapura", "14", Icon.CHECK_IN, new Trend("+2", true), "më shumë se dje", List.of(8, 10, 9, 11, 12, 12, 14)),
                        new Kpi("Llogari të mbyllura", "388", Icon.CHECK_OUT, up("7,8%"), VS_LAST_MONDAY, List.of(330, 347, 341, 360, 355, 372, 388)),
                        new Kpi("Të ardhurat", "214.000 L", Icon.CASH, down("1,9%"), VS_LAST_WEEK, List.of(32, 31, 33, 30, 30, 29, 29))),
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

    /** A service business (barber, salon…): its own service page stands in for rooms or tables. */
    private static Dashboard service() {
        return new Dashboard(
                VenueType.SERVICE,
                "Berber Arti · Tiranë",
                "Kërko klient, shitje…",
                "Shitje e re",
                List.of(nav(Section.HOME), nav(Section.SERVICE), nav(Section.SHIFTS),
                        manage(Section.STOCK), manage(Section.STAFF), manage(Section.FINANCE), manage(Section.REVIEWS)),
                List.of(new Kpi("Klientë sot", "38", Icon.USER, up("6,1%"), VS_LAST_MONDAY, List.of(28, 31, 30, 33, 34, 36, 38)),
                        new Kpi("Me termin", "24", Icon.CALENDAR, up("4,0%"), VS_LAST_MONDAY, List.of(18, 19, 20, 21, 22, 23, 24)),
                        new Kpi("Pa termin", "14", Icon.CHECK_IN, down("2,0%"), VS_LAST_MONDAY, List.of(16, 15, 15, 14, 15, 14, 14)),
                        new Kpi("Të ardhurat", "46.500 L", Icon.CASH, up("5,2%"), VS_LAST_MONDAY, List.of(72, 76, 80, 82, 84, 88, 93))),
                new Occupancy("Gjendja e vendeve", "6 vende", List.of(
                        new Segment("Të zëna", 4, Tone.ACCENT), new Segment("Të lira", 2, Tone.FREE))),
                new Revenue(MONTHS, List.of(0.9, 1.0, 1.1, 1.05, 1.2, 1.35), 2,
                        List.of("2 mln", "1,5 mln", "1 mln", "0,5 mln"), "1,35 mln L"),
                new Activity("Klientët", "Me termin", "Pa termin", DAYS,
                        List.of(18, 20, 19, 22, 26, 30, 24), List.of(10, 12, 9, 11, 14, 18, 14), 30),
                new Channels("Si erdhën klientët", "38", "klientë", List.of(
                        new Share("Me termin", 63), new Share("Pa termin", 37))),
                new RatingSummary(4.8, "Shkëlqyer", "nga 212 vlerësime", List.of(
                        new Rating("Puna", 4.9), new Rating("Sjellja", 4.8), new Rating("Pastërtia", 4.7),
                        new Rating("Koha e pritjes", 4.5), new Rating("Çmimi", 4.6))),
                List.of(new TaskItem("Sot, 09:00", "Recepsioni", "Konfirmo terminet e pasdites"),
                        new TaskItem("Sot, 13:00", "Stafi", "Pastro dhe dezinfekto veglat"),
                        new TaskItem("Nesër, 10:00", "Menaxheri", "Porosit produkte për flokët")));
    }

    private static final String DAILY = "Puna e ditës";
    private static final String MANAGE = "Menaxhimi";

    private static NavItem nav(Section section) {
        return new NavItem(DAILY, section, 0);
    }

    private static NavItem nav(Section section, int badge) {
        return new NavItem(DAILY, section, badge);
    }

    private static NavItem manage(Section section) {
        return new NavItem(MANAGE, section, 0);
    }
}
