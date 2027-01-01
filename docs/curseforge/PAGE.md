# CurseForge page: The Rift 0.5.0-beta

Everything needed to fill in the page by hand on https://authors.curseforge.com (nothing is published).

## 1. Creating the project

| Field | Value |
| --- | --- |
| Game | Minecraft |
| Class | Mods |
| Name | `The Rift` |
| Summary | `Rifts for your Create: Aeronautics airships: build dimensional anchors and jump your ship to them, across any distance or dimension.` |
| Main category | Technology |
| Additional categories | Transportation, Dimensions, Server Utility |
| License | MIT License |
| Logo | `docs/curseforge/logo.png` (512 × 512, square) |
| Source | `https://github.com/The-Useless-Team/Rift-Navigator-create` |
| Issues | `https://github.com/The-Useless-Team/Rift-Navigator-create/issues` |

Note: if CurseForge offers a category dedicated to Create addons, add it too.

## 2. Description (editor in Markdown mode)

```markdown
# The Rift

**An addon for Create and Create: Aeronautics that lets your airships jump through rifts.**

Place a **dimensional anchor** on the ground and engrave an **anchor key** on it. Teach the key to your airship's
**navigation console**, load rift cells into the **rift generator** and spin it up with Create rotation. When the
charge is complete, the **rift emitter** tears a rift open in front of the ship: fly through it, cross the subspace
and come out above the anchor with your momentum, in this dimension or another one.

Stay seated: whatever stands on deck is torn apart by the crossing.

## Features

- **Dimensional anchors**: tier 1 (same dimension) and tier 2 (reachable from every dimension). Public or private,
  with a list of allowed ships. A scan preview shows the arrival zone before you place one.
- **Mothership anchors** that ride on an airship: daughter ships jump straight to their mothership.
- **Rift connectors** and **connector anchors**: the arriving ship docks itself automatically.
- **Navigation console** with a radar, the list of known anchors, the jump cost and a fleet tab to link, unlink and
  recall daughter ships.
- **Energy**: rift ore in the End, rift dust, rift cells and reinforced cells, a kinetic cell charger, and flywheel
  bearings to store rotation. The jump cost depends on distance, ship size and dimension change.
- **Visible rifts**: a beam, a real tear in the sky, a short trip through subspace and an arrival rift above the
  anchor, coloured by destination dimension. Players near the anchor are warned that a ship is coming.
- **Dangerous crossings**: anything standing on deck dies, unless seated or protected by a tier 3 emitter.
- **Create-styled screens**, **Ponder scenes** for the main machines, French and English translations.

## Server friendly

- Ships cannot arrive in protected zones: spawn protection, world border, Open Parties and Claims, and any claim mod
  that cancels block placement.
- A snapshot of the ship is saved before every jump (`/rift snapshot list | restore | forget`).
- Range, cooldown, costs and rift behaviour are configurable in `config/therift-server.toml`.
- A blocked arrival sends the ship back home and refunds its cells.

## Requirements

| Mod | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 or newer |
| Create | 6.0.10 or newer |
| Create: Aeronautics (includes Simulated) | 1.3.0 or newer |
| Sable | 2.0.6 to 2.x |
| Dimensional Sable | 1.1.0 or newer |

## Optional integrations

| Mod | What it adds |
| --- | --- |
| JEI | Cell charging recipes, key copying, information pages |
| Jade | Tooltips for every machine, including why a jump is refused |
| CC: Tweaked | Peripherals for the console, generator, anchors and flywheel, plus a `rift_jump` event |
| Create Display Link | Seven display sources: destination, jump status, anchors, charge, cells, anchor code, flywheel |
| Open Parties and Claims | Ships cannot arrive in claims where their owner may not build |

## Beta

This is the first public release. Please report bugs (with `logs/latest.log`) on the
[issue tracker](https://github.com/The-Useless-Team/Rift-Navigator-create/issues). Make a backup of your world before
trying it in survival.

## Credits

Built on Create (Simibubi and the Create team), Create: Aeronautics and Simulated (the Simulated Team), Sable
(RyanHCode) and Dimensional Sable. Not affiliated with any of them.

## Development

Designed and tested by Magickblack. The code, textures and models were written with the help of an AI assistant
(Claude, by Anthropic). Source code on [GitHub](https://github.com/The-Useless-Team/Rift-Navigator-create), MIT licence.
```

Note on the last section: CurseForge lists "AI Misleading Content Disclosure" among its moderation reasons,
without any detailed published rule. The safest is to say it clearly; up to Luc to keep, reword or remove it.

## 3. File to upload

| Field | Value |
| --- | --- |
| File | `therift-1.21.1-0.5.0-beta.jar` (in `build/libs`) |
| Display name | `The Rift 0.5.0-beta` |
| Release type | Beta |
| Game versions | 1.21.1 |
| Mod loader | NeoForge |
| Java | Java 21 |
| Environment | Client and Server |

Relations ("Related projects" tab of the file):

| CurseForge project | Type |
| --- | --- |
| Create | Required dependency |
| Create: Aeronautics | Required dependency |
| Sable | Required dependency |
| Dimensional Sable | Required dependency |
| Just Enough Items (JEI) | Optional dependency |
| Jade | Optional dependency |
| CC: Tweaked | Optional dependency |
| Open Parties and Claims | Optional dependency |

To check when uploading: that Sable and Dimensional Sable do exist on CurseForge (otherwise mention it
only in the description, as already done in the Requirements table).

Changelog of the file:

```markdown
First public beta.

- Jump engine: moves a Sable airship, its passengers and seated players between positions and dimensions.
- Dimensional anchors (tier 1 and 2), mothership anchors, rift connectors and connector anchors with automatic docking.
- Navigation console with radar and fleet tab, rift generator, emitters (tier 1 to 3).
- Visible rifts, subspace transit, lethal crossings for anything not seated.
- Rift ore, dust, cells, kinetic cell charger, flywheel bearings; Create recipes.
- Protected zones (spawn, world border, claim mods, Open Parties and Claims), ship snapshots before every jump.
- Optional JEI, Jade, CC: Tweaked and Create Display Link integrations; Ponder scenes; English and French.

Full changelog: https://github.com/The-Useless-Team/Rift-Navigator-create/blob/main/CHANGELOG.md
```

## 4. Screenshots (gallery)

Ready in `docs/curseforge/screenshots` (cropped from Luc's test captures, without minimap or hotbar):

1. `01_rift_between_ships.png`: an open rift between two airships.
2. `02_generator_jade.png`: the generator on the deck with the Jade tooltip.
3. `03_deck_machines.png`: generator, emitter, charger and lanterns on the deck.

Screenshots still missing, which would sell the mod best (F1 to hide the interface, without JourneyMap):

1. An airship going through the rift, seen from the side (the ideal cover picture).
2. The arrival: the rift above an anchor, with the landscape of the Nether or the End.
3. The screen of the navigation console (radar and list of anchors).
4. The subspace during the transit.
5. A dimensional anchor placed on the ground, with its engraved key in hand.
6. A mothership with a daughter ship docked to a connector.
7. A Ponder scene (generator), to show that the mod can be learnt in game.

## 5. Before uploading

- The `main` branch on GitHub only has milestone 1: all the rest is on `claude/project-thread-xjlrng`. The
  "Source" and "Full changelog" links of the page point to `main`, so the branch must be merged into `main`
  before publishing (or the links changed).
- The jar was compiled from the current state of the folder (logo included); recompile if the code changes in the meantime.
