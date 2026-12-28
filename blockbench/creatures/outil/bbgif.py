"""Aperçu animé d'un .bbmodel tel que Blockbench le joue (textures intégrées, sol à Y 0).

    python3 bbgif.py <modele.bbmodel> <clip> <sortie.gif> [--bake] [--yaw 35] [--pitch 20] [--secs 2] [--title texte]

--bake : calcule d'abord la cinématique inverse (tools/blockbench_ik.py), comme l'export du jeu.
Sert aux planches avant / après ; ne change aucun fichier.
"""
import argparse
import base64
import io
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools'))
import bbanim  # noqa: E402

FACES = {
    "north": (("x1", "y1", "z0"), (-1, 0, 0), (0, -1, 0), (0, 0, -1)),
    "south": (("x0", "y1", "z1"), (1, 0, 0), (0, -1, 0), (0, 0, 1)),
    "east": (("x1", "y1", "z1"), (0, 0, -1), (0, -1, 0), (1, 0, 0)),
    "west": (("x0", "y1", "z0"), (0, 0, 1), (0, -1, 0), (-1, 0, 0)),
    "up": (("x1", "y1", "z1"), (-1, 0, 0), (0, 0, -1), (0, 1, 0)),
    "down": (("x1", "y0", "z0"), (-1, 0, 0), (0, 0, 1), (0, -1, 0)),
}
BG = (24, 18, 38)
CAP = 10  # au plus 10 x 10 cases par face (couleur moyenne)


def textures(model):
    out = []
    for t in model.get('textures', []):
        src = t.get('source', '')
        img = Image.open(io.BytesIO(base64.b64decode(src.split(',', 1)[1]))).convert('RGBA')
        out.append((np.asarray(img).astype(np.float32), img.size[0] / t.get('uv_width', img.size[0]),
                    img.size[1] / t.get('uv_height', model['resolution']['height'])))
    return out


def faces_of(model, rig, tex):
    """Cases colorées de chaque cube, en coordonnées locales du cube : (os, matrice du cube, coins, couleur, normale)."""
    cells = []
    for uid, bone in rig.cubes.items():
        e = rig.elements[uid]
        if e.get('visibility') is False:
            continue
        inf = e.get('inflate', 0)
        lo = np.array(e['from'], float) - inf
        hi = np.array(e['to'], float) + inf
        cor = {"x0": lo[0], "x1": hi[0], "y0": lo[1], "y1": hi[1], "z0": lo[2], "z1": hi[2]}
        o = np.array(e.get('origin', [0, 0, 0]), float)
        m = np.eye(4)
        m[:3, :3] = bbanim.rot(e.get('rotation', [0, 0, 0]))
        m[:3, 3] = o - m[:3, :3] @ o
        for name, (corner, ua, va, n) in FACES.items():
            f = e.get('faces', {}).get(name)
            if not f or f.get('texture') is None or 'uv' not in f:
                continue
            arr, sx, sy = tex[f['texture'] if isinstance(f['texture'], int) else 0]
            u0, v0, u1, v1 = f['uv']
            P0 = np.array([cor[c] for c in corner])
            ext = hi - lo
            su, sv = abs(np.dot(ua, ext)), abs(np.dot(va, ext))
            if su < 1e-6 and sv < 1e-6:
                continue
            nu = max(1, min(CAP, int(round(abs(u1 - u0) * sx))))
            nv = max(1, min(CAP, int(round(abs(v1 - v0) * sy))))
            U, V = np.array(ua) * su / nu, np.array(va) * sv / nv
            for j in range(nv):
                for i in range(nu):
                    a = (u0 + (u1 - u0) * i / nu) * sx, (u0 + (u1 - u0) * (i + 1) / nu) * sx
                    b = (v0 + (v1 - v0) * j / nv) * sy, (v0 + (v1 - v0) * (j + 1) / nv) * sy
                    xs = slice(int(min(a)), max(int(min(a)) + 1, int(math.ceil(max(a)))))
                    ys = slice(int(min(b)), max(int(min(b)) + 1, int(math.ceil(max(b)))))
                    px = arr[ys, xs].reshape(-1, 4)
                    vis = px[px[:, 3] > 8]
                    if len(vis) * 2 < len(px):
                        continue
                    col = vis[:, :3].mean(0)
                    pts = [P0 + U * i + V * j, P0 + U * (i + 1) + V * j, P0 + U * (i + 1) + V * (j + 1), P0 + U * i + V * (j + 1)]
                    cells.append((bone, m, np.array(pts), col, np.array(n, float)))
    return cells


def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    fwd = np.array([math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)])
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    return right, np.cross(right, fwd), fwd


