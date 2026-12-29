# The Rift — plan de conception

[← Sommaire](README.md)

> **État : document de référence du gameplay, tenu à jour.** Copie du 27 décembre 2026.
>
> Il s'est écrit au fil du projet : les passages « Réalisé », « Mise à jour » et « Changement » corrigent ce qui les précède. En cas de doute, le plus récent l'emporte, puis [CLAUDE.md](../../CLAUDE.md), puis le code. Points dépassés à connaître :
>
> - **Noms** : `riftnavigator` et `fr.<toi>.riftnavigator` sont devenus `therift` et `fr.luc.therift`. La config est `config/therift-server.toml`.
> - **Sous-espace** : la dimension de transit a été retirée le 19 décembre 2026. Le saut est direct, caché par un vortex à l'écran.
> - **Packages** : la liste de la section « Architecture technique » est celle du départ. Le code est maintenant séparé en `dimension`, `navigation` et `create`.
> - **Dépendances** : les versions actuelles sont NeoForge 21.1.247, Create 6.0.10, Aeronautics 1.3.3, Sable 2.0.6 et Dimensional Sable 1.1.0.
> - **Ancre connecteur** : le Docking Connector de Simulated est remplacé par notre connecteur de faille.
> - **Publication** : seulement sur CurseForge. Rien n'est publié à ce jour.
> - **Donjon de la forêt** : plus de pièces ni de batteries, mais des leviers, des sources et des conduits. Une énigme ratée coûte 10 % de vie rendue au Gardien. La bibliothèque est derrière l'arène, l'atelier est dans la bibliothèque et non dans les prisons. La [soluce](06-donjon-foret-soluce.md) décrit l'état actuel.
> - **Village** : la colonie est devenue un village abandonné dans la carcasse d'un dirigeable géant, sur quatre étages autour d'une tour.

5 déc. 2026 · Luc

**Nom du mod.** Le mod s’appelle **The Rift** depuis le 20 décembre 2026 (ex-« Create: Rift Navigator », demande de Luc, pour un nom plus global) : identifiant `therift`, package `fr.luc.therift`. Le code est séparé en deux parties : la **dimension** (`fr.luc.therift.dimension` : terrain, bois, cristaux, flore, déco, île de crash, créatures) et la **navigation** (`fr.luc.therift.navigation` : dirigeables, ancres, générateur, sauts, failles). La dimension ne dépend ni de Create: Aeronautics ni de Sable. Pour l’instant un seul mod combine les deux ; plus tard, Luc publiera aussi une version avec la dimension seule et un autre moyen d’y accéder.

## Concept et boucle de jeu

The Rift repose sur deux machines. L'**ancre dimensionnelle**, posée au sol, marque une destination. Le **générateur de faille**, installé sur un dirigeable Create: Aeronautics, ouvre un portail vers les ancres qu'il connaît. Le vaisseau traverse la faille et ressort par un portail d'arrivée ouvert au-dessus de l'ancre.

La boucle de jeu en six temps :

1. **Repérer** : avec l'ancre en main, scanner l'emplacement. Un aperçu fantôme montre le portail d'arrivée à la hauteur prévue (100 blocs par défaut), avec des voyants verts ou rouges.
2. **Poser** : placer l'ancre, la nommer, régler sa hauteur d'ouverture et son accès (publique ou réservée à certains vaisseaux).
3. **Lier** : graver une clé d'ancre sur l'ancre, puis l'insérer une fois dans le générateur du vaisseau. L'ancre apparaît alors sur son radar.
4. **Alimenter** : charger le générateur en cellules d'énergie, fabriquées à partir d'un minerai de l'End ; elles paient la distance. Préparer assez de force de rotation, stockée dans des volants d'inertie, qui paie la charge.
5. **Charger** : choisir l'ancre sur le radar et lancer. Le générateur aspire une grande quantité de rotation pendant quelques secondes.
6. **Traverser** : une faille s'ouvre devant la proue et un portail d'arrivée au-dessus de l'ancre. Le vaisseau, ses passagers assis et les objets passent ; tout être vivant resté debout est tué par la faille.

Ce qui distingue le mod des addons existants :

- Les destinations forment un **réseau d'ancres** que l'on construit, partage avec des clés ou réserve à ses vaisseaux.
- L'entrée est un **vrai portail visible** que l'on traverse en pilotant, et l'arrivée se fait en plein ciel, loin du sol.
- La charge demande une **logistique de rotation** : il faut stocker de la force à l'avance, dans l'esprit des machines Create.

## Contenu du mod

Le mod compte neuf blocs, quatre objets, un minerai et deux entités. Le générateur et l'émetteur se posent sur le vaisseau, les ancres et le chargeur au sol ; les volants fonctionnent partout.

| Élément | Identifiant | Type | Rôle |
| --- | --- | --- | --- |
| Générateur de faille | `rift_generator` | Bloc avec interface | Sur le vaisseau, un seul par vaisseau : le moteur du saut. Logements de cellules d'énergie et entrée de rotation (deux faces à engrenage, axe réglable à la clé de Create). Depuis le 6 décembre 2026, la navigation est sur un bloc séparé, la console de navigation (rift_console, une par vaisseau) : radar des ancres connues, apprentissage des clés, lancement du saut ; c'est elle qui porte l'identifiant du vaisseau. Les deux blocs peuvent être n'importe où à bord. |
| Émetteur de faille | `rift_emitter` | Bloc orientable | Posé à la proue, face vers l'avant. Il fixe le point et l'axe d'ouverture de la faille. Obligatoire. |
| Ancre dimensionnelle, tier 1 | `dimensional_anchor` | Bloc avec interface | Destination visible et atteignable seulement depuis sa propre dimension. Portail d'arrivée moyen, jusqu'à 15 × 15 blocs à l'écran. |
| Ancre dimensionnelle, tier 2 | `dimensional_anchor_t2` | Bloc avec interface | Destination visible depuis toutes les dimensions autorisées. Grand portail d'arrivée, jusqu'à 41 × 41 blocs à l'écran. |
| Ancre de vaisseau-mère | mothership_anchor | Bloc avec interface, fin de jeu | Ancre posée sur un vaisseau. Le portail d'arrivée s'ouvre au-dessus du vaisseau-mère, là où il se trouve au moment du saut, même s'il est en vol. Visible depuis toutes les dimensions, grand portail comme le tier 2. Fabrication très difficile. |
| Ancre connecteur | `connector_anchor` | Bloc orientable avec interface, tier à part | Ancre et connecteur à la fois, au sol ou sur un vaisseau-mère. Le vaisseau arrive aligné sur son Docking Connector et reste amarré, objets et fluides compris. Visible depuis toutes les dimensions. Saut refusé si l'ancre est occupée. |
| Palier de volant | `flywheel_bearing` | Bloc cinétique | Centre d'un volant d'inertie. Il stocke le surplus de rotation et le rend pendant la charge. |
| Masse de volant | `flywheel_mass` | Bloc | Se fixe en disque autour du palier. Chaque masse ajoute de la capacité de stockage et de la puissance de sortie. |
| Chargeur de cellules | `cell_charger` | Machine cinétique | Recharge les cellules vidées en consommant de la poussière de faille et de la rotation. Accepte entonnoirs et tapis roulants pour l'automatisation. |
| Minerai de faille | `rift_ore` | Minerai | Filons assez courants dans la pierre de l'End, sur les îles extérieures seulement : aucun sur l’île du dragon (décision de Luc, 23 décembre 2026). Donne des fragments de faille bruts. Ce n'est pas un carburant : il sert à fabriquer et à recharger les cellules. |
| Fragment de faille brut | `raw_rift` | Objet | Ressource brute, à transformer avec les machines Create. |
| Cellule d'énergie de faille | `rift_cell` | Objet (carburant) | Le carburant du générateur, 8 unités de charge. Chaque saut vide les cellules utilisées ; elles repassent alors par le chargeur. Fabrication longue et coûteuse. |
| Cellule d'énergie renforcée | `rift_cell_reinforced` | Objet (carburant) | Version de fin de jeu, 32 unités de charge, pour les longs sauts des gros vaisseaux. Se recharge aussi au chargeur. |
| Clé d'ancre | `anchor_key` | Objet | Vierge, elle se grave sur une ancre et garde son identifiant. Insérée dans un générateur, elle lui apprend l'ancre, puis ressort. Elle se copie et se donne. |
| Faille d'entrée | `rift_portal` | Entité | Portail ouvert devant la proue. Il détecte et déplace ce qui le traverse. |
| Faille d'arrivée | `rift_exit` | Entité | Portail ouvert au-dessus de l'ancre, à la hauteur réglée, qui se referme après l'arrivée. |

**Aspect des failles** (refait le 27 décembre 2026, choix de Luc). Une faille est une déchirure haute et verticale, orientée face au vaisseau. Le ciel se fissure comme une vitre devant la proue, des morceaux se détachent et flottent, puis la toile se déchire et laisse voir l’autre monde : les îles de The Rift ou, depuis The Rift, le monde normal. À la fermeture, des fils la recousent. La faille d'arrivée s'ouvre en même temps dans le ciel, au-dessus de l'ancre, et laisse sortir le vaisseau dans un souffle de particules.

**La taille est purement visuelle.** Elle suit la section du vaisseau vue de face, plus une marge de deux blocs, plafonnée par le tier de l'ancre visée. Dès qu'une partie du vaisseau touche le plan de la faille, tout le vaisseau passe, même s'il déborde du portail. Les failles sont des entités et non des blocs : elles apparaissent devant un vaisseau en mouvement, dans n'importe quelle orientation, sans rien casser.

## Blocs décoratifs

La gamme décorative compte 30 blocs en trois familles, dans le style des machines : laiton des boîtiers de Create, cristal de faille violet, lueurs violettes. Validée par Luc le 8 décembre 2026 sur rendus, elle est rangée dans l'onglet créatif « Rift Navigator », après les machines.

| Famille | Blocs de base | Déclinaisons | Lumière | Recette de base |
| --- | --- | --- | --- | --- |
| Pierre de faille (ardoise violet sombre) | pierre de faille, polie, briques, petites briques | dalle, escaliers, muret (pas de muret pour la polie) | aucune | 8 pierres des abîmes taillées + 1 poussière de faille = 8 |
| Pierre de faille, pièces d'ornement | pierre gravée (rune), pilier orientable, briques veinées | aucune | 4 (rune et veines) | dalles polies, pierre polie, briques + poussière |
| Laiton | tôles de coque rivetées, laiton gravé, pilier de laiton à cristal, grille ajourée | dalle et escaliers (tôles), dalle (grille) | 4 (gravé), 6 (pilier) | 4 plaques de laiton = 4 tôles |
| Cristal et lumière | bloc de cristal de faille (reflet animé), verre de faille, lampe de faille, lanterne de faille | vitre de faille | 10 (bloc), 15 (lampe allumée par redstone), 12 (lanterne posée ou suspendue) | 4 poussières de faille = 1 bloc ; pépites de laiton + verre + poussière |

Toutes les pierres se taillent aussi au tailleur de pierre. Le verre et la vitre se cassent sans outil et se récupèrent toujours ; le reste demande une pioche.

## Ancres, clés et radar

Un vaisseau ne peut sauter que vers une ancre qu'il connaît, et seulement si l'ancre l'autorise. Tout passe par trois interfaces : le scan de l'objet ancre, l'écran de l'ancre et le radar du générateur.

**Scan avant la pose**

Accroupi, clic droit avec l'ancre en main sur le bloc visé. Le jeu affiche pendant 10 secondes le contour fantôme du portail d'arrivée, à la hauteur par défaut, et quatre voyants :

- **Espace libre** : un volume d'air de la taille maximale du portail du tier, sur 32 blocs de profondeur.
- **Plafond et limites** : ni bedrock (plafond du Nether à Y 127), ni hauteur maximale du monde dépassée.
- **Ancres voisines** : aucune autre ancre à moins de 64 blocs, pour que deux portails d'arrivée ne se chevauchent pas.
- **Chunk** : la zone est chargeable et existe déjà.

*Réalisé au jalon 2 (6 décembre 2026) :* le volume contrôlé fait le côté du portail du tier (15 ou 41 blocs) sur 32 blocs de haut, centré au point d'ouverture. Le plan d'ouverture, le trait depuis l'ancre et le bloc gênant sont dessinés. Les voyants s'affichent en haut à gauche de l'écran. Le voyant « Plafond et limites » couvre aussi la dimension autorisée et le cas d'un vaisseau.

**Écran de l'ancre**

- Nom libre et identifiant unique affiché en lecture seule, par exemple `RFT-7K2Q`.
- Hauteur d'ouverture réglable de 20 à 150 blocs au-dessus de l'ancre, 100 par défaut. Le scan se relance à chaque changement.
- Gravure : clic droit sur l'ancre avec une clé vierge en main. Pour une ancre privée, seul le propriétaire peut graver une clé.
- Accès : **Public** (tout vaisseau qui a la clé) ou **Vaisseaux autorisés**. En mode privé, la liste montre chaque vaisseau qui a appris l'ancre, avec son nom et l'identifiant de son générateur. Le propriétaire coche ceux qui peuvent venir ; un nouveau vaisseau apparaît « en attente ».
- L'ancre appartient à l'équipe du joueur qui l'a posée, si un mod d'équipes est installé (FTB Teams, Open Parties and Claims), sinon à ce joueur seul. Seuls les membres de l'équipe modifient les réglages ou cassent le bloc, et les vaisseaux de l'équipe sont autorisés d'office.

**Alerte d'arrivée**

Dès qu'un vaisseau lance une charge vers une ancre, l'ancre prévient les alentours :

- une sirène grave sonne, audible à 64 blocs, et monte en intensité jusqu'à l'ouverture ;
- les joueurs à moins de 64 blocs reçoivent un message « Arrivée du vaisseau \[nom\] dans 10 s » ;
- une colonne de particules monte de l'ancre jusqu'au point d'ouverture du portail.

