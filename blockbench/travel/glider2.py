"""Planeur de faille v2 (demande de Luc du 20 décembre 2026 : « l'item rend super mal visuellement », tout refaire).

Aile delta en flèche (nez au nord), envergure 48 px (3 blocs), dièdre en marches, membrane violette dégradée,
bord d'attaque en métal clair avec un tube de cristal, nervures d'énergie, ailettes de cristal cyan aux bouts,
quille, mât et trapèze de pilotage. Tenu à la main, bras le long du corps : la barre est dans la main (origine
(8, 0, 8)), l'aile passe au-dessus de la tête. Nouvelle icône 16 x 16.

python3 -I -B blockbench/travel/glider2.py -> models/rift_glider_worn.json, bbmodel/, textures/glider_*.png,
textures/rift_glider_icon.png, rendus/planeur_de_faille_v2*.png, planche_planeur_v2.png
"""
import os, sys, random
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'machines'))
from PIL import Image
from blockmodel import Model, render, board, save
import textures_gen as tg
from textures_gen import new, shade, mix, EN, ENC, ENB, TRIM, TRIMD

T = tg.make()
r = random.Random(11)

# ---------- textures
LIL, VIO, DEEP = (214, 168, 255), (150, 82, 222), (78, 36, 132)
im = new()   # membrane : bandes de 4 px (deux tons), dégradé de l'avant (clair) vers l'arrière (foncé)
for y in range(16):
    for x in range(16):
        t = y / 15
        c = mix(LIL, VIO, min(1, t * 1.6)) if t < 0.62 else mix(VIO, DEEP, (t - 0.62) / 0.38)
        if (x // 4) % 2:
            c = shade(c, 0.9)
        if x % 4 == 0:
            c = shade(c, 0.72)          # couture
        if y == 11:
            c = mix(c, ENB, 0.55)       # filet d'énergie rose
        im.putpixel((x, y), shade(c, 1 + r.uniform(-0.03, 0.03)) + (255,))
T['glider_membrane'] = im
im = new()   # bord de fuite : ourlet sombre crénelé
for y in range(16):
    for x in range(16):
        c = (52, 26, 88) if (x + y // 2) % 3 else (98, 52, 150)
        im.putpixel((x, y), shade(c, 1 + r.uniform(-0.04, 0.04)) + (255,))
T['glider_hem'] = im
im = new()   # cadre : tube clair avec reflet
for y in range(16):
    for x in range(16):
        k = y % 4
        c = [(236, 232, 248), TRIM, TRIMD, (96, 88, 118)][k]
        im.putpixel((x, y), shade(c, 1 + r.uniform(-0.03, 0.03)) + (255,))
T['glider_frame'] = im
T['glider_crystal'] = T['crystal_cyan']
T['glider_core'] = T['energy_violet']
T['glider_rib'] = T['energy_cyan']
T['glider_grip'] = T['casing_dark']


def strip_x():
    """Bandes de 4 px de x = -16 à 32 (centre 8)."""
    return [(-16 + 4 * i, -12 + 4 * i) for i in range(12)]


ZN, ZT = -10.0, 15.0          # nez et bord de fuite au centre
Y0 = 22.0                     # hauteur de la membrane au centre


def lead(d):
    return ZN + d * 0.62


def trail(d):
    return ZT - max(0.0, d - 10) * 0.45


def lift(d):
    return Y0 + int(d // 6) * 0.5


def chord_v(z):
    return round(max(0, min(16, (z - ZN) / (ZT - ZN) * 16)), 3)


def glider():
    m = Model('rift_glider_worn', T)
    for i, (x0, x1) in enumerate(strip_x()):
        d = abs((x0 + x1) / 2 - 8)
        z0, z1, y = round(lead(d), 2), round(trail(d), 2), lift(d)
        u = 4 * (i % 4)
        uv = {'up': [u, chord_v(z0), u + 4, chord_v(z1)], 'down': [u, chord_v(z0), u + 4, chord_v(z1)],
              'north': [u, 0, u + 4, 0.5], 'south': [u, 15.5, u + 4, 16], 'east': [0, 0, 0.5, 0.5], 'west': [0, 0, 0.5, 0.5]}
        m.box((x0, y, z0), (x1, y + 0.5, z1), 'glider_membrane', 'membrane_%d' % i, uv=uv)
        # bord d'attaque (tube) et ourlet de fuite
        m.box((x0, y - 0.25, z0 - 1), (x1, y + 0.75, z0), 'glider_frame', 'bord_attaque_%d' % i)
        m.box((x0, y - 0.25, z1), (x1, y + 0.25, z1 + 0.75), 'glider_hem', 'ourlet_%d' % i)
        # nervure d'énergie sur une couture sur deux
        if i % 2 == 0 and 0 < i < 11:
            m.glow((x0, y + 0.5, z0 + 0.5), (x0 + 0.5, y + 0.75, z1 - 0.5), 'glider_rib', 'nervure_%d' % i)
    # tube de cristal le long du bord d'attaque, au centre (nez)
    m.glow((6, Y0 + 0.5, ZN - 1.5), (10, Y0 + 1.5, ZN + 2.5), 'glider_crystal', 'nez_cristal')
    # ailettes de cristal aux bouts (dressées)
    for x0, nm in ((-16, 'g'), (31, 'd')):
        d = 22
        z0, y = lead(d), lift(d)
        m.glow((x0, y + 0.5, z0 + 1), (x0 + 1, y + 4, z0 + 5), 'glider_crystal', 'ailette_' + nm)
        m.glow((x0, y + 0.5, z0 + 5), (x0 + 1, y + 2.5, z0 + 8), 'glider_crystal', 'ailette_queue_' + nm)
    # quille sous la membrane
    m.box((7.5, Y0 - 1, ZN), (8.5, Y0, ZT + 1), 'glider_frame', 'quille')
    m.box((7, Y0 - 1.5, ZT - 1), (9, Y0, ZT + 2), 'glider_frame', 'queue')
    # mât, noyau d'énergie et trapèze
    m.box((7.5, 10, 7.5), (8.5, Y0 - 1, 8.5), 'glider_frame', 'mat')
    m.glow((6.5, 8, 6.5), (9.5, 11, 9.5), 'glider_core', 'noyau')
    m.box((7, 11, 7), (9, 12, 9), 'glider_frame', 'collier')
    m.box((1, 0, 7.25), (15, 1, 8.75), 'glider_frame', 'barre')
    m.box((5, -0.25, 7), (11, 1.25, 9), 'glider_grip', 'poignee')
    m.box((3.5, 1, 7.5), (4.5, 10, 8.5), 'glider_frame', 'montant_g', rot=('z', -22.5, (4, 1, 8)))
    m.box((11.5, 1, 7.5), (12.5, 10, 8.5), 'glider_frame', 'montant_d', rot=('z', 22.5, (12, 1, 8)))
    m.particle = 'glider_membrane'
    # tenu à la main (bras le long du corps) : barre dans la main, aile au-dessus de la tête, taille réelle
    m.display = {
        'thirdperson_righthand': {'rotation': [72, 0, 0], 'translation': [0, 2.5, 7.6], 'scale': [1, 1, 1]},
        'thirdperson_lefthand': {'rotation': [72, 0, 0], 'translation': [0, 2.5, 7.6], 'scale': [1, 1, 1]},
    }
    return m


def pose():
    p = Model('pose_preview_player', T)
    for k, c in (('skin', (210, 170, 150)), ('shirt', (90, 80, 140)), ('pants', (70, 60, 100)), ('hair', (80, 55, 40))):
        im = new(); tg.noise(im, c, 0.04, hash(k) % 100); T[k] = im
    # joueur debout, bras droit le long du corps, main sous la barre (barre à y = 0)
    p.box((4, -24, 6), (12, -12, 10), 'pants', 'jambes')
    p.box((4, -12, 6), (12, 0, 10), 'shirt', 'corps')
    p.box((12, -10, 6), (16, 2, 10), 'shirt', 'bras_d')
    p.box((0, -12, 6), (4, 0, 10), 'shirt', 'bras_g')
    p.box((4, 0, 4), (12, 8, 12), 'skin', 'tete')
    p.box((4, 7, 4), (12, 8, 12), 'hair', 'cheveux')
    return p


# ---------- icône 16 x 16 : aile delta vue de trois quarts, trapèze dessous
def icon():
    O = (34, 16, 52)           # contour
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = {}
    # membrane : chevron (nez en haut au centre), rangées y = 2..8
    rows = {2: (7, 8), 3: (5, 10), 4: (3, 12), 5: (1, 14), 6: (0, 15), 7: (0, 15), 8: (1, 14)}
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            t = (y - 2) / 6
            c = mix(LIL, VIO, min(1, t * 1.5)) if t < 0.66 else mix(VIO, DEEP, (t - 0.66) / 0.34)
            if (x // 2) % 2:
                c = shade(c, 0.9)
            px[(x, y)] = c
    # creux du bord de fuite (flèche) au centre
    for (x, y) in [(6, 8), (7, 8), (8, 8), (9, 8), (7, 7), (8, 7)]:
        px.pop((x, y), None)
    # bord d'attaque clair
    for (x, y) in [(7, 2), (8, 2), (5, 3), (6, 3), (9, 3), (10, 3), (3, 4), (4, 4), (11, 4), (12, 4), (1, 5), (2, 5), (13, 5), (14, 5)]:
        px[(x, y)] = (240, 236, 252)
    # nervures d'énergie
    for (x, y) in [(4, 5), (4, 6), (3, 7), (11, 5), (11, 6), (12, 7)]:
        px[(x, y)] = ENC
    # ailettes de cristal aux bouts
    for (x, y) in [(0, 4), (0, 5), (15, 4), (15, 5)]:
        px[(x, y)] = ENC
    px[(0, 3)] = (210, 255, 255); px[(15, 3)] = (210, 255, 255)
    # nez de cristal
    px[(7, 1)] = ENC; px[(8, 1)] = (210, 255, 255)
    # mât, noyau, trapèze
    for y in (8, 9):
        px[(7, y)] = TRIM; px[(8, y)] = TRIMD
    px[(7, 10)] = EN; px[(8, 10)] = ENB
    for (x, y) in [(6, 11), (5, 12), (4, 13), (9, 11), (10, 12), (11, 13)]:
        px[(x, y)] = TRIM
    for x in range(3, 13):
        px[(x, 14)] = TRIM if x % 3 else TRIMD
    for x in (6, 7, 8, 9):
        px[(x, 14)] = (60, 50, 82)
    # contour : pixels transparents voisins d'un pixel plein (4-voisinage), sauf sous la barre
    filled = set(px)
    for (x, y) in list(filled):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if 0 <= q[0] < 16 and 0 <= q[1] < 16 and q not in filled and q not in px:
                px[q] = O
    for (x, y), c in px.items():
        im.putpixel((x, y), tuple(c) + (255,))
    return im


def main():
    os.makedirs(os.path.join(HERE, 'rendus'), exist_ok=True)
    m = glider()
    save(m, HERE)
    for k in m.used():
        T[k].save(os.path.join(HERE, 'textures', k + '.png'))
    ic = icon()
    ic.save(os.path.join(HERE, 'textures', 'rift_glider_icon.png'))
    if '--no-render' in sys.argv:
        return
    p = pose()
    a = render([m, p], offsets={1: (-6, -2, 0)}, yaw=30, pitch=20, S=8)
    b = render([m], yaw=200, pitch=35, S=8)
    c = render([m], yaw=180, pitch=89, S=8)
    big = ic.resize((256, 256), Image.NEAREST)
    bg = Image.new('RGBA', (300, 300), (0, 0, 0, 0)); bg.alpha_composite(big, (22, 22))
    cards = [('Tenu en main', 'bras le long du corps, aile au-dessus de la tête', a),
             ('Vue arrière', 'membrane, nervures d\'énergie, ailettes de cristal', b),
             ('Vue de dessus', 'aile delta en flèche, 3 blocs d\'envergure', c),
             ('Icône', '16 x 16 (agrandie)', bg)]
    for t, s, im in cards:
        im.save(os.path.join(HERE, 'rendus', 'planeur_v2_' + t.split()[0].lower() + '.png'))
    board('THE RIFT — planeur de faille v2', 'Aile delta, membrane dégradée, cadre clair, cristaux cyan · modèle Minecraft 16 px',
          cards, os.path.join(HERE, 'planche_planeur_v2.png'), cols=2, cw=640, ch=520)


if __name__ == '__main__':
    main()
