# Creatures of The Rift: Blockbench models (v1, 19 December 2026)

## Testing changes in Minecraft

Save the `.bbmodel`, then select **The Rift - Client (Gradle)** in
IntelliJ and press the green arrow. The configuration runs the export before the client.
The **Client** profile alone does not guarantee that the files are regenerated.

In a terminal, use `./gradlew.bat generateGuardianModels runClient`.
Stop the client before launching again after a change.
`generateGuardianModels` also triggers `generateBlockbenchCreatures` for the
creatures registered in `CreatureClient`. The controllers of special states
(fight, emergence, aiming) may still depend on the Java code. The names of the standard
clips must stay stable (`idle`, `walk`, `fly`, etc.).
Models without an associated entity are not playable automatically.
The same launch triggers `generateReefModels` for the reef creatures,
including `coralback_turtle`, as well as the dungeon's models. The dungeon's animations
are still driven in `ReefDungeonClient.java`.

The files `Blockbench*.java`, `GuardianModels.java` and `ProwlerGait.java` are
generated. Edit the Blockbench sources or the appropriate controllers.
For a flat part that flickers, check the thickness and the coplanar faces.
The Inflate field allows a small thickness if Size rounds the values.

## Cloud Bird

Breathing idle with small staggered wing twitches. The flight was simplified from
1,285 to 55 keys. The walk is kept. The model was exported with a
thickness of 0.1 voxel at the feet. Check the flickering after export and restart.

18 models based on the approved concept arts (`concept/`). Provisional names.

## Contents

- `*.bbmodel`: one model per creature, Blockbench format **Modded Entity**, box UV, embedded texture.
  Frame: 16 px = 1 block, feet at (0, 0, 0), front towards the north (-Z).
- `textures/<name>.png`: pixel-art texture; `textures/<name>_glow.png`: only the luminous pixels
  (for an emissive layer in game, like Enderman eyes).
- `renders/`: control renders (three views, grey player for scale, texture on the right).
- `planche_passives_v1.png`, `planche_hostiles_v1.png`, `planche_boss_v1.png`: the renders gathered together.
- `outil/`: `bbent.py` (writing of the .bbmodel files, painting of the textures, renders) and `creatures.py` (the 18 creatures).
  `python3 creatures.py [name ...]` regenerates everything in `/tmp/cr/out` (path `OUT` at the top of the file).
  Touch-ups by hand in Blockbench are possible, but they would be overwritten by a new generation.

## Identifiers

| Creature | File | Texture | Useful bones for the animation |
| --- | --- | --- | --- |
| Gleaner | rift_gleaner | 128 x 64 | head, body, crystals, leg_* |
| Cloud bird | cloud_bird | 64 x 64 | head, body, tail, wing_left/right, leg_* |
| Crystal turtle | crystal_turtle | 128 x 64 | shell, crystals, head, tail, leg_* |
| Rift fish | rift_fish | 64 x 32 | body, head, tail |
| Rift firefly | rift_firefly | 64 x 32 | body, head, antenna_*, wing_* |
| Rift ray | rift_ray | 128 x 128 | body, head, wing_* and wing_*_tip, tail, tail_end, **saddle** (to hide without a saddle) |
| Bark larva | bark_larva | 64 x 64 | segment_1 to 6 (chained), head, mandible_* |
| Petrified sentinel | petrified_sentinel | 128 x 64 | body, neck, head, antler_*, leg_* |
| Crystal bramble | crystal_bramble | 128 x 128 | base, stalk, head, jaw, tendril_1 to 6 (+ _tip) |
| Shard swarm | shard_swarm | 64 x 32 | core, shards (to be rotated), shard_1 to 9 |
| Prismatic strider | prismatic_strider | 128 x 128 | body, leg_1 to 4 (_upper, _lower) |
| Crystal shooter | crystal_shooter | 128 x 64 | root, core, shell_top, shell_bottom (they open), fin_*, debris |
| Abyss prowler | abyss_prowler | 128 x 64 | body, head, jaw, tail, tail_end, leg_* |
| Void jelly | void_jelly | 128 x 128 | bell, tentacle_1 to 8 (+ _end), arm_1 to 4 |
| Torn shade | torn_shade | 64 x 64 | body, head, arm_*, tatter_1 to 4 |
| Sylvan Guardian (boss) | sylvan_guardian | 256 x 128 | body, head, heart, crown, branch_*, arm_*, forearm_*, leg_*, root_*, debris |
| Shard Queen (boss) | shard_queen | 256 x 128 | gown, body, head, crown, orb, arm_right, scepter, arm_left, wing_*, ring |
| Rift Creature (boss) | rift_creature | 256 x 128 | body, eye, crown, arm_*, forearm_*, claw_*, tentacle_1 to 8 (base, mid, tip), floating_cubes, small_rift_* |

