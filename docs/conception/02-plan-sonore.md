# The Rift — plan sonore

[← Sommaire](README.md)

> **État : lot 1 fait, lots 2 à 4 en partie faits.** Copie du 27 décembre 2026.
>
> La section « État actuel » date d'avant les sons : elle est dépassée. Aujourd'hui :
>
> - **Dans le mod** : les 23 sons de navigation, les cris des neuf créatures paisibles, les sons du Gardien sylvestre, du golem d'écorce et du donjon de la forêt, la voix du boss final. Liste dans [Planches sonores](03-planches-sonores.md).
> - **Musiques dans le mod** (Scott Buckley, CC BY 4.0) : abîme, île de crash, récifs et îles ordinaires, combat du Gardien. Ce combat utilise « Juggernaut », et non « Balefire » comme proposé dans le tableau.
> - **Pas encore faits** : ambiances de fond des biomes, sons propres aux tempêtes, aux machines et aux blocs à mécanique, musiques de la forêt et des cristaux, cris des créatures hostiles ordinaires, sons des autres boss.
> - Les cris viennent finalement de la synthèse, pas de banques de sons.

21 déc. 2026 · Luc

## État actuel

Le mod n’a aucun son à lui : pas de `sounds.json`, pas de fichier `.ogg`, pas de `SoundEvent` enregistré. Les 16 sons joués dans le code sont des sons de Minecraft mis en attendant (balise, ancre de réapparition, bloc musical, téléportation de l’enderman). Les blocs utilisent des `SoundType` vanilla (ardoise, améthyste, bois, laine…), ce qui convient pour la plupart. Le seul son d’ambiance de la dimension est `minecraft:ambient.cave`, et elle n’a pas de musique.

## Sons de la navigation

La navigation demande 23 sons, dont 15 remplacent un son vanilla provisoire. Ils sont branchés dans le mod depuis le 21 décembre 2026 (accord de Luc), compilés et vérifiés au serveur, pas encore écoutés en jeu ; [planche d’écoute](03-planches-sonores.md).

| Son | Moment | Remplace | Caractère voulu |
| --- | --- | --- | --- |
| `generator.charge_start` | Début de la charge | balise (activation) | déclic mécanique puis montée électrique |
| `generator.charge_loop` | Pendant la charge, en boucle | (rien) | bourdonnement qui monte avec la charge |
| `generator.charge_ready` | Charge pleine | (rien) | accord clair et bref |
| `jump.countdown` | 10 dernières secondes | bloc musical (bit) | bip d’alarme de bord, deux tons |
| `rift.open` | Ouverture de la faille de départ | apparition du portail de l’End | déchirure grave qui s’ouvre d’un coup |
| `rift.ambient` | Faille ouverte, chaque seconde | ancre de réapparition (ambiance) | grondement qui grince, en boucle |
| `rift.close` | Fermeture de la faille | (rien) | aspiration puis claquement sourd |
| `jump.depart` | Saut, cellules vidées | ancre de réapparition (vidée) | aspiration descendante |
| `jump.arrive` | Sortie au-dessus de l’ancre | ancre de réapparition (point fixé) | souffle et grondement qui s’éteint |
| `arrival.siren` | Alerte d’arrivée, à 96 blocs | bloc musical (didgeridoo) | sirène lointaine qui monte avec la charge |
| `arrival.bell` | Alerte d’arrivée | bloc musical (cloche) | cloche de port, métallique |
| `rift.tear` | Mort d’un passager debout | téléportation de l’enderman | déchirure brève et violente |
| `rift.transit` | Voyageur isolé qui traverse | téléportation de l’enderman | souffle rapide |
| `passage.vortex` | Vortex à l’écran (client) | voyage par portail | tunnel de vent, éclairs lointains |
| `rift.warning` | « Asseyez-vous » près de la faille | bloc musical (bit) | bip court, plus aigu que le compte à rebours |
| `emitter.beam` | Rayon de l’émetteur, en boucle | (rien) | sifflement cristallin qui monte |
| `console.learn` | Clé apprise par la console | améthyste (résonance) | carillon de confirmation |
| `anchor.engrave` | Clé gravée sur l’ancre | table de forgeron | gravure métallique + tintement |
| `anchor.scan` | Scan avant la pose | balise (ambiance) | balayage de sonar |
| `connector.extend` / `connector.dock` | Bras du connecteur, amarrage | (rien) | vérin puis verrou |
| `charger.work` | Chargeur de cellules, en boucle | (rien) | grésillement électrique |
| `flywheel.spin` | Palier de volant, en boucle | (rien) | ronronnement grave qui suit la vitesse |

Les blocs (générateur, console, émetteur, ancres) gardent leurs `SoundType` vanilla pour la pose et la casse.

## Sons de la dimension

