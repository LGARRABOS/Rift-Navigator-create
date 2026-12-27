# Eau des recifs : dessin de surface de 8 x 8 blocs, ecume, reflets du fond, rayons, poussieres. Gris clairs, teintes par client/ReefWater.
# Il faut numpy et PIL. Lancer depuis la racine, apres make_terrain.py : python tools/make_reef_water.py
import json
from pathlib import Path

import numpy as np
from PIL import Image

RES = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/therift/textures'
BLOCK, EFFECT = RES / 'block', RES / 'effect/water'
N, FRAMES = 64, 32
YY, XX = np.mgrid[0:N, 0:N] + .5


def noise(n, seed):
    """Bruit lisse qui boucle tous les 64 pixels, n cases de cote."""
    v = np.random.default_rng(seed).random((n, n))
    x, y = XX * n / N, YY * n / N
    i, j = x.astype(int), y.astype(int)
    s = lambda t: t * t * (3 - 2 * t)
    u, w = s(x - i), s(y - j)
    f = lambda a, b: v[b % n, a % n]
    return (f(i, j) * (1 - u) + f(i + 1, j) * u) * (1 - w) + (f(i, j + 1) * (1 - u) + f(i + 1, j + 1) * u) * w


WX, WY = XX + 10 * (noise(4, 31) - .5), YY + 10 * (noise(4, 37) - .5)


def net(n, seed, t, dx=0, dy=0):
    """Distance au bord des mailles d'un filet mouvant : petit = sur une ligne. Boucle dans l'espace et dans le temps."""
    r = np.random.default_rng(seed)
    a, g = r.random((n, n)), N / n
    x, y = (WX + dx) / g, (WY + dy) / g
    cx, cy = np.floor(x).astype(int), np.floor(y).astype(int)
    d = []
    for i in range(-2, 3):
        for j in range(-2, 3):
            p = 2 * np.pi * (a[(cy + j) % n, (cx + i) % n] + t)
            d.append(np.hypot(cx + i + .5 + .42 * np.sin(p) - x, cy + j + .5 + .42 * np.cos(p) - y))
    d = np.sort(np.array(d), axis=0)
    return d[1] - d[0]


def surface(t):
    """Surface : 128 pixels pour 8 x 8 blocs. Filet jamais interrompu (Luc, 27 decembre 2026 : les traits « ne se connectent pas »),
    aux mailles courbes et inegales ; seule l'epaisseur des traits change d'un endroit a l'autre."""
    size, n = 128, 6
    y, x = (np.mgrid[0:size, 0:size] + .5) / size
    w = 2 * np.pi
    # houle : deforme les mailles, boucle dans l'espace et dans le temps
    u = x + .034 * np.sin(w * (2 * y + t)) + .020 * np.sin(w * (4 * y - x - t)) + .011 * np.sin(w * (7 * y + 3 * x + 2 * t))
    v = y + .034 * np.sin(w * (2 * x - t) + 1) + .020 * np.sin(w * (5 * x + y + t)) + .011 * np.sin(w * (8 * x - 2 * y - t) + 2)
    r = np.random.default_rng(41)
    a, b = r.random((n, n)), r.random((n, n)) * .16 + .26
    cx, cy = np.floor(u * n).astype(int), np.floor(v * n).astype(int)
    d = []
    for i in range(-2, 3):
        for j in range(-2, 3):
            p, q = w * (a[(cy + j) % n, (cx + i) % n] + t), b[(cy + j) % n, (cx + i) % n]
            d.append(np.hypot(cx + i + .5 + q * np.sin(p) - u * n, cy + j + .5 + q * np.cos(p) - v * n))
    d = np.sort(np.array(d), axis=0)
    edge = d[1] - d[0]
    # grandes zones plus ou moins brillantes
    wide = .5 + .25 * np.sin(w * (x + 2 * y - t)) + .25 * np.sin(w * (2 * x - y + t) + 2)
    out = np.select([edge < .22, edge < .5], [.835, .80], .775)
    out = np.where(edge < .075 + .075 * wide, .885, out)
    out = np.where(edge < .036 + .042 * wide * wide, 1, out)
    return grey(out, np.select([out > .95, out > .88], [.96, .91], .85))


def save(path, frames, time=None):
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.concatenate(frames).clip(0, 255).astype(np.uint8)).save(path, optimize=True)
    if time:
        Path(str(path) + '.mcmeta').write_text(json.dumps({'animation': {'frametime': time}}, indent=2) + '\n', encoding='utf-8', newline='\n')


def grey(v, a):
    return np.dstack([v * 255] * 3 + [a * 255])


def main():
    surf, foam, caus = [], [], []
    lace = noise(8, 15)
    for f in range(FRAMES):
        t = f / FRAMES
        surf.append(surface(t))
        a = net(8, 5, t)
        foam.append(grey(np.ones((N, N)), np.select([a < .16 + .2 * lace, a < .3 + .2 * lace], [1, .47], 0)))
        a = np.minimum(net(5, 21, t), net(7, 22, t, 9, 4) * 1.5)
        caus.append(grey(np.select([a < .05, a < .10, a < .17], [1, .55, .2], 0), np.ones((N, N))))
    save(BLOCK / 'reef_water.png', surf, 3)
    save(BLOCK / 'reef_water_foam.png', foam, 4)
    save(EFFECT / 'caustics.png', caus)
    u = np.abs(XX / N - .5) * 2
    q = np.maximum(0, 1 - u) ** 1.3 * (1 - YY / N) ** 1.1
    save(EFFECT / 'ray.png', [grey(q, np.ones((N, N)))])
    r = np.hypot(XX[:8, :8] - 4, YY[:8, :8] - 4)
    save(EFFECT / 'mote.png', [grey(np.select([r < 1.2, r < 2.4, r < 3.6], [1, .5, .16], 0), np.ones((8, 8)))])
    # cascades et bords : l'eau de faille en gris, pour prendre la teinte des recifs
    for src, dst in (('rift_water_still', 'reef_water_small'), ('rift_water_flow', 'reef_water_flow')):
        im = np.asarray(Image.open(BLOCK / f'{src}.png').convert('RGBA')).astype(float)
        l = im[..., :3].mean(axis=2)
        l = .66 + .34 * (l - l.min()) / (l.max() - l.min())
        Image.fromarray(grey(l, im[..., 3] / 255).astype(np.uint8)).save(BLOCK / f'{dst}.png', optimize=True)
        (BLOCK / f'{dst}.png.mcmeta').write_text((BLOCK / f'{src}.png.mcmeta').read_text(encoding='utf-8'), encoding='utf-8', newline='\n')


if __name__ == '__main__':
    main()