## Abyss prowler: animation work in Blockbench

Open `abyss_prowler.bbmodel`, then the **Animate** tab. The initial clips take up
the earlier Java movements as a working base; they are not new finished animations.

| Name suffix | Use in game |
| --- | --- |
| `idle` | Rest, loop; combined with the walk according to its amplitude |
| `walk` | Locomotion on the ground, loop; cadence tied to the movement |
| `run` | Pursuit gallop, 0.5 s loop; active when the AI chases a target |
| `stalk` | Former crouched stalking walk, kept for editing; not triggered by the AI yet |
| `crouch` | Former preparation of the leap, kept for editing; not triggered as long as the offensive leap is disabled |
| `leap` | Former jump pose, kept for reference, disabled in game; the idle is used in the air |
| `attack` | Rearing up on the hind legs, front legs swung down and bite, 0.9 s |
| `attack_soft` | Former discreet bite and paw swipe, kept for comparison; not played by the AI |

Keep these suffixes (`animation.abyss_prowler.walk`, for example): the renderer uses them.
The head tracking and the transparency according to the distance are still computed in game.
The tail curves of the initial clips are a cyclic adaptation of the earlier movement.
The AI's offensive leap is disabled. The clips `crouch` and `leap` stay in the model for reference.

Save the `.bbmodel`, then launch **The Rift - Client (Gradle)** in IntelliJ:
`generateGuardianModels` exports the geometry and the animations again before `runClient`, as for the golem.
On the command line: `./gradlew.bat generateGuardianModels runClient`.
If Minecraft is already running, stop it then launch it again so that the new Java export is taken into account.
To check only the compilation: `./gradlew.bat generateGuardianModels build`.
The external textures are in `textures/abyss_prowler.png` and `textures/abyss_prowler_glow.png`.
The `.bbmodel` is the source of the animations: do not regenerate this model with `outil/creatures.py`,
which would overwrite the touch-ups.

### IK rig of the prowler

- `rig_root` moves the whole character, controls included.
- `body_motion` moves and tilts the body, without moving the controls of the supports.
- `front_left_ik`, `front_right_ik`, `back_left_ik`, `back_right_ik` are the four foot controls.
- The four `*_pole` orient the bend of the joints. In the current try, the hind legs
  bend backwards to suggest a digitigrade hock; the front legs keep their earlier bend.
- Each chain is limited to `leg_*` -> `leg_*_lower` -> `*_tip`. The `tip` contains the foot and the claws;
  its orientation is kept during the IK solving so that the feet do not tip over with the shin.

In Animate, select **`animation.abyss_prowler.rig_test`**: the body goes down by 0.5 to 2.5 pixels,
the four support points stay fixed and the legs bend. Duplicate this try to start an IK clip.
The small initial bend avoids starting from a perfectly taut chain.
The idle keeps its breathing, with a slight bend and the four IK supports fixed;
`body_motion` is at -0.65 pixel, close to the new walk (about -1.26 pixel).
The relaxed walk `walk` uses the four IK controls: cycle of about 1.44 s, four-beat supports,
66% of contact per leg, feet lifted and weight transfer in `body_motion`.
In game, its phase advances with the horizontal distance really covered, not with Minecraft's former
leg swing. The export measures the backward movement of the feet during the support (Position Y keys = 0)
to deduce the distance per cycle: about 0.994 block (10.5 pixels backwards during the support).
The body is higher than in the stalk, and its height stays close to the idle to limit
the change of posture when starting and stopping.
The mob's speed is now computed to match the playback of the clip at 100%: about
0.692 block/s and a cycle in 1.44 s on ordinary flat ground, after acceleration.
Strolling uses this slow pace. Approaching a target now uses `run`.
`ProwlerGait.java` is generated from the clip: retiming all the keys and the duration of the clip
also recomputes this speed at the next export. The calibrated attribute is about 0.1266;
it is not directly a speed in blocks/s.
The cadence stays tied to the real distance on other terrains and during speed changes.
Leaps and teleports do not advance this walk cycle.

