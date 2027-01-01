"""Check of a creature texture before delivery (rules "Creature textures" of CLAUDE.md).

    python tools/check_texture.py blockbench/creatures/<name>.bbmodel

Prints the number of colours, the share of isolated pixels (different from their 4 neighbours) and, for each box UV cube,
the luminance of the top, the sides (top / bottom) and the underside. Reports cubes without relief.
"""
import base64
import io
import json
import sys

import numpy as np
from PIL import Image

MAX_COLORS = 48  # for a 128 x 64 texture; a larger one is allowed one colour per 300 pixels
MAX_ISOLATED = 0.05
STEP = 12  # minimum luminance difference between top, sides and underside


def luminance(rgb):
    return rgb @ np.array([0.3, 0.59, 0.11])


def load(model, path):
    tex = model['textures'][0]
    src = tex.get('source', '')
    if src.startswith('data:image'):
        return Image.open(io.BytesIO(base64.b64decode(src.split(',', 1)[1]))).convert('RGBA')
    return Image.open(path.rsplit('/', 1)[0] + '/textures/' + tex['name']).convert('RGBA')


def main(path):
    model = json.load(open(path, encoding='utf-8'))
    img = np.array(load(model, path)).astype(int)
    alpha = img[..., 3] > 0
    rgb = img[..., :3]
    colors = len({tuple(p) for p in rgb[alpha]})
    inner = alpha[1:-1, 1:-1] & alpha[:-2, 1:-1] & alpha[2:, 1:-1] & alpha[1:-1, :-2] & alpha[1:-1, 2:]
    c = rgb[1:-1, 1:-1]
    diff = [np.abs(c - n).sum(-1) > 12 for n in (rgb[:-2, 1:-1], rgb[2:, 1:-1], rgb[1:-1, :-2], rgb[1:-1, 2:])]
    isolated = (inner & diff[0] & diff[1] & diff[2] & diff[3]).sum() / max(1, inner.sum())
    limit = max(MAX_COLORS, alpha.sum() // 300)
    print(f'{colors} couleurs (max {limit}), pixels isoles {isolated:.0%} (max {MAX_ISOLATED:.0%})')
    bad = colors > limit or isolated > MAX_ISOLATED
    lum = luminance(rgb.astype(float))
    for e in model['elements']:
        if e.get('type', 'cube') != 'cube' or (not model['meta'].get('box_uv') and not e.get('box_uv')):
            continue  # IK controls (null objects): no texture
        w, h, d = (round(e['to'][i] - e['from'][i]) for i in range(3))
        if min(w, h, d) < 2:
            continue
        ox, oy = (round(v) for v in e.get('uv_offset', [0, 0]))
        up = lum[oy:oy + d, ox + d:ox + d + w]
        down = lum[oy:oy + d, ox + d + w:ox + d + 2 * w]
        sides = lum[oy + d:oy + d + h, ox:ox + 2 * (d + w)]
        if not (up.size and down.size and sides.size):
            continue
        third = max(1, h // 3)
        top, bottom = sides[:third].mean(), sides[-third:].mean()
        notes = []
        # a back darker than the belly is allowed (the animal's colours): we refuse only a cube without relief
        if abs(up.mean() - sides.mean()) < STEP:
            notes.append('dessus et cotes du meme ton')
        if h >= 4 and abs(top - bottom) < 6:
            notes.append('cotes sans degrade')
        bad |= bool(notes)
        print(f'  {e["name"]:<14} dessus {up.mean():4.0f}  cotes {sides.mean():4.0f} (haut {top:.0f}, bas {bottom:.0f})'
              f'  dessous {down.mean():4.0f}  {"; ".join(notes)}')
    print('A revoir' if bad else 'OK')


if __name__ == '__main__':
    main(sys.argv[1])
