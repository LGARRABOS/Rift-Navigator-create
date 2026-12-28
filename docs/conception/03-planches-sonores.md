# Planches sonores

[← Sommaire](README.md)

> **État : tous ces sons sont dans le mod.** Copie du 27 décembre 2026.
>
> Les pages d’origine avaient un lecteur audio. Ici, chaque numéro mène au fichier Ogg du mod : GitHub ne le joue pas, il faut le télécharger ou l’ouvrir depuis une copie du dépôt. Quand un son a plusieurs variantes, le jeu en tire une au hasard.

Tous sont faits par synthèse, sans enregistrement ni banque de sons. Pour en modifier un, changer son script puis le relancer : [make_sounds.py](../../tools/make_sounds.py) pour la navigation et la voix, [creature_voices](../../tools/creature_voices) pour les créatures et le donjon. Lancer `make_sounds.py` avec `--only`, sinon il réécrit tout `sounds.json`.

## Navigation

| Son | Moment | Caractère | Fichiers |
| --- | --- | --- | --- |
| `generator_charge_start` | Début de la charge | déclic mécanique puis montée électrique | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_start_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_start_2.ogg) |
| `generator_charge_loop` (boucle) | Pendant la charge | bourdonnement ; en jeu, sa hauteur monte avec la charge | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_loop.ogg) |
| `generator_charge_ready` | Charge pleine | accord clair et bref | [1](../../src/main/resources/assets/therift/sounds/navigation/generator_charge_ready.ogg) |
| `jump_countdown` | 10 dernières secondes | bip d'alarme de bord | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_countdown_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_countdown_2.ogg) |
| `rift_warning` | « Asseyez-vous » près de la faille | double bip court, plus aigu | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_warning_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_warning_2.ogg) |
| `rift_open` | Ouverture de la faille de départ | déchirure grave qui s'ouvre d'un coup | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_open_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_open_2.ogg) |
| `rift_ambient` (boucle) | Faille ouverte | grondement qui grince | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_ambient.ogg) |
| `rift_close` | Fermeture de la faille | aspiration puis claquement sourd | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_close_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_close_2.ogg) |
| `jump_depart` | Saut, cellules vidées | aspiration descendante | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_depart_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_depart_2.ogg) |
| `jump_arrive` | Sortie au-dessus de l'ancre | souffle et grondement qui s'éteint | [1](../../src/main/resources/assets/therift/sounds/navigation/jump_arrive_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/jump_arrive_2.ogg) |
| `arrival_siren` | Alerte d'arrivée, à 96 blocs | sirène lointaine ; en jeu, plus aiguë avec la charge | [1](../../src/main/resources/assets/therift/sounds/navigation/arrival_siren.ogg) |
| `arrival_bell` | Alerte d'arrivée | cloche de port, deux coups | [1](../../src/main/resources/assets/therift/sounds/navigation/arrival_bell.ogg) |
| `rift_tear` | Mort d'un passager debout | déchirure brève et violente | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_2.ogg) [3](../../src/main/resources/assets/therift/sounds/navigation/rift_tear_3.ogg) |
| `rift_transit` | Voyageur isolé qui traverse | souffle rapide | [1](../../src/main/resources/assets/therift/sounds/navigation/rift_transit_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/rift_transit_2.ogg) |
| `passage_vortex` (boucle) | Vortex à l'écran (stéréo) | tunnel de vent, tonnerre lointain | [1](../../src/main/resources/assets/therift/sounds/navigation/passage_vortex.ogg) |
| `emitter_beam` (boucle) | Rayon de l'émetteur | sifflement cristallin | [1](../../src/main/resources/assets/therift/sounds/navigation/emitter_beam.ogg) |
| `console_learn` | Clé apprise par la console | carillon de confirmation | [1](../../src/main/resources/assets/therift/sounds/navigation/console_learn_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/console_learn_2.ogg) |
| `anchor_engrave` | Clé gravée sur l'ancre | gravure métallique + tintement | [1](../../src/main/resources/assets/therift/sounds/navigation/anchor_engrave_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/anchor_engrave_2.ogg) |
| `anchor_scan` | Scan avant la pose | ping de sonar avec écho | [1](../../src/main/resources/assets/therift/sounds/navigation/anchor_scan.ogg) |
| `connector_extend` | Bras du connecteur qui sort | vérin pneumatique | [1](../../src/main/resources/assets/therift/sounds/navigation/connector_extend.ogg) |
| `connector_dock` | Amarrage verrouillé | clac métallique | [1](../../src/main/resources/assets/therift/sounds/navigation/connector_dock_1.ogg) [2](../../src/main/resources/assets/therift/sounds/navigation/connector_dock_2.ogg) |
| `charger_work` (boucle) | Chargeur de cellules au travail | grésillement électrique | [1](../../src/main/resources/assets/therift/sounds/navigation/charger_work.ogg) |
| `flywheel_spin` (boucle) | Palier de volant qui tourne | ronronnement grave | [1](../../src/main/resources/assets/therift/sounds/navigation/flywheel_spin.ogg) |

