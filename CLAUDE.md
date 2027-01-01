# The Rift — contexte du projet

Ex-« Create: Rift Navigator », renommé **The Rift** le 20 décembre 2026 (demande de Luc, renommage complet : mod id
`riftnavigator` → `therift`, package `fr.luc.riftnavigator` → `fr.luc.therift`, ressources, clés de traduction, NBT des
structures, Ponder et vaisseaux réécrits). Les mondes créés avant ce renommage perdent les blocs du mod. Le dépôt GitHub et
le dossier Windows gardent le nom `Rift-Navigator-create`. Dans l'historique ci-dessous, les noms ont été remplacés.
Compilé (avec le source set `dev`) et vérifié au serveur le 20 décembre 2026 : aucune erreur ni avertissement sur `therift`,
`/rift blocks` (113 blocs, 13 rangées), `/function therift:showcase`, pose d'ancre et butin OK. Plan renommé « The Rift — plan de conception ».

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

- modId : `therift`, package : `fr.luc.therift`, licence MIT. Nom affiché « The Rift ».
- **Histoire (décision de Luc, 29 décembre 2026, rectifiée par lui le même jour ; tout texte doit la suivre)** : la Créature de la faille s'ennuie ; elle enlève des morceaux de mondes avec
  leurs créatures, et attire des gens, pour se divertir. Les boss sont des créatures enlevées avec leur biome (l'Ermite des lagons, puis le Gardien sylvestre), **pas ses créations**.
  Exception : la Reine des éclats l'a rejointe de son plein gré, et pourra avoir de vrais dialogues. La Créature envoie ensuite chez la Reine, puis invite le joueur sur ses îles, l'abîme.
  On ne la voit jamais entière : des morceaux de son corps passent par des failles, ce qu'on bat n'est qu'un fragment. La Reine ne la garde pas endormie. Aucun texte n'explique une
  énigme ni une attaque. Après le Gardien, elle invite déjà chez la Reine (`voice.therift.boss_forest_3`) alors que ce donjon n'existe pas encore : choix de Luc, les bêta-testeurs seront prévenus.
  Pourquoi on combat ces captifs : ils veulent étendre leur territoire et pourront attaquer le village (invasions, voir plus bas).
- **Deux parties séparées** (demande de Luc du 20 décembre 2026 : plus tard, une version de The Rift avec la dimension
  seule, sans Create: Aeronautics, avec un autre moyen d'y aller ; pour l'instant un seul mod qui combine les deux) :
  - `fr.luc.therift.dimension` (`RiftDimension.register`) : terrain, bois, cristaux et minerais, flore, déco, blocs à
    mécanique (`dimension/content/*Content` et leurs blocs), île de crash (`dimension/world`), client du terrain
    (`dimension/client`), commandes de debug `/rift blocks` et `/rift island` (`dimension/command/DimensionCommands`,
    Brigadier fusionne avec le `/rift` de la navigation), onglet créatif `therift:dimension` (« The Rift »).
    `raw_rift` et `rift_dust` y sont enregistrés (`CrystalContent`) car la dimension les produit.
  - `fr.luc.therift.navigation` (`RiftNavigation.register`) : tout le reste (ancres, console, générateur, émetteurs,
    sauts, failles, Sable, compat, `RiftConfig`), onglet `therift:navigation` (« The Rift: Navigation »).
  - **Règle** : la dimension n'importe jamais `navigation`, Create (package `create` à part), Sable, Simulated ni Aeronautics ; la navigation peut utiliser
    la dimension. `TheRift` (racine) ne garde que `MOD_ID`, `LOGGER`, `id()` et des crochets que la navigation branche : `testCommands`
    (option `debug.testCommands`), `jumpsCanFail` (naufrages actifs), `occupied` (place prise par un vaisseau). Les chemins de l'Architecture ci-dessous (`warp/`, `jump/`, `content/RiftContent`…)
    sont sous `navigation/` ; `content/*Content` de la Déchirure et `world/CrashIsland` sont sous `dimension/`.
  - Couplages restants à défaire pour la version « dimension seule » (dans les données, un seul espace de noms
    `therift`) : recettes de déco qui utilisent des objets de Create (alliage d'andésite, pépites) et `rift_dust`, zinc brut
    de Create donné par le minerai de zinc, ressources de la navigation et de la dimension mélangées dans
    `assets/therift` et `data/therift` (à trier par liste ou par source set au moment de la séparation).
- Ne pas copier de code d'AeroPortals ni de Sable (licences PolyForm). Dimensional Sable est MIT.
- **Blockbench est l'outil de tout l'art** (règle de Luc, 27 décembre 2026) : modèles, textures et animations se font dans les `.bbmodel`
  (MCP `bbmodel`), puis sont exportés ou lus par le jeu. Plus d'animation écrite à la main dans le code (« le résultat est bien mieux sur Blockbench »).

## Architecture (voir le plan)

- `warp/ShipWarpService` : **seul** point de contact avec Sable. Implémentation `SableShipWarpService` :
  - même dimension → `SubLevelPhysicsSystem.get(level).getPipeline().teleport(...)` sur tout le groupe
    (`SubLevelWarper.getSubLevelGroup`). Entités autour du vaisseau : on **ignore** celles du plot
    (`Sable.HELPER.isInPlotGrid` : sièges, contraptions, elles suivent déjà ; les déplacer déconnecte le client
    avec « Cannot drop chunks in plot ») et les montures portant un joueur. Les autres (joueur debout) sont
    replacées **2 ticks après** le saut, à la même position dans le repère du vaisseau (`DeferredRiderMoves`) :
    les déplacer tout de suite les fait arriver à côté du vaisseau, ne pas les déplacer les laisse sur place ;
  - inertie (`JumpInertia`) : Sable garde dans chaque entité vivante une « vitesse héritée » (déplacement de ses pieds
    entre `lastPose` et `logicalPose` du sous-niveau touché). Au tick du saut elle vaut toute la distance ; un passager
    assis la garde (décroît de 1 %/tick) et la reçoit en se levant : projeté à des centaines de blocs (bug vu en jeu).
    Après chaque saut réussi, on la remet à zéro pendant 100 ticks (`LivingEntityMovementExtension.sable$getInheritedVelocity()`),
    côté serveur pour les entités à bord et côté client par `JumpSettlePayload` (`client/JumpSettleClient`) ;
  - autre dimension → `SubLevelWarper.warpConnectedSubLevels` (Dimensional Sable ; **ne gère pas** la même
    dimension, il renvoie 0). Après un saut inter-dimensions l'objet `ServerSubLevel` change : le retrouver
    par UUID via `SubLevelContainer.getContainer(level).getSubLevel(uuid)`.
- `command/` : commandes d'opérateur `/rift warp`, `/rift test` (jalon 1), `/rift anchors`, `/rift jump <vaisseau> <code>`.
- `anchor/` : `AnchorRegistry` (SavedData global dans l'Overworld, fichier `therift_anchors`), `AnchorRecord`
  (id, code RFT-XXXX, tier, dimension, pos, propriétaire, nom, hauteur, accès, vaisseaux autorisés / connus),
  `AnchorRules` (hauteurs 20-150 et plafond Nether Y 120 fixes ; espacement, portée, recharge et dimensions lus
  dans `RiftConfig`), `AnchorKeyData` (data component de la clé),
  `AnchorProtection` (seul le propriétaire, ou un op en créatif, casse l'ancre).
- `RiftConfig` : config **SERVER** NeoForge (`config/therift-server.toml`, pas `world/serverconfig` en 21.1) :
  portée, recharge, espacement, dimensions, coefficients de coût, charge (16 384 SU, 128 kSU·s, diviseur 500),
  volants (32 kSU·s et 1 024 SU par masse, 64 masses).
- **Longs sauts** (demande de Luc, 23 décembre 2026) : un saut ne coûte jamais plus d'un générateur plein de cellules simples, `cost.maxCost` = 96 UC, tous
  multiplicateurs compris. Au-delà de `cost.fullPriceDistance` (2 000 blocs), `JumpCost.billedDistance` croît en racine carrée. Plus de portée
  maximale par défaut : `jumps.rangeLimit` = 0 remplace `maxRange` (renommé pour que les anciens fichiers perdent la limite de 100 000). Console :
  `CreateStyle.fitted` (retour à la ligne puis réduction) à la place des textes coupés. Vérifié au serveur sans joueur : sauts de 595, 9 995 et 999 995 blocs
  (16, 56 et 96 UC). Pas vus : affichage de la console, joueur à bord, long saut entre deux dimensions, arrivée dans une zone non chargée.
- `content/RiftContent` : tous les registres (blocs, objets, entités de bloc, data component, **onglet créatif
  dédié** « The Rift » : tout nouvel objet doit y être ajouté). Blocs : `dimensional_anchor(_t2)`,
  `rift_console`, `rift_generator`, `rift_emitter` (FACING 6 directions), `flywheel_bearing`, `flywheel_mass`, objet `anchor_key`. Registres NeoForge simples
  (pas de Registrate). Textures provisoires de Minecraft et Create.
- Générateur : propriété de blockstate `charging` (modèle `rift_generator_charging`, fil des modèles), mise à jour
  dans `RiftGeneratorBlockEntity.onChargeStateChanged` (vérifié : la charge et le saut marchent toujours).
- Ancre : l'entité de bloc ne garde que l'id ; une ancre chargée sans fiche (posée par `/setblock`) se réinscrit sans
  propriétaire dans `onLoad`. Refusée sur un vaisseau (plot Sable) et à moins de 64 blocs d'une autre.
- Deux blocs par vaisseau (demande de Luc, 6 décembre 2026) : la **console de navigation** (`RiftConsoleBlockEntity`,
  BlockEntity simple) porte l'identité du vaisseau (`VSX-XXXX`), les ancres apprises (clé), la sélection et l'heure du
  dernier saut (mise **avant** le saut pour voyager avec le vaisseau) ; le **générateur** (cinétique) porte les cellules
  et la charge. `JumpService.inspect(ship)` compte consoles, générateurs, émetteurs et blocs ; il faut exactement une
  console et un générateur. La clé de Create tourne le générateur (`useItemOn` renvoie SKIP pour `WrenchItem` ou le tag
  `c:tools/wrench`, sinon le menu s'ouvrait à la place). La console (quart de tour horizontal, même renvoi SKIP) et l'émetteur (rotation de Create
  autour de la face cliquée, demi-tour si on clique l'avant ou l'arrière) implémentent aussi `IWrenchable`. Écrans : `ConsoleScreen` (menu sans emplacement, données du
  générateur par `ContainerData`, générateur recherché chaque seconde) et `GeneratorScreen` (cellules + état).
- Formes : console, émetteur et ancres en `.noOcclusion()` ; console et émetteur ont des `VoxelShape` qui suivent leurs
  modèles (`content/BlockShapes` : boîtes décrites face au nord, tournées comme le blockstate). Les ancres ont aussi
  leur forme (socle, plinthe, piliers, cristal ; une par tier, dans `DimensionalAnchorBlock`).
- Cinétique Create (code Create décompilé avec Vineflower depuis le cache Gradle, Create est MIT) : générateur et palier
  sont des `RotatedPillarKineticBlock` + `IBE`, entités `KineticBlockEntity` / `GeneratingKineticBlockEntity`
  (sauvegarde dans `write`/`read(tag, registries, clientPacket)`, pas `saveAdditional`). `calculateStressApplied()`
  renvoie un impact **par tr/min** (stress réseau = impact × |vitesse|) : pour un stress fixe, impact = SU / |vitesse|,
  repoussé au réseau par `getOrCreateNetwork().updateStressFor(...)` quand la vitesse ou l'état change. `getSpeed()`
  vaut 0 en surcharge. Côté client, renvoyer `lastStressApplied` / `lastCapacityProvided` (synchronisés).
- Charge : `JumpService.startCharge` valide tout (espace compris) puis `RiftGeneratorBlockEntity.startCharge` ; le tick
  accumule 16 384/20 SU·s par tick si `getSpeed() != 0`, revalide chaque seconde (sans l'espace), et à la fin
  `completeCharge` lance le saut **hors du tick de l'entité** (`server.tell(new TickTask(...))`). Progression vers
  l'écran par les `ContainerData` du menu (valeurs 16 bits : pour mille, tr/min). `/rift charge` = bouton,
  `/rift jump` = saut immédiat sans charge (debug).
- Palier de volant : masses comptées toutes les 10 ticks dans le carré 9 x 9 du plan perpendiculaire à l'axe.
  Remplissage : impact = min(masses x 1 024, 90 % de la capacité libre) ; restitution (signal redstone) : source à la
  vitesse du réseau (dernière connue, sinon 64 tr/min), capacité masses x 1 024, vidée de sa part du stress.
- `jump/JumpService` : vérifications serveur (sur un vaisseau, un seul générateur, un émetteur, recharge, ancre connue,
  visible, dimension autorisée, accès, portée, espace d'arrivée libre) puis `ShipWarpService`. Le centre de la boîte
  englobante du vaisseau arrive à ancre + hauteur. Générateur et émetteur trouvés en parcourant les entités de bloc
  des chunks du plot (`ship.getPlot().getLoadedChunks()`).
- `network/` : vues serveur vers client (`AnchorViewPayload`, `ConsoleViewPayload`), intentions client
  (`AnchorSettingsPayload`, `ConsoleActionPayload`), portée vérifiée avec `Sable.HELPER.distanceSquaredWithSubLevels`.
  Pas de menus (pas de slots) : les écrans s'ouvrent sur un paquet. `client/` : `AnchorScreen`, `ConsoleScreen`, `GeneratorScreen`.
- Faille mortelle (fin du jalon 3) : `rift/RiftPassengers` (sort d'une entite : SAFE, KILL, REPEL). Assis = la monture
  la plus basse est dans le plot (`Sable.HELPER.isInPlotGrid(getRootVehicle())`). Epargnes : Creatif, Spectateur, tag
  `therift:rift_immune`, option `rifts.lethalRift` ; boss (`c:bosses`) repousses. Degats `therift:rift`
  (data/therift/damage_type, tags `minecraft:bypasses_*` : armure, effets, totem). Dans `JumpService.jump`, avant le
  saut, les victimes sont teleportees 4 blocs devant la faille de depart puis tuees : corps et objets restent la (sinon
  ils voyageaient avec le vaisseau). Les morts sont ignores par `warpSameLevel` et `DeferredRiderMoves`. Avertissements :
  `chargeEffects` (« Asseyez-vous », alarme les 10 dernieres s) et `RiftCrossing.tick` (chaque seconde, grincement).
- Voyageurs isoles : `RiftCrossing.transit` (plan de la faille franchi entre `xo` et la position, dans l'ellipse) ->
  `rift/EntityTransit.send` (`changeDimension` + `DimensionTransition`, marche aussi dans le meme monde ; vitesse gardee).
- End : `JumpService.guardedByDragon` (rayon `jumps.endDragonRadius`, dragon jamais tue ou dragon vivant).
- Chunks d'arrivee : `JumpService.keepArrivalLoaded` (ticket PORTAL, chaque seconde pendant la charge et la faille).
- Instantanes : `warp/ShipSnapshots` (fichier `<monde>/therift/snapshots/<id>.nbt` ecrit avant chaque saut, efface
  s'il reussit, restaure aussitot si le vaisseau a disparu ; au demarrage, seulement un avertissement dans le journal,
  `/rift snapshot list|restore|forget` pour les ops). `warp/SableSnapshotIO` : `SubLevelSerializer.toData(subLevel,
  List.of()).fullTag()` / `fullyLoad(level, fromData(tag))` (comme Dimensional Sable), vitesse remise a zero ; echoue
  proprement si le vaisseau existe encore (meme plot).
- Emetteurs T1/T2/T3 (demande de Luc, 7 decembre 2026) : meme classe `RiftEmitterBlock(properties, tier)`, meme entite
  de bloc (`EMITTER_BE` valide pour les trois blocs), `RiftEmitterBlockEntity.tier()`. `inspect` garde le meilleur
  emetteur ; `ShipState.emitterTier()` / `emitterProblem` (changer de dimension = tier 2, appele dans `validate` et
  `ServerViews`) ; tier 3 : pas de victimes dans `jump`, pas d'avertissement (`RiftPassengers.atRisk(player, tier)`).
  Modeles `block/rift_emitter_t2(_frame|_crystal)` et t3 definitifs (fil des modeles, valides par Luc), cristal choisi par tier dans `EmitterBeamRenderer` (le cristal T3 a 4 eclats
  satellites qui tournent avec lui). VoxelShape : T1 et T2 identiques, T3 avec l'anneau avant elargi (1..15, z 0..5).
- **Passage (vortex), remplace le sous-espace** (demande de Luc, 19 décembre 2026, d'après une vidéo de porte des
  étoiles) : plus de dimension `therift:subspace` ni de `SubspaceTransit` ; le saut est direct (`JumpService.jump`).
  Juste avant le warp, `jump/Passage.announce` envoie `PassagePayload(minMillis, otherLevel)` aux joueurs à bord (et
  `EntityTransit` au voyageur à pied). Client `client/RiftPassage` : couche de HUD au-dessus de tout (éclat, vortex
  dessiné en triangles POSITION_COLOR, éclat, fondu), `ReceivingLevelScreen` refusé par `ScreenEvent.Opening` (souris
  gardée), écran ouvert fermé au changement de monde ; ouverture quand la durée minimale est passée et
  `levelRenderer.isSectionCompiled(pos joueur)` pendant 6 ticks (même test que `LevelLoadStatusManager`), 30 s au plus.
  Durée minimale : config `passage` (3 s + 1 s / 1 000 blocs, 5 min max ; demandes de Luc), sécurité client : durée minimale + 30 s. Arrivée bloquée : refusée avant le départ
  par `validate` (plus d'attente ni de retour). Validé par Luc sur la première version (vortex au changement de
  monde) ; version sans sous-espace à tester en jeu.
  Sortie (demande de Luc du 19 décembre 2026) : avec des joueurs à bord, `jump/ArrivalHold` garde le vaisseau immobile
  dans la faille d'arrivée pendant le vortex (durée minimale + 10 ticks, faille ouverte d'autant), puis le pousse le long
  de la normale (élan dans ce sens, 6 blocs/s au moins, 20 ticks) ; amarrage à une ancre connecteur lancé à la sortie.
  Corrigé le 22 décembre 2026 : la remise à plat (`ShipStabilizer.hold`, 100 ticks) partait au saut et s'usait pendant l'attente ; le
  vaisseau freinait sans elle et s'immobilisait penché de 13,9° (défaut présent depuis `ArrivalHold`, sans rapport avec le poids du
  joueur). `ArrivalHold` la relance à la fin de la poussée. Mesuré au serveur, attente forcée sans joueur : 1,7° (1,6° avant le saut) ;
  Nether et amarrage vérifiés. Pas encore revu avec un joueur à bord.
  Vortex refait le 19 décembre 2026 d'après une 2e vidéo de Luc (tunnel de nuages) : fumée bleu-gris tourbillonnante
  (bruit de sinus à fréquences angulaires entières, domaine déformé), bords sombres, nuages violets et reflets roses
  vers le fond, trou violet, éclairs aléatoires (`bolt`, créneaux de 1,8 s) avec éclat bleuté.
  Intérieur de la faille (`RiftRenderer`) : spirale du vortex (polaire sur l'ellipse, anneaux, cœur blanc) à la couleur de la dimension.
  **Vortex redessiné (28 décembre 2026, demandes de Luc : « garder l'idée, en plus propre »)** : `client/RiftVortex` dessine le tunnel avec de vraies images de nuages,
  calculées à la connexion (environ 0,3 s, en arrière-plan). **Refusés par Luc** : vitre brisée au départ, îles et déchirures dans les parois, puis (31 décembre) toute
  faille ou ouverture au bout.
  **Le monde d'arrivée est le fond du tunnel (31 décembre 2026, demande de Luc, idée validée puis vue de la sortie réduite ; vu avec un vrai client dans le cloud, taille
  réduite validée par lui sur vidéo)** : ciel, îles lointaines et proches de `textures/misc/rift` (`world`, `layer`), pris dans des bras de nuages en spirale (`thick`, `shade`), visibles
  dès le début ; on avance vers eux et on y entre (`FLASH_IN_MS` 480). Lueur seule tant que le monde n'est pas connu (le client lit celui où il vient d'être mis, protocole inchangé).
  Naufrage : monde quitté (rien ne doit trahir la suite), effacé par le rouge, puis The Rift. Taille de la vue : `mouth` et le 1,15 de `thick`.
  **Pièges** : effacer la profondeur du HUD avant de dessiner, sinon les cœurs se découpent dans l'éclat ; fond opaque sous les nuages, qui s'ajoutent.
  Vus : même monde, Nether, naufrage, entrée et retour à pied. Pas vu en jeu : End. Aperçu hors du jeu : `blockbench/faille/apercu/PrevVortex.java`.
- Autres vaisseaux a l'arrivee (bug vu : deux vaisseaux a la meme ancre colles) : `ShipWarpService.otherShipIn` (Sable
  `ServerSubLevelContainer.getAllSubLevels()`, boites englobantes, groupe du vaisseau exclu) appele par
  `JumpService.otherShipAt` (volume de `findObstacle` + 2 blocs) dans `validate` (`status.therift.blocked_ship`). Verifie au serveur.
- `api/RiftJumpEvent` publie sur `NeoForge.EVENT_BUS` apres chaque saut reussi.
- `RiftGeneratorBlockEntity` implemente `Clearable` : sinon Sable, a l'assemblage, lachait les cellules au sol en plus
  de les copier dans le vaisseau (duplication).
- Gamme décorative (demande de Luc, validée sur rendus le 8 décembre 2026) : `content/DecoContent` (registres à
  part de `RiftContent`, ajout à l'onglet créatif par `BuildCreativeModeTabContentsEvent`, enregistré dans
  `TheRift`), 30 blocs à classes vanilla (dalles, escaliers, murets, piliers, `TransparentBlock`, `IronBarsBlock`,
  `RedstoneLampBlock`, `LanternBlock`). **Toutes les ressources sont générées** par `tools/make_deco.py` (textures
  copiées de `blockbench/deco/textures`, faites par `blockbench/deco/deco.py` ; blockstates, modèles, butin, tag
  `therift:decoration` mis dans `mineable/pickaxe`, tags `minecraft:slabs|stairs|walls`, recettes
  `recipe/crafting/deco` et `recipe/stonecutting`, noms FR/EN) : modifier le script puis le relancer, pas les JSON.
  Lueurs = calque gonflé de 0,01 avec `neoforge_data` block_light 15 (comme le minerai). Vérifié au serveur (butin,
  tags, chargement sans erreur) ; modèles non vus en jeu.
- **Pierre d'éveil, point de réapparition (28 décembre 2026, demande de Luc, dessin « cocon de pierre, ambre » choisi par lui ; vérifié au serveur et vu avec un vrai
  client dans le cloud, pas encore par Luc ; protocole réseau 21, donc même jar pour tous)** : `waking_stone` (`content/WakingStoneContent`, package `dimension/respawn`,
  rendu `client/WakingStoneRenderer`). Un clic en fait son point de réapparition ; chacun ne voit ouverte que la sienne (`WakingStonePayload`), lumière comprise.
  - **Dans The Rift, un lit ne fixe plus la réapparition** (choix de Luc), il ne sert qu'à passer la phase sombre. Hors de The Rift, lit ou pierre : le dernier choisi.
  - Posée par le jeu à l'approche d'un joueur, donc aussi dans un monde déjà exploré, et remise après un `rebuild` (`WakingStones.keep`) : refuge du village, entrée de chaque
    donjon, devant la porte de chaque boss, première salle du temple de l'île et devant sa coupole (`Temple.wakingPlaces`), jamais là où un joueur reconnecté est remis ni dans le passage d'une porte. **Chaque nouveau donjon s'ajoute à
    `DungeonRules.wakingPlaces`.** Ces pierres (`natural`) sont incassables.
  - **Chaque pierre posée par le jeu a son petit lieu** (28 décembre 2026, demande de Luc : elles semblaient posées au milieu de nulle part ; vérifié au serveur et vu avec un vrai client
    dans le cloud ; les neuf lieux validés par lui sur images) : `respawn/WakingShrine`, dessins en lignes de caractères vus de face : alcôve dans un mur (`forestNiche`, `reefNiche`), belvédère au bord du balcon du
    puits (`belvedere`, dans l'axe de la grande porte : Luc craignait que la pierre du premier Gardien, au fond du puits et dans le dos des joueurs, soit manquée), kiosque des récifs (`kiosk`), renfoncement du refuge (`refuge`), niche à panneaux du temple (`temple`). Bâti par le code avec la pierre, jamais dans les plans ni les tuiles :
    donc aussi dans un monde déjà exploré, et refait après un `rebuild`. Incassable (`WakingStones.isShrine`), même donjon vaincu. Un coffre n'est jamais remplacé ; au refuge, rien de ce qu'un
    joueur a posé : si la place est prise, la pierre va seule au plus près. Pierre déplacée par une mise à jour : la réapparition des joueurs suit (`moved`). Nouveau donjon = donner un lieu à
    chaque `WakingStones.Place`, contre un mur ou dans le décor, jamais au milieu du passage, visible en arrivant.
  - **Arrivée dégagée (31 décembre 2026, demande de Luc : on arrivait collé à un mur ; vérifié au serveur et vu avec un vrai client dans le cloud, monde neuf et monde déjà exploré ; aucune pierre déplacée, protocole
    inchangé, rien à lancer dans un monde déjà exploré)** : `respawn/WakingArrival`, pour toutes les pierres, celles des joueurs aussi, par la carte ou après une mort. Minecraft prenait la première case contre la pierre.
    On cherche à pied, à six pas au plus, la place la mieux dégagée (vers trois blocs de la pierre, sans eau, sol tout autour, jamais dans une arène ni une porte : `DungeonRules.refusesArrival`, **à compléter pour chaque
    nouveau donjon**), regard vers l'espace ouvert (`arrivalGoal` pour en imposer un, comme le lac à l'entrée des récifs). **Règle pour poser une pierre** : devant elle, à trois ou quatre blocs, un carré libre de 5 x 5
    (3 x 3 au moins), trois blocs de haut, sol plat à une marche près. Contrôle : `/rift waking` (`room` 1.8 ou plus voulu, 1.3 au moins), `/rift waking arrive` s'y place.
  - Celle-ci n'a plus de recette (celles déjà fabriquées marchent toujours). Les joueurs fabriquent la leur, voir ci-dessous.
  - **Pierre des joueurs et carte (29 décembre 2026, demande de Luc, dessin « bois et laiton, cristal violet » choisi par lui ; vérifié au serveur avec un faux joueur et avec un vrai client dans le
    cloud, pas encore revu par lui ; protocole réseau 23, donc même jar pour tous)** : `wayfarer_stone`, même bloc et mêmes règles (tous les mondes, sauf à bord d'un vaisseau et dans un donjon).
    `waking_map` (`WakingMapItem`) : clic droit, écran `client/menu/WakingMapScreen`, choisir une pierre, voyager.
    - `respawn/WakingAtlas` : pierres connues par joueur (attachement `waking_known`, gardé à la mort) ; toutes, celles des autres joueurs aussi, se découvrent sans clic en
      passant à côté (demande de Luc, 29 décembre 2026 : 24 blocs si on la voit, 8 sinon), la sienne à la pose. Le point de réapparition, lui, ne change qu'au clic. Son propriétaire peut la renommer. Pierre détruite : retirée des cartes.
    - `respawn/WakingTrip` : seulement vers les pierres du monde où l'on est (sinon elle remplacerait la balise de retour) ; 2 s de préparation, un coup reçu l'annule (voir le cocon) ; 10 s entre deux voyages ; refusé
      dans une arène fermée, pendant une scène et vers un biome encore fermé.
    - **Nouveau lieu de `WakingStones.Place` = un nom `waking.therift.place.*` dans `tools/make_waking_stone.py`**, et sa fin de clé dans `WakingMapScreen.lastWord`.
    - **Emplacement, obtention et cocon (29 décembre 2026, demandes de Luc ; vérifié au serveur et vu avec un vrai client dans le cloud ; validé par lui sur vidéo ; protocole réseau 24, même jar pour tous)** :
      - Donnée par la malle du refuge, avec la tenue ; rendue à qui n'en a plus, donc aussi aux joueurs d'avant. Plus de recette. `WakingMapItem.carries` est la seule façon de savoir si un joueur l'a.
      - Emplacement Curios `waking_map` (la malle l'y range), touche K (`key.therift.waking_map`) ; sans Curios, dans l'inventaire. Le clic droit l'ouvre, il ne la range pas.
      - Le vortex est remplacé par un cocon de huit pétales de pierre : `client/WakingCocoonClient` (étapes de `WakingCocoonPayload`, vues aussi par les autres joueurs). Il se ferme en 2 s, joueur retenu ; s'accroupir ou
        prendre un coup annule. Clos, on n'en voit que l'intérieur, profondeur effacée, jusqu'à ce que l'arrivée soit dessinée. Source `blockbench/waking_stone/waking_cocoon.bbmodel` (clips `close`, `hold`, `open`, `sink`),
        export par `make_waking_stone.py`, clips lus par `client/BlockClips` (à reprendre pour tout objet animé par clips). Sons `waking_cocoon`, `waking_cocoon_open` (`make_sounds.py --only`).
    - Écran, seconde version (Luc trouvait la première, des îles dessinées, belle mais trop vide : « une vraie carte » ; les deux maquettes gardées par lui, avec un bouton pour passer de l'une à l'autre ; vu
      avec un vrai client dans le cloud, pas encore par lui) : le vrai terrain, encre sur toile ou lumière sur la nuit (choix gardé dans `therift-client.toml`, `nightWakingMap`).
      - `respawn/WakingChart` note le terrain autour de chaque joueur à mesure qu'il le parcourt (une case = 8 blocs ; attachement `waking_seen`, terrain commun dans la SavedData `therift_waking_chart`) ;
        rien en Spectateur ni dans le Nether. **Un endroit visité avant cette version n'apparaît qu'en y repassant.**
      - **Déjà en partie dessinée par un explorateur (29 décembre 2026, demande de Luc ; vu avec un vrai client dans le cloud, monde neuf et monde déjà exploré, pas encore revu par lui ; protocole inchangé)** :
        `respawn/WakingSketch`, montré à qui ouvre la carte, sous ce qu'il a relevé lui-même. Que du terrain : aucune pierre d'éveil, rien des biomes fermés. L'île de départ vient de `waking/crash_island.bin.gz`
        (`node tools/make_waking_chart.js`, 10 s, **à relancer après un gros changement de l'île ou du village**). Plus loin : quatre endroits sur des îles ordinaires et la côte du premier récif, calculés une
        fois par monde hors du fil du serveur (15 s environ), gardés dans la SavedData `therift_waking_sketch`. Comparé au vrai terrain : 96 à 98 % des cases pareilles.
        **Pour lire le relief sans générer** : `RandomState.router().finalDensity()` point par point, 8 fois plus rapide que `getBaseHeight` ou `fillFromNoise`.
      - `client/menu/WakingChartArt` peint une feuille de 64 cases hors du fil principal, d'après la place dans le monde seulement : les feuilles se raccordent. Nouveau biome = une ligne dans `WakingChart.BIOMES`,
        `DAY`, `NIGHT` et `PLANTS`. Nouveau donjon = un dessin dans l'atlas et une ligne dans `WakingMapScreen.PLACES`.
      - **Quartiers du village (29 décembre 2026, demande de Luc ; vu avec un vrai client dans le cloud, sur les deux dessins, pas encore revu par lui ; client seulement, protocole inchangé)** : `WakingMapScreen.districts` et
        `emblems` lisent tout dans `client/Districts` : un nouveau quartier apparaît donc seul. De près, contour à sa couleur, emblème et nom ; attaqué, couleur de l'envahisseur qui bat ; pris, couleur fixe et
        hachures. De loin, seuls les quartiers attaqués ou pris se voient, par leur emblème au-dessus du village ; un clic dessus rapproche la carte. Trois crans de zoom en plus.
      - **Le vrai village en zoomant (29 décembre 2026, demande de Luc : « sinon c'est moche » ; vu avec un vrai client dans le cloud, sur les deux dessins, validé par lui sur images ; client seulement)** : dès le sixième
        cran, `WakingMapScreen.island` pose par-dessus les grosses cases l'île de départ à un pixel par bloc (`textures/gui/waking_map/island_day.png` et `island_night.png`), écrite par `make_waking_chart.js` d'après
        le dessus des tuiles : même commande à relancer après une retouche de l'île. Couleurs par matière dans sa table `MATTER`. Monde qui a encore l'ancien village (`Districts.all()` vide) : rien ne change.
      - **Toutes les îles au bloc près en zoomant (29 décembre 2026, demande de Luc : partout le détail du village ; vérifié au serveur et vu avec un vrai client dans le cloud, sur les deux dessins, validé par lui sur
        images ; protocole réseau 27, donc même jar pour tous)** : dès le sixième cran, la carte est faite de carreaux de 128 blocs, un pixel par bloc.
        - `respawn/WakingDetail` relève le dessus de chaque colonne (matière et hauteur) avec `WakingChart`, dans un fichier `therift_waking_detail_<x>_<z>` par feuille de 512 blocs (80 Ko au plus mesurés). Envoyé seulement
          quand la carte le montre, et seulement ce que le joueur a vu. Un endroit visité avant est relu dans les tronçons sauvegardés, hors du fil du serveur. Tout près du joueur, le relevé est refait : ses bâtiments apparaissent.
        - `respawn/WakingMatter` : matières et couleurs, d'après le nom du bloc. **Codes sauvegardés : une nouvelle matière s'ajoute à la fin de la liste, jamais au milieu.** Mêmes tons que `MATTER` de `make_waking_chart.js`.
        - `client/menu/WakingDetailArt` peint ; aux endroits de l'explorateur, pas relevés au bloc près, il adoucit les cases de 8 blocs et place des arbres au hasard. L'image de l'île de départ reste posée par-dessus.
      - **Boussole en haut à droite (29 décembre 2026, demande de Luc ; vue avec un vrai client dans le cloud, jour et phase sombre, île de départ et récif, validée par lui sur images ; protocole inchangé)** : qui porte la
        carte (inventaire ou emplacement) voit `client/menu/WakingCompass` (événements dans `client/WakingCompassHud`), cadran de 76 blocs de rayon tourné selon le regard, avec les mêmes feuilles et le même dessin que la grande
        carte ; pierres trop loin posées au bord. Cachée avec F1, F3, pendant une scène et par un bouton de la carte (`wakingCompass` de `therift-client.toml`). `WakingAtlas.follow` envoie chaque seconde ce qui est nouveau.
        Mini-cartes de JourneyMap et de Xaero : au même endroit, elles ne se dessinent pas (`JourneyMapMinimapMixin`, `XaeroMinimapMixin`, facultatifs) ; ailleurs, elles restent ; tout autre mod passe dessous.
        Source `blockbench/items/waking_map/waking_compass.bbmodel`, export par `make_waking_stone.py`.
      - Images : `blockbench/items/waking_map/waking_map_screen.bbmodel`. Base `client/menu/FrameScreen`, commune avec la carte du voyage (`JourneyScreen`), à reprendre pour tout nouvel écran de ce style.
  - Sources `blockbench/waking_stone`, `blockbench/wayfarer_stone` (clips `wake` et `idle`) et `blockbench/items/waking_map`, export par `tools/make_waking_stone.py`. Pas vérifié : son à l'oreille, plusieurs joueurs.
  - **Piège du rendu (31 décembre 2026, cristal gris filmé par Luc ; reproduit puis corrigé avec un vrai client dans le cloud)** : Minecraft garde `entityCutout(BLOCK_ATLAS)` pour la fin de l'image ; dessiné sous une lueur
    (`entityTranslucentEmissive`), il la recouvre dès qu'un autre bloc animé est en vue. Corps d'un bloc à lueur : `entityCutoutNoCull`, en entier, puis toutes ses lueurs.
- **Blockbench est l'outil de référence pour tout l'art du mod : modèles, textures et animations** (règles de Luc du 27 décembre 2026 : « le
  résultat est bien mieux sur Blockbench », « Blockbench doit être l'outil utilisé pour les textures, animations, etc. »). Les `.bbmodel` sont la
  source, textures intégrées comprises ; le jeu est exporté depuis eux, jamais l'inverse. Ne plus dessiner de texture ni de mouvement par script
  ou dans le code : un script peut seulement exporter depuis les `.bbmodel`. Existant à reprendre peu à peu : les textures de blocs, d'objets et
  de terrain viennent encore de scripts Python (`blockbench/*/*.py`) et de PNG, hors de tout `.bbmodel`.
- **Textures des créatures** (règles tirées de l'hippocampe des brumes, 28 décembre 2026 : retour de Thibaud « manque de shading, trop de
  bouillie de pixels », proposition validée par Luc « c'est parfait » ; avant / après dans `/mnt/project-files/creatures/hippocampe_texture/`).
  Pour toute nouvelle texture ; les créatures existantes ne sont pas refaites (Thibaud et Piottry les reprennent) :
  1. **Une rampe de 3 à 5 tons par matière** (corps, nageoires, cristal…), pas une couleur par pixel. Ombres plus bleues et plus saturées,
     lumières plus chaudes et plus claires. Environ 48 couleurs au plus pour 128 x 64 (hippocampe : 484 → 47).
  2. **Pas de bruit aléatoire** : moins de 5 % de pixels isolés (hippocampe : 24 % → 3 %). Le grain se fait en taches douces de 3 à 6 pixels
     qui suivent la forme ; un détail fait au moins 2 pixels, sinon il scintille à distance.
  3. **Lumière d'en haut sur les matières mates** : dessus un ton plus clair, côtés en dégradé du clair (haut) au foncé (bas), dessous deux
     tons plus sombre. L'écart entre faces doit dépasser le grain d'une face (sinon le cube paraît plat). Un dos foncé et un ventre clair
     voulus par le dessin (contre-ombrage, baleine de Thibaud) sont permis.
  4. **Cristaux et matières lumineuses à part** : ils brillent par la pointe. Dégradé blanc à la pointe → couleur saturée au pied, en bandes
     nettes, arête claire et reflet blanc d'un pixel sur la face avant, faces arrière un ton plus sombres. Leur appliquer le point 3 les éteint
     (premier essai de l'hippocampe refusé pour ça).
  5. **Reliefs** : un pixel d'ombre sous une arête, une rayure ou un surplomb ; rangée du bas des côtés un peu plus sombre ; yeux et motifs
     forts gardés à fort contraste, lisibles à 8 blocs.
  6. **Vérifier avant de livrer** : `python tools/check_texture.py blockbench/creatures/<nom>.bbmodel` (couleurs, pixels isolés, relief de
     chaque cube) ; montrer à Luc l'actuel et le nouveau de près **et** à distance de jeu.
- **Nouveaux modèles riggés en cinématique inverse** (demande de Luc, 27 décembre 2026 ; les modèles existants restent tels quels). Exemple à suivre :
  `blockbench/creatures/abyss_prowler.bbmodel` (Thibaud). Marche à suivre dans Blockbench 5 :
  1. Un os `rig_root` qui porte tout ; sous lui le corps et, à part, les contrôles (null objects) : ainsi les pieds restent posés quand le corps bouge.
  2. Chaque membre = **deux segments et un bout** : os du haut (`leg_front_left`), os du bas (`leg_front_left_lower`), groupe vide au bout
     (`front_left_tip`). Les pivots sont aux articulations ; aucune échelle sur les parents de la chaîne.
  3. Un null object `<membre>_ik` : cible = le bout, **racine renseignée** = l'os du haut, « verrouiller la rotation de la cible » si le pied
     doit rester à plat. Un null object `<membre>_pole` devant le genou ou derrière le coude, choisi comme pôle.
  4. On anime les contrôles (position) et le corps ; pas d'images clés de rotation sur les os de la chaîne, Blockbench les calcule.
     Images clés numériques en Linear ou Catmull-Rom (pas de Bézier ni de Molang), rotations locales, deux membres ne partagent aucun os.
  5. Pieds au sol = Y 0 sur les images clés d'appui : l'export en déduit la vitesse de marche (`gait_distance_per_cycle`).
  6. **Peu de rigs** (règle de Luc, 28 décembre 2026 : « il ne faut pas abuser sur le nombre de rigs pour que ça ne soit pas trop compliqué à
     animer », « je pense aux genoux et aux coudes ») : cinématique inverse seulement pour les jambes et les bras, une chaîne par membre qui plie
     au genou ou au coude ; le reste (queue, tête, ailes, mâchoire, doigts, décors) en os simples animés à la main. Le moins de contrôles possible.
- Export : `tools/blockbench_ik.py` (`bake_model`, de Thibaud) refait le calcul de Blockbench et l'écrit en rotations ordinaires sur une copie ;
  le `.bbmodel` garde ses contrôles. `tools/make_guardian.py` et `tools/make_creature_clips.py` l'appellent pour tous les modèles. `tools/test_blockbench_ik.py` vérifie le calcul.
- **Modèles riggés et sobres** (28 décembre 2026) : dans un clip, on anime les contrôles et jamais les os qu'ils plient. Peu de clés : les poses qui comptent, en
  Catmull-Rom (segments droits en linéaire), pas une clé tous les 1/20 s ; marche = 4 points par pied. Outils : `blockbench/creatures/outil/rig_ik.py`,
  `finish_rig.py`, `reduce_keys.py`. Les exports ajoutent les clés qu'il faut pour que le jeu suive la même courbe que Blockbench (boucles, segments mêlés).
  Faits ainsi : les trois Ermites et le forgeron (`stone_watcher`) ; récifs allégés sans rig. Ne pas relancer `make_guardian.py` en entier sans contrôler : il
  réécrit aussi les clips du Gardien, du petit golem et du rôdeur.
  **Corrigé le 29 décembre 2026** : l'export écrivait `false` au lieu de 0 dans les clips des trois Ermites ; le jeu refusait le fichier (« Clips illisibles » au journal du client)
  et les Ermites restaient figés. Après tout export, chercher cette ligne au journal. Vu avec un vrai client : poses et pinces de Thibaud ; combat pas rejoué.
- **Petit poisson des récifs** (`air_minnow`, modèle et nages de Piottry, 28 décembre 2026) : `swimslow` au calme, `swim` quand il file ou fuit
  (`ReefClient.minnow`, seuils `MINNOW_CALM` et `MINNOW_FAST`, en blocs par tick). Ses nageoires sont des chaînes à un seul segment : `blockbench_ik.py` les calcule depuis le 28 décembre 2026 (l'os vise la cible, comme Blockbench) et `make_reef_creatures.py` appelle `bake_model`, sinon elles restaient figées en nage lente. **Plans d'épaisseur 0** (nageoires, ailes, membranes) : leurs deux faces sont au même endroit ; les modèles des créatures sont dessinés avec faces arrière cachées (`entityTranslucentCull`, `entityCutout` pour le Gardien et son rocher), sinon elles clignotaient (vu sur le serveur par Pio).
- **Modèles des créatures lus dans Blockbench** (Thibaud, 28 décembre 2026) : `tools/make_blockbench_meshes.py` écrit `client/BlockbenchMeshes` d'après les
  `.bbmodel`, et `CreatureClient` s'en sert à la place de `CreatureMeshes` (qui ne garde que la selle de la raie). Larve d'écorce, oiseau des nuages, ronce, tortue de
  cristal et phalène refaites, hippocampe redessiné (nageoires, cornes). `gradlew generateGuardianModels` relance tous les exports (il faut numpy) : à
  relancer avec contrôle : l'export de ce lot lisse un peu autrement les clips pas encore réexportés (Gardien, golem, rôdeur, créatures d'avant). Méthode et état de son travail : `CONTEXTE_ANIMATIONS.md`.
- **Animations des créatures : dans Blockbench, plus dans le code**. Toute nouvelle animation ou retouche se fait en clips dans le `.bbmodel` (format de Thibaud : `animation.<id>.<clip>`, repère de
  Blockbench 5), puis le jeu joue les clips exportés ; le code ne garde que ce qui dépend du jeu en direct (regard, inclinaison, transparence).
  Le 27 décembre 2026, les formules de `CreatureAnimations` et `ReefDungeonClient` ont été recopiées en clips dans 23 `.bbmodel` par
  `blockbench/creatures/outil/bake_anims.py` (modèles inchangés ; ne plus le relancer sur un fichier retouché, il remplacerait les clips du
  même nom). **Le jeu joue maintenant ces clips** : `tools/make_creature_clips.py` (ou `gradlew generateCreatureClips`) les exporte dans
  `assets/therift/animations/creature/<id>.json`, lus par `client/CreatureClips` (relus par F3+T, sans relancer le jeu) ; `CreatureAnimations`
  et `ReefDungeonClient` ne gardent que le choix du clip, son temps et son poids (vitesse, état, action du serveur), le regard, l'inclinaison
  et la transparence. Nouvelle créature : l'ajouter à `CREATURES` de l'export. `Pose.clip` trouve « root » comme l'os du `.bbmodel` (chez
  Minecraft, `KeyframeAnimations` envoie « root » sur la racine du modèle). Comparé aux formules dans le cloud (même modèle, mêmes états) :
  2,5° d'écart au plus, 0,05° en moyenne ; vitesses arrondies de 0,5 % au plus pour refermer les boucles (mâchoire de la baleine : 31 s au
  lieu de 24). Pas vu en jeu. Anciens clips au signe du jeu (Gardien, veilleur, rocher, racines, récifs) retournés par `outil/flip_axes.py`,
  et `make_guardian.py` / `make_reef_creatures.py` convertissent tout : Java généré identique, octet pour octet.
- Créatures de The Rift (jalon 6, modèles seulement, 19-20 décembre 2026) : `blockbench/creatures/` (18 `.bbmodel`
  « Modded Entity », textures + calques `_glow`, générés par `outil/creatures.py`). Vitrine de dev (demande de Luc) :
  `src/dev/java/.../dev/showcase` (source set `dev`, hors du jar ; `ShowcaseModels` et `ShowcaseCreatures` générés par
  `outil/gen_java.py <racine du dépôt>`, avec les textures de `src/dev/resources/.../textures/entity/showcase`). Entités sans IA
  `therift:showcase_<id>` et œufs « Vitrine : … » dans l'onglet, enregistrés par `RegisterEvent` sans toucher à `RiftContent`.
  V2 (retours de Luc du 20 décembre 2026) : raie sans selle (selle = modèle à part `rift_ray_saddle`, couche comme le
  cheval, absente de la vitrine), tireur refait (géode à pétales), essaim et reine sans visage « sympa », créature de la
  faille plus massive, rôdeur / sentinelle / larve détaillés. `/function therift:showcase` (et `showcase_clear`) :
  les 18 en ligne à 14 blocs devant le joueur (`src/dev/resources/data/therift/function`, générés par `gen_java.py`).
  Volants du ciel (demande de Luc du 20 décembre 2026, validés sur rendus) : `sky_whale` (baleine des nues, rare et énorme,
  8 blocs, îlot sur le dos), `isle_glider` (planeur des îles, lézard à membranes, 5 blocs), `prism_moth` (phalène
  prismatique, petite, en nuées). Agrandis par `Model.scale(k)` de `bbent.py` (géométrie et décors x k, même densité de texels).
  **Baleine des nues refaite, mascotte du mod (27 décembre 2026, planches validées par Luc ; vue avec un vrai client dans le cloud, menu compris, pas
  encore revue en jeu par lui)** : modèle dans `blockbench/creatures/outil/whale.py` (`creatures.py` l'appelle), tête de béluga choisie par Luc, îlot aux
  couleurs de The Rift. **Il a refusé** les grands yeux façon manga, les joues roses et la marque au front : garder un petit œil sombre. Peau peinte par une
  fonction de la position (`Cube(skin=...)` de `bbent.py`), continue d'un cube à l'autre. Mêmes noms d'os qu'avant, plus `tree` et `lantern`.
  Relancer `whale.py`, puis `make_creatures.py` (remettre ensuite les icônes d'objets par git, il les réécrit) et `gen_java.py`. Aperçu rapide : `fastview.py`.
  Menu : `textures/gui/title/whale.png` + sa ligne dans `RiftBackdrop` (taille et place). `SkyWhale.getBoundingBoxForCulling` : sinon elle disparaît au bord de l'écran.
- Terrain de The Rift (jalon 6a, 20 décembre 2026 ; planche validée par Luc, `blockbench/terrain/terrain.py` →
  `textures/`) : `content/TerrainContent` (registres à part, onglet par `BuildCreativeModeTabContentsEvent` après la déco) :
  `abyss_stone`, `rift_dirt`, `rift_grass_block` (herbe refaite le 21 décembre 2026 d'après une texture de Luc, « le dessus ressemblait au nylium distordu » : `blockbench/terrain/grass3.py` relève dessus et côté sur `reference/herbe_luc_21dec.png`, variante « sur terre de faille » choisie, terre violette gardée ; `terrain.py` ne refait plus l'herbe) (`RiftGrassBlock` : meurt sous un bloc opaque, s'étend seulement sur
  `rift_dirt`, butin : terre sauf toucher de soie), eau de faille (`FluidType` + `BaseFlowingFluid` `rift_water` /
  `flowing_rift_water`, `LiquidBlock`, `rift_water_bucket` au modèle `neoforge:fluid_container`, dans le tag fluide
  `minecraft:water` pour nager, pêcher, éteindre ; rendu, brouillard violet et couche translucide dans `client/TerrainClient`).
  Tags `therift:terrain`, `therift:rift_soil` (pas `minecraft:dirt` : les plantes vanilla n'y poussent pas).
  Ressources générées par `tools/make_terrain.py` (copie des textures, eau animée 32 images, coulée 32 x 32, tags
  fusionnés sans écraser ceux des autres scripts). **Fusion avec la déco** (décision de Luc du 20 décembre 2026) : la
  pierre de faille du terrain est `riftstone` de `DecoContent` ; `blockbench/deco/deco.py` reprend pierre, polie et
  briques de la planche du terrain et recolore petites briques, gravée, pilier, veinées à la palette du terrain.
  `/rift blocks` (debug, `command/BlockGallery`) : tous les blocs du mod devant le joueur, une rangée par famille
  (classées d'après l'identifiant), un bloc sur deux, nom de famille en `text_display` (tag `rift_gallery`), fluide
  dans un bassin de verre. Les ancres posées ainsi s'inscrivent au registre sans propriétaire. `/rift blocks clear` (demande de Luc)
  retire la galerie : zone gardée dans un tag des noms de rangée (`rift_gallery_box_x1_y1_z1_x2_y2_z2`), blocs mis à l'air,
  terre posée sous les plantes remplacée par le sol voisin, objets lâchés retirés ; `/rift blocks` retire d'abord l'ancienne galerie.
  Bois de The Rift (20 décembre 2026, planches validées par Luc, `blockbench/wood` : `wood.py`, `wood2.py`, textures ;
  les PNG validés font foi, `wood2.py` ne les refait pas au pixel près) : `content/WoodContent`, quatre essences
  (`Species`) : bois de faille `rift_*`, forêt pétrifiée `petrified_log/wood` + `crystal_*` (pas de porte ni de
  trappe), bois de brume `mist_*` et de crépuscule `dusk_*` (construction, pas de pousse faute de texture). Par
  essence : bûche, bois, planches, dalle, escalier, barrière, portillon, porte, trappe, feuilles, pousse
  (`RiftSaplingBlock` : seulement sur `therift:rift_soil` ; arbres `worldgen/configured_feature/rift_tree` et
  `petrified_tree`). Portes, trappes et portillons réutilisent `BlockSetType.OAK` / `WoodType.OAK` (sons du chêne).
  Tags vanilla (logs(_that_burn), planks, wooden_*, fence_gates, leaves, saplings, mineable/axe et hoe) + tags
  `therift:<essence>_logs` ; recettes `recipe/crafting/wood`. Ressources générées par `tools/make_wood.py`
  (réutilise les fonctions de `make_deco.py` et `make_terrain.py`), icônes de porte dessinées dans `textures/item`.
  Inflammable sauf la forêt pétrifiée (`FireBlock.setFlammable` dans `FloraContent.commonSetup`, valeurs du chêne).
  Île de crash de la Déchirure (20 décembre 2026, demandes de Luc) : `world/CrashIsland` pose les 156 tuiles
  `structure/crash_island/tile_<i>_<j>.nbt` (64 x 64 colonnes, toute la hauteur, 832 x 176 x 768, air non stocké,
  ~18 M blocs, 47 Mo ; chaque tuile est retirée du cache du serveur après la pose) et rend
  les repères (blocs de structure DATA `therift:landing_center` / `village_spawn` / `condenser`), retirés à la pose
  sauf en mode retouche ; programme les ticks d'eau (vanilla et eau de faille). `/rift island place <origine> [edit]`
  et `/rift island export <origine> [sx sy sz]` (debug ; export dans `<monde>/generated/therift/structures/`, à
  recopier dans les ressources). Tuiles générées par `tools/make_island.js` (`node`, ~1 min ; `--dump` / `--region`
  pour les aperçus) : aire d'atterrissage 128 x 128 en cuvette, relief, étang et ruisseau en cascade, colonie de
  naufragés à 288 blocs à l'est (île agrandie x 4 en surface le 20 décembre, `K` = 2 dans le script ; blocs dans un
  `Uint16Array`, une `Map` ne tient pas 18 M d'entrées ; `node --max-old-space-size=8000`, ~3 min) (coques de dirigeables sur pilotis, grande salle, phare, hangar au condensateur cassé,
  serre, champs, chantier, quai, cimetière), coffres `loot_table/chests/crash_island/*`. Blocs de la Déchirure par la
  table `RIFT_BLOCKS` du script (noms vanilla remplacés : herbe/terre de faille, pierre des abysses, eau de faille, bois
  de faille / crépuscule / brume / cristal ; arbres faille, brume, crépuscule et pétrifiés) ; `'!'` devant un nom garde
  le vanilla (terre de la serre et des champs, pour cultiver). Pas d'herbes ni de fleurs vanilla sur l'herbe de faille.
  Terrain, bois, `/rift blocks` et île compilés et vérifiés au serveur le 20 décembre 2026 (pose en 10,7 s, centre
  d'atterrissage en Y origine + 98, coffres avec table de butin, aucun avertissement) ; poussé sur `main` à la demande de Luc.
  Île agrandie vérifiée au serveur le même jour : pose en 44 s (le serveur est figé pendant ce temps : à étaler sur
  plusieurs ticks si l'île doit être posée en jeu normal), aucun avertissement ; poussée sur `main` à la demande de Luc.
  **Village refait (26 décembre 2026, demande de Luc ; direction et maquette « abandonné » validées par Luc, pas encore vu en jeu)** : la colonie décrite
  ci-dessus est remplacée par un village abandonné sous la carcasse d'un dirigeable géant, `tools/village` (`village.js`, `kit.js`, `ruine.js`,
  `grid.js` ; `pose.js` retire ce qui ne tiendrait pas en jeu), appelé par `make_island.js`. Un seul endroit éclairé : le refuge dans la nacelle (lits,
  réapparition `village_spawn`), avec une lanterne sur un mât. Atelier du condensateur dans la queue du dirigeable, serre et champs au sud-est, cimetière au
  sud-ouest, quai à l'est ; 17 coffres ; sentier de l'aire en blocs du mod. Visible seulement là où l'île n'est pas encore générée.
  Toile de l'enveloppe : `content/VillageContent` (`airship_canvas`, `worn_airship_canvas`, variantes au hasard, brûle comme la laine, pas de
  recette), ressources par `tools/make_village.py`, textures `blockbench/village`. Seules 17 tuiles changent ; les autres ne diffèrent que par l'ordre de leur palette.
  **Blocs de la ville des naufragés (31 décembre 2026, 74 blocs validés par Luc sur captures en jeu)** : `content/RiggingContent` (toile, gréement, mobilier,
  intérieurs, guet et observatoire, artisans et port, scierie), ressources par `tools/make_rigging.py`, textures par `blockbench/village/{toile,greement,mobilier,interieurs,guet,artisans,scierie}.py`
  (enseignes : dessins en caractères dans `emblemes.py`, relief compris). `sawmill_blade` : un bloc posé au centre, dessin de 3 x 3. Blocs de
  deux de haut (`TallFurnitureBlock`) : poser `half=lower` et `half=upper` dans une structure. Vérifié au serveur et avec un vrai client dans le cloud (poses,
  clics, 75 recettes, sommeil). Pas essayé : feu, habitants dans les couchettes, son du gong.
  Vérifié au serveur (monde neuf) : pose, coffres et butin, condensateur, mort puis réapparition dans le refuge, rien qui tombe après
  12 000 ticks, tous les lieux accessibles à pied. Outils de maquette et de test hors du dépôt : `C:\Users\garra\work\rift-village` (`essai.js`,
  `vues.js`, `marche.js`, `tv.py`, `monde.py`, `compare.js`).
  **Raccords et atelier (27 décembre 2026, retours en jeu de Luc, maquette validée par lui, pas encore revu en jeu)** : `sol.js` calcule tout le
  terrain du village (aucune marche de plus d'un bloc) ; le bas de l'enveloppe descend jusque dans la terre. `atelier.js` : salle des machines
  fermée dans la queue (condensateur en 331 122 3, volant, moteurs, galerie), à la place du hangar du nord. Ruisseau de l'île, avant une
  crevasse aux murs verticaux : vallée creusée à la fin de `make_island.js`, reliée à l'étang. 21 tuiles changent. À refaire après toute
  retouche : `ile.js` puis `ilec.js` (morceaux en l'air, marches du sol sur toute l'île), `marches.js`. Vérifié au serveur, monde neuf.
  **Village en hauteur (27 décembre 2026, demandes de Luc : dirigeable moins abîmé, plus de verticalité ; maquette acceptée par lui, pas encore vu en
  jeu)** : enveloppe presque fermée, 57 blocs de haut et 128 de long, verrières, entrée par le nez ; aucune maison dehors. `etages.js` : tour
  centrale avec escalier, terrasses à 14, 26, 38 et 50 blocs du sol, cabanes suspendues, vigie ; 25 maisons, 18 coffres. `k.libre` = cases gardées vides à
  la fin (passages). 14 tuiles changent. **Piège** : l'île est posée tronçon par tronçon, un lit à cheval sur deux tronçons disparaît. Vérifié au serveur,
  mondes neufs : pose, coffres, condensateur, réapparition, rien qui tombe après 12 000 ticks ; accès à pied (51 lieux) calculés hors du jeu.
  **Allongé, ferme et ruelles (27 décembre 2026, demandes de Luc, maquette validée par lui, pas encore vu en jeu)** : 152 blocs de long, dos plus plat.
  `ferme.js` : champs en gradins, rigoles, cascades et verger sous les verrières du nez, à la place des champs et de la serre du dehors ; au-dessus,
  galerie, bacs suspendus et cabane du guetteur (`etages.js`). `ruelles.js` : échoppes, fontaine et barque derrière la nacelle et les maisons, vitres
  basses. `lumiere.js` retire les cultures trop à l'ombre (une culture sous 8 de lumière se casse). Mêmes 14 tuiles. Vérifié au serveur, monde neuf : pose,
  butin, condensateur, réapparition, eau et cultures intactes après 12 000 ticks ; 75 lieux accessibles à pied, calculés hors du jeu.
  **Grand atelier (28 décembre 2026, demande de Luc : « de l'extérieur ça fait juste un mur, et l'intérieur est pas ouf » ; maquette validée par lui, vérifié au serveur, pas
  encore vu en jeu)** : `grand_atelier.js` refait la queue du dirigeable après tout le reste du village, avec son propre tirage au hasard (aucun autre bloc du village ne bouge) : façade
  avec portail en relief, rosace-engrenage et balcon relié aux deux terrasses ; dedans, grande roue dans sa fosse, deux cuves, deux galeries, pont roulant, verrières.
  Condensateur, forge et coffres d'avant à la même place. 2 tuiles changent (11_5 et 11_6). Monde déjà exploré : `/rift temple build` à relancer. Vérifié sur un monde neuf et un monde à
  l'ancien atelier : pose et mise à jour bloc par bloc, butin, condensateur, forge rallumée, réapparition au refuge, pierre d'éveil restée en place, bloc de joueur gardé, rien qui
  tombe après 12 000 ticks, caméra de la forge libre ; accès à pied calculés hors du jeu. `update.bin.gz` contient maintenant huit anciennes versions :
  `node tools/temple_update.js --suite <tuiles du dernier commit>` ajoute la suivante sans avoir besoin des anciennes tuiles.
  **Entrée de l'atelier (28 décembre 2026, retour de Luc en jeu : « pas top l'entrée » ; proposition validée par lui sur images, vérifiée au serveur, pas encore vue en
  jeu)** : `entree.js`, posé après `grand_atelier.js` avec son propre tirage, remplace le porche : symétrique, deux vantaux ouverts, plafond de bois, un seul dallage du seuil au
  condensateur, puis un parvis d'ardoise qui s'use jusqu'à la rue ; les deux bornes de cristal devant le condensateur sont retirées. Plus de plafond ni de sol rayés, ni de sol qui
  s'arrête net dans l'herbe. Mêmes 2 tuiles, 446 cases. Monde déjà exploré : `/rift temple build` à relancer.
  **Petite ville en ruine autour du dirigeable (29 décembre 2026, demandes de Luc : neuf quartiers « toujours en ruine », proposition choisie par lui sur images ; vérifiée au serveur sur un monde neuf et un monde déjà exploré, pas vue avec un vrai client ; protocole inchangé)** : `quartiers.js` (artisans, guet, port,
  auberge), `ville.js` (marché, jardins, observatoire, chapelle, carrière, rues, 50 maisons, ruine), `carte.js` ; posés tout à la fin de `make_island.js`, avec leur propre tirage : le dirigeable, le temple et les cinq
  braseros du chemin qui passent là ne bougent pas. `carte.js` écrit `data/therift/village/quarters.json` pour les invasions (cœur, cases du service laissées vides, places des failles, bloc témoin enfoui) et arrête
  la génération si un quartier n'a plus d'accès large de deux blocs depuis la route de l'aire et depuis le dirigeable. Intérêts : troc, cultures, alerte, prévision, caisses, réparation, soin, filons, repas ; leur code est dans
  les invasions. Noms : `quarter.therift.<id>`. 18 tuiles changent ; monde déjà exploré : `/rift temple build` à relancer. **Piège** : une autre version de Node recompresse toutes les tuiles ; ne garder que celles dont le contenu change.
  **Site de coupe du bois et blocs flottants (29 décembre 2026, demande de Luc ; image acceptée par lui ; vérifié au serveur sur un monde neuf et un monde déjà exploré, pas vu avec un vrai client ; protocole inchangé)** :
  `bucherons.js` : scierie effondrée et sa roue sur le ruisseau, grue, piles de bois, souches et cabane, au nord-ouest près de l'étang, avec son propre tirage. Dixième quartier accepté par Luc, qui donnera du bois : **pas
  encore dans `quarters.json`**, il y entrera avec son service. `flottants.js`, passé après toute la ville, retire les morceaux de 14 blocs au plus qui ne tiennent que par une arête ou un coin (623 blocs), jamais ceux du
  dirigeable ni du chemin du temple. `quarters.json` a aussi `gates` : 5 à 10 bornes au bord de chaque quartier. Retouches de Luc dans la ville : un fichier `tools/village/retouches/<date>.json` par envoi, posé en
  dernier, comme pour le temple. Mêmes 18 tuiles ; monde déjà exploré : `/rift temple build` à relancer.
  **Bâtiments des QG (29 décembre 2026, idée de Luc : dans un quartier pris, un bâtiment devient le QG des envahisseurs ; images acceptées par lui ; vérifié au serveur sur un monde neuf et un monde déjà exploré, pas vu avec un
  vrai client ; protocole inchangé)** : `repaires.js` bâtit une halle en ruine au marché et élargit les entrées de la grande auberge et de la serre. `quarters.json` a `stronghold` par quartier (`box`, `graft` = place de la
  greffe, `door`), cherché et contrôlé par `carte.js` (table `QG`) : place autour de la greffe, puis chemin de 2 de large et 3 de haut jusqu'à la porte et jusqu'au cœur. Le site de coupe y est calculé mais retenu par
  `ATTENTE` dans `make_island.js` tant que son service n'existe pas. 6 tuiles changent ; monde déjà exploré : `/rift temple build` à relancer. Après une retouche de l'île : relancer aussi `make_waking_chart.js`.
  **Quartiers écartés (29 décembre 2026, demande de Luc : aucun collé à un autre ; vérifié au serveur, pas vu avec un vrai client ; protocole inchangé, aucune tuile changée)** : `carte.js` fait reculer ensemble les deux bords
  jusqu'à laisser environ 12 blocs (`ECART`), 8 au moins, sinon le script s'arrête ; cœur, service et QG restent dedans. Les bornes suivent. `former_gates` (`tools/village/bornes_avant.json`) : bornes des anciens tracés, que
  `QuarterServices` retire des mondes déjà explorés ; **y ajouter les bornes remplacées à chaque nouveau tracé**.
  **Tenue de naufragé, équipement gratuit du début (28 décembre 2026, demande de Luc, style « toile de dirigeable » choisi par lui sur images ; vérifié au serveur et vu avec
  un vrai client dans le cloud, pas encore joué par lui)** : `content/CastawayContent` : `castaway_cap|jacket|trousers|boots` (7 points d'armure et solidité du cuir, réparés
  à la toile de dirigeable), `castaway_blade` (5 de dégâts, niveau pierre, réparée au fer). Sans recette. Malle `castaway_trunk` (`village/CastawayTrunk`, incassable) entre les
  deux coffres du refuge : un clic donne la tenue et l'enfile, une fois par joueur (attachement `castaway_claimed`, gardé à la mort), étincelles visibles du seul joueur qui ne l'a
  pas prise. **Elle n'est pas dans les tuiles** : le jeu la pose à l'approche du refuge, donc aussi dans un monde déjà exploré ; place prise par un joueur = contre le mur libre le
  plus proche. Modèle porté : `client/CastawayClient`, un modèle humanoïde à nous (lunettes, foulard, épaulière, sacoche), à reprendre pour toute armure avec du relief. Source
  unique `blockbench/castaway/*.bbmodel` (textures et icônes intégrées), export par `tools/make_castaway.py`. Debug : `/rift trunk reset`.
- Cristaux et minerais de The Rift (20 décembre 2026, planche validée par Luc, `blockbench/crystals` : `ores.py`, textures) :
  `content/CrystalContent` (registres à part, onglet après le bois). Bloc de cristal = `rift_crystal_block` de la déco,
  texture reprise de la planche (`deco.py` la lit dans `blockbench/crystals/textures`, `make_deco.py` l'anime). Grappes
  `small|medium|large_rift_crystal_cluster` (`AmethystClusterBlock`, croix orientée par `facing`, lumière 2/3/5 ; butin :
  elles-mêmes au toucher de soie, la grande donne 2-4 `rift_dust`). Minerais dans la pierre de faille (`DropExperienceBlock`) :
  `rift_iron|copper|zinc|gold|redstone|lapis_ore` (objets vanilla, zinc brut de Create), `ember_crystal_ore` (lumière 5,
  donne `ember_crystal`, combustible 2 400 ticks par la data map `neoforge:furnace_fuels` (`minecraft:` seulement à partir de 1.21.2)), `rich_rift_ore` (lumière 7,
  2-4 `raw_rift`). Tags `c:ores`, `c:ores/<x>`, `c:ores_in_ground/riftstone`, `minecraft:<x>_ores` (cuisson vanilla),
  `needs_stone|iron_tool`. Ressources générées par `tools/make_crystals.py` (réutilise `make_terrain.py`). Pas encore de
  génération dans le monde, sauf l'île de crash : `make_island.js` y met ces minerais (cristal de braise à la place
  du charbon, faille riche plus rare que l'or ; demande de Luc du 20 décembre 2026, vérifié au serveur). Famille « Cristaux et minerais » dans `/rift blocks`.
  **Cristaux façon glace (27 décembre 2026, à l’essai sur le serveur de test, pas encore validés par Luc)** : textures, modèles et blockstates faits par
  `tools/make_ice_crystals.py`, à relancer après `make_deco`, `make_biomes`, `make_crystals` et `make_mechanics`, qui remettent les anciens.
  Anciens fichiers : `C:\Users\garra\work\rift-serveur\glace\anciens`.
- Flore et cultures de The Rift (préparées le 20 décembre 2026, planche `planche_flore_v1` ; noms affichés **en anglais
  dans toutes les langues**, comme le terrain et le bois (demande de Luc du 20 décembre 2026), `blockbench/flora` : `flora.py`, textures) : `content/FloraContent` (registres à part, onglet après les
  cristaux). `rift_farmland` (`RiftFarmlandBlock` : humidité comme la terre labourée, eau de faille comprise, redevient
  `rift_dirt` ; houe sur terre ou herbe de faille par `BlockEvent.BlockToolModificationEvent`), herbes `rift_short_grass`
  (`RiftPlantBlock`, poudre d'os → grande herbe, 1/8 de graines de blé d'éclat) et `tall_rift_grass`
  (`RiftTallGrassBlock`), `glow_mushroom` (`GlowMushroomBlock`, propriété `lit` suivant la pulsation `RiftPulse`, lumière 12/3),
  `rift_berry_bush` (`RiftBerryBushBlock`, âges 0-3, cueillette au clic droit, planté par `rift_berries`),
  `mist_bulb_plant` (planté par `mist_bulb`, comestible). Cultures `RiftCropBlock` (4 stades, seulement sur
  `rift_farmland`) : `shard_wheat` / `shadow_roots` / `lantern_berries` (lumière 9 mûre), graines `*_seeds`, récoltes
  `shard_wheat`, `shadow_root`, `lantern_berry` ; `shard_bread` (3 blés). Icônes des baies et du pain : définitives (planche mécanique) ; terre labourée : texture à moi gardée par Luc. Tags `minecraft:crops`, `bee_growables`, `c:seeds`, `c:crops`, `c:foods/*`, compostage
  (data map `neoforge:compostables`). Ressources générées par `tools/make_flora.py`. Famille « Flore et cultures » dans
  `/rift blocks` (terre labourée sous les cultures, mûres ; familles nommées en anglais). Compilé et vérifié au serveur le 20 décembre 2026 sans correction (`/rift blocks` : 108 blocs en 12 rangées, croissance à la poudre d'os, butin, bois qui brûle) ; houe, piétinement et humidité à voir en jeu.
- Blocs à mécanique de The Rift (20 décembre 2026, planche `planche_mecanique_v1` validée par Luc, `blockbench/mechanics` :
  `meca.py`, textures) : `content/MechanicsContent` (registres à part, onglet après la flore), ressources par
  `tools/make_mechanics.py` (copie aussi les icônes définitives `rift_berries` et `shard_bread`). `rift_cloud`
  (`RiftCloudBlock`, translucide : collision seulement pour une entité au-dessus, `context.isAbove`, donc traversable
  par le dessous ; rebond comme le slime sans dégâts, accroupi on s'y pose ; butin au toucher de soie), `floating_crystal`
  (`FloatingCrystalBlock` : miné par un joueur, ses objets s'envolent sans gravité, `playerDestroy`), champignon pulsant
  `pulse_mushroom_block` (`PulseMushroomBlock`, `lit`, lumière 12/2 ; butin : soie ou 0-2 champignons lumineux) et
  `pulse_mushroom_stem`, `drift_core` (lumière 8, résistant ; îles dérivantes : voir jalon 6, fin de la 6e).
  Pulsation (`content/RiftPulse`) : cycle commun lu dans l'heure du monde (plus un décalage dans The Rift, voir le sommeil), 15 600 ticks dont 3 600 éteints
  (10 min calme, 3 min sombre ; choix de Luc du 23 décembre 2026, avant 800 dont 200) ; chaque bloc `lit`
  (champignon lumineux et chapeau pulsant) se recale par un tick programmé au changement de phase, et au plus toutes les 20 s (`RESYNC`, pour suivre un
  sommeil qui décale le cycle). Rampes du ciel : 15 s.
  Famille « Rift Mechanics » dans `/rift blocks`. Compilé et vérifié au serveur avec le renommage (20 décembre 2026).
- Blocs de donjon de The Rift (20 décembre 2026, planches `planche_donjons_v1` / `v2` validées par Luc, `blockbench/dungeons` :
  textures (font foi), `dungeon.py`, `dungeon2.py` (chemins absolus de leur fil)) : `dimension/content/DungeonContent`
  (registres à part, onglet après les blocs à mécanique). Par type (`Theme` : `forest`, `crystal`, `abyss`), 19 blocs :
  `<t>_dungeon_bricks`, `cracked_`, briques spéciales (`rooted_forest`, `inlaid_crystal`, `oozing_abyss`), `chiseled_`,
  `<t>_dungeon_pillar` (dessus `_top`), `_tiles`, `_paving`, `smooth_<t>_dungeon_stone`, `_lamp` (lumière 15), dalles /
  escaliers / murets des briques, tuiles et pierre lisse. Communs : `dungeon_mechanism` (`DungeonMechanismBlock`, `state`
  broken / repaired / powered, lumière 10 alimenté), `final_dungeon_door` (`FinalDungeonDoorBlock`, `open` : cadre cutout
  sans collision), `creature_generator` (cage cutout, sans butin comme la porte). En créatif, clic droit main vide : état
  suivant du mécanisme, porte ouverte / fermée (pour voir les états ; vrai fonctionnement à l'étape 6f). Blocs de base sans
  recette (trouvés dans les donjons) ; dalles, escaliers, murets à l'établi et au tailleur, briques fissurées à la cuisson.
  Tag `therift:dungeon` (pioche). Ressources par `tools/make_dungeons.py` (réutilise `make_terrain.py` et `make_deco.py`).
  Familles « Forest / Crystal / Abyss Dungeon » et « Dungeon Mechanisms » dans `/rift blocks`. Compilé et vérifié au serveur le
  20 décembre 2026 après une correction (`SoundType.SPAWNER` n'existe pas en 1.21.1 : `METAL` comme le générateur vanilla) :
  `/rift blocks` 170 blocs en 17 rangées, états posés par `setblock`, `clear` OK, aucun avertissement.
  **Textures v3 de la forêt et des blocs communs (25 décembre 2026, retours de joueurs : « moche », « manque de relief » ; style
  validé par Luc sur rendus)** : `blockbench/dungeons/dungeon3.py` (carte de hauteur éclairée depuis le haut à gauche, rampe de
  couleurs) → `textures_v3`, que `make_dungeons.py` utilise pour les thèmes de `V3`. Variantes tirées au hasard dans les blockstates
  (`WEIGHTS`) ; briques gravées, lampe et mécanisme : modèle `framed` (cadre de 2 px, fond en creux d'un pixel, cube toujours opaque). Vu avec un
  vrai client dans le cloud : temple et arène (`docs/captures/donjon_textures_v3_*.png`). Le donjon pose les briques à racines
  une par une : la racine doit commencer et finir dans le bloc. Cristaux et abîme : anciennes textures, à refaire avec leur donjon (choix de Luc).
- Objets de The Rift (20 décembre 2026, planche `planche_objets_v1` validée par Luc, `blockbench/items/textures` ; armure
  portée de `blockbench/armor` (`armor.py`), provisoire, pas encore validée) : `dimension/content/ItemContent` (onglet après
  les donjons). Matières `rift_crystal`, `crystal_shard` (4 → 1 cristal), `abyss_dust`, `petrified_bark` (le cristal de braise
  reste `ember_crystal` de `CrystalContent`, icône de la planche des cristaux gardée). Deux séries `rift_crystal_*` et
  `petrified_bark_*` (épée, pioche, hache, pelle, houe, casque, plastron, jambières, bottes) : `SimpleTier` niveau fer
  (cristal, 320 utilisations, vitesse 7) et niveau diamant (écorce, 1 400, 7,5), matériaux d'armure `therift:rift_crystal`
  (défense du fer, enchantement 18) et `therift:petrified_bark` (diamant, robustesse 2), textures portées
  `textures/models/armor/<matériau>_layer_1|2.png`. Recettes aux motifs vanilla (bâtons `#c:rods/wooden`), tags vanilla
  (`swords`, `head_armor`…) et `c:tools/*`, `c:armors/*`. Parcours : `distress_beacon`, `rift_compass`,
  `forest|crystal|abyss_fragment` (rares, par 16), `rift_heart` (épique), `return_beacon`, `blueprint` (`BlueprintItem`,
  machine dans le data component `therift:blueprint_machine`, identifiant d'objet, affichée dans l'infobulle ;
  `BlueprintItem.of(id)`). Déplacements (décision de Luc du 20 décembre 2026, concept `blockbench/items/rift_deplacements_v1.png`) :
  `rift_glider` et `rift_grapple` (planeur : vol plané, voir jalon 6, fin de la 6e ; grappin : pareil) ; planeur refait en v2 (demande de Luc du 20 décembre 2026, planche `blockbench/travel/planche_planeur_v2.png` « nettement mieux » : aile delta de 3 blocs, `blockbench/travel/glider2.py` → `rift_glider_worn` + textures `glider_*` + icône ; en main à la 3e personne = modèle 3D (barre dans la main, aile au-dessus de la tête, `separate_transforms`), icône dans l'inventaire et à la 1re personne ; porte-armure bras baissés) ; grappin en main = modèle 3D du fil Blockbench
  (`rift_grapple_held`, chargeur `neoforge:separate_transforms`, icône dans l'inventaire). Porte de faille (modèles du fil
  Blockbench validés par Luc, `blockbench/travel` : `NOTES.md`, modèles, textures sous `textures/block/machine`) :
  `dimension/content/TravelContent`, `rift_gate_stone(_cracked|_mossy)`, `RiftGatePartBlock` (`facing`, `powered`,
  `mirrored` ; pilier lumineux `rift_gate_stone_lit`, `rift_gate_keystone`, coin `rift_gate_arch` en escalier, miroir = demi-tour,
  `rift_gate_socle`), `rift_gate_veil` (`RiftGateVeilBlock`, axe, sans collision ni objet). `dimension/world/RiftGate.place`
  pose l'arche 5 x 7 en ruine ou réparée ; debug `/rift gate ruined|repaired` (3 blocs devant le joueur). Modèles
  `rift_glider_worn` et `rift_grapple_hook` copiés dans `models/block` pour plus tard. Ressources par `tools/make_travel.py`.
  Réparation, alimentation et voyage rapide de la porte : plus tard. Compilé et vérifié au serveur le 20 décembre 2026 (`/rift gate ruined` 17 blocs, `repaired` 35 blocs). Effets des séries, usure des outils vanilla dans The Rift, balises, boussole et plans : plus tard
  (étapes 6b, 6f, 6g). Ressources par `tools/make_items.py`. Noms en anglais. Compilé et vérifié au serveur le 20 décembre
  2026 sans correction (30 objets, armure sur un porte-armure, plan avec son data component, aucun avertissement) ; usage en
  jeu et recettes à l'établi non vus.
- Boucliers, arcs et flèche (26 décembre 2026, planche validée par Luc, `blockbench/ranged` : `planche_boucliers_arcs_v1.png`, textures,
  modèles, `outil/draw.py` et `outil/models.py`) : dans `ItemContent`, classes `RiftShieldItem`, `RiftBowItem`, `CrystalArrowItem`, entité
  `entity/CrystalArrow`, client `client/RangedClient`. `rift_crystal_shield` (336 utilisations, 5 cristaux + 2 planches) et `rift_crystal_bow` (384,
  tendu en 0,8 s, dégâts normaux) se réparent dans The Rift ; `petrified_bark_shield` (1 000, ralentit 3 s qui le frappe) et `petrified_bark_bow` (1 000,
  tendu en 1,25 s, +25 %, ralentit 3 s) viennent de l'atelier. `crystal_arrow` (par 4) tombe deux fois moins vite. Effets dans `GearEffects`, tags
  `petrified_bark_bows` / `petrified_bark_shields`. Ressources par `tools/make_ranged.py` ; bouclier et arc d'écorce enchantés ajoutés au coffre du second
  Gardien (`GEAR` de `make_forest_dungeon.py`), page 6 du livre de l'équipement.
  **Règle des Gardiens** (choix de Luc) : un projectile, même d'un arc de Minecraft, fait la moitié de ses dégâts sur le cœur ouvert (`SylvanGuardian.SHOT`,
  avant les limites de vie) ; le coup au sol et la charge sont parés, mais le bouclier tombe 5 s et le joueur recule (`hit(..., heavy)`, `onBlockedBy`).
  Vérifié au serveur (tir, chute, dégâts, ralentissement, parades, joueur protégé, recettes, combat des deux Gardiens) et vu en main avec un vrai client
  dans le cloud. Pas vérifié : difficulté pour un vrai joueur, auto-réparation mesurée, distributeur.
- Machines du Rift Create (20 décembre 2026, modèles du fil Blockbench validés par Luc, `blockbench/machines` : `PARTS.md`,
  modèles, textures sous `textures/block/machine`, communes avec la porte de faille) : `dimension/content/MachineContent`
  (onglet après les déplacements ; pas d'import de Create). `RiftMachineBlock` (`facing` horizontal) : `rift_crusher`,
  `rift_press`, `rift_mixer`, `rift_workshop`, `rift_protector` (parties animées dessinées par
  `client/MachineRenderer` d'après `PARTS.md`, sauf le cristal du protecteur, fixe), convertisseurs `rotation_to_rift_converter` /
  `rift_to_rotation_converter`, `the_rift_anchor` ; `Condenser` (`broken`, modèle `broken_rift_condenser` pour le village),
  `Battery` (`level` 0-4, jauge), `Drill` (6 directions). Conduits `rift_conduit_t1|t2|t3`
  (`RiftConduitBlock extends PipeBlock`, cœur + bras multipart, se relient aux conduits et au tag `therift:rift_machine`).
  Ressources par `tools/make_machines.py`. Famille « Rift Create » dans `/rift blocks`. Fonctionnement :
  voir jalon 6, partie 4. `/rift stands [clear]` (`dimension/command/StandShowcase`, demande de Luc) : porte-armures sur
  des blocs de pierre polie devant le joueur (armures cristal et écorce complètes, planeur, grappin). Compilé et vérifié au serveur
  le 20 décembre 2026 (`/rift blocks` 192 blocs en 19 rangées, 4 porte-armures ; `clear` copie la liste des entités avant
  de les retirer, sinon une sur deux restait).
- Blocs des biomes de The Rift (21 décembre 2026, planche `planche_biomes_v4` validée par Luc, `blockbench/biomes` :
  textures (font foi), `biomes*.py` (dépendent de fichiers temporaires, non relançables tels quels)) :
  `dimension/content/BiomeContent` (onglet après les machines), 46 blocs + 2 corps de plantes pendantes + 24 dalles /
  escaliers / murets (`CUTS` : galets de faille, d'ardoise et d'abîme, ardoise polie, briques d'ardoise, strates, grès de
  cristal, planches d'os). Récifs (`golden_moss_block` sur terre de faille, tapis, `golden_grass`, `mossy_riftstone`,
  `cobbled_riftstone`, `rift_moss_block` + tapis, `rift_ivy` = `VineBlock`, `hanging_roots` + `_plant`, fleurs
  `golden_reef_flower`, `blue_reef_flower`, `golden_lantern_flower`), forêt (`rift_ash`, `rift_ash_layer` =
  `SnowLayerBlock` sans tick aléatoire donc sans fonte, `ash_gravel` qui tombe, `rift_slate` (colonne, donne les galets
  sauf soie), galets / polie / briques d'ardoise, `bone_log`, `bone_planks`, `dead_rift_bush`, `pale_lichen` =
  `GlowLichenBlock` lumière 7, `ash_mushroom`), cristaux (`crystal_sand` qui tombe, `crystal_sandstone`, strates
  mêlées / roses / blanches / mauves, blocs de cristal cyan et magenta, `geode_shell`, `budding_magenta_crystal`
  (`BuddingCrystalBlock` : fait pousser `magenta_crystal_cluster`), grappes cyan et magenta (éclats de cristal sauf
  soie), `crystal_sprouts`), abîme (`abyss_moss` et `veined_abyss_moss` sur pierre d'abîme, tapis, galets, pierre
  fissurée, `crimson_pulse_mushroom_block`, `abyss_tendrils` + `_plant`, `black_fern`, `red_bulb`). Plantes :
  `BiomePlantBlock` sur le tag `therift:biome_soil` (contient `therift:rift_soil`, où sont ajoutées les mousses) ;
  plantes pendantes `HangingPlantBlock` / `HangingPlantBodyBlock` (comme les lianes pleureuses). Lueurs : calque `_glow`
  (même géométrie pour les croix, gonflé de 0,01 pour les cubes). Ressources par `tools/make_biomes.py` (`make_terrain.py`
  fusionne maintenant `rift_soil` au lieu de l'écraser). Familles « Rift Reefs », « Petrified Forest Biome »,
  « Crystal Fields », « The Abyss », « Biome Stone Cuts » dans `/rift blocks` (lierre et lichen posés avec une face).
  Écrit le 21 décembre 2026, **pas encore compilé**. Génération dans le monde : fil de la 6a.
- Sons (21 décembre 2026, demandes de Luc ; plan sonore : https://claude.ai/artifact/NNYXHadtcY14ve9phS7YWw ; planche
  d'écoute : https://claude.ai/artifact/S8jT7WRq4nWaoSYZunR3Rr). Décision de Luc : bruitages par synthèse, banques CC0 /
  CC BY ensuite pour les cris des créatures ; musique de Scott Buckley (CC BY 4.0, crédit dans le mod, `CREDITS.md`, page
  CurseForge ; choix pour l'abîme et les boss dans le plan sonore, rien d'intégré encore). Lot 1, navigation, branché :
  23 sons `therift:navigation.<nom>` (`navigation/content/RiftSounds`, `SoundEvent.createVariableRangeEvent`), 36 Ogg
  mono (vortex en stéréo, `stream`) dans `assets/therift/sounds/navigation`. **Tout est généré** par
  `tools/make_sounds.py` (numpy + ffmpeg/libvorbis, pas encore lancé sous Windows : `pip install numpy`, ffmpeg dans le
  PATH) : fichiers, `sounds.json` et sous-titres `subtitles.therift.navigation.*` FR/EN fusionnés dans les langues ;
  ajouter un son = fonction `@sound(...)` dans le script + entrée dans `RiftSounds`. Plus aucun `SoundEvents.*` vanilla
  dans `navigation/`. Boucles côté client : `client/LoopSounds.keep(clé, son, source, position, volume, hauteur)` à
  appeler à chaque tick (fondu, arrêt sans nouvelle depuis 5 ticks, une instance par clé ; `ClientHooks.loop` depuis le
  code commun) : charge du générateur (blockstate `charging`, hauteur 0,8 → 1,4 avec la charge), faille ouverte
  (`RiftEntity`, remplace le grincement serveur de `RiftCrossing.tick`), rayon de l'émetteur (`EmitterBeamRenderer`),
  chargeur, palier de volant (hauteur suit la vitesse), vortex (`RiftPassage`, sans position). Ponctuels : début et fin
  de charge, compte à rebours, avertissement, ouverture et fermeture de faille (`RiftEntity.close`), départ, arrivée,
  sirène et cloche d'arrivée, mort, voyageur isolé, apprentissage, gravure, scan, connecteur (bras puis verrou 10 ticks
  après dans `dockTo`, bras qui rentre dans `clearDock`). Positions sur un vaisseau projetées par
  `Sable.HELPER.projectOutOfSubLevel`. Compilé (une correction : `volume` protégé, `Loop.startQuiet()`) et vérifié au
  serveur le 21 décembre 2026 (aucun avertissement, 23 sons = 23 entrées, 36 fichiers Ogg) ; pas encore écouté en jeu.
  Musique de l'abîme : « Katabasis I » de Scott Buckley (CC BY 4.0), MP3 sources dans `blockbench/music` (avec
  `CREDITS.md`), converti en `sounds/music/abyss.ogg` par `tools/make_sounds.py` (table `MUSIC`, il faut ffmpeg : pas
  installé sur le PC, conversion faite par Claude dans le conteneur), événement `therift:dimension.music.abyss`
  (`dimension/content/SoundContent`, enregistré dans `RiftDimension`), champ `effects.music` du biome abîme par
  `tools/make_rift_world.py` (table `MUSIC`) ; crédits dans `neoforge.mods.toml` et `CREDITS.md`. 4 autres morceaux
  (Balefire, Eyes In The Void, Juggernaut, Terminus) pour les boss et la sortie de donjon à l'étape 6f. Compilé et
  vérifié au serveur le 21 décembre 2026 (aucun avertissement, `reload` sans erreur) ; pas encore écouté en jeu.
  Ajoutés le 22 décembre 2026 (demande de Luc), aussi de Scott Buckley (CC BY 4.0) : « The Spaces Between » (île de crash,
  son `dimension.music.crash_island`) et « Aurora » (récifs et îles ordinaires, `rift_isles`, son `dimension.music.reefs`).
  Un nouveau morceau doit aussi être inscrit dans `SoundContent`, sinon les biomes ne chargent pas et le serveur ne
  démarre pas. Compilé et vérifié au serveur le 22 décembre 2026 (`reload` sans erreur) ; pas encore écoutés en jeu.
  `dimension/client/RiftMusic` (`SelectMusicEvent`, 22 décembre 2026, demande de Luc) : dans The Rift, musique du biome en
  survie et en créatif (Minecraft joue sa musique « créatif » dans toutes les dimensions sauf le Nether quand on peut
  voler), silence à la place de la musique vanilla dans un biome sans musique ; un morceau du mod en cours n'est pas
  coupé. Musique `null` = arrêt du morceau en cours et délai remis à 0 (le morceau du biome part tout de suite en y
  entrant). Compilé et serveur démarré le 22 décembre 2026 ; pas encore écouté en jeu.
  Cris des 9 créatures paisibles (24 décembre 2026, demande de Luc : pas de vrais cris d'animaux ; planche d'écoute
  https://claude.ai/artifact/R9Nxx5h7po6vphjkC4HkRY, v2 adoucie gardée « pour le moment ») : voix synthétiques (source
  glottale + 3 formants, cloches) générées par `tools/creature_voices/build.py <dossier> --ogg` (numpy + ffmpeg) dans
  `sounds/creature/<id>_<ambient|hurt|death><n>.ogg` (4 cris, 2 coups, 1 mort ; 63 Ogg mono). Événements
  `therift:dimension.creature.<id>.<ambient|hurt|death>` (`SoundContent.Cries`, constantes `GLEANER`… `SKY_WHALE`),
  sous-titres `subtitles.therift.creature.*` FR/EN, branchés dans les 9 classes de `dimension/entity`. Compilé et vérifié
  au serveur le 24 décembre 2026 (27 entrées, créatures blessées et tuées sans erreur) ; pas encore écouté en jeu.
- `client/ponder/` : scènes Ponder (jalon 4d). Packages prévus : `kinetics`, `compat`, `data`.
- **Failles redessinées (27 décembre 2026, demande de Luc, mélange « déchirure + ciel brisé », dosage B choisi par lui ; dessiné hors du jeu avec le vrai
  code, pas vu en jeu ; remplace les dessins de faille décrits plus haut)** : `dimension/client/RiftMesh` (failles des vaisseaux, naturelles, de secours et
  annonce d'arrivée) et `RiftLayers`. La vitre du ciel se fissure, des morceaux sautent, puis la déchirure s'ouvre ; à la fermeture (`RiftView.closing`), des
  fils la recousent. Décor vu dedans : images de `textures/misc/rift` (ciel, îles lointaines, îles proches ; The Rift, Nether, End, choisies d'après la
  couleur) décalées selon le regard, pas une vue en direct. Aucun shader à nous. `RiftEffects`, le masque en pixels et les traînées sont supprimés.
  Vu en jeu par Luc le même jour : l'effet lui plaît, « à utiliser pour les éléments de même logique ». Depuis (pas encore revu par lui) : dans The Rift, une
  faille montre toujours le monde normal (`Look.home`), et le ciel casse autour de l'œil du regard (`BrokenSky`, tout suit `Eye.age` ; aperçu
  `blockbench/faille/apercu/PrevSix.java`, image `docs/captures/oeil_ciel_brise.png`). Le menu reste sans cassure.
  Même vitre (27 décembre 2026, accord de Luc ; dessinée hors du jeu avec le vrai code, image `docs/captures/cassure_trois_effets.png`, pas vue en jeu) : vortex du
  naufrage (`RiftPassage.shatter`), œil de la voix et scène d'ouverture d'un biome (`RiftVoiceOverlay.drawBrokenEye`), éclair de tempête (`RiftStormClient.crack`,
  0,7 s, sans morceaux). Tous passent par `BrokenSky` : à réutiliser pour tout nouvel effet de ce genre. Aperçu : `blockbench/faille/apercu/PrevTrois.java`.
  Règles de traversée et tailles inchangées. **Piège** : chaque couche a son propre type de rendu, demandé une seule fois par faille ; l'ordre en dépend.
  À voir en jeu : Distant Horizons, shaders, lueur de Veil, cadrage de la première traversée. Pas encore refaits : plans du trailer.
  Sources copiées dans `blockbench/faille`. Outils : `C:\Users\garra\work\rift-portail` (`tex.js` textures, `essai.js`, `planchev.js`, `animv.js` dessin avec le vrai code), images
  `docs/captures/faille_dans_le_mod.*`.
- **Écran titre (27 décembre 2026, demande de Luc, maquette « à la faille » choisie par lui ; vérifié sur dessin avec le vrai code et au serveur, pas vu
  en jeu)** : package `dimension/client/menu`. `RiftMenu` remplace l'écran titre exact de Minecraft (`ScreenEvent.Opening` ; celui d'un autre mod est
  laissé), bouton en haut à droite pour passer de l'un à l'autre, choix gardé dans `config/therift-client.toml` (`MenuConfig`). `RiftTitleScreen` hérite
  de celui de Minecraft et remplace ses boutons en gardant actions, états et noms (d'autres mods les cherchent par leur nom) ; pas de Realms.
  `RiftBackdrop` : images de `textures/gui/title` dans un cadre de 1920 x 1080, glissement avec la souris, flottement ; vitesse = option « panorama » de
  Minecraft. La faille est le vrai dessin du jeu (`RiftMesh.draw`, demande de Luc du 27 décembre 2026 ; vu avec un vrai client dans le cloud, pas encore
  par lui) : elle suit donc tout changement de `RiftMesh`, mais sans la vitre brisée
  ni les éclats (`Look.bare`, choix de Luc : la cassure rendait mal ici). Le décor du menu est The Rift, donc la faille s'ouvre sur le monde normal
  (`Look.home`, remarque de Luc ; images `overworld_*` de `textures/misc/rift`, faites par `blockbench/faille/monde_normal.js`) et le dirigeable en sort. `RiftSwirl` ne sert plus qu'au « I » du logo. Même décor derrière les options et la liste des mondes (`mixin/ScreenPanoramaMixin`), musique « Celestial » (Scott Buckley, choix de Luc, son
  `dimension.music.title`).
  **Pièges** : le shader `position_tex_color` jette tout ce qui a une opacité sous 0,1 (ombres douces : multiplier) ; la police `therift:title` se dessine
  de y - 4 à y + 8. Images et rendu de contrôle, sans client visible : `C:\Users\garra\work\rift-menu` (`export.js`, `gen.js`, `essai.sh`), capture
  `docs/captures/menu_titre.png`.
- **Visuels de promotion (27 décembre 2026, demande de Luc, menu et logo validés par lui)** : `docs/promo` (logo, avatar, bannières, miniature, autocollants,
  éléments détourés), scripts et mode d'emploi dans `blockbench/promo`. La baleine est la mascotte : toujours au premier plan ; sur une bannière, faille
  (sans vitre brisée, ouverte sur le monde normal comme au menu), dirigeable bien visible et îles derrière ; dirigeable aussi sur le logo et l'avatar (demande de Luc). Logo validé par Luc : `therift_logo.png` (jar, 256 px) et `docs/curseforge/logo.png` (512 px) sont `logo_1024.png` réduit.
- **Aventure jouable jusqu'au boss de la forêt (29 décembre 2026, demande de Luc : un test de bout en bout sur le serveur, rien de plus après ce boss)** :
  - `dimension/quest` : `Guide.next` donne l'étape suivante d'un joueur (temple, forge s'il porte le cœur, donjon des récifs puis de la forêt non vaincu le plus proche) ; la
    boussole de faille (`RiftCompassItem`) la montre, clic droit = lieu et distance. **Chaque nouveau donjon s'ajoute à `Guide.next`.** Donnée par la malle du refuge, qui en rend une à
    qui l'a perdue. Source `blockbench/items/compass/rift_compass.bbmodel`, export et textes par `tools/make_compass.py`, à relancer après `make_items.py` (qui remet l'ancien modèle).
  - `world/RiftOpening` : dans un monde où The Rift n'a jamais été généré, l'île géante la plus proche de l'aire est un récif et sa plus proche voisine une forêt (choix de Luc) ;
    `<monde>/therift/first_islands` le note, les mondes déjà explorés ne changent pas. Sur 3 000 graines : bord du récif à 1 050 blocs du départ (médiane), 1 597 (99 %), 2 761 au pire ;
    puis 946 blocs de vide jusqu'à la forêt (médiane), 1 727 au pire.
  - Journaux du village corrigés (`make_journals.py`) : durée de la phase sombre, place des terres, chemin à suivre.
  - Hub du serveur de test (mod RiftGate, hors du dépôt, 1.6.0) : borne et menu « Aventure », qui remettent le parcours à neuf et le joueur à zéro (3 min), pour rejouer depuis le début dans le même monde.
    **Un donjon ajouté à `Guide.next` s'y ajoute aussi (`Adventure.Step`)**, et toute nouvelle donnée gardée par joueur va dans `Adventure.MEMORY`.
  - Vérifié au serveur, monde neuf, graine 2026 : malle, boussole à chaque étape, forge rallumée, Ermite des lagons battu, forêt ouverte et entrée sans rejet, Gardien battu, plus rien à
    montrer ensuite ; monde sans le fichier : îles au hasard comme avant. Boussole et réveil de l'Ermite vus avec un vrai client. Trajets calculés sur le terrain généré (planeur puis grappin, avec
    marge) : possibles. Temple et énigmes pas rejoués, téléportations entre les étapes, trajets pas volés par un vrai joueur, combats faits par un faux joueur très résistant.
- **Mondes plus variés (29 décembre 2026, demande de Luc : « ne pas voir deux fois le même monde » ; vérifié au serveur et sur cartes, pas vu en jeu ; protocole réseau 22, donc même jar pour
  tous)** : la graine comptait, mais une île géante restait au milieu d'une case fixe de 2 048 blocs, donc toujours dans les quatre mêmes diagonales autour du départ.
  - `GiantIslands` : quadrillage décalé par la graine, île n'importe où dans sa case, 1 500 blocs entre deux centres (1 250 au moins), rayon 365 à 500, contour `Shape` (envoyé au client pour le regard). **Trouver une
    case par `GiantIslands.cellX` / `cellZ`, jamais en divisant par `CELL`** ; un donjon au bord de son île peut tomber dans la case d'à côté (`GiantIslandPlacement`). Premier récif puis forêt : règle gardée.
  - `WorldCharacter` (densités `character_*`) : par monde et par région, nombre, taille (`island_broad`), hauteur et relief des îles ordinaires.
  - Seulement dans un monde où The Rift n'a jamais été généré (`<monde>/therift/scattered_islands`, `RiftOpening`) ; ailleurs, terrain identique à avant, mesuré. Effacer la dimension d'un monde fait donc changer ses îles.
  - Mesuré sur 5 000 graines : premier récif dans toutes les directions, centre à 1 427 blocs (médiane), 1 948 (99 %) ; forêt ensuite à 1 633 et 2 260. Vides à franchir pas plus larges qu'avant (10 graines). Même temps de génération.
  - Toujours pareils d'un monde à l'autre : île de départ, temple, village, plan de chaque donjon (orientation et tirages à part).
- **Progrès (29 décembre 2026, demande de Luc, parcours validé par lui ; vérifiés au serveur avec un faux joueur, écran vu avec un vrai client dans le cloud, pas encore joués par lui)** : 53 progrès
  en trois onglets, aventure (jusqu'au Gardien réactivé), vie, navigation. Une ligne droite à suivre, des branches facultatives autour, aucun objet donné, aucune solution dans les textes.
  - `tools/make_advancements.py` écrit tout (données, textes, place de chacun) : le modifier, jamais les JSON. Dans le code, `dimension/progress/Milestones.award(joueur, "onglet/nom")` au bon moment ;
    pour la navigation, `navigation/progress/NavigationMilestones`. **Chaque nouveau donjon, boss ou grande étape = une ligne dans le script et un appel.**
  - Un progrès gagné pendant une cinématique, la voix ou une mort attend la fin (`RiftVoice.free`). Un joueur d'avant les progrès retrouve à la connexion l'arrivée, la tenue, la mort, l'Ermite des
    lagons et le Gardien ; pas les autres.
  - Place imposée au démarrage d'après `advancement_layout.json`, sinon Minecraft range l'arbre à sa façon. Icône de la baleine : objet `milestone_icon`, absent des onglets créatifs.
  - **Écran « carte du voyage » (29 décembre 2026, demande de Luc, maquette validée par lui ; vu avec un vrai client dans le cloud, pas encore par lui ; client seulement, protocole inchangé)** :
    `client/menu/JourneyScreen` remplace l'écran de Minecraft (`RiftMenu`, choix gardé dans `therift-client.toml`, bouton en haut à droite dans les deux sens).
    Tout est placé dans un cadre de 1920 x 1080, indépendant de la taille d'interface. Le client lit `assets/therift/journey.json`, écrit par `make_advancements.py` : le serveur n'envoie que les progrès visibles.
    Images : `blockbench/promo/succes` (`iles.js`, `prev.py`, puis `textures.py <dépôt>`). Fichier illisible : l'écran de Minecraft reste.
    - **Refonte (même jour, demandes de Luc ; vue avec un vrai client dans le cloud, pas encore validée par lui)** : l'aventure s'ouvre sur une carte des lieux ; un clic ouvre la page du lieu, dont la fiche ne liste que ses
      succès. Avant la première entrée dans The Rift, seule la page Navigation existe (`JourneyScreen.tabs`).
    - **Une ligne pointillée = le premier succès est indispensable au second en jouant normalement** (`NEEDS` de `tools/journey_map.py`) ; un succès libre est rangé par thème, sans ligne. Elle ne s'allume que si les deux
      sont obtenus. On ne bloque jamais un succès parce que le précédent manque.
    - **Nouveau progrès = une place dans `BANDS` de `tools/journey_map.py`** (le script s'arrête sinon), dans `NEEDS` s'il dépend d'un autre, dans `MAIN` s'il est sur le chemin ; nouveau lieu = `PLACES`, `ROADS` et une page.
    - **Images des lieux (29 décembre 2026, Luc : « le temple ne ressemble pas vraiment à celui in-game » ; vues avec un vrai client dans le cloud, validées par lui sur images)** : temple, village, récifs et forêt sont
      découpés dans les vrais blocs du jeu, plus jamais redessinés à la main. `blockbench/promo/succes/reels.js`, à relancer après une grosse retouche d'un lieu ; nouveau lieu = pareil.
  - À écrire avec leur contenu : retour à la maison, champs de cristaux, abîme, boss final.
- **Invasions du village (29 décembre 2026, demande de Luc ; essayées au serveur avec de faux joueurs et vues avec un vrai client dans le cloud, dans la vraie ville, monde neuf et monde déjà exploré, pas encore par lui ;
  nouveaux blocs et entité, donc même jar pour tous)** : les monstres des biomes captifs attaquent le village pour étendre leur territoire. Attaque perdue = « un quartier pris, à libérer » ;
  le dirigeable n'est jamais pris (choix de Luc). Rien d'indispensable à l'aventure n'est en jeu.
  - Package `dimension/invasion` (`Invasion` = règles) : après la forge rallumée (10 min de répit), au plus une attaque par heure, une seule à la fois, juste avant une phase sombre et si un joueur est au village ;
    récifs d'abord, forêt une fois l'Ermite battu, puis les cristaux (ci-dessous). Trois vagues, un porteur plante une greffe au cœur du quartier : arrachée à temps, rien n'est perdu. Nouveau biome = une valeur d'`Attacker`.
  - `Defenders` (demande de Luc du même jour, essayé au serveur avec de faux joueurs) : ne comptent que les joueurs du village qui jouent vraiment, ni inactifs depuis 5 min (`invasions.idleMinutes` ; ni regard ni
    action, marcher ne suffit pas), ni dans un donjon ou le temple. Aucun : pas d'attaque, et une alerte déjà donnée s'annule en 15 s. Force refaite à chaque vague : +50 % de monstres par joueur en plus (quatre au plus),
    et par donjon battu au-delà de celui attendu (`progress`, joueur le plus avancé sur place) +20 % de vie, +10 % de dégâts et de nombre. **Chaque nouveau donjon s'ajoute à `Defenders.progress`.**
  - **Cristaux, après le Gardien (même jour, décision de Luc : « la Reine cherche juste à tuer les explorateurs » ; essayés au serveur avec de faux joueurs, pas vus avec un client)** :
    `Attacker.CRYSTAL` (`hunts`) ne vise pas un quartier mais les joueurs. Ni greffe, ni quartier pris ; un joueur tué n'est plus poursuivi, tous tués = la chasse est finie, sans autre perte. Créatures
    existantes : essaim d'éclats, arpenteur prismatique, tireur de cristal. Un chasseur qui ne voit personne depuis 20 s est rapproché par la faille, même d'un joueur perché. Paix quand la clé de
    l'abîme est gagnée (Reine battue, à venir). `Invasion.inVillage` compte aussi les quartiers qui dépassent du rayon : au cœur du marché, un joueur n'était pas vu comme défenseur.
  - `Occupation` change le décor du quartier pris et le rend bloc par bloc : seulement les blocs identiques à la tuile, jamais ceux d'un joueur. La greffe ne se plante que dans une case d'air. Le lierre ne pousse pas dans un quartier.
  - `village/Quarter` lit `data/therift/village/quarters.json`, écrit par le fil qui bâtit la ville (contrat : `/mnt/project-files/invasions/quartiers.md`). `proof` = un bloc de la ville : absent, ni attaque ni
    bloc de service (monde pas encore mis à jour). Sans ce fichier, aucune invasion.
  - `village/QuarterServices` : l'intérêt de chaque quartier, coupé tant qu'il est pris : `salvage` caisses, `lookout` alerte 2 min avant au lieu de 30 s et quartier visé connu, `repair` établi (un objet par joueur,
    12 min au plus), `trade` troc, `growth` cultures deux fois plus rapides, `forecast` tempête et ruine jamais vue, `healing` bassin, `ore` filons, `meal` marmite (cœurs en plus 10 min). Blocs posés par le jeu à
    l'approche d'un joueur, jamais dans les tuiles. Un cycle = 13 min.
  - **Brèche, repères et reprise (29 décembre 2026, retours de Luc en jeu ; QG et décor validés par lui sur images ; vus avec un vrai client dans le cloud, reprise jouée par de faux joueurs ; protocole réseau 25, même jar pour tous)**, remplace
    ce qui la contredit ci-dessus :
    - Brèche : volume fixe qui se déchire du sol (`client/BreachRenderer`, `blockbench/invasion/breach_*.bbmodel`), plus jamais tournée vers la caméra ; elle se referme une fois la vague passée.
    - Place d'une brèche (29 décembre 2026, Luc : certaines s'ouvraient face à un mur ou dans le sol ; vérifié au serveur sur les dix quartiers et vu avec un vrai client dans le cloud) : `invasion/BreachSite` la cherche dans
      les blocs du moment, à pied depuis le cœur (28 à 54 pas) : volume du modèle libre, sol plat, au moins neuf blocs de rue devant la gueule. `arrivals` de `quarters.json` ne sert plus à les placer.
    - Intérieur de la brèche (29 décembre 2026, demande de Luc : reprendre l'intérieur de l'ancienne faille, ouvert sur leur biome ; vu avec un vrai client dans le cloud, pas encore par lui ; client seulement) :
      `client/BreachView`, trois images par biome (ciel, loin, près) décalées selon le regard, posées dans l'os `view` du modèle. Ce sont de vraies vues du jeu, découpées d'après leur profondeur par
      `blockbench/invasion/outil/views.py`, rangées dans `breach_views.bbmodel`. Nouveau biome = trois images de plus, sinon la gueule est vide.
    - Quartier pris : décor par taches et grandes pousses (`Growths`), et un bâtiment devient le QG (`stronghold` de `quarters.json` : boîte, case de la greffe, porte ; absent = greffe au cœur). `Siege` : tant qu'un joueur est dans
      le quartier, la greffe fait naître des monstres, sans butin ni expérience ; le chef mort, on la frappe jusqu'à la détruire ; elle appelle à l'aide à chaque tiers perdu et se soigne si on la laisse.
      Quartier libéré : les survivants courent vers une brèche (`rout`).
      Ni mur, ni chute, ni bousculade ne blessent un envahisseur (`Invasion.onHurt`) : le décor qui pousse étouffait le chef, et la greffe se dévoilait sans combat.
    - État envoyé aux clients par `invasion/District` ; **chez le client, tout se lit dans `client/Districts`** (place, forme, couleur, état, emblème) : `DistrictHud` (nom en entrant, plaque du haut, repère et distance),
      `DistrictLights` (limite, colonnes de lumière), bornes `quarter_post` aux `gates`, `ServiceSigns` (emblème, texte et état au-dessus de chaque service).
    - Nouveau quartier = sa couleur dans `Quarter.color`, son nom et sa ligne dans `tools/make_quarters.py`, un emblème dans `blockbench/quarters/emblems.bbmodel`. Dixième quartier : `lumber`, service `timber` (pile de bois, une
      fois par cycle).
    - Le hub de test lit les lignes « - id (service): état » et « Attack: … » de `/rift invasion status` : ne pas changer leur forme.
  - Tempêtes : l'attente est maintenant tirée d'avance (`RiftWorldData.stormIn`), même hasard qu'avant.
  - `RuinFinder` cherche une ruine sans demander de tronçon ni bloquer le serveur : à reprendre à la place de `findNearestMapStructure`.
  - Sources `blockbench/invasion` et `blockbench/quarters` (premier jet), exports `tools/make_invasion.py` et `tools/make_quarters.py`. Debug : `/rift invasion status|start|take|free|stop|reset` ; le hub de test doit appeler
    `reset` quand il remet l'aventure à neuf.
  - **Désactivation (29 décembre 2026, demande de Luc)** : `invasions.enabled = false` dans `therift-dimension-server.toml`, lu en direct (`Invasion.peace`) : plus d'attaque, celle en cours s'arrête, les
    quartiers pris sont rendus à l'approche d'un joueur, sans récompense ; `start` et `take` sont refusés, `free`, `stop`, `reset` et `status` marchent. Le réactiver ne rend pas les quartiers aux monstres.
  - **Musique (29 décembre 2026, Luc a choisi les deux morceaux composés pour le mod plutôt que « Goliath », « plus combat de boss » ; reconnue dans le son d'un vrai client dans le cloud, pas encore
    écoutée en jeu par lui ; protocole réseau 26, donc même jar pour tous)** : `siege` (récifs, forêt) et `hunt` (chasse des cristaux), chacun en quatre fichiers `invasion_<nom>_<alert|fight|won|lost>` :
    montée des 30 dernières secondes de l'alerte, boucle de 80 s, une fin par issue. `invasion/InvasionMusic` dit aux joueurs du village où en est l'attaque, `client/InvasionMusicClient` joue ;
    `RiftMusic` tait le biome pendant ce temps. Muette pendant une cinématique ou la musique d'un boss. Partitions et rendu : `tools/invasion_music` (`python rendre.py piste_a`, il faut fluidsynth).
    **Piège** : ne jamais lancer un son `canStartSilent` quand son curseur est à zéro : Minecraft le coupe avant de l'avoir ouvert et garde son canal ; après huit, plus aucune musique ne passe
    jusqu'au redémarrage. `LoopSounds` avait ce défaut (corrigé).
- **Ville vivante, premier lot (30 décembre 2026, demande de Luc, plan, maquettes et intérieur du dirigeable validés par lui ; essayé au serveur et avec un vrai client dans le cloud, pas encore joué par lui ; protocole
  réseau 28, donc même jar pour tous)** : la ville renaît avec des habitants, l'équipage de l'Albatros dispersé par la Créature. Plan : https://claude.ai/artifact/LVvraf1pnjFLJqv4yfnUw3
  - Package `dimension/town`. `Town` (règles, une seconde à la fois), `TownData` (SavedData), `TownPlan` (lit `data/therift/village/town.json` et `levels/*.bin.gz`), `Builder` (pose bloc par bloc), `Residents` et `Resident`
    (journée, repas, lits, défense), `Roster` (qui arrive et quand), `Route` (chemins longs), `TownDesk` (table de la ville, posée par le jeu), `Talk`. Écran `client/menu/TownScreen`, dialogue `client/TalkOverlay`.
  - Commence après la forge rallumée. Lot 1 : site de coupe, auberge, jardins, ruine puis niveaux 1 et 2. Cinq ressources, moral, droits sur la réserve, demandes payées, journal. Aucune attaque avant l'ouverture des jardins.
  - **L'Albatros se répare seul en trois paliers** (`Town.airship`), jamais de chantier payant (choix de Luc). Il garde réapparition, forge, pierre d'éveil, malle et coffres. Table de la ville et Varga dans la salle du conseil.
  - **Les habitants tiennent, ils ne gagnent pas** : un défenseur ne retire jamais les 30 derniers pour cent de vie d'un envahisseur (`Resident.SPARED`). Sans joueur actif, l'attaque est perdue. Un habitant blessé se repose, personne ne meurt.
  - Un bloc de joueur n'est jamais remplacé : le chantier s'arrête et le montre ; au dirigeable, la case est laissée. `Builder.soil` : la terre qui verdit ou se tasse n'est pas un obstacle. Un coffre de la ruine reste tant qu'il est plein.
  - Dessins des niveaux : `tools/village/niveaux.js` et `niveaux/*.js` (`node`), sans toucher aux tuiles de l'île : aucun `/rift temple build` à relancer. Après un `build`, `Town.again` remet la ville. **Retouche de l'île sous un quartier
    rebâti ou le dirigeable : relancer `niveaux.js`.** Textes et `town.json` des noms : `tools/make_town.py`. Images de l'écran : `blockbench/town/vues.js` puis `images.py`. Habitants : `blockbench/creatures/resident.bbmodel`.
  - Nouveau quartier ou niveau = son dessin dans `niveaux/`, ses nombres, ses textes, ses images, et un progrès.
  - **Premiers retours de Luc (31 décembre 2026 ; vus avec un vrai client dans le cloud, monde déjà réparé et ville remise à neuf, pas encore par lui ; protocole réseau 29, donc même jar pour tous)** :
    - Quartier encore en ruine et ni attaqué ni pris = silencieux (`District.Status.isSilent`) : ni nom, ni limite, ni bornes, ni panneau en s'y promenant. **La carte des pierres d'éveil ne montre plus aucun quartier** (remplace ce qui
      est dit plus haut) : ils se voient sur la table du conseil et dans l'écran de la ville.
    - Table du conseil : 15 cases (`TownTable`, une case est le `TownDesk` avec `council=true`), et dessus la ville en relief (`client/TownTableRenderer`), qui montre ce qui est rebâti. Le quartier visé s'allume, un clic l'ouvre. Relief :
      `node tools/village/relief.js`, **à relancer après toute retouche de la ville ou d'un niveau**. Un mur de la salle reste libre pour la carte d'exploration, qui viendra avec le port (demande de Luc).
    - Escalier de la cale dans l'axe de la porte, un seul bois par mur, vraies bannières : pas de laine ni de planches mélangées au hasard, même pour faire abîmé (Luc). **Après une retouche du dirigeable** : garder les anciens
      `airship_1..3.bin.gz`, lancer `niveaux.js`, puis `correctif.js <anciens>` et monter `TownData.PLAN` : les mondes déjà réparés se corrigent seuls.
    - Un message de `NoticeOverlay` attend la fin d'une cinématique. Portraits des habitants à leur vraie place sur le plan (`TownPayload.Person.at`, matrice `world` de `town_view.json`, à refaire si la caméra de `vues.js` change).
      La boussole mène à la table tant que le joueur ne l'a jamais ouverte (`Town.invitation`).
    - `/rift temple reset` remet aussi la ville et les invasions à neuf. `/rift temple build` garde la ville.
  - **Entrepôt, nouveau quartier (31 décembre 2026, demande de Luc, images acceptées par lui ; vérifié au serveur sur un monde neuf et un monde déjà exploré, et vu avec un vrai client dans le cloud, pas encore par lui ; protocole
    réseau 30, donc même jar pour tous ; monde déjà exploré : `/rift temple build` à relancer)** : `warehouse`, au sud-ouest entre l'auberge et la carrière, service `store` (`warehouse_ledger`, posé seulement une fois rebâti).
    - Une seule réserve pour toute la ville (`TownData`) : la table du conseil paie avec elle, l'entrepôt en fixe la place (`Level.store` : 150 en ruine, 400, 999). Un surplus déjà gagné n'est jamais coupé. Retirer (8 ou 64) ne se fait
      qu'au registre, par qui a le droit de dépenser, et pas pendant que le quartier est pris ; déposer se fait aussi à la table. Un bloc posé dans la réserve se rend sous une seule forme par ressource (`Town.good`).
    - `town/Stock` : les tas (`town_stock`, `stock` de `town.json`) montent et descendent avec la vraie réserve, un bloc à la fois ; incassables, un clic ouvre la réserve. Ils ne comptent pas comme des blocs de joueur.
    - Dessins `tools/village/entrepot.js`, niveaux dans `niveaux/quartiers.js`. Dans `carte.js`, `DERNIER` : le dernier quartier ajouté cède la place, le contour des autres ne bouge pas ; à reprendre pour tout nouveau quartier.
    - Forge froide alors que la ville avait démarré (temple remis à neuf, par la commande ou par le hub de test) : `Town.tick` remet aussi la ville et les invasions à neuf.
    - Relief de la table étendu à toute la table (demande de Luc) : `relief.js` prend le terrain autour de la ville et dessine une mer de nuages là où l'île s'arrête. `X0`, `W` et `GROUND` de `TownTableRenderer` vont avec `O` et `S` de `relief.js`.
  - **Vie des habitants et coursier (31 décembre 2026, retours de Luc en jeu ; essayé au serveur sur un monde neuf et vu avec un vrai client dans le cloud, pas encore par lui ; protocole réseau 31, donc même jar pour tous ; pas de
    `/rift temple build`)** :
    - Allure : environ 4 blocs/s au travail, 3 en promenade, 5,5 en fuite (`Resident.PACE`, `STROLL`, `HASTE`). `Route` : la rue coûte 1, l'herbe 2,4, un champ 7 ; angles coupés ensuite (`straighten`) sans quitter la rue.
      **Un habitant ne se téléporte jamais à moins de 40 blocs d'un joueur** (`stranded`) : il attend et cherche de nouveau.
    - `Town.bed` : lit de son quartier, sinon couchettes du refuge et cabines (`places` de `paliers.js`), sinon couché par terre. Plus de geste assis sans siège : le corps entrait dans le sol.
      Sans auberge, chacun mange près de son travail ; seuls Varga et les chefs sans quartier attendent autour de la table.
    - Postes de coupe : souches isolées et vrais arbres seulement, cherchés par `niveaux.js`, jamais un bâtiment.
    - **Quartier que la ville peut relever, encore en ruine = aucun service** (`Town.isShut`, choix de Luc) ; ceux que personne ne peut encore rebâtir gardent le leur.
    - **Récoltes à rapporter** (demande de Luc) : bois et vivres restent dans leur quartier (`TownData.piles`, 64 puis 160 de chaque, travail perdu ensuite), en tas de `town_stock` à la place `pile` de `town.json`, cherchée par
      `niveaux.js`, signalée par `ServiceSigns`. Un clic les met dans le sac, puis on les dépose à la table ou à l'entrepôt. Nouveau quartier qui produit = l'ajouter là.
    - `Courier`, métier de l'Albatros (un, deux au deuxième palier) : Idris Vale arrive après Mira, va au tas le plus gros (8 au moins), porte 32 au plus à l'entrepôt, ou à la table tant qu'il est en ruine.
    - Un chef bâtisseur prend son poste dès que son quartier ouvre. Carte de la ville élargie (`vues.js`, `images.py`) : l'entrepôt était coupé par le bord et caché par la frise.
  - **Ville et dirigeable redessinés (1er janvier 2027, demande de Luc, dessins validés par lui sur images ; vérifiés au serveur sur un monde neuf et un monde déjà exploré, et vus avec un vrai client dans le cloud, pas encore joués par
    lui ; 74 nouveaux blocs, donc même jar pour tous ; monde déjà exploré : `/rift temple build` à relancer)**, remplace ce qui la contredit plus haut (niveaux 1 et 2, trois paliers de l'Albatros, cabines, champs hors des jardins) :
    - **Deux états seulement, la ruine et le réparé** (choix de Luc), pour les 11 quartiers et le dirigeable. Coûts et durées dans `tools/village/niveaux.js` (écrits dans `town.json`) ; tout ce qui dépasse 150 demande d'abord l'entrepôt. L'Albatros se répare seul et
      gratuitement une fois le site de coupe, l'auberge et les jardins refaits. Quartier en ruine = aucun service. Progrès `town_rebuilt` : tout réparé.
    - **Règles de Luc pour la ville** : seulement des blocs du mod ; aspect bâti par des naufragés, jamais trop neuf ; champs dans le quartier des jardins seulement ; enveloppe d'origine gardée, nez réparé en toile violette et crème.
    - La chapelle est le centre de soins : les blessés s'y reposent (lits `places`).
    - Dessins dans `tools/village/refonte/` : `ruine.bin.gz` (posé à la fin de `make_island.js`), `repare.bin.gz` (découpé par quartier par `niveaux.js`), `places.json` ; lus par `refonte.js`. Les grilles et scripts qui les ont faits
      sont dans `/mnt/project-files/ville-fable/sources`. Après une retouche : `make_island.js` et `temple_update.js` si la ruine change, puis `niveaux.js`, `relief.js`, `make_waking_chart.js`, `vues.js` et `images.py`.
    - Monde d'avant : ce qui était réparé selon les anciens dessins (`TownData.Site.old`, fichiers `<id>_0.bin.gz`, écrits par `anciens.js`) revient une fois à la ruine d'aujourd'hui, puis se reconstruit seul et gratuitement (`Site.back` :
      une case occupée est laissée). **Prochaine retouche d'un dessin : garder les anciens de la même façon et monter `TownData.PLAN`.**
    - **Piège** : `Builder.again` compare les blocs, pas leurs états, et remplace aussi les blocs à entité sans contenu, sinon des couchettes de la ruine restaient dans la ville réparée.
    - Vérifié : les 11 quartiers jusqu'au bout et comparés bloc par bloc au dessin, nuit, quartier pris puis rendu, remise à neuf ; 3 ms par tick. Pas vérifié : plusieurs vrais joueurs, sons, dosage des prix.
  - Debug : `/rift town status|hurry <s>|give <ressource> <n>|start <quartier>|reset|rights …`. `/rift invasion reset` remet aussi la ville à neuf (le hub de test l'appelle déjà).
  - Vérifié : arrivées, chantiers, nuits dans les lits, redémarrage, attaque perdue puis quartier rendu, chasse, demande payée, remise à neuf (ruine rendue), mise à jour de l'île ; 2 à 7 ms par tick. Pas vérifié : plusieurs vrais joueurs,
    équilibre des coûts sur une vraie partie, sons (provisoires). Restent les expéditions du port.
- Config serveur : `config/therift-server.toml` (l'ancien `riftnavigator-server.toml` n'est plus lu). Propriété de dev
  `therift.testCommands`.

## Jalons

1. ✅ Prototype de saut, **terminé** (6 décembre 2026). Porte serveur : 20/20 sauts Overworld ↔ Nether, 7 ms en
   moyenne. Validé en jeu par Luc avec le protocole du README : assis, debout sur le pont, Nether aller-retour,
   20/20 sauts, sauvegarde. Deux bugs trouvés en jeu et corrigés (siège du plot déplacé, joueur debout laissé
   derrière ; voir Architecture).
   Vaisseau de test : `src/dev/resources/data/sable/schematics/therift_test_ship.nbt` (ressources de dev, hors du jar depuis le jalon 5f), genere par
   `tools/make_test_ship.py`, a faire apparaitre avec
   `/execute positioned ~ ~10 ~ run sable spawn schematic therift_test_ship`. Refait le 7 decembre 2026 (demande
   de Luc, vaisseau d'usage normal) : 11 x 9 x 22, proue au nord, coque effilee en levitite, emetteur a la proue,
   mat et voile, soute, passerelle vitree (console face au sud, siege pilote derriere, 4 sieges), salle des machines
   (moteur creatif -> arbre -> generateur, 12 cellules pleines dans le NBT du bloc).
   Retiré du jar publié au jalon 5f (source set `dev`).
2. ✅ **Terminé, validé en jeu par Luc le 7 décembre 2026** (2a, 2b, 2c, scan, alerte, radar). Commit unique du jalon 2
   (avec 3a et les interfaces) quand Luc le demande, en y incluant les fichiers du fil des modèles. Découpage : (a) réseau d'ancres ; (b) coût (minerai, cellules, UC) ; (c) rotation et volant d'inertie.
   - **2a terminé** : vérifié au serveur de test puis **validé en jeu par Luc** le 6 décembre 2026 (pose d'une ancre
     et saut vers elle sans problème ; protocole du README, 16 étapes). Serveur : saut Overworld 599 blocs en 6 ms, saut vers une ancre T2 du Nether en 55 ms (plafond Y 120
     respecté), refus vérifiés (code inconnu, recharge 60 s, T1 d'une autre dimension, espace bloqué), recharge
     conservée après un saut inter-dimensions, registre conservé après redémarrage. Écrans non testés hors jeu.
   - Simplifications du 2a (plan mis à jour) : la clé se grave par clic droit sur l'ancre et s'apprend par clic droit
     sur le générateur (pas de logement) ; le radar est une liste ; pas encore de scan fantôme, d'alerte d'arrivée,
     de copie de clé ni de recette ; vitesse non réappliquée après le saut.
   - **2b écrit et vérifié au serveur** (6 décembre 2026), à valider en jeu (README, 12 étapes) : `rift_ore` (pierre de
     l'End, worldgen `data/therift/worldgen` + biome modifier `#minecraft:is_end`, îles extérieures seulement, biome `the_end` exclu (demande de Luc, 23 décembre 2026), ~15-30 blocs par chunk,
     pioche en fer), `raw_rift`, `rift_cell` (data component `cell_charge`, 8 UC). Générateur : 12 logements
     (`ItemStackHandler`, capacité d'objets pour les entonnoirs), l'écran est devenu un **menu** (`GeneratorMenu`,
     `AbstractContainerScreen`) + la vue par paquet. Coût `jump/JumpCost` : C = ⌈(4 + D/250)(1 + N/1000)k_dim⌉ (plafond et longs trajets : voir « Longs sauts ») arrondi au multiple de 8 supérieur (toujours des cellules entières, demande de Luc du 7 décembre 2026), N compté
     par palette sur les sections du plot. Les cellules sont vidées **avant** le saut (elles voyagent avec le
     vaisseau) et restaurées si le saut échoue. Serveur : 599 blocs = 7 UC, cellule vidée, 2e saut refusé.
   - **2c écrit et vérifié au serveur** (6 décembre 2026), à valider en jeu (README, 12 étapes) : générateur cinétique,
     palier de volant + masses, `RiftConfig`, `/rift charge`. Serveur : remplissage d'un palier (15 masses, 15 360 SU),
     restitution sur bloc de redstone (16 tr/min, dernière vitesse) ; vaisseau sans moteur chargé par 19 masses
     (145 kSU·s en 9 s à 64 tr/min, palier vidé de 145 kSU·s, saut de 598 blocs) ; pause en surcharge (4 masses), reprise
     après ajout de masses, interruption en retirant l'émetteur (cellules intactes) ; charge au moteur créatif reprise
     après redémarrage du serveur. Écran et lunettes non testés hors jeu. Attention en test : retirer des blocs d'un
     vaisseau peut le scinder en deux sous-niveaux Sable (`@n` désigne alors le morceau le plus proche).
   - **Fin du jalon 2 écrite** (6 décembre 2026), à valider en jeu (README, 12 étapes) :
     - scan (`AnchorBlockItem` : accroupi + clic droit ; `anchor/AnchorScan` → `AnchorScanPayload` →
       `client/AnchorScanClient`, contour par `RenderLevelStageEvent` et voyants par une couche de HUD, 10 s).
       Volume contrôlé : côté du portail du tier (15 / 41) x 32 de haut, centré à ancre + 100 (ou moins sous un plafond) ;
     - alerte d'arrivée (`jump/ArrivalAlert`, appelée au début de la charge, chaque seconde par `checkCharge`, puis
       par `RiftCrossing.tick` tant que la faille de départ est ouverte ; `end` au saut) : fissure d'annonce au point
       d'arrivée (`RiftEntity` en mode `PREVIEW`, s'allonge avec la charge, se ferme seule sans nouvelle depuis 2,5 s),
       particules envoyées de loin (`sendParticles(player, ..., true, ...)` : sans `force` elles ne partent qu'à
       32 blocs, d'où une première version peu visible), anneaux, sirène + cloche à 96 blocs, annonces communes au départ et à
       l'arrivée par `jump/RiftHud` (sous-titre au milieu de l'écran, titre vide, aux moments clés : début, 5 dernières
       secondes, faille traversable / imminente, saut réussi ; barre d'action sinon ; demande de Luc), barre d'action ;
     - radar dans `ConsoleScreen` (nord en haut, cap = inverse de la face de la console tournée par le vaisseau, envoyé
       dans `ConsoleViewPayload.heading` ; `Entry.local/dx/dz`), liste à droite, pastilles des autres dimensions.
     Vérifié au serveur : charge + alerte + saut de 577 blocs sans erreur. Scan, radar et alerte non vus hors jeu.
3. ✅ **Terminé, validé en jeu par Luc le 7 décembre 2026** (3a et fin du jalon 3, nouveau vaisseau de test, coût en
   cellules entières). Failles visibles (entités), passagers (mort si non assis dans un siège Create), dimensions, sauvegardes.
   - **3a validé en jeu par Luc le 7 décembre 2026** (demande de Luc : effets dans l'esprit de Create Expeditions,
     sans copier ; README, 9 étapes) :
     - `rift/RiftEntity` (non sauvegardée, données synchronisées : largeur, hauteur, couleur, normale, tick de fermeture ;
       registre serveur des failles de départ par vaisseau), `rift/RiftShape` (fuseau pointu, masque en pixels avec bord),
       `rift/RiftEffects` (particules client), `client/RiftRenderer` + `RiftRenderTypes` (POSITION_COLOR sans lumière,
       deuxième passe dans `VeilRenderSystem.BLOOM_SHARD` ; Veil en `compileOnly` depuis maven.blamejared.com, fourni à
       l'exécution par Sable) ;
     - traversée : `completeCharge` → `JumpService.openDeparture` (faille à 4 blocs devant la boîte du vaisseau, dans la
       direction de l'émetteur tournée par le vaisseau, taille = section + marge, plafonnée par le tier) ;
       `rift/RiftCrossing` détecte le plan touché (coins de la boîte de part et d'autre) puis `jump(..., normale)` au tick
       suivant ; faille d'arrivée centrée sur le point d'ouverture ;
     - élan conservé : `SableShipWarpService` relève la vitesse linéaire et la rend 1 tick après
       (`DeferredRiderMoves.later`), aussi après un changement de dimension ; la rotation n'est **pas** rendue ;
     - mise à plat (`warp/ShipStabilizer`, bug vu en jeu : la plateforme ressortait sur la tranche) : vitesse angulaire
       pilotée vers l'orientation à plat qui garde le cap (gain 5 /s, 1,5 rad/s au plus), pendant l'aspiration et
       100 ticks après la sortie. Serveur : 48,8° ramenés à 0 en 3 s ; vaisseau retourné à 114° mis à plat par
       l'aspiration, arrivé à 0,9°. Debug : `/rift push <vaisseau> <vitesse> <rotation>`, `/rift level`,
       `/rift velocity` (affiche rotation et inclinaison) ;
     - rayon droit : `RiftEmitterBlockEntity.setBeam` (mode, avancement, couleur, longueur jusqu'au plan de la faille
       calculée par `Sable.HELPER.projectOutOfSubLevel` ; s'éteint côté client sans nouvelle depuis 2,5 s),
       `client/EmitterBeamRenderer` (dessine aussi le cristal, modèle additionnel `block/rift_emitter_crystal`
       enregistré dans `RiftClient`, orienté comme le blockstate qui pointe vers `rift_emitter_frame` ; il tourne
       autour de l'axe avant, de 3 à 36 °/tick selon la charge, à pleine lumière, angle gardé dans l'entité de bloc) ; compte à rebours à bord dans `JumpService.chargeEffects` ;
     - formation (d'après la vidéo de Create Expeditions envoyée par Luc) : `RiftEntity.FORMING_TICKS` = 80 (donnée
       synchronisée `OPEN_ANIM`, 20 pour une faille d'arrivée), rendu en trois temps (fissure qui serpente, contour qui
       s'écarte, remplissage + éclat), traînées lumineuses calculées dans `RiftRenderer.streaks` ; traversable à
       mi-formation (`isCrossable`), une traversée plus tôt ne déclenche rien ;
     - aspiration (Luc voulait que le vaisseau avance seul) : `RiftCrossing.pull`, chaque tick dès que la faille est
       traversable, vitesse le long de la normale montée en 1 s jusqu'à `rifts.pullSpeed` (10 blocs/s), recentrage dans
       le plan (4 blocs/s au plus), rotation amortie ; vérifié au serveur (saut de 1 552 blocs sans poussée) ;
     - idée de Luc à étudier plus tard : voir l'arrivée à travers la faille (compat optionnelle Immersive Portals,
       portages NeoForge 1.21.1 communautaires ; compatibilité avec le rendu de Sable inconnue) ;
     - taille (`RiftCrossing.size`, agrandie à la demande de Luc) : largeur (section + 4) x 1,25 ; hauteur
       max((section + 4) x 1,8 ; 0,9 x largeur ; 10) ; x `rifts.sizeScale` ; plafonds côté du tier / 1,6 x ce côté ;
     - config `rifts` : `openSeconds`, `defaultColor`, `dimensionColors`, `sizeScale` ; commandes de debug `/rift push`, `/rift velocity`.
     Piège : la traînée de Sable arrête vite un vaisseau poussé une seule fois ; en test, pousser plusieurs fois.
   - **Fin du jalon 3 vérifiée au serveur puis validée en jeu par Luc le 7 décembre 2026** (README, 9 étapes) :
     passagers (mort hors siège, avertissements, voyageurs isolés), End gardé par le dragon, ticket de chargement,
     instantanés, `RiftJumpEvent` (voir Architecture). Serveur : saut de 599 blocs en 27 ms avec instantané créé puis
     effacé ; zombie et mouton debout tués, objets devant le départ (mouton vivant avec `lethalRift = false`) ; ancre de
     l'End à 500 blocs refusée, à 1 500 acceptée ; vaisseau supprimé puis restauré par `/rift snapshot restore` (console
     et cellules intactes, il resaute) ; diamants lancés dans la faille ressortis au-dessus de l'ancre dans l'End.
     Non vus hors jeu : alarme, bannières. Changement du plan : pas de restauration automatique au démarrage (doublon).
   - **Interfaces au style Create (demande de Luc, 6 décembre 2026), validées en jeu par Luc le 7 décembre 2026** :
     `client/CreateStyle` (aplats à la palette de Create, aucune texture copiée : fenêtre, rails, champs, creux,
     barre, emplacements, aperçu 3D). `ConsoleScreen` et `GeneratorScreen` étendent `AbstractSimiContainerScreen`
     (inventaire de Create via `renderPlayerInventory`, `GeneratorMenu.WINDOW_H` = 86) ; `AnchorScreen` étend
     `net.createmod.catnip.gui.AbstractSimiScreen` (`renderWindow`, infobulles des `AbstractSimiWidget` de catnip
     dans `renderWindowForeground`), hauteur en `ScrollInput`, accès en `SelectionScrollInput`. Flywheel ajouté en
     `compileOnly` (exigé par `GuiGameElement`). Console, générateur et ancre doivent
     ressembler aux écrans de Create. Contenu de la console validé par Luc (maquette : vaisseau en flèche au centre,
     points cardinaux, cercles de distance chiffrés, noms des ancres, trait vers la cible, fiche distance / direction
     relative / coût / état, légende). Relevés faits dans le jar de Create (décompilé avec Vineflower) :
     palette de `display_link.png` : contour #000000 ; bandeau laiton #ffeb8c (reflet) / #e4b763 / #592424 (ombre) ;
     titre sur le laiton couleur 0x592424 ; panneau #575757 avec biseau #6f6f6f / #393939 ; rails latéraux en damier
     #492f17 / #3a2411 ; champs #373737 (ombre) / #8b8b8b / #a3a3a3 / #ffffff (reflet) ; pied clair #ffffff / #c6c6c6 /
     #555555 ; zone sombre #353434. Widgets à réutiliser : `AbstractSimiContainerScreen` (infobulles des widgets
     Create), `IconButton` + `AllIcons` (I_CONFIRM, I_TRASH, I_STOP, I_CONFIG_PREV/NEXT ; `.withCallback`, `.green`,
     `.setToolTip`), `ScrollInput` / `SelectionScrollInput` + `Label` (hauteur et accès de l'ancre, molette),
     `renderPlayerInventory` (`AllGuiTextures.PLAYER_INVENTORY`, 176 x 108, premier emplacement à +8, +18), aperçu 3D du
     bloc à droite de la fenêtre (`GuiGameElement.of(state)`, translate + scale 40, rotateX -22, rotateY 63, comme
     `AbstractStationScreen`).
4. ✅ **Terminé** (8 décembre 2026, validé en jeu par Luc). Découpage approuvé par Luc : 4a économie, 4b ancre de
   vaisseau-mère, 4c ancre connecteur, 4d animations, Ponder, traductions. Plan mis à jour (4a à 4c).
   - **4a vérifié au serveur** : `rift_dust`, `rift_core`, `rift_cell_reinforced` (32 UC, `RiftCellItem.REINFORCED_CAPACITY`),
     objets `incomplete_*` (`SequencedAssemblyItem`), recettes Create dans `data/therift/recipe` (concassage,
     mélange chauffé, assemblages séquencés, fabrication mécanique) et `AnchorKeyCopyRecipe` (1 clé gravée + N vierges =
     N copies, l'original reste). Simplifications de Luc : la cellule renforcée sort de l'assemblage séquencé sans mélange
     surchauffé ; le chargeur (`CellChargerBlock` `HorizontalAxisKineticBlock`, `CellChargerBlockEntity`, rendu
     `client/CellChargerRenderer`) ajoute 1 UC à la fois : 1 poussière = 4 UC, 1,25 s par UC à 128 tr/min, 8 SU par tr/min
     (config `charger`). Automatisation par `automation()` : on insère cellules et poussière, on n'extrait que les
     cellules pleines. Au-delà de la portée : `CELL_SLOTS x REINFORCED_CAPACITY`.
   - **4b vérifié au serveur** : `mothership_anchor` (tier 3 de `DimensionalAnchorBlock`, posée seulement sur un
     vaisseau). `AnchorRecord` : dimension et position mobiles, `mothership` (UUID du sous-niveau), `mobile`, `blockPos`,
     `lastSeen` / `topY` transitoires. `anchor/MobileAnchors.track` toutes les 10 ticks depuis l'entité de bloc.
     `AnchorRules` : arrivée à 30 blocs au moins au-dessus du haut de la boîte du vaisseau-mère, « introuvable » après
     100 ticks sans nouvelle (la fiche reste, bouton Oublier), refus vers sa propre ancre. `AnchorHolder` : interface
     commune des entités de bloc d'ancre. `AnchorProtection.onBreak` retire la fiche des ancres mère et connecteur.
   - **4c vérifié au serveur, refait le 7 décembre 2026** (demande de Luc après un essai en jeu : pas de redstone, pas
     d'espace) : `content/RiftConnectorBlock` / `RiftConnectorBlockEntity` (« connecteur de faille », FACING + `docked`),
     bloc à nous, **plus aucune dépendance à Simulated** (tâche `extractSimulated` retirée de build.gradle).
     Amarrage automatique quand deux faces avant se font face (à l'écart d'amarrage près, < 25°) : liaison fixe de Sable
     (`FixedConstraintConfiguration(faceA, faceB, qA⁻¹·qB corrigée pour faces opposées)`, `pipeline.addConstraint`,
     contacts coupés) créée par le « meneur », recréée si invalide (chargement, changement de dimension) ; les deux
     côtés gardent le partenaire (UUID du sous-niveau ou monde + position) ; `sable$getConnectionDependencies` le
     déclare. Détachement : clic droit, clé, bloc cassé, ou `ConnectorDocking.release` au départ d'un saut (les
     connecteurs du vaisseau qui part ; les vaisseaux amarrés à ses ancres connecteur partent avec lui) ; ensuite il
     faut s'écarter de 1,5 bloc avant de se raccrocher. `ConnectorAnchorBlock/BlockEntity` héritent du connecteur
     (pas d'amarrage ancre-ancre, réinscription au premier tick). `jump/ConnectorDocking` : connecteur de saut = un
     connecteur de faille du vaisseau, faces séparées d'un bloc (voir le changement du 8 décembre ci-dessous), `lockLater` → `dockTo`.
     **`warp/ShipGroup`** remplace `SubLevelWarper.getSubLevelGroup` partout (bug vu au serveur quand les connecteurs étaient
     collés : la fille amarrée emportait la mère en repartant, car les boîtes se touchaient) : un vaisseau qui a sa propre console
     n'est entraîné que par une dépendance de connexion. Serveur (7 décembre, connecteurs alors collés) : amarrage (faces à 0,001 bloc), liaison tenue en
     poussant la mère, mère qui saute avec la fille (centres 12,79 → 12,85), fille qui repart seule (mère immobile),
     ré-amarrage. Coût : les vaisseaux amarrés aux ancres connecteur du vaisseau qui saute
     comptent dans ses blocs (`ShipGroup.carried`, `JumpService.countBlocks` ; décision de Luc ; serveur : 883 + 213 = 1 096 blocs).
     Vaisseaux de test de l'amarrage : `therift_daughter_ship` (7 x 7 x 13, connecteur de faille à la poupe) et
     `therift_mothership` (13 x 9 x 29, ancre de vaisseau-mère, une ancre connecteur par flanc, émetteur T2,
     cellules renforcées), générés par `tools/make_ships.py` (dans `src/dev/resources`, hors du jar). JEI 19.27.0.340 (maven.blamejared.com,
     demande de Luc ; compat au jalon 5).
     Changement du 8 décembre 2026 (Luc) : on garde l'effet du connecteur qui s'allonge. Deux connecteurs amarrés sont
     séparés d'un bloc (`RiftConnectorBlockEntity.GAP`). La liaison Sable relie les bouts de bras (`localTip`, à un
     demi-bloc devant la face), et `ConnectorDocking.DOCK_DISTANCE` vaut 2. Le bras (`block/rift_connector_arm`, commun
     aux deux blocs) est rendu par `client/ConnectorArmRenderer`, qui le sort de 8 px en 10 ticks selon l'état amarré,
     synchronisé au client. Flotte (`jump/Fleet`) : la console a un onglet « Flotte et amarrage » qui montre à quoi le
     vaisseau est amarré, son vaisseau-mère et ses vaisseaux fille. Sur la mère, on peut lier un vaisseau amarré à une
     de ses ancres connecteur (stocké dans la console de la mère : `daughters`, et dans celle de la fille : `mother`),
     le délier ou le rappeler. Le rappel lance la charge de la fille vers une ancre connecteur libre de la mère ; c'est
     la fille qui paie, avec ses cellules (choix de Luc), et elle doit être chargée. Faille de départ : Dimensional
     Sable emmenait les entités proches, dont la faille traversée, dans le sous-espace. `SableShipWarpService` les
     écarte de 4096 blocs en Y pendant le saut inter-dimensions. Test serveur du 8 décembre : écart des faces
     1,000 bloc, et la fille amarrée suit la mère (1 096 blocs comptés).
     Corrections du 8 décembre après essai en jeu (vérifiées au serveur) : la liaison garde l'orientation relative
     fixée au premier amarrage (`relative`, sauvegardée), arrondie au quart de tour (`snapToGrid`) ; sinon la fille
     ressortait penchée après chaque changement de monde. **Approche animée** : vers une ancre connecteur, le vaisseau
     sort à `APPROACH_DISTANCE` (6 blocs) de sa place si le couloir est libre (`Placement.canApproach`), avance à
     2 blocs/s (`ConnectorDocking.arrive` / `approach`) et s'arrime en arrivant ; sinon (ou après 10 s) il est placé
     amarré. Faille d'arrivée derrière lui (`Placement.riftCenter`, tournée vers l'ancre). Prise élargie : 1,5 bloc et
     35° (recherche autour du point attendu), réarmement à 2,5 blocs, et clic droit sur un connecteur libre =
     amarrage immédiat (`dockNow`). Cap verrouillé après la sortie (`ShipStabilizer.hold(..., heading)`, cap du
     départ) : un vaisseau fille amarré faisait tourner l'ensemble de 1,4° par saut, il reste 0,1°. Rotation verticale
     coupée pendant l'aspiration (`RiftCrossing.pull`). Fissure d'annonce (`ArrivalAlert.preview`) seulement pour un
     saut direct : par le sous-espace, la faille d'arrivée ne s'ouvre qu'à la sortie.
   - **4d fait** : Ponder (`client/ponder/RiftPonderPlugin`, `RiftPonderScenes`, enregistré dans
     `RiftClient.clientSetup` par `PonderIndex.addPlugin`) : 6 scènes (générateur + émetteur + console, ancres + clé,
     chargeur, volant, ancre connecteur, ancre de vaisseau-mère), catégorie `therift:rift_navigation`. Structures
     `assets/therift/ponder/*.nbt` générées par `tools/make_ponder.js` (`node tools/make_ponder.js`, pas de Python sur la machine). Textes dans les fichiers de langue
     (`therift.ponder.<scène>.header` / `.text_N`, numérotés dans l'ordre des appels à `text(...)`), FR et EN.
     Animations : le blockstate du générateur et du palier dessine le bâti (`*_static`, `rift_generator_static_charging`),
     `client/KineticRotorRenderer` (BER) dessine le rotor (`*_rotor`, axe Y, pivot au centre, découpés par le fil des
     modèles) tourné sur l'axe du bloc à l'angle de Create (`KineticBlockEntityRenderer.getAngleForBe`) ; rotor
     `rift_generator_rotor_charging` pendant la charge. Les objets gardent les modèles complets.
5. Compat CC: Tweaked, Jade, JEI, Display Link, protections de zones ; publication. **Terminé, validé en jeu par Luc le 9 décembre 2026** (version 0.5.0-beta, commité et poussé sur `claude/project-thread-xjlrng`).
   - (b) **Jade** écrit (`compat/jade`, à voir en jeu par Luc). **JEI** écrit le 8 décembre 2026 (`compat/jei`, à voir
     en jeu) : API `jei-1.21.1-common-api` / `-neoforge-api` en `compileOnly`, jar complet en `localRuntime`, `jei`
     optionnel AFTER dans `neoforge.mods.toml`. `RiftJeiPlugin` (`@JeiPlugin`, seule classe qui touche JEI avec la
     catégorie) : catégorie `therift:cell_charging` (`CellChargingCategory` / `CellChargingRecipe`, cellule vide +
     poussière -> pleine, UC, durée et stress à 128 tr/min lus dans la config `charger`, valeurs par défaut si elle
     n'est pas chargée ; catalyseur : le chargeur), exemple de copie de clé ajouté à `RecipeTypes.CRAFTING` (recette
     sans forme d'affichage, la vraie est spéciale et JEI l'ignore), pages d'information `jei.therift.info.*`
     (FR/EN) pour ancres, connecteur, clé, cellules, générateur, console, émetteurs, volant, minerai, poussière,
     chargeur, et objets `incomplete_*` retirés de la liste (`onRuntimeAvailable`). Les recettes Create et d'établi
     sont déjà montrées par JEI et Create. Serveur vérifié avec et sans JEI.
   - (c) **CC: Tweaked** écrit le 8 décembre 2026 (`compat/computercraft`, doc joueur `docs/computercraft.md`, à tester
     en jeu). CC: Tweaked **1.120.2** (maven.squiddev.cc ; pour 1.21.1 les artefacts `-forge` sont ceux de NeoForge ;
     1.121+ exige NeoForge 21.1.265) : `core-api`, `common-api`, `forge-api` en `compileOnly`, jar complet en
     `localRuntime`, `computercraft` optionnel AFTER. `TheRift` appelle `RiftComputerCraft.init(modBus)` seulement
     si `ModList.isLoaded("computercraft")`. Capability `PeripheralCapability` sur les entités de bloc console
     (`rift_console`), générateur (`rift_generator`), ancres T1/T2/mère et connecteur (`rift_anchor`, lecture seule),
     palier (`flywheel_bearing`). Méthodes toutes `mainThread = true`. `jump()` = `JumpService.startCharge(server,
     console, anchor, null, feedback)` (même chemin que le bouton) ; `inspect`/`canJump` = `JumpService.preview`
     (nouveau : `validate` avec l'espace, sans rien lancer). Motifs renvoyés sans l'enveloppe « jump.failed », avec la
     clé de traduction (`reasonKey`). Événement `rift_jump` (`RiftJumpEvent` -> vaisseau retrouvé par son id Sable ->
     console -> ordinateurs attachés, indexés par `console.shipId()`). Serveur : ordinateur `startup.lua` posé contre
     console, générateur, ancre et palier par RCON, toutes les méthodes répondent ; serveur vérifié sans CC. Pas testé :
     saut réel lancé par Lua, `rift_jump`.
   - (d) **Display Link** écrit le 8 décembre 2026 (`compat/create`, à voir en jeu) : `RiftDisplaySources`
     (`DeferredRegister` sur `CreateRegistries.DISPLAY_SOURCE`, rattachement par `DisplaySource.BY_BLOCK_ENTITY.add`
     dans `FMLCommonSetupEvent.enqueueWork`, appelé depuis `TheRift`). Sources (clés
     `therift.display_source.<nom>`, FR/EN) : console `console_destination` (nom (code) de l'ancre
     sélectionnée), `console_status` (charge en %, « Prêt : X blocs, Y UC » ou motif de `JumpService.preview` sans
     l'enveloppe), `console_anchors` (une ligne par ancre apprise, triée par distance, sélection marquée « > ») ;
     générateur `generator_charge` (`PercentOrProgressBarDisplaySource`, mode pourcentage / barre) et
     `generator_cells` (UC / capacité) ; ancres T1/T2/mère/connecteur `anchor_code` ; palier `flywheel_energy` (modes
     énergie kSU·s + %, pourcentage, barre). Serveur (RCON, panneaux comme cibles, `TargetOffset` et `Source.Id` posés
     par `setblock`) : les 7 sources remplissent leur panneau ; console + liens + panneaux assemblés en vaisseau Sable
     sans erreur (contenu dans le plot non relu). Le texte est résolu côté serveur (langue du serveur sur un serveur
     dédié).
   - (e) **Zones protégées** écrit le 8 décembre 2026 (`protection/ZoneProtection`, `compat/opac/OpacClaims`). Un
     vaisseau n'arrive pas là où son propriétaire (console `owner`) n'a pas le droit de construire ; `startCharge`
     contrôle aussi le joueur qui lance, s'il est différent. Volume d'arrivée = boîte du vaisseau centrée sur le point
     d'arrivée (ou `docking.boxCenter()` pour un connecteur). Contrôles : (1) protection du spawn
     (`server.isUnderSpawnProtection` sur le point du volume le plus proche du spawn, + bordure du monde) ; (2)
     `BlockEvent.EntityPlaceEvent` simulé (rien n'est posé) par le vrai joueur s'il est sur ce monde, sinon un
     `FakePlayer` à son identité, une position par tronçon touché (256 tronçons max, puis échantillonnage) ; refus si
     un mod l'annule (FTB Chunks, OPaC…) ; une exception d'un mod est journalisée et ne bloque pas ; (3) OPaC
     (optionnel, `ModList.isLoaded`, `IChunkProtectionAPI.hasChunkAccess(uuid, dim, cx, cz)`). Les ops (niveau 2+)
     passent si `protection.opsBypass`. Config `protection` : `respectClaims`, `checkSpawnProtection`, `opsBypass`
     (vrai par défaut). Branché dans `JumpService.validate` (avec l'espace : bouton, preview CC/Display Link, saut,
     départ) et à la sortie du sous-espace (zone revendiquée pendant le transit : arrivée bloquée, puis retour au départ
     au bout de 10 s). Motif `status.therift.zone_protected` (FR/EN), donc visible en console, CC (`reasonKey`),
     Display Link, et Jade : la console affiche maintenant le refus vers l'ancre choisie (`JumpProblems`, `preview`
     gardé 1 s par console) au lieu de « Prêt ». Pose d'ancre : passe par le `BlockItem` normal, donc les protections
     (spawn, claims) s'appliquent déjà ; mais `setPlacedBy` crée la fiche avant que NeoForge annule la pose : nouvel
     écouteur `AnchorProtection.onPlaceCanceled` (priorité LOWEST, reçoit les annulés) qui efface la fiche (sinon ancre
     fantôme pour vaisseau-mère / connecteur, dont `onRemove` garde la fiche). Ancres mobiles : posées dans le plot
     Sable (les claims ne voient pas la vraie position), mais l'arrivée sur elles est contrôlée. OPaC 0.34.1
     (Modrinth `ZekDWLzZ`, `opac_modrinth`) en `compileOnly` + `localRuntime`, optionnel AFTER. Serveur (RCON,
     spawn-protection 16, `ops.json` avec un op, consoles posées avec `owner`) : non-op vers ancre au spawn = refus,
     non-op vers chunk revendiqué (claim posée par une commande de test dans la copie seulement) = refus, op vers le
     spawn = saut, non-op vers zone libre = saut, zone revendiquée pendant le transit = renvoyé au départ, cellules
     rendues. Pas testé : FTB Chunks, pose d'ancre annulée par un vrai joueur, Jade en jeu.
   - (f) **Préparation à la publication** (8 décembre 2026 ; rien publié, rien commité). Version : **0.5.0-beta**
     (choix de Luc du 9 décembre 2026 ; 1.0.0 après les retours d'une beta publique).
     - Vaisseaux de test : `src/dev/resources/data/sable/schematics` (source set `dev`, ajouté au mod seulement pour
       les lancements de dev ; `-Prift.includeTestShips` les remet dans le jar). `tools/make_ships.py` y écrit,
       `tools/make_test_ship.py` y écrit par défaut. Les structures Ponder restent dans `assets`.
     - Commandes : `/rift anchors` et `/rift snapshot` niveau 2 ; `warp`, `jump`, `charge`, `push`, `level`,
       `velocity`, `test` exigent le niveau 4 **et** `RiftConfig.testCommands()` = option `debug.testCommands`
       (false par défaut) ou propriété système `therift.testCommands` (posée par build.gradle dans les runs
       de dev). La config serveur est dans `run-server/config/therift-server.toml` (NeoForge 21.1 : config/
       global, pas serverconfig du monde).
     - `-Prift.prodLike` : runs avec seulement les dépendances obligatoires, sans vaisseaux ni commandes de test.
       Serveur prod-like vérifié : Create, Aeronautics/Simulated, Sable, Dimensional Sable, The Rift, démarrage
       sans erreur, schematic introuvable, `/rift velocity` refusée, acceptée avec `debug.testCommands = true`.
     - `neoforge.mods.toml` : description longue en anglais, `displayURL`, `issueTrackerURL`, `credits`, Sable
       `[2.0.6,3.0.0)` (compilé contre 2.0.6). Logo `therift_logo.png` (256 px, à la racine des ressources, `logoFile`). OPaC : une `LinkageError` (API
       absente d'une vieille version) désactive la compat au lieu de planter.
     - `CHANGELOG.md` (anglais, jalons 1 à 5) ; README : présentation anglaise (fonctions, dépendances, compat,
       commandes, licence) puis la partie tests en français.
     - Jar (`gradlew.bat build`) : 666 Ko, 625 entrées, aucun schematic ; `RiftTestRunner` reste (moteur de
       `/rift test`, verrouillé). Provenance : paquets tous `fr.luc.therift`, aucun en-tête de licence
       étranger, aucune texture identique à celles de Create, Sable, Dimensional Sable, Aeronautics/Simulated
       (comparaison MD5). La recette du connecteur de faille utilise `simulated:docking_connector` (fourni par
       Aeronautics).
   - **Retours en jeu de Luc (9 décembre 2026)** :
     - `noOcclusion()` ajouté au générateur, au palier de volant et à la masse de volant : leurs modèles ne
       remplissent pas le cube, les voisins masquaient donc leurs faces (on voyait à travers). Les autres blocs à
       modèle non plein l'avaient déjà. Formes de visée : cubes pleins (KineticBlock) ou boîtes explicites, inchangées.
     - JEI : l'onglet « Block tags » (`minecraft:tag_recipes/block`) passe avant `create:mechanical_crafting` et
       `create:sequenced_assembly` car JEI trie par `config/jei/recipe-category-sort-order.ini` (minecraft avant
       create). L'API JEI ne permet pas à un plugin de changer cet ordre : réglage côté joueur (réordonner le
       fichier ou `showTagRecipesEnabled = false`).
     - Ponder : générateur, ancre connecteur et ancre de vaisseau-mère montrent de petits dirigeables (coque bois en
       escaliers, bastingage, ballons en enveloppes d'Aeronautics). Machines sur le pont en y 3 (générateur 2,3,5 ;
       console 3,3,3 ; émetteur 3,3,0 ; ancre de vaisseau-mère 3,3,3). Générateur : ballon affiché au moment du saut.
   - **Page CurseForge** (9 décembre 2026) : publication **uniquement sur CurseForge** (décision de Luc : pas
     Modrinth, à cause de leur règle sur l'IA). Tout est dans `docs/curseforge` : `PAGE.md` (champs, description,
     changelog, dépendances, liste de captures à faire), `logo.png` (512 px, voir « Visuels de promotion »),
     `screenshots/` (3 captures de test recadrées). Jar 0.5.0-beta : 722 Ko, 626 entrées. Rien envoyé en ligne.
     `main` sur GitHub n'a que le jalon 1 : fusionner avant de publier.
6. **The Rift, dimension de la faille** (en cours ; décisions de Luc du 19 décembre 2026, plan : section « Jalon 6 »).
   Neuf étapes, dans l'ordre, chacune validée avant la suivante : 6a dimension, biomes, îles, ciel, île de crash et
   village ; 6b naufrage ; 6c Rift Create, énergie de base ; 6d machines ; 6e ressources, arbres, plantes, créatures
   passives, recettes ; 6f donjons, hostiles, boss ; 6g balise de retour ; 6h protecteur et ancre de The Rift ; 6i Ponder,
   JEI, traductions, progrès. Les blocs, objets et modèles de créatures sont déjà faits (voir Architecture).
   **État au 24 décembre 2026** (testé par Claude ; ✅ = validé par Luc ; détails dans « Parties 3, 4 et 5 » plus bas) :

   | Étape | Présent | Manque |
   | --- | --- | --- |
   | 6a dimension | biomes, îles, ciel, île de crash, colonie, musiques (sur `main`) | validation en jeu |
   | 6b naufrage ✅ (23 décembre 2026) | naufrage des vaisseaux, épave clouée, expédition, secours par les ancres ; arrivée à pied, réapparition, inventaire gardé | retour en survie (6f, 6g) |
   | 6c énergie ✅ (23 décembre 2026) | condensateur réparable, conduits, batterie, énergie en UC ; tout ce qu'il faut est dans The Rift | sons à écouter en jeu |
   | 6d machines ✅ (23 décembre 2026) | broyeur, presse, mélangeur, foreuse, atelier, convertisseurs, plans, recettes de Create lues (compactage et assemblage séquencé compris) | écrans et sons à voir en jeu ; plans du broyeur, du mélangeur et de l'atelier en survie (donnés par les boss) |
   | 6e paisibles ✅ (24 décembre 2026) | 9 créatures, dont la raie à monter, icônes refaites ; planeur, grappin, îles qui dérivent, effets des séries, usure des outils de Minecraft, cris, plat de fruits | rien |
   | 6f hostiles | biomes fermés par le regard, 9 créatures hostiles, voix des boss écrite, donjon de la forêt pétrifiée et Gardien sylvestre, donjon des récifs (premier jet, à essayer par Luc) | donjons des cristaux et de l'abîme, épaves, 2 boss (à leur mort : `RiftVoice.trigger`), donc deux fragments et le cœur de la faille |
   | 6g retour | balises de détresse et de retour, à pied | balise de retour impossible à fabriquer en survie (fragments, cœur, atelier) ; libération du vaisseau |
   | 6h, 6i | pages JEI et Jade des machines | protecteur, ancre de The Rift, Ponder, progrès |

   **À faire à la 6f** (demande de Luc, transmise le 23 décembre 2026) : un objet du boss final, consommé, lève l'interdiction de voler dans
   The Rift ; déblocage **par joueur** (décision de Luc, 23 décembre 2026), permanent. `NoFlight` et `GroundedShips` devront le lire.
   Rien n'est écrit. Décisions de Luc du 24 décembre 2026 : un vaisseau vole si son propriétaire est débloqué ; un objet par joueur présent au combat ;
   un vaisseau naufragé est libéré (`Shipwreck.release`) dès qu'un premier boss de l'abîme est vaincu, sans attendre la balise de retour ; blocs de donjon
   incassables tant que le boss est vivant. **Un donjon à la fois** : proposition illustrée, avis de Luc, code, validation, puis le suivant.
   Premier : forêt pétrifiée, proposition https://claude.ai/artifact/VCNCXvEse9DbWuPeomNCDG, combat validé par Luc, taille refaite en
   beaucoup plus grand à sa demande, **v2 validée par Luc** (200 x 190 x 75, caverne centrale et quatre quartiers). Images de la proposition dans
   `blockbench/dungeons/proposition_foret`. Blocs, objets, créatures ou sons en plus : les demander aux fils adéquats (consigne de Luc).

   - **Donjon de la forêt pétrifiée (24 décembre 2026)**, package `dimension/dungeon` ; première version vue en jeu par Luc, la suivante (« v2 » plus bas) pas encore :
     - Un par île géante de forêt (`GiantIslandPlacement`, structure `therift:forest_dungeon`, donc `/locate`), posé en dernier
       (`top_layer_modification`, après nuages, minerais et arbres). `DungeonSite` : centre et orientation (8) tirés de la graine ;
       `ForestDungeon` dessine tout en coordonnées locales dans un `DungeonPlan` gardé en mémoire (85 ms), chaque tronçon en pose sa part.
       `GiantTerrain` épaissit l'île dessous. Un donjon n'apparaît que sur une île jamais explorée.
     - Parcours : arbre mort géant, caverne, quatre quartiers (cryptes, galeries, archives, prisons), un levier au bout de
       chacun, temple (quatre lignes à relier : la grande porte s'ouvre), arène. État dans `DungeonData` (SavedData).
     - `DungeonRules` : les blocs du plan sont incassables tant que le boss vit (joueur, explosion, pistons, foreuse de faille, foreuses de
       Create fixes ou mobiles par `CreateDrillMixin` / `CreateMovingDrillMixin`) ; coffres, générateurs, conduits, minerais et blocs posés
       par un joueur se cassent. **Piège** : quand un piston collant rentre, le calcul de Minecraft échoue ; `pulls` le refait.
     - `ForestArena` : gardien endormi remis quand un joueur est à 56 blocs, retiré 30 s après le départ de tous, piliers relevés d'après le plan.
       `entity/SylvanGuardian` (250 PV, +50 % par joueur en plus ; écorce presque invulnérable, cœur ouvert quand il s'épuise ou s'étourdit ;
       phase 3 changée depuis, voir « Combat durci » ; larves, racines `RootSpike`, charge). Butin : un fragment par combattant, plan du broyeur, écorce, alliage.
     - Modèles : `tools/make_guardian.py` lit `blockbench/creatures/*.bbmodel` et écrit `client/GuardianModels` ; données : `tools/make_forest_dungeon.py`.
       Musique du combat et sons : `SoundContent` (`GUARDIAN_*`, `DUNGEON_*`, `MUSIC_FOREST_BOSS`).
     - Debug : `/rift dungeon` (donjon le plus proche et téléportations), `generate`, `reset` (rejouer le combat).
     - Vérifié au serveur : trois donjons dans trois orientations (toutes salles accessibles, aucune fuite), mécanisme, porte, combat seul et à deux,
       abandon, redémarrage, coffres, voix `BOSS_FOREST`, générateurs éteints après la victoire. Poses du modèle contrôlées hors du jeu.
       Pas vu : rendu et sons en jeu, difficulté pour un vrai joueur (le joueur de test frappait sans arrêt et ne mourait pas).
     - **V2 (même jour, plan validé par Luc : https://claude.ai/artifact/8ePJKBVL1wQbyN1nR2FnTV)**, vérifiée au serveur sans client :
       - Combat : cœur ouvert 7 s après deux attaques ou 12 s (avant, il fallait rester au contact, Luc ne l'avait jamais vu), dégâts baissés,
         écorce moins dure. À 70 % et 40 % de vie, `ArenaTrial` : gardien invulnérable et enraciné, ses racines continuent, mini golems
         (`entity/BarkGolem`), une des trois salles d'énigme s'ouvre (cristaux dans l'ordre, conduit à tourner, stèles).
         Porte fermée 20 s après le réveil, avec un message (choix de Luc) ; déconnecté en plein combat = remis devant l'arène.
       - Puits du Gardien entre la grande porte et l'arène ; engrenages de Create tournés par `create/DungeonDriveBlock` quand le mécanisme est
         alimenté (choix de Luc : la dimension reste sans Sable ni Aeronautics). Vent : `WellPayload`, `client/WellWind`.
       - `ForestRooms` : 20 salles ; caverne : cascade, colosse, village, bosquet, tour, 8 tanières ; couloirs à arcs et alcôves.
       - Aucun texte d'indice nulle part, ni dans la voix : les six pupitres à carnet ont été retirés le 26 décembre 2026 (demande de Luc ; vérifié
         au serveur, donjon refait et donjon neuf, `rebuild` nécessaire) ; lampes de l'entrée d'un quartier roses
         quand on ouvre le coffre de sa pièce (retiré depuis). Voix `dungeon_forest` : système de `RiftVoice`, donc joueur figé.
       - `OutsideDungeon` : nuages, îlots, ruines, arbres et minerais ne se posent plus dans l'emprise.
       - `/rift dungeon rebuild` : refait un donjon déjà généré (~20 s) ; coffres et blocs ajoutés dans l'emprise sont remplacés. Deux passages
         (blocs sans mise à jour des voisins, puis `join`), sinon des plantes tombaient en objets. Des nuages d'avant restent hors des salles.
       - Pas vu : rendu, sons, difficulté pour un vrai joueur. Images : `docs/captures/donjon_foret_v2_*.png`.
     - Retours de Luc sur la v2 (même jour, pas encore revus par lui) : grande porte (`ForestDungeon.DOOR`, cases et distance au sceau) en biais dans le
       coin du temple, dans l'axe escalier, mécanisme, porte ; elle se défait en anneaux (`DungeonMechanismBlockEntity.openDoor`, reprend après un
       redémarrage). Depuis le 26 décembre 2026 (demande de Luc), elle attend qu'un joueur soit dans le temple et la regarde 8 ticks (un de ses
       blocs à moins de 30° du regard, sans rien devant) : `watched`, test `t54.py`. Puits en (138,138), arène en (168,168). (L'alimentation par
       batteries de cette version est remplacée, voir plus bas.)
       Lampes du grand escalier jamais posées avant (erreur de parité). Soluce pour Luc : https://claude.ai/artifact/1Tsm6Kjz4ZZuzcJVKZ4Qcm
       Vérifié au serveur : alimentation, porte, accès, combat, reconnexion, `rebuild` sur une copie du monde de Luc. Rendu en jeu pas vu.
     - Énigme du temple refaite (même jour, demande de Luc ; pas encore revue par lui), `dungeon/DungeonHeart` : plus de pièces, de batteries ni de
       cellules (objet `dungeon_mechanism_part` supprimé). Un levier au fond de chaque quartier rallume une des quatre sources du temple ; chaque ligne
       a cinq morceaux de conduit à tourner au clic, la lumière au sol montre où le courant s'arrête ; quatre lignes complètes ouvrent la porte.
       Sources au milieu des côtés, pas aux coins comme Luc le proposait : la grande porte et l'escalier occupent deux coins. État dans
       `DungeonData` (`sources`, `turns`), blocs remis d'accord par `refresh` ; `DungeonPlan.dynamic` = blocs protégés qui changent.
       Coffres = butin seul. Forge : toujours dans la première salle des prisons, atelier `plan.forge` fermé jusqu'à la victoire, puis sans énergie et
       incassable. Recettes `workshop/petrified_bark_*` (objet de cristal + écorce + lingot d'alliage ; les enchantements ne suivent pas).
       Terrain : la butte était coupée net à `REACH` (falaise vue par Luc) ; `DungeonSite.around` sert au relief, `at` aux blocs, et
       `rebuild` raccorde les anciens mondes (`DungeonRebuild.raise`, sans effet sur un terrain déjà en pente ; ~45 s en tout).
       Vérifié au serveur : énigme complète dans deux donjons, engrenages, forge avant et après, `rebuild` sur une copie du monde de Luc.
       Victoire obtenue par `/kill` dans ce test, combat inchangé. Pas vu : rendu en jeu. Images : `docs/captures/donjon_foret_v4_*.png`.
     - Combat essayé en jeu par Luc (24 décembre 2026) : « vraiment top », salles d'énigme « cool ». Réglages à sa demande, pas encore revus par lui :
       phase 1, cœur ouvert 4 s (7 avant) après 3 ou 4 attaques (2 avant), au plus tard 23 s ; phases 2 et 3 inchangées. Énigmes durcies : cinq notes,
       sept morceaux de conduit, une stèle entraîne la suivante. Vérifié au serveur (`t40.py`), sans rebuild nécessaire.
     - **Combat durci (24 décembre 2026, demandes de Luc ; fait dans le cloud, pas encore joué par lui)** :
       - Phase 3 : `SylvanGuardian.sealed()` (donnée synchronisée), aucun coup ne porte ; une charge dans un pilier debout coûte 5,5 % de la vie
         (`crack`), il en faut 4 ou 5 sur 12. (Socle des piliers brisés : supprimé le 26 décembre, voir `ArenaPillars`.) Une
         charge au plus tard après deux autres attaques. Hors d'un donjon (œuf), l'ancien comportement reste.
       - De loin (plus de 9 blocs) : `VOLLEY` (trois éventails de `CrystalSpike`), et `HURL` dès la phase 2 (`entity/HurledStone`, cercle rose).
       - Souffle dès la phase 2 : `GATHER` (110 ticks, abris laissés sans rouge) puis `BURST`, 10 points à travers l'armure pour qui n'est pas
         `sheltered` (deux lignes sur trois coupées par le donjon ; un bloc posé ne compte pas).
       - Énigmes : `ArenaTrial.LIMIT_TICKS` (100 s, puis 45 s, voir plus bas), barre `clock` ; trop lent : salle vidée et refermée, golems détruits, +10 % de vie,
         puis une énigme de nouveau au même seuil.
       - Vérifié au serveur (`t41.py`, seul et à deux : combat complet, temps écoulé, abri et découvert) et filmé avec un vrai client dans le cloud
         (`docs/captures/gardien_v5_*.png`). Pas vu : sons, difficulté pour un vrai joueur. Pas besoin de `rebuild`.
     - **Retours de Luc après avoir joué le combat durci (25 décembre 2026)**, corrigés dans le cloud, pas encore revus par lui :
       - Stèles : la fresque montrait les symboles dans un autre ordre (il fallait suivre les bougies), donc le même motif devant et derrière était
         refusé. Maintenant chaque stèle copie le symbole juste derrière elle.
       - Charge dans un mur : les encadrements des salles latérales sont en `forest_dungeon_pillar` et comptaient comme un pilier.
         `ForestArena.breakPillar` ne regarde plus que les douze piliers de `ForestDungeon.pillar` ; `restore` relève aussi les encadrements cassés.
       - Attaques de la phase 1 (coup au sol, balayage, racines, éclats) : +17 à 20 %, dans toutes les phases.
       - Énigmes : 45 s (100 avant), barre rouge les 10 dernières secondes.
       - Escaliers du puits (`ForestDungeon.stairs`) : l'hélice donnait des marches de travers et un bloc à sauter en haut ; deux volées droites et
         un palier par côté. **Un donjon déjà généré demande `/rift dungeon rebuild`** (escaliers).
       - Vérifié au serveur (`t41.py`, `t42.py` pour le mur, `puits.js` pour la montée sans saut) ; escaliers vus avec un vrai client.
     - **Salles utiles et match retour (25 décembre 2026, demandes de Luc ; vérifié au serveur, rien vu en jeu)** ; un donjon déjà généré demande
       `/rift dungeon rebuild` :
       - Première salle garantie : cryptes = tombeau, prisons = forge. Mine à filons : près de l'atelier oublié,
         `CryptArena.rooms` et `passages`, sur l'avant-dernier palier de l'escalier caché. Bibliothèque : derrière l'arène (voir plus bas).
       - Après la première victoire, toucher le gisant du tombeau ouvre un escalier (`DungeonTomb`) vers l'atelier oublié (`CryptArena`,
         centre local 146, 20, sol à y = 7) : deuxième Gardien, même classe (`SylvanGuardian.awakened()`, 500 PV, +50 % par joueur, force +40 %),
         machine abandonnée que l'on réactive au levier (deux coups). Textures `sylvan_guardian_reactivated(_glow)`, choisies par Luc.
       - Mécaniques : `RECHARGE` (20 s, bobines à couper au clic, sinon +6 % de vie et un souffle), `OVERLOAD` (une dalle sur deux électrifiée),
         `QUAKE`, `RAIN`, `GRASP`, `SPIRAL`, triple charge ; phase finale : rallumer une bobine (15 s, deux à la fois) et l'y faire charger.
       - `DungeonData.State.rematch` : victoire, donc filons des galeries minables, un coffre `rematch` par combattant, arène cassable.
         Joueurs partis 30 s ou redémarrage : la machine revient éteinte, bobines et grille remises.
       - Vérifié : combat seul complet et à deux (jusqu'à la phase finale), sans couper les bobines, reconnexion, premier combat, `rebuild` sur une
         copie du monde de Luc. Pas vu : rendu, sons, difficulté pour un vrai joueur. Tests `t43.py`, `t44.py`, `escalier.js`.
     - **Végétation de ruine et escaliers du puits (25 décembre 2026, demandes de Luc ; vérifié au serveur, pas vu en jeu, `rebuild` nécessaire)** :
       `ForestDungeon.overgrowth` pose à la fin lierre `rift_ivy`, racines, lichen et mousse sur les cases vides contre un mur (tirage `late` à part :
       le reste du plan ne bouge pas). Aucune liane sous 7 blocs dans les deux arènes (on y grimperait hors d'atteinte) ni devant les portes.
       `RiftIvyBlock` ne pousse pas dans un donjon. Palier d'angle des deux escaliers du puits creusé dans le mur : trois blocs de large au lieu d'un.
     - **Trou au pied de l'arbre (25 décembre 2026, capture de Luc)** : des grottes naturelles s'ouvraient dans la butte et `rebuild` ne rebouchait que
       sous la surface trouvée au fond du trou. `DungeonStructure.closeMouths` comble toute colonne creuse sous la surface voulue, à la génération et au
       `rebuild`. Vérifié au serveur sur une copie du monde de Luc et une génération neuve ; pas vu en jeu. Plan : `docs/captures/donjon_salles_regroupees.png`.
     - **Premier combat réordonné, blocs de l'atelier, grille de la mine (26 décembre 2026, demandes de Luc ; vérifié au serveur, pas vu en jeu,
       `rebuild` nécessaire)** ; remplace les seuils et l'ordre des phases décrits plus haut :
       - Premier Gardien : énigmes à 75 % et 50 % ; entre les deux, phase des charges (`sealed`, 4 ou 5 piliers à 3,5 %, au moins deux autres
         attaques entre deux charges) ; ensuite, l'ancienne phase 2 jusqu'à la mort (cœur ouvert 4 s). `phase()` = façon de combattre (3 = charges),
         `stage` = avancement. Seconde énigme ratée : il ne charge plus (les piliers manqueraient) et l'énigme revient à 50 %.
         Aucun conseil à l'écran, dans aucun des deux combats (voir « Textes à l'écran »).
       - `dimension/content/WorkshopContent` : 11 blocs `forest_coil_*`, `forest_lever_desk`, `forest_reactivation_lever`, `forest_workshop_*`,
         `forest_scrap_antenna` (règle de Luc : que des blocs du mod dans l'atelier). Dessins d'un autre fil, `blockbench/dungeons/atelier.py`
         (refait tout `textures_atelier`, ne rien y retoucher à la main), ressources par `tools/make_workshop.py`. Style pas encore validé par Luc.
         Bobine : `state` off / charging (rouge) / lit (bleu) / broken sur ses étages, `corner` suit les rotations du donjon.
       - Grille `CryptArena.MINE_DOOR` : la mine se voit mais ne s'ouvre qu'après le match retour (`openMine`) ; ses murs sont incassables d'ici là.
       - Debug : `/rift dungeon skip` (demande de Luc) : premier Gardien battu, escalier ouvert, joueur devant l'atelier ; à relancer pour rejouer le
         match retour, même gagné.
       - Tests : `t41.py`, `t45.py` (seconde énigme ratée), `coins.py`, `etats.py`.
     - **Visuel des combats (26 décembre 2026, demandes de Luc ; dessins validés par lui, vérifié au serveur et par un dessin hors du jeu, pas vu en jeu)** :
       - Barres de vie à nous : `client/BossBars` remplace celle de Minecraft dès qu'une barre a pour nom `entity.therift.<id>` et que
         `textures/gui/boss_bar/<id>_frame|_fill|_sealed.png` existent (rien d'autre à coder pour un nouveau boss) ; barre blanche côté serveur =
         intouchable. Un temps qui passe
         (énigme, fermeture de l'arène) est un fil fin de 90 px sans cadre ni chiffre (`BossBars.clock`, même jour, Luc : la barre du temps
         ressemblait trop à une vie ; `docs/captures/barre_du_temps.png`). Police `therift:title`. Plus de nom au-dessus du Gardien ; le second s'appelle « Reactivated Guardian ».
       - Annonces d'attaque : `entity/Telegraph` (serveur) envoie un `ZonePayload` par attaque, `client/ZoneRenderer` le dessine. Règle : la zone est
         pleine exactement quand le coup part, rouge = danger, rien là où l'on est à l'abri (plus de vert, voir plus bas). À réutiliser pour les prochains boss, sans particules d'avertissement.
         Salve d'éclats : chaque éventail vise l'endroit annoncé 8 ticks avant.
       - Bobines (`coilTime`) : 17 s pour les couper, 13 s allumées en phase finale, 2 s de moins par joueur en plus (11 s et 9 s au moins).
       - Dessins : `blockbench/dungeons/effets_boss`. Aperçu avec le vrai code du client, sans Minecraft :
         `C:\Users\garra\work\rift-standalone-outils\zones` (`run.sh`), images `docs/captures/gardien_zones_attaque.png` et `gardien_barres_de_vie.png`.
     - **Apprendre avant le boss (26 décembre 2026, règle de Luc pour tous les donjons ; vérifié au serveur, pas vu en jeu, `rebuild` nécessaire)** :
       chaque mécanique du premier Gardien est présentée avant, en plus simple, sans texte ni limite de temps. **Jamais celles d'un boss amélioré**
       (deuxième Gardien) : on les découvre pendant le combat (Luc). `dungeon/DungeonLessons` : une salle de plus au fond de chaque quartier,
       levier et coffre du quartier dans son alcôve fermée. Cryptes : trois notes ; galeries : trois morceaux de conduit ; archives : deux stèles
       liées ; prisons : grand golem invulnérable (`BarkGolem.ram`, un coup de 4 points au plus par charge) à faire foncer dans des piliers.
       Plus aucune étincelle sur la bonne réponse (28 décembre 2026). Acquis dans `DungeonData.State.lessons`. Image :
       `docs/captures/donjon_salles_apprentissage.png` ; test `t46.py` (`/dbot lesson <0-3>`).
     - **Textes à l'écran (26 décembre 2026, demande de Luc : plus de texte blanc de Minecraft, ni de compteur qui double un dessin ; vérifié au
       serveur et sur dessin, pas vu en jeu)** : `displayClientMessage` n'est plus utilisé dans `dungeon` ni par le Gardien. En combat : aucune consigne ;
       une bobine montre son temps par l'anneau à son pied, et sonne faux si elle ne répond pas. Fermeture de l'arène : barre `gate`, même fil que le temps
       des énigmes (`BossBars.CLOCKS`). Autres messages d'un donjon : `NoticePayload.show(joueur, clé, ...)`, plaque dessinée par
       `client/NoticeOverlay`. La police `therift:title` n'a ni virgule, ni parenthèses, ni î, û, â, œ : écrire les textes sans.
       Aperçu : `docs/captures/donjon_messages.png` (`work/rift-standalone-outils/zones/n`).
     - **Coupure entre les phases (26 décembre 2026, règle de Luc pour les boss : la fin d'une phase arrête les dégâts, la suivante commence vie intacte ;
       vérifié au serveur, pas vu en jeu)** : `SylvanGuardian.phaseOver` bloque la vie pile au seuil, referme le cœur, puis il rugit 2 s, intouchable.
       Premier : énigmes à 75 % et 50 %, reprise à 65 % et 45 % sans être sonné. Second : 60 % et 26 % (`AWAKENED_PHASES`). Donc cinq piliers, cinq bobines.
     - **Mini golems chargés (26 décembre 2026, demande de Luc : phase finale trop facile ; vérifié au serveur seul et à deux jusqu'à la victoire, pas vu en
       jeu)** : au second Gardien, dernière phase, une bobine ne s'allume plus au clic. Un `BarkGolem` chargé (`carry`, bleu, 20 PV, deux seul,
       un de plus par joueur, un de plus sous 15 % de vie, 5 au plus) la rallume si un joueur l'abat à 5 blocs au plus ; ailleurs son énergie est perdue.
       Ils remplacent les larves. Tant qu'une bobine est allumée : pas de souffle, une seule attaque avant la charge. Test `t47.py`.
     - **Reconnexion en plein combat (26 décembre 2026, corrigé)** : au premier Gardien, le joueur revenait dans la racine du milieu du puits dans 32 plans
       sur 40 (décalage de 4 blocs, posé sans regarder le plan). `ForestDungeon.gateFront()` le remet devant le passage de l'arène. Atelier : déjà bon. Vérifié au
       serveur dans deux donjons et 40 plans, test `t48.py`. Pas de `rebuild`.
     - **Monstres pendant la voix, grappin dans les donjons (26 décembre 2026, demandes de Luc ; vérifié au serveur, pas vu en jeu)** :
       `rift/VoiceHush` : tant que l'œil parle, plus aucun monstre ne vise le joueur, et ils reculent à 12 blocs (jamais poussés dans le vide ; boss et ronce
       enracinée ne bougent pas). Générateurs (les nôtres et ceux de Minecraft) arrêtés pendant ce temps si personne d'autre ne joue à leur portée ; créatifs et
       spectateurs ne comptent pas (`RiftVoice.stopsSpawner`, `mixin/BaseSpawnerMixin`, test `t57.py`). **Piège** : un but qui
       tourne à chaque tick (`requiresUpdateEveryTick`) doit accepter une cible nulle dans `tick` ; le rôdeur de l'abîme faisait planter le serveur (test `t58.py`). `DungeonRules.isInside` : le grappin s'y éteint, même tiré depuis dehors, et même après la victoire ; **y ajouter chaque nouveau
       donjon**. Signe : bras levé, étincelles, note fausse, plaque (`RiftGrapple.fizzle`). Textes dans `make_travel.py`. Test `t49.py`.
     - **Retours après l'essai avec un bêta-testeur (26 décembre 2026, demandes de Luc ; vérifié au serveur et sur dessin, pas vu en jeu, `rebuild` nécessaire)** :
       - Énigmes de l'arène : le temps est aussi un cadran au mur de la salle (`ZonePayload.Shape.CLOCK`, `ArenaTrial.dial`). La barre était bien envoyée ; cause
         de son absence chez Luc non prouvée. La barre `gate` est masquée pendant une énigme (Minecraft n'affiche pas une troisième barre).
       - `SylvanGuardian.atCenter` : il marche jusqu'au milieu (`RETURN`, ou `RETREAT` déjà intouchable) ; énigme, bobines, souffle, spirale et dalles ne
         commencent qu'à son arrivée. À reprendre pour les prochains boss. Pas de `teleport` ni de glissade vers le centre.
       - Salle du golem (`DungeonLessons`, charge) : quatre piliers, trois à briser, chacun assomme le golem ; l'entrée se ferme par des racines derrière le
         joueur (pas en Créatif), se rouvre à la réussite, à la mort et au départ.
       - Tombeau : lueurs au sol et ouverture automatique essayées puis retirées le soir même (choix de Luc) : il ne s'ouvre qu'au clic, la salle le signale.
         Trois blocs de hauteur dans tout l'escalier.
       - Grand escalier : portique, parapet et lampes (`ForestDungeon.stairGate`). Le soir même (capture de Luc) : `porch` relie le portique à la paroi (murs, toit),
         et la voûte de l'escalier part à 9 blocs au-dessus du sol de la caverne. Coupe : `grandescalier.js`. Tests `t50.py`, `t51.py`, `portique.js`.
     - **Bibliothèque derrière l'arène (26 décembre 2026, demande de Luc : zone du boss amélioré indépendante ; vérifié au serveur dans deux donjons, pas vu
       en jeu, `rebuild` nécessaire)** : `ForestDungeon.library`, à l'est de l'arène ; grille `LIBRARY_DOOR` ouverte à la mort du premier Gardien
       (`ForestArena.openLibrary`), remise par `restore`. Sous les cryptes, il ne reste que l'atelier et la mine, récompense du second. `rebuild` rebouche
       l'ancienne salle. Pour les prochains donjons : récompense d'un boss derrière sa salle, zone du boss amélioré à part. Test `t52.py`.
     - **Atelier déplacé (26 décembre 2026, demande de Luc, qui le trouvait laid au milieu de la salle ; vérifié au serveur, pas vu en jeu, `rebuild`
       nécessaire)** : plus d'atelier dans la première salle des prisons (four et enclumes gardés). `plan.forge` est dans la bibliothèque, sous la galerie en
       face de l'escalier (`ForestDungeon.workbench`), au ras du sol ; toujours sans énergie, incassable, utilisable après la victoire. Remplace la « forge
       des prisons » décrite plus haut. Test `t31.py`.
     - **Mausolée du tombeau (26 décembre 2026, demande de Luc : salle plus grande et reconnaissable ; vérifié au serveur dans deux donjons, pas vu en jeu,
       `rebuild` nécessaire)** : première salle des cryptes portée à 24 x 48 x 20 (`ForestRooms.tombs`, `colossus`) : dais à quatre piliers, grand cristal
       suspendu, deux colosses tournés vers la tombe. Le gisant reste au même endroit, l'escalier est dessous. Lumière : test `lumiere.js`.
       Entrée recentrée le même jour (capture de Luc) : les couloirs du haut des cryptes et des galeries sont en z 12-16, dans l'axe de la tombe (décalés de
       2 blocs avant), allée de chaque porte au gisant, rien ne pend devant lui. Une salle à point central doit avoir ses portes dans l'axe.
     - **Dessous de l'île (26 décembre 2026, capture de Luc ; vérifié au serveur sur un monde neuf et la copie de son monde, pas vu en jeu, `rebuild`
       nécessaire)** : la roche sous le donjon suivait les rectangles des salles, et le `rebuild` la coupait net au bord de l'emprise (muraille de 40 blocs).
       `DungeonSite.underside` = massif irrégulier avec pointes, utilisé par la génération (`DungeonRock`) et par `DungeonRebuild.deepen`, qui dépasse
       de l'emprise, n'ajoute que de la roche et ne comble pas les grottes. `rockBottom` reste la profondeur minimale. Agrandir une salle = `PARTS`.
       Cartes : `dessous.py`, vue : `dessous_vue.js`, image `docs/captures/dessous_ile_avant_apres.png`.
     - **Rouge seulement là où ça touche, tuyaux durcis, `rebuild` sans blocage (26 décembre 2026, demandes de Luc ; vérifié au serveur, pas vu en jeu,
       `rebuild` nécessaire)** :
       - Souffle : le serveur calcule les cases à l'abri (`SylvanGuardian.safe`, demi-bloc) et les envoie dans `ZonePayload.safe` ; le client laisse ces cases
         vides. Points tirés dans les cases sans rouge : 1 touché sur 4 200 au second Gardien, 0 sur 9 000 au premier. Plus aucune marque verte : à reprendre pour les prochains
         boss. Emprise du second Gardien : trait et cercle disparaissent dès qu'on est caché.
       - Tuyaux : `PipeGrid`, grille où tout tourne, avec fausses pistes et sans raccourci (`least`). Temple : quatre grilles 5 x 5 au sol, plus d'étincelle qui
         donne la réponse ; arène : panneau 5 x 4 au mur (toujours 45 s) ; galeries : panneau 5 x 3. Remplace les cinq et sept morceaux décrits plus haut.
         `DungeonData.turns` = bras de 100 cases. Test : `t56.py`.
       - `/rift dungeon rebuild` demande ses tronçons d'avance par tickets (`DungeonCommands.loaded`), sans bloquer : terrain jamais exploré 87 s, attente de
         0,04 s au plus (57 s avant). **Ne jamais appeler `level.getChunk` en série sur du terrain neuf dans un tick.** Test : `t55.py`.
       - Nombre de joueurs : spectateurs et créatifs jamais comptés ; le compte monte avec les arrivées et ne redescend pas.
     - **Gestes et effets à nous, premier Gardien (26 décembre 2026, demande de Luc ; images validées par lui ; vérifié au serveur et sur dessin,
       pas vu en jeu, pas de `rebuild`)** : animations `hurl`, `volley`, `charge_start`, `rooted` (le minutage vient du serveur : une animation s'y plie, jamais
       l'inverse), et pour le souffle `gather` (bras levés en V ; le repli sur lui-même a été refusé par Luc) puis `burst`, avec la crête `ZoneRenderer.crest`. `client/BossEffects` : rocher en main puis
       lancé (`guardian_boulder`), cristaux du bras, éclats longs, racines autour des poings, coque de cristal, particules. `content/ParticleContent` :
       `crystal_shard`, `sap_glow`, `heart_flare` (et leurs `_blue` pour le deuxième), `bark_chip`, `rift_dust_puff`. Tout est copié par `tools/make_guardian.py`.
       Les deux Gardiens partagent rocher, éclats, charge et souffle (vague bleue sans crête pour le deuxième).
     - **Gestes et effets propres au deuxième Gardien (26 décembre 2026, GIF validés par Luc ; vérifié au serveur et sur dessin, pas vu en jeu, pas de
       `rebuild`)** : animations `quake`, `rain`, `grasp`, `spiral`, `overload`, `recharge_start` / `recharge` / `recharge_break` (nom = `Action` en
       minuscules, le serveur donne le minutage ; `unplugged()` = sonné par les bobines coupées). `ZoneRenderer` : `quake` (dalles soulevées, rouge au sol derrière), `beam` (trait
       d'étreinte), arcs `BOLT` depuis ses mains (`hands`, posées par la couche de `GuardianClient`), dans les dalles qui touchent et des bobines vers lui. Coque
       `reactivated_shell`, racines bleues (`RootSpike.isBlue`), particule `electric_spark` à la place de celle de Minecraft. Bobines rouges = à couper, arcs bleus = lui.
       L'anneau d'arcs des GIF de la décharge n'est pas repris : il passait sur les dalles sans danger. Aperçu : `zones/runx.sh`, `docs/captures/gardien_ex_gestes.png`.
       Énigmes de l'arène : encore des particules de Minecraft. Aperçu avec le vrai code : `work/rift-standalone-outils/zones/rung.sh`, images `docs/captures/gardien_gestes.png` et `gardien_souffle.png`.
     - **Cinématique de la porte, piliers, clic gauche, coups critiques (26 décembre 2026, demandes de Luc ; vérifié au serveur, rien vu en jeu ; protocole
       réseau 11, donc même jar pour tous)** :
       - Porte du boss : `DoorScene` (serveur) envoie `ScenePayload` à tous les vivants du donjon ; `client/SceneCamera` et `mixin/CameraMixin` mènent la
         caméra, `client/SceneHold` fige le joueur (commun avec la voix) et gère Échap maintenu. À reprendre pour toute cinématique.
         Debug : `/rift dungeon door` referme la porte, place le joueur devant et rejoue la scène (l'énigme du temple compte alors comme faite ; `t67.py`).
       - `ArenaPillars` (les deux Gardiens) : une charge détruit le pilier ou la bobine en entier ; sous 4 debout, un autre repousse. Remplace les
         « socles » décrits plus haut. Une bobine éteinte heurtée est détruite sans le blesser.
       - Clic gauche : énigmes des donjons au serveur (`DungeonRules.onLeftClick`, **y ajouter le `onUse` de chaque nouveau donjon**) ; le reste chez le
         client (`client/LeftClickUse`) : blocs du tag `left_click` (appui bref ; maintenu, il casse), objets `left_click` et `left_click_crouched`,
         créatures qui attendent l'objet tenu. Sans clic gauche : blocs en Créatif, énigmes en mode Aventure (Minecraft n'envoie rien), arcs,
         boucliers, balise de retour, nourriture, seaux, pose de blocs, clé de Create, raie en s'accroupissant.
       - Coup critique : `SylvanGuardian.critical` (couronne d'éclats, `CRIT_FLARE`, lueurs qui flamboient), sons `crit_heart` et `crit_bark` (fil des sons ; ne pas
         lancer `make_sounds.py` sans argument, il réécrit tout `sounds.json`).
       - Solidité des armures : cristal 16 -> 6, écorce 30 -> 14 ; l'armure de cristal portée ne se répare pas pendant les 20 s qui suivent un coup.
       - Tests : `t60.py` (porte, 5 joueurs), `t61.py` (repousse), `t62.py` (clic gauche), `t63.py` (critiques), `t64.py` (armures).
     - **Brique à motif (27 décembre 2026, demandes de Luc ; vérifié au serveur et sur dessin, pas vu en jeu, `rebuild` nécessaire)** : `chiseled_forest_dungeon_bricks`
       seulement là où elle marque quelque chose (encadrement, clé de voûte, socle, autel, statue, support d'énigme), **jamais en longue ligne** : bandes de mur en
       briques, haut des salles et bords d'allée en tuiles, poutres et cercles au sol en pierre lisse (6 113 -> 577 blocs). Son motif est aussi le dessus et le
       dessous de `forest_dungeon_pillar` (`make_dungeons.py`, thèmes de `V3`). À reprendre pour les prochains donjons. Changer un bloc fixe ne touche pas au
       tirage `random` : le plan reste le même, seules les plantes bougent. Image : `docs/captures/donjon_briques_motif_avant_apres.png`.
     - **Renforts plus lents, porte sans saccades (27 décembre 2026, demandes de Luc ; vérifié au serveur et par calcul, pas vu en jeu, pas de `rebuild`)** :
       - Temps entre deux renforts selon le nombre de joueurs, `SylvanGuardian.pace(seul, quatre et plus, joueurs)`, à reprendre pour les prochains boss : golems des
         énigmes 16 s seul, 10 s à quatre (8 avant), larves 50 et 30 s (25 avant), golems chargés 9 et 6 s (5 avant). Pour un golem, l'attente repart quand l'un
         d'eux tombe. Nombre maximal en vie inchangé. Test `t68.py`.
       - `SceneCamera`, refaite le même jour (Luc, en jeu : plus de saccades, mais la caméra semblait trembler ; pas encore revu par lui) : plus aucun
         tremblement (`shake` seulement pour un choc de quelques ticks). `advance` avance d'une durée d'image moyenne, mesurée à l'horloge fine, et se recale
         sur le temps du jeu : ne jamais lire `partialTick` seul, il compte en millisecondes entières. Le trajet passe par les étapes sans s'arrêter ; deux
         étapes au même endroit font une pause. Nouvelle cinématique = une liste de `ScenePayload.Key` et `RiftVoice.stage`, comme `DoorScene`. Mesure du trajet : `work/rift-standalone-outils/scene`.
     - **Vie des boss (27 décembre 2026, règle de Luc pour tous les boss ; vérifié au serveur, pas vu en jeu)** : +50 % par joueur jusqu'à quatre, puis fixe
       (donjons conçus pour quatre joueurs au plus) : 250 -> 625 et 500 -> 1 250. Minecraft plafonne la vie à 1 024 : `entity/BossHealth` (`share`,
       `uncapped`) contourne ce plafond pour le boss seul, par `getAttributeValue` redéfini ; à reprendre pour chaque prochain boss. **Ne pas relever le plafond de
       l'attribut**, il vaut pour toutes les créatures. Tests `t69.py` (vie), `t68.py` (combat à quatre).
     - **Retours d'une partie à plusieurs (28 décembre 2026, demandes de Luc ; vérifié au serveur avec trois faux joueurs, puis vu avec un vrai client, pas encore rejoué par Luc ; protocole
       réseau 19, donc même jar pour tous ; pas de `rebuild`)** :
       - Salles d'apprentissage (`DungeonLessons`) : vides, elles se mettent en pause au lieu de tout oublier ; l'arrivée d'un autre joueur ne change rien.
         L'arène du boss, elle, repart toujours de zéro.
         Même règle dans les récifs (`ReefLessons`, choix du coordinateur, test `t73.py`) : eau, vannes et crabes attendent le retour du joueur ; après 45 s, les étincelles
         montrent la grille à ouvrir, jamais quoi toucher (rien pour la boule).
       - Épreuves des sons : la mélodie reprend toujours après une erreur ou une suite abandonnée ; **aucune énigme ne montre plus sa réponse**, ni ici ni dans l'arène.
       - Temps d'une énigme de l'arène : cadran renvoyé chaque seconde, barre rendue à un joueur reconnecté ; si la barre manque à l'écran, `BossBars` dessine le fil d'après le cadran.
       - Aucun liquide ni glace dans les donjons et le temple, même vaincus (`DungeonRules.refusesLiquid` ; seau, distributeur, tuyau et poulie de Create par mixins ; Créatif permis).
       - `QUAKE` : plus de cercle rouge aux pieds du second Gardien.
       - Pulsation : la phase sombre n'entre plus dans les donjons ni le temple. `dungeon/DungeonCalm` dit au client s'il est dedans (`CalmPayload`), `client/PulseCalm` fond en 2 s ;
         champignons allumés (`RiftPulse.lit(level, pos)`), pas de créatures en plus ni d'annonce. Tempête et regard inchangés.
       - **Chaque nouveau donjon s'ajoute à `DungeonRules.holds`** (liquides et pulsation). Tests : `t70.py`, `t71.py`, `t72.py`.
     - **Attaques de zone et petits monstres, couleur de la barre (28 décembre 2026, demandes de Luc ; vérifié au serveur avec de faux joueurs, seul et à trois, pas vu en
       jeu ; pas de `rebuild`, protocole inchangé)** :
       - Les attaques de zone de tous les boss blessent aussi les petits monstres : `entity/BossBlow` (`isMinion`, `minions`, `hurt`), **à reprendre pour chaque prochain
         boss**. Dégâts entiers ; le monstre touché ne vise jamais le boss. Épargnés : boss, veilleurs, coquilles vides (l'Ermite des lagons doit en remettre une). Les éclats d'un
         Gardien traversent les monstres : aucun ne sert de bouclier.
       - Golem chargé (bobines) : seul un joueur peut l'achever, il lui reste toujours la moitié de sa vie, sinon le Gardien volerait l'énergie des bobines.
       - Effet sur la difficulté : une larve (8 points de vie) meurt au premier coup du boss, un souffle vide presque toute la vague. Vie et renforts inchangés (choix de Luc, 28 décembre 2026).
       - Barre de vie : assommé par un pilier ou une bobine, le Gardien reprenait sa couleur et perdait sa coque alors qu'il restait intouchable. `untouchable()` (Gardiens et
         Ermites) est maintenant la seule règle, lue par la barre et par les dégâts : ne plus écrire de condition à part. Test `t74.py`, `/dbot blows`.
     - Outils de test : `C:\Users\garra\work\rift-donjons` (`java/DungeonBot.java`, `t*.py`, `verif.js`, `vues.js`, `gardien.js`).

   - **Donjon des récifs (premier jet, 27 décembre 2026)**, package `dimension/reef` ; proposition v3 :
     https://claude.ai/artifact/2uhd4EES4XRAJ2iwWopcUi. Joué en entier avec un vrai client dans le cloud, un seul joueur ; pas encore vu par Luc. Réuni avec le temple (protocole réseau 17) :
     - Un par île géante de récif (structure `therift:reef_dungeon`). `ReefSite` : centre et orientation tirés de la graine ; `ReefDungeon` dessine tout
       dans un `ReefPlan` en mémoire (comme `ForestDungeon`) ; `ReefData` (SavedData) garde l'avancement ; `ReefRules` protège les blocs et éteint le
       grappin ; `ReefWorks` fait vannes, niveau du lac, sceaux, rideaux, roues, puits, gong ; `ReefLessons` les quatre salles d'apprentissage.
     - Lac : quatre grandes vannes, eau à Y 100 -> 85 -> 70 -> 55 -> 42. Poser ou vider l'eau par lots avec `ReefWorks.QUIET` puis `settle`, sinon elle coule
       partout. Vannes et cloches ont la propriété `wet` (eau de faille dans leur case) ; `ReefWorks.soak` la règle.
     - Combats : `entity/HermitBoss` (commun), `ReefHermit` (arène suspendue, quatre phases, crue arrêtée par quatre vannes) et `DeepHermit` (citerne,
       aveugle, attiré par les cloches, trois phases) ; `ReefArena` les réveille, garde et ferme les arènes. Victoire : `RiftVoice.Scene.BOSS_REEF`, biome suivant ouvert
       (forêt), lac remonté à Y 55 avec un passage de verre au sec, fontaine des marées (`TideFountain`), jardin de nacre après le second.
     - Cinématiques : `ReefScene`. Modèles et données générés par `tools/make_reef_creatures.py`, `make_reef_dungeon.py`, `make_reef_dungeon_mobs.py`.
       Musique : « Balefire ».
     - Debug : `/rift reef [visit <lieu>|valve 1-4|boss first|deep|generate|rebuild]` (`rebuild` ~15 s), `/rift scene hermit|deep_hermit|hermit_victory|deep_victory`
       (les scènes de victoire marquent les boss vaincus : `rebuild` ensuite).
     - Grappin : `ReefRules.isInside` = deux cercles, plus toute salle du plan qui a un plafond (coins des ailes, fontaine). Reconnexion en plein combat : devant
       la porte, l'Ermite se rendort 30 s après ; `ForestArena` compte aussi les arènes des récifs comme fermées, donc y tester `ReefArena.isLocked` d'abord.
     - Vérifié : les énigmes, les deux combats, victoire, redémarrage, reconstruction, protection avant victoire. Pas vérifié : plusieurs joueurs, sons à l'oreille,
       difficulté pour un vrai joueur, fluidité (client du cloud trop lent pour la mesurer), tir du grappin.
     - Captures : `docs/captures/donjon_recifs_*.png`. Progression : le grappin et le planeur sont supposés acquis à l'arrivée (autre fil).
     - **Refonte du 29 décembre 2026 (retours de Luc en jeu ; pas encore revus par lui)** :
       - Blocs : dessins de `blockbench/dungeons/recifs.py` (`textures_recifs`, style validé par Luc), modèles et blockstates par
         `tools/make_reef_dungeon.py` (`blocks` pour eux seuls ; `make_dungeons.py` ne touche plus aux récifs). Huit blocs en plus : socle et chapiteau,
         écailles, médaillon, caissons, frise de bronze, vantail, verre. Poser frises et bronze en lignes continues, `reef_bronze` en petites pièces.
       - Eau (`ReefWorks`) : chaque chute se retire peu à peu (`State.fade`, `RETREAT`, `NARROW`) et descend toujours jusqu'au lac, l'eau baisse avec elle.
       - Ailes 1 à 3 : vantail étanche (`wing1..3`) tant que le lac n'est pas à leur niveau (`isWingOpen`) ; mécanismes et coffres refusés avant.
       - `ReefRegrow` (`/rift dungeon rebuild` si le donjon des récifs est le plus proche, `/rift reef rebuild`) : refait aussi le terrain autour (calculé hors
         du fil principal, comparé, puis posé), remplit le lac ; environ une minute, constructions des joueurs dans l'emprise effacées.
       - `ReefFinish` : socles et chapiteaux, puis lumière calculée sur le plan (lampes sur une trame dans murs, plafonds et dallage). **Piège** : vérifier
         l'éclairage sans vision nocturne. Lustres des grandes salles : `Wing.chandelier`.
       - `ReefRelief.rock` bouchait le couloir du premier boss avec de la roche : ne pas y toucher aux cases `AIR` du couloir (`stairs`).
       - `ReefDungeon.clouds` (banc de nuages sous les arènes), `bury` (sable, éboulis, lierre au pied des murs), `vestibule` (entrée du premier boss).
       - Vérifié avec un vrai client dans le cloud : monde neuf et monde déjà exploré, vidage complet, vantaux, réveil du premier boss, arène étanche.
         Pas vu : combat complet, plusieurs joueurs, sons.
     - **Muraille, quartiers et écluse (29 décembre 2026, demandes de Luc ; vérifié au serveur et avec un vrai client dans le cloud, pas encore revu par lui)** :
       - `ReefWall` : carré arrondi par site ; la muraille va jusqu'au bord de l'île et s'y arrête par une tour (`ends`, demande de Luc du même soir : pas de
         mur le long du vide). Au-dessus du vide le tracé continue sans mur (`open`), pour savoir ce qu'elle entoure : `at` = distance signée (positive dehors),
         source unique de l'emprise (`ReefRelief.beyond`, `ReefSite.owns`). Pas de porte sur le vide.
         Le même soir (Luc : « ne va pas jusqu'au bout »), mesuré sur une copie de son île : plus aucun passage au pied. Un point du tracé porte un mur dès qu'il y a de la terre à
         4 blocs de chaque côté (`SIDE`, seuil -0,02 comme `ReefTerrain`), la tour du bout pend au-dessus du vide ; le mur touche les flancs du temple des jardins ; meurtrières hors
         de portée du sol. Restent, voulus, les quatre portes et les brèches.
       - Relief : les bosses du sol (`ReefRelief.land`) s'effacent avant les limites carrées du village et des jardins, et la côte y ondule (`ReefSite.value`) ;
         toute hauteur donnée « dans un rectangle » dessine une marche droite. Bassin rond au pied de la cascade (`landing`). Maison isolée : `settle` met le sol à niveau.
       - Terrains nus (`quarters`) : promenade, théâtre, maisons, rotondes, bassins, vergers, massifs de corail.
       - Le grappin s'éteint sur la muraille, tout ce qu'elle entoure et l'arrière du temple (`ReefRules.isInside`), jusqu'à 60 blocs au-dessus du sol.
       - Puits de verre de la façade supprimé. Entrée derrière la cascade de la 4e terrasse (`lock`) : trois bassins (`basins`, `basinValves`, niveaux 0 à 3) à régler
         comme la mosaïque d'en face (`basinGoal`, tiré de la graine) ; l'eau monte de 15 blocs (`ReefWorks.LIFT`), porte le joueur (`carry`, accroupi = redescendre)
         et ouvre la porte `source` du temple. Anciens mondes : ouverte dès qu'une leçon ou une vanne est faite (`isSourceOpen`).
       - `ReefDecorFeature` : arbres, coraux et bassins du biome à 14 blocs au moins de l'emprise (un arbre était coupé en deux par la muraille).
       - Mondes explorés : `/rift dungeon rebuild`. Pas vu : plusieurs joueurs, sons, reconstruction sur une copie du monde de Luc.
     - **Retouches du 29 décembre 2026, soir (retours de Luc en jeu ; vérifiées au serveur et avec un vrai client dans le cloud, pas encore revues par lui)** :
       - Aqueducs (`aqueducts`, `SPOUTS`, `PIERS`) : deux canaux partent des épaules du colosse et versent les quatre chutes ; chute i = vanne i+1, inchangé.
       - Temple du lac en rotonde (`HALL` 20, trois étages, dôme) ; gong, dalle, fresques et coffres à la même place.
       - Village (`city`, `square`, `house`, `watchtower`) : rues, place, 25 à 30 maisons, deux dômes, trois tours. Muraille autour du donjon et du village
         (`rampart`, `bastion`, `GATES`) : carré arrondi de demi-côté 121 (`ReefRelief.RAMPART`), quatre portes, brèches. L'emprise suit `ReefRelief.beyond`.
         **Piège** : tirer les places avec `SplittableRandom`, pas `LegacyRandomSource` (points alignés, places jamais essayées).
       - Vannes au flanc de leur pilier : `valve(...)` renvoie leur vraie position.
       - Escalier du premier boss : `stairs(rang)`, une demi-marche par rang. Raccord de la voûte et du portail (`gallery`, rang 108 et plus) plein, sinon
         on entre par le dehors ; contrôler l'étanchéité après toute retouche de l'escalier.
       - Boss endormis dans leur salle dès qu'un joueur approche, vannes fermées ou non.
       - Eau du combat : `ReefArena.ebb` la retire d'une couche toutes les 16 ticks (fin de crue, victoire, abandon). L'arène était à cheval sur deux biomes,
         donc une eau de deux couleurs : `RiftBiomeSource` met tout le donjon en `rift_reefs`, et `ReefRegrow.biomes` le réécrit dans un monde exploré.
       - Aucune créature sauvage dans les deux arènes (`MobSpawnEvent.PositionCheck`, `wildlife`) ; les renforts des boss restent.
       - Tempête : dans un donjon et sous un toit, même de verre, ni brouillard ni poussière (`RiftStormClient.roof`) ; pas d'éclair près d'un joueur dans une arène.
       - `ReefFinish.loose` : retire du plan les pans de toit et de mur que les brèches détachent (selon la graine).
       - `ReefRegrow.trim` : retire après une reconstruction les coraux et miettes que plus rien ne porte (tronçon refait contre tronçon gardé).
       - Pas vu : combat gagné de bout en bout dans cette version, plusieurs joueurs, sons.
     - **Arène fermée et raccords à l'île (28 décembre 2026, retours de Luc en jeu ; pas encore revus par lui)** : l'arène est sous une verrière
       (`ReefDungeon.bell`), l'escalier sous une voûte (`gallery`), la fontaine dans sa bulle (`fountainRoom`) ; `ReefDungeon.isSealed` les garde
       incassables même après la victoire. `ReefRelief` : relief du sol autour du plan et roche sous les salles (rien n'avance vers l'arène).
       `ReefSite` : `bay` (anse ronde autour de l'arène), `edge` (côte en pente), `cove` (pas d'île ordinaire au-dessus de l'arène, lu par
       `CrashIslandMask`), `exact` (sol au bloc près au bord du plan). `ReefPlan.soft` : blocs posés seulement dans le vide.
       Terrain nouveau sur une île jamais explorée seulement ; `/rift reef rebuild` ferme l'arène d'un ancien monde, mais laisse des marches
       de terre au bord du plan (surtout derrière les jardins). Vérifié : aucune sortie d'air entre l'arène, l'escalier ou la fontaine et
       l'extérieur (un trou d'un bloc entre l'escalier et la voûte bouché ensuite, `u < 67` dans `gallery`), casse refusée avant et après la victoire,
       les deux combats gagnés par un faux joueur et vus avec un vrai client. Pas testé : plusieurs joueurs.

   - **Donjon des récifs, monstres et énigmes refaits (30 décembre 2026, visite de Luc en Créatif sur le serveur de test ; vus avec un vrai client dans le cloud, pas encore revus par lui ;
     nouvelles créatures, donc même jar pour tous, et `/rift reef rebuild` obligatoire sur une île explorée : les vannes ont changé de place)** :
     - `ReefFoes` : table `SHARE` par zone (crabes, jarres, murènes, oursins, poissons-lances), 288 places tirées de la graine, jamais dans une salle d'apprentissage. Une créature naît quand un joueur est à portée et
       revient 10 min après (`ReefData.spawned`). Deux créatures de Luc, **pas d'humanoïde** : `SpearFish` (ligne de bulles, charge, planté dans le mur ; un seul s'élance à la fois sur une même proie) et
       `RollingUrchin` (gonfle, tire ses piquants en couronne, nu et fragile ensuite). Modèles et clips du fil des créatures.
     - **Piège** : `isNoGravity()` est lu pendant la sauvegarde des entités ; y lire un bloc du monde fige le serveur à l'arrêt.
     - Jarres : elles ne visent personne en Créatif ; repos, coup, crachat et mort sont maintenant des clips (`ReefDungeonClient`).
     - Énigmes : colonnes (`ReefLessons.columns`, cinq chutes montrées dans un ordre, à refermer dans le même) ; roues et courants (refaits le 31 décembre, voir plus bas) ; bassins de l'écluse (`BASIN_MASKS`, au moins quatre tours) ; salle noyée (`ReefDive`, trois vannes en 32 s, anneaux du pilier central =
       vannes tenues, poches d'air sous les toits) ; rocher annoncé par un grondement, tombé d'une galerie au-dessus de la porte, mur fissuré en face.
     - **Salles des canaux et de la grande roue refaites (31 décembre 2026, Luc : « c'est juste appuyer sur des valves au hasard » ; principes choisis par lui sur dessins ; vues et résolues avec un vrai
       client dans le cloud, pas encore jouées par lui ; `/rift reef rebuild` obligatoire sur une île explorée, sinon ces deux passages restent simplement ouverts)** :
       - Canaux (`ReefStones`, remplace `CURTAIN_MASKS`) : trois statues (`reef_statue`, 2 x 2 x 2, un seul bloc porte le dessin) à pousser d'un clic dans trois bouches ; chacune arrête sa chute. On ne tire
         pas, les statues ne passent pas les canaux, la cloche de l'entrée remet tout. 21 poussées au moins (solveur).
       - Grande roue (`ReefMill`, remplace `NEED`) : mur d'engrenages, cinq axes, trois roues, une seule solution ({0,4,2,3,0}) ; chaque clic essaie la roue suivante. Les roues sont un état du donjon, jamais des
         objets. Elles se gagnent dans trois salles : contrepoids (jarres portées une à la fois), ponts tournants (cinq vannes, douze tours ; sans pont, le bassin aspire tout joueur en l'air, `drawDown`), bassins
         de 5 et 3 mesures pour en peser 4. La leçon du rocher ne change pas.
       - `ReefMoves` : pièces mobiles en `block_display` ; les vrais blocs sont remis à l'arrivée ou à l'arrêt.
       - Monstres divisés par plus de deux (118 places, retour au bout de 20 min) : Luc en trouvait trop. Aucune reconstruction nécessaire ; une créature dont la place a disparu est retirée.
     - L'eau d'une salle arrive par des grilles du plafond et monte par quarts de bloc (`rise`, `drain`). 37 vannes contrôlées sur le plan, aucune ne touche un bloc.
     - Cinématiques des vannes, du lac et du gong : elles ne se jouaient qu'une fois par joueur, donc jamais dans un donjon refait ni dans un second, et pas depuis la première vanne (à 121 blocs du milieu, limite 110).
       Elles arrivent une fois par donjon : plus de filtre « déjà vue », limite 160.
     - **Temple central** (`ReefTemple`, accord de Luc : il était inutile) : passage obligé avant le boss. Un étage par baisse du lac, une épreuve par étage (haut : quatre chutes à couper dans l'ordre montré ;
       milieu : vannes liées, `MASKS` ; bas : une vanne par étage, 32 s), puis un morceau de cloche posé dans le clocher (état `temple`, jamais un objet, donc impossible à perdre). Colonne d'eau au centre
       (`ReefWorks.carry`) pour monter. Cloche sonnée (`rung`) : scène `REEF_BELL` et porte du fond. `ReefData.State.open()` = lac vide et cloche sonnée, ou boss battu.
       Donjon bâti avant et non refait (`isBuilt` faux) : la porte s'ouvre au lac vide, comme avant. Debug : `/rift scene reef_bell`.
     - `ReefRegrow.busy` : pas d'Ermite pendant une reconstruction, sinon il tombait dans l'arène sans sol et le donjon refait était noté vaincu (vu en essai avec un joueur resté dans l'arène).
     - Vérifié avec un vrai client : les trois épreuves, la cloche, la porte, la colonne, sortie de l'eau à la nage aux deux niveaux, redémarrage, lac après victoire. Pas vérifié : plusieurs joueurs, sons, difficulté.

   - **Donjon des cristaux, « La Couronne de la Reine » (30 décembre 2026, demande de Luc : le bâti seul, sans énigme, créature ni boss ; vérifié au serveur et vu avec un vrai client dans le cloud,
     pas encore vu par lui ; nouveaux blocs, donc même jar pour tous)**, package `dimension/crystal` ; plan : https://claude.ai/artifact/12Bn258cqFmsqKmPrYUuQ6
     - **Seulement dans l'atelier, jamais généré dans un monde** (choix de Luc) : ni structure, ni relief d'île. `CrystalDungeon.plan(graine)` (2 s, hors du fil du serveur, gardé en mémoire) rend un
       `CrystalPlan` de 317 x 204 x 317, montagne comprise : `state(x, y, z)` (null = rien), `stops` (29 lieux à visiter), `gates` (portes à poser), `places` (pierres d'éveil, miroirs, voiles, sources,
       statues, table à facettes) pour les mécanismes à venir. Même format que le donjon de l'abîme.
     - `CrystalMountain` (relief, canyon, portail, couronne), `CrystalWing` (les trois ailes, dessinées vers le nord puis tournées), `CrystalDungeon` (géode, montée, arène, salle à l'envers), `CrystalBrush` (outils :
       couloir, salle, colonne), `CrystalFinish` (morceaux détachés, murets, lampes jusqu'à 8 de lumière). `way` = cases de passage, où aucun meuble ne se pose.
     - Étages : 68 (aile cyan), 88 (magenta), 106 (ambre), arène à 157 sous verrière, fermée ; salle à l'envers sous son sol de verre. Coffres vides (`chests`, à remplir).
     - 21 blocs `content/CrystalDungeonContent`, dessins `blockbench/dungeons/cristaux.py`, ressources `tools/make_crystal_dungeon.py` (après `make_dungeons.py`). Style pas encore validé par Luc.
     - Debug : `/rift crystal build <centre>` (13 s, dans un monde vide), `visit <lieu>`, `check`. Contrôlé sur quatre graines : tous les lieux accessibles à pied sans sauter, arène étanche.

   - **Donjon de l'abîme, bâti seul (30 décembre 2026, demande de Luc : les murs seulement, sans monstre, énigme, mécanisme ni boss ; vérifié au serveur et vu avec un vrai client dans le cloud, pas encore vu
     par lui ; nouveaux blocs, donc même jar pour tous)**, package `dimension/abyss` ; plan de conception validé par Luc le 29 décembre, à reprendre pour les épreuves et la Créature.
     - **Seulement dans l'atelier, jamais généré dans un monde** (choix de Luc) : ni structure, ni relief d'île. `AbyssDungeon.plan(graine)` (5 s, hors du fil du serveur, gardé en mémoire) rend un `AbyssPlan` de
       470 x 180 x 410, roche comprise : `state(x, y, z)` (null = rien), `chests` (11, butin d'attente), `stops` (21 lieux). 11,2 millions de blocs ; `AbyssDungeon.rock = 3` (ou `-Dtherift.abyssRock=3`) ne garde que
       3 blocs de roche derrière les parois : 3,1 millions, rien ne change à l'œil.
     - Puits à cinq gradins, un seul œil au centre (Luc a refusé les autres), quatre quartiers de huit salles (`AbyssQuarters` : failles et rayon à l'ouest, regard et chemins à l'est), puis sous l'œil les mondes engloutis
       (`AbyssWorlds` : récif, forêt, cristaux, nœud), le nerf, l'arène finale (110 blocs de large) et la chambre du fond. L'œil est fermé et des murs coupent certaines salles : ce qui les ouvrira viendra avec les épreuves.
     - **Dessin sans aucune classe de Minecraft** (blocs = textes) : `bash tools/abyss/voir.sh <sortie> <vues>` donne en 10 s des images et les contrôles (trous vers le dehors, salles superposées, accès à pied). À reprendre
       pour tout nouveau donjon. Nouvelle salle = un `room(...)`, un `link`, une méthode de décor. `AbyssFinish` : miettes, lampes, plantes sur mauvaise terre, murets.
     - 17 blocs `content/AbyssDungeonContent` (chair de l'œil, nerf, croûte noire, passerelle, failles, briques avalées), pierre de l'abîme redessinée ; dessins `blockbench/dungeons/abime.py`, ressources
       `tools/make_abyss_dungeon.py` (après `make_dungeons.py`). Style pas encore validé par Luc.
     - Debug : `/rift abyss build <centre>` (monde vide ou plat seulement, 1 min 30 environ), `visit <lieu>`, `check` (0 bloc instable au dernier essai).

   Failles naturelles désactivées par défaut (décision de Luc) : sans le réglage, pas d'entrée à pied en survie.
   Mode sans Create : écrit et testé le 22 décembre 2026, puis retiré le même jour à la demande de Luc. Gardé hors du dépôt, sur le PC
   de Luc : `C:\Users\garra\work\rift-standalone` (branche `work`, étiquettes `etape1` à `etape5b`) et les fichiers
   `C:\Users\garra\work\rift-standalone-etape*.patch`.
   - **6a écrite le 21 décembre 2026, compilée sans correction et vérifiée au serveur** (poussée sur `main` à la demande
     de Luc, commit c061b50) ; à voir en jeu par Luc (ciel, brouillard, gravité, cartes). Package `dimension/world` :
     - `RiftWorld` : clé `therift:rift`, biomes, constantes de l'île (`ISLAND_ORIGIN` = -400 16 -384, 832 x 176 x 768 ;
       centre de l'aire `LANDING` en 0 114 0 ; colonie `VILLAGE` 288 blocs à l'est), registres de `CrashIslandMask`
       (fonction de densité `therift:crash_island_mask` : -10 dans l'emprise, pente sur 56 blocs autour),
       `RiftBiomeSource` (source `therift:rift` : biome `therift:crash_island` dans l'emprise, multi-bruit ailleurs) et
       `CrashIslandFeature` (élément `therift:crash_island`, seul élément du biome de l'île : pose la part de tuile du
       tronçon généré, boîte limitée au tronçon ; tuiles dans un petit cache de `CrashIsland`, sorties après leurs
       16 tronçons ; listes filtrées préparées sous verrou car le gabarit les remplit dans une table non synchronisée).
       Plus de gel du serveur : l'île se pose à mesure de l'exploration.
     - `RiftWorldData` (SavedData `therift_world` de la dimension) : reperes de l'île notés à la génération (file
       vidée au tick serveur). `RiftGravity` : modificateurs passagers sur les entités vivantes de la dimension
       (gravité x 0,6, dégâts de chute x 0,6, et depuis le 29 décembre 2026, demande de Luc, dégâts à partir de 5 blocs au lieu de 3), à `EntityJoinLevelEvent` ; Sable n'est pas touché.
     - Données générées par `tools/make_rift_world.py` (ne pas modifier les JSON) : `dimension_type/rift` (Y 0-256,
       `fixed_time` 6000, lits OK, effets `therift:rift`), `dimension/rift`, `noise_settings/rift` (pas d'aquifère,
       pierre de faille, eau de faille), bruits `worldgen/noise/rift/*`, densités `worldgen/density_function/rift/*` :
       deux étages de galettes (grandes îles autour de Y 105 ± 30, dessous en cône ; petites îles vers Y 165),
       coupées sous Y 40 et au-dessus de Y 200, presque absentes là où les continents < -0,35 (abîme). Surface : herbe
       et terre de faille, pierre des abîmes sous les îles, abîme en pierre des abîmes avec taches d'herbe, champs
       de cristaux en pierre nue avec taches. Biomes `rift_reefs`, `petrified_forest`, `crystal_fields` (température)
       et `abyss` (continents), sans créatures pour l'instant. Avance sur la 6e (à régler alors) : arbres (faille,
       brume, crépuscule, pétrifiés, champignon pulsant géant en arbre), herbes, baies, bulbes, champignons, grappes,
       rochers de cristal, minerais (cible pierre de faille et des abîmes), nuages et cristaux flottants (blobs de
       minerai posés dans l'air), lacs et sources d'eau de faille. Ordre des éléments commun à tous les biomes
       (sinon « Feature order cycle »).
     - Client `dimension/client/RiftSky` (effets `therift:rift`) : voûte violette, traînées et éclats additifs, sans
       soleil, nuages ni pluie ; phase sombre de `RiftPulse` (rampes de 40 ticks) qui assombrit ciel, brouillard et
       lumière du ciel (`adjustLightmapColors`) ; brouillard épais dans l'abîme (`isFoggyAt`).
     - Journaux : `tools/make_journals.py`, 8 livres écrits (pages traduisibles `book.therift.journal_<n>.*`, FR/EN)
       dans `loot_table/chests/crash_island/journals_<lieu>`, une réserve ajoutée aux tables refuge, house,
       warehouse, warehouse_parts.
     - Debug : `/rift visit [landing|village]` (téléporte dans The Rift, génère le tronçon), `/rift map [rayon]`
       (génère 4 tronçons par tick, PNG terrain + biomes dans `<monde>/therift/maps/`).
     - Serveur (21 décembre 2026) : aucun avertissement de données ; carte 512 x 512 autour de 0 0 (1 024 tronçons,
       46 s) : île de crash entière au centre ; carte 768 x 768 autour de 1 200 1 200 (2 304 tronçons, 75 s) : ~70 %
       de vide, une quinzaine de grandes îles de 50 à 150 blocs et des îlots, récifs, forêt pétrifiée, abîme ; pas de
       champs de cristaux dans cette zone (bruit de température à grande échelle). Pas d'entrée dans la dimension en
       jeu normal avant la 6b (naufrage).
   - **Refonte de la 6a (21 décembre 2026, demandes de Luc ; poussée sur `main` à sa demande, pas encore compilée)** :
     première génération refusée (« on dirait l'End »). Style A (grandes îles espacées, `make_rift_world.py` : `big`,
     `coast`, `mask`, `surface`, `thickness`), îles ordinaires rapprochées (`ISLAND_LEVEL` 0,12, `ISLET_LEVEL` -0,4,
     `COAST_REACH` 5, à vérifier sur carte), toutes en `rift_reefs`. Biomes à donjons sur des îles géantes
     (`world/GiantIslands` : une par case de 2 048 blocs, rayon 360-440, biome au hasard, aucune à moins de 1 300 blocs
     de l'aire ; position, biome et relief (`GiantTerrain`) tirés de la graine du monde par `world/RiftSeed`, notée à
     `ServerAboutToStartEvent` (demande de Luc du 22 décembre 2026 ; vérifié : même graine = mêmes îles, redémarrage compris) ; densité `therift:giant_islands`, `RiftBiomeSource` sans multi-bruit ; debug `/rift giants`). Ciel refait
     (`client/RiftSky` + `SkyTextures`, bruits calculés au premier rendu) : mer de nuages Y 12 et couche Y 232 suivant les
     coordonnées du monde (deux passes : assombrissement puis lumière additive), tourbillon au zénith avec éclairs,
     aurores, traînées plus rapides. Une autre version du ciel (`RiftSkyModel`) existe seulement dans la copie du PC de Luc.
   - **Parties 3, 4 et 5 intégrées le 22 décembre 2026** (demande de Luc : entrer et sortir à pied, machines, créatures ; le mode
     sans Create, essayé le même jour, n'est pas gardé : Create, Aeronautics, Sable et Dimensional Sable restent obligatoires).
     Venu avec elles : alliage de faille (`AlloyContent`, `tools/make_alloy.py`, textures `blockbench/alloy` : lingot, pépite, plaque,
     4 recettes à l'établi, tags `c:*/rift_alloy`), métal des machines et de la selle ; cellules, noyau et `cell_charge` déplacés
     dans `dimension/content/EnergyContent` (la batterie s'en sert ; mêmes identifiants, toujours dans l'onglet de la navigation).
     Recettes et butin d'avant inchangés, sauf des plans en plus dans `warehouse`, `warehouse_parts` et les ruines.
     La balise de retour demande les quatre fragments (récifs compris, choix de Luc du 29 décembre 2026) et le cœur, donnés par les boss (6f) : en survie, pas encore de sortie par elle.
   - **Partie 3, entrer et sortir à pied**, package `dimension/rift` :
     - Déplacés de la navigation, qui s'en sert toujours : `RiftShape` (et `axes`), `RiftEffects`, `RiftPassage`, `LoopSounds`,
       `PassagePayload` (enregistré par `dimension/network/DimensionNetwork`), six sons de faille (`SoundContent`, identifiants
       `navigation.*` gardés). Le dessin de la faille est `dimension/client/RiftMesh`, sur l'interface `RiftView` ;
       `RiftRenderer` (vaisseaux, lueur de Veil) et `NaturalRiftRenderer` (sans Veil) l'appellent.
     - `NaturalRiftEntity` (`therift:natural_rift`, 2,5 x 4, non sauvegardée, fermeture comptée en heure du monde). Attraction calculée
       par le client du joueur (`pullLocalPlayer`), renforcée le 23 décembre 2026 (demande de Luc) : elle grandit du bord du rayon
       (`PULL_EDGE` 0,02) à la zone de prise (`GRIP` 4,5 blocs, `PULL_CENTER` 0,24), où la faille emporte et soulève le joueur : plus
       d'évasion, même en courant et en sautant. Joueur sous la faille ou derrière un mur (jusqu'à 80 % du rayon) : soulevé par-dessus ;
       retenu 60 ticks à moins de 60 % du rayon (80 % derrière un mur) : absorbé (`heldTooLong`, serveur). Épargnés, par la donnée
       synchronisée `SPARED` : qui vient de voyager ou écoute la voix, tant qu'il n'est pas sorti du rayon ; créatif, spectateur et
       monture ne sont pas attirés. Mesuré en survie sur un client de test, vol interdit au serveur : immobile à 8 blocs, pris en
       23 ticks ; course sautée, pris depuis 4 blocs, échappé depuis 5 ; trous de 1 à 3 blocs, murs, joueur emmuré : toujours pris.
     - `NaturalRifts` (tirage chaque seconde) et `DimensionConfig` (`config/therift-dimension-server.toml`). **Failles naturelles
       désactivées par défaut** (décision de Luc) : `naturalRifts.enabled = true` pour les activer.
     - `RiftTravel` : attachements du joueur `rift_entry` (point d'entrée + lit d'alors, rendu au retour si le joueur a dormi dans
       The Rift), `kept_on_death`, `distress_ready` ; `enter`, `returnHome` ; 8 s sans dégâts ni nouvelle prise par une faille
       après un voyage (il faut s'en écarter). `SafeSpots` cherche les places sûres. The Rift n'est jamais effacée.
     - `RiftDeath` : inventaire et expérience mis de côté à la mort, rendus à la réapparition (aussi après une déconnexion).
     - `DistressBeaconItem`, `ReturnBeaconItem` (sans recette avant l'atelier) ; textes dans `tools/make_items.py` (`TEXTS` ; relancer
       ensuite `make_travel.py`, qui refait les icônes du planeur et du grappin).
     - Debug : `/rift natural open|attempt|status`, `/rift return`.
     - `rift/RiftVoice` (demande de Luc, 23 décembre 2026) : le boss final parle une fois à chaque joueur (attachement `voice_heard`),
       5 s après la mort du dragon ou à la connexion suivante, dans tous les cas après la mort du dragon ; 4e réplique et ligne de
       chat selon `naturalRifts.enabled` ; failles naturelles coupées et naufrages actifs : `message.therift.shipwrecks_awake`. Scène `client/RiftVoiceOverlay` (œil aux couleurs de
       `rift_creature`, répliques `voice.therift.dragon_1..5` et `dragon_4_jump`), son `dimension.voice` (`tools/make_sounds.py --only
       voice`), textes dans `tools/make_items.py`. V2 (23 décembre 2026) : musique `dimension.voice_music` en boucle à la place de celle du
       jeu, bip `dimension.voice_letter` par lettre, brume noire (`SIGHT` 9 blocs) et ombre des bords (`drawShadow`) qui battent avec le
       cœur de la musique (`HEART_TICKS` 40), champ de vision resserré de 15 % ; joueur figé (déplacement, regard, actions, touches jeter /
       échanger / barre rapide, inventaire ; pause et chat possibles) et protégé côté serveur 760 ticks (`RiftTravel.protect`). La voix
       attend que le joueur soit posé et sans monture. La brume passe après `RiftFog` (`receiveCanceled`). Debug : `/rift voice`. Vérifié sur un client de test, un seul joueur : scène seule
       5 à 6 s après la mort du dragon dans les deux cas, silence avant, pas rejouée après une mort ni un retour dans le monde, captures
       à cinq tailles d'interface ; son chargé sans erreur mais pas jugé à l'oreille ; plusieurs joueurs et serveur dédié avec joueur
       pas testés.
       **Autres scènes** (même jour, demande de Luc) : `RiftVoice.Scene` DRAGON (toujours `voice_heard`), ENTRY (première entrée), DEATH
       (première mort dans The Rift, à la réapparition), ABYSS (biome `therift:abyss`), RETURN (premier retour), BOSS_FOREST,
       BOSS_CRYSTAL, BOSS_FINAL ; une fois par joueur, attachement `voice_scenes` (1 = en attente, 2 = entendue). Répliques
       `voice.therift.<scène>_<n>`, envoyées par `VoicePayload` ; le client attend la fin du vortex. **Étape 6f : chaque boss appelle à sa
       mort `RiftVoice.trigger(joueur, Scene.BOSS_x)` pour chaque joueur présent au combat** ; un joueur en l'air l'entend une fois posé.
       BOSS_FINAL : le boss final existe en autant d'exemplaires que de donjons de l'abîme, il ne s'avoue jamais vaincu et se dit infini.
       Sécurité en vol (Luc mourait de chute, `/rift voice` lancé en élytres) : le client tient le joueur en place (`heldAt`) puis lui rend
       son élan ; le serveur donne `CREATIVE_FLIGHT` passager (sinon expulsion), retiré dès que le joueur repart (`HELD`, sinon un double
       saut donnait le vol créatif), et annule chute et collision en vol jusqu'au sol (`AIRBORNE`).
       **Passer une scène (26 décembre 2026, demande de Luc)** : Échap maintenu 2,5 s (choix de Luc) ; appui bref = menu pause (`mixin/MinecraftPauseMixin`, `keepsEscape`),
       chat de fin gardé. `RiftVoice.skip` ramène protection, vol prêté et recul des monstres à 2,5 s. Vérifié au serveur (`t59.py`) ; touche et jauge pas vues
       avec un vrai client. Le vortex ne se passe pas : il cache le chargement.
       **Gadgets coupés pendant une scène (27 décembre 2026, demande de Luc)** : tout passe par `RiftVoice.stage` (voix et `DoorScene`), donc une nouvelle
       scène en profite sans rien faire. `RiftVoice.frozen` : grappin décroché, planeur replié, perle sans effet et rendue, chorus et souffle sans effet, objet en
       cours d'usage relâché ; un nouvel objet qui déplace le joueur doit le lire (chez le client : `SceneHold.active()`). Tout remarche dès que la scène finit chez le client
       (`SceneOverPayload`, protocole 13), même si la protection dure encore. Pris en plein vol : tenu sur place, puis chute lente 5 s et planeur rouvert
       tout seul s'il en a un. Le grappin ne part pas non plus pendant le vortex. Test : `work/rift-barriere/g18.py`.
       Debug : `/rift voice [scène]` (ne compte pas comme entendue), `/rift voice reset` (tout oublier).
       **Cinématiques (27 décembre 2026, demande de Luc, cinq scènes acceptées par lui ; vérifiées au serveur avec de faux joueurs et sur dessin, pas vues en
       jeu ; protocole réseau 15, donc même jar pour tous)** : `rift/Cinematic` (déjà vue ou non, lancement), à utiliser pour toute nouvelle scène.
       - Réveil (`dungeon/GuardianScene` : premier Gardien, et `MACHINE` pour le second), victoire et chute de la grille (`VICTORY`), naufrage
         (`navigation/wreck/WreckScene`), première arrivée à pied (`rift/ArrivalScene`), premier passage d'une faille en vaisseau, assis seulement
         (`navigation/rift/CrossingScene`). Une fois par joueur, sauf le naufrage (à chaque fois) ; aux Gardiens, si un seul ne l'a pas vue, tous la voient.
       - Le combat attend la fin du réveil ; si la voix parle encore, le Gardien dort jusqu'à ce qu'elle se taise (`GuardianScene.waits`). La grille tombe pendant
         la scène de victoire ; serveur arrêté au milieu : elle s'ouvre au retour.
       - **La victoire finit sur la tombe** (même jour, demande de Luc : comprendre qu'il faut y aller ; vérifié au serveur et sur dessin, pas vu en jeu) : chute, grille,
         noir court, puis la caméra entre dans le mausolée jusqu'au gisant, qui reste fermé ; poussière, étincelles bleues et grondement dessous, aucun texte.
         `ScenePayload.cut` = changement de lieu sous le noir. À reprendre pour montrer un lieu éloigné (24 tronçons au plus).
       - **Terrain manquant (28 décembre 2026, signalé par Luc : des bouts de terrain vides dès que la scène montre un lieu loin du joueur ; mesuré au serveur avec de faux joueurs, pas revu
         à l'écran ; protocole réseau 20, donc même jar pour tous)** : Minecraft n'envoie et ne dessine que les tronçons autour du joueur, même si la caméra est ailleurs, et Distant Horizons
         laisse vide autour de la caméra. `rift/SceneView` fait suivre la caméra au centre des tronçons, pour toute scène lancée par `Cinematic.play` ou `Cinematic.send` : **ne jamais envoyer
         `ScenePayload` autrement**. Chargement d'avance par tickets (`ChunkMapMixin`, `PlayerChunkSenderMixin`, côté client `ClientChunkCacheMixin` et `LevelRendererMixin`). Le noir du début, du
         changement de lieu et du retour dure tant que le décor n'est pas reçu et dessiné (2 s de plus au maximum). `ScenePausePayload` : le client arrête la scène au changement de lieu, le
         serveur aussi ; pas pour les scènes de `Cinematic.TIMED`, où le serveur agit à heure fixe. Le client n'a alors plus les tronçons du joueur : `ServerGamePacketListenerMixin` évite
         l'expulsion pour vol. Distant Horizons commence là où le terrain s'arrête, seulement s'il en manque (`DimensionDistantHorizons.fill`, pas essayé avec un vrai client).
         Mesuré à 10 tronçons de vue, rangs complets autour de la caméra, au pire (centre resté sur le joueur, puis suivi) : montée du temple 2, 7 ; sommet 0, 11 ; tombe 2, 8 ; victoire de l'Ermite 5, 8.
         Outils : `C:\Users\garra\work\rift-cine\run-dec` (`y2.py` à `y5.py`).
       - **Clignotements avec Distant Horizons (28 décembre 2026, vidéo de Luc à l'arrivée au temple ; temple, Gardiens, récifs, forge et
         arrivée à pied filmés image par image avec un vrai client dans le cloud ; pas encore : naufrage, passage en vaisseau ; pas encore revu par Luc ; client seulement, protocole inchangé)** : au moindre bloc redessiné (flamme, lampe), `SceneCamera.around` répondait 0, DH commençait contre la caméra et son fondu effaçait le
         vrai décor dès 31 blocs. Maintenant un tronçon dessiné une fois le reste (`remember`), et pendant une scène puis 3 s, `DimensionDistantHorizons.solid` coupe ce fondu (`vanillaFadeMode`) et
         le rapprochement selon la vitesse. **Piège** : DH dessine sous Minecraft, mais ce fondu remplace ensuite le vrai terrain ; ne jamais faire varier sa distance de départ d'un tick à l'autre.
         DH efface aussi `vanillaFadeMode` lui-même au début de chaque image : on le remet dans `Pass`, juste avant son dessin. Un tronçon compte comme dessiné quand le dessus de son terrain
         l'est (`ground`), jamais après un délai ni d'office au début d'une scène (trous au sommet et au lac des récifs). `LevelRendererMixin.therift$moved` : Minecraft ne recalcule ce qui se voit que si la caméra bouge ; au retour au
         joueur, son terrain pouvait rester vide jusqu'à ce qu'il marche.
       - **Jamais de cinématique pendant un combat** (choix de Luc, 29 décembre 2026) : seulement avant le réveil d'un boss et après sa mort.
       - **Donjon des récifs (29 décembre 2026, cinq scènes choisies par Luc ; vérifiées au serveur avec de faux joueurs et sur dessin, pas vues avec un vrai client ; client et protocole inchangés)**,
         `reef/ReefScene` : découverte du lac (`discover`, au sol, à 75 blocs du milieu au plus), une scène par grande vanne, réveil du premier Ermite précédé d'une vue de toute la salle, victoire avec le lac
         qui revient (sautée s'il n'a jamais été vidé), gong et dalle. `ReefScene.cue` : l'eau, une porte ou un son attend d'être sous la caméra (`SceneView.time`), et part tout de suite si plus personne ne
         regarde ; à reprendre pour tout ce qui doit bouger pendant une scène. Une nouvelle porte filmée = son nom dans `cue`, lu par `ReefWorks.isOpen`.
         Retouches du même jour, après contrôle avec un vrai client dans le cloud (vues avec un vrai client lent, pas encore par Luc ; reste : couloir pas encore dessiné un instant quand la grille des vannes 1 et 2 tombe) : vannes en deux plans (toute la chute vue de l'autre rive,
         puis la porte dans l'axe de son couloir) ; lumière sans source (`minecraft:light`) dans la salle du gong, posée par `ReefWorks.refresh` ; l'eau revient plus tard autour du passage de verre ; la découverte
         attend que tout le décor soit envoyé au joueur (`received`) ; aucune bannière (succès, aide) par-dessus une cinématique (`mixin/ToastComponentMixin`), donc jar à changer aussi chez les joueurs.
         Au changement de lieu d'une scène, le noir dure tant que ce que la caméra voit n'a pas été dessiné une fois (`SectionWatch`, scène arrêtée ; 3,5 s au plus, 1,2 s si le nouveau plan est à moins de 96 blocs), et plus tant que « tout » n'est pas
         redessiné ; une scène qui s'ouvre sur un décor lointain commence par un changement de lieu (`cut` 0, `Entry.CUT`), comme la découverte.
         **Portes qui montent dans le mur (même jour, Luc : « la porte disparaît juste » ; vidéo validée par lui ; vérifié au serveur et avec un vrai client dans le cloud ; protocole inchangé ; reste : grande porte du fond à moitié sombre au début de son plan)** : `ReefGates`, pour toute porte de la liste du
         plan, avec ou sans scène, sauf la dalle et le mur fissuré : grincement (14 ticks), puis montée de 2 à 3 s. La porte qu'on voit est faite de `block_display` (étiquette `therift_gate`, jamais relus après un
         redémarrage) ; à leur place, des barrières gardent le passage fermé, s'effacent par le bas et laissent le client dessiner le couloir. Il faut un linteau plein au-dessus. Personne à 150 blocs : ouverte d'un coup.
         Fermeture toujours immédiate. Dans une scène, `ReefWorks.raise(..., true)` la prépare
         sous le noir, sinon le changement de lumière se voit. **Piège** : un `block_display` tire toujours la même variante de dessin et n'a qu'une lumière : le motif à coquille est un état (`SluiceBlock.SHELL`).
         Lot suivant (même jour, vu avec un vrai client dans le cloud) : `ReefWorks.lamps` éclaire le devant de la grande porte du fond (`minecraft:light`, retirées dès que l'eau remonte) ; à la fin du
         sommet du temple, le plan du village montre toute la ville en ruine depuis le sud-est, puis approche de la forge. Le passage de verre du lac ne se pose qu'après la victoire.
         **Piège** : ne jamais attendre le dessin d'un terrain au-delà de la distance de vue moins 2 tronçons, il n'arrive jamais. Client du cloud (vue 12) : le noir va au bout du délai, tout n'est pas encore dessiné ; `PLACE` ramené de 100 à 70 ticks, pas refilmé.
         Debug : `/rift scene reef_discovery|reef_valve_1..3|reef_lake|reef_gong`. Rejouer une vanne après avoir vidé le lac laisse un anneau sans eau autour du temple : `/rift reef rebuild` ensuite.
       - **D'autres cinématiques à prévoir** (demande de Luc) pour les éléments importants à venir : à proposer à Luc avec chaque donjon, boss ou grande étape ;
         la fin d'une scène de victoire montre où aller ensuite.
       - `ScenePayload.Entry` : fondu, coupe nette ou sortie du vortex (la scène commence sous son éclat). Joueur assis à bord : `CameraMixin` annule
         l'inclinaison que Sable donne à la caméra. Avant de choisir un point de vue, contrôler les blocs (`Cinematic.open`) **et les vaisseaux**, qui ne sont pas des blocs.
       - Debug : `/rift scene guardian|machine|victory|arrival|crossing` ; naufrage : `/rift wreck force`. `/rift voice reset` les oublie aussi.
       - PC lent (même jour, défauts vus sur un vrai client à 2 images par seconde ; corrigé, vérifié par calcul avec le vrai code, pas revu à l'écran) :
         `SceneCamera.advance` reconnaît un PC lent (deux images de suite de plus de 2 ticks) et rattrape alors tout de suite ; image fluide : jamais plus de 40 %
         d'accélération. La scène suit l'heure du monde. À 20 images par seconde ou plus sans accroc, trajet identique au précédent. L'éclat du vortex reste
         plein jusqu'à la première image de la scène (`RiftPassage.uncover`). Mesure : `work/rift-cine/sim` (`Lent.java`).
       - Pas vus : passage du vortex à la scène et fondus chez un vrai client, sons, Échap maintenu à la main. Tests et images : `C:\Users\garra\work\rift-cine\run-dec`.
       Vérifié sur un client de test, un joueur en survie, vol interdit au serveur : tenu sans bouger, élytres
       toujours déployées ensuite, aucun dégât au premier contact (le même piqué sans la voix tue), une chute suivante blesse. Pas testé :
       plusieurs joueurs, serveur dédié, scènes de boss déclenchées par un vrai boss.
       Corrigé le même jour (Luc : scène DEATH 2 min 20 après une mort dans le vide) : l'attente de 5 s repartait de zéro à chaque contrôle en
       l'air, donc jamais finie en courant et sautant ; elle continue maintenant, et la voix part au premier contact avec le sol (`settled`).
       Saut dans le vide pendant que la scène s'ouvre : `LEAPING` donne le vol passager 30 ticks après ; `released` (client) refuse le vol
       créatif au double saut juste après la scène. **Limite de Minecraft** (vue en test) : avec `allow-flight=false`, plus de 133 ticks en l'air
       dans The Rift (chute dans le vide comprise) = expulsion par le serveur.
     Vérifié avec un vrai client avant le retrait du mode sans Create (faille, attraction, vortex, arrivée, mort, réapparition à la colonie et au lit,
     déconnexion vivant, mort et pendant le vortex, redémarrage, balises, retour avec point d'entrée bouché) . Pas testé : deux joueurs, tirage au hasard sur la durée, vrai dragon.
   - **Naufrage des vaisseaux (6b, 23 décembre 2026)**, package `navigation/wreck`, config navigation `shipwreck` ; étape validée par Luc le 23 décembre 2026 (« 6b est terminé »), sur `main` (2c0c14d) :
     - `Shipwreck` (règles, descente, expédition, secours), `LandingPlan` (place et hauteur de repos), `WreckNail` (clouage),
       `ShipwreckData` (SavedData `therift_shipwrecks`). Chance commune 2 %, +1 % par saut réussi, 50 % au plus. Ni échec ni montée :
       option coupée, dragon pas mort, expédition en cours, vaisseau plus grand que 128 x 128 x 110 ou plus de place sur l'aire.
     - **Sans équipage, jamais de naufrage, mais la chance monte** (décision de Luc) : `judge` compte les joueurs vivants à bord au moment
       du saut, après la mort des passagers debout. `/rift wreck force` ignore la chance et l'équipage, pas les autres conditions.
     - Tirage secret dans `openDeparture` (tronçons de l'aire préchargés), gardé en mémoire jusqu'au saut. `Outcome.silent` : rien n'est dit
       à bord avant que le vortex vire au rouge (`PassagePayload.wreck`, `RiftPassage.red`, entre 3,1 et 3,6 s, quand la vitre éclate).
     - Pose : à plat, au quart de tour le plus proche, aligné sur la grille, hauteur calculée par colonne d'après les formes de collision.
       Vortex de 8 à 15 s, faille 45 blocs plus haut, descente à 14 blocs/s au plus puis freinée (5 s). L'emprise de chaque épave est
       sauvegardée : la place reste prise même quand elle est déchargée.
     - Clouage : marque `therift_wreck` dans `ServerSubLevel.getUserDataTag()` (sauvegardée par Sable, suit les sauts), liaison fixe avec le
       monde recréée si elle manque, remise en place si l'épave bouge de plus de 0,01 bloc. Morceaux : `SubLevelHeatMapManager.addSplitListener`
       est appelé juste avant la création du morceau ; `getSplitFromSubLevel()` est effacé au tick suivant. Étape 6g : `Shipwreck.release`
       (ne libère pas les morceaux détachés, qui sont des sous-niveaux à part).
     - Expédition : membres à bord ou entrés à pied (`dimension/api/RiftEntryEvent`) ; un membre en vie hors de The Rift en sort ; hors ligne
       `offlineDays` au plus. Une seule faille de secours toutes les 5 s par ancre, 30 s d'ouverture, sur le côté du joueur (l'ancre est
       devant lui). `DistressBeaconEvent` ouvre l'ancre visée et l'ancre de départ (la plus proche à 96 blocs au plus).
     - Debug : `/rift wreck status|force|chance <n>|end|release <vaisseau>` (`force` n'attend pas la mort du dragon depuis le 27 décembre 2026 ; une
       expédition en cours le bloque encore : `end` d'abord) ; `/rift velocity` donne aussi le centre du plot.
     - Mesuré au serveur : naufrage depuis l'Overworld et le Nether, bas de coque au contact exact du sol (Y 115,0), poussées de 60 blocs/s, TNT,
       redémarrage, tronçons déchargés et vaisseau coupé en deux : 0 mouvement ; arrêt du serveur en pleine descente : posé au redémarrage ;
       vaisseau-mère avec sa fille. Au client : assis et debout en Créatif, aucun dégât, sortie du siège sans projection, déconnexion à bord,
       secours par un joueur qui n'est pas propriétaire de l'ancre.
     - Hélice et ballon en marche sur une épave : 0 mouvement ; libérée, elle s'envole.
     - Pas testé : plusieurs joueurs en même temps, émetteur T3 en survie, échec du
       déplacement vers The Rift (cellules rendues), aire entièrement pleine, rappel de flotte, sons à l'oreille.
     - Limites : une épave démontée (bloc par bloc ou à l'assembleur) et rebâtie n'est plus clouée, mais ne vole ni ne saute ; la scène de la voix protège 38 s, failles comprises
       (une faille de secours ouverte pendant ce temps ne prend pas le joueur).
     - Outils : `make_items.py` et `make_travel.py` importent numpy et PIL sans s'en servir ; absents du PC de Luc, deux modules vides dans
       `PYTHONPATH` suffisent.
     - Vu une fois : client de test qui ne démarre pas (« Found unused register callbacks », Create) ; relancé sans rien changer, il a démarré.
   - **Vaisseaux assemblés au Physics Assembler (23 décembre 2026, demande de Luc)** : tout le mod repassé avec le vrai levier, sur mes vaisseaux et
     sur l'« Airshark » (2 804 blocs, à vapeur, schéma d'un autre joueur : copie de test seulement, **ne jamais le mettre dans le dépôt ni le jar**).
     Pas encore revu par Luc. Captures : `docs/captures/assembler_*.png`.
     - L'assembleur passe par le même code de Sable que `sable assemble` : entité de bloc copiée, `Clearable` vidé, ancien bloc remplacé par de
       l'air (`onRemove`). Démonter détruit le sous-niveau (UUID et `user_data` perdus), tourne les blocs (`rotate`), et n'est possible que près du
       sol. L'identité `VSX-XXXX`, les ancres apprises, la flotte et les cellules vivent dans les blocs : elles survivent.
     - Règles pour un nouveau bloc : objets dedans = `Clearable` ; orientation = `rotate` et `mirror` ; ne jamais remettre son propre bloc dans
       `onRemove` ; bloc à fiche fixe = tag `non_movable` (`data/create` et `data/simulated`).
     - Corrigés : contenu des machines dupliqué ; foreuse mal tournée ; ancres T1 et T2 emportées en perdant leur fiche (elles restent au sol) ; ancre
       connecteur redevenue fixe après démontage (`MobileAnchors.landed`) ; connecteur amarré dupliqué quand on le démonte ou le casse
       (`RiftConnectorBlockEntity.updateBlock`) ; vaisseau rappelé de loin jamais aspiré, sa faille étant hors des tronçons actifs
       (`JumpService.keepDepartureLoaded`, à chaque charge et faille).
     - Épave démontée : plus clouée, sa place est libérée, l'expédition continue. Rebâtie : ni vol ni saut.
     - Pas corrigé, hors du mod : quelques composants de redstone de l'Airshark tombent en double à chaque assemblage ou démontage.
     - Piège de test : poser un schéma Create retire l'eau des blocs (chaudière vide) ; des hélices deviennent des entités, le nombre de blocs baisse.
     - Vol d'une ancre (confirmé en jeu puis corrigé) : une ancre au sol qui a un propriétaire ne part avec un vaisseau que si ce propriétaire (ou un op en
       créatif) assemble ; sinon elle reste au sol et un message le dit. `navigation/anchor/AnchorAssembly`, branché par trois mixins facultatifs
       (`mixin/PhysicsAssembler*`) : l'assembleur a son propre tri des blocs et n'utilise pas les `BlockMovementChecks` de Create. Pas testé :
       assembleur actionné par un déployeur, ancre collée à une contraption de Create.
     - Prix affiché = UC vraiment retirées (`RiftGeneratorBlockEntity.billed`) : les cellules se vident entières, une renforcée peut donner plus que le
       prix. Vérifié identique sur console, message de saut, CC, Display Link et Jade.
   - **Tests à deux joueurs (23 décembre 2026, demande de Luc)** : serveur local et deux clients de test, joueurs en survie. Pas encore revu par Luc.
     - Bons : saut assis ou debout, vue du sol, naufrage à deux, mort et colonie, balise, secours par l'ancre, second vaisseau jamais dévié,
       expédition finie au dernier sorti (risque à 2 %), voix et ligne de tchat une fois chacun, générateur ouvert à deux (12 cellules avant et après),
       ancre privée, fille amarrée emportée par la mère, départ et rappel de la fille, vol d'un seul joueur suspendu puis rendu.
     - Corrigé, reconnexion à bord après un changement de monde : Sable garde un point de connexion périmé et le joueur revenait dans le vide.
       `navigation/warp/LoginPoints` efface celui du monde quitté.
     - Corrigé, annonces coupées aux bords de l'écran : `client/RiftBanner` (paquet `BannerPayload`) remplace le sous-titre de Minecraft.
     - Corrigé, passagers d'un vaisseau fille amarré jamais prévenus (compte à rebours, vortex, réussite) : `Passage.aboard` compte aussi les
       vaisseaux emportés (`ShipGroup.carried`).
     - Debout sur un vaisseau fille emporté, on meurt aussi (accord de Luc), avec « Asseyez-vous » et l'alarme avant ; mêmes épargnes, émetteur T3 de
       celui qui saute. `RiftPassengers.isAboard` dit qui est à bord : siège, vaisseau suivi par Sable, sinon bloc aux pieds (échelle), bloc sous
       le corps, flanc touché. Au sol contre la coque ou sur un vaisseau qui reste, on n'est ni tué, ni emporté (`SableShipWarpService.leftBehind`),
       ni compté dans l'équipage du naufrage. Vérifié : debout, assis, T3, quai, même monde et Nether, naufrage, vaisseau seul, Airshark (1 126
       places sur 1 128 sans l'aide de Sable, bords et ailes), « faille perdue » et « faille refermée » sur la fille.
     - Hors du mod : rester immobile sur l'échelle d'un vaisseau en vol fait expulser le joueur (« Flying is not enabled ») si le serveur
       interdit le vol ; Minecraft ne voit pas l'échelle de Sable.
     - Corrigé, état du générateur qui dépassait de sa fenêtre (`CreateStyle.fitted`).
     - Hors du mod : à bord d'un vaisseau en vol, Jade montre parfois un autre bloc que celui visé ; le client plante parfois au démarrage
       (« Trying to access unbound value », NeoForge), le relancer suffit.
     - Piège de test : deux joueurs au même endroit se gênent pour cliquer ; la voix fige 38 s ; une réponse RCON trop longue décale les suivantes.
   - **Personne ne vole dans The Rift (23 décembre 2026, demande de Luc)** ; pas encore vu par Luc. Réuni avec le temple (protocole réseau 17) :
     - Joueurs, `dimension/rift/NoFlight` : élytres refusées chez le client et au serveur par le premier mixin du mod
       (`fr.luc.therift.mixin.PlayerGlideMixin`, `therift.mixins.json` ; NeoForge n'a pas d'événement au départ du vol plané), en Créatif aussi ;
       vol donné par un mod en survie coupé (attribut `CREATIVE_FLIGHT` multiplié par zéro, `mayfly` retiré, noté dans `flight_lent` et rendu
       à la sortie). Le droit `voice_hold` de la voix, le Créatif, le Spectateur et la raie ne sont pas touchés.
     - Jetpacks qui poussent le joueur sans droit de vol : pas de blocage générique, tag d'objets `therift:no_flight` (armure retirée et remise
       dans l'inventaire, clic droit refusé ; pas les emplacements Curios). Engins : tag d'entités `therift:grounded_mounts`. Les entrées
       (Create Jetpack, Mekanism, Immersive Aircraft) sont facultatives et n'ont pas été essayées avec ces mods.
     - Vaisseaux, `navigation/wreck/GroundedShips` : portance et poussée coupées à chaque pas de physique (`ForgeSablePrePhysicsTickEvent`), sans
       clouer. Hélices et ballons : groupes `PROPULSION` et `BALLOON_LIFT` vidés avant application. Voiles et lévitite, déjà appliquées : le
       suivi des forces de Sable (`enableIndividualQueuedForcesTracking`) donne leur détail, on applique l'opposé. Exceptions : descente du
       naufrage, vaisseau libéré (`therift_free` dans `user_data`, posé par `release`, effacé hors de The Rift ou au clouage).
     - Messages : une ligne de tchat par joueur à sa première entrée (attachement `no_flight_told`), après le vortex et la voix
       (`RiftVoice.quiet`). Barre d'action à chaque essai bloqué ; le double saut est vu chez le client (`client/NoFlightClient`, d'après les
       modificateurs synchronisés de `CREATIVE_FLIGHT`). À bord d'un vaisseau : 3 s après s'être assis (Minecraft écrit d'abord au même endroit), à l'assemblage avec de la lévitite, à la
       mise en marche d'une hélice ou d'un ballon, 10 s au moins entre deux ; sur une épave, « Vaisseau naufragé, cloué au sol ».
     - Config : `noFlight.players`, `noFlight.mounts` (dimension), `theRift.groundShips` (navigation).
     - Mesuré : hélice à 256 tr/min 19 blocs/s vers le haut dans l'Overworld, chute dans The Rift ; ballon pareil ; lévitite : descente droite à
       0,65 bloc/s (sa friction reste), sans avancer malgré une hélice ; redémarrage ; naufrage assis complet. Client : élytre et fusée, arrivée en
       planant, attribut et `mayfly` retirés puis rendus, voix en l'air, raie.
     - Pas testé : véhicules à roues d'Offroad, voiles symétriques, recul du canon à patates (poussée directe, non coupée), vrais mods de
       jetpack, d'anneau de vol ou d'engins. Limite : un anneau retiré dans The Rift rend quand même le vol à la sortie si son mod ne le reprend pas.
   - **Partie 4, machines**, package `dimension/machine`, branché par `MachineContent` :
     - Énergie en **mUC** entiers (1 UC = 1 000). `EnergyNode` : contrat d'une entité de bloc reliée ; `RiftNetworks` : réseaux de
       conduits gardés en mémoire par monde, refaits seulement quand un conduit, un point ou un tronçon voisin change
       (`RiftNetworks.changed`, à appeler dans `onLoad` et au retrait d'un nouveau point). Ne lit que les tronçons chargés. À chaque
       tick : sources puis batteries vers les machines, à parts égales, puis surplus vers les batteries, dans la limite du
       conduit le plus faible. Deux machines collées sans conduit n'échangent rien.
     - `MachineBlockEntity` (base : objets, énergie, état, écran, entonnoirs : entrées partout sauf dessous, sorties dessous),
       `CondenserBlockEntity` (flux ambiant, combustion, réparation), `BatteryBlockEntity` (la réserve est la charge des
       cellules ; sortie automatique des pleines seulement), `ProcessorBlockEntity` (broyeur, presse, mélangeur, atelier : énergie
       payée au fil du travail, ingrédients pris à la fin d'un coup avec les sorties), `DrillBlockEntity`. `MachineKind` : nombre et
       place des emplacements ; menu et écran communs `MachineMenu` / `client/MachineScreen`.
     - Recettes `therift:crushing|pressing|mixing|workshop` (`MachineRecipe` : `ingredients` avec `count`, `fluid`, `results` avec
       `chance`, `fluid_result`, `energy` en UC, `duration` en ticks), dans `recipe/machine/<type>` (à part :
       `recipe/crushing/raw_rift` et `recipe/mixing/rift_core` existent déjà pour Create). `MachineRecipes.EXTRA` :
       recettes traduites d'un autre mod. Pas de recette de cellule à nous : l'atelier lit celles de Create.
     - Package `fr.luc.therift.create` (`RiftCreate`, appelé **avant** `RiftDimension.register`) : convertisseurs
       (`MachineContent.converters` remplace les blocs inertes) et `CreateRecipes` (concassage, mouture, pressage, mélange,
       fabrication mécanique jusqu'à 12 objets ; depuis le 23 décembre 2026, compactage et assemblage séquencé, voir plus bas).
     - Plans : ingrédient `neoforge:components` dans la recette, rendu par `BlueprintItem`. Coffres : `warehouse` (condensateur,
       batterie), `warehouse_parts` (conduits), `chests/ruin` (presse, foreuse, une chance sur deux). Broyeur, mélangeur et atelier :
       `/give` ou créatif jusqu'aux boss (6f). Convertisseurs : sans plan.
     - Repère `therift:condenser` de l'île remplacé à la pose par le condensateur en panne (`CrashIsland.replacement`) ; une île
       déjà générée ne l'a pas.
     - Config `machines` de `therift-dimension-server.toml`. Debug : `/rift networks`. JEI et Jade : `dimension/compat`.
     - Vérifié : voir les tests du rapport d'étape (conservation de l'énergie, redémarrage, tronçon déchargé, entonnoirs, foreuse,
       protection du spawn, rendement 0,5625 de la double conversion, 500 conduits et 50 machines en 0,03 ms par tick, écrans et
       animations vus au client). Pas vérifié : sons à l'oreille, mods de zones protégées, plusieurs joueurs.
     - **Vérification 6c et 6d (23 décembre 2026, demande de Luc)**, étapes closes par Luc le même jour :
       - Survie dans The Rift, avant : ni perle de l'Ender, ni lave, ni pierre taillée de Minecraft, donc aucun noyau, piston ni quartz, et
         batterie, presse, broyeur, atelier, convertisseurs et balise de retour impossibles, même après les boss. Maintenant, un cristal et un noyau à
         coup sûr dans chacun des deux coffres `warehouse` ; noyau au mélangeur (`mixing/rift_core_from_crystals` : 4 poussières, 1 cristal, 2 braises) ;
         broyeur : andésite (30 %) des trois pierres concassées, quartz du sable (25 %) et du grès de cristal ; tag `therift:cobblestones`, pierres
         concassées dans `stone_crafting_materials` et `stone_tool_materials`, recette `piston_from_rift_cobblestone`. Tout est dans
         `tools/make_machines.py`. Une île déjà générée garde ses anciens coffres. Recette de `rift_glider` : voir la fin de la 6e.
       - Presse : recettes de compactage de Create sans fluide à un seul ingrédient, puis 4 ou 9 objets identiques (`packing`), sauf objets qui ont une
         recette de pressage (un lingot donne une plaque, jamais un bloc). Atelier : assemblage séquencé sans fluide, ingrédients de tous les tours à la
         fois, résultat principal avec sa chance, rebuts perdus.
       - Corrigé à l'assemblage d'un vaisseau : objets en attente de la foreuse et pièces déjà posées dans le condensateur en panne doublés
         (`clearContent`). **Piège** : `CompoundTag.putIntArray` garde le tableau lui-même ; passer un `clone()`, sinon `clearContent` vide aussi la copie.
       - Vérifié : serveur (conservation, débits, partage, coupure, entonnoirs, foreuse, redémarrage, tronçon déchargé, convertisseurs 0,5625, machines
         en marche à bord d'un vaisseau) ; client (écrans, Jade, JEI, réparation en survie dans la colonie, écran ouvert à bord). Pas vérifié : sons,
         mods de zones protégées, plusieurs joueurs, partie de survie complète (progression calculée à partir des recettes et des coffres).
       - Piège de test : une machine posée par `/setblock` avec du NBT sans `items` ignore aussi `energy` et la cuve.
     - Écrans des machines au style Create (23 décembre 2026, Luc n'aimait pas l'ancien violet et a choisi la maquette B) : `MachineScreen`
       176 x 190, bandeau laiton, panneau gris, pied clair, jauge en tube, flèche jaune, état en bas du panneau. Palette recopiée de `CreateStyle`
       (la dimension n'importe pas la navigation). Emplacements dans `MachineKind`. Aperçu dessiné par le vrai code de l'écran, sans lancer Minecraft :
       `C:\Users\garra\work\rift-standalone-outils\ecrans` (`run.sh`), image `docs/captures/ecrans_machines_style_create.png`. Pas encore vu en jeu.
     - Piège de test : deux serveurs complets en même temps depuis le même dossier plantent (bibliothèque native de Sable verrouillée).
   - **Partie 5a, créatures paisibles**, package `dimension/entity`, registre `RiftCreatures` (types, attributs,
     apparition, œufs, nourriture, selle). Modèles, textures, butin, recettes, tags, textes : `tools/make_creatures.py` (lit
     `blockbench/creatures`, écrit `client/CreatureMeshes`) ; animations par code dans `client/CreatureAnimations`. Vitrine de dev gardée.
     - `GroundCreature` (garde-fou du bord) : `rift_gleaner` (reproduction `shard_wheat`), `crystal_turtle` (cisailles : 1-3 éclats,
       repousse 6 000 ticks ; `shadow_root`). `SkyCreature` (volants, sans gravité, attachés à un point) : `rift_firefly`,
       `prism_moth`, `isle_glider`, `sky_whale` (une par zone de 512 blocs, notée dans `RiftWorldData.whales`, traverse tout).
       `cloud_bird` (pond `cloud_egg`, graines `shard_wheat_seeds`), `rift_fish` (seau, pêche par `loot/RiftFishing`).
     - `rift_ray` : une baie sur trois l'apprivoise ; selle ; vol au regard (~7,6 blocs/s), 90 s d'endurance, jauge à la place de
       l'expérience ; épuisée, elle se pose seule sur l'île la plus proche, sinon plane ; ne passe jamais sous Y 24 ; on ne descend pas
       au-dessus du vide. Mouvement calculé chez le client du cavalier.
     - Pièges : `isNoGravity()` doit rester vrai pour une monture volante, sinon un serveur sans `allow-flight` expulse le cavalier ;
       l'eau de faille a son propre `FluidType`, donc `isInWater` / `isEyeInFluid` sont redéfinis dans `RiftFish`.
     - Apparition : table `SPAWNS` de `tools/make_rift_world.py`. Les animaux viennent surtout à la génération et se renouvellent très
       lentement, comme dans Minecraft ; une région déjà explorée n'en reçoit presque pas.
     - Icônes 16 px refaites le 23 décembre 2026 (viandes, poissons, œuf, seau, selle ; `ICONS` de `tools/make_creatures.py`), validées par Luc le 24 décembre 2026 ;
       cris : voir les sons.
   - **Partie 5b, créatures hostiles**, même package, base `RiftMonster` (volantes : `FloatingMonster`, ligne droite
     vers un point, sans recherche de chemin). Forêt : `petrified_sentinel`, `crystal_bramble` (enfouie, 1 s d'avertissement, 2 s
     d'immobilisation appliquées par le client du joueur tenu, comme une toile), `bark_larva` ; cristaux : `shard_swarm`,
     `prismatic_strider` (escalade), `crystal_shooter` (ligne de visée figée 10 ticks avant le tir, projectile `CrystalSpike`) ;
     abîme : `abyss_prowler` (transparent de loin, bond), `void_jelly` (lévitation 1,5 s + chute lente, jamais au-dessus du vide),
     `torn_shade` (sauts de 14 blocs au plus, toujours sur un bloc plein).
     - Apparition (`RiftMonster.canAppear`) : biomes de donjon seulement, jamais sur l'île de crash ; il fait toujours jour, donc une
       rareté propre et un plafond local à 64 blocs (`monsters.maxNearby`, 12 en phase sombre, 6 sinon). Fréquence sombre / claire mesurée : 1,8 à 2,2.
     - Config `monsters` : `healthFactor`, `damageFactor`, `maxNearby` ; appliquée quand la créature entre dans le monde.
     - 100 créatures en combat : 5,0 ms par tick au lieu de 1,6.
   - **Réglages des créatures (22 décembre 2026, retours en jeu de Luc)** :
     - Île de crash : seulement ce qui vole (`rift_ray`, `cloud_bird`, `rift_firefly`, `prism_moth`, `isle_glider`, baleine). `HERDS`
       de `tools/make_rift_world.py` : part des tronçons qui reçoivent des animaux à la génération.
     - Nombre : groupes réduits ; plafond par espèce (`RiftCreatures.roomFor`, à 64 blocs du point d'apparition ; `roomInSky` pour les
       volantes, à 128 blocs du joueur ; apparitions au fil du temps seulement, jamais à la génération) ; plafond des hostiles compté à 64 blocs au lieu de 48, plus trois fois ce nombre au total à 128 blocs du joueur
       (`monsters.maxNearby` garde ses valeurs), rareté 20 au lieu de 12.
     - Recul au coup : résistance de la sentinelle 1 -> 0,4 (elle ne reculait pas du tout), tortue 0,4, baleine 0,85 ; les volantes ne
       pilotent plus pendant 8 ticks après un coup (`Flight.thrownBack`), sinon leur vol effaçait l'élan. La ronce, enracinée, ne recule pas (choix de Luc).
   - **Ruines propres à chaque biome (22 décembre 2026, demande de Luc)** : `world/BiomeRuinFeature` (élément `therift:biome_ruin`,
     configuration `type` + table `loot` facultative), 18 types : îles (`airship_wreck`, `camp`, `standing_stones`), récifs
     (`aqueduct` qui déverse de l'eau de faille, `terrace_shrine`, `buried_statue`), forêt (`watchtower`, `ossuary`, `fallen_avenue`,
     `graves`), cristaux (`obelisk`, `observatory`, `buried_stair` seulement dans les dunes, `geode_altar`), abîme (`broken_bridge` au
     bord du vide, `oozing_altar`, `cages`, `palisade`). Emprise contrôlée (sol partout, pente bornée), fondations jusqu'au sol, rien
     posé si le sol est à plus de 8 blocs. Raretés (`BIOME_RUINS` de `make_rift_world.py`) réglées sur des zones de 512 x 512 (graine
     2026 : 8 à 30 ruines du biome par zone) ; ruines communes (`RuinFeature`) passées à une sur 30 tronçons. Butin par biome
     `loot_table/chests/rift_ruins/<biome>` (suit la courbe des minerais, une chance sur quatre de tirer aussi `chests/ruin`).
     Debug : propriété système `therift.logRuins` (une ligne de journal par ruine). Pas encore vu en jeu.
     **Ruines devenues des structures** (le même soir, demande de Luc : `/locate structure`) : `world/RuinStructure` (type
     `therift:ruin`, pièce `therift:ruin` sauvegardée avec type, butin, matériaux, origine, graine ; `postProcess` appelle
     `BiomeRuinFeature.build` / `RuinFeature.build` une fois, quand le tronçon de départ est décoré, en essayant 9 points à
     4 blocs au plus puis une pente plus forte). 23 structures `worldgen/structure/ruin_<biome>_<type>` (biomes `isles`,
     `reefs`, `forest`, `crystal`, `abyss` ; `common` = ruine commune aux matériaux du biome), un `structure_set`
     `ruins_<biome>` par biome (un seul tirage par case : pas de ruines superposées ; espacement `RUIN_SET_SPACING`, poids
     dans `BIOME_RUINS` / `COMMON_RUIN_WEIGHT`), tags `#therift:ruins` et `#therift:ruins/<biome>`. Plus aucun élément de
     ruine dans les biomes (les classes d'élément restent enregistrées). `findGenerationPoint` teste d'abord le biome
     (pas cher), puis la colonne de terrain (vide, eau) et 8 hauteurs autour : sans ce tri la génération était 7 fois plus lente.
     Vérifié au serveur (graine 2026) : `/locate` répond pour les 23, ruine bien posée au point donné (4 blocs au plus),
     rien ne flotte, environ 5 % de points de structure où rien n'a pu se poser.
   - **Arches de pierre variées (27 décembre 2026, demande de Luc, maquettes validées par lui ; vérifié au serveur et sur dessin, pas vu en jeu, zones
     jamais explorées seulement)** : `StoneArchFeature` a neuf formes (`Shape` : ronde, pont, double, œil, trompe, brisée, enfilade, trépied, cascade) et cinq
     matières (`Style` : îles, récifs, forêt, cristaux, abîme ; avant : îles et récifs seulement). Cascade : îles et récifs seulement. Taille et orientation au
     hasard. Réglage `ARCHES` de `make_rift_world.py` : part des tronçons candidats, de deux voisins un seul est gardé, donc deux arches ne se touchent
     presque jamais. Mesuré : 133 arches sur cinq zones de 384 x 384 (162 emplacements avec l'ancienne règle), voisine à 41 blocs (médiane), 23 au moins ;
     12 cascades sur 12 coulent dans leur bassin sans fuite. **Piège** : un canal d'eau tracé en biais ne coule pas, il faut des cases qui se touchent par
     un côté. Outils : `C:\Users\garra\work\rift-arches` (`lance.sh`, `cartes.sh`, `ext.py`, `vue.js`, `eau2.py`), images `docs/captures/arches_*.png`.
   - **Dunes de cendre de la forêt pétrifiée (27 décembre 2026, demande de Luc, validé par lui sur images ; vérifié au serveur et sur dessin, pas vu en jeu, zones jamais explorées
     seulement)** : `GiantTerrain.ashDunes` ondule le sol (crêtes tous les 42 blocs environ, face au vent `WIND_X` / `WIND_Z`), `world/AshDunesFeature` (élément
     `therift:ash_dunes`, en dernier) adoucit les marches avec les 8 épaisseurs de `rift_ash_layer` et entasse la cendre contre troncs, rochers et ruines, plus
     loin derrière eux. Pas de dunes autour de l'arbre du donjon : le donjon lit `GiantTerrain.calmForest`, le relief sans dunes ; `DungeonSite.covers` = case
     du plan. Minecraft refuse les apparitions sur plus d'une couche : les hostiles et paisibles au sol passent par `entity/AshGround`. Mesuré : génération
     17 à 20 s contre 19 avant pour la même zone, pas de raccord visible entre tronçons, une seule couche en l'air sur 70 000, `rebuild` sans falaise vue.
     Outils : `C:\Users\garra\work\rift-cendres` (`controle.js`, `zone.sh`), images `docs/captures/dunes_cendre_*.png`.
   - **Récifs, ancien fond marin (27 décembre 2026, troisième version acceptée par Luc sur images ; vérifié au serveur et sur dessin, pas vu en jeu, îles
     jamais explorées seulement)** : le boss final arrache des bouts de mondes, les récifs étaient un fond marin.
     - `world/ReefTerrain` : tout le relief est une fonction de (x, z) et de la graine. Une grande mer garantie, 0 à 7 autres, toutes tirées au hasard par île
       (`make`), lits à sec, un ruisseau vers le vide sur une partie des îles. `t` : 1 au milieu d'une mer, 0 au rivage. Deux mers de niveaux différents restent
       séparées ; 40 îles contrôlées, aucun rebord plus bas que l'eau. Place du futur temple gardée libre (`DUNGEON`).
     - `world/ReefSea` pose l'eau juste après les grottes (`mixin/CarversMixin`) : plus tard, elle coupait les arches et plantes des tronçons voisins.
       L'eau est immobile : 1,4 ms par tick sur toute l'île, génération pas plus lente qu'avant.
     - `ReefDecorFeature` (coraux géants, mares, algues, bosquets), `ReefRuinStructure` (navire, baleine, port), `content/ReefContent`, ressources par
       `tools/make_reefs.py`. Sable au bord des mers, mousse dorée ailleurs (choix de Luc).
     - Densité réglée par Luc : 174 arches par île = trop chargé, 32 = trop vide, environ 80 retenues. Aucune arche sur une baleine (`nearWhale`).
     - Sept créatures (`entity/ReefCreatures`, `client/ReefClient`) remplacent les anciennes dans ce biome, sauf la raie et la baleine des nues :
       `tide_grazer`, `air_minnow`, `coralback_turtle` (va de mer en mer), `mist_seahorse`, `lantern_jelly`, `rift_moray` (mord à moins de 2 blocs), `reef_angelfish`
       (3 robes, seau, pêche). Modèles et `ReefModels` par `tools/make_reef_creatures.py`. Sons provisoires (cris d'autres créatures) ; la méduse n'éclaire pas
       vraiment l'eau. Pas vérifié : seau et pêche par un joueur, reproduction, rendu en jeu ; une tortue peut rester coincée contre un relief.
     - Arbres et lumière (même jour, retours de Luc en jeu ; vérifié sur dessin, pas vu en jeu) : bosquets remis à la densité de la première version
       (`ReefTerrain`, 1 538 pieds de tronc contre 1 005 et 1 360 à la première version). `client/ReefLight` : ciel, brouillard et ombres plus clairs dans
       ce biome seulement, en phase calme et sans tempête, fondu de 2 s ; marche aussi dans les îles déjà générées. Tortue corail : poids 4.
     - Arbres tombés (même jour, demande de Luc ; vérifié au serveur et sur dessin, pas vu en jeu) : `ReefDecorFeature.fallen`, `ReefTerrain.fallenTree`, bois des
       arbres debout ; cassé au-dessus de sa souche, déraciné, ou vieux tronc moussu de 2 x 2. 104 sur l'île de contrôle, dans les mêmes bosquets.
     - Eau (même jour, demande de Luc, couleurs « améthyste » choisies par lui ; compile, vu en jeu par Luc : dessous « pas mal », surface refaite ensuite, pas encore revue ; effet sur les images par seconde
       pas mesuré), récifs seulement, îles déjà générées comprises. `client/ReefWater` : surface par `renderFluid` (dessin de 8 x 8 blocs, traits jamais interrompus après une capture de Luc, couleur et transparence selon
       la profondeur, écume au bord) ; l'eau qui coule garde le dessin de Minecraft, teinté. `client/ReefUnderwater` : vue à 62 blocs (24 avant), fond éclairci, reflets, rayons,
       poussières ; presque éteints en phase sombre. Textures : `tools/make_reef_water.py` (numpy et PIL), après `make_terrain.py`.
       **Pièges** : `renderFluid` tourne hors du fil principal ; à l'étape `AFTER_CUTOUT_BLOCKS`, prendre `getModelViewMatrix()`, la `PoseStack` est vide.
     - Outils de test : `C:\Users\garra\work\rift-recifs` (`ETAT.md`, `lancef.sh`, `generef.sh`, `fusion.py`).
   - **Temple de l'île de départ et forge du village (27 décembre 2026, demande de Luc, extérieur validé par lui sur images ; vérifié au serveur sans client, monde neuf
     et monde déjà exploré, pas vu en jeu ; protocole réseau 16, donc même jar pour tous)** : planeur et grappin ne se fabriquent plus qu'à la forge de braise de l'atelier
     (recettes de l'établi et de la machine atelier retirées), rallumée par le cœur de braise. **Aucun trait de la façade ne change sans Luc** (depuis le 31 décembre 2026 : le Temple de l'Âtre, voir plus bas, à la place du visage du géant).
     - Package `dimension/temple` : `Temple` (énigmes, feux, salles, socle, sommet, forge), `TempleData` (état : événement -> heure ; un seul temple par monde),
       `TempleLayout` (lit `data/therift/temple/layout.json` et les masques `*.bits.gz`), `TemplePipes`, `TempleScene` (deux cinématiques), `EmberForgeMenu`.
       Blocs `content/TempleContent` ; créature `entity/StoneWatcher` (durées des gestes en tête de classe), modèle `stone_watcher` par `make_guardian.py`.
     - Le temple fait partie des tuiles de l'île : `tools/temple/*.js`, appelés par `make_island.js` ; blocs et textes par `tools/make_temple.js`. Le masque
       `changed.bits.gz` sert à `/rift temple build` : il ne remplace que les cases qui diffèrent de l'ancienne île. Toute retouche des tuiles : relancer `make_island.js`.
     - Murs incassables et grappin éteint jusqu'à la forge rallumée (`Temple.isInside`, `isProtected`, branchés dans `DungeonRules`). Blocs posés par un joueur cassables.
     - Commandes `/rift temple status|visit|check|build|reset` : niveau 4 et `debug.testCommands = true`, `build` compris (à lancer une fois par monde déjà exploré).
     - **Pièges** : la forge se pose tout à la fin du village (`k.poseForge`), sinon le tirage au hasard change toutes les maisons ; ne jamais poser un bloc dans un tronçon
       non chargé (`ready`), le serveur se fige.
     - Mesuré : 2 à 4 ms par tick, `build` 23 s. Un tick à 49 ms juste après un long trajet vient du déchargement des tronçons de Minecraft, qui n'utilise que le temps libre.
     - Provisoire : sons du veilleur et de la forge (sons existants). Pas vu : rendu, écran de la forge, cinématiques, difficulté, saut sur les nuages par un vrai joueur.
       Le village est hors de vue dans la scène du sommet. Outils de test : `C:\Users\garra\work\rift-temple` (`lancef.sh`, `a*.py`, `bot/`).
     - **V2 (même jour, retours de Luc après sa visite ; salles validées par lui sur images, vérifié au serveur avec de faux joueurs, pas vu en jeu ; protocole 18)**, remplace ce qui la contredit
       ci-dessus :
       - Plus de statues au parvis ni de dents. Chemin : du nez du dirigeable au temple par le nord, à mi-distance du bord et de l'aire de crash ; `voie.js` ne touche à
         aucune colonne bâtie (l'ancien tracé éventrait le nez). Intérieur redessiné sur une grille de huit blocs, avec 22 blocs `temple_*` (`tools/make_temple_blocks.js`,
         textures `blockbench/temple`) ; `habille()` d'`interieur.js` choisit le bloc selon sa place. **Laiton sculpté : toujours seul, jamais en ligne ni en plaque** (Luc).
       - **Aucune énigme déjà vue dans un donjon** (règle de Luc ; montrer les signes des boss, oui). Les tuyaux (`TemplePipes`) sont remplacés par `TempleFlame` : porter une
         braise de brasero en brasero (8 s, courir l'use trois fois plus vite), deux courants d'air l'éteignent. Flamme en main : `client/CarriedEmber`, `EmberPayload`.
       - Salle du cœur dans une lanterne de verre sous l'île, visible d'en bas, incassable pour toujours (`TempleLayout.Shell`) : on n'y entre jamais du dehors.
       - `/rift temple build` met aussi à jour l'ancien temple (`update.bin.gz`, écrit par `tools/temple_update.js` à partir des anciennes tuiles : ne remplace qu'un bloc connu d'une
         ancienne version, 35 s). Une énigme finie le reste : `/rift temple reset` pour rejouer. Aucune micro-île au-dessus du temple (`MicroIslandFeature`).
       - **À relancer après toute retouche**, dans `C:\Users\garra\work\rift-temple` : `suite.sh` (dont `intact.js` : zéro bloc du village changé), `flot.js` (eau qui s'échappe),
         `routem.js`, `marche.js`, `lumn.js` ; puis `make_island.js` et `temple_update.js` (anciennes tuiles : `v2_tuiles`, `v1_tuiles`, `avant_tuiles`). Tests : `c1.py`, `b8.py`, `b9.py`.
     - **Retours sur la V2 (même jour, premier lot ; vérifié au serveur, pas vu en jeu)** : route pavée de l'aire de crash au nez du dirigeable (`route` de `voie.js`, sans braseros ;
       le chemin du temple reste à part). `index.js` finit par `menage` : ni feuillage sans tronc, ni souche, ni bout de terrain en l'air ; `amincir` retire les colonnes minces du cirque.
       Les courants d'air emportent le joueur au bout du couloir (`TempleFlame.PUSH`, paquet de vitesse à chaque tick), sans dégâts. Marches finales sur deux blocs d'épaisseur.
       Contrôle : `ctl.sh`, dont `flotte.js` (morceaux détachés).
     - **Second lot (même jour, demandes de Luc ; vérifié au serveur avec de faux joueurs, images du trajet de la caméra contrôlées, pas vu en jeu ; protocole inchangé, monde déjà
       exploré : `/rift temple build` à relancer)** :
       - `TempleDoor` : porte de 11 x 17 dans la bouche (événement `entree`), qui s'ouvre quand un joueur est devant, 7 s. La bouche est creusée dans la roche, jamais à moins de quatre blocs
         de la peau du visage. Scènes `ENTRANCE` et `CLIMB` (`TempleScene`), une fois par joueur ; ensuite, la montée est courte. `TempleClimb` : arrivé au pied par le passage, le joueur est
         déplacé un tour sous le sommet quand l'écran est noir ; redescendre à pied ne le renvoie pas en haut. Au changement de lieu d'une scène, `SceneCamera` arrête le temps tant que le décor n'est pas
         dessiné (2 s au plus) : le sommet reste visible près de 3 s même sur un PC lent. Pas pour les scènes de `Cinematic.TIMED`.
       - `TempleTrials` : une vasque ne prend qu'une fois son aile finie. Nuages : trois feux perchés. Flamme : les cinq relais brûlent ensemble (55 s chacun). Veilleurs : trois sceaux au sol que
         seul leur coup de marteau rallume (ils reviennent tant qu'il en manque). Souffle : trois braises à ouvrir au clic, que le grand masque enflamme. Vasque touchée trop tôt : ce qui manque luit.
       - `TempleDoor.missing` (clef de voûte pas en laiton sculpté) : île pas encore mise à jour, les ailes gardent les anciennes règles. Tests : `l3.py` à `l8.py`. `temple_update.js` lit
         quatre anciennes versions au plus (`v3_tuiles` = premier lot) : pour une cinquième, changer la clé de `TempleCommands.read`.
     - **Coupes droites (28 décembre 2026, captures de Luc, résultat validé par lui sur images ; pas vu en jeu)** : `tools/temple/rive.js` refait les deux rives du bassin (eau en courbe, berge en gradins, éboulis,
       falaise des cascades en retrait) et le talus derrière la tête, sans toucher au visage. Entre les deux salles des veilleurs,
       le mur ne fait plus qu'un bloc, juste sur la ligne de la grille (x = 248), et seul le portail avance : les niches restent entières. Un mur posé ailleurs que sur une ligne coupe une
       travée ; une niche rétrécie avec un pilastre d'angle a été refusée par Luc. Contrôle : `droites.js` (coupes d'au moins 7 cases alignées), à relancer après toute retouche du terrain. Reste voulu : le creux du sommet.
     - **Salles plus claires (28 décembre 2026, retours de Luc après son essai, coupole acceptée par lui avant de coder ; vérifié au serveur et vu avec un vrai client dans le cloud, pas encore par Luc ; protocole inchangé ; monde
       déjà exploré : `/rift temple build` à relancer)**, remplace ce qui la contredit ci-dessus :
       - `TempleGuide` : étincelles qui montent sur chaque objectif du moment ; `plan.temoins` : une braise au sol par feu gagné, devant la vasque. Toujours aucun texte. Nouvel objectif = l'ajouter à `goals`.
       - `TempleGates` : portes ornées à deux vantaux qui coulissent dans les murs (`vantaux` d'`interieur.js`), à la place des grilles ; celle de la descente a une braise par vasque.
       - Coupole : prendre le cœur fait tomber les deux ponts (`ponts`), deux nuages (`marches`) relient le balcon du nord à l'île le temps du combat ; après la victoire, on plonge dans les nuages. Ponts rendus après 30 s
         sans personne dans la lanterne.
       - Veilleurs, seconde salle : le premier va frapper un sceau (`StoneWatcher.demonstrate`) ; les trois sceaux allumés, les autres s'écroulent.
       - `temple_torch` (`TorchItem`) : ce qui reste de la flamme, sur 100, est dans `custom_model_data` (dessin et barre) ; prêté, il disparaît hors du temple ou jeté. Particules `temple_*`, grand feu `client/SummitFire`.
         Dessins validés par Luc, source `blockbench/temple/{flambeau,souffle,sommet}/*.bbmodel`, copiés par `make_temple.js`.
       - Tout saut des salles se fait en Survie sans équipement : une marche d'un bloc, deux de vide au plus. `temple_update.js` lit cinq anciennes versions (huit au plus) ; la dernière est `v4_tuiles` (commit 7743175). Tests : `m1.py`, `m2.py`, `m3.py`.
     - **Deuxième essai de Luc (28 décembre 2026, dix captures ; vérifié au serveur avec de faux joueurs, pas vu en jeu ; protocole 20 ; monde déjà exploré : `/rift temple build` à relancer)**,
       remplace ce qui la contredit ci-dessus :
       - Flambeau : il se prend **éteint** sur un support (`temple_torch_stand`, `plan.flambeaux`, un par aile au moins, regarni après 8 s), s'allume au clic droit à un feu qui brûle, et allume au clic
         droit braseros, relais, braises et vasques ; plus rien ne s'allume en s'approchant ni sans flambeau. `TempleFlame.EMBERS` est la seule vérité : un flambeau dessiné allumé sans être dans la
         table s'éteint (`TorchItem.inventoryTick`), c'était la cause du flambeau impossible à rallumer. Il tient 45 s dans la salle des nuages (`CLOUDS`), qui a son propre feu (`sourceNuages`).
       - `PUZZLE_SOLVED` seulement à la vasque du fond ; les feux du chemin finis ne donnent qu'une note.
       - Salle des nuages plus creuse : on tombe de 18 blocs, on ne rejoint aucune tour sans rebondir ; un plongeoir pour la tour du nord. Le pont du retour est en demi-dalles et vraies marches.
         `RiftCloudBlock` : on se pose sans rebondir après un pas ou un petit saut (`SETTLE`), rebond complet dès une chute de 5 blocs environ. Vaut pour tous les nuages du jeu.
       - Zone rouge du souffle : elle part de la gueule du masque et gagne la salle. **À reprendre : une zone part de l'endroit d'où vient le danger.**
       - Salle du bas : cinq veilleurs, deux debout seul (un de plus par joueur, quatre au plus), un autre se lève à chaque chute ; souffle plus fréquent. Les coups des veilleurs repoussent
         (`StoneWatcher.push`), vers le bord sur l'île du cœur.
       - Coupole : escalier de demi-dalles accroché au mur, du filet à la corniche puis au balcon du nord (plus de nuages en marches). Le cristal ne revient sur le socle que si plus personne n'a le cœur.
         Le cœur brille (enchanté) une fois le sommet rallumé, au clic lui aussi (avant, en s'approchant).
       - Scènes : porte, foyer (`HEARTH`, nouvelle : le grand foyer de la nef prend avec une vraie grande flamme, `SummitFire.HEARTH`, puis la descente s'ouvre), sommet et forge se jouent à chaque fois que
         la chose arrive, déjà vues ou non ; la montée est entière tant que le sommet est froid. Après le sommet, la caméra montre le village puis la forge froide : scènes **enchaînées**
         (`ScenePayload.followed`, `Cinematic.play(joueurs, id, première, suites)`), l'écran reste noir entre deux. `/rift temple reset` oublie les scènes du temple pour les joueurs connectés.
       - Vu au vrai client dans le cloud, puis corrigé : dernier bloc de l'escalier de la coupole, flamme d'un brasero cliquable (`BrazierBlock.FLAME`), veilleur resté dans l'escalier qui revient à son socle
         (`StoneWatcher.comesBack`), phase sombre et tempête adoucies pendant une cinématique (`RiftSky.IN_SCENE`, `RiftStormClient.IN_SCENE`). `dome.js` refuse maintenant un trou d'un bloc.
       - Tests : `rift-temple/lot2/n1.py`, `n2.py` ; `saut.js` (joueur simulé dans les blocs, sauts et rebonds) et `dome.js` (escaliers sans saut). `temple_update.js` lit maintenant six anciennes versions ;
         la dernière est `v5_tuiles` (36e87fc).
     - **Troisième essai de Luc (28 décembre 2026 au soir ; vérifié au serveur avec de faux joueurs, flammes vues seulement sur dessin, pas vu en jeu ; protocole inchangé ; monde déjà exploré :
       `/rift temple build` à relancer)**, remplace ce qui la contredit ci-dessus :
       - Flambeau : 30 s en marchant (8 avant), 15 s en courant, 75 s dans la salle des nuages (`TempleFlame.LIFE`, `RUNNING`, `CLOUDS`). Un feu qui brûle toujours près du support dans la seconde salle des veilleurs et
         à l'entrée du souffle (`plan.sources`, `feuSource` d'`interieur.js`). Toute aile où l'on porte un flambeau doit avoir les deux : support et feu.
       - Grand feu (nef et sommet) : un vrai volume posé dans le monde, `client/FireVolume`, qui ne tourne plus avec la caméra. Source `blockbench/temple/foyer/hearth_fire.bbmodel` (tranches horizontales). Dessiné à
         `AFTER_LEVEL`, avec la profondeur : l'ancien, dessiné plus tôt et sans profondeur, laissait voir des îles à travers. Vu avec Distant Horizons sur un vrai client.
         Le sommet a son propre feu depuis le même jour (Luc : l'autre rendait mal sur l'autel) : `autel/altar_fire.bbmodel`, cubes d'un huitième de bloc, pied de 3 x 3 blocs comme les braises, rien n'en déborde.
       - Salle du bas : `TempleOrdeal`. Une statue tombée se reforme sur son socle jusqu'au compte (7 veilleurs seul, 3 de plus par joueur, quatre joueurs au plus) ; à la moitié, ils s'embrasent (plus rapides) ; entre deux
         souffles, le feu jaillit sous chaque joueur (cercle rouge, 26 ticks). Points de vie et dégâts des coups inchangés. Combattants simulés en tenue de naufragé : seul, gagné 3 fois sur 3 (33 à 39 s, 1 à 7 points de vie au plus
         bas) ; à deux, 2 fois sur 2.
       - Coupole : seul, les veilleurs viennent par deux, le suivant se lève quand un tombe ; dès deux joueurs, les quatre ensemble (`Temple.together`). Les nuages n'apparaissent que si un joueur tombé est remonté au balcon du
         nord (`Temple.steps`), et disparaissent quand il est revenu sur l'île.
       - Neuf braseros du chemin, au nord de la façade, n'étaient pas dans `plan.voie` et ne s'allumaient jamais : tri d'`index.js` corrigé. Ils s'allument seuls dans un monde où le sommet brûle déjà.
       - Test : `rift-temple/lot4/t1.py` (`build feux bas coupole voie`).
     - **Îlot secret (28 décembre 2026, demande de Luc : « Quelle est cette île ? » ; images validées par lui, vérifié au serveur sur un monde neuf et un vieux monde, pas vu en jeu ;
       protocole inchangé ; monde déjà exploré : `/rift temple build` à relancer)** : `tools/temple/ilot.js`, à l'ouest du temple. Petite tête du géant en ruine tournée vers la montagne, brasier dans la
       bouche, coffre `temple_secret` devant, escalier rompu dont l'autre bout est au bord de la grande île. 13 blocs de vide au moins : grappin ou planeur obligatoires, ne pas les rapprocher.
       Son brasier est dans `plan.voie` : il s'allume avec le sommet.
       - `RiftWorld.crashClearance` contient maintenant l'îlot : le tronçon de son bord nord n'était jamais posé dans un monde neuf. **Piège** : une tuile hors de cette zone n'est pas posée
         (`rift-temple/lot5/trous.js` le contrôle).
       - `TempleCommands.wild` retire les arbres et herbes sauvages de l'îlot avant la mise à jour. `update.bin.gz` contient neuf anciennes versions ; plus de limite à huit (clé en texte, 255 au plus).
       - Contrôle bloc par bloc : `rift-temple/lot5/i1.py`, brasier : `i8.py`.
     - **Retouches de Luc dans l'atelier (29 décembre 2026, 1 075 blocs faits à la main par lui ; vérifié au serveur sur un monde déjà exploré et un monde neuf, pas vu avec un client ; protocole inchangé ;
       monde déjà exploré : `/rift temple build` à relancer)** : alcôves des vasques, murs et portails, nef, trous du second étage du filet de nuages de la lanterne, sol du sommet. `tools/temple/retouches.js` pose
       en tout dernier les fichiers `tools/temple/retouches/<date>.json` (un par envoi, tiré de son `releve.json`), sans toucher au tirage au hasard. **Ces blocs sont le choix de Luc : ils ont le dernier mot.**
       Un script du temple qui change une de ces cases est signalé par `make_island.js` (« à revoir »). Prochain envoi = un fichier de plus. `update.bin.gz` contient dix anciennes versions.
     - **Un veilleur battu ne revient plus (29 décembre 2026, Luc : « les mobs respawn sans raison » ; vérifié au serveur avec de faux joueurs, pas vu en jeu ; ni `build` ni changement de
       protocole)**, remplace ce qui la contredit ci-dessus : **jamais de renfort qui se relève sans signe**. Salle du bas : cinq statues, plus aucune ne se reforme ; leur vie est multipliée
       (`StoneWatcher.toughen`) pour valoir en tout sept veilleurs seul, trois de plus par joueur. Seconde salle : le dernier veilleur est intouchable tant qu'un sceau est éteint
       (`Temple.lastHammer`), le coup sonne et les sceaux éteints luisent. Salle quittée ou joueurs morts plus de 15 s : tout repart de zéro. Combattant simulé : seul 5 victoires sur 6,
       à deux 1 sur 2. Tests : `rift-temple/lot5/m1.py v2`, `m3.py`.
     - **Retour sur l'île du cœur (29 décembre 2026, signalé par Luc : après une mort ou une chute, un testeur ne pouvait plus y revenir ; vérifié au serveur et par calcul des sauts, pas vu en jeu)**,
       remplace les règles des nuages ci-dessus : tant que les ponts sont tombés, un joueur sur le balcon du nord (chute) ou du sud (pierre d'éveil) fait apparaître les nuages de ce côté, combat en
       cours ou non (`Temple.steps`) ; ils partent 2 s après son passage. Avant : rien au sud, et rien du tout sans combat, alors que rester dans la lanterne empêchait les ponts de revenir.
       Tests : `rift-temple/lot5/m4.py`, `passe.js`.
       À la victoire, les deux ponts se reforment depuis l'île en 4 s environ (`BRIDGES_BACK`, demande de Luc du même jour, test `m5.py`), aussi dans un monde où le combat était déjà gagné.
     - **Porte du sommet (29 décembre 2026, demande de Luc : revenir vite au village ; vérifiée au serveur et sur images, pas vue en jeu, protocole inchangé, pas de `build`)** : `TempleReturn` dresse la
       porte de faille réparée (`RiftGate.repaired`) entre deux colonnes, à droite de l'autel, une douzaine de secondes après le feu ; aussi là où le sommet brûle déjà. La franchir mène au refuge
       (`RiftTravel.toVillage`), par le vortex, cœur de braise gardé. Aller simple, incassable pour toujours, attend si un joueur a bâti à sa place. Tests : `rift-temple/lot5/m7.py`, `imgporte.js`.
       **On la voit s'ouvrir** (même jour, Luc : elle se dressait pendant que la caméra était ailleurs ; vérifié au serveur, pas vu avec un client) : dernier plan de la scène du sommet
       (`TempleScene.GATE`, 8 s), après le village et la forge. Elle attend que ce plan soit à l'écran (`SceneView.time`, à reprendre pour tout ce qui doit bouger sous la caméra) ; scène passée : elle se
       dresse quand le joueur a repris la main. `/rift scene summit` la referme et rejoue tout.
       **Dessin refait** (même jour, Luc : « il est vraiment moche » ; « arche brisée » choisie par lui sur images ; vérifié au serveur, pas vu avec un client ; nouvelle entité, donc même jar pour tous) :
       deux montants cassés, cristaux au pied, et une vraie faille permanente ouverte sur les îles (`VillageRiftEntity`, non sauvegardée, remise par `TempleReturn`) à la place des blocs `rift_gate_*`,
       retirés tout seuls là où l'ancienne porte était déjà posée. Une faille qui ne mène pas au monde normal : `RiftView.leadsHome`. Tests : `rift-temple/lot5/n1.py`, images `plan3.js`.
       **Sommet froid** (même jour, Luc : `/rift scene summit` sans portail, après une « Nouvelle aventure » ; vérifié au serveur sur le coin du monde du serveur de test, pas vu avec un client) :
       la commande joue une répétition (`TempleReturn.rehearse`) : feu, visage et arche se montrent, puis tout s'éteint quand plus personne n'est à 48 blocs. Jamais sauvegardée, l'aventure en cours
       n'en sait rien. `/rift temple status` dit où en est l'arche (`gate=`) et ce qui occupe sa place. Test : `rift-temple/lot5/n2.py`.
     - **Façade refaite, « le Temple de l'Âtre » (31 décembre 2026, essai de construction avec Fable, choisi par Luc sur images à la place du visage du géant ; vérifié au serveur sur un monde neuf et un monde
       déjà exploré, et vu avec un vrai client dans le cloud, pas encore en jeu par lui ; protocole inchangé ; monde déjà exploré : `/rift temple build` à relancer)**, remplace ce qui parle du visage, des yeux, des bras et des mains ci-dessus :
       grande niche en flamme creusée dans la montagne, soleil de braise sur le porche, deux tours-torches dans le bassin, grand foyer au sommet, rond de braise sur la chaussée, cascades en gradins.
       - `tools/temple/facade.js`, appelé à la fin d'`index.js` : l'ancien extérieur est encore bâti (rives, parvis et intérieur en dépendent), puis `facade/vierge.js` l'efface et `facade/atre.js` bâtit le nouveau.
         **Aucune case à moins de deux blocs d'un vide de l'intérieur ne change** (`g.prot`, d'après `plan.D`) : salles, grande porte, retouches de Luc. Escalier, grotte secrète et son coffre gardés.
       - Grandes flammes sur les deux tours-torches (31 décembre 2026, demande de Luc) et sur le grand foyer (accepté par lui sur images ; vues avec un vrai client dans le cloud, pas encore en jeu par lui ; ni `build` ni changement de protocole) :
         `SummitFire.WEST`, `EAST` et `CROWN`, la forme du foyer de la nef agrandie, liée à une braise du tas (155 et 237, 174, 204 ; 196, 203, 201 dans l'île) : éteintes tant qu'elle l'est, elles jaillissent pendant la
         scène du sommet, dont la caméra est relevée (`TempleScene.summitKeys`) pour que la flamme du haut tienne dans le cadre.
       - Méthode de l'essai, à reprendre pour refaire un lieu sans idée reçue : un modèle neuf reçoit un terrain vierge, les contraintes seules et l'outil de rendu (`blockbench/faille/rendu.js`), jamais l'existant.
         **Piège** : contrôler contre les vraies tuiles d'avant, pas contre le terrain vierge (le premier jet effaçait des murs derrière la porte).
       - `plan.yeux` = les braises du soleil, allumées les premières ; `plan.voie` compte 2 182 feux (108 avant), du grand foyer vers le bas. 6 tuiles changent ; `update.bin.gz` contient une version de plus.
       - Scène du sommet recadrée de plus loin (`TempleScene.summitKeys`), foyer compris ; porte et montée inchangées. Sur un client lent, les feux se dessinent en retard pendant ce plan. Grotte accessible à pied, à travers la
         cascade (calculé hors du jeu). Titre du progrès `temple` et page 2 du journal 8 ne parlent plus du visage ; la petite tête de l'îlot secret reste. Image du temple de la carte du voyage refaite (`reels.js`). Pas refaits : site web (`face.webp`, texte de `guide.py`) et trailer (plans de 0:44 à 0:50), qui montrent encore le visage.
     - **Gel pendant `/rift temple build` (29 décembre 2026, signalé sur le serveur de test ; mesuré au serveur, monde neuf, 3 cœurs)** : Sable lit les blocs autour de chaque bloc changé ; si le tronçon
       voisin n'est pas en mémoire, le serveur attend sa génération. **Avant de poser des blocs loin d'un joueur : `RiftWorld.settled`** (tronçon et huit voisins), pas `getChunkNow` seul. **`isLoaded` et
       `hasChunk` disent oui dès que le tronçon est demandé** : pour lire, `RiftWorld.here`. Tuiles de l'île lues hors du fil du serveur, jamais sous un verrou (`CrashIsland.tileForGeneration`).
       Attente la plus longue : 7 s avant, 0,8 s après (lecture des cases au lancement). Même défaut dans `TempleRepair` du hub, corrigé en 1.6.3. Mesure : `rift-temple/lot5/gel2.py`.
   - **Minerais visibles (22 décembre 2026, demande de Luc : dans les grottes et sur les contours des îles)** :
     `world/ExposedOreFeature` (élément `therift:exposed_ore`, configuration de `minecraft:ore`) cherche autour de son point
     (48 essais, ±7 en x/z, ±10 en y) un bloc hôte qui touche l'air et y pose le filon. Dans `make_rift_world.py`
     (`ORE_EXPOSED_SHARE` 0,65, `ORE_EXPOSED_TRIES` 1,6, 3 dans les récifs) : 35 % des filons restent cachés, le reste est
     exposé ; or, redstone, lapis et faille riche seulement sous Y 120. Progression par biome (`ORE_COUNTS`) inchangée.
     Mesuré (graine 2026, zones de 128 x 128) : part du minerai à l'air de 4-9 % à 16-39 %, blocs visibles par tronçon
     x 2,6 à 3,9 ; génération des cartes un peu plus rapide (moins de minerai caché).
     Réglé le 23 décembre 2026 (Luc : « trop de minerais dans les grottes ») : `ORE_EXPOSED_SHARE` 0,3, tous les filons
     x 0,55 (`ORE_TOTAL`, îles ordinaires) ou x 0,42 (`ORE_TOTAL_GIANT`, îles géantes, qui ont plus de grottes) ; mesuré
     12 à 17,5 blocs visibles par tronçon (26 à 44 la veille).
   - **Biomes fermés : « le regard » (27 décembre 2026, scène validée par Luc ; vérifié au serveur, œil contrôlé sur dessin, pas vu en jeu ; protocole réseau
     12)** : forêt, cristaux et abîme sont fermés à chaque joueur au départ (récifs, îles ordinaires, île de crash toujours ouverts).
     `dimension/rift/BiomeGaze` (règles), `client/GazeClient` (œil dans le ciel, ombre, cœur, scène d'ouverture), `GazeEyesPayload` (jamais la graine), `GazeStrainPayload`.
     - Réglé après les essais en jeu de Luc (même jour, dernier réglage pas encore revu par lui) : limite = bord exact du biome, sous les pieds (`GiantIslands.BORDER`, `Island.depth` ; avant,
       30 blocs de biome étaient libres). Dedans, 10 s pour repartir (`LEAVE_TICKS`, regagnées en une minute dehors), sinon une faille dépose le joueur
       sur une île extérieure, de l'autre côté du vide : son dernier endroit sûr s'il est à moins de 700 blocs, sinon la terre la plus proche (`shore`), sinon le
       village. Le grappin est lâché au rejet. À plus de 120 blocs, après une téléportation ou à la connexion, il ne reste que 5 s (jamais de rejet sans avoir vu l'œil s'ouvrir). Ni dégâts ni perte.
     - La place du dépôt se prépare dès 60 blocs du biome (`BiomeGaze.Search` : recherche étalée sur les ticks, tronçons demandés par tickets), sans bloquer le
       serveur : prête en entrant à pied, environ 5 s d'attente après une téléportation dans une zone neuve (20 s au plus, puis le village). Test : `g14.py <n>`.
     - **Expulsé au grappin, vers le vide (27 décembre 2026, vu à deux joueurs par Luc ; corrigé, vérifié au serveur avec quatre et six faux joueurs, pas revu en
       jeu)** : un tir parti avant que le client apprenne l'expulsion était accepté après l'arrivée et tirait le joueur vers l'île fermée, écran caché par le
       vortex ; la place était à 2 blocs du bord. `BiomeGaze.settling` : tir refusé 50 ticks. Place : sol sur 5 blocs autour (`MARGIN`), 2 faute de mieux, revérifiée
       au moment du rejet, tronçons voisins chargés. `guard` : tombé dans le vide dans les 5 s, il est remis au sol. Aucun sol sûr : il n'est pas déplacé. **Règle** :
       après un déplacement forcé, un paquet du client peut dater d'avant. Tests : `g20.py`, `g21.py` (grappin avec retard), `g22.py` (sol retiré).
       Serveur bloqué à l'arrêt après « Saving worlds » : défaut de Minecraft (un tronçon retenu par une génération se remet sans fin dans la file de déchargement), corrigé le
       28 décembre 2026 par `mixin/ChunkMapUnloadMixin` ; 18 arrêts de suite sans blocage, dont plusieurs où des tronçons étaient retenus. `save-all flush` passait par la même boucle.
     - **Rien ne se voit du dehors** (demande de Luc). À l'entrée, l'œil naît dans le ciel : la vitre du ciel se fissure (`client/BrokenSky`), fente de lumière, paupières qui se forment, il s'entrouvre puis
       s'ouvre d'un coup avec une onde (4 s, `GazeClient.eye`, tout suit `Eye.age` ; dessiné après tous les voiles du ciel : une tempête le cachait) ; à la sortie il se referme et se défait. Ombre, cœur et silence de la musique (encore 8 s après,
       `GazeClient.silent`, lu par `RiftMusic`, en Créatif aussi) commencent avec lui. Aperçu avec le vrai code : `prev/PrevBirth.java`, `docs/captures/regard_naissance.png`.
       Sous le regard : ni bloc cassé, ni coffre, ni lit ; perle et chorus refusés, réapparition au village, saut refusé (`status.therift.biome_closed`).
       Créatif et Spectateur épargnés ; jamais pendant une scène de la voix ni dans une arène.
     - Droits par joueur (attachement `biomes`). `SylvanGuardian.die` ouvre les cristaux à tous les combattants. **À la mort de chaque prochain boss :
       `BiomeGaze.unlock(joueur, Kind.X, true)`** : boss des récifs → forêt, boss des cristaux → abîme. Le hub de test : ouvrir le biome du donjon (`Lobby.open`).
     - Commandes (niveau 2) : `/rift biome [status <joueur>]`, `unlock|lock <forest|crystal|abyss|all> [joueurs] [quiet]` ; test : `/rift biome edge <biome>`.
       Config dimension `gaze.closed` (liste vide : tout ouvert).
     - **À vérifier à la fin** (Luc accepte que ça bloque pendant les tests) : pas encore de clé en survie pour la forêt ni l'abîme ; forêt fermée = presque plus
       de cristaux de faille, donc pas de planeur, ni de redstone ; victoires d'avant pas comptées. Battement de cœur : son du Warden de Minecraft, en attendant un son à nous.
     - Tests : `C:\Users\garra\work\rift-barriere` (`lance.sh <monde>`, `GazeBot.java`, `g2.py` à `g17.py`).
   - **Nuages de faille loin du sol (29 décembre 2026, signalé par Luc ; mesuré au serveur, graine du serveur de test, pas vu en jeu ; zones jamais explorées seulement)** : ils étaient posés comme
     un filon (`minecraft:ore`) dans l'air. **Piège** : Minecraft ne pose un filon que si son bas est sous la surface ; tous les nuages finissaient donc au ras du sol, contre une falaise ou dans une
     grotte. `world/RiftCloudFeature` les remonte à une douzaine de blocs au moins au-dessus de la terre ; au-dessus du vide, hauteur inchangée. Réglages `CLOUD_*` de `make_rift_world.py`, nombre total comme
     avant. Les cristaux flottants (`floating_crystals`) ont le même défaut, pas corrigé. Nuages du temple et des récifs non concernés.
   - **Dessous des îles géantes et grottes (23 décembre 2026, demandes de Luc : « seul le centre a de la profondeur »,
     « ça manque de grottes »)** : dans `make_rift_world.py`, `giant_under` (= clamp(6 x giant), 1 dès un sixième du rayon)
     ajoute à `thickness` 34 blocs ± les grands lobes du bruit `underside_big` et des pointes ; fond limité par
     `giant_floor` (Y 18 à 64 selon les bruits) au lieu de la coupe plate en Y 40, coupe du bas en Y 12 sous les îles
     géantes seulement. Îles ordinaires et île de crash inchangées (`giant_under` = 0). Épaisseur à 10 % du rayon : 31-40
     blocs (12-18 avant). Grottes : `rift_caves` 0,32 (0,12), `rift_caves_giant` 0,38 (0,22), nouvelles grandes salles
     `rift_halls` (îles géantes, au-dessus de Y 66) ; volume x 1,3 sur les îles ordinaires, x 1,7 à 2,5 sur les géantes,
     génération des cartes ~20 % plus lente. Coupes avant / après : `docs/rift_maps/dessous_23dec/`.
   - **Fin de la 6a (23 décembre 2026, demandes de Luc ; ciel, brouillard et gravité validés par Luc le même jour, île de
     crash à ajuster à la fin)** :
     - Micro-îles (`world/MicroIslandFeature`, élément `therift:micro_island`, une configuration par biome dans
       `MICRO_ISLANDS` de `make_rift_world.py` : dessus, terre, pierre, plantes, arbres, chance d'arbre et de source) :
       gouttes de 3 à 14 blocs, seulement au-dessus du vide (colonne vide au centre et à 4 points du bord), refusées si
       un bloc est à 4 blocs ou moins ; 0 ou 1 essai par tronçon, hauteur en trapèze Y 55-195. Mesuré (graine 2026, îles
       ordinaires vers 1700 -200) : îlot voisin à 17 blocs bord à bord (médiane), 28 (90 %) ; côte → îlot 12 blocs
       (médiane) à l'horizontale, 25 (90 %) ; hauteurs de Y 60 à 190. Avec un essai par tronçon et sans le test du vide,
       ils couvraient aussi le dessus des îles géantes (un tous les 16 blocs).
       Ajout du même jour (demande de Luc : îlots au-dessus des îles géantes et près de l'île de crash) : champs
       `land_clearance` (22 dans les biomes géants : dessous de l'îlot à 22 blocs au moins au-dessus du sol, hauteur max
       relevée sur 9 points), `land_chance` (0,3 par essai) et `crash_ring` (élément `micro_island_crash`, biomes îles et
       île de crash, 0 à 2 essais par tronçon jusqu'à 150 blocs du bord dégagé, chance 0,35 au-dessus de l'île). Les tuiles
       de l'île de crash n'étant posées qu'à la décoration de chaque tronçon, `CrashIsland.islandTop` lit leur empreinte
       (haut par colonne, calculé une fois par tuile par `StructureTemplate.save`) ; cylindres libres de 100 blocs
       au-dessus de l'aire et de 90 au-dessus de la colonie ; pas de source au-dessus d'un sol. Mesuré (graine 2026) :
       19 à 21 îlots par 256 x 256 au-dessus des îles géantes (forêt, cristaux, récifs), Y 126 à 188, 32 à 95 blocs
       au-dessus du sol (médiane 56-61) ; autour de l'île de crash, premier îlot à 12 blocs du bord de la terre (médiane
       sur 36 secteurs, 20 au plus), voisin à 20 blocs (médiane), 38 îlots au-dessus de l'île, aucun dans les cylindres.
       **Refaites le même soir** (Luc : « beaucoup trop, et elles se ressemblent trop ») : placement en **chaînes** (cases de
       40 blocs, une part `chain_chance` porte un segment de 40 à 90 blocs avec hauteur, pente et ondulation tirées de la
       graine du monde ; un îlot par tronçon que le segment frôle, donc des archipels de 2 à 5) ; **8 formes** (`Shape` :
       goutte, table, aiguille, anneau, jumeaux reliés par un pont de bûches du biome avec lianes, inclinée, amas de
       rochers, creuse avec grotte et une fois sur deux un coffre `chests/rift_ruins/<biome>`), rayons jusqu'à 9,5 ; plantes
       pendantes (`hanging` : racines, lierre, grappes de cristal vers le bas, vrilles) ; arbres par biome (faille, brume,
       os et pétrifié, flèche de cristal, champignons pulsants). Sol et côte lus dans le **bruit du terrain**
       (`ChunkGenerator.getBaseHeight`, qui ne voit pas les autres îlots) : un îlot au-dessus du vide reste à `COAST` = 14
       blocs de la terre ; au-dessus d'une île géante, il est remonté au lieu d'être refusé. Réglages dans
       `make_rift_world.py` : `MICRO_CHAINS` 0,55 (0,95 îles ordinaires), `MICRO_LAND_CHANCE` 0,35, île de crash : chaînes
       0,55, chance au-dessus de l'île 0,12. Mesuré (graine 2026) : îles ordinaires 85 îlots par 512 x 512 (273 avant),
       côte → premier îlot 28 blocs (médiane), 53 (90 %) ; îles géantes 7 à 11 par 256 x 256 (19 à 21 avant) ; île de crash :
       premier îlot à 30 blocs du bord (médiane sur 36 secteurs, 44 à 90 %), zone ouest + centre 158 îlots (601 avant).
     - Détails : `FallenTrunkFeature` (forêt, troncs pétrifiés couchés 2 x 2 ou 3 x 3, 12-24 blocs, à demi enfoncés,
       souche, cristaux et lichen dessus), `TerracedPoolsFeature` (récifs, 2 à 4 bassins d'eau de faille étagés ; vers le
       bord si le vide est à 22 blocs au plus, ruisseau en escalier puis cascade : rare, 1 à 2 pour 170 lagons, les récifs
       étant des îles géantes), `ChasmRimFeature` (abîme, mousse veinée sur 2-4 blocs au bord des chutes, quelques vrilles).
       **Piège** : un élément ne lit et n'écrit qu'à 24 blocs du centre de son tronçon (le tronçon et ses voisins) ;
       au-delà, la hauteur lue vaut le bas du monde (faux « vide », vu sur les lagons).
     - Tempêtes (`world/RiftWeather`, config `storms` de `therift-dimension-server.toml` : 45 min en moyenne entre deux
       tempêtes quand un joueur est dans The Rift, 150-330 s, un éclair toutes les 6 s en moyenne près de chaque joueur,
       5 points de dégâts à 3 blocs, cellules remplies à 4 blocs) : état dans `RiftWorldData` (`stormStart`, `stormEnd`),
       envoyé par `network/RiftStatePayload`. Client : brouillard x 0,25 (`RiftFog`), ciel assombri et animé plus vite
       (`RiftSky`), éclair qui blanchit le brouillard, poussière et étincelles, vent (son d'élytre de Minecraft en
       attendant un son du mod, `client/RiftStormClient`). Éclairs `LightningBolt` en visuel seul (pas de feu), dégâts
       et recharge faits à la main ; cellules au sol et dans les conteneurs à ciel ouvert (`Container`). Événement
       `dimension/api/RiftStormStrikeEvent` (la navigation n'en a pas besoin : les cellules sont dans la dimension).
       Corrigé le 24 décembre 2026 (Luc) : rien ne se sent sous terre (`RiftStormClient.felt` = tempête x lumière du ciel à la caméra, à utiliser
       pour tout nouvel effet ; pas d'éclair près d'un joueur enterré). Le ciel n'a pas de brouillard, donc les îles noyées s'y découpaient :
       `RiftSky.veil` le recouvre à la couleur du brouillard. Vu en jeu, îles à la dérive comprises.
       Même défaut la nuit, corrigé le 26 décembre 2026 (Luc) : Minecraft mélange au brouillard la couleur de ciel du biome, jamais assombrie.
       `RiftFog.onFogColor` lui donne la couleur du ciel de nuit, `RiftSky.nightVeil` voile sous l'horizon et se fond jusqu'à 26° (aurores
       gardées). Vu avec un vrai client dans le cloud, nuit pleine et fin de nuit (`docs/captures/nuit_iles_avant_apres.png`) ; pas encore revu par Luc.
       Debug : `/rift storm start [s]|stop|status`, `/rift strike`. Vérifié au serveur : cellule au sol 0 → 8 UC, cellule
       renforcée dans un coffre 3 → 32 UC.
     - Sommeil : on ne dort que pendant la phase sombre (`CanPlayerSleepEvent`, message `message.therift.sleep_calm`),
       réveil si elle se termine ; quand assez de joueurs dorment (`SleepFinishedTimeEvent`), `RiftWeather.skipDark`
       avance `RiftWorldData.pulseOffset` jusqu'au début de la phase calme. `RiftPulse.time(level)` = heure du jeu +
       décalage (dans The Rift seulement ; client par le paquet). Debug : `/rift pulse [skip]`. Vérifié au serveur par
       `/rift pulse skip` (et `/rift pulse dark` pour y aller) ; pas encore testé avec un vrai lit. Cycle allongé à
       10 min + 3 min le même jour (choix de Luc) ; champignon lumineux recalé en moins de 20 s après `dark` puis `skip`.
       **Lit corrigé le même soir** (Luc : « les lits ne marchent pas », aucun message) : `dimension_type` `natural` = false,
       donc Minecraft refusait le lit avec NOT_POSSIBLE_HERE (sans message, avant même le point de réapparition), et l'heure
       figée à midi réveillait tout dormeur (`CanContinueSleepingEvent` reçoit NOT_POSSIBLE_NOW). `RiftWeather.canSleep`
       refait portée et place au-dessus du lit, fixe la réapparition (« Point de réapparition défini » ; plus depuis la pierre d'éveil, 28 décembre 2026), refuse en phase
       calme avec le temps restant (`sleep_calm`, « dans 9 min »), vérifie les monstres en phase sombre ;
       `canContinueSleeping` garde couché pendant la phase sombre. Vérifié au client de test : message et réapparition en
       phase calme, couché en phase sombre, réveil et phase calme après 5 s (journal « Phase sombre passee par le sommeil »). Lit et phase sombre validés en jeu par Luc le 23 décembre 2026.
     - **Phase sombre plus marquée** (même soir, Luc : « pas vraiment de différence entre le jour et la nuit ») : voûte
       virée au violet profond et assombrie (`glow` 1 - 0,8 d au lieu de 0,5), aurores, traînées, éclats et éclairs du
       tourbillon plus lumineux (`shine` 1 + 0,9 d), lumière du ciel à 8 % avant le gamma (`adjustLightmapColors`,
       1 - 0,92 d x ciel x (1 - 0,9 x blocs) : les lumières de blocs ressortent), brouillard 35 % plus proche
       (`RiftFog`), annonce « La faille s'assombrit / s'apaise » et son grave (balise de Minecraft) dans
       `RiftStormClient`. Avant / après : `docs/captures/phase_*.png` (sol loin des lumières 3,3 fois plus sombre, ciel 8 fois
       avec le gamma moyen).
     - **Nuit et tempête avec Distant Horizons (27 décembre 2026, signalé par Luc ; nuit et tempête vues sur un vrai client avec DH 3.5.0 ; voiles du ciel ajoutés ensuite, pas encore vus)** : DH
       repousse le brouillard à l'infini à la fin de `FogRenderer.setupFog`, après l'événement de NeoForge ; nuit, tempête, abîme, forêt, regard et brume de
       la voix n'avaient donc plus de brouillard. `client/SteadyFog` et `mixin/FogRendererMixin` (priorité 2000) le remettent en tout dernier, quel que soit le mod
       qui l'efface, seulement quand le mod en a besoin. **Tout nouvel effet qui règle `ViewportEvent.RenderFog` doit appeler `SteadyFog.claim(0 à 1)`.**
       `dimension/compat/DimensionDistantHorizons` (facultatif) donne le même brouillard au terrain lointain. `RiftFog` glisse en temps et non plus en images.
       **Piège** (vu sur un vrai client) : annuler `DhApiBeforeApplyShaderRenderEvent` sans rebrancher l'image de Minecraft (`getMainRenderTarget().bindWrite(false)`)
       fait disparaître tout le terrain, même proche ; avec ce rebranchement, un trou a encore été vu après une téléportation : ne pas annuler.
       Silhouettes (forêt et abîme de jour, scène de la voix) : le ciel est dessiné sans brouillard, avec ou sans DH. **Tout nouveau brouillard court demande un voile du
       ciel à sa couleur** : `RiftSky.horizonVeil` (forêt : caché jusqu'à 30°, visible au-dessus de 60°), `RiftSky.veil` (tout le ciel : abîme, tempête, voix ;
       pour la voix à `AFTER_SKY`, donc dans tous les mondes).
       Pas vérifié : Sodium, et les shaders (Iris), dont beaucoup dessinent leur propre brouillard et leur propre lumière. Une copie de compilation qui garde un
       ancien `build.gradle` ne compile plus : recopier aussi `build.gradle` et `gradle.properties`. Test : `C:\Users\garra\work\rift-brouillard\essai`.
     - Îles qui dérivent (`drift_core`) : reportées à la 6e (décision de Luc), faites (voir ci-dessous).
   - **Fin de la 6e (23 décembre 2026)**, vérifiée au serveur sans fenêtre. Planeur et grappin (vol, vitesses, ouverture, accroche aux nuages) validés en
     jeu par Luc le 24 décembre 2026 (« c'est parfait comme ça ») : ne plus changer ces réglages sans demande. Le reste n'est pas encore revu :
     - Planeur (`dimension/travel/RiftGlider`, `client/GliderClient`, `client/GliderPose`) : il s'ouvre au double appui sur saut (10 ticks au plus entre les deux), ou à un seul en vraie chute libre (plus de
       0,5 bloc par tick et 3 blocs de vide dessous ; appuis comptés par `InputEvent`, pas par tick),
       porté ou en main, se ferme accroupi, au sol, dans l'eau ou en selle. 5 blocs/s, chute 2,4 blocs/s (x 1,3 hors de The Rift), 1 point d'usure
       par seconde, réparé au cristal de faille. Mouvement calculé chez le client ; le serveur met un modificateur `GRAVITY` x 0, synchronisé :
       il sert d'état « ouvert » pour tous et évite l'expulsion pour vol (Minecraft ne compte plus le temps en l'air sans gravité). Pose des bras
       par extension d'enum (`META-INF/enumextensions.json`). Recette : à la forge du village (voir le temple). Tenue au repos corrigée (l'aile
       était 26 px devant le joueur au lieu d'être au-dessus de la tête ; calcul seulement).
     - Planeur porté (demande de Luc, 23 décembre 2026) : à la place du plastron, ou dans un emplacement `rift_glider` à lui si Curios est
       installé (facultatif, `dimension/compat/DimensionCurios`, données `data/therift/curios` par `tools/make_travel.py` ; mort dans The
       Rift : les emplacements Curios sont gardés). Aile dessinée par `client/GliderLayer`. Vérifié au serveur en plastron et dans
       l'emplacement Curios (plastron gardé, ouverture, usure, casse, règle de mort). Pas vu : l'aile et l'emplacement à l'écran. Curios
       **9.5.1** dans les lancements de dev (`-Prift.noCurios` pour l'enlever) : la 9.6 exige NeoForge 21.1.265, nous sommes en 21.1.247.
     - Grappin (avancé de la 6f à la demande de Luc, pour être testé avec le planeur ; `dimension/travel/RiftGrapple` et `RiftGrappleHook`,
       `client/GrappleClient`) : clic droit, crochet à 3 blocs par tick, 50 blocs au plus (choix de Luc), traverse les créatures, se plante dans le premier bloc (nuages de faille compris) et
       tire le joueur (1 bloc par tick au plus, validé par Luc), qui reste suspendu. Sauter lâche avec un élan (`GrappleReleasePayload`), s'accroupir ou recliquer
       lâche ; accroché au dessus d'un bloc, il lâche à 2 blocs. Même principe que le planeur (gravité x 0 posée par le serveur, mouvement chez le
       client) ; le planeur ne s'ouvre pas tant que le grappin tire. Crochet `therift:rift_grapple_hook`, non sauvegardé. Point d'accroche gardé
       par bloc et projeté par le crochet `TheRift.worldPosition` (Sable) : il suit une île qui dérive. 1 point d'usure par accroche. Clic maintenu :
       répétitions ignorées. Fabriqué à la forge du village depuis le 27 décembre 2026. Vérifié au serveur avec un faux
       joueur : accroche, portée, lâchers, bloc cassé, île en mouvement. Pas vu : traction, saut, trait d'énergie, modèle.
     - Retours en jeu de Luc (23 décembre 2026) : le client décide d'ouvrir et de replier le planeur (`GliderPayload(open)`, le serveur
       vérifie `canGlide`). Il s'ouvre aussi seul dans les 2 s après avoir lâché le grappin. Rangé au sol
       par `RiftGlider.clear` : sans gravité, Minecraft ne met pas `onGround`. Vol refait le
       24 décembre 2026 (Luc : trop rapide, « comme une élytra », presque sans perdre d'altitude) : une allure et une descente choisies par le
       regard, aucune vitesse ne se change en hauteur (`GliderClient.fly`) ; seul l'élan du grappin s'use lentement (`slung`, `launched`).
       Calculé : 61 blocs planés depuis 30 blocs de haut, 96 en sortie de grappin (3 blocs de montée ; la voile ralentit peu à peu vers 0,65 bloc par tick, `SLUNG_BRAKE`). La vitesse vient du grappin (demande de
       Luc) : impulsion de 0,75 bloc par tick au plus quand le crochet se plante (`GrappleClient.KICK`). **Piège** : l'appui qui fait sauter n'est
       vu qu'une fois le joueur en l'air ; il ouvrait le planeur à chaque saut.
       **Piège** (24 décembre 2026) : le code défait le freinage de l'air, donc la touche avancer ajoutait sa vitesse à chaque tick (29 blocs/s sans
       jamais ralentir, cause de tous les « trop rapide ») ; les touches de marche sont coupées en vol (`GliderClient.onInput`), pas pendant la traction.
       Vérifié au serveur : portée (48 oui, 60 non), refus pendant la traction, ouverture après, rangement au sol.
     - Grappin au bras (demande de Luc, 23 décembre 2026, d'après la fronde de Monster Hunter) : emplacement Curios `rift_grapple`, bras qui ne
       tient pas l'arme ; sans Curios, en main. Touche R (`key.therift.grapple`) pour tirer ou lâcher ; en main, le clic droit aussi (au sol
       avec Curios, il l'équipe). `client/GrappleArm` : couche du joueur, et en première personne l'avant-bras s'avance 4 ticks avant le tir
       (`RenderHandEvent`, taille x 0,62, sinon il bouche l'écran). `GrapplePayload(fire)`, `RiftGrapple.set`. Modèle v5 validé par Luc
       (`planche_grappin_v5.png`, fait dans un autre fil) : bras en x 6..10, y 4..8, z 2 (bout de la main)..14 ; crochet de z -1 à 15.
       `rift_grapple_fired` : sans crochet, quand il est lancé (`therift:fired`). Vérifié au serveur (porté et en main : tir, usure, lâcher,
       casse, planeur ensuite) ; vue en première personne simulée hors du jeu, jamais vue en jeu.
       Réduit à 0,7 par `tools/make_travel.py` (24 décembre 2026, il entrait dans la tête), contre le côté extérieur du bras à la 3e personne,
       corps tourné vers le tir. Le trait part de la bouche là où elle vient d'être dessinée (`GrappleArm.muzzle`). Calculé, pas vu en jeu.
       **Pièges** : `findFirstCurio` de Curios garde sa réponse pendant un tick ; lire `getStacksHandler`. En Créatif, Curios équipe une copie et
       laisse l'objet en main (doublon vu par Luc) : `onEquipFromUse` vide la main. Mais Curios
       l'appelle aussi quand on dépose l'objet dans l'emplacement (souris, touche, maj-clic), avec l'objet rangé lui-même : planeur et grappin
       étaient effacés (vidéo de Luc, corrigé le 26 décembre 2026 : on ne vide que la main). Test `t53.py`. Un planeur porté s'use avant celui tenu en main.
     - Îles qui dérivent (`navigation/drift/DriftingIslands`, crochet `TheRift.drift`) : une part des micro-îles d'un seul tenant au-dessus du vide
       (`MICRO_DRIFT_CHANCE` 0,25) porte un cœur `drift_core[natural=true]`. À 128 blocs d'un joueur, l'îlot devient un sous-niveau Sable et suit
       un trajet libre tiré au sort (demande de Luc, 24 décembre 2026) : aller-retour à plat, vertical ou en pente (20 à 55°), 10 à 48 blocs, ou boucle à
       plat, penchée ou debout, 10 à 24 blocs, entre Y 30 et 225. Une île partie avant ce changement (toutes à plat) tire un nouveau trajet quand elle se charge. Marque `therift_drift` dans `user_data`. Il s'arrête si un vaisseau est à moins de 6 blocs,
       fait demi-tour après 4 s de blocage (et recule encore si un coin reste accroché), s'enfonce si on retire son cœur ; un saut ne l'emporte jamais (`ShipGroup`). Config navigation
       `theRift.driftingIslands`, `theRift.driftBlocksPerSecond` (1,5 bloc/s au milieu du trajet ; 0,6 avant le 24 décembre 2026 : Luc n'a
       jamais vu une île bouger, alors que dix étaient en route dans sa sauvegarde). Traînée d'étincelles sous le cœur (`trails`, vue à 160 blocs).
       Debug : `/rift drift visit` (téléporte sur l'île la plus proche), `status`, `start <pos>`. **Piège** : la boîte d'un sous-niveau est fausse au
       tick de son assemblage. Vérifié au serveur : 15 îlots des quatre sortes, passagers portés (porte-armures), murs, redémarrage, copie du monde de Luc.
     - Séries (`dimension/content/GearEffects`, tags `rift_crystal_gear`, `petrified_bark_weapons`, `petrified_bark_armor`, `worn_by_the_rift`) :
       le cristal porté ou rangé se répare dans The Rift (1 point par 10 s, x 4 pendant une tempête) ; les armes d'écorce ralentissent 3 s, son
       armure retient le recul (0,1 par pièce) ; les outils de Minecraft s'usent deux fois plus vite dans The Rift (`mixin/ItemStackWearMixin`).
       Config dimension `gear`. Validé par Luc le 24 décembre 2026.
     - Livre « L'équipement de la faille » (demande de Luc, 24 décembre 2026) : 6 pages sur les effets des séries, `HANDBOOK` de `tools/make_journals.py` ;
       à coup sûr dans `warehouse` et `warehouse_parts`, et à l'établi (livre + cristal de faille). À mettre à jour si un effet change.
     - `fruit_platter` (2 baies de faille, baie lanterne, bulbe de brume, bol) ; recette de `rift_moss_block`, qui n'avait aucune source.
     - Cris des neuf paisibles : faits par le fil des sons, voir « Cris des 9 créatures paisibles » dans les sons.
     - Mesuré : 1 024 tronçons générés, 7 îlots à cœur sur 30 micro-îles ; quatre îlots (85 à 1 638 blocs) en mouvement, 0° d'inclinaison,
       passager porté au centième près, demi-tour contre un mur, arrêt devant un vaisseau puis reprise, cœur retiré, redémarrage, 1,6 ms par tick ; usure 20 contre 40 pour une pioche en
       fer ; planeur simulé sur un faux joueur.
     - Pas testé : tout ce qui demande un client (vol réel, pose, modèle en main, infobulles, joueur debout sur une île), réveil par l'approche d'un
       joueur, déchargement des tronçons, multijoueur.
   - **Racines tombées au sol (22 décembre 2026, vu dans la sauvegarde de Luc)** : `hanging()` de `tools/make_rift_world.py` cherche
     un plafond à face pleine (`has_sturdy_face`), pas `solid` : les feuilles sont « solides » mais ne portent pas une plante pendante.
     `RuinFeature.floor` retire les plantes que son dallage ne porte plus. Il reste quelques mousses et fleurs emportées par l'eau
     des cascades, comme dans Minecraft. Zone déjà explorée : inchangée.
   - **Baleines (22 décembre 2026, Luc n'en croisait aucune)** : une visite par joueur toutes les 3 min en moyenne (config
     `whales.averageMinutes`, avant 20 min), née aussi loin que la distance de simulation le permet (`SkyWhale.attempt`), puis elle rejoint
     le joueur (24 blocs). Toujours une par zone de 512, jamais deux à moins de 192 blocs du joueur à la naissance ; zone libérée après 5 min sans
     nouvelle (`RiftWorldData.whaleIn`). Elle fait demi-tour au bord de la zone simulée. Marche dans un monde existant.
- **Jalon bonus (plus tard, décision de Luc du 7 décembre 2026)** : vrais portails transparents faits maison,
  compatibles avec Sable, qui montrent l'autre dimension en direct (comme Immersive Portals, qui est écarté). Très gros
  chantier (deux mondes chargés et dessinés côté client, découpe au bord de la faille). En attendant, la faille montre
  le sous-espace dessiné dans le monde actuel (`RiftRenderer.tunnel`) et le changement de monde se cache dans le fondu.

## Compiler / tester

- **Haut des cascades des récifs (30 décembre 2026, demande de Luc)** : il sautait d'un bloc toutes les 2 s quand l'eau qui alimente la chute manquait. Minecraft
  rabotait la chute par le haut, `ReefWorks.refresh` la remettait. Maintenant l'eau courante d'une chute qui coule n'est plus recalculée (`ReefWorks.holds`, lu par
  `FLOWING_RIFT_WATER.tick`) et `falls` remet aussi les sources. Mesuré tick par tick, filmé avec et sans Sodium 0.8.13 (0.8.14-beta.2 et suivantes exigent NeoForge 21.1.262).
- **Sodium (29 décembre 2026, bugs vus en tournant le trailer, corrigés à la demande de Luc ; vérifié avec un vrai client dans le cloud, avec et sans Sodium)** :
  un mixin de `LevelRenderer` qui touche `setupRender` doit avoir une priorité au-dessus de 1000 (Sodium remplace la méthode, le jeu ne démarrait plus même avec
  `require = 0`). Au dessin d'un bloc, Sodium renvoie de l'air pour les blocs trop loin de son tronçon : `ReefWater.isWet` demande alors au monde.

- Page d'accueil GitHub (27 décembre 2026, demande de Luc) : `README.md` (anglais) et `README.fr.md` (français) disent la même chose, à changer
  ensemble ; images dans `docs/readme`. Les protocoles de test (« README » dans l'historique ci-dessus) sont dans `docs/tests-en-jeu.md`.
  Tableau d'avancement à mettre à jour à chaque donjon ou étape finie.

- **Ne pas lancer de client Minecraft sur le PC de Luc sans son accord** (demande de Luc, 23 décembre 2026 : la fenêtre lui prend la souris
  pendant qu'il fait autre chose). Tester au serveur sans fenêtre ; si un test exige un client (écrans, rendu, JEI), demander d'abord le
  moment, regrouper ces tests, puis fermer le client.

- Windows (Luc, nouveau PC depuis le 8 décembre 2026, utilisateur Windows `garra`) : projet dans
  `C:\Users\garra\Desktop\Rift-Navigator-create`. Seul Java installé : Temurin 21 (`JAVA_HOME` système =
  `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`) ; Java 21 reste imposé par
  `gradle/gradle-daemon-jvm.properties` (Gradle 8.12 refuse Java 25). Git et Node.js (pour le MCP Blockbench de
  `.mcp.json`) installés par winget. Commandes : `gradlew.bat runClient` (client de test, avec JourneyMap
  1.21.1-6.0.10 en `localRuntime` pour les repères, version Modrinth `journeymap_modrinth` dans `gradle.properties`) ou `gradlew.bat build` (jar dans `build/libs`).
- VM Linux de Claude : le dossier connecté interdit les suppressions, donc compiler une **copie** hors du
  dossier (`$HOME/work/rift`), avec `-Prift.fastBuild` (pas de décompilation, VM à 3 Go) et
  `-Dorg.gradle.jvmargs=-Xmx600m`. Les tâches de fond meurent à la fin de chaque appel : tout lancer au
  premier plan, moins de 3 minutes. Serveur de test : RCON sur 25575 (mot de passe `test`), forceload des
  chunks utilisés, puis `sable spawn platform 8 minecraft:oak_planks` et `rift test @n 20 500 minecraft:the_nether`.
- Serveur de test bridé depuis le 24 décembre 2026 (PC figé puis redémarré pendant un lancement, cause non prouvée) : 6 cœurs, priorité basse
  (`build.gradle` de la copie, `lance.sh`, `compile.sh`). Un seul serveur à la fois.
- Cloud (essayé le 24 décembre 2026, 4 cœurs, 16 Go) : autoriser dans l'environnement les dépôts Maven du projet, `api.modrinth.com`,
  `cdn.modrinth.com`, `libraries.minecraft.net`, `piston-meta` et `piston-data.mojang.com`, `resources.download.minecraft.net`. Dans la copie seulement :
  `neoForge { neoFormRuntime { launcherManifestUrl = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json' } }`. Compilation en
  1 min. Le vrai client y tourne aussi, sans son (`Xvfb` + `LIBGL_ALWAYS_SOFTWARE=1`, ~15 images/s) : captures et vidéos sans toucher au PC de Luc
  (`/dbot cam` puis `/spectate`, `tick rate 10` et vidéo accélérée deux fois). Ce que ça ne remplace pas : le jugement de Luc en jeu.
- Windows (Claude sur le PC de Luc) : copie dans `C:\Users\garra\work\rift` (tar sans build/run/.gradle/.git), `gradlew.bat
  compileJava` ou `runServer`. Dans le shell de Claude, recharger le PATH depuis le registre et définir `JAVA_HOME`
  (lu dans les variables Machine) avant `gradlew.bat`. Premier `compileJava` sur ce PC : 3 min 36 (décompilation de NeoForge) (dossier `run-server` de la copie : eula, monde plat, RCON 25575 / `test`).
  Client RCON : petit script Python (paquets type 3 puis 2). Assembler un vaisseau de test par commande :
  `sable assemble area x1 y1 z1 x2 y2 z2` (blocs posés avec `/setblock`, générateur et émetteur compris), puis
  `execute positioned <près du vaisseau> run rift jump @n RFT-XXXX`.
  Coordonnées du plot d'un vaisseau : un `LOGGER.info` temporaire de `worldPosition` les donne, ensuite `data get block`
  et `setblock` marchent dans le plot. Exclure aussi `gradle/wrapper` du tar si un démon Gradle tourne (jar verrouillé).
