# The Rift — closed biomes

[← Contents](README.md)

> **State: coded and tested on the server on 27 December 2026, not seen in game yet.**
>
> The team chose "the gaze" on 27 December 2026. Forest, crystals and abyss are closed from the start; `/rift biome unlock` opens them. Only the Sylvan Guardian opens a biome for now (the crystals): the progression in survival is to be checked at the end.

27 Dec. 2026 · Useless Team

## The team's choice: the gaze

No wall. The Rift Creature guards the pieces of worlds it stole: its eye watches over each biome still closed. It chooses the order of the show: beating the boss of a biome gives access to the next one, then to the Creature itself (the team, 29 December 2026). The eye only appears when you enter (asked by the team after a try in game).

### 1. From outside, you see nothing

The island looks like all the others. Nothing announces that it is guarded.

### 2. You enter, the eye is born

At the first step into the biome, the music falls silent. The sky cracks like a pane of glass, pieces fall, a slit lights up, eyelids form around it, then the eye half-opens and opens all at once. This takes 4 seconds. The sky darkens and a heart starts beating.

![Birth of the eye, frame by frame](../captures/regard_naissance.png)

### 3. It stares at you

The edges of the screen close in little by little. You have 10 seconds in all to get out. If you get out in time, the eye closes and disappears.

![The eye wide open above the forest, the edges of the screen turn black](images/biomes-fermes/3-oeil-ouvert.jpg)

### 4. The rift rejects you

A rift opens on the player and drops them on an outer island, on the other side of the void. No death, no damage, no lost item.

![A purple rift opens on the player, under the gaze of the eye](images/biomes-fermes/4-rejet.jpg)

### 5. The boss falls, the eye turns away

After the victory over the boss of the previous biome, a short scene shows the eye of the next biome closing and disappearing. The island is open for good.

### So that it really closes

- **No going back and forth.** The 10 seconds only come back slowly, over a minute spent outside.
- **No sprint with the grapple.** More than 120 blocks inside, only 5 seconds at most are left. The dungeon is much further.
- **No looting.** Under the gaze, you cannot break a block nor open a chest.
- **No way through above or below.** Height does not count.

The reefs, the ordinary islands and the crash island always stay open. The durations and distances are starting values, adjustable. The images are drawn outside the game, with shortened distances; nothing has been seen in game yet.

## The four options studied at first

| Option | Strengths | Flaws |
| --- | --- | --- |
| Option 1: the scar | Understood at once, specific to each player, works in existing worlds | A visual effect that needs care, otherwise it looks like a force field |
| 2. The storm wall | Very natural, takes up our storms | Hides the landscape, can be mistaken for a real storm |
| 3. The rift gate | The most beautiful entrance | Shared by everyone, can be bypassed, requires new islands |
| Option 4: the gaze (chosen) | Catches every case | Frustrating if it is alone: you do not see the limit |

### 1. The scar

The veil follows the coast of the island, about sixty blocks offshore, so almost always above the void. Seen from above:

![Top view: the barrier follows the coast of the giant island, above the void](images/biomes-fermes/5-cicatrice-vue-de-haut.png)

If you touch it, it ripples and pushes back gently:

![A player touches the scar: waves spread from the point of contact](images/biomes-fermes/6-cicatrice-contact.jpg)

A player who has unlocked the biome no longer sees anything and passes freely, in the same place:

![The same view without a barrier, for a player who has unlocked the forest](images/biomes-fermes/7-sans-barriere.jpg)

The colour announces the biome: blue-grey for the forest, pink for the crystals, red for the abyss.

![Pink scar around the crystal fields](images/biomes-fermes/8-cicatrice-cristaux.jpg)

![Red scar around the abyss](images/biomes-fermes/9-cicatrice-abime.jpg)

It does not change the terrain: the limit is computed from the position of the island. So a bridge or a tunnel is useless, and it also applies to islands already explored.

### 2. The storm wall

A permanent storm surrounds the island and the wind pushes back. Wind alone can be forced with good momentum, so a hard stop hidden inside would still be needed.

![Storm wall and lightning around the island](images/biomes-fermes/10-mur-de-tempete.jpg)

### 3. The rift gate

A ruined arch awakens after the victory and becomes the entrance. On its own, it closes nothing: you go past it by building, with the grapple or on a ray's back. I would keep it for later, as a beautiful entrance on top of the scar.

![Awakened rift gate](images/biomes-fermes/11-porte-de-faille.jpg)

### 4. The gaze

No wall: the Creature's eye opens above the island, the edges of the screen close in, then a rift rejects the player.

![The giant eye above the forest, the screen closes in](images/biomes-fermes/3-oeil-ouvert.jpg)

## The proposed rules

**Unlocking.** Beating the boss of a biome opens the next one, for each player present at the fight. The game keeps the list of the bosses beaten by each, not a level number: the order can be changed later without anyone losing their progression.

**With several players.** Everyone has their own barrier. If you have unlocked it and your friend has not, you pass and they stay outside. They can redo the boss with you, since there is one dungeon per giant island. A configuration option could open the biomes to the whole server.

**Exceptions.** Never a rejection during a boss fight. Creative and Spectator are not concerned.

### The ways around

| Means | What happens |
| --- | --- |
| Walking, bridge, tunnel, glider, grapple | The gaze, then the rift |
| Ray | The rider is rejected, the ray comes back with them |
| Drifting island | The passenger is rejected, the island carries on |
| Ship | Nailed to the ground for now; jump to an anchor in a closed biome refused. When flight is unlocked, the case of the passenger who does not have the biome will have to be settled |
| Rift gate (not coded yet) | Only offers the unlocked biomes |
| Pearl, chorus fruit | Teleport cancelled |
| Bed, respawn | Refused in a closed biome, return to the village |
| `/tp`, reconnection inside | Rejection within 5 seconds; to the village if no safe place is known |

## What blocks today

- **Keys are missing.** Only the forest dungeon exists. Closing the forest now would make it inaccessible, since the reef boss is not coded. Proposed rule: a biome only closes when the previous dungeon exists. So we can start by closing the crystal fields, opened by the Sylvan Guardian.
- **Rift crystal mostly comes from the forest and the crystal fields.** Outside them, I only found the two guaranteed crystals in the chests of the crash island, which serve to repair the condenser. Before closing the forest, some will have to be put on the ordinary islands or in the reefs, otherwise no glider.
- **The reef dungeon must require neither redstone nor quartz**, which are only found further on.
- **Past victories do not count.** Today, a dungeon remembers that it is beaten, not by whom.

## The test server

Its menu teleports to the dungeon. It will have to unlock the arrival biome for the player, with two extra buttons: unlock everything and close everything again, to try the barrier. An option of the mod will also allow the whole system to be switched off.

## Now or later

| To be set now | Can wait for step 6j |
| --- | --- |
| The look of the barrier | The final order and which boss opens what |
| One barrier per player or a shared one | The distribution of resources and blueprints |
| Recording each player's victories | The rift gate as an entrance |
| An adjustable table: biome, required boss | The rewards |

## What I keep, unless told otherwise

1. The boss of the previous biome opens the next one to all the players present at the fight.
2. Each player has their own eye, even next to a friend who has unlocked it.
3. We start with the crystal fields, opened by the Sylvan Guardian.
