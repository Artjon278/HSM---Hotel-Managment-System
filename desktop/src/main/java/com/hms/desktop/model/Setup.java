package com.hms.desktop.model;

import java.util.ArrayList;
import java.util.List;

/**
 * What the owner fills in right after adding a business: the first stock, how clients reach them
 * and the ready replies, and the fixed costs of the month. Every list may be empty: empty means
 * "not entered yet", and the pages then keep their examples. Nothing here is ever a made-up figure:
 * a number the user left blank is kept as -1 and shown as missing.
 */
public final class Setup {

    /** One stock item: quantity is required, minimum and price may be -1 (not given). */
    public record Stock(String name, String category, String unit, int qty, int min, long price) {}

    /** A way clients reach the business: "WhatsApp" → "+355 69 …". */
    public record Channel(String name, String value) {}

    /** A fixed monthly cost: "Qiraja" → 120 000 L. */
    public record Cost(String name, long amount) {}

    public final List<Stock> stock = new ArrayList<>();
    public final List<Channel> channels = new ArrayList<>();
    public final List<String> replies = new ArrayList<>();
    public final List<Cost> costs = new ArrayList<>();

    public boolean isEmpty() {
        return stock.isEmpty() && channels.isEmpty() && replies.isEmpty() && costs.isEmpty();
    }

    public Setup copy() {
        Setup s = new Setup();
        s.stock.addAll(stock);
        s.channels.addAll(channels);
        s.replies.addAll(replies);
        s.costs.addAll(costs);
        return s;
    }

    // ---- saving: sections split by \u001E, rows by \u001D, fields by \u001F ----
    private static final String SEC = "\u001E", ROW = "\u001D", FLD = "\u001F";

    public String encode() {
        List<String> st = stock.stream().map(x -> String.join(FLD, clean(x.name()), clean(x.category()), clean(x.unit()),
                String.valueOf(x.qty()), String.valueOf(x.min()), String.valueOf(x.price()))).toList();
        List<String> ch = channels.stream().map(x -> clean(x.name()) + FLD + clean(x.value())).toList();
        List<String> re = replies.stream().map(Setup::clean).toList();
        List<String> co = costs.stream().map(x -> clean(x.name()) + FLD + x.amount()).toList();
        return String.join(SEC, String.join(ROW, st), String.join(ROW, ch), String.join(ROW, re), String.join(ROW, co));
    }

    public static Setup decode(String raw) {
        Setup s = new Setup();
        if (raw == null || raw.isEmpty()) return s;
        String[] sec = raw.split(SEC, -1);
        try {
            for (String r : rows(sec, 0)) {
                String[] f = r.split(FLD, -1);
                if (f.length >= 6) s.stock.add(new Stock(f[0], f[1], f[2], Integer.parseInt(f[3]), Integer.parseInt(f[4]), Long.parseLong(f[5])));
            }
            for (String r : rows(sec, 1)) {
                String[] f = r.split(FLD, -1);
                if (f.length >= 2) s.channels.add(new Channel(f[0], f[1]));
            }
            s.replies.addAll(rows(sec, 2));
            for (String r : rows(sec, 3)) {
                String[] f = r.split(FLD, -1);
                if (f.length >= 2) s.costs.add(new Cost(f[0], Long.parseLong(f[1])));
            }
        } catch (NumberFormatException ignored) {
            // a damaged entry: keep what was read
        }
        return s;
    }

    private static List<String> rows(String[] sec, int i) {
        if (i >= sec.length || sec[i].isEmpty()) return List.of();
        return List.of(sec[i].split(ROW, -1));
    }

    private static String clean(String v) {
        return v == null ? "" : v.replace(SEC, " ").replace(ROW, " ").replace(FLD, " ").replace('\n', ' ').trim();
    }
}
