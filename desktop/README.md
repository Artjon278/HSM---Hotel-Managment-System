# HMS Desktop (admin)

Java 21 + JavaFX desktop app for hotels, restaurants and cafés/bars. Every section of the menu has a
designed page with **sample data**. Buttons react on screen (change a state, add a message, fill a bill)
but nothing is saved and there is no backend yet.

## Run

You need **JDK 21** or newer. Maven is included through the wrapper.

```bash
cd desktop
./mvnw javafx:run          # Windows: mvnw.cmd javafx:run
```

Build a runnable jar (for the OS you build on):

```bash
./mvnw package
java -jar target/hms-desktop.jar
```

Start-up flags (handy for screenshots and testing a single page):

| Flag | Values |
| --- | --- |
| `-Dhms.venue=` | `HOTEL`, `RESTAURANT`, `CAFE_BAR` |
| `-Dhms.page=` | a `Section` name: `HOME`, `RESERVATIONS`, `ROOMS`, `TABLES`, `CALENDAR`, `ORDERS`, `KITCHEN`, `REGISTER`, `SHIFTS`, `MESSAGES`, `HOUSEKEEPING`, `MENU`, `STOCK`, `FINANCE`, `REVIEWS`, `STAFF` |
| `-Dhms.dark=` | `true` / `false` (otherwise the last choice is remembered) |
| `-Dhms.width=` / `-Dhms.height=` | window size at start |
| `-Dhms.role=` | `OWNER` (everything) or `STAFF` (no Stoku, Financat, Vlerësimet, Stafi; sees Orari read-only) |
| `-Dhms.fresh=true` | start with no business, to see the welcome screen |
| `-Dhms.scroll=` | scroll the page to 0–1 after it opens (for screenshots) |
| `-Dhms.kind=` + `-Dhms.step=` | with `fresh`: open Shto biznes at a kind (e.g. `PIZZA`) and step 3 or 4 |
| `-Dhms.off=` | modules to show as off, e.g. `STOCK,REVIEWS` |
| `-Dhms.modules=true` | open the "Modulet" dialog |
| `-Dhms.cmdk=` | open Ctrl K with this text |
| `-Dhms.sheet=true` | open the list of shortcuts |
| `-Dhms.script=` | `drag`, `drag-hold` or `resize`: a calendar drag, for screenshots |

`javafx:run` does not pass `-D` flags to the app; use the jar for them:
`java -Dhms.venue=RESTAURANT -Dhms.page=KITCHEN -jar target/hms-desktop.jar`.

## Layout

- **Businesses:** on first start the welcome screen asks what kind of business it is (hotel,
  restaurant, café & bar), its name and town. The picker at the top of the sidebar lists the user's
  businesses, adds another ("Shto biznes") or removes one (owner only). Kept in Preferences.
- **Roles:** click the user card at the bottom of the sidebar, "Hyr si" Pronar / Punonjës. Staff do not
  see Stoku, Financat, Vlerësimet or Stafi, nor money on Kreu; they get "Orari", their read-only schedule.
- **Header:** page title and date, search (filters the page), light/dark switch, notifications, and the
  page's main action.
- Side panels with a selected item (room, table, booking, bill) stay in view while the page scrolls.
- Every chart reacts to the mouse: hover shows the values, clicking a slice or a bar row filters the page.
- **Shto biznes** has four steps: Lloji (21 kinds plus "Tjetër") → Detajet → Si punon? (switch each
  module on or off; the ones that suit the kind are marked "Sugjerohet") → Gati (the first three steps).
  The owner changes modules later from the business menu, "Modulet e …", or Ctrl K. A module that is off
  hides its pages from the menu, Ctrl K and notifications; nothing is deleted.
- **Fillo këtu** on Kreu: the first three steps for a new business; each row opens its page, × hides it.
- **Keyboard:** Ctrl K finds pages, rooms, guests, tables, dishes and actions. G then a letter opens a
  page, N the page's main action, / the search, ? the list of shortcuts. Kuzhina: 1–9 moves an order on.
  Arka: 2–9 then a product adds that many. Kalendari: ← → and T.
