package com.hms.desktop.ui.pages;

import com.hms.desktop.ui.kit.Kit.Tone;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Sample rooms and stays for the hotel, shared by Dhomat, Rezervimet, Kalendari and Pastrimi,
 * so that a check-out on one page shows up on the others. Lives for one run of the app.
 */
final class HotelData {

    enum RoomState {
        FREE("E lirë", Tone.OK), OCCUPIED("E zënë", Tone.DANGER), RESERVED("E rezervuar", Tone.WARN), DIRTY("Jo gati", Tone.NEUTRAL);
        final String label;
        final Tone tone;
        RoomState(String label, Tone tone) { this.label = label; this.tone = tone; }
    }

    /** Where a stay is now. Colours on the calendar: left red, in the house yellow, coming green. */
    enum StayState {
        PENDING("Në pritje", Tone.INFO), CONFIRMED("Konfirmuar", Tone.OK), IN_HOUSE("Brenda", Tone.WARN),
        LEFT("Iku", Tone.DANGER), CANCELLED("Anuluar", Tone.NEUTRAL);
        final String label;
        final Tone tone;
        StayState(String label, Tone tone) { this.label = label; this.tone = tone; }
    }

    enum Clean { NONE, QUEUE, WORKING, DONE }

    static final class Room {
        final String number, kind;
        final int floor, beds;
        final long price;
        RoomState state;
        Clean clean = Clean.NONE;
        /** Stay-over rooms get a daily clean; rooms after a check-out a full one. */
        boolean daily;
        String cleaner;
        LocalTime cleanStart;
        Room(String number, String kind, int floor, int beds, long price, RoomState state) {
            this.number = number; this.kind = kind; this.floor = floor; this.beds = beds; this.price = price; this.state = state;
        }
    }

    static final class Stay {
        final String code, guest, channel, phone, country;
        String room;
        LocalDate from, to;
        final int guests;
        final long total;
        StayState state;
        String note;
        Stay(String code, String guest, String country, String room, LocalDate from, LocalDate to, int guests,
             String channel, long total, StayState state, String phone, String note) {
            this.code = code; this.guest = guest; this.country = country; this.room = room; this.from = from; this.to = to;
            this.guests = guests; this.channel = channel; this.total = total; this.state = state; this.phone = phone; this.note = note;
        }
        int nights() { return (int) java.time.temporal.ChronoUnit.DAYS.between(from, to); }
        boolean arrivesToday() { return from.equals(TODAY) && (state == StayState.CONFIRMED || state == StayState.PENDING); }
        boolean leavesToday() { return to.equals(TODAY) && state == StayState.IN_HOUSE; }
    }

    static final LocalDate TODAY = LocalDate.now();
    private static final java.util.Map<com.hms.desktop.model.Business, HotelData> BY_BUSINESS = new java.util.HashMap<>();

    final List<Room> rooms = new ArrayList<>();
    final List<Stay> stays = new ArrayList<>();
    static final List<String> CLEANERS = List.of("Mira", "Teuta", "Arta");

    /** The open hotel's rooms and stays, built from the size the user gave when adding it. */
    static HotelData get() {
        com.hms.desktop.model.Business b = com.hms.desktop.data.Workspace.get().currentProperty().get();
        if (b == null || b.type() != com.hms.desktop.model.VenueType.HOTEL)
            b = new com.hms.desktop.model.Business("Hotel", com.hms.desktop.model.VenueType.HOTEL, "", "", "", 4, 14, 0);
        return BY_BUSINESS.computeIfAbsent(b, x -> new HotelData(com.hms.desktop.data.Workspace.get().floorPlan(x)));
    }

    private static final String[] NAMES = {"Elira Hoxha", "Marco Bianchi", "Dritan Leka", "Anna Kowalska", "Ilir Daci",
            "Jonida Prifti", "Paul Martin", "Erjon Hysa", "Lea Fischer", "Gent Rama", "Nora Ademi", "Kevin O'Brien",
            "Sofia Rossi", "Arben Muça", "Klara Novak", "Besnik Gjoka", "Emma Laurent", "Luan Shehu", "Hana Berisha",
            "Tom Becker", "Mirela Topi", "Jan de Vries", "Ornela Çela", "Lukas Weber", "Albana Kola", "Pablo Ruiz"};
    private static final String[] COUNTRY = {"Shqipëri", "Itali", "Shqipëri", "Poloni", "Kosovë", "Shqipëri", "Francë",
            "Shqipëri", "Gjermani", "Kosovë", "Maqedoni e Veriut", "Irlandë", "Itali", "Shqipëri", "Çeki", "Shqipëri",
            "Francë", "Kosovë", "Kosovë", "Gjermani", "Shqipëri", "Holandë", "Shqipëri", "Austri", "Shqipëri", "Spanjë"};
    private static final String[] CHANNELS = {"Direkt", "Booking.com", "Direkt", "Airbnb", "Booking.com", "Telefon", "Expedia"};

