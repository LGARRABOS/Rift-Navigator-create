# Changelog

All notable changes to The Rift. Minecraft 1.21.1, NeoForge.

## Unreleased

- Reef dungeon, the central temple is now one great gear puzzle. It is one storey taller and its belfry always rises above the lake. Closing a great valve still lowers the water, but the next wing only
  opens once the gears of the storey just uncovered link the driving wheel to the other one. At the bottom, the last gears start a great water wheel that empties the boss hall, flooded until then, and the
  great door opens, in a new cutscene. Gears (small, medium, large) drop at random from the creatures of the dungeon, those still missing first, and one that is lost can always be found again. The
  temple's own valves, falls, cage and bell puzzle are gone.
- Reef dungeon: no more creatures out of nowhere. They come from spawners; only the ruined town keeps filling up again by itself. Empty rooms are now traps: the gates fall, and open once everything
  inside is dead. The room of the five valves locks behind you and floods while you solve it.
- Reef dungeon: the great wheel hall is larger and has a single idea. Carry the jars over turning bridges to open the way: no jump gets you across, and next to a valve, lights show which bridge
  it turns and where that bridge will stop. Statues slide until something stops them, and running
  into one is enough to push it. The first lesson room stays shut until its valve is turned, and fills up to the ceiling.
- Reef dungeon: the statue room has a new layout, longer, without a straight line, and it can never get stuck. The Lagoon Hermit is now there from the start, asleep under the water of its flooded hall; it only
  wakes once the hall is empty.
- Reef dungeon: the boulder lesson has a new room and a real carved ball. It comes out of a mouth, follows you along the gallery, falls, then rolls down a lane marked in red. Coral massifs and broken
  columns now stand on the bed of the drained lake. The Hermit shows in the cutscene of the great wheel, fish no longer swim in the waterfalls, and the shrine of the landing is off the arena staircase.
- Reef dungeon: the dark phase is seen again in its open air; its rooms stay lit. Storms no longer reach inside: outdoors, they show as a dark phase that beats, with lightning in the sky and no fog.
  The waterfalls of the great wheel no longer stop in mid-air, and the carved ball rolls instead of sliding. On an already explored island, run `/rift reef rebuild` once (server and players need the same jar).
- Red zones on the ground now belong to bosses and the stone watcher only. The rolling urchin, the spitting jar, the large golem of the forest lesson room and the crystal bramble warn by their gesture,
  a sound or crumbs of the ground. Damage is unchanged; room traps keep their zones.
- Reef dungeon: the server no longer freezes for several seconds when a player first gets there after a restart. Dropped right in front of it, the dungeon wakes up a few seconds later.
- The crafting table gives way to specialised benches. The Castaway Workbench (wood, stone, canvas, furniture, food) and the Castaway Forge (rift alloy, tools, weapons, armour) show their items on
  large cards over the whole screen, with pages and a search, what you can make first, and take the materials from your inventory. To get a workbench, right-click a crafting table with a crystal shard, rift dust or a brass ingot; the forge is made at it.
  Stone slabs, stairs and walls are cut at the stonecutter only. Petrified bark gear is made
  from the matching crystal piece. Server and players need the same jar.
- Two more benches, made at the Castaway Workbench: nothing of the mod is made at a crafting table any more. The Navigation Table makes anchors, keys, the console, the connector, flywheels and the Wayfarer
  Stone; right-click it with an engraved key to copy it onto a blank one. The Mechanic's Bench makes the rift machines, conduits, converters and pistons; right-click it with a blueprint to pin it there
  for good, for everyone who works there. It keeps its blueprints when broken, and a blueprint you only carry works too. The Rift Workshop is now made from a Castaway Workbench instead of a crafting table.
- The four benches improve along the adventure. Right-click one with 3 carapace plates (Lagoon Hermit) for level II, then with 4 petrified bark (Sylvan Guardian) for level III. Level II also takes materials
  from the chests within two blocks, level III crafts in batches. The Hermit's Shield and the Rift Mixer ask for level II; petrified bark gear, the Rift Workshop and conduits II ask for level III. The mixer
  and the workshop no longer need a blueprint. A bench changes look with its level and keeps it when broken. An item made from another one keeps its enchantments and its name.
