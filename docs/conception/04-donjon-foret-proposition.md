# Donjon de la forêt pétrifiée (proposition)

[← Sommaire](README.md)

> **État : historique.** Proposition validée par Luc le 24 décembre 2026, codée depuis, puis beaucoup modifiée.
>
> La taille, la caverne, les quatre quartiers, le temple et l'arène sont restés. Ont changé : le mécanisme (plus de pièces, de batteries ni de 32 UC), les phases du combat, la porte de l'arène (elle se ferme) et le butin des coffres. L'état actuel est dans la [soluce](06-donjon-foret-soluce.md).

24 déc. 2026 · Étape 6f, premier donjon. Rien n'est codé : tout peut changer selon ton avis.

**Validée par Luc le 24 décembre 2026.** Le donjon est codé et vérifié au serveur ; il reste à le valider en jeu.

**En bref.** Version 2, beaucoup plus grande : environ **200 × 190 blocs et 75 de profondeur**, contre 80 × 55 dans la première. Un arbre mort colossal sert d’entrée. Ses racines percent la voûte d’une immense caverne, avec sa propre forêt et sa rivière. Quatre quartiers l’entourent sur deux étages ; chacun cache une pièce du mécanisme. Une fois réparé et alimenté, le mécanisme ouvre la grande porte, et un escalier descend à l’arène du Gardien sylvestre.

## Vue d’ensemble

Coupe du donjon avec les textures du mod : plafonds, roche et murs de devant sont retirés pour voir l’intérieur. En jeu, tout est enterré sauf l’arbre.

![Coupe du grand donjon de la forêt pétrifiée, lieux numérotés de 1 à 9](images/donjon-foret/1-coupe.jpg)

1. **L’arbre-monde mort.** Environ 45 blocs de haut, visible de très loin sur l’île. On entre entre ses racines.
2. **La grande caverne.** Environ 90 × 90 blocs et 30 de haut. C’est le cœur du donjon : on y revient entre chaque quartier.
3. **Les cryptes** (5 salles) : tombes, statues, jardin de cristal. Ronces cachées et sentinelles.
4. **Les galeries effondrées** (5 salles) : éboulis à escalader, puits à traverser. Larves en groupe.
5. **Les archives noyées** (3 salles) : rayonnages en os et bassin d’eau de faille.
6. **Les prisons et l’atelier** (3 salles) : cellules, vieilles machines abandonnées.
7. **Le temple du mécanisme.** Pas d’ennemis : on y installe son matériel, et on peut y poser un lit pour réapparaître sur place.
8. **La grande porte.** Scellée tant que le mécanisme n’est pas alimenté.
9. **L’arène.** Tout au fond, 58 blocs de large.

### La grande caverne

![Grande caverne : racines géantes, forêt souterraine, rivière et ponts](images/donjon-foret/2-caverne.jpg)

- On descend par un escalier enroulé autour de la racine principale.
- La rivière d’eau de faille la coupe en deux ; deux ponts la traversent.
- Des routes pavées mènent aux quartiers. La place aux colonnes marque le grand escalier vers le temple.
- La hauteur laisse de la place pour le grappin et le planeur.

### Pour que deux donjons ne se ressemblent pas

- Un donjon par île géante de forêt pétrifiée, à une place tirée de la graine du monde.
- L’arbre, la caverne, le temple et l’arène sont toujours là. Les quatre quartiers changent de côté, et leurs 16 salles sont tirées parmi une vingtaine de modèles.
- L’île sera épaissie sous le donjon, car sa roche n’est pas assez profonde partout.

### Règles

- Les blocs du donjon sont incassables tant que le Gardien est vivant, explosions comprises. Tu peux poser tes propres blocs et les reprendre.
- Un générateur de créatures s’arrête pour de bon quand on le casse : c’est la seule exception.
- Après la victoire, tout devient cassable et le donjon reste vide. Pour refaire le boss, on cherche un autre donjon.

## Le mécanisme

![Temple du mécanisme : batteries, conduits, mécanisme et grande porte](images/donjon-foret/3-temple.jpg)

- **A. Les batteries** que tu apportes, avec des cellules chargées. Une seule suffit.
- **B. Les conduits.** Deux anciennes lignes mènent au mécanisme, mais il manque des morceaux : tu en répares au moins une.
- **C. Le mécanisme.** Clic droit avec les **quatre pièces**, une par quartier, pour le réparer. Il demande ensuite **32 UC**, soit quatre cellules pleines, environ 1 min 20 avec une ligne de conduits de niveau 1.
- **D. La grande porte** s’ouvre une fois le plein fait, et reste ouverte.

Tout est faisable avec ce qu’on trouve au village : aucun plan de boss n’est nécessaire.

## Le combat contre le Gardien sylvestre

Combat validé par Luc le 24 décembre 2026. Seuls l’arène et le Gardien ont grandi avec le donjon.

![Arène du Gardien sylvestre, avec trois joueurs pour l'échelle](images/donjon-foret/4-arene.jpg)

- **A. Le Gardien.** Environ 9 blocs de haut avec sa couronne, lent mais très costaud. Son écorce arrête presque tous les coups ; son **cœur de cristal** est son point faible.
- **B. Les racines** qu’il fait sortir du sol.
- **C. Les piliers**, pour se mettre à l’abri. Il peut les casser.
- **D. L’entrée.** Elle reste ouverte : on peut fuir ou revenir après une mort.

| Phase | Vie du Gardien | Ce qu’il fait |
| --- | --- | --- |
| 1. Le réveil | 100 à 60 % | Grand coup de poing au sol, qui repousse. Balayage du bras. Après trois attaques, il s’essouffle et son cœur s’ouvre 5 secondes. |
| 2. Les racines | 60 à 25 % | Des lignes de racines courent au sol vers les joueurs et immobilisent. Il appelle des larves d’écorce. |
| 3. La colère | moins de 25 % | Il charge et brise les piliers. Des blocs tombent du plafond, leur ombre prévient avant. Son cœur reste ouvert. |

- **Vie :** 250 points, plus la moitié par joueur supplémentaire.
- **Chaque attaque se voit venir :** geste, son et marque au sol environ une seconde avant.
- **Si tout le monde meurt ou s’en va** pendant 30 secondes, il retrouve toute sa vie.
- **Musique :** « Juggernaut » de Scott Buckley, déjà prévue pour les boss.

## Le butin

| Où | Quoi |
| --- | --- |
| Coffres des salles | Écorce pétrifiée, cristaux, lingots d’alliage de faille, nourriture, parfois une cellule pleine |
| Dernière salle de chaque quartier | Une pièce du mécanisme, à coup sûr |
| Le Gardien | Un fragment de la forêt et le plan du broyeur, à coup sûr |

À sa mort, la Créature de la faille parle à chaque joueur présent : la scène est déjà écrite.

## Ce que j’aimerais savoir

1. Cette taille correspond-elle à ce que tu imaginais, ou faut-il encore plus grand ?
2. La grande caverne au centre, avec quatre quartiers autour, te plaît-elle ?