    private HotelData(int[] plan) {
        // about 61% taken, 15% booked for today, 18% free and 6% waiting for a clean
        int floorCount = plan.length;
        int total = java.util.Arrays.stream(plan).sum();
        int dirty = Math.max(total >= 4 ? 1 : 0, Math.round(total * 0.06f));
        int reserved = Math.max(total >= 3 ? 1 : 0, Math.round(total * 0.15f));
        int free = Math.max(1, Math.round(total * 0.18f));
        int occupied = Math.max(0, total - dirty - reserved - free);
        RoomState[] pattern = new RoomState[total];
        int k = 0;
        for (int i = 0; i < occupied; i++) pattern[k++] = RoomState.OCCUPIED;
        for (int i = 0; i < reserved; i++) pattern[k++] = RoomState.RESERVED;
        for (int i = 0; i < free && k < total; i++) pattern[k++] = RoomState.FREE;
        for (int i = 0; i < dirty && k < total; i++) pattern[k++] = RoomState.DIRTY;
        while (k < total) pattern[k++] = RoomState.FREE;
        java.util.Collections.shuffle(java.util.Arrays.asList(pattern), new java.util.Random(7));

        k = 0;
        for (int f = 0; f < floorCount; f++) {
            int roomsPerFloor = plan[f];
            for (int r = 1; r <= roomsPerFloor; r++) {
                boolean suite = floorCount > 1 && f == floorCount - 1 && r <= Math.max(1, roomsPerFloor / 4);
                String kind = suite ? "Suitë" : r % 5 == 0 ? "Familjare" : r % 3 == 0 ? "Teke" : "Dyshe";
                int beds = switch (kind) { case "Teke" -> 1; case "Familjare" -> 4; case "Suitë" -> 3; default -> 2; };
                long price = switch (kind) { case "Teke" -> 5_500; case "Familjare" -> 11_000; case "Suitë" -> 16_000; default -> 8_000; };
                rooms.add(new Room(String.valueOf((f + 1) * 100 + r), kind, f + 1, beds, price, pattern[k++]));
            }
        }

        int code = 4100;
        int n = 0;
        for (Room room : rooms) {
            int i = n++;
            String guest = NAMES[i % NAMES.length];
            String country = COUNTRY[i % COUNTRY.length];
            String channel = CHANNELS[i % CHANNELS.length];
            String phone = "+355 69 " + (200 + i * 7 % 700) + " " + (1000 + i * 37 % 9000);
            switch (room.state) {
                case OCCUPIED -> {
                    LocalDate from = TODAY.minusDays(1 + i % 4);
                    LocalDate to = TODAY.plusDays(i % 6 == 0 ? 0 : 1 + i % 4);
                    stays.add(stay(code++, guest, country, room, from, to, channel, StayState.IN_HOUSE, phone, i));
                    room.daily = i % 3 == 0 && !to.equals(TODAY);
                    if (room.daily) room.clean = Clean.QUEUE;
                }
                case RESERVED -> stays.add(stay(code++, guest, country, room, TODAY, TODAY.plusDays(2 + i % 4), channel,
                        i % 4 == 0 ? StayState.PENDING : StayState.CONFIRMED, phone, i));
                case DIRTY -> {
                    stays.add(stay(code++, guest, country, room, TODAY.minusDays(3 + i % 3), TODAY, channel, StayState.LEFT, phone, i));
                    room.clean = Clean.QUEUE;
                    // the next guest comes today: this room has to be cleaned first
                    if (i % 2 == 0) stays.add(stay(code++, NAMES[(i + 3) % NAMES.length], COUNTRY[(i + 3) % COUNTRY.length], room,
                            TODAY, TODAY.plusDays(2), CHANNELS[(i + 1) % CHANNELS.length], StayState.CONFIRMED, phone, i + 3));
                }
                case FREE -> {
                    // some free rooms have someone coming later this week
                    if (i % 2 == 0) stays.add(stay(code++, guest, country, room, TODAY.plusDays(1 + i % 5),
                            TODAY.plusDays(3 + i % 5), channel, i % 3 == 0 ? StayState.PENDING : StayState.CONFIRMED, phone, i));
                }
            }
            // the next guest after the current one, so the week ahead is not empty
            if ((room.state == RoomState.OCCUPIED || room.state == RoomState.RESERVED) && i % 3 != 2) {
                LocalDate after = stays.stream().filter(x -> x.room.equals(room.number)).map(x -> x.to)
                        .max(Comparator.naturalOrder()).orElse(TODAY);
                LocalDate from = after.plusDays(i % 2);
                stays.add(stay(code++, NAMES[(i + 11) % NAMES.length], COUNTRY[(i + 11) % COUNTRY.length], room, from,
                        from.plusDays(2 + i % 3), CHANNELS[(i + 5) % CHANNELS.length],
                        i % 5 == 0 ? StayState.PENDING : StayState.CONFIRMED, phone, i + 11));
            }
            // last week's guests, so the calendar shows who has left
            if (i % 2 == 1) {
                LocalDate first = stays.stream().filter(x -> x.room.equals(room.number)).map(x -> x.from)
                        .min(Comparator.naturalOrder()).orElse(TODAY);
                LocalDate to = (first.isAfter(TODAY) ? TODAY : first).minusDays(1 + i % 2);
                stays.add(stay(code++, NAMES[(i + 7) % NAMES.length], COUNTRY[(i + 7) % COUNTRY.length], room,
                        to.minusDays(2 + i % 3), to, CHANNELS[(i + 3) % CHANNELS.length], StayState.LEFT, phone, i + 3));
            }
        }
        // one room started and one finished this morning
        rooms.stream().filter(r -> r.clean == Clean.QUEUE).skip(1).findFirst().ifPresent(r -> {
            r.clean = Clean.WORKING; r.cleaner = "Mira"; r.cleanStart = LocalTime.now().minusMinutes(25).withSecond(0).withNano(0);
        });
        rooms.stream().filter(r -> r.state == RoomState.FREE).findFirst().ifPresent(done -> {
            done.clean = Clean.DONE;
            done.cleaner = "Teuta";
        });
        stays.add(stay(code, "Grup Konference", "Shqipëri", rooms.get(Math.min(5, rooms.size() - 1)), TODAY.plusDays(2), TODAY.plusDays(4),
                "Direkt", StayState.CANCELLED, "+355 4 222 1100", 2));
        stays.sort(Comparator.comparing((Stay s) -> s.from).thenComparing(s -> s.room));
    }

