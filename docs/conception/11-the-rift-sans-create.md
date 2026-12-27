# The Rift sans Create — plan du changement

[← Sommaire](README.md)

> **État : abandonné, gardé pour mémoire.** Ce mode a été écrit et testé le 22 décembre 2026, puis retiré le même jour à la demande de Luc.
>
> Create, Aeronautics, Sable et Dimensional Sable restent obligatoires. Sont restés dans le mod : l'alliage de faille, l'entrée et la sortie à pied, les recettes propres aux machines. Les deux points « à trancher » le sont : The Rift n'est jamais effacée, et la condition du dragon est gardée. Les failles naturelles sont désactivées par défaut.

22 déc. 2026 · Luc

The Rift devient un mod jouable seul, avec NeoForge pour unique dépendance. Create et Create: Aeronautics deviennent des extensions : s’ils sont installés, ils ajoutent du contenu, et rien de ce qui existe n’est supprimé.

## Un seul mod, trois façons de jouer

Le même fichier s’adapte aux mods présents. Il n’y a donc plus besoin d’une version séparée du mod.

| Mods installés | Ce qu’on a | Comment on entre |
| --- | --- | --- |
| The Rift seul | La dimension complète : biomes, donjons, créatures, machines de faille avec leurs propres recettes | Failles naturelles |
| + Create | En plus : convertisseurs rotation / énergie de faille, recettes de Create lues par les machines de faille, zinc | Failles naturelles |
| + Create, Aeronautics, Sable et Dimensional Sable | En plus : dirigeables, ancres, sauts, naufrage | Naufrage (failles naturelles désactivées par défaut) |

Retirer Create d’un monde existant fait perdre les blocs de navigation de ce monde.

## Ce qui bloque aujourd’hui

Le code Java de la dimension n’utilise déjà pas Create. Ce sont les données et quelques éléments rangés du côté navigation qui en dépendent.

| Élément | Problème sans Create | Solution proposée |
| --- | --- | --- |
| Démarrage | Create, Aeronautics, Sable et Dimensional Sable sont obligatoires | Les rendre optionnels ; la navigation ne se charge que si les quatre sont là |
| Recettes et données de navigation | Elles citent des objets absents | Les ranger dans un pack de données interne, activé avec la navigation |
| Cellule et noyau de faille | Rangés dans la navigation, fabriqués seulement avec Create, alors que la balise de retour demande 8 cellules | Les passer dans la dimension, avec une recette à l’atelier de faille |
| Déco (verre, lampe, lanterne, laiton) | Recettes au laiton de Create | Recettes à l’alliage de faille, laiton toujours accepté |
| Butin de l’entrepôt | Contient de l’alliage d’andésite et des pépites de Create | Alliage de faille à la place |
| Île de crash | Des caisses de Create sont posées dans la colonie | Deux caisses à nous |
| Minerai de zinc | Donne le zinc brut de Create, inutile seul | Généré seulement avec Create, sinon remplacé par du fer |
| Failles visibles | Leur code utilise Sable, et leur lueur utilise Veil | Une faille propre à la dimension, sans ces mods |
| Journaux des naufragés | Ils parlent de dirigeables, d’ancres et de rotation | Textes réécrits pour convenir à tous les joueurs ; les épaves restent en décor |

## Ce qu’il faut ajouter

### Matières et recettes

- **Alliage de faille** (lingot, pépite, plaque) : fer, cuivre et poussière de faille. Il remplace le laiton et l’alliage d’andésite dans toutes nos recettes.
- **Recettes propres aux machines** : broyage, pressage, mélange et atelier. Avec Create, les machines lisent aussi les siennes, comme prévu.
- **Première énergie sans Create** : le condensateur en panne de la colonie se répare avec du fer, du cuivre et du cristal trouvés sur l’île.

### Entrer et sortir à pied

- **Faille naturelle** : elle s’ouvre rarement, prévient par le son et la lumière, puis aspire le joueur. Le vortex actuel sert de transition. Elle apparaît après la mort du dragon, avec un réglage pour s’en passer (ta décision du 20 décembre).
- **Arrivée** : sur l’aire de l’île de crash, sans dégâts, avec la balise de détresse.
- **Balise de détresse** : elle rouvre une faille là où le joueur a été aspiré, pour que ses amis le rejoignent.
- **Balise de retour** : elle ramène le joueur là où il est entré, ou à son lit.
- **Ancre de The Rift** : un portail à construire, pour revenir quand on veut.
- **Protecteur de faille** : il empêche les failles naturelles de s’ouvrir autour d’une base.

### Guider le joueur

- **Carnet du naufragé** : un livre du mod qui explique les machines et le parcours, car les scènes Ponder ne sont disponibles qu’avec Create.
- **Config de la dimension** : fréquence des failles, condition du dragon, distance minimale du point d’apparition.

## Étapes

Les trois premières passent avant la suite du jalon 6. Les machines, les créatures et les donjons se feront ensuite sur cette base.

| Étape | Contenu | Vérification |
| --- | --- | --- |
| 1. Démarrer seul | Dépendances optionnelles, données séparées, zinc, caisses, butin, recettes de déco | Serveur lancé avec The Rift seul, puis avec Create, puis avec tout : aucune erreur |
| 2. Matières | Alliage de faille, cellule et noyau dans la dimension, journaux réécrits | Serveur : toutes les recettes fabricables dans les trois cas |
| 3. Entrer et sortir | Faille naturelle, vortex, balises, retour au point d’entrée | En jeu : aller-retour complet en survie, sans Create |
| 4. Machines (6c et 6d) | Énergie, machines, recettes propres et lecture de celles de Create | En jeu : même parcours avec et sans Create |
| 5. Suite du jalon 6 | Créatures, donjons, ancre et protecteur, carnet | Comme prévu dans le [plan de conception](01-plan-de-conception.md) |

Le naufrage (6b) ne concerne plus que la version avec dirigeables. Il peut se faire avant ou après l’étape 4.

## À trancher par Luc

1. **Remise à zéro de la dimension.** Le plan actuel efface The Rift si un équipage la quitte sans la finir. Avec des failles naturelles, cela détruirait les bases des autres joueurs. Proposition : ne plus jamais l’effacer. Un nouveau naufrage serait possible dès que l’équipage est parti.
2. **Dragon de l’End.** Proposition : garder la condition, comme décidé. L’enlever rendrait la dimension accessible plus tôt, mais ses récompenses arriveraient avant la fin du jeu.
