"""Exports the clips of the .bbmodel files of blockbench/creatures to assets/therift/animations/creature/<id>.json, read in game by
client/CreatureClips (at the first render, and again after F3+T: a touch-up in Blockbench shows without restarting the game).

    python3 tools/make_creature_clips.py [creature ...]     (without a name: all those of CREATURES)

The .bbmodel files are the source (the team's rule: Blockbench is the reference tool). Blockbench 5 frame: X and Y rotations
of opposite sign to the game, X position too; the Y position is inverted in game by KeyframeAnimations.posVec. The JSON keeps
the game's values (degrees, pixels, scale), one line per keyframe: [time in s, x, y, z, 0 linear / 1 catmullrom].
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_ik import bake_model  # noqa: E402  (Blockbench's inverse kinematics, Thibaud's tool)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SRC = os.path.join(ROOT, 'blockbench', 'creatures')
OUT = os.path.join(ROOT, 'src/main/resources/assets/therift/animations/creature')
# Creatures whose clips the game plays (client/CreatureAnimations and client/ReefDungeonClient).
CREATURES = ['sky_whale', 'rift_gleaner', 'cloud_bird', 'crystal_turtle', 'rift_fish', 'rift_firefly', 'prism_moth',
             'isle_glider', 'rift_ray', 'petrified_sentinel', 'crystal_bramble', 'bark_larva', 'shard_swarm',
             'prismatic_strider', 'crystal_shooter', 'void_jelly', 'torn_shade',
             'reef_hermit', 'reef_hermit_bare', 'reef_hermit_deep', 'moss_crab', 'spitting_jar', 'spear_fish', 'rolling_urchin', 'reef_shell', 'resident']


def num(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return 0.0


def r(v):
    v = round(v, 4)
    return 0 if v == 0 else v


def export(name):
    with open(os.path.join(SRC, name + '.bbmodel'), encoding='utf8') as fh:
        m = json.load(fh)
    # Inverse kinematics controls: Blockbench computes the rotations of the chain's bones, absent from the file.
    m = bake_model(m)
    if int(m.get('meta', {}).get('format_version', '4').split('.')[0]) < 5:
        raise ValueError(f'{name} : format Blockbench < 5, repère non géré')
    bones = {g['name'] for g in m.get('groups', [])}
    clips = {}
    for a in m.get('animations', []):
        clip = a['name'].split('.')[-1]
        loop = a.get('loop') == 'loop'
        out = {}
        for an in a.get('animators', {}).values():
            if an.get('name') not in bones:
                continue
            channels = {}
            for channel in ('rotation', 'position', 'scale'):
                keys = sorted((k for k in an.get('keyframes', []) if k['channel'] == channel), key=lambda k: k['time'])
                rows = []
                for k in keys:
                    d = k['data_points'][0]
                    x, y, z = (num(d.get(c)) for c in 'xyz')
                    if channel == 'rotation':
                        x, y = -x, -y
                    elif channel == 'position':
                        x = -x
                    smooth = 1 if k.get('interpolation') in ('catmullrom', 'bezier') else 0
                    rows.append([r(num(k['time'])), r(x), r(y), r(z), smooth])
                # Blockbench smooths a segment if one of its two keys is Catmull-Rom; Minecraft looks only at the arrival
                # key.
                rows = [row[:4] + [int(row[4] or (i > 0 and rows[i - 1][4]))] for i, row in enumerate(rows)]
                if loop and len(rows) >= 3 and rows[0][1:4] == rows[-1][1:4]:
                    # Blockbench, in a looping clip, takes the neighbours of one edge at the other end; Minecraft keeps the edge.
                    # Two keys outside the clip (never reached) give these neighbours to the game: same curve as in Blockbench.
                    rows = [[r(rows[0][0] - (rows[-1][0] - rows[-2][0]))] + rows[-2][1:]] + rows \
                        + [[r(rows[-1][0] + (rows[1][0] - rows[0][0]))] + rows[1][1:]]
                if rows:
                    channels[channel] = rows
            if channels:
                out[an['name']] = channels
        clips[clip] = {'length': r(num(a['length'])), 'loop': a.get('loop') == 'loop', 'bones': out}
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name + '.json')
    with open(path, 'w', encoding='utf8', newline='\n') as fh:
        json.dump({'source': f'blockbench/creatures/{name}.bbmodel (tools/make_creature_clips.py)', 'clips': clips},
                  fh, separators=(',', ':'))
    print(name, len(clips), 'clips,', os.path.getsize(path) // 1024, 'Ko')


if __name__ == '__main__':
    for creature in sys.argv[1:] or CREATURES:
        export(creature)
