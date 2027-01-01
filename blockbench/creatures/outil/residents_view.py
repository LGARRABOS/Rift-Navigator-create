"""Previews of the residents, pose by pose, from the .bbmodel (inverse kinematics computed as for the game). Also used for the screen's portraits."""
import base64
import contextlib
import io
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, '../../../tools')]
import bbanim  # noqa: E402
from bbent import FACE_GEOM, FACES, NORMALS, camera, face_rects  # noqa: E402
from blockbench_ik import bake_model  # noqa: E402

# bones shown per person; same table as client/ResidentClient
WEAR = {'varga': ('hat_captain', 'hair_tail', 'epaulettes', 'coat_tail'), 'holt': ('hat_knit', 'beard', 'moustache'), 'mira': ('hair_bun', 'apron', 'apron_low'),
        'ferren': ('hat_straw', 'hair_long', 'satchel'), 'vale': ('hat_sailor', 'moustache'), 'reed': ('bandana', 'coat_tail', 'satchel'), 'brant': ('goggles', 'hair_tail'), 'sorel': ('hat_sailor', 'beard', 'coat_tail'),
        'lowe': ('goggles', 'moustache'), 'winter': ('hat_knit', 'hair_long'), 'ashe': ('hat_straw', 'beard'), 'harrow': ('hair_tail', 'coat_tail', 'satchel'),
        'pike': ('bandana', 'moustache'), 'crane': ('hair_bun', 'satchel')}
OPTIONS = {'hair_long', 'hair_bun', 'hair_tail', 'beard', 'moustache', 'hat_captain', 'hat_knit', 'hat_straw', 'hat_sailor', 'bandana', 'goggles', 'apron', 'apron_low', 'coat_tail',
           'epaulettes', 'satchel', 'tool_axe', 'tool_hoe', 'tool_hammer', 'tool_ladle', 'tool_mug', 'tool_sabre', 'crate'}
LIGHT = np.array([-.35, .8, -.55]) / np.linalg.norm([-.35, .8, -.55])


class Box:
    pass


