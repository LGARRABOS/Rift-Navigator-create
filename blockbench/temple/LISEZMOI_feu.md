# Torch, breath and great fire of the temple

The `.bbmodel` files are the source (images included). After a touch-up in Blockbench: `python exporter_feu.py` in this folder redoes all the rest.

| Folder | Contents |
| --- | --- |
| `flambeau/` | `temple_torch.bbmodel`; `models/temple_torch_out.json` and `temple_torch_1` to `_4` (low to full), to put in `models/item`; `textures/` to put in `textures/item`, `.mcmeta` included |
| `souffle/` | `temple_flame_0` to `_7` (32 x 32), `temple_ember_0` to `_3` (8 x 8), to put in `textures/particle` |
| `sommet/` | `summit_fire_0` to `_15` (64 x 128, loop) and `summit_ring` (64 x 64) |

- The torch models already carry the settings in hand (1st and 3rd person), on the ground, in a frame and in the inventory. Flame and embers at full light. `cutout` rendering.
- Flame of the torch: 16 images of 32 x 32, 2 ticks each. No interpolation: it would smear the edges.
- `temple_flame_5` to `_7` are partly transparent (smoke): translucent render type. Full light for `_0` to `_4`, ambient light for the smoke. Recommended size: 0.3 block at birth, 0.8 at the end; one image per age, in order; flip half of them at random.
- Great fire: the flame touches the bottom of the image and its foot is about 3 blocks for 5 blocks of width; place the bottom of the plane flush with the top of the altar. 2 ticks per image. Offset by a few images from one plane to the next.
- `foyer/`: the great fire as a volume, the one the game has drawn since 28 December 2026 (nave). `hearth_fire.bbmodel` shows 56 horizontal slices of 40 x 40 points, one every quarter of a block; its 20 images (`hearth_fire_0` to `_19`, 2 ticks each) are read by `client/FireVolume`. Four colours, from the red edge to the almost white core. First version computed by `feu.js` (not to be run again after a touch-up). The `summit_fire_*` images no longer go into the game.
- `autel/`: the fire of the summit, separate since 28 December 2026 (l'équipe: the other one looked bad on the altar). `altar_fire.bbmodel`: 96 slices of 32 x 32 points, one every eighth of a block. The foot is 3 x 3 blocks, like the embers, and nothing sticks out of it. First version computed by `feu_autel.js`, not to be run again after a touch-up.
- `summit_ring`: lying flat, to be enlarged from about 1 to 12 blocks while fading it out.
