"""Creatures des recifs (dimension/entity/ReefCreatures) : lit les .bbmodel de blockbench/creatures et ecrit client/ReefModels.java
(os, cubes, animations), textures, icones, butin, recettes, tags et textes. Lancer depuis la racine :
python tools/make_reef_creatures.py, apres make_creatures.py."""
import json
import math
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'tools'))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402
from blockbench_ik import bake_model  # noqa: E402  (outil de Thibaud)

SRC = ROOT / 'blockbench/creatures'
OUT = ROOT / 'src/main/java/fr/luc/therift/dimension/client/ReefModels.java'
MODELS = ['tide_grazer', 'tide_grazer_baby', 'air_minnow', 'coralback_turtle', 'mist_seahorse', 'lantern_jelly', 'rift_moray', 'reef_angelfish']
NAMES = {'tide_grazer': 'Tide Grazer', 'air_minnow': 'Air Minnow', 'coralback_turtle': 'Coralback Turtle', 'mist_seahorse': 'Mist Seahorse',
         'lantern_jelly': 'Lantern Jelly', 'rift_moray': 'Rift Moray', 'reef_angelfish': 'Reef Angelfish'}
ITEMS = {'raw_tide_grazer': 'Raw Tide Grazer', 'cooked_tide_grazer': 'Cooked Tide Grazer', 'reef_angelfish': 'Raw Reef Angelfish',
         'cooked_reef_angelfish': 'Cooked Reef Angelfish', 'reef_angelfish_bucket': 'Bucket of Reef Angelfish'}


def f(v):
    return f'{round(float(v), 4) + 0.0}F'


def camel(s):
    h, *t = s.split('_')
    return h + ''.join(w.capitalize() for w in t)