- The Rift Workshop also makes everything the benches make, by itself: click its brass-rimmed cell with the item you want and feed it with hoppers.
- Rebuilt quarters of the town offer a level III bench: the workbench at the logging site, the forge and the mechanic's bench at the craftsmen's, the navigation table at the port.
- The refuge's trunk also gives a pickaxe, an axe, a shovel, a hoe (with their own drawings) and a workbench, once per player, including those who had already taken their outfit. A workbench stands next to it.
- Charging a jump now depends on the distance as well as the size of the ship, and goes as fast as your ship supplies rotation: the generator takes all the spare capacity of the network, flywheels
  included (16,384 SU at least, 10 seconds at least). Short jumps charge up to four times faster, very long ones ask for up to three times more energy. New options `shortJump`, `longJump` and
  `minSeconds` under `charge` in `config/therift-server.toml`. Server and players need the same jar.
- The arrival rift only opens when the ship arrives, no longer during the charge: on a very short jump, it cracked the sky inside your own ship.
- Dungeons can reset by themselves: set `dungeons.resetHours` in `config/therift-dimension-server.toml` (0, the default, means never). That many hours after the first boss of a
  dungeon is beaten, its walls, chests, puzzles, creatures and both bosses come back, as soon as no player is in or near it. Anything players placed or left inside is lost; they keep
  their biomes, advancements, gear and freed captives. Only the time the world is running counts, and no restart is needed. `/rift dungeons` lists the beaten dungeons and the time left,
  `/rift dungeons renew` resets the nearest one early.
- New settings screen for every option of the mod: the gear on the title screen and in the pause menu, or "Config" in the mod list. In your own worlds, changes apply at once.
  On a server, the server's values are shown but only its config files can change them. The comments in the config files are now in English only.
- Every new player can do the temple: when someone who has not done it comes near and nobody is inside, its trials close again and its chests refill. The village forge stays lit
  and the town is not touched. Each of the four wing chests now holds all the materials for one glider and one grapple. `/rift temple renew` does it at once.
- Crash Island can no longer be built on: in Survival, players neither place nor break blocks there, village and temple included. Ores, crystals, crops and plants can still be
  gathered. Turn it off with `crashIsland.protected = false` in `config/therift-dimension-server.toml`.
- The town and its airship have been redesigned, with 74 new castaway blocks: canvas, rigging, furniture, signs, workshops, quay and sawmill. All eleven quarters can now be
  rebuilt, each in one step, and the airship repairs itself for free once the lumber site, the inn and the gardens stand again. The chapel is now the care centre, where the wounded rest.
  On an already explored world, run `/rift temple build` once: whatever you had rebuilt goes back to ruin, then rebuilds itself for free. Server and players need the same jar.
- Town and airship: nothing floats any more. Canopies are in one piece, hung cabins have a rope at every corner, and loose bits are gone, in ruins as well as repaired. On an already explored world, run
  `/rift temple build` once; a town already rebuilt corrects itself for free.
- Temple of the starting island: the sheer pits and cut slopes on both sides of the facade are gone, the ground now joins the mountain, the hill and the coast. On an already explored world, run
  `/rift temple build` once.
- Fixed: the crystal and cracks of a lit Waking Stone turned grey when some other blocks were in view behind it. Client only.
- Waking Stones: you now arrive a few blocks in front of the stone, in the clearest spot around and facing the open space, instead of pressed against it or a wall.
  Works for every stone, crafted ones included, when travelling by map or respawning. Nothing to run on existing worlds.
- Advancement screen reworked: the adventure opens on a map of the places, and each place opens its own page with its advancements only. A dotted line is
  drawn only when the first advancement is needed for the second, and lights up only once both are earned. Before you first enter The Rift, only the
  Navigation page is shown.
- Waking Map: carrying it shows a small round map at the top right, turned the way you look. It takes the place of JourneyMap's or Xaero's minimap in that corner; a
  button in the map hides it.
