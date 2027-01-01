#!/usr/bin/env python3
"""Generates the data of The Rift dimension (milestone 6a): python tools/make_rift_world.py

Writes into src/main/resources/data/therift/:
- dimension_type/rift.json, dimension/rift.json (dimension therift:rift);
- worldgen/noise/rift/*.json, worldgen/density_function/rift/*.json, worldgen/noise_settings/rift.json: floating
  riftstone islands between Y 40 and Y 200 in the void, two levels (large low islands, small high islands), rare in
  the abyss; the crash island is set aside by the function therift:crash_island_mask (Java);
- worldgen/biome/*.json: floating reefs, petrified forest, crystal fields, abyss, and the biome of the crash island
  (only the placing of the island, therift:crash_island);
- worldgen/configured_feature, worldgen/placed_feature: trees, plants, crystals, ores, clouds, springs.

Edit this script then run it again, not the JSON files. Features shared by several biomes keep the same order in each
step (FEATURES below): otherwise Minecraft refuses the world ("Feature order cycle").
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
    # No day or night: the rift pulses (RiftPulse, sky and light on the client)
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

# Biomes (the team's decision of 21 December 2026): all ordinary islands are floating reefs; the petrified
# forest, the crystal fields and the abyss are very large islands (~800 blocks, like the crash island), one every
# 2,048 blocks or so, biome drawn at random (GiantIslands.java).
DIMENSION = {
    'type': NS + ':rift',
    'generator': {
        'type': 'minecraft:noise',
        'settings': NS + ':rift',
        # the ordinary islands (rift_isles) have the ground of the crash island (rift grass and dirt); the reefs, the petrified
        # forest, the crystal fields and the abyss are very large islands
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
# Noises and density of the islands
# ---------------------------------------------------------------------------------------------------------------

NOISES = {
    'island_mask': (-7, [1.0, 1.0, 0.5, 0.25]),       # plan of the ordinary islands (~128 blocks; -8 = too large)
    'island_broad': (-8, [1.0, 0.7, 0.5, 0.25]),      # plan of the large ordinary islands, dosed by WorldCharacter
    'island_edge': (-5, [1.0, 0.5]),                  # jagged edges of the large islands
    'islets': (-4, [1.0, 0.5]),                       # islets, only near the edges of the large islands
    'surface_base': (-10, [1.0, 0.5]),                # average height of the islands (~1,000 blocks)
    'hills': (-7, [1.0, 0.5, 0.25, 0.12]),            # hills on the islands
    'peaks': (-6, [1.0, 0.6, 0.3]),                   # mounds and peaks of the ordinary islands (~64 blocks)
    'underside': (-4, [1.0, 0.5]),                    # underside in stalactites
    'underside_big': (-6, [1.0, 0.6, 0.3]),           # large lobes under the very large islands (~64 blocks)
    'detail': (-5, [1.0, 0.5, 0.25]),                 # 3D relief (overhangs, jagged edges)
    'continents': (-9, [1.0, 0.5, 0.25]),             # abyss zones (~512 blocks)
    'temperature': (-9, [1.0, 0.6, 0.3]),             # biomes
    'vegetation': (-8, [1.0, 0.5]),
    'surface_patch': (-4, [1.0, 0.5]),                # patches of grass on the stone (abyss, crystal fields)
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
    # minecraft:clamp does not accept a reference as input: go through an add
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

# Style A (the team's choice of 21 December 2026, after a first version judged too close to the End): large islands
# of 200 to 500 blocks, thick, separated by wide chasms, a few islets only near their edges.
# Everything is in blocks: the density is min(surface - y, y - underside), positive between the two.
# Ordinary islands brought closer (asked by the team on 21 December 2026, to move around more easily at the start):
# lower threshold and relay islets more numerous and further from the coasts (0.2 / -0.5 / 8: 33% of land, chasms of
# 100 to 400 blocks).
ISLAND_LEVEL = 0.15           # threshold of the plan of the ordinary islands (higher = less land)
ISLET_LEVEL = -0.4            # threshold of the islets (higher = more islets)
COAST_REACH = 5.0             # the islets go up to |big| < 1 / COAST_REACH from the coast
DENSITY = {
    # plan of the islands (> 0 on the island); the crash island makes it drop within its bounds
    # very large islands (GiantIslands.java): 1 at the centre, 0 on the coast, -1 far away
    'giant': {'type': f'{NS}:giant_islands'},
    # relief specific to each kind of very large island (GiantTerrain.java): weight 0..1, surface, sharp offset
    'giant_weight': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'weight'}},
    'giant_surface': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'surface'}},
    'giant_sharp': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:giant_terrain', 'field': 'sharp'}},
    # character of the ordinary islands, per world and per region (WorldCharacter.java): land, height, relief
    **{f'character_{f}': {'type': 'minecraft:cache_2d', 'argument': {'type': f'{NS}:world_character', 'field': f}}
       for f in ('land', 'narrow', 'broad', 'height', 'relief')},
    # ordinary islands, kept ~150 blocks away from the very large islands, then merged with them
    'big': fmax(add(mul(ref('character_narrow'), flat('island_mask')), mul(ref('character_broad'), flat('island_broad')), mul(0.12, flat('island_edge')), -ISLAND_LEVEL, ref('character_land'),
                    mul(-3.0, fmax(add(ref('giant'), 0.3), 0.0)),
                    {'type': f'{NS}:crash_island_mask'}),
                mul(0.8, ref('giant'))),
    # 1 on the coast of a large island, 0 a few dozen blocks away
    'coast': clamp(add(1.0, mul(-COAST_REACH, fabs(ref('big')))), 0.0, 1.0),
    # islets: only near the coasts (far from the coasts, the term is -1: no land)
    'mask': fmax(ref('big'), add(mul(add(flat('islets'), ISLET_LEVEL), ref('coast')), ref('coast'), -1.0)),
    # surface: average level 100 +/- 25, domed towards the middle of the islands, hills
    # on the very large islands, mixed with the surface of GiantTerrain
    'surface': add(mul(add(100.0, mul(25.0, flat('surface_base')), ref('character_height'), mul(30.0, clamp(ref('big'), 0.0, 1.0)),
                           mul(ref('character_relief'), add(mul(20.0, flat('hills')),
                           # mounds and peaks (asked by the team on 22/12/2026: "lacks relief, it looks flat"),
                           # only inside the islands
                           mul(mul(34.0, clamp(add(flat('peaks'), -0.2), 0.0, 1.0)),
                               clamp(mul(5.0, ref('big')), 0.0, 1.0))))),
                       add(1.0, mul(-1.0, ref('giant_weight')))),
                   mul(ref('giant_weight'), ref('giant_surface'))),
    # thickness: 6 blocks at the edge, up to 140 in the middle (cone-shaped underside), stalactites
    # ; very large islands (asked by the team on 23/12/2026: "only the centre has depth"): thick underside from the
    # first quarter of the radius, in large lobes and spikes, on top of the central cone (0 outside the very large islands)
    'giant_under': clamp(mul(6.0, ref('giant')), 0.0, 1.0),
    # irregular bottom of the very large islands (Y 18 to 64 or so) instead of the flat cut at Y 40
    'giant_floor': add(46.0, mul(-18.0, flat('underside_big')), mul(-10.0, fabs(flat('underside')))),
    'thickness': fmin(add(6.0, mul(140.0, clamp(ref('mask'), -1.0, 1.0)),
                          mul(mul(18.0, flat('underside')), clamp(ref('mask'), 0.0, 1.0)),
                          mul(ref('giant_under'), add(34.0, mul(26.0, flat('underside_big')),
                                                      mul(14.0, fabs(flat('underside')))))),
                      add(ref('surface'), mul(-1.0, ref('giant_floor')),
                          mul(1000.0, add(1.0, mul(-1.0, ref('giant_under')))))),
    'detail': noise('detail', 1.0, 1.5),
    # rock added under the dungeons (DungeonRock.java), none elsewhere
    'dungeon_rock': {'type': f'{NS}:dungeon_rock'},
}
# the sharp offset of the very large islands (needles, steps, chasms) stays out of the interpolation
FINAL = add({'type': 'minecraft:interpolated', 'argument': fmax(ref('dungeon_rock'), add(
    fmin(add(ref('surface'), mul(-1.0, Y)), add(Y, mul(-1.0, ref('surface')), ref('thickness'))),
    mul(3.0, ref('detail')),
    # bottom cut: Y 40 for the ordinary islands, Y 12 under the very large islands (their irregular bottom goes lower)
    mul(add(1.0, mul(-1.0, ref('giant_under'))), grad(ISLAND_MIN - 4, ISLAND_MIN + 12, -60.0, 0.0)),
    mul(ref('giant_under'), grad(8, 20, -60.0, 0.0)),
    grad(ISLAND_MAX - 12, ISLAND_MAX + 4, 0.0, -60.0),
))}, ref('giant_sharp'))

# Surface: rift grass and dirt; abyss stone under the islands and in the abyss (with patches of grass);
# bare riftstone with patches of grass in the crystal fields.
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


# Identity of the biomes (illustrations approved by the team on 21 December 2026; they take precedence over earlier choices):
# reefs = golden moss on rift dirt, mossy underside; forest = ash (ash gravel in patches) on
# slate; fields = crystal sand on sandstone, rock in pink / white / mauve strata of 3 blocks; abyss = abyss
# moss (veined in patches) on abyss stone, glowing cracked stone in patches. The team's rift grass
# stays the ground of the crash island, the village and the ordinary islands (rift_isles, default rule).
GOLDEN_MOSS = block('golden_moss_block')
SLATE = block('rift_slate', axis='y')
BANDS = [block('pink_banded_stone'), block('white_banded_stone'), block('banded_stone'), block('mauve_banded_stone'),
         block('white_banded_stone'), block('banded_stone')]
STRATA = {'type': 'minecraft:sequence', 'sequence': [
    cond(y_below(y + 3), res(BANDS[i % len(BANDS)])) for i, y in enumerate(range(ISLAND_MIN - 4, ISLAND_MAX + 8, 3))]}
SOIL = soil(GRASS, DIRT)
# steep slopes (north and east faces): the rock shows under the grass or moss
STEEP = {'type': 'minecraft:steep'}
MOSSY = block('mossy_riftstone')
SURFACE_RULE = {'type': 'minecraft:sequence', 'sequence': [
    cond(biome_is('rift_reefs'), {'type': 'minecraft:sequence', 'sequence': [
        cond(depth('ceiling', False, 2), res(MOSSY)),
        cond(STEEP, cond(depth('floor', True), res(MOSSY))),
        # old seabed (the team's decisions of 27/12/2026): reef sandstone under the soil; shores and seas: ReefSea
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
# Features (configured_feature + placed_feature)
# ---------------------------------------------------------------------------------------------------------------

configured = {}
placed = {}


def in_biome(*mods):
    # nothing in the underground bounds of a dungeon: clouds, clusters, ores... spilled into it from the neighbouring
    # chunks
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
    """Hanging plant under the islands (roots, tendrils): looks for a ceiling above a point of air."""
    config = {'direction': 'down', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
              'prioritize_tip': True, 'layers': [
                  {'height': {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_inclusive': hi},
                   'provider': simple(block(body))},
                  {'height': 1, 'provider': simple(block(head, age=25))}]}
    # the underside of the very large islands goes down to the bottom of the slice (Y 40): search below as well
    placement = uniform_height(count, ISLAND_MIN - 24) + [
        {'type': 'minecraft:environment_scan', 'direction_of_search': 'up', 'max_steps': 32,
         # full face, like the plant's survival rule: "solid" accepts leaves, from which they fell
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
        # carpet: a carpet holds on anything, even on grass; we require the right ground below (seen by the team)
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

# New trees (the rift and petrified trees already exist, see worldgen/configured_feature)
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
# Giant pulsing mushroom: pulsing mushroom stem, round cap
configured['pulse_mushroom'] = {'type': 'minecraft:tree', 'config': {
    'ignore_vines': True, 'force_dirt': False, 'minimum_size': TWO_LAYERS,
    'dirt_provider': simple(ABYSS), 'trunk_provider': simple(block('pulse_mushroom_stem')),
    'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': 4, 'height_rand_a': 3, 'height_rand_b': 0},
    'foliage_provider': simple(block('pulse_mushroom_block', lit=True)),
    'foliage_placer': {'type': 'minecraft:blob_foliage_placer', 'radius': 3, 'offset': 1, 'height': 2},
    'decorators': []}}

# Petrified forest: leafless bone trees, crystal shards at the end of the branches; petrified giants (2 x 2, ~30 blocks)
ASH = block('rift_ash')
configured['bone_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'bone_log', block('cyan_crystal_block'),
    {'type': 'minecraft:forking_trunk_placer', 'base_height': 5, 'height_rand_a': 3, 'height_rand_b': 2},
    {'type': 'minecraft:random_spread_foliage_placer', 'radius': 2, 'offset': 0, 'foliage_height': 2,
     'leaf_placement_attempts': 6},
    TWO_LAYERS, ASH)}
configured['giant_petrified_tree'] = {'type': 'minecraft:tree', 'config': tree(
    'petrified_log', block('crystal_leaves', distance=7, persistent=False, waterlogged=False),
    # 2 x 2 trunk with branches, tight crystal tufts at the end of the branches and at the top (before: scattered crystal
    # blocks floating far from the trunk, seen in game by the team on 22/12/2026)
    {'type': 'minecraft:mega_jungle_trunk_placer', 'base_height': 22, 'height_rand_a': 6, 'height_rand_b': 4},
    {'type': 'minecraft:jungle_foliage_placer', 'radius': 2, 'offset': 0, 'height': 2},
    {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 1, 'upper_size': 2}, ASH)}
# Abyss: giant crimson pulsing mushrooms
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

# All the entries, in the order of their step; (step, name, biomes)
STEPS = ['raw_generation', 'lakes', 'local_modifications', 'underground_structures', 'surface_structures',
         'strongholds', 'underground_ores', 'underground_decoration', 'fluid_springs', 'vegetal_decoration',
         'top_layer_modification']
R, P, C, A, I = 'rift_reefs', 'petrified_forest', 'crystal_fields', 'abyss', 'rift_isles'
ALL = (R, P, C, A, I)
FEATURES = []


def add_feature(step, name, *biomes):
    FEATURES.append((step, name, biomes))


# Crash island: one tile per chunk (CrashIslandFeature)
configured['crash_island'] = {'type': f'{NS}:crash_island', 'config': {}}
placed['crash_island'] = {'feature': f'{NS}:crash_island', 'placement': []}
add_feature('raw_generation', 'crash_island', 'crash_island')

add_feature('lakes', feature('rift_water_lake', 'minecraft:lake',
                             {'fluid': simple(block('rift_water', level=0)), 'barrier': simple(STONE)},
                             surface(1, 'WORLD_SURFACE_WG', rarity=5, spread=False)), P, I)  # lake: reads the biome 15 blocks away, no in_square
add_feature('local_modifications', feature('crystal_boulder', 'minecraft:forest_rock',
                                           {'state': block('rift_crystal_block')}, surface(2)), C)

# Ores per island, according to difficulty (asked by the team on 22/12/2026: a progression curve). Chosen order:
# ordinary islands (start: fuel, iron, copper, zinc for Create) < reefs (gold, lapis) < petrified forest
# (redstone, a lot of iron) < crystal fields (lapis, gold, first rich rift ore) < abyss (rich rift ore in large
# veins, gold, redstone). Number of veins per chunk, 0 = absent from the biome.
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
# Visible veins (asked by the team on 22/12/2026: ores in the caves and on the contours of the islands): a share
# of the veins is placed against the air by therift:exposed_ore (walls, ceilings and floors of the caves, cliffs, underside of the
# islands), the rest hidden in the rock. The early ores are exposed over the whole height of the islands, the others
# lower down (lower half and underside of the islands).
ORE_EXPOSED_SHARE = 0.3  # 0.65 on 22/12: too much ore in the caves (the team, 23/12)
ORE_TOTAL_GIANT = 0.42  # giant islands: more caves, therefore more walls
ORE_TOTAL = 0.55  # all the veins x 0.55 (same request; measured: 12-18 visible blocks per chunk)
ORE_EXPOSED_TRIES = 1.6  # more attempts than wanted veins: about one attempt in three finds no air
ORE_EXPOSED_TRIES_BIOME = {}  # (reefs at 3 on 22/12, unnecessary since there are more caves)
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
# abyss: extra large veins of rich rift ore
add_feature('underground_ores', feature('ore_rich_rift_extra', 'minecraft:ore', ore(block('rich_rift_ore'), 8),
                                        uniform_height(6), 'ore_rich_rift_extra'), A)

# Springboard clouds: therift:rift_cloud, never level with the ground nor against a relief (the team, 29/12). A minecraft:ore vein is
# placed only if its bottom is under the surface: all the clouds were therefore stuck to the terrain.
CLOUD_CLEARANCE = 14  # air between the ground and the bottom of the cloud
CLOUD_LAND, CLOUD_VOID = 0.24, 0.18  # share of the attempts kept above land and void: 18 to 29 clouds per 256 x 256, as before
CLOUD = {'clearance': CLOUD_CLEARANCE, 'land_chance': CLOUD_LAND, 'void_chance': CLOUD_VOID}
add_feature('underground_decoration', feature('rift_clouds', f'{NS}:rift_cloud', CLOUD, uniform_height(1, 60, 190, rarity=2)), P, C, I)
add_feature('underground_decoration', feature('rift_clouds_reefs', f'{NS}:rift_cloud', CLOUD, uniform_height(1, 60, 190, rarity=3)), R)
# Floating crystals: ore blobs placed in the air
add_feature('underground_decoration', feature('floating_crystals', 'minecraft:ore', in_air(block('floating_crystal'), 5),
                                              uniform_height(3, 50, 190)), C, A)

add_feature('fluid_springs', feature('rift_water_spring', 'minecraft:spring_feature', {
    'state': {'Name': NS + ':rift_water', 'Properties': {'falling': 'true'}},
    'requires_block_below': False, 'rock_count': 4, 'hole_count': 1,
    'valid_blocks': [NS + ':riftstone', NS + ':mossy_riftstone', NS + ':rift_dirt']}, uniform_height(14)), I)
add_feature('fluid_springs', feature('rift_water_spring_reefs', 'minecraft:spring_feature', None,
                                     uniform_height(4), 'rift_water_spring'), R)  # 40 before the seas

SAPLING = block('rift_sapling', stage=0)
REEF_SOIL = ('golden_moss_block', 'rift_grass_block', 'rift_dirt')
add_feature('vegetal_decoration', feature('rift_tree', 'minecraft:tree', None,
                                          surface(3, 'OCEAN_FLOOR') + [on_soil(*REEF_SOIL)]), I)
# reefs: rift_tree and mist_tree in groves, giant corals, pools, kelp (ReefDecorFeature)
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
# Crystal fields: leaning spires (CrystalSpireFeature), open geodes
configured['crystal_spire'] = {'type': f'{NS}:crystal_spire', 'config': {}}
# spires grouped in groves (about half of the island), none elsewhere; CrystalSpireFeature refuses a
# spire less than 7 blocks from another
add_feature('vegetal_decoration', feature('crystal_spire', f'{NS}:crystal_spire', {}, [
    {'type': 'minecraft:noise_threshold_count', 'noise_level': 0.1, 'below_noise': 0, 'above_noise': 3},
    {'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}]), C)
# geodes refused if one of their centres is in air or water (shells floating at the edge of the steps, seen by the team
# on 22/12/2026); partly open when they touch the surface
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
                                           # buried (6 to 9 below the surface): only the top opens; any closer, the shell
                                           # came out of the side of the steps and seemed to float (seen by the team on 22/12/2026)
                                           [{'type': 'minecraft:random_offset', 'xz_spread': 0,
                                             'y_spread': {'type': 'minecraft:uniform', 'min_inclusive': -9,
                                                          'max_inclusive': -6}},
                                            # rock under the whole geode (it extends towards +x, +y, +z from the origin):
                                            # otherwise its shell hung under the thin islands
                                            {'type': 'minecraft:block_predicate_filter', 'predicate': {
                                                'type': 'minecraft:all_of', 'predicates': [
                                                    {'type': 'minecraft:solid', 'offset': [dx, -6, dz]}
                                                    for dx in (0, 6, 12) for dz in (0, 6, 12)]}}]), C)
# Ruins (RuinFeature, asked by the team on 22/12/2026): materials of the biome; cracked dungeon bricks on the
# dungeon islands, like collapsed outposts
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
# The ruins are structures (RuinStructure, asked by the team on 22/12/2026: to find them with /locate structure):
# one structure per type and per biome, worldgen/structure/ruin_<biome>_<type>, and a single structure_set per biome
# (ruins_<biome>, random_spread: one attempt per cell of spacing x spacing chunks, type drawn by weight; if the
# drawn type refuses the place, Minecraft tries the others). A single draw per cell: two ruins are never placed
# in the same spot. Tags therift:ruins (all) and therift:ruins/<biome>.
RUIN_BIOME_NAMES = {I: 'isles', R: 'reefs', P: 'forest', C: 'crystal', A: 'abyss'}
RUIN_STRUCTURES = []  # (name, biome, own fields, spacing)


RUIN_SET_SPACING = {I: 4, R: 6, P: 5, C: 5, A: 5}  # side of the cells, in chunks (zones of 512 x 512, seed 2026)
COMMON_RUIN_WEIGHT = {I: 2, R: 2, P: 3, C: 2, A: 2}


for rname, (rbiomes, rarity, wall, pillar, floor) in RUINS.items():
    for rb in rbiomes:
        RUIN_STRUCTURES.append((f'ruin_{RUIN_BIOME_NAMES[rb]}_common', rb,
                                {'ruin': 'common', 'materials': {'wall': wall, 'pillar': pillar, 'floor': floor}},
                                COMMON_RUIN_WEIGHT[rb]))

# Ruins specific to each biome (BiomeRuinFeature, asked by the team on 22/12/2026: "various ruins to make the biomes more
# alive and unique"). They are structures (see above): type and loot table in their JSON,
# weight in the biome's structure_set (tuned on zones of 512 x 512, seed 2026).
BIOME_RUINS = [
    # type, biomes, weight in the biome's structure_set, loot (None = the ruin's table in the code)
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
# Wrecks and port of the reefs (ReefRuinStructure): too large for RuinStructure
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


# Petrified forest dungeon (step 6f, DungeonStructure.java): one at the centre of each giant forest island
write('worldgen/structure/forest_dungeon.json', {
    'type': f'{NS}:forest_dungeon', 'biomes': [f'{NS}:petrified_forest'], 'step': 'top_layer_modification',  # after clouds, ores and trees: nothing grows inside
    'spawn_overrides': {}, 'terrain_adaptation': 'none'})
write('worldgen/structure_set/forest_dungeon.json', {
    'structures': [{'structure': f'{NS}:forest_dungeon', 'weight': 1}],
    'placement': {'type': f'{NS}:giant_island', 'salt': 72026200}})

# Reef dungeon (step 6f, first dungeon, dimension/reef): one per giant reef island, at the edge, facing the void
write('worldgen/structure/reef_dungeon.json', {
    'type': f'{NS}:reef_dungeon', 'biomes': [f'{NS}:rift_reefs'], 'step': 'top_layer_modification', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
write('worldgen/structure_set/reef_dungeon.json', {
    'structures': [{'structure': f'{NS}:reef_dungeon', 'weight': 1}],
    'placement': {'type': f'{NS}:giant_island', 'salt': 72026210, 'reef_shore': True}})

# Loot of the ruins per biome, following the ore curve (islands < reefs < forest < crystals < abyss), with a
# chance to also draw from the table of the common ruins (machine blueprints)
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

# Natural stone arches (StoneArchFeature; asked by the team on 27/12/2026: nine shapes, stones and plants of each
# biome), as rare as before ("way too many" at 2 in the reefs). The draw is made in Java: share of candidate
# chunks (reefs: three times fewer, between two trials judged too busy then too light by the team), and never two neighbouring chunks; the arch can still be refused for lack of room.
ARCHES = {I: ('isles', 0.22), R: ('reefs', 0.065), P: ('forest', 0.13), C: ('crystal', 0.22), A: ('abyss', 0.18)}
for b, (style, chance) in ARCHES.items():
    add_feature('local_modifications', feature(f'stone_arch_{style}', f'{NS}:stone_arch', {'style': style, 'chance': chance},
                                               surface(1, 'OCEAN_FLOOR_WG')), b)


# Micro-islands (MicroIslandFeature, asked by the team on 23/12/2026: islets between the large islands, at varied
# heights, to cross with grapple and glider; then "way too many, and they look too much alike"). Placed in
# chains of 2 to 5 (cells of 40 blocks, a share chain_chance carries a chain, height and slope drawn from the seed),
# eight shapes drawn in Java (drop, table, needle, ring, twins with a bridge, tilted, rocks, hollow with a
# chest). A single attempt per chunk, the position comes from the chain.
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
# Above the giant islands: at least 22 blocks under the islet, one chance in MICRO_LAND_CHANCE; the ordinary islands
# keep only the void. Around the crash island: separate chains, tighter, up to MICRO_CRASH_RING blocks
# from its cleared edge (never above the area nor the colony, footprint of the tiles read in Java).
MICRO_CHAINS = 0.55
MICRO_LAND_CLEARANCE = 22
MICRO_LAND_CHANCE = 0.35
MICRO_CRASH_RING = 150
MICRO_DRIFT_CHANCE = 0.25  # islets in one piece above the void that drift (navigation/drift/DriftingIslands)
for b, cfg in MICRO_ISLANDS.items():
    name = 'micro_island_' + RUIN_BIOME_NAMES[b]
    cfg = dict(cfg, loot=f'{NS}:chests/rift_ruins/{RUIN_BIOME_NAMES[b]}', chain_chance=MICRO_CHAINS,
               drift_chance=MICRO_DRIFT_CHANCE)
    if b == I:
        cfg["chain_chance"] = 0.95  # ordinary islands: narrow gaps, the coast rule removes many of them
    if b != I:
        cfg.update(land_clearance=MICRO_LAND_CLEARANCE, land_chance=0.23 if b == R else MICRO_LAND_CHANCE)
    add_feature('local_modifications', feature(name, f'{NS}:micro_island', cfg, []), b)
add_feature('local_modifications', feature('micro_island_crash', f'{NS}:micro_island', dict(
    MICRO_ISLANDS[I], loot=f'{NS}:chests/rift_ruins/isles', chain_chance=0.55,
    land_clearance=MICRO_LAND_CLEARANCE, land_chance=0.12, crash_ring=MICRO_CRASH_RING), []), I, 'crash_island')

# Details per biome (23/12/2026): lying giant trunks (forest), terraced lagoons (reefs), veined edges of the
# chasms (abyss)
add_feature('local_modifications', feature('fallen_trunk', f'{NS}:fallen_trunk', {},
                                           surface(1, 'OCEAN_FLOOR_WG', rarity=5)), P)
add_feature('local_modifications', feature('terraced_pools', f'{NS}:terraced_pools', {},
                                           surface(1, 'OCEAN_FLOOR_WG', rarity=10)), R)
add_feature('top_layer_modification', feature('chasm_rim', f'{NS}:chasm_rim', {}, []), A)
# Petrified forest: layers of ash in dunes and in heaps against the obstacles (AshDunesFeature, asked by the team on 27/12/2026)
add_feature('top_layer_modification', feature('ash_dunes', f'{NS}:ash_dunes', {}, []), P)


# Plants and carpets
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

# Hanging plants under the islands and in the chasms
cfg, plc = hanging('hanging_roots', 'hanging_roots_plant', 1, 6, 120)
add_feature('vegetal_decoration', feature('hanging_roots', 'minecraft:block_column', cfg, plc), R, I)
cfg, plc = hanging('abyss_tendrils', 'abyss_tendrils_plant', 2, 10, 60)
add_feature('vegetal_decoration', feature('abyss_tendrils', 'minecraft:block_column', cfg, plc), A)
# Pale lichen on the slate and the trunks of the forest
add_feature('vegetal_decoration', feature('pale_lichen', 'minecraft:multiface_growth', {
    'block': NS + ':pale_lichen', 'search_range': 20, 'chance_of_spreading': 0.5, 'can_place_on_floor': False,
    'can_place_on_ceiling': True, 'can_place_on_wall': True,
    'can_be_placed_on': [NS + ':rift_slate', NS + ':petrified_log', NS + ':bone_log', NS + ':rift_ash']},
    uniform_height(30)), P)

# The trees already written keep their configured_feature file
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
    # name: (temperature, colour of the sky, of the fog, of the water, particle, probability)
    'rift_reefs': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),
    'petrified_forest': (0.3, 0x76808f, 0x5c6573, 0x5a6478, 'minecraft:white_ash', 0.03),
    'crystal_fields': (0.9, 0x58d2cc, 0xe0a0c8, 0x60e0d8, 'minecraft:end_rod', 0.002),
    'abyss': (0.1, 0x1c070a, 0x26090d, 0x5a1020, 'minecraft:crimson_spore', 0.02),
    'crash_island': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),
    'rift_isles': (0.7, 0xc08ad8, 0x9070b8, 0x8a4ccf, 'minecraft:portal', 0.002),        # like the crash island
}


# Music per biome (sound of tools/make_sounds.py; vanilla delays, in ticks). Tracks by Scott Buckley, CC BY 4.0,
# credits in CREDITS.md (the team's decision of 21 December 2026).
MUSIC = {
    'abyss': f'{NS}:dimension.music.abyss',
    'crash_island': f'{NS}:dimension.music.crash_island',
    'rift_reefs': f'{NS}:dimension.music.reefs',
    'rift_isles': f'{NS}:dimension.music.reefs',
}


# Cave networks in the islands (asked by the team on 22/12/2026: islands to explore): Minecraft's cave carvers
# limited to the height of the islands, which dig only the rock and ground of The Rift (tag
# therift:carver_replaceable). More caves in the giant islands, which are thick; none on the crash island.
def cave(probability, y_scale_max=0.9, radius=(0.7, 1.4), y_min=ISLAND_MIN + 6):
    return {'type': 'minecraft:cave', 'config': {
        'probability': probability,
        'y': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': y_min},
              'max_inclusive': {'absolute': ISLAND_MAX - 30}},
        # float providers: upper bound exclusive in 1.21.1 (max_exclusive)
        'yScale': {'type': 'minecraft:uniform', 'min_inclusive': 0.2, 'max_exclusive': y_scale_max},
        'lava_level': {'absolute': -60},
        'replaceable': f'#{NS}:carver_replaceable',
        'horizontal_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': radius[0], 'max_exclusive': radius[1]},
        'vertical_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': 0.8, 'max_exclusive': 1.3},
        'floor_level': {'type': 'minecraft:uniform', 'min_inclusive': -1.0, 'max_exclusive': -0.4}}}


# more caves (asked by the team on 23/12/2026): raised probabilities (0.12 and 0.22 before), and large
# halls in the very large islands (rift_halls), high enough not to pierce their underside
CARVERS = {'rift_caves': cave(0.32), 'rift_caves_giant': cave(0.38, 1.0, (0.9, 1.8)),
           'rift_halls': cave(0.07, 0.75, (2.2, 3.4), ISLAND_MIN + 26)}
CARVERS_BY_BIOME = {I: ('rift_caves',), R: ('rift_caves_giant', 'rift_halls'), P: ('rift_caves_giant', 'rift_halls'),
                    C: ('rift_caves_giant', 'rift_halls'), A: ('rift_caves_giant', 'rift_halls')}
CARVER_REPLACEABLE = ['riftstone', 'abyss_stone', 'rift_dirt', 'rift_grass_block', 'golden_moss_block',
                      'mossy_riftstone', 'rift_slate', 'rift_ash', 'ash_gravel', 'crystal_sand', 'crystal_sandstone',
                      'banded_stone', 'pink_banded_stone', 'white_banded_stone', 'mauve_banded_stone', 'abyss_moss',
                      'veined_abyss_moss', 'cracked_abyss_stone', 'cobbled_riftstone', 'reef_sandstone']


# Creatures per biome (dimension/entity/RiftCreatures): category, creature, weight, minimum and maximum group. The sky
# whale has its own rule (SkyWhale). The crash island has only peaceful creatures.
SPAWNS = {
    # crash island: only what flies (asked by the team on 22 December 2026)
    'crash_island': [('creature', 'rift_ray', 6, 1, 2), ('creature', 'cloud_bird', 4, 1, 2), ('ambient', 'rift_firefly', 8, 2, 4),
                     ('ambient', 'prism_moth', 5, 2, 3), ('ambient', 'isle_glider', 3, 1, 1)],
    'rift_isles': [('creature', 'rift_gleaner', 10, 2, 4), ('creature', 'cloud_bird', 6, 1, 3), ('creature', 'rift_ray', 2, 1, 2),
                   ('ambient', 'rift_firefly', 10, 2, 5), ('ambient', 'prism_moth', 5, 2, 3), ('ambient', 'isle_glider', 3, 1, 1),
                   ('water_ambient', 'rift_fish', 10, 2, 3)],
    # old seabed: its own seven creatures, plus the ray and the sky whale (the team, 27 December 2026)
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
# share of the chunks that receive a group of animals when generated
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
