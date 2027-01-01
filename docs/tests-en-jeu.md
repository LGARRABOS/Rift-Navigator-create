# Development and test protocols

[← Back to the home page](../README.md)

These protocols were written along the milestones. The oldest ones sometimes describe a screen or a texture that has changed
since: when in doubt, [CLAUDE.md](../CLAUDE.md) and the [changelog](../CHANGELOG.md) prevail.

Everything is in the creative tab **The Rift**. The test ships (`therift_test_ship`,
`therift_daughter_ship`, `therift_mothership`) are in `src/dev/resources`: they are loaded by
`runClient` / `runServer` but absent from the published jar (`-Prift.includeTestShips` to put them back in). The test
commands are active in development launches (property `therift.testCommands`).

## Starting the test game

Prerequisite: **Java 21** installed, for example with `winget install EclipseAdoptium.Temurin.21.JDK`.
Gradle 8.12 does not run on Java 25: the file `gradle/gradle-daemon-jvm.properties` asks it
to use Java 21 even if a more recent version is installed by default.

In this folder, in PowerShell:

```powershell
.\gradlew.bat runClient
```

The first launch downloads Minecraft, NeoForge and the mods (several minutes). The game opens with
only the necessary mods: Create, Create: Aeronautics, Sable, Dimensional Sable and The Rift,
plus JourneyMap (minimap and landmarks, only for the tests; it is not a dependency of the mod).
The test worlds are in the folder `run`.

## Testing milestone 1 in game

**Creative** world, **commands allowed**. After each jump, check: no lost block, gears
turning, player still seated, right position and right dimension, no fall nor crash.

| Step | Command | Expected |
| --- | --- | --- |
| 1. Test ship | `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship` | 9 × 11 raft that floats, gears turning |
| 2. Fallback if 1 fails | `/execute positioned ~ ~10 ~ run sable spawn platform 8 minecraft:oak_planks` then place a Create seat | Platform (it falls, that is normal) |
| 3. Sitting down | right click on a seat | — |
| 4. Same dimension | `/rift warp @n ~ ~ ~500` | Ship and player 500 blocks further |
| 5. Nether and back | `/rift warp @n ~ 150 ~ minecraft:the_nether` then `/rift warp @n ~ 150 ~ minecraft:overworld` | Ship intact in each dimension |
| 6. **Gate of the milestone** | `/rift test @n 20 500 minecraft:the_nether` | "Rift test done: 20/20 jumps succeeded" |
| 7. Standing on the deck | redo step 4 without being seated | The player follows the ship (death will come at milestone 3) |
| 8. Save | quit then reload the world | Ship still there and intact |

`@n` means the nearest Sable ship. In case of a problem: screenshot, `run\logs\latest.log`,
and the folder `run\crash-reports` if the game crashes.

## Testing milestone 2a in game

**Creative** world, **commands allowed**. The textures are provisional (Minecraft and Create blocks).

| Step | Action | Expected |
| --- | --- | --- |
| 1. Creative tab | Open the creative inventory, tab **The Rift** | Generator, emitter, anchor, tier 2 anchor, anchor key |
| 2. Ship | `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`, then place **a generator** and **an emitter** on the deck | Both blocks stay on the ship |
| 3. Generator alone | Right click on the generator | "Rift Generator" screen, ship named "Ship VSX-…", empty list with a help text |
| 4. Anchor | `/tp ~300 ~ ~`, place a **dimensional anchor** on the ground | Message "Anchor … placed, id RFT-…" |
| 5. Settings | Right click on the anchor: rename it "Base", height 60, Save | Message "Settings … saved" |
| 6. Anchor too close | Place a 2nd anchor less than 64 blocks away | Refused, message "Too close to anchor Base" |
| 7. Key | Right click on the anchor with a blank key | Key engraved, shiny, tooltip "Base, RFT-…" |
| 8. Learning | Back to the ship, right click on the generator with the engraved key | "The generator learned anchor Base", the key stays in hand |
| 9. **Jump** | Sit down, open the generator, click on "Base", then **Jump** | The ship and the player arrive above the anchor, 60 blocks higher; message "Jumped to…" |
| 10. Cooldown | Open the generator again | "cooling down, N s left" counting down from 60; Jump button greyed out |
| 11. Without an emitter | Break the emitter, open the generator again | "no rift emitter on this ship"; place it again |
| 12. Blocked space | Place a block 60 blocks above the anchor, then jump to it | "arrival space blocked (block at x y z)", no movement |
| 13. Tier 2 in the Nether | Place a **tier 2 anchor** in the Nether (air above), engrave a key, learn it, jump from the Overworld | Arrival in the Nether, below the ceiling (Y 120 at most) |
| 14. Tier 1 of another dimension | Learn a tier 1 anchor of the Nether from the Overworld | Red line "tier 1 anchor in another dimension" |
| 15. Broken anchor | Break a known anchor, open the generator again | Red line "anchor gone"; Forget button to erase it |
| 16. Save | Quit then reload the world | Anchors, settings and learned anchors kept |

