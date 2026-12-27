# Donjon de la forêt pétrifiée : plan d’évolution

[← Sommaire](README.md)

> **État : historique.** Plan validé par Luc le 24 décembre 2026 et codé, puis encore modifié.
>
> Ont changé depuis : les seuils des énigmes (75 % et 50 %), leur durée (45 secondes au plus), les réglages du combat, l'énigme du temple. Les pages de carnet et tous les textes d'indice ont été retirés. Une salle d'apprentissage par quartier, un deuxième Gardien et une bibliothèque ont été ajoutés. L'état actuel est dans la [soluce](06-donjon-foret-soluce.md).

24 déc. 2026 · Luc

Le donjon garde sa taille, son parcours et ses quatre quartiers. Ce plan refait la lumière, l’accès à l’arène, le combat, la caverne et les 20 modèles de salle. Plan validé par Luc le 24 décembre 2026, codé et vérifié au serveur ; reste à le voir en jeu.

## Trois choix de Luc

1. **Create dans l’entrée du boss.** De vrais engrenages de Create tournent sur les murs, et la porte est animée par le mod : la dimension reste utilisable sans Sable ni Aeronautics. Une porte entièrement en contraption de Create serait plus fragile (chargement des tronçons, pièces volables).
2. **Le Gardien pendant l’énigme.** Il reste enraciné au centre et continue d’invoquer ses racines dans l’arène, en plus des mini golems.
3. **Joueurs en retard.** L’arène se verrouille 20 secondes après le réveil, avec un message qui prévient. Ensuite, personne n’entre ni ne sort.

## Lumière

Tu as raison : le centre de l’arène est dans le noir complet. J’ai calculé la lumière des blocs au sol dans le donjon de ta sauvegarde (0 = noir, 15 = maximum).

| Lieu | Aujourd’hui, en moyenne | Visé |
| --- | --- | --- |
| Arène, centre et milieu | 0 | 9 ou plus |
| Arène, bord | 3,5 | 8 ou plus |
| Vestibule entre l’escalier et l’arène | 0,8 | 8 ou plus |
| Escalier du boss | 8,1 | 9 ou plus |
| Grande caverne | 2,7 | 7 sur les routes, 4 ailleurs |
| Salles secondaires | 4,3 à 6,6 | 7 ou plus, sans coin noir |

- **Arène** : une couronne de cristaux suspendue au plafond, deux cercles lumineux dans le sol, des braseros au pied des piliers. La couronne reste faible pendant le sommeil du Gardien et s’allume à son réveil.
- **Escalier et vestibule** : lumières au ras des marches et braseros. Ils s’allument un à un quand on descend.
- **Salles** : chaque salle a sa propre source (cristaux, champignons, bougies, forge) au lieu des mêmes lampes murales partout.

## Combat du Gardien

Le combat est trop long et trop punitif, même avec tout l’équipement d’écorce. L’épée n’enlève que 0,5 PV hors des ouvertures, contre 6,8 sur le cœur. Il faut donc quatre à cinq ouvertures parfaites avant la dernière phase.

### Réglages proposés

Dégâts reçus en difficulté normale (celle de ta sauvegarde), avec l’armure d’écorce complète, sur tes 20 PV :

| Réglage | Aujourd’hui | Proposé |
| --- | --- | --- |
| Coup de poing | 3,8 | 2,4 |
| Balayage | 3,0 | 1,9 |
| Charge | 4,3 | 2,6 |
| Racine | 2,2 | 1,4 |
| Épée d’écorce sur l’écorce | 0,5 | 1,75 |
| Épée d’écorce sur le cœur | 6,8 | 7 |
| Cœur ouvert quand il s’épuise (avant : trois attaques ; maintenant : deux attaques ou 12 s) | 5 s | 7 s |
| Cœur ouvert après un pilier brisé | 3 s | 5 s |

Ses 250 PV et les 50 % en plus par joueur supplémentaire ne changent pas. Les annonces des attaques deviennent plus visibles : la zone touchée s’éclaire au sol avant le coup.

### Phase immortelle et énigme

Elle arrive deux fois, à 70 % et à 40 % de vie.

