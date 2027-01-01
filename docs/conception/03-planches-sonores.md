# Sound sheets

[← Contents](README.md)

> **State: all these sounds are in the mod.** Copy of 27 December 2026.
>
> The original pages had an audio player. Here, each number leads to the Ogg file of the mod: GitHub does not play it, you must download it or open it from a copy of the repository. When a sound has several variants, the game draws one at random.

All are made by synthesis, without any recording or sound bank. To change one, edit its script then run it again: [make_sounds.py](../../tools/make_sounds.py) for the navigation and the voice, [creature_voices](../../tools/creature_voices) for the creatures and the dungeon. Run `make_sounds.py` with `--only`, otherwise it rewrites the whole `sounds.json`.

## Navigation

| Sound | Moment | Character | Files |
| --- | --- | --- | --- |
| `generator_charge_start` | Start of the charge | mechanical click then electric rise | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_start_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_start_2.ogg) |
| `generator_charge_loop` (loop) | During the charge | hum; in game, its pitch rises with the charge | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_loop.ogg) |
| `generator_charge_ready` | Charge full | clear and short chord | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_ready.ogg) |
| `jump_countdown` | Last 10 seconds | on-board alarm beep | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_countdown_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_countdown_2.ogg) |
| `rift_warning` | "Sit down" near the rift | short double beep, higher | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_warning_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_warning_2.ogg) |
| `rift_open` | Opening of the departure rift | deep tear that opens all at once | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_open_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_open_2.ogg) |
| `rift_ambient` (loop) | Open rift | creaking rumble | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_ambient.ogg) |
| `rift_close` | Closing of the rift | suction then muffled snap | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_close_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_close_2.ogg) |
| `jump_depart` | Jump, cells emptied | descending suction | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_depart_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_depart_2.ogg) |
| `jump_arrive` | Exit above the anchor | gust and rumble that dies away | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_arrive_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_arrive_2.ogg) |
| `arrival_siren` | Arrival alert, at 96 blocks | distant siren; in game, higher with the charge | [1](../../src/main/resources/assets/therift/sounds/navigation/arrival_siren.ogg) |
| `arrival_bell` | Arrival alert | harbour bell, two strokes | [1](../../src/main/resources/assets/therift/sounds/navigation/arrival_bell.ogg) |
| `rift_tear` | Death of a standing passenger | short and violent tear | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_2.ogg) [3](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_3.ogg) |
| `rift_transit` | Lone traveller crossing | quick gust | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_transit_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_transit_2.ogg) |
| `passage_vortex` (loop) | Vortex on screen (stereo) | wind tunnel, distant thunder | [1](../../src/main/resources/assets/therift/sounds/navigation/passage_vortex.ogg) |
| `emitter_beam` (loop) | Beam of the emitter | crystalline whistle | [1](../../src/main/resources/assets/therift/sounds/navigation/emitter_beam.ogg) |
| `console_learn` | Key learned by the console | confirmation chime | [1](../../src/main/resources/assets/therift/sounds/navigation/console_learn_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/console_learn_2.ogg) |
| `anchor_engrave` | Key engraved on the anchor | metallic engraving + tinkle | [1](../../src/main/resources/assets/therift/sounds/navigation/anchor_engrave_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/anchor_engrave_2.ogg) |
| `anchor_scan` | Scan before placing | sonar ping with echo | [1](../../src/main/resources/assets/therift/sounds/navigation/anchor_scan.ogg) |
| `connector_extend` | Arm of the connector extending | pneumatic piston | [1](../../src/main/resources/assets/therift/sounds/navigation/connector_extend.ogg) |
| `connector_dock` | Docking locked | metallic clack | [1](../../src/main/resources/assets/therift/sounds/navigation/connector_dock_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/connector_dock_2.ogg) |
| `charger_work` (loop) | Cell charger at work | electric crackle | [1](../../src/main/resources/assets/therift/sounds/navigation/charger_work.ogg) |
| `flywheel_spin` (loop) | Flywheel bearing turning | deep purr | [1](../../src/main/resources/assets/therift/sounds/navigation/flywheel_spin.ogg) |

## Cries of the nine peaceful creatures

Version 2, softened after the team's feedback (the first one was too aggressive) and kept "for now". No real animal cry, at their request. A first try, with three proposals A, B and C per creature, was refused.

| Creature | Character | Usual cry | Hurt | Death |
| --- | --- | --- | --- | --- |
| Gleaner | Stocky herbivore: small contented nasal grunts, sniffs. | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/gleaner_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_death1.ogg) |
| Cloud bird | Sung whistles, soft and high, in two or three notes. | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_death1.ogg) |
| Crystal turtle | Low and slow murmur, with a tinkle of glass. | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_death1.ogg) |
| Fish | Round "bloops", like talking bubbles. | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_fish_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_death1.ogg) |
| Firefly | Tiny tuned tinkles. | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/firefly_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_death1.ogg) |
| Prism moth | Muffled wing beats and small breathy cooing. | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/prism_moth_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_death1.ogg) |
| Isle glider | Lizard: creaking trills and small hoarse cries. | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/isle_glider_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_death1.ogg) |
| Ray | Long breathy "ooh-ooh", like a distant song, with echo. | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_ray_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_death1.ogg) |
| Sky whale | Very low and long song, gliding vowels, large echo. | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sky_whale_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_death1.ogg) |

## Sylvan Guardian and forest dungeon

