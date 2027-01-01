"""Modele et animations du Gardien sylvestre et de sa racine : lit les .bbmodel de blockbench/creatures et ecrit
client/GuardianModels.java (os, cubes, animations) et les textures. A relancer quand un modele change. Python seul suffit."""
import json
import math
import os
import shutil
import struct
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SRC = os.path.join(ROOT, 'blockbench', 'creatures')
OUT = os.path.join(ROOT, 'src/main/java/team/useless/therift/dimension/client/GuardianModels.java')
TEX = os.path.join(ROOT, 'src/main/resources/assets/therift/textures/entity')
MODELS = ['sylvan_guardian', 'petrified_root_spike', 'bark_golem', 'guardian_boulder']
FX = os.path.join(ROOT, 'blockbench/dungeons/effets_boss')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/therift')
# particule : images ; une version bleue pour le Gardien reactive, teintee en jeu (client/BossEffects)
PARTICLES = {'crystal_shard': 4, 'bark_chip': 4, 'sap_glow': 4, 'rift_dust_puff': 6, 'heart_flare': 5, 'electric_spark': 6}
BLUE = ('crystal_shard', 'sap_glow', 'heart_flare')


<<<<<<< Updated upstream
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
                keys = sorted((k for k in an['keyframes'] if k['channel'] == channel), key=lambda k: k['time'])
                if not keys:
                    continue
                rows = []
                for k in keys:
                    d = k['data_points'][0]
                    v = ', '.join(f(num(d.get(c))) for c in 'xyz')
                    smooth = 'CATMULLROM' if k.get('interpolation') in ('catmullrom', 'bezier') else 'LINEAR'
                    rows.append(f'\n                new Keyframe({f(k["time"])}, KeyframeAnimations.{vec}({v}), AnimationChannel.Interpolations.{smooth})')
                code += f'\n            .addAnimation("{an["name"]}", new AnimationChannel(AnimationChannel.Targets.{target},{",".join(rows)}))'
        out.append(code + '.build());')
    return out
=======
from blockbench_java import f, camel, num, mesh, animations
>>>>>>> Stashed changes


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
    code, bones, top = mesh(m)
    anims = animations(m, bones)
    res = m['resolution']
    parts.append(f'    static LayerDefinition {camel(name)}() {{\n        MeshDefinition mesh = new MeshDefinition();\n        PartDefinition root = mesh.getRoot();\n'
                 + '\n'.join(code) + f'\n        return LayerDefinition.create(mesh, {res["width"]}, {res["height"]});\n    }}')
    # une methode par animation : une seule depasserait la taille permise par Java
    puts.append(f'    static final Map<String, AnimationDefinition> {name.upper()} = new HashMap<>();')
    for i, a in enumerate(anims):
        parts.append(f'    private static void {camel(name)}{i}(Map<String, AnimationDefinition> map) {{\n{a}\n    }}')
    if anims:
        puts.append('    static {\n' + '\n'.join(f'        {camel(name)}{i}({name.upper()});' for i in range(len(anims))) + '\n    }')
    heights.append(f'    /** Haut du modele, en pixels. */\n    static final float {name.upper()}_HEIGHT = {f(top)};')
    for suffix in ('', '_glow'):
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

/** Gardien sylvestre et sa racine. FICHIER GENERE par tools/make_guardian.py : ne pas modifier a la main. */
final class GuardianModels {
""" + '\n'.join(heights) + '\n' + '\n'.join(puts) + '\n\n    private GuardianModels() {\n    }\n\n' + '\n\n'.join(parts) + '\n}\n')


def png(path, size, pixels):
    raw = b''.join(b'\0' + bytes(c for x in range(size) for c in pixels[y][x]) for y in range(size))
    chunk = lambda k, d: struct.pack('>I', len(d)) + k + d + struct.pack('>I', zlib.crc32(k + d))
    with open(path, 'wb') as out:
        out.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))


# eclat tire et cristaux du bras : blanc a la pointe, plus sombre au pied et sur l'arete ; teinte en jeu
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
# coup critique sur le coeur : les images de l'eclat du coeur, en plus grand
for full in ('crit_flare', 'crit_flare_blue'):
    with open(os.path.join(ASSETS, 'particles', full + '.json'), 'w', encoding='utf8', newline='\n') as fh:
        json.dump({'textures': [f'therift:heart_flare_{i}' for i in range(PARTICLES['heart_flare'])]}, fh, indent=2)
for name in ('petrified_root_spike_blue', 'petrified_root_spike_blue_glow'):
    shutil.copy(os.path.join(SRC, 'textures', name + '.png'), TEX)
for name in ('crystal_shell', 'crystal_wave', 'quake_wave', 'grasp_beam', 'electric_arc', 'reactivated_shell'):
    shutil.copy(os.path.join(FX, 'effect', name + '.png'), os.path.join(ASSETS, 'textures/effect'))
