# The Rift

An addon for **Create** and **Create: Aeronautics** (Minecraft 1.21.1, NeoForge): rifts that make your airships jump
to dimensional anchors, in the same dimension or another one.

Place a **dimensional anchor** on the ground and engrave an **anchor key** on it. Teach the key to your airship's
**navigation console**, feed rift cells to the **rift generator** and spin it with Create rotation. When the charge
is complete, the **rift emitter** tears a rift open in front of the ship: fly through it, cross the rift vortex and come
out above the anchor with your momentum. Stay seated: whatever stands on deck is torn apart by the rift.

## Features

- **Anchors**: tier 1 (same dimension), tier 2 (reachable from every dimension), mothership anchors that follow an
  airship, connector anchors that dock arriving ships automatically. Access modes: public (any ship that knows the key) or private (the owner's ships and the ships they allow).
- **Navigation console** with a radar, anchor list, jump cost and a fleet tab (daughter ships, recall).
- **Energy**: rift ore in the End, rift dust, rift cells and reinforced cells, a kinetic cell charger, flywheel
  bearings to store rotation. Jump cost depends on distance, ship size and dimension change.
- **Visible rifts** with a seamless vortex transition (no loading screen), arrival alerts near the anchor, Create-styled screens, Ponder scenes.
- **Server friendly**: protected zones (spawn protection, claim mods, Open Parties and Claims), ship snapshots before
  every jump, configurable range, cooldown, costs and rift behaviour (`serverconfig/therift-server.toml`).
- French and English translations.

## Requirements

| Mod | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 or newer |
| Create | 6.0.10 or newer |
| Create: Aeronautics (includes Simulated) | 1.3.0 or newer |
| Sable | 2.0.6 to 2.x |
| Dimensional Sable | 1.1.0 or newer |

## Optional integrations

Each integration loads only when its mod is installed.

| Mod | What it adds |
| --- | --- |
| JEI | Cell charging recipes, key copying, information pages |
| Jade | Tooltips for every machine, including why a jump is refused |
| CC: Tweaked | Peripherals for the console, generator, anchors and flywheel; `rift_jump` event. See [docs/computercraft.md](docs/computercraft.md) |
| Create Display Link | Seven display sources (destination, jump status, anchors, charge, cells, anchor code, flywheel) |
| Open Parties and Claims | Ships cannot arrive in claims where their owner may not build |

## Commands

`/rift anchors` (list every anchor) and `/rift snapshot list | restore | forget` (ship snapshots) are available to
operators. The test commands (`/rift warp`, `jump`, `charge`, `push`, `level`, `velocity`, `test`) need permission
level 4 and `debug.testCommands = true` in the server config; they are always enabled in the development runs.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

MIT, see [LICENSE](LICENSE).

---

# Développement et tests (français)

Tout est dans l'onglet créatif **The Rift**. Les vaisseaux de test (`therift_test_ship`,
`therift_daughter_ship`, `therift_mothership`) sont dans `src/dev/resources` : ils sont chargés par
`runClient` / `runServer` mais absents du jar publié (`-Prift.includeTestShips` pour les y remettre). Les commandes de
test sont actives dans les lancements de développement (propriété `therift.testCommands`).

## Lancer le jeu de test

Prérequis : **Java 21** installé, par exemple avec `winget install EclipseAdoptium.Temurin.21.JDK`.
Gradle 8.12 ne tourne pas sur Java 25 : le fichier `gradle/gradle-daemon-jvm.properties` lui demande
d'utiliser Java 21 même si une version plus récente est installée par défaut.

Dans ce dossier, sous PowerShell :

```powershell
.\gradlew.bat runClient
```