- Waking Map: zoom in and every island is now drawn block by block, not only the village. Waking stones, other players' included, are added to the map when you
  walk past them. Clicking one is only needed to respawn there. Server and players need the same jar.
- Fixed: the top of the reef dungeon waterfalls could jump by one block every two seconds. Existing worlds repair themselves.
- Fixed: the game did not start when Sodium was installed, and reef waterfalls had dark bands every 16 blocks with it.
- A small ruined town now surrounds the airship: ten quarters, each with its own use (trading, repairs, healing, meals, crates, ore, crops, forecasts, watch, wood).
  On an already explored world, run `/rift temple build` once.
- Village invasions: once the forge is lit, monsters from the captured biomes attack a quarter shortly before some dark phases. A lost quarter is taken over and can
  be freed at any time. After the Sylvan Guardian, the crystal fields attack too: they take nothing, they hunt the players. Attacks scale with the players present and the last dungeon beaten, and never come for idle players or players in a dungeon.
- Village invasions have their own music: one track for attacks on a quarter, one for the hunt that follows the Sylvan Guardian.
- Village invasions can be turned off: `invasions.enabled = false` in `config/therift-dimension-server.toml`. A running attack stops and lost quarters are given
  back, without a restart.
- Village invasions reworked after the first tests:
  - Invaders now come out of a real breach that tears open from the ground and closes behind them.
  - Breaches open in a clear street, on level ground, facing the way in: no longer against a wall or half buried.
  - A lost quarter is clearly overgrown, and one of its buildings becomes the invaders' stronghold. It keeps producing monsters while you are there: slay the
    leader, then destroy the graft inside. The survivors run for their breach.
  - Quarters are easy to read: name on entering, visible border, banner posts at the entrances, and on-screen status, direction and distance during an attack.
  - What each quarter offers stands out: glowing base, floating emblem, and what it does and whether it is ready when you come close.
- `/rift temple build` no longer freezes the server for several seconds when the start island is not fully generated.
- Reef dungeon reworked: new blocks throughout (stone, teal tiles, bronze, shells), gardens and ruined city that sit in the landscape instead of on top of
  it, lit rooms, a proper hall before the first boss, and both arenas resting on a bank of clouds. A wall of rock no longer blocks that hall.
- Reef dungeon: the waterfalls shut little by little as you close the valves and always reach the lake. The side wings stay behind a bronze gate until the lake
  has dropped to their level.
- Reef dungeon: gates now grind and slide up into the wall instead of vanishing.
- The great door at the bottom of the lake is lit from the front, and the summit cutscene shows the whole ruined town.
- Reef dungeon: the ruined village is now a real town with streets, a square, domes and towers, and an ancient wall with gates and breaches rings the town and
  the dungeon. The lake temple is a round, three-storey hall, and the aqueducts run from the great statue to the waterfalls.
- Reef dungeon, more to fight: hostile creatures are spread over every part of the dungeon, in groups, and come back after a while. Two new ones: the Spear Fish aims along
  a line of bubbles, then charges, and gets stuck in walls; the Rolling Urchin swells up, fires its spines all around, then stays bare and vulnerable for a moment.
- Reef dungeon: Spitting Jars now move, breathe, flinch, spit and break visibly, even when nobody is their target.
- Reef dungeon, puzzles redone: five falls to close in the order they are shown, a boulder that warns before it falls, linked lock basins, and three valves to turn against
  the clock in the flooded district.
- Reef dungeon, two halls rebuilt: in the canal hall, push three statues over the mouths that feed the waterfalls. In the great wheel hall, the wheel turns but three gears are
  missing between it and the door: win them in three new rooms (counterweights, turning bridges, measuring basins), then find where each one goes. On an already explored
  island, run `/rift reef rebuild` once.
- Reef dungeon: far fewer creatures (118 places instead of 288), and each one takes twice as long to come back. No rebuild needed.
- Reef dungeon: water now pours in from the ceiling and rises little by little. No valve is stuck in a block any more. The great valves always play their cutscene, for
  everyone around the lake.
- Reef dungeon: the ancient wall now closes the land completely: each end crosses the edge of the island and finishes on a tower over the void, and the bare ground inside it has become quarters: a
  promenade, houses, round temples, pools, orchards and a theatre. The grapple goes out on the wall and everything inside it.
