# Create: Rift Navigator — contexte du projet

Addon Create / Create: Aeronautics. Un **générateur de faille** posé sur un dirigeable ouvre un portail
vers des **ancres dimensionnelles** posées au sol ; le vaisseau traverse et ressort au-dessus de l'ancre.

- Auteur : Luc. Échanges en **français**. Ne jamais commiter ni pousser sans que Luc le demande.
- Plan de conception complet (source de vérité pour le gameplay) :
  https://claude.ai/artifact/4iLTaCE2R3Uo87UTFaP2cA

## Cible technique

| Élément | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 (minimum exigé par Aeronautics 1.3.3) |
| Java | 21 |
| Gradle | 8.12, plugin ModDevGradle 2.0.140, mappings Parchment 2024.11.17 |
| Create | 6.0.10-281 (maven.createmod.net) |
| Create: Aeronautics | 1.3.3 (Modrinth `demX2roU`, jar « bundled » = Aeronautics + Simulated + Offroad) |
| Sable | 2.0.6 (maven.ryanhcode.dev), modId `sable` |
| Dimensional Sable | 1.1.0 (Modrinth `qU6WVBqC`), **modId `dimensional_sable`** |

- modId : `riftnavigator`, package : `fr.luc.riftnavigator`, licence MIT.
- Ne pas copier de code d'AeroPortals ni de Sable (licences PolyForm). Dimensional Sable est MIT.

## Architecture (voir le plan)

- `warp/ShipWarpService` : **seul** point de contact avec Sable. Implémentation `SableShipWarpService` :
  - même dimension → `SubLevelPhysicsSystem.get(level).getPipeline().teleport(...)` sur tout le groupe
    (`SubLevelWarper.getSubLevelGroup`). Entités autour du vaisseau : on **ignore** celles du plot
    (`Sable.HELPER.isInPlotGrid` : sièges, contraptions, elles suivent déjà ; les déplacer déconnecte le client
    avec « Cannot drop chunks in plot ») et les montures portant un joueur. Les autres (joueur debout) sont
    replacées **2 ticks après** le saut, à la même position dans le repère du vaisseau (`DeferredRiderMoves`) :
    les déplacer tout de suite les fait arriver à côté du vaisseau, ne pas les déplacer les laisse sur place ;
  - autre dimension → `SubLevelWarper.warpConnectedSubLevels` (Dimensional Sable ; **ne gère pas** la même
    dimension, il renvoie 0). Après un saut inter-dimensions l'objet `ServerSubLevel` change : le retrouver
    par UUID via `SubLevelContainer.getContainer(level).getSubLevel(uuid)`.
- `command/` : commandes de test `/rift warp` et `/rift test` (jalon 1).
- Packages prévus : `content`, `anchor`, `kinetics`, `jump`, `network`, `client`, `compat`, `data`.

## Jalons

1. ✅ Prototype de saut, **terminé** (6 décembre 2026). Porte serveur : 20/20 sauts Overworld ↔ Nether, 7 ms en
   moyenne. Validé en jeu par Luc avec le protocole du README : assis, debout sur le pont, Nether aller-retour,
   20/20 sauts, sauvegarde. Deux bugs trouvés en jeu et corrigés (siège du plot déplacé, joueur debout laissé
   derrière ; voir Architecture).
   Vaisseau de test : `src/main/resources/data/sable/schematics/riftnavigator_test_ship.nbt` (9 x 11, levitite,
   2 sieges, moteur creatif + 2 engrenages), genere par `tools/make_test_ship.py`, a faire apparaitre avec
   `/execute positioned ~ ~10 ~ run sable spawn schematic riftnavigator_test_ship`. Fonctionne en jeu.
   **A retirer du jar avant toute publication.**
2. **Prochain.** Découpage proposé : (a) réseau d'ancres (AnchorRegistry, ancres T1/T2, clé, générateur,
   émetteur, saut vers une ancre) ; (b) coût (minerai, cellules, UC) ; (c) rotation et volant d'inertie.
   Ancres T1/T2, générateur, émetteur, clés, scan, radar, minerai de l'End, cellules, volant d'inertie.
3. Failles visibles (entités), passagers (mort si non assis dans un siège Create), dimensions, sauvegardes.
4. Recettes, chargeur de cellules, cellules renforcées, ancre de vaisseau-mère, textures, Ponder, traductions.
5. Compat CC: Tweaked, Jade, JEI, Display Link, protections de zones ; publication.

## Compiler / tester

- Windows (Luc) : le Java par défaut de Luc est Java 25 (incompatible avec Gradle 8.12) ; Java 21 est imposé
  par `gradle/gradle-daemon-jvm.properties`. Commandes : `gradlew.bat runClient` (client de test) ou `gradlew.bat build` (jar dans `build/libs`).
- VM Linux de Claude : le dossier connecté interdit les suppressions, donc compiler une **copie** hors du
  dossier (`$HOME/work/rift`), avec `-Prift.fastBuild` (pas de décompilation, VM à 3 Go) et
  `-Dorg.gradle.jvmargs=-Xmx600m`. Les tâches de fond meurent à la fin de chaque appel : tout lancer au
  premier plan, moins de 3 minutes. Serveur de test : RCON sur 25575 (mot de passe `test`), forceload des
  chunks utilisés, puis `sable spawn platform 8 minecraft:oak_planks` et `rift test @n 20 500 minecraft:the_nether`.
