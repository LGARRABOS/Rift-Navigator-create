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

# Climat : temperature -> foret petrifiee (froid), recifs, champs de cristaux (chaud) ; continents bas -> abime.
ABYSS_BELOW = -0.35
BIOME_POINTS = [
    ('rift_reefs', [-0.15, 0.35]),
    ('petrified_forest', [-1.0, -0.15]),
    ('crystal_fields', [0.35, 1.0]),
]


def point(biome, temperature, continentalness):
    return {'biome': NS + ':' + biome, 'parameters': {
        'temperature': temperature, 'humidity': [-1.0, 1.0], 'continentalness': continentalness,
        'erosion': 0.0, 'weirdness': 0.0, 'depth': 0.0, 'offset': 0.0}}


points = [point(b, t, [ABYSS_BELOW, 1.0]) for b, t in BIOME_POINTS]
points.append(point('abyss', [-1.0, 1.0], [-1.0, ABYSS_BELOW]))

DIMENSION = {
    'type': NS + ':rift',
    'generator': {
        'type': 'minecraft:noise',
        'settings': NS + ':rift',
        'biome_source': {
            'type': NS + ':rift',
            'island_biome': NS + ':crash_island',
            'biomes': {'type': 'minecraft:multi_noise', 'biomes': points},
        },
    },
}

# ---------------------------------------------------------------------------------------------------------------
# Bruits et densite des iles
# ---------------------------------------------------------------------------------------------------------------

NOISES = {
    'island_mask': (-8, [1.0, 1.0, 0.5, 0.25]),
    'island_edge': (-6, [1.0, 0.5]),
    'islets': (-5, [1.0, 0.5]),
    'surface_base': (-10, [1.0, 0.5]),
    'hills': (-7, [1.0, 0.5, 0.25, 0.12]),
    'underside': (-4, [1.0, 0.5]),
    'detail': (-5, [1.0, 0.5, 0.25]),
    'stepping': (-6, [1.0, 0.5, 0.25]),               # iles relais des recifs (~60-120 blocs)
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
    # minecraft:clamp lit son entree sans reference (codec direct) : une reference passe par un add neutre
    if isinstance(a, str):
        a = add(a, 0.0)
    return {'type': 'minecraft:clamp', 'input': a, 'min': lo, 'max': hi}


def fabs(a):
    return {'type': 'minecraft:abs', 'argument': a}


def ref(name):
    return f'{NS}:rift/{name}'


def grad(y0, y1, v0, v1):
    return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}


Y = grad(-64, 320, -64.0, 320.0)


ISLAND_LEVEL = 0.2
ISLET_LEVEL = -0.5
# Recifs (seul biome sans donjon) : iles plus proches pour le debut de partie (demande de Luc du 21 decembre 2026).
# Poids 1 au coeur de la bande de temperature des recifs, 0 hors des recifs et dans l'abime.
REEF_T, REEF_HALF = 0.1, 0.25
REEF_BONUS = 0.05          # les grandes iles des recifs s'elargissent un peu
STEPPING_LEVEL = -0.3      # iles relais dans les gouffres des recifs (seuil du bruit stepping)
TEMPERATURE = {'type': 'minecraft:shifted_noise', 'noise': f'{NS}:rift/temperature', 'xz_scale': 1.0, 'y_scale': 0.0,
               'shift_x': 'minecraft:shift_x', 'shift_y': 0.0, 'shift_z': 'minecraft:shift_z'}
