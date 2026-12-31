"""Exporte les clips des .bbmodel de blockbench/creatures vers assets/therift/animations/creature/<id>.json, lus en jeu par
client/CreatureClips (au premier rendu, et de nouveau après F3+T : une retouche dans Blockbench se voit sans relancer le jeu).

    python3 tools/make_creature_clips.py [créature ...]     (sans nom : toutes celles de CREATURES)

Les .bbmodel sont la source (règle de Luc : Blockbench est l'outil de référence). Repère de Blockbench 5 : rotations X et Y
de signe opposé au jeu, position X aussi ; la position Y est inversée en jeu par KeyframeAnimations.posVec. Le JSON garde
les valeurs du jeu (degrés, pixels, échelle), une ligne par image clé : [temps en s, x, y, z, 0 linéaire / 1 catmullrom].
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blockbench_ik import bake_model  # noqa: E402  (cinématique inverse de Blockbench, outil de Thibaud)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SRC = os.path.join(ROOT, 'blockbench', 'creatures')
OUT = os.path.join(ROOT, 'src/main/resources/assets/therift/animations/creature')
# Créatures dont le jeu joue les clips (client/CreatureAnimations et client/ReefDungeonClient).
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
    # Contrôles de cinématique inverse : Blockbench calcule les rotations des os de la chaîne, absentes du fichier.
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
                # Blockbench lisse un segment si l'une de ses deux clés est en Catmull-Rom ; Minecraft regarde la clé d'arrivée seulement.
                rows = [row[:4] + [int(row[4] or (i > 0 and rows[i - 1][4]))] for i, row in enumerate(rows)]
                if loop and len(rows) >= 3 and rows[0][1:4] == rows[-1][1:4]:
                    # Blockbench, dans un clip en boucle, prend les voisines d'un bord à l'autre bout ; Minecraft garde le bord.
                    # Deux clés hors du clip (jamais atteintes) donnent ces voisines au jeu : même courbe que dans Blockbench.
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
