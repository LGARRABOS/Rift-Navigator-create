# The Rift — biomes fermés (proposition)

[← Sommaire](README.md)

> **État : piste choisie, rien n'est codé, feu vert de Luc attendu.**
>
> Luc a choisi « le regard » le 27 décembre 2026. Les durées, les distances et les règles à plusieurs sont proposées, pas encore confirmées.

27 déc. 2026 · Luc

## Le choix de Luc : le regard

Pas de mur. La créature de la faille garde les morceaux de mondes qu’elle a volés : son œil veille au-dessus de chaque biome encore fermé. Le défaut de cette piste était qu’on ne voyait pas la limite. L’œil la montre maintenant de loin, avant même qu’on s’approche.

### 1. De loin, l’œil dort

Un œil immense et fermé flotte au-dessus de l’île. On comprend que ce biome est gardé. Un joueur qui l’a débloqué ne voit pas d’œil.

![Un œil géant fermé, fondu dans le ciel, au-dessus de la forêt pétrifiée](images/biomes-fermes/1-oeil-ferme.jpg)

### 2. On approche, il s’ouvre

À une soixantaine de blocs de la côte, la paupière se lève, la pupille suit le joueur, le ciel s’assombrit et un cœur se met à battre. Rien n’est encore bloqué : si on recule, l’œil se rendort.

![Depuis un îlot proche de la côte, l’œil à moitié ouvert regarde le joueur dans un ciel sombre](images/biomes-fermes/2-oeil-qui-s-ouvre.jpg)

### 3. On entre, il nous fixe

Dès qu’on passe la côte, l’œil est grand ouvert et les bords de l’écran se referment. On a environ 6 secondes pour ressortir.

![L’œil grand ouvert au-dessus de la forêt, les bords de l’écran noircissent](images/biomes-fermes/3-oeil-ouvert.jpg)

### 4. La faille nous rejette

Une faille s’ouvre sur le joueur et le dépose au dernier endroit sûr où il se tenait hors de l’île. Ni mort, ni dégât, ni objet perdu.

![Une faille violette s’ouvre sur le joueur, sous le regard de l’œil](images/biomes-fermes/4-rejet.jpg)

### 5. Le boss tombe, l’œil se détourne

Après la victoire sur le boss du biome précédent, une courte scène montre l’œil du biome suivant se fermer et disparaître. L’île est ouverte pour de bon.

### Pour que ça ferme vraiment

- **Pas d’allers-retours.** Les 6 secondes ne reviennent que lentement, en une minute passée dehors.
- **Pas de sprint au grappin.** À plus de 40 blocs à l’intérieur, le rejet est immédiat. Le donjon est bien plus loin.
- **Pas de pillage.** Sous le regard, on ne casse pas de bloc et on n’ouvre pas de coffre.
- **Pas de passage par le haut ou le dessous.** La hauteur ne compte pas.

Les récifs, les îles ordinaires et l’île de crash restent toujours ouverts. Les durées et distances sont des valeurs de départ, réglables. Les images sont dessinées hors du jeu, avec des distances resserrées ; rien n’est codé ni essayé en jeu.

## Les quatre pistes étudiées au départ

| Piste | Points forts | Défauts |
| --- | --- | --- |
| Piste 1 : la cicatrice | Se comprend tout de suite, propre à chaque joueur, marche dans les mondes existants | Un effet visuel à soigner, sinon il ressemble à un champ de force |
| 2. Le mur de tempête | Très naturel, reprend nos tempêtes | Cache le paysage, se confond avec une vraie tempête |
| 3. La porte de faille | La plus belle entrée | Commune à tous, contournable, demande des îles neuves |
| Piste 4 : le regard (choisi) | Rattrape tous les cas | Frustrant s’il est seul : on ne voit pas la limite |

### 1. La cicatrice

Le voile suit la côte de l’île, à une soixantaine de blocs au large, donc presque toujours au-dessus du vide. Vu de haut :

