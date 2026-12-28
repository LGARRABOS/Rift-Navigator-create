"""Passe les clips d'un .bbmodel du signe du jeu au repère de Blockbench 5 (rotations X et Y, position X inversées), pour
qu'ils s'affichent dans Blockbench comme en jeu. À faire une seule fois par fichier, en même temps que l'export apprend la
conversion (tools/make_guardian.py BLOCKBENCH_ANIMATION_AXES, tools/make_reef_creatures.py) : le jeu ne change pas.

    python3 flip_axes.py <fichier.bbmodel> ...
"""
import json
import sys


def neg(v):
    if isinstance(v, str):
        x = -float(v)
        return str(0 if x == 0 else (int(x) if x == int(x) else x))
    x = -v
    return 0 if x == 0 else x


for path in sys.argv[1:]:
    text = open(path, encoding='utf8').read()
    model = json.loads(text)
    line = text.split('\n')[1]
    indent = len(line) - len(line.lstrip(' ')) or None
    n = 0
    for a in model.get('animations', []):
        for an in a['animators'].values():
            for k in an['keyframes']:
                axes = {'rotation': 'xy', 'position': 'x'}.get(k['channel'], '')
                for dp in k['data_points']:
                    for c in axes:
                        if c in dp:
                            dp[c] = neg(dp[c])
                n += 1
    with open(path, 'w', encoding='utf8', newline='\n') as fh:
        json.dump(model, fh, indent=indent, ensure_ascii=False)
    print(path, n, 'images clés')