La dimension demande environ 120 sons, dont les trois quarts pour les créatures. Une grande partie dépend d’étapes pas encore faites (IA des créatures, machines, donjons) : on les fait avec ces étapes.

| Famille | Sons | Nombre | Quand |
| --- | --- | --- | --- |
| Ambiance des biomes | boucle de fond, sons d’ajout aléatoires et son d’humeur par biome (île de crash, récifs, forêt pétrifiée, champs de cristaux, abîme) | 15 | maintenant (6a faite) |
| Pulsation | entrée et sortie de la phase sombre de `RiftPulse`, entendues partout dans la dimension | 2 | maintenant |
| Musique | 3 à 4 morceaux d’ambiance lents, joués par biome (`music` des biomes) | 4 | maintenant ou 6e |
| Blocs à mécanique | rebond sur `rift_cloud`, envol du cristal flottant, pulsation du champignon, ronron du `drift_core` | 5 | maintenant |
| Porte de faille | activation, voile en boucle, traversée | 3 | 6g |
| Objets | planeur (vent en boucle), grappin (tir, accroche, rappel), balise de détresse, boussole | 7 | 6b, 6f, 6g |
| Naufrage | chute du vaisseau, impact, craquements | 3 | 6b |
| Machines Rift Create | broyeur, presse, mélangeur, foreuse, condensateur, conduits, batterie | 10 | 6c, 6d |
| Donjons | mécanisme réparé et alimenté, porte finale, générateur de créatures | 4 | 6f |
| Créatures | 18 créatures (19 avec la selle) : ambiance, coup, mort, pas ; attaques et cris pour les hostiles et les boss | 60 à 70 | 6e, 6f |

Terrain, bois, cristaux, minerais, flore et déco gardent leurs `SoundType` vanilla, bien choisis. L’eau de faille garde les sons du seau.

## Musique d’ambiance libre

La musique viendra de morceaux libres (décision de Luc du 21 décembre 2026), seulement sous CC0 ou CC BY : on peut les mettre dans le jar et le publier sur CurseForge. Pistes trouvées, à écouter par Luc :

