# The Rift — reefs, former seabed (proposal)

[← Contents](README.md)

> **State: coded on 27 December 2026, third version accepted by the team on images, not seen in game yet.**
>
> Changed since the proposal below, at the team's request:
>
> - golden moss covers most of the island, the sand stays at the edge of the seas;
> - the trees stay, in groves, as many as in the first version (the team's feedback in game, 27 December 2026);
> - amethyst water specific to the reefs: light at the edge, dark offshore, foam, and under water a longer view, rays and reflections (the team's choice, same day);
> - about a hundred fallen trees per island, in the same groves: broken, uprooted or old mossy trunks (asked by the team, same day);
> - lighter light than in the other biomes: pale mauve sky and fog, soft shadows (same feedback);
> - one large sea is guaranteed, the number, size and place of the others change from one reef to the next (1 to 7 seas over 40 reefs compared);
> - about 80 arches per island, never on a whale skeleton;
> - the seven creatures replace the old ones; the ray and the sky whale stay;
> - only the origin of the reefs and the petrified forest is settled, the other biomes later.

27 Dec. 2026 · Useless Team

## The story

The final boss of The Rift tears off pieces of worlds and locks them up in its own, for its amusement. The reefs are a piece of ocean: when it was torn off, the water poured out over the edges, and only the hollows kept some.

What the player must understand without any text:

- they walk on sand, among corals bleached by the air;
- around the last seas, everything is still alive and colourful;
- fish swim in the air, because the water left without them;
- the aquatic temple of the first dungeon is there because it sank before being taken. Its colossus pours water to keep a piece of their sea alive. The Hermit comes from that sea: it was taken along with it (the team, 29 December 2026).

## The relief and the seas

Four seas cover a fifth of the island, including a large one of 320 x 290 blocks. The images are computed with the real terrain formulas of the mod, on the same island before and after. They are mock-ups: nothing is coded.

![The same island seen from offshore, before and after](images/recifs-fond-marin/1-avant-apres.jpg)

- **Plains of rippled sand**, in place of the golden hills, with small tide pools.
- **Four seas per island**: one large (up to 28 blocks deep) and three medium (130 to 180 blocks wide, 14 to 21 deep). Large enough to sail on.
- **Giant corals**: plateaus, domes, branches and columns. Colourful near the water, bleached elsewhere. They replace the stone spires.
- **Former currents**: long dry beds that run towards the edge.
- **Golden moss** only on the shores: the gold signals water from afar.
- **No more trees**: the rift and mist trees gave it the look of a forest. Wood comes from the wrecks.

Map of a whole island, with the place kept for the temple:

![Map of the island before and after, 880 blocks wide](images/recifs-fond-marin/2-cartes.jpg)

The shore, at player height:

![Shore of a sea, corals and creatures](images/recifs-fond-marin/3-rivage.jpg)

Under water, in a seaweed forest:

![Bottom of a sea, giant seaweed, corals, jellies and fish](images/recifs-fond-marin/4-sous-l-eau.jpg)

## Blocks and plants

Fifteen blocks and plants to create. Their textures here are tries, to be redone by the drawings thread once the direction is chosen.

![The fifteen proposed blocks and plants](images/recifs-fond-marin/5-blocs-et-plantes.jpg)

Kept as they are: golden moss and its carpet, golden grass, the three reef flowers, mossy riftstone, purple rift water. The giant seaweed carries luminous bulbs, so you can see at the bottom.

## Ruins

| Ruin | State | Idea |
| --- | --- | --- |
| Stranded ship | new | a seagoing ship of 40 blocks, lying in the sand, ripped open, with a chest in the hold |
| Whale skeleton | new | 60 blocks long, you walk between the ribs |
| Dry port | new | quay and stilts that no longer overlook anything |
| Aqueduct | adapted | it feeds a sea instead of falling into the grass |
| Terraced shrine | adapted | placed on a shore, half flooded |
| Buried statue | adapted | caught in the sand and coral |

The ship and the whale, with a player in grey for scale:

![Stranded ship and whale skeleton in the sand plain](images/recifs-fond-marin/6-navire-et-baleine.jpg)

## Creatures

No creature is specific to the reefs today: they are all shared with other biomes. Seven new ones would live only there. All are peaceful, except the moray if you approach its hole.

![Sketches of the seven creatures and the two kept ones, player in grey for scale](images/recifs-fond-marin/7-creatures.jpg)

| Creature | Where | Replaces | Idea |
| --- | --- | --- | --- |
| Tide Grazer | shores | gleaner | sea slug in herds, grazes the golden moss, gives the meat of the biome |
| Air Minnow | everywhere, in the air | firefly, moth | school of small fish that swims in the air and moves away from the player |
| Coralback Turtle | plains | isle glider | 3 blocks, a coral garden on its back; it goes from sea to sea, following it leads to water |
| Mist Seahorse | plains, shores | cloud bird | seahorse of 2 and a half blocks, floats near the ground, hangs onto the corals by its tail |
| Lantern Jelly | seas | new | small amber jelly that lights the water, harmless |
| Rift Moray | bottom of the seas | new | hidden in a hole, bites if you pass within 2 blocks, does not chase |
| Reef Angelfish | seas | rift fish | three coats, can be fished and put in a bucket |

- **Kept in the reefs**: the rift ray (the reefs become its real home) and the sky whale.
- **Removed from the reefs only**: gleaner, cloud bird, firefly, moth, isle glider and rift fish. They stay in the other biomes.
- **Reserved for the dungeon**: moss crab and spitting jar, as planned.

## A lot of water on a floating island

The risk is flowing water, not still water. So the seas are closed basins, placed ready-made at generation: about 1.1 million blocks of water per island, which have nothing to compute as long as nobody pierces the edge.

![Section of a sea down to the void](images/recifs-fond-marin/8-coupe-d-une-mer.png)

- **Edges**: the shore is always higher than the water. Checked over the whole island of the mock-up: no leak.
- **Bottom**: a crust of solid rock separates the sea from the caves.
- **Cascades**: one per sea at most, and fewer isolated springs than today.
- **If a player pierces the edge**: the water flows into the void, but the sea does not empty, like a Minecraft ocean.

**Measured on the server**: a whole island is generated in 212 s against 221 s with the old biome, and its seas cost about 1.4 ms per tick (4 ms with a player and the creatures, out of 50 allowed). Not measured: an edge pierced by a player.

## Agreement with the reef dungeon

The approved temple keeps its place of 280 x 280 blocks at the edge of the island, its golden, blond and purple palette, and its two creatures. The sand and the reef sandstone extend the blond stone of the temple. No sea is placed within its footprint.

## And the other biomes?

A mere proposal, nothing is decided: the longer a piece has been locked up, the more The Rift has changed it.

| Biome | What it was | Since |
| --- | --- | --- |
| Reefs | a seabed | the most recent theft: still alive |
| Petrified forest | a forest | older: everything there has turned to stone |
| Crystal fields | the depths of a mountain, turned over to the open air | very old: everything there has turned to crystal |
| Abyss | nobody knows any more | the first theft: only The Rift is left |
| Ordinary islands | crumbs fallen during the tearing | of all ages |

## What the team must choose

1. **The relief**: does this direction suit, with a fifth of the island under water? More water remains possible.
2. **The creatures**: which ones to keep, change or remove among the seven? Once the list is approved, their models can be ordered.
3. **The trees**: remove them completely from the reefs, or keep a few?
4. **The story of the other biomes**: to keep, to change or to leave aside?

The change will only be seen on reef islands never explored.
