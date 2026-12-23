package com.hms.desktop.ui.pages;

import com.hms.desktop.model.Icon;
import com.hms.desktop.model.Section;
import com.hms.desktop.model.VenueType;
import com.hms.desktop.ui.kit.Kit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * What the Ctrl K palette finds inside the open business: rooms and guests in a hotel, tables
 * and bookings in a restaurant or café, and the menu. Each hit opens a page with its search
 * filled in, so the user lands on the thing they typed.
 */
public final class Finder {

    private Finder() {}

    /** One result: the group it is listed under, what it shows, and the page and search it opens. */
    public record Hit(String group, Icon icon, String title, String sub, Section section, String query) {}

    public static List<Hit> find(VenueType type, Set<Section> open, String q) {
        List<Hit> out = new ArrayList<>();
        if (q == null || q.isBlank()) return out;
        if (type == VenueType.HOTEL) {
            HotelData h = HotelData.get();
            if (open.contains(Section.ROOMS))
                for (HotelData.Room r : h.rooms)
                    if (Kit.matches(q, r.number, "dhoma " + r.number, r.kind))
                        out.add(new Hit("Dhomat", Icon.ROOMS, "Dhoma " + r.number, r.kind + " · " + r.state.label, Section.ROOMS, r.number));
            if (open.contains(Section.RESERVATIONS))
                for (HotelData.Stay s : h.stays)
                    if (s.state != HotelData.StayState.CANCELLED && Kit.matches(q, s.guest, s.code))
                        out.add(new Hit("Mysafirët", Icon.USER, s.guest, "Dhoma " + s.room + " · " + s.state.label + " · "
                                + RoomsPage.DAY.format(s.from) + " – " + RoomsPage.DAY.format(s.to), Section.RESERVATIONS, s.guest));
            if (Kit.matches(q, "check-in mberrijne sot") && open.contains(Section.RESERVATIONS))
                out.add(0, new Hit("Veprime", Icon.CHECK_IN, "Mbërritjet e sotme", h.stays.stream().filter(HotelData.Stay::arrivesToday).count()
                        + " mysafirë presin check-in", Section.RESERVATIONS, ""));
        } else {
            if (open.contains(Section.TABLES)) {
                for (TablesPage.Table t : TablesPage.tablesOf(type))
                    if (Kit.matches(q, t.id, "tavolina " + t.id, t.party == null ? "" : t.party))
                        out.add(new Hit("Tavolinat", Icon.TABLE, "Tavolina " + t.id, t.state.label + (t.party == null || t.party.isBlank() ? "" : " · " + t.party),
                                Section.TABLES, t.id));
            }
            if (open.contains(Section.MENU))
                for (MenuPages.Dish d : MenuPages.menu(type))
                    if (Kit.matches(q, d.name, d.category))
                        out.add(new Hit("Menuja", Icon.MENU, d.name, d.category + " · " + Kit.lek(d.price) + (d.available ? "" : " · E mbaruar"),
                                Section.MENU, d.name));
        }
        return out.size() > 30 ? out.subList(0, 30) : out;
    }
}
