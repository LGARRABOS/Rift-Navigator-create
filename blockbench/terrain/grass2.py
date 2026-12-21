"""Variantes de l'herbe de faille (retour de Luc du 21 décembre 2026 : le dessus ressemble au nylium distordu du Nether,
« en moche »). Texture à brins fins comme l'herbe vanilla (bruit pixel + petits brins), au lieu de taches.

python3 -I -B blockbench/terrain/grass2.py -> variantes/<id>_top.png, <id>_side.png, planche_herbe_v2.png
"""
import os, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'machines'))
from blockmodel import Model, render, board

OUT = os.path.join(HERE, 'variantes')
DIRT = Image.open(os.path.join(HERE, 'textures', 'terre_de_faille.png')).convert('RGB')

# id : (nom, 5 tons du plus sombre au plus clair, couleur des points, densité des points)
VARIANTS = {
    'a_crepuscule': ('Mousse de crépuscule', [(38, 66, 74), (52, 88, 92), (68, 110, 108), (88, 132, 124), (116, 158, 146)],
                     (196, 160, 255), 3),
    'b_lilas': ('Herbe lilas', [(70, 48, 104), (92, 64, 132), (116, 84, 160), (142, 108, 186), (176, 142, 214)],
                (130, 236, 240), 3),
    'c_argent': ('Herbe argentée', [(62, 70, 92), (82, 92, 116), (104, 116, 140), (130, 142, 164), (164, 174, 194)],
                 (200, 130, 255), 4),
    'd_vert_irise': ('Vert irisé', [(36, 74, 58), (48, 96, 70), (62, 118, 84), (82, 140, 96), (112, 166, 118)],
                     (186, 120, 255), 3),
}


def top(cols, dot, ndots, seed):
    r = np.random.default_rng(seed)
    f = r.normal(0, 1, (16, 16))
    f += 0.35 * np.roll(f, 1, 0)                      # léger lien vertical : effet de brins
    idx = np.digitize(f, [-1.3, -0.45, 0.35, 1.15])
    t = np.array(cols, np.uint8)[idx]
    for _ in range(14):                               # brins : 2 px clair au-dessus d'un sombre
        x, y = r.integers(0, 16, 2)
        t[y, x] = cols[4]; t[(y + 1) % 16, x] = cols[3]; t[(y + 2) % 16, x] = cols[1]
    for _ in range(ndots):                            # lueurs rares
        x, y = r.integers(0, 16, 2)
        t[y, x] = dot
    return t


def side(cols, seed):
    r = np.random.default_rng(seed)
    t = np.array(DIRT).copy()
    tp = top(cols, cols[2], 0, seed + 7)
    for x in range(16):
        d = 3 + int(r.integers(0, 2)) + (1 if r.random() < 0.25 else 0)
        t[:d, x] = tp[:d, x]
        t[d - 1, x] = cols[0]
        if r.random() < 0.18:                         # petite mèche qui pend
            t[d, x] = cols[1]
    return t


def main():
    os.makedirs(OUT, exist_ok=True)
    cards = []
    cur = {'top': Image.open(os.path.join(HERE, 'textures', 'herbe_de_faille_dessus.png')).convert('RGBA'),
           'side': Image.open(os.path.join(HERE, 'textures', 'herbe_de_faille_cote.png')).convert('RGBA')}
    sets = [('actuelle', 'Actuelle (refusée)', cur['top'], cur['side'])]
    for i, (vid, (name, cols, dot, n)) in enumerate(VARIANTS.items()):
        tp = Image.fromarray(top(cols, dot, n, 40 + i)).convert('RGBA')
        sd = Image.fromarray(side(cols, 60 + i)).convert('RGBA')
        tp.save(os.path.join(OUT, vid + '_top.png')); sd.save(os.path.join(OUT, vid + '_side.png'))
        sets.append((vid, name, tp, sd))
    for vid, name, tp, sd in sets:
        T = {'top': tp, 'side': sd, 'dirt': DIRT.convert('RGBA')}
        ms, offs = [], {}
        for gx in range(3):
            for gz in range(3):
                m = Model('g', T)
                m.box((0, 0, 0), (16, 16, 16), 'side', faces={'up': 'top', 'down': 'dirt', 'north': 'side',
                                                                'south': 'side', 'east': 'side', 'west': 'side'})
                offs[len(ms)] = (gx * 16, 0, gz * 16); ms.append(m)
        iso = render(ms, offsets=offs, yaw=35, pitch=30, S=5)
        tile = Image.new('RGBA', (16 * 3, 16 * 3))
        for a in range(3):
            for b in range(3):
                tile.paste(tp, (a * 16, b * 16))
        tile = tile.resize((240, 240), Image.NEAREST)
        im = Image.new('RGBA', (iso.width + 260, max(iso.height, 240)))
        im.alpha_composite(iso, (0, (im.height - iso.height) // 2)); im.alpha_composite(tile, (iso.width + 20, (im.height - 240) // 2))
        cards.append((name, 'dessus en mosaïque 3 x 3 à droite', im))
    board('THE RIFT — herbe de faille v2', 'Brins fins comme l\'herbe vanilla, au lieu de taches · 4 teintes à choisir',
          cards, os.path.join(HERE, 'planche_herbe_v2.png'), cols=2, cw=640, ch=420)


if __name__ == '__main__':
    main()