DENSITY = {
    'reefs': {'type': 'minecraft:cache_2d', 'argument': mul(
        clamp(mul(8.0, add(REEF_HALF, mul(-1.0, fabs(add(TEMPERATURE, -REEF_T))))), 0.0, 1.0),
        clamp(mul(8.0, add(flat('continents'), -ABYSS_BELOW)), 0.0, 1.0))},
    'big': add(flat('island_mask'), mul(0.12, flat('island_edge')), -ISLAND_LEVEL,
               mul(REEF_BONUS, ref('reefs')),
               mul(2.0, fmin(add(flat('continents'), -ABYSS_BELOW), 0.0)),
               {'type': f'{NS}:crash_island_mask'}),
    # Ilots seulement dans la bande des cotes (|big| < 1/8, poids w) ; loin des iles w = 0 et le terme vaut -1
    # (sans le w - 1, il valait 0 partout et faisait de la terre partout).
    'coast': clamp(add(1.0, mul(-8.0, fabs(ref('big')))), 0.0, 1.0),
    # Iles relais : seulement dans les recifs (poids r), -1 ailleurs
    'stepping': add(mul(add(flat('stepping'), STEPPING_LEVEL), ref('reefs')), add(ref('reefs'), -1.0)),
    'mask': fmax(fmax(ref('big'), add(mul(add(flat('islets'), ISLET_LEVEL), ref('coast')), add(ref('coast'), -1.0))),
                 ref('stepping')),
    'surface': add(100.0, mul(25.0, flat('surface_base')), mul(30.0, clamp(ref('big'), 0.0, 1.0)),
                   mul(14.0, flat('hills'))),
    'thickness': add(6.0, mul(140.0, clamp(ref('mask'), -1.0, 1.0)),
                     mul(mul(18.0, flat('underside')), clamp(ref('mask'), 0.0, 1.0))),
    'detail': noise('detail', 1.0, 1.5),
}
FINAL = {'type': 'minecraft:interpolated', 'argument': add(
    fmin(add(ref('surface'), mul(-1.0, Y)), add(Y, mul(-1.0, ref('surface')), ref('thickness'))),
    mul(3.0, ref('detail')),
    grad(ISLAND_MIN - 4, ISLAND_MIN + 12, -60.0, 0.0),
    grad(ISLAND_MAX - 12, ISLAND_MAX + 4, 0.0, -60.0),
)}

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
SOIL = {'type': 'minecraft:sequence', 'sequence': [cond(depth('floor'), res(GRASS)), cond(depth('floor', True), res(DIRT))]}
SURFACE_RULE = {'type': 'minecraft:sequence', 'sequence': [
    cond(depth('ceiling', False, 2), res(ABYSS)),
    cond(biome_is('abyss'), {'type': 'minecraft:sequence', 'sequence': [cond(PATCH, SOIL), res(ABYSS)]}),
    cond(biome_is('crystal_fields'), cond(PATCH, SOIL)),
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
    return list(mods) + [{'type': 'minecraft:biome'}]


def surface(count, heightmap='MOTION_BLOCKING', rarity=None):
    mods = []
    if rarity:
        mods.append({'type': 'minecraft:rarity_filter', 'chance': rarity})
    if count != 1:
        mods.append({'type': 'minecraft:count', 'count': count})
    mods += [{'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': heightmap}]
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


def on_soil():
    return {'type': 'minecraft:block_predicate_filter', 'predicate': {
        'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0],
        'blocks': [NS + ':rift_grass_block', NS + ':rift_dirt']}}


def survives(state):
    return {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive', 'state': state}}


def feature(name, ftype, config, placement, configured_name=None):
    cname = configured_name or name
    if cname not in configured:
        configured[cname] = {'type': ftype, 'config': config}
    placed[name] = {'feature': f'{NS}:{cname}', 'placement': in_biome(*placement)}
    return name


def patch(state, tries=32, spread=7, yspread=3):
    return {'tries': tries, 'xz_spread': spread, 'y_spread': yspread, 'feature': {
        'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': simple(state)}},
        'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
            {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
            {'type': 'minecraft:would_survive', 'state': state}]}}]}}


def tree(log, leaves, trunk, foliage, size):
    return {'ignore_vines': True, 'force_dirt': False, 'minimum_size': size,
            'dirt_provider': simple(DIRT), 'trunk_provider': simple(block(log, axis='y')),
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

ORE_TARGETS = lambda state: [  # noqa: E731
    {'target': {'predicate_type': 'minecraft:block_match', 'block': NS + ':riftstone'}, 'state': state},
    {'target': {'predicate_type': 'minecraft:block_match', 'block': NS + ':abyss_stone'}, 'state': state}]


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
R, P, C, A = 'rift_reefs', 'petrified_forest', 'crystal_fields', 'abyss'
ALL = (R, P, C, A)
FEATURES = []


def add_feature(step, name, *biomes):
    FEATURES.append((step, name, biomes))


# Ile de crash : une tuile par tronçon (CrashIslandFeature)
configured['crash_island'] = {'type': f'{NS}:crash_island', 'config': {}}
placed['crash_island'] = {'feature': f'{NS}:crash_island', 'placement': []}
add_feature('raw_generation', 'crash_island', 'crash_island')

add_feature('lakes', feature('rift_water_lake', 'minecraft:lake',
                             {'fluid': simple(block('rift_water', level=0)), 'barrier': simple(STONE)},
                             # Sans in_square : minecraft:lake lit le biome jusqu'a +15 blocs de son origine (gel),
                             # au-dela du tronçon voisin si l'origine est decalee (crash « Requested chunk unavailable »)
                             [{'type': 'minecraft:rarity_filter', 'chance': 5},
                              {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'},
                              {'type': 'minecraft:biome'}]), R, P)
add_feature('local_modifications', feature('crystal_boulder', 'minecraft:forest_rock',
                                           {'state': block('rift_crystal_block')}, surface(2)), C)

ORES = [
    ('ember_crystal_ore', 17, 30),
    ('rift_iron_ore', 9, 22),
    ('rift_copper_ore', 10, 14),
    ('rift_zinc_ore', 9, 12),
    ('rift_gold_ore', 9, 5),
    ('rift_redstone_ore', 8, 7),
    ('rift_lapis_ore', 7, 4),
    ('rich_rift_ore', 5, 3),
]
for name, size, count in ORES:
    add_feature('underground_ores', feature('ore_' + name, 'minecraft:ore', ore(block(name), size),
                                            uniform_height(count)), *ALL)
add_feature('underground_ores', feature('ore_rich_rift_extra', 'minecraft:ore', ore(block('rich_rift_ore'), 6),
                                        uniform_height(8), 'ore_rich_rift_ore'), C)

# Nuages-tremplins et cristaux flottants : blobs de minerai poses dans l'air
add_feature('underground_decoration', feature('rift_clouds', 'minecraft:ore', in_air(block('rift_cloud'), 48),
                                              uniform_height(1, 60, 190, rarity=2)), R, P, C)
add_feature('underground_decoration', feature('floating_crystals', 'minecraft:ore', in_air(block('floating_crystal'), 5),
                                              uniform_height(3, 50, 190)), C, A)

add_feature('fluid_springs', feature('rift_water_spring', 'minecraft:spring_feature', {
    'state': {'Name': NS + ':rift_water', 'Properties': {'falling': 'true'}},
    'requires_block_below': False, 'rock_count': 4, 'hole_count': 1,
    'valid_blocks': [NS + ':riftstone', NS + ':abyss_stone']}, uniform_height(6)), R)

SAPLING = block('rift_sapling', stage=0)
CRYSTAL_SAPLING = block('crystal_sapling', stage=0)
add_feature('vegetal_decoration', feature('rift_tree', 'minecraft:tree', None,
                                          surface(3, 'OCEAN_FLOOR') + [survives(SAPLING)]), R)
add_feature('vegetal_decoration', feature('mist_tree', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=2) + [on_soil()]), R)
add_feature('vegetal_decoration', feature('petrified_tree', 'minecraft:tree', None,
                                          surface(5, 'OCEAN_FLOOR') + [survives(CRYSTAL_SAPLING)]), P)
add_feature('vegetal_decoration', feature('dusk_tree', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=3) + [on_soil()]), P, A)
add_feature('vegetal_decoration', feature('pulse_mushroom', 'minecraft:tree', None,
                                          surface(1, 'OCEAN_FLOOR', rarity=2) + [on_soil()]), A)