- Reef dungeon: the glass well on the garden front is gone. The way up to the first temple is now behind the waterfall, where a small puzzle makes the water rise
  and carry you to the top. Dungeons already under way stay open. Existing worlds: `/rift dungeon rebuild`.
- Reef dungeon: the garden waterfall ends in a round basin, the ground in front of it is level, and the square slabs of sand around the lake are gone.
- Reef dungeon: valves sit on the side of their posts, the stairs to the first boss are even from top to bottom, and loose blocks around the site are gone.
- Reef dungeon bosses are asleep in their arena from the start. Flood water has a single look and drains layer by layer, wild creatures no longer spawn in the
  arenas, and rift storms are no longer felt under a dungeon roof, glass included.
- Reef dungeon cutscenes: the first sight of the lake and its statue, each great valve lowering the water, a longer look at the first boss asleep in its hall, the lake
  coming back after its defeat, and the gong opening the way below. None plays during a fight, and all can be skipped.
- Pop-ups (advancements, tips) no longer cover a cutscene: waiting ones show up once it is over.
- `/rift dungeon rebuild` and `generate` now work on the reef dungeon when it is the closest one. Rebuilding also refills the lake and redoes the land around it.
- **Advancements**: 53 of them in three tabs. The adventure from your arrival to the reactivated Guardian is one line to follow, with optional and secret side
  branches; the two other tabs cover life in The Rift and navigation. They never appear over a cutscene.
- **Advancement screen**: a full-screen map of your journey, with the village, the temple, the reefs and the petrified forest as floating islands that light up as you go. Click a
  step for its details, zoom and drag to look around. A button in the top right corner switches back to Minecraft's own screen.
- Fall damage in The Rift now matches its weaker gravity: it starts above 5 blocks instead of 3, so ordinary jumps no longer hurt.
- Temple: a beaten watcher stays beaten. In the lower hall the five statues are sturdier instead of rising again; in the second watcher room, the last one
  cannot be felled while a floor seal is unlit, since its hammer is still needed.
- Temple, glass dome: after a death or a fall, clouds now form in front of either balcony to bring you back to the heart island, whether or not the fight is still on.
  Once the last watcher falls, both bridges rebuild themselves.
- Temple: once the summit burns, a broken arch rises next to the altar and a real rift tears open inside it, in the last shot of the summit scene. Step through it to be back in the village shelter at once.
- The rift compass works: found in the trunk of the airship refuge, it points each player to the next step of the adventure (hidden temple, ember forge, reef
  dungeon, petrified forest dungeon). Right-click for the distance. Lost it? The trunk gives another one.
- In a new world, the nearest great island is always a reef and its nearest neighbour a petrified forest. Worlds already explored keep their islands.
- Journals of the wrecked village corrected: length of the dark phase, where the lands lie, and the way forward.
- The bare islet west of the temple is now a small ruin of the same giant, with trees, ivy and a broken stairway facing the mountain. Its brazier lights up with
  the summit. Still only within reach of the grapple or the glider.
- Temple: walls, bowl alcoves, doorways and the summit floor reworked by hand, and the net of clouds under the glass lantern no longer has holes along its edge.
- The Hermits move again: since their animations were reworked, the game failed to read them and both bosses stayed frozen in one pose. The Lagoon Hermit
  also has new claws (by Thibaud).
- Cutscenes no longer flicker with Distant Horizons (the back of a room vanished for a frame or two).
- The terrain around the player no longer stays empty at times after a cutscene that showed another place.
- Fixed a Minecraft bug that could freeze the server while stopping, right after new terrain was generated.
- Cutscenes that show a place far from you no longer have missing chunks of terrain, with or without Distant Horizons: the terrain now follows the camera.
- Travel redrawn: the vortex is now a tunnel of real clouds, and the world you are heading to is set in the far end of it from the start. You fly into it to arrive.
- Dungeons and the temple no longer darken during the dark phase: the light fades back in as you enter, and out as you leave.
- Dungeon training rooms, forest and reefs, keep your progress when you leave, and another player coming in no longer resets them. A failed or abandoned
  melody always plays again, and no puzzle gives its answer away any more.
