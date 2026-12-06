# Create: Rift Navigator

Addon pour Create et Create: Aeronautics (Minecraft 1.21.1, NeoForge) : des failles qui font sauter
vos dirigeables vers des ancres dimensionnelles.

Version actuelle : **0.1.0, jalon 1 (prototype de saut), validé en jeu**. Il n'y a encore ni bloc ni objet : seulement
le moteur de saut et des commandes de test pour opérateurs.

## Lancer le jeu de test

Prérequis : **Java 21** installé, par exemple avec `winget install EclipseAdoptium.Temurin.21.JDK`.
Gradle 8.12 ne tourne pas sur Java 25 : le fichier `gradle/gradle-daemon-jvm.properties` lui demande
d'utiliser Java 21 même si une version plus récente est installée par défaut.

Dans ce dossier, sous PowerShell :

```powershell
.\gradlew.bat runClient
```

Le premier lancement télécharge Minecraft, NeoForge et les mods (plusieurs minutes). Le jeu s'ouvre avec
seulement les mods nécessaires : Create, Create: Aeronautics, Sable, Dimensional Sable et Rift Navigator.
Les mondes de test sont dans le dossier `run`.

## Tester le jalon 1 en jeu

Monde **Créatif**, **commandes autorisées**. Après chaque saut, vérifier : aucun bloc perdu, engrenages qui
tournent, joueur toujours assis, bonne position et bonne dimension, pas de chute ni de plantage.

| Étape | Commande | Attendu |
| --- | --- | --- |
| 1. Vaisseau de test | `/execute positioned ~ ~10 ~ run sable spawn schematic riftnavigator_test_ship` | Radeau 9 × 11 qui flotte, engrenages en rotation |
| 2. Secours si 1 échoue | `/execute positioned ~ ~10 ~ run sable spawn platform 8 minecraft:oak_planks` puis poser un siège Create | Plateforme (elle tombe, c'est normal) |
| 3. S'asseoir | clic droit sur un siège | — |
| 4. Même dimension | `/rift warp @n ~ ~ ~500` | Vaisseau et joueur 500 blocs plus loin |
| 5. Nether aller / retour | `/rift warp @n ~ 150 ~ minecraft:the_nether` puis `/rift warp @n ~ 150 ~ minecraft:overworld` | Vaisseau intact dans chaque dimension |
| 6. **Porte du jalon** | `/rift test @n 20 500 minecraft:the_nether` | « Test terminé : 20/20 sauts réussis » |
| 7. Debout sur le pont | refaire l'étape 4 sans être assis | Le joueur suit le vaisseau (la mort viendra au jalon 3) |
| 8. Sauvegarde | quitter puis recharger le monde | Vaisseau toujours présent et intact |

`@n` désigne le vaisseau Sable le plus proche. En cas de problème : capture d'écran, `run\logs\latest.log`,
et le dossier `run\crash-reports` si le jeu plante.

## Compiler le jar

```powershell
.\gradlew.bat build
```

Le jar est dans `build/libs`. Il exige Create, Create: Aeronautics, Sable et Dimensional Sable.

## Licence

MIT
