"""Herbe de faille v3, à partir de la texture donnée par Luc le 21 décembre 2026 (rendu isométrique d'un bloc,
reference/herbe_luc_21dec.png) : on relève le dessus et le côté (16 x 16) sur le rendu, on retire l'ombrage des côtés,
on réduit à une palette nette, puis on décline.

python3 -I -B blockbench/terrain/grass3.py -> variantes_v3/<id>_top.png, <id>_side.png, planche_herbe_v3.png
"""
import os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'machines'))
from blockmodel import Model, render, board

OUT = os.path.join(HERE, 'variantes_v3')
REF = np.array(Image.open(os.path.join(HERE, 'reference', 'herbe_luc_21dec.png')).convert('RGB')).astype(float)
DIRT = np.array(Image.open(os.path.join(HERE, 'textures', 'terre_de_faille.png')).convert('RGB'))
T, L, R, F, D = map(np.array, ([150, 2.], [16, 68.], [284, 68.], [150, 134.], [0, 163.]))


def sample(o, du, dv, k=1.0):
    t = np.zeros((16, 16, 3))
    for v in range(16):
        for u in range(16):
            p = o + du * (u + .5) / 16 + dv * (v + .5) / 16
            x, y = int(round(p[0])), int(round(p[1]))
            t[v, u] = REF[y - 1:y + 2, x - 1:x + 2].reshape(-1, 3).mean(0) / k
    return t


def kmeans(px, n, seed=1):
    r = np.random.default_rng(seed)
    c = px[r.choice(len(px), n, replace=False)]
    for _ in range(30):
        lab = ((px[:, None] - c[None]) ** 2).sum(2).argmin(1)
        c = np.array([px[lab == i].mean(0) if (lab == i).any() else c[i] for i in range(n)])
    return c, lab


def quant(t, n):
    c, lab = kmeans(t.reshape(-1, 3), n)
    return np.clip(c[lab].reshape(16, 16, 3), 0, 255).astype(np.uint8)


top0 = quant(sample(T, R - T, L - T), 8)
side0 = quant(sample(L, F - L, D, 0.8), 10)          # face gauche du rendu, ombrage 0,8 retiré


def adjust(t, sat=1.0, bright=1.0):
    t = t.astype(float)
    g = t.mean(2, keepdims=True)
    return np.clip((g + (t - g) * sat) * bright, 0, 255).astype(np.uint8)


def sparkles(t, cols, n, seed):
    t = t.copy(); r = np.random.default_rng(seed)
    for i in range(n):
        x, y = r.integers(0, 16, 2); t[y, x] = cols[i % len(cols)]
    return t


def on_rift_dirt(top, side):
    """Côté : la bordure d'herbe de Luc (pixels verts/bleus) posée sur la terre de faille du mod."""
    s = DIRT.copy()
    green = side[:, :, 1].astype(int) > side[:, :, 0].astype(int) + 8
    s[green] = side[green]
    return s


VARIANTS = [
    ('a_fidele', 'Fidèle', 'ta texture relevée telle quelle (palette nette)', top0, side0),
    ('b_eclats', 'Fidèle + éclats', 'quelques points cyan et violets de faille', sparkles(top0, [(120, 236, 240), (186, 120, 255)], 4, 3),
     side0),
    ('c_vive', 'Plus vive', 'couleurs plus saturées, un peu plus claire', adjust(top0, 1.25, 1.12), adjust(side0, 1.15, 1.08)),
    ('d_terre_faille', 'Sur terre de faille', 'ton herbe, côté sur la terre violette du mod (raccord avec le bloc de terre)',
     top0, on_rift_dirt(top0, side0)),
]


def main():
    os.makedirs(OUT, exist_ok=True)
    cards = []
    for vid, name, sub, tp, sd in VARIANTS:
        tpi, sdi = Image.fromarray(tp).convert('RGBA'), Image.fromarray(sd).convert('RGBA')
        tpi.save(os.path.join(OUT, vid + '_top.png')); sdi.save(os.path.join(OUT, vid + '_side.png'))
        Tx = {'top': tpi, 'side': sdi, 'dirt': Image.fromarray(DIRT).convert('RGBA')}
        ms, offs = [], {}
        for gx in range(3):
            for gz in range(3):
                m = Model('g', Tx)
                m.box((0, 0, 0), (16, 16, 16), 'side', faces={'up': 'top', 'down': 'dirt', 'north': 'side',
                                                                'south': 'side', 'east': 'side', 'west': 'side'})
                offs[len(ms)] = (gx * 16, 0, gz * 16); ms.append(m)
        iso = render(ms, offsets=offs, yaw=35, pitch=30, S=5)
        tile = Image.new('RGBA', (48, 48))
        for a in range(3):
            for b in range(3):
                tile.paste(tpi, (a * 16, b * 16))
        tile = tile.resize((240, 240), Image.NEAREST)
        im = Image.new('RGBA', (iso.width + 260, max(iso.height, 240)))
        im.alpha_composite(iso, (0, (im.height - iso.height) // 2)); im.alpha_composite(tile, (iso.width + 20, (im.height - 240) // 2))
        cards.append((name, sub, im))
    board('THE RIFT — herbe de faille v3', 'À partir de ta texture · dessus en mosaïque 3 x 3 à droite de chaque bloc',
          cards, os.path.join(HERE, 'planche_herbe_v3.png'), cols=2, cw=640, ch=420)


if __name__ == '__main__':
    main()
