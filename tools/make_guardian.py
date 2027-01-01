"""Model and animations of the Sylvan Guardian and its root: reads the .bbmodel files of blockbench/creatures and writes
client/GuardianModels.java (bones, cubes, animations) and the textures. To be run again when a model changes.
The prowler's IK bake uses NumPy (present in the Python configured for IntelliJ)."""
import json
import math
import os
import shutil
import struct
import zlib
from blockbench_ik import bake_model, walk_distance_per_cycle, walk_speed_for_preview, attack_timing, gait_distance_per_cycle, gait_speed_for_preview

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SRC = os.path.join(ROOT, 'blockbench', 'creatures')
OUT = os.path.join(ROOT, 'src/main/java/team/useless/therift/dimension/client/GuardianModels.java')
TEX = os.path.join(ROOT, 'src/main/resources/assets/therift/textures/entity')
MODELS = ['sylvan_guardian', 'petrified_root_spike', 'bark_golem', 'guardian_boulder', 'stone_watcher', 'abyss_prowler']
# Animation approved in Blockbench -> action used in game. The trials of the
# .bbmodel stay intact; only the export chooses the reference version.
ANIMATION_OVERRIDES = {'bark_golem': {'spawn': 'spawn4'}}
# Clips in Blockbench 5's frame, like mesh(): X/Y inverted, Z kept.
# All models since 27 December 2026 (the old clips, with the game's signs,
# were flipped by blockbench/creatures/outil/flip_axes.py).
BLOCKBENCH_ANIMATION_AXES = set(MODELS)
FX = os.path.join(ROOT, 'blockbench/dungeons/effets_boss')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/therift')
# particle: images; a blue version for the reactivated Guardian, tinted in game (client/BossEffects)
PARTICLES = {'crystal_shard': 4, 'bark_chip': 4, 'sap_glow': 4, 'rift_dust_puff': 6, 'heart_flare': 5, 'electric_spark': 6}
BLUE = ('crystal_shard', 'sap_glow', 'heart_flare')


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
        # the boulder has several roots with the same name; the animated bones all have their own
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


def animations(m, bones, overrides=None, *, convert_axes=False, helper_prefix='animation'):
    overrides = overrides or {}
    available = {a['name'].split('.')[-1]: a for a in m.get('animations', [])}
    for action, source in overrides.items():
        if action not in available or source not in available:
            raise ValueError(f'Animation absente : {action} -> {source}')
    out, helpers = [], []
    for a in m.get('animations', []):
        name = a['name'].split('.')[-1]
        if name in overrides:
            a = available[overrides[name]]
        elif name in overrides.values():
            continue
        code = f'        map.put("{name}", AnimationDefinition.Builder.withLength({f(a["length"])})' + ('.looping()' if a.get('loop') == 'loop' else '')
        for an in a.get('animators', {}).values():
            if an.get('name') not in bones:
                continue
            for channel, target, vec in (('rotation', 'ROTATION', 'degreeVec'), ('position', 'POSITION', 'posVec'), ('scale', 'SCALE', 'scaleVec')):
                keys = sorted((k for k in an.get('keyframes', []) if k['channel'] == channel), key=lambda k: k['time'])
                if not keys:
                    continue
                rows = []
                # Blockbench smooths a segment if one of its two keys is Catmull-Rom; Minecraft looks only at the arrival
                # key.
                smooth_of = lambda k: k.get('interpolation') in ('catmullrom', 'bezier')
                keys = [dict(k, interpolation='catmullrom') if i and not smooth_of(k) and smooth_of(keys[i - 1]) else k for i, k in enumerate(keys)]
                if a.get('loop') == 'loop' and len(keys) >= 3 \
                        and all(abs(num(keys[0]['data_points'][0].get(c)) - num(keys[-1]['data_points'][0].get(c))) < 1e-3 for c in 'xyz'):
                    # Blockbench, in a looping clip, takes the neighbours of one edge at the other end; Minecraft keeps the edge.
                    # Two keys outside the clip (never reached) give these neighbours to the game: same curve as in Blockbench.
                    # Only if the loop closes (same value at the start and the end): not for a rotation that turns endlessly.
                    keys = [dict(keys[-2], time=keys[0]['time'] - (keys[-1]['time'] - keys[-2]['time']))] + keys \
                        + [dict(keys[1], time=keys[-1]['time'] + (keys[1]['time'] - keys[0]['time']))]
                for k in keys:
                    d = k['data_points'][0]
                    x, y, z = (num(d.get(c)) for c in 'xyz')
                    if convert_axes:
                        if channel == 'rotation':
                            x, y = -x, -y
                        elif channel == 'position':
                            # posVec already inverts Y in Minecraft; not X.
                            x = -x
                    v = ', '.join(f(c) for c in (x, y, z))
                    smooth = 'CATMULLROM' if k.get('interpolation') in ('catmullrom', 'bezier') else 'LINEAR'
                    rows.append(f'\n                new Keyframe({f(k["time"])}, KeyframeAnimations.{vec}({v}), AnimationChannel.Interpolations.{smooth})')
                expression = f'new AnimationChannel(AnimationChannel.Targets.{target},{",".join(rows)})'
                # Dense IK clips can exceed Java's 64 KiB method limit even
                # with one method per clip. Keep dense channels in helpers.
                if len(rows) > 96:
                    helper = f'{helper_prefix}Channel{len(helpers)}'
                    helpers.append(f'    private static AnimationChannel {helper}() {{\n        return {expression};\n    }}')
                    expression = helper+'()'
                code += f'\n            .addAnimation("{an["name"]}", {expression})'
        out.append(code + '.build());')
    return out, helpers


