# The Rift without Create — plan of the change

[← Contents](README.md)

> **State: dropped, kept for the record.** This mode was written and tested on 22 December 2026, then removed the same day at the team's request.
>
> Create, Aeronautics, Sable and Dimensional Sable stay mandatory. What stayed in the mod: the rift alloy, entering and leaving on foot, the machines' own recipes. The two points "to be settled" are settled: The Rift is never erased, and the dragon condition is kept. Natural rifts are disabled by default.

22 Dec. 2026 · Useless Team

The Rift becomes a mod playable on its own, with NeoForge as its only dependency. Create and Create: Aeronautics become extensions: if they are installed, they add content, and nothing that exists is removed.

## A single mod, three ways to play

The same file adapts to the mods present. So a separate version of the mod is no longer needed.

| Installed mods | What you get | How you enter |
| --- | --- | --- |
| The Rift alone | The full dimension: biomes, dungeons, creatures, rift machines with their own recipes | Natural rifts |
| + Create | In addition: rotation / rift energy converters, Create recipes read by the rift machines, zinc | Natural rifts |
| + Create, Aeronautics, Sable and Dimensional Sable | In addition: airships, anchors, jumps, shipwreck | Shipwreck (natural rifts disabled by default) |

Removing Create from an existing world makes that world lose its navigation blocks.

## What blocks today

The Java code of the dimension already does not use Create. It is the data and a few items sorted on the navigation side that depend on it.

| Item | Problem without Create | Proposed solution |
| --- | --- | --- |
| Startup | Create, Aeronautics, Sable and Dimensional Sable are mandatory | Make them optional; the navigation only loads if all four are there |
| Navigation recipes and data | They mention missing items | Put them in an internal data pack, enabled with the navigation |
| Rift cell and core | Sorted in the navigation, crafted only with Create, although the return beacon requires 8 cells | Move them into the dimension, with a recipe at the rift workshop |
| Deco (glass, lamp, lantern, brass) | Recipes with Create's brass | Recipes with rift alloy, brass still accepted |
| Loot of the warehouse | Contains Create's andesite alloy and nuggets | Rift alloy instead |
| Crash island | Create crates are placed in the colony | Two crates of our own |
| Zinc ore | Gives Create's raw zinc, useless on its own | Generated only with Create, otherwise replaced by iron |
| Visible rifts | Their code uses Sable, and their glow uses Veil | A rift specific to the dimension, without these mods |
| Castaways' journals | They speak of airships, anchors and rotation | Texts rewritten to suit all players; the wrecks stay as scenery |

## What must be added

### Materials and recipes

- **Rift alloy** (ingot, nugget, plate): iron, copper and rift dust. It replaces brass and andesite alloy in all our recipes.
- **The machines' own recipes**: crushing, pressing, mixing and workshop. With Create, the machines also read its recipes, as planned.
- **First energy without Create**: the broken-down condenser of the colony is repaired with iron, copper and crystal found on the island.

### Entering and leaving on foot

- **Natural rift**: it opens rarely, warns through sound and light, then sucks the player in. The current vortex serves as the transition. It appears after the dragon's death, with a setting to do without it (the team's decision of 20 December).
- **Arrival**: on the landing area of the crash island, without damage, with the distress beacon.
- **Distress beacon**: it reopens a rift where the player was sucked in, so that their friends can join them.
- **Return beacon**: it takes the player back to where they entered, or to their bed.
- **The Rift anchor**: a portal to build, to come back whenever you want.
- **Rift protector**: it prevents natural rifts from opening around a base.

### Guiding the player

- **Castaway's notebook**: a book of the mod that explains the machines and the course, since the Ponder scenes are only available with Create.
- **Config of the dimension**: frequency of the rifts, dragon condition, minimum distance from the spawn point.

## Steps

The first three come before the rest of milestone 6. The machines, creatures and dungeons will then be made on this basis.

| Step | Content | Check |
| --- | --- | --- |
| 1. Starting alone | Optional dependencies, separate data, zinc, crates, loot, deco recipes | Server started with The Rift alone, then with Create, then with everything: no error |
| 2. Materials | Rift alloy, cell and core in the dimension, journals rewritten | Server: all the recipes craftable in the three cases |
| 3. Entering and leaving | Natural rift, vortex, beacons, return to the entry point | In game: full round trip in survival, without Create |
| 4. Machines (6c and 6d) | Energy, machines, own recipes and reading of Create's | In game: same course with and without Create |
| 5. Rest of milestone 6 | Creatures, dungeons, anchor and protector, notebook | As planned in the [design plan](01-plan-de-conception.md) |

The shipwreck (6b) now only concerns the version with airships. It can be done before or after step 4.

## To be settled by the team

1. **Resetting the dimension.** The current plan erases The Rift if a crew leaves it without finishing it. With natural rifts, that would destroy the other players' bases. Proposal: never erase it any more. A new shipwreck would be possible as soon as the crew has left.
2. **End dragon.** Proposal: keep the condition, as decided. Removing it would make the dimension accessible earlier, but its rewards would come before the end of the game.