- The time left in an arena trial stays visible, including after reconnecting in the middle of it.
- Liquids and ice can no longer be placed in the dungeons and the temple, by bucket, dispenser or Create pipes (Creative excepted).
- Reactivated Guardian: no more misleading red circle at its feet during the triple quake.
- Everyone must update: older versions of the mod cannot join.
- Temple: torches are now picked up unlit from stands and lit, like every brazier, with a right click. The cloud room is deeper and cannot be crossed without
  bouncing, the lower hall is harder, watchers knock you back, and the glass lantern has real stairs. New scene when the fourth bowl burns: a great fire
  takes in the middle of the nave. Lighting the summit now shows the village and its cold forge, and the ember heart starts to glow.
- Temple: torches burn much longer (30 seconds walking), and every wing that needs one now has a stand and a lit fire. The great fire of the nave and of the
  summit is a real volume that fills its hearth. The lower hall is a real fight: the statues catch fire, and flames burst under your feet between two breaths.
  Under the glass dome, all four watchers now fight, and the clouds only come back for a player who fell. Every brazier of the trail now lights up.
- Rift clouds: walking or hopping on them no longer bounces you around; a real fall always does.
- **Reef dungeon** (first playable version), one on each large reef island: a temple under a lake. Close the four great valves to empty the lake
  level by level, then find the way down to the hanging arena and the cistern below. Two bosses, the Lagoon Hermit and the Hermit of the Depths.
  The fight mechanics are taught beforehand in small rooms, without a word. New reef blocks, creatures (Moss Crab, Spitting Jar), loot, the
  Tide Fountain that repairs gear, and four cutscenes. Reef islands you already explored do not get one.
- Reef dungeon: the Lagoon Hermit's arena, its stairs and the fountain room are now under glass domes that never break. The only way in is
  through the temple. Cliffs, gardens and shores now blend into the island (on islands not explored yet).
- Both Hermits, the Stone Watcher and the reef creatures have reworked animations. The Air Minnow has a new model (by Piottry): it swims slowly when calm
  and darts away when it flees.
- Reworked models and animations (by Thibaud): Bark Larva, Cloud Bird, Crystal Bramble, Crystal Turtle, Prism Moth, and new fins and horns for the Mist Seahorse.
- Village: the workshop in the tail of the airship is rebuilt. A real front with a gear rose window, a relief gate and a balcony reached from both terraces;
  inside, a great wheel in its pit, two tanks, two galleries, a crane and glass roofs. The broken condenser, the ember forge and the chests have not moved.
  Worlds already started: `/rift temple build` (run it again).
- Village: the workshop entrance is redone, with a symmetrical porch, two open sliding doors and a slate forecourt that runs from the street to the
  condenser. In a world already explored, run `/rift temple build` again.
- New starting gear: the castaway outfit and its blade, free, once per player, in a trunk inside the village refuge.
- The glider and the grapple are now made on the starting island, at the ember forge of the village workshop. The forge is cold: relight it
  with the ember heart, hidden in a temple inside the north-west mountain of the crash island. Their old recipes are gone.
- New temple: a gorge, a giant stone face, four wings that each teach one thing (clouds, a flame to carry, stone watchers, breath), a descent and a
  way out at the summit. No boss. A trail of braziers lights up all the way to the village.
- New creature: the Stone Watcher, a statue that wakes when you come close.
- Temple, second version: rebuilt interior with its own set of 22 temple blocks, a new flame-carrying room instead of the conduits, a glass lantern
  under the island around the heart, no more statues or teeth. The trail now goes through the village side and stops at the nose of the airship
  (it used to tear it open). `/rift temple build` also updates a temple from the first version and repairs the airship.
- Temple, after the first visits: a paved road from the crash site to the village again, drafts that really throw you down the corridor (no damage), and no
  more floating leaves, stumps or rocks around the temple, the glass lantern and the last staircase.
