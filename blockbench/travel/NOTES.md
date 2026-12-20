# Modèles des déplacements

- `rift_glider_worn` : porté au-dessus de la tête ; origine (8, 0, 8) = point tenu par les mains, l'aile est 20 px plus haut ; envergure 44 px (2,75 blocs)
- `pose_preview_player` : aperçu seulement : bras levés à -170° (X), jambes à +8° / -8°
- `rift_grapple` : objet tenu en main, pointé vers le nord ; affichages à ajuster en jeu
- `rift_grapple_hook` : crochet lancé (entité), centré sur (8, 8, 8), pointe vers le nord ; le trait d'énergie est dessiné par le code entre la main et le crochet
- `rift_gate_stone` : cube de l'arche
- `rift_gate_stone_cracked` : cube de l'arche
- `rift_gate_stone_mossy` : cube de l'arche
- `rift_gate_stone_lit` : pilier réparé : bande lumineuse avant et arrière
- `rift_gate_keystone` : clé de voûte : rune qui s'allume quand la porte est alimentée
- `rift_gate_arch` : coin d'arche (gauche ; miroir par le blockstate), voile dans le creux si alimentée
- `rift_gate_arch_active` : coin d'arche (gauche ; miroir par le blockstate), voile dans le creux si alimentée
- `rift_gate_veil` : voile d'énergie (comme le portail du Nether), translucide, sans collision
- `rift_gate_socle` : socle d'énergie au pied de la porte
- `rift_gate_socle_active` : socle d'énergie au pied de la porte

## Porte de faille (arche 5 x 7, face au nord)

Réparée (x de 0 à 4, y de 0 à 6) :

- rift_gate_stone en (0, 0)
- rift_gate_stone en (1, 0)
- rift_gate_socle_active en (2, 0)
- rift_gate_stone en (3, 0)
- rift_gate_stone en (4, 0)
- rift_gate_stone_lit en (0, 1)
- rift_gate_stone_lit en (4, 1)
- rift_gate_stone en (0, 2)
- rift_gate_stone en (4, 2)
- rift_gate_stone_lit en (0, 3)
- rift_gate_stone_lit en (4, 3)
- rift_gate_stone en (0, 4)
- rift_gate_stone en (4, 4)
- rift_gate_stone_lit en (0, 5)
- rift_gate_stone_lit en (4, 5)
- rift_gate_arch_active en (1, 5)
- rift_gate_arch_active en (3, 5) (miroir)
- rift_gate_stone en (0, 6)
- rift_gate_stone en (1, 6)
- rift_gate_keystone en (2, 6)
- rift_gate_stone en (3, 6)
- rift_gate_stone en (4, 6)
- rift_gate_veil en (1, 1)
- rift_gate_veil en (2, 1)
- rift_gate_veil en (3, 1)
- rift_gate_veil en (1, 2)
- rift_gate_veil en (2, 2)
- rift_gate_veil en (3, 2)
- rift_gate_veil en (1, 3)
- rift_gate_veil en (2, 3)
- rift_gate_veil en (3, 3)
- rift_gate_veil en (1, 4)
- rift_gate_veil en (2, 4)
- rift_gate_veil en (3, 4)
- rift_gate_veil en (2, 5)

En ruine :

- rift_gate_stone_mossy en (0, 0)
- rift_gate_stone_cracked en (1, 0)
- rift_gate_socle en (2, 0)
- rift_gate_stone_cracked en (3, 0)
- rift_gate_stone_mossy en (4, 0)
- rift_gate_stone en (0, 1)
- rift_gate_stone en (4, 1)
- rift_gate_stone_cracked en (0, 2)
- rift_gate_stone_cracked en (4, 2)
- rift_gate_stone en (0, 3)
- rift_gate_stone_mossy en (0, 4)
- rift_gate_stone en (0, 5)
- rift_gate_arch en (1, 5)
- rift_gate_stone en (0, 6)
- rift_gate_stone en (1, 6)
- rift_gate_keystone en (2, 6)
- rift_gate_stone_mossy en (5, 0, -1)

## Faille naturelle

Pas de modèle Blockbench : c'est une `RiftEntity` verticale (rendu `RiftRenderer`), comme les failles des vaisseaux. Réglages proposés d'après le concept : environ 3 x 5 blocs, intérieur noir piqué d'éclats blancs, bord rose pâle (#ffd2ff), particules violettes (#be64ff) qui tournent autour et aspirées vers le centre, sol autour taché de terre de faille.
