# The Rift — sound plan

[← Contents](README.md)

> **State: batch 1 done, batches 2 to 4 partly done.** Copy of 27 December 2026.
>
> The section "Current state" dates from before the sounds: it is outdated. Today:
>
> - **In the mod**: the 23 navigation sounds, the cries of the nine peaceful creatures, the sounds of the Sylvan Guardian, the bark golem and the forest dungeon, the final boss's voice. List in [Sound sheets](03-planches-sonores.md).
> - **Music in the mod** (Scott Buckley, CC BY 4.0): abyss, crash island, reefs and ordinary islands, fight against the Guardian. This fight uses "Juggernaut", and not "Balefire" as proposed in the table.
> - **Not done yet**: background ambiences of the biomes, sounds specific to the storms, the machines and the blocks with a mechanic, music of the forest and the crystals, cries of the ordinary hostile creatures, sounds of the other bosses.
> - The cries finally come from synthesis, not from sound banks.

21 Dec. 2026 · Useless Team

## Current state

The mod has no sound of its own: no `sounds.json`, no `.ogg` file, no registered `SoundEvent`. The 16 sounds played in the code are Minecraft sounds used in the meantime (beacon, respawn anchor, note block, enderman teleport). The blocks use vanilla `SoundType`s (deepslate, amethyst, wood, wool…), which suits most of them. The only ambient sound of the dimension is `minecraft:ambient.cave`, and it has no music.

## Navigation sounds