- Temple: a colossal door in the mouth of the stone face that opens as you arrive, a scene when you enter and another for the final climb, which now takes
  you almost to the top. The four wings are longer: three fires above the clouds, five braziers burning together, seals only a watcher's hammer can light,
  embers for the great mask to kindle.
- Temple: natural banks on both sides of the pool, a softer mountain behind the head, and a properly finished corner in the watchers' wing.
- Temple: ornate double doors that light up and slide into the walls instead of grates, a finished hall behind the great door, wider stairs, and jumps in the
  cloud room that all work without any gear. The flame is carried on a temple torch that visibly burns down. Rising sparks and floor lights show what is left
  to do. Taking the heart now collapses both bridges: you fight on an island above the clouds, and falling is part of it. New fire everywhere, and a
  huge blaze at the summit.
- Worlds already started: `/rift temple build` (operators, with `debug.testCommands` on) adds the temple, the trail and the forge, once.
- Rifts redrawn: the sky cracks like glass, pieces break off and float, then the air tears open on the islands of the world beyond, which
  shift as you move. Threads stitch the tear shut when it closes. Crossing rules are unchanged.
- Inside The Rift, rifts now show the Overworld. The eye that watches closed biomes breaks the sky like glass when it appears, and a storm no longer hides it.
- The same breaking glass now appears in the vortex of a diverted ship, which shatters as it turns red, around the eye of the voice, and for an
  instant in the sky behind each rift storm lightning.
- `/rift wreck force` no longer needs the Ender Dragon to be defeated.
- New title screen: an airship entering a huge rift, with its own buttons and music. The button in the top right corner switches between it
  and Minecraft's title screen, and your choice is remembered (`therift-client.toml`).
- Shipwrecks: once the Ender Dragon has fallen, a jump can be diverted and end on the crash island of The Rift. The chance starts at
  2% and rises by 1% with every successful jump on the server, up to 50%. A ship without a living crew is never diverted.
- A diverted ship comes down on its own, breaks nothing and hurts nobody, then stays pinned to the ground with empty cells.
- Only one shipwreck at a time: nothing else is diverted until every castaway has left The Rift.
- The distress beacon also opens the target and departure anchors: their screen can open a one-way rift for rescuers.
- The navigation console shows how unstable the rift is.
- Rift machine screens redrawn in the brass and grey style of the navigation console.
- New `shipwreck` section in the server config.
- Ships built with the Physics Assembler: machine contents are no longer duplicated, drills turn with the ship, tier 1 and 2 anchors
  stay on the ground, a connector anchor works again after its ship is disassembled, and a docked connector no longer duplicates.
- Fixed: a ship recalled from far away, with nobody near it, never entered its rift.
- Another player's anchor can no longer be carried off with glue and a Physics Assembler: only its owner can move it.
- The price of a jump shown everywhere is now the charge really taken from the cells, which are always emptied whole.
- Fixed: reconnecting aboard a ship that had changed dimension could drop you into the void.
- Fixed: long announcements were cut off at the edges of the screen, and the generator status ran out of its window.
- Anyone standing on a docked daughter ship is now torn apart too when the mothership jumps, after the same warning. People on the
  ground beside a departing ship, or on a ship that stays, are neither killed nor taken along.
- Fixed: passengers of a docked daughter ship got no countdown, vortex or message when the mothership jumped.
- Nobody flies in The Rift: elytra do not open, flight granted by other mods is suspended until you leave, and ships get neither
  lift nor thrust. The Rift Ray still flies. Pack makers can extend the `therift:no_flight` item tag and the
  `therift:grounded_mounts` entity tag; each part can be turned off in the server config.
- Once the Ender Dragon has fallen, something vast in The Rift opens its eye and speaks to each player, once. The world sinks into
  black fog, its own music takes over, and you cannot move or be hurt until it is done.
- It speaks again, once per player each time: when you first enter The Rift, first die there, first set foot in the Abyss and
  first come home. Lines for the three dungeon bosses are ready for when the bosses arrive.
- If the voice catches you in mid-air (gliding or falling), you are held in place, get your momentum back when it ends, and take no
  damage on that landing.
- Grapple, glider, ender pearls and chorus fruit do nothing while a scene holds you, and a hook already out lets go. They work again
  as soon as it ends; if you were flying, you drift down slowly and your glider reopens by itself.