Useful operator commands: `/rift anchors` lists all the anchors; `/rift jump @n RFT-XXXX` makes the
nearest ship jump to an anchor through the same path as the button (the generator learns it along the way).

The access mode "Allowed ships" is tested with two players (local network): the ships of the anchor's
owner are always allowed, those of the others appear in the list of the anchor's screen after having learned
the key, and can only come if they are ticked.

## Testing milestone 2b in game

The cost of a jump is counted in charge units (CU): `C = (4 + D/250) × (1 + N/1000) × k`, rounded up to the next multiple of 8 (whole cells) and capped at 96 CU (12 cells of 8 CU). Beyond 2,000 blocks, D is replaced by `2,000 × (2 × √(D/2,000) − 1)`: long trips cost less and less per block. D is the distance
(Overworld equivalent), N the number of blocks of the ship and k = 1.5 if the jump changes dimension. A cell is worth
8 CU; the generator has 12 slots. Each jump completely empties the cells it uses (the least charged
first). The cell charger comes at milestone 4: in the meantime, full cells come from the creative tab.

| Step | Action | Expected |
| --- | --- | --- |
| 1. Creative tab | Tab **The Rift** | In addition: full cell (shiny), empty cell, raw rift shard, rift ore |
| 2. Cells | Tooltip of a full cell | "Charge: 8 / 8 CU", full purple bar |
| 3. Generator screen | Right click on the ship's generator | Anchors at the top, **12 slots** in purple, player's inventory at the bottom; line "Cells: 0 CU · ship of N blocks" |
| 4. Cost shown | Hover over a known anchor | "Cost: X CU, cells are emptied whole" (X = CU really withdrawn); the line is red "not enough cell charge" without cells |
| 5. Loading | Drag 1 full cell (or shift-click) into a slot | The total goes to 8 CU, the line turns white again if the cost is covered |
| 6. Paid jump | Jump to an anchor at ~300 blocks | "Jumped to …, N CU spent"; the used cell is empty (empty bar, name "(empty)") |
| 7. Not enough | After the cooldown, jump without a full cell | Jump button greyed out, tooltip "not enough cell charge" |
| 8. Between dimensions | Jump to a tier 2 anchor in the Nether | Cost multiplied by 1.5 compared with the same distance |
| 9. Very far | Anchor at 1,000,000 blocks | Cost of 96 CU, jump possible with 12 full cells of 8 CU (5 min vortex, maximum duration) |
| 10. Hopper | Hopper placed on the generator, cells inside | The cells go into the slots |
| 11. Breaking the generator | Break a generator that contains cells | The cells drop on the ground |
| 12. Ore | Go to the End (`/execute in minecraft:the_end run tp @s 1500 80 0`) on an outer island, dig the End stone | Purple veins fairly common; iron pickaxe at least; 1-2 raw rift, Fortune applies, Silk Touch gives the ore back |

## Testing milestone 2c in game

