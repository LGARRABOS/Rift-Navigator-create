# Conception de The Rift

Tous les plans du mod, avec leurs images : ce qui est fait, ce qui est prévu et ce qui a été abandonné. Copie du 27 décembre 2026.

**Attention, ces pages dévoilent tout**, y compris la solution du premier donjon.

Pour le détail technique (architecture, versions, pièges, tests), lire [CLAUDE.md](../../CLAUDE.md) à la racine. Chaque page commence par un encadré qui dit si elle est encore à jour.

## Sommaire

| Page | Sujet | État |
| --- | --- | --- |
| [01](01-plan-de-conception.md) | **Plan de conception** : navigation, jalons 1 à 6, dimension | Référence |
| [02](02-plan-sonore.md) | Plan sonore : sons, musiques, technique | En partie fait |
| [03](03-planches-sonores.md) | Tous les sons du mod, un par un | Dans le mod |
| [04](04-donjon-foret-proposition.md) | Donjon de la forêt : proposition d'origine | Historique |
| [05](05-donjon-foret-evolution.md) | Donjon de la forêt : plan d'évolution | Historique |
| [06](06-donjon-foret-soluce.md) | Donjon de la forêt : parcours, combats, énigmes, butin | À jour |
| [07](07-donjon-foret-gestes-gardiens.md) | Les deux Gardiens en mouvement | Dans le mod |
| [08](08-donjon-recifs.md) | Donjon des récifs et ses deux boss | Validé, pas codé, en pause |
| [09](09-biome-recifs-fond-marin.md) | Récifs refaits en ancien fond marin | Codé, avis de Luc en jeu attendu |
| [10](10-biomes-fermes.md) | Fermer les biomes pas encore débloqués | Codé, à voir en jeu |
| [11](11-the-rift-sans-create.md) | The Rift sans Create | Abandonné |

## Où en est le mod

Les jalons 1 à 5 (sauts, ancres, énergie, failles, passagers, recettes, compatibilités) sont terminés et validés en jeu. Version 0.5.0-beta, rien n'est publié.

Le jalon 6, la dimension The Rift, est en cours :

| Étape | Contenu | État |
| --- | --- | --- |
| 6a | Dimension, biomes, îles, ciel, île de crash, village | En place. Ciel, brouillard et gravité validés ; île de crash et village à valider en jeu |
| 6b | Naufrage, balise de détresse, expédition | Validée |
| 6c | Énergie du Rift Create | Validée |
| 6d | Machines du Rift Create | Validée |
| 6e | Ressources, créatures paisibles, planeur, grappin | Validée |
| 6f | Donjons, boss, créatures hostiles, épaves | En cours : le donjon de la forêt est codé, à valider en jeu |
| 6g | Balise de retour, libération du vaisseau | Commencée : le retour à pied existe, mais la balise ne se fabrique pas encore en survie |
| 6h | Protecteur de faille, ancre de The Rift | Pas commencée |
| 6i | Ponder, JEI, traductions, progrès | JEI et Jade faits pour les machines, le reste à faire |
| 6j | Revoir toute la progression et la répartition des plans de machines | Tout à la fin, avec Luc |

### Ce qui reste à faire

- **Temple de l’île de départ** : version 2 (intérieur refait, énigme de la flamme, chemin déplacé) codée et testée au serveur, à valider en jeu (forge du village, planeur et grappin).
- **Donjons** : récifs (conçu), champs de cristaux et abîme (à concevoir), dans cet ordre de jeu, avec leurs boss : l'Ermite des lagons, la Reine des éclats et la Créature de la faille.
- **Textures** des blocs de donjon des cristaux et de l'abîme, à refaire dans le style de la forêt.
- **Épaves** de vaisseaux à explorer.
- **Retrouver le vol** dans The Rift grâce à un objet du boss final.
- **Portes de faille** : les blocs existent, pas la réparation ni le voyage.
- **Sons** : ambiances des biomes, tempêtes, machines, créatures hostiles, musiques manquantes.
- **Étapes 6g à 6j**, puis la page CurseForge.
- **Plus tard** : de vrais portails transparents.

### Terminé, mais pas encore sur GitHub

Au 27 décembre 2026, ces changements existent seulement sur le PC de Luc. Mieux vaut lui en parler avant de toucher aux mêmes fichiers :

- village en hauteur dans un dirigeable presque entier (tour, quatre étages de terrasses, ferme en gradins dans le nez, ruelles), raccords au terrain, atelier dans la queue, ruisseau de l'île (`tools/village`, `tools/make_island.js`, tuiles `crash_island`) ;
- écran titre à nous, un dirigeable qui entre dans une grande faille (`dimension/client/menu`, `textures/gui/title`), à voir en jeu : [image](../captures/menu_titre.png) ;
- briques à motif du donjon de la forêt (`dimension/dungeon`, `tools/make_dungeons.py`) ;
- arches de pierre variées dans cinq biomes (`StoneArchFeature`, `tools/make_rift_world.py`).

## Règles du projet

- Les décisions de gameplay reviennent à Luc. Une nouveauté importante passe par une proposition illustrée avant le code.
- Chaque mécanique d'un boss principal est présentée avant, en plus simple, dans le donjon. Celles des boss améliorés se découvrent en combat.
- Aucun texte d'aide à l'écran pendant un combat ou une énigme.
- La partie `dimension` n'importe jamais `navigation`, Create, Sable, Simulated ni Aeronautics.
- Ne pas copier de code d'AeroPortals ni de Sable, ni de textures de Create.
- Beaucoup de ressources sont générées par les scripts de `tools/` : modifier le script, pas le JSON.
- Publication prévue seulement sur CurseForge.

## Lancer et tester

Il faut Java 21. Sous Windows, à la racine du dépôt :

```powershell
.\gradlew.bat runClient
```

```powershell
.\gradlew.bat build
```

Le jar est créé dans `build/libs`. Les protocoles de test sont dans [tests-en-jeu.md](../tests-en-jeu.md) et les commandes utiles (`/rift visit`, `/rift dungeon`, `/rift blocks`…) dans [CLAUDE.md](../../CLAUDE.md).