add_feature('vegetal_decoration', feature('patch_rift_grass', 'minecraft:random_patch', patch(block('rift_short_grass')),
                                          surface(4)), R, P, C, A)
add_feature('vegetal_decoration', feature('patch_tall_rift_grass', 'minecraft:random_patch',
                                          patch(block('tall_rift_grass', half='lower'), 16), surface(2)), R)
add_feature('vegetal_decoration', feature('patch_rift_berry_bush', 'minecraft:random_patch',
                                          patch(block('rift_berry_bush', age=3), 12, 5, 2), surface(1, rarity=8)), R)
add_feature('vegetal_decoration', feature('patch_mist_bulb', 'minecraft:random_patch',
                                          patch(block('mist_bulb_plant'), 10, 5, 2), surface(1, rarity=6)), R, P)
add_feature('vegetal_decoration', feature('patch_glow_mushroom', 'minecraft:random_patch',
                                          patch(block('glow_mushroom', lit=True), 16, 6, 3), surface(1, rarity=3)), P, A)
add_feature('vegetal_decoration', feature('patch_large_crystal_cluster', 'minecraft:random_patch',
                                          patch(CLUSTER('large'), 12, 5, 2), surface(2)), C)
add_feature('vegetal_decoration', feature('patch_small_crystal_cluster', 'minecraft:random_patch',
                                          patch(CLUSTER('small'), 24, 7, 3), surface(3)), C, P)

# Les arbres deja ecrits gardent leur fichier configured_feature
for existing in ('rift_tree', 'petrified_tree'):
    configured.pop(existing, None)
    placed[existing]['feature'] = f'{NS}:{existing}'
for n in ('mist_tree', 'dusk_tree', 'pulse_mushroom'):
    placed[n]['feature'] = f'{NS}:{n}'
for k in [k for k, v in configured.items() if v.get('config') is None]:
    del configured[k]

# ---------------------------------------------------------------------------------------------------------------
# Biomes
# ---------------------------------------------------------------------------------------------------------------

BIOMES = {
    # nom : (temperature, couleur du ciel, du brouillard, de l'eau, particule, probabilite)
    'rift_reefs': (0.7, 0x7a4fc4, 0x4a3070, 0x8a4ccf, 'minecraft:portal', 0.002),
    'petrified_forest': (0.3, 0x6a5a8c, 0x3c3550, 0x6c58a8, 'minecraft:white_ash', 0.01),
    'crystal_fields': (0.9, 0x9a5ae0, 0x5a3484, 0xa060e0, 'minecraft:portal', 0.006),
    'abyss': (0.1, 0x2a1840, 0x170d24, 0x4a2a78, 'minecraft:reverse_portal', 0.012),
    'crash_island': (0.7, 0x7a4fc4, 0x4a3070, 0x8a4ccf, 'minecraft:portal', 0.002),
}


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
        },
        'spawners': {},
        'spawn_costs': {},
        'carvers': {},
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
    print(f'{len(NOISES)} bruits, {len(DENSITY)} fonctions, {len(configured)} configured, {len(placed)} placed, '
          f'{len(BIOMES)} biomes')


if __name__ == '__main__':
    main()
