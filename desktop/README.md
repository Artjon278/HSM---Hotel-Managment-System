# HMS Desktop (admin)

Java 21 + JavaFX desktop app. This first version is the admin home page ("Kreu"), built from the
admin dashboard design, with sample data.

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

## What's on the page

- Sidebar with the venue's sections (they change per venue type), badges, and the signed-in user.
- **Hotel / Restorant / Kafe & Bar** switch: swaps the labels, numbers, menu, charts and tasks.
- KPI cards, room/table availability, revenue line chart, 7-day bookings/orders bars,
  channel donut, overall rating, and a task list (tick to complete, **+** to add).
- Hover chart points, bars and donut slices to see values.

## Colours

The palette isn't final, so every brand colour lives in
[`theme/Palette.java`](src/main/java/com/hms/desktop/theme/Palette.java). Click the user card
at the bottom of the sidebar to switch between options A, B, C and D (violet); the choice is
remembered. To force one at start-up: `java -Dhms.palette=VIOLET -jar target/hms-desktop.jar`
(values: `HONEY_PLUM`, `HONEY_NAVY`, `ADRIATIC_BLUE`, `VIOLET`).

Neutrals and status colours (green/red) are in
[`styles/dashboard.css`](src/main/resources/com/hms/desktop/styles/dashboard.css).

## Code map

```
com.hms.desktop
├── HmsApp / Launcher        app entry (Launcher is the jar's main class)
├── model/                   Dashboard record, VenueType, Icon
├── data/                    DashboardService + SampleDashboardService (swap for the API later)
├── theme/                   Palette, Theme (applies + remembers the palette)
└── ui/                      DashboardView, Sidebar, HeaderBar, cards/, charts/
```

Font: [Figtree](https://github.com/erikdkennedy/figtree), bundled under the SIL Open Font License.