def num(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return 0.0


def mesh(m):
    groups = {g['uuid']: g for g in m.get('groups', [])}
    elements = {e['uuid']: e for e in m['elements']}
    out, seen, count = [], set(), [0]
    top = [0.0]

    def box(e, p):
        w = [round(e['to'][i] - e['from'][i], 4) for i in range(3)]
        top[0] = max(top[0], e['to'][1])
        u, v = e.get('uv_offset', [0, 0])
        grow = f", new CubeDeformation({f(e['inflate'])})" if e.get('inflate') else ''
        mirror = '.mirror()' if e.get('mirror_uv') else ''
        back = '.mirror(false)' if e.get('mirror_uv') else ''
        return (f"\n                .texOffs({int(u)}, {int(v)}){mirror}.addBox({f(p[0] - e['to'][0])}, {f(p[1] - e['to'][1])}, "
                f"{f(e['from'][2] - p[2])}, {f(w[0])}, {f(w[1])}, {f(w[2])}{grow}){back}")

    def emit(name, pivot, rot, children, parent, origin):
        # le rocher a plusieurs racines du meme nom ; les os animes, eux, ont tous le leur
        while name in seen:
            name += '_'
        seen.add(name)
        count[0] += 1
        var = f'p{count[0]}'
        off = (-pivot[0], 24 - pivot[1], pivot[2]) if origin is None else (origin[0] - pivot[0], origin[1] - pivot[1], pivot[2] - origin[2])
        cubes, subs = 'CubeListBuilder.create()', []
        for c in children:
            if isinstance(c, str):
                e = elements.get(c)
                if e is None or e.get('type', 'cube') != 'cube' or e.get('export') is False:
                    continue
                if any(e.get('rotation') or [0]):
                    subs.append((f'cube_{len(subs)}_{name}', e['origin'], e['rotation'], [dict(e, rotation=[0, 0, 0])]))
                else:
                    cubes += box(e, pivot)
            elif 'from' in c:
                cubes += box(c, pivot)
            else:
                g = groups.get(c['uuid'], c)
                subs.append((g['name'], g['origin'], g.get('rotation') or [0, 0, 0], c['children']))
        r = [f(math.radians(-rot[0])), f(math.radians(-rot[1])), f(math.radians(rot[2]))]
        out.append(f'        PartDefinition {var} = {parent}.addOrReplaceChild("{name}", {cubes}, '
                   f'PartPose.offsetAndRotation({f(off[0])}, {f(off[1])}, {f(off[2])}, {", ".join(r)}));')
        for s in subs:
            emit(*s, var, pivot)

    for n in m['outliner']:
        if isinstance(n, str):
            continue
        g = groups.get(n['uuid'], n)
        emit(g['name'], g['origin'], g.get('rotation') or [0, 0, 0], n['children'], 'root', None)
    return out, seen, top[0]


def animations(m, bones):
    out = []
    for a in m.get('animations', []):
        name = a['name'].split('.')[-1]
        code = f'        map.put("{name}", AnimationDefinition.Builder.withLength({f(a["length"])})' + ('.looping()' if a.get('loop') == 'loop' else '')
        for an in a.get('animators', {}).values():
            if an.get('name') not in bones:
                continue
            for channel, target, vec in (('rotation', 'ROTATION', 'degreeVec'), ('position', 'POSITION', 'posVec'), ('scale', 'SCALE', 'scaleVec')):
                keys = sorted((k for k in an.get('keyframes', []) if k['channel'] == channel), key=lambda k: k['time'])
                if not keys:
                    continue
                rows = []
                # Blockbench lisse un segment si l'une de ses deux clés est en Catmull-Rom ; Minecraft regarde la clé d'arrivée seulement.
                smooth_of = lambda k: k.get('interpolation') in ('catmullrom', 'bezier')
                keys = [dict(k, interpolation='catmullrom') if i and not smooth_of(k) and smooth_of(keys[i - 1]) else k for i, k in enumerate(keys)]
                if a.get('loop') == 'loop' and len(keys) >= 3 \
                        and all(abs(num(keys[0]['data_points'][0].get(c)) - num(keys[-1]['data_points'][0].get(c))) < 1e-3 for c in 'xyz'):
                    # Blockbench prend, dans un clip en boucle qui se referme, les voisines d'un bord à l'autre bout ; Minecraft
                    # garde le bord. Deux clés hors du clip (jamais atteintes) donnent ces voisines au jeu : même courbe.
                    keys = [dict(keys[-2], time=keys[0]['time'] - (keys[-1]['time'] - keys[-2]['time']))] + keys \
                        + [dict(keys[1], time=keys[-1]['time'] + (keys[1]['time'] - keys[0]['time']))]
                for k in keys:
                    d = k['data_points'][0]
                    x, y, z = (num(d.get(c)) for c in 'xyz')
                    # Repere de Blockbench 5 (outil/flip_axes.py, 27 decembre 2026) : rotations X et Y, position X inversees.
                    if channel == 'rotation':
                        x, y = -x, -y
                    elif channel == 'position':
                        x = -x
                    v = ', '.join(f(c) for c in (x, y, z))
                    smooth = 'CATMULLROM' if k.get('interpolation') in ('catmullrom', 'bezier') else 'LINEAR'
                    rows.append(f'\n                new Keyframe({f(k["time"])}, KeyframeAnimations.{vec}({v}), AnimationChannel.Interpolations.{smooth})')
                code += f'\n            .addAnimation("{an["name"]}", new AnimationChannel(AnimationChannel.Targets.{target},{",".join(rows)}))'
        out.append(code + '.build());')
    return out


def models():
    parts, layers, anims = [], [], []
    for name in MODELS:
        # controles de cinematique inverse (nageoires du petit poisson) changes en rotations ordinaires, comme pour les autres creatures
        m = bake_model(json.loads((SRC / f'{name}.bbmodel').read_text(encoding='utf8')))
        code, bones, _ = mesh(m)
        res = m['resolution']
        parts.append(f'    private static LayerDefinition {camel(name)}() {{\n        MeshDefinition mesh = new MeshDefinition();\n'
                     '        PartDefinition root = mesh.getRoot();\n' + '\n'.join(code)
                     + f'\n        return LayerDefinition.create(mesh, {res["width"]}, {res["height"]});\n    }}')
        layers.append(f'        LAYERS.put("{name}", ReefModels::{camel(name)});')
        anims.append(f'        ANIMATIONS.put("{name}", new HashMap<>());')
        for i, a in enumerate(animations(m, bones)):
            parts.append(f'    private static void {camel(name)}{i}(Map<String, AnimationDefinition> map) {{\n{a}\n    }}')
            anims.append(f'        {camel(name)}{i}(ANIMATIONS.get("{name}"));')
    OUT.write_text("""package fr.luc.therift.dimension.client;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Creatures des recifs. FICHIER GENERE par tools/make_reef_creatures.py : ne pas modifier a la main. */
final class ReefModels {
    static final Map<String, Supplier<LayerDefinition>> LAYERS = new LinkedHashMap<>();
    static final Map<String, Map<String, AnimationDefinition>> ANIMATIONS = new HashMap<>();

    static {
""" + '\n'.join(layers + anims) + '\n    }\n\n    private ReefModels() {\n    }\n\n' + '\n\n'.join(parts) + '\n}\n', encoding='utf8', newline='\n')
    for name in MODELS:
        for t in (SRC / 'textures').glob(f'{name}*.png'):
            if t.stem in (name, name + '_glow') or t.stem[len(name):] in ('_1', '_2', '_3'):
                shutil.copy(t, ASSETS / 'textures/entity')


def items():
    for name in ITEMS:
        shutil.copy(SRC / f'icones/{name}.png', ASSETS / 'textures/item')
        write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})
    for name in NAMES:
        write(ASSETS / f'models/item/{name}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})


def drop(item, lo, hi, cook=False, looting=True):
    on_fire = {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'flags': {'is_on_fire': True}}}
    functions = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    if cook:
        functions.append({'function': 'minecraft:furnace_smelt', 'conditions': [on_fire]})
    if looting:
        functions.append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                          'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': functions}]}