The run `run` alternates hind pushes and front landings, with a slight left/right offset
and two short visual suspensions. The legs go far behind then far ahead
(about 21.6 pixels of longitudinal amplitude). The bounce of the body is limited to 1.3 pixel,
to favour the extension of the stride. The tail acts as a counterweight with a delay propagated
along its four segments; the ears react to the landings.
The IK poles are raised in this clip to stay out of the return arc of the legs.
It does not bring back the AI's offensive leap.
Its supports correspond to about 2.083 blocks per cycle, so 4.167 blocks/s at 100%.
The cycle goes from 0.7 to 0.5 s to speed up by 40% without changing the poses nor the strides.
Backup before the speed-up: `backups/abyss_prowler_run_before_speedup.bbmodel`.
The export computes `RUN_NAVIGATION_MULTIPLIER` (about 2.454) for the pursuit; strolling
keeps its multiplier of 1. The change of cadence follows the real distance, with a shared
phase and a walk/run blend according to the smoothed speed.
The prowler detects visible players up to 64 blocks away and approaches at a walk.
It runs from 24 blocks (the former detection range), then only goes back to a walk
beyond 28 blocks to avoid repeated changes of pace at the limit.
The prowler stops during the attack; the pursuit then resumes at the pace suited to the distance.
The ranges are defined in `ProwlerPursuit.java`. To test a change of FOLLOW_RANGE,
spawn a new prowler: an old mob may keep its attribute in the save.
The clips already there, notably the touch-ups of the jaw and ears, are kept.
Backup before the run: `backups/abyss_prowler_before_run.bbmodel`.
Backup before the stronger bounce: `backups/abyss_prowler_run_before_bounce.bbmodel`.
Comparative preview: `build/animation-review/abyss_prowler_run_bounce.gif`.
Backup before the longer strides: `backups/abyss_prowler_run_before_extension.bbmodel`.
Side-view comparison: `build/animation-review/abyss_prowler_run_extended.gif`.
`tools/author_prowler_run.py` can regenerate this run try; it replaces the
run channels it defines and keeps the other clips. Back up your touch-ups before running it again.
Preview: `build/animation-review/abyss_prowler_run.gif`, generated by
`python tools/review_prowler_walk.py --run --output abyss_prowler_run`.
`walk_before_ik` keeps the previous version for comparison. The idle includes a breathing of the torso;
`crouch` and `leap` keep their original poses; the jaw touch-ups in `idle`, `walk` and `crouch` are preserved.
`stalk` keeps exactly the former low walk of 1.6 s, also saved with its rig in
`backups/abyss_prowler_stalking_walk.bbmodel`. Triggering it while stalking remains to be hooked up later.
To enable IK in one of these clips, add at least one Position key on each of the `*_ik` controls
wanted. Without a key on a control, its chain is not constrained in that clip.
One key enables IK for the whole clip; deleting all the keys of the control in the clip disables it.

The IntelliJ launch automatically converts the constraints into Java rotations, on an export copy,
at 30 poses per second (60 for `attack` and `run`) and at the times of the existing keys. No destructive bake is needed in Blockbench.
The solver follows Blockbench's FABRIK steps for these two-segment chains and the poles.
Use numeric values and **Linear** or **Catmull-Rom** interpolation for this rig;
Molang expressions, global rotations and Bezier curves are not supported by this bake.
NumPy is needed in the Python of `generateGuardianModels` (already available in this environment).

### Attack: bite and paw