parts, puts, heights = [], [], []
for name in MODELS:
    path = os.path.join(SRC, name + '.bbmodel')
    if not os.path.exists(path):
        print('pas encore livre :', name)
        parts.append(f'    static LayerDefinition {camel(name)}() {{\n        return LayerDefinition.create(new MeshDefinition(), 16, 16);\n    }}')
        puts.append(f'    static final Map<String, AnimationDefinition> {name.upper()} = Map.of();')
        heights.append(f'    static final float {name.upper()}_HEIGHT = 16F;')
        continue
    with open(path, encoding='utf8') as fh:
        m = json.load(fh)
    if name == 'abyss_prowler':
        distance = walk_distance_per_cycle(m)
        heights.append('    /** Walking distance per cycle, deduced from the Blockbench footholds. */\n'
                       f'    static final float ABYSS_PROWLER_WALK_BLOCKS_PER_CYCLE = {f(distance)};')
        print(f'  Marche : {distance:.4f} blocs par cycle')
        blocks_per_second, attribute = walk_speed_for_preview(m)
        run_distance = gait_distance_per_cycle(m, 'run')
        run_speed, run_attribute = gait_speed_for_preview(m, 'run')
        run_multiplier = run_attribute/attribute
        heights.append('    /** Running distance per cycle, deduced from the Blockbench footholds. */\n'
                       f'    static final float ABYSS_PROWLER_RUN_BLOCKS_PER_CYCLE = {f(run_distance)};')
        hit_ticks, attack_ticks = attack_timing(m)
        gait_path = os.path.join(ROOT, 'src/main/java/team/useless/therift/dimension/entity/ProwlerGait.java')
        with open(gait_path, 'w', encoding='utf8', newline='\n') as gait:
            gait.write('package team.useless.therift.dimension.entity;\n\n'
                       '/** FILE GENERATED by tools/make_guardian.py from the Blockbench clips. */\n'
                       'public final class ProwlerGait {\n'
                       '    /** Target on ordinary flat ground, at the playback rate of the clip. */\n'
                       f'    public static final double WALK_BLOCKS_PER_SECOND = {blocks_per_second:.8f};\n'
                       f'    public static final double WALK_MOVEMENT_SPEED = {attribute:.8f};\n'
                       f'    public static final double RUN_BLOCKS_PER_SECOND = {run_speed:.8f};\n'
                       f'    public static final double RUN_NAVIGATION_MULTIPLIER = {run_multiplier:.8f};\n'
                       '    /** Impact marker and length of the attack clip, at 20 ticks/s. */\n'
                       f'    public static final int ATTACK_IMPACT_TICKS = {hit_ticks};\n'
                       f'    public static final int ATTACK_DURATION_TICKS = {attack_ticks};\n\n'
                       '    private ProwlerGait() { }\n}\n')
        print(f'  Allure Blockbench : {blocks_per_second:.4f} blocs/s, attribut {attribute:.6f}')
        print(f'  Course : {run_distance:.4f} blocs/cycle, {run_speed:.4f} blocs/s, navigation x{run_multiplier:.4f}')
        print(f'  Attaque : impact a {hit_ticks} ticks, duree {attack_ticks} ticks')
        m = bake_model(m)
    if name == 'stone_watcher':
        # Rigged arms and legs (IK controls, 28 December 2026): Blockbench computes the rotations of the chain's bones.
        m = bake_model(m)
    code, bones, top = mesh(m)
    # Before BB5, the X position and X/Y rotation keys had opposite signs.
    modern_axes = int(m.get('meta', {}).get('format_version', '4').split('.')[0]) >= 5
    anims, channel_helpers = animations(m, bones, ANIMATION_OVERRIDES.get(name),
        convert_axes=name in BLOCKBENCH_ANIMATION_AXES and modern_axes, helper_prefix=camel(name))
    parts.extend(channel_helpers)
    res = m['resolution']
    parts.append(f'    static LayerDefinition {camel(name)}() {{\n        MeshDefinition mesh = new MeshDefinition();\n        PartDefinition root = mesh.getRoot();\n'
                 + '\n'.join(code) + f'\n        return LayerDefinition.create(mesh, {res["width"]}, {res["height"]});\n    }}')
    # one method per animation: a single one would exceed the size allowed by Java
    puts.append(f'    static final Map<String, AnimationDefinition> {name.upper()} = new HashMap<>();')
    for i, a in enumerate(anims):
        parts.append(f'    private static void {camel(name)}{i}(Map<String, AnimationDefinition> map) {{\n{a}\n    }}')
    if anims:
        puts.append('    static {\n' + '\n'.join(f'        {camel(name)}{i}({name.upper()});' for i in range(len(anims))) + '\n    }')
    heights.append(f'    /** Top of the model, in pixels. */\n    static final float {name.upper()}_HEIGHT = {f(top)};')
    for suffix in ('', '_glow', '_dormant'):
        t = os.path.join(SRC, 'textures', name + suffix + '.png')
        if os.path.exists(t):
            shutil.copy(t, TEX)
    print(name, len(bones), 'os,', len(anims), 'animations, haut', top)

