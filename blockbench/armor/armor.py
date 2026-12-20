"""Textures d'armure portée (couches 1 et 2, 64 x 32) des séries cristal de faille et écorce pétrifiée.

python3 -I -B blockbench/armor/armor.py  -> blockbench/armor/textures/<matière>_layer_1|2.png + aperçu
Palettes reprises des icônes validées (planche_objets_v1).
"""
import os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, 'textures')

# Boîtes du modèle humanoïde : (origine UV, largeur, hauteur, profondeur)
HEAD = ((0, 0), 8, 8, 8)
BODY = ((16, 16), 8, 12, 4)
ARM = ((40, 16), 4, 12, 4)
LEG = ((0, 16), 4, 12, 4)


def faces(box):
    (u, v), w, h, d = box
    return {
        'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h),
    }


SERIES = {
    'rift_crystal': dict(
        outline=(36, 86, 112), trim=(64, 150, 178), dark=(88, 186, 210), mid=(110, 210, 230),
        light=(160, 240, 250), shine=(230, 255, 255), gem=(255, 120, 240), gem_dark=(190, 70, 180)),
    'petrified_bark': dict(
        outline=(58, 56, 72), trim=(84, 82, 100), dark=(110, 108, 126), mid=(140, 138, 156),
        light=(176, 174, 192), shine=(196, 194, 210), gem=(140, 240, 255), gem_dark=(70, 170, 200)),
}


