# Blocs du temple de l'île de départ

`python blockbench/temple/temple.py` (depuis la racine, il réutilise `blockbench/dungeons/dungeon3.py`) écrit `textures/`. 16 px, sans calque.

| Bloc | Textures | Remarques |
| --- | --- | --- |
| `temple_bricks` | `_0` à `_3` | poids conseillés 4, 4, 4, 1 (`_3` porte la marque du tailleur) |
| `cracked_temple_bricks`, `mossy_temple_bricks` | `_0`, `_1` | même pourtour que les briques |
| `temple_panel` | `_0`, `_1` | poids 2, 1 ; losanges continus |
| `temple_stone` (+ dalle, escalier, muret) | `_0` à `_2` | poids 2, 1, 1 ; dalle, escalier et muret : `_0` |
| `temple_pillar` | `_0`, `_1`, dessus `temple_pillar_top` | poids 11, 1 ; suit l'axe |
| `temple_pillar_base`, `temple_pillar_capital` | un côté chacun, dessus et dessous `temple_pillar_top` | toujours debout, ne pas tourner |
| `temple_tiles` | `_0` à `_3` | poids 2, 1, 2, 1 ; ne pas faire tourner au hasard, l'ombre changerait de côté |
| `temple_paving` | `_0` à `_2` | poids 2, 1, 1 ; même dessin dans les deux sens |
| `temple_medallion` | une | |
| `temple_ceiling` | `_0`, `_1` | poids 1, 2 ; `_0` porte le clou de laiton |
| `temple_brass_trim` | `_0`, `_1` (couché), `temple_brass_trim_vertical_0`, `_1` (debout), bouts `temple_brass_trim_top` | lignes ; poids 2, 1 ; se pose sur les trois axes comme une bûche. Prendre la texture `_vertical` quand la ligne monte dans l'image de la face, au lieu de tourner l'autre : la lumière reste en haut à gauche |
| `temple_brass_plate` | `_0` à `_2` | **nouveau** : grandes surfaces, sans cadre ; poids 2, 1, 1 |
| `temple_carved_brass` | une | accent isolé : angle, croisement ou milieu d'une ligne, au-dessus et au-dessous d'une lampe. Jamais deux côte à côte |
| `temple_lamp` | une | lumière 15 ; pleine lumière sur les faces (`neoforge_data.block_light` 15) |
| `temple_glass` | `_0`, `_1` | poids 1, 3 ; **rendu translucide**, faces entre deux verres masquées |

L'orange reste réservé au feu : aucun de ces blocs n'a de lueur orange.
