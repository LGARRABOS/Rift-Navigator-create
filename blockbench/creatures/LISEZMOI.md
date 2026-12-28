# Créatures de The Rift : modèles Blockbench (v1, 19 décembre 2026)

## Tester les modifications dans Minecraft

Enregistrer le `.bbmodel`, puis sélectionner **The Rift - Client (Gradle)** dans
IntelliJ et lancer la flèche verte. La configuration lance l'export avant le client.
Le profil **Client** seul ne garantit pas la régénération.

En terminal, utiliser `./gradlew.bat generateGuardianModels runClient`.
Arrêter le client avant de relancer après une modification.
`generateGuardianModels` déclenche aussi `generateBlockbenchCreatures` pour les
créatures enregistrées dans `CreatureClient`. Les contrôleurs des états particuliers
(combat, émergence, visée) peuvent encore dépendre du code Java. Les noms des clips
standard doivent rester stables (`idle`, `walk`, `fly`, etc.).
Les modèles sans entité associée ne sont pas jouables automatiquement.
Le même lancement déclenche `generateReefModels` pour les créatures des récifs,
dont `coralback_turtle`, ainsi que les modèles du donjon. Les animations du donjon
restent pilotées dans `ReefDungeonClient.java`.

Les fichiers `Blockbench*.java`, `GuardianModels.java` et `ProwlerGait.java` sont
générés. Modifier les sources Blockbench ou les contrôleurs appropriés.
Pour une pièce plate qui scintille, vérifier l'épaisseur et les faces coplanaires.
Le champ Inflate permet une petite épaisseur si Size arrondit les valeurs.

## Cloud Bird

Idle de respiration avec petits twitchs d'ailes décalés. Le vol a été simplifié de
1 285 à 55 clés. La marche est conservée. Le modèle a été exporté avec une
épaisseur de 0,1 voxel aux pieds. Vérifier le scintillement après export et redémarrage.

18 modèles d'après les concept arts validés (`concept/`). Noms provisoires.

## Contenu

- `*.bbmodel` : un modèle par créature, format Blockbench **Modded Entity**, UV en boîte, texture intégrée.
  Repère : 16 px = 1 bloc, pieds en (0, 0, 0), avant vers le nord (-Z).
- `textures/<nom>.png` : texture pixel-art ; `textures/<nom>_glow.png` : seulement les pixels lumineux
  (pour une couche émissive en jeu, type yeux d'Enderman).
- `renders/` : rendus de contrôle (trois vues, joueur gris pour l'échelle, texture à droite).
- `planche_passives_v1.png`, `planche_hostiles_v1.png`, `planche_boss_v1.png` : les rendus réunis.
- `outil/` : `bbent.py` (écriture des .bbmodel, peinture des textures, rendus) et `creatures.py` (les 18 créatures).
  `python3 creatures.py [nom ...]` régénère tout dans `/tmp/cr/out` (chemin `OUT` en tête du fichier).
  Retouches à la main dans Blockbench possibles, mais elles seraient écrasées par une nouvelle génération.

## Identifiants

| Créature | Fichier | Texture | Os utiles pour l'animation |
| --- | --- | --- | --- |
| Glaneur | rift_gleaner | 128 x 64 | head, body, crystals, leg_* |
| Piaf des nuages | cloud_bird | 64 x 64 | head, body, tail, wing_left/right, leg_* |
| Tortue de cristal | crystal_turtle | 128 x 64 | shell, crystals, head, tail, leg_* |
| Poisson de faille | rift_fish | 64 x 32 | body, head, tail |
| Luciole de faille | rift_firefly | 64 x 32 | body, head, antenna_*, wing_* |
| Raie de faille | rift_ray | 128 x 128 | body, head, wing_* et wing_*_tip, tail, tail_end, **saddle** (à masquer sans selle) |
| Larve d'écorce | bark_larva | 64 x 64 | segment_1 à 6 (chaînés), head, mandible_* |
| Sentinelle pétrifiée | petrified_sentinel | 128 x 64 | body, neck, head, antler_*, leg_* |
| Ronce de cristal | crystal_bramble | 128 x 128 | base, stalk, head, jaw, tendril_1 à 6 (+ _tip) |
| Essaim d'éclats | shard_swarm | 64 x 32 | core, shards (à faire tourner), shard_1 à 9 |
| Arpenteur prismatique | prismatic_strider | 128 x 128 | body, leg_1 à 4 (_upper, _lower) |
| Tireur de cristal | crystal_shooter | 128 x 64 | root, core, shell_top, shell_bottom (s'ouvrent), fin_*, debris |
| Rôdeur de l'abîme | abyss_prowler | 128 x 64 | body, head, jaw, tail, tail_end, leg_* |
| Méduse du vide | void_jelly | 128 x 128 | bell, tentacle_1 à 8 (+ _end), arm_1 à 4 |
| Ombre déchirée | torn_shade | 64 x 64 | body, head, arm_*, tatter_1 à 4 |
| Gardien sylvestre (boss) | sylvan_guardian | 256 x 128 | body, head, heart, crown, branch_*, arm_*, forearm_*, leg_*, root_*, debris |
| Reine des éclats (boss) | shard_queen | 256 x 128 | gown, body, head, crown, orb, arm_right, scepter, arm_left, wing_*, ring |
| Créature de la faille (boss) | rift_creature | 256 x 128 | body, eye, crown, arm_*, forearm_*, claw_*, tentacle_1 à 8 (base, mid, tip), floating_cubes, small_rift_* |

## À savoir

- Pas d'animations encore : les os sont prêts, les animations viendront avec le code des entités (jalon 6e et 6f).
- Export Java : Blockbench > Fichier > Exporter > « Export Java Entity » (Mojmap 1.17+), sans dépendance ;
  GeckoLib reste possible en convertissant le projet.
- Modèles non encore ouverts dans Blockbench ni vus en jeu.
