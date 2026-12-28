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

## Abyss prowler : travail des animations dans Blockbench

Ouvrir `abyss_prowler.bbmodel`, puis l'onglet **Animate**. Les clips initiaux reprennent
les mouvements Java precedents comme base de travail ; ce ne sont pas de nouvelles animations finalisees.

| Suffixe du nom | Utilisation en jeu |
| --- | --- |
| `idle` | Repos, boucle ; combine avec la marche suivant son amplitude |
| `walk` | Locomotion au sol, boucle ; cadence liee au deplacement |
| `run` | Galop de poursuite, boucle de 0,5 s ; active quand l'IA poursuit une cible |
| `stalk` | Ancienne marche flechie de traque, conservee pour edition ; pas encore declenchee par l'IA |
| `crouch` | Ancienne preparation du bond conservee pour edition ; non declenchee tant que le bond offensif est desactive |
| `leap` | Ancienne pose de saut conservee pour reference, desactivee en jeu ; l'idle est utilise en l'air |
| `attack` | Redressement sur les pattes arriere, rabattement des pattes avant et morsure, 0,9 s |
| `attack_soft` | Ancienne morsure et coup de patte discret, conservee pour comparaison ; non jouee par l'IA |

Conserver ces suffixes (`animation.abyss_prowler.walk`, par exemple) : ils sont utilises par le rendu.
Le suivi de la tete et la transparence selon la distance restent calcules en jeu.
Les courbes de queue des clips initiaux sont une adaptation cyclique du mouvement precedent.
Le bond offensif de l'IA est desactive. Les clips `crouch` et `leap` restent dans le modele pour reference.

Enregistrer le `.bbmodel`, puis lancer **The Rift - Client (Gradle)** dans IntelliJ :
`generateGuardianModels` reexporte la geometrie et les animations avant `runClient`, comme pour le golem.
En ligne de commande : `./gradlew.bat generateGuardianModels runClient`.
Si Minecraft tourne deja, l'arreter puis relancer pour prendre en compte le nouvel export Java.
Pour verifier seulement la compilation : `./gradlew.bat generateGuardianModels build`.
Les textures externes sont dans `textures/abyss_prowler.png` et `textures/abyss_prowler_glow.png`.
Le `.bbmodel` est la source des animations : ne pas regenerer ce modele avec `outil/creatures.py`,
qui ecraserait les retouches.

### Rig IK du prowler

- `rig_root` deplace tout le personnage, y compris les controles.
- `body_motion` deplace et incline le corps, sans deplacer les controles des appuis.
- `front_left_ik`, `front_right_ik`, `back_left_ik`, `back_right_ik` sont les quatre controles des pieds.
- Les quatre `*_pole` orientent le pli des articulations. Dans l'essai actuel, les pattes arriere
  plient vers l'arriere pour suggerer un jarret digitigrade ; les pattes avant conservent leur pli precedent.
- Chaque chaine est limitee a `leg_*` -> `leg_*_lower` -> `*_tip`. Le `tip` contient le pied et les griffes ;
  son orientation est conservee pendant la resolution IK pour eviter que les pieds basculent avec le tibia.

