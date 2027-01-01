"""Converts the clips of a .bbmodel from the game's sign to the Blockbench 5 frame (X and Y rotations, X position inverted), so
that they show in Blockbench as in game. To be done only once per file, at the same time as the export learns the
conversion (tools/make_guardian.py BLOCKBENCH_ANIMATION_AXES, tools/make_reef_creatures.py): the game does not change.

    python3 flip_axes.py <file.bbmodel> ...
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
