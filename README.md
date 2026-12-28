# Hall of Triumph - Renewed

A museum for one-of-a-kind ships, built on your colony. For Starsector 0.98.5a.

A remake of the Hall of Triumph mod with new code, text and art. It is an early version, built step by step.

## The Hall

- A structure for one of your colonies. You can have one Hall.
- Credits a month per ship: frigate 750, destroyer 1,500, cruiser 3,000, capital 6,000.
- One story point every 170 days with one ship, down to every 60 days with more ships.
- Needs 1 crew, supplies and heavy machinery. An AI core brings that down to 0.
- An alpha core, improvements and some colony items make it earn more.

## The museum

- Click the Hall on the colony screen, or talk to Isa, and pick "View the museum".
- It lists the ships on display, or every unique ship the Hall accepts, grouped by mod.
- A ship on display with a 3D model can be turned with the mouse and zoomed with the wheel. The others show their normal picture.
- Only the ship on screen is loaded in 3D. It is unloaded when you pick another or close the museum.

## Donating ships

- Talk to Isa in the colony's comm directory.
- She accepts 228 unique ships from the base game and other mods, one of each. The list is in `data/config/htr_unique_ships.csv`.
- You keep the ship's weapons, fighters, officer and AI core.
- Each ship improves your relationship with Isa by 5, a capital by 10.
- Take a ship back for free at relationship 75 or more, or for 2 story points. The relationship drops by what the ship gave.

## Sets and hullmods

- Ships belong to 12 sets. Donate every ship of a set to unlock its hullmod.
- Ships from mods you do not have are not needed.
- A hullmod stays unlocked when you take a ship back.
- The Sets tab of the museum shows the ships of each set. They are listed in `data/config/htr_sets.csv`.

| Set | Hullmod | Effect |
| --- | --- | --- |
| Onslaughts | Bare Steel | Armor takes less damage while the shield is down. |
| Secret Projects | Loose Motes | Releases motes that hunt missiles and fighters. |
| Gods of War | Storm Shield | Shield hits send lightning at the closest enemy. |
| Devils | Fallen Star | Leaves a mine behind when the ship comes out of phase. |
| Patchwork | Stitched Hull | Each D-mod adds flux dissipation and armor. |
| Armed Freighters | Deep Magazines | Empty missile weapons refill to half, once. |
| Great Houses | Quick Pulse | Time runs faster for the ship at high flux. |
| Fourteenth Battlegroup | Payback | More damage to the last ship that hurt your hull. |
| Void Cores | Quiet Void | Time in phase does not use up peak performance time. |
| Concord | Duet | Faster and more flux dissipation near another ship with Duet. |
| Bounty Hunters | Bounty Hunter | More damage to ships with an officer. |
| Arena Champions | Crowd Favorite | More damage for each ship it destroys. |

## Adding a 3D model

`tools/export_ship.py` turns a Blender scene into the three files of a model: `<name>.mesh`, `<name>_color.jpg` and `<name>_glow.jpg`.
Put them in `data/models/` and add a row with the hull id and the name to `data/config/htr_models.csv`.

## Other mods

No other mod is needed. With Omega Core Everywhere, the Hall also takes an Omega core.