The navigation needs 23 sounds, 15 of which replace a provisional vanilla sound. They have been plugged into the mod since 21 December 2026 (the team's agreement), compiled and checked on the server, not listened to in game yet; [listening sheet](03-planches-sonores.md).

| Sound | Moment | Replaces | Wanted character |
| --- | --- | --- | --- |
| `generator.charge_start` | Start of the charge | beacon (activation) | mechanical click then electric rise |
| `generator.charge_loop` | During the charge, looping | (nothing) | hum that rises with the charge |
| `generator.charge_ready` | Charge full | (nothing) | clear and short chord |
| `jump.countdown` | Last 10 seconds | note block (bit) | on-board alarm beep, two tones |
| `rift.open` | Opening of the departure rift | End portal spawn | deep tear that opens all at once |
| `rift.ambient` | Open rift, every second | respawn anchor (ambient) | creaking rumble, looping |
| `rift.close` | Closing of the rift | (nothing) | suction then muffled snap |
| `jump.depart` | Jump, cells emptied | respawn anchor (depleted) | descending suction |
| `jump.arrive` | Exit above the anchor | respawn anchor (point set) | gust and rumble that dies away |
| `arrival.siren` | Arrival alert, at 96 blocks | note block (didgeridoo) | distant siren that rises with the charge |
| `arrival.bell` | Arrival alert | note block (bell) | harbour bell, metallic |
| `rift.tear` | Death of a standing passenger | enderman teleport | short and violent tear |
| `rift.transit` | Lone traveller crossing | enderman teleport | quick gust |
| `passage.vortex` | Vortex on screen (client) | portal travel | wind tunnel, distant lightning |
| `rift.warning` | "Sit down" near the rift | note block (bit) | short beep, higher than the countdown |
| `emitter.beam` | Beam of the emitter, looping | (nothing) | crystalline whistle that rises |
| `console.learn` | Key learned by the console | amethyst (resonance) | confirmation chime |
| `anchor.engrave` | Key engraved on the anchor | smithing table | metallic engraving + tinkle |
| `anchor.scan` | Scan before placing | beacon (ambient) | sonar sweep |
| `connector.extend` / `connector.dock` | Arm of the connector, docking | (nothing) | piston then lock |
| `charger.work` | Cell charger, looping | (nothing) | electric crackle |
| `flywheel.spin` | Flywheel bearing, looping | (nothing) | deep purr that follows the speed |

The blocks (generator, console, emitter, anchors) keep their vanilla `SoundType`s for placing and breaking.

## Sounds of the dimension

The dimension needs about 120 sounds, three quarters of them for the creatures. A large part depends on steps not done yet (AI of the creatures, machines, dungeons): they are made along with these steps.

| Family | Sounds | Number | When |
| --- | --- | --- | --- |
| Ambience of the biomes | background loop, random additional sounds and mood sound per biome (crash island, reefs, petrified forest, crystal fields, abyss) | 15 | now (6a done) |
| Pulsation | start and end of the dark phase of `RiftPulse`, heard everywhere in the dimension | 2 | now |
| Music | 3 to 4 slow ambient tracks, played per biome (`music` of the biomes) | 4 | now or 6e |
| Blocks with a mechanic | bounce on `rift_cloud`, floating crystal flying off, pulsation of the mushroom, purr of the `drift_core` | 5 | now |
| Rift gate | activation, looping veil, crossing | 3 | 6g |
| Items | glider (looping wind), grapple (shot, hooking, recall), distress beacon, compass | 7 | 6b, 6f, 6g |
| Shipwreck | fall of the ship, impact, cracking | 3 | 6b |
| Rift Create machines | crusher, press, mixer, drill, condenser, conduits, battery | 10 | 6c, 6d |
| Dungeons | mechanism repaired and powered, final door, creature generator | 4 | 6f |
| Creatures | 18 creatures (19 with the saddle): ambient, hurt, death, steps; attacks and cries for the hostiles and the bosses | 60 to 70 | 6e, 6f |

Terrain, woods, crystals, ores, flora and deco keep their vanilla `SoundType`s, well chosen. Rift water keeps the bucket sounds.

## Free ambient music

The music will come from free tracks (the team's decision of 21 December 2026), only under CC0 or CC BY: they can be put into the jar and published on CurseForge. Tracks found, for the team to listen to:

| Track | Author | Licence | Character | Proposed biome |
| --- | --- | --- | --- | --- |
| [The Spaces Between](https://www.scottbuckley.com.au/library/the-spaces-between) | Scott Buckley | CC BY 4.0 | slow strings and pads, solo cello, "starry background" | crash island |
| [Aurora](https://www.scottbuckley.com.au/library/aurora) | Scott Buckley | CC BY 4.0 | warm pads and strings, slow, sparkling ambience after 5 min | rift reefs |
| [The Budding of Consciousness](https://opengameart.org/content/the-budding-of-consciousness-%E2%80%93-cc0-ambient-minimalist-theme-yoiyami-blue-series-%E2%80%93-no4) | Yoiyami | CC0 | minimalist, serene, slightly mystical | crystal fields |
| [Outer Space Loop](https://opengameart.org/content/outer-space-loop) | wipics | CC0 | calm synth pads, loop | petrified forest |
| [Ambient/loading screen pack](https://opengameart.org/content/ambientloading-screen-game-music-pack) (3 tracks) | SpringySpringo | CC0 or CC BY | background ambience | to sort |
| [Only In The Milky Way](https://freemusicarchive.org/music/holiznacc0/only-in-the-milky-way-part-1) (7 tracks) | HoliznaCC0 | CC0 | space electronica, rather lo-fi | to sort |
| [Public Domain VGM](https://iamoneabe.itch.io/public-domain-vgm) (about 80 tracks) | iamoneabe | CC0 | varied game music | to sort |

For the abyss, see the next section. The team chose Scott Buckley on 21 December 2026 (orchestral quality); they ask for a credit: "'Title' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au", to put in a `CREDITS.md`, the CurseForge description and the `neoforge.mods.toml`.

- **Ruled out**: Pixabay (its licence forbids redistributing the files alone, which a jar does), any NC or ND licence (CurseForge earnings make the use commercial), Kevin MacLeod (CC BY but heard everywhere and claimed by Content ID on YouTube).
- **Integration**: music in stereo, `"stream": true` in `sounds.json`, played by the `music` field of each biome (10 to 20 minutes between two tracks, like vanilla). Vorbis quality 3: about 1 MB per minute, so 15 to 25 MB more in the jar for 4 tracks.
- **Download**: these sites are blocked from my machine; the team downloads the chosen tracks (or I go through the browser of their PC), I convert them and plug them in.

### Abyss and bosses

All these tracks are by Scott Buckley (CC BY 4.0), except the last two. His conditions ([Using This Music](https://scottbuckley.com.au/library/using-this-music)) forbid reselling the music alone, putting it back on a streaming platform and declaring it to Content ID; they ask that it accompany another work, which a mod does. They do not mention games: a confirmation email to the author before the publication would be prudent.

| Use | Track | Character | Remark |
| --- | --- | --- | --- |
| Abyss (choice 1) | [Katabasis I](https://www.scottbuckley.com.au/library/katabasis-i/) | slow low strings, dark and textured | "katabasis" = descent into the underworld |
| Abyss (choice 2) | [The Old Ones](https://www.scottbuckley.com.au/library/the-old-ones/) | strange ambience, abstract strings and synths | science fiction, Lovecraft |
| Abyss (choice 3) | [Descent](https://www.scottbuckley.com.au/library/descent/) | dark, unsettling, processed voice and flute |  |
| Sylvan Guardian (forest boss) | [Balefire](https://www.scottbuckley.com.au/library/balefire/) | gothic folk that rises to chaos | woody tones |
| Shard Queen (crystal boss) | [Eyes In The Void](https://www.scottbuckley.com.au/library/eyes-in-the-void/) | chaotic orchestra that becomes a gothic march |  |
| Rift Creature (final boss) | [Juggernaut](https://www.scottbuckley.com.au/library/juggernaut/) | relentless strings, brass and percussion | other choice: [March of Midnight](https://www.scottbuckley.com.au/library/march-of-midnight/) |
| Victory, leaving a dungeon | [Terminus](https://www.scottbuckley.com.au/library/terminus) | heroic action, orchestra and choir |  |
| Other boss (CC0) | [Dramatic Boss Encounter](https://opengameart.org/content/dramatic-boss-encounter) (cynicmusic) | percussion and violin, epic | no credit |
| Other boss (CC BY 3.0) | [Colossal Boss Battle Theme](https://opengameart.org/content/colossal-boss-battle-theme) (Matthew Pablo) | choir, drums, orchestra; looping version |  |

In game, the boss music is started by NeoForge's `SelectMusicEvent` (client side) as long as the boss's health bar is shown, in place of the biome's music, then fades out at its death. To be done with the bosses (step 6f).

## Technique

The sounds follow the rule of the two parts: each part has its registry and its files, in the same namespace `therift`.

- **Registries**: `navigation/content/RiftSounds` and `dimension/content/SoundContent`, one `DeferredRegister<SoundEvent>` each (`SoundEvent.createVariableRangeEvent`). The code replaces the vanilla `SoundEvents.*` with these sounds.
- **Resources**: `assets/therift/sounds.json` (several variants per sound, drawn at random), files `assets/therift/sounds/<part>/<sound>.ogg`, subtitles `subtitles.therift.*` in French and English.
- **Format**: Ogg Vorbis 44.1 kHz. Mono for any sound placed in the world (otherwise Minecraft does not spatialize it), stereo only for the vortex and the music.
- **Loops**: charge, open rift, beam, charger and flywheel go through an `AbstractTickableSoundInstance` on the client side, which follows the position, the volume and the pitch (charge, speed of the network). Shared class: `client/LoopSounds`.
- **Generation**: `tools/make_sounds.py` makes all the sounds by synthesis (numpy, encoding by ffmpeg), just as the textures are made by script: edit the script then run it again. A sound sheet (web page) lets you listen to each sound and its variants before putting them into the mod.
- **Licence**: sounds made by synthesis, except the music and later the cries of the creatures, taken from CC0 or CC BY banks and reworked (the team's decision of 21 December 2026); each file coming from elsewhere is noted with its source in `CREDITS.md`. No sound copied from Minecraft, Create or another mod.

## Order of work

Each batch goes through a sound sheet approved by the team before entering the mod.

1. **Batch 1, navigation**: the 23 sounds of the jump, the rift, the alert, the anchors and the machines, plus the loops on the client side.
2. **Batch 2, ambience of the dimension**: ambiences of the 5 biomes, pulsation, blocks with a mechanic.
3. **Batch 3, music**: 3 to 4 ambient tracks.
4. **Next batches**: with each step of milestone 6 (shipwreck, machines, creatures, dungeons, rift gate), their sounds along with the code.
