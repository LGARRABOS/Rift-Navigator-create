# Promotional visuals

Finished images: `docs/promo`. Everything is redrawn with the mod's real models, textures and code, so nothing has to be touched up by hand.

1. `objets.js` (`node objets.js ship|a|b|c|d`): airship and islands. Run it in a folder that also contains the files of `blockbench/faille`.
2. `faille.js`: the rift, with the real `RiftMesh` (through `blockbench/faille/apercu/Dump.java`). Rift of the visuals: `node faille.js riftd 1500 2100 38 6 78 58 3 3.2` (with the broken glass, also used as the frame), then `NU=1 node faille.js rift_nu ...` with the same numbers (without glass), and `NU=1 MONDE=1 node faille.js rift_monde ...` (without glass, open onto the normal world: the one in the images).
3. `elem.py` (`python3 elem.py profil|troisq|saut|face|logo`): whale and text logo. This one and the previous ones write into `sp/`.
4. `visuels.py <name> ...`: composes the images into `out/`; the names are in the table `F`. `compo.py`: background, glows, placement.

The paths of the .js files (repository, Minecraft and Create textures, list of the Java libraries `cp.txt`) have to be adapted. numpy and Pillow are needed.
If the rift changes: run `faille.js` again, then `visuels.py`.

## Advancements screen (`succes/`)

`reels.js` cuts the temple, the village, the reefs and the forest out of their real blocks (`reel.js` reads the tiles of the starting island, `mca.js` a saved world, `decoupe.js` shapes the island); `iles.js` now only draws the unknown island; `prev.py` composes them, `textures.py <repository>` writes the game's images into `textures/gui/journey`. `ecran.py`: the mock-up. Same neighbouring files as for the visuals. After a touch-up of the temple or the village: `node reels.js temple village`, `prev.py`, `textures.py`.
