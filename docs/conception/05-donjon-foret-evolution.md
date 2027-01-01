# Petrified forest dungeon: evolution plan

[← Contents](README.md)

> **State: history.** Plan approved by the team on 24 December 2026 and coded, then changed again.
>
> What changed since: the thresholds of the puzzles (75% and 50%), their duration (45 seconds at most), the settings of the fight, the temple puzzle. The notebook pages and all the hint texts were removed. One lesson room per quarter, a second Guardian and a library were added. The current state is in the [walkthrough](06-donjon-foret-soluce.md).

24 Dec. 2026 · Useless Team

The dungeon keeps its size, its course and its four quarters. This plan redoes the light, the access to the arena, the fight, the cavern and the 20 room models. Plan approved by the team on 24 December 2026, coded and checked on the server; it remains to be seen in game.

## Three choices by the team

1. **Create in the boss's entrance.** Real Create gears turn on the walls, and the door is animated by the mod: the dimension stays usable without Sable or Aeronautics. A door made entirely as a Create contraption would be more fragile (chunk loading, parts that can be stolen).
2. **The Guardian during the puzzle.** It stays rooted in the centre and goes on summoning its roots in the arena, on top of the mini golems.
3. **Late players.** The arena locks 20 seconds after the waking, with a message that warns. After that, nobody enters or leaves.

## Light

You are right: the centre of the arena is in complete darkness. I computed the block light at floor level in the dungeon of your save (0 = black, 15 = maximum).

| Place | Today, on average | Target |
| --- | --- | --- |
| Arena, centre and middle | 0 | 9 or more |
| Arena, edge | 3.5 | 8 or more |
| Vestibule between the staircase and the arena | 0.8 | 8 or more |
| Boss's staircase | 8.1 | 9 or more |
| Great cavern | 2.7 | 7 on the roads, 4 elsewhere |
| Secondary rooms | 4.3 to 6.6 | 7 or more, without a dark corner |

- **Arena**: a crown of crystals hanging from the ceiling, two luminous circles in the floor, braziers at the foot of the pillars. The crown stays faint while the Guardian sleeps and lights up when it wakes.
- **Staircase and vestibule**: lights flush with the steps and braziers. They light up one by one as you go down.
- **Rooms**: each room has its own source (crystals, mushrooms, candles, forge) instead of the same wall lamps everywhere.

## Fight against the Guardian

The fight is too long and too punishing, even with all the bark equipment. The sword only removes 0.5 HP outside the openings, against 6.8 on the heart. So four to five perfect openings are needed before the last phase.

### Proposed settings

Damage received in normal difficulty (that of your save), with the full bark armour, out of your 20 HP:

| Setting | Today | Proposed |
| --- | --- | --- |
| Punch | 3.8 | 2.4 |
| Sweep | 3.0 | 1.9 |
| Charge | 4.3 | 2.6 |
| Root | 2.2 | 1.4 |
| Bark sword on the bark | 0.5 | 1.75 |
| Bark sword on the heart | 6.8 | 7 |
| Heart open when it tires (before: three attacks; now: two attacks or 12 s) | 5 s | 7 s |
| Heart open after a broken pillar | 3 s | 5 s |

Its 250 HP and the extra 50% per additional player do not change. The announcements of the attacks become more visible: the affected zone lights up on the ground before the blow.

### Immortal phase and puzzle

It comes twice, at 70% and at 40% health.

1. The Guardian plants its roots in the centre and becomes invulnerable. A crystal shell covers its heart.
2. A room opens on the side of the arena, pointed out by a beam of light. It is drawn from three, never the same one twice.
3. Mini golems come out of the ground every 8 s, until the puzzle is solved.
4. The solved puzzle sends the energy back into the roots: the Guardian loses 15% of its health and stays stunned for 6 s, heart open. The golems collapse and the room closes when it is empty.

The three puzzles are designed to take 20 to 40 s, alone or with several players:

| Room | What to do |
| --- | --- |
| The singing roots | Four crystals light up in an order. Touch them in the same order. |
| The broken conduit | Turn five pieces of conduit to link the source to the root. |
| The three steles | Turn three steles to the symbols shown on the fresco at the back. |

After 45 s without success, a luminous hint shows the next step: you cannot get stuck.

```mermaid
flowchart TB
  T["Temple, great door"] --> P["Well: two spirals, root in the centre, gears on the walls"]
  P --> S["Threshold: aisle of statues"]
  S -->|door locked during the fight| A["Arena: rooted Guardian, twelve pillars"]
  A --- R["Singing roots"]
  A --- C["Broken conduit"]
  A --- E["Three steles"]
```
*View not to scale, redone from the caption of the original page. Only one of the three rooms opens at each immortal phase.*


### Mini golem, new creature

A small heap of bark and crystal about 1.2 blocks high: 12 HP, so two blows of a bark sword, and 3 points of damage before armour. Three at most when alone, one more per player, six at most. It drops no items.

### Locked arena

- The door is closed by roots when the Guardian wakes, after 20 s, with a message that warns.
- No escape: pearls, chorus fruits, grapple and distress beacons have no effect through the lock.
- It reopens on victory, or 30 s after the death or departure of the last player, with the fight reset.
- A player who disconnects during the fight comes back in front of the door.