def load():
    model = bbanim.load(os.path.join(HERE, '../resident.bbmodel'))
    tex = {t['name'][9:-4]: np.asarray(Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA')) for t in model['textures']}
    with contextlib.redirect_stdout(io.StringIO()):
        model = bake_model(model)
    return bbanim.Rig(model), tex


def shot(rig, tex, look, clip, t, tools=(), yaw=30, pitch=12, dist=95, target=(0, 17, 0), size=(300, 380), fov=30, ss=2):
    W, H = size[0] * ss, size[1] * ss
    right, up, fwd = camera(yaw, pitch)
    eye, foc = np.array(target, float) - fwd * dist, H / 2 / math.tan(math.radians(fov / 2))
    zb, col = np.full((H, W), np.inf), np.zeros((H, W, 4), np.uint8)
    mats, T = rig.pose(rig.anim(clip) if clip else None, t), tex[look]
    shown = set(WEAR[look]) | set(tools)
    for uid, bone in rig.cubes.items():
        if rig.node(bone)['name'] in OPTIONS - shown:
            continue
        e, c, M = rig.elements[uid], Box(), mats[bone]
        c.uv, c.size = e['uv_offset'], [round(e['to'][i] - e['from'][i]) for i in range(3)]
        i0 = e['inflate']
        ends = {'0': [v - i0 for v in e['from']], '1': [v + i0 for v in e['to']]}
        for f in FACES:
            u0, v0, fw, fh = face_rects(c)[f]
            n = M[:3, :3] @ np.array(NORMALS[f], float)
            o, ua, va = FACE_GEOM[f]
            P = M[:3, :3] @ np.array([ends[o[k][1]][k] for k in range(3)]) + M[:3, 3]
            if n @ (P - eye) >= 0:
                continue
            U, V = M[:3, :3] @ (np.array(ua, float) * (fw + 2 * i0)), M[:3, :3] @ (np.array(va, float) * (fh + 2 * i0))
            pts = np.array([P, P + U, P + V, P + U + V]) - eye
            z = pts @ fwd
            sx, sy = W / 2 + foc * (pts @ right) / z, H / 2 - foc * (pts @ up) / z
            x0, x1, y0, y1 = max(0, int(sx.min())), min(W, int(sx.max()) + 2), max(0, int(sy.min())), min(H, int(sy.max()) + 2)
            if x0 >= x1 or y0 >= y1:
                continue
            gx, gy = (np.arange(x0, x1) + .5 - W / 2) / foc, -(np.arange(y0, y1) + .5 - H / 2) / foc
            D = fwd + gx[None, :, None] * right + gy[:, None, None] * up
            with np.errstate(divide='ignore', invalid='ignore'):
                d = (P - eye) @ n / (D @ n)
                rel = D * d[..., None] - (P - eye)
                a, b = rel @ U / (U @ U), rel @ V / (V @ V)
                ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (d > 0) & (d < zb[y0:y1, x0:x1])
            px = T[v0 + (b[ok] * fh).astype(int), u0 + (a[ok] * fw).astype(int)]
            yy, xx = np.nonzero(ok)
            li = .66 + .4 * max(0., float(n @ LIGHT))
            col[yy + y0, xx + x0, :3] = np.clip(px[:, :3] * li, 0, 255)
            col[yy + y0, xx + x0, 3] = 255
            zb[y0:y1, x0:x1][ok] = d[ok]
    return Image.fromarray(col).resize(size, Image.BOX)


def sheet(cells, cols, size, back=(38, 24, 66)):
    out = Image.new('RGB', (cols * size[0], -(-len(cells) // cols) * size[1]), back)
    for i, im in enumerate(cells):
        out.paste(im, (i % cols * size[0], i // cols * size[1]), im)
    return out


def portrait(rig, tex, look):
    """Head and shoulders on a violet background, 96 x 96, for the screen and the speech."""
    im = Image.new('RGBA', (96, 96))
    im.putdata([(int(58 - y * .3), int(38 - y * .22), int(100 - y * .5), 255) for y in range(96) for _ in range(96)])
    im.alpha_composite(shot(rig, tex, look, 'idle', 0, yaw=24, pitch=4, dist=46, target=(0, 26, 0), size=(96, 96)))
    return im


if __name__ == '__main__':
    rig, tex = load()
    S = (300, 380)
    sheet([shot(rig, tex, k, 'idle', 0, size=S) for k in WEAR], 7, S).save('/tmp/m/gens.png')
    P = [('walk', 'varga', 0, ()), ('walk', 'varga', .75, ()), ('chop', 'holt', .6, ['tool_axe']), ('chop', 'holt', .9, ['tool_axe']), ('hammer', 'reed', .3, ['tool_hammer']), ('hammer', 'reed', .5, ['tool_hammer']),
         ('farm', 'ferren', .6, ['tool_hoe']), ('farm', 'ferren', 1, ['tool_hoe']), ('cook', 'mira', 0, ['tool_ladle']), ('eat', 'vale', 0, ['tool_mug']), ('eat', 'vale', 1, ['tool_mug']), ('sit', 'sorel', 0, ()),
         ('sleep', 'mira', 0, ()), ('carry', 'brant', 0, ['crate']), ('fight', 'varga', .3, ['tool_sabre']), ('fight', 'varga', .45, ['tool_sabre']), ('guard', 'varga', 0, ['tool_sabre']), ('cower', 'mira', 0, ()), ('talk', 'ferren', .8, ()), ('hurt', 'holt', .1, ())]
    sheet([shot(rig, tex, k, c, t, u, yaw=50, target=(0, 15, 0), size=S) for c, k, t, u in P], 7, S).save('/tmp/m/poses.png')
    sheet([portrait(rig, tex, k) for k in WEAR], 7, (96, 96)).resize((1344, 384), 0).save('/tmp/m/portraits.png')