- **Undo:** check-in/out, cleaning, moves in the calendar, paying staff, closing a bill and similar show
  a toast with "Zhbëj". Cancelling a booking and paying everyone ask first, because money changes hands.
- **Calendar drag:** drag a booking to another room or day, drag its right edge to change the nights.
- **Motion:** pages animate what changed (cards slide to their new column, numbers count only when they
  change). Ctrl K → "Pa lëvizje" turns it off.

## Pages

Design only: every page runs on sample data in memory; buttons change the screen, nothing is saved.

| Section | Venues | What it shows |
| --- | --- | --- |
| Kreu | all | today's four numbers, rooms/tables now, tasks; revenue line and rating |
| Rezervimet | hotel | today: arriving / in the house / leaving with check-in and check-out; arrivals vs departures and occupancy charts; table + sticky detail |
| Dhomat | hotel | rooms as plain tiles with a state dot (green free, red taken, yellow booked, grey not ready), floor filter, sticky detail with actions |
| Kalendari | hotel | 14-day plan; grey = left, yellow = staying now, green = coming; drag to move or stretch |
| Pastrimi | hotel | queue ordered by who arrives first → being cleaned (who, since when) → done |
| Mesazhet | hotel | conversations with tabs, chat with quick replies, guest panel |
| Tavolinat | restaurant, café | floor plan with tables and chairs, today's bookings (restaurant), sticky detail |
| Porositë | restaurant, café | new → in the kitchen → ready → served; in a restaurant one flow with Kuzhina |
| Kuzhina | restaurant | waiting → cooking (tick each dish) → done; time turns orange then red by a chosen limit; undo |
| Arka | café | product tiles into a bill, pay cash or card |
| Orari | all | staff view of the week's shifts (read-only) |
| Menuja | restaurant, café | dish cards with picture, category tabs, on sale / sold out, edit with photo, best sellers |
| Stoku | all, owner | item cards with picture or own photo, level bar, +/−, order list; value donut and weekly use |
| Financat | all, owner | income − expenses = profit or loss; charts; where money comes from and goes; expenses table |
| Vlerësimet | all, owner | Google and Booking.com cards, stars split, monthly average, reviews with reply and templates |
| Stafi | all, owner | team cards, editable weekly schedule with coverage, salaries with "Paguaj" |

## Colours

The style is minimal: neutral greys, white cards with a thin border, no shadows or tinted cards.
Violet is used sparingly, only for the main button, the selected item and charts: a deep violet
(`#6A2A9E`) with white text in light mode, and **Illicit Purple `#C17CFF`** as the accent in dark mode.
They live in [`theme/Palette.java`](src/main/java/com/hms/desktop/theme/Palette.java). Status colours
(green free, amber booked, red taken) appear only as small dots and short labels.

Neutrals, status colours and the dark-mode values are in
[`styles/dashboard.css`](src/main/resources/com/hms/desktop/styles/dashboard.css) (`.root` and
`.root.dark`). No colour is written anywhere else, so both modes always match.

Dark mode: the sun/moon button in the header. The Windows title bar stays light (the system draws it).

## Code map

```
com.hms.desktop
├── HmsApp / Launcher        app entry (Launcher is the jar's main class)
├── model/                   Dashboard, Section, VenueType, Role, Business, Icon
├── data/                    SampleDashboardService (Kreu data), Workspace (businesses + role)
├── theme/                   Palette, Theme (light/dark, applies + remembers)
└── ui/
    ├── DashboardView        shell: welcome screen, or sidebar + header + the open page
    ├── WelcomeView, BusinessForm, Sidebar, HeaderBar, Columns, Sticky, Icons, Ui
    ├── cards/               Kreu cards
    ├── charts/              Bars (generic interactive bars), RevenueChart, DonutChart
    ├── kit/                 Kit (pills, chips, stats, dialogs, toast), Picture, DataTable, Board
    └── pages/               Pages (section → page); one class per page, HotelData shared by hotel pages
```

Font: [Figtree](https://github.com/erikdkennedy/figtree), bundled under the SIL Open Font License.
