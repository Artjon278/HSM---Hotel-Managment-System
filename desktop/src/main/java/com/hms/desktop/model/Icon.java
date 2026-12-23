package com.hms.desktop.model;

/** Line icons drawn on a 24x24 grid (stroke only), shared by nav and KPI cards. */
public enum Icon {
    HOME("M3 10l9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"),
    CALENDAR("M3 5h18v16H3zM16 3v4M8 3v4M3 10h18"),
    RESERVATIONS("M3 5h18v16H3zM16 3v4M8 3v4M3 10h18M9 15l2 2 4-4"),
    ROOMS("M2 20V8a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v12M2 14h20M6 10h4"),
    TABLE("M3 8h18M5 8v12M19 8v12M8 8V4h8v4"),
    ORDER("M6 2h9l5 5v15H6zM14 2v6h6M10 13h6M10 17h4"),
    KITCHEN("M6 13.9A5 5 0 0 1 7.5 4a5.5 5.5 0 0 1 9 0A5 5 0 0 1 18 13.9V21H6zM6 17h12"),
    MENU("M4 4h16v16H4zM8 8h8M8 12h8M8 16h5"),
    CASH("M2 6h20v12H2zM12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5"),
    MESSAGES("M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"),
    HOUSEKEEPING("M14 4l6 6-9 9H5v-6zM4 20h16"),
    STOCK("M21 8l-9-5-9 5v8l9 5 9-5zM3 8l9 5 9-5M12 13v8"),
    SHIFTS("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18M12 7v5l3 3"),
    STAR("M12 2l3 6 6 .9-4.5 4.3 1 6.3L12 16.5 6.5 19.5l1-6.3L3 8.9 9 8z"),
    STAFF("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8"),
    CHECK_IN("M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4M10 17l5-5-5-5M15 12H3"),
    CHECK_OUT("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"),
    SEARCH("M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14M20 20l-3.5-3.5"),
    BELL("M6 8a6 6 0 1 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0"),
    PLUS("M12 5v14M5 12h14"),
    CHEVRON_DOWN("M6 9l6 6 6-6");

    private final String path;

    Icon(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