with open(OUT, 'w', encoding='utf8', newline='\n') as fh:
    fh.write("""package team.useless.therift.dimension.client;

import java.util.HashMap;
import java.util.Map;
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

/** Sylvan Guardian and its root. FILE GENERATED by tools/make_guardian.py: do not edit by hand. */
final class GuardianModels {
""" + '\n'.join(heights) + '\n' + '\n'.join(puts) + '\n\n    private GuardianModels() {\n    }\n\n' + '\n\n'.join(parts) + '\n}\n')


def png(path, size, pixels):
    raw = b''.join(b'\0' + bytes(c for x in range(size) for c in pixels[y][x]) for y in range(size))
    chunk = lambda k, d: struct.pack('>I', len(d)) + k + d + struct.pack('>I', zlib.crc32(k + d))
    with open(path, 'wb') as out:
        out.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


# fired shard and crystals of the arm: white at the tip, darker at the foot and on the ridge; tinted in game
png(os.path.join(TEX, 'guardian_shard.png'), 16, [[(v, v, v, 255) for v in (
    min(255, (255 if x % 3 == 0 else 225 if x % 3 == 1 else 190) - (y // 3) * 9 + (30 if x >= 12 else 0)) for x in range(16))] for y in range(16)])

for folder in ('particles', 'textures/particle', 'textures/effect'):
    os.makedirs(os.path.join(ASSETS, folder), exist_ok=True)
for name, count in PARTICLES.items():
    for i in range(count):
        shutil.copy(os.path.join(FX, 'particle', f'{name}_{i}.png'), os.path.join(ASSETS, 'textures/particle'))
    for full in (name, name + '_blue') if name in BLUE else (name,):
        with open(os.path.join(ASSETS, 'particles', full + '.json'), 'w', encoding='utf8', newline='\n') as fh:
            json.dump({'textures': [f'therift:{name}_{i}' for i in range(count)]}, fh, indent=2)
# critical hit on the heart: the images of the heart's flare, larger
for full in ('crit_flare', 'crit_flare_blue'):
    with open(os.path.join(ASSETS, 'particles', full + '.json'), 'w', encoding='utf8', newline='\n') as fh:
        json.dump({'textures': [f'therift:heart_flare_{i}' for i in range(PARTICLES['heart_flare'])]}, fh, indent=2)
for name in ('petrified_root_spike_blue', 'petrified_root_spike_blue_glow'):
    shutil.copy(os.path.join(SRC, 'textures', name + '.png'), TEX)
for name in ('crystal_shell', 'crystal_wave', 'quake_wave', 'grasp_beam', 'electric_arc', 'reactivated_shell'):
    shutil.copy(os.path.join(FX, 'effect', name + '.png'), os.path.join(ASSETS, 'textures/effect'))
