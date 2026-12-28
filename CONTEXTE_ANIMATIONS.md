# Reprendre le travail sur les animations de The Rift

## Workflow actuel

Une conversation par mob. Utiliser `blockbench/creatures/<mob>.bbmodel` comme source,
faire une sauvegarde dans `backups/` avant modification et préserver les autres clips.
Le profil **The Rift - Client (Gradle)** lance `generateGuardianModels` puis
`runClient`. Le premier déclenche aussi `generateBlockbenchCreatures`.
Le profil **Client** seul ne garantit pas l'export. Commande équivalente
`./gradlew.bat generateGuardianModels runClient`.
Les contrôleurs Java gardent certains états spécifiques. Vérifier le raccordement
du clip demandé dans `CreatureAnimations.java` avant de conclure.

## Cloud Bird terminé

L'utilisateur a validé cette étape. Idle de respiration avec twitchs d'ailes décalés,
vol réduit de 1 285 à 55 clés, marche conservée. Les pieds ont une épaisseur de
0,1 voxel dans le modèle source. L'export et la compilation ont été vérifiés.

Minecraft 1.21.1, NeoForge 21.1.247, Java 21. Échanges en français. Le collègue gère le gros du backend. Ici, privilégier les retouches visuelles et les ajustements de gameplay demandés. Ne pas commiter ni pousser sans demande.

## Méthode de travail

- Une conversation par mob. Lire uniquement les pistes et les méthodes utiles. Interroger le JSON en Python sans afficher tout le modèle ou le Java généré.
- Le fichier source est dans `blockbench/creatures/<mob>.bbmodel`. Sauvegarder la dernière version dans `blockbench/creatures/backups/` avant une retouche. Préserver les modifications manuelles, notamment la mâchoire, les oreilles et les clips archivés.
- Pour changer la cadence, recalculer les temps des clés et des marqueurs du clip concerné. Le script `tools/author_prowler_run.py` réécrit la chorégraphie de course. Éviter de le relancer pour un simple changement de vitesse.
- Le profil IntelliJ **The Rift - Client (Gradle)** exécute `generateGuardianModels` puis `runClient`. Le joueur teste directement en jeu. Privilégier les vérifications ciblées et réserver les GIF et builds complets aux besoins réels.
- `tools/make_guardian.py` exporte les modèles et les animations. `tools/blockbench_ik.py` résout les chaînes IK sur une copie. Ne pas modifier directement les fichiers générés `GuardianModels.java` et `ProwlerGait.java`. Pour le bark_golem, le spawn en jeu utilise le clip spawn4.
- Tests avec Python et NumPy via `python -B tools/test_blockbench_ik.py`. Sur ce poste, si python est indisponible, utiliser `C:/Users/thiba/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe`. Contrôles Java autonomes dans `tools/tests/`.

## Abyss Prowler au moment de la passation

- `abyss_prowler.bbmodel` contient quatre contrôleurs de pattes sous rig_root. Animer body_motion pour déplacer le corps indépendamment des appuis. La course alterne extension et repli avec queue en balancier et oreilles réactives. Le bond offensif est désactivé. Conserver leap, stalk et attack_soft.
- Le code se trouve sous `src/main/java/fr/luc/therift/dimension/`. Voir `client/CreatureAnimations.java` pour le mélange selon la vitesse réelle et `entity/AbyssProwler.java` pour la poursuite et la frappe.
- Détection nominale à 64 blocs, marche à 0,69 bloc/s, course à 24 blocs, retour à la marche au-delà de 28. Dernier essai de course à 5,21 blocs/s sur terrain plat, cycle de 0,4 s.
- Attaque de 0,5 s. Le marqueur impact ouvre la fenêtre aux ticks 7 à 9. Un seul coup frontal avec ligne de vue et courte avancée au sol. Portée de 2,7 blocs plus le rayon de la cible, soit 3 blocs entre centres pour un joueur. Résistance au recul de 0,35. Le délai vanilla entre deux attaques reste de 20 ticks.
- Dernier réglage exporté. Les 15 tests Python et les contrôles Java de poursuite, de portée et de frappe ont réussi. Build Gradle complet et essai en jeu encore à confirmer pour ce réglage. Tester sur un nouveau prowler si les attributs ont changé. Vérifier la poursuite à pied, la riposte face aux coups répétés et l'esquive latérale.
- Sauvegarde précédente dans `backups/abyss_prowler_before_combat_speed_balance.bbmodel` sous le dossier des créatures. Certaines valeurs de `blockbench/creatures/LISEZMOI.md` correspondent aux essais antérieurs. Consulter le modèle et les constantes générées pour les valeurs courantes.