The ship now carries **two blocks**: the **navigation console** (known anchors, keys, choice of the anchor,
jump button) and the **rift generator**, the engine (energy cells and rotation), which can be elsewhere on
board. A jump is prepared in two stages: the generator **draws rotation**, then it empties the cells and opens the
rift. The generator is a Create kinetic block: a shaft only enters through its **two gear faces** (it is
placed along the line of sight, like a shaft; **Create's wrench** changes its axis, crouching it picks it up). During the charge it imposes **16,384 SU** on the network, whatever the
speed, until it has accumulated `E = 128 × (1 + N/500)` kSU·s (about 9 s for a small ship). When overstressed or
without rotation, the charge pauses. During the charge, it emits a redstone signal of strength 15.

The **flywheel bearing** serves as a rotation battery. The **flywheel masses** are placed around it, in
the plane perpendicular to its axis (9 × 9 square centred on the bearing, 64 masses at most). Each mass stores
32 kSU·s and supplies 1,024 SU. Without a redstone signal, the bearing fills with 90% of the free capacity of the network;
with a signal (that of the charging generator, for example), it gives back. 16 masses are enough to supply the 16,384 SU.

The settings are in `run\config\therift-server.toml` (range, cooldown, costs, charge, flywheels).

| Step | Action | Expected |
| --- | --- | --- |
| 1. Creative tab | Tab **The Rift** | In addition: flywheel bearing, flywheel mass |
| 2. Kinetic generator | On the ship, place the generator, turn it with Create's wrench if needed, then connect the creative motor (or a shaft) to a gear face | Right click: generator screen "Idle · N RPM" in green ("Not turning" in orange if the shaft is on the wrong face); goggles: no stress impact at rest |
| 3. Console | Place a **navigation console**, teach it the anchor with the engraved key, open it | Anchors, "Cells: N CU · ship of N blocks", "Rotation: X kSU·s"; button **Charge and jump**. A key on the generator answers "Keys are learned at the navigation console" |
| 4. **Charge with the motor** | Choose an anchor, Charge and jump | Purple bar under the state "Charging: N% · 16 RPM"; button **Cancel charge**; jump after about 9 s, message "Jumped to…" |
| 5. Cancelling | Start a charge again (after the cooldown), click Cancel charge | "Charge cancelled"; cells intact |
| 6. Interruption | During a charge, break the emitter | "Charge interrupted. Jump impossible: no rift emitter…"; cells intact |
| 7. Overstress | Replace the creative motor with a weak source (hand crank, water wheel) | "Charge paused (N%): network overstressed", the bar no longer advances |
| 8. Flywheel | On the ground: creative motor → flywheel bearing (shaft along the axis), 16 masses around it in the perpendicular plane | Goggles: "16 masses, 16,384 SU output", stock rising up to 512 kSU·s, "Filling" |
| 9. Comparator | Comparator against the bearing | Signal that rises with the filling (0 to 15) |
| 10. Giving back | Remove the motor, place a redstone block against the bearing, a shaft on the other side | The shaft turns (at the network's last speed, 64 rpm otherwise); "Releasing" |
| 11. **Charge with the flywheels** | Ship without a motor: generator against the bearing (same axis), 16 masses or more, bearing filled beforehand (breaking it empties it: fill it on the ship with a motor then remove the motor) | When the charge starts, the bearing gives back (signal of the generator), the charge advances, the bearing's stock goes down by E; after the jump, the bearing goes back to "Filling" |
| 12. Save | Quit during a charge, reload the world | The charge resumes where it was |

To redo protocols 2a and 2b: what they say of the generator for the anchors, the keys, the list and the jump is now
done at the **console**; the cells go into the **generator**, which must be turning (step 2). A ship
without a console, without a generator or with two of either cannot jump.

## Testing the end of milestone 2 in game (scan, alert, radar)

Take the world of the previous tests (ship with console, generator, emitter, charged cells and
at least two known anchors, one of them in another dimension if possible).

**Scan before placing**

1. Tier 1 anchor in hand, crouching, right click on the ground: the anchor is not placed. An outline appears
   for 10 s (green if all is well, red otherwise): volume of 15 × 15 by 32 high, centred 100 blocks
   above, with a purple plane (opening) and a purple line from the ground. At the top left, four
   indicators: free space, ceiling and limits, neighbouring anchors, chunks.
2. Same thing with a tier 2 anchor: volume of 41 × 41.
3. The checked volume is 100 blocks above the anchor: a tree or nearby relief does not get in the way. To see the
   refusal, place a column in the volume (for example `/fill ~ ~95 ~ ~ ~105 ~ minecraft:stone`), then scan in the
   same place: red indicator "Space blocked at x y z", offending block framed in red.
4. Scan less than 64 blocks from an existing anchor: red indicator with its name and the distance.
5. In the Nether at Y 100: red indicator "too high". On a ship: red indicator.
6. Without crouching, the anchor is placed as before.

**Arrival alert**

7. Stand near the targeted anchor (`/tp`, less than 96 blocks) and start the charge from the console (or
   `/rift charge @n <code>`). Expected: at the arrival point, a crack in the colour of the rift appears and
   lengthens with the charge; a luminous column (coloured dust and sparks) rises from the anchor up to it,
   with a ring turning around the arrival area and a small ring on the ground, visible from afar; siren and
   bell higher and higher in pitch; line in the middle of the screen "⚠ Incoming ship …" at the first alert,
   then for the last 5 seconds; message "Ship … arriving in N s" above the hotbar.
   Departure rift open: line "may emerge at any moment". On board the leaving ship, same presentation:
   line in the middle of the screen at the start of the charge, for the last 5 seconds, when the rift becomes
   crossable and after the successful jump; action bar the rest of the time. No more large full-screen title. At the jump, the crack closes and the arrival rift opens in its place.
   Cut the rotation: the message changes to "paused".

**Radar of the console**

8. Open the console: radar on the left (north up, yellow arrow = heading of the ship, on the side where the
   pilot facing the console looks), list on the right. The zoom is set on the farthest anchor.
9. Turn the ship: the arrow follows (open the screen again).
10. Wheel on the radar: zoom (the scale is shown at the bottom left). An anchor out of range stays on the edge.
11. Hovering over a dot: record of the anchor. Click: it is selected (purple frame on the radar and in the list,
    name on the jump button). Green dot = reachable, red = blocked; cross = tier 2.
12. Tier 2 anchors of another dimension: one dot per dimension under the radar; hovering = the list.

## Testing milestone 3a in game (visible rifts and crossing)

The jump no longer starts at the end of the charge: a rift opens in front of the emitter, in the direction it
points to, and the ship crosses it before it closes (20 s, adjustable in
`config/therift-server.toml`, section `rifts`). Once formed, the rift sucks the ship in at 10 blocks/s
(`pullSpeed`, 0 = the pilot must cross it with their own propellers). Colour of the rifts per destination dimension in the same
section (purple by default, red to the Nether, pale green to the End). Size: width = cross-section of the ship
+ 4 blocks, + 25%; height = 1.8 times its own, at least 90% of the width and 10 blocks; capped by the tier of
the anchor (T1: 15 wide, 24 high); multiplier `sizeScale` in the same section.

Test ship: console, driven generator, emitter turned towards the front of the ship, charged cells,
propellers or thruster to move forward. Debug commands: `/rift push @n <vx> <vy> <vz>` (gives a velocity in
blocks/s) and `/rift velocity @n` (position and velocity).

1. Start the charge: the crystal of the emitter lights up and starts turning, faster and faster; it
   stops when the beam goes out. A straight luminous beam leaves the emitter, lengthens and thickens with the charge; on
   board, a message "Rift opening in N s" above the hotbar.
2. End of the charge: the rift forms in about 4 s, 4 blocks in front of the ship, at the end of the beam stretched towards
   it: first a thin crack that snakes and lengthens, then its outline that moves apart, then the inside that
   fills up with a flash of the edge. Luminous trails (purple and blue) run from the rift towards
   the rear of the ship. Glow through Veil. Message "Rift open: fly through it! (N s)".
3. Do nothing: once the outline has moved apart (from 2 s), the rift sucks the ship in, recentres and
   stabilizes it; as soon as it touches its plane, it jumps. It comes out above the anchor through an arrival rift of the same colour (quick opening), keeping
   its velocity, then that rift closes by itself (4 s). Crossed too early (mere crack): nothing happens, you
   must turn around and cross it again.
4. Stay still for 20 s: the rift closes, message "The rift closed"; the cells are not
   emptied, only the rotation energy is lost.
5. While the rift is open, start a charge again: refused ("a charge is already running").
6. Move more than 160 blocks away from the rift: it closes.
7. Jump to the Nether: red rift at both ends; to the End: pale green.
8. Seated during the crossing, then standing up on arrival: no throw.
   The ship comes out level (heading kept) and stays stable for a few seconds, even if it was tilted before the jump.
9. `/rift jump @n <code>` (debug) still jumps at once, with the arrival rift.

## Testing the end of milestone 3 in game (passengers, dimensions, saves)

The rift is now **deadly**: any living being standing on board at the moment of the jump is torn apart ("X was
torn apart by the rift"), its body and items fall in front of the departure rift. Only
passengers seated in a seat of the ship, Creative and Spectator, and the entities of the tag
`therift:rift_immune` survive. Option `lethalRift = false` in the section `rifts` of
`config/therift-server.toml`: everyone goes through alive, as before (the protocol "standing on the deck"
of milestone 1 is redone with this option).

1. In Survival, standing on the deck, start a charge: "Sit down in a seat: jump in N s!" in red
   above the hotbar; the last 10 seconds, in the middle of the screen with an alarm (beeps).
   Seated, you see the normal countdown.
2. Rift open, still standing: "Sit down! The rift tears apart anyone standing" every second,
   and the rift creaks.
3. Stay standing during the crossing: death, death message in the chat, items on the ground (or falling) in front of the
   departure rift, not on the ship. The ship jumps normally.
4. Start again seated in a Create seat: you arrive alive in the same place. A seated sheep or villager
   (led to the seat) arrives alive; a sheep standing on the deck dies.
5. In Creative, standing: nothing happens, you follow the ship as before.
6. Lone travellers: while a departure rift is open, throw an item or shoot an arrow into it
   (outside the ship): it comes out above the anchor with its velocity. In Creative, cross it on foot or
   flying: you come out above the anchor, even to another dimension. In Survival, or a mob that crosses it:
   death. A Wither is pushed back from it.
7. End: place an anchor less than 1,000 blocks from the centre of the End, dragon alive: on the radar, the anchor is
   red, "the Ender Dragon guards this anchor", jump refused. Once the dragon is killed, it becomes
   reachable again. Adjustable radius (`endDragonRadius` in the section `jumps`, 0 = never).
8. Distant anchor in chunks never visited: the charge loads them from its very start (the announcing crack
   appears), the ship arrives without a hitch.
9. Snapshots: during a jump, `world/therift/snapshots/` receives a file `<ship>.nbt`, deleted as soon
   as the jump succeeds. `/rift snapshot list`: nothing pending. If the server stops in the middle of a jump, the log
   reports it at startup; `/rift snapshot restore <id>` recreates the ship if it has disappeared (otherwise it does
   nothing), `/rift snapshot forget <id>` deletes the snapshot.

## Testing the tier 2 and 3 emitters

Three emitters in the creative tab. **Tier 1**: jumps within the same dimension only. **Tier 2**: also to
the other dimensions. **Tier 3**: like tier 2, and the rift spares standing passengers (no seat needed any
more). If a ship carries several, the best one counts. Provisional models (copper plate for
the T2, crying obsidian for the T3) until the Blockbench ones.

1. Tooltip of each emitter: a purple line gives its tier.
2. Ship with a T1 emitter, T2 anchor in the Nether: on the radar, the anchor is red, "changing dimension
   needs a tier 2 emitter", button greyed out. Jump within the same dimension: works.
3. Replace it with a T2: the jump to the Nether works; standing on the deck, you still die.
4. Replace it with a T3: no more "Sit down" message, you cross standing and arrive alive on the deck
   (same dimension and to the Nether). A standing sheep too.
5. Crystal and beam: same animation for the three tiers.

## Testing the passage of the rift (vortex)

The subspace is removed (19 December 2026): on touching the departure rift, the ship jumps directly
above the anchor, with its momentum. The jump is hidden by a full-screen **vortex**, without a
"Loading terrain" screen. Minimum duration: 3 s + 1 s per 1,000 blocks (5 min at most), more if the arrival
world takes time to load. Settings in the section `passage` of `config/therift-server.toml`.

0. Departure rift formed: inside, trails of light burst from the centre towards the edge; same in
   the arrival rift.
1. Seated, cross the rift (same dimension): white-purple flash, animated vortex (spiral rings rushing
   towards the camera, light core, winding tunnel, trails), another flash then fade onto the arrival, field of
   view stretching and camera swaying for a moment.
2. Jump to the Nether (T2 emitter): same, without any loading screen; the mouse stays captured (no
   cursor in the middle of the screen).
3. Console open at the moment of the jump to another dimension: it closes, the vortex is shown.
4. Blocked arrival space (block placed): the jump is refused before the departure, as before.
5. Cross an open rift on foot (lone traveller, `lethalRift = false` or in Creative): same vortex.
6. Standing without a T3 emitter: you still die when going through the rift; with a T3 you cross standing.
7. To watch: a possible black frame right before the flash, when the world changes.

## Testing the Create-style interfaces

The three screens take up Create's look: brass strip with the title, grey panel, brown chequered
rails on the sides, light grey fields, light foot with Create's icon buttons, 3D preview of the block on the right.

1. Console: radar on the left (arrow of the ship in the centre, N / S / E / W, numbered circles, names of the anchors,
   dotted line to the target), legend and state of the charge below; on the right, the card of the target (distance,
   relative direction, cost, tier, arrival Y) and the list of the known anchors. Wheel on the radar: zoom.
   Click on a dot or a line: selection. Foot: cells and energy, bin (forget the anchor), green tick
   (jump, tooltip with the reason if greyed out), red square during a charge (cancel). Pages through the arrows
   above the list if there are more than 7 anchors.
2. Generator: state of the charge and purple bar, 12 slots, reserve of the cells in the foot, tick to
   close, Create's player inventory below. Drag cells, Shift + click to store them: it works
   as before.
3. Anchor: name in a field; height and access are set **with the wheel** on their field (Shift + wheel: by
   10 for the height), the tooltip shows the choices. In "Allowed ships" access, clicking a line
   ticks or unticks the ship. Green tick: save; cross: cancel. Check with another right click
   that the settings are kept.
4. Tooltips: hover over the buttons and the wheel fields, then the dots of the radar.
5. Create's wrench on the emitter: click on a side face, it turns around that axis; click on the front or
   the back, half turn. On the console: horizontal quarter turn, the screen does not open. On an
   assembled ship too. Then check that the rift opens on the side the emitter points to.

## Testing the shipwreck of the ships (step 6b)

Operator commands, in a test game. The End dragon must have been beaten; `/rift wreck status` says what blocks otherwise.

1. Spawn a ship (`/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`), teach it an anchor.
2. Open the console: the gauge "Rift calm" is at the bottom left. `/rift wreck chance 20` then `45`: unstable, very unstable.
3. `/rift wreck force`, sit down, launch the jump: the vortex starts blue, turns red and shakes, with an alarm.
4. The ship goes down onto the crash island and lands level, without damage. Stand up: no throw.
5. Push it, start the engine, try a jump: it does not move, the console says "shipwrecked, pinned to the ground".
6. Leave the world, come back: still nailed. Break a slice of the hull: the detached piece stays in place.
7. Use the distress beacon. Another player opens the screen of the targeted or departure anchor, clicks the rescue button and enters.
8. `/rift return` for each: the expedition ends, the chance goes back to 2%.
9. Without a player on board, `/rift wreck chance 100` then a jump: never diverted.

## Testing the ban on flying in The Rift

1. `/rift visit`: at a player's first entry, after the voice, the chat says that you cannot fly here. Put on elytra, jump from a height and press Space: nothing opens, a message explains it.
2. Glide in the Overworld: the elytra still work.
3. In The Rift, assemble a small craft with a balloon or a propeller: it does not take off, falls back if it is in the air, and a message says so on board.
4. The same craft in the Overworld: it flies.
5. Ride a saddled ray: it still flies.
6. With a wheeled vehicle (Offroad), check that it still drives in The Rift (not tested).

## Testing with the Physics Assembler

1. Build a small ship on the ground (console, generator, emitter, connector, glue), place the assembler and pull its lever: everything leaves together.
2. Teach it an anchor, fill the generator, sit down and jump; start again to the Nether (T2 emitter).
3. Land, take it apart with the lever, rebuild it: same code `VSX-XXXX`, same learned anchors, same cells.
4. Take it apart during the charge, then with the rift open: the jump is cancelled, the cells stay full.
5. With a full machine on board (crusher, battery): its contents stay inside, nothing drops.
6. Glue a T1 or T2 anchor to the ship: it stays on the ground.
7. Dock two ships, break a connector: a single item drops. Take the mother apart: the daughter comes loose.
8. Recall a daughter that went more than 300 blocks away: it comes back to dock without anyone beside it.
9. In The Rift, take a wreck apart then rebuild it: it neither flies nor jumps, and a message says so.
10. In survival, glue another player's connector anchor and assemble: it stays on the ground and a message says so. The owner, however, can take it away.

## Testing with two players

1. Jump with two players, one seated, the other standing: only the one standing dies.
2. Get shipwrecked with two; one leaves the game and comes back: they are still in the wreck.
3. A third player (or the one who got out) opens the rescue rift from the anchor's screen and joins the other. The expedition ends when the last one is out.
4. Dock a daughter to a mothership, one player in each, and make the mother jump: both see the countdown and the vortex.
   Start again standing on the daughter: "Sit down" is shown, then the rift kills. A player on the ground beside it stays there, alive.
5. Make an anchor private: the other player's ship is refused, yours passes.

## Compiling the jar

```powershell
.\gradlew.bat build
```

The jar is in `build/libs`. It requires Create, Create: Aeronautics, Sable and Dimensional Sable. It does not contain
the test ships; `.\gradlew.bat build -Prift.includeTestShips` adds them.