1. Le Gardien plante ses racines au centre et devient invulnérable. Une coque de cristal couvre son cœur.
2. Une salle s’ouvre sur le côté de l’arène, signalée par un rayon de lumière. Elle est tirée au sort parmi trois, jamais deux fois la même.
3. Des mini golems sortent du sol toutes les 8 s, jusqu’à la résolution.
4. L’énigme résolue renvoie l’énergie dans les racines : le Gardien perd 15 % de sa vie et reste sonné 6 s, cœur ouvert. Les golems s’effondrent et la salle se referme quand elle est vide.

Les trois énigmes sont pensées pour 20 à 40 s, en solo comme à plusieurs :

| Salle | Ce qu’il faut faire |
| --- | --- |
| Les racines qui chantent | Quatre cristaux s’allument dans un ordre. Les toucher dans le même ordre. |
| Le conduit brisé | Tourner cinq morceaux de conduit pour relier la source à la racine. |
| Les trois stèles | Faire tourner trois stèles jusqu’aux symboles montrés sur la fresque du fond. |

Après 45 s sans réussite, un indice lumineux montre la prochaine étape : on ne peut pas rester coincé.

```mermaid
flowchart TB
  T["Temple, grande porte"] --> P["Puits : deux spirales, racine au centre, engrenages aux murs"]
  P --> S["Seuil : allée de statues"]
  S -->|porte verrouillée pendant le combat| A["Arène : Gardien enraciné, douze piliers"]
  A --- R["Racines qui chantent"]
  A --- C["Conduit brisé"]
  A --- E["Trois stèles"]
```
*Vue sans échelle, refaite à partir de la légende de la page d'origine. Une seule des trois salles s'ouvre à chaque phase immortelle.*


### Mini golem, nouvelle créature

Un petit tas d’écorce et de cristal d’environ 1,2 bloc : 12 PV, soit deux coups d’épée d’écorce, et 3 points de dégâts avant armure. Trois au plus en solo, un de plus par joueur, six au maximum. Il ne lâche pas d’objets.

### Arène verrouillée

- La porte se ferme par des racines au réveil du Gardien, au bout de 20 s, avec un message qui prévient.
- Aucune fuite : perles, fruits de chorus, grappin et balises de détresse sont sans effet à travers le verrou.
- Elle se rouvre à la victoire, ou 30 s après la mort ou le départ du dernier joueur, avec le combat remis à zéro.
- Un joueur qui se déconnecte pendant le combat revient devant la porte.

### Yeux fermés

Le Gardien dormira les yeux fermés et les ouvrira pendant son réveil. La demande est déjà partie au fil des créatures.

## Escalier et entrée de l’arène

L’escalier droit et le vestibule vide laissent la place à une descente en trois temps, le « puits du Gardien ».

1. **Le balcon.** Derrière la grande porte, on débouche au-dessus d’un puits rond d’environ 20 blocs de large et 20 de profondeur. Une racine colossale, veinée de cristal, le traverse de haut en bas.
2. **La descente.** Deux escaliers en spirale s’enroulent autour de la racine. Sur les murs, quatre grands engrenages de Create se mettent à tourner dès que le mécanisme du temple reçoit son énergie, et les braseros s’allument au passage.
3. **Le seuil.** En bas, une allée bordée de statues mène à une porte haute de 9 blocs, sculptée au visage du Gardien, les yeux fermés. Ses yeux s’allument à l’approche et les racines s’écartent.

Les engrenages seront incassables comme les murs tant que le boss vit. Ils passent par la partie du code réservée à Create, pour que la future version « dimension seule » reste possible avec des roues de pierre à leur place.

## Grande caverne

Sa forme et ses dimensions te plaisent : elles ne bougent pas. J’y ajoute des lieux à découvrir et des habitants.

**Décors**

- une cascade qui tombe de la voûte et alimente la rivière ;
- un gardien colossal effondré, à demi enterré, qu’on peut traverser ;
- un petit village en ruine sur la rive, avec un quai et des barques échouées ;
- un bosquet de champignons géants et des racines lumineuses qui pendent de la voûte ;
- une tour de guet brisée, d’où l’on voit les quatre entrées ;
- des sols plus variés : dalles soulevées, flaques, ossements, mousse près de l’eau.

**Créatures**

- 8 générateurs au lieu de 3, chacun lié à un lieu (larves dans les racines, sentinelles dans le village, ronces au bosquet) ;
- une douzaine de créatures déjà présentes à l’arrivée, dont des sentinelles immobiles parmi les arbres morts ;
- des lucioles de faille, paisibles, au-dessus de l’eau.

