# The Rift — design plan

[← Contents](README.md)

> **State: reference document for the gameplay, kept up to date.** Copy of 27 December 2026.
>
> It was written along with the project: the passages "Done", "Update" and "Change" correct what comes before them. When in doubt, the most recent one wins, then [CLAUDE.md](../../CLAUDE.md), then the code. Outdated points to know:
>
> - **Names**: `riftnavigator` and `fr.<toi>.riftnavigator` became `therift` and `team.useless.therift`. The config is `config/therift-server.toml`.
> - **Subspace**: the transit dimension was removed on 19 December 2026. The jump is direct, hidden by a vortex on the screen.
> - **Packages**: the list in the "Technical architecture" section is the one from the start. The code is now split into `dimension`, `navigation` and `create`.
> - **Dependencies**: the current versions are NeoForge 21.1.247, Create 6.0.10, Aeronautics 1.3.3, Sable 2.0.6 and Dimensional Sable 1.1.0.
> - **Connector anchor**: Simulated's Docking Connector is replaced by our rift connector.
> - **Publication**: on CurseForge only. Nothing is published to this day.
> - **Forest dungeon**: no more parts nor batteries, but levers, sources and conduits. A failed puzzle gives 10% health back to the Guardian. The library is behind the arena, the workshop is in the library and not in the prisons. The [walkthrough](06-donjon-foret-soluce.md) describes the current state.
> - **Village**: the colony became an abandoned village in the carcass of a giant airship, on four storeys around a tower.

5 Dec. 2026 · Useless Team

**Name of the mod.** The mod has been called **The Rift** since 20 December 2026 (formerly "Create: Rift Navigator", asked by the team, for a more global name): identifier `therift`, package `team.useless.therift`. The code is split into two parts: the **dimension** (`team.useless.therift.dimension`: terrain, woods, crystals, flora, deco, crash island, creatures) and the **navigation** (`team.useless.therift.navigation`: airships, anchors, generator, jumps, rifts). The dimension depends neither on Create: Aeronautics nor on Sable. For now a single mod combines both; later, the team will also publish a version with the dimension alone and another way to get there.

## Concept and game loop

The Rift rests on two machines. The **dimensional anchor**, placed on the ground, marks a destination. The **rift generator**, installed on a Create: Aeronautics airship, opens a portal to the anchors it knows. The ship goes through the rift and comes out of an arrival portal opened above the anchor.

The game loop in six steps:

1. **Scout**: with the anchor in hand, scan the spot. A ghost preview shows the arrival portal at the planned height (100 blocks by default), with green or red indicators.
2. **Place**: place the anchor, name it, set its opening height and its access (public or reserved for some ships).
3. **Link**: engrave an anchor key on the anchor, then insert it once into the ship's generator. The anchor then appears on its radar.
4. **Supply**: load the generator with energy cells, made from an End ore; they pay for the distance. Prepare enough rotational force, stored in flywheels, which pays for the charge.
5. **Charge**: choose the anchor on the radar and launch. The generator draws a large amount of rotation for a few seconds.
6. **Cross**: a rift opens in front of the bow and an arrival portal above the anchor. The ship, its seated passengers and the items go through; any living being left standing is killed by the rift.

What sets the mod apart from existing addons:

- The destinations form a **network of anchors** that you build, share with keys or reserve for your ships.
- The entrance is a **real visible portal** that you cross while piloting, and the arrival happens in the open sky, far from the ground.
- The charge requires **rotation logistics**: you have to store force in advance, in the spirit of Create machines.

## Content of the mod

The mod has nine blocks, four items, one ore and two entities. The generator and the emitter are placed on the ship, the anchors and the charger on the ground; the flywheels work everywhere.

| Element | Identifier | Type | Role |
| --- | --- | --- | --- |
| Rift generator | `rift_generator` | Block with a screen | On the ship, a single one per ship: the engine of the jump. Slots for energy cells and rotation input (two gear faces, axis adjustable with Create's wrench). Since 6 December 2026, the navigation is on a separate block, the navigation console (rift_console, one per ship): radar of the known anchors, learning of the keys, launching of the jump; it is the one that carries the ship's identifier. Both blocks can be anywhere on board. |
| Rift emitter | `rift_emitter` | Orientable block | Placed at the bow, facing forward. It sets the point and the axis where the rift opens. Mandatory. |
| Dimensional anchor, tier 1 | `dimensional_anchor` | Block with a screen | Destination visible and reachable only from its own dimension. Medium arrival portal, up to 15 × 15 blocks on screen. |
| Dimensional anchor, tier 2 | `dimensional_anchor_t2` | Block with a screen | Destination visible from all the allowed dimensions. Large arrival portal, up to 41 × 41 blocks on screen. |
| Mothership anchor | mothership_anchor | Block with a screen, end game | Anchor placed on a ship. The arrival portal opens above the mothership, wherever it is at the moment of the jump, even in flight. Visible from all dimensions, large portal like tier 2. Very hard to craft. |
| Connector anchor | `connector_anchor` | Orientable block with a screen, tier of its own | Anchor and connector at once, on the ground or on a mothership. The ship arrives aligned on its Docking Connector and stays docked, items and fluids included. Visible from all dimensions. Jump refused if the anchor is occupied. |
| Flywheel bearing | `flywheel_bearing` | Kinetic block | Centre of a flywheel. It stores the surplus of rotation and gives it back during the charge. |
| Flywheel mass | `flywheel_mass` | Block | Attached in a disc around the bearing. Each mass adds storage capacity and output power. |
| Cell charger | `cell_charger` | Kinetic machine | Recharges the emptied cells by consuming rift dust and rotation. Accepts hoppers and conveyor belts for automation. |
| Rift ore | `rift_ore` | Ore | Fairly common veins in End stone, on the outer islands only: none on the dragon's island (the team's decision, 23 December 2026). Gives raw rift shards. It is not a fuel: it serves to craft and recharge the cells. |
| Raw rift shard | `raw_rift` | Item | Raw resource, to be processed with Create machines. |
| Rift energy cell | `rift_cell` | Item (fuel) | The generator's fuel, 8 charge units. Each jump empties the cells used; they then go back through the charger. Long and expensive to craft. |
| Reinforced energy cell | `rift_cell_reinforced` | Item (fuel) | End-game version, 32 charge units, for the long jumps of large ships. Also recharged at the charger. |
| Anchor key | `anchor_key` | Item | Blank, it is engraved on an anchor and keeps its identifier. Inserted into a generator, it teaches it the anchor, then comes out again. It can be copied and given away. |
| Entry rift | `rift_portal` | Entity | Portal opened in front of the bow. It detects and moves what goes through it. |
| Arrival rift | `rift_exit` | Entity | Portal opened above the anchor, at the chosen height, which closes after the arrival. |

