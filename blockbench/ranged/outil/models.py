# Boucliers : feuille de texture 32 x 32 et modele en boites, d'apres les faces de draw.py ; fleche en vol.
# Ecrit ../textures et ../models. Il faut Pillow. Lancer draw.py d'abord : python draw.py && python models.py
import json
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent.parent
TEX = HERE / 'textures'
W, H = 14, 22


def rgb(h, a=255): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


GEM = (('ffd0fa', 'ff78f0', 'ff78f0', 'b84cc8'), ('ff78f0', 'ffb0f6', 'ff78f0', 'b84cc8'),
       ('ff78f0', 'ff78f0', 'd85cd8', '8c36a0'), ('b84cc8', 'b84cc8', '8c36a0', '8c36a0'))


def back(p): return tuple(int(c * .55 + k * .4) for c, k in zip(p[:3], (30, 18, 42))) + (255,)


def uv(x0, y0, x1, y1): return [x0 / 2, y0 / 2, x1 / 2, y1 / 2]


def faces(f, x0, y0, x1, y1):
    """Boite dont la face avant couvre les pixels x0..x1, y0..y1 (exclus) : cotes pris sur les pixels du bord."""
    return {'south': uv(x0, y0, x1, y1), 'north': uv(16 + W - x1, y0, 16 + W - x0, y1), 'east': uv(x1 - 1, y0, x1, y1),
            'west': uv(x0, y0, x0 + 1, y1), 'up': uv(x0, y0, x1, y0 + 1), 'down': uv(x0, y1 - 1, x1, y1)}


def box(a, b, f): return {'from': a, 'to': b, 'faces': {k: {'uv': v, 'texture': '#shield'} for k, v in f.items()}}


def plate(im, x0, x1, y0, y1, z0, z1):
    """Une boite par suite de lignes de meme largeur."""
    out, run = [], None
    for y in range(y0, y1 + 1):
        xs = [x for x in range(x0, x1 + 1) if y < y1 and im.getpixel((x, y))[3]]
        now = (xs[0], xs[-1] + 1) if xs else None
        if run and run[0] != now:
            (a, b), top = run
            out.append(box([a - W / 2, H / 2 - y, z0], [b - W / 2, H / 2 - top, z1], faces(im, a, top, b, y)))
            run = None
        if now and not run: run = (now, y)
    return out


def shield(kind, name):
    im = Image.open(TEX / f'bouclier_{kind}_face.png').convert('RGBA')
    sheet = Image.new('RGBA', (32, 32)); front = im.copy()
    if kind == 'ecorce':  # l'ecorce continue sous la bande
        for y in range(8, 11):
            for x in range(W): front.putpixel((x, y), im.getpixel((x, y + 3)))
    sheet.paste(front, (0, 0))
    for y in range(H):
        for x in range(W):
            if front.getpixel((x, y))[3]: sheet.putpixel((16 + W - 1 - x, y), back(front.getpixel((x, y))))
    sheet.paste(im.crop((0, 8, W, 11)), (0, 24))
    for y in range(4):
        for x in range(4): sheet.putpixel((16 + x, 24 + y), rgb(GEM[y][x]))
    for y in range(4):
        for x in range(4): sheet.putpixel((24 + x, 24 + y), rgb(('64487c', '46305a')[(x + y) % 3 == 0]))
    sheet.save(TEX / f'{name}.png')
    if kind == 'cristal':
        parts = plate(front, 0, 13, 0, 22, 1, 2)
        parts += plate(front, 3, 10, 2, 17, 2, 2.7)
        parts.append(box([-2, -.5, 2.7], [2, 3.5, 3.7], {k: uv(16, 24, 20, 28) for k in ('north', 'south', 'east', 'west', 'up', 'down')}))
    else:
        parts = [b for x0, x1, z in ((0, 2, 1), (3, 6, 1.6), (7, 10, 1.3), (11, 13, .8)) for b in plate(front, x0, x1, 0, 22, z, z + 1.3)]
        side = uv(0, 24, 1, 27)
        parts.append(box([-7.3, 0, .6], [7.3, 3, 3.3], {'south': uv(0, 24, 14, 27), 'north': uv(0, 24, 14, 27), 'east': side, 'west': side,
                                                        'up': uv(0, 24, 14, 25), 'down': uv(0, 26, 14, 27)}))
    parts.append(box([-1, -3, -4], [1, 3, .95], {k: uv(24, 24, 28, 28) for k in ('north', 'south', 'east', 'west', 'up', 'down')}))
    (HERE / 'models').mkdir(exist_ok=True)
    (HERE / 'models' / f'{name}.json').write_text(json.dumps({'texture_size': [32, 32], 'elements': parts}, indent=1) + '\n', newline='\n')
    print(name, len(parts), 'boites')


def arrow():
    """Fleche en vol : meme decoupe que celle de Minecraft (hampe 16 x 5, empennage 5 x 5), dessin a nous."""
    im = Image.new('RGBA', (32, 32)); w1, w2, p1, p2 = '64487c', '46305a', 'ff78f0', 'b84cc8'
    rows = [[p2, p1, p2] + [None] * 13,
            [None, p2, p1, p2] + [None] * 7 + ['46a0be', 'a0f0fa', 'e6ffff', None, None],
            [w2, w2, w2] + [w1, w1, w2, w1, w1, w1, w2] + ['46a0be', '6ed2e6', 'a0f0fa', 'e6ffff', 'e6ffff', 'ffffff'],
            [None, p2, p1, p2] + [None] * 7 + ['46a0be', '6ed2e6', 'a0f0fa', None, None],
            [p2, p1, p2] + [None] * 13]
    tail = [[None, None, p2, None, None], [None, None, p1, None, None], [p2, p1, w1, p1, p2], [None, None, p1, None, None], [None, None, p2, None, None]]
    for y, row in enumerate(rows + tail):
        for x, c in enumerate(row):
            if c: im.putpixel((x, y), rgb(c))
    im.save(TEX / 'fleche_cristal_vol.png')


shield('cristal', 'rift_crystal_shield'); shield('ecorce', 'petrified_bark_shield'); arrow()