Le nombre de créatures restera plafonné pour garder un jeu fluide.

## Salles secondaires

Le défaut vient de la base : toutes les salles sont la même boîte rectangulaire à plafond plat, puis meublée. Je refais donc d’abord les formes, puis les décors.

**Formes** : salle ronde, octogone, nef à bas-côtés, salle à mezzanine, salle en contrebas, salle à demi effondrée. Voûtes, niches et piliers engagés remplacent les murs lisses. Les couloirs reçoivent aussi des arches, des alcôves et des éboulis.

**Décors** : une scène centrale par salle, qui raconte quelque chose.

| Quartier | Salles après refonte |
| --- | --- |
| Cryptes | Nef des piliers · tombeau d’un roi sur estrade, tombes en niches · galerie des statues dont une manque · jardin de cristal sous un puits de lumière · ossuaire rond sur deux étages · chapelle avec bancs et autel de cristal |
| Galeries | Salle éventrée par une racine · gouffre à ponts de planches · mine avec rails, wagonnet et étais · camp abandonné · grotte aux champignons · nœud de racines à escalader |
| Archives | Bibliothèque à mezzanine et échelles · bassin et ses colonnes noyées · salle des copistes en gradins · labyrinthe de rayonnages |
| Prisons | Cellules sur deux étages autour d’une cour · atelier aux engrenages arrêtés · salle de garde avec râtelier et couchettes · grande forge à soufflet |

La dernière salle de chaque quartier, celle de la pièce du mécanisme, sera la plus grande et la plus reconnaissable, avec sa pièce exposée au centre.

## Indices

Six pages du « Carnet du dernier gardien », posées sur des pupitres : une dans la caverne, une au fond de chaque quartier, une au temple. On les lit sur place ou on les emporte. Des fresques reprennent la même idée en image.

| Où | Ce que la page explique |
| --- | --- |
| Entrée de l’arbre | Quatre quartiers, une pièce du mécanisme au fond de chacun |
| Place de la caverne | Quel passage mène à quel quartier |
| Temple | Poser les quatre pièces, puis fournir 32 UC par les conduits réparés |
| Archives | L’écorce protège le Gardien, le cœur est son point faible, les piliers l’assomment |
| Balcon du puits | Quand il s’enracine, chercher la salle ouverte ; les trois énigmes en images |

En plus, une lampe au-dessus de chaque entrée de quartier change de couleur quand on ouvre le coffre de sa pièce.

## Réplique à la première entrée

La voix du boss final parle une seule fois par joueur, à l’arrivée dans la grande caverne. Elle reprend le système des autres scènes, qui fige le joueur, et ne donne aucun indice (choix de Luc). Texte :

> « Une forêt morte, et un gardien qui dort dessous. Voilà ce qu’il reste d’elle. »
>
> « Ils sont tous descendus ici avant toi. Aucun n’est remonté. »
>
> « Réveille-le donc. Il n’a rien écrasé depuis longtemps. »

## Nuages et amas dans le donjon

La cause est trouvée. Dans ta sauvegarde, il y a plus de 300 blocs de nuage dans la zone des salles et de la caverne. Le donjon est bien posé en dernier dans son morceau de carte. Mais les morceaux voisins, générés après lui, débordent chez lui avec leurs nuages.

Correction : nuages, cristaux flottants, micro-îles, ruines, arbres et minerais ne pourront plus rien poser dans l’emprise du donjon, ni juste autour de l’arbre géant.

## Ordre de travail

1. Demander aux autres fils le mini golem, les sons (énigmes, verrou, puits) et la réplique.
2. Corriger les nuages et la lumière, régler le Gardien. Tu pourras déjà rejouer le combat à ce stade.
3. Construire le puits, le seuil, le verrou et les trois salles d’énigme.
4. Refaire les salles, puis la caverne et les indices.
5. Tout vérifier au serveur : accès à chaque salle, aucune fuite, énigmes, combat seul et à deux, déconnexion.
6. Te le faire valider en jeu, puis passer aux champs de cristaux.

Un donjon déjà généré ne change pas tout seul. La commande /rift dungeon rebuild le refait sur place en une vingtaine de secondes ; elle efface les coffres et les blocs ajoutés dedans. Le puits demande aussi de décaler l’arène de quelques blocs : je vérifierai que l’île reste assez large dessous.
