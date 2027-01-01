# Picking up the animation work on The Rift

## Current workflow

One conversation per mob. Use `blockbench/creatures/<mob>.bbmodel` as the source,
make a backup in `backups/` before any change and preserve the other clips.
The profile **The Rift - Client (Gradle)** runs `generateGuardianModels` then
`runClient`. The first one also triggers `generateBlockbenchCreatures`.
The **Client** profile alone does not guarantee the export. Equivalent command
`./gradlew.bat generateGuardianModels runClient`.
The Java controllers keep some specific states. Check how the requested clip
is hooked up in `CreatureAnimations.java` before concluding.

## Cloud Bird finished

The user approved this step. Breathing idle with staggered wing twitches,
flight reduced from 1,285 to 55 keys, walk kept. The feet are
0.1 voxel thick in the source model. The export and the compilation were checked.

Minecraft 1.21.1, NeoForge 21.1.247, Java 21. Conversations in French. The colleague handles the bulk of the backend. Here, favour the visual touch-ups and gameplay adjustments that are asked for. Do not commit or push without being asked.

## Working method

- One conversation per mob. Only read the useful tracks and methods. Query the JSON in Python without printing the whole model or the generated Java.
- The source file is in `blockbench/creatures/<mob>.bbmodel`. Save the latest version in `blockbench/creatures/backups/` before a touch-up. Preserve the manual changes, notably the jaw, the ears and the archived clips.
- To change the cadence, recompute the times of the keys and markers of the clip concerned. The script `tools/author_prowler_run.py` rewrites the run choreography. Avoid running it again for a mere change of speed.
- The IntelliJ profile **The Rift - Client (Gradle)** runs `generateGuardianModels` then `runClient`. The player tests directly in game. Favour targeted checks and keep GIFs and full builds for real needs.
- `tools/make_guardian.py` exports the models and the animations. `tools/blockbench_ik.py` solves the IK chains on a copy. Do not edit the generated files `GuardianModels.java` and `ProwlerGait.java` directly. For the bark_golem, the in-game spawn uses the clip spawn4.
- Tests with Python and NumPy through `python -B tools/test_blockbench_ik.py`. On this machine, if python is unavailable, use `C:/Users/thiba/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe`. Standalone Java checks in `tools/tests/`.

## Abyss Prowler at the time of the handover

- `abyss_prowler.bbmodel` contains four leg controllers under rig_root. Animate body_motion to move the body independently of the supports. The run alternates extension and folding, with the tail as a counterweight and reactive ears. The offensive leap is disabled. Keep leap, stalk and attack_soft.
- The code is under `src/main/java/team/useless/therift/dimension/`. See `client/CreatureAnimations.java` for the blending according to the real speed and `entity/AbyssProwler.java` for the pursuit and the strike.
- Nominal detection at 64 blocks, walk at 0.69 block/s, run from 24 blocks, back to a walk beyond 28. Last run try at 5.21 blocks/s on flat ground, 0.4 s cycle.
- 0.5 s attack. The impact marker opens the window at ticks 7 to 9. A single frontal hit with line of sight and a short advance on the ground. Reach of 2.7 blocks plus the radius of the target, so 3 blocks between centres for a player. Knockback resistance of 0.35. The vanilla delay between two attacks stays at 20 ticks.
- Last setting exported. The 15 Python tests and the Java checks of pursuit, reach and strike passed. Full Gradle build and in-game try still to be confirmed for this setting. Test on a new prowler if the attributes have changed. Check the pursuit on foot, the response to repeated hits and the sideways dodge.
- Previous backup in `backups/abyss_prowler_before_combat_speed_balance.bbmodel` under the creatures folder. Some values in `blockbench/creatures/LISEZMOI.md` match earlier tries. Look at the model and the generated constants for the current values.
