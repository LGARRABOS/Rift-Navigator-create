# Canvas of the airship envelope

Two full blocks, same texture on all six faces, variants drawn at random in the blockstate (without rotation: the vertical seam continues from one block to the next).

| Proposed block | Textures | Weights |
| --- | --- | --- |
| `airship_canvas` (light) | `airship_canvas_0`, `_1` | 1, 1 |
| `worn_airship_canvas` (worn) | `worn_airship_canvas_0`, `_1` (soiled), `_2` (torn), `_3` (patched) | 6, 6, 1, 1 |

16 x 16, opaque: the tear is painted dark, the block does not need transparency.
For a real hole in the carcass, remove the block. Worn mostly at the bottom and at the edge of the holes, light at the top.
Source script: `blockbench/village/toile.py` (not committed yet).