![Vue de dessus : la barrière suit la côte de l'île géante, au-dessus du vide](images/biomes-fermes/5-cicatrice-vue-de-haut.png)

Si on le touche, il ondule et repousse doucement :

![Un joueur touche la cicatrice : des ondes partent du point de contact](images/biomes-fermes/6-cicatrice-contact.jpg)

Un joueur qui a débloqué le biome ne voit plus rien et passe librement, au même endroit :

![La même vue sans barrière, pour un joueur qui a débloqué la forêt](images/biomes-fermes/7-sans-barriere.jpg)

La couleur annonce le biome : bleu-gris pour la forêt, rose pour les cristaux, rouge pour l’abîme.

![Cicatrice rose autour des champs de cristaux](images/biomes-fermes/8-cicatrice-cristaux.jpg)

![Cicatrice rouge autour de l'abîme](images/biomes-fermes/9-cicatrice-abime.jpg)

Elle ne change pas le terrain : la limite se calcule d’après la position de l’île. Un pont ou un tunnel ne sert donc à rien, et elle vaut aussi pour les îles déjà explorées.

### 2. Le mur de tempête

Une tempête permanente entoure l’île et le vent repousse. Le vent seul se force avec un bon élan, il faudrait donc quand même un arrêt net caché dedans.

![Mur de tempête et éclairs autour de l'île](images/biomes-fermes/10-mur-de-tempete.jpg)

### 3. La porte de faille

Une arche en ruine s’éveille après la victoire et devient l’entrée. Seule, elle ne ferme rien : on passe à côté en construisant, au grappin ou à dos de raie. Je la garderais pour plus tard, comme belle entrée en plus de la cicatrice.

![Porte de faille éveillée](images/biomes-fermes/11-porte-de-faille.jpg)

### 4. Le regard

Pas de mur : l’œil de la créature s’ouvre au-dessus de l’île, les bords de l’écran se referment, puis une faille rejette le joueur.

![L'œil géant au-dessus de la forêt, l'écran se referme](images/biomes-fermes/3-oeil-ouvert.jpg)

## Les règles proposées

**Déblocage.** Battre le boss d’un biome ouvre le suivant, pour chaque joueur présent au combat. Le jeu retient la liste des boss battus par chacun, pas un numéro de niveau : on pourra changer l’ordre plus tard sans que personne perde sa progression.

**À plusieurs.** Chacun a sa propre barrière. Si toi tu as débloqué et pas ton ami, tu passes et lui reste dehors. Il peut refaire le boss avec toi, puisqu’il existe un donjon par île géante. Une option de configuration pourrait ouvrir les biomes à tout le serveur.

**Exceptions.** Jamais de rejet pendant un combat de boss. Le Créatif et le Spectateur ne sont pas concernés.

### Les contournements

| Moyen | Ce qui se passe |
| --- | --- |
| Marche, pont, tunnel, planeur, grappin | Le regard, puis la faille |
| Raie | Le cavalier est rejeté, la raie revient avec lui |
| Île qui dérive | Le passager est rejeté, l’île continue |
| Vaisseau | Cloué au sol pour l’instant ; saut vers une ancre d’un biome fermé refusé. Quand le vol sera débloqué, il faudra régler le cas du passager qui n’a pas le biome |
| Porte de faille (pas encore codée) | Ne propose que les biomes débloqués |
| Perle, fruit de chorus | Téléportation annulée |
| Lit, réapparition | Refusé dans un biome fermé, retour au village |
| `/tp`, reconnexion à l’intérieur | Rejet immédiat ; au village si aucun endroit sûr n’est connu |

## Ce qui bloque aujourd’hui

- **Il manque des clés.** Seul le donjon de la forêt existe. Fermer la forêt maintenant la rendrait inaccessible, puisque le boss des récifs n’est pas codé. Règle proposée : un biome ne se ferme que lorsque le donjon précédent existe. On peut donc commencer par fermer les champs de cristaux, ouverts par le Gardien sylvestre.
- **Le cristal de faille vient surtout de la forêt et des champs de cristaux.** Hors de là, je n’ai trouvé que les deux cristaux garantis des coffres de l’île de crash, qui servent à réparer le condensateur. Avant de fermer la forêt, il faudra en mettre sur les îles ordinaires ou dans les récifs, sinon pas de planeur.
- **Le donjon des récifs ne devra demander ni redstone ni quartz**, qu’on ne trouve que plus loin.
- **Les victoires passées ne comptent pas.** Aujourd’hui, un donjon retient qu’il est vaincu, pas par qui.

## Le serveur de test

Son menu téléporte au donjon. Il devra débloquer le biome d’arrivée pour le joueur, avec deux boutons en plus : tout débloquer et tout refermer, pour essayer la barrière. Une option du mod permettra aussi de couper tout le système.

## Maintenant ou plus tard

| À fixer maintenant | Peut attendre l’étape 6j |
| --- | --- |
| L’aspect de la barrière | L’ordre définitif et quel boss ouvre quoi |
| Une barrière par joueur ou commune | La répartition des ressources et des plans |
| Noter les victoires de chaque joueur | La porte de faille comme entrée |
| Un tableau réglable : biome, boss demandé | Les récompenses |

## Ce que je retiens, sauf avis contraire

1. Le boss du biome précédent ouvre le suivant à tous les joueurs présents au combat.
2. Chaque joueur a son propre œil, même à côté d’un ami qui a débloqué.
3. On commence par les champs de cristaux, ouverts par le Gardien sylvestre.