def base_color(name, p, x, y, rnd):
    if name == 'rift_crystal':
        # facettes en diagonale, reflets clairs rares
        band = ((x + 2 * y) // 3 + (x - y) // 5) % 4
        c = [p['mid'], p['light'], p['mid'], p['dark']][band]
        if rnd.random() < 0.06:
            c = p['shine']
        return c
    # écorce : fil vertical irrégulier, nœuds sombres
    col = (x * 7 + (x // 2) * 3) % 5
    c = [p['mid'], p['light'], p['mid'], p['dark'], p['mid']][col]
    if rnd.random() < 0.10:
        c = p['dark']
    if rnd.random() < 0.04:
        c = p['light']
    return c


def paint(img, name, rect, mask, rnd, gems=()):
    p = SERIES[name]
    x0, y0, w, h = rect
    on = lambda i, j: 0 <= i < w and 0 <= j < h and mask(i, j, w, h)
    for j in range(h):
        for i in range(w):
            if not on(i, j):
                continue
            edge = not (on(i - 1, j) and on(i + 1, j) and on(i, j - 1) and on(i, j + 1))
            c = p['trim'] if edge else base_color(name, p, x0 + i, y0 + j, rnd)
            if edge and (j == 0 or not on(i, j - 1)):
                c = p['light'] if name == 'rift_crystal' else p['trim']
            img.putpixel((x0 + i, y0 + j), c + (255,))
    for (gi, gj, size) in gems:
        for dj in range(size):
            for di in range(size):
                c = p['gem'] if (di + dj) < size else p['gem_dark']
                img.putpixel((x0 + gi + di, y0 + gj + dj), c + (255,))


FULL = lambda i, j, w, h: True


def rows(a, b):
    return lambda i, j, w, h: a <= j < b


def helmet_front(i, j, w, h):
    if j < 3:
        return True                      # front
    if i in (0, w - 1):
        return j < 6                     # joues
    return False


def layer1(name):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rnd = random.Random(name + '1')
    # casque
    for f, r in faces(HEAD).items():
        if f == 'bottom':
            continue
        if f == 'front':
            gems = [(3, 0, 2)] if name == 'rift_crystal' else [(3, 1, 1), (4, 1, 1)]
            paint(img, name, r, helmet_front, rnd, gems)
        elif f in ('left', 'right', 'back'):
            paint(img, name, r, rows(0, 7), rnd)
        else:
            paint(img, name, r, FULL, rnd)
    # plastron
    for f, r in faces(BODY).items():
        if f == 'bottom':
            continue
        gems = []
        if f == 'front':
            gems = [(3, 3, 2)] if name == 'rift_crystal' else [(3, 3, 1), (4, 3, 1), (3, 6, 1), (4, 6, 1)]
        paint(img, name, r, FULL if f == 'top' else rows(0, 11), rnd, gems)
    for f, r in faces(ARM).items():   # épaulières
        if f == 'bottom':
            continue
        paint(img, name, r, FULL if f == 'top' else rows(0, 6), rnd,
              [(1, 1, 1)] if (f == 'right' and name == 'petrified_bark') else [])
    # bottes
    for f, r in faces(LEG).items():
        if f == 'top':
            continue
        paint(img, name, r, FULL if f == 'bottom' else rows(7, 12), rnd,
              [(1, 8, 1)] if (f == 'front' and name == 'petrified_bark') else [])
    return img


def layer2(name):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rnd = random.Random(name + '2')
    for f, r in faces(BODY).items():   # ceinture
        if f in ('top', 'bottom'):
            continue
        gems = [(3, 9, 2)] if (f == 'front') else []
        paint(img, name, r, rows(8, 12), rnd, gems)
    for f, r in faces(LEG).items():
        if f in ('top', 'bottom'):
            continue
        paint(img, name, r, rows(0, 10), rnd,
              [(1, 5, 1)] if (f == 'front' and name == 'rift_crystal') else [])
    return img


def preview(layers, path):
    """Joueur de face et de dos (faces dépliées), x8, sur fond sombre, couche 2 sous la couche 1."""
    S = 8
    sheet = Image.new('RGBA', ((16 + 4) * 2 * len(layers) * S + 4 * S, 36 * S), (26, 18, 40, 255))
    skin = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def blit(dst, src, rect, at, flip=False):
        x, y, w, h = rect
        part = src.crop((x, y, x + w, y + h))
        if flip:
            part = part.transpose(Image.FLIP_LEFT_RIGHT)
        dst.alpha_composite(part, at)
    ox = 2
    for name, (l1, l2) in layers:
        for view in ('front', 'back'):
            fig = Image.new('RGBA', (16, 34), (0, 0, 0, 0))
            # silhouette du joueur
            for (x, y, w, h, c) in [(4, 1, 8, 8, (210, 170, 140)), (4, 9, 8, 12, (70, 90, 140)),
                                    (0, 9, 4, 12, (210, 170, 140)), (12, 9, 4, 12, (210, 170, 140)),
                                    (4, 21, 4, 12, (60, 60, 90)), (8, 21, 4, 12, (60, 60, 90))]:
                for yy in range(y, y + h):
                    for xx in range(x, x + w):
                        fig.putpixel((xx, yy), c + (255,))
            for lay in (l2, l1):
                blit(fig, lay, faces(HEAD)[view], (4, 1))
                blit(fig, lay, faces(BODY)[view], (4, 9))
                blit(fig, lay, faces(ARM)[view], (0, 9))
                blit(fig, lay, faces(ARM)[view], (12, 9), True)
                blit(fig, lay, faces(LEG)[view], (4, 21))
                blit(fig, lay, faces(LEG)[view], (8, 21), True)
            sheet.alpha_composite(fig.resize((16 * S, 34 * S), Image.NEAREST), (ox * S, S))
            ox += 18
        ox += 2
    sheet.save(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    layers = []
    for name in SERIES:
        l1, l2 = layer1(name), layer2(name)
        l1.save(os.path.join(OUT, name + '_layer_1.png'))
        l2.save(os.path.join(OUT, name + '_layer_2.png'))
        layers.append((name, (l1, l2)))
        Image.new('RGBA', (1, 1))
    preview(layers, os.path.join(HERE, 'apercu_armures_v1.png'))
    # textures agrandies pour contrôle
    for name in SERIES:
        for k in (1, 2):
            im = Image.open(os.path.join(OUT, '%s_layer_%d.png' % (name, k)))
            bg = Image.new('RGBA', im.size, (40, 30, 56, 255)); bg.alpha_composite(im)
            bg.resize((64 * 8, 32 * 8), Image.NEAREST).save('/tmp/arm_%s_%d.png' % (name, k))


if __name__ == '__main__':
    main()