| Sound | Who or where | Character | Files |
| --- | --- | --- | --- |
| Breathing at rest | Sylvan Guardian | Slow and deep breathing of a very large tree, small creak of wood. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient3.ogg) |
| Waking | Sylvan Guardian | Rising rumble, cracking wood, dull thud then the crystal heart lighting up. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_wake.ogg) |
| Punch on the ground | Sylvan Guardian | Swing of the arm, very deep impact, soil and shards falling back. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_slam1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_slam2.ogg) |
| Sweep of the arm | Sylvan Guardian | Wide gust of air, creaking wood. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_sweep1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_sweep2.ogg) |
| Roots breaking through | Sylvan Guardian | Underground rumble, cracking, roots coming out. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roots1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roots2.ogg) |
| Out of breath (heart open) | Sylvan Guardian | Long sigh that falls back; the heart opens with a crystal chord. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_exhausted.ogg) |
| Hit on the heart | Sylvan Guardian | Clear crystal tinkle: you know you have hit the weak point. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart3.ogg) |
| Hit on the bark | Sylvan Guardian | Short, dull knock of wood: the hit is almost useless. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark3.ogg) |
| Roar | Sylvan Guardian | Huge voice in "o-a-o", without aggressive high notes, with creaking wood. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roar.ogg) |
| Heavy steps | Sylvan Guardian | Deep impact and soil, to be played at each step. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step4.ogg) |
| Death | Sylvan Guardian | Collapsing moan, breaking wood, fall, crystal shards dying out. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_death.ogg) |
| Part placed in the mechanism | Dungeon | Clonk of stone, click, small note. | [1](../../src/main/resources/assets/therift/sounds/dungeon/part_placed1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/part_placed2.ogg) |
| Mechanism repaired | Dungeon | Gears engaging then rising chord. | [1](../../src/main/resources/assets/therift/sounds/dungeon/mechanism_repaired.ogg) |
| Charging beat | Dungeon | Deep looping pulse while the mechanism fills with energy. | [1](../../src/main/resources/assets/therift/sounds/dungeon/mechanism_charge.ogg) |
| Opening of the great door | Dungeon | Stone scraping for 5 s, big thud at the end, two notes. | [1](../../src/main/resources/assets/therift/sounds/dungeon/door_open.ogg) |
| Fight music | Juggernaut, Scott Buckley (CC BY 4.0) | "Juggernaut" by Scott Buckley, CC BY 4.0, looping during the fight. | [1](../../src/main/resources/assets/therift/sounds/music/forest_boss.ogg) |
| Voice at the first entry | Final boss's voice | Without words: the sentences are shown on screen. | [1](../../src/main/resources/assets/therift/sounds/dimension/voice_1.ogg) [2](../../src/main/resources/assets/therift/sounds/dimension/voice_2.ogg) [3](../../src/main/resources/assets/therift/sounds/dimension/voice_3.ogg) |
| Usual cry | Bark golem | Small wooden grunt, creak. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/bark_golem_ambient2.ogg) |
| Hurt | Bark golem | Knock of wood and short grunt. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/bark_golem_hurt2.ogg) |
| Death | Bark golem | It collapses into pieces. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_death.ogg) |
| Spawn | Bark golem | It comes out of the ground: soil, cracking, wood straightening up. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_spawn.ogg) |
| Locking | Arena | The roots slam the door. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_lock.ogg) |
| Unlocking | Arena | The roots withdraw, small note. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_unlock.ogg) |
| Countdown | Arena | Deep and short thud, repeated before the locking. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_warning.ogg) |
| It takes root (crystal shell) | Sylvan Guardian | Rumble, roots, crystal chord forming. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_immortal.ogg) |
| Hit on the shell | Sylvan Guardian | Glassy knock without effect. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit3.ogg) |
| Shell broken | Sylvan Guardian | Thud, descending crystal shards. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_break.ogg) |
| Note 1 (G) | Puzzles |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_1.ogg) |
| Note 2 (B) | Puzzles |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_2.ogg) |
| Note 3 (D) | Puzzles |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_3.ogg) |
| Note 4 (high G) | Puzzles |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_4.ogg) |
| Pivoting stone | Puzzles | Scraping and clonk. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_turn1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_turn2.ogg) |
| Mistake | Puzzles | Two low descending notes, without a buzzer. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_wrong.ogg) |
| Puzzle solved | Puzzles | The four notes, then a chord. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_solved.ogg) |
| Brazier lighting up | Ambience | Whoosh of flame and crackling. | [1](../../src/main/resources/assets/therift/sounds/dungeon/brazier_light1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/brazier_light2.ogg) |
| Well | Ambience | Deep gust and creaking, 12 s loop, in stereo. | [1](../../src/main/resources/assets/therift/sounds/dungeon/well_ambient.ogg) |
| Critical hit on the open heart | Sylvan Guardian | Crystal splitting cleanly, short low note, high resonance that falls quickly. A fifth above the plain hit. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart3.ogg) |
| Critical hit on the bark | Sylvan Guardian | Petrified wood cracking sharply, louder than the plain hit, small burst of crystal. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark3.ogg) |

## Music

All by Scott Buckley, CC BY 4.0 licence. Credits: [CREDITS.md](../../CREDITS.md).

| Where | Track | File |
| --- | --- | --- |
| Abyss | Katabasis I | [1](../../src/main/resources/assets/therift/sounds/music/abyss.ogg) |
| Crash island | The Spaces Between | [1](../../src/main/resources/assets/therift/sounds/music/crash_island.ogg) |
| Reefs and ordinary islands | Aurora | [1](../../src/main/resources/assets/therift/sounds/music/reefs.ogg) |
| Title screen | Celestial | [1](../../src/main/resources/assets/therift/sounds/music/title.ogg) |
| Fight against the Guardian | Juggernaut | [1](../../src/main/resources/assets/therift/sounds/music/forest_boss.ogg) |
