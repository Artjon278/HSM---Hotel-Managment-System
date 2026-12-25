package com.hms.desktop.model;

import java.util.List;

/**
 * Everything the home dashboard shows for one venue. Plain data so it can come from
 * the sample provider today and from the backend API later.
 */
public record Dashboard(
        VenueType type,
        String venueName,
        String searchHint,
        String primaryAction,
        List<NavItem> nav,
        List<Kpi> kpis,
        Occupancy occupancy,
        Revenue revenue,
        Activity activity,
        Channels channels,
        RatingSummary rating,
        List<TaskItem> tasks) {

    /** The same dashboard under another business's name (a business the user added). */
    public Dashboard named(String name) {
        return new Dashboard(type, name, searchHint, primaryAction, nav, kpis, occupancy, revenue,
                activity, channels, rating, tasks);
    }

    /** Sidebar entry. {@code group} is the heading it sits under; {@code badge} 0 means no badge. */
    public record NavItem(String group, Section section, int badge) {
        public String label() { return section.label(); }
        public Icon icon() { return section.icon(); }
    }

    /** Headline number. {@code week} holds the last seven daily values, drawn as a small line. */
    public record Kpi(String label, String value, Icon icon, Trend trend, String note, List<Integer> week) {}

    /** {@code positive} decides the colour (green or red), not the arrow text. */
    public record Trend(String text, boolean positive) {
        public static Trend up(String pct) { return new Trend("↑ " + pct, true); }
        public static Trend down(String pct) { return new Trend("↓ " + pct, false); }
    }

    /** Room or table availability, split into states. */
    public record Occupancy(String title, String total, List<Segment> segments) {}

    public record Segment(String label, int count, Tone tone) {}

    /** How a segment is coloured: by the palette's accent or button colour, or a fixed status colour. */
    public enum Tone { ACCENT, BUTTON, FREE, IDLE }

    /**
     * Monthly revenue. {@code values} are in the same unit as {@code axisMax}; the axis labels
     * are the four gridlines from top to bottom.
     */
    public record Revenue(List<String> months, List<Double> values, double axisMax,
                          List<String> axisLabels, String peakLabel) {}

    /** Two daily series (e.g. booked vs cancelled) for the last 7 days. */
    public record Activity(String title, String seriesA, String seriesB, List<String> days,
                           List<Integer> a, List<Integer> b, int axisMax) {}

    public record Channels(String title, String total, String unit, List<Share> shares) {}

    public record Share(String name, int percent) {}

    public record RatingSummary(double score, String verdict, String reviews, List<Rating> parts) {}

    public record Rating(String label, double value) {}

    public record TaskItem(String when, String who, String text, String note) {
        public TaskItem(String when, String who, String text) { this(when, who, text, ""); }
    }
}