## Cris des neuf créatures paisibles

Version 2, adoucie après le retour de Luc (la première était trop agressive) et gardée « pour le moment ». Aucun vrai cri d’animal, à sa demande. Un premier essai, avec trois propositions A, B et C par créature, a été refusé.

| Créature | Caractère | Cri habituel | Coup reçu | Mort |
| --- | --- | --- | --- | --- |
| Glaneur | Herbivore trapu : petits grognements nasaux contents, reniflements. | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/gleaner_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/gleaner_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/gleaner_death1.ogg) |
| Oiseau des nuages | Sifflements chantés, doux et aigus, en deux ou trois notes. | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/cloud_bird_death1.ogg) |
| Tortue de cristal | Murmure grave et lent, avec un tintement de verre. | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/crystal_turtle_death1.ogg) |
| Poisson | « Bloup » ronds, comme des bulles qui parlent. | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/rift_fish_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_fish_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_fish_death1.ogg) |
| Luciole | Minuscules tintements accordés. | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/firefly_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/firefly_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/firefly_death1.ogg) |
| Phalène prismatique | Battements d'ailes feutrés et petit roucoulement soufflé. | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/prism_moth_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/prism_moth_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/prism_moth_death1.ogg) |
| Planeur des îles | Lézard : trilles grinçants et petits cris rauques. | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/isle_glider_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/isle_glider_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/isle_glider_death1.ogg) |
| Raie | Long « ouou » soufflé, comme un chant lointain, avec écho. | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/rift_ray_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/rift_ray_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/rift_ray_death1.ogg) |
| Baleine des nues | Chant très grave et long, glissements de voyelles, grand écho. | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/sky_whale_ambient4.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sky_whale_hurt2.ogg) | [1](../../src/main/resources/assets/therift/sounds/creature/sky_whale_death1.ogg) |

## Gardien sylvestre et donjon de la forêt