def frame(rig, cells, mats, cam, view, size, extra_pts=()):
    right, up, fwd = cam
    (minx, miny, scale) = view
    W, H = size
    img = Image.new('RGB', (W, H), BG)
    d = ImageDraw.Draw(img)
    # sol : quadrillage à Y 0
    for k in range(-96, 97, 8):
        for a, b in (((k, 0, -96), (k, 0, 96)), ((-96, 0, k), (96, 0, k))):
            pa = [(np.dot(p, right) - minx) * scale for p in (a, b)]
            qa = [(-np.dot(p, up) - miny) * scale for p in (a, b)]
            d.line([(pa[0], qa[0]), (pa[1], qa[1])], fill=(44, 36, 66) if k else (70, 58, 100))
    L = np.array([-0.35, 1.0, -0.55])
    L /= np.linalg.norm(L)
    polys = []
    for bone, m, pts, col, n in cells:
        M = mats[bone] @ m if bone is not None else m
        R = M[:3, :3]
        wn = R @ n
        wn /= max(1e-9, np.linalg.norm(wn))
        if np.dot(wn, fwd) > 0.02:
            continue
        wp = (M @ np.c_[pts, np.ones(4)].T).T[:, :3]
        light = 0.6 + 0.4 * max(0.0, float(np.dot(wn, L)))
        sp = [((np.dot(p, right) - minx) * scale, (-np.dot(p, up) - miny) * scale) for p in wp]
        polys.append((float(np.mean(wp @ fwd)), sp, tuple(int(min(255, c * light)) for c in col)))
    polys.sort(key=lambda q: -q[0])
    for _, sp, c in polys:
        d.polygon(sp, fill=c, outline=c)
    for p, c in extra_pts:
        x, y = (np.dot(p, right) - minx) * scale, (-np.dot(p, up) - miny) * scale
        d.ellipse((x - 4, y - 4, x + 4, y + 4), outline=c, width=2)
    return img


def render(path, clip, secs=None, yaw=35, pitch=20, bake=False, fps=15, size=(420, 320), title=None, show_controls=False, view=None):
    model = bbanim.load(path)
    if bake:
        from blockbench_ik import bake_model
        import contextlib
        with contextlib.redirect_stdout(io.StringIO()):
            model = bake_model(model)
    rig = bbanim.Rig(model)
    tex = textures(model)
    cells = faces_of(model, rig, tex)
    anim = rig.anim(clip) if clip else None
    length = anim['length'] if anim else 1
    secs = secs or length
    cam = camera(yaw, pitch)
    n = max(1, int(round(secs * fps)))
    poses = [rig.pose(anim, (i / fps) % length if anim and anim.get('loop') == 'loop' else min(length, i / fps)) for i in range(n)]
    if view is None:
        right, up, fwd = cam
        allp = []
        for mats in poses[::max(1, n // 8)]:
            for bone, m, pts, col, nn in cells[::3]:
                M = mats[bone] @ m if bone is not None else m
                for p in (M @ np.c_[pts, np.ones(4)].T).T[:, :3]:
                    allp.append((np.dot(p, right), -np.dot(p, up)))
        allp = np.array(allp)
        lo, hi = allp.min(0), allp.max(0)
        hi[1] = max(hi[1], 4)
        scale = min((size[0] - 30) / (hi[0] - lo[0]), (size[1] - 50) / (hi[1] - lo[1]))
        view = (lo[0] - (size[0] / scale - (hi[0] - lo[0])) / 2, lo[1] - 34 / scale, scale)
    controls = [u for u in rig.order if rig.node(u).get('type') == 'null_object' and rig.node(u).get('ik_target')]
    frames = []
    font = ImageFont.load_default()
    for mats in poses:
        extra = [(rig.point(mats, u), (255, 200, 60)) for u in controls] if show_controls else []
        img = frame(rig, cells, mats, cam, view, size, extra)
        if title:
            ImageDraw.Draw(img).text((10, 8), title, fill=(235, 225, 255), font=font)
        frames.append(img)
    return frames, view


def save_gif(frames, out, fps=15):
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0)


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('model'); ap.add_argument('clip'); ap.add_argument('out')
    ap.add_argument('--bake', action='store_true'); ap.add_argument('--yaw', type=float, default=35)
    ap.add_argument('--pitch', type=float, default=20); ap.add_argument('--secs', type=float)
    ap.add_argument('--title')
    a = ap.parse_args()
    fr, _ = render(a.model, a.clip, a.secs, a.yaw, a.pitch, a.bake, title=a.title)
    save_gif(fr, a.out)