### Eyes closed

The Guardian will sleep with its eyes closed and open them during its waking. The request has already gone to the creatures thread.

## Staircase and entrance of the arena

The straight staircase and the empty vestibule give way to a descent in three stages, the "well of the Guardian".

1. **The balcony.** Behind the great door, you come out above a round well about 20 blocks wide and 20 deep. A colossal root, veined with crystal, runs through it from top to bottom.
2. **The descent.** Two spiral staircases wind around the root. On the walls, four large Create gears start turning as soon as the temple's mechanism receives its energy, and the braziers light up as you pass.
3. **The threshold.** At the bottom, an aisle lined with statues leads to a door 9 blocks high, sculpted with the Guardian's face, eyes closed. Its eyes light up as you approach and the roots move apart.

The gears will be unbreakable like the walls as long as the boss lives. They go through the part of the code reserved for Create, so that the future "dimension alone" version stays possible with stone wheels in their place.

## Great cavern

You like its shape and its dimensions: they do not change. I add places to discover and inhabitants.

**Scenery**

- a cascade that falls from the vault and feeds the river;
- a collapsed colossal guardian, half buried, that you can walk through;
- a small ruined village on the bank, with a quay and stranded boats;
- a grove of giant mushrooms and luminous roots hanging from the vault;
- a broken watchtower, from which you can see the four entrances;
- more varied floors: lifted slabs, puddles, bones, moss near the water.

**Creatures**

- 8 generators instead of 3, each tied to a place (larvae in the roots, sentinels in the village, brambles in the grove);
- about a dozen creatures already there on arrival, including motionless sentinels among the dead trees;
- rift fireflies, peaceful, above the water.

The number of creatures will stay capped to keep the game smooth.

## Secondary rooms

The flaw comes from the base: all the rooms are the same rectangular box with a flat ceiling, then furnished. So I first redo the shapes, then the scenery.

**Shapes**: round room, octagon, nave with side aisles, room with a mezzanine, sunken room, half-collapsed room. Vaults, niches and engaged pillars replace the smooth walls. The corridors also get arches, alcoves and rubble.

**Scenery**: one central scene per room, which tells something.

| Quarter | Rooms after the overhaul |
| --- | --- |
| Crypts | Nave of pillars · tomb of a king on a dais, graves in niches · gallery of statues with one missing · crystal garden under a light well · round ossuary on two storeys · chapel with benches and a crystal altar |
| Galleries | Room torn open by a root · chasm with plank bridges · mine with rails, minecart and props · abandoned camp · mushroom cave · knot of roots to climb |
| Archives | Library with mezzanine and ladders · basin and its flooded columns · tiered room of the copyists · maze of shelves |
| Prisons | Cells on two storeys around a courtyard · workshop with stopped gears · guard room with rack and bunks · great forge with bellows |

The last room of each quarter, that of the mechanism part, will be the largest and the most recognizable, with its part displayed in the centre.

## Hints

Six pages of the "Notebook of the last guardian", placed on lecterns: one in the cavern, one at the back of each quarter, one in the temple. You read them on the spot or take them with you. Frescoes take up the same idea in pictures.

| Where | What the page explains |
| --- | --- |
| Entrance of the tree | Four quarters, one part of the mechanism at the back of each |
| Square of the cavern | Which passage leads to which quarter |
| Temple | Place the four parts, then supply 32 CU through the repaired conduits |
| Archives | The bark protects the Guardian, the heart is its weak point, the pillars stun it |
| Balcony of the well | When it takes root, look for the open room; the three puzzles in pictures |

In addition, a lamp above each quarter's entrance changes colour when the chest of its part is opened.

## Line at the first entry

The final boss's voice speaks only once per player, on arrival in the great cavern. It uses the system of the other scenes, which freezes the player, and gives no hint (the team's choice). Text:

> "A dead forest, and a guardian asleep beneath it. That is all that is left of it."
>
> "They all came down here before you. None of them came back up."
>
> "Go on, wake it up. It has not crushed anything for a long time."

## Clouds and heaps in the dungeon

The cause is found. In your save, there are more than 300 cloud blocks in the area of the rooms and the cavern. The dungeon is indeed placed last in its piece of map. But the neighbouring pieces, generated after it, spill over into it with their clouds.

Fix: clouds, floating crystals, micro-islands, ruins, trees and ores will no longer be able to place anything within the dungeon's footprint, nor right around the giant tree.

## Order of work

1. Ask the other threads for the mini golem, the sounds (puzzles, lock, well) and the line.
2. Fix the clouds and the light, tune the Guardian. You will already be able to replay the fight at this stage.
3. Build the well, the threshold, the lock and the three puzzle rooms.
4. Redo the rooms, then the cavern and the hints.
5. Check everything on the server: access to each room, no leak, puzzles, fight alone and with two, disconnection.
6. Have it approved by you in game, then move on to the crystal fields.

An already generated dungeon does not change by itself. The command /rift dungeon rebuild redoes it on the spot in about twenty seconds; it erases the chests and the blocks added inside. The well also requires moving the arena by a few blocks: I will check that the island stays wide enough beneath.