| Son | Qui ou où | Caractère | Fichiers |
| --- | --- | --- | --- |
| Souffle au repos | Gardien sylvestre | Respiration lente et grave d'un très grand arbre, petit craquement de bois. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_ambient3.ogg) |
| Réveil | Gardien sylvestre | Grondement qui monte, bois qui craque, coup sourd puis le cœur de cristal qui s'allume. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_wake.ogg) |
| Coup de poing au sol | Gardien sylvestre | Élan du bras, impact très grave, terre et éclats qui retombent. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_slam1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_slam2.ogg) |
| Balayage du bras | Gardien sylvestre | Souffle d'air large, bois qui grince. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_sweep1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_sweep2.ogg) |
| Racines qui percent | Gardien sylvestre | Grondement sous terre, craquements, sortie des racines. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roots1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roots2.ogg) |
| Essoufflement (cœur ouvert) | Gardien sylvestre | Long soupir qui retombe ; le cœur s'ouvre avec un accord de cristal. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_exhausted.ogg) |
| Coup sur le cœur | Gardien sylvestre | Tintement de cristal clair : on sait qu'on a touché le point faible. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_heart3.ogg) |
| Coup sur l'écorce | Gardien sylvestre | Toc de bois sourd, court : le coup ne sert presque à rien. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_hurt_bark3.ogg) |
| Rugissement | Gardien sylvestre | Voix énorme en « o-a-o », sans aigus agressifs, avec grincement de bois. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_roar.ogg) |
| Pas lourds | Gardien sylvestre | Impact grave et terre, à jouer à chaque pas. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step3.ogg) [4](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_step4.ogg) |
| Mort | Gardien sylvestre | Plainte qui s'effondre, bois qui se brise, chute, éclats de cristal qui s'éteignent. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_death.ogg) |
| Pièce posée dans le mécanisme | Donjon | Clonk de pierre, déclic, petite note. | [1](../../src/main/resources/assets/therift/sounds/dungeon/part_placed1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/part_placed2.ogg) |
| Mécanisme réparé | Donjon | Rouages qui s'enclenchent puis accord montant. | [1](../../src/main/resources/assets/therift/sounds/dungeon/mechanism_repaired.ogg) |
| Battement de charge | Donjon | Pulsation grave en boucle pendant que le mécanisme se remplit d'énergie. | [1](../../src/main/resources/assets/therift/sounds/dungeon/mechanism_charge.ogg) |
| Ouverture de la grande porte | Donjon | Pierre qui frotte pendant 5 s, gros choc à la fin, deux notes. | [1](../../src/main/resources/assets/therift/sounds/dungeon/door_open.ogg) |
| Musique du combat | Juggernaut, Scott Buckley (CC BY 4.0) | « Juggernaut » de Scott Buckley, CC BY 4.0, en boucle pendant le combat. | [1](../../src/main/resources/assets/therift/sounds/music/forest_boss.ogg) |
| Voix à la première entrée | Voix du boss final | Sans paroles : les phrases s’affichent à l’écran. | [1](../../src/main/resources/assets/therift/sounds/dimension/voice_1.ogg) [2](../../src/main/resources/assets/therift/sounds/dimension/voice_2.ogg) [3](../../src/main/resources/assets/therift/sounds/dimension/voice_3.ogg) |
| Cri habituel | Golem d'écorce | Petit grognement de bois, grincement. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_ambient1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/bark_golem_ambient2.ogg) |
| Coup reçu | Golem d'écorce | Toc de bois et grognement court. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_hurt1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/bark_golem_hurt2.ogg) |
| Mort | Golem d'écorce | Il s'effondre en morceaux. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_death.ogg) |
| Apparition | Golem d'écorce | Il sort du sol : terre, craquements, bois qui se redresse. | [1](../../src/main/resources/assets/therift/sounds/creature/bark_golem_spawn.ogg) |
| Verrouillage | Arène | Les racines claquent la porte. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_lock.ogg) |
| Déverrouillage | Arène | Les racines se retirent, petite note. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_unlock.ogg) |
| Compte à rebours | Arène | Coup grave et court, répété avant le verrouillage. | [1](../../src/main/resources/assets/therift/sounds/dungeon/arena_warning.ogg) |
| Il s'enracine (coque de cristal) | Gardien sylvestre | Grondement, racines, accord de cristal qui se forme. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_immortal.ogg) |
| Coup sur la coque | Gardien sylvestre | Toc vitreux sans effet. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_hit3.ogg) |
| Coque brisée | Gardien sylvestre | Choc, éclats de cristal qui descendent. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_shield_break.ogg) |
| Note 1 (sol) | Énigmes |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_1.ogg) |
| Note 2 (si) | Énigmes |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_2.ogg) |
| Note 3 (ré) | Énigmes |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_3.ogg) |
| Note 4 (sol aigu) | Énigmes |  | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_note_4.ogg) |
| Pierre qui pivote | Énigmes | Frottement et clonk. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_turn1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_turn2.ogg) |
| Erreur | Énigmes | Deux notes graves qui descendent, sans buzzer. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_wrong.ogg) |
| Énigme résolue | Énigmes | Les quatre notes, puis un accord. | [1](../../src/main/resources/assets/therift/sounds/dungeon/puzzle_solved.ogg) |
| Brasero qui s'allume | Ambiance | Souffle de flamme et crépitement. | [1](../../src/main/resources/assets/therift/sounds/dungeon/brazier_light1.ogg) [2](../../src/main/resources/assets/therift/sounds/dungeon/brazier_light2.ogg) |
| Puits | Ambiance | Souffle grave et grincements, en boucle de 12 s, en stéréo. | [1](../../src/main/resources/assets/therift/sounds/dungeon/well_ambient.ogg) |
| Critique sur le cœur ouvert | Gardien sylvestre | Cristal qui se fend net, grave court, résonance aiguë qui retombe vite. Une quinte au-dessus du coup simple. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_heart3.ogg) |
| Critique sur l'écorce | Gardien sylvestre | Bois pétrifié qui craque sec, plus fort que le coup simple, petit éclat de cristal. | [1](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark1.ogg) [2](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark2.ogg) [3](../../src/main/resources/assets/therift/sounds/creature/sylvan_guardian_crit_bark3.ogg) |

## Musiques

Toutes de Scott Buckley, licence CC BY 4.0. Crédits : [CREDITS.md](../../CREDITS.md).

| Où | Morceau | Fichier |
| --- | --- | --- |
| Abîme | Katabasis I | [1](../../src/main/resources/assets/therift/sounds/music/abyss.ogg) |
| Île de crash | The Spaces Between | [1](../../src/main/resources/assets/therift/sounds/music/crash_island.ogg) |
| Récifs et îles ordinaires | Aurora | [1](../../src/main/resources/assets/therift/sounds/music/reefs.ogg) |
| Écran titre | Celestial | [1](../../src/main/resources/assets/therift/sounds/music/title.ogg) |
| Combat du Gardien | Juggernaut | [1](../../src/main/resources/assets/therift/sounds/music/forest_boss.ogg) |
