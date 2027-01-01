# Blocks of the temple of the starting island

`python blockbench/temple/temple.py` (from the root, it reuses `blockbench/dungeons/dungeon3.py`) writes `textures/`. 16 px, no layer.

| Block | Textures | Remarks |
| --- | --- | --- |
| `temple_bricks` | `_0` to `_3` | recommended weights 4, 4, 4, 1 (`_3` carries the stonecutter's mark) |
| `cracked_temple_bricks`, `mossy_temple_bricks` | `_0`, `_1` | same outline as the bricks |
| `temple_panel` | `_0`, `_1` | weights 2, 1; continuous lozenges |
| `temple_stone` (+ slab, stairs, wall) | `_0` to `_2` | weights 2, 1, 1; slab, stairs and wall: `_0` |
| `temple_pillar` | `_0`, `_1`, top `temple_pillar_top` | weights 11, 1; follows the axis |
| `temple_pillar_base`, `temple_pillar_capital` | one side each, top and bottom `temple_pillar_top` | always upright, do not rotate |
| `temple_tiles` | `_0` to `_3` | weights 2, 1, 2, 1; do not rotate at random, the shadow would change sides |
| `temple_paving` | `_0` to `_2` | weights 2, 1, 1; same drawing both ways |
| `temple_medallion` | one | |
| `temple_ceiling` | `_0`, `_1` | weights 1, 2; `_0` carries the brass stud |
| `temple_brass_trim` | `_0`, `_1` (lying), `temple_brass_trim_vertical_0`, `_1` (upright), ends `temple_brass_trim_top` | lines; weights 2, 1; placed on the three axes like a log. Use the `_vertical` texture when the line goes up in the image of the face, instead of rotating the other one: the light stays at the top left |
| `temple_brass_plate` | `_0` to `_2` | **new**: large surfaces, without a frame; weights 2, 1, 1 |
| `temple_carved_brass` | one | isolated accent: corner, crossing or middle of a line, above and below a lamp. Never two side by side |
| `temple_lamp` | one | light 15; full light on the faces (`neoforge_data.block_light` 15) |
| `temple_glass` | `_0`, `_1` | weights 1, 3; **translucent rendering**, faces between two panes hidden |

Orange stays reserved for fire: none of these blocks has an orange glow.
