package com.hms.desktop.model;

/** Every page the sidebar can open. Each venue type shows its own subset (see the dashboard's nav). */
public enum Section {
    HOME("Kreu", Icon.HOME),
    RESERVATIONS("Rezervimet", Icon.RESERVATIONS),
    ROOMS("Dhomat", Icon.ROOMS),
    TABLES("Tavolinat", Icon.TABLE),
    CALENDAR("Kalendari", Icon.CALENDAR),
    ORDERS("Porositë", Icon.ORDER),
    KITCHEN("Kuzhina", Icon.KITCHEN),
    REGISTER("Arka", Icon.REGISTER),
    SHIFTS("Orari", Icon.SHIFTS),
    MESSAGES("Mesazhet", Icon.MESSAGES),
    HOUSEKEEPING("Pastrimi", Icon.HOUSEKEEPING),
    MENU("Menuja", Icon.MENU),
    STOCK("Stoku", Icon.STOCK),
    FINANCE("Financat", Icon.CASH),
    REVIEWS("Vlerësimet", Icon.STAR),
    STAFF("Stafi", Icon.STAFF),
    /** A service the owner added; which one is in Workspace.openService. */
    SERVICE("Shërbimi", Icon.PIN);

    private final String label;
    private final Icon icon;

    /** Money, people, stock and reviews: only the owner opens these. */
    public boolean ownerOnly() {
        return this == STOCK || this == FINANCE || this == REVIEWS || this == STAFF;
    }

    /** "Orari": staff see the week's schedule here; the owner edits it inside Stafi. */
    public boolean staffOnly() {
        return this == SHIFTS;
    }

    public boolean visibleTo(Role role) {
        return role == Role.OWNER ? !staffOnly() : !ownerOnly();
    }

    Section(String label, Icon icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() { return label; }
    public Icon icon() { return icon; }
}