def data():
    loot = {'tide_grazer': [drop(f'{NS}:raw_tide_grazer', 1, 3, cook=True), drop('minecraft:slime_ball', 0, 1)],
            'coralback_turtle': [drop(f'{NS}:{c}_coral', 0, 1) for c in ('rose', 'amber', 'turquoise')],
            'lantern_jelly': [drop('minecraft:glowstone_dust', 0, 1)],
            'rift_moray': [drop(f'{NS}:crystal_shard', 0, 1)],
            'reef_angelfish': [drop(f'{NS}:reef_angelfish', 1, 1, cook=True, looting=False)]}
    for name in NAMES:
        write(DATA / f'loot_table/entities/{name}.json', {'type': 'minecraft:entity', 'pools': loot.get(name, [])})
    for raw, cooked in (('raw_tide_grazer', 'cooked_tide_grazer'), ('reef_angelfish', 'cooked_reef_angelfish')):
        for kind, ticks in (('smelting', 200), ('smoking', 100), ('campfire_cooking', 600)):
            write(DATA / f"recipe/{'smelting' if kind == 'smelting' else 'cooking'}/{cooked}_{kind}.json", {
                'type': f'minecraft:{kind}', 'category': 'food', 'ingredient': {'item': f'{NS}:{raw}'}, 'cookingtime': ticks,
                'experience': 0.35, 'result': {'id': f'{NS}:{cooked}'}})
    item, c, entity = RES / 'data/minecraft/tags/item', RES / 'data/c/tags/item', RES / 'data/minecraft/tags/entity_type'
    merge_tag(item / 'fishes.json', ids(['reef_angelfish', 'cooked_reef_angelfish']))
    merge_tag(item / 'meat.json', ids(['raw_tide_grazer', 'cooked_tide_grazer']))
    merge_tag(c / 'foods/raw_meat.json', ids(['raw_tide_grazer']))
    merge_tag(c / 'foods/cooked_meat.json', ids(['cooked_tide_grazer']))
    merge_tag(c / 'foods/raw_fish.json', ids(['reef_angelfish']))
    merge_tag(c / 'foods/cooked_fish.json', ids(['cooked_reef_angelfish']))
    merge_tag(c / 'buckets/entity_water.json', ids(['reef_angelfish_bucket']))
    for tag in ('aquatic', 'can_breathe_under_water', 'not_scary_for_pufferfish'):
        merge_tag(entity / f'{tag}.json', ids(['reef_angelfish', 'lantern_jelly', 'rift_moray']))
    merge_tag(entity / 'can_breathe_under_water.json', ids(['coralback_turtle', 'mist_seahorse', 'air_minnow', 'tide_grazer']))
    merge_tag(entity / 'fall_damage_immune.json', ids(['air_minnow', 'mist_seahorse']))
    for file in ('fr_fr', 'en_us'):
        path = ASSETS / f'lang/{file}.json'
        obj = json.loads(path.read_text(encoding='utf-8'))
        obj.update({f'entity.{NS}.{n}': en for n, en in NAMES.items()})
        obj.update({f'item.{NS}.{n}_spawn_egg': f'{en} Spawn Egg' for n, en in NAMES.items()})
        obj.update({f'item.{NS}.{n}': en for n, en in ITEMS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')


if __name__ == '__main__':
    models()
    if '--models-only' not in sys.argv:
        items(); data()
    print(len(MODELS), 'modeles,', len(ITEMS), 'objets')
