# Test tools of the dungeon

Copy of the tools in `C:\Users\<user>\work` (Windows paths to be adapted elsewhere). Nothing here goes into the jar.
`DungeonBot.java.txt`: fake player (`/dbot`), to copy to `src/main/java/team/useless/therift/dev/DungeonBot.java` in a copy of the project, never in the repository.
`lance.sh <world>`: compiles and starts the server (RCON 25575). `gen.sh <x> <z> <world> <orientation>`: generates a dungeon and checks the accesses.
Seed 2026: dungeons 856 4760 (orientation 6), -696 -3064 (3), 4888 -1128 (1).
`t30.py`: temple puzzle; `t31.py`: forge; `t40.py <x> <z> <fights>`: full fight, a single run of the script per server start.
`t41.py <dg.log> <x> <z> <distance> <puzzles 0/1> <duration> [players] [distance afterwards]`: last phase, blast, puzzles out of time; relative paths, works anywhere.
`/dbot cam`: camera stand that follows the fight, to watch with `/spectate` from a real client. `/dbot mode <solves> <hides>`.
`t42.py <dg.log> <x> <z>`: charge into a frame (`/dbot wall`), without damage, then into the pillars. `puits.js` (after `extrait.py`): from the floor of the well to the great door without jumping.
`t43.py <dg.log> <x> <z> avant|apres|relance|gagne`: library, veins, staircase of the crypts. `t44.py <dg.log> <x> <z> <distance> <cuts the coils 0/1> <duration> [players] [refaire]`: rematch (after `t43.py apres`). `escalier.js` (after `extrait.py`): from the crypts to the workshop without jumping.
`t45.py <dg.log> <x> <z>`: second puzzle failed then solved. `coins.py <x> <z>` (player in the workshop): orientation of the coils and the lever. `etats.py <x> <z> <duration>`: states of the workshop's blocks, in parallel with `t44.py`. After a victory, `escalier.js` must report the mine as reachable.
`t46.py <dg.log> <x> <z> [rebuild]`: the four lesson rooms (door, mistake, success, lever); to run on a dungeon where they are not solved yet.
- `t47.py <dg.log> <cx> <cz> <players> <duration s>`: last phase of the rematch only (charged golems, coils, victory).
- `t48.py <dg.log> <cx> <cz>`: disconnection and return in mid-fight at both Guardians; `/dbot spots` checks the return points on 40 plans.
- `t50.py <dg.log> <cx> <cz> [rebuild]`: golem room (door that closes, death, leaving, pillars); to run again after a `rebuild`.
- `t51.py <cx> <cz>`: after the victory, the tomb only opens on a click; then `extrait.py` and `escalier.js`. `portique.js <image>`: entrance of the grand staircase.
- `t52.py <cx> <cz> [skip] [garde]`: library behind the arena, closed before the victory, open afterwards.
- `t53.py`: glider and grapple put into their Curios slot in four ways, in survival and in creative (16 cases).
- `t54.py <cx> <cz> [escalier|pres|coin|mur]`: the great door waits to be looked at; dungeon reset beforehand (`/rift dungeon rebuild`).
- `dessous.py <world> <cx> <cz> <image> [radius]`: relief of the underside of the island and cliffs; `dessous_vue.js`: perspective view, before and after.
- `lumiere.js x0 y0 z0 x1 y1 z1`: light at floor level of a room, after `extrait.py`.
- `grandescalier.js`: section of the grand staircase and free height above the steps, after `extrait.py`.
- `t49.py <cx> <cz> [couloir]`: monsters that back off while the eye speaks, grapple fizzled out in each part of the dungeon.
- `t55.py <dg.log> <x> <z>`: rebuild on a new world, duration and longest block of the server.
- `t56.py <cx> <cz>`: levers and four pipe grids of the temple, up to the opening.
- `t41.py` and `t44.py` also print `masque`: points hit outside the red during the blast (must stay at 0).