*Réalisé au jalon 2 :* l'alerte sonne et se met à jour chaque seconde pendant toute la charge. Le message s'affiche au-dessus de la barre d'objets avec la durée restante estimée, ou « en pause » si le générateur ne tourne plus.

**Ancre de vaisseau-mère**

Cette ancre de fin de jeu se pose sur un dirigeable. Le serveur met sa position à jour quand le vaisseau bouge. Au moment du saut, le portail d'arrivée s'ouvre au-dessus du vaisseau-mère, à la hauteur réglée, et suit son déplacement pendant les secondes d'ouverture. Si le vaisseau-mère est déchargé ou désassemblé, l'ancre apparaît grisée sur les radars.

**Ancre connecteur (demande de Luc, 6 décembre 2026, jalon 4)**

Une ancre qui gare le vaisseau dès son arrivée, sur le modèle du Docking Connector de Create Simulated : deux connecteurs alignés se verrouillent en une liaison rigide, chaque côté reste indépendant, objets et fluides passent dans les deux sens, et il suffit de rétracter un des deux connecteurs pour se détacher. Ici, l'alignement n'est plus fait au pilotage : il est calculé au moment du saut.

- Côté sol, l'ancre connecteur est un bloc orientable (6 faces) qui sert à la fois d'ancre (code RFT, clé, accès, comme les autres) et de connecteur.
- Côté vaisseau, on reprend le Docking Connector de Simulated, sans bloc à nous, désigné comme « connecteur de saut » (proposition : celui qui est à moins de N blocs de la console, ou choisi dans l'écran de la console).
- Au saut, le vaisseau n'arrive plus à ancre + hauteur : il est placé et tourné pour que son connecteur soit face à celui de l'ancre, à la bonne distance, puis la liaison est verrouillée tout de suite. Le vaisseau est garé, sans manœuvre.
- Vérifications en plus : le vaisseau a un connecteur compatible, le volume que le vaisseau occupera une fois garé est libre, et l'ancre n'a pas déjà un vaisseau amarré (sinon, saut refusé avec la raison sur le radar).
- Départ : rétracter un des deux connecteurs, ou lancer un saut, ce qui détache automatiquement le vaisseau.
- Sur un vaisseau-mère : l'ancre suit le vaisseau comme l'ancre de vaisseau-mère (position mise à jour par le serveur, grisée si le vaisseau est déchargé ou désassemblé). Le placement à l'arrivée est calculé dans le repère du vaisseau-mère et relu au dernier tick avant le saut ; une fois verrouillé, le vaisseau amarré suit le vaisseau-mère par la liaison.

Questions ouvertes, à trancher avec Luc avant de coder :

1. Décidé : côté vaisseau, on reprend le Docking Connector de Simulated.
2. Décidé : l'ancre connecteur se pose au sol et sur un vaisseau-mère, les deux dès le jalon 4.
3. Décidé : objets et fluides passent par la liaison, dans les deux sens, comme avec le Docking Connector.
4. Décidé : tier à part, avec sa propre portée, son coût et sa recette. Valeurs proposées, à valider en jeu : visible depuis toutes les dimensions autorisées comme le tier 2 ; saut 25 % plus cher en cellules (alignement et verrouillage), cumulé avec le ×1,5 d'un changement de dimension ; fabrication par assemblage séquencé en 2 passes sur une ancre tier 2.
5. Décidé : jalon 4, avec l'ancre de vaisseau-mère.

**Radar du générateur**

- Fond en grille laiton, vaisseau au centre avec sa flèche de cap, molette pour zoomer.
- Chaque ancre connue est un point avec son nom. Les ancres tier 1 d'autres dimensions sont masquées ; les ancres tier 2 d'autres dimensions sont rangées dans un panneau latéral, une icône par dimension.
- Au survol : tier, distance, coût en unités de charge, rotation nécessaire, temps de charge et état. Une ancre en rouge donne sa raison : espace bloqué, accès refusé, cellules insuffisantes.
- Apprentissage : clic droit sur la console de navigation avec une clé gravée ; la console apprend l'ancre et la clé reste en main. Un bouton permet d'oublier une ancre.
- Logements des cellules d'énergie, jauge de rotation stockée et bouton « Lancer la charge ».

*Réalisé au jalon 2 :* le radar est dans l'écran de la console, avec le nord en haut. La flèche donne le cap du vaisseau : la direction où regarde le pilote face à la console. La liste des ancres reste à côté du radar. Les ancres tier 2 des autres dimensions apparaissent en pastilles sous le radar, une par dimension. Un clic sur un point sélectionne l'ancre. Il n'y a pas encore de signal redstone, de CC: Tweaked ni de Display Link (jalon 5).

**Autres commandes, pour les joueurs avancés**

- Signal redstone sur le générateur : lance la charge vers l'ancre sélectionnée.
- Périphérique CC: Tweaked, si le mod est installé : `listAnchors()`, `select(id)`, `getCost()`, `jump()`.
- Lien d'affichage Create (Display Link) qui écrit l'ancre visée et l'état de charge sur un écran ou des tubes Nixie.

Toutes les actions sont **vérifiées côté serveur** : clé valide, accès autorisé, dimension permise, cellules et rotation suffisantes. Un client modifié ne peut donc pas forcer un saut interdit.

## Coût : cellules, rotation et volants d'inertie

Un saut se paie avec deux ressources. Les **cellules d'énergie** paient la distance. La **force de rotation** paie la charge, et dépend de la taille du vaisseau.

### Cellules : le prix de la distance

Le coût se compte en unités de charge (UC). Une cellule vaut 8 UC, une cellule renforcée 32 UC.

```math
C = \left\lceil \left(4 + \frac{D}{250}\right) \times \left(1 + \frac{N}{1000}\right) \times k_{dim} \right\rceil
```

- D = distance horizontale entre le vaisseau et l'ancre, en équivalent Overworld (une distance dans le Nether compte ×8).
- N = nombre de blocs du vaisseau, lu sur le sous-niveau Sable.
- k_dim = 1,5 si le saut change de dimension (ancre tier 2 seulement), sinon 1.

  Décision de Luc (7 décembre 2026) : le coût est arrondi au multiple de 8 supérieur, donc toujours un nombre entier de cellules. Un saut vide entièrement les cellules qu'il utilise, les moins chargées d'abord. Les valeurs du tableau ci-dessous tiennent compte de cet arrondi.

Le générateur a 12 logements de cellules, soit 96 UC en cellules simples et 384 UC en cellules renforcées. Un saut ne coûte jamais plus de 96 UC, tous multiplicateurs compris : un générateur plein de cellules simples suffit pour n’importe quelle distance (décision de Luc, 23 décembre 2026). Au-delà de 2 000 blocs, la distance D de la formule est remplacée par 2 000 × (2 × √(D / 2 000) − 1), donc chaque bloc coûte de moins en moins. Il n’y a plus de portée maximale par défaut. Le plafond, le seuil de 2 000 blocs et une éventuelle limite de portée se règlent dans la config.

| Distance | Petit vaisseau (300 blocs) | Grand vaisseau (1 500 blocs) |
| --- | --- | --- |
| 500 blocs | 8 UC : 1 cellule | 16 UC : 2 cellules |
| 2 000 blocs | 16 UC : 2 cellules | 32 UC : 4 cellules |
| 10 000 blocs | 48 UC : 6 cellules | 80 UC : 10 cellules |
| 30 000 blocs | 80 UC : 10 cellules | 96 UC : 12 cellules |
| 1 000 000 blocs | 96 UC : 12 cellules | 96 UC : 12 cellules |

### Rotation : le prix de la charge

Pendant la charge, le générateur impose une charge de stress fixe et très élevée : **16 384 SU**. Il s'arrête quand il a accumulé l'énergie demandée, en kSU·s (milliers de SU pendant une seconde).

```math
E = 128 \times \left(1 + \frac{N}{500}\right)
```

Si le réseau ne fournit pas 16 384 SU, il passe en surcharge comme n'importe quel réseau Create, et la charge se met en pause. Peu de réseaux tiennent ce niveau en continu : c'est le rôle des volants d'inertie.

### Volants d'inertie : stocker le surplus

- Un volant se monte comme un roulement de moulin Create : un palier, et jusqu'à 64 masses posées autour de lui, dans le plan perpendiculaire à son axe (carré de 9 × 9 centré sur le palier). Il fonctionne partout : sur le vaisseau pour alimenter le générateur, ou au sol comme réserve pour n'importe quelle machine Create.
- **Remplissage** : tant que le réseau a de la capacité libre, le volant en prend 90 % (au plus sa puissance de sortie) et accumule de l'énergie. Le rendu animé (volant qui accélère) viendra avec les textures au jalon 4.
- **Restitution** : sous signal redstone, le volant devient une source qui ajoute sa puissance au réseau, à la vitesse du réseau (sa dernière vitesse connue, sinon 64 tr/min), jusqu'à se vider. Le générateur émet lui-même un signal redstone pendant la charge, à câbler vers les volants.
- Chaque masse ajoute **32 kSU·s** de stockage et **1 024 SU** de puissance de sortie. Seize masses suffisent à fournir toute la puissance du générateur.
- Le volant se lit au comparateur (niveau de remplissage) et aux lunettes d'ingénieur de Create.

| Taille du vaisseau | Énergie de charge | Durée de charge à pleine puissance | Masses pour stocker un saut |
| --- | --- | --- | --- |
| 300 blocs | 205 kSU·s | 12,5 s | 7 |
| 1 000 blocs | 384 kSU·s | 23,4 s | 12 |
| 1 500 blocs | 512 kSU·s | 31,2 s | 16 |
| 3 000 blocs | 896 kSU·s | 54,7 s | 28 |

Tous les coefficients (4, 250, 1 000, 1,5, 128, 500, 16 384, 32, 1 024) sont dans la config serveur : un serveur peut rendre le mod plus généreux ou plus exigeant sans toucher au code.

**Sécurités** : les cellules ne sont consommées qu'à l'ouverture de la faille. Si la charge est interrompue (générateur cassé, vaisseau désassemblé, ancre devenue invalide), les cellules restent pleines ; seule la rotation déjà aspirée est perdue.

## Téléportation des dirigeables entiers

*Mise à jour du jalon 3a (6 décembre 2026, après la vidéo de Create Expeditions envoyée par Luc) :* l'émetteur projette un rayon droit au lieu d'un éclair. La faille se forme en 4 s environ, au bout du rayon : une fissure qui serpente, puis un contour qui s'écarte, puis l'intérieur qui se remplit. Des traînées lumineuses filent vers l'arrière du vaisseau. À mi-formation, la faille **aspire le vaisseau** : il avance seul vers elle à 10 blocs/s (réglable, 0 = pilotage manuel), recentré et stabilisé, puis saute en touchant son plan. Idée de Luc à étudier plus tard : voir l'arrivée à travers la faille, par une compatibilité optionnelle avec Immersive Portals.

*Réalisé au jalon 3a (6 décembre 2026, décisions de Luc) :* à la fin de la charge, une faille s'ouvre devant l'émetteur, dans la direction où il pointe. Le vaisseau doit la traverser par ses propres moyens avant qu'elle se referme (20 s, réglable). Dès qu'il touche le plan de la faille, il saute. Il ressort au-dessus de l'ancre par une faille d'arrivée et garde sa vitesse. Pendant la charge, un éclair en zigzag jaillit de l'émetteur et un compte à rebours s'affiche à bord. La faille est une déchirure en gros pixels lumineux avec un bord clair, des étincelles et la lueur de Veil. Sa couleur dépend de la dimension de destination, réglable dans la config (violet par défaut, rouge vers le Nether, vert pâle vers l'End) ; une dimension moddée absente de la liste prend la couleur par défaut. Style inspiré de Create Expeditions, sans en reprendre les textures ni les formes.

Le mod ne déplacera pas les vaisseaux lui-même. Il s'appuiera sur [Dimensional Sable](https://modrinth.com/mod/Iq9c4mLa) (licence MIT), qui sait déjà déplacer un sous-niveau Sable vers une position et une dimension. Réécrire ce moteur serait le plus gros risque du projet ; le réutiliser le fait disparaître.

Ce que Dimensional Sable apporte, d'après sa page :

- Un appel unique pour les développeurs : `SubLevelWarper::warpConnectedSubLevels(subLevel, dimension, position, orientationTransform)`.
- Les sous-niveaux reliés (cordes, ressorts, connecteurs d'amarrage) voyagent ensemble, et leurs liens restent intacts.
- Les données des blocs restent cohérentes, les contraptions Create continuent de tourner, et les entités gardent leur place et leur monture.
- Limite connue : un vaisseau assemblé avant l'installation du mod doit être désassemblé puis réassemblé. Autre limite, constatée dans son code : il ne gère que les changements de dimension. Dans la même dimension, le mod déplace le vaisseau directement avec le moteur physique de Sable.

[Create: AeroPortals](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals) (licence PolyForm Shield : code à lire, pas à copier) sert de référence pour trois bonnes pratiques à reprendre :

- Écrire un instantané du vaisseau sur le disque avant le déplacement, pour le récupérer si le serveur plante en plein saut.
- Publier un événement après chaque transfert, avec l'ancien et le nouveau monde et le vecteur de déplacement, pour que les autres mods mettent à jour leurs références.
- Imposer un temps de recharge après un saut (60 secondes par vaisseau dans ce mod) et ignorer les vaisseaux trop volumineux.

**Déroulé d'un saut côté serveur**

1. Au lancement de la charge, le serveur pose un ticket de chargement autour de l'ancre et revérifie l'espace libre à la hauteur réglée. Si l'espace est bloqué, il annule sans consommer de cellules.
2. La faille d'entrée teste tous les 2 ticks si la boîte englobante du sous-niveau coupe son plan.
3. Au contact, le serveur écrit l'instantané, appelle le service de déplacement avec la position d'arrivée et la même orientation, puis publie l'événement `RiftJumpEvent`.
4. Le serveur réapplique la vitesse d'avant le saut, pour que le vaisseau ressorte de la faille d'arrivée en continuant sa route.
5. Il retire le ticket de chargement après 10 secondes et referme les deux failles.

**Isoler la dépendance.** Tout appel à Sable passe par une interface `ShipWarpService`, avec une implémentation `DimensionalSableWarpService`. Le Simulated Team prévoit une API officielle de déplacement de sous-niveaux ; ce jour-là, il suffira d'ajouter une seconde implémentation, sans toucher au reste du mod.

**Réalisé à la fin du jalon 3 (7 décembre 2026).** Un ticket de chargement garde les chunks d'arrivée chargés dès le début de la charge, renouvelé chaque seconde jusqu'au saut ; il expire 15 s plus tard. Avant chaque saut, un instantané du vaisseau et de ses sous-niveaux attachés est écrit dans monde/riftnavigator/snapshots, avec le sérialiseur de sauvegarde de Sable, puis effacé si le saut réussit. Si le déplacement échoue et que le vaisseau a disparu, il est restauré tout de suite à sa position de départ. Changement par rapport au plan : un instantané resté sur le disque au démarrage n'est pas restauré automatiquement, parce qu'après un plantage le monde revient en général à la dernière sauvegarde, vaisseau compris, et une restauration ferait un doublon. Le journal prévient, et un opérateur décide avec /rift snapshot list, restore ou forget. L'événement RiftJumpEvent (package api) est publié après chaque saut réussi avec le vaisseau, les deux mondes, les deux positions, l'ancre, la distance et le coût.

**Transit par le sous-espace (décision de Luc, 7 décembre 2026, jalon 3).** Le saut n'est plus instantané, dans l'esprit de l'hyperespace de Star Wars ou du bond Vohle d'Ixion. Quand le vaisseau touche la faille de départ, il passe dans une vraie dimension vide, riftnavigator:subspace. Son ciel est violet sombre, avec des traînées de lumière qui filent dans le sens de la course, accélèrent puis ralentissent. Le vaisseau y reste immobile et à plat pendant 3 s, plus 1 s par 1 000 blocs, 15 s au plus ; tout est réglable dans la section subspace de la config. Ce délai sert aussi à charger l'arrivée. Une seconde avant la sortie, la faille d'arrivée s'ouvre au-dessus de l'ancre, et le vaisseau en sort avec l'élan qu'il avait en entrant, au moins 6 blocs/s. Au passage d'une faille, un éclat violet en fondu, un champ de vision qui s'étire et la caméra qui tangue donnent une transition fluide, sans Immersive Portals : Luc a écarté ce mod, trop lourd et à risque avec le rendu de Sable. Si l'arrivée est bloquée, la sortie attend jusqu'à 10 s, puis le vaisseau revient à son point de départ. Un transit en cours reprend après un redémarrage du serveur. Plus tard, on pourra ajouter des événements pendant le transit.

Décision de Luc (7 décembre 2026) : un vaisseau renvoyé à son point de départ parce que l'arrivée est bloquée récupère ses cellules et peut ressauter tout de suite, sans recharge. L'arrivée est aussi bloquée par un autre vaisseau qui occupe la place, pas seulement par des blocs. L'intérieur des failles montre le sous-espace : des traînées de lumière jaillissent du centre vers le bord.

Mise à jour du 7 décembre 2026, demande de Luc : le transit dure 20 s, plus 4 s par 1 000 blocs, 60 s au plus. On peut se lever et marcher à bord pendant le transit. La faille de sortie est aussi mortelle : il faut se rasseoir avant de sortir, sauf avec un émetteur T3. Pendant les 10 dernières secondes, une consigne et une alarme le rappellent. L'écran de chargement d'un changement de monde est redessiné en tunnel du sous-espace.

Failles visibles dans le sous-espace (demande de Luc, 7 décembre 2026) : en arrivant, la faille d'entrée est derrière le vaisseau, aux couleurs du monde de départ ; elle s'éloigne et se referme en 5 s. Dix secondes avant la sortie, la faille de sortie, aux couleurs de la destination, apparaît loin devant (128 blocs) et vient au-devant du vaisseau ; elle l'atteint au moment de la sortie.

## Passagers, objets et changement de dimension

La faille est mortelle : **seuls les joueurs et les mobs assis dans un siège Create survivent au passage.** Tout autre être vivant qui la traverse est tué, à bord du vaisseau comme seul dans la faille.

**Passagers assis.** Juste avant le saut, le générateur repère les entités montées sur un siège Create du vaisseau. Elles voyagent avec leur siège et arrivent à la même place. C'est la seule façon de transporter un animal ou un villageois.

**Passagers debout et voyageurs isolés.** Un joueur ou un mob debout sur le pont, ou qui entre seul dans une faille ouverte, meurt avec un message dédié (« X a été déchiré par la faille »). Ses objets tombent au point d'entrée. Les dégâts traversent l'armure et l'invulnérabilité classique, mais pas les modes Créatif et Spectateur.

**Vaisseaux filles amarrés** (décision de Luc, 23 décembre 2026). La même règle vaut sur tous les vaisseaux emportés par le saut : debout, on meurt ; assis, on survit. Un joueur au sol contre la coque n’est ni tué ni emporté.

**Avertissements.** Pendant la charge, le générateur affiche à tous les joueurs du vaisseau un message « Asseyez-vous : saut dans 10 s », et une alarme sonne. La faille ouverte grince et crache des étincelles, pour qu'on ne s'en approche pas par erreur.

**Exceptions**, modifiables par la config et par un tag `riftnavigator:rift_immune` :

- les boss (Wither, Ender Dragon) ne meurent pas : la faille les repousse ;
- les objets lâchés, les flèches et les blocs qui tombent passent intacts ;
- une option serveur `lethal_rift` permet de désactiver la mort, pour les serveurs qui préfèrent un mode plus doux.

**Tiers d'ancre et dimensions**

- Une ancre **tier 1** n'apparaît sur le radar que si le vaisseau est dans la même dimension qu'elle.
- Une ancre **tier 2** apparaît depuis toutes les dimensions autorisées. Un saut qui change de dimension coûte 1,5 fois plus de cellules.
- Le menu ne propose que les dimensions de la liste blanche de la config. Par défaut : Overworld, Nether et End.
- Dans le Nether, la hauteur d'ouverture doit rester sous le plafond de bedrock : le scan et l'écran de l'ancre refusent toute hauteur au-delà de Y 127.
- Dans l'End, une ancre à moins de 1 000 blocs du centre reste inactive tant que le dragon est vivant.
- Les dimensions moddées (Aether, dimensions de KubeJS…) s'ajoutent par simple ligne de config.

**Réalisé à la fin du jalon 3 (7 décembre 2026).** La faille tue tout être vivant resté debout à bord au moment du saut : il est déchiré devant la faille de départ, où tombent son corps et ses objets, qui ne voyagent pas avec le vaisseau. Le message de mort est « X a été déchiré par la faille » ; ces dégâts traversent l'armure, les effets et le totem. Survivent les passagers dont la monture vit sur le vaisseau (siège Create ou autre), le Créatif, le Spectateur et le tag riftnavigator:rift_immune. Les boss (tag c:bosses) sont repoussés. L'option s'appelle lethalRift, dans la section rifts de la config. Pendant la charge, un passager debout lit « Asseyez-vous dans un siège : saut dans N s ! », avec une alarme pendant les 10 dernières secondes ; la faille ouverte grince. Les voyageurs isolés passent par EntityTransit : un objet, une flèche, un bloc qui tombe ou un être vivant épargné qui traverse la faille ouverte ressort au-dessus de l'ancre avec sa vitesse, même dans une autre dimension ; les autres êtres vivants y meurent. Dans l'End, une ancre à moins de 1 000 blocs du centre est refusée tant que le dragon n'a jamais été tué ou qu'un dragon est vivant (rayon réglable par endDragonRadius, 0 = jamais).

**Émetteurs de tier 2 et 3 (demande de Luc, 7 décembre 2026).** L'émetteur existe en trois tiers : rift_emitter, rift_emitter_t2 et rift_emitter_t3. Le tier 1 ne saute que dans sa dimension. Le tier 2 est obligatoire pour changer de dimension : sans lui, le radar affiche l'ancre en rouge (« changer de dimension demande un émetteur de tier 2 ») et le saut est refusé. Le tier 3 fait la même chose, et en plus la faille épargne les passagers debout, qui traversent sans siège. Les voyageurs isolés y meurent toujours. Si un vaisseau porte plusieurs émetteurs, c'est le meilleur qui compte. Recettes à prévoir au jalon 4 : le T2 sur la base du T1, le T3 sur la base du T2.

## Architecture technique

Le projet est un mod **NeoForge 1.21.1** monté avec ModDevGradle, en Java 21, sous le package `fr.<toi>.riftnavigator`. Il dépend de Create, Aeronautics, Sable et Dimensional Sable. Le client affiche ; le serveur décide de tout.

```mermaid
flowchart LR
  subgraph Client
    A["Écran du générateur : radar, coût et charge"]
    B["Rendu des failles : particules et sons"]
    C["Ponder, JEI, Jade"]
  end
  subgraph Serveur
    G["RiftGeneratorBlockEntity : cellules, rotation, états"]
    J["JumpCostCalculator : cellules et rotation"]
    R["AnchorRegistry : identifiants, accès, tiers"]
    P["RiftPortalEntity : détecte la traversée"]
    T["EntityTransit : passagers et objets"]
    W["ShipWarpService : déplace un vaisseau"]
  end
  subgraph Dépendances et config
    S["Sable + Aeronautics"]
    DS["Dimensional Sable"]
    CF["Config serveur (TOML)"]
  end
  A -->|paquets réseau, revalidés| G
  G --> J
  G --> R
  G -->|ouvre la faille| P
  P --> T
  P --> W
  W -->|appelle| DS
  DS --> S
```
*Architecture prévue au départ. Schéma refait à partir de la légende de la page d'origine ; l'architecture réelle est dans [CLAUDE.md](../../CLAUDE.md).*


Le client n'envoie que des intentions (« choisir une ancre », « lancer la charge »). Le serveur les revérifie, calcule le coût, ouvre la faille, puis passe le vaisseau à `ShipWarpService` et les entités isolées à `EntityTransit`.

**Organisation des packages**

- `content` : blocs, entités de bloc, objets, minerai, entités de faille, enregistrés avec le `CreateRegistrate` de Create.
- `anchor` : registre des ancres, clés, scan, règles d'accès et de tiers.
- `kinetics` : volant d'inertie (palier, masses, stockage, restitution), chargeur de cellules et consommation du générateur pendant la charge.
- `jump` : calcul du coût, machine d'états de la charge (`IDLE → CHARGING → OPEN → COOLDOWN`).
- `warp` : `ShipWarpService`, son implémentation Dimensional Sable, `EntityTransit`, instantanés de secours.
- `network` : paquets `SelectAnchorPacket`, `StartChargePacket`, `AnchorSettingsPacket` et `SyncGeneratorPacket`, avec les payloads de NeoForge.
- `client` : radar, écran de l'ancre, aperçu du scan, rendu des failles et des volants, scènes Ponder.
- `compat` : CC: Tweaked, Jade, JEI, Display Link, protections de zones. Chaque module ne se charge que si son mod est présent.
- `data` : génération du minerai dans l'End, recettes, modèles, traductions (français et anglais) et tags.

**Données d'une ancre** : un `record AnchorRecord(UUID id, String code, int tier, ResourceKey<Level> dim, BlockPos pos, int height, UUID owner, AccessMode access, Set<UUID> allowedShips)`. Le serveur les garde dans un `SavedData` global, `AnchorRegistry`, pour que les générateurs les trouvent même si le chunk de l'ancre n'est pas chargé. La clé d'ancre ne porte que l'`id`, dans un data component ; le générateur garde la liste des `id` appris dans son NBT.

## Progression et recettes Create

Le Rift Navigator est un système de **fin de jeu**. Les machines se fabriquent au laiton, mais tout ce qui touche aux cellules demande la matière de l'End. Deux sources l'alimentent : le minerai de faille pour démarrer, puis une ferme de fruits de chorus pour produire en continu.

**Matière première**

| Élément | Machine Create | Ingrédients |
| --- | --- | --- |
| Fragment de faille brut | Minage du minerai de faille | 1 à 2 fragments par bloc, Fortune applicable |
| Poussière de faille, voie minerai | Concasseur | 1 fragment donne 2 poussières, 25 % de chance d'une troisième |
| Poussière de faille, voie chorus | Concasseur | 1 fruit de chorus éclaté donne 15 % de chance d'une poussière. Lent, mais entièrement automatisable avec une ferme de chorus et la cuisson en masse. |
| Noyau de faille | Mixage chauffé | 4 poussières de faille + 1 perle de l'Ender + 250 mB de lave |

**Cellules : une fabrication volontairement longue**

| Élément | Machine Create | Étapes |
| --- | --- | --- |
| Cellule d'énergie | Assemblage séquencé, 3 passes, sur plaque de laiton | déployer un noyau de faille, déployer un tube électronique, déployer une plaque de cuivre, presser. La cellule sort vide. |
| Cellule d'énergie renforcée | Assemblage séquencé, 2 passes, sur cellule d'énergie | déployer de l'obsidienne en poudre, déployer un noyau de faille, verser 250 mB de lave, presser. Puis mixage surchauffé avec 1 fruit de chorus éclaté. |
| Recharge d'une cellule | Chargeur de cellules | 2 poussières de faille par cellule, 8 par cellule renforcée. Rotation : 8 SU par tr/min, 10 s par cellule à 128 tr/min. |

**Machines**

| Élément | Machine Create | Ingrédients |
| --- | --- | --- |
| Générateur de faille | Assemblage séquencé sur boîtier en laiton | mécanisme de précision, noyau de faille, œil de l'Ender, puis presse |
| Émetteur de faille | Assembleur mécanique | boîtier en laiton, 2 poussières de faille, 4 verres teintés, tube électronique |
| Chargeur de cellules | Assembleur mécanique | boîtier en laiton, mécanisme de précision, noyau de faille, 2 plaques de cuivre, arbre |
| Ancre dimensionnelle, tier 1 | Établi | magnétite, noyau de faille, boîtier en laiton, 4 plaques de fer |
| Ancre dimensionnelle, tier 2 | Assemblage séquencé sur ancre tier 1 | œil de l'Ender, cellule renforcée pleine, obsidienne pleureuse, puis presse |
| Clé d'ancre | Établi, sans forme | plaque de laiton + poussière de faille. Copie : clé gravée + clé vierge. |
| Palier de volant | Établi | roulement mécanique, boîtier en laiton, bloc de fer |
| Masse de volant | Établi | 4 plaques de fer + 1 bloc de fer donnent 2 masses |
| Ancre de vaisseau-mère | Assemblage séquencé, 3 passes, sur ancre tier 2 | étoile du Nether, cellule renforcée pleine, élytres, noyau de faille, puis presse à chaque passe |
| Ancre connecteur | Assemblage séquencé, 2 passes, sur ancre tier 2 | Docking Connector de Simulated, mécanisme de précision, cellule renforcée pleine, puis presse à chaque passe (proposition) |

Une cellule coûte cher une seule fois. Ensuite, chaque saut ne dépense que de la poussière et de la rotation au chargeur : une base bien automatisée tourne sur sa ferme de chorus.

Toutes les recettes sont des fichiers JSON de données : un modpack peut les remplacer par datapack ou KubeJS. Chaque machine aura sa **scène Ponder**, l'aide animée de Create : monter le générateur, poser et lier une ancre, construire un volant, recharger des cellules.

## Risques et compatibilité

Le risque principal est la stabilité de Sable : le déplacement de vaisseaux doit être testé avant tout le reste, dès le premier jalon.

| Risque | Conséquence | Parade |
| --- | --- | --- |
| L'API de Sable ou de Dimensional Sable change entre deux versions | Le mod plante ou ne déplace plus rien | Versions exactes épinglées dans `neoforge.mods.toml`, appels isolés dans `ShipWarpService` |
| Plantage du serveur en plein saut | Vaisseau perdu | Instantané sur disque avant le saut, restauré au démarrage suivant |
| Destination dans un chunk jamais généré | Lag, arrivée dans un bloc | Ticket de chargement posé dès le début de la charge, contrôle de l'espace libre avant l'ouverture |
| Vaisseau très grand | Pic de lag au transfert | Volume maximal en config, coût qui grimpe avec le nombre de blocs |
| Abus en multijoueur (fuite en combat, accès aux bases) | Déséquilibre | Temps de recharge, zones interdites en config, compatibilité FTB Chunks / Open Parties and Claims pour refuser une arrivée en zone protégée |
| Mods qui gardent des positions (amarrage, Waystones, câbles) | Liens cassés après le saut | Événement `RiftJumpEvent` publié, comme `SubLevelTransferEvent` chez AeroPortals |
| Vaisseau assemblé avant l'installation de Dimensional Sable | Comportement imprévisible | Message d'avertissement dans l'interface et conseil de réassembler |
| Ancre cassée par un autre joueur | Destination perdue pour tous les vaisseaux qui la connaissent | Seule l'équipe propriétaire peut casser l'ancre ; une ancre disparue s'affiche grisée sur les radars |
| Volant d'inertie posé sur un vaisseau Sable | Rotation du disque ou énergie stockée incohérentes pendant le vol ou le saut | Disque dessiné par le palier plutôt qu'une vraie contraption tournante ; énergie gardée en NBT ; testé dès le jalon 2 |
| Prendre le surplus d'un réseau Create | Le volant vole de la force à d'autres machines et provoque une surcharge | Le volant ne prend que la capacité libre, recalculée chaque seconde ; tests sur des réseaux mixtes |
| Ancre de vaisseau-mère en mouvement | Le vaisseau arrivant percute le vaisseau-mère ou sort trop loin de lui | Hauteur minimale de 30 blocs au-dessus de la boîte englobante du vaisseau-mère ; position relue à chaque tick pendant l'ouverture |

**Compatibilité visée** : Create 6.0.10+, Create: Aeronautics et Simulated 1.2.1+, Sable 1.1.0+. En option : CC: Tweaked, JEI/EMI, Jade, et les clipboards au format Coordboard.

**Licence conseillée** : MIT, comme Dimensional Sable (Sable et AeroPortals sont sous licence PolyForm). Les noms, logos et textures de Create ne doivent pas être repris : le mod se présente comme un addon non officiel.

## Feuille de route

Le développement suit cinq jalons. Chacun se termine par une porte à franchir avant de passer au suivant.

| Jalon | Contenu prévu | Porte à franchir |
| --- | --- | --- |
| 1. Prototype de saut | Projet ModDevGradle, dépendances, ShipWarpService et une commande de test. Mesure du lag et du comportement des contraptions après le saut. | Un vaisseau fait 20 sauts sans perte ni plantage |
| 2. Ancres, générateur et volants | Générateur, émetteur, ancres T1 et T2, clés, scan ; radar et écran de l'ancre ; paquets réseau. Minerai de l'End, cellules, volant d'inertie, coûts, machine d'états, config. | Un saut complet en survie, payé en cellules et en rotation |
| 3. Failles visibles et passagers | Entités de faille, rendu et sons ; EntityTransit pour mobs, objets et joueurs à pied. Changement de dimension, instantanés de secours, RiftJumpEvent. | Test à 4 joueurs, Nether et End compris |
| 4. Progression et finitions | Recettes Create, cellules renforcées, recharge ; textures, modèles, sons, scènes Ponder. Traductions, équilibrage des coefficients. | Une partie de survie, de l'End au saut de 10 000 blocs |
| 5. Compatibilités et publication | CC: Tweaked, Jade, JEI, Display Link, protections de zones. Pages de publication, licence MIT, vidéo. | |


Le jalon 1 passe en premier parce qu'il porte presque tout le risque. Si Dimensional Sable ne déplace pas proprement un vaisseau, on le saura avant d'avoir dessiné la moindre texture.

**Questions ouvertes**

Toutes les questions de conception sont tranchées. Jalon 1 : prototype écrit et validé sur un serveur de test, avec 20 sauts réussis sur 20 entre l'Overworld et le Nether, 7 ms en moyenne. Validé aussi en jeu le 6 décembre 2026, joueur assis et debout sur le pont, et après sauvegarde. Le jalon 1 est terminé. Jalon 2a (réseau d'ancres) vérifié sur un serveur de test puis validé en jeu le 6 décembre 2026 : ancres tier 1 et 2, clé, générateur, émetteur, onglet créatif dédié, saut immédiat vers une ancre avec toutes les vérifications serveur sauf le coût. Le radar est pour l'instant une simple liste. Jalon 2b écrit et vérifié sur le serveur de test le 6 décembre 2026 : minerai de faille dans l'End, fragment brut, cellule d'énergie de 8 UC, 12 logements dans le générateur (entonnoirs acceptés), coût selon la formule ci-dessus. Un saut vide les cellules les moins chargées d'abord. En attendant le chargeur (jalon 4), les cellules pleines viennent du créatif. Jalon 2c écrit et vérifié sur le serveur de test le 6 décembre 2026 : générateur cinétique (arbre le long de son axe), bouton « Charger et sauter » avec barre de progression et « Annuler la charge », palier et masses de volant, configuration serveur (config/riftnavigator-server.toml). Une charge annulée ou interrompue perd la rotation aspirée, jamais les cellules ; une charge en cours survit à un redémarrage. Prochain : scan, radar graphique et alerte d'arrivée.

Jalon 3 terminé et validé en jeu par Luc le 7 décembre 2026 : failles visibles et traversée, faille mortelle hors siège, voyageurs isolés, ancres de l'End gardées par le dragon, ticket de chargement, instantanés de secours et RiftJumpEvent. Prochain : jalon 4 (recettes, chargeur de cellules, cellules renforcées, ancres de vaisseau-mère et connecteur, textures, Ponder, traductions).

Jalon 4, étapes 4a à 4c, écrites et vérifiées sur le serveur de test le 7 décembre 2026 (décisions de Luc) :

- 4a, économie : poussière et noyau de faille, cellule renforcée de 32 UC, chargeur de cellules et toutes les recettes Create du mod, console et émetteurs T2/T3 compris. Le chargeur ajoute 1 UC à la fois : 1 poussière pour 4 UC, 1,25 s par UC à 128 tr/min, 8 SU par tr/min. Entonnoirs et tapis déposent cellules et poussière ; on ne peut sortir que les cellules pleines. Simplification : la cellule renforcée sort directement de l'assemblage séquencé, sans le mixage surchauffé final. La copie de clé se fait à l'établi : une clé gravée et N clés vierges donnent N copies, et l'original reste. Le générateur accepte jusqu'à 12 cellules renforcées.
- 4b, ancre de vaisseau-mère : elle se pose seulement sur un vaisseau et suit sa position. Le portail d'arrivée s'ouvre au moins 30 blocs au-dessus de la boîte englobante du vaisseau-mère, à sa position au moment de la sortie du sous-espace. Un saut vers l'ancre de son propre vaisseau est refusé. Sans nouvelle du vaisseau-mère depuis 5 s, l'ancre est « introuvable » ; elle reste dans les consoles, et le bouton Oublier l'en retire. Recette : assemblage séquencé de 3 passes sur une ancre T2.
- 4c, ancre connecteur : c'est un vrai Docking Connector de Simulated (son code est sous licence MIT ; ses modèles et textures sont réservés, d'où les nôtres) et une ancre. Elle reste toujours déployée et ignore la redstone. Le connecteur de saut du vaisseau est son Docking Connector déployé à la redstone. À l'arrivée, le vaisseau est tourné et placé pour que ce connecteur soit face à l'ancre, à 3 blocs (2 blocs d'écart), puis la liaison est verrouillée aussitôt. Le saut est refusé si l'ancre est occupée, si le vaisseau n'a pas de connecteur déployé, ou s'il faudrait coucher le vaisseau. Lancer un saut détache le vaisseau : l'ancre se rétracte 10 s. Le saut coûte 25 % de plus (config cost.connector). Sur un vaisseau-mère, la fille amarrée suit tous ses mouvements. Recette : assemblage séquencé de 2 passes sur une ancre T2 (Docking Connector, mécanisme de précision, cellule renforcée pleine, presse).
- 5e, zones protégées (8 décembre 2026) : un vaisseau ne peut pas arriver là où le propriétaire de sa console, ni le joueur qui lance le saut, n'a le droit de construire. Sont contrôlés la protection du spawn du serveur et les zones revendiquées (tout mod qui annule la pose de blocs, comme FTB Chunks, plus Open Parties and Claims directement). Le contrôle porte sur tout le volume du vaisseau à l'arrivée, avant le saut et encore à la sortie du sous-espace : une zone revendiquée pendant le transit renvoie le vaisseau au départ, cellules rendues. Les opérateurs passent outre. Motif affiché : « zone d'arrivée protégée ». Config protection : respectClaims, checkSpawnProtection, opsBypass, tous activés par défaut.
- 5a à 5d, compatibilités (8 décembre 2026), toutes optionnelles : Jade (infobulles des machines et des ancres, refus de saut en rouge sur la console), JEI (catégorie « Chargeur de cellules », exemple de copie de clé, pages d'information, objets inachevés masqués), CC: Tweaked 1.120.2 (périphériques rift_console, rift_generator, rift_anchor, flywheel_bearing ; la console peut lancer un saut avec les mêmes contrôles que le bouton ; les ancres sont en lecture seule ; événement rift_jump ; doc dans docs/computercraft.md), Display Link (destination, statut du saut, ancres connues, charge, cellules, code d'ancre, énergie du volant).
- 5f, publication (préparation) : vaisseaux de test sortis du jar (ressources de dev seulement), commandes de test réservées au niveau 4 et désactivées par défaut (option debug.testCommands), métadonnées, README et CHANGELOG en anglais. Restent : logo, captures, pages Modrinth et CurseForge, choix de la version (0.5.0-beta proposée).

Changement du 7 décembre 2026 (demande de Luc, après un essai en jeu) : le Docking Connector de Simulated est remplacé par un **connecteur de faille**, un bloc à nous, et l'ancre connecteur est réécrite sur la même base. Il n'a pas besoin de redstone : deux connecteurs de faille, ou un connecteur et une ancre connecteur, s'amarrent tout seuls dès que leurs faces avant se touchent. Les vaisseaux sont collés coque contre coque, sans espace. Un saut vers une ancre connecteur pose le connecteur du vaisseau contre la face de l'ancre. Lancer un saut détache les connecteurs de faille du vaisseau qui part, tandis que les vaisseaux amarrés à ses ancres connecteur partent avec lui. Un clic droit sur un connecteur le détache à la main ; il ne se raccroche qu'après avoir été écarté. Contrepartie : plus de transfert d'objets ni de fluides entre vaisseaux amarrés. Recette : Docking Connector au-dessus d'un boîtier en laiton entre deux poussières de faille. Il entre dans l'assemblage de l'ancre connecteur à la place du Docking Connector.

Changement du 8 décembre 2026 (Luc) : on garde l'effet du connecteur qui s'allonge, sans bloc vide visible. Deux connecteurs amarrés restent séparés d'un bloc ; chacun sort un bras d'un demi-bloc et les deux bras se rejoignent au milieu. Un saut vers une ancre connecteur arrête le vaisseau à un bloc de la face de l'ancre. **Flotte** : la console a un onglet « Flotte et amarrage » qui montre à quoi le vaisseau est amarré, son vaisseau-mère et ses vaisseaux fille. Depuis la console de la mère, on lie un vaisseau amarré à l'une de ses ancres connecteur, on le délie, ou on le **rappelle** : la fille charge un saut vers une ancre connecteur libre de la mère et le paie avec ses propres cellules ; elle doit être chargée et son générateur doit tourner.

Reste au jalon 4 : rendu animé du générateur et des volants, scènes Ponder, traductions.

### Jalon 6 : The Rift, dimension de la faille (décisions de Luc, 19 décembre 2026)

Le jalon 6 ajoute The Rift (riftnavigator:rift), une dimension où l’on n’entre pas volontairement la première fois : un saut peut échouer et y jeter le vaisseau en naufrage. Le vaisseau reste cloué au sol jusqu’à ce qu’on ait fini la dimension. Pour en sortir, il faut partir d’un village en ruine, survivre, construire les machines du « Rift Create » et vaincre des donjons. Au bout du parcours, deux objets majeurs : le protecteur de faille, qui empêche le naufrage, et l’ancre de The Rift, qui permet d’y retourner exprès. C’est le plus gros jalon du mod, découpé en neuf étapes.

**Le naufrage.** Chaque saut a une petite probabilité d’échouer (décision de Luc : 2 % au départ, puis la probabilité, commune à tout le serveur, augmente de 1 % à chaque saut, quel que soit le joueur qui saute, jusqu’à 50 % au plus ; elle reste gelée pendant une expédition et revient à 2 % quand l’équipage a quitté The Rift ; tous les sauts font monter la probabilité, même les petits sauts et ceux d’un vaisseau sans équipage (rappels de flotte) ; tout saut avec un équipage peut échouer, émetteur T3 compris, mais un vaisseau sans équipage ne fait jamais naufrage (décision de Luc, 23 décembre 2026) : seul le protecteur de faille protège ; la console montre une jauge vague, « faille calme / instable / très instable », sans pourcentage exact). Le vortex vire au rouge, puis le vaisseau descend sur l’aire d’écrasement de l’île de crash. Rien n’est cassé, mais le vaisseau est posé au sol et ne peut plus voler du tout : propulsion et sustentation n’ont plus d’effet, il reste fixé à l’île. Ainsi on ne peut pas s’en servir pour se déplacer dans The Rift avant de l’avoir finie. Ses cellules sont vides et aucun saut n’est possible. La console l’annonce clairement (« Saut dévié : naufrage dans The Rift »). Les vaisseaux amarrés suivent le vaisseau qui saute et sont cloués avec lui. Tous les joueurs assis à bord s’écrasent ensemble ; ceux qui sont debout meurent au départ, comme pour tout saut (sauf avec un émetteur T3). Un joueur déconnecté à bord suit le vaisseau : il se reconnecte dans The Rift, ou au point de sortie si l’expédition s’est terminée entre-temps. Une option de la config serveur (activée par défaut) permet de couper les naufrages ; le protecteur et l’ancre de The Rift restent fabricables.

**Seulement après le dragon** (décision de Luc, 23 décembre 2026). Aucun saut ne peut échouer tant que le dragon de l’End n’a pas été vaincu. Après sa mort, la Créature de la faille ouvre son œil en haut de l’écran et parle une fois à chaque joueur. Elle annonce les failles naturelles si elles sont activées, sinon qu’un saut finira un jour chez elle. L’avertissement en clair dans le chat sur les sauts viendra avec le naufrage.

**La voix du boss final** (décision de Luc, 23 décembre 2026). La Créature de la faille parle aussi, une seule fois par joueur, à la première entrée dans The Rift, à la première mort là-bas, aux premiers pas dans l’abîme, au premier retour chez soi et à la première victoire sur chacun des quatre boss. Vaincue, elle ne reconnaît pas sa défaite et se vante d’être infinie : on n’a battu qu’un fragment d’elle, et chaque donjon de l’abîme a le sien. Pendant la scène, le joueur est figé et ne prend pas de dégâts ; ses gadgets (grappin, planeur, perles) sont coupés et reviennent à la fin (27 décembre 2026). Les scènes de victoire seront branchées avec les boss (étape 6f).

**Les cinématiques** (décision de Luc, 27 décembre 2026, à valider en jeu). En plus de l’ouverture de la porte du donjon, la caméra quitte le joueur à cinq occasions : le réveil de chaque Gardien, la mort du premier (il s’effondre, la grille de la bibliothèque tombe, puis la caméra va jusqu’à la tombe des cryptes, pour que l’on comprenne qu’il faut y aller), la première arrivée à pied dans The Rift, le premier passage d’une faille à bord d’un vaisseau, et le naufrage vu du dehors. Chaque scène se joue une fois par joueur, sauf le naufrage, montré à chaque fois. Devant un Gardien, si un seul joueur du groupe ne l’a pas vue, tous la voient, et le combat attend la fin. Pendant une scène, les joueurs sont figés et protégés ; chacun peut la passer en maintenant Échap.

**D’autres cinématiques à venir** (demande de Luc, 27 décembre 2026). Les prochains éléments importants auront aussi la leur : par exemple l’éveil et la mort de chaque boss, l’ouverture des donjons des cristaux et de l’abîme, la réparation de la porte de faille, la balise de retour et la libération du vaisseau. Chacune sera proposée avec l’étape concernée. Une scène de victoire se termine en montrant où aller ensuite.

**Aucun vol dans The Rift** (décision de Luc, 23 décembre 2026). Élytres, jetpacks, vol donné par d’autres mods, montures volantes d’autres mods et vaisseaux de Create: Aeronautics, même assemblés sur place, n’y volent pas. Restent permis les déplacements propres à la dimension : raie à monter, planeur et grappin.

**Retrouver le vol** (idée de Luc, 23 décembre 2026, à faire à l’étape 6f). La Créature de la faille, boss final, donne un objet qui lève l’interdiction de voler dans The Rift une fois consommé. Le déblocage est par joueur (décision de Luc) et définitif pour celui qui le consomme. Décisions de Luc du 24 décembre 2026 : un vaisseau vole si son propriétaire est débloqué ; le boss donne un objet par joueur présent au combat ; un vaisseau naufragé peut de nouveau bouger dès qu’un premier boss de l’abîme est vaincu, sans attendre la balise de retour.

**La balise de détresse.** Tout joueur qui entre dans The Rift reçoit une balise de détresse. En l’activant, il appelle les autres joueurs : les deux ancres du saut raté (celle de départ, si le vaisseau partait d’une ancre, et celle d’arrivée visée) deviennent des points d’entrée à sens unique vers l’île de crash (décision de Luc) : l’écran de ces ancres gagne un bouton qui ouvre un portail, franchissable seulement à pied (aucun vaisseau). Il n’y a pas de limite de temps : on peut rejoindre l’expédition n’importe quand tant qu’elle dure. On ne revient pas par là.

**Une expédition à la fois, et pas de triche.** The Rift n’accueille qu’un naufrage à la fois : tant qu’une expédition est en cours, aucun autre saut ne peut échouer (la probabilité de naufrage tombe à zéro), donc aucun autre vaisseau ne peut s’y écraser. Elle se termine quand l’équipage sort par la balise de retour. Si des joueurs quittent The Rift sans l’avoir finie (téléportation, commande, bug exploité), l’expédition est annulée et un vaisseau peut de nouveau y faire naufrage. The Rift n’est jamais effacée (décision de Luc, 22 décembre 2026) : les bases des autres joueurs restent en place.

**L’île de crash.** Elle n’est pas générée au hasard : c’est toujours la même île, faite à la main (structure NBT : base générée par un script de Claude, retouchée en jeu par Luc, puis exportée ; de même pour le village), grande, avec une aire de réception immense (environ 128 × 128) pour le vaisseau qui s’écrase et du relief pour ne pas faire trop plat. L’aire ne doit pas avoir l’air d’une aire : en arrivant, on doit croire à une île naturelle (clairière, plateau, cuvette). Un vaisseau trop grand pour l’aire ne fait jamais naufrage : son saut se passe normalement et ne fait pas monter la probabilité, qui attend un vaisseau de taille valide. Sur la même île, à environ 80 blocs, un village en ruine se voit depuis l’aire : c’est le point de repère et la base de l’aventure.

**Le village en ruine.** Point de départ de l’aventure, il contient le nécessaire pour survivre : lits, puits, champs à remettre en état, coffres de vivres et d’outils simples. Son entrepôt abrite un condensateur de faille en panne, déjà posé, qu’on répare avec ce qu’on trouve sur l’île et dans le village : c’est la première source d’énergie du Rift Create, et les conduits se fabriquent ensuite. Un joueur qui meurt dans The Rift réapparaît au village (ou à son lit, s’il en a posé un dans The Rift) et garde son inventaire (décision de Luc) : la mort ne le fait jamais sortir de la dimension. Le village est désert : pas de villageois ni de PNJ. Ce sont des journaux et des notes d’anciens naufragés, répartis dans les maisons, qui racontent l’histoire et guident le joueur ; les progrès servent de fil conducteur (onglet dédié « Naufragé », environ 12 progrès, du naufrage à la sortie).

**Le Rift Create.** Une gamme de machines équivalentes à celles de Create, qui fonctionnent avec les cellules d’énergie de faille au lieu de la rotation. L’énergie circule par des conduits entre les machines. Elle se compte en UC, la même unité que les cellules et les sauts ; une batterie de faille remplie de cellules sert de réserve au réseau (décision de Luc). Les conduits se posent bloc par bloc, comme des câbles, sans perte ; leur débit dépend de leur niveau (conduits de meilleur niveau plus tard dans le parcours). En fin de parcours, des convertisseurs relient les deux systèmes dans les deux sens (rotation vers énergie de faille et l’inverse), avec une perte d’environ 25 %. Les machines de rift lisent les recettes de Create (donc aussi celles des addons qui en ajoutent) en plus des nôtres. Les objets entrent et sortent par des entonnoirs et coffres vanilla (et les entonnoirs et tapis de Create une fois le convertisseur obtenu) : pas de logistique propre au Rift Create. Chaque machine demande son plan : les plans de base (condensateur, conduits, batterie) sont au village, les autres dans les ruines et les donjons. Chaque machine montre dans son design qu’elle consomme de l’énergie de faille (cristal qui pulse, lueur violette, particules quand elle travaille). Le Rift Create marche aussi hors de The Rift : en fin de parcours, on peut bâtir des usines de rift, une façon alternative d’utiliser Create. Proposition de départ :

| Machine | Équivalent Create | Rôle |
| --- | --- | --- |
| Condensateur de faille | Chargeur + moteur | Capte la faille ambiante (petit flux gratuit, plus fort dans les champs de cristaux) et brûle poussière ou cristaux de faille pour un gros flux, sans rotation : la base de tout le système |
| Conduit de faille | Arbre de transmission | Relie le condensateur aux machines et partage l’énergie |
| Broyeur de faille | Meules, concasseur | Broie minerais et pierre de faille (andésite, gravier, poussières) |
| Presse de faille | Presse mécanique | Plaques, compactage |
| Mélangeur de faille | Mélangeur + brûleur à blaze | Mélange avec chauffe intégrée : remplace le brûleur à blaze, absent de The Rift |
| Foreuse de faille | Perceuse mécanique | Extraction automatique dans les îles |
| Atelier de faille | Établi mécanique, assemblage séquencé | Pièces de la balise de retour, de l’émetteur, des objets majeurs |

**Progression en survie (23 décembre 2026, testé par Claude, à valider en jeu par Luc).** Tout ce que demandent les machines se trouve maintenant dans The Rift. Les deux coffres de l’entrepôt donnent à coup sûr deux cristaux de faille (réparation du condensateur) et deux noyaux de faille (batterie, puis broyeur). Le mélangeur fait ensuite des noyaux sans perle de l’Ender ni lave : 4 poussières de faille, 1 cristal de faille, 2 cristaux de braise. Le broyeur tire de l’andésite des pierres concassées de The Rift et du quartz du sable et du grès de cristal. Les pierres concassées de The Rift servent au four, aux outils de pierre et au piston. La presse compacte aussi 4 ou 9 objets identiques, et l’atelier fait les assemblages séquencés de Create qui ne demandent pas de fluide.

**Le reste du monde.** Au-delà de l’île de crash et du village, The Rift est générée procéduralement : des îles flottantes de pierre de faille dans un vide violet, entre Y 40 et Y 200, sans limite de taille (comme le Nether, décision de Luc) ; tomber dans le vide tue. Les îles ordinaires sont grandes et assez rapprochées pour passer de l’une à l’autre sans vaisseau en début de partie (style « grandes îles », choisi par Luc le 21 décembre 2026), avec des îlots dans les passages ; elles forment toutes un seul biome, les îles de faille (arbres de faille, de brume et de crépuscule, eau, minerais courants). Les quatre biomes à donjons sont de très grandes îles, de la taille de l’île de crash (environ 800 blocs) : les récifs de faille (accueillants, premier donjon), la forêt pétrifiée (arbres de cristal, bois rare, ambiance figée), les champs de cristaux (grappes lumineuses, minerai de faille riche) et l’abîme (brume, créatures, gros donjons). Il y en a une par zone d’environ 2 000 blocs de côté, à une position et avec un biome tirés au hasard (décision de Luc), aucune à moins de 1 300 blocs de l’aire d’atterrissage ; les îles ordinaires s’écartent de leurs côtes. Le ciel reprend l’esprit du sous-espace retiré (lueur violette, pas de soleil) mais doit vivre et bouger (demande de Luc : le premier ciel semblait peint) : mer de nuages qui défile loin dessous, couche de nuages au-dessus avec un vrai effet de profondeur, grand tourbillon de faille qui tourne dans le ciel, aurores qui ondulent, traînées et éclats en mouvement. À la place du jour et de la nuit, la faille pulse : elle alterne des phases calmes et des phases sombres où les créatures hostiles sont plus nombreuses et où l’on peut dormir pour passer la phase. Des tempêtes de faille, rares et dangereuses, réduisent la visibilité et lancent des éclairs de faille qui blessent mais rechargent les cellules laissées à l’air libre. Tout ce qu’il faut pour vivre en autonomie y existe : bois, eau, nourriture, fer, cuivre, zinc, or, redstone, lapis, combustible, minerai de faille. Le diamant ne se trouve que dans les donjons.

**L’histoire** (décision de Luc, 29 décembre 2026). La Créature de la faille s’ennuie. Elle enlève des morceaux de mondes, avec les créatures qui y vivent, et attire des gens chez elle pour se divertir. Les boss sont ces créatures enlevées avec leur biome : elle nous fait d’abord affronter l’Ermite des lagons, puis le Gardien sylvestre. Exception, la Reine des éclats : elle a choisi de rejoindre la Créature et pourra avoir de vrais dialogues. Voyant qu’on est fort, la Créature nous envoie vers elle. La Reine battue, elle nous invite sur ses îles, l’abîme, pour nous rencontrer en personne. On ne la voit jamais entière : des morceaux de son corps passent par des failles pour attaquer, et ce qu’on bat n’est qu’un fragment d’elle. Remplace l’ancienne idée d’une Reine dont le chant gardait la Créature endormie.

**L’origine des biomes** (décision de Luc du 27 décembre 2026). Pour se divertir, le boss final de The Rift arrache des morceaux de mondes et les enferme dans le sien. Les récifs étaient autrefois un fond marin, aujourd’hui presque sans eau : cela justifie le temple aquatique du premier donjon. Le biome est refait en fond marin (codé le 27 décembre 2026, pas encore vu en jeu) : une grande mer garantie, d’autres au hasard d’un récif à l’autre, et sept créatures à lui. La forêt pétrifiée était une forêt ; l’origine des autres biomes sera décidée plus tard : [récifs, ancien fond marin](09-biome-recifs-fond-marin.md).

**Les donjons.** Quatre types de donjons, un par biome d’île géante, à faire dans cet ordre : récifs de faille, forêt pétrifiée, champs de cristaux, abîme (décision de Luc, 25 décembre 2026), de difficulté croissante, gardés par des créatures de The Rift. Chacun se termine par un coffre qui donne une pièce du parcours. Chacun a son boss : l’Ermite des lagons (récifs), le Gardien sylvestre (forêt pétrifiée), la Reine des éclats (champs de cristaux) et la Créature de la faille, boss final (abîme). Comme dans l’Aether, ils sont générés au hasard et en nombre illimité dans tout le monde : chaque donjon a son propre boss, et il suffit d’explorer pour en trouver un autre (décision de Luc). Une boussole de faille, donnée par la malle du refuge, pointe vers l’étape suivante de chaque joueur : temple caché, forge du village, donjon des récifs le plus proche, puis donjon de la forêt le plus proche. Dans un monde neuf, l’île géante la plus proche du départ est toujours un récif et sa plus proche voisine une forêt pétrifiée (choix de Luc, 29 décembre 2026) ; les autres restent au hasard. Revenir dans The Rift une fois fini, c’est donc retrouver ses usines et chercher de nouveaux donjons. Pour ouvrir la salle finale de chaque donjon, il faut réparer un mécanisme et l’alimenter en énergie de faille (décision de Luc) : on doit donc venir avec du Rift Create. Les blocs du donjon sont incassables tant que son boss est vivant (décision de Luc, 24 décembre 2026). Chaque donjon donne un fragment de la balise de retour (quatre en tout) et un plan : la forêt pétrifiée le broyeur, les champs de cristaux le mélangeur et l’atelier, l’abîme le cœur de la faille (répartition provisoire, à revoir à l’étape 6j) ; c’est le boss de chaque donjon qui les lâche. Des épaves d’autres vaisseaux (blocs fixes) donnent du butin et des indices.

**Règle d’apprentissage (décision de Luc, 26 décembre 2026).** Dans les quatre donjons, chaque énigme de la salle du boss principal est d’abord présentée, en plus simple, dans une salle obligatoire du donjon : une seule chose à comprendre, sans boss, presque sans danger et sans texte d’explication. Les versions améliorées des boss n’y ont pas droit : leurs mécaniques se découvrent pendant le combat, pour la difficulté, et aucune salle ne doit les dévoiler. À faire : retravailler le donjon de la forêt pétrifiée, déjà codé, pour y appliquer cette règle.

**Biomes fermés : le regard (décision de Luc, 27 décembre 2026 ; codé et testé au serveur, à voir en jeu).** Au départ, la forêt pétrifiée, les champs de cristaux et l’abîme sont fermés à chaque joueur : dès qu’on y entre, un œil naît dans le ciel et s’ouvre, puis une faille rejette le joueur au bout de 10 secondes sur une île extérieure, sans dégâts ni perte ; la musique se tait. Vaincre un boss ouvre le biome suivant à tous les joueurs présents au combat. Détail : [biomes fermés](10-biomes-fermes.md).

**Le donjon des récifs** (décision de Luc, 25 décembre 2026). Les récifs de faille reçoivent un donjon majeur, le premier des quatre à faire, donc le plus facile. Il donne son propre fragment, et il en faut maintenant quatre pour la balise de retour. Comme les autres, il n’apparaît que sur une île jamais explorée. Son concept plaît à Luc, qui le veut plus vaste et plus imposant, avec un deuxième boss amélioré comme dans la forêt (26 décembre 2026). Pas encore codé.

*Conception validée par Luc le 26 décembre 2026, pas encore codée : il fera signe pour commencer* ([donjon des récifs](08-donjon-recifs.md)) : 280 × 280 blocs sur 190 de haut environ. Un colosse de 100 blocs verse l’eau d’un lac où dort un temple ; une ville en ruine et des jardins l’entourent. Quatre ailes (24 salles) cachent chacune une vanne ; chaque vanne fermée fait baisser l’eau d’un étage, et le lac vide ouvre l’arène, suspendue au-dessus du vide. Boss : l’Ermite des lagons (200 PV), un bernard-l’ermite géant qui porte un temple. Deuxième boss, facultatif, après la première victoire : l’Ermite des profondeurs (400 PV), dans une citerne sous le lac ; sa coquille est une cloche, que l’on fend en sonnant celles de la salle. Sa défaite ouvre un jardin de coquillages dont les récoltes reviennent. Les énigmes de l’Ermite des lagons sont d’abord présentées, en plus simple, dans des salles obligatoires ; celles de l’Ermite des profondeurs se découvrent en combat. Le plan de machine que donne ce donjon sera choisi à l’étape 6j. Dans les nouveaux mondes, l’île géante la plus proche de l’île de crash sera, dans l’idéal, toujours une île de récifs (accord de Luc).

*Réalisé à l’étape 6f (24 décembre 2026, vérifié au serveur, à valider en jeu par Luc) :* le donjon de la forêt pétrifiée, un par île géante de forêt, 200 × 190 blocs sur 75 de profondeur ([proposition validée](04-donjon-foret-proposition.md)). Arbre mort géant, grande caverne, quatre quartiers qui cachent chacun une pièce du mécanisme, temple, grande porte et arène. Le Gardien sylvestre a 250 PV, plus 50 % par joueur supplémentaire jusqu’à quatre joueurs, puis fixe au-delà (règle de Luc du 27 décembre 2026 pour tous les boss : donjons conçus pour quatre joueurs au plus), et lâche un fragment par combattant, le plan du broyeur, de l’écorce et de l’alliage. Si tous les joueurs partent 30 secondes, le combat recommence de zéro. Une île déjà explorée n’en reçoit pas.

*Deuxième version (24 décembre 2026, à valider en jeu par Luc ; [plan validé](05-donjon-foret-evolution.md)) :* à 75 % et 50 % de vie (seuils du 26 décembre 2026), le Gardien devient invulnérable, garde ses racines et envoie des mini golems, jusqu’à ce que les joueurs résolvent une énigme dans une salle qui s’ouvre sur le côté. L’arène se verrouille 20 secondes après son réveil, avec un message. On y descend par un puits aux engrenages de Create. Les indices sont dans des notes du donjon, jamais dans la voix du boss final.

*Combat durci (24 décembre 2026, demandes de Luc, vérifié au serveur et filmé, à valider en jeu par Luc) :* entre les deux énigmes (phase échangée avec la dernière à la demande de Luc, 26 décembre 2026 ; plus aucun conseil à l’écran au premier combat), le Gardien est immortel et seule une charge dans un pilier debout le blesse ; il en faut quatre ou cinq, sur douze. De loin, il lance des salves d’éclats et des rochers. À partir de la phase 2, un souffle annoncé 5,5 secondes à l’avance blesse tous ceux qui ne sont pas derrière un pilier. Les énigmes durent 45 secondes au plus : passé ce délai, la salle rejette les joueurs et le Gardien reprend 10 % de sa vie. Les tempêtes de faille ne se sentent plus sous terre et cachent les îles lointaines.

*Salles utiles et deuxième Gardien (25 décembre 2026, demandes de Luc, vérifié au serveur, à valider en jeu par Luc) :* après la première victoire, le tombeau des cryptes ouvre un escalier vers trois salles réunies : une mine à filons, une bibliothèque d’enchantement et un atelier oublié. Un deuxième Gardien, facultatif, y attend, machine abandonnée que l’on réactive au levier : 500 PV, nouvelles attaques, texture rouge. Huit bobines le rechargent et doivent être coupées à temps ; en phase finale, il faut en rallumer une et l’y faire charger. Le vaincre ouvre la grille scellée de la mine et donne un coffre par combattant.

Dans le temple, la grande porte est dans l’axe du grand escalier, derrière le cœur, et se défait en anneaux quand l’énigme est résolue. Un levier au fond de chaque quartier rallume une des quatre sources du temple ; il faut ensuite tourner des morceaux de conduit pour relier chaque source au cœur. Ni pièce, ni batterie, ni cellule : les coffres ne contiennent que du butin (demande de Luc du 24 décembre 2026). Après la victoire, la forge des prisons fabrique l’équipement en écorce pétrifiée à partir de celui en cristal de faille. Le parcours complet est dans la [soluce du donjon](06-donjon-foret-soluce.md).

**Boucliers et arcs (26 décembre 2026, demande de Luc, à valider en jeu).** Un bouclier et un arc en cristal de faille (fabriqués à l’établi, se réparent dans The Rift), les mêmes en écorce pétrifiée (atelier ou forge des prisons, ralentissent l’adversaire 3 secondes) et une flèche de cristal qui vole plus droit. Face aux deux Gardiens, une flèche fait la moitié de ses dégâts sur le cœur ; leur coup au sol et leur charge sont parés, mais le bouclier tombe 5 secondes et le joueur recule.

**Les créatures.** Dix-huit créatures (demande de Luc du 19 décembre 2026 ; noms provisoires, concept arts voxel dans le dossier du projet pour le futur fil Blockbench). Cinq passives : le glaneur (récifs, viande), la luciole de faille (nuées lumineuses en phase sombre), le poisson de faille (eau de faille, se pêche), le piaf des nuages (niche dans les nuages, œufs) et la tortue de cristal (forêt pétrifiée, éclats de cristal). Une neutre, la raie de faille, monture volante à apprivoiser et seller. Neuf hostiles, trois par biome à donjon : forêt pétrifiée (sentinelle pétrifiée, ronce de cristal qui jaillit du sol et immobilise, larves d’écorce en groupe), champs de cristaux (essaim d’éclats, arpenteur prismatique qui grimpe partout, tireur de cristal qui flotte et tire de loin) et abîme (rôdeur de l’abîme caché dans la brume, méduse du vide dont les filaments font léviter, ombre déchirée qui se téléporte par petites failles). Quatre boss, un par type de donjon : l’Ermite des lagons (récifs de faille), le Gardien sylvestre (forêt pétrifiée), la Reine des éclats (champs de cristaux) et la Créature de la faille, boss final de l’abîme, qu’on ne voit jamais entière : des morceaux de son corps passent par des failles pour attaquer le joueur.

**Planeur et grappin dès l’île de départ : la forge éteinte et le temple caché** (décisions de Luc, 27 décembre 2026 ; codé et testé au serveur, à valider en jeu). La forge de braise de l’atelier du village est froide. Pour la rallumer, il faut le cœur de braise, gardé dans un temple caché dans la montagne au nord-ouest de l’île de crash : un visage géant sculpté dans la falaise, au bout d’une gorge. Pas de boss. Quatre ailes, dans l’ordre voulu, apprennent chacune une chose : les nuages, une flamme à porter de brasero en brasero, les veilleurs de pierre et le souffle. Aucune énigme n’est reprise d’un donjon (règle de Luc) ; montrer les signes des boss reste permis. Elles rallument quatre feux, qui ouvrent la descente vers le cœur. Au sommet, le feu court de brasero en brasero jusqu’au village. La forge rallumée fabrique pour toujours, sans énergie, le planeur (6 toiles de dirigeable, 4 bâtons, 2 ficelles) et le grappin (6 lingots de fer, 3 de cuivre, 2 ficelles), et rien d’autre. Leurs anciennes recettes sont retirées. Dans un monde déjà commencé, un administrateur l’ajoute, ou met à jour l’ancien temple, avec `/rift temple build`. Version 2 (même jour, après la première visite de Luc) : intérieur redessiné avec 22 blocs à lui, plus de statues ni de dents, chemin qui part du nez du dirigeable et passe loin de l’aire de crash, salle du cœur dans une lanterne de verre visible d’en bas mais fermée du dehors pour toujours. Après la visite suivante (même jour) : porte colossale dans la bouche du visage, qui s’ouvre à l’arrivée des joueurs ; une cinématique à l’entrée et une pour la montée finale, qui dépose le joueur un tour sous le sommet ; épreuves plus longues dans les quatre ailes (trois feux au-dessus des nuages, cinq braseros à garder allumés ensemble, trois sceaux que seul le marteau d’un veilleur rallume, trois braises que le souffle du masque enflamme). Après l’essai du 28 décembre 2026 (Luc ne comprenait pas quoi faire dans plusieurs salles) : des étincelles montent au-dessus de chaque objectif, des braises au sol devant chaque vasque comptent ce qui est fait, le premier veilleur montre lui-même qu’il faut attirer son marteau sur un sceau, et l’épreuve finit dès les trois sceaux allumés ; la flamme se porte sur un flambeau qui se consume ; vraies portes ornées à deux vantaux. Dans la coupole (accord de Luc), prendre le cœur fait tomber les deux ponts : on se bat sur l’île au-dessus du vide, les nuages rattrapent qui tombe et permettent de remonter, et après la victoire on sort en plongeant dedans. Les ponts reviennent quand la salle est vide depuis trente secondes. Images : `blockbench/dungeons/proposition_temple`.

*Deuxième essai de Luc (28 décembre 2026), codé et testé au serveur, à revoir en jeu.* Le flambeau se prend éteint sur un support et s’allume, comme chaque brasero, d’un clic droit. Le son de réussite vient de la vasque du fond de l’aile. Dans la salle des nuages, il faut rebondir pour avancer. La salle du bas est plus dure : cinq veilleurs, et leurs coups repoussent. Quand la quatrième vasque brûle, une scène montre le grand foyer de la nef qui prend, puis la porte qui s’ouvre. Dans la coupole, un vrai escalier longe le mur. Au sommet, la scène montre ensuite le village et sa forge froide, et le cœur se met à briller.

*Troisième essai de Luc (28 décembre 2026 au soir), codé et testé au serveur, à revoir en jeu.* Le flambeau tient 30 secondes en marchant, et chaque aile où l’on en porte un a un support et un feu qui brûle. La salle du bas devient une vraie épreuve, faisable seul en tenue de naufragé : les statues abattues se reforment jusqu’à sept (trois de plus par joueur), s’embrasent à la moitié, et le feu jaillit sous les pieds entre deux souffles. Dans la coupole, les quatre veilleurs se lèvent ensemble dès deux joueurs, deux par deux pour un joueur seul ; les nuages ne reviennent que pour un joueur tombé. Le grand feu de la nef et du sommet est un vrai volume.

**Se déplacer d’île en île** (décision de Luc, 20 décembre 2026). Le vaisseau étant cloué au sol, la mobilité progresse avec le parcours. Au début : arches de roche et ponts en ruine autour de l’île de crash, nuages-tremplins, et un planeur de faille, qui profite de la gravité faible, et un grappin de faille pour s’accrocher aux îles proches, tous deux fabriqués à la forge du village. Au milieu : la raie de faille apprivoisée. À la fin : des portes de faille trouvées en ruine, à réparer et alimenter en énergie, pour voyager vite entre les îles déjà visitées. Pas d’esquif volant. Rien de tout cela ne dépend de Sable.

**Version indépendante** (demande de Luc, 20 décembre 2026). À terme, The Rift sortira aussi seule, comme simple addon de Create, sans Create: Aeronautics, Sable ni Dimensional Sable. Tout ce qui est propre à la dimension (monde, créatures, Rift Create, donjons, déplacements) doit donc marcher sans le module de navigation, qui reste séparé dans le code depuis le renommage. Ce qui dépend des vaisseaux (naufrage, vaisseau cloué au sol, ancres, balise de détresse, sortie par saut, protecteur, ancre de The Rift) a besoin d’un équivalent dans la version indépendante. Entrée (décision de Luc) : de rares failles naturelles s’ouvrent dans le monde et aspirent qui passe, une fois le dragon de l’End vaincu (réglage de config pour les serveurs sans End). Les failles naturelles restent dans la version avec Create: Aeronautics, désactivées par défaut (décision de Luc). Sortie : la balise de retour ramène le joueur là où il est entré, ou à son lit. L’ancre de The Rift devient un portail à construire pour revenir volontairement.

**The Rift sans Create (22 décembre 2026) : retiré du mod, gardé de côté.** Un mode jouable avec NeoForge seul a été écrit et testé, puis retiré le même jour à la demande de Luc. Create, Aeronautics, Sable et Dimensional Sable restent donc obligatoires. Seuls l’alliage de faille (fer, cuivre, poussière de faille), utilisé par les machines, et les étapes ci-dessous sont restés. Détails du mode retiré : [plan du changement](11-the-rift-sans-create.md).

**Identité des biomes** (décision de Luc, 21 décembre 2026, après une exploration où tous les biomes se ressemblaient ; niveau visé : la Twilight Forest, sans la copier). Chaque biome a son relief, son sol, sa végétation, son ambiance et un repère visible de loin. Les îles ordinaires gardent le sol de l’île de crash (herbe de Luc ; correction de Luc du 21 décembre 2026). Récifs de faille (biome à part entière, accueillant) : îlots, arches de pierre moussue, cascades qui tombent dans le vide, racines pendantes sous les îles, arbres de brume, ciel clair et chaud ; sol en mousse dorée (les illustrations priment, décision de Luc). Forêt pétrifiée (morte et silencieuse) : relief plat et bas, aiguilles de pierre, cendre de faille sur ardoise de faille, arbres d’os sans feuilles avec éclats de cristal, géants pétrifiés (troncs 3 x 3 de 30 blocs) et troncs couchés, brouillard gris-bleu, cendre qui tombe. Champs de cristaux (éblouissant) : terrasses en pierre en strates roses et blanches, canyons, sable de cristal, flèches de cristal penchées de 20 à 30 blocs, géodes ouvertes, ciel turquoise et rose, carillons. Abîme (menaçant) : île percée de gouffres bordés de rouge qui donnent sur le vide, mousse d’abîme noire veinée de rouge lumineux, champignons pulsants géants, vrilles pendantes, presque nuit, brouillard très court, battements sourds. Le relief propre à chaque île géante passe par la fonction de densité des îles géantes, qui connaît déjà leur type. Références : concept/the_rift_biomes_v1.png, textures/planche_biomes_v1.png.

**Génération des îles** (étape 6a, décembre 2026). Les îles ordinaires forment le biome « îles de faille » : sol de l’île de crash (herbe de faille), arbres de faille et de crépuscule, arches rares. Les récifs sont le quatrième type d’île géante (collines, pitons, arches moussues, cascades), soit un quart des îles géantes. Position, biome et relief des îles géantes sont tirés de la graine du monde. Une zone vide ronde entoure l’île de crash. Chaque biome a ses ruines : 23 structures, avec des coffres propres au biome. Toutes les îles ont des réseaux de grottes, et le dessous des îles géantes est épais et irrégulier. Les minerais suivent la difficulté : îles ordinaires, puis récifs, forêt, cristaux et abîme ; environ 30 % des filons se voient sur les parois.

**La sortie.** Avec les 4 fragments des donjons (un par type), le cœur de la faille et 8 cellules pleines, à l’atelier de faille, on fabrique une balise de retour, qu’on pose sur le vaisseau. Le vaisseau, lui, est déjà libéré par la victoire sur un premier boss de l’abîme (décision de Luc, 24 décembre 2026). La balise permet un saut hors de The Rift vers l’ancre que visait le saut raté (décision de Luc) : le vaisseau finit le voyage prévu. Si cette ancre a disparu entre-temps, il ressort à son ancre de départ, ou à défaut au point de réapparition du monde d’origine. La balise se consume à la sortie.

**Les deux objets majeurs.**

- Protecteur de faille : bloc posé sur le vaisseau qui forme un bouclier pendant le saut. Tant qu’il est actif, un saut ne peut plus finir en naufrage. Il ne consomme rien : c’est un objet rare de fin de parcours, gratuit une fois obtenu (décision de Luc). Son plan se débloque à la première sortie de The Rift ; chaque protecteur demande un cœur de la faille, donc une nouvelle victoire sur le boss. Il montre un dôme pendant le vortex.
- Ancre de The Rift : ancre spéciale qui force le passage vers The Rift. Elle permet d’y retourner volontairement, ou d’y envoyer un ami au secours d’un vaisseau échoué. Un vaisseau arrivé ainsi n’est pas cloué au sol. Elle se pose n’importe où hors de The Rift (décision de Luc) ; son code spécial mène dans The Rift (île de crash ou point choisi).

**Ordre de réalisation.** Les étapes se font dans l’ordre, chacune finie et validée avant la suivante (décision de Luc).

| Étape | Contenu | Vérification |
| --- | --- | --- |
| 6a | Dimension, biomes, génération d’îles, ciel ; île de crash et village en ruine (structures NBT) | Serveur : génération sans erreur, structures placées |
| 6b | Naufrage : probabilité, vortex rouge, arrivée sur l’aire, vaisseau cloué au sol, sauts bloqués, balise de détresse, une expédition à la fois, annulée si on sort sans finir | Serveur : naufrage forcé par commande de test, vol et sauts refusés |
| 6c | Rift Create, énergie de base : condensateur, conduits, cellules ; entrepôt du village | Serveur, puis en jeu par Luc |
| 6d | Rift Create, machines : broyeur, presse, mélangeur, foreuse, atelier | En jeu par Luc |
| 6e | Ressources procédurales, arbres, plantes, créatures passives, recettes | Serveur : butin, recettes ; en jeu : survie depuis le village |
| 6f | Donjons, épaves, créatures hostiles, gardien | En jeu par Luc |
| 6g | Balise de retour : libération du vaisseau, saut de sortie vers l’ancre visée | Serveur : sortie, zones protégées, place libre |
| 6h | Protecteur de faille, ancre de The Rift | Serveur puis en jeu par Luc |
| 6i | Ponder, JEI, traductions FR/EN, progrès, CHANGELOG | En jeu par Luc |
| 6j | À faire tout à la fin : revoir la progression complète avec Luc, l’ordre de l’avancement et la répartition des plans de machines entre les quatre donjons (décision de Luc, 26 décembre 2026) | Répartition choisie par Luc, puis partie de survie complète |

*Réalisé à l’étape 6a (21 décembre 2026 ; première version compilée et vérifiée au serveur, nouvelle génération en cours de test) :* dimension `therift:rift` (Y 0 à 256, pas de jour ni de nuit, lits utilisables). Première version refusée par Luc (on aurait dit l’End : petites îles partout). Nouvelle génération : grandes îles ordinaires rapprochées, toutes en récifs flottants, et très grandes îles à donjons (forêt pétrifiée, champs de cristaux, abîme ; environ 800 blocs, une par zone de 2 048 blocs, biome au hasard ; liste par `/rift giants`). Brouillard épais dans l’abîme. Gravité × 0,6 et dégâts de chute × 0,6 pour les créatures, sans effet sur les vaisseaux. L’île de crash est posée à mesure que la dimension se génère, aire d’atterrissage en 0 114 0, colonie à 288 blocs à l’est. Huit journaux de naufragés (FR/EN) sont dans les coffres de la colonie. Pris d’avance sur la 6e : arbres, plantes, grappes, minerais, nuages et cristaux flottants, lacs et sources d’eau de faille. Ciel (nuages qui défilent, tourbillon, aurores), brouillard et gravité validés par Luc le 23 décembre 2026 ; l’île de crash sera ajustée à la fin. Ajouté ensuite (23 décembre 2026, testé au serveur) : relief propre à chaque île géante et dessous épais dès la côte, grottes, ruines repérables par /locate, minerais visibles ; micro-îles de 3 à 14 blocs au-dessus du vide entre les îles, de Y 55 à 195, pour passer au grappin et au planeur (îlot voisin à 17 blocs en médiane) ; troncs pétrifiés couchés (forêt), lagons en terrasses (récifs), bords veinés de rouge des gouffres (abîme) ; tempêtes de faille (brouillard, ciel agité, éclairs qui rechargent les cellules à l’air libre) ; sommeil qui termine la phase sombre ; cycle de la pulsation : 10 min de phase calme, 3 min de phase sombre (choix de Luc, 23 décembre 2026). Les îles qui dérivent, passées à l’étape 6e (décision de Luc), sont écrites : un quart des micro-îles d’un seul tenant suit un trajet tiré au sort (à plat, vertical, en pente ou en boucle, 1,5 bloc/s), s’arrête près d’un vaisseau et s’enfonce si on retire son cœur (validé par Luc, 24 décembre 2026). Pas encore d’entrée dans la dimension en jeu normal : elle viendra avec le naufrage (6b).

**État des étapes suivantes** (22 décembre 2026 ; testé hors jeu normal, à valider en jeu par Luc)

| Étape | Déjà dans le mod | Manque |
| --- | --- | --- |
| 6b | Naufrage des vaisseaux : probabilité, vortex rouge, descente, vaisseau cloué, expédition, secours par les ancres, jauge de la console ; entrée à pied, réapparition au lit ou à la colonie avec l’inventaire | Validée par Luc le 23 décembre 2026 ; retour en survie à venir (balise de retour, étapes 6f et 6g) |
| 6c | Condensateur réparable, conduits, batterie, énergie en UC | Rien : validée par Luc le 23 décembre 2026 |
| 6d | Broyeur, presse, mélangeur, foreuse, atelier, convertisseurs, plans, lecture des recettes de Create (compactage et assemblage séquencé compris) | Validée par Luc le 23 décembre 2026 ; restent les plans du broyeur, du mélangeur et de l’atelier en survie : ils viennent des boss (6f) |
| 6e | 9 créatures paisibles, dont la raie à apprivoiser et à monter, icônes refaites ; planeur (en main, ou porté : à la place du plastron, ou dans un emplacement réservé si Curios est installé ; il s’ouvre au double appui sur saut) ; grappin (portée 50 blocs ; porté à l’avant-bras dans son emplacement Curios et tiré avec R, ou tenu en main ; avancé de la 6f à la demande de Luc : tire le joueur, s’accroche aussi aux nuages, suit les îles qui dérivent) ; îles qui dérivent ; un effet par série d’outils et d’armures (cristal : se répare dans The Rift ; écorce : ralentit et retient le recul), expliqué par un livre ; cris des créatures ; outils de Minecraft usés deux fois plus vite dans The Rift ; plat de fruits (validé par Luc le 24 décembre 2026) | Rien : validée par Luc le 24 décembre 2026 |
| 6f | 9 créatures hostiles, plus nombreuses en phase sombre | Donjons des récifs, des cristaux et de l’abîme avec leurs boss, épaves |
| 6g | Balises de détresse et de retour, à pied | Ingrédients de la balise de retour en survie (boss), sortie du vaisseau |

Les failles naturelles existent mais sont désactivées par défaut. L’étape 6h n’est pas commencée.

**Dépaysement** (demande de Luc, 19 décembre 2026 : se sentir un maximum dépaysé, comme dans l’Aether). Le joueur ne doit presque rien reconnaître du vanilla en arrivant. Les sept idées suivantes sont retenues (décision de Luc) :

- Aucun bloc vanilla visible dans la nature : pierre, terre, bois, eau colorée (violette), brume et lumière sont propres à The Rift.
- Minerais de base habillés pour The Rift : mêmes objets obtenus, textures aux couleurs de la faille.
- Outils et armure de The Rift (cristal de faille, puis écorce pétrifiée), avec un effet chacun ; les outils vanilla s’usent plus vite dans The Rift.
- Blocs à mécanique propre : nuages de faille (on rebondit, on traverse par le dessous), cristaux qui flottent quand on les mine, champignons lumineux qui pulsent avec la faille, îles qui dérivent lentement.
- Une monture volante à apprivoiser (la raie de faille, neutre), pour traverser entre les îles tant que le vaisseau est cloué au sol.
- Gravité plus faible (sauts plus hauts, chutes plus lentes) et ambiance sonore avec des musiques propres à chaque biome.
- Agriculture propre : graines et cultures de The Rift, les graines vanilla ne poussent pas sur la terre de faille.

**Inventaire du jalon 6** (19 décembre 2026, noms provisoires). Environ 95 blocs, 55 objets, 19 créatures (dont une monture et 4 boss) et 10 structures sont à créer, dépaysement compris ; le reste réutilise Minecraft, Create et le mod.

| Famille | Contenu | Nombre | Étape |
| --- | --- | --- | --- |
| Terrain | Pierre de faille, pierre d’abîme, terre et herbe de faille, pierre de faille polie, briques de faille (avec dalles, escaliers, murets). Pierre, polie et briques sont celles de la gamme décorative, qui prennent les textures du terrain (décision de Luc du 20 décembre 2026) ; s’ajoutent la pierre d’abîme, la terre, l’herbe et l’eau de faille (fluide et seau) | ~16 | 6a |
| Bois de faille (récifs) | Bûche, bois, planches, dalle, escalier, barrière, portillon, porte, trappe, feuilles, pousse | 11 | 6e |
| Forêt pétrifiée | Bûche pétrifiée, planches de cristal, feuilles de cristal, pousse de cristal | 4 | 6e |
| Bois de construction (ajout de Luc, 20 décembre 2026) | Bois de brume (gris bleuté clair) et bois de crépuscule (mauve brun sombre), au grain discret, pour bâtir : bûche, planches, feuilles, dalle, escalier, barrière, portillon, porte, trappe chacun | ~20 | 6e |
| Cristaux | Bloc de cristal de faille, grappe petite, moyenne et grande | 4 | 6e |
| Minerais (dans la pierre de faille) | Fer, cuivre, zinc, or, redstone, lapis, cristal de braise (combustible), minerai de faille riche | 8 | 6e |
| Flore | Buisson à fruits de faille, plante comestible, champignon lumineux, herbe haute | 4 | 6e |
| Rift Create : énergie | Condensateur (avec son état « en panne » pour l’entrepôt), conduit niveaux 1 à 3, batterie de faille | 5 | 6c |
| Rift Create : machines | Broyeur, presse, mélangeur, foreuse, atelier | 5 | 6d |
| Rift Create : passerelles | Convertisseur rotation vers faille, convertisseur faille vers rotation | 2 | 6d |
| Donjons | Mécanisme de donjon (à réparer et alimenter), porte de salle finale, générateur de créatures de donjon | 3 | 6f |
| Objets majeurs | Protecteur de faille, ancre de The Rift | 2 | 6h |
| Ancres de détresse | Portail à pied (entité ou bloc temporaire devant l’ancre) | 1 | 6b |
| Déplacements (20 décembre 2026) | Porte de faille (multibloc, en ruine / réparée) ; objets planeur de faille et grappin de faille ; entité faille naturelle (version indépendante, désactivée par défaut avec Aeronautics) | 1 bloc + 2 objets + 1 entité | 6e, 6f |
| Blocs des biomes (21 décembre 2026) | Par biome (planche textures/planche_biomes_v4.png) : récifs 12 (mousse dorée et son tapis, herbe dorée, pierre moussue, galets, mousse, lierre, racines pendantes, deux fleurs, fleur-lanterne lumineuse) ; forêt pétrifiée 12 (cendre en bloc et en couche, gravier de cendre, ardoise brute, en galets, polie et en briques, bûche et planches d’os, buisson mort, lichen pâle, champignon de cendre lumineux) ; champs de cristaux 13 (sable et grès de cristal, quatre pierres en strates, cristal cyan et magenta, coquille de géode, cristal bourgeonnant, deux amas, pousses de cristal) ; abîme 9 (mousse et mousse veinée, tapis, galets, pierre fissurée lumineuse, chapeau pourpre, vrilles, fougère noire, bulbe rouge). Dalles, escaliers et murets pour les pierres taillées | 46 blocs | 6a |

| Objets | Contenu | Nombre | Étape |
| --- | --- | --- | --- |
| Parcours | Balise de détresse, boussole de faille, 4 fragments de balise, cœur de la faille, balise de retour | 8 | 6b, 6f, 6g |
| Plans | Un par machine du Rift Create (condensateur, conduits, batterie, broyeur, presse, mélangeur, foreuse, atelier, convertisseurs), plan du protecteur | ~10 | 6c, 6d, 6h |
| Récit | Journaux d’anciens naufragés (livres écrits placés dans les coffres) | ~8 textes | 6a |
| Nourriture | Fruit de faille, plat de fruits, viande de glaneur crue et cuite | 4 | 6e |
| Matières | Cristal de faille, éclat de cristal, cristal de braise, poussière d’abîme (butin), écorce pétrifiée | ~5 | 6e, 6f |
| Œufs d’apparition | Un par créature | 6 | 6e, 6f |

| Créature | Rôle | Biome | Étape |
| --- | --- | --- | --- |
| Glaneur | Passive, viande | Récifs flottants | 6e |
| Luciole de faille | Passive, éclaire les îles en phase sombre | Partout | 6e |
| Poisson de faille | Passive, se pêche | Eau de faille | 6e |
| Piaf des nuages | Passive, pond des œufs | Récifs flottants, nuages | 6e |
| Tortue de cristal | Passive, lâche des éclats de cristal | Forêt pétrifiée | 6e |
| Raie de faille | Neutre, monture volante à apprivoiser et seller | Partout | 6e |
| Sentinelle pétrifiée | Hostile, garde les donjons | Forêt pétrifiée | 6f |
| Ronce de cristal | Hostile, jaillit du sol et immobilise | Forêt pétrifiée | 6f |
| Larve d’écorce | Hostile, attaque en groupe | Forêt pétrifiée | 6f |
| Essaim d’éclats | Hostile, éclats qui tournent | Champs de cristaux | 6f |
| Arpenteur prismatique | Hostile, araignée de cristal | Champs de cristaux | 6f |
| Tireur de cristal | Hostile, flotte et tire de loin | Champs de cristaux | 6f |
| Rôdeur de l’abîme | Hostile, rapide, caché dans la brume | Abîme | 6f |
| Méduse du vide | Hostile, fait léviter | Abîme | 6f |
| Ombre déchirée | Hostile, se téléporte par petites failles | Abîme | 6f |
| Ermite des lagons (récifs) | Boss, fragment + un plan (choisi à l’étape 6j) | Donjon des récifs | 6f |
| Gardien sylvestre | Boss, fragment + plan du broyeur | Donjon de la forêt pétrifiée | 6f |
| Reine des éclats | Boss, fragment + plans du mélangeur et de l’atelier | Donjon des champs de cristaux | 6f |
| Créature de la faille | Boss final, jamais visible en entier, cœur de la faille | Donjon de l’abîme | 6f |

| Structure | Contenu | Étape |
| --- | --- | --- |
| Île de crash | Île fixe, aire d’environ 128 × 128 qui a l’air naturelle, relief | 6a |
| Village en ruine | Maisons, puits, champs, entrepôt avec le condensateur en panne, coffres et journaux | 6a |
| Donjon des récifs | Premier des quatre : salles, arène du boss (fragment + un plan) ; conception validée, pas encore codé | 6f |
| Donjon de la forêt pétrifiée | Salles, mécanisme, coffre final (fragment + plan du broyeur) | 6f |
| Donjon des champs de cristaux | Salles, mécanisme, coffre final (fragment + plans du mélangeur et de l’atelier) | 6f |
| Donjon de l’abîme | Salles, mécanisme, arène du boss (fragment + cœur) | 6f |
| Petites ruines | Plans des autres machines, butin | 6d |
| Épaves de vaisseaux | Blocs fixes, butin et indices | 6f |

| Ajouts du dépaysement | Contenu | Nombre | Étape |
| --- | --- | --- | --- |
| Minerais propres | Versions des minerais de base habillées pour The Rift (décision de Luc) : fer, cuivre, zinc, or, redstone et lapis dans la pierre de faille, avec des textures aux couleurs de la faille, mais qui donnent les objets normaux (fer brut, zinc brut de Create…). Ils portent les tags c:ores, donc Create et les autres mods les reconnaissent sans adaptation | 6 blocs | 6e |
| Eau de faille | Fluide violet (source, seau), qui remplace l’eau vanilla dans la nature | 1 bloc + 1 objet | 6a |
| Blocs à mécanique | Nuage de faille (rebond, traversable par le dessous), cristal flottant (s’envole quand on le mine), champignon pulsant, îles dérivantes (petites îles qui se déplacent lentement) | ~5 | 6a, 6e |
| Cultures | 3 cultures de The Rift (graines, plant, récolte), les graines vanilla ne poussent pas sur la terre de faille | 3 blocs + 6 objets | 6e |
| Outils et armure | Deux séries (cristal de faille, puis écorce pétrifiée) : épée, pioche, hache, pelle, houe, 4 pièces d’armure, avec un effet par série ; outils vanilla usés plus vite dans The Rift | 18 objets | 6e, 6f |
| Monture volante | La raie de faille, neutre, devient une monture à apprivoiser et seller, pour aller d’île en île | 1 selle | 6e |
| Gravité et musique | Gravité plus faible pour les entités (sauts plus hauts, chutes plus lentes), une musique par biome | système + 4 musiques | 6a, 6i |

**Le reste, hors blocs et créatures.** Données de la dimension : type, réglages de bruit pour les îles, 4 biomes, éléments de génération (arbres, minerais, flore), ensembles de structures, tables de butin. Rendu : ciel de The Rift, pulsations calmes et sombres, tempêtes et éclairs de faille, vortex rouge du naufrage, dôme du protecteur, effets des machines. Sons : ambiance par biome, pulsation, tempête, machines, créatures, boss. Systèmes : probabilité de naufrage, expédition (sauvegarde serveur), vaisseau cloué au sol, portails à pied des ancres, réapparition au village. Progrès : onglet « Naufragé », environ 12. Config : option de naufrage. Plus : modèles Blockbench, textures, Ponder, JEI, traductions FR/EN.

**Risques.** Clouer un vaisseau Sable au sol : une liaison fixe avec le monde (comme pour le connecteur) ou un maintien permanent, qui doit tenir contre les propulseurs et ballons d’Aeronautics, y compris après un redémarrage. La gravité plus faible doit toucher les joueurs et les créatures sans dérégler la physique des vaisseaux Sable (à vérifier dès 6a), et les îles dérivantes ne doivent pas entrer en collision avec les vaisseaux. Le Rift Create est un petit Create à écrire : il faut garder la liste de machines courte au début. Créatures, gardien et donjons demandent modèles, IA et structures. La place libre à la sortie se cherche dans un volume borné, sinon le saut est refusé avec un motif clair.

**Jalon bonus, à faire plus tard (décision de Luc, 7 décembre 2026) : de vrais portails transparents.** Une faille montrerait l'autre dimension en direct, comme Immersive Portals, mais avec un rendu fait maison et compatible avec Sable. C'est un très gros chantier : le client doit charger et dessiner deux mondes à la fois, puis les découper au bord de la faille, en plus du rendu des vaisseaux par Sable. En attendant, la faille de départ montre le ciel animé du sous-espace, rendu dans le monde actuel, et le vrai changement de monde se cache dans le fondu du passage.

### Jalon ENDGAME

Demandé par Luc le 27 décembre 2026, à faire à la fin, après tous les autres jalons. Il regroupe ce qu’on ajoutera en fin de développement. Rien n’est encore conçu, et la liste reste ouverte.

- **Boss rush** : enchaîner les boss.
- **Reconstruire un village dans The Rift** : un système de « jeu de gestion » dont l’objectif est de rebâtir un village.