Dans Animate, selectionner **`animation.abyss_prowler.rig_test`** : le corps descend de 0,5 a 2,5 pixels,
les quatre points d'appui restent fixes et les pattes flechissent. Dupliquer cet essai pour commencer un clip IK.
La petite flexion initiale evite de partir d'une chaine parfaitement tendue.
L'idle conserve sa respiration, avec une legere flexion et les quatre appuis IK fixes ;
`body_motion` est a -0,65 pixel, proche de la nouvelle marche (environ -1,26 pixel).
La marche decontractee `walk` utilise les quatre controles IK : cycle d'environ 1,44 s, appuis a quatre temps,
66 % de contact par patte, levee des pieds et transfert du poids dans `body_motion`.
En jeu, sa phase avance suivant la distance horizontale effectivement parcourue, pas suivant l'ancien
balancement de pattes Minecraft. L'export mesure le recul des pieds pendant l'appui (cles Position Y = 0)
pour deduire la distance par cycle : environ 0,994 bloc (10,5 pixels de recul pendant l'appui).
Le corps est plus haut que dans la traque, et sa hauteur reste proche de l'idle pour limiter
le changement de posture lors du depart et de l'arret.
La vitesse du mob est maintenant calculee pour retrouver la lecture du clip a 100 % : environ
0,692 bloc/s et un cycle en 1,44 s sur terrain plat ordinaire, apres acceleration.
La promenade utilise cette allure lente. L'approche d'une cible utilise maintenant `run`.
`ProwlerGait.java` est genere depuis le clip : retimer l'ensemble des cles et la duree du clip
recalcule aussi cette vitesse au prochain export. L'attribut calibre vaut environ 0,1266 ;
il ne s'agit pas directement d'une vitesse en blocs/s.
La cadence reste liee a la distance reelle sur les autres terrains et pendant les changements de vitesse.
Les bonds et teleportations ne font pas avancer ce cycle de marche.

La course `run` alterne poussees arriere et reprises avant, avec un leger decalage gauche/droite
et deux courtes suspensions visuelles. Les pattes passent loin derriere puis loin devant
(environ 21,6 pixels d'amplitude longitudinale). Le rebond du corps est limite a 1,3 pixel,
pour privilegier l'extension de la foulee. La queue fait balancier avec un retard propage
le long de ses quatre segments ; les oreilles reagissent aux reprises d'appui.
Les poles IK sont releves dans ce clip pour rester hors de l'arc de retour des pattes.
Elle ne reactive pas le bond offensif de l'IA.
Ses appuis correspondent a environ 2,083 blocs par cycle, soit 4,167 blocs/s a 100 %.
Le cycle passe de 0,7 a 0,5 s pour accelerer de 40 % sans modifier les poses ni les enjambees.
Sauvegarde avant acceleration : `backups/abyss_prowler_run_before_speedup.bbmodel`.
L'export calcule `RUN_NAVIGATION_MULTIPLIER` (environ 2,454) pour la poursuite ; la promenade
conserve son multiplicateur 1. Le changement de cadence suit la distance reelle, avec une phase
commune et un melange marche/course en fonction de la vitesse lissee.
Le prowler detecte les joueurs visibles jusqu'a 64 blocs et approche en marchant.
Il court a partir de 24 blocs (l'ancienne portee de detection), puis ne repasse a la marche
qu'au-dela de 28 blocs pour eviter les changements d'allure repetes a la limite.
Le prowler s'arrete pendant l'attaque ; la poursuite reprend ensuite a l'allure adaptee a la distance.
Les portees sont definies dans `ProwlerPursuit.java`. Pour tester un changement de FOLLOW_RANGE,
faire apparaitre un nouveau prowler : un ancien mob peut conserver son attribut dans la sauvegarde.
Les clips deja presents, notamment les retouches de machoire et d'oreilles, sont conserves.
Sauvegarde avant course : `backups/abyss_prowler_before_run.bbmodel`.
Sauvegarde avant accentuation du rebond : `backups/abyss_prowler_run_before_bounce.bbmodel`.
Apercu comparatif : `build/animation-review/abyss_prowler_run_bounce.gif`.
Sauvegarde avant allongement des foulees : `backups/abyss_prowler_run_before_extension.bbmodel`.
Comparaison de profil : `build/animation-review/abyss_prowler_run_extended.gif`.
`tools/author_prowler_run.py` permet de regenerer cet essai de course ; il remplace les
canaux de course qu'il definit et conserve les autres clips. Sauvegarder ses retouches avant de le relancer.
Apercu : `build/animation-review/abyss_prowler_run.gif`, genere par
`python tools/review_prowler_walk.py --run --output abyss_prowler_run`.
`walk_before_ik` conserve la version precedente pour comparer. L'idle comporte une respiration du torse ;
`crouch` et `leap` conservent leurs poses d'origine ; les retouches de machoire dans `idle`, `walk` et `crouch` sont preservees.
`stalk` conserve exactement l'ancienne marche basse de 1,6 s, aussi sauvegardee avec son rig dans
`backups/abyss_prowler_stalking_walk.bbmodel`. Son declenchement en traque reste a raccorder plus tard.
Pour activer l'IK dans un de ces clips, ajouter au moins une cle Position sur chacun des controles `*_ik`
souhaites. Sans cle sur un controle, sa chaine n'est pas contrainte dans ce clip.
Une cle active l'IK pour tout le clip ; supprimer toutes les cles du controle dans le clip le desactive.

Le lancement IntelliJ convertit automatiquement les contraintes en rotations Java, sur une copie d'export,
a 30 poses par seconde (60 pour `attack` et `run`) et aux temps des cles existantes. Aucun bake destructif n'est necessaire dans Blockbench.
Le solveur suit les etapes FABRIK de Blockbench pour ces chaines a deux segments et les poles.
Utiliser des valeurs numeriques et les interpolations **Linear** ou **Catmull-Rom** pour ce rig ;
les expressions Molang, les rotations globales et les courbes Bezier ne sont pas prises en charge par ce bake.
NumPy est necessaire dans le Python de `generateGuardianModels` (deja disponible sur cet environnement).

### Attaque : morsure et patte

Le clip `attack` commence par une preparation basse, puis redresse le corps de 38 degres avec
deux appuis arriere fixes et les deux pattes avant levees. La gueule s'ouvre largement et les oreilles se plaquent.
Le corps repart vivement vers l'avant ; les pattes se rabattent et la machoire se ferme pour la morsure.
La queue contrebalance le redressement. Les controles reviennent a quatre appuis avant la fin du clip.
Le swing Minecraft declenche une horloge separee qui laisse jouer les 0,9 s du clip, puis rend la main
aux poses de locomotion. Les os concernes sont remplaces progressivement, pour ne pas additionner
l'ouverture d'attaque a celle de la machoire dans `idle` et `walk`.
Le serveur ouvre la fenetre de contact au marqueur de timeline **`impact`** du clip `attack` :
0,60 s (12 ticks) sur la duree actuelle de 0,90 s (18 ticks).
Le marqueur est exporte dans `ProwlerGait.java` ; le deplacer dans Blockbench puis reexporter
permet de regler le timing des degats (resolution serveur : un tick, soit 0,05 s).
La navigation s'arrete pendant l'attaque. Les quatre derniers ticks jusqu'au marqueur ajoutent
une courte avancee au sol (0,23 bloc/tick avant collisions), sans saut. La direction du coup
est verrouillee au debut de cette avancee ; le joueur peut encore esquiver sur le cote.
La fenetre de contact dure trois ticks (0,15 s), du tick 12 au tick 14 actuellement.
Les degats ne sont appliques qu'une fois, a la cible initiale, vivante et visible, dans un
eventail frontal de 120 degres et une portee de 2,1 blocs depuis le centre du mob, plus
le rayon de la cible (0,3 bloc pour un joueur). La hauteur est aussi controlee.
Une cible hors de portee ou cachee pendant toute cette fenetre fait rater le coup ;
aucun impact n'est applique pendant la recuperation.
L'interruption de l'objectif ou la perte de cible annule la frappe en attente.
Apres la recuperation, la poursuite reprend. Le delai vanilla entre attaques est conserve.
Sauvegarde avant raccordement au combat au sol : `backups/abyss_prowler_before_grounded_combat.bbmodel`.
L'ancienne attaque discrete reste dans `attack_soft` et dans `backups/abyss_prowler_before_aggressive_attack.bbmodel`.
Sauvegarde avec les retouches utilisateur avant la premiere attaque : `backups/abyss_prowler_before_bite_swipe.bbmodel`.
Apercu actuel : `build/animation-review/abyss_prowler_aggressive_attack.gif`.

`rig_test` est un essai d'atelier, pas une action jouee automatiquement en jeu. Pour utiliser un essai retravaille,
conserver le suffixe de l'action souhaitee (`idle`, `walk`, `crouch`, `leap` ou `attack`) et eviter les doublons.
Sauvegarde avant rig : `backups/abyss_prowler_before_ik.bbmodel`.
Verification du bake et des quatre appuis : `python tools/test_blockbench_ik.py`.
Verification du delai serveur : `tools/tests/AttackWindupCheck.java` (classe autonome avec `AttackWindup` et `ProwlerGait`).
Comparaison animee avant/apres : `python tools/review_prowler_walk.py`, resultat dans
`build/animation-review/abyss_prowler_walk.gif` (rendu hors jeu, cadence identique pour les deux versions).
Essai d'inversion des pattes arriere : sauvegarde `backups/abyss_prowler_before_rear_flip.bbmodel` ;
comparaison de profil dans `build/animation-review/abyss_prowler_rear_flip.gif`.
Ce changement de poles agit sur les clips utilisant l'IK (`idle`, `walk`, `stalk`, `rig_test`), pas sur les poses FK de `crouch` et `leap`.
Essai de grandes enjambees : sauvegarde `backups/abyss_prowler_before_long_stride.bbmodel` ;
comparaison a vitesse de deplacement identique dans `build/animation-review/abyss_prowler_long_stride.gif`.
Enchainement repos/marche decontractee/repos : `build/animation-review/abyss_prowler_relaxed_flow.gif`,
genere avec `python tools/review_prowler_walk.py --before blockbench/creatures/backups/abyss_prowler_before_relaxed_gait.bbmodel --output abyss_prowler_relaxed_flow --flow`.
La variante avec enjambees augmentees de 10,5 % conserve la vitesse de deplacement en allongeant le cycle.
Sauvegarde precedente : `backups/abyss_prowler_relaxed_before_longer_stride.bbmodel` ;
comparaison a cadence de lecture egale : `build/animation-review/abyss_prowler_relaxed_longer_stride.gif`.

## À savoir

- La note initiale « pas d'animations » ne s'applique plus au bark golem et a l'abyss prowler,
  dont les clips Blockbench sont exportes par `tools/make_guardian.py`.
- Export Java : Blockbench > Fichier > Exporter > « Export Java Entity » (Mojmap 1.17+), sans dépendance ;
  GeckoLib reste possible en convertissant le projet.
- Modèles non encore ouverts dans Blockbench ni vus en jeu.
