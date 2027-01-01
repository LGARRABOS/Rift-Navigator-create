# The Rift — project context

Formerly "Create: Rift Navigator", renamed **The Rift** on 20 December 2026 (asked by the team, full rename: mod id
`riftnavigator` → `therift`, Java package included, resources, translation keys, NBT of the
structures, Ponder and ships rewritten). Worlds created before this rename lose the mod's blocks. The GitHub repository and
the Windows folder keep the name `Rift-Navigator-create`. In the history below, the names have been replaced.
Compiled (with the `dev` source set) and checked on the server on 20 December 2026: no error or warning about `therift`,
`/rift blocks` (113 blocks, 13 rows), `/function therift:showcase`, anchor placing and loot OK. Plan renamed "The Rift — plan de conception".

A Create / Create: Aeronautics addon. A **rift generator** placed on an airship opens a portal
to **dimensional anchors** placed on the ground; the ship goes through and comes out above the anchor.

- Author: Useless Team. **Never write the name, first name or handle of the project owner** in the code, the documents, the commits or the pages: write "the team" (rule of 1 January 2027; contributors who signed their work keep their credit). Conversations are in **French**. Never commit or push unless the team asks for it.
- **Language (the team's decision, 31 December 2026)**: English is the project's base language. Code comments, commit messages, this file and the
  design documents are written in English. `en_us.json` is the reference and `fr_fr.json` is always kept complete: the mod stays playable in French.
  Commits made before that date stay in French. Still in French on purpose: `README.fr.md`, the testers' guide, and the variable, function and file names of some scripts.
  Not translated yet: log messages and the output of the debug commands. The charge unit is written CU (UC in French).
- **Repository**: since 31 December 2026 in the GitHub organization `The-Useless-Team` (https://github.com/The-Useless-Team), like the website `the-rift-web`. The old
  addresses, under a personal account, redirect there: never create a repository with one of these names under that account, it would break the redirect.
- Full design plan (source of truth for the gameplay):
  https://claude.ai/artifact/4iLTaCE2R3Uo87UTFaP2cA

## Technical target

| Item | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 (minimum required by Aeronautics 1.3.3) |
| Java | 21 |
| Gradle | 8.12, ModDevGradle plugin 2.0.140, Parchment mappings 2024.11.17 |
| Create | 6.0.10-281 (maven.createmod.net) |
| Create: Aeronautics | 1.3.3 (Modrinth `demX2roU`, "bundled" jar = Aeronautics + Simulated + Offroad) |
| Sable | 2.0.6 (maven.ryanhcode.dev), modId `sable` |
| Dimensional Sable | 1.1.0 (Modrinth `qU6WVBqC`), **modId `dimensional_sable`** |

- modId: `therift`, package: `team.useless.therift`, MIT licence. Displayed name "The Rift".
  Package renamed on 1 January 2027 (asked by the team: no personal name in the jar). Ids, worlds and network protocol unchanged. Any other mod that
  calls our classes (the test server's hub, the filming tool, test bots) must be updated and compiled again. Compiled, server and client started.
- **Story (the team's decision, 29 December 2026, corrected by the team the same day; every text must follow it)**: the Rift Creature is bored; it snatches pieces of worlds with
  their creatures, and lures people, for its own amusement. The bosses are creatures snatched along with their biome (the Lagoon Hermit, then the Sylvan Guardian), **not its creations**.
  Exception: the Shard Queen joined it of her own free will, and may have real dialogue. The Creature then sends the player to the Queen, then invites them to its islands, the abyss.
  It is never seen whole: pieces of its body come through rifts, and what you beat is only a fragment. The Queen does not keep it asleep. No text explains a
  puzzle or an attack. After the Guardian, it already invites the player to the Queen (`voice.therift.boss_forest_3`) although that dungeon does not exist yet: the team's choice, beta testers will be told.
  Why these captives are fought: they want to extend their territory and may attack the village (invasions, see below).
- **Two separate parts** (asked by the team on 20 December 2026: later, a version of The Rift with the dimension
  alone, without Create: Aeronautics, with another way to get there; for now a single mod that combines both):
  - `team.useless.therift.dimension` (`RiftDimension.register`): terrain, woods, crystals and ores, flora, deco, blocks with a
    mechanic (`dimension/content/*Content` and their blocks), crash island (`dimension/world`), terrain client
    (`dimension/client`), debug commands `/rift blocks` and `/rift island` (`dimension/command/DimensionCommands`,
    Brigadier merges them with the navigation's `/rift`), creative tab `therift:dimension` ("The Rift").
    `raw_rift` and `rift_dust` are registered there (`CrystalContent`) because the dimension produces them.
  - `team.useless.therift.navigation` (`RiftNavigation.register`): everything else (anchors, console, generator, emitters,
    jumps, rifts, Sable, compat, `RiftConfig`), tab `therift:navigation` ("The Rift: Navigation").
  - **Rule**: the dimension never imports `navigation`, Create (the `create` package is apart), Sable, Simulated or Aeronautics; the navigation may use
    the dimension. `TheRift` (root) only keeps `MOD_ID`, `LOGGER`, `id()` and hooks that the navigation plugs in: `testCommands`
    (option `debug.testCommands`), `jumpsCanFail` (shipwrecks active), `occupied` (place taken by a ship). The paths of the Architecture section below (`warp/`, `jump/`, `content/RiftContent`…)
    are under `navigation/`; `content/*Content` of the dimension and `world/CrashIsland` are under `dimension/`.
  - Couplings left to undo for the "dimension alone" version (in the data, a single namespace
    `therift`): deco recipes that use Create items (andesite alloy, nuggets) and `rift_dust`, Create's raw zinc
    dropped by the zinc ore, navigation and dimension resources mixed in
    `assets/therift` and `data/therift` (to sort by list or by source set when they are split).
- Do not copy code from AeroPortals or Sable (PolyForm licences). Dimensional Sable is MIT.
- **Blockbench is the tool for all the art** (the team's rule, 27 December 2026): models, textures and animations are made in the `.bbmodel` files
  (`bbmodel` MCP), then exported or read by the game. No more animation written by hand in the code ("the result is much better in Blockbench").

## Architecture (see the plan)

- `warp/ShipWarpService`: the **only** contact point with Sable. Implementation `SableShipWarpService`:
  - same dimension → `SubLevelPhysicsSystem.get(level).getPipeline().teleport(...)` on the whole group
    (`SubLevelWarper.getSubLevelGroup`). Entities around the ship: those of the plot are **ignored**
    (`Sable.HELPER.isInPlotGrid`: seats, contraptions, they already follow; moving them disconnects the client
    with "Cannot drop chunks in plot") and so are mounts carrying a player. The others (standing player) are
    put back **2 ticks after** the jump, at the same position in the ship's frame (`DeferredRiderMoves`):
    moving them at once makes them arrive beside the ship, not moving them leaves them behind;
  - inertia (`JumpInertia`): Sable keeps in each living entity an "inherited velocity" (movement of its feet
    between `lastPose` and `logicalPose` of the sub-level it touches). On the tick of the jump it equals the whole distance; a seated
    passenger keeps it (it decays by 1%/tick) and receives it when standing up: thrown hundreds of blocks away (bug seen in game).
    After each successful jump it is reset to zero for 100 ticks (`LivingEntityMovementExtension.sable$getInheritedVelocity()`),
    on the server for the entities on board and on the client through `JumpSettlePayload` (`client/JumpSettleClient`);
  - other dimension → `SubLevelWarper.warpConnectedSubLevels` (Dimensional Sable; it **does not handle** the same
    dimension, it returns 0). After a jump between dimensions the `ServerSubLevel` object changes: find it again
    by UUID through `SubLevelContainer.getContainer(level).getSubLevel(uuid)`.
- `command/`: operator commands `/rift warp`, `/rift test` (milestone 1), `/rift anchors`, `/rift jump <ship> <code>`.
- `anchor/`: `AnchorRegistry` (SavedData global in the Overworld, file `therift_anchors`), `AnchorRecord`
  (id, code RFT-XXXX, tier, dimension, pos, owner, name, height, access, allowed / known ships),
  `AnchorRules` (heights 20-150 and Nether ceiling Y 120 fixed; spacing, range, cooldown and dimensions read
  from `RiftConfig`), `AnchorKeyData` (data component of the key),
  `AnchorProtection` (only the owner, or an op in creative, breaks the anchor).
- `RiftConfig`: NeoForge **SERVER** config (`config/therift-server.toml`, not `world/serverconfig` in 21.1):
  range, cooldown, spacing, dimensions, cost coefficients, charge (16,384 SU, 128 kSU·s, divider 500),
  flywheels (32 kSU·s and 1,024 SU per mass, 64 masses).
- **Charge: size, distance and power (1 January 2027, asked by the team; measured on the server without a player, ships of about 4,200 blocks; durations approved by the team, not played yet; navigation protocol 3, so the same jar for everyone)**:
  - `JumpCost.energy(distance, blocks)`: 128 x (1 + N / 500) kSU·s, times a distance factor from 0.25 (a few blocks) to 1 (2,000 blocks) and 3 at most. Config `charge.shortJump`, `longJump`, `minSeconds`.
  - `JumpCost.draw`: the generator takes the free capacity of the network (95%), recomputed four times a second, `charge.stress` at least (below it: overstressed, paused), never faster than 10 s. So flywheels shorten the charge.
    Countdown and alerts start one second after the charge, once the flywheels are on the network. Any time left is read from `generator.chargeDraw()`.
  - Measured: 30 blocks 19 s with 16,384 SU, 10 s with flywheels; 19,000 blocks 216 s with 16,384 SU, 57 s with 65,536, 26 s with two full bearings. Flywheel running out mid-charge: it goes on at the engine's pace.
  - **No rift at the arrival before the ship arrives** (the team's rule): the announcing crack of `ArrivalAlert` is removed; siren, messages, column and ring stay, but no column nor ring if the ship is already there. Not seen with a real client.
- **Long jumps** (asked by the team, 23 December 2026): a jump never costs more than one generator full of plain cells, `cost.maxCost` = 96 CU, all
  multipliers included. Beyond `cost.fullPriceDistance` (2,000 blocks), `JumpCost.billedDistance` grows as a square root. No maximum
  range by default any more: `jumps.rangeLimit` = 0 replaces `maxRange` (renamed so that old files lose the 100,000 limit). Console:
  `CreateStyle.fitted` (wraps, then shrinks) instead of cut texts. Checked on the server without a player: jumps of 595, 9,995 and 999,995 blocks
  (16, 56 and 96 CU). Not seen: console display, player on board, long jump between two dimensions, arrival in an unloaded area.
- `content/RiftContent`: all the registries (blocks, items, block entities, data component, **dedicated creative
  tab** "The Rift": every new item must be added to it). Blocks: `dimensional_anchor(_t2)`,
  `rift_console`, `rift_generator`, `rift_emitter` (FACING 6 directions), `flywheel_bearing`, `flywheel_mass`, item `anchor_key`. Plain NeoForge registries
  (no Registrate). Provisional Minecraft and Create textures.
- Generator: blockstate property `charging` (model `rift_generator_charging`, models thread), updated
  in `RiftGeneratorBlockEntity.onChargeStateChanged` (checked: charge and jump still work).
- Anchor: the block entity only keeps the id; a loaded anchor without a record (placed by `/setblock`) registers itself again without
  an owner in `onLoad`. Refused on a ship (Sable plot) and less than 64 blocks from another one.
- Two blocks per ship (asked by the team, 6 December 2026): the **navigation console** (`RiftConsoleBlockEntity`,
  plain BlockEntity) holds the ship's identity (`VSX-XXXX`), the learned anchors (key), the selection and the time of the
  last jump (set **before** the jump so that it travels with the ship); the **generator** (kinetic) holds the cells
  and the charge. `JumpService.inspect(ship)` counts consoles, generators, emitters and blocks; exactly one
  console and one generator are needed. Create's wrench turns the generator (`useItemOn` returns SKIP for `WrenchItem` or the tag
  `c:tools/wrench`, otherwise the menu opened instead). The console (horizontal quarter turn, same SKIP) and the emitter (Create's rotation
  around the clicked face, half turn when clicking the front or the back) also implement `IWrenchable`. Screens: `ConsoleScreen` (menu without slots, generator
  data through `ContainerData`, generator searched every second) and `GeneratorScreen` (cells + state).
- Shapes: console, emitter and anchors use `.noOcclusion()`; console and emitter have `VoxelShape`s that follow their
  models (`content/BlockShapes`: boxes described facing north, rotated like the blockstate). The anchors have
  their own shape too (base, plinth, pillars, crystal; one per tier, in `DimensionalAnchorBlock`).
- Create kinetics (Create's code decompiled with Vineflower from the Gradle cache, Create is MIT): generator and bearing
  are `RotatedPillarKineticBlock` + `IBE`, entities `KineticBlockEntity` / `GeneratingKineticBlockEntity`
  (saved in `write`/`read(tag, registries, clientPacket)`, not `saveAdditional`). `calculateStressApplied()`
  returns an impact **per rpm** (network stress = impact × |speed|): for a fixed stress, impact = SU / |speed|,
  pushed to the network by `getOrCreateNetwork().updateStressFor(...)` when the speed or the state changes. `getSpeed()`
  is 0 when overstressed. On the client, return `lastStressApplied` / `lastCapacityProvided` (synchronized).
- Charge: `JumpService.startCharge` validates everything (space included) then `RiftGeneratorBlockEntity.startCharge`; the tick
  accumulates the power drawn (`chargeDraw`) if `getSpeed() != 0`, validates again every second (without the space), and at the end
  `completeCharge` launches the jump **outside the entity's tick** (`server.tell(new TickTask(...))`). Progress goes to
  the screen through the menu's `ContainerData` (16-bit values: per mille, rpm). `/rift charge` = button,
  `/rift jump` = immediate jump without a charge (debug).
- Flywheel bearing: masses counted every 10 ticks in the 9 x 9 square of the plane perpendicular to the axis.
  Filling: impact = min(masses x 1,024, 90% of the free capacity); giving back (redstone signal): source at the
  network's speed (last known, otherwise 64 rpm), capacity masses x 1,024, drained by its share of the stress.
- `jump/JumpService`: server checks (on a ship, a single generator, an emitter, cooldown, known anchor,
  visible, allowed dimension, access, range, free arrival space) then `ShipWarpService`. The centre of the ship's
  bounding box arrives at anchor + height. Generator and emitter found by going through the block entities
  of the plot's chunks (`ship.getPlot().getLoadedChunks()`).
- `network/`: server-to-client views (`AnchorViewPayload`, `ConsoleViewPayload`), client intents
  (`AnchorSettingsPayload`, `ConsoleActionPayload`), reach checked with `Sable.HELPER.distanceSquaredWithSubLevels`.
  No menus (no slots): the screens open on a packet. `client/`: `AnchorScreen`, `ConsoleScreen`, `GeneratorScreen`.
- Deadly rift (end of milestone 3): `rift/RiftPassengers` (fate of an entity: SAFE, KILL, REPEL). Seated = the lowest
  mount is in the plot (`Sable.HELPER.isInPlotGrid(getRootVehicle())`). Spared: Creative, Spectator, tag
  `therift:rift_immune`, option `rifts.lethalRift`; bosses (`c:bosses`) are pushed back. Damage `therift:rift`
  (data/therift/damage_type, tags `minecraft:bypasses_*`: armour, effects, totem). In `JumpService.jump`, before the
  jump, the victims are teleported 4 blocks in front of the departure rift then killed: body and items stay there (otherwise
  they travelled with the ship). The dead are ignored by `warpSameLevel` and `DeferredRiderMoves`. Warnings:
  `chargeEffects` ("Sit down", alarm for the last 10 s) and `RiftCrossing.tick` (every second, creaking).
- Lone travellers: `RiftCrossing.transit` (plane of the rift crossed between `xo` and the position, inside the ellipse) ->
  `rift/EntityTransit.send` (`changeDimension` + `DimensionTransition`, also works within the same world; velocity kept).
- End: `JumpService.guardedByDragon` (radius `jumps.endDragonRadius`, dragon never killed or dragon alive).
- Arrival chunks: `JumpService.keepArrivalLoaded` (PORTAL ticket, every second during the charge and the rift).
- Snapshots: `warp/ShipSnapshots` (file `<world>/therift/snapshots/<id>.nbt` written before each jump, deleted
  if it succeeds, restored at once if the ship disappeared; at startup, only a warning in the log,
  `/rift snapshot list|restore|forget` for ops). `warp/SableSnapshotIO`: `SubLevelSerializer.toData(subLevel,
  List.of()).fullTag()` / `fullyLoad(level, fromData(tag))` (like Dimensional Sable), velocity reset to zero; fails
  cleanly if the ship still exists (same plot).
- Emitters T1/T2/T3 (asked by the team, 7 December 2026): same class `RiftEmitterBlock(properties, tier)`, same block
  entity (`EMITTER_BE` valid for the three blocks), `RiftEmitterBlockEntity.tier()`. `inspect` keeps the best
  emitter; `ShipState.emitterTier()` / `emitterProblem` (changing dimension = tier 2, called in `validate` and
  `ServerViews`); tier 3: no victims in `jump`, no warning (`RiftPassengers.atRisk(player, tier)`).
  Models `block/rift_emitter_t2(_frame|_crystal)` and t3 final (models thread, approved by the team), crystal chosen by tier in `EmitterBeamRenderer` (the T3 crystal has 4 satellite
  shards that turn with it). VoxelShape: T1 and T2 identical, T3 with the front ring widened (1..15, z 0..5).
- **Passage (vortex), replaces the subspace** (asked by the team, 19 December 2026, after a video of a star
  gate): no more dimension `therift:subspace` nor `SubspaceTransit`; the jump is direct (`JumpService.jump`).
  Just before the warp, `jump/Passage.announce` sends `PassagePayload(minMillis, otherLevel)` to the players on board (and
  `EntityTransit` to the traveller on foot). Client `client/RiftPassage`: HUD layer above everything (flash, vortex
  drawn in POSITION_COLOR triangles, flash, fade), `ReceivingLevelScreen` refused by `ScreenEvent.Opening` (mouse
  kept), open screen closed when the world changes; it opens once the minimum duration has passed and
  `levelRenderer.isSectionCompiled(player pos)` holds for 6 ticks (same test as `LevelLoadStatusManager`), 30 s at most.
  Minimum duration: config `passage` (3 s + 1 s / 1,000 blocks, 5 min max; asked by the team), client safety: minimum duration + 30 s. Blocked arrival: refused before the departure
  by `validate` (no more waiting or going back). Approved by the team on the first version (vortex when the world
  changes); version without subspace to be tried in game.
  Exit (asked by the team on 19 December 2026): with players on board, `jump/ArrivalHold` keeps the ship still
  in the arrival rift during the vortex (minimum duration + 10 ticks, rift kept open accordingly), then pushes it along
  the normal (momentum in that direction, 6 blocks/s at least, 20 ticks); docking to a connector anchor starts at the exit.
  Fixed on 22 December 2026: the levelling (`ShipStabilizer.hold`, 100 ticks) started at the jump and ran out during the wait; the
  ship braked without it and came to rest tilted by 13.9° (defect present since `ArrivalHold`, unrelated to the player's
  weight). `ArrivalHold` starts it again at the end of the push. Measured on the server, forced wait without a player: 1.7° (1.6° before the jump);
  Nether and docking checked. Not seen again yet with a player on board.
  Vortex redone on 19 December 2026 after a 2nd video from the team (tunnel of clouds): swirling blue-grey smoke
  (sine noise with integer angular frequencies, warped domain), dark edges, purple clouds and pink glints
  towards the back, purple hole, random lightning (`bolt`, slots of 1.8 s) with a bluish flash.
  Inside of the rift (`RiftRenderer`): spiral of the vortex (polar on the ellipse, rings, white core) in the dimension's colour.
  **Vortex redrawn (28 December 2026, asked by the team: "keep the idea, cleaner")**: `client/RiftVortex` draws the tunnel with real cloud images,
  computed at login (about 0.3 s, in the background). **Refused by the team**: broken glass at the departure, islands and tears in the walls, then (31 December) any
  rift or opening at the end.
  **The arrival world is the back of the tunnel (31 December 2026, asked by the team, idea approved and then the view of the exit reduced; seen with a real client in the cloud, reduced
  size approved by the team on video)**: sky, far and near islands from `textures/misc/rift` (`world`, `layer`), caught in spiral arms of cloud (`thick`, `shade`), visible
  from the start; you move towards them and enter (`FLASH_IN_MS` 480). Glow only while the world is not known (the client reads the one it has just been put in, protocol unchanged).
  Shipwreck: the world left behind (nothing must give away what follows), erased by red, then The Rift. Size of the view: `mouth` and the 1.15 of `thick`.
  **Pitfalls**: clear the HUD's depth before drawing, otherwise the hearts are cut out of the flash; opaque background under the clouds, which are additive.
  Seen: same world, Nether, shipwreck, entry and return on foot. Not seen in game: End. Preview outside the game: `blockbench/faille/apercu/PrevVortex.java`.
- Other ships at the arrival (bug seen: two ships stuck together at the same anchor): `ShipWarpService.otherShipIn` (Sable
  `ServerSubLevelContainer.getAllSubLevels()`, bounding boxes, the ship's group excluded) called by
  `JumpService.otherShipAt` (volume of `findObstacle` + 2 blocks) in `validate` (`status.therift.blocked_ship`). Checked on the server.
- `api/RiftJumpEvent` published on `NeoForge.EVENT_BUS` after each successful jump.
- `RiftGeneratorBlockEntity` implements `Clearable`: otherwise Sable, when assembling, dropped the cells on the ground on top
  of copying them into the ship (duplication).
- Decorative range (asked by the team, approved on renders on 8 December 2026): `content/DecoContent` (registries
  apart from `RiftContent`, added to the creative tab by `BuildCreativeModeTabContentsEvent`, registered in
  `TheRift`), 30 blocks with vanilla classes (slabs, stairs, walls, pillars, `TransparentBlock`, `IronBarsBlock`,
  `RedstoneLampBlock`, `LanternBlock`). **All the resources are generated** by `tools/make_deco.py` (textures
  copied from `blockbench/deco/textures`, made by `blockbench/deco/deco.py`; blockstates, models, loot, tag
  `therift:decoration` put in `mineable/pickaxe`, tags `minecraft:slabs|stairs|walls`, recipes
  `recipe/crafting/deco` and `recipe/stonecutting`, FR/EN names): edit the script then run it again, not the JSON files.
  Glows = layer inflated by 0.01 with `neoforge_data` block_light 15 (like the ore). Checked on the server (loot,
  tags, loading without error); models not seen in game.
- **Waking stone, respawn point (28 December 2026, asked by the team, "stone cocoon, amber" design chosen by the team; checked on the server and seen with a real
  client in the cloud, not yet by the team; network protocol 21, so the same jar for everyone)**: `waking_stone` (`content/WakingStoneContent`, package `dimension/respawn`,
  renderer `client/WakingStoneRenderer`). One click makes it your respawn point; each player only sees their own one open (`WakingStonePayload`), light included.
  - **In The Rift, a bed no longer sets the respawn point** (the team's choice), it only serves to skip the dark phase. Outside The Rift, bed or stone: the last one chosen.
  - Placed by the game when a player approaches, so also in an already explored world, and put back after a `rebuild` (`WakingStones.keep`): refuge of the village, entrance of each
    dungeon, in front of each boss's door, first room of the island's temple and in front of its dome (`Temple.wakingPlaces`), never where a reconnected player is put back nor in the passage of a door. **Each new dungeon must be added to
    `DungeonRules.wakingPlaces`.** These stones (`natural`) are unbreakable.
  - **Each stone placed by the game has its own little place** (28 December 2026, asked by the team: they seemed dropped in the middle of nowhere; checked on the server and seen with a real client
    in the cloud; the nine places approved by the team on images): `respawn/WakingShrine`, drawings in lines of characters seen from the front: alcove in a wall (`forestNiche`, `reefNiche`), belvedere at the edge of the well's
    balcony (`belvedere`, in line with the great door: the team feared that the first Guardian's stone, at the bottom of the well and behind the players' backs, would be missed), kiosk of the reefs (`kiosk`), recess of the refuge (`refuge`), panelled niche of the temple (`temple`). Built by the code along with the stone, never in the plans or the tiles:
    so also in an already explored world, and redone after a `rebuild`. Unbreakable (`WakingStones.isShrine`), even once the dungeon is beaten. A chest is never replaced; at the refuge, nothing that a
    player has placed: if the spot is taken, the stone goes alone as close as possible. Stone moved by an update: the players' respawn point follows (`moved`). New dungeon = give a place to
    each `WakingStones.Place`, against a wall or within the scenery, never in the middle of the passage, visible on arrival.
  - **Clear arrival (31 December 2026, asked by the team: you arrived stuck against a wall; checked on the server and seen with a real client in the cloud, new world and already explored world; no stone moved, protocol
    unchanged, nothing to run in an already explored world)**: `respawn/WakingArrival`, for all the stones, the players' ones too, through the map or after a death. Minecraft took the first cell against the stone.
    We search on foot, six steps at most, for the clearest place (about three blocks from the stone, no water, ground all around, never in an arena or a door: `DungeonRules.refusesArrival`, **to be completed for each
    new dungeon**), looking towards the open space (`arrivalGoal` to impose one, like the lake at the entrance of the reefs). **Rule for placing a stone**: in front of it, three or four blocks away, a free square of 5 x 5
    (3 x 3 at least), three blocks high, flat ground give or take one step. Check: `/rift waking` (`room` 1.8 or more wanted, 1.3 at least), `/rift waking arrive` puts you there.
  - This one no longer has a recipe (those already crafted still work). Players craft their own, see below.
  - **Players' stone and map (29 December 2026, asked by the team, "wood and brass, purple crystal" design chosen by the team; checked on the server with a fake player and with a real client in the
    cloud, not seen again by the team yet; network protocol 23, so the same jar for everyone)**: `wayfarer_stone`, same block and same rules (all worlds, except on board a ship and in a dungeon).
    `waking_map` (`WakingMapItem`): right click, screen `client/menu/WakingMapScreen`, choose a stone, travel.
    - `respawn/WakingAtlas`: stones known per player (attachment `waking_known`, kept on death); all of them, other players' ones too, are discovered without a click when
      passing by (asked by the team, 29 December 2026: 24 blocks if you see it, 8 otherwise), your own when you place it. The respawn point only changes on a click. Its owner can rename it. Destroyed stone: removed from the maps.
    - `respawn/WakingTrip`: only to the stones of the world you are in (otherwise it would replace the return beacon); 2 s of preparation, a hit taken cancels it (see the cocoon); 10 s between two trips; refused
      in a closed arena, during a cutscene and towards a biome still closed.
    - **New `WakingStones.Place` = a name `waking.therift.place.*` in `tools/make_waking_stone.py`**, and its key ending in `WakingMapScreen.lastWord`.
    - **Slot, how to get it and cocoon (29 December 2026, asked by the team; checked on the server and seen with a real client in the cloud; approved by the team on video; network protocol 24, same jar for everyone)**:
      - Given by the refuge's trunk, with the outfit; given back to whoever no longer has one, so also to earlier players. No more recipe. `WakingMapItem.carries` is the only way to know whether a player has it.
      - Curios slot `waking_map` (the trunk puts it there), key K (`key.therift.waking_map`); without Curios, in the inventory. Right click opens it, it does not store it.
      - The vortex is replaced by a cocoon of eight stone petals: `client/WakingCocoonClient` (steps of `WakingCocoonPayload`, also seen by the other players). It closes in 2 s, player held; crouching or
        taking a hit cancels. Once closed, you only see its inside, depth cleared, until the arrival is drawn. Source `blockbench/waking_stone/waking_cocoon.bbmodel` (clips `close`, `hold`, `open`, `sink`),
        exported by `make_waking_stone.py`, clips read by `client/BlockClips` (to be reused for any object animated by clips). Sounds `waking_cocoon`, `waking_cocoon_open` (`make_sounds.py --only`).
    - **Temple shown until it is done (1 January 2027, asked by the team; seen with a real client in the cloud, on both drawings and the compass, not yet by the team; protocol unchanged)**: whoever carries the map sees the temple from the start,
      with a dotted line to it as long as no stone is chosen. It is a `WakingMapPayload.Stone` with its own key (`goal()`), added by `WakingAtlas.stones`; no travel to it. It disappears once this player has done the temple,
      that is, was there when the summit or the forge was relit (`Temple.isDone`, attachment `temple_done`): per player, since the temple can be made new for others. The test hub must add `temple_done` to `Adventure.MEMORY`. Icon of the temple on the map redone from `journey/temple.png` (the old one still showed the giant's face).
    - Screen, second version (the team found the first one, drawn islands, pretty but too empty: "a real map"; both mock-ups kept by the team, with a button to switch between them; seen
      with a real client in the cloud, not yet by the team): the real terrain, ink on canvas or light on night (choice kept in `therift-client.toml`, `nightWakingMap`).
      - `respawn/WakingChart` notes the terrain around each player as they travel it (one cell = 8 blocks; attachment `waking_seen`, shared terrain in the SavedData `therift_waking_chart`);
        nothing in Spectator nor in the Nether. **A place visited before this version only appears when you go through it again.**
      - **Already partly drawn by an explorer (29 December 2026, asked by the team; seen with a real client in the cloud, new world and already explored world, not seen again by the team yet; protocol unchanged)**:
        `respawn/WakingSketch`, shown to whoever opens the map, beneath what they charted themselves. Terrain only: no waking stone, nothing of the closed biomes. The starting island comes from `waking/crash_island.bin.gz`
        (`node tools/make_waking_chart.js`, 10 s, **to run again after a big change of the island or the village**). Further away: four places on ordinary islands and the coast of the first reef, computed once
        per world off the server thread (about 15 s), kept in the SavedData `therift_waking_sketch`. Compared with the real terrain: 96 to 98% of the cells alike.
        **To read the relief without generating**: `RandomState.router().finalDensity()` point by point, 8 times faster than `getBaseHeight` or `fillFromNoise`.
      - `client/menu/WakingChartArt` paints a sheet of 64 cells off the main thread, according to the place in the world only: the sheets join up. New biome = one line in `WakingChart.BIOMES`,
        `DAY`, `NIGHT` and `PLANTS`. New dungeon = a drawing in the atlas and a line in `WakingMapScreen.PLACES`.
      - **Quarters of the village (29 December 2026, asked by the team; seen with a real client in the cloud, on both drawings, not seen again by the team yet; client only, protocol unchanged)**: `WakingMapScreen.districts` and
        `emblems` read everything from `client/Districts`: so a new quarter appears by itself. Up close, outline in its colour, emblem and name; attacked, the invader's colour pulsing; taken, steady colour and
        hatching. From afar, only attacked or taken quarters are visible, by their emblem above the village; a click on it zooms the map in. Three more zoom levels.
      - **The real village when zooming in (29 December 2026, asked by the team: "otherwise it's ugly"; seen with a real client in the cloud, on both drawings, approved by the team on images; client only)**: from the sixth
        zoom level, `WakingMapScreen.island` lays over the big cells the starting island at one pixel per block (`textures/gui/waking_map/island_day.png` and `island_night.png`), written by `make_waking_chart.js` from
        the top of the tiles: same command to run again after a touch-up of the island. Colours by material in its table `MATTER`. World that still has the old village (`Districts.all()` empty): nothing changes.
      - **All the islands to the block when zooming in (29 December 2026, asked by the team: the village's detail everywhere; checked on the server and seen with a real client in the cloud, on both drawings, approved by the team on
        images; network protocol 27, so the same jar for everyone)**: from the sixth zoom level, the map is made of tiles of 128 blocks, one pixel per block.
        - `respawn/WakingDetail` records the top of each column (material and height) with `WakingChart`, in a file `therift_waking_detail_<x>_<z>` per sheet of 512 blocks (80 KB at most measured). Only sent
          when the map shows it, and only what the player has seen. A place visited earlier is read back from the saved chunks, off the server thread. Right by the player, the record is redone: their buildings appear.
        - `respawn/WakingMatter`: materials and colours, from the block's name. **Saved codes: a new material is added at the end of the list, never in the middle.** Same tones as `MATTER` in `make_waking_chart.js`.
        - `client/menu/WakingDetailArt` paints; in the explorer's places, not charted to the block, it softens the 8-block cells and places trees at random. The image of the starting island stays laid on top.
      - **Compass at the top right (29 December 2026, asked by the team; seen with a real client in the cloud, day and dark phase, starting island and reef, approved by the team on images; protocol unchanged)**: whoever carries the
        map (inventory or slot) sees `client/menu/WakingCompass` (events in `client/WakingCompassHud`), a dial of 76 blocks of radius turned according to the view, with the same sheets and the same drawing as the big
        map; stones too far away placed on the edge. Hidden with F1, F3, during a cutscene and by a button of the map (`wakingCompass` of `therift-client.toml`). `WakingAtlas.follow` sends every second what is new.
        JourneyMap's and Xaero's minimaps: in the same place, they are not drawn (`JourneyMapMinimapMixin`, `XaeroMinimapMixin`, optional); elsewhere, they stay; any other mod goes below.
        Source `blockbench/items/waking_map/waking_compass.bbmodel`, exported by `make_waking_stone.py`.
      - Images: `blockbench/items/waking_map/waking_map_screen.bbmodel`. Base `client/menu/FrameScreen`, shared with the journey map (`JourneyScreen`), to be reused for any new screen of this style.
  - Sources `blockbench/waking_stone`, `blockbench/wayfarer_stone` (clips `wake` and `idle`) and `blockbench/items/waking_map`, exported by `tools/make_waking_stone.py`. Not checked: sound by ear, several players.
  - **Rendering pitfall (31 December 2026, grey crystal filmed by the team; reproduced then fixed with a real client in the cloud)**: Minecraft keeps `entityCutout(BLOCK_ATLAS)` for the end of the frame; drawn under a glow
    (`entityTranslucentEmissive`), it covers it as soon as another animated block is in view. Body of a glowing block: `entityCutoutNoCull`, whole, then all its glows.
- **Blockbench is the reference tool for all the mod's art: models, textures and animations** (the team's rules of 27 December 2026: "the
  result is much better in Blockbench", "Blockbench must be the tool used for textures, animations, etc."). The `.bbmodel` files are the
  source, embedded textures included; the game is exported from them, never the other way round. Do not draw textures or motion by script
  or in the code any more: a script may only export from the `.bbmodel` files. Existing content to take over little by little: the textures of blocks, items and
  terrain still come from Python scripts (`blockbench/*/*.py`) and PNGs, outside any `.bbmodel`.
- **Creature textures** (rules drawn from the mist seahorse, 28 December 2026: feedback from Thibaud "lacks shading, too much
  pixel mush", proposal approved by the team "it's perfect"; before / after in `/mnt/project-files/creatures/hippocampe_texture/`).
  For every new texture; existing creatures are not redone (Thibaud and Piottry are taking them over):
  1. **One ramp of 3 to 5 tones per material** (body, fins, crystal…), not one colour per pixel. Shadows bluer and more saturated,
     lights warmer and lighter. About 48 colours at most for 128 x 64 (seahorse: 484 → 47).
  2. **No random noise**: less than 5% of isolated pixels (seahorse: 24% → 3%). The grain is made of soft patches of 3 to 6 pixels
     that follow the shape; a detail is at least 2 pixels, otherwise it shimmers from a distance.
  3. **Light from above on matte materials**: top one tone lighter, sides graded from light (top) to dark (bottom), underside two
     tones darker. The gap between faces must exceed the grain of a face (otherwise the cube looks flat). A dark back and a light belly
     wanted by the design (countershading, Thibaud's whale) are allowed.
  4. **Crystals and luminous materials apart**: they shine at the tip. Gradient from white at the tip → saturated colour at the foot, in clean
     bands, light edge and a one-pixel white glint on the front face, rear faces one tone darker. Applying point 3 to them kills their glow
     (first try of the seahorse refused for that).
  5. **Relief**: one pixel of shadow under a ridge, a stripe or an overhang; bottom row of the sides slightly darker; eyes and strong
     patterns kept at high contrast, readable at 8 blocks.
  6. **Check before delivering**: `python tools/check_texture.py blockbench/creatures/<name>.bbmodel` (colours, isolated pixels, relief of
     each cube); show the team the current one and the new one up close **and** at game distance.
- **New models rigged with inverse kinematics** (asked by the team, 27 December 2026; existing models stay as they are). Example to follow:
  `blockbench/creatures/abyss_prowler.bbmodel` (Thibaud). Steps in Blockbench 5:
  1. A bone `rig_root` that carries everything; under it the body and, apart, the controls (null objects): this way the feet stay planted when the body moves.
  2. Each limb = **two segments and an end**: upper bone (`leg_front_left`), lower bone (`leg_front_left_lower`), empty group at the end
     (`front_left_tip`). The pivots are at the joints; no scale on the parents of the chain.
  3. A null object `<limb>_ik`: target = the end, **root filled in** = the upper bone, "lock target rotation" if the foot
     must stay flat. A null object `<limb>_pole` in front of the knee or behind the elbow, chosen as the pole.
  4. Animate the controls (position) and the body; no rotation keyframes on the bones of the chain, Blockbench computes them.
     Numeric keyframes in Linear or Catmull-Rom (no Bézier nor Molang), local rotations, two limbs never share a bone.
  5. Feet on the ground = Y 0 on the support keyframes: the export deduces the walking speed from them (`gait_distance_per_cycle`).
  6. **Few rigs** (the team's rule, 28 December 2026: "don't overdo the number of rigs so that it isn't too complicated to
     animate", "I'm thinking of knees and elbows"): inverse kinematics only for legs and arms, one chain per limb that bends
     at the knee or the elbow; the rest (tail, head, wings, jaw, fingers, decorations) in plain bones animated by hand. As few controls as possible.
- Export: `tools/blockbench_ik.py` (`bake_model`, by Thibaud) redoes Blockbench's computation and writes it as ordinary rotations on a copy;
  the `.bbmodel` keeps its controls. `tools/make_guardian.py` and `tools/make_creature_clips.py` call it for all the models. `tools/test_blockbench_ik.py` checks the computation.
- **Rigged and lean models** (28 December 2026): in a clip, animate the controls and never the bones they bend. Few keys: the poses that matter, in
  Catmull-Rom (straight segments in linear), not one key every 1/20 s; walk = 4 points per foot. Tools: `blockbench/creatures/outil/rig_ik.py`,
  `finish_rig.py`, `reduce_keys.py`. The exports add the keys needed for the game to follow the same curve as Blockbench (loops, mixed segments).
  Made this way: the three Hermits and the blacksmith (`stone_watcher`); reefs lightened without a rig. Do not run the whole of `make_guardian.py` again without checking: it
  also rewrites the clips of the Guardian, the small golem and the prowler.
  **Fixed on 29 December 2026**: the export wrote `false` instead of 0 in the clips of the three Hermits; the game refused the file ("Clips illisibles" in the client's log)
  and the Hermits stayed frozen. After any export, look for this line in the log. Seen with a real client: Thibaud's poses and claws; fight not replayed.
- **Small reef fish** (`air_minnow`, model and swimming by Piottry, 28 December 2026): `swimslow` when calm, `swim` when it darts or flees
  (`ReefClient.minnow`, thresholds `MINNOW_CALM` and `MINNOW_FAST`, in blocks per tick). Its fins are chains with a single segment: `blockbench_ik.py` computes them since 28 December 2026 (the bone aims at the target, like Blockbench) and `make_reef_creatures.py` calls `bake_model`, otherwise they stayed frozen in slow swimming. **Planes of thickness 0** (fins, wings, membranes): their two faces are in the same place; creature models are drawn with hidden back faces (`entityTranslucentCull`, `entityCutout` for the Guardian and its boulder), otherwise they flickered (seen on the server by Pio).
- **Creature models read from Blockbench** (Thibaud, 28 December 2026): `tools/make_blockbench_meshes.py` writes `client/BlockbenchMeshes` from the
  `.bbmodel` files, and `CreatureClient` uses it instead of `CreatureMeshes` (which only keeps the ray's saddle). Bark larva, cloud bird, bramble, crystal
  turtle and moth redone, seahorse redrawn (fins, horns). `gradlew generateGuardianModels` runs all the exports again (numpy needed): to be
  run with a check: this batch's export smooths the clips not yet re-exported a little differently (Guardian, golem, prowler, earlier creatures). Method and state of Thibaud's work: `CONTEXTE_ANIMATIONS.md`.
- **Creature animations: in Blockbench, no longer in the code**. Every new animation or touch-up is made as clips in the `.bbmodel` (Thibaud's format: `animation.<id>.<clip>`, Blockbench 5
  frame), then the game plays the exported clips; the code only keeps what depends on the live game (gaze, tilt, transparency).
  On 27 December 2026, the formulas of `CreatureAnimations` and `ReefDungeonClient` were copied as clips into 23 `.bbmodel` files by
  `blockbench/creatures/outil/bake_anims.py` (models unchanged; do not run it again on a touched-up file, it would replace the clips of the
  same name). **The game now plays these clips**: `tools/make_creature_clips.py` (or `gradlew generateCreatureClips`) exports them to
  `assets/therift/animations/creature/<id>.json`, read by `client/CreatureClips` (read again by F3+T, without restarting the game); `CreatureAnimations`
  and `ReefDungeonClient` only keep the choice of the clip, its time and its weight (speed, state, action from the server), the gaze, the tilt
  and the transparency. New creature: add it to `CREATURES` in the export. `Pose.clip` finds "root" as the bone of the `.bbmodel` (in
  Minecraft, `KeyframeAnimations` sends "root" to the root of the model). Compared with the formulas in the cloud (same model, same states):
  2.5° of difference at most, 0.05° on average; speeds rounded by 0.5% at most to close the loops (the whale's jaw: 31 s instead
  of 24). Not seen in game. Old clips with the game's sign (Guardian, watcher, boulder, roots, reefs) flipped by `outil/flip_axes.py`,
  and `make_guardian.py` / `make_reef_creatures.py` convert everything: generated Java identical, byte for byte.
- Creatures of The Rift (milestone 6, models only, 19-20 December 2026): `blockbench/creatures/` (18 `.bbmodel` files
  "Modded Entity", textures + `_glow` layers, generated by `outil/creatures.py`). Dev showcase (asked by the team):
  `src/dev/java/.../dev/showcase` (source set `dev`, outside the jar; `ShowcaseModels` and `ShowcaseCreatures` generated by
  `outil/gen_java.py <repository root>`, with the textures of `src/dev/resources/.../textures/entity/showcase`). Entities without AI
  `therift:showcase_<id>` and eggs "Vitrine : …" in the tab, registered by `RegisterEvent` without touching `RiftContent`.
  V2 (the team's feedback of 20 December 2026): ray without a saddle (saddle = separate model `rift_ray_saddle`, layer like the
  horse, absent from the showcase), shooter redone (petalled geode), swarm and queen without a "cute" face, rift
  creature more massive, prowler / sentinel / larva detailed. `/function therift:showcase` (and `showcase_clear`):
  the 18 in a line 14 blocks in front of the player (`src/dev/resources/data/therift/function`, generated by `gen_java.py`).
  Flyers of the sky (asked by the team on 20 December 2026, approved on renders): `sky_whale` (rare and huge,
  8 blocks, islet on its back), `isle_glider` (membraned lizard, 5 blocks), `prism_moth` (small,
  in swarms). Enlarged by `Model.scale(k)` of `bbent.py` (geometry and decorations x k, same texel density).
  **Sky whale redone, mascot of the mod (27 December 2026, sheets approved by the team; seen with a real client in the cloud, menu included, not
  seen again in game by the team yet)**: model in `blockbench/creatures/outil/whale.py` (`creatures.py` calls it), beluga head chosen by the team, islet in the
  colours of The Rift. **The team refused** big manga-style eyes, pink cheeks and the mark on the forehead: keep a small dark eye. Skin painted by a
  function of the position (`Cube(skin=...)` of `bbent.py`), continuous from one cube to the next. Same bone names as before, plus `tree` and `lantern`.
  Run `whale.py` again, then `make_creatures.py` (then restore the item icons with git, it rewrites them) and `gen_java.py`. Quick preview: `fastview.py`.
  Menu: `textures/gui/title/whale.png` + its line in `RiftBackdrop` (size and place). `SkyWhale.getBoundingBoxForCulling`: otherwise it disappears at the edge of the screen.
- Terrain of The Rift (milestone 6a, 20 December 2026; sheet approved by the team, `blockbench/terrain/terrain.py` →
  `textures/`): `content/TerrainContent` (separate registries, tab through `BuildCreativeModeTabContentsEvent` after the deco):
  `abyss_stone`, `rift_dirt`, `rift_grass_block` (grass redone on 21 December 2026 from a texture by the team, "the top looked like warped nylium": `blockbench/terrain/grass3.py` takes top and side from `reference/herbe_21dec.png`, "on rift dirt" variant chosen, purple dirt kept; `terrain.py` no longer makes the grass) (`RiftGrassBlock`: dies under an opaque block, only spreads on
  `rift_dirt`, loot: dirt except with silk touch), rift water (`FluidType` + `BaseFlowingFluid` `rift_water` /
  `flowing_rift_water`, `LiquidBlock`, `rift_water_bucket` with the model `neoforge:fluid_container`, in the fluid tag
  `minecraft:water` to swim, fish, put out fires; rendering, purple fog and translucent layer in `client/TerrainClient`).
  Tags `therift:terrain`, `therift:rift_soil` (not `minecraft:dirt`: vanilla plants do not grow on it).
  Resources generated by `tools/make_terrain.py` (copies the textures, animated water 32 frames, flow 32 x 32, tags
  merged without overwriting those of the other scripts). **Merge with the deco** (the team's decision of 20 December 2026): the
  terrain's riftstone is `riftstone` of `DecoContent`; `blockbench/deco/deco.py` takes stone, polished and
  bricks from the terrain's sheet and recolours small bricks, chiseled, pillar, veined to the terrain's palette.
  `/rift blocks` (debug, `command/BlockGallery`): all the mod's blocks in front of the player, one row per family
  (sorted from the identifier), every other block, family name as `text_display` (tag `rift_gallery`), fluid
  in a glass basin. Anchors placed this way are registered without an owner. `/rift blocks clear` (asked by the team)
  removes the gallery: area kept in a tag of the row names (`rift_gallery_box_x1_y1_z1_x2_y2_z2`), blocks set to air,
  dirt placed under the plants replaced by the neighbouring ground, dropped items removed; `/rift blocks` first removes the old gallery.
  Woods of The Rift (20 December 2026, sheets approved by the team, `blockbench/wood`: `wood.py`, `wood2.py`, textures;
  the approved PNGs are authoritative, `wood2.py` does not redo them to the pixel): `content/WoodContent`, four species
  (`Species`): rift wood `rift_*`, petrified forest `petrified_log/wood` + `crystal_*` (no door nor
  trapdoor), mist wood `mist_*` and dusk wood `dusk_*` (building, no sapling for lack of a texture). Per
  species: log, wood, planks, slab, stairs, fence, fence gate, door, trapdoor, leaves, sapling
  (`RiftSaplingBlock`: only on `therift:rift_soil`; trees `worldgen/configured_feature/rift_tree` and
  `petrified_tree`). Doors, trapdoors and gates reuse `BlockSetType.OAK` / `WoodType.OAK` (oak sounds).
  Vanilla tags (logs(_that_burn), planks, wooden_*, fence_gates, leaves, saplings, mineable/axe and hoe) + tags
  `therift:<species>_logs`; recipes `recipe/crafting/wood`. Resources generated by `tools/make_wood.py`
  (reuses the functions of `make_deco.py` and `make_terrain.py`), door icons drawn in `textures/item`.
  Flammable except the petrified forest (`FireBlock.setFlammable` in `FloraContent.commonSetup`, oak's values).
  Crash island (20 December 2026, asked by the team): `world/CrashIsland` places the 156 tiles
  `structure/crash_island/tile_<i>_<j>.nbt` (64 x 64 columns, full height, 832 x 176 x 768, air not stored,
  ~18 M blocks, 47 MB; each tile is removed from the server's cache after placing) and returns
  the markers (DATA structure blocks `therift:landing_center` / `village_spawn` / `condenser`), removed when placed
  except in touch-up mode; schedules the water ticks (vanilla and rift water). `/rift island place <origin> [edit]`
  and `/rift island export <origin> [sx sy sz]` (debug; export into `<world>/generated/therift/structures/`, to
  copy back into the resources). Tiles generated by `tools/make_island.js` (`node`, ~1 min; `--dump` / `--region`
  for the previews): landing area 128 x 128 in a hollow, relief, pond and cascading stream, colony of
  castaways 288 blocks to the east (island enlarged x 4 in area on 20 December, `K` = 2 in the script; blocks in a
  `Uint16Array`, a `Map` cannot hold 18 M entries; `node --max-old-space-size=8000`, ~3 min) (airship hulls on stilts, great hall, lighthouse, hangar with the broken condenser,
  greenhouse, fields, yard, quay, cemetery), chests `loot_table/chests/crash_island/*`. Blocks of The Rift through the
  script's table `RIFT_BLOCKS` (vanilla names replaced: rift grass/dirt, abyss stone, rift water, rift /
  dusk / mist / crystal wood; rift, mist, dusk and petrified trees); `'!'` before a name keeps
  the vanilla block (dirt of the greenhouse and the fields, for farming). No vanilla grass or flowers on rift grass.
  Terrain, woods, `/rift blocks` and island compiled and checked on the server on 20 December 2026 (placed in 10.7 s, landing
  centre at Y origin + 98, chests with loot table, no warning); pushed to `main` at the team's request.
  Enlarged island checked on the server the same day: placed in 44 s (the server is frozen during that time: to be spread over
  several ticks if the island must be placed in normal play), no warning; pushed to `main` at the team's request.
  **Village redone (26 December 2026, asked by the team; direction and "abandoned" mock-up approved by the team, not seen in game yet)**: the colony described
  above is replaced by an abandoned village under the carcass of a giant airship, `tools/village` (`village.js`, `kit.js`, `ruine.js`,
  `grid.js`; `pose.js` removes what would not hold in game), called by `make_island.js`. A single lit place: the refuge in the gondola (beds,
  respawn `village_spawn`), with a lantern on a mast. Condenser workshop in the airship's tail, greenhouse and fields to the south-east, cemetery to the
  south-west, quay to the east; 17 chests; path from the landing area in the mod's blocks. Visible only where the island is not generated yet.
  Canvas of the envelope: `content/VillageContent` (`airship_canvas`, `worn_airship_canvas`, random variants, burns like wool, no
  recipe), resources by `tools/make_village.py`, textures `blockbench/village`. Only 17 tiles change; the others differ only by the order of their palette.
  **Blocks of the castaways' town (31 December 2026, 74 blocks approved by the team on in-game captures)**: `content/RiggingContent` (canvas, rigging, furniture,
  interiors, lookout and observatory, craftsmen and port, sawmill), resources by `tools/make_rigging.py`, textures by `blockbench/village/{toile,greement,mobilier,interieurs,guet,artisans,scierie}.py`
  (signs: drawings in characters in `emblemes.py`, relief included). `sawmill_blade`: one block placed at the centre, drawing of 3 x 3. Blocks
  two high (`TallFurnitureBlock`): place `half=lower` and `half=upper` in a structure. Checked on the server and with a real client in the cloud (placing,
  clicks, 75 recipes, sleep). Not tried: fire, residents in the bunks, sound of the gong.
  Checked on the server (new world): placing, chests and loot, condenser, death then respawn in the refuge, nothing falling after
  12,000 ticks, all places reachable on foot. Mock-up and test tools outside the repository: `C:\Users\<user>\work\rift-village` (`essai.js`,
  `vues.js`, `marche.js`, `tv.py`, `monde.py`, `compare.js`).
  **Joins and workshop (27 December 2026, the team's feedback in game, mock-up approved by the team, not seen again in game yet)**: `sol.js` computes all the
  village's terrain (no step of more than one block); the bottom of the envelope goes down into the ground. `atelier.js`: closed machine
  room in the tail (condenser at 331 122 3, flywheel, engines, gallery), in place of the northern hangar. Stream of the island, formerly a
  crevasse with vertical walls: valley dug at the end of `make_island.js`, linked to the pond. 21 tiles change. To redo after any
  touch-up: `ile.js` then `ilec.js` (floating pieces, ground steps over the whole island), `marches.js`. Checked on the server, new world.
  **Village going up (27 December 2026, asked by the team: airship less damaged, more verticality; mock-up accepted by the team, not seen in
  game yet)**: envelope nearly closed, 57 blocks high and 128 long, glass roofs, entrance through the nose; no house outside. `etages.js`: central
  tower with a staircase, terraces at 14, 26, 38 and 50 blocks above the ground, hanging huts, crow's nest; 25 houses, 18 chests. `k.libre` = cells kept empty at
  the end (passages). 14 tiles change. **Pitfall**: the island is placed chunk by chunk, a bed straddling two chunks disappears. Checked on the server,
  new worlds: placing, chests, condenser, respawn, nothing falling after 12,000 ticks; access on foot (51 places) computed outside the game.
  **Lengthened, farm and alleys (27 December 2026, asked by the team, mock-up approved by the team, not seen in game yet)**: 152 blocks long, flatter back.
  `ferme.js`: terraced fields, channels, cascades and orchard under the glass roofs of the nose, in place of the outdoor fields and greenhouse; above,
  gallery, hanging planters and lookout's hut (`etages.js`). `ruelles.js`: stalls, fountain and boat behind the gondola and the houses, low
  windows. `lumiere.js` removes crops too much in the shade (a crop under light 8 breaks). Same 14 tiles. Checked on the server, new world: placing,
  loot, condenser, respawn, water and crops intact after 12,000 ticks; 75 places reachable on foot, computed outside the game.
  **Great workshop (28 December 2026, asked by the team: "from outside it's just a wall, and the inside isn't great"; mock-up approved by the team, checked on the server, not
  seen in game yet)**: `grand_atelier.js` redoes the airship's tail after all the rest of the village, with its own random draw (no other block of the village moves): façade
  with a portal in relief, gear rose window and balcony linked to the two terraces; inside, great wheel in its pit, two vats, two galleries, travelling crane, glass roofs.
  Condenser, forge and earlier chests in the same place. 2 tiles change (11_5 and 11_6). Already explored world: `/rift temple build` to run again. Checked on a new world and a world with
  the old workshop: placing and update block by block, loot, condenser, forge relit, respawn at the refuge, waking stone still in place, player's block kept, nothing
  falling after 12,000 ticks, forge camera clear; access on foot computed outside the game. `update.bin.gz` now contains eight old versions:
  `node tools/temple_update.js --suite <tiles of the last commit>` adds the next one without needing the old tiles.
  **Entrance of the workshop (28 December 2026, the team's feedback in game: "the entrance isn't great"; proposal approved by the team on images, checked on the server, not seen in
  game yet)**: `entree.js`, placed after `grand_atelier.js` with its own draw, replaces the porch: symmetrical, two open leaves, wooden ceiling, a single paving from the threshold to the
  condenser, then a slate forecourt that wears away up to the street; the two crystal posts in front of the condenser are removed. No more striped ceiling or floor, nor a floor that
  stops dead in the grass. Same 2 tiles, 446 cells. Already explored world: `/rift temple build` to run again.
  **Small ruined town around the airship (29 December 2026, asked by the team: nine quarters "still in ruins", proposal chosen by the team on images; checked on the server on a new world and an already explored world, not seen with a real client; protocol unchanged)**: `quartiers.js` (craftsmen, lookout, port,
  inn), `ville.js` (market, gardens, observatory, chapel, quarry, streets, 50 houses, ruin), `carte.js`; placed at the very end of `make_island.js`, with their own draw: the airship, the temple and the five
  braziers of the path that go through there do not move. `carte.js` writes `data/therift/village/quarters.json` for the invasions (heart, cells of the service left empty, places of the rifts, buried witness block) and stops
  the generation if a quarter no longer has a two-block-wide access from the landing road and from the airship. Purposes: trade, crops, alert, forecast, crates, repair, healing, veins, meals; their code is in
  the invasions. Names: `quarter.therift.<id>`. 18 tiles change; already explored world: `/rift temple build` to run again. **Pitfall**: another version of Node recompresses all the tiles; only keep those whose content changes.
  **Logging site and floating blocks (29 December 2026, asked by the team; image accepted by the team; checked on the server on a new world and an already explored world, not seen with a real client; protocol unchanged)**:
  `bucherons.js`: collapsed sawmill and its wheel on the stream, crane, wood piles, stumps and hut, to the north-west near the pond, with its own draw. Tenth quarter accepted by the team, which will give wood: **not
  yet in `quarters.json`**, it will join it with its service. `flottants.js`, run after the whole town, removes the pieces of 14 blocks at most that hold only by an edge or a corner (623 blocks), never those of the
  airship nor of the temple's path. `quarters.json` also has `gates`: 5 to 10 posts at the edge of each quarter. The team's touch-ups in the town: one file `tools/village/retouches/<date>.json` per batch, placed
  last, as for the temple. Same 18 tiles; already explored world: `/rift temple build` to run again.
  **Stronghold buildings (29 December 2026, the team's idea: in a taken quarter, a building becomes the invaders' stronghold; images accepted by the team; checked on the server on a new world and an already explored world, not seen with a
  real client; protocol unchanged)**: `repaires.js` builds a ruined hall at the market and widens the entrances of the great inn and the greenhouse. `quarters.json` has `stronghold` per quarter (`box`, `graft` = place of the
  graft, `door`), searched and checked by `carte.js` (table `QG`): room around the graft, then a path 2 wide and 3 high to the door and to the heart. The logging site is computed there but held back by
  `ATTENTE` in `make_island.js` as long as its service does not exist. 6 tiles change; already explored world: `/rift temple build` to run again. After a touch-up of the island: also run `make_waking_chart.js` again.
  **Quarters spread apart (29 December 2026, asked by the team: none stuck to another; checked on the server, not seen with a real client; protocol unchanged, no tile changed)**: `carte.js` moves both edges back together
  until about 12 blocks are left (`ECART`), 8 at least, otherwise the script stops; heart, service and stronghold stay inside. The posts follow. `former_gates` (`tools/village/bornes_avant.json`): posts of the old outlines, which
  `QuarterServices` removes from already explored worlds; **add the replaced posts to it at each new outline**.
  **Castaway outfit, free starting equipment (28 December 2026, asked by the team, "airship canvas" style chosen by the team on images; checked on the server and seen with
  a real client in the cloud, not played by the team yet)**: `content/CastawayContent`: `castaway_cap|jacket|trousers|boots` (7 armour points and leather durability, repaired
  with airship canvas), `castaway_blade` (5 damage, stone level, repaired with iron). No recipe. Trunk `castaway_trunk` (`village/CastawayTrunk`, unbreakable) between the
  two chests of the refuge: one click gives the outfit and puts it on, once per player (attachment `castaway_claimed`, kept on death), sparkles visible only to the player who has not
  taken it. **It is not in the tiles**: the game places it when someone approaches the refuge, so also in an already explored world; spot taken by a player = against the nearest free
  wall. Worn model: `client/CastawayClient`, a humanoid model of our own (goggles, scarf, shoulder pad, satchel), to be reused for any armour with relief. Single
  source `blockbench/castaway/*.bbmodel` (textures and icons embedded), exported by `tools/make_castaway.py`. Debug: `/rift trunk reset`.
- Crystals and ores of The Rift (20 December 2026, sheet approved by the team, `blockbench/crystals`: `ores.py`, textures):
  `content/CrystalContent` (separate registries, tab after the woods). Crystal block = `rift_crystal_block` of the deco,
  texture taken from the sheet (`deco.py` reads it in `blockbench/crystals/textures`, `make_deco.py` animates it). Clusters
  `small|medium|large_rift_crystal_cluster` (`AmethystClusterBlock`, cross oriented by `facing`, light 2/3/5; loot:
  themselves with silk touch, the large one gives 2-4 `rift_dust`). Ores in riftstone (`DropExperienceBlock`):
  `rift_iron|copper|zinc|gold|redstone|lapis_ore` (vanilla items, Create's raw zinc), `ember_crystal_ore` (light 5,
  gives `ember_crystal`, fuel for 2,400 ticks through the data map `neoforge:furnace_fuels` (`minecraft:` only from 1.21.2)), `rich_rift_ore` (light 7,
  2-4 `raw_rift`). Tags `c:ores`, `c:ores/<x>`, `c:ores_in_ground/riftstone`, `minecraft:<x>_ores` (vanilla smelting),
  `needs_stone|iron_tool`. Resources generated by `tools/make_crystals.py` (reuses `make_terrain.py`). No
  generation in the world yet, except the crash island: `make_island.js` puts these ores there (ember crystal in place
  of coal, rich rift rarer than gold; asked by the team on 20 December 2026, checked on the server). Family "Crystals and ores" in `/rift blocks`.
  **Ice-like crystals (27 December 2026, on trial on the test server, not approved by the team yet)**: textures, models and blockstates made by
  `tools/make_ice_crystals.py`, to run again after `make_deco`, `make_biomes`, `make_crystals` and `make_mechanics`, which put the old ones back.
  Old files: `C:\Users\<user>\work\rift-serveur\glace\anciens`.
- Flora and crops of The Rift (prepared on 20 December 2026, sheet `planche_flore_v1`; displayed names **in English
  in all languages**, like the terrain and the woods (asked by the team on 20 December 2026), `blockbench/flora`: `flora.py`, textures): `content/FloraContent` (separate registries, tab after the
  crystals). `rift_farmland` (`RiftFarmlandBlock`: moisture like farmland, rift water included, turns back into
  `rift_dirt`; hoe on rift dirt or grass through `BlockEvent.BlockToolModificationEvent`), grasses `rift_short_grass`
  (`RiftPlantBlock`, bone meal → tall grass, 1/8 of shard wheat seeds) and `tall_rift_grass`
  (`RiftTallGrassBlock`), `glow_mushroom` (`GlowMushroomBlock`, property `lit` following the pulsation `RiftPulse`, light 12/3),
  `rift_berry_bush` (`RiftBerryBushBlock`, ages 0-3, picked by right click, planted by `rift_berries`),
  `mist_bulb_plant` (planted by `mist_bulb`, edible). Crops `RiftCropBlock` (4 stages, only on
  `rift_farmland`): `shard_wheat` / `shadow_roots` / `lantern_berries` (light 9 when ripe), seeds `*_seeds`, harvests
  `shard_wheat`, `shadow_root`, `lantern_berry`; `shard_bread` (3 wheat). Icons of the berries and the bread: final (mechanics sheet); farmland: Claude's texture kept by the team. Tags `minecraft:crops`, `bee_growables`, `c:seeds`, `c:crops`, `c:foods/*`, composting
  (data map `neoforge:compostables`). Resources generated by `tools/make_flora.py`. Family "Flora and crops" in
  `/rift blocks` (farmland under the crops, ripe; families named in English). Compiled and checked on the server on 20 December 2026 without a fix (`/rift blocks`: 108 blocks in 12 rows, bone meal growth, loot, burning wood); hoe, trampling and moisture to be seen in game.
- Blocks with a mechanic of The Rift (20 December 2026, sheet `planche_mecanique_v1` approved by the team, `blockbench/mechanics`:
  `meca.py`, textures): `content/MechanicsContent` (separate registries, tab after the flora), resources by
  `tools/make_mechanics.py` (also copies the final icons `rift_berries` and `shard_bread`). `rift_cloud`
  (`RiftCloudBlock`, translucent: collision only for an entity above, `context.isAbove`, so it can be crossed
  from below; bounces like slime without damage, crouching lands on it; loot with silk touch), `floating_crystal`
  (`FloatingCrystalBlock`: mined by a player, its items fly off without gravity, `playerDestroy`), pulsing mushroom
  `pulse_mushroom_block` (`PulseMushroomBlock`, `lit`, light 12/2; loot: silk or 0-2 glow mushrooms) and
  `pulse_mushroom_stem`, `drift_core` (light 8, resistant; drifting islands: see milestone 6, end of 6e).
  Pulsation (`content/RiftPulse`): common cycle read from the world's time (plus an offset in The Rift, see sleep), 15,600 ticks of which 3,600 off
  (10 min calm, 3 min dark; the team's choice of 23 December 2026, before that 800 of which 200); each `lit` block
  (glow mushroom and pulsing cap) realigns itself with a tick scheduled at the phase change, and at most every 20 s (`RESYNC`, to follow a
  sleep that shifts the cycle). Ramps of the sky: 15 s.
  Family "Rift Mechanics" in `/rift blocks`. Compiled and checked on the server with the rename (20 December 2026).
- Dungeon blocks of The Rift (20 December 2026, sheets `planche_donjons_v1` / `v2` approved by the team, `blockbench/dungeons`:
  textures (authoritative), `dungeon.py`, `dungeon2.py` (absolute paths of their thread)): `dimension/content/DungeonContent`
  (separate registries, tab after the blocks with a mechanic). Per type (`Theme`: `forest`, `crystal`, `abyss`), 19 blocks:
  `<t>_dungeon_bricks`, `cracked_`, special bricks (`rooted_forest`, `inlaid_crystal`, `oozing_abyss`), `chiseled_`,
  `<t>_dungeon_pillar` (top `_top`), `_tiles`, `_paving`, `smooth_<t>_dungeon_stone`, `_lamp` (light 15), slabs /
  stairs / walls of the bricks, tiles and smooth stone. Shared: `dungeon_mechanism` (`DungeonMechanismBlock`, `state`
  broken / repaired / powered, light 10 when powered), `final_dungeon_door` (`FinalDungeonDoorBlock`, `open`: cutout frame
  without collision), `creature_generator` (cutout cage, no loot like the door). In creative, right click with an empty hand: next
  state of the mechanism, door open / closed (to see the states; real behaviour at step 6f). Base blocks without a
  recipe (found in the dungeons); slabs, stairs, walls at the crafting table and the stonecutter, cracked bricks by smelting.
  Tag `therift:dungeon` (pickaxe). Resources by `tools/make_dungeons.py` (reuses `make_terrain.py` and `make_deco.py`).
  Families "Forest / Crystal / Abyss Dungeon" and "Dungeon Mechanisms" in `/rift blocks`. Compiled and checked on the server on
  20 December 2026 after one fix (`SoundType.SPAWNER` does not exist in 1.21.1: `METAL` like the vanilla spawner):
  `/rift blocks` 170 blocks in 17 rows, states set by `setblock`, `clear` OK, no warning.
  **v3 textures of the forest and the shared blocks (25 December 2026, players' feedback: "ugly", "lacks relief"; style
  approved by the team on renders)**: `blockbench/dungeons/dungeon3.py` (height map lit from the top left, colour
  ramp) → `textures_v3`, which `make_dungeons.py` uses for the themes of `V3`. Variants drawn at random in the blockstates
  (`WEIGHTS`); chiseled bricks, lamp and mechanism: model `framed` (2 px frame, background recessed by one pixel, cube still opaque). Seen with a
  real client in the cloud: temple and arena (`docs/captures/donjon_textures_v3_*.png`). The dungeon places the rooted bricks
  one by one: the root must start and end within the block. Crystals and abyss: old textures, to be redone with their dungeon (the team's choice).
- Items of The Rift (20 December 2026, sheet `planche_objets_v1` approved by the team, `blockbench/items/textures`; worn
  armour from `blockbench/armor` (`armor.py`), provisional, not approved yet): `dimension/content/ItemContent` (tab after
  the dungeons). Materials `rift_crystal`, `crystal_shard` (4 → 1 crystal), `abyss_dust`, `petrified_bark` (the ember crystal
  stays `ember_crystal` of `CrystalContent`, icon of the crystals sheet kept). Two sets `rift_crystal_*` and
  `petrified_bark_*` (sword, pickaxe, axe, shovel, hoe, helmet, chestplate, leggings, boots): `SimpleTier` iron level
  (crystal, 320 uses, speed 7) and diamond level (bark, 1,400, 7.5), armour materials `therift:rift_crystal`
  (iron's defence, enchantability 18) and `therift:petrified_bark` (diamond, toughness 2), worn textures
  `textures/models/armor/<material>_layer_1|2.png`. Recipes with vanilla patterns (sticks `#c:rods/wooden`), vanilla tags
  (`swords`, `head_armor`…) and `c:tools/*`, `c:armors/*`. Progression: `distress_beacon`, `rift_compass`,
  `forest|crystal|abyss_fragment` (rare, by 16), `rift_heart` (epic), `return_beacon`, `blueprint` (`BlueprintItem`,
  machine in the data component `therift:blueprint_machine`, item identifier, shown in the tooltip;
  `BlueprintItem.of(id)`). Movement (the team's decision of 20 December 2026, concept `blockbench/items/rift_deplacements_v1.png`):
  `rift_glider` and `rift_grapple` (glider: gliding, see milestone 6, end of 6e; grapple: likewise); glider redone in v2 (asked by the team on 20 December 2026, sheet `blockbench/travel/planche_planeur_v2.png` "clearly better": delta wing of 3 blocks, `blockbench/travel/glider2.py` → `rift_glider_worn` + textures `glider_*` + icon; in hand in 3rd person = 3D model (bar in the hand, wing above the head, `separate_transforms`), icon in the inventory and in 1st person; armour stand arms down); grapple in hand = 3D model from the Blockbench thread
  (`rift_grapple_held`, loader `neoforge:separate_transforms`, icon in the inventory). Rift gate (models of the
  Blockbench thread approved by the team, `blockbench/travel`: `NOTES.md`, models, textures under `textures/block/machine`):
  `dimension/content/TravelContent`, `rift_gate_stone(_cracked|_mossy)`, `RiftGatePartBlock` (`facing`, `powered`,
  `mirrored`; luminous pillar `rift_gate_stone_lit`, `rift_gate_keystone`, corner `rift_gate_arch` in steps, mirror = half turn,
  `rift_gate_socle`), `rift_gate_veil` (`RiftGateVeilBlock`, axis, no collision nor item). `dimension/world/RiftGate.place`
  places the 5 x 7 arch ruined or repaired; debug `/rift gate ruined|repaired` (3 blocks in front of the player). Models
  `rift_glider_worn` and `rift_grapple_hook` copied into `models/block` for later. Resources by `tools/make_travel.py`.
  Repair, powering and fast travel of the gate: later. Compiled and checked on the server on 20 December 2026 (`/rift gate ruined` 17 blocks, `repaired` 35 blocks). Effects of the sets, wear of vanilla tools in The Rift, beacons, compass and blueprints: later
  (steps 6b, 6f, 6g). Resources by `tools/make_items.py`. Names in English. Compiled and checked on the server on 20 December
  2026 without a fix (30 items, armour on an armour stand, blueprint with its data component, no warning); use in
  game and recipes at the crafting table not seen.
- Shields, bows and arrow (26 December 2026, sheet approved by the team, `blockbench/ranged`: `planche_boucliers_arcs_v1.png`, textures,
  models, `outil/draw.py` and `outil/models.py`): in `ItemContent`, classes `RiftShieldItem`, `RiftBowItem`, `CrystalArrowItem`, entity
  `entity/CrystalArrow`, client `client/RangedClient`. `rift_crystal_shield` (336 uses, 5 crystals + 2 planks) and `rift_crystal_bow` (384,
  drawn in 0.8 s, normal damage) repair themselves in The Rift; `petrified_bark_shield` (1,000, slows whoever hits it for 3 s) and `petrified_bark_bow` (1,000,
  drawn in 1.25 s, +25%, slows for 3 s) come from the workshop. `crystal_arrow` (by 4) falls half as fast. Effects in `GearEffects`, tags
  `petrified_bark_bows` / `petrified_bark_shields`. Resources by `tools/make_ranged.py`; enchanted bark shield and bow added to the chest of the second
  Guardian (`GEAR` of `make_forest_dungeon.py`), page 6 of the equipment book.
  **Rule of the Guardians** (the team's choice): a projectile, even from a Minecraft bow, deals half its damage to the open heart (`SylvanGuardian.SHOT`,
  before the health limits); the ground slam and the charge can be blocked, but the shield drops for 5 s and the player is pushed back (`hit(..., heavy)`, `onBlockedBy`).
  Checked on the server (shot, fall, damage, slowness, blocks, protected player, recipes, fight of both Guardians) and seen in hand with a real client
  in the cloud. Not checked: difficulty for a real player, measured self-repair, dispenser.
- Rift Create machines (20 December 2026, models of the Blockbench thread approved by the team, `blockbench/machines`: `PARTS.md`,
  models, textures under `textures/block/machine`, shared with the rift gate): `dimension/content/MachineContent`
  (tab after the movement items; no import of Create). `RiftMachineBlock` (horizontal `facing`): `rift_crusher`,
  `rift_press`, `rift_mixer`, `rift_workshop`, `rift_protector` (animated parts drawn by
  `client/MachineRenderer` according to `PARTS.md`, except the protector's crystal, fixed), converters `rotation_to_rift_converter` /
  `rift_to_rotation_converter`, `the_rift_anchor`; `Condenser` (`broken`, model `broken_rift_condenser` for the village),
  `Battery` (`level` 0-4, gauge), `Drill` (6 directions). Conduits `rift_conduit_t1|t2|t3`
  (`RiftConduitBlock extends PipeBlock`, core + multipart arms, connect to conduits and to the tag `therift:rift_machine`).
  Resources by `tools/make_machines.py`. Family "Rift Create" in `/rift blocks`. Behaviour:
  see milestone 6, part 4. `/rift stands [clear]` (`dimension/command/StandShowcase`, asked by the team): armour stands on
  polished stone blocks in front of the player (full crystal and bark armours, glider, grapple). Compiled and checked on the server
  on 20 December 2026 (`/rift blocks` 192 blocks in 19 rows, 4 armour stands; `clear` copies the list of entities before
  removing them, otherwise one in two remained).
- Biome blocks of The Rift (21 December 2026, sheet `planche_biomes_v4` approved by the team, `blockbench/biomes`:
  textures (authoritative), `biomes*.py` (depend on temporary files, cannot be run again as they are)):
  `dimension/content/BiomeContent` (tab after the machines), 46 blocks + 2 bodies of hanging plants + 24 slabs /
  stairs / walls (`CUTS`: rift, slate and abyss cobble, polished slate, slate bricks, strata, crystal
  sandstone, bone planks). Reefs (`golden_moss_block` on rift dirt, carpet, `golden_grass`, `mossy_riftstone`,
  `cobbled_riftstone`, `rift_moss_block` + carpet, `rift_ivy` = `VineBlock`, `hanging_roots` + `_plant`, flowers
  `golden_reef_flower`, `blue_reef_flower`, `golden_lantern_flower`), forest (`rift_ash`, `rift_ash_layer` =
  `SnowLayerBlock` without random tick so without melting, `ash_gravel` that falls, `rift_slate` (column, gives the cobble
  except with silk), slate cobble / polished / bricks, `bone_log`, `bone_planks`, `dead_rift_bush`, `pale_lichen` =
  `GlowLichenBlock` light 7, `ash_mushroom`), crystals (`crystal_sand` that falls, `crystal_sandstone`, mixed /
  pink / white / mauve strata, cyan and magenta crystal blocks, `geode_shell`, `budding_magenta_crystal`
  (`BuddingCrystalBlock`: grows `magenta_crystal_cluster`), cyan and magenta clusters (crystal shards except with
  silk), `crystal_sprouts`), abyss (`abyss_moss` and `veined_abyss_moss` on abyss stone, carpet, cobble, cracked
  stone, `crimson_pulse_mushroom_block`, `abyss_tendrils` + `_plant`, `black_fern`, `red_bulb`). Plants:
  `BiomePlantBlock` on the tag `therift:biome_soil` (contains `therift:rift_soil`, to which the mosses are added);
  hanging plants `HangingPlantBlock` / `HangingPlantBodyBlock` (like weeping vines). Glows: layer `_glow`
  (same geometry for crosses, inflated by 0.01 for cubes). Resources by `tools/make_biomes.py` (`make_terrain.py`
  now merges `rift_soil` instead of overwriting it). Families "Rift Reefs", "Petrified Forest Biome",
  "Crystal Fields", "The Abyss", "Biome Stone Cuts" in `/rift blocks` (ivy and lichen placed with one face).
  Written on 21 December 2026, **not compiled yet**. Generation in the world: 6a thread.
- Sounds (21 December 2026, asked by the team; sound plan: https://claude.ai/artifact/NNYXHadtcY14ve9phS7YWw; listening
  sheet: https://claude.ai/artifact/S8jT7WRq4nWaoSYZunR3Rr). The team's decision: sound effects by synthesis, then CC0 /
  CC BY banks for the creatures' cries; music by Scott Buckley (CC BY 4.0, credited in the mod, `CREDITS.md`, CurseForge
  page; choices for the abyss and the bosses in the sound plan, nothing integrated yet). Batch 1, navigation, plugged in:
  23 sounds `therift:navigation.<name>` (`navigation/content/RiftSounds`, `SoundEvent.createVariableRangeEvent`), 36 mono
  Ogg files (vortex in stereo, `stream`) in `assets/therift/sounds/navigation`. **Everything is generated** by
  `tools/make_sounds.py` (numpy + ffmpeg/libvorbis, never run under Windows yet: `pip install numpy`, ffmpeg in the
  PATH): files, `sounds.json` and subtitles `subtitles.therift.navigation.*` FR/EN merged into the languages;
  adding a sound = function `@sound(...)` in the script + entry in `RiftSounds`. No vanilla `SoundEvents.*` left
  in `navigation/`. Client-side loops: `client/LoopSounds.keep(key, sound, source, position, volume, pitch)` to
  call every tick (fade, stops without news for 5 ticks, one instance per key; `ClientHooks.loop` from the
  common code): generator charge (blockstate `charging`, pitch 0.8 → 1.4 with the charge), open rift
  (`RiftEntity`, replaces the server creaking of `RiftCrossing.tick`), emitter beam (`EmitterBeamRenderer`),
  charger, flywheel bearing (pitch follows the speed), vortex (`RiftPassage`, without position). One-shots: start and end
  of charge, countdown, warning, rift opening and closing (`RiftEntity.close`), departure, arrival,
  arrival siren and bell, death, lone traveller, learning, engraving, scan, connector (arm then lock 10 ticks
  later in `dockTo`, arm retracting in `clearDock`). Positions on a ship projected by
  `Sable.HELPER.projectOutOfSubLevel`. Compiled (one fix: `volume` protected, `Loop.startQuiet()`) and checked on the
  server on 21 December 2026 (no warning, 23 sounds = 23 entries, 36 Ogg files); not listened to in game yet.
  Music of the abyss: "Katabasis I" by Scott Buckley (CC BY 4.0), source MP3s in `blockbench/music` (with
  `CREDITS.md`), converted to `sounds/music/abyss.ogg` by `tools/make_sounds.py` (table `MUSIC`, ffmpeg needed: not
  installed on the PC, conversion done by Claude in the container), event `therift:dimension.music.abyss`
  (`dimension/content/SoundContent`, registered in `RiftDimension`), field `effects.music` of the abyss biome by
  `tools/make_rift_world.py` (table `MUSIC`); credits in `neoforge.mods.toml` and `CREDITS.md`. 4 other tracks
  (Balefire, Eyes In The Void, Juggernaut, Terminus) for the bosses and the dungeon exit at step 6f. Compiled and
  checked on the server on 21 December 2026 (no warning, `reload` without error); not listened to in game yet.
  Added on 22 December 2026 (asked by the team), also by Scott Buckley (CC BY 4.0): "The Spaces Between" (crash island,
  sound `dimension.music.crash_island`) and "Aurora" (reefs and ordinary islands, `rift_isles`, sound `dimension.music.reefs`).
  A new track must also be registered in `SoundContent`, otherwise the biomes do not load and the server does not
  start. Compiled and checked on the server on 22 December 2026 (`reload` without error); not listened to in game yet.
  `dimension/client/RiftMusic` (`SelectMusicEvent`, 22 December 2026, asked by the team): in The Rift, the biome's music in
  survival and in creative (Minecraft plays its "creative" music in all dimensions except the Nether when you can
  fly), silence in place of vanilla music in a biome without music; a track of the mod already playing is not
  cut. `null` music = current track stopped and delay reset to 0 (the biome's track starts at once when
  entering it). Compiled and server started on 22 December 2026; not listened to in game yet.
  Cries of the 9 peaceful creatures (24 December 2026, asked by the team: no real animal cries; listening sheet
  https://claude.ai/artifact/R9Nxx5h7po6vphjkC4HkRY, softened v2 kept "for now"): synthetic voices (glottal
  source + 3 formants, bells) generated by `tools/creature_voices/build.py <folder> --ogg` (numpy + ffmpeg) into
  `sounds/creature/<id>_<ambient|hurt|death><n>.ogg` (4 cries, 2 hurts, 1 death; 63 mono Ogg). Events
  `therift:dimension.creature.<id>.<ambient|hurt|death>` (`SoundContent.Cries`, constants `GLEANER`… `SKY_WHALE`),
  subtitles `subtitles.therift.creature.*` FR/EN, plugged into the 9 classes of `dimension/entity`. Compiled and checked
  on the server on 24 December 2026 (27 entries, creatures hurt and killed without error); not listened to in game yet.
- `client/ponder/`: Ponder scenes (milestone 4d). Planned packages: `kinetics`, `compat`, `data`.
- **Rifts redrawn (27 December 2026, asked by the team, mix "tear + broken sky", dosage B chosen by the team; drawn outside the game with the real
  code, not seen in game; replaces the rift drawings described above)**: `dimension/client/RiftMesh` (rifts of the ships, natural ones, rescue ones and
  arrival notice) and `RiftLayers`. The glass of the sky cracks, pieces fly off, then the tear opens; on closing (`RiftView.closing`), threads
  sew it back up. Scenery seen inside: images of `textures/misc/rift` (sky, far islands, near islands; The Rift, Nether, End, chosen from the
  colour) shifted according to the view, not a live view. No shader of our own. `RiftEffects`, the pixel mask and the trails are removed.
  Seen in game by the team the same day: the effect pleases them, "to be used for elements of the same logic". Since then (not seen again by the team yet): in The Rift, a
  rift always shows the normal world (`Look.home`), and the sky breaks around the eye of the gaze (`BrokenSky`, everything follows `Eye.age`; preview
  `blockbench/faille/apercu/PrevSix.java`, image `docs/captures/oeil_ciel_brise.png`). The menu stays without breakage.
  Same glass (27 December 2026, the team's agreement; drawn outside the game with the real code, image `docs/captures/cassure_trois_effets.png`, not seen in game): vortex of the
  shipwreck (`RiftPassage.shatter`), eye of the voice and opening scene of a biome (`RiftVoiceOverlay.drawBrokenEye`), storm lightning (`RiftStormClient.crack`,
  0.7 s, without pieces). All go through `BrokenSky`: to be reused for any new effect of this kind. Preview: `blockbench/faille/apercu/PrevTrois.java`.
  Crossing rules and sizes unchanged. **Pitfall**: each layer has its own render type, requested only once per rift; the order depends on it.
  To see in game: Distant Horizons, shaders, Veil's glow, framing of the first crossing. Not redone yet: shots of the trailer.
  Sources copied into `blockbench/faille`. Tools: `C:\Users\<user>\work\rift-portail` (`tex.js` textures, `essai.js`, `planchev.js`, `animv.js` drawing with the real code), images
  `docs/captures/faille_dans_le_mod.*`.
- **Title screen (27 December 2026, asked by the team, "at the rift" mock-up chosen by the team; checked on a drawing with the real code and on the server, not seen
  in game)**: package `dimension/client/menu`. `RiftMenu` replaces Minecraft's exact title screen (`ScreenEvent.Opening`; another mod's one is
  left alone), button at the top right to switch from one to the other, choice kept in `config/therift-client.toml` (`MenuConfig`). `RiftTitleScreen` extends
  Minecraft's one and replaces its buttons while keeping actions, states and names (other mods look them up by name); no Realms.
  `RiftBackdrop`: images of `textures/gui/title` in a 1920 x 1080 frame, sliding with the mouse, floating; speed = Minecraft's "panorama"
  option. The rift is the game's real drawing (`RiftMesh.draw`, asked by the team on 27 December 2026; seen with a real client in the cloud, not yet
  by the team): so it follows any change of `RiftMesh`, but without the broken glass
  nor the shards (`Look.bare`, the team's choice: the breakage looked bad here). The scenery of the menu is The Rift, so the rift opens onto the normal world
  (`Look.home`, the team's remark; images `overworld_*` of `textures/misc/rift`, made by `blockbench/faille/monde_normal.js`) and the airship comes out of it. `RiftSwirl` now only serves for the "I" of the logo. Same scenery behind the options and the world list (`mixin/ScreenPanoramaMixin`), music "Celestial" (Scott Buckley, the team's choice, sound
  `dimension.music.title`).
  **Pitfalls**: the shader `position_tex_color` discards everything with an opacity below 0.1 (soft shadows: multiply); the font `therift:title` is drawn
  from y - 4 to y + 8. Images and control render, without a visible client: `C:\Users\<user>\work\rift-menu` (`export.js`, `gen.js`, `essai.sh`), capture
  `docs/captures/menu_titre.png`.
- **Promotional visuals (27 December 2026, asked by the team, menu and logo approved by the team)**: `docs/promo` (logo, avatar, banners, thumbnail, stickers,
  cut-out elements), scripts and instructions in `blockbench/promo`. The whale is the mascot: always in the foreground; on a banner, rift
  (without broken glass, open onto the normal world as in the menu), clearly visible airship and islands behind; airship also on the logo and the avatar (asked by the team). Logo approved by the team: `therift_logo.png` (jar, 256 px) and `docs/curseforge/logo.png` (400 px, the size CurseForge asks for) are `logo_1024.png` scaled down.
- **Adventure playable up to the forest boss (29 December 2026, asked by the team: an end-to-end test on the server, nothing more after that boss)**:
  - `dimension/quest`: `Guide.next` gives a player's next step (temple, forge if they carry the heart, nearest unbeaten reef dungeon then forest dungeon); the
    rift compass (`RiftCompassItem`) shows it, right click = place and distance. **Each new dungeon must be added to `Guide.next`.** Given by the refuge's trunk, which gives one back to
    whoever lost it. Source `blockbench/items/compass/rift_compass.bbmodel`, export and texts by `tools/make_compass.py`, to run again after `make_items.py` (which puts the old model back).
  - `world/RiftOpening`: in a world where The Rift was never generated, the giant island nearest to the landing area is a reef and its nearest neighbour a forest (the team's choice);
    `<world>/therift/first_islands` records it, already explored worlds do not change. Over 3,000 seeds: edge of the reef 1,050 blocks from the start (median), 1,597 (99%), 2,761 at worst;
    then 946 blocks of void to the forest (median), 1,727 at worst.
  - Village journals corrected (`make_journals.py`): length of the dark phase, place of the lands, path to follow.
  - Hub of the test server (mod RiftGate, outside the repository, 1.6.0): terminal and "Adventure" menu, which reset the course and the player to zero (3 min), to play again from the start in the same world.
    **A dungeon added to `Guide.next` must be added there too (`Adventure.Step`)**, and any new data kept per player goes into `Adventure.MEMORY`.
  - Checked on the server, new world, seed 2026: trunk, compass at each step, forge relit, Lagoon Hermit beaten, forest opened and entered without rejection, Guardian beaten, nothing left to
    show afterwards; world without the file: random islands as before. Compass and waking of the Hermit seen with a real client. Journeys computed on the generated terrain (glider then grapple, with
    a margin): possible. Temple and puzzles not replayed, teleports between the steps, journeys not flown by a real player, fights done by a very tough fake player.
- **More varied worlds (29 December 2026, asked by the team: "not seeing the same world twice"; checked on the server and on maps, not seen in game; network protocol 22, so the same jar for
  everyone)**: the seed did count, but a giant island stayed in the middle of a fixed cell of 2,048 blocks, so always on the same four diagonals around the start.
  - `GiantIslands`: grid shifted by the seed, island anywhere in its cell, 1,500 blocks between two centres (1,250 at least), radius 365 to 500, outline `Shape` (sent to the client for the gaze). **Find a
    cell with `GiantIslands.cellX` / `cellZ`, never by dividing by `CELL`**; a dungeon at the edge of its island may fall into the next cell (`GiantIslandPlacement`). First reef then forest: rule kept.
  - `WorldCharacter` (densities `character_*`): per world and per region, number, size (`island_broad`), height and relief of the ordinary islands.
  - Only in a world where The Rift was never generated (`<world>/therift/scattered_islands`, `RiftOpening`); elsewhere, terrain identical to before, measured. So deleting a world's dimension changes its islands.
  - Measured over 5,000 seeds: first reef in all directions, centre at 1,427 blocks (median), 1,948 (99%); forest next at 1,633 and 2,260. Voids to cross no wider than before (10 seeds). Same generation time.
  - Always alike from one world to the next: starting island, temple, village, plan of each dungeon (orientation and draws aside).
- **Advancements (29 December 2026, asked by the team, course approved by the team; checked on the server with a fake player, screen seen with a real client in the cloud, not played by the team yet)**: 53 advancements
  in three tabs, adventure (up to the reactivated Guardian), life, navigation. A straight line to follow, optional branches around it, no item given, no solution in the texts.
  - `tools/make_advancements.py` writes everything (data, texts, place of each): edit it, never the JSON files. In the code, `dimension/progress/Milestones.award(player, "tab/name")` at the right moment;
    for the navigation, `navigation/progress/NavigationMilestones`. **Each new dungeon, boss or big step = a line in the script and a call.**
  - An advancement earned during a cutscene, the voice or a death waits for the end (`RiftVoice.free`). A player from before the advancements gets back at login the arrival, the outfit, the death, the Lagoon
    Hermit and the Guardian; not the others.
  - Place imposed at startup from `advancement_layout.json`, otherwise Minecraft arranges the tree its own way. Icon of the whale: item `milestone_icon`, absent from the creative tabs.
  - **"Journey map" screen (29 December 2026, asked by the team, mock-up approved by the team; seen with a real client in the cloud, not yet by the team; client only, protocol unchanged)**:
    `client/menu/JourneyScreen` replaces Minecraft's screen (`RiftMenu`, choice kept in `therift-client.toml`, button at the top right both ways).
    Everything is placed in a 1920 x 1080 frame, independent of the GUI scale. The client reads `assets/therift/journey.json`, written by `make_advancements.py`: the server only sends the visible advancements.
    Images: `blockbench/promo/succes` (`iles.js`, `prev.py`, then `textures.py <repository>`). Unreadable file: Minecraft's screen stays.
    - **Overhaul (same day, asked by the team; seen with a real client in the cloud, not approved by the team yet)**: the adventure opens on a map of the places; a click opens the page of the place, whose card only lists its
      advancements. Before the first entry into The Rift, only the Navigation page exists (`JourneyScreen.tabs`).
    - **A dotted line = the first advancement is indispensable to the second when playing normally** (`NEEDS` in `tools/journey_map.py`); a free advancement is sorted by theme, without a line. It lights up only if both
      are earned. An advancement is never blocked because the previous one is missing.
    - **New advancement = a place in `BANDS` of `tools/journey_map.py`** (the script stops otherwise), in `NEEDS` if it depends on another one, in `MAIN` if it is on the path; new place = `PLACES`, `ROADS` and a page.
    - **Images of the places (29 December 2026, the team: "the temple doesn't really look like the in-game one"; seen with a real client in the cloud, approved by the team on images)**: temple, village, reefs and forest are
      cut out of the game's real blocks, never redrawn by hand any more. `blockbench/promo/succes/reels.js`, to run again after a big touch-up of a place; new place = likewise.
  - To write with their content: return home, crystal fields, abyss, final boss.
- **Invasions of the village (29 December 2026, asked by the team; tried on the server with fake players and seen with a real client in the cloud, in the real town, new world and already explored world, not yet by the team;
  new blocks and entity, so the same jar for everyone)**: the monsters of the captive biomes attack the village to extend their territory. Lost attack = "a quarter taken, to be freed";
  the airship is never taken (the team's choice). Nothing indispensable to the adventure is at stake.
  - Package `dimension/invasion` (`Invasion` = rules): after the forge is relit (10 min of respite), at most one attack per hour, only one at a time, just before a dark phase and if a player is at the village;
    reefs first, forest once the Hermit is beaten, then the crystals (below). Three waves, a carrier plants a graft in the heart of the quarter: torn out in time, nothing is lost. New biome = a value of `Attacker`.
  - `Defenders` (asked by the team the same day, tried on the server with fake players): only the players of the village who are really playing count, neither idle for 5 min (`invasions.idleMinutes`; neither looking around nor
    acting, walking is not enough), nor in a dungeon or the temple. None: no attack, and an alert already given is cancelled within 15 s. Strength recomputed at each wave: +50% of monsters per extra player (four at most),
    and per dungeon beaten beyond the expected one (`progress`, most advanced player on site) +20% health, +10% damage and number. **Each new dungeon must be added to `Defenders.progress`.**
  - **Crystals, after the Guardian (same day, the team's decision: "the Queen just wants to kill the explorers"; tried on the server with fake players, not seen with a client)**:
    `Attacker.CRYSTAL` (`hunts`) does not aim at a quarter but at the players. No graft, no quarter taken; a killed player is no longer hunted, all killed = the hunt is over, with no other loss. Existing
    creatures: shard swarm, prismatic strider, crystal shooter. A hunter that has seen nobody for 20 s is brought closer through the rift, even to a perched player. Peace once the key to the
    abyss is won (Queen beaten, to come). `Invasion.inVillage` also counts the quarters that stick out of the radius: in the heart of the market, a player was not seen as a defender.
  - `Occupation` changes the scenery of the taken quarter and gives it back block by block: only the blocks identical to the tile, never a player's. The graft is only planted in an air cell. Ivy does not grow in a quarter.
  - `village/Quarter` reads `data/therift/village/quarters.json`, written by the thread that builds the town (contract: `/mnt/project-files/invasions/quartiers.md`). `proof` = a block of the town: absent, neither attack nor
    service block (world not updated yet). Without this file, no invasion.
  - `village/QuarterServices`: the purpose of each quarter, cut off while it is taken: `salvage` crates, `lookout` alert 2 min ahead instead of 30 s and targeted quarter known, `repair` workbench (one item per player,
    12 min at most), `trade` trade, `growth` crops twice as fast, `forecast` storm and a ruin never seen, `healing` pool, `ore` veins, `meal` pot (extra hearts for 10 min). Blocks placed by the game when a
    player approaches, never in the tiles. One cycle = 13 min.
  - **Breach, landmarks and recapture (29 December 2026, the team's feedback in game; strongholds and scenery approved by the team on images; seen with a real client in the cloud, recapture played by fake players; network protocol 25, same jar for everyone)**, replaces
    what contradicts it above:
    - Breach: fixed volume that tears up from the ground (`client/BreachRenderer`, `blockbench/invasion/breach_*.bbmodel`), never turned towards the camera any more; it closes once the wave has passed.
    - Place of a breach (29 December 2026, the team: some opened facing a wall or in the ground; checked on the server in the ten quarters and seen with a real client in the cloud): `invasion/BreachSite` looks for it in
      the blocks as they are, on foot from the heart (28 to 54 steps): volume of the model free, flat ground, at least nine blocks of street in front of the mouth. `arrivals` of `quarters.json` no longer serves to place them.
    - Inside of the breach (29 December 2026, asked by the team: take up the inside of the old rift, open onto their biome; seen with a real client in the cloud, not yet by the team; client only):
      `client/BreachView`, three images per biome (sky, far, near) shifted according to the view, placed in the bone `view` of the model. They are real views of the game, cut out according to their depth by
      `blockbench/invasion/outil/views.py`, stored in `breach_views.bbmodel`. New biome = three more images, otherwise the mouth is empty.
    - Taken quarter: scenery in patches and large growths (`Growths`), and a building becomes the stronghold (`stronghold` of `quarters.json`: box, cell of the graft, door; absent = graft in the heart). `Siege`: as long as a player is in
      the quarter, the graft spawns monsters, without loot or experience; once the leader is dead, you hit it until it is destroyed; it calls for help at each third lost and heals if left alone.
      Quarter freed: the survivors run to a breach (`rout`).
      Neither wall, nor fall, nor shoving hurts an invader (`Invasion.onHurt`): the growing scenery suffocated the leader, and the graft was exposed without a fight.
    - State sent to the clients by `invasion/District`; **on the client, everything is read from `client/Districts`** (place, shape, colour, state, emblem): `DistrictHud` (name on entering, plaque at the top, marker and distance),
      `DistrictLights` (boundary, columns of light), posts `quarter_post` at the `gates`, `ServiceSigns` (emblem, text and state above each service).
    - New quarter = its colour in `Quarter.color`, its name and its line in `tools/make_quarters.py`, an emblem in `blockbench/quarters/emblems.bbmodel`. Tenth quarter: `lumber`, service `timber` (wood pile, once
      per cycle).
    - The test hub reads the lines "- id (service): state" and "Attack: …" of `/rift invasion status`: do not change their form.
  - Storms: the wait is now drawn in advance (`RiftWorldData.stormIn`), same randomness as before.
  - `RuinFinder` looks for a ruin without requesting a chunk or blocking the server: to be used instead of `findNearestMapStructure`.
  - Sources `blockbench/invasion` and `blockbench/quarters` (first draft), exports `tools/make_invasion.py` and `tools/make_quarters.py`. Debug: `/rift invasion status|start|take|free|stop|reset`; the test hub must call
    `reset` when it resets the adventure.
  - **Switching off (29 December 2026, asked by the team)**: `invasions.enabled = false` in `therift-dimension-server.toml`, read live (`Invasion.peace`): no more attacks, the current one stops, the
    taken quarters are given back when a player approaches, without a reward; `start` and `take` are refused, `free`, `stop`, `reset` and `status` work. Switching it back on does not return the quarters to the monsters.
  - **Music (29 December 2026, the team chose the two tracks composed for the mod rather than "Goliath", "more of a boss fight"; recognized in the sound of a real client in the cloud, not listened to
    in game by the team yet; network protocol 26, so the same jar for everyone)**: `siege` (reefs, forest) and `hunt` (hunt of the crystals), each in four files `invasion_<name>_<alert|fight|won|lost>`:
    rise over the last 30 seconds of the alert, 80 s loop, one ending per outcome. `invasion/InvasionMusic` tells the players of the village where the attack stands, `client/InvasionMusicClient` plays;
    `RiftMusic` silences the biome meanwhile. Silent during a cutscene or a boss's music. Scores and rendering: `tools/invasion_music` (`python rendre.py piste_a`, fluidsynth needed).
    **Pitfall**: never start a `canStartSilent` sound when its slider is at zero: Minecraft cuts it before having opened it and keeps its channel; after eight, no more music gets through
    until the restart. `LoopSounds` had this defect (fixed).
- **Crash Island cannot be built on (1 January 2027, asked by the team; checked on the server with fake players on a new world, not seen with a real client; protocol unchanged, nothing to run in an explored world)**:
  `dimension/world/IslandRules`, the whole footprint of the island at any height, village, temple, secret islet and neighbouring islets included (`crashClearance < 0`).
  - In Survival nobody places or breaks a block there, nor empties or fills a bucket, hoes, strips, digs a path, lights a fire, hangs a frame. Creative is free, so is what the game places itself (town, invasions, temple).
  - **Still gathered: tag `therift:island_harvest`** (ores, crystals, crops, plants, cobwebs; also anchors and wayfarer stones placed before). Sowing on existing farmland is allowed. Trees are not cut.
    A new plant or ore of the island = add it to the tag. Anything else a player must be able to break there = `IslandRules.isProtected`.
  - Breaking, explosions, pistons and drills go through `DungeonRules.isProtected`, liquids through `refusesLiquid`. `AnchorAssembly`: no piece of the island leaves with the Physics Assembler, and no ship is put back into blocks there; a wreck can
    still be changed block by block. **Pitfall**: `ZoneProtection` simulates the placement of air to know whether a ship may arrive: never refuse air.
  - Canvas can no longer be taken from the envelope: it comes from the temple chests, see below. Players' buildings already there stay, and only Creative removes them, except what blocks a construction of the town.
  - Dimension config `crashIsland.protected`.
- **Temple for every new player (1 January 2027, asked by the team; tried on the server with three fake players, not seen with a real client, trials not replayed after a renewal; protocol unchanged, nothing to run in an explored world)**:
  - Each of the four wing chests holds one whole kit, glider and grapple (`EmberForgeMenu.WORKS`), so four players are equipped: `kit` of `tools/make_temple.js`. **Changing the price of the forge = change `kit` too.**
  - `temple/TempleRenewal`: a player who has not done the temple (`Temple.isDone`) comes within 130 blocks, nobody is inside nor at the summit, one minute after the end: trials closed, heart back, summit cold, chests refilled (leftovers kept if
    there is room). **Never an option (the team)**: a finished temple would block the next players; alone in a world it never happens. Left unfinished for 30 min by players who are all offline: also given to the next one.
  - **The village forge never goes out again**: event `VILLAGE`, read by `Temple.isForgeLit` (town, invasions). `FORGE` and `SUMMIT` belong to the current round. After a renewal, lighting the summit is enough to finish (`isFinished`).
  - Compass (`Temple.goal`): per player, the temple until they have done it, except for whoever already had both a glider and a grapple.
  - No clock nor worker, unlike `DungeonRenewal`: the decor follows the events chunk by chunk, the chests are refilled when their chunk is there. `/rift temple renew` (level 2) does it at once; `reset` also puts out the forge and resets the town.
- **Living town, first batch (30 December 2026, asked by the team, plan, mock-ups and interior of the airship approved by the team; tried on the server and with a real client in the cloud, not played by the team yet; network
  protocol 28, so the same jar for everyone)**: the town comes back to life with residents, the crew of the Albatros scattered by the Creature. Plan: https://claude.ai/artifact/LVvraf1pnjFLJqv4yfnUw3
  - Package `dimension/town`. `Town` (rules, one second at a time), `TownData` (SavedData), `TownPlan` (reads `data/therift/village/town.json` and `levels/*.bin.gz`), `Builder` (places block by block), `Residents` and `Resident`
    (day, meals, beds, defence), `Roster` (who arrives and when), `Route` (long paths), `TownDesk` (town table, placed by the game), `Talk`. Screen `client/menu/TownScreen`, dialogue `client/TalkOverlay`.
  - Starts after the forge is relit. Batch 1: logging site, inn, gardens, ruin then levels 1 and 2. Five resources, morale, rights over the reserve, paid requests, journal. No attack before the gardens open.
  - **The Albatros repairs itself in three stages** (`Town.airship`), never a paid construction (the team's choice). It keeps respawn, forge, waking stone, trunk and chests. Town table and Varga in the council room.
  - **The residents hold, they do not win**: a defender never takes away the last 30 percent of an invader's health (`Resident.SPARED`). Without an active player, the attack is lost. A wounded resident rests, nobody dies.
  - A player's block is never replaced: the construction stops and shows it; in the airship, the cell is left. `Builder.soil`: soil that turns green or gets packed is not an obstacle. A chest of the ruin stays as long as it is full.
  - Drawings of the levels: `tools/village/niveaux.js` and `niveaux/*.js` (`node`), without touching the island's tiles: no `/rift temple build` to run again. After a `build`, `Town.again` puts the town back. **Touch-up of the island under a rebuilt
    quarter or the airship: run `niveaux.js` again.** Texts and names of `town.json`: `tools/make_town.py`. Images of the screen: `blockbench/town/vues.js` then `images.py`. Residents: `blockbench/creatures/resident.bbmodel`.
  - New quarter or level = its drawing in `niveaux/`, its numbers, its texts, its images, and an advancement.
  - **The team's first feedback (31 December 2026; seen with a real client in the cloud, already repaired world and town reset, not yet by the team; network protocol 29, so the same jar for everyone)**:
    - Quarter still in ruins and neither attacked nor taken = silent (`District.Status.isSilent`): no name, boundary, posts or sign when walking through it. **The waking stones' map no longer shows any quarter** (replaces what
      is said above): they are seen on the council table and in the town's screen.
    - Council table: 15 cells (`TownTable`, one cell is the `TownDesk` with `council=true`), and on it the town in relief (`client/TownTableRenderer`), which shows what is rebuilt. The quarter you aim at lights up, a click opens it. Relief:
      `node tools/village/relief.js`, **to run again after any touch-up of the town or of a level**. One wall of the room stays free for the exploration map, which will come with the port (asked by the team).
    - Staircase of the hold in line with the door, a single wood per wall, real banners: no wool nor planks mixed at random, even to look damaged (the team). **After a touch-up of the airship**: keep the old
      `airship_1..3.bin.gz`, run `niveaux.js`, then `correctif.js <old ones>` and raise `TownData.PLAN`: already repaired worlds correct themselves.
    - A message of `NoticeOverlay` waits for the end of a cutscene. Portraits of the residents at their real place on the map (`TownPayload.Person.at`, matrix `world` of `town_view.json`, to redo if the camera of `vues.js` changes).
      The compass leads to the table as long as the player has never opened it (`Town.invitation`).
    - `/rift temple reset` also resets the town and the invasions. `/rift temple build` keeps the town.
  - **Warehouse, new quarter (31 December 2026, asked by the team, images accepted by the team; checked on the server on a new world and an already explored world, and seen with a real client in the cloud, not yet by the team; network
    protocol 30, so the same jar for everyone; already explored world: `/rift temple build` to run again)**: `warehouse`, to the south-west between the inn and the quarry, service `store` (`warehouse_ledger`, placed only once rebuilt).
    - A single reserve for the whole town (`TownData`): the council table pays with it, the warehouse sets its room (`Level.store`: 150 in ruins, 400, 999). A surplus already earned is never cut. Withdrawing (8 or 64) is only
      possible at the ledger, by whoever has the right to spend, and not while the quarter is taken; depositing also works at the table. A block put into the reserve comes back in a single form per resource (`Town.good`).
    - `town/Stock`: the piles (`town_stock`, `stock` of `town.json`) go up and down with the real reserve, one block at a time; unbreakable, a click opens the reserve. They do not count as players' blocks.
    - Drawings `tools/village/entrepot.js`, levels in `niveaux/quartiers.js`. In `carte.js`, `DERNIER`: the last quarter added gives way, the outline of the others does not move; to be reused for any new quarter.
    - Cold forge although the town had started (temple reset, by the command or by the test hub): `Town.tick` also resets the town and the invasions.
    - Relief of the table extended to the whole table (asked by the team): `relief.js` takes the terrain around the town and draws a sea of clouds where the island ends. `X0`, `W` and `GROUND` of `TownTableRenderer` go with `O` and `S` of `relief.js`.
  - **Life of the residents and courier (31 December 2026, the team's feedback in game; tried on the server on a new world and seen with a real client in the cloud, not yet by the team; network protocol 31, so the same jar for everyone; no
    `/rift temple build`)**:
    - Pace: about 4 blocks/s at work, 3 when strolling, 5.5 when fleeing (`Resident.PACE`, `STROLL`, `HASTE`). `Route`: the street costs 1, grass 2.4, a field 7; corners then cut (`straighten`) without leaving the street.
      **A resident never teleports less than 40 blocks from a player** (`stranded`): they wait and search again.
    - `Town.bed`: bed of their quarter, otherwise bunks of the refuge and cabins (`places` of `paliers.js`), otherwise lying on the ground. No more sitting gesture without a seat: the body sank into the ground.
      Without an inn, each eats near their work; only Varga and the leaders without a quarter wait around the table.
    - Felling posts: only isolated stumps and real trees, searched by `niveaux.js`, never a building.
    - **Quarter that the town can raise again, still in ruins = no service** (`Town.isShut`, the team's choice); those nobody can rebuild yet keep theirs.
    - **Harvests to bring back** (asked by the team): wood and food stay in their quarter (`TownData.piles`, 64 then 160 of each, work lost beyond that), in piles of `town_stock` at the place `pile` of `town.json`, searched by
      `niveaux.js`, marked by `ServiceSigns`. A click puts them in the bag, then you deposit them at the table or the warehouse. New quarter that produces = add it there.
    - `Courier`, job of the Albatros (one, two at the second stage): Idris Vale arrives after Mira, goes to the biggest pile (8 at least), carries 32 at most to the warehouse, or to the table while it is in ruins.
    - A master builder takes their post as soon as their quarter opens. Town map widened (`vues.js`, `images.py`): the warehouse was cut off by the edge and hidden by the frieze.
  - **Town and airship redrawn (1 January 2027, asked by the team, drawings approved by the team on images; checked on the server on a new world and an already explored world, and seen with a real client in the cloud, not played by
    The team yet; 74 new blocks, so the same jar for everyone; already explored world: `/rift temple build` to run again)**, replaces what contradicts it above (levels 1 and 2, three stages of the Albatros, cabins, fields outside the gardens):
    - **Only two states, ruined and repaired** (the team's choice), for the 11 quarters and the airship. Costs and durations in `tools/village/niveaux.js` (written into `town.json`); anything above 150 first needs the warehouse. The Albatros repairs itself
      for free once the logging site, the inn and the gardens are redone. Ruined quarter = no service. Advancement `town_rebuilt`: everything repaired.
    - **The team's rules for the town**: only the mod's blocks; look of something built by castaways, never too new; fields in the gardens quarter only; original envelope kept, nose repaired in purple and cream canvas.
    - The chapel is the healing centre: the wounded rest there (beds `places`).
    - Drawings in `tools/village/refonte/`: `ruine.bin.gz` (placed at the end of `make_island.js`), `repare.bin.gz` (cut up by quarter by `niveaux.js`), `places.json`; read by `refonte.js`. The grids and scripts that made them
      are in `/mnt/project-files/ville-fable/sources`. After a touch-up: `make_island.js` and `temple_update.js` if the ruin changes, then `niveaux.js`, `relief.js`, `make_waking_chart.js`, `vues.js` and `images.py`.
    - Earlier world: what was repaired according to the old drawings (`TownData.Site.old`, files `<id>_0.bin.gz`, written by `anciens.js`) goes back once to today's ruin, then rebuilds itself for free (`Site.back`:
      an occupied cell is left). **Next touch-up of a drawing: keep the old ones the same way and raise `TownData.PLAN`.**
    - **Pitfall**: `Builder.again` compares the blocks, not their states, and also replaces blocks with an empty block entity, otherwise bunks of the ruin remained in the repaired town.
    - **Nothing floats (1 January 2027, asked by the team: canvas next to ropes, hung cabins; checked on the server on a world that already had this town, repaired and ruined, and seen with a real client in the cloud, not by the team
      yet; already explored world: `/rift temple build` to run again)**: canopies are stitched into one piece (a slope of slabs must not leave a half-block gap), each hung cabin has a rope at every corner up to the
      structure, no rope ends in the void. `sources/jeu/attache.js` repairs a grid, `vole.js` lists what touches nothing (real block shapes): **run both after any touch-up of the drawings**. Only lanterns, laundry and pennants may hang.
      `anciens.js` takes several old versions (`<tiles> <levels>` pairs); those of 91ecb1e are kept in `sources/jeu/v15`. `PLAN` is 3.
    - Checked: the 11 quarters to the end and compared block by block with the drawing, night, quarter taken then given back, reset; 3 ms per tick. Not checked: several real players, sounds, balance of the prices.
  - **The town is an end-game quest (January 1st, 2027, the team's decision; challenges, hidden rooms and resets tried on a server with fake players and seen with a real client in the cloud, not yet by them; no protocol change, but new items, so
    the same jar for everyone; no `/rift temple build`)**, replaces what contradicts it above ("starts once the forge is lit", who arrives and when):
    - **Closed by default**: no residents, no works, no attacks, in old worlds too (their town is kept and sleeps). `/rift town open` turns everything on at once, without the quest, `/rift town close` puts it back to sleep (level 2, also for the
      hub's button); once Varga is free the town stays awake, only `/rift town reset` puts it back to sleep. The airship follows its three quarters even while the town sleeps
      (`Town.tier`). `/rift town level all 1` rebuilds the whole town for free, `all 0` puts it back in ruins, town open or closed. `/rift town free abyss` (debug) starts the quest as the end of the abyss dungeon will.
    - **Switching off (1 January 2027, asked by the team for multiplayer servers)**: `town.enabled = false` in `therift-dimension-server.toml`, read live (`Town.isOn`): the village goes back to ruins and stays so, even after
      the abyss; no residents, services, quest nor invasions, and `Captives.isFree` answers true, so every cell is empty. Nothing is erased: switched back on, the town rebuilds what it had.
    - `town/Captives` is the only way to hold or free someone: `hold` every second while the prisoner is locked up, `release` in front of the players, `isFree`. Varga, Holt and Mira are held in the abyss dungeon, whose prison belongs to that dungeon.
      The others, `Roster.CAPTIVES`: Ferren (reefs) and Reed (forest) in hidden rooms, Vale (temple), Winter (village), Sorel (sky), Lowe (crystals, once that dungeon has its second boss). Everyone else comes alone when there is a bed and food.
    - `HiddenRooms`: behind the hall of the second boss of each dungeon, built by the game when someone studies the right wall through the captain's spyglass (Varga gives it, `SpyglassItem`), so explored worlds have them without a rebuild. Boss already beaten:
      nothing to fight again. **A new dungeon adds a `Vault` there and a goal in `Guide.captive`.** Checked on 23 dungeon plans, every orientation: no room is cut.
    - Three challenges, never explained in words: `temple/HearthFlame` (carry the flame of the great hearth to the summit on foot; running eats it, outdoors gusts do too unless you crouch), `Invasion` with `Attack.ally` (reefs and forest together,
      `/rift invasion start both <quarter>`), `SkyCage` (stepping islets, then a cage hung under an islet; searched once per world off the server thread). During the quest, all three captive biomes attack.
    - The five advancements of the quest hide the whole branch of the town and the invasions until Varga is free. Spyglass: source `blockbench/items/captain_spyglass`, export `tools/make_spyglass.py`; held to the eye by `mixin/PlayerItemInHandLayerMixin`.
    - Measured: a walk from the hearth to the summit, crouching in every gust, arrives with about a third of the flame left; running or standing in the gusts puts it out (computed). Not checked: several real players, sounds, difficulty for a real player.
  - Debug: `/rift town status|hurry <s>|give <resource> <n>|start <quarter>|reset|rights …`. `/rift invasion reset` also resets the town (the test hub already calls it).
  - Checked: arrivals, constructions, nights in the beds, restart, attack lost then quarter given back, hunt, paid request, reset (ruin given back), update of the island; 2 to 7 ms per tick. Not checked: several real players,
    balance of the costs over a real game, sounds (provisional). The expeditions of the port remain.
- **Settings screen (1 January 2027, asked by the team; approved by the team on images, seen with a real client in the cloud; client only, protocol unchanged)**: `client/menu/SettingsScreen` shows every option of the mod, client and
  server files alike. Opened by the gear of the title screen and of the pause menu, and by "Config" in the mod list (`RiftMenu`). Servers keep their plain files.
  - `client/menu/Settings` reads the options from the config specs themselves, so nothing is listed by hand. No world open: the files are read and written directly; own world: applied live; on a server: the server's
    values, read only. Only "My screen" (`therift-client.toml`) can always be changed.
  - **New option = its declaration in the config class, with an English comment, then its line in `tools/make_settings.py`** (name, help and unit, FR and EN; the script lists what is missing). It then appears by
    itself. New section = also its page in `SettingsScreen.PAGES`, otherwise it goes to "Server". An option that reads the config only at startup must say so in its help.
  - Icon: `blockbench/menu/settings_button.bbmodel`, exported by the same script.
  - **Pitfall**: in the texts, a percent sign is written `%%`.
  - Not checked: guests of a game opened to LAN, who keep the values received when joining.
- Server config: `config/therift-server.toml` (the old `riftnavigator-server.toml` is no longer read). Dev property
  `therift.testCommands`.

## Milestones

1. ✅ Jump prototype, **finished** (6 December 2026). Server gate: 20/20 jumps Overworld ↔ Nether, 7 ms on
   average. Approved in game by the team with the README's protocol: seated, standing on the deck, Nether and back,
   20/20 jumps, save. Two bugs found in game and fixed (seat of the plot moved, standing player left
   behind; see Architecture).
   Test ship: `src/dev/resources/data/sable/schematics/therift_test_ship.nbt` (dev resources, outside the jar since milestone 5f), generated by
   `tools/make_test_ship.py`, to spawn with
   `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`. Redone on 7 December 2026 (asked
   by the team, a ship for normal use): 11 x 9 x 22, bow to the north, tapered hull in levitite, emitter at the bow,
   mast and sail, hold, glazed bridge (console facing south, pilot's seat behind, 4 seats), engine room
   (creative motor -> shaft -> generator, 12 full cells in the block's NBT).
   Removed from the published jar at milestone 5f (source set `dev`).
2. ✅ **Finished, approved in game by the team on 7 December 2026** (2a, 2b, 2c, scan, alert, radar). Single commit for milestone 2
   (with 3a and the interfaces) when the team asks for it, including the files of the models thread. Split: (a) network of anchors; (b) cost (ore, cells, CU); (c) rotation and flywheel.
   - **2a finished**: checked on the test server then **approved in game by the team** on 6 December 2026 (placing an anchor
     and jumping to it without a problem; README's protocol, 16 steps). Server: Overworld jump of 599 blocks in 6 ms, jump to a T2 anchor in the Nether in 55 ms (Y 120 ceiling
     respected), refusals checked (unknown code, 60 s cooldown, T1 from another dimension, blocked space), cooldown
     kept after a jump between dimensions, registry kept after a restart. Screens not tested outside the game.
   - Simplifications of 2a (plan updated): the key is engraved by right-clicking the anchor and learned by right-clicking
     the generator (no slot); the radar is a list; no ghost scan, arrival alert,
     key copy nor recipe yet; velocity not applied again after the jump.
   - **2b written and checked on the server** (6 December 2026), to be approved in game (README, 12 steps): `rift_ore` (End
     stone, worldgen `data/therift/worldgen` + biome modifier `#minecraft:is_end`, outer islands only, biome `the_end` excluded (asked by the team, 23 December 2026), ~15-30 blocks per chunk,
     iron pickaxe), `raw_rift`, `rift_cell` (data component `cell_charge`, 8 CU). Generator: 12 slots
     (`ItemStackHandler`, item capability for hoppers), the screen became a **menu** (`GeneratorMenu`,
     `AbstractContainerScreen`) + the view by packet. Cost `jump/JumpCost`: C = ⌈(4 + D/250)(1 + N/1000)k_dim⌉ (ceiling and long trips: see "Long jumps") rounded up to the next multiple of 8 (always whole cells, asked by the team on 7 December 2026), N counted
     by palette over the plot's sections. The cells are emptied **before** the jump (they travel with the
     ship) and restored if the jump fails. Server: 599 blocks = 7 CU, cell emptied, 2nd jump refused.
   - **2c written and checked on the server** (6 December 2026), to be approved in game (README, 12 steps): kinetic generator,
     flywheel bearing + masses, `RiftConfig`, `/rift charge`. Server: filling of a bearing (15 masses, 15,360 SU),
     giving back on a redstone block (16 rpm, last speed); ship without an engine charged by 19 masses
     (145 kSU·s in 9 s at 64 rpm, bearing drained of 145 kSU·s, jump of 598 blocks); pause when overstressed (4 masses), resumes
     after adding masses, interrupted by removing the emitter (cells intact); charge with the creative motor resumed
     after a server restart. Screen and goggles not tested outside the game. Careful when testing: removing blocks from a
     ship can split it into two Sable sub-levels (`@n` then means the nearest piece).
   - **End of milestone 2 written** (6 December 2026), to be approved in game (README, 12 steps):
     - scan (`AnchorBlockItem`: crouch + right click; `anchor/AnchorScan` → `AnchorScanPayload` →
       `client/AnchorScanClient`, outline through `RenderLevelStageEvent` and indicators through a HUD layer, 10 s).
       Checked volume: side of the tier's portal (15 / 41) x 32 high, centred at anchor + 100 (or less under a ceiling);
     - arrival alert (`jump/ArrivalAlert`, called at the start of the charge, every second by `checkCharge`, then
       by `RiftCrossing.tick` while the departure rift is open; `end` at the jump): announcing crack at the arrival
       point (`RiftEntity` in `PREVIEW` mode, lengthens with the charge, closes by itself without news for 2.5 s),
       particles sent from afar (`sendParticles(player, ..., true, ...)`: without `force` they only go
       32 blocks, hence a barely visible first version), rings, siren + bell at 96 blocks, announcements shared by departure and
       arrival through `jump/RiftHud` (subtitle in the middle of the screen, empty title, at key moments: start, last 5
       seconds, rift crossable / imminent, jump successful; action bar otherwise; asked by the team), action bar;
     - radar in `ConsoleScreen` (north up, heading = opposite of the console's face turned by the ship, sent
       in `ConsoleViewPayload.heading`; `Entry.local/dx/dz`), list on the right, dots of the other dimensions.
     Checked on the server: charge + alert + jump of 577 blocks without error. Scan, radar and alert not seen outside the game.
3. ✅ **Finished, approved in game by the team on 7 December 2026** (3a and end of milestone 3, new test ship, cost in
   whole cells). Visible rifts (entities), passengers (death if not seated in a Create seat), dimensions, saves.
   - **3a approved in game by the team on 7 December 2026** (asked by the team: effects in the spirit of Create Expeditions,
     without copying; README, 9 steps):
     - `rift/RiftEntity` (not saved, synchronized data: width, height, colour, normal, closing tick;
       server registry of departure rifts per ship), `rift/RiftShape` (pointed spindle, pixel mask with edge),
       `rift/RiftEffects` (client particles), `client/RiftRenderer` + `RiftRenderTypes` (POSITION_COLOR without light,
       second pass in `VeilRenderSystem.BLOOM_SHARD`; Veil as `compileOnly` from maven.blamejared.com, provided at
       runtime by Sable);
     - crossing: `completeCharge` → `JumpService.openDeparture` (rift 4 blocks in front of the ship's box, in the
       direction of the emitter turned by the ship, size = cross-section + margin, capped by the tier);
       `rift/RiftCrossing` detects the plane being touched (corners of the box on either side) then `jump(..., normal)` on the next
       tick; arrival rift centred on the opening point;
     - momentum kept: `SableShipWarpService` records the linear velocity and gives it back 1 tick later
       (`DeferredRiderMoves.later`), also after a change of dimension; the rotation is **not** given back;
     - levelling (`warp/ShipStabilizer`, bug seen in game: the platform came out on its edge): angular velocity
       driven towards the level orientation that keeps the heading (gain 5 /s, 1.5 rad/s at most), during the suction and
       100 ticks after the exit. Server: 48.8° brought back to 0 in 3 s; ship turned over at 114° levelled by
       the suction, arrived at 0.9°. Debug: `/rift push <ship> <speed> <rotation>`, `/rift level`,
       `/rift velocity` (shows rotation and tilt);
     - straight beam: `RiftEmitterBlockEntity.setBeam` (mode, progress, colour, length up to the rift's plane
       computed by `Sable.HELPER.projectOutOfSubLevel`; turns off on the client without news for 2.5 s),
       `client/EmitterBeamRenderer` (also draws the crystal, additional model `block/rift_emitter_crystal`
       registered in `RiftClient`, oriented like the blockstate that points to `rift_emitter_frame`; it turns
       around the front axis, from 3 to 36 °/tick depending on the charge, at full light, angle kept in the block entity); countdown on board in `JumpService.chargeEffects`;
     - forming (after the Create Expeditions video sent by the team): `RiftEntity.FORMING_TICKS` = 80 (synchronized
       data `OPEN_ANIM`, 20 for an arrival rift), rendered in three stages (snaking crack, outline moving
       apart, filling + flash), luminous trails computed in `RiftRenderer.streaks`; crossable at
       mid-forming (`isCrossable`), crossing earlier triggers nothing;
     - suction (the team wanted the ship to move forward by itself): `RiftCrossing.pull`, every tick as soon as the rift is
       crossable, velocity along the normal raised within 1 s up to `rifts.pullSpeed` (10 blocks/s), recentring in
       the plane (4 blocks/s at most), rotation damped; checked on the server (jump of 1,552 blocks without a push);
     - The team's idea to study later: seeing the arrival through the rift (optional Immersive Portals compat,
       community NeoForge 1.21.1 ports; compatibility with Sable's rendering unknown);
     - size (`RiftCrossing.size`, enlarged at the team's request): width (cross-section + 4) x 1.25; height
       max((cross-section + 4) x 1.8; 0.9 x width; 10); x `rifts.sizeScale`; caps side of the tier / 1.6 x that side;
     - config `rifts`: `openSeconds`, `defaultColor`, `dimensionColors`, `sizeScale`; debug commands `/rift push`, `/rift velocity`.
     Pitfall: Sable's drag quickly stops a ship pushed only once; when testing, push several times.
   - **End of milestone 3 checked on the server then approved in game by the team on 7 December 2026** (README, 9 steps):
     passengers (death outside a seat, warnings, lone travellers), End guarded by the dragon, loading ticket,
     snapshots, `RiftJumpEvent` (see Architecture). Server: jump of 599 blocks in 27 ms with a snapshot created then
     deleted; standing zombie and sheep killed, items in front of the departure (sheep alive with `lethalRift = false`); End
     anchor at 500 blocks refused, at 1,500 accepted; ship deleted then restored by `/rift snapshot restore` (console
     and cells intact, it jumps again); diamonds thrown into the rift came out above the anchor in the End.
     Not seen outside the game: alarm, banners. Change to the plan: no automatic restoration at startup (duplicate).
   - **Create-style interfaces (asked by the team, 6 December 2026), approved in game by the team on 7 December 2026**:
     `client/CreateStyle` (flat areas in Create's palette, no texture copied: window, rails, fields, recesses,
     bar, slots, 3D preview). `ConsoleScreen` and `GeneratorScreen` extend `AbstractSimiContainerScreen`
     (Create's inventory through `renderPlayerInventory`, `GeneratorMenu.WINDOW_H` = 86); `AnchorScreen` extends
     `net.createmod.catnip.gui.AbstractSimiScreen` (`renderWindow`, tooltips of catnip's `AbstractSimiWidget`
     in `renderWindowForeground`), height as `ScrollInput`, access as `SelectionScrollInput`. Flywheel added as
     `compileOnly` (required by `GuiGameElement`). Console, generator and anchor must
     look like Create's screens. Content of the console approved by the team (mock-up: ship as an arrow in the centre,
     cardinal points, numbered distance circles, names of the anchors, line to the target, card with distance / relative
     direction / cost / state, legend). Readings made in Create's jar (decompiled with Vineflower):
     palette of `display_link.png`: outline #000000; brass strip #ffeb8c (highlight) / #e4b763 / #592424 (shadow);
     title on the brass colour 0x592424; panel #575757 with bevel #6f6f6f / #393939; side rails in chequerboard
     #492f17 / #3a2411; fields #373737 (shadow) / #8b8b8b / #a3a3a3 / #ffffff (highlight); light foot #ffffff / #c6c6c6 /
     #555555; dark area #353434. Widgets to reuse: `AbstractSimiContainerScreen` (tooltips of Create
     widgets), `IconButton` + `AllIcons` (I_CONFIRM, I_TRASH, I_STOP, I_CONFIG_PREV/NEXT; `.withCallback`, `.green`,
     `.setToolTip`), `ScrollInput` / `SelectionScrollInput` + `Label` (height and access of the anchor, mouse wheel),
     `renderPlayerInventory` (`AllGuiTextures.PLAYER_INVENTORY`, 176 x 108, first slot at +8, +18), 3D preview of the
     block to the right of the window (`GuiGameElement.of(state)`, translate + scale 40, rotateX -22, rotateY 63, like
     `AbstractStationScreen`).
4. ✅ **Finished** (8 December 2026, approved in game by the team). Split approved by the team: 4a economy, 4b mothership
   anchor, 4c connector anchor, 4d animations, Ponder, translations. Plan updated (4a to 4c).
   - **4a checked on the server**: `rift_dust`, `rift_core`, `rift_cell_reinforced` (32 CU, `RiftCellItem.REINFORCED_CAPACITY`),
     items `incomplete_*` (`SequencedAssemblyItem`), Create recipes in `data/therift/recipe` (crushing,
     heated mixing, sequenced assemblies, mechanical crafting) and `AnchorKeyCopyRecipe` (1 engraved key + N blank =
     N copies, the original stays). The team's simplifications: the reinforced cell comes out of the sequenced assembly without superheated
     mixing; the charger (`CellChargerBlock` `HorizontalAxisKineticBlock`, `CellChargerBlockEntity`, renderer
     `client/CellChargerRenderer`) adds 1 CU at a time: 1 dust = 4 CU, 1.25 s per CU at 128 rpm, 8 SU per rpm
     (config `charger`). Automation through `automation()`: cells and dust go in, only
     full cells come out. Beyond the range: `CELL_SLOTS x REINFORCED_CAPACITY`.
   - **4b checked on the server**: `mothership_anchor` (tier 3 of `DimensionalAnchorBlock`, placed only on a
     ship). `AnchorRecord`: mobile dimension and position, `mothership` (UUID of the sub-level), `mobile`, `blockPos`,
     transient `lastSeen` / `topY`. `anchor/MobileAnchors.track` every 10 ticks from the block entity.
     `AnchorRules`: arrival at least 30 blocks above the top of the mothership's box, "not found" after
     100 ticks without news (the record stays, Forget button), refused towards its own anchor. `AnchorHolder`: interface
     shared by the anchor block entities. `AnchorProtection.onBreak` removes the record of mothership and connector anchors.
   - **4c checked on the server, redone on 7 December 2026** (asked by the team after a try in game: no redstone, no
     gap): `content/RiftConnectorBlock` / `RiftConnectorBlockEntity` ("rift connector", FACING + `docked`),
     a block of our own, **no dependency on Simulated any more** (task `extractSimulated` removed from build.gradle).
     Automatic docking when two front faces meet (within the docking gap, < 25°): fixed Sable link
     (`FixedConstraintConfiguration(faceA, faceB, qA⁻¹·qB corrected for opposite faces)`, `pipeline.addConstraint`,
     contacts off) created by the "leader", recreated if invalid (loading, change of dimension); both
     sides keep the partner (UUID of the sub-level or world + position); `sable$getConnectionDependencies`
     declares it. Undocking: right click, wrench, broken block, or `ConnectorDocking.release` at the start of a jump (the
     connectors of the leaving ship; ships docked to its connector anchors leave with it); afterwards you
     must move 1.5 blocks away before hooking on again. `ConnectorAnchorBlock/BlockEntity` extend the connector
     (no anchor-to-anchor docking, registered again on the first tick). `jump/ConnectorDocking`: jump connector = a
     rift connector of the ship, faces one block apart (see the change of 8 December below), `lockLater` → `dockTo`.
     **`warp/ShipGroup`** replaces `SubLevelWarper.getSubLevelGroup` everywhere (bug seen on the server when the connectors were
     touching: the docked daughter carried the mother off when leaving, because the boxes touched): a ship that has its own console
     is only carried along by a connection dependency. Server (7 December, connectors touching at the time): docking (faces at 0.001 block), link held while
     pushing the mother, mother jumping with the daughter (centres 12.79 → 12.85), daughter leaving alone (mother still),
     docking again. Cost: ships docked to the connector anchors of the jumping ship
     count in its blocks (`ShipGroup.carried`, `JumpService.countBlocks`; the team's decision; server: 883 + 213 = 1,096 blocks).
     Docking test ships: `therift_daughter_ship` (7 x 7 x 13, rift connector at the stern) and
     `therift_mothership` (13 x 9 x 29, mothership anchor, one connector anchor per side, T2 emitter,
     reinforced cells), generated by `tools/make_ships.py` (in `src/dev/resources`, outside the jar). JEI 19.27.0.340 (maven.blamejared.com,
     asked by the team; compat at milestone 5).
     Change of 8 December 2026 (the team): the effect of the extending connector is kept. Two docked connectors are
     one block apart (`RiftConnectorBlockEntity.GAP`). The Sable link joins the ends of the arms (`localTip`, half a
     block in front of the face), and `ConnectorDocking.DOCK_DISTANCE` is 2. The arm (`block/rift_connector_arm`, shared
     by both blocks) is rendered by `client/ConnectorArmRenderer`, which extends it by 8 px in 10 ticks according to the docked state,
     synchronized to the client. Fleet (`jump/Fleet`): the console has a "Fleet and docking" tab that shows what the
     ship is docked to, its mothership and its daughter ships. On the mother, you can link a ship docked to one
     of its connector anchors (stored in the mother's console: `daughters`, and in the daughter's: `mother`),
     unlink it or recall it. The recall starts the daughter's charge towards a free connector anchor of the mother; it is
     the daughter that pays, with its own cells (the team's choice), and it must be loaded. Departure rift: Dimensional
     Sable took the nearby entities along, including the crossed rift, into the subspace. `SableShipWarpService` moves
     them 4096 blocks away in Y during the jump between dimensions. Server test of 8 December: gap between faces
     1.000 block, and the docked daughter follows the mother (1,096 blocks counted).
     Fixes of 8 December after a try in game (checked on the server): the link keeps the relative orientation
     set at the first docking (`relative`, saved), rounded to the quarter turn (`snapToGrid`); otherwise the daughter
     came out tilted after each change of world. **Animated approach**: towards a connector anchor, the ship
     comes out at `APPROACH_DISTANCE` (6 blocks) from its place if the corridor is free (`Placement.canApproach`), moves at
     2 blocks/s (`ConnectorDocking.arrive` / `approach`) and docks on arriving; otherwise (or after 10 s) it is placed
     docked. Arrival rift behind it (`Placement.riftCenter`, turned towards the anchor). Wider catch: 1.5 blocks and
     35° (search around the expected point), rearmed at 2.5 blocks, and right click on a free connector =
     immediate docking (`dockNow`). Heading locked after the exit (`ShipStabilizer.hold(..., heading)`, heading of the
     departure): a docked daughter ship turned the whole by 1.4° per jump, 0.1° is left. Vertical rotation
     cut off during the suction (`RiftCrossing.pull`). Announcing crack (`ArrivalAlert.preview`) only for a
     direct jump: through the subspace, the arrival rift only opens at the exit.
   - **4d done**: Ponder (`client/ponder/RiftPonderPlugin`, `RiftPonderScenes`, registered in
     `RiftClient.clientSetup` by `PonderIndex.addPlugin`): 6 scenes (generator + emitter + console, anchors + key,
     charger, flywheel, connector anchor, mothership anchor), category `therift:rift_navigation`. Structures
     `assets/therift/ponder/*.nbt` generated by `tools/make_ponder.js` (`node tools/make_ponder.js`, no Python on the machine). Texts in the language files
     (`therift.ponder.<scene>.header` / `.text_N`, numbered in the order of the calls to `text(...)`), FR and EN.
     Animations: the blockstate of the generator and the bearing draws the frame (`*_static`, `rift_generator_static_charging`),
     `client/KineticRotorRenderer` (BER) draws the rotor (`*_rotor`, Y axis, pivot at the centre, cut out by the models
     thread) turned on the block's axis at Create's angle (`KineticBlockEntityRenderer.getAngleForBe`); rotor
     `rift_generator_rotor_charging` during the charge. The items keep the full models.
5. Compat CC: Tweaked, Jade, JEI, Display Link, area protections; publication. **Finished, approved in game by the team on 9 December 2026** (version 0.5.0-beta, committed and pushed on `claude/project-thread-xjlrng`).
   - (b) **Jade** written (`compat/jade`, to be seen in game by the team). **JEI** written on 8 December 2026 (`compat/jei`, to be seen
     in game): API `jei-1.21.1-common-api` / `-neoforge-api` as `compileOnly`, full jar as `localRuntime`, `jei`
     optional AFTER in `neoforge.mods.toml`. `RiftJeiPlugin` (`@JeiPlugin`, the only class that touches JEI along with the
     category): category `therift:cell_charging` (`CellChargingCategory` / `CellChargingRecipe`, empty cell +
     dust -> full, CU, duration and stress at 128 rpm read from the `charger` config, default values if it
     is not loaded; catalyst: the charger), key copy example added to `RecipeTypes.CRAFTING` (shapeless
     display recipe, the real one is special and JEI ignores it), information pages `jei.therift.info.*`
     (FR/EN) for anchors, connector, key, cells, generator, console, emitters, flywheel, ore, dust,
     charger, and `incomplete_*` items removed from the list (`onRuntimeAvailable`). Create and crafting table recipes
     are already shown by JEI and Create. Server checked with and without JEI.
   - (c) **CC: Tweaked** written on 8 December 2026 (`compat/computercraft`, player doc `docs/computercraft.md`, to be tested
     in game). CC: Tweaked **1.120.2** (maven.squiddev.cc; for 1.21.1 the `-forge` artifacts are the NeoForge ones;
     1.121+ requires NeoForge 21.1.265): `core-api`, `common-api`, `forge-api` as `compileOnly`, full jar as
     `localRuntime`, `computercraft` optional AFTER. `TheRift` calls `RiftComputerCraft.init(modBus)` only
     if `ModList.isLoaded("computercraft")`. Capability `PeripheralCapability` on the block entities console
     (`rift_console`), generator (`rift_generator`), T1/T2/mothership and connector anchors (`rift_anchor`, read only),
     bearing (`flywheel_bearing`). All methods `mainThread = true`. `jump()` = `JumpService.startCharge(server,
     console, anchor, null, feedback)` (same path as the button); `inspect`/`canJump` = `JumpService.preview`
     (new: `validate` with the space, without starting anything). Reasons returned without the "jump.failed" wrapper, with the
     translation key (`reasonKey`). Event `rift_jump` (`RiftJumpEvent` -> ship found again by its Sable id ->
     console -> attached computers, indexed by `console.shipId()`). Server: computer `startup.lua` placed against
     console, generator, anchor and bearing through RCON, all the methods answer; server checked without CC. Not tested:
     real jump launched by Lua, `rift_jump`.
   - (d) **Display Link** written on 8 December 2026 (`compat/create`, to be seen in game): `RiftDisplaySources`
     (`DeferredRegister` on `CreateRegistries.DISPLAY_SOURCE`, attached by `DisplaySource.BY_BLOCK_ENTITY.add`
     in `FMLCommonSetupEvent.enqueueWork`, called from `TheRift`). Sources (keys
     `therift.display_source.<name>`, FR/EN): console `console_destination` (name (code) of the selected
     anchor), `console_status` (charge in %, "Ready: X blocks, Y CU" or reason of `JumpService.preview` without
     the wrapper), `console_anchors` (one line per learned anchor, sorted by distance, selection marked ">");
     generator `generator_charge` (`PercentOrProgressBarDisplaySource`, percentage / bar mode) and
     `generator_cells` (CU / capacity); T1/T2/mothership/connector anchors `anchor_code`; bearing `flywheel_energy` (modes
     energy kSU·s + %, percentage, bar). Server (RCON, signs as targets, `TargetOffset` and `Source.Id` set
     by `setblock`): the 7 sources fill their sign; console + links + signs assembled into a Sable ship
     without error (content in the plot not read back). The text is resolved on the server (language of the server on a dedicated
     server).
   - (e) **Protected areas** written on 8 December 2026 (`protection/ZoneProtection`, `compat/opac/OpacClaims`). A
     ship does not arrive where its owner (console `owner`) is not allowed to build; `startCharge`
     also checks the player who launches, if different. Arrival volume = ship's box centred on the arrival
     point (or `docking.boxCenter()` for a connector). Checks: (1) spawn protection
     (`server.isUnderSpawnProtection` on the point of the volume nearest to spawn, + world border); (2)
     simulated `BlockEvent.EntityPlaceEvent` (nothing is placed) by the real player if they are in this world, otherwise a
     `FakePlayer` with their identity, one position per chunk touched (256 chunks max, then sampling); refused if
     a mod cancels it (FTB Chunks, OPaC…); a mod's exception is logged and does not block; (3) OPaC
     (optional, `ModList.isLoaded`, `IChunkProtectionAPI.hasChunkAccess(uuid, dim, cx, cz)`). Ops (level 2+)
     pass if `protection.opsBypass`. Config `protection`: `respectClaims`, `checkSpawnProtection`, `opsBypass`
     (true by default). Plugged into `JumpService.validate` (with the space: button, CC/Display Link preview, jump,
     departure) and at the exit of the subspace (area claimed during the transit: arrival blocked, then back to the departure
     after 10 s). Reason `status.therift.zone_protected` (FR/EN), so visible on the console, CC (`reasonKey`),
     Display Link, and Jade: the console now shows the refusal towards the chosen anchor (`JumpProblems`, `preview`
     kept 1 s per console) instead of "Ready". Placing an anchor: goes through the normal `BlockItem`, so the protections
     (spawn, claims) already apply; but `setPlacedBy` creates the record before NeoForge cancels the placing: new
     listener `AnchorProtection.onPlaceCanceled` (priority LOWEST, receives cancelled events) which deletes the record (otherwise a ghost
     anchor for mothership / connector, whose `onRemove` keeps the record). Mobile anchors: placed in the Sable
     plot (claims do not see the real position), but the arrival on them is checked. OPaC 0.34.1
     (Modrinth `ZekDWLzZ`, `opac_modrinth`) as `compileOnly` + `localRuntime`, optional AFTER. Server (RCON,
     spawn-protection 16, `ops.json` with one op, consoles placed with `owner`): non-op to an anchor at spawn = refused,
     non-op to a claimed chunk (claim made by a test command in the copy only) = refused, op to the
     spawn = jump, non-op to a free area = jump, area claimed during the transit = sent back to the departure, cells
     returned. Not tested: FTB Chunks, placing of an anchor cancelled by a real player, Jade in game.
   - (f) **Preparing the publication** (8 December 2026; nothing published, nothing committed). Version: **0.5.0-beta**
     (the team's choice of 9 December 2026; 1.0.0 after the feedback of a public beta).
     - Test ships: `src/dev/resources/data/sable/schematics` (source set `dev`, added to the mod only for
       dev launches; `-Prift.includeTestShips` puts them back in the jar). `tools/make_ships.py` writes there,
       `tools/make_test_ship.py` writes there by default. The Ponder structures stay in `assets`.
     - Commands: `/rift anchors` and `/rift snapshot` level 2; `warp`, `jump`, `charge`, `push`, `level`,
       `velocity`, `test` require level 4 **and** `RiftConfig.testCommands()` = option `debug.testCommands`
       (false by default) or system property `therift.testCommands` (set by build.gradle in dev
       runs). The server config is in `run-server/config/therift-server.toml` (NeoForge 21.1: global
       config/, not the world's serverconfig).
     - `-Prift.prodLike`: runs with only the mandatory dependencies, without test ships or commands.
       Prod-like server checked: Create, Aeronautics/Simulated, Sable, Dimensional Sable, The Rift, startup
       without error, schematic not found, `/rift velocity` refused, accepted with `debug.testCommands = true`.
     - `neoforge.mods.toml`: long description in English, `displayURL`, `issueTrackerURL`, `credits`, Sable
       `[2.0.6,3.0.0)` (compiled against 2.0.6). Logo `therift_logo.png` (256 px, at the root of the resources, `logoFile`). OPaC: a `LinkageError` (API
       missing from an old version) turns the compat off instead of crashing.
     - `CHANGELOG.md` (English, milestones 1 to 5); README: English presentation (features, dependencies, compat,
       commands, licence) then the tests part in French.
     - Jar (`gradlew.bat build`): 666 KB, 625 entries, no schematic; `RiftTestRunner` stays (engine of
       `/rift test`, locked). Provenance: packages all `team.useless.therift`, no foreign licence
       header, no texture identical to those of Create, Sable, Dimensional Sable, Aeronautics/Simulated
       (MD5 comparison). The recipe of the rift connector uses `simulated:docking_connector` (provided by
       Aeronautics).
   - **The team's feedback in game (9 December 2026)**:
     - `noOcclusion()` added to the generator, the flywheel bearing and the flywheel mass: their models do not
       fill the cube, so the neighbours hid their faces (you could see through). The other blocks with a
       non-full model already had it. Targeting shapes: full cubes (KineticBlock) or explicit boxes, unchanged.
     - JEI: the "Block tags" tab (`minecraft:tag_recipes/block`) comes before `create:mechanical_crafting` and
       `create:sequenced_assembly` because JEI sorts by `config/jei/recipe-category-sort-order.ini` (minecraft before
       create). JEI's API does not let a plugin change this order: a setting on the player's side (reorder the
       file or `showTagRecipesEnabled = false`).
     - Ponder: generator, connector anchor and mothership anchor show small airships (hull in wooden
       stairs, railing, balloons in Aeronautics envelopes). Machines on the deck at y 3 (generator 2,3,5;
       console 3,3,3; emitter 3,3,0; mothership anchor 3,3,3). Generator: balloon shown at the moment of the jump.
   - **CurseForge page** (9 December 2026): publication **only on CurseForge** (the team's decision: not
     Modrinth, because of their rule on AI). Everything is in `docs/curseforge`: `PAGE.md` (fields, description,
     changelog, dependencies, list of captures to make), `logo.png` (400 px, see "Promotional visuals"),
     `screenshots/` (11 pictures from the trailer, proposed on 1 January 2027; those of the interfaces are to be taken at the end). Nothing sent online:
     no date, published when the mod is finished (the team, 1 January 2027), with the steps of part 5 of `PAGE.md`. Compatible mods: a plain list is enough.
6. **The Rift, dimension of the rift** (in progress; the team's decisions of 19 December 2026, plan: section "Jalon 6").
   Nine steps, in order, each approved before the next: 6a dimension, biomes, islands, sky, crash island and
   village; 6b shipwreck; 6c Rift Create, basic energy; 6d machines; 6e resources, trees, plants, passive
   creatures, recipes; 6f dungeons, hostiles, bosses; 6g return beacon; 6h protector and The Rift anchor; 6i Ponder,
   JEI, translations, advancements. The blocks, items and creature models are already made (see Architecture).
   **State on 24 December 2026** (tested by Claude; ✅ = approved by the team; details in "Parts 3, 4 and 5" below):

   | Step | Present | Missing |
   | --- | --- | --- |
   | 6a dimension | biomes, islands, sky, crash island, colony, music (on `main`) | approval in game |
   | 6b shipwreck ✅ (23 December 2026) | shipwreck of the ships, nailed wreck, expedition, rescue by the anchors; arrival on foot, respawn, inventory kept | return in survival (6f, 6g) |
   | 6c energy ✅ (23 December 2026) | repairable condenser, conduits, battery, energy in CU; everything needed is in The Rift | sounds to listen to in game |
   | 6d machines ✅ (23 December 2026) | crusher, press, mixer, drill, workshop, converters, blueprints, Create recipes read (compacting and sequenced assembly included) | screens and sounds to see in game; blueprints of the crusher, mixer and workshop in survival (given by the bosses) |
   | 6e peaceful ✅ (24 December 2026) | 9 creatures, including the rideable ray, icons redone; glider, grapple, drifting islands, effects of the sets, wear of Minecraft's tools, cries, fruit platter | nothing |
   | 6f hostiles | biomes closed by the gaze, 9 hostile creatures, bosses' voice written, petrified forest dungeon and Sylvan Guardian, reef dungeon (first draft, to be tried by the team) | crystal and abyss dungeons, wrecks, 2 bosses (at their death: `RiftVoice.trigger`), so two fragments and the rift heart |
   | 6g return | distress and return beacons, on foot | return beacon impossible to craft in survival (fragments, heart, workshop); release of the ship |
   | 6h, 6i | JEI and Jade pages of the machines | protector, The Rift anchor, Ponder, advancements |

   **To do at 6f** (asked by the team, passed on on 23 December 2026): an item from the final boss, consumed, lifts the ban on flying in
   The Rift; unlocked **per player** (the team's decision, 23 December 2026), permanent. `NoFlight` and `GroundedShips` will have to read it.
   Nothing is written. The team's decisions of 24 December 2026: a ship flies if its owner is unlocked; one item per player present at the fight;
   a wrecked ship is released (`Shipwreck.release`) as soon as a first abyss boss is beaten, without waiting for the return beacon; dungeon blocks
   unbreakable while the boss is alive. **One dungeon at a time**: illustrated proposal, the team's opinion, code, approval, then the next.
   First: petrified forest, proposal https://claude.ai/artifact/VCNCXvEse9DbWuPeomNCDG, fight approved by the team, size redone
   much bigger at their request, **v2 approved by the team** (200 x 190 x 75, central cavern and four quarters). Images of the proposal in
   `blockbench/dungeons/proposition_foret`. Extra blocks, items, creatures or sounds: ask the appropriate threads for them (the team's instruction).

   - **Petrified forest dungeon (24 December 2026)**, package `dimension/dungeon`; first version seen in game by the team, the next one ("v2" below) not yet:
     - One per giant forest island (`GiantIslandPlacement`, structure `therift:forest_dungeon`, so `/locate`), placed last
       (`top_layer_modification`, after clouds, ores and trees). `DungeonSite`: centre and orientation (8) drawn from the seed;
       `ForestDungeon` draws everything in local coordinates in a `DungeonPlan` kept in memory (85 ms), each chunk places its share of it.
       `GiantTerrain` thickens the island below. A dungeon only appears on an island never explored.
     - Course: giant dead tree, cavern, four quarters (crypts, galleries, archives, prisons), a lever at the end of
       each, temple (four lines to connect: the great door opens), arena. State in `DungeonData` (SavedData).
     - `DungeonRules`: the plan's blocks are unbreakable while the boss lives (player, explosion, pistons, rift drill, Create
       drills fixed or mobile through `CreateDrillMixin` / `CreateMovingDrillMixin`); chests, spawners, conduits, ores and blocks placed
       by a player can be broken. **Pitfall**: when a sticky piston retracts, Minecraft's computation fails; `pulls` redoes it.
     - `ForestArena`: sleeping guardian put back when a player is within 56 blocks, removed 30 s after everyone has left, pillars raised again from the plan.
       `entity/SylvanGuardian` (250 HP, +50% per extra player; bark nearly invulnerable, heart open when it tires or is stunned;
       phase 3 changed since, see "Tougher fight"; larvae, roots `RootSpike`, charge). Loot: one fragment per fighter, blueprint of the crusher, bark, alloy.
     - Models: `tools/make_guardian.py` reads `blockbench/creatures/*.bbmodel` and writes `client/GuardianModels`; data: `tools/make_forest_dungeon.py`.
       Music of the fight and sounds: `SoundContent` (`GUARDIAN_*`, `DUNGEON_*`, `MUSIC_FOREST_BOSS`).
     - Debug: `/rift dungeon` (nearest dungeon and teleports), `generate`, `reset` (replay the fight).
     - Checked on the server: three dungeons in three orientations (all rooms reachable, no leak), mechanism, door, fight alone and with two,
       giving up, restart, chests, voice `BOSS_FOREST`, spawners off after the victory. Poses of the model checked outside the game.
       Not seen: rendering and sounds in game, difficulty for a real player (the test player hit without stopping and did not die).
     - **V2 (same day, plan approved by the team: https://claude.ai/artifact/8ePJKBVL1wQbyN1nR2FnTV)**, checked on the server without a client:
       - Fight: heart open 7 s after two attacks or 12 s (before, you had to stay in contact, the team had never seen it), damage lowered,
         bark less hard. At 70% and 40% health, `ArenaTrial`: guardian invulnerable and rooted, its roots go on, mini golems
         (`entity/BarkGolem`), one of the three puzzle rooms opens (crystals in order, conduit to turn, steles).
         Door closed 20 s after the waking, with a message (the team's choice); disconnected in mid-fight = put back in front of the arena.
       - Well of the Guardian between the great door and the arena; Create gears turned by `create/DungeonDriveBlock` when the mechanism is
         powered (the team's choice: the dimension stays without Sable or Aeronautics). Wind: `WellPayload`, `client/WellWind`.
       - `ForestRooms`: 20 rooms; cavern: cascade, colossus, village, grove, tower, 8 lairs; corridors with arches and alcoves.
       - No hint text anywhere, not even in the voice: the six lecterns with a notebook were removed on 26 December 2026 (asked by the team; checked
         on the server, redone dungeon and new dungeon, `rebuild` needed); lamps at the entrance of a quarter pink
         when the chest of its part is opened (removed since). Voice `dungeon_forest`: system of `RiftVoice`, so player frozen.
       - `OutsideDungeon`: clouds, islets, ruins, trees and ores are no longer placed within the footprint.
       - `/rift dungeon rebuild`: redoes an already generated dungeon (~20 s); chests and blocks added within the footprint are replaced. Two passes
         (blocks without updating the neighbours, then `join`), otherwise plants dropped as items. Earlier clouds remain outside the rooms.
       - Not seen: rendering, sounds, difficulty for a real player. Images: `docs/captures/donjon_foret_v2_*.png`.
     - The team's feedback on v2 (same day, not seen again by the team yet): great door (`ForestDungeon.DOOR`, cells and distance to the seal) diagonal in the
       corner of the temple, on the axis staircase, mechanism, door; it comes apart in rings (`DungeonMechanismBlockEntity.openDoor`, resumes after a
       restart). Since 26 December 2026 (asked by the team), it waits for a player to be in the temple and to look at it for 8 ticks (one of its
       blocks within 30° of the view, with nothing in front): `watched`, test `t54.py`. Well at (138,138), arena at (168,168). (The powering by
       batteries of this version is replaced, see below.)
       Lamps of the grand staircase never placed before (parity mistake). Walkthrough for the team: https://claude.ai/artifact/1Tsm6Kjz4ZZuzcJVKZ4Qcm
       Checked on the server: powering, door, access, fight, reconnection, `rebuild` on a copy of the team's world. Rendering in game not seen.
     - Temple puzzle redone (same day, asked by the team; not seen again by the team yet), `dungeon/DungeonHeart`: no more parts, batteries or
       cells (item `dungeon_mechanism_part` removed). A lever at the far end of each quarter lights one of the temple's four sources again; each line
       has five pieces of conduit to turn by clicking, the light on the ground shows where the current stops; four complete lines open the door.
       Sources in the middle of the sides, not in the corners as the team suggested: the great door and the staircase take up two corners. State in
       `DungeonData` (`sources`, `turns`), blocks brought back in line by `refresh`; `DungeonPlan.dynamic` = protected blocks that change.
       Chests = loot only. Forge: always in the first room of the prisons, workshop `plan.forge` closed until the victory, then without energy and
       unbreakable. Recipes `workshop/petrified_bark_*` (crystal item + bark + alloy ingot; enchantments do not follow).
       Terrain: the mound was cut off sharply at `REACH` (cliff seen by the team); `DungeonSite.around` serves the relief, `at` the blocks, and
       `rebuild` joins up the old worlds (`DungeonRebuild.raise`, no effect on terrain already sloping; ~45 s in all).
       Checked on the server: full puzzle in two dungeons, gears, forge before and after, `rebuild` on a copy of the team's world.
       Victory obtained by `/kill` in this test, fight unchanged. Not seen: rendering in game. Images: `docs/captures/donjon_foret_v4_*.png`.
     - Fight tried in game by the team (24 December 2026): "really great", puzzle rooms "cool". Settings at their request, not seen again by the team yet:
       phase 1, heart open 4 s (7 before) after 3 or 4 attacks (2 before), at the latest 23 s; phases 2 and 3 unchanged. Puzzles made harder: five notes,
       seven pieces of conduit, a stele drives the next one. Checked on the server (`t40.py`), no rebuild needed.
     - **Tougher fight (24 December 2026, asked by the team; done in the cloud, not played by the team yet)**:
       - Phase 3: `SylvanGuardian.sealed()` (synchronized data), no hit counts; a charge into a standing pillar costs 5.5% of its health
         (`crack`), 4 or 5 out of 12 are needed. (Base of the broken pillars: removed on 26 December, see `ArenaPillars`.) One
         charge at the latest after two other attacks. Outside a dungeon (egg), the old behaviour stays.
       - From afar (more than 9 blocks): `VOLLEY` (three fans of `CrystalSpike`), and `HURL` from phase 2 (`entity/HurledStone`, pink circle).
       - Blast from phase 2: `GATHER` (110 ticks, shelters left without red) then `BURST`, 10 points through armour for whoever is not
         `sheltered` (two lines out of three cut by the dungeon; a placed block does not count).
       - Puzzles: `ArenaTrial.LIMIT_TICKS` (100 s, then 45 s, see below), bar `clock`; too slow: room emptied and closed, golems destroyed, +10% health,
         then a puzzle again at the same threshold.
       - Checked on the server (`t41.py`, alone and with two: full fight, time run out, sheltered and exposed) and filmed with a real client in the cloud
         (`docs/captures/gardien_v5_*.png`). Not seen: sounds, difficulty for a real player. No `rebuild` needed.
     - **The team's feedback after playing the tougher fight (25 December 2026)**, fixed in the cloud, not seen again by the team yet:
       - Steles: the fresco showed the symbols in another order (you had to follow the candles), so the same pattern in front and behind was
         refused. Now each stele copies the symbol right behind it.
       - Charge into a wall: the frames of the side rooms are in `forest_dungeon_pillar` and counted as a pillar.
         `ForestArena.breakPillar` now only looks at the twelve pillars of `ForestDungeon.pillar`; `restore` also raises the broken frames again.
       - Attacks of phase 1 (ground slam, sweep, roots, shards): +17 to 20%, in all phases.
       - Puzzles: 45 s (100 before), bar red for the last 10 seconds.
       - Stairs of the well (`ForestDungeon.stairs`): the helix gave crooked steps and a block to jump at the top; two straight flights and
         one landing per side. **An already generated dungeon needs `/rift dungeon rebuild`** (stairs).
       - Checked on the server (`t41.py`, `t42.py` for the wall, `puits.js` for the climb without jumping); stairs seen with a real client.
     - **Useful rooms and rematch (25 December 2026, asked by the team; checked on the server, nothing seen in game)**; an already generated dungeon needs
       `/rift dungeon rebuild`:
       - First room guaranteed: crypts = tomb, prisons = forge. Mine with veins: near the forgotten workshop,
         `CryptArena.rooms` and `passages`, on the last but one landing of the hidden staircase. Library: behind the arena (see below).
       - After the first victory, touching the tomb's effigy opens a staircase (`DungeonTomb`) to the forgotten workshop (`CryptArena`,
         local centre 146, 20, floor at y = 7): second Guardian, same class (`SylvanGuardian.awakened()`, 500 HP, +50% per player, strength +40%),
         abandoned machine that you reactivate at the lever (two pulls). Textures `sylvan_guardian_reactivated(_glow)`, chosen by the team.
       - Mechanics: `RECHARGE` (20 s, coils to cut by clicking, otherwise +6% health and a blast), `OVERLOAD` (every other slab electrified),
         `QUAKE`, `RAIN`, `GRASP`, `SPIRAL`, triple charge; final phase: light a coil again (15 s, two at a time) and make it charge into it.
       - `DungeonData.State.rematch`: victory, so veins of the galleries minable, one `rematch` chest per fighter, arena breakable.
         Players gone for 30 s or restart: the machine comes back switched off, coils and grate reset.
       - Checked: full fight alone and with two (up to the final phase), without cutting the coils, reconnection, first fight, `rebuild` on a
         copy of the team's world. Not seen: rendering, sounds, difficulty for a real player. Tests `t43.py`, `t44.py`, `escalier.js`.
     - **Ruin vegetation and stairs of the well (25 December 2026, asked by the team; checked on the server, not seen in game, `rebuild` needed)**:
       `ForestDungeon.overgrowth` finally places `rift_ivy`, roots, lichen and moss in the empty cells against a wall (separate draw `late`:
       the rest of the plan does not move). No vine below 7 blocks in the two arenas (you would climb out of reach) nor in front of the doors.
       `RiftIvyBlock` does not grow in a dungeon. Corner landing of the two stairs of the well dug into the wall: three blocks wide instead of one.
     - **Hole at the foot of the tree (25 December 2026, the team's capture)**: natural caves opened in the mound and `rebuild` only filled
       below the surface found at the bottom of the hole. `DungeonStructure.closeMouths` fills every hollow column below the wanted surface, at generation and at
       `rebuild`. Checked on the server on a copy of the team's world and a new generation; not seen in game. Plan: `docs/captures/donjon_salles_regroupees.png`.
     - **First fight reordered, blocks of the workshop, grate of the mine (26 December 2026, asked by the team; checked on the server, not seen in game,
       `rebuild` needed)**; replaces the thresholds and the order of the phases described above:
       - First Guardian: puzzles at 75% and 50%; between the two, charge phase (`sealed`, 4 or 5 pillars at 3.5%, at least two other
         attacks between two charges); then the old phase 2 until death (heart open 4 s). `phase()` = way of fighting (3 = charges),
         `stage` = progress. Second puzzle failed: it no longer charges (the pillars would be missing) and the puzzle comes back at 50%.
         No advice on screen, in either fight (see "On-screen texts").
       - `dimension/content/WorkshopContent`: 11 blocks `forest_coil_*`, `forest_lever_desk`, `forest_reactivation_lever`, `forest_workshop_*`,
         `forest_scrap_antenna` (the team's rule: only the mod's blocks in the workshop). Drawings from another thread, `blockbench/dungeons/atelier.py`
         (redoes the whole of `textures_atelier`, never touch it up by hand), resources by `tools/make_workshop.py`. Style not approved by the team yet.
         Coil: `state` off / charging (red) / lit (blue) / broken on its storeys, `corner` follows the dungeon's rotations.
       - Grate `CryptArena.MINE_DOOR`: the mine can be seen but only opens after the rematch (`openMine`); its walls are unbreakable until then.
       - Debug: `/rift dungeon skip` (asked by the team): first Guardian beaten, staircase open, player in front of the workshop; run it again to replay the
         rematch, even once won.
       - Tests: `t41.py`, `t45.py` (second puzzle failed), `coins.py`, `etats.py`.
     - **Visuals of the fights (26 December 2026, asked by the team; drawings approved by the team, checked on the server and by a drawing outside the game, not seen in game)**:
       - Health bars of our own: `client/BossBars` replaces Minecraft's as soon as a bar is named `entity.therift.<id>` and
         `textures/gui/boss_bar/<id>_frame|_fill|_sealed.png` exist (nothing else to code for a new boss); white bar on the server =
         untouchable. A passing time
         (puzzle, closing of the arena) is a thin 90 px line without frame or number (`BossBars.clock`, same day, the team: the time bar
         looked too much like a health bar; `docs/captures/barre_du_temps.png`). Font `therift:title`. No more name above the Guardian; the second one is called "Reactivated Guardian".
       - Attack telegraphs: `entity/Telegraph` (server) sends one `ZonePayload` per attack, `client/ZoneRenderer` draws it. Rule: the zone is
         full exactly when the blow lands, red = danger, nothing where you are safe (no more green, see below). To be reused for the next bosses, without warning particles.
         Volley of shards: each fan aims at the spot announced 8 ticks earlier.
       - Coils (`coilTime`): 17 s to cut them, 13 s lit in the final phase, 2 s less per extra player (11 s and 9 s at least).
       - Drawings: `blockbench/dungeons/effets_boss`. Preview with the client's real code, without Minecraft:
         `C:\Users\<user>\work\rift-standalone-outils\zones` (`run.sh`), images `docs/captures/gardien_zones_attaque.png` and `gardien_barres_de_vie.png`.
     - **Learning before the boss (26 December 2026, the team's rule for all dungeons; checked on the server, not seen in game, `rebuild` needed)**:
       each mechanic of the first Guardian is introduced beforehand, in a simpler form, without text or time limit. **Never those of an upgraded
       boss** (second Guardian): you discover them during the fight (the team). `dungeon/DungeonLessons`: one more room at the far end of each quarter,
       lever and chest of the quarter in its closed alcove. Crypts: three notes; galleries: three pieces of conduit; archives: two linked
       steles; prisons: large invulnerable golem (`BarkGolem.ram`, one hit of 4 points at most per charge) to lure into pillars.
       No more sparkle on the right answer (28 December 2026). Acquired in `DungeonData.State.lessons`. Image:
       `docs/captures/donjon_salles_apprentissage.png`; test `t46.py` (`/dbot lesson <0-3>`).
     - **On-screen texts (26 December 2026, asked by the team: no more white Minecraft text, nor a counter that duplicates a drawing; checked on the
       server and on a drawing, not seen in game)**: `displayClientMessage` is no longer used in `dungeon` nor by the Guardian. In a fight: no instruction;
       a coil shows its time by the ring at its foot, and sounds wrong if it does not respond. Closing of the arena: bar `gate`, same line as the
       puzzles' time (`BossBars.CLOCKS`). Other messages of a dungeon: `NoticePayload.show(player, key, ...)`, plaque drawn by
       `client/NoticeOverlay`. The font `therift:title` has no comma, brackets, î, û, â or œ: write the texts without them.
       Preview: `docs/captures/donjon_messages.png` (`work/rift-standalone-outils/zones/n`).
     - **Break between the phases (26 December 2026, the team's rule for bosses: the end of a phase stops the damage, the next starts with health intact;
       checked on the server, not seen in game)**: `SylvanGuardian.phaseOver` blocks the health right at the threshold, closes the heart, then it roars for 2 s, untouchable.
       First: puzzles at 75% and 50%, resumes at 65% and 45% without being stunned. Second: 60% and 26% (`AWAKENED_PHASES`). So five pillars, five coils.
     - **Charged mini golems (26 December 2026, asked by the team: final phase too easy; checked on the server alone and with two until the victory, not seen in
       game)**: at the second Guardian, last phase, a coil no longer lights up on a click. A charged `BarkGolem` (`carry`, blue, 20 HP, two when alone,
       one more per player, one more below 15% health, 5 at most) lights it again if a player brings it down within 5 blocks at most; elsewhere its energy is lost.
       They replace the larvae. As long as a coil is lit: no blast, a single attack before the charge. Test `t47.py`.
     - **Reconnection in mid-fight (26 December 2026, fixed)**: at the first Guardian, the player came back inside the root in the middle of the well in 32 plans
       out of 40 (4-block offset, placed without looking at the plan). `ForestDungeon.gateFront()` puts them back in front of the arena's passage. Workshop: already right. Checked on the
       server in two dungeons and 40 plans, test `t48.py`. No `rebuild`.
     - **Monsters during the voice, grapple in the dungeons (26 December 2026, asked by the team; checked on the server, not seen in game)**:
       `rift/VoiceHush`: while the eye speaks, no monster targets the player any more, and they back off to 12 blocks (never pushed into the void; bosses and rooted
       bramble do not move). Spawners (ours and Minecraft's) stopped meanwhile if nobody else is playing within their range; creative players and
       spectators do not count (`RiftVoice.stopsSpawner`, `mixin/BaseSpawnerMixin`, test `t57.py`). **Pitfall**: a goal that
       runs every tick (`requiresUpdateEveryTick`) must accept a null target in `tick`; the abyss prowler crashed the server (test `t58.py`). `DungeonRules.isInside`: the grapple fizzles out there, even fired from outside, and even after the victory; **add each new
       dungeon to it**. Sign: raised arm, sparks, wrong note, plaque (`RiftGrapple.fizzle`). Texts in `make_travel.py`. Test `t49.py`.
     - **Feedback after the try with a beta tester (26 December 2026, asked by the team; checked on the server and on a drawing, not seen in game, `rebuild` needed)**:
       - Puzzles of the arena: the time is also a dial on the wall of the room (`ZonePayload.Shape.CLOCK`, `ArenaTrial.dial`). The bar was indeed sent; cause
         of its absence on the team's side not proven. The `gate` bar is hidden during a puzzle (Minecraft does not show a third bar).
       - `SylvanGuardian.atCenter`: it walks to the middle (`RETURN`, or `RETREAT` already untouchable); puzzle, coils, blast, spiral and slabs only
         start when it gets there. To be reused for the next bosses. No `teleport` nor sliding to the centre.
       - Golem room (`DungeonLessons`, charge): four pillars, three to break, each stuns the golem; the entrance is closed by roots behind the
         player (not in Creative), opens again on success, on death and on leaving.
       - Tomb: glows on the ground and automatic opening tried then removed that very evening (the team's choice): it only opens on a click, the room points it out.
         Three blocks of height in the whole staircase.
       - Grand staircase: portico, parapet and lamps (`ForestDungeon.stairGate`). That same evening (the team's capture): `porch` links the portico to the rock face (walls, roof),
         and the staircase's vault starts 9 blocks above the cavern's floor. Section: `grandescalier.js`. Tests `t50.py`, `t51.py`, `portique.js`.
     - **Library behind the arena (26 December 2026, asked by the team: independent area for the upgraded boss; checked on the server in two dungeons, not seen
       in game, `rebuild` needed)**: `ForestDungeon.library`, east of the arena; grate `LIBRARY_DOOR` opened at the death of the first Guardian
       (`ForestArena.openLibrary`), put back by `restore`. Under the crypts only the workshop and the mine remain, reward of the second. `rebuild` fills in
       the old room. For the next dungeons: reward of a boss behind its room, area of the upgraded boss apart. Test `t52.py`.
     - **Workshop moved (26 December 2026, asked by the team, who found it ugly in the middle of the room; checked on the server, not seen in game, `rebuild`
       needed)**: no more workshop in the first room of the prisons (furnace and anvils kept). `plan.forge` is in the library, under the gallery
       facing the staircase (`ForestDungeon.workbench`), at floor level; still without energy, unbreakable, usable after the victory. Replaces the "forge
       of the prisons" described above. Test `t31.py`.
     - **Mausoleum of the tomb (26 December 2026, asked by the team: larger and recognizable room; checked on the server in two dungeons, not seen in game,
       `rebuild` needed)**: first room of the crypts brought to 24 x 48 x 20 (`ForestRooms.tombs`, `colossus`): canopy with four pillars, large hanging
       crystal, two colossi turned towards the tomb. The effigy stays in the same place, the staircase is below. Light: test `lumiere.js`.
       Entrance recentred the same day (the team's capture): the upper corridors of the crypts and galleries are at z 12-16, in line with the tomb (2 blocks
       off before), aisle from each door to the effigy, nothing hangs in front of it. A room with a central point must have its doors on the axis.
     - **Underside of the island (26 December 2026, the team's capture; checked on the server on a new world and the copy of the team's world, not seen in game, `rebuild`
       needed)**: the rock under the dungeon followed the rectangles of the rooms, and the `rebuild` cut it off sharply at the edge of the footprint (40-block wall).
       `DungeonSite.underside` = irregular massif with spikes, used by the generation (`DungeonRock`) and by `DungeonRebuild.deepen`, which goes beyond
       the footprint, only adds rock and does not fill the caves. `rockBottom` stays the minimum depth. Enlarging a room = `PARTS`.
       Maps: `dessous.py`, view: `dessous_vue.js`, image `docs/captures/dessous_ile_avant_apres.png`.
     - **Red only where it hits, pipes made harder, `rebuild` without freezing (26 December 2026, asked by the team; checked on the server, not seen in game,
       `rebuild` needed)**:
       - Blast: the server computes the sheltered cells (`SylvanGuardian.safe`, half-block) and sends them in `ZonePayload.safe`; the client leaves these cells
         empty. Points drawn in the cells without red: 1 hit out of 4,200 at the second Guardian, 0 out of 9,000 at the first. No more green mark: to be reused for the next
         bosses. Grasp of the second Guardian: line and circle disappear as soon as you are hidden.
       - Pipes: `PipeGrid`, grid where everything turns, with false trails and no shortcut (`least`). Temple: four 5 x 5 grids on the floor, no more sparkle that
         gives the answer; arena: 5 x 4 panel on the wall (still 45 s); galleries: 5 x 3 panel. Replaces the five and seven pieces described above.
         `DungeonData.turns` = arms of 100 cells. Test: `t56.py`.
       - `/rift dungeon rebuild` requests its chunks ahead through tickets (`DungeonCommands.loaded`), without blocking: terrain never explored 87 s, wait of
         0.04 s at most (57 s before). **Never call `level.getChunk` in a row on new terrain within a tick.** Test: `t55.py`.
       - Number of players: spectators and creative players never counted; the count goes up with arrivals and does not come down.
     - **Gestures and effects of our own, first Guardian (26 December 2026, asked by the team; images approved by the team; checked on the server and on a drawing,
       not seen in game, no `rebuild`)**: animations `hurl`, `volley`, `charge_start`, `rooted` (the timing comes from the server: an animation adapts to it, never
       the reverse), and for the blast `gather` (arms raised in a V; folding in on itself was refused by the team) then `burst`, with the crest `ZoneRenderer.crest`. `client/BossEffects`: boulder in hand then
       thrown (`guardian_boulder`), crystals of the arm, long shards, roots around the fists, crystal shell, particles. `content/ParticleContent`:
       `crystal_shard`, `sap_glow`, `heart_flare` (and their `_blue` for the second), `bark_chip`, `rift_dust_puff`. Everything is copied by `tools/make_guardian.py`.
       The two Guardians share boulder, shards, charge and blast (blue wave without a crest for the second).
     - **Gestures and effects of the second Guardian (26 December 2026, GIFs approved by the team; checked on the server and on a drawing, not seen in game, no
       `rebuild`)**: animations `quake`, `rain`, `grasp`, `spiral`, `overload`, `recharge_start` / `recharge` / `recharge_break` (name = `Action` in
       lower case, the server gives the timing; `unplugged()` = stunned by the cut coils). `ZoneRenderer`: `quake` (slabs lifted, red on the ground behind), `beam` (line
       of the grasp), arcs `BOLT` from its hands (`hands`, placed by the layer of `GuardianClient`), in the slabs that hit and from the coils to it. Shell
       `reactivated_shell`, blue roots (`RootSpike.isBlue`), particle `electric_spark` instead of Minecraft's. Red coils = to cut, blue arcs = it.
       The ring of arcs in the discharge GIFs is not taken up: it passed over the harmless slabs. Preview: `zones/runx.sh`, `docs/captures/gardien_ex_gestes.png`.
       Puzzles of the arena: still Minecraft particles. Preview with the real code: `work/rift-standalone-outils/zones/rung.sh`, images `docs/captures/gardien_gestes.png` and `gardien_souffle.png`.
     - **Cutscene of the door, pillars, left click, critical hits (26 December 2026, asked by the team; checked on the server, nothing seen in game; network
       protocol 11, so the same jar for everyone)**:
       - Boss's door: `DoorScene` (server) sends `ScenePayload` to all the living in the dungeon; `client/SceneCamera` and `mixin/CameraMixin` drive the
         camera, `client/SceneHold` freezes the player (shared with the voice) and handles Escape held down. To be reused for any cutscene.
         Debug: `/rift dungeon door` closes the door again, puts the player in front and replays the scene (the temple's puzzle then counts as done; `t67.py`).
       - `ArenaPillars` (both Guardians): a charge destroys the whole pillar or coil; below 4 standing, another one grows back. Replaces the
         "bases" described above. An unlit coil that is hit is destroyed without hurting it.
       - Left click: dungeon puzzles on the server (`DungeonRules.onLeftClick`, **add the `onUse` of each new dungeon to it**); the rest on the
         client (`client/LeftClickUse`): blocks of the tag `left_click` (short press; held down, it breaks), items `left_click` and `left_click_crouched`,
         creatures that expect the held item. Without left click: blocks in Creative, puzzles in Adventure mode (Minecraft sends nothing), bows,
         shields, return beacon, food, buckets, placing blocks, Create's wrench, ray when crouching.
       - Critical hit: `SylvanGuardian.critical` (crown of shards, `CRIT_FLARE`, glows that flare up), sounds `crit_heart` and `crit_bark` (sounds thread; do not
         run `make_sounds.py` without an argument, it rewrites the whole `sounds.json`).
       - Durability of the armours: crystal 16 -> 6, bark 30 -> 14; worn crystal armour does not repair itself for 20 s after a hit.
       - Tests: `t60.py` (door, 5 players), `t61.py` (regrowth), `t62.py` (left click), `t63.py` (criticals), `t64.py` (armours).
     - **Patterned brick (27 December 2026, asked by the team; checked on the server and on a drawing, not seen in game, `rebuild` needed)**: `chiseled_forest_dungeon_bricks`
       only where it marks something (frame, keystone, base, altar, statue, support of a puzzle), **never in a long line**: wall bands in
       bricks, top of the rooms and edges of aisles in tiles, beams and circles on the ground in smooth stone (6,113 -> 577 blocks). Its pattern is also the top and
       bottom of `forest_dungeon_pillar` (`make_dungeons.py`, themes of `V3`). To be reused for the next dungeons. Changing a fixed block does not touch the
       `random` draw: the plan stays the same, only the plants move. Image: `docs/captures/donjon_briques_motif_avant_apres.png`.
     - **Slower reinforcements, smooth door (27 December 2026, asked by the team; checked on the server and by computation, not seen in game, no `rebuild`)**:
       - Time between two reinforcements according to the number of players, `SylvanGuardian.pace(alone, four and more, players)`, to be reused for the next bosses: golems of the
         puzzles 16 s alone, 10 s with four (8 before), larvae 50 and 30 s (25 before), charged golems 9 and 6 s (5 before). For a golem, the wait restarts when one
         of them falls. Maximum number alive unchanged. Test `t68.py`.
       - `SceneCamera`, redone the same day (the team, in game: no more stutter, but the camera seemed to shake; not seen again by the team yet): no more
         shaking (`shake` only for a shock of a few ticks). `advance` moves by an average frame duration, measured with the fine clock, and realigns
         with the game's time: never read `partialTick` alone, it counts in whole milliseconds. The path goes through the steps without stopping; two
         steps in the same place make a pause. New cutscene = a list of `ScenePayload.Key` and `RiftVoice.stage`, like `DoorScene`. Measure of the path: `work/rift-standalone-outils/scene`.
     - **Bosses' health (27 December 2026, the team's rule for all bosses; checked on the server, not seen in game)**: +50% per player up to four, then fixed
       (dungeons designed for four players at most): 250 -> 625 and 500 -> 1,250. Minecraft caps health at 1,024: `entity/BossHealth` (`share`,
       `uncapped`) works around this cap for the boss alone, through an overridden `getAttributeValue`; to be reused for each next boss. **Do not raise the cap of
       the attribute**, it applies to all creatures. Tests `t69.py` (health), `t68.py` (fight with four).
     - **Feedback from a multiplayer game (28 December 2026, asked by the team; checked on the server with three fake players, then seen with a real client, not replayed by the team yet; network
       protocol 19, so the same jar for everyone; no `rebuild`)**:
       - Lesson rooms (`DungeonLessons`): when empty, they pause instead of forgetting everything; the arrival of another player changes nothing.
         The boss's arena, however, always starts from scratch.
         Same rule in the reefs (`ReefLessons`, coordinator's choice, test `t73.py`): water, valves and crabs wait for the player's return; after 45 s, sparkles
         show the grate to open, never what to touch (nothing for the boulder).
       - Sound trials: the melody always starts again after a mistake or an abandoned sequence; **no puzzle shows its answer any more**, neither here nor in the arena.
       - Time of an arena puzzle: dial sent again every second, bar given back to a reconnected player; if the bar is missing on screen, `BossBars` draws the line from the dial.
       - No liquid nor ice in the dungeons and the temple, even beaten (`DungeonRules.refusesLiquid`; bucket, dispenser, Create's pipe and pulley through mixins; Creative allowed).
       - `QUAKE`: no more red circle at the second Guardian's feet.
       - Pulsation: the dark phase no longer enters the dungeons nor the temple. `dungeon/DungeonCalm` tells the client whether it is inside (`CalmPayload`), `client/PulseCalm` fades in 2 s;
         mushrooms lit (`RiftPulse.lit(level, pos)`), no extra creatures nor announcement. Storm and gaze unchanged.
       - **Each new dungeon must be added to `DungeonRules.holds`** (liquids and pulsation). Tests: `t70.py`, `t71.py`, `t72.py`.
     - **Area attacks and small monsters, colour of the bar (28 December 2026, asked by the team; checked on the server with fake players, alone and with three, not seen in
       game; no `rebuild`, protocol unchanged)**:
       - The area attacks of all bosses also hurt the small monsters: `entity/BossBlow` (`isMinion`, `minions`, `hurt`), **to be reused for each next
         boss**. Full damage; the monster that is hit never targets the boss. Spared: bosses, watchers, empty shells (the Lagoon Hermit must put one on again). A
         Guardian's shards go through monsters: none serves as a shield.
       - Charged golem (coils): only a player can finish it off, it always keeps half of its health, otherwise the Guardian would steal the energy of the coils.
       - Effect on the difficulty: a larva (8 health points) dies at the boss's first blow, a blast empties nearly the whole wave. Health and reinforcements unchanged (the team's choice, 28 December 2026).
       - Health bar: stunned by a pillar or a coil, the Guardian got its colour back and lost its shell although it was still untouchable. `untouchable()` (Guardians and
         Hermits) is now the only rule, read by the bar and by the damage: write no separate condition any more. Test `t74.py`, `/dbot blows`.
     - Test tools: `C:\Users\<user>\work\rift-donjons` (`java/DungeonBot.java`, `t*.py`, `verif.js`, `vues.js`, `gardien.js`).

   - **Reef dungeon (first draft, 27 December 2026)**, package `dimension/reef`; proposal v3:
     https://claude.ai/artifact/2uhd4EES4XRAJ2iwWopcUi. Played in full with a real client in the cloud, a single player; not seen by the team yet. Merged with the temple (network protocol 17):
     - One per giant reef island (structure `therift:reef_dungeon`). `ReefSite`: centre and orientation drawn from the seed; `ReefDungeon` draws everything
       in a `ReefPlan` in memory (like `ForestDungeon`); `ReefData` (SavedData) keeps the progress; `ReefRules` protects the blocks and turns the
       grapple off; `ReefWorks` does valves, level of the lake, seals, curtains, wheels, wells, gong; `ReefLessons` the four lesson rooms.
     - Lake: four large valves, water at Y 100 -> 85 -> 70 -> 55 -> 42. Place or drain the water in batches with `ReefWorks.QUIET` then `settle`, otherwise it flows
       everywhere. Valves and bells have the property `wet` (rift water in their cell); `ReefWorks.soak` sets it.
     - Fights: `entity/HermitBoss` (shared), `ReefHermit` (hanging arena, four phases, flood stopped by four valves) and `DeepHermit` (cistern,
       blind, attracted by the bells, three phases); `ReefArena` wakes, guards and closes the arenas. Victory: `RiftVoice.Scene.BOSS_REEF`, next biome opened
       (forest), lake raised back to Y 55 with a dry glass passage, tide fountain (`TideFountain`), nacre garden after the second.
     - Cutscenes: `ReefScene`. Models and data generated by `tools/make_reef_creatures.py`, `make_reef_dungeon.py`, `make_reef_dungeon_mobs.py`.
       Music: "Balefire".
     - Debug: `/rift reef [visit <place>|valve 1-4|boss first|deep|generate|rebuild]` (`rebuild` ~15 s), `/rift scene hermit|deep_hermit|hermit_victory|deep_victory`
       (the victory scenes mark the bosses as beaten: `rebuild` afterwards).
     - Grapple: `ReefRules.isInside` = two circles, plus any room of the plan that has a ceiling (corners of the wings, fountain). Reconnection in mid-fight: in front of
       the door, the Hermit falls asleep again 30 s later; `ForestArena` also counts the reefs' arenas as closed, so test `ReefArena.isLocked` first there.
     - Checked: the puzzles, both fights, victory, restart, reconstruction, protection before the victory. Not checked: several players, sounds by ear,
       difficulty for a real player, smoothness (cloud client too slow to measure it), firing the grapple.
     - Captures: `docs/captures/donjon_recifs_*.png`. Progression: the grapple and the glider are assumed to be owned on arrival (other thread).
     - **Overhaul of 29 December 2026 (the team's feedback in game; not seen again by the team yet)**:
       - Blocks: drawings of `blockbench/dungeons/recifs.py` (`textures_recifs`, style approved by the team), models and blockstates by
         `tools/make_reef_dungeon.py` (`blocks` for them alone; `make_dungeons.py` no longer touches the reefs). Eight more blocks: base and capital,
         scales, medallion, coffers, bronze frieze, leaf, glass. Place friezes and bronze in continuous lines, `reef_bronze` in small pieces.
       - Water (`ReefWorks`): each waterfall withdraws little by little (`State.fade`, `RETREAT`, `NARROW`) and always falls down to the lake, the water goes down with it.
       - Wings 1 to 3: watertight leaf (`wing1..3`) as long as the lake is not at their level (`isWingOpen`); mechanisms and chests refused before.
       - `ReefRegrow` (`/rift dungeon rebuild` if the reef dungeon is the nearest, `/rift reef rebuild`): also redoes the terrain around (computed off
         the main thread, compared, then placed), fills the lake; about a minute, players' buildings within the footprint erased.
       - `ReefFinish`: bases and capitals, then light computed on the plan (lamps on a grid in walls, ceilings and paving). **Pitfall**: check
         the lighting without night vision. Chandeliers of the large rooms: `Wing.chandelier`.
       - `ReefRelief.rock` filled the first boss's corridor with rock: do not touch the `AIR` cells of the corridor there (`stairs`).
       - `ReefDungeon.clouds` (cloud bank under the arenas), `bury` (sand, scree, ivy at the foot of the walls), `vestibule` (entrance of the first boss).
       - Checked with a real client in the cloud: new world and already explored world, full draining, leaves, waking of the first boss, watertight arena.
         Not seen: full fight, several players, sounds.
     - **Rampart, quarters and lock (29 December 2026, asked by the team; checked on the server and with a real client in the cloud, not seen again by the team yet)**:
       - `ReefWall`: rounded square per site; the rampart goes to the edge of the island and stops there with a tower (`ends`, asked by the team that same evening: no
         wall along the void). Above the void the outline continues without a wall (`open`), to know what it encloses: `at` = signed distance (positive outside),
         single source of the footprint (`ReefRelief.beyond`, `ReefSite.owns`). No gate over the void.
         That same evening (the team: "doesn't go all the way"), measured on a copy of the team's island: no passage left at the foot. A point of the outline carries a wall as soon as there is land
         4 blocks on each side (`SIDE`, threshold -0.02 like `ReefTerrain`), the end tower hangs over the void; the wall touches the flanks of the garden temple; arrow slits out
         of reach from the ground. Left on purpose: the four gates and the gaps.
       - Relief: the bumps of the ground (`ReefRelief.land`) fade before the square limits of the village and the gardens, and the coast ripples there (`ReefSite.value`);
         any height given "in a rectangle" draws a straight step. Round basin at the foot of the cascade (`landing`). Isolated house: `settle` levels the ground.
       - Bare plots (`quarters`): promenade, theatre, houses, rotundas, basins, orchards, coral beds.
       - The grapple fizzles out on the rampart, everything it encloses and the back of the temple (`ReefRules.isInside`), up to 60 blocks above the ground.
       - Glass well of the façade removed. Entrance behind the cascade of the 4th terrace (`lock`): three basins (`basins`, `basinValves`, levels 0 to 3) to set
         like the mosaic opposite (`basinGoal`, drawn from the seed); the water rises by 15 blocks (`ReefWorks.LIFT`), carries the player (`carry`, crouch = go back down)
         and opens the temple's door `source`. Old worlds: opened as soon as a lesson or a valve is done (`isSourceOpen`).
       - `ReefDecorFeature`: trees, corals and basins of the biome at least 14 blocks from the footprint (a tree was cut in two by the rampart).
       - Explored worlds: `/rift dungeon rebuild`. Not seen: several players, sounds, reconstruction on a copy of the team's world.
     - **Touch-ups of 29 December 2026, evening (the team's feedback in game; checked on the server and with a real client in the cloud, not seen again by the team yet)**:
       - Aqueducts (`aqueducts`, `SPOUTS`, `PIERS`): two channels start from the shoulders of the colossus and pour the four waterfalls; waterfall i = valve i+1, unchanged.
       - Temple of the lake as a rotunda (`HALL` 20, three storeys, dome); gong, slab, frescoes and chests in the same place.
       - Village (`city`, `square`, `house`, `watchtower`): streets, square, 25 to 30 houses, two domes, three towers. Rampart around the dungeon and the village
         (`rampart`, `bastion`, `GATES`): rounded square of half-side 121 (`ReefRelief.RAMPART`), four gates, gaps. The footprint follows `ReefRelief.beyond`.
         **Pitfall**: draw the places with `SplittableRandom`, not `LegacyRandomSource` (aligned points, places never tried).
       - Valves on the flank of their pillar: `valve(...)` returns their real position.
       - Staircase of the first boss: `stairs(row)`, half a step per row. Junction of the vault and the portal (`gallery`, row 108 and up) solid, otherwise
         you get in from outside; check the watertightness after any touch-up of the staircase.
       - Bosses asleep in their room as soon as a player approaches, valves closed or not.
       - Water of the fight: `ReefArena.ebb` removes one layer every 16 ticks (end of flood, victory, giving up). The arena straddled two biomes,
         hence water in two colours: `RiftBiomeSource` puts the whole dungeon in `rift_reefs`, and `ReefRegrow.biomes` rewrites it in an explored world.
       - No wild creature in the two arenas (`MobSpawnEvent.PositionCheck`, `wildlife`); the bosses' reinforcements stay.
       - Storm: in a dungeon and under a roof, even of glass, neither fog nor dust (`RiftStormClient.roof`); no lightning near a player in an arena.
       - `ReefFinish.loose`: removes from the plan the pieces of roof and wall that the gaps detach (depending on the seed).
       - `ReefRegrow.trim`: after a reconstruction, removes corals and crumbs that nothing supports any more (redone chunk against kept chunk).
       - Not seen: fight won from start to finish in this version, several players, sounds.
     - **Closed arena and joins to the island (28 December 2026, the team's feedback in game; not seen again by the team yet)**: the arena is under a glass roof
       (`ReefDungeon.bell`), the staircase under a vault (`gallery`), the fountain in its bubble (`fountainRoom`); `ReefDungeon.isSealed` keeps them
       unbreakable even after the victory. `ReefRelief`: relief of the ground around the plan and rock under the rooms (nothing juts out towards the arena).
       `ReefSite`: `bay` (round cove around the arena), `edge` (sloping coast), `cove` (no ordinary island above the arena, read by
       `CrashIslandMask`), `exact` (ground to the block at the edge of the plan). `ReefPlan.soft`: blocks placed only in the void.
       New terrain only on an island never explored; `/rift reef rebuild` closes the arena of an old world, but leaves steps
       of soil at the edge of the plan (especially behind the gardens). Checked: no air outlet between the arena, the staircase or the fountain and
       the outside (a one-block hole between the staircase and the vault closed afterwards, `u < 67` in `gallery`), breaking refused before and after the victory,
       both fights won by a fake player and seen with a real client. Not tested: several players.

   - **Dungeons that reset by themselves (1 January 2027, asked by the team; checked block by block on the server with a fake player, forest and reefs, not seen with a real client nor by the team yet; protocol
     unchanged, no command to run)**: `dungeons.resetHours` of `therift-dimension-server.toml`, 0 = never (default), read live, in hours of world running time since the first boss was beaten (the second one
     does not count). A dungeon beaten before this version counts from the first start with it.
     - `dungeon/DungeonRenewal` (clock and work), `Renewal` (saved with the state of each dungeon), `RenewableDungeon`. **A new dungeon implements it and joins `all` and `at`.**
     - Waits until nobody (spectators aside) is within reach + 64 blocks. Then about 3 s, 8 ms per tick; stopped halfway, it starts again at the next start, even with the option off. Whoever comes in meanwhile, or had
       logged out inside, is put at the entrance.
     - Only the cells of the plan are put back: unlike `/rift dungeon rebuild` and `/rift reef rebuild`, the land and the caves around stay as they are. So a reef dungeon from an old version must first be rebuilt by hand.
     - Lost: everything placed or left in the dungeon. Kept: biomes, advancements, scenes seen, gear, freed captives. A captive not freed yet stays reachable without beating the second boss again (`deepOnce`).
     - The waking stones beyond the entrance fall asleep (`WakingStones.sleep`): off the map until found again, and the respawn point set there goes back to the entrance stone. `WakingAtlas` now notes when a stone was found.
     - `/rift dungeons` (level 2): beaten dungeons and time left; `/rift dungeons renew`: the nearest one resets as soon as nobody is near.
   - **Reef dungeon, monsters and puzzles redone (30 December 2026, the team's visit in Creative on the test server; seen with a real client in the cloud, not seen again by the team yet;
     new creatures, so the same jar for everyone, and `/rift reef rebuild` mandatory on an explored island: the valves have moved)**:
     - `ReefFoes`: table `SHARE` per area (crabs, jars, morays, urchins, spear fish), 288 places drawn from the seed, never in a lesson room. A creature is born when a player is within range and
       comes back 10 min later (`ReefData.spawned`). Two creatures by the team, **no humanoid**: `SpearFish` (line of bubbles, charge, stuck in the wall; only one lunges at a time at the same prey) and
       `RollingUrchin` (inflates, fires its spines in a crown, bare and fragile afterwards). Models and clips from the creatures thread.
     - **Pitfall**: `isNoGravity()` is read while entities are being saved; reading a block of the world there freezes the server at shutdown.
     - Jars: they target nobody in Creative; rest, hit, spit and death are now clips (`ReefDungeonClient`).
     - Puzzles: columns (`ReefLessons.columns`, five waterfalls shown in an order, to close in the same one); wheels and currents (redone on 31 December, see below); basins of the lock (`BASIN_MASKS`, at least four turns); flooded room (`ReefDive`, three valves in 32 s, rings of the central pillar =
       valves held, air pockets under the roofs); boulder announced by a rumble, fallen from a gallery above the door, cracked wall opposite.
     - **Rooms of the channels and of the great wheel redone (31 December 2026, the team: "it's just pressing valves at random"; principles chosen by the team on drawings; seen and solved with a real
       client in the cloud, not played by the team yet; `/rift reef rebuild` mandatory on an explored island, otherwise these two passages simply stay open)**:
       - Channels (`ReefStones`, replaces `CURTAIN_MASKS`): three statues (`reef_statue`, 2 x 2 x 2, a single block carries the drawing) to push with a click into three mouths; each stops its waterfall. You cannot
         pull, the statues do not cross the channels, the bell at the entrance resets everything. 21 pushes at least (solver).
       - Great wheel (`ReefMill`, replaces `NEED`): wall of gears, five axles, three wheels, a single solution ({0,4,2,3,0}); each click tries the next wheel. The wheels are a state of the dungeon, never
         items. They are won in three rooms: counterweight (jars carried one at a time), turning bridges (five valves, twelve turns; without a bridge, the basin sucks in any airborne player, `drawDown`), basins
         of 5 and 3 measures to weigh out 4. The boulder's lesson does not change.
       - `ReefMoves`: moving parts as `block_display`; the real blocks are put back on arrival or at shutdown.
       - Monsters divided by more than two (118 places, back after 20 min): the team found too many. No reconstruction needed; a creature whose place has disappeared is removed.
     - The water of a room comes through grates in the ceiling and rises by quarter blocks (`rise`, `drain`). 37 valves checked on the plan, none touches a block.
     - Cutscenes of the valves, the lake and the gong: they only played once per player, so never in a redone dungeon nor in a second one, and not from the first valve (121 blocks from the middle, limit 110).
       They happen once per dungeon: no more "already seen" filter, limit 160.
     - **Central temple** (`ReefTemple`, the team's agreement: it was useless): mandatory passage before the boss. One storey per lowering of the lake, one trial per storey (top: four waterfalls to cut in the order shown;
       middle: linked valves, `MASKS`; bottom: one valve per storey, 32 s), then a piece of bell placed in the belfry (state `temple`, never an item, so impossible to lose). Column of water in the centre
       (`ReefWorks.carry`) to go up. Bell rung (`rung`): scene `REEF_BELL` and door at the bottom. `ReefData.State.open()` = lake empty and bell rung, or boss beaten.
       Dungeon built before and not redone (`isBuilt` false): the door opens when the lake is empty, as before. Debug: `/rift scene reef_bell`.
     - `ReefRegrow.busy`: no Hermit during a reconstruction, otherwise it fell into the floorless arena and the redone dungeon was marked as beaten (seen in a try with a player left in the arena).
     - Checked with a real client: the three trials, the bell, the door, the column, swimming out of the water at both levels, restart, lake after the victory. Not checked: several players, sounds, difficulty.

   - **Crystal dungeon, "The Queen's Crown" (30 December 2026, asked by the team: the building alone, without puzzle, creature or boss; checked on the server and seen with a real client in the cloud,
     not seen by the team yet; new blocks, so the same jar for everyone)**, package `dimension/crystal`; plan: https://claude.ai/artifact/12Bn258cqFmsqKmPrYUuQ6
     - **Only in the workshop, never generated in a world** (the team's choice): no structure, no island relief. `CrystalDungeon.plan(seed)` (2 s, off the server thread, kept in memory) returns a
       `CrystalPlan` of 317 x 204 x 317, mountain included: `state(x, y, z)` (null = nothing), `stops` (29 places to visit), `gates` (doors to place), `places` (waking stones, mirrors, veils, springs,
       statues, faceted table) for the mechanisms to come. Same format as the abyss dungeon.
     - `CrystalMountain` (relief, canyon, portal, crown), `CrystalWing` (the three wings, drawn towards the north then turned), `CrystalDungeon` (geode, climb, arena, upside-down room), `CrystalBrush` (tools:
       corridor, room, column), `CrystalFinish` (detached pieces, walls, lamps up to light 8). `way` = passage cells, where no furniture is placed.
     - Storeys: 68 (cyan wing), 88 (magenta), 106 (amber), arena at 157 under a glass roof, closed; upside-down room under its glass floor. Empty chests (`chests`, to be filled).
     - 21 blocks `content/CrystalDungeonContent`, drawings `blockbench/dungeons/cristaux.py`, resources `tools/make_crystal_dungeon.py` (after `make_dungeons.py`). Style not approved by the team yet.
     - Debug: `/rift crystal build <centre>` (13 s, in an empty world), `visit <place>`, `check`. Checked on four seeds: all places reachable on foot without jumping, watertight arena.

   - **Abyss dungeon, building alone (30 December 2026, asked by the team: the walls only, without monster, puzzle, mechanism or boss; checked on the server and seen with a real client in the cloud, not seen
     by the team yet; new blocks, so the same jar for everyone)**, package `dimension/abyss`; design plan approved by the team on 29 December, to be taken up for the trials and the Creature.
     - **Only in the workshop, never generated in a world** (the team's choice): no structure, no island relief. `AbyssDungeon.plan(seed)` (5 s, off the server thread, kept in memory) returns an `AbyssPlan` of
       470 x 180 x 410, rock included: `state(x, y, z)` (null = nothing), `chests` (11, placeholder loot), `stops` (21 places). 11.2 million blocks; `AbyssDungeon.rock = 3` (or `-Dtherift.abyssRock=3`) only keeps
       3 blocks of rock behind the walls: 3.1 million, nothing changes to the eye.
     - Well with five tiers, a single eye in the centre (the team refused the others), four quarters of eight rooms (`AbyssQuarters`: rifts and beam to the west, gaze and paths to the east), then under the eye the engulfed
       worlds (`AbyssWorlds`: reef, forest, crystals, knot), the nerve, the final arena (110 blocks wide) and the room at the bottom. The eye is closed and walls cut some rooms: what will open them comes with the trials.
     - **Drawing without any Minecraft class** (blocks = texts): `bash tools/abyss/voir.sh <output> <views>` gives images and the checks in 10 s (holes to the outside, overlapping rooms, access on foot). To be reused
       for any new dungeon. New room = a `room(...)`, a `link`, a decoration method. `AbyssFinish`: crumbs, lamps, plants on wrong soil, walls.
     - 17 blocks `content/AbyssDungeonContent` (flesh of the eye, nerve, black crust, walkway, rifts, swallowed bricks), abyss stone redrawn; drawings `blockbench/dungeons/abime.py`, resources
       `tools/make_abyss_dungeon.py` (after `make_dungeons.py`). Style not approved by the team yet.
     - **Prison (1 January 2027, asked by the team, approved by the team on images; seen with a real client in the cloud; new block `abyss_bars`, so the same jar for everyone; the building alone, nothing opens or closes yet)**:
       `AbyssPrison`, under the end of the nerve. Three cabins of the Albatros, from left to right Holt, Varga, Mira (`AbyssPlan.captives`: id, place, gaze), six cells already empty, and a barred balcony from which they are seen before the arena.
       - To code with the boss: stairs closed (they leave the nerve at -28 26 75) until the Creature dies, noted once per world; the three grates (plane z = 119) fall together when a living player then walks in; way out through a
         rift on the ring of nerve in the middle (-8 9 103). Residents go through `town.Captives` (`isFree`, `hold`, `release`). Cells empty and open in the other abyss dungeons, and for a resident already in town.
       - Hang nothing between the balcony and the cells. Drawn open, for a picture: `FREE=1` in front of `voir.sh`.
       - `AbyssFinish`: lone clouds of fewer than 40 blocks removed, bottom of the black pits faintly lit (`pits`). A visit place is no longer fooled by a plant (`ground`).
     - Debug: `/rift abyss build <centre>` (empty or flat world only, about 1 min 30), `visit <place>`, `check` (0 unstable blocks at the last try).

   Natural rifts disabled by default (the team's decision): without the setting, no entry on foot in survival.
   Mode without Create: written and tested on 22 December 2026, then removed the same day at the team's request. Kept outside the repository, on the team's
   PC: `C:\Users\<user>\work\rift-standalone` (branch `work`, tags `etape1` to `etape5b`) and the files
   `C:\Users\<user>\work\rift-standalone-etape*.patch`.
   - **6a written on 21 December 2026, compiled without a fix and checked on the server** (pushed to `main` at the team's
     request, commit c061b50); to be seen in game by the team (sky, fog, gravity, maps). Package `dimension/world`:
     - `RiftWorld`: key `therift:rift`, biomes, constants of the island (`ISLAND_ORIGIN` = -400 16 -384, 832 x 176 x 768;
       centre of the landing area `LANDING` at 0 114 0; colony `VILLAGE` 288 blocks to the east), registries of `CrashIslandMask`
       (density function `therift:crash_island_mask`: -10 within the footprint, slope over 56 blocks around),
       `RiftBiomeSource` (source `therift:rift`: biome `therift:crash_island` within the footprint, multi-noise elsewhere) and
       `CrashIslandFeature` (feature `therift:crash_island`, only feature of the island's biome: places the tile's share of the
       generated chunk, box limited to the chunk; tiles in a small cache of `CrashIsland`, released after their
       16 chunks; filtered lists prepared under a lock because the template fills them in an unsynchronized table).
       No more freezing of the server: the island is placed as it is explored.
     - `RiftWorldData` (SavedData `therift_world` of the dimension): markers of the island noted at generation (queue
       emptied on the server tick). `RiftGravity`: transient modifiers on the living entities of the dimension
       (gravity x 0.6, fall damage x 0.6, and since 29 December 2026, asked by the team, damage from 5 blocks instead of 3), at `EntityJoinLevelEvent`; Sable is not touched.
     - Data generated by `tools/make_rift_world.py` (do not edit the JSON files): `dimension_type/rift` (Y 0-256,
       `fixed_time` 6000, beds OK, effects `therift:rift`), `dimension/rift`, `noise_settings/rift` (no aquifer,
       riftstone, rift water), noises `worldgen/noise/rift/*`, densities `worldgen/density_function/rift/*`:
       two levels of discs (large islands around Y 105 ± 30, conical underside; small islands around Y 165),
       cut below Y 40 and above Y 200, almost absent where continents < -0.35 (abyss). Surface: rift grass
       and dirt, abyss stone under the islands, abyss in abyss stone with patches of grass, crystal
       fields in bare stone with patches. Biomes `rift_reefs`, `petrified_forest`, `crystal_fields` (temperature)
       and `abyss` (continents), without creatures for now. Ahead of 6e (to be tuned then): trees (rift,
       mist, dusk, petrified, giant pulsing mushroom as a tree), grasses, berries, bulbs, mushrooms, clusters,
       crystal rocks, ores (target riftstone and abyss stone), floating clouds and crystals (ore
       blobs placed in the air), lakes and springs of rift water. Order of the features common to all biomes
       (otherwise "Feature order cycle").
     - Client `dimension/client/RiftSky` (effects `therift:rift`): purple dome, additive trails and flashes, no
       sun, clouds nor rain; dark phase of `RiftPulse` (ramps of 40 ticks) that darkens sky, fog and
       sky light (`adjustLightmapColors`); thick fog in the abyss (`isFoggyAt`).
     - Journals: `tools/make_journals.py`, 8 written books (translatable pages `book.therift.journal_<n>.*`, FR/EN)
       in `loot_table/chests/crash_island/journals_<place>`, one pool added to the tables refuge, house,
       warehouse, warehouse_parts.
     - Debug: `/rift visit [landing|village]` (teleports into The Rift, generates the chunk), `/rift map [radius]`
       (generates 4 chunks per tick, PNG terrain + biomes in `<world>/therift/maps/`).
     - Server (21 December 2026): no data warning; map 512 x 512 around 0 0 (1,024 chunks,
       46 s): whole crash island in the centre; map 768 x 768 around 1 200 1 200 (2,304 chunks, 75 s): ~70%
       void, about fifteen large islands of 50 to 150 blocks and islets, reefs, petrified forest, abyss; no
       crystal fields in that area (large-scale temperature noise). No entry into the dimension in
       normal play before 6b (shipwreck).
   - **Overhaul of 6a (21 December 2026, asked by the team; pushed to `main` at their request, not compiled yet)**:
     first generation refused ("it looks like the End"). Style A (large spaced-out islands, `make_rift_world.py`: `big`,
     `coast`, `mask`, `surface`, `thickness`), ordinary islands brought closer (`ISLAND_LEVEL` 0.12, `ISLET_LEVEL` -0.4,
     `COAST_REACH` 5, to check on a map), all in `rift_reefs`. Dungeon biomes on giant islands
     (`world/GiantIslands`: one per cell of 2,048 blocks, radius 360-440, random biome, none less than 1,300 blocks
     from the landing area; position, biome and relief (`GiantTerrain`) drawn from the world's seed by `world/RiftSeed`, noted at
     `ServerAboutToStartEvent` (asked by the team on 22 December 2026; checked: same seed = same islands, restart included); density `therift:giant_islands`, `RiftBiomeSource` without multi-noise; debug `/rift giants`). Sky redone
     (`client/RiftSky` + `SkyTextures`, noises computed at the first render): sea of clouds at Y 12 and layer at Y 232 following the
     world's coordinates (two passes: darkening then additive light), whirl at the zenith with lightning,
     auroras, faster trails. Another version of the sky (`RiftSkyModel`) only exists in the copy on the team's PC.
   - **Parts 3, 4 and 5 integrated on 22 December 2026** (asked by the team: entering and leaving on foot, machines, creatures; the mode
     without Create, tried the same day, is not kept: Create, Aeronautics, Sable and Dimensional Sable stay mandatory).
     Came along with them: rift alloy (`AlloyContent`, `tools/make_alloy.py`, textures `blockbench/alloy`: ingot, nugget, plate,
     4 recipes at the crafting table, tags `c:*/rift_alloy`), metal of the machines and the saddle; cells, core and `cell_charge` moved
     into `dimension/content/EnergyContent` (the battery uses them; same identifiers, still in the navigation tab).
     Earlier recipes and loot unchanged, except extra blueprints in `warehouse`, `warehouse_parts` and the ruins.
     The return beacon requires the four fragments (reefs included, the team's choice of 29 December 2026) and the heart, given by the bosses (6f): in survival, no exit through it yet.
   - **Part 3, entering and leaving on foot**, package `dimension/rift`:
     - Moved from the navigation, which still uses them: `RiftShape` (and `axes`), `RiftEffects`, `RiftPassage`, `LoopSounds`,
       `PassagePayload` (registered by `dimension/network/DimensionNetwork`), six rift sounds (`SoundContent`, identifiers
       `navigation.*` kept). The drawing of the rift is `dimension/client/RiftMesh`, on the interface `RiftView`;
       `RiftRenderer` (ships, Veil's glow) and `NaturalRiftRenderer` (without Veil) call it.
     - `NaturalRiftEntity` (`therift:natural_rift`, 2.5 x 4, not saved, closing counted in world time). Attraction computed
       by the player's client (`pullLocalPlayer`), strengthened on 23 December 2026 (asked by the team): it grows from the edge of the radius
       (`PULL_EDGE` 0.02) to the grip zone (`GRIP` 4.5 blocks, `PULL_CENTER` 0.24), where the rift carries and lifts the player: no
       more escape, even running and jumping. Player under the rift or behind a wall (up to 80% of the radius): lifted over it;
       held 60 ticks within 60% of the radius (80% behind a wall): absorbed (`heldTooLong`, server). Spared, through the synchronized
       data `SPARED`: whoever has just travelled or is listening to the voice, as long as they have not left the radius; creative, spectator and
       mounts are not attracted. Measured in survival on a test client, flying forbidden on the server: still at 8 blocks, taken in
       23 ticks; running and jumping, taken from 4 blocks, escaped from 5; holes of 1 to 3 blocks, walls, walled-in player: always taken.
     - `NaturalRifts` (draw every second) and `DimensionConfig` (`config/therift-dimension-server.toml`). **Natural rifts
       disabled by default** (the team's decision): `naturalRifts.enabled = true` to enable them.
     - `RiftTravel`: player attachments `rift_entry` (entry point + bed at the time, given back on return if the player slept in
       The Rift), `kept_on_death`, `distress_ready`; `enter`, `returnHome`; 8 s without damage nor being caught again by a rift
       after a trip (you must move away from it). `SafeSpots` looks for safe places. The Rift is never erased.
     - `RiftDeath`: inventory and experience set aside on death, given back on respawn (also after a disconnection).
     - `DistressBeaconItem`, `ReturnBeaconItem` (no recipe before the workshop); texts in `tools/make_items.py` (`TEXTS`; then run
       `make_travel.py` again, which redoes the icons of the glider and the grapple).
     - Debug: `/rift natural open|attempt|status`, `/rift return`.
     - `rift/RiftVoice` (asked by the team, 23 December 2026): the final boss speaks once to each player (attachment `voice_heard`),
       5 s after the dragon's death or at the next login, in any case after the dragon's death; 4th line and chat
       line according to `naturalRifts.enabled`; natural rifts off and shipwrecks active: `message.therift.shipwrecks_awake`. Scene `client/RiftVoiceOverlay` (eye in the colours of
       `rift_creature`, lines `voice.therift.dragon_1..5` and `dragon_4_jump`), sound `dimension.voice` (`tools/make_sounds.py --only
       voice`), texts in `tools/make_items.py`. V2 (23 December 2026): music `dimension.voice_music` looping instead of the game's,
       beep `dimension.voice_letter` per letter, black mist (`SIGHT` 9 blocks) and shadow of the edges (`drawShadow`) that beat with the
       heart of the music (`HEART_TICKS` 40), field of view narrowed by 15%; player frozen (movement, view, actions, keys drop /
       swap / hotbar, inventory; pause and chat possible) and protected on the server for 760 ticks (`RiftTravel.protect`). The voice
       waits for the player to be on the ground and without a mount. The mist comes after `RiftFog` (`receiveCanceled`). Debug: `/rift voice`. Checked on a test client, a single player: scene alone
       5 to 6 s after the dragon's death in both cases, silence before, not replayed after a death nor a return to the world, captures
       at five GUI scales; sound loaded without error but not judged by ear; several players and dedicated server with a player
       not tested.
       **Other scenes** (same day, asked by the team): `RiftVoice.Scene` DRAGON (still `voice_heard`), ENTRY (first entry), DEATH
       (first death in The Rift, on respawn), ABYSS (biome `therift:abyss`), RETURN (first return), BOSS_FOREST,
       BOSS_CRYSTAL, BOSS_FINAL; once per player, attachment `voice_scenes` (1 = waiting, 2 = heard). Lines
       `voice.therift.<scene>_<n>`, sent by `VoicePayload`; the client waits for the end of the vortex. **Step 6f: each boss calls at its
       death `RiftVoice.trigger(player, Scene.BOSS_x)` for each player present at the fight**; an airborne player hears it once landed.
       BOSS_FINAL: the final boss exists in as many copies as there are abyss dungeons, it never admits defeat and calls itself infinite.
       Safety in flight (the team died from a fall, `/rift voice` launched with elytra): the client holds the player in place (`heldAt`) then gives back
       their momentum; the server gives a transient `CREATIVE_FLIGHT` (otherwise kicked), removed as soon as the player moves again (`HELD`, otherwise a double
       jump gave creative flight), and cancels fall and mid-air collision down to the ground (`AIRBORNE`).
       **Skipping a scene (26 December 2026, asked by the team)**: Escape held for 2.5 s (the team's choice); short press = pause menu (`mixin/MinecraftPauseMixin`, `keepsEscape`),
       final chat kept. `RiftVoice.skip` brings protection, lent flight and the monsters' retreat down to 2.5 s. Checked on the server (`t59.py`); key and gauge not seen
       with a real client. The vortex cannot be skipped: it hides the loading.
       **Gadgets off during a scene (27 December 2026, asked by the team)**: everything goes through `RiftVoice.stage` (voice and `DoorScene`), so a new
       scene benefits from it without doing anything. `RiftVoice.frozen`: grapple unhooked, glider folded, pearl without effect and given back, chorus fruit and wind charge without effect, item
       being used released; a new item that moves the player must read it (on the client: `SceneHold.active()`). Everything works again as soon as the scene ends on the client
       (`SceneOverPayload`, protocol 13), even if the protection still lasts. Caught in mid-flight: held in place, then slow falling 5 s and glider opened again
       by itself if they have one. The grapple does not fire during the vortex either. Test: `work/rift-barriere/g18.py`.
       Debug: `/rift voice [scene]` (does not count as heard), `/rift voice reset` (forget everything).
       **Cutscenes (27 December 2026, asked by the team, five scenes accepted by the team; checked on the server with fake players and on a drawing, not seen in
       game; network protocol 15, so the same jar for everyone)**: `rift/Cinematic` (already seen or not, launching), to be used for any new scene.
       - Waking (`dungeon/GuardianScene`: first Guardian, and `MACHINE` for the second), victory and fall of the grate (`VICTORY`), shipwreck
         (`navigation/wreck/WreckScene`), first arrival on foot (`rift/ArrivalScene`), first crossing of a rift in a ship, seated only
         (`navigation/rift/CrossingScene`). Once per player, except the shipwreck (every time); at the Guardians, if a single one has not seen it, everyone sees it.
       - The fight waits for the end of the waking; if the voice is still speaking, the Guardian sleeps until it stops (`GuardianScene.waits`). The grate falls during
         the victory scene; server stopped in the middle: it opens on return.
       - **The victory ends on the tomb** (same day, asked by the team: understand that you must go there; checked on the server and on a drawing, not seen in game): fall, grate,
         short black, then the camera enters the mausoleum up to the effigy, which stays closed; dust, blue sparks and a rumble below, no text.
         `ScenePayload.cut` = change of place under the black. To be reused to show a distant place (24 chunks at most).
       - **Missing terrain (28 December 2026, reported by the team: empty pieces of terrain as soon as the scene shows a place far from the player; measured on the server with fake players, not seen again
         on screen; network protocol 20, so the same jar for everyone)**: Minecraft only sends and draws the chunks around the player, even if the camera is elsewhere, and Distant Horizons
         leaves a void around the camera. `rift/SceneView` makes the centre of the chunks follow the camera, for any scene launched by `Cinematic.play` or `Cinematic.send`: **never send
         `ScenePayload` otherwise**. Preloading through tickets (`ChunkMapMixin`, `PlayerChunkSenderMixin`, on the client `ClientChunkCacheMixin` and `LevelRendererMixin`). The black of the start, of the
         change of place and of the return lasts as long as the scenery is not received and drawn (2 s more at most). `ScenePausePayload`: the client stops the scene at the change of place, the
         server too; not for the scenes of `Cinematic.TIMED`, where the server acts at a fixed time. The client then no longer has the player's chunks: `ServerGamePacketListenerMixin` avoids
         being kicked for flying. Distant Horizons starts where the terrain stops, only if some is missing (`DimensionDistantHorizons.fill`, not tried with a real client).
         Measured at 10 chunks of view distance, full rows around the camera, at worst (centre left on the player, then followed): climb of the temple 2, 7; summit 0, 11; tomb 2, 8; victory over the Hermit 5, 8.
         Tools: `C:\Users\<user>\work\rift-cine\run-dec` (`y2.py` to `y5.py`).
       - **Flickering with Distant Horizons (28 December 2026, the team's video on arriving at the temple; temple, Guardians, reefs, forge and
         arrival on foot filmed frame by frame with a real client in the cloud; not yet: shipwreck, crossing in a ship; not seen again by the team yet; client only, protocol unchanged)**: at the slightest redrawn block (flame, lamp), `SceneCamera.around` answered 0, DH started right against the camera and its fade erased the
         real scenery from 31 blocks. Now a chunk drawn once stays so (`remember`), and during a scene then for 3 s, `DimensionDistantHorizons.solid` turns off this fade (`vanillaFadeMode`) and
         the speed-based approach. **Pitfall**: DH draws under Minecraft, but this fade then replaces the real terrain; never make its starting distance vary from one tick to the next.
         DH also erases `vanillaFadeMode` itself at the start of each frame: it is set again in `Pass`, just before its drawing. A chunk counts as drawn when the top of its terrain
         is (`ground`), never after a delay nor by default at the start of a scene (holes at the summit and at the lake of the reefs). `LevelRendererMixin.therift$moved`: Minecraft only recomputes what is visible if the camera moves; on returning to the
         player, their terrain could stay empty until they walked.
       - **Never a cutscene during a fight** (the team's choice, 29 December 2026): only before a boss wakes and after its death.
       - **Reef dungeon (29 December 2026, five scenes chosen by the team; checked on the server with fake players and on a drawing, not seen with a real client; client and protocol unchanged)**,
         `reef/ReefScene`: discovery of the lake (`discover`, on the ground, at most 75 blocks from the middle), one scene per large valve, waking of the first Hermit preceded by a view of the whole room, victory with the lake
         coming back (skipped if it was never drained), gong and slab. `ReefScene.cue`: the water, a door or a sound waits to be under the camera (`SceneView.time`), and starts at once if nobody
         is watching any more; to be reused for anything that must move during a scene. A new filmed door = its name in `cue`, read by `ReefWorks.isOpen`.
         Touch-ups of the same day, after checking with a real client in the cloud (seen with a slow real client, not yet by the team; left: corridor not drawn yet for a moment when the grate of valves 1 and 2 falls): valves in two shots (the whole waterfall seen from the other bank,
         then the door along the axis of its corridor); light without a source (`minecraft:light`) in the gong room, placed by `ReefWorks.refresh`; the water comes back later around the glass passage; the discovery
         waits until all the scenery has been sent to the player (`received`); no banner (advancement, help) over a cutscene (`mixin/ToastComponentMixin`), so the jar must change on the players' side too.
         At a scene's change of place, the black lasts until what the camera sees has been drawn once (`SectionWatch`, scene stopped; 3.5 s at most, 1.2 s if the new shot is less than 96 blocks away), and no longer until "everything" is
         redrawn; a scene that opens on distant scenery starts with a change of place (`cut` 0, `Entry.CUT`), like the discovery.
         **Doors that rise into the wall (same day, the team: "the door just disappears"; video approved by the team; checked on the server and with a real client in the cloud; protocol unchanged; left: large door at the bottom half dark at the start of its shot)**: `ReefGates`, for every door in the plan's
         list, with or without a scene, except the slab and the cracked wall: creak (14 ticks), then rise of 2 to 3 s. The door you see is made of `block_display` (label `therift_gate`, never read again after a
         restart); in their place, barriers keep the passage closed, fade from the bottom and let the client draw the corridor. A solid lintel is needed above. Nobody within 150 blocks: opened at once.
         Closing always immediate. In a scene, `ReefWorks.raise(..., true)` prepares it
         under the black, otherwise the change of light shows. **Pitfall**: a `block_display` always draws the same variant and has a single light: the shell pattern is a state (`SluiceBlock.SHELL`).
         Next batch (same day, seen with a real client in the cloud): `ReefWorks.lamps` lights the front of the large door at the bottom (`minecraft:light`, removed as soon as the water rises again); at the end of the
         temple's summit, the village shot shows the whole ruined town from the south-east, then approaches the forge. The glass passage of the lake is only placed after the victory.
         **Pitfall**: never wait for the drawing of terrain beyond the view distance minus 2 chunks, it never comes. Cloud client (view 12): the black goes to the end of the delay, not everything is drawn yet; `PLACE` brought from 100 to 70 ticks, not filmed again.
         Debug: `/rift scene reef_discovery|reef_valve_1..3|reef_lake|reef_gong`. Replaying a valve after draining the lake leaves a ring without water around the temple: `/rift reef rebuild` afterwards.
       - **More cutscenes to plan** (asked by the team) for the important elements to come: to be proposed to the team with each dungeon, boss or big step;
         the end of a victory scene shows where to go next.
       - `ScenePayload.Entry`: fade, clean cut or exit of the vortex (the scene starts under its flash). Player seated on board: `CameraMixin` cancels
         the tilt that Sable gives the camera. Before choosing a viewpoint, check the blocks (`Cinematic.open`) **and the ships**, which are not blocks.
       - Debug: `/rift scene guardian|machine|victory|arrival|crossing`; shipwreck: `/rift wreck force`. `/rift voice reset` forgets them too.
       - Slow PC (same day, defects seen on a real client at 2 frames per second; fixed, checked by computation with the real code, not seen again on screen):
         `SceneCamera.advance` recognizes a slow PC (two frames in a row of more than 2 ticks) and then catches up at once; smooth picture: never more than 40%
         of acceleration. The scene follows the world's time. At 20 frames per second or more without a hitch, path identical to the previous one. The vortex's flash stays
         full until the first frame of the scene (`RiftPassage.uncover`). Measure: `work/rift-cine/sim` (`Lent.java`).
       - Not seen: passage from the vortex to the scene and fades on a real client, sounds, Escape held by hand. Tests and images: `C:\Users\<user>\work\rift-cine\run-dec`.
       Checked on a test client, one player in survival, flying forbidden on the server: held without moving, elytra
       still deployed afterwards, no damage at the first contact (the same dive without the voice kills), a later fall hurts. Not tested:
       several players, dedicated server, boss scenes triggered by a real boss.
       Fixed the same day (the team: scene DEATH 2 min 20 after a death in the void): the 5 s wait restarted from zero at each check while
       airborne, so it never ended when running and jumping; it now goes on, and the voice starts at the first contact with the ground (`settled`).
       Jump into the void while the scene opens: `LEAPING` gives the transient flight 30 ticks later; `released` (client) refuses creative
       flight on the double jump right after the scene. **Minecraft's limit** (seen in tests): with `allow-flight=false`, more than 133 ticks in the air
       in The Rift (falling into the void included) = kicked by the server.
     Checked with a real client before the removal of the mode without Create (rift, attraction, vortex, arrival, death, respawn at the colony and at the bed,
     disconnection alive, dead and during the vortex, restart, beacons, return with a blocked entry point). Not tested: two players, random draw over time, real dragon.
   - **Shipwreck of the ships (6b, 23 December 2026)**, package `navigation/wreck`, navigation config `shipwreck`; step approved by the team on 23 December 2026 ("6b is finished"), on `main` (2c0c14d):
     - `Shipwreck` (rules, descent, expedition, rescue), `LandingPlan` (place and resting height), `WreckNail` (nailing),
       `ShipwreckData` (SavedData `therift_shipwrecks`). Shared chance 2%, +1% per successful jump, 50% at most. Neither failure nor increase:
       option off, dragon not dead, expedition in progress, ship larger than 128 x 128 x 110 or no room left on the landing area.
     - **Without a crew, never a shipwreck, but the chance goes up** (the team's decision): `judge` counts the living players on board at the moment
       of the jump, after the death of the standing passengers. `/rift wreck force` ignores the chance and the crew, not the other conditions.
     - Secret draw in `openDeparture` (chunks of the landing area preloaded), kept in memory until the jump. `Outcome.silent`: nothing is said
       on board before the vortex turns red (`PassagePayload.wreck`, `RiftPassage.red`, between 3.1 and 3.6 s, when the glass shatters).
     - Setting down: level, at the nearest quarter turn, aligned with the grid, height computed per column from the collision shapes.
       Vortex of 8 to 15 s, rift 45 blocks higher, descent at 14 blocks/s at most then braked (5 s). The footprint of each wreck is
       saved: the place stays taken even when it is unloaded.
     - Nailing: mark `therift_wreck` in `ServerSubLevel.getUserDataTag()` (saved by Sable, follows the jumps), fixed link with the
       world recreated if missing, put back in place if the wreck moves by more than 0.01 block. Pieces: `SubLevelHeatMapManager.addSplitListener`
       is called just before the piece is created; `getSplitFromSubLevel()` is erased on the next tick. Step 6g: `Shipwreck.release`
       (does not release the detached pieces, which are separate sub-levels).
     - Expedition: members on board or entered on foot (`dimension/api/RiftEntryEvent`); a living member outside The Rift leaves it; offline
       `offlineDays` at most. A single rescue rift every 5 s per anchor, open for 30 s, on the player's side (the anchor is
       in front of them). `DistressBeaconEvent` opens the aimed anchor and the departure anchor (the nearest within 96 blocks at most).
     - Debug: `/rift wreck status|force|chance <n>|end|release <ship>` (`force` no longer waits for the dragon's death since 27 December 2026; an
       expedition in progress still blocks it: `end` first); `/rift velocity` also gives the centre of the plot.
     - Measured on the server: shipwreck from the Overworld and the Nether, bottom of the hull in exact contact with the ground (Y 115.0), pushes of 60 blocks/s, TNT,
       restart, unloaded chunks and ship cut in two: 0 movement; server stopped in mid-descent: set down at the restart;
       mothership with its daughter. On the client: seated and standing in Creative, no damage, leaving the seat without being thrown, disconnection on board,
       rescue by a player who is not the owner of the anchor.
     - Propeller and balloon running on a wreck: 0 movement; once released, it takes off.
     - Not tested: several players at the same time, T3 emitter in survival, failure of the
       move to The Rift (cells returned), entirely full landing area, fleet recall, sounds by ear.
     - Limits: a wreck taken apart (block by block or with the assembler) and rebuilt is no longer nailed, but neither flies nor jumps; the voice's scene protects for 38 s, rifts included
       (a rescue rift opened during that time does not take the player).
     - Tools: `make_items.py` and `make_travel.py` import numpy and PIL without using them; missing from the team's PC, two empty modules in
       `PYTHONPATH` are enough.
     - Seen once: test client that does not start ("Found unused register callbacks", Create); launched again without changing anything, it started.
   - **Ships assembled with the Physics Assembler (23 December 2026, asked by the team)**: the whole mod gone over with the real lever, on Claude's ships and
     on the "Airshark" (2,804 blocks, steam-powered, another player's schematic: test copy only, **never put it in the repository nor the jar**).
     Not seen again by the team yet. Captures: `docs/captures/assembler_*.png`.
     - The assembler goes through the same Sable code as `sable assemble`: block entity copied, `Clearable` emptied, old block replaced by
       air (`onRemove`). Disassembling destroys the sub-level (UUID and `user_data` lost), turns the blocks (`rotate`), and is only possible near the
       ground. The identity `VSX-XXXX`, the learned anchors, the fleet and the cells live in the blocks: they survive.
     - Rules for a new block: items inside = `Clearable`; orientation = `rotate` and `mirror`; never put its own block back in
       `onRemove`; block with a fixed record = tag `non_movable` (`data/create` and `data/simulated`).
     - Fixed: contents of the machines duplicated; drill badly turned; T1 and T2 anchors carried off while losing their record (they stay on the ground); connector
       anchor become fixed again after disassembly (`MobileAnchors.landed`); docked connector duplicated when taken apart or broken
       (`RiftConnectorBlockEntity.updateBlock`); ship recalled from afar never sucked in, its rift being outside the active chunks
       (`JumpService.keepDepartureLoaded`, at each charge and rift).
     - Wreck taken apart: no longer nailed, its place is freed, the expedition goes on. Rebuilt: neither flight nor jump.
     - Not fixed, outside the mod: a few redstone components of the Airshark drop in duplicate at each assembly or disassembly.
     - Testing pitfall: placing a Create schematic removes the water from the blocks (empty boiler); propellers become entities, the number of blocks goes down.
     - Theft of an anchor (confirmed in game then fixed): an anchor on the ground that has an owner only leaves with a ship if that owner (or an op in
       creative) assembles; otherwise it stays on the ground and a message says so. `navigation/anchor/AnchorAssembly`, plugged in by three optional mixins
       (`mixin/PhysicsAssembler*`): the assembler has its own sorting of blocks and does not use Create's `BlockMovementChecks`. Not tested:
       assembler operated by a deployer, anchor glued to a Create contraption.
     - Displayed price = CU really withdrawn (`RiftGeneratorBlockEntity.billed`): the cells are emptied whole, a reinforced one may give more than the
       price. Checked identical on console, jump message, CC, Display Link and Jade.
   - **Tests with two players (23 December 2026, asked by the team)**: local server and two test clients, players in survival. Not seen again by the team yet.
     - Good: jump seated or standing, view from the ground, shipwreck with two, death and colony, beacon, rescue through the anchor, second ship never diverted,
       expedition finished when the last one left (risk at 2%), voice and chat line once each, generator opened by two (12 cells before and after),
       private anchor, docked daughter carried off by the mother, departure and recall of the daughter, flight of a single player suspended then given back.
     - Fixed, reconnection on board after a change of world: Sable keeps an outdated login point and the player came back in the void.
       `navigation/warp/LoginPoints` erases the one of the world left behind.
     - Fixed, announcements cut off at the edges of the screen: `client/RiftBanner` (packet `BannerPayload`) replaces Minecraft's subtitle.
     - Fixed, passengers of a docked daughter ship never warned (countdown, vortex, success): `Passage.aboard` also counts the
       ships carried along (`ShipGroup.carried`).
     - Standing on a daughter ship carried along, you die too (the team's agreement), with "Sit down" and the alarm before; same exemptions, T3 emitter of
       the one that jumps. `RiftPassengers.isAboard` says who is on board: seat, ship tracked by Sable, otherwise block at the feet (ladder), block under
       the body, side touched. On the ground against the hull or on a ship that stays, you are neither killed, nor carried off (`SableShipWarpService.leftBehind`),
       nor counted in the crew of the shipwreck. Checked: standing, seated, T3, quay, same world and Nether, shipwreck, ship alone, Airshark (1,126
       places out of 1,128 without Sable's help, edges and wings), "rift lost" and "rift closed" on the daughter.
     - Outside the mod: staying still on the ladder of a flying ship gets the player kicked ("Flying is not enabled") if the server
       forbids flying; Minecraft does not see Sable's ladder.
     - Fixed, state of the generator sticking out of its window (`CreateStyle.fitted`).
     - Outside the mod: on board a flying ship, Jade sometimes shows another block than the one aimed at; the client sometimes crashes at startup
       ("Trying to access unbound value", NeoForge), launching it again is enough.
     - Testing pitfall: two players in the same spot get in each other's way when clicking; the voice freezes for 38 s; an RCON answer that is too long shifts the following ones.
   - **Nobody flies in The Rift (23 December 2026, asked by the team)**; not seen by the team yet. Merged with the temple (network protocol 17):
     - Players, `dimension/rift/NoFlight`: elytra refused on the client and on the server by the mod's first mixin
       (`team.useless.therift.mixin.PlayerGlideMixin`, `therift.mixins.json`; NeoForge has no event at the start of gliding), in Creative too;
       flight given by a mod in survival cut off (attribute `CREATIVE_FLIGHT` multiplied by zero, `mayfly` removed, noted in `flight_lent` and given back
       on leaving). The voice's right `voice_hold`, Creative, Spectator and the ray are not touched.
     - Jetpacks that push the player without a right to fly: no generic block, item tag `therift:no_flight` (armour taken off and put back
       in the inventory, right click refused; not the Curios slots). Vehicles: entity tag `therift:grounded_mounts`. The entries
       (Create Jetpack, Mekanism, Immersive Aircraft) are optional and have not been tried with these mods.
     - Ships, `navigation/wreck/GroundedShips`: lift and thrust cut at each physics step (`ForgeSablePrePhysicsTickEvent`), without
       nailing. Propellers and balloons: groups `PROPULSION` and `BALLOON_LIFT` emptied before being applied. Sails and levitite, already applied: Sable's
       force tracking (`enableIndividualQueuedForcesTracking`) gives their detail, the opposite is applied. Exceptions: descent of the
       shipwreck, released ship (`therift_free` in `user_data`, set by `release`, erased outside The Rift or when nailed).
     - Messages: one chat line per player at their first entry (attachment `no_flight_told`), after the vortex and the voice
       (`RiftVoice.quiet`). Action bar at each blocked try; the double jump is seen on the client (`client/NoFlightClient`, from the
       synchronized modifiers of `CREATIVE_FLIGHT`). On board a ship: 3 s after sitting down (Minecraft writes in the same place first), when assembling with levitite, when
       a propeller or a balloon starts, 10 s at least between two; on a wreck, "Wrecked ship, nailed to the ground".
     - Config: `noFlight.players`, `noFlight.mounts` (dimension), `theRift.groundShips` (navigation).
     - Measured: propeller at 256 rpm 19 blocks/s upwards in the Overworld, falls in The Rift; balloon likewise; levitite: straight descent at
       0.65 block/s (its friction remains), without moving forward despite a propeller; restart; full seated shipwreck. Client: elytra and rocket, arrival while
       gliding, attribute and `mayfly` removed then given back, voice in the air, ray.
     - Not tested: wheeled vehicles of Offroad, symmetrical sails, recoil of the potato cannon (direct thrust, not cut), real jetpack,
       flight ring or vehicle mods. Limit: a ring removed in The Rift still gives flight back on leaving if its mod does not take it back.
   - **Part 4, machines**, package `dimension/machine`, plugged in by `MachineContent`:
     - Energy in whole **mCU** (1 CU = 1,000). `EnergyNode`: contract of a connected block entity; `RiftNetworks`: conduit
       networks kept in memory per world, redone only when a neighbouring conduit, point or chunk changes
       (`RiftNetworks.changed`, to be called in `onLoad` and when a new point is removed). Only reads loaded chunks. At each
       tick: sources then batteries to the machines, in equal shares, then surplus to the batteries, within the limit of the
       weakest conduit. Two machines side by side without a conduit exchange nothing.
     - `MachineBlockEntity` (base: items, energy, state, screen, hoppers: inputs everywhere except below, outputs below),
       `CondenserBlockEntity` (ambient flux, combustion, repair), `BatteryBlockEntity` (the reserve is the charge of the
       cells; automatic output of the full ones only), `ProcessorBlockEntity` (crusher, press, mixer, workshop: energy
       paid as the work goes, ingredients taken at the end in one go with the outputs), `DrillBlockEntity`. `MachineKind`: number and
       place of the slots; shared menu and screen `MachineMenu` / `client/MachineScreen`.
     - Recipes `therift:crushing|pressing|mixing|workshop` (`MachineRecipe`: `ingredients` with `count`, `fluid`, `results` with
       `chance`, `fluid_result`, `energy` in CU, `duration` in ticks), in `recipe/machine/<type>` (apart:
       `recipe/crushing/raw_rift` and `recipe/mixing/rift_core` already exist for Create). `MachineRecipes.EXTRA`:
       recipes translated from another mod. No cell recipe of our own: the workshop reads Create's.
     - Package `team.useless.therift.create` (`RiftCreate`, called **before** `RiftDimension.register`): converters
       (`MachineContent.converters` replaces the inert blocks) and `CreateRecipes` (crushing, milling, pressing, mixing,
       mechanical crafting up to 12 items; since 23 December 2026, compacting and sequenced assembly, see below).
     - Blueprints: `neoforge:components` ingredient in the recipe, given back by `BlueprintItem`. Chests: `warehouse` (condenser,
       battery), `warehouse_parts` (conduits), `chests/ruin` (press, drill, one chance in two). Crusher, mixer and workshop:
       `/give` or creative until the bosses (6f). Converters: no blueprint.
     - Marker `therift:condenser` of the island replaced when placed by the broken-down condenser (`CrashIsland.replacement`); an island
       already generated does not have it.
     - Config `machines` of `therift-dimension-server.toml`. Debug: `/rift networks`. JEI and Jade: `dimension/compat`.
     - Checked: see the tests of the step's report (energy conservation, restart, unloaded chunk, hoppers, drill,
       spawn protection, efficiency 0.5625 of the double conversion, 500 conduits and 50 machines in 0.03 ms per tick, screens and
       animations seen on the client). Not checked: sounds by ear, area protection mods, several players.
     - **Check of 6c and 6d (23 December 2026, asked by the team)**, steps closed by the team the same day:
       - Survival in The Rift, before: no ender pearl, lava, nor Minecraft cobblestone, so no core, piston nor quartz, and
         battery, press, crusher, workshop, converters and return beacon impossible, even after the bosses. Now, a crystal and a core
         guaranteed in each of the two `warehouse` chests; core at the mixer (`mixing/rift_core_from_crystals`: 4 dusts, 1 crystal, 2 embers);
         crusher: andesite (30%) from the three cobbles, quartz from the sand (25%) and the crystal sandstone; tag `therift:cobblestones`, cobbles
         in `stone_crafting_materials` and `stone_tool_materials`, recipe `piston_from_rift_cobblestone`. Everything is in
         `tools/make_machines.py`. An island already generated keeps its old chests. Recipe of `rift_glider`: see the end of 6e.
       - Press: Create's compacting recipes without fluid and with a single ingredient, then 4 or 9 identical items (`packing`), except items that have a
         pressing recipe (an ingot gives a plate, never a block). Workshop: sequenced assembly without fluid, ingredients of all the loops at
         once, main result with its chance, scraps lost.
       - Fixed when assembling a ship: items waiting in the drill and parts already placed in the broken-down condenser duplicated
         (`clearContent`). **Pitfall**: `CompoundTag.putIntArray` keeps the array itself; pass a `clone()`, otherwise `clearContent` also empties the copy.
       - Checked: server (conservation, flow rates, sharing, cut-off, hoppers, drill, restart, unloaded chunk, converters 0.5625, machines
         running on board a ship); client (screens, Jade, JEI, repair in survival in the colony, screen opened on board). Not checked: sounds,
         area protection mods, several players, full survival game (progression computed from the recipes and the chests).
       - Testing pitfall: a machine placed by `/setblock` with NBT without `items` also ignores `energy` and the tank.
     - Screens of the machines in Create style (23 December 2026, the team did not like the old purple and chose mock-up B): `MachineScreen`
       176 x 190, brass strip, grey panel, light foot, tube gauge, yellow arrow, state at the bottom of the panel. Palette copied from `CreateStyle`
       (the dimension does not import the navigation). Slots in `MachineKind`. Preview drawn by the screen's real code, without launching Minecraft:
       `C:\Users\<user>\work\rift-standalone-outils\ecrans` (`run.sh`), image `docs/captures/ecrans_machines_style_create.png`. Not seen in game yet.
     - Testing pitfall: two full servers at the same time from the same folder crash (Sable's native library locked).
   - **Part 5a, peaceful creatures**, package `dimension/entity`, registry `RiftCreatures` (types, attributes,
     spawning, eggs, food, saddle). Models, textures, loot, recipes, tags, texts: `tools/make_creatures.py` (reads
     `blockbench/creatures`, writes `client/CreatureMeshes`); code animations in `client/CreatureAnimations`. Dev showcase kept.
     - `GroundCreature` (edge safeguard): `rift_gleaner` (breeds with `shard_wheat`), `crystal_turtle` (shears: 1-3 shards,
       regrows in 6,000 ticks; `shadow_root`). `SkyCreature` (flyers, without gravity, attached to a point): `rift_firefly`,
       `prism_moth`, `isle_glider`, `sky_whale` (one per area of 512 blocks, noted in `RiftWorldData.whales`, goes through everything).
       `cloud_bird` (lays `cloud_egg`, seeds `shard_wheat_seeds`), `rift_fish` (bucket, fishing through `loot/RiftFishing`).
     - `rift_ray`: one berry in three tames it; saddle; flies where you look (~7.6 blocks/s), 90 s of stamina, gauge in place of the
       experience; exhausted, it lands by itself on the nearest island, otherwise glides; never goes below Y 24; you cannot dismount
       above the void. Movement computed on the rider's client.
     - Pitfalls: `isNoGravity()` must stay true for a flying mount, otherwise a server without `allow-flight` kicks the rider;
       rift water has its own `FluidType`, so `isInWater` / `isEyeInFluid` are overridden in `RiftFish`.
     - Spawning: table `SPAWNS` of `tools/make_rift_world.py`. Animals mostly come at generation and renew very
       slowly, as in Minecraft; a region already explored receives almost none.
     - 16 px icons redone on 23 December 2026 (meats, fish, egg, bucket, saddle; `ICONS` of `tools/make_creatures.py`), approved by the team on 24 December 2026;
       cries: see the sounds.
   - **Part 5b, hostile creatures**, same package, base `RiftMonster` (flyers: `FloatingMonster`, straight line
     to a point, without path finding). Forest: `petrified_sentinel`, `crystal_bramble` (buried, 1 s of warning, 2 s
     of immobilization applied by the held player's client, like a cobweb), `bark_larva`; crystals: `shard_swarm`,
     `prismatic_strider` (climbing), `crystal_shooter` (aiming line frozen 10 ticks before the shot, projectile `CrystalSpike`);
     abyss: `abyss_prowler` (transparent from afar, leap), `void_jelly` (levitation 1.5 s + slow falling, never above the void),
     `torn_shade` (jumps of 14 blocks at most, always onto a full block).
     - Spawning (`RiftMonster.canAppear`): dungeon biomes only, never on the crash island; it is always day, so a
       rarity of our own and a local cap within 64 blocks (`monsters.maxNearby`, 12 in the dark phase, 6 otherwise). Dark / light frequency measured: 1.8 to 2.2.
     - Config `monsters`: `healthFactor`, `damageFactor`, `maxNearby`; applied when the creature enters the world.
     - 100 creatures fighting: 5.0 ms per tick instead of 1.6.
   - **Creature settings (22 December 2026, the team's feedback in game)**:
     - Crash island: only what flies (`rift_ray`, `cloud_bird`, `rift_firefly`, `prism_moth`, `isle_glider`, whale). `HERDS`
       of `tools/make_rift_world.py`: share of the chunks that receive animals at generation.
     - Number: groups reduced; cap per species (`RiftCreatures.roomFor`, within 64 blocks of the spawn point; `roomInSky` for the
       flyers, within 128 blocks of the player; spawns over time only, never at generation); cap of the hostiles counted within 64 blocks instead of 48, plus three times that number in all within 128 blocks of the player
       (`monsters.maxNearby` keeps its values), rarity 20 instead of 12.
     - Knockback when hit: resistance of the sentinel 1 -> 0.4 (it did not move back at all), turtle 0.4, whale 0.85; flyers no
       longer steer for 8 ticks after a hit (`Flight.thrownBack`), otherwise their flight erased the momentum. The bramble, rooted, does not move back (the team's choice).
   - **Ruins specific to each biome (22 December 2026, asked by the team)**: `world/BiomeRuinFeature` (feature `therift:biome_ruin`,
     configuration `type` + optional `loot` table), 18 types: islands (`airship_wreck`, `camp`, `standing_stones`), reefs
     (`aqueduct` that pours rift water, `terrace_shrine`, `buried_statue`), forest (`watchtower`, `ossuary`, `fallen_avenue`,
     `graves`), crystals (`obelisk`, `observatory`, `buried_stair` only in the dunes, `geode_altar`), abyss (`broken_bridge` at the
     edge of the void, `oozing_altar`, `cages`, `palisade`). Footprint checked (ground everywhere, slope bounded), foundations down to the ground, nothing
     placed if the ground is more than 8 blocks away. Rarities (`BIOME_RUINS` of `make_rift_world.py`) tuned over areas of 512 x 512 (seed
     2026: 8 to 30 ruins of the biome per area); common ruins (`RuinFeature`) moved to one in 30 chunks. Loot per biome
     `loot_table/chests/rift_ruins/<biome>` (follows the curve of the ores, one chance in four to also draw `chests/ruin`).
     Debug: system property `therift.logRuins` (one log line per ruin). Not seen in game yet.
     **Ruins turned into structures** (that same evening, asked by the team: `/locate structure`): `world/RuinStructure` (type
     `therift:ruin`, piece `therift:ruin` saved with type, loot, materials, origin, seed; `postProcess` calls
     `BiomeRuinFeature.build` / `RuinFeature.build` once, when the starting chunk is decorated, trying 9 points within
     4 blocks at most then a steeper slope). 23 structures `worldgen/structure/ruin_<biome>_<type>` (biomes `isles`,
     `reefs`, `forest`, `crystal`, `abyss`; `common` = common ruin in the biome's materials), one `structure_set`
     `ruins_<biome>` per biome (a single draw per cell: no overlapping ruins; spacing `RUIN_SET_SPACING`, weights
     in `BIOME_RUINS` / `COMMON_RUIN_WEIGHT`), tags `#therift:ruins` and `#therift:ruins/<biome>`. No ruin feature left
     in the biomes (the feature classes stay registered). `findGenerationPoint` tests the biome first
     (cheap), then the terrain column (void, water) and 8 heights around: without this sorting the generation was 7 times slower.
     Checked on the server (seed 2026): `/locate` answers for the 23, ruin really placed at the given point (4 blocks at most),
     nothing floats, about 5% of structure points where nothing could be placed.
   - **Varied stone arches (27 December 2026, asked by the team, mock-ups approved by the team; checked on the server and on a drawing, not seen in game, areas
     never explored only)**: `StoneArchFeature` has nine shapes (`Shape`: round, bridge, double, eye, trunk, broken, row, tripod, cascade) and five
     materials (`Style`: islands, reefs, forest, crystals, abyss; before: islands and reefs only). Cascade: islands and reefs only. Random size and
     orientation. Setting `ARCHES` of `make_rift_world.py`: share of candidate chunks, only one of two neighbours is kept, so two arches almost
     never touch. Measured: 133 arches over five areas of 384 x 384 (162 spots with the old rule), neighbour at 41 blocks (median), 23 at least;
     12 cascades out of 12 flow into their basin without a leak. **Pitfall**: a water channel traced diagonally does not flow, the cells must touch by
     a side. Tools: `C:\Users\<user>\work\rift-arches` (`lance.sh`, `cartes.sh`, `ext.py`, `vue.js`, `eau2.py`), images `docs/captures/arches_*.png`.
   - **Ash dunes of the petrified forest (27 December 2026, asked by the team, approved by the team on images; checked on the server and on a drawing, not seen in game, areas never explored
     only)**: `GiantTerrain.ashDunes` ripples the ground (crests about every 42 blocks, facing the wind `WIND_X` / `WIND_Z`), `world/AshDunesFeature` (feature
     `therift:ash_dunes`, last) softens the steps with the 8 thicknesses of `rift_ash_layer` and piles the ash against trunks, rocks and ruins, further
     behind them. No dunes around the dungeon's tree: the dungeon reads `GiantTerrain.calmForest`, the relief without dunes; `DungeonSite.covers` = cell
     of the plan. Minecraft refuses spawns on more than one layer: ground hostiles and peaceful ones go through `entity/AshGround`. Measured: generation
     17 to 20 s against 19 before for the same area, no visible join between chunks, a single floating layer out of 70,000, `rebuild` without a cliff seen.
     Tools: `C:\Users\<user>\work\rift-cendres` (`controle.js`, `zone.sh`), images `docs/captures/dunes_cendre_*.png`.
   - **Reefs, former seabed (27 December 2026, third version accepted by the team on images; checked on the server and on a drawing, not seen in game, islands
     never explored only)**: the final boss tears off pieces of worlds, the reefs were a seabed.
     - `world/ReefTerrain`: all the relief is a function of (x, z) and the seed. One large sea guaranteed, 0 to 7 others, all drawn at random per island
       (`make`), dry beds, a stream towards the void on some of the islands. `t`: 1 in the middle of a sea, 0 at the shore. Two seas of different levels stay
       separate; 40 islands checked, no rim lower than the water. Place of the future temple kept free (`DUNGEON`).
     - `world/ReefSea` places the water right after the caves (`mixin/CarversMixin`): later, it cut the arches and plants of the neighbouring chunks.
       The water is still: 1.4 ms per tick over the whole island, generation no slower than before.
     - `ReefDecorFeature` (giant corals, ponds, seaweed, groves), `ReefRuinStructure` (ship, whale, port), `content/ReefContent`, resources by
       `tools/make_reefs.py`. Sand at the edge of the seas, golden moss elsewhere (the team's choice).
     - Density set by the team: 174 arches per island = too crowded, 32 = too empty, about 80 kept. No arch on a whale (`nearWhale`).
     - Seven creatures (`entity/ReefCreatures`, `client/ReefClient`) replace the old ones in this biome, except the ray and the sky whale:
       `tide_grazer`, `air_minnow`, `coralback_turtle` (goes from sea to sea), `mist_seahorse`, `lantern_jelly`, `rift_moray` (bites within 2 blocks), `reef_angelfish`
       (3 coats, bucket, fishing). Models and `ReefModels` by `tools/make_reef_creatures.py`. Provisional sounds (cries of other creatures); the jelly does not really
       light the water. Not checked: bucket and fishing by a player, breeding, rendering in game; a turtle may stay stuck against a relief.
     - Trees and light (same day, the team's feedback in game; checked on a drawing, not seen in game): groves set back to the density of the first version
       (`ReefTerrain`, 1,538 trunk feet against 1,005 and 1,360 in the first version). `client/ReefLight`: sky, fog and shadows lighter in
       this biome only, in the calm phase and without a storm, 2 s fade; also works in islands already generated. Coral turtle: weight 4.
     - Fallen trees (same day, asked by the team; checked on the server and on a drawing, not seen in game): `ReefDecorFeature.fallen`, `ReefTerrain.fallenTree`, wood of the
       standing trees; broken above its stump, uprooted, or old mossy 2 x 2 trunk. 104 on the control island, in the same groves.
     - Water (same day, asked by the team, "amethyst" colours chosen by the team; compiles, seen in game by the team: underside "not bad", surface redone since, not seen again yet; effect on the frame rate
       not measured), reefs only, islands already generated included. `client/ReefWater`: surface through `renderFluid` (drawing of 8 x 8 blocks, lines never interrupted after a capture by the team, colour and transparency according to
       the depth, foam at the edge); flowing water keeps Minecraft's drawing, tinted. `client/ReefUnderwater`: view at 62 blocks (24 before), bottom lightened, reflections, rays,
       dust; almost off in the dark phase. Textures: `tools/make_reef_water.py` (numpy and PIL), after `make_terrain.py`.
       **Pitfalls**: `renderFluid` runs off the main thread; at the stage `AFTER_CUTOUT_BLOCKS`, take `getModelViewMatrix()`, the `PoseStack` is empty.
     - Test tools: `C:\Users\<user>\work\rift-recifs` (`ETAT.md`, `lancef.sh`, `generef.sh`, `fusion.py`).
   - **Temple of the starting island and forge of the village (27 December 2026, asked by the team, exterior approved by the team on images; checked on the server without a client, new world
     and already explored world, not seen in game; network protocol 16, so the same jar for everyone)**: glider and grapple are now only crafted at the ember forge of the workshop
     (recipes at the crafting table and at the workshop machine removed), relit by the ember heart. **No line of the façade changes without the team** (since 31 December 2026: the Temple of the Hearth, see below, in place of the giant's face).
     - Package `dimension/temple`: `Temple` (puzzles, fires, rooms, pedestal, summit, forge), `TempleData` (state: event -> time; a single temple per world),
       `TempleLayout` (reads `data/therift/temple/layout.json` and the masks `*.bits.gz`), `TemplePipes`, `TempleScene` (two cutscenes), `EmberForgeMenu`.
       Blocks `content/TempleContent`; creature `entity/StoneWatcher` (durations of the gestures at the top of the class), model `stone_watcher` by `make_guardian.py`.
     - The temple is part of the island's tiles: `tools/temple/*.js`, called by `make_island.js`; blocks and texts by `tools/make_temple.js`. The mask
       `changed.bits.gz` serves `/rift temple build`: it only replaces the cells that differ from the old island. Any touch-up of the tiles: run `make_island.js` again.
     - Walls unbreakable and grapple off until the forge is relit (`Temple.isInside`, `isProtected`, plugged into `DungeonRules`). Blocks placed by a player can be broken.
     - Commands `/rift temple status|visit|check|build|reset`: level 4 and `debug.testCommands = true`, `build` included (to run once per already explored world).
     - **Pitfalls**: the forge is placed at the very end of the village (`k.poseForge`), otherwise the random draw changes all the houses; never place a block in an
       unloaded chunk (`ready`), the server freezes.
     - Measured: 2 to 4 ms per tick, `build` 23 s. A 49 ms tick right after a long trip comes from Minecraft's unloading of the chunks, which only uses spare time.
     - Provisional: sounds of the watcher and the forge (existing sounds). Not seen: rendering, screen of the forge, cutscenes, difficulty, jump on the clouds by a real player.
       The village is out of sight in the summit scene. Test tools: `C:\Users\<user>\work\rift-temple` (`lancef.sh`, `a*.py`, `bot/`).
     - **V2 (same day, the team's feedback after their visit; rooms approved by the team on images, checked on the server with fake players, not seen in game; protocol 18)**, replaces what contradicts it
       above:
       - No more statues on the forecourt nor teeth. Path: from the airship's nose to the temple by the north, halfway between the edge and the crash area; `voie.js` touches no
         built column (the old route ripped the nose open). Interior redrawn on an eight-block grid, with 22 `temple_*` blocks (`tools/make_temple_blocks.js`,
         textures `blockbench/temple`); `habille()` of `interieur.js` chooses the block according to its place. **Sculpted brass: always alone, never in a line nor a plate** (the team).
       - **No puzzle already seen in a dungeon** (the team's rule; showing the bosses' signs, yes). The pipes (`TemplePipes`) are replaced by `TempleFlame`: carry an
         ember from brazier to brazier (8 s, running uses it up three times faster), two draughts put it out. Flame in hand: `client/CarriedEmber`, `EmberPayload`.
       - Heart room in a glass lantern under the island, visible from below, unbreakable forever (`TempleLayout.Shell`): you never get in from outside.
       - `/rift temple build` also updates the old temple (`update.bin.gz`, written by `tools/temple_update.js` from the old tiles: only replaces a block known from an
         old version, 35 s). A finished puzzle stays so: `/rift temple reset` to play again. No micro-island above the temple (`MicroIslandFeature`).
       - **To run again after any touch-up**, in `C:\Users\<user>\work\rift-temple`: `suite.sh` (including `intact.js`: zero blocks of the village changed), `flot.js` (escaping water),
         `routem.js`, `marche.js`, `lumn.js`; then `make_island.js` and `temple_update.js` (old tiles: `v2_tuiles`, `v1_tuiles`, `avant_tuiles`). Tests: `c1.py`, `b8.py`, `b9.py`.
     - **Feedback on V2 (same day, first batch; checked on the server, not seen in game)**: paved road from the crash area to the airship's nose (`route` of `voie.js`, without braziers;
       the temple's path stays apart). `index.js` ends with `menage`: no foliage without a trunk, no stump, no floating piece of terrain; `amincir` removes the thin columns of the cirque.
       The draughts carry the player to the end of the corridor (`TempleFlame.PUSH`, velocity packet at each tick), without damage. Final steps two blocks thick.
       Check: `ctl.sh`, including `flotte.js` (detached pieces).
     - **Second batch (same day, asked by the team; checked on the server with fake players, images of the camera's path checked, not seen in game; protocol unchanged, already
       explored world: `/rift temple build` to run again)**:
       - `TempleDoor`: 11 x 17 door in the mouth (event `entree`), which opens when a player is in front, 7 s. The mouth is dug into the rock, never less than four blocks
         from the skin of the face. Scenes `ENTRANCE` and `CLIMB` (`TempleScene`), once per player; afterwards, the climb is short. `TempleClimb`: once at the foot through the passage, the player is
         moved one turn below the summit when the screen is black; walking back down does not send them up again. At a scene's change of place, `SceneCamera` stops time as long as the scenery is not
         drawn (2 s at most): the summit stays visible for nearly 3 s even on a slow PC. Not for the scenes of `Cinematic.TIMED`.
       - `TempleTrials`: a brazier only catches once its wing is finished. Clouds: three perched fires. Flame: the five relays burn together (55 s each). Watchers: three seals on the ground that
         only their hammer blow lights again (they come back as long as one is missing). Breath: three embers to open by clicking, which the great mask sets ablaze. Brazier touched too early: what is missing glows.
       - `TempleDoor.missing` (keystone not in sculpted brass): island not updated yet, the wings keep the old rules. Tests: `l3.py` to `l8.py`. `temple_update.js` reads
         four old versions at most (`v3_tuiles` = first batch): for a fifth, change the key of `TempleCommands.read`.
     - **Straight cuts (28 December 2026, the team's captures, result approved by the team on images; not seen in game)**: `tools/temple/rive.js` redoes the two banks of the basin (curved water, stepped bank, scree,
       cliff of the cascades set back) and the slope behind the head, without touching the face. Between the two watcher rooms,
       the wall is now only one block, right on the grid line (x = 248), and only the portal juts out: the niches stay whole. A wall placed anywhere but on a line cuts a
       bay; a niche narrowed with a corner pilaster was refused by the team. Check: `droites.js` (cuts of at least 7 aligned cells), to run again after any touch-up of the terrain. Left on purpose: the hollow of the summit.
     - **Clearer rooms (28 December 2026, the team's feedback after their try, dome accepted by the team before coding; checked on the server and seen with a real client in the cloud, not yet by the team; protocol unchanged; already
       explored world: `/rift temple build` to run again)**, replaces what contradicts it above:
       - `TempleGuide`: sparks that rise on each current objective; `plan.temoins`: an ember on the ground per fire won, in front of the brazier. Still no text. New objective = add it to `goals`.
       - `TempleGates`: ornate doors with two leaves that slide into the walls (`vantaux` of `interieur.js`), in place of the grates; the one of the descent has an ember per brazier.
       - Dome: taking the heart makes both bridges fall (`ponts`), two clouds (`marches`) link the north balcony to the island for the duration of the fight; after the victory, you dive into the clouds. Bridges given back after 30 s
         with nobody in the lantern.
       - Watchers, second room: the first goes and strikes a seal (`StoneWatcher.demonstrate`); once the three seals are lit, the others collapse.
       - `temple_torch` (`TorchItem`): what is left of the flame, out of 100, is in `custom_model_data` (drawing and bar); lent, it disappears outside the temple or when thrown. Particles `temple_*`, great fire `client/SummitFire`.
         Drawings approved by the team, source `blockbench/temple/{flambeau,souffle,sommet}/*.bbmodel`, copied by `make_temple.js`.
       - Every jump of the rooms can be made in Survival without equipment: a one-block step, two of void at most. `temple_update.js` reads five old versions (eight at most); the last is `v4_tuiles` (commit 7743175). Tests: `m1.py`, `m2.py`, `m3.py`.
     - **The team's second try (28 December 2026, ten captures; checked on the server with fake players, not seen in game; protocol 20; already explored world: `/rift temple build` to run again)**,
       replaces what contradicts it above:
       - Torch: it is taken **unlit** from a stand (`temple_torch_stand`, `plan.flambeaux`, one per wing at least, refilled after 8 s), is lit by right-clicking a burning fire, and lights by right
         click braziers, relays, embers and basins; nothing lights up any more by approaching nor without a torch. `TempleFlame.EMBERS` is the only truth: a torch drawn lit without being in the
         table goes out (`TorchItem.inventoryTick`), this was the cause of the torch impossible to light again. It lasts 45 s in the cloud room (`CLOUDS`), which has its own fire (`sourceNuages`).
       - `PUZZLE_SOLVED` only at the far brazier; the finished fires of the path only give a note.
       - Cloud room deeper: you fall 18 blocks, you reach no tower without bouncing; a diving board for the north tower. The return bridge is made of slabs and real steps.
         `RiftCloudBlock`: you land without bouncing after a step or a small jump (`SETTLE`), full bounce from a fall of about 5 blocks. Applies to all the game's clouds.
       - Red zone of the breath: it starts from the mouth of the mask and spreads over the room. **To be reused: a zone starts from the place the danger comes from.**
       - Bottom room: five watchers, two standing when alone (one more per player, four at most), another rises at each fall; breath more frequent. The watchers' blows push back
         (`StoneWatcher.push`), towards the edge on the heart's island.
       - Dome: staircase of slabs attached to the wall, from the net to the cornice then to the north balcony (no more clouds as steps). The crystal only returns to the pedestal if nobody has the heart any more.
         The heart shines (enchanted) once the summit is relit, by clicking too (before, by approaching).
       - Scenes: door, hearth (`HEARTH`, new: the great hearth of the nave catches with a real large flame, `SummitFire.HEARTH`, then the descent opens), summit and forge play every time
         the thing happens, already seen or not; the climb is complete as long as the summit is cold. After the summit, the camera shows the village then the cold forge: **chained** scenes
         (`ScenePayload.followed`, `Cinematic.play(players, id, first, sequels)`), the screen stays black between two. `/rift temple reset` forgets the temple's scenes for the connected players.
       - Seen on a real client in the cloud, then fixed: last block of the dome's staircase, flame of a clickable brazier (`BrazierBlock.FLAME`), watcher left in the staircase that returns to its base
         (`StoneWatcher.comesBack`), dark phase and storm softened during a cutscene (`RiftSky.IN_SCENE`, `RiftStormClient.IN_SCENE`). `dome.js` now refuses a one-block hole.
       - Tests: `rift-temple/lot2/n1.py`, `n2.py`; `saut.js` (player simulated in the blocks, jumps and bounces) and `dome.js` (stairs without jumping). `temple_update.js` now reads six old versions;
         the last is `v5_tuiles` (36e87fc).
     - **The team's third try (28 December 2026 in the evening; checked on the server with fake players, flames seen only on a drawing, not seen in game; protocol unchanged; already explored world:
       `/rift temple build` to run again)**, replaces what contradicts it above:
       - Torch: 30 s walking (8 before), 15 s running, 75 s in the cloud room (`TempleFlame.LIFE`, `RUNNING`, `CLOUDS`). A fire that always burns near the stand in the second watcher room and
         at the entrance of the breath (`plan.sources`, `feuSource` of `interieur.js`). Every wing where you carry a torch must have both: stand and fire.
       - Great fire (nave and summit): a real volume placed in the world, `client/FireVolume`, which no longer turns with the camera. Source `blockbench/temple/foyer/hearth_fire.bbmodel` (horizontal slices). Drawn at
         `AFTER_LEVEL`, with depth: the old one, drawn earlier and without depth, let islands show through. Seen with Distant Horizons on a real client.
         The summit has its own fire since the same day (the team: the other one looked bad on the altar): `autel/altar_fire.bbmodel`, cubes of an eighth of a block, foot of 3 x 3 blocks like the embers, nothing sticks out.
       - Bottom room: `TempleOrdeal`. A fallen statue reforms on its base until the count is reached (7 watchers alone, 3 more per player, four players at most); at half, they catch fire (faster); between two
         breaths, fire bursts out under each player (red circle, 26 ticks). Health points and damage of the blows unchanged. Fighters simulated in castaway outfit: alone, won 3 times out of 3 (33 to 39 s, 1 to 7 health points at the
         lowest); with two, 2 times out of 2.
       - Dome: alone, the watchers come in twos, the next rises when one falls; from two players, all four together (`Temple.together`). The clouds only appear if a fallen player has climbed back to the north
         balcony (`Temple.steps`), and disappear when they are back on the island.
       - Nine braziers of the path, north of the façade, were not in `plan.voie` and never lit up: sorting of `index.js` fixed. They light up by themselves in a world where the summit already burns.
       - Test: `rift-temple/lot4/t1.py` (`build feux bas coupole voie`).
     - **Secret islet (28 December 2026, asked by the team: "What is this island?"; images approved by the team, checked on the server on a new world and an old world, not seen in game;
       protocol unchanged; already explored world: `/rift temple build` to run again)**: `tools/temple/ilot.js`, west of the temple. Small ruined head of the giant turned towards the mountain, brazier in the
       mouth, chest `temple_secret` in front, broken staircase whose other end is at the edge of the main island. 13 blocks of void at least: grapple or glider mandatory, do not bring them closer.
       Its brazier is in `plan.voie`: it lights up with the summit.
       - `RiftWorld.crashClearance` now contains the islet: the chunk of its north edge was never placed in a new world. **Pitfall**: a tile outside this area is not placed
         (`rift-temple/lot5/trous.js` checks it).
       - `TempleCommands.wild` removes the islet's wild trees and grasses before the update. `update.bin.gz` contains nine old versions; no more limit at eight (key as text, 255 at most).
       - Check block by block: `rift-temple/lot5/i1.py`, brazier: `i8.py`.
     - **The team's touch-ups in the workshop (29 December 2026, 1,075 blocks made by hand by the team; checked on the server on an already explored world and a new world, not seen with a client; protocol unchanged;
       already explored world: `/rift temple build` to run again)**: alcoves of the braziers, walls and portals, nave, holes of the second level of the lantern's cloud net, floor of the summit. `tools/temple/retouches.js` places
       at the very end the files `tools/temple/retouches/<date>.json` (one per batch, taken from its `releve.json`), without touching the random draw. **These blocks are the team's choice: they have the last word.**
       A temple script that changes one of these cells is reported by `make_island.js` ("à revoir"). Next batch = one more file. `update.bin.gz` contains ten old versions.
     - **A beaten watcher no longer comes back (29 December 2026, the team: "the mobs respawn for no reason"; checked on the server with fake players, not seen in game; neither `build` nor
       protocol change)**, replaces what contradicts it above: **never a reinforcement that rises without a sign**. Bottom room: five statues, none reforms any more; their health is multiplied
       (`StoneWatcher.toughen`) to be worth in all seven watchers alone, three more per player. Second room: the last watcher is untouchable as long as a seal is unlit
       (`Temple.lastHammer`), the blow rings and the unlit seals glow. Room left or players dead for more than 15 s: everything starts from scratch. Simulated fighter: alone 5 victories out of 6,
       with two 1 out of 2. Tests: `rift-temple/lot5/m1.py v2`, `m3.py`.
     - **Return to the heart's island (29 December 2026, reported by the team: after a death or a fall, a tester could no longer come back to it; checked on the server and by computing the jumps, not seen in game)**,
       replaces the rules of the clouds above: as long as the bridges are down, a player on the north balcony (fall) or the south one (waking stone) makes the clouds appear on that side, fight in
       progress or not (`Temple.steps`); they leave 2 s after their passage. Before: nothing to the south, and nothing at all without a fight, while staying in the lantern prevented the bridges from coming back.
       Tests: `rift-temple/lot5/m4.py`, `passe.js`.
       On victory, the two bridges reform from the island in about 4 s (`BRIDGES_BACK`, asked by the team the same day, test `m5.py`), also in a world where the fight was already won.
     - **Gate of the summit (29 December 2026, asked by the team: get back to the village quickly; checked on the server and on images, not seen in game, protocol unchanged, no `build`)**: `TempleReturn` raises the
       repaired rift gate (`RiftGate.repaired`) between two columns, to the right of the altar, about twelve seconds after the fire; also where the summit already burns. Going through it leads to the refuge
       (`RiftTravel.toVillage`), through the vortex, ember heart kept. One way, unbreakable forever, waits if a player has built in its place. Tests: `rift-temple/lot5/m7.py`, `imgporte.js`.
       **You see it open** (same day, the team: it rose while the camera was elsewhere; checked on the server, not seen with a client): last shot of the summit scene
       (`TempleScene.GATE`, 8 s), after the village and the forge. It waits for this shot to be on screen (`SceneView.time`, to be reused for anything that must move under the camera); scene skipped: it
       rises when the player has control again. `/rift scene summit` closes it and replays everything.
       **Drawing redone** (same day, the team: "it's really ugly"; "broken arch" chosen by the team on images; checked on the server, not seen with a client; new entity, so the same jar for everyone):
       two broken uprights, crystals at the foot, and a real permanent rift open onto the islands (`VillageRiftEntity`, not saved, put back by `TempleReturn`) in place of the `rift_gate_*` blocks,
       removed automatically where the old gate was already placed. A rift that does not lead to the normal world: `RiftView.leadsHome`. Tests: `rift-temple/lot5/n1.py`, images `plan3.js`.
       **Cold summit** (same day, the team: `/rift scene summit` without a portal, after a "New adventure"; checked on the server on the corner of the test server's world, not seen with a client):
       the command plays a rehearsal (`TempleReturn.rehearse`): fire, face and arch show themselves, then everything goes out when nobody is within 48 blocks. Never saved, the adventure in progress
       knows nothing of it. `/rift temple status` says where the arch stands (`gate=`) and what occupies its place. Test: `rift-temple/lot5/n2.py`.
     - **Façade redone, "the Temple of the Hearth" (31 December 2026, construction trial with Fable, chosen by the team on images in place of the giant's face; checked on the server on a new world and an already
       explored world, and seen with a real client in the cloud, not yet in game by the team; protocol unchanged; already explored world: `/rift temple build` to run again)**, replaces what speaks of the face, the eyes, the arms and the hands above:
       large flame-shaped niche dug into the mountain, ember sun on the porch, two torch towers in the basin, great hearth at the summit, ember circle on the causeway, terraced cascades.
       - `tools/temple/facade.js`, called at the end of `index.js`: the old exterior is still built (banks, forecourt and interior depend on it), then `facade/vierge.js` erases it and `facade/atre.js` builds the new one.
         **No cell less than two blocks from a void of the interior changes** (`g.prot`, from `plan.D`): rooms, great door, the team's touch-ups. Staircase, secret cave and its chest kept.
       - Large flames on the two torch towers (31 December 2026, asked by the team) and on the great hearth (accepted by the team on images; seen with a real client in the cloud, not yet in game by the team; neither `build` nor protocol change):
         `SummitFire.WEST`, `EAST` and `CROWN`, the shape of the nave's hearth enlarged, linked to an ember of the heap (155 and 237, 174, 204; 196, 203, 201 in the island): off as long as it is, they burst out during the
         summit scene, whose camera is raised (`TempleScene.summitKeys`) so that the top flame fits in the frame.
       - Method of the trial, to be reused to redo a place without preconceptions: a new model receives blank terrain, the constraints alone and the rendering tool (`blockbench/faille/rendu.js`), never the existing build.
         **Pitfall**: check against the real previous tiles, not against the blank terrain (the first draft erased walls behind the door).
       - `plan.yeux` = the embers of the sun, lit first; `plan.voie` counts 2,182 fires (108 before), from the great hearth downwards. 6 tiles change; `update.bin.gz` contains one more version.
       - **Joins with the terrain (1 January 2027, the team's captures: sheer pits on both sides of the facade; checked on the server on a new world and an already explored world, and seen with a real client in the cloud, not yet by
         The team; protocol unchanged; already explored world: `/rift temple build` to run again)**: `vierge.js` clears a clean rectangle, `facade/raccord.js`, called after `atre.js`, stretches the ground again between the spurs, the mountain,
         the hill and the coast. Access to the secret cave untouched. 4 tiles change. **After redoing a place inside a rectangle, look at its edges from outside and from above**, not only at the front.
       - Summit scene reframed from further away (`TempleScene.summitKeys`), hearth included; door and climb unchanged. On a slow client, the fires are drawn late during this shot. Cave reachable on foot, through the
         cascade (computed outside the game). Title of the advancement `temple` and page 2 of journal 8 no longer speak of the face; the small head of the secret islet stays. Image of the temple on the journey map redone (`reels.js`). Not redone: website (`face.webp`, text of `guide.py`) and trailer (shots from 0:44 to 0:50), which still show the face.
     - **Freeze during `/rift temple build` (29 December 2026, reported on the test server; measured on the server, new world, 3 cores)**: Sable reads the blocks around each changed block; if the neighbouring
       chunk is not in memory, the server waits for its generation. **Before placing blocks far from a player: `RiftWorld.settled`** (chunk and eight neighbours), not `getChunkNow` alone. **`isLoaded` and
       `hasChunk` say yes as soon as the chunk is requested**: to read, `RiftWorld.here`. Tiles of the island read off the server thread, never under a lock (`CrashIsland.tileForGeneration`).
       Longest wait: 7 s before, 0.8 s after (reading the cells at launch). Same defect in the hub's `TempleRepair`, fixed in 1.6.3. Measure: `rift-temple/lot5/gel2.py`.
   - **Visible ores (22 December 2026, asked by the team: in the caves and on the outlines of the islands)**:
     `world/ExposedOreFeature` (feature `therift:exposed_ore`, configuration of `minecraft:ore`) looks around its point
     (48 tries, ±7 in x/z, ±10 in y) for a host block that touches air and places the vein there. In `make_rift_world.py`
     (`ORE_EXPOSED_SHARE` 0.65, `ORE_EXPOSED_TRIES` 1.6, 3 in the reefs): 35% of the veins stay hidden, the rest is
     exposed; gold, redstone, lapis and rich rift only below Y 120. Progression per biome (`ORE_COUNTS`) unchanged.
     Measured (seed 2026, areas of 128 x 128): share of ore in the open from 4-9% to 16-39%, visible blocks per chunk
     x 2.6 to 3.9; map generation slightly faster (less hidden ore).
     Tuned on 23 December 2026 (the team: "too many ores in the caves"): `ORE_EXPOSED_SHARE` 0.3, all veins
     x 0.55 (`ORE_TOTAL`, ordinary islands) or x 0.42 (`ORE_TOTAL_GIANT`, giant islands, which have more caves); measured
     12 to 17.5 visible blocks per chunk (26 to 44 the day before).
   - **Closed biomes: "the gaze" (27 December 2026, scene approved by the team; checked on the server, eye checked on a drawing, not seen in game; network protocol
     12)**: forest, crystals and abyss are closed to each player at the start (reefs, ordinary islands, crash island always open).
     `dimension/rift/BiomeGaze` (rules), `client/GazeClient` (eye in the sky, shadow, heart, opening scene), `GazeEyesPayload` (never the seed), `GazeStrainPayload`.
     - Tuned after the team's tries in game (same day, last setting not seen again by the team yet): limit = exact edge of the biome, under the feet (`GiantIslands.BORDER`, `Island.depth`; before,
       30 blocks of biome were free). Inside, 10 s to leave (`LEAVE_TICKS`, regained in a minute outside), otherwise a rift drops the player
       on an outer island, on the other side of the void: their last safe spot if it is less than 700 blocks away, otherwise the nearest land (`shore`), otherwise the
       village. The grapple is released at the rejection. Beyond 120 blocks, after a teleport or at login, only 5 s are left (never a rejection without having seen the eye open). Neither damage nor loss.
     - The drop spot is prepared from 60 blocks of the biome (`BiomeGaze.Search`: search spread over the ticks, chunks requested through tickets), without blocking the
       server: ready when entering on foot, about 5 s of waiting after a teleport into a new area (20 s at most, then the village). Test: `g14.py <n>`.
     - **Expelled with the grapple, towards the void (27 December 2026, seen with two players by the team; fixed, checked on the server with four and six fake players, not seen again in
       game)**: a shot fired before the client learnt of the expulsion was accepted after the arrival and pulled the player towards the closed island, screen hidden by the
       vortex; the spot was 2 blocks from the edge. `BiomeGaze.settling`: shot refused for 50 ticks. Spot: ground over 5 blocks around (`MARGIN`), 2 for lack of better, checked again
       at the moment of the rejection, neighbouring chunks loaded. `guard`: fallen into the void within 5 s, they are put back on the ground. No safe ground: they are not moved. **Rule**:
       after a forced move, a packet from the client may date from before. Tests: `g20.py`, `g21.py` (grapple with lag), `g22.py` (ground removed).
       Server stuck at shutdown after "Saving worlds": Minecraft defect (a chunk held by a generation puts itself endlessly back in the unload queue), fixed on
       28 December 2026 by `mixin/ChunkMapUnloadMixin`; 18 shutdowns in a row without getting stuck, several of them with chunks held. `save-all flush` went through the same loop.
     - **Nothing shows from outside** (asked by the team). On entering, the eye is born in the sky: the glass of the sky cracks (`client/BrokenSky`), slit of light, eyelids forming, it half-opens then
       opens at once with a wave (4 s, `GazeClient.eye`, everything follows `Eye.age`; drawn after all the veils of the sky: a storm hid it); on leaving it closes and comes apart. Shadow, heart and silence of the music (for 8 s more,
       `GazeClient.silent`, read by `RiftMusic`, in Creative too) start with it. Preview with the real code: `prev/PrevBirth.java`, `docs/captures/regard_naissance.png`.
       Under the gaze: no block broken, no chest, no bed; pearl and chorus fruit refused, respawn at the village, jump refused (`status.therift.biome_closed`).
       Creative and Spectator spared; never during a scene of the voice nor in an arena.
     - Rights per player (attachment `biomes`). `SylvanGuardian.die` opens the crystals to all the fighters. **At the death of each next boss:
       `BiomeGaze.unlock(player, Kind.X, true)`**: reef boss → forest, crystal boss → abyss. The test hub: open the dungeon's biome (`Lobby.open`).
     - Commands (level 2): `/rift biome [status <player>]`, `unlock|lock <forest|crystal|abyss|all> [players] [quiet]`; test: `/rift biome edge <biome>`.
       Dimension config `gaze.closed` (empty list: everything open).
     - **To check at the end** (the team accepts that it blocks during the tests): no key in survival yet for the forest nor the abyss; closed forest = almost no more
       rift crystals, so no glider, nor redstone; earlier victories not counted. Heartbeat: sound of Minecraft's Warden, until we have a sound of our own.
     - Tests: `C:\Users\<user>\work\rift-barriere` (`lance.sh <world>`, `GazeBot.java`, `g2.py` to `g17.py`).
   - **Rift clouds far from the ground (29 December 2026, reported by the team; measured on the server, seed of the test server, not seen in game; areas never explored only)**: they were placed like
     a vein (`minecraft:ore`) in the air. **Pitfall**: Minecraft only places a vein if its bottom is below the surface; so all the clouds ended up level with the ground, against a cliff or in a
     cave. `world/RiftCloudFeature` raises them at least about twelve blocks above the land; above the void, height unchanged. Settings `CLOUD_*` of `make_rift_world.py`, total number as
     before. Floating crystals (`floating_crystals`) have the same defect, not fixed. Clouds of the temple and the reefs not concerned.
   - **Underside of the giant islands and caves (23 December 2026, asked by the team: "only the centre has depth",
     "it lacks caves")**: in `make_rift_world.py`, `giant_under` (= clamp(6 x giant), 1 from a sixth of the radius)
     adds to `thickness` 34 blocks ± the large lobes of the noise `underside_big` and spikes; bottom limited by
     `giant_floor` (Y 18 to 64 depending on the noises) instead of the flat cut at Y 40, bottom cut at Y 12 under the giant
     islands only. Ordinary islands and crash island unchanged (`giant_under` = 0). Thickness at 10% of the radius: 31-40
     blocks (12-18 before). Caves: `rift_caves` 0.32 (0.12), `rift_caves_giant` 0.38 (0.22), new large rooms
     `rift_halls` (giant islands, above Y 66); volume x 1.3 on ordinary islands, x 1.7 to 2.5 on giant ones,
     map generation ~20% slower. Sections before / after: `docs/rift_maps/dessous_23dec/`.
   - **End of 6a (23 December 2026, asked by the team; sky, fog and gravity approved by the team the same day, crash
     island to be adjusted at the end)**:
     - Micro-islands (`world/MicroIslandFeature`, feature `therift:micro_island`, one configuration per biome in
       `MICRO_ISLANDS` of `make_rift_world.py`: top, soil, stone, plants, trees, chance of a tree and a spring):
       drops of 3 to 14 blocks, only above the void (empty column in the centre and at 4 points of the edge), refused if
       a block is 4 blocks away or less; 0 or 1 try per chunk, height in a trapezium Y 55-195. Measured (seed 2026, ordinary
       islands around 1700 -200): neighbouring islet at 17 blocks edge to edge (median), 28 (90%); coast → islet 12 blocks
       (median) horizontally, 25 (90%); heights from Y 60 to 190. With one try per chunk and without the void test,
       they also covered the top of the giant islands (one every 16 blocks).
       Added the same day (asked by the team: islets above the giant islands and near the crash island): fields
       `land_clearance` (22 in the giant biomes: underside of the islet at least 22 blocks above the ground, max height
       taken over 9 points), `land_chance` (0.3 per try) and `crash_ring` (feature `micro_island_crash`, island biomes and
       crash island, 0 to 2 tries per chunk up to 150 blocks from the cleared edge, chance 0.35 above the island). The tiles
       of the crash island being only placed when each chunk is decorated, `CrashIsland.islandTop` reads their footprint
       (top per column, computed once per tile by `StructureTemplate.save`); free cylinders of 100 blocks
       above the landing area and of 90 above the colony; no spring above ground. Measured (seed 2026):
       19 to 21 islets per 256 x 256 above the giant islands (forest, crystals, reefs), Y 126 to 188, 32 to 95 blocks
       above the ground (median 56-61); around the crash island, first islet at 12 blocks from the edge of the land (median
       over 36 sectors, 20 at most), neighbour at 20 blocks (median), 38 islets above the island, none in the cylinders.
       **Redone that same evening** (the team: "far too many, and they look too much alike"): placed in **chains** (cells of
       40 blocks, a share `chain_chance` carries a segment of 40 to 90 blocks with height, slope and undulation drawn from the
       world's seed; one islet per chunk that the segment brushes, so archipelagos of 2 to 5); **8 shapes** (`Shape`:
       drop, table, needle, ring, twins linked by a bridge of the biome's logs with vines, tilted, heap of
       rocks, hollow with a cave and one time in two a chest `chests/rift_ruins/<biome>`), radii up to 9.5; hanging
       plants (`hanging`: roots, ivy, crystal clusters downwards, tendrils); trees per biome (rift, mist,
       bone and petrified, crystal spire, pulsing mushrooms). Ground and coast read from the **terrain noise**
       (`ChunkGenerator.getBaseHeight`, which does not see the other islets): an islet above the void stays at `COAST` = 14
       blocks from the land; above a giant island, it is raised instead of refused. Settings in
       `make_rift_world.py`: `MICRO_CHAINS` 0.55 (0.95 ordinary islands), `MICRO_LAND_CHANCE` 0.35, crash island: chains
       0.55, chance above the island 0.12. Measured (seed 2026): ordinary islands 85 islets per 512 x 512 (273 before),
       coast → first islet 28 blocks (median), 53 (90%); giant islands 7 to 11 per 256 x 256 (19 to 21 before); crash island:
       first islet at 30 blocks from the edge (median over 36 sectors, 44 at 90%), west + centre area 158 islets (601 before).
     - Details: `FallenTrunkFeature` (forest, lying petrified trunks 2 x 2 or 3 x 3, 12-24 blocks, half
       buried, stump, crystals and lichen on top), `TerracedPoolsFeature` (reefs, 2 to 4 terraced basins of rift water; towards the
       edge if the void is at most 22 blocks away, stepped stream then cascade: rare, 1 to 2 out of 170 lagoons, the reefs
       being giant islands), `ChasmRimFeature` (abyss, veined moss over 2-4 blocks at the edge of the drops, a few tendrils).
       **Pitfall**: a feature only reads and writes within 24 blocks of the centre of its chunk (the chunk and its neighbours);
       beyond that, the height read equals the bottom of the world (false "void", seen on the lagoons).
     - Storms (`world/RiftWeather`, config `storms` of `therift-dimension-server.toml`: 45 min on average between two
       storms when a player is in The Rift, 150-330 s, a lightning bolt every 6 s on average near each player,
       5 points of damage within 3 blocks, cells filled within 4 blocks): state in `RiftWorldData` (`stormStart`, `stormEnd`),
       sent by `network/RiftStatePayload`. Client: fog x 0.25 (`RiftFog`), sky darkened and animated faster
       (`RiftSky`), lightning that whitens the fog, dust and sparks, wind (Minecraft's elytra sound until
       we have a sound of the mod, `client/RiftStormClient`). `LightningBolt` bolts visual only (no fire), damage
       and recharging done by hand; cells on the ground and in containers open to the sky (`Container`). Event
       `dimension/api/RiftStormStrikeEvent` (the navigation does not need it: the cells are in the dimension).
       Fixed on 24 December 2026 (the team): nothing is felt underground (`RiftStormClient.felt` = storm x sky light at the camera, to be used
       for any new effect; no lightning near a buried player). The sky has no fog, so the fogged-out islands stood out against it:
       `RiftSky.veil` covers it in the colour of the fog. Seen in game, drifting islands included.
       Same defect at night, fixed on 26 December 2026 (the team): Minecraft mixes into the fog the biome's sky colour, never darkened.
       `RiftFog.onFogColor` gives it the colour of the night sky, `RiftSky.nightVeil` veils below the horizon and fades out up to 26° (auroras
       kept). Seen with a real client in the cloud, full night and end of night (`docs/captures/nuit_iles_avant_apres.png`); not seen again by the team yet.
       Debug: `/rift storm start [s]|stop|status`, `/rift strike`. Checked on the server: cell on the ground 0 → 8 CU, reinforced
       cell in a chest 3 → 32 CU.
     - Sleep: you only sleep during the dark phase (`CanPlayerSleepEvent`, message `message.therift.sleep_calm`),
       woken up if it ends; when enough players sleep (`SleepFinishedTimeEvent`), `RiftWeather.skipDark`
       moves `RiftWorldData.pulseOffset` to the start of the calm phase. `RiftPulse.time(level)` = game time +
       offset (in The Rift only; client through the packet). Debug: `/rift pulse [skip]`. Checked on the server by
       `/rift pulse skip` (and `/rift pulse dark` to get there); not tested with a real bed yet. Cycle lengthened to
       10 min + 3 min the same day (the team's choice); glow mushroom realigned in less than 20 s after `dark` then `skip`.
       **Bed fixed that same evening** (the team: "beds don't work", no message): `dimension_type` `natural` = false,
       so Minecraft refused the bed with NOT_POSSIBLE_HERE (without a message, even before the respawn point), and the time
       stuck at noon woke up any sleeper (`CanContinueSleepingEvent` receives NOT_POSSIBLE_NOW). `RiftWeather.canSleep`
       redoes reach and room above the bed, sets the respawn point ("Respawn point set"; no longer since the waking stone, 28 December 2026), refuses in the
       calm phase with the time left (`sleep_calm`, "in 9 min"), checks the monsters in the dark phase;
       `canContinueSleeping` keeps you in bed during the dark phase. Checked on the test client: message and respawn point in the
       calm phase, in bed in the dark phase, waking and calm phase after 5 s (log "Phase sombre passee par le sommeil"). Bed and dark phase approved in game by the team on 23 December 2026.
     - **Dark phase more marked** (same evening, the team: "no real difference between day and night"): dome
       turned deep purple and darkened (`glow` 1 - 0.8 d instead of 0.5), auroras, trails, flashes and lightning of the
       whirl brighter (`shine` 1 + 0.9 d), sky light at 8% before the gamma (`adjustLightmapColors`,
       1 - 0.92 d x sky x (1 - 0.9 x blocks): block lights stand out), fog 35% closer
       (`RiftFog`), announcement "The rift darkens / calms down" and low sound (Minecraft's beacon) in
       `RiftStormClient`. Before / after: `docs/captures/phase_*.png` (ground far from the lights 3.3 times darker, sky 8 times
       with medium gamma).
     - **Night and storm with Distant Horizons (27 December 2026, reported by the team; night and storm seen on a real client with DH 3.5.0; sky veils added afterwards, not seen yet)**: DH
       pushes the fog to infinity at the end of `FogRenderer.setupFog`, after NeoForge's event; so night, storm, abyss, forest, gaze and mist of
       the voice had no fog any more. `client/SteadyFog` and `mixin/FogRendererMixin` (priority 2000) set it again at the very end, whatever mod
       erases it, only when the mod needs it. **Any new effect that sets `ViewportEvent.RenderFog` must call `SteadyFog.claim(0 to 1)`.**
       `dimension/compat/DimensionDistantHorizons` (optional) gives the same fog to the distant terrain. `RiftFog` slides in time and no longer in frames.
       **Pitfall** (seen on a real client): cancelling `DhApiBeforeApplyShaderRenderEvent` without reconnecting Minecraft's image (`getMainRenderTarget().bindWrite(false)`)
       makes all the terrain disappear, even nearby; with this reconnection, a hole was still seen after a teleport: do not cancel.
       Silhouettes (forest and abyss by day, scene of the voice): the sky is drawn without fog, with or without DH. **Any new short fog needs a veil of the
       sky in its colour**: `RiftSky.horizonVeil` (forest: hidden up to 30°, visible above 60°), `RiftSky.veil` (whole sky: abyss, storm, voice;
       for the voice at `AFTER_SKY`, so in all worlds).
       Not checked: Sodium, and shaders (Iris), many of which draw their own fog and their own light. A compile copy that keeps an
       old `build.gradle` no longer compiles: also copy `build.gradle` and `gradle.properties` again. Test: `C:\Users\<user>\work\rift-brouillard\essai`.
     - Drifting islands (`drift_core`): postponed to 6e (the team's decision), done (see below).
   - **End of 6e (23 December 2026)**, checked on the server without a window. Glider and grapple (flight, speeds, opening, hooking onto clouds) approved in
     game by the team on 24 December 2026 ("it's perfect like this"): do not change these settings any more without being asked. The rest has not been seen again yet:
     - Glider (`dimension/travel/RiftGlider`, `client/GliderClient`, `client/GliderPose`): it opens on a double press of jump (10 ticks at most between the two), or on a single one in real free fall (more than
       0.5 block per tick and 3 blocks of void below; presses counted by `InputEvent`, not per tick),
       worn or in hand, closes when crouching, on the ground, in water or in the saddle. 5 blocks/s, descent 2.4 blocks/s (x 1.3 outside The Rift), 1 point of wear
       per second, repaired with rift crystal. Movement computed on the client; the server sets a `GRAVITY` x 0 modifier, synchronized:
       it serves as the "open" state for everyone and avoids being kicked for flying (Minecraft no longer counts the time in the air without gravity). Pose of the arms
       through an enum extension (`META-INF/enumextensions.json`). Recipe: at the village's forge (see the temple). Resting hold fixed (the wing
       was 26 px in front of the player instead of above the head; computation only).
     - Worn glider (asked by the team, 23 December 2026): in place of the chestplate, or in a slot `rift_glider` of its own if Curios is
       installed (optional, `dimension/compat/DimensionCurios`, data `data/therift/curios` by `tools/make_travel.py`; death in The
       Rift: the Curios slots are kept). Wing drawn by `client/GliderLayer`. Checked on the server as a chestplate and in
       the Curios slot (chestplate kept, opening, wear, breaking, death rule). Not seen: the wing and the slot on screen. Curios
       **9.5.1** in the dev launches (`-Prift.noCurios` to remove it): 9.6 requires NeoForge 21.1.265, we are on 21.1.247.
     - Grapple (brought forward from 6f at the team's request, to be tested with the glider; `dimension/travel/RiftGrapple` and `RiftGrappleHook`,
       `client/GrappleClient`): right click, hook at 3 blocks per tick, 50 blocks at most (the team's choice), goes through creatures, sticks into the first block (rift clouds included) and
       pulls the player (1 block per tick at most, approved by the team), who stays hanging. Jumping lets go with momentum (`GrappleReleasePayload`), crouching or clicking again
       lets go; hooked on top of a block, it lets go at 2 blocks. Same principle as the glider (gravity x 0 set by the server, movement on the
       client); the glider does not open while the grapple pulls. Hook `therift:rift_grapple_hook`, not saved. Hook point kept
       per block and projected by the hook `TheRift.worldPosition` (Sable): it follows a drifting island. 1 point of wear per hooking. Click held:
       repetitions ignored. Crafted at the village's forge since 27 December 2026. Checked on the server with a fake
       player: hooking, range, letting go, broken block, moving island. Not seen: pull, jump, energy line, model.
     - The team's feedback in game (23 December 2026): the client decides to open and fold the glider (`GliderPayload(open)`, the server
       checks `canGlide`). It also opens by itself within 2 s of letting go of the grapple. Put away on the ground
       by `RiftGlider.clear`: without gravity, Minecraft does not set `onGround`. Flight redone on
       24 December 2026 (the team: too fast, "like an elytra", almost without losing altitude): one pace and one descent chosen by the
       view, no speed turns into height (`GliderClient.fly`); only the grapple's momentum wears off slowly (`slung`, `launched`).
       Computed: 61 blocks glided from 30 blocks high, 96 when coming out of the grapple (3 blocks of climb; the sail slows down little by little to 0.65 block per tick, `SLUNG_BRAKE`). The speed comes from the grapple (asked by
       The team): impulse of 0.75 block per tick at most when the hook sticks (`GrappleClient.KICK`). **Pitfall**: the press that makes you jump is
       only seen once the player is in the air; it opened the glider at each jump.
       **Pitfall** (24 December 2026): the code undoes the air's drag, so the forward key added its speed at each tick (29 blocks/s without
       ever slowing down, cause of all the "too fast"); the walking keys are cut off in flight (`GliderClient.onInput`), not during the pull.
       Checked on the server: range (48 yes, 60 no), refusal during the pull, opening afterwards, putting away on the ground.
     - Grapple on the arm (asked by the team, 23 December 2026, after Monster Hunter's slinger): Curios slot `rift_grapple`, arm that does not
       hold the weapon; without Curios, in hand. Key R (`key.therift.grapple`) to fire or let go; in hand, right click too (on the ground
       with Curios, it equips it). `client/GrappleArm`: layer of the player, and in first person the forearm moves forward 4 ticks before the shot
       (`RenderHandEvent`, size x 0.62, otherwise it fills the screen). `GrapplePayload(fire)`, `RiftGrapple.set`. Model v5 approved by the team
       (`planche_grappin_v5.png`, made in another thread): arm at x 6..10, y 4..8, z 2 (end of the hand)..14; hook from z -1 to 15.
       `rift_grapple_fired`: without a hook, when it is launched (`therift:fired`). Checked on the server (worn and in hand: shot, wear, letting go,
       breaking, glider afterwards); first-person view simulated outside the game, never seen in game.
       Reduced to 0.7 by `tools/make_travel.py` (24 December 2026, it went into the head), against the outer side of the arm in 3rd person,
       body turned towards the shot. The line starts from the muzzle where it has just been drawn (`GrappleArm.muzzle`). Computed, not seen in game.
       **Pitfalls**: Curios's `findFirstCurio` keeps its answer for a tick; read `getStacksHandler`. In Creative, Curios equips a copy and
       leaves the item in hand (duplicate seen by the team): `onEquipFromUse` empties the hand. But Curios
       also calls it when the item is put into the slot (mouse, key, shift-click), with the stored item itself: glider and grapple
       were erased (the team's video, fixed on 26 December 2026: only the hand is emptied). Test `t53.py`. A worn glider wears out before the one held in hand.
     - Drifting islands (`navigation/drift/DriftingIslands`, hook `TheRift.drift`): a share of the one-piece micro-islands above the void
       (`MICRO_DRIFT_CHANCE` 0.25) carries a core `drift_core[natural=true]`. Within 128 blocks of a player, the islet becomes a Sable sub-level and follows
       a free path drawn at random (asked by the team, 24 December 2026): back and forth level, vertical or sloping (20 to 55°), 10 to 48 blocks, or a loop
       level, tilted or upright, 10 to 24 blocks, between Y 30 and 225. An island that set off before this change (all level) draws a new path when it loads. Mark `therift_drift` in `user_data`. It stops if a ship is less than 6 blocks away,
       turns back after 4 s of being blocked (and backs off again if a corner stays caught), sinks if its core is removed; a jump never carries it off (`ShipGroup`). Navigation config
       `theRift.driftingIslands`, `theRift.driftBlocksPerSecond` (1.5 block/s in the middle of the path; 0.6 before 24 December 2026: the team had
       never seen an island move, although ten were under way in their save). Trail of sparks under the core (`trails`, seen from 160 blocks).
       Debug: `/rift drift visit` (teleports onto the nearest island), `status`, `start <pos>`. **Pitfall**: the box of a sub-level is wrong on the
       tick of its assembly. Checked on the server: 15 islets of the four kinds, passengers carried (armour stands), walls, restart, copy of the team's world.
     - Sets (`dimension/content/GearEffects`, tags `rift_crystal_gear`, `petrified_bark_weapons`, `petrified_bark_armor`, `worn_by_the_rift`):
       crystal worn or stored repairs itself in The Rift (1 point per 10 s, x 4 during a storm); bark weapons slow for 3 s, its
       armour holds back knockback (0.1 per piece); Minecraft's tools wear out twice as fast in The Rift (`mixin/ItemStackWearMixin`).
       Dimension config `gear`. Approved by the team on 24 December 2026.
     - Book "L'équipement de la faille" (the equipment book; asked by the team, 24 December 2026): 6 pages on the effects of the sets, `HANDBOOK` of `tools/make_journals.py`;
       guaranteed in `warehouse` and `warehouse_parts`, and at the crafting table (book + rift crystal). To be updated if an effect changes.
     - `fruit_platter` (2 rift berries, lantern berry, mist bulb, bowl); recipe of `rift_moss_block`, which had no source.
     - Cries of the nine peaceful ones: made by the sounds thread, see "Cries of the 9 peaceful creatures" in the sounds.
     - Measured: 1,024 chunks generated, 7 islets with a core out of 30 micro-islands; four islets (85 to 1,638 blocks) moving, 0° of tilt,
       passenger carried to the nearest hundredth, turning back against a wall, stopping in front of a ship then resuming, core removed, restart, 1.6 ms per tick; wear 20 against 40 for an iron
       pickaxe; glider simulated on a fake player.
     - Not tested: everything that needs a client (real flight, pose, model in hand, tooltips, player standing on an island), waking by a player's
       approach, unloading of the chunks, multiplayer.
   - **Roots fallen on the ground (22 December 2026, seen in the team's save)**: `hanging()` of `tools/make_rift_world.py` looks for
     a ceiling with a full face (`has_sturdy_face`), not `solid`: leaves are "solid" but do not carry a hanging plant.
     `RuinFeature.floor` removes the plants that its paving no longer carries. A few mosses and flowers carried off by the water
     of the cascades remain, as in Minecraft. Area already explored: unchanged.
   - **Whales (22 December 2026, the team never came across any)**: one visit per player every 3 min on average (config
     `whales.averageMinutes`, 20 min before), born as far away as the simulation distance allows (`SkyWhale.attempt`), then it joins
     the player (24 blocks). Still one per area of 512, never two less than 192 blocks from the player at birth; area freed after 5 min without
     news (`RiftWorldData.whaleIn`). It turns back at the edge of the simulated area. Works in an existing world.
- **Bonus milestone (later, the team's decision of 7 December 2026)**: real home-made transparent portals,
  compatible with Sable, showing the other dimension live (like Immersive Portals, which is ruled out). Very big
  piece of work (two worlds loaded and drawn on the client, cut at the edge of the rift). In the meantime, the rift shows
  the subspace drawn in the current world (`RiftRenderer.tunnel`) and the change of world is hidden in the fade.

## Compiling / testing

- **Top of the cascades of the reefs (30 December 2026, asked by the team)**: it jumped by one block every 2 s when the water feeding the waterfall was missing. Minecraft
  shaved the waterfall from the top, `ReefWorks.refresh` put it back. Now the flowing water of a running waterfall is no longer recomputed (`ReefWorks.holds`, read by
  `FLOWING_RIFT_WATER.tick`) and `falls` also puts the sources back. Measured tick by tick, filmed with and without Sodium 0.8.13 (0.8.14-beta.2 and later require NeoForge 21.1.262).
- **Sodium (29 December 2026, bugs seen while shooting the trailer, fixed at the team's request; checked with a real client in the cloud, with and without Sodium)**:
  a mixin of `LevelRenderer` that touches `setupRender` must have a priority above 1000 (Sodium replaces the method, the game no longer started even with
  `require = 0`). When drawing a block, Sodium returns air for the blocks too far from its section: `ReefWater.isWet` then asks the world.

- GitHub home page (27 December 2026, asked by the team): `README.md` (English) and `README.fr.md` (French) say the same thing, to be changed
  together; images in `docs/readme`. The test protocols ("README" in the history above) are in `docs/tests-en-jeu.md`.
  Progress table to update at each dungeon or finished step.

- **Do not launch a Minecraft client on the team's PC without their agreement** (asked by the team, 23 December 2026: the window takes the mouse
  while they are doing something else). Test on the server without a window; if a test requires a client (screens, rendering, JEI), first ask for the
  right moment, group these tests, then close the client.

- Windows (main development PC since 8 December 2026): project in
  `C:\Users\<user>\Desktop\Rift-Navigator-create`. Only Java installed: Temurin 21 (system `JAVA_HOME` =
  `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`); Java 21 remains imposed by
  `gradle/gradle-daemon-jvm.properties` (Gradle 8.12 refuses Java 25). Git and Node.js (for the Blockbench MCP of
  `.mcp.json`) installed with winget. Commands: `gradlew.bat runClient` (test client, with JourneyMap
  1.21.1-6.0.10 as `localRuntime` for the landmarks, Modrinth version `journeymap_modrinth` in `gradle.properties`) or `gradlew.bat build` (jar in `build/libs`).
- Claude's Linux VM: the connected folder forbids deletions, so compile a **copy** outside the
  folder (`$HOME/work/rift`), with `-Prift.fastBuild` (no decompilation, 3 GB VM) and
  `-Dorg.gradle.jvmargs=-Xmx600m`. Background tasks die at the end of each call: launch everything in the
  foreground, less than 3 minutes. Test server: RCON on 25575 (password `test`), forceload the
  chunks used, then `sable spawn platform 8 minecraft:oak_planks` and `rift test @n 20 500 minecraft:the_nether`.
- Test server throttled since 24 December 2026 (PC frozen then restarted during a launch, cause not proven): 6 cores, low priority
  (`build.gradle` of the copy, `lance.sh`, `compile.sh`). Only one server at a time.
- Cloud (tried on 24 December 2026, 4 cores, 16 GB): allow in the environment the project's Maven repositories, `api.modrinth.com`,
  `cdn.modrinth.com`, `libraries.minecraft.net`, `piston-meta` and `piston-data.mojang.com`, `resources.download.minecraft.net`. In the copy only:
  `neoForge { neoFormRuntime { launcherManifestUrl = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json' } }`. Compiles in
  1 min. The real client also runs there, without sound (`Xvfb` + `LIBGL_ALWAYS_SOFTWARE=1`, ~15 frames/s): captures and videos without touching the team's PC
  (`/dbot cam` then `/spectate`, `tick rate 10` and video sped up twice). What it does not replace: the team's judgement in game.
- Windows (Claude on the team's PC): copy in `C:\Users\<user>\work\rift` (tar without build/run/.gradle/.git), `gradlew.bat
  compileJava` or `runServer`. In Claude's shell, reload the PATH from the registry and set `JAVA_HOME`
  (read from the Machine variables) before `gradlew.bat`. First `compileJava` on this PC: 3 min 36 (decompilation of NeoForge) (folder `run-server` of the copy: eula, flat world, RCON 25575 / `test`).
  RCON client: small Python script (packets type 3 then 2). Assembling a test ship by command:
  `sable assemble area x1 y1 z1 x2 y2 z2` (blocks placed with `/setblock`, generator and emitter included), then
  `execute positioned <near the ship> run rift jump @n RFT-XXXX`.
  Coordinates of a ship's plot: a temporary `LOGGER.info` of `worldPosition` gives them, then `data get block`
  and `setblock` work in the plot. Also exclude `gradle/wrapper` from the tar if a Gradle daemon is running (jar locked).
