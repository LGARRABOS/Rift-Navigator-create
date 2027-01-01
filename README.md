<div align="center">

<img src="docs/readme/banner.jpg" alt="The Rift: an airship and a sky whale coming out of a rift between floating islands" width="100%">

# The Rift

**Tear the sky open with your Create airship. Jump anywhere. Mind what is waiting on the other side.**

An addon for [Create](https://github.com/Creators-of-Create/Create) and Create: Aeronautics.

![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-7b3fb5)
![NeoForge 21.1.247+](https://img.shields.io/badge/NeoForge-21.1.247%2B-e4b763)
![Status: in development](https://img.shields.io/badge/status-in_development-c65bd6)
[![License: MIT](https://img.shields.io/badge/license-MIT-4b4f9e)](LICENSE)

**English** · [Français](README.fr.md)

[Airships](#jump-with-your-airship) · [The dimension](#explore-the-rift) · [Progress](#where-the-project-stands) · [Install](#install) · [Documentation](#documentation)

</div>

> [!NOTE]
> The Rift is still being built and has **not been released yet**: there is no download on CurseForge or on this page.
> [Where the project stands](#where-the-project-stands) tells you what already works and what is missing.

## Jump with your airship

<img src="docs/readme/rift.jpg" alt="A purple rift tearing open in front of an airship above cherry trees" width="100%">

1. **Mark a destination.** Place a dimensional anchor on the ground and engrave an anchor key on it.
2. **Teach it to your ship.** Show the key to the navigation console: the anchor appears on its radar.
3. **Power up.** Load rift cells into the rift generator and spin it with Create rotation.
4. **Go through.** The emitter tears a rift open in front of the bow. The ship is pulled in, crosses the vortex without a
   loading screen and comes out above the anchor, in this dimension or another one.

**Stay seated.** Anything standing on deck is torn apart by the crossing, unless the ship carries a tier 3 emitter.

- **A network of anchors**: public or private, within one dimension or across all of them.
- **Fleets**: mothership anchors that travel with a ship, connectors that dock arriving ships by themselves, and daughter
  ships you can recall from the console.
- **Real logistics**: rift ore from the End, a kinetic cell charger, flywheels that store rotation. The price of a jump
  depends on distance, ship size and dimension.
- **Made for servers**: claims and spawn protection are respected, every ship is saved before it jumps, and costs, cooldown
  and rift behaviour are configurable.

## Explore The Rift

Once the Ender Dragon has fallen, a jump can go wrong. Your ship is dragged into The Rift, a dimension of shattered islands
where nothing you build will fly.

<table>
<tr valign="top">
<td width="50%"><img src="docs/readme/shipwreck.jpg" alt="An airship falling out of a rift above a teal clearing"><br><b>Shipwreck.</b> Your ship comes down in one piece, then stays pinned to the ground. You carry on by foot, glider and grapple.</td>
<td width="50%"><img src="docs/readme/village.jpg" alt="A village inside the shell of a giant airship on a floating island"><br><b>The abandoned village.</b> Other castaways once lived inside the shell of a giant airship. Their journals, workshop and chests are still there.</td>
</tr>
<tr valign="top">
<td><img src="docs/readme/reefs.jpg" alt="Coral, golden moss and arches around a violet sea"><br><b>Rift Reefs.</b> A torn-out seabed: giant corals, violet seas, sunken ships and whale bones.</td>
<td><img src="docs/readme/petrified-forest.jpg" alt="A colossal dead tree above a pale forest"><br><b>Petrified Forest.</b> Ash dunes and stone trunks around a colossal dead tree. Its dungeon is underneath.</td>
</tr>
<tr valign="top">
<td><img src="docs/readme/crystals.jpg" alt="Pink and cyan crystal spires on pale islands"><br><b>Crystal Fields.</b> Pink and cyan spires, geodes and creatures made of shards.</td>
<td><img src="docs/readme/eye.jpg" alt="A huge purple eye opening in the sky"><br><b>Something is watching.</b> The deepest biomes are closed to you at first. Walk in, and an eye opens in the sky.</td>
</tr>
</table>

<img src="docs/readme/sky-whale.jpg" alt="A blue sky whale carrying a small garden on its back above the reefs" width="100%">

- **Wildlife**: more than twenty creatures, from the Sky Whale to the Rift Ray, which you can tame, saddle and fly.
- **Rift machines**: gather energy from the dimension itself, carry it through conduits to a crusher, press, mixer, drill and
  workshop, or convert it to and from Create rotation.
- **A living sky**: calm and dark phases, storms that recharge your cells, islands that drift, ruins in every biome.

### Dungeons and bosses

<img src="docs/readme/guardian.jpg" alt="The Sylvan Guardian raising its arms above a player, red circles marking where it will strike" width="100%">

Under the Petrified Forest sleeps the **Sylvan Guardian**. Four wings teach you, without a word, everything the fight will ask
of you. Red on the ground always means danger, and nothing else does. Beat it once, and a harder fight is hidden in the crypts.
Fights scale from one to four players.

## Where the project stands

| Part | State |
| --- | --- |
| Airships, anchors, rifts, fleets, docking | Complete |
| The dimension: islands, biomes, ruins, weather | Playable |
| Shipwrecks, the abandoned village, rift machines, wildlife | Playable |
| Petrified Forest dungeon and its two bosses | Playable, still being tuned |
| Rift Reefs dungeon and its two bosses | First version, being tested |
| Temple of the starting island | Playable, being tested |
| The ruined town: rebuilding, residents, invasions | Playable, being tested; it opens with the Abyss dungeon, to come |
| In-game settings, advancements, map | Playable |
| Crystal Fields and Abyss dungeons, final boss | In progress: the buildings exist, not the trials nor the bosses |
| Coming home from The Rift in survival | To do: the Return Beacon needs items from the missing bosses |

The full history is in the [changelog](CHANGELOG.md).

## Install

There is no public release yet. To try the current state, build the mod yourself with **Java 21**:

```sh
git clone https://github.com/The-Useless-Team/Rift-Navigator-create.git
cd Rift-Navigator-create
./gradlew build
```

On Windows, use `.\gradlew.bat build`. The jar is written to `build/libs`; put it in your `mods` folder with the mods below, on
the client and on the server. To start a ready-made test game instead, run `./gradlew runClient`.

> [!WARNING]
> Back up your worlds. Blocks and terrain can still change between two builds.

| Required | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 or newer |
| Create | 6.0.10 or newer |
| Create: Aeronautics (includes Simulated) | 1.3.0 or newer |
| Sable | 2.0.6 or newer, below 3.0 |
| Dimensional Sable | 1.1.0 or newer |

<details>
<summary><b>Optional mods it works with</b></summary>

<br>

| Mod | What it adds |
| --- | --- |
| JEI | Cell charging, rift machine recipes, information pages |
| Jade | Tooltips on the machines, including why a jump is refused |
| CC: Tweaked | Control the console, generator, anchors and flywheel from a computer: [documentation](docs/computercraft.md) |
| Create Display Links | Seven display sources: destination, jump status, anchors, charge, cells, anchor code, flywheel |
| Open Parties and Claims | Ships cannot arrive in claims where their owner may not build |
| Curios | Dedicated slots for the glider and the grapple |
| Distant Horizons | Distant terrain follows the fog of The Rift |

</details>

<details>
<summary><b>Server settings and operator commands</b></summary>

<br>

| File | Settings |
| --- | --- |
| `config/therift-server.toml` | Jumps, costs, cooldown, protected zones, shipwrecks |
| `config/therift-dimension-server.toml` | Machines, monsters, storms, closed biomes, dungeon resets, natural rifts, village management |

Every option can also be changed in the game: the gear on the title screen or in the pause menu. On a server, only the files count.

| Command | Use |
| --- | --- |
| `/rift anchors` | List every anchor |
| `/rift snapshot list`, `restore`, `forget` | Recover a ship saved before a jump |
| `/rift biome status`, `unlock`, `lock` | See or change which biomes are open to a player |

Test commands need permission level 4 and `debug.testCommands = true` in `therift-server.toml`.

</details>

## Documentation

| For | Read |
| --- | --- |
| Players | [Changelog](CHANGELOG.md) · [CC: Tweaked peripherals](docs/computercraft.md) |
| Testers | [Test server guide](docs/guide-testeurs/README.md) (in French) · [Test protocols](docs/tests-en-jeu.md) |
| The curious, with spoilers | [Design documents](docs/conception/README.md) |

Found a bug? [Open an issue](https://github.com/The-Useless-Team/Rift-Navigator-create/issues) and attach `logs/latest.log`.
English and French are both welcome.

## Credits and license

Created by the **Useless Team**. Music by [Scott Buckley](https://www.scottbuckley.com.au), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/): the tracks are listed in [CREDITS.md](CREDITS.md).

The Rift builds on Create, Create: Aeronautics and Simulated, Sable and Dimensional Sable. It is not affiliated with their
authors, nor with Mojang or Microsoft.

The mod is released under the [MIT license](LICENSE). Almost every picture on this page was filmed in
the game for the trailer, with the Complementary Reimagined shader pack. A filming tool that is not part of the mod draws the
sky and the rifts of The Rift over the shaders, so your game will not look exactly the same. The banner is an illustration made
from the mod's own models.
