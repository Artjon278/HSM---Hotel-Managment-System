package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.Section;
import com.hms.desktop.ui.kit.Kit;

import java.util.function.Consumer;

/**
 * Builds the page for a section. Every page except Kreu uses sample data that lives in its
 * own class; buttons change that data on screen only, nothing is saved yet.
 */
public final class Pages {

    private Pages() {}

    /** {@code go} opens another section, for links between pages. */
    public static PageSpec create(Section s, Dashboard d, Consumer<Section> go) {
        return switch (s) {
            case HOME -> {
                HomePage home = new HomePage(d, go);
                yield PageSpec.of("Kreu", home)
                        .search(d.searchHint(), q -> {})
                        .action(d.primaryAction(), () -> {
                            switch (d.type()) {
                                case HOTEL -> go.accept(Section.RESERVATIONS);
                                case RESTAURANT -> go.accept(Section.TABLES);
                                case CAFE_BAR -> go.accept(Section.REGISTER);
                            }
                        });
            }
            case RESERVATIONS -> ReservationsPage.create(go);
            case ROOMS -> RoomsPage.create(go);
            case TABLES -> TablesPage.create(d.type(), go);
            case CALENDAR -> CalendarPage.create(go);
            case SHIFTS -> StaffPage.schedule(d.type());
            case HOUSEKEEPING -> HousekeepingPage.create(go);
            case ORDERS -> BoardPages.orders(d.type());
            case KITCHEN -> KitchenPage.create();
            case MESSAGES -> MessagesPage.create(go);
            case STOCK -> StockPage.create(d.type());
            case STAFF -> StaffPage.create(d.type());
            case FINANCE -> FinancePage.create(d.type());
            case REVIEWS -> ReviewsPage.create(d);
            case MENU -> MenuPages.menuPage(d.type());
            case REGISTER -> MenuPages.register();
            case SERVICE -> {
                var ws = com.hms.desktop.data.Workspace.get();
                var b = ws.currentProperty().get();
                String name = ws.openServiceProperty().get();
                var sv = ws.services(b).stream().filter(x -> x.name().equals(name)).findFirst()
                        .orElse(ws.services(b).isEmpty() ? new com.hms.desktop.model.Service(name, 0) : ws.services(b).get(0));
                yield ServicePage.create(b.name(), sv);
            }
        };
    }
}