Le premier lancement télécharge Minecraft, NeoForge et les mods (plusieurs minutes). Le jeu s'ouvre avec
seulement les mods nécessaires : Create, Create: Aeronautics, Sable, Dimensional Sable et The Rift,
plus JourneyMap (minicarte et repères, uniquement pour les tests ; il n'est pas une dépendance du mod).
Les mondes de test sont dans le dossier `run`.

## Tester le jalon 1 en jeu

Monde **Créatif**, **commandes autorisées**. Après chaque saut, vérifier : aucun bloc perdu, engrenages qui
tournent, joueur toujours assis, bonne position et bonne dimension, pas de chute ni de plantage.

| Étape | Commande | Attendu |
| --- | --- | --- |
| 1. Vaisseau de test | `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship` | Radeau 9 × 11 qui flotte, engrenages en rotation |
| 2. Secours si 1 échoue | `/execute positioned ~ ~10 ~ run sable spawn platform 8 minecraft:oak_planks` puis poser un siège Create | Plateforme (elle tombe, c'est normal) |
| 3. S'asseoir | clic droit sur un siège | — |
| 4. Même dimension | `/rift warp @n ~ ~ ~500` | Vaisseau et joueur 500 blocs plus loin |
| 5. Nether aller / retour | `/rift warp @n ~ 150 ~ minecraft:the_nether` puis `/rift warp @n ~ 150 ~ minecraft:overworld` | Vaisseau intact dans chaque dimension |
| 6. **Porte du jalon** | `/rift test @n 20 500 minecraft:the_nether` | « Test terminé : 20/20 sauts réussis » |
| 7. Debout sur le pont | refaire l'étape 4 sans être assis | Le joueur suit le vaisseau (la mort viendra au jalon 3) |
| 8. Sauvegarde | quitter puis recharger le monde | Vaisseau toujours présent et intact |

`@n` désigne le vaisseau Sable le plus proche. En cas de problème : capture d'écran, `run\logs\latest.log`,
et le dossier `run\crash-reports` si le jeu plante.

## Tester le jalon 2a en jeu

Monde **Créatif**, **commandes autorisées**. Les textures sont provisoires (blocs de Minecraft et de Create).

| Étape | Action | Attendu |
| --- | --- | --- |
| 1. Onglet créatif | Ouvrir l'inventaire créatif, onglet **The Rift** | Générateur, émetteur, ancre, ancre tier 2, clé d'ancre |
| 2. Vaisseau | `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`, puis poser **un générateur** et **un émetteur** sur le pont | Les deux blocs restent sur le vaisseau |
| 3. Générateur seul | Clic droit sur le générateur | Écran « Générateur de faille », vaisseau nommé « Vaisseau VSX-… », liste vide avec une aide |
| 4. Ancre | `/tp ~300 ~ ~`, poser une **ancre dimensionnelle** au sol | Message « Ancre … posée, identifiant RFT-… » |
| 5. Réglages | Clic droit sur l'ancre : la renommer « Base », hauteur 60, Enregistrer | Message « Réglages … enregistrés » |
| 6. Ancre trop proche | Poser une 2e ancre à moins de 64 blocs | Refusée, message « Trop près de l'ancre Base » |
| 7. Clé | Clic droit sur l'ancre avec une clé vierge | Clé gravée, brillante, infobulle « Base, RFT-… » |
| 8. Apprendre | Retour au vaisseau, clic droit sur le générateur avec la clé gravée | « Le générateur a appris l'ancre Base », la clé reste en main |
| 9. **Saut** | S'asseoir, ouvrir le générateur, cliquer sur « Base », puis **Sauter** | Le vaisseau et le joueur arrivent au-dessus de l'ancre, 60 blocs plus haut ; message « Saut réussi » |
| 10. Recharge | Rouvrir le générateur | « recharge, encore N s » qui décompte depuis 60 ; bouton Sauter grisé |
| 11. Sans émetteur | Casser l'émetteur, rouvrir le générateur | « aucun émetteur de faille sur ce vaisseau » ; le reposer |
| 12. Espace bloqué | Poser un bloc 60 blocs au-dessus de l'ancre, puis sauter vers elle | « espace d'arrivée bloqué (bloc en x y z) », aucun déplacement |
| 13. Tier 2 dans le Nether | Poser une **ancre tier 2** dans le Nether (de l'air au-dessus), graver une clé, l'apprendre, sauter depuis l'Overworld | Arrivée dans le Nether, sous le plafond (Y 120 au plus) |
| 14. Tier 1 d'une autre dimension | Apprendre une ancre tier 1 du Nether depuis l'Overworld | Ligne rouge « ancre tier 1 d'une autre dimension » |
| 15. Ancre cassée | Casser une ancre connue, rouvrir le générateur | Ligne rouge « ancre disparue » ; bouton Oublier pour l'effacer |
| 16. Sauvegarde | Quitter puis recharger le monde | Ancres, réglages et ancres apprises conservés |

Commandes d'opérateur utiles : `/rift anchors` liste toutes les ancres ; `/rift jump @n RFT-XXXX` fait sauter le
vaisseau le plus proche vers une ancre par le même chemin que le bouton (le générateur l'apprend au passage).

Le mode d'accès « Vaisseaux autorisés » se teste à deux joueurs (réseau local) : les vaisseaux du propriétaire de
l'ancre sont toujours autorisés, ceux des autres apparaissent dans la liste de l'écran de l'ancre après avoir appris
la clé, et ne peuvent venir que s'ils sont cochés.

## Tester le jalon 2b en jeu

Le coût d'un saut se compte en unités de charge (UC) : `C = (4 + D/250) × (1 + N/1000) × k`, arrondi au multiple de 8 supérieur (cellules entières) et plafonné à 96 UC (12 cellules de 8 UC). Au-delà de 2 000 blocs, D est remplacé par `2 000 × (2 × √(D/2 000) − 1)` : les longs trajets coûtent de moins en moins par bloc. D est la distance
(équivalent Overworld), N le nombre de blocs du vaisseau et k = 1,5 si le saut change de dimension. Une cellule vaut
8 UC ; le générateur a 12 logements. Chaque saut vide entièrement les cellules qu'il utilise (les moins chargées
d'abord). Le chargeur de cellules arrive au jalon 4 : en attendant, les cellules pleines viennent de l'onglet créatif.

| Étape | Action | Attendu |
| --- | --- | --- |
| 1. Onglet créatif | Onglet **The Rift** | En plus : cellule pleine (brillante), cellule vide, fragment de faille brut, minerai de faille |
| 2. Cellules | Infobulle d'une cellule pleine | « Charge : 8 / 8 UC », barre violette pleine |
| 3. Écran du générateur | Clic droit sur le générateur du vaisseau | Ancres en haut, **12 logements** violets, inventaire du joueur en bas ; ligne « Cellules : 0 UC · vaisseau de N blocs » |
| 4. Coût affiché | Survoler une ancre connue | « Coût : X UC, cellules vidées entières » (X = UC vraiment retirées) ; la ligne est rouge « cellules insuffisantes » sans cellules |
| 5. Charger | Glisser 1 cellule pleine (ou maj-clic) dans un logement | Le total passe à 8 UC, la ligne redevient blanche si le coût est couvert |
| 6. Saut payé | Sauter vers une ancre à ~300 blocs | « Saut réussi …, N UC consommées » ; la cellule utilisée est vide (barre vide, nom « (vide) ») |
| 7. Pas assez | Après la recharge, sauter sans cellule pleine | Bouton Sauter grisé, infobulle « cellules insuffisantes » |
| 8. Inter-dimensions | Saut vers une ancre tier 2 du Nether | Coût multiplié par 1,5 par rapport à la même distance |
| 9. Très loin | Ancre à 1 000 000 de blocs | Coût de 96 UC, saut possible avec 12 cellules de 8 UC pleines (vortex de 5 min, durée maximale) |
| 10. Entonnoir | Entonnoir posé sur le générateur, cellules dedans | Les cellules entrent dans les logements |
| 11. Casser le générateur | Casser un générateur qui contient des cellules | Les cellules tombent au sol |
| 12. Minerai | Aller dans l'End (`/execute in minecraft:the_end run tp @s 1500 80 0`) sur une île extérieure, creuser la pierre de l'End | Filons violets assez courants ; pioche en fer minimum ; 1-2 fragments, Fortune applicable, Toucher de soie rend le minerai |

## Tester le jalon 2c en jeu

Le vaisseau porte maintenant **deux blocs** : la **console de navigation** (ancres connues, clés, choix de l'ancre,
bouton de saut) et le **générateur de faille**, le moteur (cellules d'énergie et rotation), qui peut être ailleurs à
bord. Un saut se prépare en deux temps : le générateur **aspire de la rotation**, puis il vide les cellules et ouvre la
faille. Le générateur est un bloc cinétique de Create : un arbre n'entre que par ses **deux faces à engrenage** (il se
pose dans l'axe du regard, comme un arbre ; la **clé de Create** change son axe, accroupi elle le ramasse). Pendant la charge il impose **16 384 SU** au réseau, quelle que soit la
vitesse, jusqu'à avoir accumulé `E = 128 × (1 + N/500)` kSU·s (environ 9 s pour un petit vaisseau). En surcharge ou
sans rotation, la charge se met en pause. Pendant la charge, il émet un signal redstone de force 15.

Le **palier de volant d'inertie** sert de batterie de rotation. Les **masses de volant** se posent autour de lui, dans
le plan perpendiculaire à son axe (carré de 9 × 9 centré sur le palier, 64 masses au plus). Chaque masse stocke
32 kSU·s et fournit 1 024 SU. Sans signal redstone, le palier se remplit avec 90 % de la capacité libre du réseau ;
avec un signal (celui du générateur en charge, par exemple), il restitue. 16 masses suffisent à fournir les 16 384 SU.

Les réglages sont dans `run\config\therift-server.toml` (portée, recharge, coûts, charge, volants).

| Étape | Action | Attendu |
| --- | --- | --- |
| 1. Onglet créatif | Onglet **The Rift** | En plus : palier de volant d'inertie, masse de volant |
| 2. Générateur cinétique | Sur le vaisseau, poser le générateur, le tourner à la clé de Create si besoin, puis brancher le moteur créatif (ou un arbre) sur une face à engrenage | Clic droit : écran du générateur « Au repos · N tr/min » en vert (« Ne tourne pas » en orange si l'arbre est sur une mauvaise face) ; lunettes : impact de stress nul au repos |
| 3. Console | Poser une **console de navigation**, lui apprendre l'ancre avec la clé gravée, l'ouvrir | Ancres, « Cellules : N UC · vaisseau de N blocs », « Rotation : X kSU·s » ; bouton **Charger et sauter**. Une clé sur le générateur répond « Les clés s'apprennent à la console » |
| 4. **Charge au moteur** | Choisir une ancre, Charger et sauter | Barre violette sous l'état « Charge : N % · 16 tr/min » ; bouton **Annuler la charge** ; saut au bout d'environ 9 s, message « Saut réussi » |
| 5. Annuler | Relancer une charge (après la recharge), cliquer Annuler la charge | « Charge annulée » ; cellules intactes |
| 6. Interruption | Pendant une charge, casser l'émetteur | « Charge interrompue. Saut impossible : aucun émetteur… » ; cellules intactes |
| 7. Surcharge | Remplacer le moteur créatif par une source faible (manivelle, roue à eau) | « Charge en pause (N %) : réseau en surcharge », la barre n'avance plus |
| 8. Volant | Au sol : moteur créatif → palier de volant (arbre dans l'axe), 16 masses autour dans le plan perpendiculaire | Lunettes : « 16 masses, 16 384 SU en sortie », stock qui monte jusqu'à 512 kSU·s, « Se remplit » |
| 9. Comparateur | Comparateur contre le palier | Signal qui monte avec le remplissage (0 à 15) |
| 10. Restitution | Retirer le moteur, poser un bloc de redstone contre le palier, un arbre de l'autre côté | L'arbre tourne (à la dernière vitesse du réseau, 64 tr/min sinon) ; « Restitue » |
| 11. **Charge aux volants** | Vaisseau sans moteur : générateur collé au palier (même axe), 16 masses ou plus, palier rempli au préalable (le casser le vide : le remplir sur le vaisseau avec un moteur puis retirer le moteur) | Au lancement de la charge, le palier restitue (signal du générateur), la charge avance, le stock du palier baisse de E ; après le saut, le palier repasse en « Se remplit » |
| 12. Sauvegarde | Quitter pendant une charge, recharger le monde | La charge reprend où elle en était |

Pour refaire les protocoles 2a et 2b : ce qui y est dit du générateur pour les ancres, les clés, la liste et le saut se
fait maintenant à la **console** ; les cellules se mettent dans le **générateur**, qui doit tourner (étape 2). Un vaisseau
sans console, sans générateur ou avec deux de l'un des deux ne peut pas sauter.

## Tester la fin du jalon 2 en jeu (scan, alerte, radar)

Reprendre le monde des tests précédents (vaisseau avec console, générateur, émetteur, cellules chargées et
au moins deux ancres connues, dont une dans une autre dimension si possible).

**Scan avant la pose**

1. Ancre tier 1 en main, accroupi, clic droit sur le sol : l'ancre n'est pas posée. Un contour apparaît
   pendant 10 s (vert si tout va bien, rouge sinon) : volume de 15 × 15 sur 32 de haut, centré 100 blocs
   au-dessus, avec un plan violet (ouverture) et un trait violet depuis le sol. En haut à gauche, quatre
   voyants : espace libre, plafond et limites, ancres voisines, chunks.
2. Même chose avec une ancre tier 2 : volume de 41 × 41.
3. Le volume contrôlé est à 100 blocs au-dessus de l'ancre : un arbre ou le relief proche ne gênent pas. Pour voir le
   refus, poser une colonne dans le volume (par exemple `/fill ~ ~95 ~ ~ ~105 ~ minecraft:stone`), puis scanner au
   même endroit : voyant rouge « Espace bloqué en x y z », bloc gênant encadré en rouge.
4. Scanner à moins de 64 blocs d'une ancre existante : voyant rouge avec son nom et la distance.
5. Dans le Nether à Y 100 : voyant rouge « trop haut ». Sur un vaisseau : voyant rouge.
6. Sans être accroupi, l'ancre se pose comme avant.

**Alerte d'arrivée**

7. Se placer près de l'ancre visée (`/tp`, moins de 96 blocs) et lancer la charge depuis la console (ou
   `/rift charge @n <code>`). Attendu : au point d'arrivée, une fissure de la couleur de la faille apparaît et
   s'allonge avec la charge ; une colonne lumineuse (poussière colorée et étincelles) monte de l'ancre jusqu'à elle,
   avec un anneau qui tourne autour de la zone d'arrivée et un petit anneau au sol, visibles de loin ; sirène et
   cloche de plus en plus aiguës ; ligne au milieu de l'écran « ⚠ Arrivée d'un vaisseau … » à la première alerte,
   puis pour les 5 dernières secondes ; message « Arrivée du vaisseau … dans N s » au-dessus de la barre d'objets.
   Faille de départ ouverte : ligne « peut surgir à tout instant ». À bord du vaisseau qui part, même présentation :
   ligne au milieu de l'écran au début de la charge, pour les 5 dernières secondes, quand la faille devient
   traversable et après le saut réussi ; barre d'action le reste du temps. Plus de grand titre plein écran. Au saut, la fissure se referme et la faille d'arrivée s'ouvre à sa place.
   Couper la rotation : le message passe à « en pause ».

**Radar de la console**

8. Ouvrir la console : radar à gauche (nord en haut, flèche jaune = cap du vaisseau, du côté où regarde le
   pilote face à la console), liste à droite. Le zoom est calé sur l'ancre la plus lointaine.
9. Tourner le vaisseau : la flèche suit (rouvrir l'écran).
10. Molette sur le radar : zoom (l'échelle s'affiche en bas à gauche). Une ancre hors champ reste sur le bord.
11. Survol d'un point : fiche de l'ancre. Clic : elle est sélectionnée (cadre violet sur le radar et dans la liste,
    nom sur le bouton de saut). Point vert = accessible, rouge = bloqué ; croix = tier 2.
12. Ancres tier 2 d'une autre dimension : une pastille par dimension sous le radar ; survol = la liste.

## Tester le jalon 3a en jeu (failles visibles et traversée)

Le saut ne part plus à la fin de la charge : une faille s'ouvre devant l'émetteur, dans le sens où il
pointe, et le vaisseau la traverse avant qu'elle se referme (20 s, réglable dans
`config/therift-server.toml`, section `rifts`). Une fois formée, la faille aspire le vaisseau à 10 blocs/s
(`pullSpeed`, 0 = le pilote doit la traverser avec ses propres hélices). Couleur des failles par dimension de destination dans la même
section (violet par défaut, rouge vers le Nether, vert pâle vers l'End). Taille : largeur = section du vaisseau
+ 4 blocs, + 25 % ; hauteur = 1,8 fois la sienne, au moins 90 % de la largeur et 10 blocs ; plafonnées par le tier de
l'ancre (T1 : 15 de large, 24 de haut) ; multiplicateur `sizeScale` dans la même section.

Vaisseau de test : console, générateur entraîné, émetteur tourné vers l'avant du vaisseau, cellules chargées,
hélices ou propulseur pour avancer. Commandes de debug : `/rift push @n <vx> <vy> <vz>` (donne une vitesse en
blocs/s) et `/rift velocity @n` (position et vitesse).

1. Lancer la charge : le cristal de l'émetteur s'illumine et se met à tourner, de plus en plus vite ; il
   s'arrête quand le rayon s'éteint. Un rayon droit et lumineux sort de l'émetteur, s'allonge et s'épaissit avec la charge ; à
   bord, un message « Ouverture de la faille dans N s » au-dessus de la barre d'objets.
2. Fin de la charge : la faille se forme en 4 s environ, 4 blocs devant le vaisseau, au bout du rayon tendu vers
   elle : d'abord une fine fissure qui serpente et s'allonge, puis son contour qui s'écarte, puis l'intérieur qui
   se remplit avec un éclat du bord. Des traînées lumineuses (violettes et bleues) filent de la faille vers
   l'arrière du vaisseau. Lueur par Veil. Message « Faille ouverte : traversez-la ! (N s) ».
3. Ne rien faire : une fois le contour écarté (à partir de 2 s), la faille aspire le vaisseau, le recentre et le
   stabilise ; dès qu'il touche son plan, il saute. Il ressort au-dessus de l'ancre par une faille d'arrivée de la même couleur (ouverture rapide), en gardant
   sa vitesse, puis cette faille se referme seule (4 s). Traversée trop tôt (simple fissure) : rien ne se passe, il
   faut faire demi-tour et la retraverser.
4. Rester immobile 20 s : la faille se referme, message « La faille s'est refermée » ; les cellules ne sont pas
   vidées, seule l'énergie de rotation est perdue.
5. Pendant que la faille est ouverte, relancer une charge : refusée (« une charge est déjà en cours »).
6. S'éloigner à plus de 160 blocs de la faille : elle se referme.
7. Saut vers le Nether : faille rouge aux deux bouts ; vers l'End : vert pâle.
8. Assis dans un siège pendant la traversée, puis se lever à l'arrivée : pas de projection.
   Le vaisseau ressort à plat (cap gardé) et reste stable quelques secondes, même s'il penchait avant le saut.
9. `/rift jump @n <code>` (debug) saute toujours tout de suite, avec la faille d'arrivée.

## Tester la fin du jalon 3 en jeu (passagers, dimensions, sauvegardes)

La faille est désormais **mortelle** : tout être vivant debout à bord au moment du saut est déchiré (« X a été
déchiré par la faille »), son corps et ses objets tombent devant la faille de départ. Seuls survivent les
passagers assis dans un siège du vaisseau, le Créatif et le Spectateur, et les entités du tag
`therift:rift_immune`. Option `lethalRift = false` dans la section `rifts` de
`config/therift-server.toml` : tout le monde passe vivant, comme avant (le protocole « debout sur le pont »
du jalon 1 se refait avec cette option).

1. En Survie, debout sur le pont, lancer une charge : « Asseyez-vous dans un siège : saut dans N s ! » en rouge
   au-dessus de la barre d'objets ; les 10 dernières secondes, au milieu de l'écran avec une alarme (bips).
   Assis, on voit le compte à rebours normal.
2. Faille ouverte, toujours debout : « Asseyez-vous ! La faille déchire tout ce qui est debout » chaque seconde,
   et la faille grince.
3. Rester debout pendant la traversée : mort, message de mort dans le tchat, objets au sol (ou en chute) devant la
   faille de départ, pas sur le vaisseau. Le vaisseau saute normalement.
4. Recommencer assis dans un siège Create : on arrive vivant à la même place. Un mouton ou un villageois assis
   (mené au siège) arrive vivant ; un mouton debout sur le pont meurt.
5. En Créatif, debout : rien ne se passe, on suit le vaisseau comme avant.
6. Voyageurs isolés : pendant qu'une faille de départ est ouverte, lancer un objet ou tirer une flèche dedans
   (hors du vaisseau) : il ressort au-dessus de l'ancre avec sa vitesse. En Créatif, la traverser à pied ou en
   volant : on ressort au-dessus de l'ancre, même vers une autre dimension. En Survie, ou un mob qui la traverse :
   mort. Un Wither y est repoussé.
7. End : poser une ancre à moins de 1 000 blocs du centre de l'End, dragon vivant : sur le radar, l'ancre est en
   rouge, « le dragon de l'End garde cette ancre », saut refusé. Une fois le dragon tué, elle redevient
   accessible. Rayon réglable (`endDragonRadius` dans la section `jumps`, 0 = jamais).
8. Ancre lointaine dans des chunks jamais visités : la charge les fait charger dès son début (la fissure d'annonce
   apparaît), le vaisseau arrive sans à-coup.
9. Instantanés : pendant un saut, `world/therift/snapshots/` reçoit un fichier `<vaisseau>.nbt`, effacé dès
   que le saut réussit. `/rift snapshot list` : rien en attente. Si le serveur s'arrête en plein saut, le journal
   le signale au démarrage ; `/rift snapshot restore <id>` recrée le vaisseau s'il a disparu (sinon il ne fait
   rien), `/rift snapshot forget <id>` efface l'instantané.

## Tester les émetteurs de tier 2 et 3

Trois émetteurs dans l'onglet créatif. **Tier 1** : sauts dans la même dimension seulement. **Tier 2** : aussi vers
les autres dimensions. **Tier 3** : comme le tier 2, et la faille épargne les passagers debout (plus besoin de
siège). Si un vaisseau en porte plusieurs, c'est le meilleur qui compte. Modèles provisoires (plaque en cuivre pour
le T2, obsidienne pleureuse pour le T3) en attendant ceux de Blockbench.

1. Infobulle de chaque émetteur : une ligne violette donne son tier.
2. Vaisseau avec un émetteur T1, ancre T2 dans le Nether : sur le radar, l'ancre est rouge, « changer de dimension
   demande un émetteur de tier 2 », bouton grisé. Saut dans la même dimension : marche.
3. Remplacer par un T2 : le saut vers le Nether marche ; debout sur le pont, on meurt toujours.
4. Remplacer par un T3 : plus de message « Asseyez-vous », on traverse debout et on arrive vivant sur le pont
   (même dimension et vers le Nether). Un mouton debout aussi.
5. Cristal et rayon : même animation pour les trois tiers.

## Tester le passage de la faille (vortex)

Le sous-espace est supprimé (19 décembre 2026) : en touchant la faille de départ, le vaisseau saute directement
au-dessus de l'ancre, avec son élan. Le saut est caché par un **vortex** en plein écran, sans écran
« Chargement du terrain ». Durée minimale : 3 s + 1 s par 1 000 blocs (5 min au plus), plus si le monde
d'arrivée met du temps à charger. Réglages dans la section `passage` de `config/therift-server.toml`.

0. Faille de départ formée : à l'intérieur, des traînées de lumière jaillissent du centre vers le bord ; idem dans
   la faille d'arrivée.
1. Assis, traverser la faille (même dimension) : éclat blanc-violet, vortex animé (anneaux en spirale qui foncent
   vers la caméra, cœur clair, tunnel qui serpente, traînées), nouvel éclat puis fondu sur l'arrivée, champ de
   vision qui s'étire et caméra qui tangue un instant.
2. Saut vers le Nether (émetteur T2) : pareil, sans aucun écran de chargement ; la souris reste prise (pas de
   curseur au milieu de l'écran).
3. Console ouverte au moment du saut vers une autre dimension : elle se ferme, le vortex s'affiche.
4. Espace d'arrivée bloqué (bloc posé) : le saut est refusé avant le départ, comme avant.
5. Traverser une faille ouverte à pied (voyageur isolé, `lethalRift = false` ou en Créatif) : même vortex.
6. Debout sans émetteur T3 : on meurt toujours au passage de la faille ; avec un T3 on traverse debout.
7. À surveiller : une image noire possible juste avant l'éclat, au changement de monde.

## Tester les interfaces au style Create

Les trois écrans reprennent l'habillage de Create : bandeau laiton avec le titre, panneau gris, rails bruns en
damier sur les côtés, champs gris clair, pied clair avec les boutons-icônes de Create, aperçu 3D du bloc à droite.

1. Console : radar à gauche (flèche du vaisseau au centre, N / S / E / O, cercles chiffrés, noms des ancres,
   pointillés vers la cible), légende et état de la charge dessous ; à droite, la fiche de la cible (distance,
   direction relative, coût, tier, Y d'arrivée) et la liste des ancres connues. Molette sur le radar : zoom.
   Clic sur un point ou une ligne : sélection. Pied : cellules et énergie, poubelle (oublier l'ancre), coche verte
   (sauter, infobulle avec la raison si grisée), carré rouge pendant une charge (annuler). Pages par les flèches
   au-dessus de la liste s'il y a plus de 7 ancres.
2. Générateur : état de la charge et barre violette, 12 logements, réserve des cellules dans le pied, coche pour
   fermer, inventaire du joueur de Create dessous. Glisser des cellules, Maj + clic pour les ranger : ça marche
   comme avant.
3. Ancre : nom dans un champ ; hauteur et accès se règlent **à la molette** sur leur champ (Maj + molette : de
   10 en 10 pour la hauteur), l'infobulle montre les choix. En accès « Vaisseaux autorisés », cliquer une ligne
   coche ou décoche le vaisseau. Coche verte : enregistrer ; croix : annuler. Vérifier par un nouveau clic droit
   que les réglages sont gardés.
4. Infobulles : survoler les boutons et les molettes, puis les points du radar.
5. Clé de Create sur l'émetteur : clic sur une face latérale, il tourne autour de cet axe ; clic sur l'avant ou
   l'arrière, demi-tour. Sur la console : quart de tour horizontal, l'écran ne s'ouvre pas. Sur un vaisseau
   assemblé aussi. Vérifier ensuite que la faille s'ouvre du côté où pointe l'émetteur.

## Tester le naufrage des vaisseaux (étape 6b)

Commandes d'opérateur, en jeu de test. Le dragon de l'End doit avoir été vaincu ; `/rift wreck status` dit ce qui bloque sinon.

1. Faire apparaître un vaisseau (`/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`), lui apprendre une ancre.
2. Ouvrir la console : la jauge « Faille calme » est en bas à gauche. `/rift wreck chance 20` puis `45` : instable, très instable.
3. `/rift wreck force`, s'asseoir, lancer le saut : le vortex commence bleu, vire au rouge et tremble, avec une alarme.
4. Le vaisseau descend sur l'île de crash et se pose à plat, sans dégât. Se lever : pas de projection.
5. Le pousser, allumer le moteur, tenter un saut : il ne bouge pas, la console dit « vaisseau naufragé, cloué au sol ».
6. Quitter le monde, revenir : toujours cloué. Casser une tranche de coque : le morceau détaché reste en place.
7. Utiliser la balise de détresse. Un autre joueur ouvre l'écran de l'ancre visée ou de départ, clique le bouton de secours et entre.
8. `/rift return` pour chacun : l'expédition finit, la chance revient à 2 %.
9. Sans joueur à bord, `/rift wreck chance 100` puis un saut : jamais dévié.

## Tester l'interdiction de voler dans The Rift

1. `/rift visit` : à la première entrée d'un joueur, après la voix, le tchat dit qu'on ne peut pas voler ici. Mettre des élytres, sauter d'une hauteur et appuyer sur Espace : rien ne s'ouvre, un message l'explique.
2. Planer dans l'Overworld : les élytres marchent toujours.
3. Dans The Rift, assembler un petit engin avec ballon ou hélice : il ne décolle pas, retombe s'il est en l'air, et un message le dit à bord.
4. Le même engin dans l'Overworld : il vole.
5. Monter une raie sellée : elle vole toujours.
6. Avec un véhicule à roues (Offroad), vérifier qu'il roule encore dans The Rift (pas testé).

## Tester avec le Physics Assembler

1. Bâtir au sol un petit vaisseau (console, générateur, émetteur, connecteur, colle), poser l'assembleur et tirer son levier : tout part ensemble.
2. Lui apprendre une ancre, garnir le générateur, s'asseoir et sauter ; recommencer vers le Nether (émetteur T2).
3. Se poser, démonter au levier, rebâtir : même code `VSX-XXXX`, mêmes ancres apprises, mêmes cellules.
4. Démonter pendant la charge, puis faille ouverte : le saut s'annule, les cellules restent pleines.
5. Avec une machine pleine à bord (broyeur, batterie) : son contenu reste dedans, rien ne tombe.
6. Coller une ancre T1 ou T2 au vaisseau : elle reste au sol.
7. Amarrer deux vaisseaux, casser un connecteur : un seul objet tombe. Démonter la mère : la fille se détache.
8. Rappeler une fille partie à plus de 300 blocs : elle revient s'arrimer sans personne à côté d'elle.
9. Dans The Rift, démonter puis rebâtir une épave : elle ne vole pas, ne saute pas, et un message le dit.
10. En survie, coller l'ancre connecteur d'un autre joueur et assembler : elle reste au sol et un message le dit. Le propriétaire, lui, peut l'emporter.

## Tester à deux joueurs

1. Sauter à deux, l'un assis, l'autre debout : seul celui qui est debout meurt.
2. Faire naufrage à deux ; l'un quitte la partie et revient : il est toujours dans l'épave.
3. Un troisième joueur (ou celui qui est sorti) ouvre la faille de secours depuis l'écran de l'ancre et rejoint l'autre. L'expédition finit quand le dernier est sorti.
4. Amarrer une fille à un vaisseau-mère, un joueur dans chacun, et faire sauter la mère : les deux voient le compte à rebours et le vortex.
   Recommencer debout sur la fille : « Asseyez-vous » s'affiche, puis la faille tue. Un joueur au sol à côté reste là, vivant.
5. Rendre une ancre privée : le vaisseau de l'autre joueur est refusé, le vôtre passe.

## Compiler le jar

```powershell
.\gradlew.bat build
```

Le jar est dans `build/libs`. Il exige Create, Create: Aeronautics, Sable et Dimensional Sable. Il ne contient pas
les vaisseaux de test ; `.\gradlew.bat build -Prift.includeTestShips` les ajoute.
