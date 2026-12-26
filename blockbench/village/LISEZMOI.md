# Toile d'enveloppe de dirigeable

Deux blocs pleins, meme texture sur les six faces, variantes tirees au hasard dans le blockstate (sans rotation : la couture verticale se suit d'un bloc a l'autre).

| Bloc propose | Textures | Poids |
| --- | --- | --- |
| `airship_canvas` (claire) | `airship_canvas_0`, `_1` | 1, 1 |
| `worn_airship_canvas` (usee) | `worn_airship_canvas_0`, `_1` (salies), `_2` (dechiree), `_3` (rapiecee) | 6, 6, 1, 1 |

16 x 16, opaques : la dechirure est peinte en sombre, le bloc n'a pas besoin de transparence.
Pour un vrai trou dans la carcasse, retirer le bloc. Usee surtout en bas et au bord des trous, claire en haut.
Script source : `blockbench/village/toile.py` (pas encore commite).
