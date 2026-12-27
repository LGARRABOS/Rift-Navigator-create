"""Rendu rapide d'un modèle bbent (tampon de profondeur, perspective), pour les grands modèles et les animations.

view(modèles, yaw, pitch, dist, cible, (largeur, hauteur)) -> image RGBA sur fond transparent.
"""
import math
import numpy as np
from PIL import Image, ImageFilter
from bbent import FACES, FACE_GEOM, NORMALS, face_rects, rot_matrix, camera

LIGHT = np.array([-0.45, 1.0, -0.6]); LIGHT /= np.linalg.norm(LIGHT)


def bone_matrix(b):
    M = np.eye(4)
    while b:
        if any(b.rot):
            R = np.eye(4); R[:3, :3] = rot_matrix(*b.rot)
            p = np.array(b.pivot, float)
            R[:3, 3] = p - R[:3, :3] @ p
            M = R @ M
        b = b.parent
    return M


def view(models, yaw, pitch, dist, target, size, fov=30, ss=2, bloom=1.0):
    W, H = size[0] * ss, size[1] * ss
    right, up, fwd = camera(yaw, pitch)
    eye = np.array(target, float) - fwd * dist
    foc = H / 2 / math.tan(math.radians(fov / 2))
    zb = np.full((H, W), np.inf, np.float32)
    col = np.zeros((H, W, 4), np.uint8)
    glo = np.zeros((H, W, 4), np.uint8)
    for m in models:
        tex, gl = np.asarray(m.tex), np.asarray(m.glow)
        mats = {}
        for c in m.cubes:
            M = mats.setdefault(id(c.bone), bone_matrix(c.bone))
            ends = {"0": [v - c.inflate for v in c.frm], "1": [v + c.inflate for v in c.to]}
            rects = face_rects(c)
            for f in FACES:
                u0, v0, fw, fh = rects[f]
                if not fw or not fh:
                    continue
                n = M[:3, :3] @ np.array(NORMALS[f], float)
                o, ua, va = FACE_GEOM[f]
                P0 = np.array([ends[o[k][1]][k] for k in range(3)])
                U = M[:3, :3] @ (np.array(ua, float) * (fw + 2 * c.inflate))
                V = M[:3, :3] @ (np.array(va, float) * (fh + 2 * c.inflate))
                P0 = M[:3, :3] @ P0 + M[:3, 3]
                flat = 0 in c.size
                if not flat and np.dot(n, P0 - eye) >= 0:
                    continue
                pts = np.array([P0, P0 + U, P0 + V, P0 + U + V]) - eye
                z = pts @ fwd
                if (z < 1).any():
                    continue
                sx, sy = W / 2 + foc * (pts @ right) / z, H / 2 - foc * (pts @ up) / z
                x0, x1 = max(0, int(sx.min())), min(W, int(sx.max()) + 2)
                y0, y1 = max(0, int(sy.min())), min(H, int(sy.max()) + 2)
                if x0 >= x1 or y0 >= y1:
                    continue
                gx = (np.arange(x0, x1) + 0.5 - W / 2) / foc
                gy = -(np.arange(y0, y1) + 0.5 - H / 2) / foc
                D = fwd + gx[None, :, None] * right + gy[:, None, None] * up
                den = D @ n
                with np.errstate(divide="ignore", invalid="ignore"):
                    t = np.dot(P0 - eye, n) / den
                    rel = D * t[..., None] - (P0 - eye)
                    u, v = rel @ U / (U @ U), rel @ V / (V @ V)
                    ok = (u >= 0) & (u < 1) & (v >= 0) & (v < 1) & (t < zb[y0:y1, x0:x1]) & (t > 0)
                if not ok.any():
                    continue
                ti, tj = u0 + (u[ok] * fw).astype(int), v0 + (v[ok] * fh).astype(int)
                px, g = tex[tj, ti], gl[tj, ti]
                keep = px[:, 3] > 20
                yy, xx = np.nonzero(ok)
                yy, xx, px, g = yy[keep] + y0, xx[keep] + x0, px[keep], g[keep]
                nn = n if np.dot(n, P0 - eye) < 0 else -n
                li = 0.62 + 0.42 * max(0.0, float(nn @ LIGHT))
                if nn[1] < -0.5:
                    li = 0.66
                rgb = np.where(g[:, 3:] > 0, px[:, :3], px[:, :3] * np.array([li, li, min(1.0, li * 1.06)]))
                col[yy, xx, :3] = np.clip(rgb, 0, 255); col[yy, xx, 3] = 255
                glo[yy, xx] = np.where(g[:, 3:] > 0, g, 0)
                zb[yy, xx] = t[ok][keep]
    img = Image.fromarray(col).resize(size, Image.BOX)
    g = Image.fromarray(glo).resize((size[0] // 2, size[1] // 2), Image.BOX)
    k = max(2, size[1] / 220)
    ga = np.asarray(g).astype(float); ga[..., :3] *= ga[..., 3:] / 255
    b = Image.fromarray(ga.astype(np.uint8)[..., :3]).filter(ImageFilter.GaussianBlur(k)).resize(size, Image.BILINEAR)
    return img, b, bloom


def compose(bg, view_out):
    img, b, bloom = view_out
    out = bg.convert("RGB")
    out.paste(img.convert("RGB"), (0, 0), img.getchannel("A"))
    a = np.asarray(out).astype(np.uint16) + (np.asarray(b) * (bloom * 0.9)).astype(np.uint16)
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