- New cutscenes: both Forest Guardians waking up, the fall of the first one and the library gate, your first arrival on foot, your first
  rift crossed aboard a ship, and every shipwreck seen from outside. All but the shipwreck play once per player; hold Escape to skip.
  The first Guardian's fall now ends in the crypts, on the tomb you should visit next.
- Rift Ore no longer generates on the dragon's island, only on the outer End islands.
- **Very long jumps**: the 100,000 block limit is gone, distance costs less and less per block beyond 2,000 blocks, and a jump
  never costs more than 96 CU (a generator full of basic cells). Settings: `jumps.rangeLimit` (0 = no limit, replaces
  `maxRange`), `cost.fullPriceDistance` and `cost.maxCost`.
- Navigation console: long messages are no longer cut off, and an anchor's name no longer hides under the ship arrow.
- **Natural rifts** (off by default, `naturalRifts.enabled` in `therift-dimension-server.toml`): once the Ender Dragon has been
  defeated, a rift sometimes opens near a player, pulls them in and drops them on the crash island. Run while you are far: within
  4.5 blocks there is no escape, and walls or holes will not save you.
- Dying in The Rift keeps inventory and experience; you wake up in your bed there, or in the colony.
- The Distress Beacon opens a rift for your friends where you came in; the Return Beacon brings you home.
- **Rift machines**: the condenser gathers rift energy in The Rift or burns rift dust and crystals; conduits carry it to the
  battery (which recharges cells), crusher, press, mixer, workshop and drill. Hoppers feed them from the top and sides and
  empty them from below. JEI and Jade are supported. Settings in the `machines` section of the config.
- Crafting a machine needs its blueprint, which is not used up: look in the colony warehouse and in ruins.
- The colony's broken condenser can be repaired with iron, copper and rift crystals.
- **Peaceful creatures**: Rift Gleaner, Crystal Turtle (shear it for shards), Cloud Bird, Rift Fish, Rift Firefly, Prism Moth,
  Isle Glider, the very rare Sky Whale, and the Rift Ray: tame it with Rift Berries, saddle it and fly where you look. A tired
  ray lands by itself and never drops you into the void. New food, eggs, fish bucket and Rift Ray Saddle.
- **Hostile creatures** in the three dungeon biomes, twice as frequent when the rift goes dark: Petrified Sentinel, Crystal Bramble
  and Bark Larva; Shard Swarm, Prismatic Strider and Crystal Shooter; Abyss Prowler, Void Jelly and Torn Shade. Health, damage and
  numbers are set in the `monsters` section of the config. None spawns on the crash island.
- About half as many creatures around the player, peaceful and hostile, with a limit per species. Only flying creatures live on the
  crash island.
- The Petrified Sentinel is now knocked back when hit, and flying creatures keep the momentum of a hit.
- Fixed: hanging roots grew under leaves and dropped to the ground as items in newly explored areas.
- Sky Whales now pass near each player every three minutes or so (`whales.averageMinutes`), and no longer stall at the edge of the
  simulated area.
- Converters turn Create rotation into rift energy and back (a quarter is lost each way), and rift machines also read
  crushing, milling, pressing, mixing and mechanical crafting recipes. The press also compacts 4 or 9 identical items that have no sheet recipe, and the
  workshop makes sequenced assemblies that need no fluid.
- Every rift machine can now be built with what The Rift provides: guaranteed rift cores and crystals in the colony warehouse, a
  rift core recipe without lava or ender pearls, andesite and quartz from the crusher, and rift cobblestones that work for
  furnaces, stone tools and pistons.
