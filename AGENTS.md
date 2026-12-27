# Hall of Triumph - Renewed

The workspace `AGENTS.md` one folder up governs releases, packaging, Git identity and communication.

## Venolio

Tasks and design: the **Hall of Triumph - Renewed board** (space Local files, page Starsector mods),
database `dab7eb7c-7c9e-4656-b756-badd9abb4ae8`, ticket prefix HTR. Built in steps, one ticket each.

## Build

`./gradlew jar check` compiles against the game (`gradle.properties` names the game folder).

## Rules

- A remake with its own code, text and art: nothing from the original Hall of Triumph mod is copied in.
- No list of ships in the building tooltip, only totals (author, 2026-12-27).
- Class names, the building id `htr_hall_of_triumph` and the save key `htr_exhibits` are in saves: never rename them.

## Layout

- `HallModPlugin` - entry point.
- `HallOfTriumph` - the building: credits, story points, AI cores, improvement, tooltip.
- `Exhibits` - the donated ships, kept in the save, and what each one earns.
- `HallItemEffect` - lets the Dealmaker Holosuite and Cryoarithmetic Engine go into the Hall.