| Morceau | Auteur | Licence | Caractère | Biome proposé |
| --- | --- | --- | --- | --- |
| [The Spaces Between](https://www.scottbuckley.com.au/library/the-spaces-between) | Scott Buckley | CC BY 4.0 | cordes et nappes lentes, violoncelle seul, « fond étoilé » | île de crash |
| [Aurora](https://www.scottbuckley.com.au/library/aurora) | Scott Buckley | CC BY 4.0 | nappes chaudes et cordes, lent, ambiance scintillante après 5 min | récifs de faille |
| [The Budding of Consciousness](https://opengameart.org/content/the-budding-of-consciousness-%E2%80%93-cc0-ambient-minimalist-theme-yoiyami-blue-series-%E2%80%93-no4) | Yoiyami | CC0 | minimaliste, serein, un peu mystique | champs de cristaux |
| [Outer Space Loop](https://opengameart.org/content/outer-space-loop) | wipics | CC0 | nappes de synthé calmes, boucle | forêt pétrifiée |
| [Ambient/loading screen pack](https://opengameart.org/content/ambientloading-screen-game-music-pack) (3 morceaux) | SpringySpringo | CC0 ou CC BY | ambiance de fond | à trier |
| [Only In The Milky Way](https://freemusicarchive.org/music/holiznacc0/only-in-the-milky-way-part-1) (7 morceaux) | HoliznaCC0 | CC0 | électronique spatiale, plutôt lo-fi | à trier |
| [Public Domain VGM](https://iamoneabe.itch.io/public-domain-vgm) (environ 80 morceaux) | iamoneabe | CC0 | musique de jeu variée | à trier |

Pour l’abîme, voir la section suivante. Luc a retenu Scott Buckley le 21 décembre 2026 (qualité orchestrale) ; il demande un crédit : « ‘Titre’ by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au », à mettre dans un `CREDITS.md`, la description CurseForge et le `neoforge.mods.toml`.

- **Écartés** : Pixabay (sa licence interdit de redistribuer les fichiers seuls, ce que fait un jar), toute licence NC ou ND (les gains de CurseForge rendent l’usage commercial), Kevin MacLeod (CC BY mais très entendu et réclamé par Content ID sur YouTube).
- **Intégration** : musique en stéréo, `"stream": true` dans `sounds.json`, jouée par le champ `music` de chaque biome (délai de 10 à 20 minutes entre deux morceaux, comme le vanilla). Vorbis qualité 3 : environ 1 Mo par minute, donc 15 à 25 Mo de plus dans le jar pour 4 morceaux.
- **Téléchargement** : ces sites sont bloqués depuis ma machine ; Luc télécharge les morceaux choisis (ou je passe par le navigateur de son PC), je les convertis et les branche.

### Abîme et boss

Tous ces morceaux sont de Scott Buckley (CC BY 4.0), sauf les deux derniers. Ses conditions ([Using This Music](https://scottbuckley.com.au/library/using-this-music)) interdisent de revendre la musique seule, de la remettre sur une plateforme de streaming et de la déclarer à Content ID ; elles demandent qu’elle accompagne une autre œuvre, ce que fait un mod. Elles ne parlent pas des jeux : un mail de confirmation à l’auteur avant la publication serait prudent.

| Usage | Morceau | Caractère | Remarque |
| --- | --- | --- | --- |
| Abîme (choix 1) | [Katabasis I](https://www.scottbuckley.com.au/library/katabasis-i/) | cordes graves lentes, sombre et texturé | « katabasis » = descente aux enfers |
| Abîme (choix 2) | [The Old Ones](https://www.scottbuckley.com.au/library/the-old-ones/) | ambiance étrange, cordes abstraites et synthés | science-fiction, Lovecraft |
| Abîme (choix 3) | [Descent](https://www.scottbuckley.com.au/library/descent/) | sombre, inquiétant, voix et flûte traitées |  |
| Gardien sylvestre (boss de la forêt) | [Balefire](https://www.scottbuckley.com.au/library/balefire/) | folk gothique qui monte jusqu’au chaos | sonorités boisées |
| Reine des éclats (boss du cristal) | [Eyes In The Void](https://www.scottbuckley.com.au/library/eyes-in-the-void/) | orchestre chaotique qui devient une marche gothique |  |
| Créature de la faille (boss final) | [Juggernaut](https://www.scottbuckley.com.au/library/juggernaut/) | cordes, cuivres et percussions implacables | autre choix : [March of Midnight](https://www.scottbuckley.com.au/library/march-of-midnight/) |
| Victoire, sortie d’un donjon | [Terminus](https://www.scottbuckley.com.au/library/terminus) | action héroïque, orchestre et chœur |  |
| Autre boss (CC0) | [Dramatic Boss Encounter](https://opengameart.org/content/dramatic-boss-encounter) (cynicmusic) | percussions et violon, épique | sans crédit |
| Autre boss (CC BY 3.0) | [Colossal Boss Battle Theme](https://opengameart.org/content/colossal-boss-battle-theme) (Matthew Pablo) | chœur, tambours, orchestre ; version en boucle |  |

En jeu, la musique de boss se lance par `SelectMusicEvent` de NeoForge (côté client) tant que la barre de vie du boss est affichée, à la place de la musique du biome, puis s’arrête en fondu à sa mort. À faire avec les boss (étape 6f).

## Technique

Les sons suivent la règle des deux parties : chaque partie a son registre et ses fichiers, dans le même espace de noms `therift`.

- **Registres** : `navigation/content/RiftSounds` et `dimension/content/SoundContent`, un `DeferredRegister<SoundEvent>` chacun (`SoundEvent.createVariableRangeEvent`). Le code remplace les `SoundEvents.*` vanilla par ces sons.
- **Ressources** : `assets/therift/sounds.json` (plusieurs variantes par son, tirées au hasard), fichiers `assets/therift/sounds/<partie>/<son>.ogg`, sous-titres `subtitles.therift.*` en français et en anglais.
- **Format** : Ogg Vorbis 44,1 kHz. Mono pour tout son placé dans le monde (sinon Minecraft ne le spatialise pas), stéréo seulement pour le vortex et la musique.
- **Boucles** : charge, faille ouverte, rayon, chargeur et volant passent par une `AbstractTickableSoundInstance` côté client, qui suit la position, le volume et la hauteur (charge, vitesse du réseau). Classe commune : `client/LoopSounds`.
- **Génération** : `tools/make_sounds.py` fabrique tous les sons par synthèse (numpy, encodage par ffmpeg), comme les textures sont faites par script : modifier le script puis le relancer. Une planche sonore (page web) permet d’écouter chaque son et ses variantes avant de les mettre dans le mod.
- **Licence** : sons faits par synthèse, sauf la musique et plus tard les cris des créatures, pris dans des banques CC0 ou CC BY et retravaillés (décision de Luc du 21 décembre 2026) ; chaque fichier venu d’ailleurs est noté avec sa source dans `CREDITS.md`. Aucun son copié de Minecraft, de Create ou d’un autre mod.

## Ordre de travail

Chaque lot passe par une planche sonore validée par Luc avant d’entrer dans le mod.

1. **Lot 1, navigation** : les 23 sons du saut, de la faille, de l’alerte, des ancres et des machines, plus les boucles côté client.
2. **Lot 2, ambiance de la dimension** : ambiances des 5 biomes, pulsation, blocs à mécanique.
3. **Lot 3, musique** : 3 à 4 morceaux d’ambiance.
4. **Lots suivants** : avec chaque étape du jalon 6 (naufrage, machines, créatures, donjons, porte de faille), leurs sons en même temps que le code.