- Fixed: assembling a ship duplicated the items waiting in a full drill and the parts already put in a broken condenser.
- New Rift Alloy (ingot, nugget, sheet), the metal of the rift machines.
- The ship now waits inside the arrival rift during the vortex and flies out of it when the vortex ends.
- Fixed: a ship with players aboard came to rest tilted by about 14 degrees after a jump. It is now kept level until it stops.
- The rift interior is drawn as the same swirling vortex.
- The vortex is now a swirling tunnel of blue-grey clouds with a violet heart and lightning flashes.
- **Rift vortex replaces subspace**: the ship now jumps straight to the anchor. Players aboard see a full-screen
  animated vortex (white flash, spiral tunnel, white flash, arrival) instead of the subspace dimension and the
  vanilla loading screen; the mouse stays grabbed and nothing interrupts the game. The vortex lasts 3 s + 1 s
  per 1,000 blocks (5 minutes at most), or longer while the arrival world loads. Config section `passage` replaces
  `subspace`. The `therift:subspace` dimension is gone: a ship left in subspace in an old save is lost.
- Fixed: with Distant Horizons, nights, storms and the fog of some biomes no longer hid anything. Its distant terrain now follows
  The Rift's fog, so everyone sees equally far.

## 0.5.0-beta (first public release)

### Milestone 5: integrations and release preparation
- **JEI**: cell charging category, anchor key copy example, information pages for every block and item; incomplete
  sequenced assembly items hidden.
- **Jade**: tooltips for the console (ship, owner, selected anchor, cooldown, jump refusal reason), generator,
  emitters, anchors, connectors, cell charger and flywheel bearing.
- **CC: Tweaked**: peripherals for the navigation console (inspect, select an anchor, jump, cancel, fleet), rift
  generator, anchors (read only) and flywheel bearing; `rift_jump` event. See `docs/computercraft.md`.
- **Create Display Link**: seven display sources (destination, jump status, known anchors, generator charge and
  cells, anchor code, flywheel energy).
- **Protected zones**: a ship cannot arrive where its owner (or the player launching the jump) may not build:
  spawn protection, world border, any claim mod that cancels block placement, and Open Parties and Claims directly.
  Checked before the jump and again when leaving subspace. Config section `protection`; operators bypass by default.
- Cancelled anchor placements no longer leave ghost anchors.
- Test commands (`/rift warp`, `jump`, `charge`, `push`, `level`, `velocity`, `test`) now need permission level 4
  and the `debug.testCommands` option (off by default). `/rift anchors` and `/rift snapshot` stay available to
  operators.
- Test ship schematics are no longer shipped in the jar.

### Milestone 4: economy, mothership and docking
- Rift dust, rift core, reinforced rift cell (32 charge units), Create recipes (crushing, heated mixing, sequenced
  assembly, mechanical crafting) and anchor key copying.
- Kinetic cell charger: fills cells with rift dust using Create rotation; automation friendly.
- Mothership anchor: placed on an airship, follows it; ships arrive above the mothership.
- Rift connector and connector anchor: automatic docking on arrival, with an animated approach; fleet tab in the
  console to link, unlink and recall daughter ships.
- Ponder scenes for the main machines, animated generator and flywheel rotors, French and English translations.

### Milestone 3: visible rifts and subspace
- Rifts are real portals: the emitter projects a beam, a rift forms in front of the ship and pulls it in; the
  arrival rift opens above the anchor. Colours per destination dimension.
- Subspace transit: the ship waits in a dedicated dimension for a few seconds, then exits above the anchor with its
  momentum. A blocked arrival sends the ship back home and refunds its cells.
- Lethal crossing: living things standing on deck die unless seated or protected by a tier 3 emitter.
- Tier 2 and tier 3 emitters, End anchors guarded by the dragon, chunk loading at the arrival point, ship
  snapshots before every jump (`/rift snapshot`), `RiftJumpEvent` for other mods.
- Create-styled screens for the console, generator and anchors.

### Milestone 2: anchor network and costs
- Dimensional anchors (tier 1: same dimension, tier 2: all dimensions), engraved anchor keys, navigation console
  with radar, rift generator and emitter.
- Anchor scan preview before placement, arrival alerts near the anchor, access modes (public, or private with a list of allowed ships).
- Rift ore in the End, rift cells and jump cost based on distance, ship size and dimension change.
- Kinetic charging of the generator, flywheel bearings and masses to store rotation, server configuration.

### Milestone 1: jump engine
- Moves a Sable airship and its passengers between positions and dimensions (via Dimensional Sable), with seated
  players kept in their seats.
