#!/usr/bin/env python3
"""Genere les donnees de la dimension The Rift (jalon 6a) : python tools/make_rift_world.py

Ecrit dans src/main/resources/data/therift/ :
- dimension_type/rift.json, dimension/rift.json (dimension therift:rift) ;
- worldgen/noise/rift/*.json, worldgen/density_function/rift/*.json, worldgen/noise_settings/rift.json : iles
  flottantes de pierre de faille entre Y 40 et Y 200 dans le vide, deux etages (grandes iles basses, petites iles
  hautes), rares dans l'abime ; l'ile de crash est reservee par la fonction therift:crash_island_mask (Java) ;
- worldgen/biome/*.json : recifs flottants, foret petrifiee, champs de cristaux, abime, et le biome de l'ile de crash
  (seulement la pose de l'ile, therift:crash_island) ;
- worldgen/configured_feature, worldgen/placed_feature : arbres, plantes, cristaux, minerais, nuages, sources.

Modifier ce script puis le relancer, pas les JSON. Les elements communs a plusieurs biomes gardent le meme ordre
dans chaque etape (FEATURES ci-dessous) : sinon Minecraft refuse le monde (« Feature order cycle »).
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'data', 'therift')
NS = 'therift'

MIN_Y, HEIGHT = 0, 256
ISLAND_MIN, ISLAND_MAX = 40, 200


def write(rel, data):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def block(name, **props):
    s = {'Name': name if ':' in name else NS + ':' + name}
    if props:
        s['Properties'] = {k: str(v).lower() if isinstance(v, bool) else str(v) for k, v in props.items()}
    return s


def simple(state):
    return {'type': 'minecraft:simple_state_provider', 'state': state}


# ---------------------------------------------------------------------------------------------------------------
# Dimension
# ---------------------------------------------------------------------------------------------------------------

DIMENSION_TYPE = {
    'ultrawarm': False,
    'natural': False,
    'coordinate_scale': 1.0,
    'has_skylight': True,
    'has_ceiling': False,
    'ambient_light': 0.0,
    # Pas de jour ni de nuit : la faille pulse (RiftPulse, ciel et lumiere cote client)
    'fixed_time': 6000,
    'monster_spawn_light_level': 0,
    'monster_spawn_block_light_limit': 0,
    'piglin_safe': False,
    'bed_works': True,
    'respawn_anchor_works': False,
    'has_raids': False,
    'logical_height': HEIGHT,
    'min_y': MIN_Y,
    'height': HEIGHT,
    'infiniburn': '#minecraft:infiniburn_overworld',
    'effects': NS + ':rift',
}

# Biomes (decision de Luc du 21 decembre 2026) : toutes les iles ordinaires sont des recifs flottants ; la foret
# petrifiee, les champs de cristaux et l'abime sont des tres grandes iles (~800 blocs, comme l'ile de crash), une tous
# les 2 048 blocs environ, biome tire au hasard (GiantIslands.java).
DIMENSION = {
    'type': NS + ':rift',
    'generator': {
        'type': 'minecraft:noise',
        'settings': NS + ':rift',
        # les iles ordinaires (rift_isles) ont le sol de l'ile de crash (herbe et terre de faille) ; les recifs, la foret
        # petrifiee, les champs de cristaux et l'abime sont des tres grandes iles
        'biome_source': {
            'type': NS + ':rift',
            'default_biome': NS + ':rift_isles',
            'island_biome': NS + ':crash_island',
            'forest_biome': NS + ':petrified_forest',
            'crystal_biome': NS + ':crystal_fields',
            'abyss_biome': NS + ':abyss',
            'reefs_biome': NS + ':rift_reefs',
        },
    },
}

# ---------------------------------------------------------------------------------------------------------------
# Bruits et densite des iles
# ---------------------------------------------------------------------------------------------------------------

NOISES = {
    'island_mask': (-7, [1.0, 1.0, 0.5, 0.25]),       # plan des iles ordinaires (~128 blocs ; -8 = trop grandes)
    'island_broad': (-8, [1.0, 0.7, 0.5, 0.25]),      # plan des grandes iles ordinaires, dose par WorldCharacter
    'island_edge': (-5, [1.0, 0.5]),                  # bords decoupes des grandes iles
    'islets': (-4, [1.0, 0.5]),                       # ilots, seulement pres des bords des grandes iles
    'surface_base': (-10, [1.0, 0.5]),                # hauteur moyenne des iles (~1 000 blocs)
    'hills': (-7, [1.0, 0.5, 0.25, 0.12]),            # collines sur les iles
    'peaks': (-6, [1.0, 0.6, 0.3]),                   # buttes et pitons des iles ordinaires (~64 blocs)
    'underside': (-4, [1.0, 0.5]),                    # dessous en stalactites
    'underside_big': (-6, [1.0, 0.6, 0.3]),           # grands lobes sous les tres grandes iles (~64 blocs)
    'detail': (-5, [1.0, 0.5, 0.25]),                 # relief 3D (surplombs, bords dechiquetes)
    'continents': (-9, [1.0, 0.5, 0.25]),             # zones d'abime (~512 blocs)
    'temperature': (-9, [1.0, 0.6, 0.3]),             # biomes
    'vegetation': (-8, [1.0, 0.5]),
    'surface_patch': (-4, [1.0, 0.5]),                # taches d'herbe sur la pierre (abime, champs de cristaux)
}


def noise(name, xz=1.0, y=1.0):
    return {'type': 'minecraft:noise', 'noise': f'{NS}:rift/{name}', 'xz_scale': xz, 'y_scale': y}


def flat(name):
    return {'type': 'minecraft:cache_2d', 'argument': noise(name, 1.0, 0.0)}


def add(*args):
    out = args[0]
    for a in args[1:]:
        out = {'type': 'minecraft:add', 'argument1': out, 'argument2': a}
    return out


def mul(a, b):
    return {'type': 'minecraft:mul', 'argument1': a, 'argument2': b}


def fmax(a, b):
    return {'type': 'minecraft:max', 'argument1': a, 'argument2': b}


def fmin(a, b):
    return {'type': 'minecraft:min', 'argument1': a, 'argument2': b}


def clamp(a, lo, hi):
    # minecraft:clamp n'accepte pas de reference en entree : passer par un add
    if isinstance(a, str):
        a = add(a, 0.0)
    return {'type': 'minecraft:clamp', 'input': a, 'min': lo, 'max': hi}


def fabs(a):
    return {'type': 'minecraft:abs', 'argument': a}


def grad(y0, y1, v0, v1):
    return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}


def ref(name):
    return f'{NS}:rift/{name}'


Y = grad(-64, 320, -64.0, 320.0)

# Style A (choix de Luc du 21 decembre 2026, apres une premiere version jugee trop proche de l'End) : grandes iles
# de 200 a 500 blocs, epaisses, separees par de larges gouffres, quelques ilots seulement pres de leurs bords.
# Tout est en blocs : la densite vaut min(surface - y, y - dessous), positive entre les deux.
# Iles ordinaires rapprochees (demande de Luc du 21 decembre 2026, pour se deplacer plus facilement au debut) :
# seuil plus bas et ilots-relais plus nombreux et plus loin des cotes (0,2 / -0,5 / 8 : 33 % de terre, gouffres de
# 100 a 400 blocs).
ISLAND_LEVEL = 0.15           # seuil du plan des iles ordinaires (plus haut = moins de terre)
ISLET_LEVEL = -0.4            # seuil des ilots (plus haut = plus d'ilots)
COAST_REACH = 5.0             # les ilots vont jusqu'a |big| < 1 / COAST_REACH de la cote
DENSITY = {
    # plan des iles (> 0 sur l'ile) ; l'ile de crash le fait tomber dans son emprise
    # tres grandes iles (GiantIslands.java) : 1 au centre, 0 sur la cote, -1 loin
    'giant': {'type': f'{NS}:giant_islands'},
    # relief propre a chaque sorte de tres grande ile (GiantTerrain.java) : poids 0..1, surface, decalage net
    'giant_weight': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'weight'}},
    'giant_surface': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'surface'}},
    'giant_sharp': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'sharp'}},
    # caractere des iles ordinaires, par monde et par region (WorldCharacter.java) : terre, hauteur, relief
    **{f'character_{f}': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:world_character', 'field': f}}
       for f in ('land', 'narrow', 'broad', 'height', 'relief')},
    # iles ordinaires, ecartees a ~150 blocs des tres grandes iles, puis reunion avec celles-ci
    'big': fmax(add(mul(ref('character_narrow'), flat('island_mask')), mul(ref('character_broad'), flat('island_broad')), mul(0.12, flat('island_edge')), -ISLAND_LEVEL, ref('character_land'),
                    mul(-3.0, fmax(add(ref('giant'), 0.3), 0.0)),
                    {'type': f'{NS}:crash_island_mask'}),
                mul(0.8, ref('giant'))),
    # 1 sur la cote d'une grande ile, 0 a quelques dizaines de blocs de la
    'coast': clamp(add(1.0, mul(-COAST_REACH, fabs(ref('big')))), 0.0, 1.0),
    # ilots : seulement pres des cotes (loin des cotes, le terme vaut -1 : pas de terre)
    'mask': fmax(ref('big'), add(mul(add(flat('islets'), ISLET_LEVEL), ref('coast')), ref('coast'), -1.0)),
    # surface : niveau moyen 100 +/- 25, bombee vers le milieu des iles, collines
    # sur les tres grandes iles, melangee avec la surface de GiantTerrain
    'surface': add(mul(add(100.0, mul(25.0, flat('surface_base')), ref('character_height'), mul(30.0, clamp(ref('big'), 0.0, 1.0)),
                           mul(ref('character_relief'), add(mul(20.0, flat('hills')),
                           # buttes et pitons (demande de Luc du 22/12/2026 : « manque de relief, ca fait plat »),
                           # seulement a l'interieur des iles
                           mul(mul(34.0, clamp(add(flat('peaks'), -0.2), 0.0, 1.0)),
                               clamp(mul(5.0, ref('big')), 0.0, 1.0))))),
                       add(1.0, mul(-1.0, ref('giant_weight')))),
                   mul(ref('giant_weight'), ref('giant_surface'))),
    # epaisseur : 6 blocs au bord, jusqu'a 140 au milieu (dessous en cone), stalactites
    # ; tres grandes iles (demande de Luc du 23/12/2026 : « seul le centre a de la profondeur ») : dessous epais des le
    # premier quart du rayon, en grands lobes et pointes, en plus du cone central (0 hors des tres grandes iles)
    'giant_under': clamp(mul(6.0, ref('giant')), 0.0, 1.0),
    # fond irregulier des tres grandes iles (Y 18 a 64 environ) au lieu de la coupe plate en Y 40
    'giant_floor': add(46.0, mul(-18.0, flat('underside_big')), mul(-10.0, fabs(flat('underside')))),
    'thickness': fmin(add(6.0, mul(140.0, clamp(ref('mask'), -1.0, 1.0)),
                          mul(mul(18.0, flat('underside')), clamp(ref('mask'), 0.0, 1.0)),
                          mul(ref('giant_under'), add(34.0, mul(26.0, flat('underside_big')),
                                                      mul(14.0, fabs(flat('underside')))))),
                      add(ref('surface'), mul(-1.0, ref('giant_floor')),
                          mul(1000.0, add(1.0, mul(-1.0, ref('giant_under')))))),
    'detail': noise('detail', 1.0, 1.5),
    # roche ajoutee sous les donjons (DungeonRock.java), nulle ailleurs
    'dungeon_rock': {'type': f'{NS}:dungeon_rock'},
}
# le decalage net des tres grandes iles (aiguilles, paliers, gouffres) reste hors de l'interpolation
FINAL = add({'type': 'minecraft:interpolated', 'argument': fmax(ref('dungeon_rock'), add(
    fmin(add(ref('surface'), mul(-1.0, Y)), add(Y, mul(-1.0, ref('surface')), ref('thickness'))),
    mul(3.0, ref('detail')),
    # coupe du bas : Y 40 pour les iles ordinaires, Y 12 sous les tres grandes iles (leur fond irregulier descend plus bas)
    mul(add(1.0, mul(-1.0, ref('giant_under'))), grad(ISLAND_MIN - 4, ISLAND_MIN + 12, -60.0, 0.0)),
    mul(ref('giant_under'), grad(8, 20, -60.0, 0.0)),
    grad(ISLAND_MAX - 12, ISLAND_MAX + 4, 0.0, -60.0),
))}, ref('giant_sharp'))

# Surface : herbe et terre de faille ; pierre des abimes sous les iles et dans l'abime (avec des taches d'herbe) ;
# pierre de faille nue avec des taches d'herbe dans les champs de cristaux.
GRASS, DIRT = block('rift_grass_block', snowy=False), block('rift_dirt')
STONE, ABYSS = block('riftstone'), block('abyss_stone')


def cond(test, then):
    return {'type': 'minecraft:condition', 'if_true': test, 'then_run': then}


def res(state):
    return {'type': 'minecraft:block', 'result_state': state}


def biome_is(*names):
    return {'type': 'minecraft:biome', 'biome_is': [NS + ':' + n for n in names]}


def depth(surface, add_depth=False, offset=0):
    return {'type': 'minecraft:stone_depth', 'offset': offset, 'add_surface_depth': add_depth,
            'secondary_depth_range': 0, 'surface_type': surface}


PATCH = {'type': 'minecraft:noise_threshold', 'noise': f'{NS}:rift/surface_patch',
         'min_threshold': 0.05, 'max_threshold': 10.0}
RARE_PATCH = {'type': 'minecraft:noise_threshold', 'noise': f'{NS}:rift/surface_patch',
              'min_threshold': 0.45, 'max_threshold': 10.0}


def soil(top, under):
    return {'type': 'minecraft:sequence', 'sequence': [cond(depth('floor'), res(top)),
                                                       cond(depth('floor', True), res(under))]}


def y_below(y):
    return {'type': 'minecraft:not', 'invert': {'type': 'minecraft:y_above', 'anchor': {'absolute': y},
                                                 'surface_depth_multiplier': 0, 'add_stone_depth': False}}


# Identite des biomes (illustrations validees par Luc le 21 decembre 2026 ; elles priment sur les choix d'avant) :
# recifs = mousse doree sur terre de faille, dessous moussu ; foret = cendre (gravier de cendre par plaques) sur
# ardoise ; champs = sable de cristal sur gres, roche en strates rose / blanc / mauve de 3 blocs ; abime = mousse
# d'abime (veinee par plaques) sur pierre d'abime, pierre fissuree lumineuse par plaques. L'herbe de faille de Luc
# reste le sol de l'ile de crash, du village et des iles ordinaires (rift_isles, regle par defaut).
GOLDEN_MOSS = block('golden_moss_block')
SLATE = block('rift_slate', axis='y')
BANDS = [block('pink_banded_stone'), block('white_banded_stone'), block('banded_stone'), block('mauve_banded_stone'),
         block('white_banded_stone'), block('banded_stone')]
STRATA = {'type': 'minecraft:sequence', 'sequence': [
    cond(y_below(y + 3), res(BANDS[i % len(BANDS)])) for i, y in enumerate(range(ISLAND_MIN - 4, ISLAND_MAX + 8, 3))]}
SOIL = soil(GRASS, DIRT)
# pentes raides (faces nord et est) : la roche affleure sous l'herbe ou la mousse
STEEP = {'type': 'minecraft:steep'}
MOSSY = block('mossy_riftstone')
SURFACE_RULE = {'type': 'minecraft:sequence', 'sequence': [
    cond(biome_is('rift_reefs'), {'type': 'minecraft:sequence', 'sequence': [
        cond(depth('ceiling', False, 2), res(MOSSY)),
        cond(STEEP, cond(depth('floor', True), res(MOSSY))),
        # ancien fond marin (decisions de Luc du 27/12/2026) : gres de recif sous la terre ; rivages et mers : ReefSea
        cond(depth('floor'), res(GOLDEN_MOSS)), cond(depth('floor', False, 2), res(DIRT)),
        cond(depth('floor', False, 7), res(block('reef_sandstone')))]}),
    cond(biome_is('petrified_forest'), {'type': 'minecraft:sequence', 'sequence': [
        cond(depth('floor'), {'type': 'minecraft:sequence', 'sequence': [
            cond(RARE_PATCH, res(block('ash_gravel'))), res(block('rift_ash'))]}),
        cond(depth('floor', True), res(block('rift_ash'))),
        res(SLATE)]}),
    cond(biome_is('crystal_fields'), {'type': 'minecraft:sequence', 'sequence': [
        cond(depth('floor'), res(block('crystal_sand'))),
        cond(depth('floor', True), res(block('crystal_sandstone'))),
        STRATA]}),
    cond(biome_is('abyss'), {'type': 'minecraft:sequence', 'sequence': [
        cond(depth('floor'), {'type': 'minecraft:sequence', 'sequence': [
            cond(RARE_PATCH, res(block('veined_abyss_moss'))), res(block('abyss_moss'))]}),
        cond(depth('ceiling', False, 2), res(ABYSS)),
        cond(RARE_PATCH, res(block('cracked_abyss_stone'))),
        res(ABYSS)]}),
    cond(depth('ceiling', False, 2), res(ABYSS)),
    cond(STEEP, cond(depth('floor', True), res(MOSSY))),
    SOIL,
]}

NOISE_SETTINGS = {
    'sea_level': 0,
    'disable_mob_generation': False,
    'aquifers_enabled': False,
    'ore_veins_enabled': False,
    'legacy_random_source': False,
    'default_block': STONE,
    'default_fluid': block('rift_water', level=0),
    'noise': {'min_y': MIN_Y, 'height': HEIGHT, 'size_horizontal': 1, 'size_vertical': 1},
    'noise_router': {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0,
        'temperature': {'type': 'minecraft:shifted_noise', 'noise': f'{NS}:rift/temperature', 'xz_scale': 1.0,
                        'y_scale': 0.0, 'shift_x': 'minecraft:shift_x', 'shift_y': 0.0, 'shift_z': 'minecraft:shift_z'},
        'vegetation': {'type': 'minecraft:shifted_noise', 'noise': f'{NS}:rift/vegetation', 'xz_scale': 1.0,
                       'y_scale': 0.0, 'shift_x': 'minecraft:shift_x', 'shift_y': 0.0, 'shift_z': 'minecraft:shift_z'},
        'continents': flat('continents'),
        'erosion': 0.0, 'depth': 0.0, 'ridges': 0.0,
        'initial_density_without_jaggedness': 0.0,
        'final_density': FINAL,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0,
    },
    'spawn_target': [],
    'surface_rule': SURFACE_RULE,
}

# ---------------------------------------------------------------------------------------------------------------
# Elements (configured_feature + placed_feature)
# ---------------------------------------------------------------------------------------------------------------

configured = {}
placed = {}


def in_biome(*mods):
    # rien dans l'emprise souterraine d'un donjon : nuages, amas, minerais... y debordaient des troncons voisins
    return list(mods) + [{'type': 'minecraft:biome'}, {'type': f'{NS}:outside_dungeon'}]


def surface(count, heightmap='MOTION_BLOCKING', rarity=None, spread=True):
    mods = []
    if rarity:
        mods.append({'type': 'minecraft:rarity_filter', 'chance': rarity})
    if count != 1:
        mods.append({'type': 'minecraft:count', 'count': count})
    if spread:
        mods.append({'type': 'minecraft:in_square'})
    mods.append({'type': 'minecraft:heightmap', 'heightmap': heightmap})
    return mods


def uniform_height(count, lo=ISLAND_MIN, hi=ISLAND_MAX, rarity=None):
    mods = []
    if rarity:
        mods.append({'type': 'minecraft:rarity_filter', 'chance': rarity})
    mods += [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
             {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform',
                                                           'min_inclusive': {'absolute': lo},
                                                           'max_inclusive': {'absolute': hi}}}]
    return mods


def on_soil(*blocks):
    names = [NS + ':' + b for b in (blocks or ('rift_grass_block', 'rift_dirt', 'golden_moss_block'))]
    return {'type': 'minecraft:block_predicate_filter', 'predicate': {
        'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': names}}


def hanging(head, body, lo, hi, count):
    """Plante pendante sous les iles (racines, vrilles) : cherche un plafond au-dessus d'un point d'air."""
    config = {'direction': 'down', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
              'prioritize_tip': True, 'layers': [
                  {'height': {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_inclusive': hi},
                   'provider': simple(block(body))},
                  {'height': 1, 'provider': simple(block(head, age=25))}]}
    # le dessous des tres grandes iles descend jusqu'au bas de la tranche (Y 40) : chercher aussi en dessous
    placement = uniform_height(count, ISLAND_MIN - 24) + [
        {'type': 'minecraft:environment_scan', 'direction_of_search': 'up', 'max_steps': 32,
         # face pleine, comme la regle de survie de la plante : « solid » accepte les feuilles, d'ou elles tombaient
         'target_condition': {'type': 'minecraft:has_sturdy_face', 'direction': 'down'},
         'allowed_search_condition': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}},
        {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': -1}]
    return config, placement


def survives(state):
    return {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive', 'state': state}}


def feature(name, ftype, config, placement, configured_name=None):
    cname = configured_name or name
    if cname not in configured:
        configured[cname] = {'type': ftype, 'config': config}
    placed[name] = {'feature': f'{NS}:{cname}', 'placement': in_biome(*placement)}
    return name


def patch(state, tries=32, spread=7, yspread=3, on=None):
    preds = [{'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
             {'type': 'minecraft:would_survive', 'state': state}]
    if on:
        # tapis : un tapis tient sur n'importe quoi, meme sur une herbe ; on exige le bon sol dessous (vu par Luc)
        preds.append({'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': [NS + ':' + b for b in on]})
    return {'tries': tries, 'xz_spread': spread, 'y_spread': yspread, 'feature': {
        'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': simple(state)}},
        'placement': [{'type': 'minecraft:block_predicate_filter',
                       'predicate': {'type': 'minecraft:all_of', 'predicates': preds}}]}}


def tree(log, leaves, trunk, foliage, size, dirt=None):
    return {'ignore_vines': True, 'force_dirt': False, 'minimum_size': size,
            'dirt_provider': simple(dirt or DIRT), 'trunk_provider': simple(block(log, axis='y')),
            'trunk_placer': trunk, 'foliage_provider': simple(leaves), 'foliage_placer': foliage, 'decorators': []}


TWO_LAYERS = {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 2}

# Nouveaux arbres (les arbres de faille et petrifies existent deja, voir worldgen/configured_feature)
configured['mist_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'mist_log', block('mist_leaves', distance=7, persistent=False, waterlogged=False),
    {'type': 'minecraft:straight_trunk_placer', 'base_height': 7, 'height_rand_a': 3, 'height_rand_b': 1},
    {'type': 'minecraft:spruce_foliage_placer', 'radius': {'type': 'minecraft:uniform', 'min_inclusive': 2, 'max_inclusive': 3},
     'offset': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 2},
     'trunk_height': {'type': 'minecraft:uniform', 'min_inclusive': 1, 'max_inclusive': 2}},
    {'type': 'minecraft:two_layers_feature_size', 'limit': 2, 'lower_size': 0, 'upper_size': 2})}
configured['dusk_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'dusk_log', block('dusk_leaves', distance=7, persistent=False, waterlogged=False),
    {'type': 'minecraft:dark_oak_trunk_placer', 'base_height': 6, 'height_rand_a': 2, 'height_rand_b': 1},
    {'type': 'minecraft:dark_oak_foliage_placer', 'radius': 0, 'offset': 0},
    {'type': 'minecraft:three_layers_feature_size', 'limit': 1, 'upper_limit': 1, 'lower_size': 0,
     'middle_size': 1, 'upper_size': 1})}
# Champignon pulsant geant : pied de champignon pulsant, chapeau rond
configured['pulse_mushroom'] = {'type': 'minecraft:tree', 'config': {
    'ignore_vines': True, 'force_dirt': False, 'minimum_size': TWO_LAYERS,
    'dirt_provider': simple(ABYSS), 'trunk_provider': simple(block('pulse_mushroom_stem')),
    'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': 4, 'height_rand_a': 3, 'height_rand_b': 0},
    'foliage_provider': simple(block('pulse_mushroom_block', lit=True)),
    'foliage_placer': {'type': 'minecraft:blob_foliage_placer', 'radius': 3, 'offset': 1, 'height': 2},
    'decorators': []}}

# Foret petrifiee : arbres d'os sans feuilles, eclats de cristal au bout des branches ; geants petrifies (2 x 2, ~30 blocs)
ASH = block('rift_ash')
configured['bone_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'bone_log', block('cyan_crystal_block'),
    {'type': 'minecraft:forking_trunk_placer', 'base_height': 5, 'height_rand_a': 3, 'height_rand_b': 2},
    {'type': 'minecraft:random_spread_foliage_placer', 'radius': 2, 'offset': 0, 'foliage_height': 2,
     'leaf_placement_attempts': 6},
    TWO_LAYERS, ASH)}
configured['giant_petrified_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'petrified_log', block('crystal_leaves', distance=7, persistent=False, waterlogged=False),
    # tronc 2 x 2 a branches, touffes de cristal serrees au bout des branches et au sommet (avant : blocs de
    # cristal eparpilles qui flottaient loin du tronc, vu en jeu par Luc le 22/12/2026)
    {'type': 'minecraft:mega_jungle_trunk_placer', 'base_height': 22, 'height_rand_a': 6, 'height_rand_b': 4},
    {'type': 'minecraft:jungle_foliage_placer', 'radius': 2, 'offset': 0, 'height': 2},
    {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 1, 'upper_size': 2}, ASH)}
# Abime : champignons pulsants geants pourpres
configured['crimson_pulse_mushroom'] = {'type': 'minecraft:tree', 'config': {
    'ignore_vines': True, 'force_dirt': False, 'minimum_size': TWO_LAYERS,
    'dirt_provider': simple(ABYSS), 'trunk_provider': simple(block('pulse_mushroom_stem')),
    'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': 8, 'height_rand_a': 5, 'height_rand_b': 0},
    'foliage_provider': simple(block('crimson_pulse_mushroom_block')),
    'foliage_placer': {'type': 'minecraft:blob_foliage_placer', 'radius': 4, 'offset': 1, 'height': 2},
    'decorators': []}}

ORE_HOSTS = ['riftstone', 'abyss_stone', 'rift_slate', 'banded_stone', 'pink_banded_stone', 'white_banded_stone',
             'mauve_banded_stone']
ORE_TARGETS = lambda state: [  # noqa: E731
    {'target': {'predicate_type': 'minecraft:block_match', 'block': NS + ':' + h}, 'state': state} for h in ORE_HOSTS]

def ore(state, size, discard=0.0):
    return {'targets': ORE_TARGETS(state), 'size': size, 'discard_chance_on_air_exposure': discard}


def in_air(state, size):
    return {'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:air'}, 'state': state}],
            'size': size, 'discard_chance_on_air_exposure': 0.0}


CLUSTER = lambda size: block(f'{size}_rift_crystal_cluster', facing='up', waterlogged=False)  # noqa: E731

# Toutes les entrees, dans l'ordre de leur etape ; (etape, nom, biomes)
STEPS = ['raw_generation', 'lakes', 'local_modifications', 'underground_structures', 'surface_structures',
         'strongholds', 'underground_ores', 'underground_decoration', 'fluid_springs', 'vegetal_decoration',
         'top_layer_modification']
R, P, C, A, I = 'rift_reefs', 'petrified_forest', 'crystal_fields', 'abyss', 'rift_isles'
ALL = (R, P, C, A, I)
FEATURES = []


def add_feature(step, name, *biomes):
    FEATURES.append((step, name, biomes))


# Ile de crash : une tuile par tronçon (CrashIslandFeature)
configured['crash_island'] = {'type': f'{NS}:crash_island', 'config': {}}
placed['crash_island'] = {'feature': f'{NS}:crash_island', 'placement': []}
add_feature('raw_generation', 'crash_island', 'crash_island')

add_feature('lakes', feature('rift_water_lake', 'minecraft:lake',
                             {'fluid': simple(block('rift_water', level=0)), 'barrier': simple(STONE)},
                             surface(1, 'WORLD_SURFACE_WG', rarity=5, spread=False)), P, I)  # lac : lit le biome a 15 blocs, pas d'in_square
add_feature('local_modifications', feature('crystal_boulder', 'minecraft:forest_rock',
                                           {'state': block('rift_crystal_block')}, surface(2)), C)

# Minerais par ile, selon la difficulte (demande de Luc du 22/12/2026 : une courbe de progression). Ordre choisi :
# iles ordinaires (depart : combustible, fer, cuivre, zinc pour Create) < recifs (or, lapis) < foret petrifiee
# (redstone, beaucoup de fer) < champs de cristaux (lapis, or, premiere faille riche) < abime (faille riche en gros
# filons, or, redstone). Nombre de filons par tronçon, 0 = absent du biome.
ORE_SIZE = {'ember_crystal_ore': 17, 'rift_iron_ore': 9, 'rift_copper_ore': 10, 'rift_zinc_ore': 9,
            'rift_gold_ore': 9, 'rift_redstone_ore': 8, 'rift_lapis_ore': 7, 'rich_rift_ore': 5}
ORE_COUNTS = {
    #                     I   R   P   C   A
    'ember_crystal_ore': (30, 20, 15, 10, 10),
    'rift_iron_ore':     (22, 18, 26, 12, 10),
    'rift_copper_ore':   (14, 14, 8, 6, 4),
    'rift_zinc_ore':     (12, 12, 10, 6, 4),
    'rift_gold_ore':     (0, 5, 4, 10, 12),
    'rift_redstone_ore': (0, 0, 10, 6, 12),
    'rift_lapis_ore':    (0, 4, 0, 10, 4),
    'rich_rift_ore':     (0, 0, 0, 3, 8),
}
ORE_BIOMES = (I, R, P, C, A)
# Filons visibles (demande de Luc du 22/12/2026 : des minerais dans les grottes et sur les contours des iles) : une part
# des filons est posee contre l'air par therift:exposed_ore (parois, plafonds et sols des grottes, falaises, dessous des
# iles), le reste cache dans la roche. Les minerais du debut sont exposes sur toute la hauteur des iles, les autres
# plus bas (moitie basse et dessous des iles).
ORE_EXPOSED_SHARE = 0.3  # 0,65 le 22/12 : trop de minerai dans les grottes (Luc, 23/12)
ORE_TOTAL_GIANT = 0.42  # iles geantes : plus de grottes, donc plus de parois
ORE_TOTAL = 0.55  # tous les filons x 0,55 (meme demande ; mesure : 12-18 blocs visibles par tronçon)
ORE_EXPOSED_TRIES = 1.6  # plus d'essais que de filons voulus : un essai sur trois environ ne trouve pas d'air
ORE_EXPOSED_TRIES_BIOME = {}  # (recifs a 3 le 22/12, inutile depuis qu'il y a plus de grottes)
ORE_DEEP = ('rift_gold_ore', 'rift_redstone_ore', 'rift_lapis_ore', 'rich_rift_ore')
for name, counts in ORE_COUNTS.items():
    for biome, count in zip(ORE_BIOMES, counts):
        if count:
            count = count * (ORE_TOTAL if biome == I else ORE_TOTAL_GIANT)
            hidden = max(1, round(count * (1 - ORE_EXPOSED_SHARE)))
            exposed = max(1, round(count * ORE_EXPOSED_SHARE * ORE_EXPOSED_TRIES_BIOME.get(biome, ORE_EXPOSED_TRIES)))
            add_feature('underground_ores', feature(f'ore_{name}_{biome}', 'minecraft:ore',
                                                    ore(block(name), ORE_SIZE[name]), uniform_height(hidden),
                                                    'ore_' + name), biome)
            top = 120 if name in ORE_DEEP else ISLAND_MAX
            add_feature('underground_ores', feature(f'exposed_{name}_{biome}', f'{NS}:exposed_ore',
                                                    ore(block(name), ORE_SIZE[name]),
                                                    uniform_height(exposed, ISLAND_MIN, top),
                                                    'exposed_' + name), biome)
# abime : gros filons de faille riche en plus
add_feature('underground_ores', feature('ore_rich_rift_extra', 'minecraft:ore', ore(block('rich_rift_ore'), 8),
                                        uniform_height(6), 'ore_rich_rift_extra'), A)

# Nuages-tremplins : therift:rift_cloud, jamais au ras du sol ni contre un relief (Luc, 29/12). Un filon minecraft:ore ne
# se pose que si son bas est sous la surface : tous les nuages etaient donc colles au terrain.
CLOUD_CLEARANCE = 14  # air entre le sol et le bas du nuage
CLOUD_LAND, CLOUD_VOID = 0.24, 0.18  # part des essais gardes au-dessus de la terre et du vide : 18 a 29 nuages par 256 x 256, comme avant
CLOUD = {'clearance': CLOUD_CLEARANCE, 'land_chance': CLOUD_LAND, 'void_chance': CLOUD_VOID}
add_feature('underground_decoration', feature('rift_clouds', f'{NS}:rift_cloud', CLOUD, uniform_height(1, 60, 190, rarity=2)), P, C, I)
add_feature('underground_decoration', feature('rift_clouds_reefs', f'{NS}:rift_cloud', CLOUD, uniform_height(1, 60, 190, rarity=3)), R)
# Cristaux flottants : blobs de minerai poses dans l'air
add_feature('underground_decoration', feature('floating_crystals', 'minecraft:ore', in_air(block('floating_crystal'), 5),
                                              uniform_height(3, 50, 190)), C, A)

add_feature('fluid_springs', feature('rift_water_spring', 'minecraft:spring_feature', {
    'state': {'Name': NS + ':rift_water', 'Properties': {'falling': 'true'}},
    'requires_block_below': False, 'rock_count': 4, 'hole_count': 1,
    'valid_blocks': [NS + ':riftstone', NS + ':mossy_riftstone', NS + ':rift_dirt']}, uniform_height(14)), I)
add_feature('fluid_springs', feature('rift_water_spring_reefs', 'minecraft:spring_feature', None,
                                     uniform_height(4), 'rift_water_spring'), R)  # 40 avant les mers

SAPLING = block('rift_sapling', stage=0)
REEF_SOIL = ('golden_moss_block', 'rift_grass_block', 'rift_dirt')
add_feature('vegetal_decoration', feature('rift_tree', 'minecraft:tree', None,
                                          surface(3, 'OCEAN_FLOOR') + [on_soil(*REEF_SOIL)]), I)
# recifs : rift_tree et mist_tree en bosquets, coraux geants, mares, varech (ReefDecorFeature)
add_feature('vegetal_decoration', feature('reef_decor', f'{NS}:reef_decor', {}, []), R)
add_feature('vegetal_decoration', feature('dusk_tree', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=3) + [on_soil('rift_grass_block', 'rift_dirt')]), I)
add_feature('vegetal_decoration', feature('petrified_tree', 'minecraft:tree', None,
                                          surface(2, 'OCEAN_FLOOR', rarity=2) + [on_soil('rift_ash', 'ash_gravel')]), P)
add_feature('vegetal_decoration', feature('bone_tree', 'minecraft:tree', None,
                                          surface(3, 'OCEAN_FLOOR') + [on_soil('rift_ash', 'ash_gravel')]), P)
add_feature('vegetal_decoration', feature('giant_petrified_tree', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=6) + [on_soil('rift_ash')]), P)
add_feature('vegetal_decoration', feature('crimson_pulse_mushroom', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=2) + [on_soil('abyss_moss', 'veined_abyss_moss')]), A)
add_feature('vegetal_decoration', feature('pulse_mushroom', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=3) + [on_soil('abyss_moss', 'veined_abyss_moss')]), A)
# Champs de cristaux : fleches penchees (CrystalSpireFeature), geodes ouvertes
configured['crystal_spire'] = {'type': f'{NS}:crystal_spire', 'config': {}}
# fleches groupees en bosquets (la moitie de l'ile environ), aucune ailleurs ; CrystalSpireFeature refuse une
# fleche a moins de 7 blocs d'une autre
add_feature('vegetal_decoration', feature('crystal_spire', f'{NS}:crystal_spire', {}, [
    {'type': 'minecraft:noise_threshold_count', 'noise_level': 0.1, 'below_noise': 0, 'above_noise': 3},
    {'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}]), C)
# geodes refusees si un de leurs centres est dans l'air ou l'eau (coquilles qui flottaient au bord des paliers, vu par Luc
# le 22/12/2026) ; ouvertes en partie quand elles touchent la surface
write('tags/block/geode_invalid_blocks.json', {'values': ['#minecraft:geode_invalid_blocks', 'minecraft:air',
                                                          NS + ':rift_water']})
GEODE = {
    'blocks': {
        'filling_provider': simple({'Name': 'minecraft:air'}),
        'inner_layer_provider': simple(block('cyan_crystal_block')),
        'alternate_inner_layer_provider': simple(block('budding_magenta_crystal')),
        'middle_layer_provider': simple(block('geode_shell')),
        'outer_layer_provider': simple(block('white_banded_stone')),
        'inner_placements': [block('cyan_crystal_cluster', facing='up', waterlogged=False),
                             block('magenta_crystal_cluster', facing='up', waterlogged=False)],
        'cannot_replace': '#minecraft:features_cannot_replace',
        'invalid_blocks': f'#{NS}:geode_invalid_blocks'},
    'layers': {'filling': 1.7, 'inner_layer': 2.2, 'middle_layer': 3.2, 'outer_layer': 4.2},
    'crack': {'generate_crack_chance': 0.95, 'base_crack_size': 2.0, 'crack_point_offset': 2},
    'use_potential_placements_chance': 0.35, 'use_alternate_layer0_chance': 0.083,
    'placements_require_layer0_alternate': True,
    'outer_wall_distance': {'type': 'minecraft:uniform', 'min_inclusive': 4, 'max_inclusive': 6},
    'distribution_points': {'type': 'minecraft:uniform', 'min_inclusive': 3, 'max_inclusive': 4},
    'point_offset': {'type': 'minecraft:uniform', 'min_inclusive': 1, 'max_inclusive': 2},
    'min_gen_offset': -16, 'max_gen_offset': 16, 'noise_multiplier': 0.05, 'invalid_blocks_threshold': 1}
add_feature('local_modifications', feature('crystal_geode', 'minecraft:geode', GEODE,
                                           surface(1, 'OCEAN_FLOOR_WG', rarity=2) +
                                           # enfouies (6 a 9 sous la surface) : seul le haut s'ouvre ; plus pres, la coquille
                                           # sortait au flanc des paliers et semblait flotter (vu par Luc le 22/12/2026)
                                           [{'type': 'minecraft:random_offset', 'xz_spread': 0,
                                             'y_spread': {'type': 'minecraft:uniform', 'min_inclusive': -9,
                                                          'max_inclusive': -6}},
                                            # roche sous toute la geode (elle s'etend vers +x, +y, +z depuis l'origine) :
                                            # sinon sa coquille pendait sous les iles minces
                                            {'type': 'minecraft:block_predicate_filter', 'predicate': {
                                                'type': 'minecraft:all_of', 'predicates': [
                                                    {'type': 'minecraft:solid', 'offset': [dx, -6, dz]}
                                                    for dx in (0, 6, 12) for dz in (0, 6, 12)]}}]), C)
# Ruines (RuinFeature, demande de Luc du 22/12/2026) : materiaux du biome ; briques de donjon fissurees sur les
# iles a donjons, comme des avant-postes ecroules
def weighted(*pairs):
    return {'type': 'minecraft:weighted_state_provider',
            'entries': [{'data': state, 'weight': w} for state, w in pairs]}


RUINS = {
    'isles': ((I, R), 30,
              weighted((block('riftstone_bricks'), 4), (MOSSY, 3), (block('cobbled_riftstone'), 2),
                       (block('small_riftstone_bricks'), 1)),
              simple(block('riftstone_pillar', axis='y')),
              weighted((block('polished_riftstone'), 3), (block('cobbled_riftstone'), 2), (MOSSY, 1))),
    'forest': ((P,), 30,
               weighted((block('forest_dungeon_bricks'), 3), (block('cracked_forest_dungeon_bricks'), 3),
                        (block('rooted_forest_dungeon_bricks'), 1), (block('rift_slate_bricks'), 2)),
               simple(block('forest_dungeon_pillar', axis='y')),
               weighted((block('forest_dungeon_paving'), 2), (block('cobbled_rift_slate'), 1))),
    'crystal': ((C,), 30,
                weighted((block('crystal_dungeon_bricks'), 3), (block('cracked_crystal_dungeon_bricks'), 3),
                         (block('inlaid_crystal_dungeon_bricks'), 1), (block('crystal_sandstone'), 2)),
                simple(block('crystal_dungeon_pillar', axis='y')),
                weighted((block('crystal_dungeon_tiles'), 2), (block('crystal_sandstone'), 1))),
    'abyss': ((A,), 30,
              weighted((block('abyss_dungeon_bricks'), 3), (block('cracked_abyss_dungeon_bricks'), 3),
                       (block('oozing_abyss_dungeon_bricks'), 1), (block('cobbled_abyss_stone'), 2)),
              simple(block('abyss_dungeon_pillar', axis='y')),
              weighted((block('abyss_dungeon_paving'), 2), (block('cracked_abyss_stone'), 1))),
}
# Les ruines sont des structures (RuinStructure, demande de Luc du 22/12/2026 : les trouver avec /locate structure) :
# une structure par type et par biome, worldgen/structure/ruin_<biome>_<type>, et un seul structure_set par biome
# (ruins_<biome>, random_spread : un essai par case de spacing x spacing tronçons, type tire selon les poids ; si le
# type tire refuse l'endroit, Minecraft essaie les autres). Un seul tirage par case : deux ruines ne se posent jamais
# au meme endroit. Tags therift:ruins (toutes) et therift:ruins/<biome>.
RUIN_BIOME_NAMES = {I: 'isles', R: 'reefs', P: 'forest', C: 'crystal', A: 'abyss'}
RUIN_STRUCTURES = []  # (nom, biome, champs propres, espacement)


RUIN_SET_SPACING = {I: 4, R: 6, P: 5, C: 5, A: 5}  # cote des cases, en tronçons (zones de 512 x 512, graine 2026)
COMMON_RUIN_WEIGHT = {I: 2, R: 2, P: 3, C: 2, A: 2}


for rname, (rbiomes, rarity, wall, pillar, floor) in RUINS.items():
    for rb in rbiomes:
        RUIN_STRUCTURES.append((f'ruin_{RUIN_BIOME_NAMES[rb]}_common', rb,
                                {'ruin': 'common', 'materials': {'wall': wall, 'pillar': pillar, 'floor': floor}},
                                COMMON_RUIN_WEIGHT[rb]))

# Ruines propres a chaque biome (BiomeRuinFeature, demande de Luc du 22/12/2026 : « divers ruines pour rendre davantage
# vivants et uniques les biomes »). Ce sont des structures (voir plus haut) : type et table de butin dans leur JSON,
# poids dans le structure_set du biome (reglage sur des zones de 512 x 512, graine 2026).
BIOME_RUINS = [
    # type, biomes, poids dans le structure_set du biome, butin (None = table de la ruine dans le code)
    ('airship_wreck', (I,), 4, None),
    ('camp', (I,), 2, None),
    ('standing_stones', (I,), 3, 'rift_ruins/isles'),
    ('aqueduct', (R,), 5, 'rift_ruins/reefs'),
    ('terrace_shrine', (R,), 4, 'rift_ruins/reefs'),
    ('buried_statue', (R,), 2, 'rift_ruins/reefs'),
    ('watchtower', (P,), 4, 'rift_ruins/forest'),
    ('ossuary', (P,), 2, 'rift_ruins/forest'),
    ('fallen_avenue', (P,), 3, 'rift_ruins/forest'),
    ('graves', (P,), 2, 'rift_ruins/forest'),
    ('obelisk', (C,), 1, 'rift_ruins/crystal'),
    ('observatory', (C,), 4, 'rift_ruins/crystal'),
    ('buried_stair', (C,), 6, 'rift_ruins/crystal'),
    ('geode_altar', (C,), 4, 'rift_ruins/crystal'),
    ('broken_bridge', (A,), 4, 'rift_ruins/abyss'),
    ('oozing_altar', (A,), 2, 'rift_ruins/abyss'),
    ('cages', (A,), 2, 'rift_ruins/abyss'),
    ('palisade', (A,), 2, 'rift_ruins/abyss'),
]
for rtype, rbiomes, rarity, loot in BIOME_RUINS:
    cfg = {'ruin': rtype}
    if loot:
        cfg['loot'] = f'{NS}:chests/{loot}'
    for rb in rbiomes:
        RUIN_STRUCTURES.append((f'ruin_{RUIN_BIOME_NAMES[rb]}_{rtype}', rb, cfg, rarity))

for sname, sbiome, fields, weight in RUIN_STRUCTURES:
    write(f'worldgen/structure/{sname}.json', {
        'type': f'{NS}:ruin', 'biomes': [f'{NS}:{sbiome}'], 'step': 'surface_structures',
        'spawn_overrides': {}, 'terrain_adaptation': 'none', **fields})
for salt, (rb, bname) in enumerate(RUIN_BIOME_NAMES.items()):
    spacing = RUIN_SET_SPACING[rb]
    write(f'worldgen/structure_set/ruins_{bname}.json', {
        'structures': [{'structure': f'{NS}:{n}', 'weight': wt} for n, b, _, wt in RUIN_STRUCTURES if b == rb],
        'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': max(1, spacing // 2),
                      'salt': 72026100 + salt, 'locate_offset': [8, 0, 8]}})
# Epaves et port des recifs (ReefRuinStructure) : trop grands pour RuinStructure
REEF_WRECKS = {'ship': 4, 'whale': 4, 'harbour': 3}
for wreck in REEF_WRECKS:
    write(f'worldgen/structure/reef_{wreck}.json', {
        'type': f'{NS}:reef_ruin', 'biomes': [f'{NS}:rift_reefs'], 'step': 'surface_structures', 'spawn_overrides': {},
        'terrain_adaptation': 'none', 'ruin': wreck})
write('worldgen/structure_set/reef_wrecks.json', {
    'structures': [{'structure': f'{NS}:reef_{w}', 'weight': k} for w, k in REEF_WRECKS.items()],
    'placement': {'type': 'minecraft:random_spread', 'spacing': 9, 'separation': 6, 'salt': 72026150}})
write('tags/worldgen/structure/ruins.json', {'values': [f'{NS}:{n}' for n, *_ in RUIN_STRUCTURES] + [f'{NS}:reef_{w}' for w in REEF_WRECKS]})
for rb, bname in RUIN_BIOME_NAMES.items():
    write(f'tags/worldgen/structure/ruins/{bname}.json',
          {'values': [f'{NS}:{n}' for n, b, *_ in RUIN_STRUCTURES if b == rb]
           + ([f'{NS}:reef_{w}' for w in REEF_WRECKS] if rb == R else [])})


# Donjon de la foret petrifiee (etape 6f, DungeonStructure.java) : un au centre de chaque ile geante de foret
write('worldgen/structure/forest_dungeon.json', {
    'type': f'{NS}:forest_dungeon', 'biomes': [f'{NS}:petrified_forest'], 'step': 'top_layer_modification',  # apres nuages, minerais et arbres : rien ne pousse dedans
    'spawn_overrides': {}, 'terrain_adaptation': 'none'})
write('worldgen/structure_set/forest_dungeon.json', {
    'structures': [{'structure': f'{NS}:forest_dungeon', 'weight': 1}],
    'placement': {'type': f'{NS}:giant_island', 'salt': 72026200}})

# Donjon des recifs (etape 6f, premier donjon, dimension/reef) : un par ile geante de recifs, au bord, tourne vers le vide
write('worldgen/structure/reef_dungeon.json', {
    'type': f'{NS}:reef_dungeon', 'biomes': [f'{NS}:rift_reefs'], 'step': 'top_layer_modification', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
write('worldgen/structure_set/reef_dungeon.json', {
    'structures': [{'structure': f'{NS}:reef_dungeon', 'weight': 1}],
    'placement': {'type': f'{NS}:giant_island', 'salt': 72026210, 'reef_shore': True}})

# Butin des ruines par biome, d'apres la courbe des minerais (iles < recifs < foret < cristaux < abime), avec une
# chance de tirer aussi dans la table des ruines communes (plans de machines)
def loot_entry(item, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item if ':' in item else f'{NS}:{item}', 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count',
                           'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


RUIN_LOOT = {
    'isles': [('ember_crystal', 6, 2, 6), ('minecraft:iron_nugget', 5, 3, 9), ('minecraft:raw_copper', 4, 1, 4),
              ('minecraft:raw_iron', 3, 1, 3), ('rift_berries', 4, 2, 5), ('shard_bread', 3, 1, 3),
              ('minecraft:string', 2, 2, 5)],
    'reefs': [('minecraft:gold_nugget', 5, 3, 9), ('minecraft:lapis_lazuli', 4, 2, 6), ('minecraft:iron_ingot', 3, 1, 3),
              ('ember_crystal', 4, 2, 6), ('lantern_berry', 3, 1, 4), ('mist_bulb', 3, 1, 3)],
    'forest': [('minecraft:redstone', 5, 3, 8), ('minecraft:iron_ingot', 5, 2, 5), ('petrified_bark', 4, 1, 4),
               ('minecraft:bone', 4, 2, 6), ('minecraft:gold_ingot', 2, 1, 2), ('shadow_root', 3, 1, 4)],
    'crystal': [('crystal_shard', 6, 2, 6), ('rift_crystal', 3, 1, 2), ('rift_dust', 4, 1, 4),
                ('minecraft:lapis_lazuli', 4, 3, 8), ('minecraft:gold_ingot', 3, 1, 3), ('raw_rift', 2, 1, 2)],
    'abyss': [('abyss_dust', 5, 2, 5), ('raw_rift', 4, 1, 3), ('minecraft:gold_ingot', 4, 1, 4),
              ('minecraft:redstone', 4, 3, 9), ('rift_alloy_nugget', 3, 2, 6), ('minecraft:diamond', 1, 1, 1)],
}
for lname, entries in RUIN_LOOT.items():
    write(f'loot_table/chests/rift_ruins/{lname}.json', {
        'type': 'minecraft:chest', 'random_sequence': f'{NS}:chests/rift_ruins/{lname}',
        'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6},
                   'entries': [loot_entry(*e) for e in entries]},
                  {'rolls': 1, 'entries': [{'type': 'minecraft:empty', 'weight': 3},
                                           {'type': 'minecraft:loot_table', 'value': f'{NS}:chests/ruin', 'weight': 1}]}]})

# Arches de pierre naturelles (StoneArchFeature ; demande de Luc du 27/12/2026 : neuf formes, pierres et plantes de chaque
# biome), aussi rares qu'avant (« beaucoup trop » a 2 dans les recifs). Le tirage est fait en Java : part des troncons
# candidats (recifs : trois fois moins, entre deux essais juges trop charge puis trop allege par Luc), et jamais deux troncons voisins ; l'arche peut encore etre refusee faute de place.
ARCHES = {I: ('isles', 0.22), R: ('reefs', 0.065), P: ('forest', 0.13), C: ('crystal', 0.22), A: ('abyss', 0.18)}
for b, (style, chance) in ARCHES.items():
    add_feature('local_modifications', feature(f'stone_arch_{style}', f'{NS}:stone_arch', {'style': style, 'chance': chance},
                                               surface(1, 'OCEAN_FLOOR_WG')), b)


# Micro-iles (MicroIslandFeature, demandes de Luc du 23/12/2026 : des ilots entre les grandes iles, a des hauteurs
# variees, pour passer au grappin et au planeur ; puis « beaucoup trop, et elles se ressemblent trop »). Placees en
# chaines de 2 a 5 (cases de 40 blocs, une part chain_chance porte une chaine, hauteur et pente tirees de la graine),
# huit formes tirees en Java (goutte, table, aiguille, anneau, jumeaux avec pont, inclinee, rochers, creuse avec
# coffre). Un seul essai par troncon, la position vient de la chaine.
AIR = {'Name': 'minecraft:air'}
MICRO_ISLANDS = {
    I: dict(top=simple(GRASS), soil=simple(DIRT), stone=weighted((STONE, 3), (MOSSY, 1)),
            plant=weighted((block('rift_short_grass'), 4), (block('rift_berry_bush', age=3), 1), (block('glow_mushroom'), 1),
                           (AIR, 3)),
            trees=[f'{NS}:rift_tree'], tree_chance=0.45, spring_chance=0.15,
            bridge=simple(block('rift_log', axis='x')), hanging=simple(block('hanging_roots'))),
    R: dict(top=simple(GOLDEN_MOSS), soil=simple(DIRT), stone=weighted((MOSSY, 2), (STONE, 2)),
            plant=weighted((block('golden_grass'), 4), (block('golden_reef_flower'), 1), (block('blue_reef_flower'), 1), (AIR, 2)),
            trees=[f'{NS}:mist_tree'], tree_chance=0.45, spring_chance=0.2,
            bridge=simple(block('mist_log', axis='x')), hanging=simple(block('hanging_roots'))),
    P: dict(top=simple(ASH), soil=simple(ASH), stone=simple(SLATE),
            plant=weighted((block('dead_rift_bush'), 2), (block('ash_mushroom'), 1), (AIR, 3)),
            trees=[f'{NS}:bone_tree', f'{NS}:petrified_tree'], tree_chance=0.4, spring_chance=0.0,
            bridge=simple(block('bone_log', axis='x')),
            hanging=simple(block('rift_ivy', up=True, north=False, east=False, south=False, west=False))),
    C: dict(top=simple(block('crystal_sandstone')), soil=simple(block('pink_banded_stone')),
            stone=weighted(*((b, 1) for b in BANDS[:4])),
            plant=weighted((CLUSTER('small'), 2), (CLUSTER('medium'), 1), (AIR, 3)),
            trees=[f'{NS}:crystal_spire'], tree_chance=0.3, spring_chance=0.0,
            bridge=simple(block('cyan_crystal_block')),
            hanging=simple(block('magenta_crystal_cluster', facing='down', waterlogged=False))),
    A: dict(top=simple(block('abyss_moss')), soil=simple(ABYSS), stone=simple(ABYSS),
            plant=weighted((block('black_fern'), 2), (block('red_bulb'), 1), (AIR, 3)),
            trees=[f'{NS}:pulse_mushroom', f'{NS}:crimson_pulse_mushroom'], tree_chance=0.4, spring_chance=0.0,
            bridge=simple(block('pulse_mushroom_stem')), hanging=simple(block('abyss_tendrils'))),
}
# Au-dessus des iles geantes : 22 blocs au moins sous l'ilot, une chance sur MICRO_LAND_CHANCE ; les iles ordinaires
# gardent seulement le vide. Autour de l'ile de crash : chaines a part, plus serrees, jusqu'a MICRO_CRASH_RING blocs
# de son bord degage (jamais au-dessus de l'aire ni de la colonie, empreinte des tuiles lue en Java).
MICRO_CHAINS = 0.55
MICRO_LAND_CLEARANCE = 22
MICRO_LAND_CHANCE = 0.35
MICRO_CRASH_RING = 150
MICRO_DRIFT_CHANCE = 0.25  # ilots d'un seul tenant au-dessus du vide qui derivent (navigation/drift/DriftingIslands)
for b, cfg in MICRO_ISLANDS.items():
    name = 'micro_island_' + RUIN_BIOME_NAMES[b]
    cfg = dict(cfg, loot=f'{NS}:chests/rift_ruins/{RUIN_BIOME_NAMES[b]}', chain_chance=MICRO_CHAINS,
               drift_chance=MICRO_DRIFT_CHANCE)
    if b == I:
        cfg["chain_chance"] = 0.95  # iles ordinaires : vides etroits, la regle de la cote en retire beaucoup
    if b != I:
        cfg.update(land_clearance=MICRO_LAND_CLEARANCE, land_chance=0.23 if b == R else MICRO_LAND_CHANCE)
    add_feature('local_modifications', feature(name, f'{NS}:micro_island', cfg, []), b)
add_feature('local_modifications', feature('micro_island_crash', f'{NS}:micro_island', dict(
    MICRO_ISLANDS[I], loot=f'{NS}:chests/rift_ruins/isles', chain_chance=0.55,
    land_clearance=MICRO_LAND_CLEARANCE, land_chance=0.12, crash_ring=MICRO_CRASH_RING), []), I, 'crash_island')

# Details par biome (23/12/2026) : troncs geants couches (foret), lagons en terrasses (recifs), bords veines des
# gouffres (abime)
add_feature('local_modifications', feature('fallen_trunk', f'{NS}:fallen_trunk', {},
                                           surface(1, 'OCEAN_FLOOR_WG', rarity=5)), P)
add_feature('local_modifications', feature('terraced_pools', f'{NS}:terraced_pools', {},
                                           surface(1, 'OCEAN_FLOOR_WG', rarity=10)), R)
add_feature('top_layer_modification', feature('chasm_rim', f'{NS}:chasm_rim', {}, []), A)
# Foret petrifiee : couches de cendre en dunes et en tas contre les obstacles (AshDunesFeature, demande de Luc du 27/12/2026)
add_feature('top_layer_modification', feature('ash_dunes', f'{NS}:ash_dunes', {}, []), P)


# Plantes et tapis
def plant(name, biomes, count=2, rarity=None, tries=24, spread=6, state=None, on=None):
    add_feature('vegetal_decoration', feature('patch_' + name, 'minecraft:random_patch',
                                              patch(state or block(name), tries, spread, 3, on),
                                              surface(count, rarity=rarity)),
                *biomes)


plant('rift_short_grass', (I,), 6, tries=40)
plant('tall_rift_grass', (I,), 3, tries=20, state=block('tall_rift_grass', half='lower'))
plant('golden_grass', (R,), 7, tries=48)
plant('golden_moss_carpet', (R,), 2, tries=24, on=('golden_moss_block',))
plant('golden_reef_flower', (R,), 1, tries=16)
plant('blue_reef_flower', (R,), 1, tries=16)
plant('golden_lantern_flower', (R,), 1, rarity=2, tries=10)
plant('rift_berry_bush', (R, I), 1, rarity=4, tries=12, spread=5, state=block('rift_berry_bush', age=3))
plant('mist_bulb_plant', (R, I), 1, rarity=6, tries=10, spread=5)
plant('rift_ash_layer', (P,), 4, tries=48, spread=8, state=block('rift_ash_layer', layers=1))
plant('dead_rift_bush', (P,), 2, tries=12)
plant('ash_mushroom', (P,), 1, rarity=2, tries=12)
plant('crystal_sprouts', (C,), 4, tries=32)
plant('cyan_crystal_cluster', (C,), 2, tries=16, state=block('cyan_crystal_cluster', facing='up', waterlogged=False))
plant('magenta_crystal_cluster', (C,), 2, tries=16, state=block('magenta_crystal_cluster', facing='up', waterlogged=False))
plant('large_crystal_cluster', (C,), 1, tries=12, state=CLUSTER('large'))
plant('black_fern', (A,), 4, tries=32)
plant('red_bulb', (A,), 1, rarity=2, tries=12)
plant('abyss_moss_carpet', (A,), 2, tries=20, on=('abyss_moss', 'veined_abyss_moss'))
plant('glow_mushroom', (P, A, I), 1, rarity=3, tries=16, state=block('glow_mushroom', lit=True))

# Plantes pendantes sous les iles et dans les gouffres
cfg, plc = hanging('hanging_roots', 'hanging_roots_plant', 1, 6, 120)
add_feature('vegetal_decoration', feature('hanging_roots', 'minecraft:block_column', cfg, plc), R, I)
cfg, plc = hanging('abyss_tendrils', 'abyss_tendrils_plant', 2, 10, 60)
add_feature('vegetal_decoration', feature('abyss_tendrils', 'minecraft:block_column', cfg, plc), A)
# Lichen pale sur l'ardoise et les troncs de la foret
add_feature('vegetal_decoration', feature('pale_lichen', 'minecraft:multiface_growth', {
    'block': NS + ':pale_lichen', 'search_range': 20, 'chance_of_spreading': 0.5, 'can_place_on_floor': False,
    'can_place_on_ceiling': True, 'can_place_on_wall': True,
    'can_be_placed_on': [NS + ':rift_slate', NS + ':petrified_log', NS + ':bone_log', NS + ':rift_ash']},
    uniform_height(30)), P)

# Les arbres deja ecrits gardent leur fichier configured_feature
for existing in ('rift_tree', 'petrified_tree'):
    configured.pop(existing, None)
    placed[existing]['feature'] = f'{NS}:{existing}'
for n in ('dusk_tree', 'pulse_mushroom', 'bone_tree', 'giant_petrified_tree', 'crimson_pulse_mushroom', 'crystal_spire'):
    placed[n]['feature'] = f'{NS}:{n}'
for k in [k for k, v in configured.items() if v.get('config') is None]:
    del configured[k]

# ---------------------------------------------------------------------------------------------------------------
# Biomes
# ---------------------------------------------------------------------------------------------------------------

BIOMES = {
    # nom : (temperature, couleur du ciel, du brouillard, de l'eau, particule, probabilite)
    'rift_reefs': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),
    'petrified_forest': (0.3, 0x76808f, 0x5c6573, 0x5a6478, 'minecraft:white_ash', 0.03),
    'crystal_fields': (0.9, 0x58d2cc, 0xe0a0c8, 0x60e0d8, 'minecraft:end_rod', 0.002),
    'abyss': (0.1, 0x1c070a, 0x26090d, 0x5a1020, 'minecraft:crimson_spore', 0.02),
    'crash_island': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),
    'rift_isles': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),        # comme l'ile de crash
}


# Musique par biome (son de tools/make_sounds.py ; delais du vanilla, en ticks). Morceaux de Scott Buckley, CC BY 4.0,
# credits dans CREDITS.md (decision de Luc du 21 decembre 2026).
MUSIC = {
    'abyss': f'{NS}:dimension.music.abyss',
    'crash_island': f'{NS}:dimension.music.crash_island',
    'rift_reefs': f'{NS}:dimension.music.reefs',
    'rift_isles': f'{NS}:dimension.music.reefs',
}


# Reseaux de grottes dans les iles (demande de Luc du 22/12/2026 : iles explorables) : carvers de grottes de
# Minecraft limites a la hauteur des iles, qui ne creusent que la roche et le sol de The Rift (tag
# therift:carver_replaceable). Plus de grottes dans les iles geantes, epaisses ; aucune sur l'ile de crash.
def cave(probability, y_scale_max=0.9, radius=(0.7, 1.4), y_min=ISLAND_MIN + 6):
    return {'type': 'minecraft:cave', 'config': {
        'probability': probability,
        'y': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': y_min},
              'max_inclusive': {'absolute': ISLAND_MAX - 30}},
        # fournisseurs de flottants : borne haute exclusive en 1.21.1 (max_exclusive)
        'yScale': {'type': 'minecraft:uniform', 'min_inclusive': 0.2, 'max_exclusive': y_scale_max},
        'lava_level': {'absolute': -60},
        'replaceable': f'#{NS}:carver_replaceable',
        'horizontal_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': radius[0], 'max_exclusive': radius[1]},
        'vertical_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': 0.8, 'max_exclusive': 1.3},
        'floor_level': {'type': 'minecraft:uniform', 'min_inclusive': -1.0, 'max_exclusive': -0.4}}}


# plus de grottes (demande de Luc du 23/12/2026) : probabilites relevees (0,12 et 0,22 avant), et de grandes
# salles dans les tres grandes iles (rift_halls), assez haut pour ne pas percer leur dessous
CARVERS = {'rift_caves': cave(0.32), 'rift_caves_giant': cave(0.38, 1.0, (0.9, 1.8)),
           'rift_halls': cave(0.07, 0.75, (2.2, 3.4), ISLAND_MIN + 26)}
CARVERS_BY_BIOME = {I: ('rift_caves',), R: ('rift_caves_giant', 'rift_halls'), P: ('rift_caves_giant', 'rift_halls'),
                    C: ('rift_caves_giant', 'rift_halls'), A: ('rift_caves_giant', 'rift_halls')}
CARVER_REPLACEABLE = ['riftstone', 'abyss_stone', 'rift_dirt', 'rift_grass_block', 'golden_moss_block',
                      'mossy_riftstone', 'rift_slate', 'rift_ash', 'ash_gravel', 'crystal_sand', 'crystal_sandstone',
                      'banded_stone', 'pink_banded_stone', 'white_banded_stone', 'mauve_banded_stone', 'abyss_moss',
                      'veined_abyss_moss', 'cracked_abyss_stone', 'cobbled_riftstone', 'reef_sandstone']


# Creatures par biome (dimension/entity/RiftCreatures) : categorie, creature, poids, groupe minimal et maximal. La baleine
# des nues a sa propre regle (SkyWhale). L'ile de crash n'a que des creatures paisibles.
SPAWNS = {
    # ile de crash : seulement ce qui vole (demande de Luc du 22 decembre 2026)
    'crash_island': [('creature', 'rift_ray', 6, 1, 2), ('creature', 'cloud_bird', 4, 1, 2), ('ambient', 'rift_firefly', 8, 2, 4),
                     ('ambient', 'prism_moth', 5, 2, 3), ('ambient', 'isle_glider', 3, 1, 1)],
    'rift_isles': [('creature', 'rift_gleaner', 10, 2, 4), ('creature', 'cloud_bird', 6, 1, 3), ('creature', 'rift_ray', 2, 1, 2),
                   ('ambient', 'rift_firefly', 10, 2, 5), ('ambient', 'prism_moth', 5, 2, 3), ('ambient', 'isle_glider', 3, 1, 1),
                   ('water_ambient', 'rift_fish', 10, 2, 3)],
    # ancien fond marin : ses sept creatures a lui, plus la raie et la baleine des nues (Luc, 27 decembre 2026)
    'rift_reefs': [('creature', 'tide_grazer', 10, 2, 4), ('creature', 'mist_seahorse', 5, 1, 2), ('creature', 'coralback_turtle', 4, 1, 1),
                   ('creature', 'rift_ray', 3, 1, 2), ('ambient', 'air_minnow', 10, 5, 9), ('water_creature', 'rift_moray', 10, 1, 1),
                   ('water_ambient', 'reef_angelfish', 10, 2, 4), ('water_ambient', 'lantern_jelly', 7, 1, 3)],
    'petrified_forest': [('creature', 'crystal_turtle', 8, 1, 3), ('ambient', 'rift_firefly', 10, 2, 5),
                         ('monster', 'petrified_sentinel', 6, 1, 1), ('monster', 'crystal_bramble', 5, 1, 1),
                         ('monster', 'bark_larva', 4, 2, 3),
                         ('water_ambient', 'rift_fish', 10, 2, 3)],
    'crystal_fields': [('creature', 'crystal_turtle', 3, 1, 2), ('creature', 'rift_ray', 1, 1, 1),
                       ('monster', 'shard_swarm', 7, 1, 3), ('monster', 'prismatic_strider', 12, 1, 1),
                       ('monster', 'crystal_shooter', 5, 1, 1), ('ambient', 'prism_moth', 10, 2, 4), ('water_ambient', 'rift_fish', 10, 2, 3)],
    'abyss': [('monster', 'abyss_prowler', 7, 1, 1), ('monster', 'void_jelly', 6, 1, 1), ('monster', 'torn_shade', 5, 1, 1),
              ('ambient', 'rift_firefly', 6, 2, 5), ('water_ambient', 'rift_fish', 10, 2, 3)],
}
# part des troncons qui recoivent un groupe d'animaux a leur generation
HERDS = {'crash_island': 0.02, 'petrified_forest': 0.025, 'crystal_fields': 0.025}


def spawners(name):
    out = {}
    for category, creature, weight, lo, hi in SPAWNS[name]:
        out.setdefault(category, []).append({'type': f'{NS}:{creature}', 'weight': weight, 'minCount': lo, 'maxCount': hi})
    return out


def biome_json(name):
    temp, sky, fog, water, particle, prob = BIOMES[name]
    steps = [[] for _ in STEPS]
    for step, feat, biomes in FEATURES:
        if name in biomes:
            steps[STEPS.index(step)].append(f'{NS}:{feat}')
    return {
        'has_precipitation': False,
        'temperature': temp,
        'downfall': 0.4,
        'effects': {
            'sky_color': sky, 'fog_color': fog, 'water_color': water, 'water_fog_color': fog,
            'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
            'particle': {'options': {'type': particle}, 'probability': prob},
            **({'music': {'sound': MUSIC[name], 'min_delay': 12000, 'max_delay': 24000,
                          'replace_current_music': False}} if name in MUSIC else {}),
        },
        'spawners': spawners(name),
        'creature_spawn_probability': HERDS.get(name, 0.05),
        'spawn_costs': {},
        'carvers': {'air': [f'{NS}:{c}' for c in CARVERS_BY_BIOME.get(name, ())]},
        'features': steps,
    }


def main():
    write('dimension_type/rift.json', DIMENSION_TYPE)
    write('dimension/rift.json', DIMENSION)
    for name, (octave, amps) in NOISES.items():
        write(f'worldgen/noise/rift/{name}.json', {'firstOctave': octave, 'amplitudes': amps})
    for name, fn in DENSITY.items():
        write(f'worldgen/density_function/rift/{name}.json', fn)
    write('worldgen/noise_settings/rift.json', NOISE_SETTINGS)
    for name, data in configured.items():
        write(f'worldgen/configured_feature/{name}.json', data)
    for name, data in placed.items():
        write(f'worldgen/placed_feature/{name}.json', data)
    for name in BIOMES:
        write(f'worldgen/biome/{name}.json', biome_json(name))
    for name, data in CARVERS.items():
        write(f'worldgen/configured_carver/{name}.json', data)
    write('tags/block/carver_replaceable.json', {'replace': False, 'values': [f'{NS}:{b}' for b in CARVER_REPLACEABLE]})
    print(f'{len(NOISES)} bruits, {len(DENSITY)} fonctions, {len(configured)} configured, {len(placed)} placed, '
          f'{len(BIOMES)} biomes')


if __name__ == '__main__':
    main()
