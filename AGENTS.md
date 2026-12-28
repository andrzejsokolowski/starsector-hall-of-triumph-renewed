# Hall of Triumph - Renewed

The workspace `AGENTS.md` one folder up governs releases, packaging, Git identity and communication.

## Venolio

Tasks and design: the **Hall of Triumph - Renewed board** (space Local files, page Starsector mods),
database `dab7eb7c-7c9e-4656-b756-badd9abb4ae8`, ticket prefix HTR. Built in steps, one ticket each.

## Build

`./gradlew jar check` compiles against the game (`gradle.properties` names the game folder).
`./gradlew releaseZip` makes `HallOfTriumphRenewed.zip` in this folder.

## Rules

- A remake with its own code, text and art: nothing from the original Hall of Triumph mod is copied in.
- No list of ships in the building tooltip, only totals (author, 2026-12-27).
- Class names, hullmod ids, the building id `htr_hall_of_triumph` and the save keys `htr_exhibits`, `htr_gifts` and `htr_isa` are in saves: never rename them.

- The Hall can never be disrupted (author, 2026-12-28).
- License: CC0 (author, 2026-12-28). No Discord posts before 1.0.0, and the author decides when that is.
- At most one 3D model in memory: `ShipModel` owns every buffer and texture and frees them on ship change, on close, and after a second without drawing (author, 2026-12-27). Never load model textures with the game's `loadTexture`: it keeps them.

## Layout

- `HallModPlugin` - entry point.
- `HallOfTriumph` - the building: credits, story points, AI cores, improvement, tooltip.
- `Exhibits` - the donated ships, kept in the save, and what each one earns.
- `HallItemEffect` - lets the Dealmaker Holosuite and Cryoarithmetic Engine go into the Hall.
- `UniqueShips` - reads the accepted hulls from `data/config/htr_unique_ships.csv`; damaged versions count as the whole ship.
- `Isa` - the curator, in the comm directory of the colony with the Hall; her relationship with the player.
- `IsaDialog` - donating and taking back. Called by the rule command `HTR_Isa` from `data/campaign/rules.csv`.
- `ShipSets` - one set per mod with all its accepted ships, the base game on its own; plain recolors stay out (`no set` in `htr_unique_ships.csv`; author, 2026-12-28); never themed or cross-mod sets, never one hullmod per ship (author, 2026-12-28). `data/config/htr_sets.csv` names the mods whose set unlocks a hullmod: 10 ships at most, all of a smaller set (author, 2026-12-28).
- `SetPage` - the right side of the museum's Sets tab.
- `hullmods/` - the 12 hullmods of `data/hullmods/hull_mods.csv`. No drawbacks: ordnance points are the only price. `HallHullMod` is the base, `Hits` remembers hull damage and kills. Icons: `tools/hullmod_icons.py`.
- `Fittings` - hands a donated ship's weapons, fighters, officer and AI core back to the player.
- `Museum` - the museum screen: list on the left, the chosen ship on the right. Opened from `IsaDialog` and from `MuseumOption` (the menu of the building).
- `ShipView` - the 3D view: drag, wheel. `ShipModel` - one model on the graphics card.
- Models: `data/config/htr_models.csv` (hull id, model name), files in `data/models/`, made with `tools/export_ship.py` (40,000 triangles, 2048 texture).