    private static Stay stay(int code, String guest, String country, Room room, LocalDate from, LocalDate to,
                             String channel, StayState state, String phone, int i) {
        int guests = Math.min(room.beds, 1 + i % 3);
        long total = room.price * Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(from, to));
        String note = i % 5 == 0 ? "Kërkon krevat shtesë për fëmijë" : i % 7 == 0 ? "Mbërrin vonë, pas orës 22:00" : "";
        return new Stay("R-" + code, guest, country, room.number, from, to, guests, channel, total, state, phone, note);
    }

    Optional<Room> room(String number) {
        return rooms.stream().filter(r -> r.number.equals(number)).findFirst();
    }

    /** The stay in the room right now, or the one arriving today. */
    Optional<Stay> current(Room r) {
        return stays.stream().filter(s -> s.room.equals(r.number))
                .filter(s -> s.state == StayState.IN_HOUSE || s.arrivesToday()).findFirst();
    }

    Optional<Stay> next(Room r) {
        return stays.stream().filter(s -> s.room.equals(r.number) && s.from.isAfter(TODAY)
                && (s.state == StayState.CONFIRMED || s.state == StayState.PENDING)).findFirst();
    }

    // ---- the moves every page shares

    /** Remembers everything a check-in, check-out, cancel or clean changes, to put it back ("Zhbëj"). */
    Runnable snapshot(Stay s) {
        StayState st = s.state;
        LocalDate from = s.from, to = s.to;
        String roomNo = s.room;
        Runnable room = room(s.room).map(this::snapshot).orElse(() -> {});
        return () -> { s.state = st; s.from = from; s.to = to; s.room = roomNo; room.run(); };
    }

    Runnable snapshot(Room r) {
        RoomState st = r.state;
        Clean c = r.clean;
        boolean daily = r.daily;
        String who = r.cleaner;
        LocalTime start = r.cleanStart;
        return () -> { r.state = st; r.clean = c; r.daily = daily; r.cleaner = who; r.cleanStart = start; };
    }

    void checkIn(Stay s) {
        s.state = StayState.IN_HOUSE;
        room(s.room).ifPresent(r -> r.state = RoomState.OCCUPIED);
    }

    /** The guest leaves: the room waits for a full clean. */
    void checkOut(Stay s) {
        s.state = StayState.LEFT;
        s.to = TODAY;
        room(s.room).ifPresent(r -> {
            r.state = RoomState.DIRTY;
            r.daily = false;
            r.clean = Clean.QUEUE;
            r.cleaner = null;
        });
    }

    void cancel(Stay s) {
        s.state = StayState.CANCELLED;
        room(s.room).ifPresent(r -> { if (r.state == RoomState.RESERVED) r.state = RoomState.FREE; });
    }

    void startClean(Room r, String who) {
        r.clean = Clean.WORKING;
        r.cleaner = who;
        r.cleanStart = LocalTime.now().withSecond(0).withNano(0);
    }

    /** A cleaned room after a check-out is ready for the next guest. */
    void finishClean(Room r) {
        r.clean = Clean.DONE;
        if (r.state == RoomState.DIRTY) r.state = current(r).isPresent() ? RoomState.RESERVED : RoomState.FREE;
    }

    long count(RoomState st) {
        return rooms.stream().filter(r -> r.state == st).count();
    }

    long arrivalsOn(LocalDate d) {
        return stays.stream().filter(s -> s.from.equals(d) && s.state != StayState.CANCELLED).count();
    }

    long departuresOn(LocalDate d) {
        return stays.stream().filter(s -> s.to.equals(d) && s.state != StayState.CANCELLED).count();
    }

    /** Rooms with someone sleeping there on night {@code d}. */
    long occupiedOn(LocalDate d) {
        return stays.stream().filter(s -> s.state != StayState.CANCELLED && !s.from.isAfter(d) && s.to.isAfter(d)).count();
    }
}