The clip `attack` starts with a low preparation, then raises the body by 38 degrees with
two fixed hind supports and both front legs lifted. The mouth opens wide and the ears flatten.
The body springs forward sharply; the legs swing down and the jaw closes for the bite.
The tail counterbalances the rearing. The controls return to four supports before the end of the clip.
Minecraft's swing triggers a separate clock that lets the 0.9 s of the clip play, then hands back
to the locomotion poses. The bones concerned are replaced gradually, so as not to add
the opening of the attack to that of the jaw in `idle` and `walk`.
The server opens the contact window at the timeline marker **`impact`** of the clip `attack`:
0.60 s (12 ticks) out of the current duration of 0.90 s (18 ticks).
The marker is exported into `ProwlerGait.java`; moving it in Blockbench then exporting again
sets the timing of the damage (server resolution: one tick, so 0.05 s).
Navigation stops during the attack. The last four ticks before the marker add
a short advance on the ground (0.23 block/tick before collisions), without a jump. The direction of the blow
is locked at the start of this advance; the player can still dodge sideways.
The contact window lasts three ticks (0.15 s), from tick 12 to tick 14 at present.
Damage is only applied once, to the initial target, alive and visible, in a
frontal fan of 120 degrees and a reach of 2.1 blocks from the centre of the mob, plus
the radius of the target (0.3 block for a player). Height is checked too.
A target out of reach or hidden during this whole window makes the blow miss;
no impact is applied during the recovery.
Interrupting the goal or losing the target cancels the pending strike.
After the recovery, the pursuit resumes. The vanilla delay between attacks is kept.
Backup before hooking up the combat on the ground: `backups/abyss_prowler_before_grounded_combat.bbmodel`.
The former discreet attack stays in `attack_soft` and in `backups/abyss_prowler_before_aggressive_attack.bbmodel`.
Backup with the user's touch-ups before the first attack: `backups/abyss_prowler_before_bite_swipe.bbmodel`.
Current preview: `build/animation-review/abyss_prowler_aggressive_attack.gif`.

`rig_test` is a workshop try, not an action played automatically in game. To use a reworked try,
keep the suffix of the wanted action (`idle`, `walk`, `crouch`, `leap` or `attack`) and avoid duplicates.
Backup before the rig: `backups/abyss_prowler_before_ik.bbmodel`.
Check of the bake and the four supports: `python tools/test_blockbench_ik.py`.
Check of the server delay: `tools/tests/AttackWindupCheck.java` (standalone class with `AttackWindup` and `ProwlerGait`).
Animated before/after comparison: `python tools/review_prowler_walk.py`, result in
`build/animation-review/abyss_prowler_walk.gif` (rendered outside the game, same cadence for both versions).
Try with the hind legs reversed: backup `backups/abyss_prowler_before_rear_flip.bbmodel`;
side-view comparison in `build/animation-review/abyss_prowler_rear_flip.gif`.
This change of poles acts on the clips that use IK (`idle`, `walk`, `stalk`, `rig_test`), not on the FK poses of `crouch` and `leap`.
Try with long strides: backup `backups/abyss_prowler_before_long_stride.bbmodel`;
comparison at the same movement speed in `build/animation-review/abyss_prowler_long_stride.gif`.
Rest/relaxed walk/rest sequence: `build/animation-review/abyss_prowler_relaxed_flow.gif`,
generated with `python tools/review_prowler_walk.py --before blockbench/creatures/backups/abyss_prowler_before_relaxed_gait.bbmodel --output abyss_prowler_relaxed_flow --flow`.
The variant with strides increased by 10.5% keeps the movement speed by lengthening the cycle.
Previous backup: `backups/abyss_prowler_relaxed_before_longer_stride.bbmodel`;
comparison at equal playback cadence: `build/animation-review/abyss_prowler_relaxed_longer_stride.gif`.

## Good to know

- The initial note "no animations" no longer applies to the bark golem and the abyss prowler,
  whose Blockbench clips are exported by `tools/make_guardian.py`.
- Java export: Blockbench > File > Export > "Export Java Entity" (Mojmap 1.17+), without any dependency;
  GeckoLib remains possible by converting the project.
- Models not opened in Blockbench nor seen in game yet.