**Look of the rifts** (redone on 27 December 2026, the team's choice). A rift is a tall vertical tear, facing the ship. The sky cracks like a window in front of the bow, pieces come off and float, then the canvas tears and reveals the other world: the islands of The Rift or, from The Rift, the normal world. On closing, threads sew it back up. The arrival rift opens at the same time in the sky, above the anchor, and lets the ship out in a blast of particles.

**The size is purely visual.** It follows the ship's cross-section seen from the front, plus a margin of two blocks, capped by the tier of the target anchor. As soon as a part of the ship touches the plane of the rift, the whole ship goes through, even if it sticks out of the portal. The rifts are entities and not blocks: they appear in front of a moving ship, in any orientation, without breaking anything.

## Decorative blocks

The decorative range has 30 blocks in three families, in the style of the machines: brass of Create's casings, purple rift crystal, purple glows. Approved by the team on 8 December 2026 on renders, it is placed in the creative tab "Rift Navigator", after the machines.

| Family | Base blocks | Variants | Light | Base recipe |
| --- | --- | --- | --- | --- |
| Riftstone (dark purple slate) | riftstone, polished, bricks, small bricks | slab, stairs, wall (no wall for the polished one) | none | 8 cobbled deepslate + 1 rift dust = 8 |
| Riftstone, ornamental pieces | chiseled stone (rune), orientable pillar, veined bricks | none | 4 (rune and veins) | polished slabs, polished stone, bricks + dust |
| Brass | riveted hull plates, engraved brass, brass pillar with crystal, openwork grate | slab and stairs (plates), slab (grate) | 4 (engraved), 6 (pillar) | 4 brass sheets = 4 plates |
| Crystal and light | rift crystal block (animated reflection), rift glass, rift lamp, rift lantern | rift glass pane | 10 (block), 15 (lamp lit by redstone), 12 (lantern placed or hanging) | 4 rift dusts = 1 block; brass nuggets + glass + dust |

All the stones can also be cut at the stonecutter. The glass and the pane break without a tool and are always recovered; the rest requires a pickaxe.

## Anchors, keys and radar

A ship can only jump to an anchor it knows, and only if the anchor allows it. Everything goes through three interfaces: the scan of the anchor item, the screen of the anchor and the radar of the generator.

**Scan before placing**

Crouching, right click with the anchor in hand on the target block. For 10 seconds the game shows the ghost outline of the arrival portal, at the default height, and four indicators:

- **Free space**: a volume of air of the maximum size of the tier's portal, over 32 blocks of depth.
- **Ceiling and limits**: neither bedrock (ceiling of the Nether at Y 127), nor the maximum height of the world exceeded.
- **Neighbouring anchors**: no other anchor less than 64 blocks away, so that two arrival portals do not overlap.
- **Chunk**: the area can be loaded and already exists.

*Done at milestone 2 (6 December 2026):* the checked volume has the side of the tier's portal (15 or 41 blocks) over 32 blocks of height, centred on the opening point. The opening plane, the line from the anchor and the block in the way are drawn. The indicators are shown at the top left of the screen. The "Ceiling and limits" indicator also covers the allowed dimension and the case of a ship.

**Screen of the anchor**

- Free name and unique identifier shown read-only, for example `RFT-7K2Q`.
- Opening height adjustable from 20 to 150 blocks above the anchor, 100 by default. The scan runs again at each change.
- Engraving: right click on the anchor with a blank key in hand. For a private anchor, only the owner can engrave a key.
- Access: **Public** (any ship that has the key) or **Allowed ships**. In private mode, the list shows each ship that has learned the anchor, with its name and the identifier of its generator. The owner ticks those that may come; a new ship appears as "pending".
- The anchor belongs to the team of the player who placed it, if a team mod is installed (FTB Teams, Open Parties and Claims), otherwise to that player alone. Only the members of the team change the settings or break the block, and the team's ships are allowed automatically.

**Arrival alert**

As soon as a ship starts a charge towards an anchor, the anchor warns the surroundings:

- a low siren sounds, audible at 64 blocks, and grows in intensity until the opening;
- the players less than 64 blocks away receive a message "Arrival of the ship \[name\] in 10 s";
- a column of particles rises from the anchor to the opening point of the portal.

*Done at milestone 2:* the alert sounds and is updated every second during the whole charge. The message is shown above the hotbar with the estimated time left, or "paused" if the generator no longer turns.

**No rift at the arrival before the ship** (the team's decision, 1 January 2027): during the charge, only the siren, the messages and the particles give the warning. The arrival rift opens when the ship arrives. If the ship is already above the anchor, the column of particles does not appear.

**Mothership anchor**

This end-game anchor is placed on an airship. The server updates its position when the ship moves. At the moment of the jump, the arrival portal opens above the mothership, at the chosen height, and follows its movement during the seconds of the opening. If the mothership is unloaded or disassembled, the anchor appears greyed out on the radars.

**Connector anchor (asked by the team, 6 December 2026, milestone 4)**

An anchor that parks the ship as soon as it arrives, modelled on Create Simulated's Docking Connector: two aligned connectors lock into a rigid link, each side stays independent, items and fluids pass in both directions, and retracting one of the two connectors is enough to detach. Here, the alignment is no longer done by piloting: it is computed at the moment of the jump.

- On the ground side, the connector anchor is an orientable block (6 faces) that serves both as an anchor (RFT code, key, access, like the others) and as a connector.
- On the ship side, we take Simulated's Docking Connector, without a block of our own, designated as the "jump connector" (proposal: the one less than N blocks from the console, or chosen in the console's screen).
- At the jump, the ship no longer arrives at anchor + height: it is placed and turned so that its connector faces the anchor's one, at the right distance, then the link is locked at once. The ship is parked, without a manoeuvre.
- Extra checks: the ship has a compatible connector, the volume the ship will occupy once parked is free, and the anchor does not already have a docked ship (otherwise, jump refused with the reason on the radar).
- Departure: retract one of the two connectors, or launch a jump, which detaches the ship automatically.
- On a mothership: the anchor follows the ship like the mothership anchor (position updated by the server, greyed out if the ship is unloaded or disassembled). The placement at the arrival is computed in the mothership's frame and read again on the last tick before the jump; once locked, the docked ship follows the mothership through the link.

Open questions, to be settled with the team before coding:

1. Decided: on the ship side, we take Simulated's Docking Connector.
2. Decided: the connector anchor can be placed on the ground and on a mothership, both from milestone 4.
3. Decided: items and fluids go through the link, in both directions, as with the Docking Connector.
4. Decided: tier of its own, with its own range, cost and recipe. Proposed values, to be approved in game: visible from all the allowed dimensions like tier 2; jump 25% more expensive in cells (alignment and locking), combined with the ×1.5 of a change of dimension; crafted by sequenced assembly in 2 passes on a tier 2 anchor.
5. Decided: milestone 4, with the mothership anchor.

**Radar of the generator**

- Brass grid background, ship in the centre with its heading arrow, mouse wheel to zoom.
- Each known anchor is a dot with its name. Tier 1 anchors of other dimensions are hidden; tier 2 anchors of other dimensions are placed in a side panel, one icon per dimension.
- On hover: tier, distance, cost in charge units, rotation needed, charge time and state. An anchor in red gives its reason: blocked space, access refused, not enough cells.
- Learning: right click on the navigation console with an engraved key; the console learns the anchor and the key stays in hand. A button lets you forget an anchor.
- Slots for the energy cells, gauge of stored rotation and button "Start the charge".

*Done at milestone 2:* the radar is in the console's screen, with north at the top. The arrow gives the ship's heading: the direction the pilot looks in when facing the console. The list of the anchors stays beside the radar. The tier 2 anchors of the other dimensions appear as dots under the radar, one per dimension. A click on a dot selects the anchor. There is no redstone signal, CC: Tweaked nor Display Link yet (milestone 5).

**Other commands, for advanced players**

- Redstone signal on the generator: starts the charge towards the selected anchor.
- CC: Tweaked peripheral, if the mod is installed: `listAnchors()`, `select(id)`, `getCost()`, `jump()`.
- Create's Display Link that writes the target anchor and the state of the charge on a screen or Nixie tubes.

All the actions are **checked on the server side**: valid key, access allowed, dimension permitted, enough cells and rotation. So a modified client cannot force a forbidden jump.

## Cost: cells, rotation and flywheels

A jump is paid with two resources. The **energy cells** pay for the distance. The **rotational force** pays for the charge, and depends on the size of the ship.

### Cells: the price of the distance

The cost is counted in charge units (CU). A cell is worth 8 CU, a reinforced cell 32 CU.

```math
C = \left\lceil \left(4 + \frac{D}{250}\right) \times \left(1 + \frac{N}{1000}\right) \times k_{dim} \right\rceil
```

- D = horizontal distance between the ship and the anchor, in Overworld equivalent (a distance in the Nether counts ×8).
- N = number of blocks of the ship, read from the Sable sub-level.
- k_dim = 1.5 if the jump changes dimension (tier 2 anchor only), otherwise 1.

  The team's decision (7 December 2026): the cost is rounded up to the next multiple of 8, so always a whole number of cells. A jump entirely empties the cells it uses, the least charged first. The values of the table below take this rounding into account.

The generator has 12 cell slots, that is 96 CU in plain cells and 384 CU in reinforced cells. A jump never costs more than 96 CU, all multipliers included: a generator full of plain cells is enough for any distance (the team's decision, 23 December 2026). Beyond 2,000 blocks, the distance D of the formula is replaced by 2,000 × (2 × √(D / 2,000) − 1), so each block costs less and less. There is no maximum range by default any more. The cap, the threshold of 2,000 blocks and a possible range limit are set in the config.

| Distance | Small ship (300 blocks) | Large ship (1,500 blocks) |
| --- | --- | --- |
| 500 blocks | 8 CU: 1 cell | 16 CU: 2 cells |
| 2,000 blocks | 16 CU: 2 cells | 32 CU: 4 cells |
| 10,000 blocks | 48 CU: 6 cells | 80 CU: 10 cells |
| 30,000 blocks | 80 CU: 10 cells | 96 CU: 12 cells |
| 1,000,000 blocks | 96 CU: 12 cells | 96 CU: 12 cells |

### Rotation: the price of the charge

The energy depends on the size of the ship and on the distance, and the charge goes as fast as the ship supplies rotation (the team's decision, 1 January 2027). The generator takes the free capacity of the network, **16,384 SU** at least, until it has accumulated the required energy, in kSU·s (thousands of SU for one second). A charge never lasts less than 10 seconds: time to sit down.

```math
E = 128 \times \left(1 + \frac{N}{500}\right) \times \min\left(3;\ 0.25 + 0.75 \times \frac{D'}{2000}\right)
```

D' is the billed distance of the cells: the real one up to 2,000 blocks, then it grows more and more slowly.

If the network does not supply 16,384 SU, it becomes overstressed like any Create network, and the charge pauses. Few networks hold this level continuously: that is the role of the flywheels.

### Flywheels: storing the surplus

- A flywheel is built like a Create windmill bearing: one bearing, and up to 64 masses placed around it, in the plane perpendicular to its axis (9 × 9 square centred on the bearing). It works everywhere: on the ship to supply the generator, or on the ground as a reserve for any Create machine.
- **Filling**: as long as the network has free capacity, the flywheel takes 90% of it (at most its output power) and accumulates energy. The animated rendering (flywheel speeding up) will come with the textures at milestone 4.
- **Giving back**: under a redstone signal, the flywheel becomes a source that adds its power to the network, at the network's speed (its last known speed, otherwise 64 rpm), until it is empty. The generator itself emits a redstone signal during the charge, to be wired to the flywheels.
- Each mass adds **32 kSU·s** of storage and **1,024 SU** of output power. Sixteen masses are enough to supply the generator's whole power.
- The flywheel can be read with a comparator (filling level) and with Create's engineer's goggles.

| Ship and jump | Charge energy | Engine of 16,384 SU | With one full flywheel (64 masses) | With two |
| --- | --- | --- | --- | --- |
| 300 blocks, a few blocks away | 52 kSU·s | 10 s | 10 s | 10 s |
| 300 blocks, 2,000 blocks away | 205 kSU·s | 12.5 s | 10 s | 10 s |
| 300 blocks, 10,000 blocks away | 585 kSU·s | 36 s | 10 s | 10 s |
| 4,300 blocks, a few blocks away | 312 kSU·s | 19 s | 10 s | 10 s |
| 4,300 blocks, 2,000 blocks away | 1,229 kSU·s | 75 s | 16 s | 10 s |
| 4,300 blocks, 10,000 blocks away | 3,507 kSU·s | 214 s | 90 s (it runs out) | 25 s |

All the coefficients (4, 250, 1,000, 1.5, 128, 500, 0.25, 3, 10 s, 16,384, 32, 1,024) are in the server config: a server can make the mod more generous or more demanding without touching the code.

**Safeguards**: the cells are only consumed when the rift opens. If the charge is interrupted (generator broken, ship disassembled, anchor become invalid), the cells stay full; only the rotation already drawn is lost.

## Teleporting whole airships

*Update of milestone 3a (6 December 2026, after the Create Expeditions video sent by the team):* the emitter projects a straight beam instead of a lightning bolt. The rift forms in about 4 s, at the end of the beam: a snaking crack, then an outline that moves apart, then the inside that fills up. Luminous trails shoot towards the back of the ship. At mid-forming, the rift **sucks in the ship**: it moves towards it by itself at 10 blocks/s (adjustable, 0 = manual piloting), recentred and stabilised, then jumps on touching its plane. The team's idea to study later: seeing the arrival through the rift, through an optional compatibility with Immersive Portals.

*Done at milestone 3a (6 December 2026, the team's decisions):* at the end of the charge, a rift opens in front of the emitter, in the direction it points. The ship must cross it by its own means before it closes (20 s, adjustable). As soon as it touches the plane of the rift, it jumps. It comes out above the anchor through an arrival rift and keeps its speed. During the charge, a zigzag lightning bolt springs from the emitter and a countdown is shown on board. The rift is a tear in large luminous pixels with a light edge, sparks and Veil's glow. Its colour depends on the destination dimension, adjustable in the config (purple by default, red towards the Nether, pale green towards the End); a modded dimension missing from the list takes the default colour. Style inspired by Create Expeditions, without taking its textures nor its shapes.

The mod will not move the ships itself. It will rely on [Dimensional Sable](https://modrinth.com/mod/Iq9c4mLa) (MIT licence), which already knows how to move a Sable sub-level to a position and a dimension. Rewriting this engine would be the biggest risk of the project; reusing it makes it disappear.

What Dimensional Sable brings, according to its page:

- A single call for developers: `SubLevelWarper::warpConnectedSubLevels(subLevel, dimension, position, orientationTransform)`.
- Connected sub-levels (ropes, springs, docking connectors) travel together, and their links stay intact.
- The blocks' data stays consistent, Create contraptions keep turning, and entities keep their place and their mount.
- Known limit: a ship assembled before the mod was installed must be disassembled then reassembled. Another limit, seen in its code: it only handles changes of dimension. Within the same dimension, the mod moves the ship directly with Sable's physics engine.

[Create: AeroPortals](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals) (PolyForm Shield licence: code to read, not to copy) serves as a reference for three good practices to take up:

- Write a snapshot of the ship to disk before the move, to recover it if the server crashes in mid-jump.
- Publish an event after each transfer, with the old and the new world and the displacement vector, so that other mods update their references.
- Impose a cooldown after a jump (60 seconds per ship in that mod) and ignore ships that are too large.

**Course of a jump on the server side**

1. When the charge starts, the server sets a loading ticket around the anchor and checks the free space at the chosen height again. If the space is blocked, it cancels without consuming cells.
2. The entry rift tests every 2 ticks whether the bounding box of the sub-level cuts its plane.
3. On contact, the server writes the snapshot, calls the move service with the arrival position and the same orientation, then publishes the event `RiftJumpEvent`.
4. The server applies the speed from before the jump again, so that the ship comes out of the arrival rift and continues on its way.
5. It removes the loading ticket after 10 seconds and closes both rifts.

**Isolating the dependency.** Every call to Sable goes through an interface `ShipWarpService`, with an implementation `DimensionalSableWarpService`. The Simulated Team plans an official API for moving sub-levels; on that day, it will be enough to add a second implementation, without touching the rest of the mod.

**Done at the end of milestone 3 (7 December 2026).** A loading ticket keeps the arrival chunks loaded from the start of the charge, renewed every second until the jump; it expires 15 s later. Before each jump, a snapshot of the ship and its attached sub-levels is written in world/riftnavigator/snapshots, with Sable's save serializer, then deleted if the jump succeeds. If the move fails and the ship has disappeared, it is restored at once to its departure position. Change from the plan: a snapshot left on disk at startup is not restored automatically, because after a crash the world generally goes back to the last save, ship included, and a restoration would make a duplicate. The log warns, and an operator decides with /rift snapshot list, restore or forget. The event RiftJumpEvent (package api) is published after each successful jump with the ship, both worlds, both positions, the anchor, the distance and the cost.

**Transit through the subspace (the team's decision, 7 December 2026, milestone 3).** The jump is no longer instantaneous, in the spirit of Star Wars' hyperspace or Ixion's Vohle jump. When the ship touches the departure rift, it passes into a real empty dimension, riftnavigator:subspace. Its sky is dark purple, with trails of light that shoot in the direction of travel, speed up then slow down. The ship stays still and level there for 3 s, plus 1 s per 1,000 blocks, 15 s at most; everything can be set in the subspace section of the config. This delay also serves to load the arrival. One second before the exit, the arrival rift opens above the anchor, and the ship comes out of it with the momentum it had when entering, at least 6 blocks/s. When going through a rift, a fading purple flash, a field of view that stretches and a swaying camera give a smooth transition, without Immersive Portals: the team ruled out this mod, too heavy and risky with Sable's rendering. If the arrival is blocked, the exit waits up to 10 s, then the ship goes back to its starting point. A transit in progress resumes after a server restart. Later, events can be added during the transit.

The team's decision (7 December 2026): a ship sent back to its starting point because the arrival is blocked gets its cells back and can jump again at once, without a cooldown. The arrival is also blocked by another ship that takes up the place, not only by blocks. The inside of the rifts shows the subspace: trails of light spring from the centre towards the edge.

Update of 7 December 2026, asked by the team: the transit lasts 20 s, plus 4 s per 1,000 blocks, 60 s at most. You can stand up and walk on board during the transit. The exit rift is deadly too: you must sit down again before coming out, except with a T3 emitter. During the last 10 seconds, an instruction and an alarm remind you of it. The loading screen of a change of world is redrawn as a subspace tunnel.

Rifts visible in the subspace (asked by the team, 7 December 2026): on arrival, the entry rift is behind the ship, in the colours of the departure world; it moves away and closes in 5 s. Ten seconds before the exit, the exit rift, in the colours of the destination, appears far ahead (128 blocks) and comes to meet the ship; it reaches it at the moment of the exit.

## Passengers, items and change of dimension

The rift is deadly: **only the players and mobs seated in a Create seat survive the passage.** Any other living being that goes through it is killed, on board the ship as well as alone in the rift.

**Seated passengers.** Just before the jump, the generator finds the entities mounted on a Create seat of the ship. They travel with their seat and arrive in the same place. It is the only way to transport an animal or a villager.

**Standing passengers and lone travellers.** A player or a mob standing on the deck, or entering an open rift alone, dies with a dedicated message ("X was torn apart by the rift"). Their items fall at the entry point. The damage goes through armour and classic invulnerability, but not the Creative and Spectator modes.

**Docked daughter ships** (the team's decision, 23 December 2026). The same rule applies on all the ships carried along by the jump: standing, you die; seated, you survive. A player on the ground against the hull is neither killed nor carried off.

**Warnings.** During the charge, the generator shows all the players of the ship a message "Sit down: jump in 10 s", and an alarm sounds. The open rift creaks and spits sparks, so that nobody approaches it by mistake.

**Exceptions**, changeable through the config and a tag `riftnavigator:rift_immune`:

- bosses (Wither, Ender Dragon) do not die: the rift pushes them back;
- dropped items, arrows and falling blocks go through intact;
- a server option `lethal_rift` allows turning death off, for servers that prefer a gentler mode.

**Anchor tiers and dimensions**

- A **tier 1** anchor only appears on the radar if the ship is in the same dimension as it.
- A **tier 2** anchor appears from all the allowed dimensions. A jump that changes dimension costs 1.5 times more cells.
- The menu only offers the dimensions of the config's whitelist. By default: Overworld, Nether and End.
- In the Nether, the opening height must stay below the bedrock ceiling: the scan and the anchor's screen refuse any height beyond Y 127.
- In the End, an anchor less than 1,000 blocks from the centre stays inactive as long as the dragon is alive.
- Modded dimensions (Aether, KubeJS dimensions…) are added with a simple config line.

**Done at the end of milestone 3 (7 December 2026).** The rift kills any living being left standing on board at the moment of the jump: they are torn apart in front of the departure rift, where their body and items fall, which do not travel with the ship. The death message is "X was torn apart by the rift"; this damage goes through armour, effects and the totem. Those who survive are the passengers whose mount lives on the ship (Create seat or other), Creative, Spectator and the tag riftnavigator:rift_immune. Bosses (tag c:bosses) are pushed back. The option is called lethalRift, in the rifts section of the config. During the charge, a standing passenger reads "Sit down in a seat: jump in N s!", with an alarm during the last 10 seconds; the open rift creaks. Lone travellers go through EntityTransit: an item, an arrow, a falling block or a spared living being that crosses the open rift comes out above the anchor with its speed, even in another dimension; other living beings die there. In the End, an anchor less than 1,000 blocks from the centre is refused as long as the dragon has never been killed or a dragon is alive (radius adjustable with endDragonRadius, 0 = never).

**Tier 2 and 3 emitters (asked by the team, 7 December 2026).** The emitter exists in three tiers: rift_emitter, rift_emitter_t2 and rift_emitter_t3. Tier 1 only jumps within its dimension. Tier 2 is mandatory to change dimension: without it, the radar shows the anchor in red ("changing dimension needs a tier 2 emitter") and the jump is refused. Tier 3 does the same thing, and in addition the rift spares the standing passengers, who cross without a seat. Lone travellers still die in it. If a ship carries several emitters, the best one counts. Recipes to plan at milestone 4: the T2 based on the T1, the T3 based on the T2.

## Technical architecture

The project is a **NeoForge 1.21.1** mod built with ModDevGradle, in Java 21, under the package `fr.<toi>.riftnavigator`. It depends on Create, Aeronautics, Sable and Dimensional Sable. The client displays; the server decides everything.

```mermaid
flowchart LR
  subgraph Client
    A["Generator screen: radar, cost and charge"]
    B["Rendering of the rifts: particles and sounds"]
    C["Ponder, JEI, Jade"]
  end
  subgraph Server
    G["RiftGeneratorBlockEntity: cells, rotation, states"]
    J["JumpCostCalculator: cells and rotation"]
    R["AnchorRegistry: identifiers, access, tiers"]
    P["RiftPortalEntity: detects the crossing"]
    T["EntityTransit: passengers and items"]
    W["ShipWarpService: moves a ship"]
  end
  subgraph Dependencies and config
    S["Sable + Aeronautics"]
    DS["Dimensional Sable"]
    CF["Server config (TOML)"]
  end
  A -->|network packets, validated again| G
  G --> J
  G --> R
  G -->|opens the rift| P
  P --> T
  P --> W
  W -->|calls| DS
  DS --> S
```
*Architecture planned at the start. Diagram redone from the caption of the original page; the real architecture is in [CLAUDE.md](../../CLAUDE.md).*


The client only sends intents ("choose an anchor", "start the charge"). The server checks them again, computes the cost, opens the rift, then hands the ship to `ShipWarpService` and the lone entities to `EntityTransit`.

**Organisation of the packages**

- `content`: blocks, block entities, items, ore, rift entities, registered with Create's `CreateRegistrate`.
- `anchor`: registry of the anchors, keys, scan, access and tier rules.
- `kinetics`: flywheel (bearing, masses, storage, giving back), cell charger and the generator's consumption during the charge.
- `jump`: computation of the cost, state machine of the charge (`IDLE → CHARGING → OPEN → COOLDOWN`).
- `warp`: `ShipWarpService`, its Dimensional Sable implementation, `EntityTransit`, rescue snapshots.
- `network`: packets `SelectAnchorPacket`, `StartChargePacket`, `AnchorSettingsPacket` and `SyncGeneratorPacket`, with NeoForge's payloads.
- `client`: radar, screen of the anchor, preview of the scan, rendering of the rifts and the flywheels, Ponder scenes.
- `compat`: CC: Tweaked, Jade, JEI, Display Link, area protections. Each module is only loaded if its mod is present.
- `data`: generation of the ore in the End, recipes, models, translations (French and English) and tags.

**Data of an anchor**: a `record AnchorRecord(UUID id, String code, int tier, ResourceKey<Level> dim, BlockPos pos, int height, UUID owner, AccessMode access, Set<UUID> allowedShips)`. The server keeps them in a global `SavedData`, `AnchorRegistry`, so that the generators find them even if the anchor's chunk is not loaded. The anchor key only carries the `id`, in a data component; the generator keeps the list of the learned `id` in its NBT.

## Progression and Create recipes

The Rift Navigator is an **end-game** system. The machines are made with brass, but everything that has to do with the cells requires matter from the End. Two sources feed it: rift ore to start, then a chorus fruit farm to produce continuously.

**Raw material**

| Element | Create machine | Ingredients |
| --- | --- | --- |
| Raw rift shard | Mining of the rift ore | 1 to 2 shards per block, Fortune applies |
| Rift dust, ore route | Crushing wheels | 1 shard gives 2 dusts, 25% chance of a third |
| Rift dust, chorus route | Crushing wheels | 1 popped chorus fruit gives a 15% chance of a dust. Slow, but can be fully automated with a chorus farm and bulk smelting. |
| Rift core | Heated mixing | 4 rift dusts + 1 ender pearl + 250 mB of lava |

**Cells: a deliberately long crafting**

| Element | Create machine | Steps |
| --- | --- | --- |
| Energy cell | Sequenced assembly, 3 passes, on a brass sheet | deploy a rift core, deploy an electron tube, deploy a copper sheet, press. The cell comes out empty. |
| Reinforced energy cell | Sequenced assembly, 2 passes, on an energy cell | deploy powdered obsidian, deploy a rift core, pour 250 mB of lava, press. Then superheated mixing with 1 popped chorus fruit. |
| Recharging a cell | Cell charger | 2 rift dusts per cell, 8 per reinforced cell. Rotation: 8 SU per rpm, 10 s per cell at 128 rpm. |

**Machines**

| Element | Create machine | Ingredients |
| --- | --- | --- |
| Rift generator | Sequenced assembly on a brass casing | precision mechanism, rift core, eye of ender, then press |
| Rift emitter | Mechanical crafter | brass casing, 2 rift dusts, 4 tinted glass, electron tube |
| Cell charger | Mechanical crafter | brass casing, precision mechanism, rift core, 2 copper sheets, shaft |
| Dimensional anchor, tier 1 | Crafting table | lodestone, rift core, brass casing, 4 iron sheets |
| Dimensional anchor, tier 2 | Sequenced assembly on a tier 1 anchor | eye of ender, full reinforced cell, crying obsidian, then press |
| Anchor key | Crafting table, shapeless | brass sheet + rift dust. Copy: engraved key + blank key. |
| Flywheel bearing | Crafting table | mechanical bearing, brass casing, block of iron |
| Flywheel mass | Crafting table | 4 iron sheets + 1 block of iron give 2 masses |
| Mothership anchor | Sequenced assembly, 3 passes, on a tier 2 anchor | nether star, full reinforced cell, elytra, rift core, then press at each pass |
| Connector anchor | Sequenced assembly, 2 passes, on a tier 2 anchor | Simulated's Docking Connector, precision mechanism, full reinforced cell, then press at each pass (proposal) |

A cell is expensive only once. After that, each jump only spends dust and rotation at the charger: a well automated base runs on its chorus farm.

All the recipes are JSON data files: a modpack can replace them with a datapack or KubeJS. Each machine will have its **Ponder scene**, Create's animated help: setting up the generator, placing and linking an anchor, building a flywheel, recharging cells.

## Risks and compatibility

The main risk is the stability of Sable: moving ships must be tested before everything else, from the first milestone.

| Risk | Consequence | Countermeasure |
| --- | --- | --- |
| The API of Sable or Dimensional Sable changes between two versions | The mod crashes or no longer moves anything | Exact versions pinned in `neoforge.mods.toml`, calls isolated in `ShipWarpService` |
| Server crash in mid-jump | Ship lost | Snapshot on disk before the jump, restored at the next startup |
| Destination in a chunk never generated | Lag, arrival inside a block | Loading ticket set from the start of the charge, check of the free space before the opening |
| Very large ship | Lag spike at the transfer | Maximum volume in the config, cost that climbs with the number of blocks |
| Abuse in multiplayer (fleeing a fight, access to bases) | Imbalance | Cooldown, forbidden areas in the config, FTB Chunks / Open Parties and Claims compatibility to refuse an arrival in a protected area |
| Mods that keep positions (docking, Waystones, cables) | Links broken after the jump | Event `RiftJumpEvent` published, like `SubLevelTransferEvent` in AeroPortals |
| Ship assembled before Dimensional Sable was installed | Unpredictable behaviour | Warning message in the interface and advice to reassemble |
| Anchor broken by another player | Destination lost for all the ships that know it | Only the owning team can break the anchor; an anchor that has disappeared is shown greyed out on the radars |
| Flywheel placed on a Sable ship | Inconsistent rotation of the disc or stored energy during the flight or the jump | Disc drawn by the bearing rather than a real turning contraption; energy kept in NBT; tested from milestone 2 |
| Taking the surplus of a Create network | The flywheel steals force from other machines and causes an overstress | The flywheel only takes the free capacity, recomputed every second; tests on mixed networks |
| Moving mothership anchor | The arriving ship hits the mothership or comes out too far from it | Minimum height of 30 blocks above the mothership's bounding box; position read again at each tick during the opening |

**Target compatibility**: Create 6.0.10+, Create: Aeronautics and Simulated 1.2.1+, Sable 1.1.0+. Optional: CC: Tweaked, JEI/EMI, Jade, and clipboards in the Coordboard format.

**Recommended licence**: MIT, like Dimensional Sable (Sable and AeroPortals are under a PolyForm licence). Create's names, logos and textures must not be taken: the mod presents itself as an unofficial addon.

## Roadmap

The development follows five milestones. Each ends with a gate to pass before moving on to the next.

| Milestone | Planned content | Gate to pass |
| --- | --- | --- |
| 1. Jump prototype | ModDevGradle project, dependencies, ShipWarpService and a test command. Measure of the lag and of the behaviour of the contraptions after the jump. | A ship makes 20 jumps without loss nor crash |
| 2. Anchors, generator and flywheels | Generator, emitter, T1 and T2 anchors, keys, scan; radar and screen of the anchor; network packets. End ore, cells, flywheel, costs, state machine, config. | A full jump in survival, paid in cells and rotation |
| 3. Visible rifts and passengers | Rift entities, rendering and sounds; EntityTransit for mobs, items and players on foot. Change of dimension, rescue snapshots, RiftJumpEvent. | Test with 4 players, Nether and End included |
| 4. Progression and finishing touches | Create recipes, reinforced cells, recharging; textures, models, sounds, Ponder scenes. Translations, balancing of the coefficients. | A survival game, from the End to the jump of 10,000 blocks |
| 5. Compatibility and publication | CC: Tweaked, Jade, JEI, Display Link, area protections. Publication pages, MIT licence, video. | |


Milestone 1 comes first because it carries nearly all the risk. If Dimensional Sable does not move a ship cleanly, we will know it before having drawn a single texture.

**Open questions**

All the design questions are settled. Milestone 1: prototype written and approved on a test server, with 20 successful jumps out of 20 between the Overworld and the Nether, 7 ms on average. Also approved in game on 6 December 2026, player seated and standing on the deck, and after a save. Milestone 1 is finished. Milestone 2a (network of anchors) checked on a test server then approved in game on 6 December 2026: tier 1 and 2 anchors, key, generator, emitter, dedicated creative tab, immediate jump to an anchor with all the server checks except the cost. The radar is a simple list for now. Milestone 2b written and checked on the test server on 6 December 2026: rift ore in the End, raw shard, energy cell of 8 CU, 12 slots in the generator (hoppers accepted), cost according to the formula above. A jump empties the least charged cells first. Until the charger (milestone 4), the full cells come from creative. Milestone 2c written and checked on the test server on 6 December 2026: kinetic generator (shaft along its axis), button "Charge and jump" with a progress bar and "Cancel the charge", flywheel bearing and masses, server configuration (config/riftnavigator-server.toml). A cancelled or interrupted charge loses the rotation drawn, never the cells; a charge in progress survives a restart. Next: scan, graphical radar and arrival alert.

Milestone 3 finished and approved in game by the team on 7 December 2026: visible rifts and crossing, rift deadly outside a seat, lone travellers, End anchors guarded by the dragon, loading ticket, rescue snapshots and RiftJumpEvent. Next: milestone 4 (recipes, cell charger, reinforced cells, mothership and connector anchors, textures, Ponder, translations).

Milestone 4, steps 4a to 4c, written and checked on the test server on 7 December 2026 (the team's decisions):

- 4a, economy: rift dust and core, reinforced cell of 32 CU, cell charger and all the mod's Create recipes, console and T2/T3 emitters included. The charger adds 1 CU at a time: 1 dust for 4 CU, 1.25 s per CU at 128 rpm, 8 SU per rpm. Hoppers and belts drop off cells and dust; only the full cells can be taken out. Simplification: the reinforced cell comes straight out of the sequenced assembly, without the final superheated mixing. The key is copied at the crafting table: one engraved key and N blank keys give N copies, and the original stays. The generator accepts up to 12 reinforced cells.
- 4b, mothership anchor: it is only placed on a ship and follows its position. The arrival portal opens at least 30 blocks above the mothership's bounding box, at its position at the moment of the exit of the subspace. A jump to the anchor of one's own ship is refused. Without news of the mothership for 5 s, the anchor is "not found"; it stays in the consoles, and the Forget button removes it from them. Recipe: sequenced assembly of 3 passes on a T2 anchor.
- 4c, connector anchor: it is a real Docking Connector of Simulated (its code is under the MIT licence; its models and textures are reserved, hence ours) and an anchor. It always stays deployed and ignores redstone. The ship's jump connector is its Docking Connector deployed by redstone. On arrival, the ship is turned and placed so that this connector faces the anchor, 3 blocks away (2 blocks of gap), then the link is locked at once. The jump is refused if the anchor is occupied, if the ship has no deployed connector, or if the ship would have to be laid on its side. Launching a jump detaches the ship: the anchor retracts for 10 s. The jump costs 25% more (config cost.connector). On a mothership, the docked daughter follows all its movements. Recipe: sequenced assembly of 2 passes on a T2 anchor (Docking Connector, precision mechanism, full reinforced cell, press).
- 5e, protected areas (8 December 2026): a ship cannot arrive where the owner of its console, or the player who launches the jump, is not allowed to build. Checked are the server's spawn protection and the claimed areas (any mod that cancels the placing of blocks, like FTB Chunks, plus Open Parties and Claims directly). The check covers the whole volume of the ship at the arrival, before the jump and again at the exit of the subspace: an area claimed during the transit sends the ship back to the departure, cells returned. Operators are not subject to it. Reason shown: "protected arrival area". Protection config: respectClaims, checkSpawnProtection, opsBypass, all enabled by default.
- 5a to 5d, compatibility (8 December 2026), all optional: Jade (tooltips of the machines and the anchors, refusal of a jump in red on the console), JEI (category "Cell charger", example of a key copy, information pages, unfinished items hidden), CC: Tweaked 1.120.2 (peripherals rift_console, rift_generator, rift_anchor, flywheel_bearing; the console can launch a jump with the same checks as the button; the anchors are read-only; event rift_jump; doc in docs/computercraft.md), Display Link (destination, status of the jump, known anchors, charge, cells, anchor code, energy of the flywheel).
- 5f, publication (preparation): test ships taken out of the jar (dev resources only), test commands reserved for level 4 and disabled by default (option debug.testCommands), metadata, README and CHANGELOG in English. Left: logo, captures, Modrinth and CurseForge pages, choice of the version (0.5.0-beta proposed).

Change of 7 December 2026 (asked by the team, after a try in game): Simulated's Docking Connector is replaced by a **rift connector**, a block of our own, and the connector anchor is rewritten on the same base. It does not need redstone: two rift connectors, or a connector and a connector anchor, dock by themselves as soon as their front faces touch. The ships are stuck hull against hull, without a gap. A jump to a connector anchor places the ship's connector against the face of the anchor. Launching a jump detaches the rift connectors of the leaving ship, while the ships docked to its connector anchors leave with it. A right click on a connector detaches it by hand; it only hooks on again after having been moved away. In return: no more transfer of items nor fluids between docked ships. Recipe: Docking Connector above a brass casing between two rift dusts. It goes into the assembly of the connector anchor in place of the Docking Connector.

Change of 8 December 2026 (the team): the effect of the extending connector is kept, without a visible empty block. Two docked connectors stay one block apart; each puts out an arm of half a block and the two arms meet in the middle. A jump to a connector anchor stops the ship one block from the face of the anchor. **Fleet**: the console has a "Fleet and docking" tab that shows what the ship is docked to, its mothership and its daughter ships. From the mother's console, you link a ship docked to one of its connector anchors, unlink it, or **recall** it: the daughter charges a jump to a free connector anchor of the mother and pays for it with its own cells; it must be loaded and its generator must turn.

Left for milestone 4: animated rendering of the generator and the flywheels, Ponder scenes, translations.

### Milestone 6: The Rift, dimension of the rift (the team's decisions, 19 December 2026)

Milestone 6 adds The Rift (riftnavigator:rift), a dimension you do not enter willingly the first time: a jump can fail and throw the ship there in a shipwreck. The ship stays nailed to the ground until the dimension is finished. To get out of it, you have to start from a ruined village, survive, build the machines of the "Rift Create" and beat dungeons. At the end of the course, two major items: the rift protector, which prevents the shipwreck, and The Rift anchor, which allows going back there on purpose. It is the mod's biggest milestone, split into nine steps.

**The shipwreck.** Each jump has a small probability of failing (the team's decision: 2% at the start, then the probability, shared by the whole server, goes up by 1% at each jump, whichever player jumps, up to 50% at most; it stays frozen during an expedition and goes back to 2% when the crew has left The Rift; all the jumps raise the probability, even small jumps and those of a ship without a crew (fleet recalls); any jump with a crew can fail, T3 emitter included, but a ship without a crew is never shipwrecked (the team's decision, 23 December 2026): only the rift protector protects; the console shows a vague gauge, "rift calm / unstable / very unstable", without an exact percentage). The vortex turns red, then the ship goes down onto the crash area of the crash island. Nothing is broken, but the ship is set on the ground and can no longer fly at all: propulsion and lift have no effect any more, it stays fixed to the island. This way it cannot be used to move around in The Rift before having finished it. Its cells are empty and no jump is possible. The console announces it clearly ("Jump diverted: shipwreck in The Rift"). The docked ships follow the jumping ship and are nailed with it. All the players seated on board crash together; those standing die at the departure, as for any jump (except with a T3 emitter). A player disconnected on board follows the ship: they reconnect in The Rift, or at the exit point if the expedition has ended in the meantime. An option of the server config (enabled by default) allows turning shipwrecks off; the protector and The Rift anchor can still be crafted.

**Only after the dragon** (the team's decision, 23 December 2026). No jump can fail as long as the End dragon has not been beaten. After its death, the Rift Creature opens its eye at the top of the screen and speaks once to each player. It announces the natural rifts if they are enabled, otherwise that a jump will one day end up at its place. The plain warning in the chat about the jumps will come with the shipwreck.

**The voice of the final boss** (the team's decision, 23 December 2026). The Rift Creature also speaks, a single time per player, at the first entry into The Rift, at the first death there, at the first steps in the abyss, at the first return home and at the first victory over each of the four bosses. Beaten, it does not admit its defeat and boasts of being infinite: only a fragment of it was beaten, and each abyss dungeon has its own. During the scene, the player is frozen and takes no damage; their gadgets (grapple, glider, pearls) are cut off and come back at the end (27 December 2026). The victory scenes will be plugged in with the bosses (step 6f).

**The cutscenes** (the team's decision, 27 December 2026, to be approved in game). Besides the opening of the dungeon's door, the camera leaves the player on five occasions: the waking of each Guardian, the death of the first (it collapses, the library's grate falls, then the camera goes to the tomb of the crypts, so that one understands that one must go there), the first arrival on foot in The Rift, the first crossing of a rift on board a ship, and the shipwreck seen from outside. Each scene plays once per player, except the shipwreck, shown every time. In front of a Guardian, if a single player of the group has not seen it, everyone sees it, and the fight waits for the end. During a scene, the players are frozen and protected; each can skip it by holding Escape.

**More cutscenes to come** (asked by the team, 27 December 2026). The next important elements will have theirs too: for example the waking and the death of each boss, the opening of the crystal and abyss dungeons, the repair of the rift gate, the return beacon and the release of the ship. Each will be proposed with the step concerned. A victory scene ends by showing where to go next.

**No flight in The Rift** (the team's decision, 23 December 2026). Elytra, jetpacks, flight given by other mods, flying mounts of other mods and Create: Aeronautics ships, even assembled on site, do not fly there. What stays allowed is the dimension's own ways of moving: rideable ray, glider and grapple.

**Getting flight back** (the team's idea, 23 December 2026, to do at step 6f). The Rift Creature, final boss, gives an item that lifts the ban on flying in The Rift once consumed. The unlocking is per player (the team's decision) and permanent for the one who consumes it. The team's decisions of 24 December 2026: a ship flies if its owner is unlocked; the boss gives one item per player present at the fight; a wrecked ship can move again as soon as a first abyss boss is beaten, without waiting for the return beacon.

**The distress beacon.** Any player who enters The Rift receives a distress beacon. By activating it, they call the other players: the two anchors of the failed jump (the departure one, if the ship left from an anchor, and the target arrival one) become one-way entry points to the crash island (the team's decision): the screen of these anchors gains a button that opens a portal, which can only be crossed on foot (no ship). There is no time limit: one can join the expedition at any time as long as it lasts. One does not come back that way.

**One expedition at a time, and no cheating.** The Rift only takes one shipwreck at a time: as long as an expedition is in progress, no other jump can fail (the probability of a shipwreck drops to zero), so no other ship can crash there. It ends when the crew leaves through the return beacon. If players leave The Rift without having finished it (teleport, command, exploited bug), the expedition is cancelled and a ship can be shipwrecked there again. The Rift is never erased (the team's decision, 22 December 2026): the other players' bases stay in place.

**The crash island.** It is not generated at random: it is always the same island, made by hand (NBT structure: base generated by a script by Claude, touched up in game by the team, then exported; likewise for the village), large, with a huge landing area (about 128 × 128) for the ship that crashes and some relief so as not to look too flat. The area must not look like an area: on arriving, one must believe in a natural island (clearing, plateau, hollow). A ship too large for the area is never shipwrecked: its jump goes normally and does not raise the probability, which waits for a ship of a valid size. On the same island, about 80 blocks away, a ruined village can be seen from the area: it is the landmark and the base of the adventure.

**The ruined village.** Starting point of the adventure, it contains what is needed to survive: beds, well, fields to restore, chests of food and simple tools. Its warehouse shelters a broken-down rift condenser, already placed, which is repaired with what can be found on the island and in the village: it is the first energy source of the Rift Create, and the conduits are crafted afterwards. A player who dies in The Rift respawns at the village (or at their bed, if they have placed one in The Rift) and keeps their inventory (the team's decision): death never takes them out of the dimension. The village is deserted: no villagers nor NPCs. Journals and notes of former castaways, spread over the houses, tell the story and guide the player; the advancements serve as a common thread (dedicated tab "Castaway", about 12 advancements, from the shipwreck to the exit).

**The Rift Create.** A range of machines equivalent to Create's, which work with rift energy cells instead of rotation. The energy flows through conduits between the machines. It is counted in CU, the same unit as the cells and the jumps; a rift battery filled with cells serves as a reserve for the network (the team's decision). The conduits are placed block by block, like cables, without loss; their flow rate depends on their level (conduits of a better level later in the course). At the end of the course, converters link the two systems in both directions (rotation to rift energy and the reverse), with a loss of about 25%. The rift machines read Create's recipes (so also those of the addons that add some) on top of ours. The items go in and out through vanilla hoppers and chests (and Create's funnels and belts once the converter is obtained): no logistics specific to the Rift Create. Each machine requires its blueprint: the basic blueprints (condenser, conduits, battery) are in the village, the others in the ruins and the dungeons. Each machine shows in its design that it consumes rift energy (pulsing crystal, purple glow, particles when it works). The Rift Create also works outside The Rift: at the end of the course, one can build rift factories, an alternative way of using Create. Starting proposal:

| Machine | Create equivalent | Role |
| --- | --- | --- |
| Rift condenser | Charger + motor | Captures the ambient rift (small free flow, stronger in the crystal fields) and burns rift dust or crystals for a large flow, without rotation: the base of the whole system |
| Rift conduit | Drive shaft | Links the condenser to the machines and shares the energy |
| Rift crusher | Millstone, crushing wheels | Crushes ores and riftstone (andesite, gravel, dusts) |
| Rift press | Mechanical press | Sheets, compacting |
| Rift mixer | Mixer + blaze burner | Mixing with built-in heating: replaces the blaze burner, absent from The Rift |
| Rift drill | Mechanical drill | Automatic mining in the islands |
| Rift workshop | Mechanical crafter, sequenced assembly | Parts of the return beacon, the emitter, the major items |

**Progression in survival (23 December 2026, tested by Claude, to be approved in game by the team).** Everything the machines require can now be found in The Rift. The two chests of the warehouse always give two rift crystals (repair of the condenser) and two rift cores (battery, then crusher). The mixer then makes cores without ender pearl nor lava: 4 rift dusts, 1 rift crystal, 2 ember crystals. The crusher draws andesite from The Rift's cobbled stones and quartz from the sand and the crystal sandstone. The Rift's cobbled stones serve for the furnace, the stone tools and the piston. The press also compacts 4 or 9 identical items, and the workshop does Create's sequenced assemblies that do not require a fluid.

**The rest of the world.** Beyond the crash island and the village, The Rift is generated procedurally: floating islands of riftstone in a purple void, between Y 40 and Y 200, without a size limit (like the Nether, the team's decision); falling into the void kills. The ordinary islands are large and close enough to go from one to the other without a ship at the start of the game ("large islands" style, chosen by the team on 21 December 2026), with islets in the passages; they all form a single biome, the rift isles (rift, mist and dusk trees, water, common ores). The four dungeon biomes are very large islands, the size of the crash island (about 800 blocks): the rift reefs (welcoming, first dungeon), the petrified forest (crystal trees, rare wood, frozen mood), the crystal fields (luminous clusters, rich rift ore) and the abyss (mist, creatures, large dungeons). There is one per area of about 2,000 blocks a side, at a position and with a biome drawn at random (the team's decision), none less than 1,300 blocks from the landing area; the ordinary islands move away from their coasts. The sky takes up the spirit of the removed subspace (purple glow, no sun) but must live and move (asked by the team: the first sky looked painted): sea of clouds passing far below, layer of clouds above with a real effect of depth, large rift whirl turning in the sky, rippling auroras, moving trails and flashes. Instead of day and night, the rift pulses: it alternates calm phases and dark phases when hostile creatures are more numerous and when one can sleep to skip the phase. Rift storms, rare and dangerous, reduce visibility and throw rift lightning that hurts but recharges the cells left in the open air. Everything needed to live self-sufficiently exists there: wood, water, food, iron, copper, zinc, gold, redstone, lapis, fuel, rift ore. Diamond is only found in the dungeons.

**The story** (the team's decision, 29 December 2026). The Rift Creature is bored. It snatches pieces of worlds, with the creatures that live there, and lures people to its place for its amusement. The bosses are these creatures snatched along with their biome: it first makes us face the Lagoon Hermit, then the Sylvan Guardian. Exception, the Shard Queen: she chose to join the Creature and may have real dialogue. Seeing that we are strong, the Creature sends us to her. Once the Queen is beaten, it invites us to its islands, the abyss, to meet us in person. It is never seen whole: pieces of its body come through rifts to attack, and what we beat is only a fragment of it. Replaces the old idea of a Queen whose song kept the Creature asleep.

**The origin of the biomes** (the team's decision of 27 December 2026). For its amusement, the final boss of The Rift tears off pieces of worlds and locks them up in its own. The reefs were once a seabed, today almost without water: this justifies the aquatic temple of the first dungeon. The biome is redone as a seabed (coded on 27 December 2026, not seen in game yet): one large sea guaranteed, others at random from one reef to another, and seven creatures of its own. The petrified forest was a forest; the origin of the other biomes will be decided later: [reefs, former seabed](09-biome-recifs-fond-marin.md).

**The dungeons.** Four types of dungeons, one per giant island biome, to be done in this order: rift reefs, petrified forest, crystal fields, abyss (the team's decision, 25 December 2026), of increasing difficulty, guarded by creatures of The Rift. Each ends with a chest that gives a piece of the course. Each has its boss: the Lagoon Hermit (reefs), the Sylvan Guardian (petrified forest), the Shard Queen (crystal fields) and the Rift Creature, final boss (abyss). As in the Aether, they are generated at random and in unlimited number all over the world: each dungeon has its own boss, and exploring is enough to find another one (the team's decision). A rift compass, given by the refuge's trunk, points to each player's next step: hidden temple, forge of the village, nearest reef dungeon, then nearest forest dungeon. In a new world, the giant island nearest to the start is always a reef and its nearest neighbour a petrified forest (the team's choice, 29 December 2026); the others stay random. Going back to The Rift once finished therefore means returning to one's factories and looking for new dungeons. To open the final room of each dungeon, one must repair a mechanism and supply it with rift energy (the team's decision): so one has to come with Rift Create. The dungeon's blocks are unbreakable as long as its boss is alive (the team's decision, 24 December 2026). Each dungeon gives a fragment of the return beacon (four in all) and a blueprint: the petrified forest the crusher, the crystal fields the mixer and the workshop, the abyss the rift heart (provisional distribution, to be reviewed at step 6j); it is the boss of each dungeon that drops them. Wrecks of other ships (fixed blocks) give loot and clues.

**Learning rule (the team's decision, 26 December 2026).** In the four dungeons, each puzzle of the main boss's room is first introduced, in a simpler form, in a mandatory room of the dungeon: a single thing to understand, without a boss, almost without danger and without explanatory text. The upgraded versions of the bosses are not entitled to it: their mechanics are discovered during the fight, for the difficulty, and no room must reveal them. To do: rework the petrified forest dungeon, already coded, to apply this rule to it.

**Closed biomes: the gaze (the team's decision, 27 December 2026; coded and tested on the server, to be seen in game).** At the start, the petrified forest, the crystal fields and the abyss are closed to each player: as soon as you enter them, an eye is born in the sky and opens, then a rift rejects the player after 10 seconds onto an outer island, without damage nor loss; the music goes silent. Beating a boss opens the next biome to all the players present at the fight. Details: [closed biomes](10-biomes-fermes.md).

**The reef dungeon** (the team's decision, 25 December 2026). The rift reefs receive a major dungeon, the first of the four to do, so the easiest. It gives its own fragment, and four are now needed for the return beacon. Like the others, it only appears on an island never explored. The team likes its concept and wants it vaster and more imposing, with a second upgraded boss as in the forest (26 December 2026). Not coded yet.

*Design approved by the team on 26 December 2026, not coded yet: they will give the signal to start* ([reef dungeon](08-donjon-recifs.md)): 280 × 280 blocks over about 190 of height. A colossus of 100 blocks pours the water of a lake where a temple sleeps; a ruined city and gardens surround it. Four wings (24 rooms) each hide a valve; each closed valve lowers the water by one storey, and the empty lake opens the arena, hanging above the void. Boss: the Lagoon Hermit (200 HP), a giant hermit crab that carries a temple. Second boss, optional, after the first victory: the Deep Hermit (400 HP), in a cistern under the lake; its shell is a bell, which is cracked by ringing those of the room. Its defeat opens a garden of shells whose harvests come back. The Lagoon Hermit's puzzles are first introduced, in a simpler form, in mandatory rooms; those of the Deep Hermit are discovered in the fight. The machine blueprint that this dungeon gives will be chosen at step 6j. In new worlds, the giant island nearest to the crash island will ideally always be a reef island (the team's agreement).

*Done at step 6f (24 December 2026, checked on the server, to be approved in game by the team):* the petrified forest dungeon, one per giant forest island, 200 × 190 blocks over 75 of depth ([approved proposal](04-donjon-foret-proposition.md)). Giant dead tree, large cavern, four quarters that each hide a part of the mechanism, temple, great door and arena. The Sylvan Guardian has 250 HP, plus 50% per extra player up to four players, then fixed beyond that (the team's rule of 27 December 2026 for all the bosses: dungeons designed for four players at most), and drops one fragment per fighter, the blueprint of the crusher, bark and alloy. If all the players leave for 30 seconds, the fight starts again from scratch. An already explored island does not receive one.

*Second version (24 December 2026, to be approved in game by the team; [approved plan](05-donjon-foret-evolution.md)):* at 75% and 50% health (thresholds of 26 December 2026), the Guardian becomes invulnerable, keeps its roots and sends mini golems, until the players solve a puzzle in a room that opens on the side. The arena locks 20 seconds after its waking, with a message. You go down to it through a well with Create gears. The clues are in notes of the dungeon, never in the voice of the final boss.

*Tougher fight (24 December 2026, asked by the team, checked on the server and filmed, to be approved in game by the team):* between the two puzzles (phase swapped with the last one at the team's request, 26 December 2026; no advice on screen any more in the first fight), the Guardian is immortal and only a charge into a standing pillar hurts it; four or five are needed, out of twelve. From afar, it throws volleys of shards and boulders. From phase 2, a blast announced 5.5 seconds ahead hurts everyone who is not behind a pillar. The puzzles last 45 seconds at most: past this delay, the room throws the players out and the Guardian gets back 10% of its health. Rift storms are no longer felt underground and hide the distant islands.

*Useful rooms and second Guardian (25 December 2026, asked by the team, checked on the server, to be approved in game by the team):* after the first victory, the tomb of the crypts opens a staircase to three rooms grouped together: a mine with veins, an enchanting library and a forgotten workshop. A second Guardian, optional, waits there, an abandoned machine that is reactivated at the lever: 500 HP, new attacks, red texture. Eight coils recharge it and must be cut in time; in the final phase, one of them must be lit again and the Guardian made to charge into it. Beating it opens the sealed grate of the mine and gives one chest per fighter.

In the temple, the great door is on the axis of the grand staircase, behind the heart, and comes apart in rings when the puzzle is solved. A lever at the far end of each quarter lights one of the temple's four sources again; then pieces of conduit must be turned to link each source to the heart. Neither part, nor battery, nor cell: the chests only contain loot (asked by the team on 24 December 2026). After the victory, the forge of the prisons makes the petrified bark equipment from the rift crystal one. The full course is in the [walkthrough of the dungeon](06-donjon-foret-soluce.md).

**Shields and bows (26 December 2026, asked by the team, to be approved in game).** A rift crystal shield and bow (crafted at the crafting table, repair themselves in The Rift), the same in petrified bark (workshop or forge of the prisons, slow the opponent for 3 seconds) and a crystal arrow that flies straighter. Against the two Guardians, an arrow deals half its damage to the heart; their ground slam and their charge are blocked, but the shield drops for 5 seconds and the player is pushed back.

**The creatures.** Eighteen creatures (asked by the team on 19 December 2026; provisional names, voxel concept art in the project folder for the future Blockbench thread). Five passive ones: the gleaner (reefs, meat), the rift firefly (luminous swarms in the dark phase), the rift fish (rift water, can be fished), the cloud bird (nests in the clouds, eggs) and the crystal turtle (petrified forest, crystal shards). One neutral, the rift ray, flying mount to tame and saddle. Nine hostile ones, three per dungeon biome: petrified forest (petrified sentinel, crystal bramble that springs from the ground and immobilises, bark larvae in groups), crystal fields (shard swarm, prismatic strider that climbs everywhere, crystal shooter that floats and shoots from afar) and abyss (abyss prowler hidden in the mist, void jelly whose filaments cause levitation, torn shade that teleports through small rifts). Four bosses, one per type of dungeon: the Lagoon Hermit (rift reefs), the Sylvan Guardian (petrified forest), the Shard Queen (crystal fields) and the Rift Creature, final boss of the abyss, never seen whole: pieces of its body come through rifts to attack the player.

**Glider and grapple from the starting island: the cold forge and the hidden temple** (the team's decisions, 27 December 2026; coded and tested on the server, to be approved in game). The ember forge of the village's workshop is cold. To relight it, one needs the ember heart, kept in a temple hidden in the mountain to the north-west of the crash island: a giant face carved into the cliff, at the end of a gorge. No boss. Four wings, in any order, each teach one thing: the clouds, a flame to carry from brazier to brazier, the stone watchers and the breath. No puzzle is taken from a dungeon (the team's rule); showing the bosses' signs stays allowed. They relight four fires, which open the descent to the heart. At the summit, the fire runs from brazier to brazier down to the village. The relit forge makes forever, without energy, the glider (6 airship canvases, 4 sticks, 2 strings) and the grapple (6 iron ingots, 3 copper ones, 2 strings), and nothing else. Their old recipes are removed. In a world already started, an administrator adds it, or updates the old temple, with `/rift temple build`. Version 2 (same day, after the team's first visit): interior redrawn with 22 blocks of its own, no more statues nor teeth, path that starts from the airship's nose and passes far from the crash area, heart room in a glass lantern visible from below but closed from outside forever. After the next visit (same day): colossal door in the mouth of the face, which opens when the players arrive; a cutscene at the entrance and one for the final climb, which drops the player one turn below the summit; longer trials in the four wings (three fires above the clouds, five braziers to keep lit together, three seals that only a watcher's hammer lights again, three embers that the mask's breath sets ablaze). After the try of 28 December 2026 (the team did not understand what to do in several rooms): sparks rise above each objective, embers on the ground in front of each brazier count what is done, the first watcher itself shows that its hammer must be lured onto a seal, and the trial ends as soon as the three seals are lit; the flame is carried on a torch that burns down; real ornate doors with two leaves. In the dome (the team's agreement), taking the heart makes both bridges fall: you fight on the island above the void, the clouds catch whoever falls and allow climbing back up, and after the victory you leave by diving into them. The bridges come back when the room has been empty for thirty seconds. Images: `blockbench/dungeons/proposition_temple`.

*The team's second try (28 December 2026), coded and tested on the server, to be seen again in game.* The torch is taken unlit from a stand and is lit, like each brazier, with a right click. The success sound comes from the brazier at the far end of the wing. In the cloud room, you have to bounce to move forward. The bottom room is harder: five watchers, and their blows push back. When the fourth brazier burns, a scene shows the great hearth of the nave catching, then the door opening. In the dome, a real staircase runs along the wall. At the summit, the scene then shows the village and its cold forge, and the heart starts to shine.

*The team's third try (28 December 2026 in the evening), coded and tested on the server, to be seen again in game.* The torch lasts 30 seconds when walking, and each wing where one is carried has a stand and a burning fire. The bottom room becomes a real trial, feasible alone in castaway outfit: the fallen statues reform up to seven (three more per player), catch fire at half, and fire bursts out underfoot between two breaths. In the dome, the four watchers rise together from two players, two by two for a player alone; the clouds only come back for a fallen player. The great fire of the nave and the summit is a real volume.

**Moving from island to island** (the team's decision, 20 December 2026). As the ship is nailed to the ground, mobility progresses along the course. At the beginning: rock arches and ruined bridges around the crash island, trampoline clouds, and a rift glider, which benefits from the low gravity, and a rift grapple to hook onto nearby islands, both made at the village's forge. In the middle: the tamed rift ray. At the end: rift gates found in ruins, to be repaired and supplied with energy, to travel quickly between the islands already visited. No flying skiff. None of this depends on Sable.

**Standalone version** (asked by the team, 20 December 2026). In the end, The Rift will also be released alone, as a simple addon of Create, without Create: Aeronautics, Sable nor Dimensional Sable. Everything specific to the dimension (world, creatures, Rift Create, dungeons, movement) must therefore work without the navigation module, which has been separate in the code since the renaming. What depends on the ships (shipwreck, ship nailed to the ground, anchors, distress beacon, exit by jump, protector, The Rift anchor) needs an equivalent in the standalone version. Entrance (the team's decision): rare natural rifts open in the world and suck in whoever passes by, once the End dragon is beaten (config setting for servers without the End). Natural rifts stay in the version with Create: Aeronautics, disabled by default (the team's decision). Exit: the return beacon brings the player back where they entered, or to their bed. The Rift anchor becomes a portal to build in order to come back willingly.

**The Rift without Create (22 December 2026): removed from the mod, kept aside.** A mode playable with NeoForge alone was written and tested, then removed the same day at the team's request. Create, Aeronautics, Sable and Dimensional Sable therefore stay mandatory. Only the rift alloy (iron, copper, rift dust), used by the machines, and the steps below stayed. Details of the removed mode: [plan of the change](11-the-rift-sans-create.md).

**Identity of the biomes** (the team's decision, 21 December 2026, after an exploration where all the biomes looked alike; target level: the Twilight Forest, without copying it). Each biome has its relief, its ground, its vegetation, its mood and a landmark visible from afar. The ordinary islands keep the ground of the crash island (the team's grass; the team's correction of 21 December 2026). Rift reefs (a full biome, welcoming): islets, mossy stone arches, cascades that fall into the void, hanging roots under the islands, mist trees, light and warm sky; golden moss ground (the illustrations prevail, the team's decision). Petrified forest (dead and silent): flat and low relief, stone needles, rift ash on rift slate, leafless bone trees with crystal shards, petrified giants (3 x 3 trunks of 30 blocks) and lying trunks, grey-blue fog, falling ash. Crystal fields (dazzling): terraces of stone in pink and white strata, canyons, crystal sand, leaning crystal spires of 20 to 30 blocks, open geodes, turquoise and pink sky, chimes. Abyss (threatening): island pierced with red-edged chasms that open onto the void, black abyss moss veined with luminous red, giant pulsing mushrooms, hanging tendrils, almost night, very short fog, muffled beats. The relief specific to each giant island goes through the density function of the giant islands, which already knows their type. References: concept/the_rift_biomes_v1.png, textures/planche_biomes_v1.png.

**Generation of the islands** (step 6a, December 2026). The ordinary islands form the "rift isles" biome: ground of the crash island (rift grass), rift and dusk trees, rare arches. The reefs are the fourth type of giant island (hills, peaks, mossy arches, cascades), that is a quarter of the giant islands. Position, biome and relief of the giant islands are drawn from the world's seed. A round empty area surrounds the crash island. Each biome has its ruins: 23 structures, with chests specific to the biome. All the islands have cave networks, and the underside of the giant islands is thick and irregular. The ores follow the difficulty: ordinary islands, then reefs, forest, crystals and abyss; about 30% of the veins can be seen on the walls.

**The exit.** With the 4 fragments of the dungeons (one per type), the rift heart and 8 full cells, at the rift workshop, one crafts a return beacon, which is placed on the ship. The ship itself is already released by the victory over a first abyss boss (the team's decision, 24 December 2026). The beacon allows a jump out of The Rift to the anchor the failed jump was aiming at (the team's decision): the ship finishes the planned journey. If this anchor has disappeared in the meantime, it comes out at its departure anchor, or failing that at the respawn point of the original world. The beacon is used up on leaving.

**The two major items.**

- Rift protector: block placed on the ship that forms a shield during the jump. As long as it is active, a jump can no longer end in a shipwreck. It consumes nothing: it is a rare end-of-course item, free once obtained (the team's decision). Its blueprint is unlocked at the first exit from The Rift; each protector requires a rift heart, so a new victory over the boss. It shows a dome during the vortex.
- The Rift anchor: special anchor that forces the passage to The Rift. It allows going back there willingly, or sending a friend there to rescue a stranded ship. A ship that arrived this way is not nailed to the ground. It can be placed anywhere outside The Rift (the team's decision); its special code leads into The Rift (crash island or chosen point).

**Order of work.** The steps are done in order, each finished and approved before the next (the team's decision).

| Step | Content | Check |
| --- | --- | --- |
| 6a | Dimension, biomes, island generation, sky; crash island and ruined village (NBT structures) | Server: generation without error, structures placed |
| 6b | Shipwreck: probability, red vortex, arrival on the area, ship nailed to the ground, jumps blocked, distress beacon, one expedition at a time, cancelled if one leaves without finishing | Server: shipwreck forced by a test command, flight and jumps refused |
| 6c | Rift Create, basic energy: condenser, conduits, cells; warehouse of the village | Server, then in game by the team |
| 6d | Rift Create, machines: crusher, press, mixer, drill, workshop | In game by the team |
| 6e | Procedural resources, trees, plants, passive creatures, recipes | Server: loot, recipes; in game: survival from the village |
| 6f | Dungeons, wrecks, hostile creatures, guardian | In game by the team |
| 6g | Return beacon: release of the ship, exit jump to the target anchor | Server: exit, protected areas, free place |
| 6h | Rift protector, The Rift anchor | Server then in game by the team |
| 6i | Ponder, JEI, FR/EN translations, advancements, CHANGELOG | In game by the team |
| 6j | To do at the very end: review the full progression with the team, the order of advancement and the distribution of the machine blueprints among the four dungeons (the team's decision, 26 December 2026) | Distribution chosen by the team, then a full survival game |

*Done at step 6a (21 December 2026; first version compiled and checked on the server, new generation being tested):* dimension `therift:rift` (Y 0 to 256, neither day nor night, usable beds). First version refused by the team (it looked like the End: small islands everywhere). New generation: large ordinary islands close together, all floating reefs, and very large dungeon islands (petrified forest, crystal fields, abyss; about 800 blocks, one per area of 2,048 blocks, random biome; list with `/rift giants`). Thick fog in the abyss. Gravity × 0.6 and fall damage × 0.6 for the creatures, without effect on the ships. The crash island is placed as the dimension is generated, landing area at 0 114 0, colony 288 blocks to the east. Eight journals of castaways (FR/EN) are in the colony's chests. Ahead of 6e: trees, plants, clusters, ores, floating clouds and crystals, lakes and springs of rift water. Sky (passing clouds, whirl, auroras), fog and gravity approved by the team on 23 December 2026; the crash island will be adjusted at the end. Added afterwards (23 December 2026, tested on the server): relief specific to each giant island and thick underside right from the coast, caves, ruins that can be found with /locate, visible ores; micro-islands of 3 to 14 blocks above the void between the islands, from Y 55 to 195, to cross with the grapple and the glider (neighbouring islet at 17 blocks, median); lying petrified trunks (forest), terraced lagoons (reefs), red-veined edges of the chasms (abyss); rift storms (fog, restless sky, lightning that recharges the cells in the open air); sleep that ends the dark phase; cycle of the pulsation: 10 min of calm phase, 3 min of dark phase (the team's choice, 23 December 2026). The drifting islands, moved to step 6e (the team's decision), are written: a quarter of the one-piece micro-islands follow a path drawn at random (level, vertical, sloping or in a loop, 1.5 block/s), stop near a ship and sink if their core is removed (approved by the team, 24 December 2026). No entry into the dimension in normal play yet: it will come with the shipwreck (6b).

**State of the next steps** (22 December 2026; tested outside normal play, to be approved in game by the team)

| Step | Already in the mod | Missing |
| --- | --- | --- |
| 6b | Shipwreck of the ships: probability, red vortex, descent, nailed ship, expedition, rescue by the anchors, gauge of the console; entry on foot, respawn at the bed or at the colony with the inventory | Approved by the team on 23 December 2026; return in survival to come (return beacon, steps 6f and 6g) |
| 6c | Repairable condenser, conduits, battery, energy in CU | Nothing: approved by the team on 23 December 2026 |
| 6d | Crusher, press, mixer, drill, workshop, converters, blueprints, reading of Create's recipes (compacting and sequenced assembly included) | Approved by the team on 23 December 2026; the blueprints of the crusher, the mixer and the workshop in survival remain: they come from the bosses (6f) |
| 6e | 9 peaceful creatures, including the ray to tame and ride, icons redone; glider (in hand, or worn: in place of the chestplate, or in a dedicated slot if Curios is installed; it opens on a double press of jump); grapple (range 50 blocks; worn on the forearm in its Curios slot and fired with R, or held in hand; brought forward from 6f at the team's request: pulls the player, also hooks onto clouds, follows the drifting islands); drifting islands; one effect per set of tools and armour (crystal: repairs itself in The Rift; bark: slows and holds back knockback), explained by a book; cries of the creatures; Minecraft's tools worn out twice as fast in The Rift; fruit platter (approved by the team on 24 December 2026) | Nothing: approved by the team on 24 December 2026 |
| 6f | 9 hostile creatures, more numerous in the dark phase | Reef, crystal and abyss dungeons with their bosses, wrecks |
| 6g | Distress and return beacons, on foot | Ingredients of the return beacon in survival (bosses), exit of the ship |

Natural rifts exist but are disabled by default. Step 6h is not started.

**Change of scenery** (asked by the team, 19 December 2026: to feel as far from home as possible, as in the Aether). The player must recognise almost nothing vanilla on arriving. The following seven ideas are kept (the team's decision):

- No vanilla block visible in the wild: stone, soil, wood, coloured water (purple), mist and light are specific to The Rift.
- Basic ores dressed for The Rift: same items obtained, textures in the colours of the rift.
- Tools and armour of The Rift (rift crystal, then petrified bark), with one effect each; vanilla tools wear out faster in The Rift.
- Blocks with a mechanic of their own: rift clouds (you bounce, you go through from below), crystals that float when mined, luminous mushrooms that pulse with the rift, islands that drift slowly.
- A flying mount to tame (the rift ray, neutral), to cross between the islands as long as the ship is nailed to the ground.
- Lower gravity (higher jumps, slower falls) and soundscape with music specific to each biome.
- Its own farming: seeds and crops of The Rift, vanilla seeds do not grow on rift dirt.

**Inventory of milestone 6** (19 December 2026, provisional names). About 95 blocks, 55 items, 19 creatures (including one mount and 4 bosses) and 10 structures are to be created, change of scenery included; the rest reuses Minecraft, Create and the mod.

| Family | Content | Number | Step |
| --- | --- | --- | --- |
| Terrain | Riftstone, abyss stone, rift dirt and grass, polished riftstone, rift bricks (with slabs, stairs, walls). Stone, polished and bricks are those of the decorative range, which take the terrain's textures (the team's decision of 20 December 2026); added to them are the abyss stone, the dirt, the grass and the rift water (fluid and bucket) | ~16 | 6a |
| Rift wood (reefs) | Log, wood, planks, slab, stairs, fence, fence gate, door, trapdoor, leaves, sapling | 11 | 6e |
| Petrified forest | Petrified log, crystal planks, crystal leaves, crystal sapling | 4 | 6e |
| Building woods (added by the team, 20 December 2026) | Mist wood (light bluish grey) and dusk wood (dark brownish mauve), with a discreet grain, for building: log, planks, leaves, slab, stairs, fence, fence gate, door, trapdoor each | ~20 | 6e |
| Crystals | Rift crystal block, small, medium and large cluster | 4 | 6e |
| Ores (in riftstone) | Iron, copper, zinc, gold, redstone, lapis, ember crystal (fuel), rich rift ore | 8 | 6e |
| Flora | Rift berry bush, edible plant, luminous mushroom, tall grass | 4 | 6e |
| Rift Create: energy | Condenser (with its "broken-down" state for the warehouse), conduit levels 1 to 3, rift battery | 5 | 6c |
| Rift Create: machines | Crusher, press, mixer, drill, workshop | 5 | 6d |
| Rift Create: bridges | Rotation to rift converter, rift to rotation converter | 2 | 6d |
| Dungeons | Dungeon mechanism (to be repaired and supplied), door of the final room, dungeon creature generator | 3 | 6f |
| Major items | Rift protector, The Rift anchor | 2 | 6h |
| Distress anchors | Portal on foot (entity or temporary block in front of the anchor) | 1 | 6b |
| Movement (20 December 2026) | Rift gate (multiblock, ruined / repaired); items rift glider and rift grapple; entity natural rift (standalone version, disabled by default with Aeronautics) | 1 block + 2 items + 1 entity | 6e, 6f |
| Biome blocks (21 December 2026) | Per biome (sheet textures/planche_biomes_v4.png): reefs 12 (golden moss and its carpet, golden grass, mossy stone, cobble, moss, ivy, hanging roots, two flowers, luminous lantern flower); petrified forest 12 (ash as a block and as a layer, ash gravel, slate raw, cobbled, polished and in bricks, bone log and planks, dead bush, pale lichen, luminous ash mushroom); crystal fields 13 (crystal sand and sandstone, four strata stones, cyan and magenta crystal, geode shell, budding crystal, two clusters, crystal sprouts); abyss 9 (moss and veined moss, carpet, cobble, luminous cracked stone, crimson cap, tendrils, black fern, red bulb). Slabs, stairs and walls for the cut stones | 46 blocks | 6a |

| Items | Content | Number | Step |
| --- | --- | --- | --- |
| Course | Distress beacon, rift compass, 4 beacon fragments, rift heart, return beacon | 8 | 6b, 6f, 6g |
| Blueprints | One per Rift Create machine (condenser, conduits, battery, crusher, press, mixer, drill, workshop, converters), blueprint of the protector | ~10 | 6c, 6d, 6h |
| Story | Journals of former castaways (written books placed in the chests) | ~8 texts | 6a |
| Food | Rift berry, fruit platter, raw and cooked gleaner meat | 4 | 6e |
| Materials | Rift crystal, crystal shard, ember crystal, abyss dust (loot), petrified bark | ~5 | 6e, 6f |
| Spawn eggs | One per creature | 6 | 6e, 6f |

| Creature | Role | Biome | Step |
| --- | --- | --- | --- |
| Gleaner | Passive, meat | Floating reefs | 6e |
| Rift firefly | Passive, lights up the islands in the dark phase | Everywhere | 6e |
| Rift fish | Passive, can be fished | Rift water | 6e |
| Cloud bird | Passive, lays eggs | Floating reefs, clouds | 6e |
| Crystal turtle | Passive, drops crystal shards | Petrified forest | 6e |
| Rift ray | Neutral, flying mount to tame and saddle | Everywhere | 6e |
| Petrified sentinel | Hostile, guards the dungeons | Petrified forest | 6f |
| Crystal bramble | Hostile, springs from the ground and immobilises | Petrified forest | 6f |
| Bark larva | Hostile, attacks in groups | Petrified forest | 6f |
| Shard swarm | Hostile, spinning shards | Crystal fields | 6f |
| Prismatic strider | Hostile, crystal spider | Crystal fields | 6f |
| Crystal shooter | Hostile, floats and shoots from afar | Crystal fields | 6f |
| Abyss prowler | Hostile, fast, hidden in the mist | Abyss | 6f |
| Void jelly | Hostile, causes levitation | Abyss | 6f |
| Torn shade | Hostile, teleports through small rifts | Abyss | 6f |
| Lagoon Hermit (reefs) | Boss, fragment + one blueprint (chosen at step 6j) | Reef dungeon | 6f |
| Sylvan Guardian | Boss, fragment + blueprint of the crusher | Petrified forest dungeon | 6f |
| Shard Queen | Boss, fragment + blueprints of the mixer and the workshop | Crystal fields dungeon | 6f |
| Rift Creature | Final boss, never seen whole, rift heart | Abyss dungeon | 6f |

| Structure | Content | Step |
| --- | --- | --- |
| Crash island | Fixed island, area of about 128 × 128 that looks natural, relief | 6a |
| Ruined village | Houses, well, fields, warehouse with the broken-down condenser, chests and journals | 6a |
| Reef dungeon | First of the four: rooms, boss's arena (fragment + one blueprint); design approved, not coded yet | 6f |
| Petrified forest dungeon | Rooms, mechanism, final chest (fragment + blueprint of the crusher) | 6f |
| Crystal fields dungeon | Rooms, mechanism, final chest (fragment + blueprints of the mixer and the workshop) | 6f |
| Abyss dungeon | Rooms, mechanism, boss's arena (fragment + heart) | 6f |
| Small ruins | Blueprints of the other machines, loot | 6d |
| Ship wrecks | Fixed blocks, loot and clues | 6f |

| Additions for the change of scenery | Content | Number | Step |
| --- | --- | --- | --- |
| Own ores | Versions of the basic ores dressed for The Rift (the team's decision): iron, copper, zinc, gold, redstone and lapis in riftstone, with textures in the colours of the rift, but which give the normal items (raw iron, Create's raw zinc…). They carry the tags c:ores, so Create and the other mods recognise them without adaptation | 6 blocks | 6e |
| Rift water | Purple fluid (source, bucket), which replaces vanilla water in the wild | 1 block + 1 item | 6a |
| Blocks with a mechanic | Rift cloud (bounce, can be crossed from below), floating crystal (flies off when mined), pulsing mushroom, drifting islands (small islands that move slowly) | ~5 | 6a, 6e |
| Crops | 3 crops of The Rift (seeds, plant, harvest), vanilla seeds do not grow on rift dirt | 3 blocks + 6 items | 6e |
| Tools and armour | Two sets (rift crystal, then petrified bark): sword, pickaxe, axe, shovel, hoe, 4 pieces of armour, with one effect per set; vanilla tools worn out faster in The Rift | 18 items | 6e, 6f |
| Flying mount | The rift ray, neutral, becomes a mount to tame and saddle, to go from island to island | 1 saddle | 6e |
| Gravity and music | Lower gravity for entities (higher jumps, slower falls), one piece of music per biome | system + 4 tracks | 6a, 6i |

**The rest, apart from blocks and creatures.** Data of the dimension: type, noise settings for the islands, 4 biomes, generation features (trees, ores, flora), structure sets, loot tables. Rendering: sky of The Rift, calm and dark pulsations, rift storms and lightning, red vortex of the shipwreck, dome of the protector, effects of the machines. Sounds: ambience per biome, pulsation, storm, machines, creatures, bosses. Systems: probability of a shipwreck, expedition (server save), ship nailed to the ground, portals on foot of the anchors, respawn at the village. Advancements: "Castaway" tab, about 12. Config: shipwreck option. Plus: Blockbench models, textures, Ponder, JEI, FR/EN translations.

**Risks.** Nailing a Sable ship to the ground: a fixed link with the world (as for the connector) or a permanent hold, which must withstand Aeronautics' thrusters and balloons, including after a restart. The lower gravity must affect the players and the creatures without upsetting the physics of the Sable ships (to be checked from 6a), and the drifting islands must not collide with the ships. The Rift Create is a small Create to write: the list of machines must be kept short at the beginning. Creatures, guardian and dungeons require models, AI and structures. The free place at the exit is searched for in a bounded volume, otherwise the jump is refused with a clear reason.

**Bonus milestone, to do later (the team's decision, 7 December 2026): real transparent portals.** A rift would show the other dimension live, like Immersive Portals, but with home-made rendering compatible with Sable. It is a very big piece of work: the client must load and draw two worlds at once, then cut them at the edge of the rift, on top of the rendering of the ships by Sable. In the meantime, the departure rift shows the animated sky of the subspace, drawn in the current world, and the real change of world is hidden in the fade of the passage.

### ENDGAME milestone

Requested by the team on 27 December 2026, to do at the end, after all the other milestones. It groups what will be added at the end of development. Nothing is designed yet, and the list stays open.

- **Boss rush**: fight the bosses one after the other.
- **Rebuilding a village in The Rift**: a "management game" system whose goal is to rebuild a village.
