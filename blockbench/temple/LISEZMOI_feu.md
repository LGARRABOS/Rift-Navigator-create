# Flambeau, souffle et grand feu du temple

Les `.bbmodel` sont la source (images comprises). Après une retouche dans Blockbench : `python exporter_feu.py` dans ce dossier refait tout le reste.

| Dossier | Contenu |
| --- | --- |
| `flambeau/` | `temple_torch.bbmodel` ; `models/temple_torch_out.json` et `temple_torch_1` à `_4` (basse à pleine), à mettre dans `models/item` ; `textures/` à mettre dans `textures/item`, `.mcmeta` compris |
| `souffle/` | `temple_flame_0` à `_7` (32 x 32), `temple_ember_0` à `_3` (8 x 8), à mettre dans `textures/particle` |
| `sommet/` | `summit_fire_0` à `_15` (64 x 128, boucle) et `summit_ring` (64 x 64) |

- Les modèles du flambeau portent déjà les réglages en main (1re et 3e personne), au sol, en cadre et dans l'inventaire. Flamme et braises en pleine lumière. Rendu `cutout`.
- Flamme du flambeau : 16 images de 32 x 32, 2 ticks chacune. Sans interpolation : elle salirait les bords.
- `temple_flame_5` à `_7` sont en partie transparentes (fumée) : type de rendu translucide. Pleine lumière pour `_0` à `_4`, lumière du lieu pour la fumée. Taille conseillée : 0,3 bloc à la naissance, 0,8 à la fin ; une image par ordre d'âge ; retourner la moitié au hasard.
- Grand feu : la flamme touche le bas de l'image et son pied fait environ 3 blocs pour 5 blocs de large ; poser le bas du plan au ras du haut de l'autel. 2 ticks par image. Décaler de quelques images d'un plan à l'autre.
- `summit_ring` : à plat, à agrandir de 1 à 12 blocs environ en l'effaçant.
