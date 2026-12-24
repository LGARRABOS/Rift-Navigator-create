"""Modèles des déplacements de The Rift (concept validé par Luc le 20 décembre 2026, rift_deplacements_v1).

python3 -I -B blockbench/travel/travel.py -> models/, bbmodel/, textures/, rendus/, planche_deplacements_v1.png
Réutilise l'outil de blockbench/machines (blockmodel.py, textures_gen.py).
"""
import os, sys, random
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'machines'))
from PIL import Image
from blockmodel import Model, render, board, save
import textures_gen as tg
from textures_gen import new, noise, shade, mix, EN, ENC, ENB, TRIM, TRIMD, CAS, MOSS, RUST

T = tg.make()
r = random.Random(4)
STN, STND = (112, 102, 128), (84, 76, 98)


def bricks(seed, cracked=False, mossy=False):
    im = new()
    rr = random.Random(seed)
    for y in range(16):
        for x in range(16):
            row = y // 4
            off = 4 if row % 2 else 0
            mortar = y % 4 == 3 or (x + off) % 8 == 7
            c = STND if mortar else shade(STN, 1 + rr.uniform(-0.08, 0.08) + (0.06 if y % 4 == 0 else 0))
            im.putpixel((x, y), c + (255,))
    if cracked:
        for (x, y) in [(3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (11, 8), (12, 9), (12, 10), (13, 11)]:
            im.putpixel((x, y), (40, 34, 50, 255))
    if mossy:
        for _ in range(40):
            x, y = rr.randrange(16), rr.randrange(16)
            if y > 6 or rr.random() < 0.3:
                im.putpixel((x, y), shade(MOSS, rr.uniform(0.8, 1.15)) + (255,))
    return im


T['gate_stone'] = bricks(1)
T['gate_stone_cracked'] = bricks(2, cracked=True)
T['gate_stone_mossy'] = bricks(3, mossy=True)
im = new()   # rune de la clé de voûte (décalque)
for (x, y) in [(7, 3), (8, 3), (6, 4), (9, 4), (7, 5), (8, 5), (7, 6), (8, 6), (7, 7), (8, 7), (5, 8), (6, 8), (9, 8), (10, 8),
               (7, 9), (8, 9), (6, 10), (9, 10), (5, 11), (10, 11), (7, 12), (8, 12)]:
    im.putpixel((x, y), ENC + (255,))
T['gate_rune'] = im
im = new()   # bande lumineuse des piliers (décalque)
for y in range(2, 14):
    for x in (7, 8):
        im.putpixel((x, y), (shade(ENC, 1.15) if y % 4 else (220, 255, 255)) + (255,))
T['gate_light'] = im
im = new()   # voile d'énergie : trame violette, trous pour voir au travers
for y in range(16):
    for x in range(16):
        k = (x + 2 * y) % 5
        if k == 0:
            continue
        c = ENB if (x * 3 + y) % 7 == 0 else (EN if k % 2 else shade(EN, 0.8))
        im.putpixel((x, y), c + (200 if k != 0 else 0,))
T['gate_veil'] = im
# toile du planeur
im = new()
for y in range(16):
    for x in range(16):
        c = (190, 120, 230) if (x // 4) % 2 else (150, 90, 200)
        if x % 4 == 0:
            c = (110, 70, 150)
        im.putpixel((x, y), shade(c, 1 + r.uniform(-0.04, 0.04)) + (255,))
T['glider_fabric'] = im
# joueur (aperçu de pose seulement)
for k, c in (('skin', (210, 170, 150)), ('shirt', (90, 80, 140)), ('pants', (70, 60, 100)), ('hair', (80, 55, 40))):
    im = new(); noise(im, c, 0.04, hash(k) % 100); T[k] = im

MODELS, NOTES = {}, {}


def model(name, note=''):
    m = Model(name, T)
    MODELS[name] = m
    NOTES[name] = note
    return m


# ---------------- planeur ----------------
def glider():
    m = model('rift_glider_worn', 'porté au-dessus de la tête ; origine (8, 0, 8) = point tenu par les mains, '
              'l\'aile est 20 px plus haut ; envergure 44 px (2,75 blocs)')
    y = 20
    m.box((-3, y, 2), (19, y + 0.5, 14), 'glider_fabric', 'toile_centre')
    m.box((-14, y, 2), (-3, y + 0.5, 14), 'glider_fabric', 'toile_gauche', rot=('z', -22.5, (-3, y, 8)))
    m.box((19, y, 2), (30, y + 0.5, 14), 'glider_fabric', 'toile_droite', rot=('z', 22.5, (19, y, 8)))
    m.box((-3, y - 0.5, 1), (19, y + 0.75, 2), 'metal', 'longeron')
    m.box((-14, y - 0.5, 1), (-3, y + 0.75, 2), 'metal', 'longeron_g', rot=('z', -22.5, (-3, y, 8)))
    m.box((19, y - 0.5, 1), (30, y + 0.75, 2), 'metal', 'longeron_d', rot=('z', 22.5, (19, y, 8)))
    m.box((-3, y - 0.25, 14), (19, y + 0.5, 15), 'trim', 'bord_fuite')
    for x in (-3, 8, 18):
        m.box((x, y - 0.75, 2), (x + 1, y, 14), 'trim', 'nervure')
    m.glow((-13.5, y + 3.5, 6), (-12, y + 5, 10), 'energy_cyan', 'pointe_g')
    m.glow((28, y + 3.5, 6), (29.5, y + 5, 10), 'energy_cyan', 'pointe_d')
    # mâts et barre de contrôle
    m.box((7.5, 1, 7.5), (8.5, y - 0.5, 8.5), 'trim', 'mat')
    m.box((2, 0, 7.25), (14, 1, 8.75), 'metal', 'barre')
    m.box((3, 1, 7.5), (4, 9, 8.5), 'metal', 'hauban_g', rot=('z', -22.5, (3.5, 1, 8)))
    m.box((12, 1, 7.5), (13, 9, 8.5), 'metal', 'hauban_d', rot=('z', 22.5, (12.5, 1, 8)))
    m.glow((7, 8, 7), (9, 10, 9), 'energy_violet', 'noyau')
    m.particle = 'glider_fabric'
    # pose du joueur suspendu (aperçu, à reproduire dans le code : bras levés, jambes pendantes)
    p = model('pose_preview_player', 'aperçu seulement : bras levés à -170° (X), jambes à +8° / -8°')
    p.box((4, -32, 6), (12, -20, 10), 'pants', 'jambes')
    p.box((4, -20, 6), (12, -8, 10), 'shirt', 'corps')
    p.box((4, -8, 4), (12, 0, 12), 'skin', 'tete')
    p.box((4, -1, 4), (12, 0, 12), 'hair', 'cheveux')
    p.box((0, -10, 6.5), (4, 2, 9.5), 'shirt', 'bras_g', rot=('z', -22.5, (2, -10, 8)))
    p.box((12, -10, 6.5), (16, 2, 9.5), 'shirt', 'bras_d', rot=('z', 22.5, (14, -10, 8)))


# ---------------- grappin ----------------
def grapple():
    m = model('rift_grapple', 'objet tenu en main, pointé vers le nord ; affichages à ajuster en jeu')
    m.box((6, 6, 3), (10, 10, 13), 'casing', 'corps')
    m.box((5.5, 5.5, 3), (10.5, 10.5, 4), 'trim', 'bague_av')
    m.box((5.5, 5.5, 10), (10.5, 10.5, 11), 'trim', 'bague_ar')
    m.box((7, 2, 9), (9, 6, 11), 'casing_dark', 'poignee', rot=('x', 22.5, (8, 6, 10)))
    m.box((7, 4.5, 6), (9, 6, 7), 'metal', 'gachette')
    m.glow((6.5, 6.5, 1), (9.5, 9.5, 3), 'crystal_violet', 'cristal')
    m.glow((7.25, 7.25, 0), (8.75, 8.75, 1), 'energy_pink', 'pointe')
    m.glow((10, 7, 5), (10.2, 9, 9), 'energy_violet', 'voyant')
    m.display = {
        'thirdperson_righthand': {'rotation': [0, 180, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
        'thirdperson_lefthand': {'rotation': [0, 180, 0], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
        'firstperson_righthand': {'rotation': [0, 170, 0], 'translation': [1, 2, 0], 'scale': [0.6, 0.6, 0.6]},
        'firstperson_lefthand': {'rotation': [0, 190, 0], 'translation': [1, 2, 0], 'scale': [0.6, 0.6, 0.6]},
        'gui': {'rotation': [30, 135, 0], 'scale': [0.8, 0.8, 0.8]},
        'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
        'fixed': {'rotation': [0, 90, 0], 'scale': [0.8, 0.8, 0.8]}}
    m.particle = 'casing'
    h = model('rift_grapple_hook', 'crochet lancé (entité), centré sur (8, 8, 8), pointe vers le nord ; le trait '
              'd\'énergie est dessiné par le code entre la main et le crochet')
    h.box((7, 7, 7), (9, 9, 11), 'metal', 'tige')
    h.glow((6.75, 6.75, 6), (9.25, 9.25, 7.5), 'energy_violet', 'coeur')
    for ax, sgn in (('x', 1), ('x', -1), ('y', 1), ('y', -1)):
        if ax == 'x':
            f, t = ((9, 7.5, 4) if sgn > 0 else (6, 7.5, 4)), ((10, 8.5, 7) if sgn > 0 else (7, 8.5, 7))
            rot = ('y', -22.5 * sgn, (8, 8, 7))
        else:
            f, t = ((7.5, 9, 4) if sgn > 0 else (7.5, 6, 4)), ((8.5, 10, 7) if sgn > 0 else (8.5, 7, 7))
            rot = ('x', 22.5 * sgn, (8, 8, 7))
        h.box(f, t, 'trim', 'griffe', rot=rot)
    h.glow((7.5, 7.5, 3), (8.5, 8.5, 4), 'energy_pink', 'pointe')


# ---------------- porte de faille ----------------
def gate_blocks():
    for k in ('gate_stone', 'gate_stone_cracked', 'gate_stone_mossy'):
        m = model('rift_' + k, 'cube de l\'arche')
        m.box((0, 0, 0), (16, 16, 16), k, 'bloc')
    m = model('rift_gate_stone_lit', 'pilier réparé : bande lumineuse avant et arrière')
    m.box((0, 0, 0), (16, 16, 16), 'gate_stone', 'bloc')
    m.glow((0, 0, -0.01), (16, 16, 0), 'gate_light', 'lumiere_n', faces={'north': 'gate_light'})
    m.glow((0, 0, 16), (16, 16, 16.01), 'gate_light', 'lumiere_s', faces={'south': 'gate_light'})
    m.particle = 'gate_stone'
    m = model('rift_gate_keystone', 'clé de voûte : rune qui s\'allume quand la porte est alimentée')
    m.box((0, 0, 0), (16, 16, 16), 'gate_stone', 'bloc')
    m.glow((0, 0, -0.01), (16, 16, 0), 'gate_rune', 'rune_n', faces={'north': 'gate_rune'})
    m.glow((0, 0, 16), (16, 16, 16.01), 'gate_rune', 'rune_s', faces={'south': 'gate_rune'})
    m.particle = 'gate_stone'
    for active in (False, True):
        m = model('rift_gate_arch' + ('_active' if active else ''),
                  'coin d\'arche (gauche ; miroir par le blockstate), voile dans le creux si alimentée')
        m.box((0, 12, 0), (16, 16, 16), 'gate_stone', 'marche1')
        m.box((0, 7, 0), (10, 12, 16), 'gate_stone', 'marche2')
        m.box((0, 0, 0), (5, 7, 16), 'gate_stone', 'marche3')
        if active:
            m.glow((10, 0, 7), (16, 12, 9), 'gate_veil', 'voile_a')
            m.glow((5, 0, 7), (10, 7, 9), 'gate_veil', 'voile_b')
        m.particle = 'gate_stone'
    m = model('rift_gate_veil', 'voile d\'énergie (comme le portail du Nether), translucide, sans collision')
    m.glow((0, 0, 7), (16, 16, 9), 'gate_veil', 'voile')
    m.render_type = 'minecraft:translucent'
    for active in (False, True):
        m = model('rift_gate_socle' + ('_active' if active else ''), 'socle d\'énergie au pied de la porte')
        m.box((0, 0, 0), (16, 10, 16), 'gate_stone', 'base')
        m.box((2, 10, 2), (14, 12, 14), 'casing' if active else 'casing_broken', 'plaque')
        if active:
            m.glow((6, 12, 6), (10, 15, 10), 'crystal_violet', 'cristal')
            for (x, z) in ((3, 3), (12, 3), (3, 12), (12, 12)):
                m.glow((x, 12, z), (x + 1, 13, z + 1), 'energy_cyan', 'voyant')
        else:
            m.box((6, 12, 6), (10, 14, 10), 'rust', 'cristal_eteint')
        m.particle = 'gate_stone'


def gate_layout(active):
    """Arche de 5 x 7 blocs (x 0..4, y 0..6), face au nord. Retourne [(modèle, (bx, by), miroir)]."""
    L = []
    for x in range(5):
        L.append(('rift_gate_socle_active' if active else 'rift_gate_socle', (x, 0)) if x == 2 else
                 ('rift_gate_stone' if active else ('rift_gate_stone_mossy' if x in (0, 4) else 'rift_gate_stone_cracked'), (x, 0)))
    for y in range(1, 6):
        for x in (0, 4):
            if not active and x == 4 and y > 2:
                continue
            name = 'rift_gate_stone_lit' if active and y % 2 == 1 else 'rift_gate_stone'
            if not active and (x, y) in ((0, 2), (4, 2)):
                name = 'rift_gate_stone_cracked'
            if not active and (x, y) == (0, 4):
                name = 'rift_gate_stone_mossy'
            L.append((name, (x, y)))
    L.append(('rift_gate_arch_active' if active else 'rift_gate_arch', (1, 5)))
    if active:
        L.append(('rift_gate_arch_active', (3, 5), 'mirror'))
    for x in range(5):
        if not active and x >= 3:
            continue
        L.append(('rift_gate_keystone' if x == 2 else 'rift_gate_stone', (x, 6)))
    if active:
        for y in range(1, 5):
            for x in (1, 2, 3):
                L.append(('rift_gate_veil', (x, y)))
        L.append(('rift_gate_veil', (2, 5)))
    else:
        L.append(('rift_gate_stone_mossy', (5, 0, -1)))   # gravat au sol
    return L


def mirror_x(m):
    import copy
    from blockmodel import auto_uv
    mm = copy.deepcopy(m)
    for e in mm.elements:
        e.f, e.t = [16 - e.t[0], e.f[1], e.f[2]], [16 - e.f[0], e.t[1], e.t[2]]
        e.faces = {('west' if fc == 'east' else 'east' if fc == 'west' else fc): (k, auto_uv(
            'west' if fc == 'east' else 'east' if fc == 'west' else fc, e.f, e.t)) for fc, (k, uv) in e.faces.items()}
    return mm


def build():
    glider(); grapple(); gate_blocks()


def main():
    build()
    for d in ('textures', 'rendus'):
        os.makedirs(os.path.join(HERE, d), exist_ok=True)
    keep = set()
    for m in MODELS.values():
        if m.name.startswith('pose_') or m.name in ('rift_glider_worn', 'rift_grapple', 'rift_grapple_hook'):
            continue   # grappin : v5, fichiers faits dans un autre fil ; planeur : v2 dans glider2.py (v1 refusé par Luc le 20 décembre 2026)
        save(m, HERE)
        keep |= set(m.used())
    for k in keep:
        T[k].save(os.path.join(HERE, 'textures', k + '.png'))
    with open(os.path.join(HERE, 'NOTES.md'), 'w') as f:
        f.write('# Modèles des déplacements\n\n')
        for n, note in NOTES.items():
            f.write('- `%s` : %s\n' % (n, note))
        f.write('\n## Porte de faille (arche 5 x 7, face au nord)\n\nRéparée (x de 0 à 4, y de 0 à 6) :\n\n')
        for active in (True, False):
            if not active:
                f.write('\nEn ruine :\n\n')
            for it in gate_layout(active):
                f.write('- %s en %s%s\n' % (it[0], it[1], ' (miroir)' if len(it) > 2 else ''))
        f.write('\n## Faille naturelle\n\nPas de modèle Blockbench : c\'est une `RiftEntity` verticale (rendu `RiftRenderer`), '
                'comme les failles des vaisseaux. Réglages proposés d\'après le concept : environ 3 x 5 blocs, intérieur noir '
                'piqué d\'éclats blancs, bord rose pâle (#ffd2ff), particules violettes (#be64ff) qui tournent autour et '
                'aspirées vers le centre, sol autour taché de terre de faille.\n')
    if '--no-render' in sys.argv:
        return
    M = MODELS
    cards = []
    im = render([M['rift_glider_worn'], M['pose_preview_player']], yaw=30, pitch=20, S=9)
    cards.append(('Planeur de faille', 'porté au-dessus de la tête ; pose du joueur suspendu', im))
    a = render([M['rift_grapple']], S=18)
    b = render([M['rift_grapple_hook']], yaw=120, pitch=25, S=22)
    im = Image.new('RGBA', (a.width + b.width + 20, max(a.height, b.height)))
    im.alpha_composite(a, (0, (im.height - a.height) // 2)); im.alpha_composite(b, (a.width + 20, (im.height - b.height) // 2))
    cards.append(('Grappin de faille', 'lanceur en main et crochet lancé', im))
    for active, title, sub in ((False, 'Porte de faille (en ruine)', 'arche de 5 x 7 blocs, socle éteint'),
                               (True, 'Porte de faille (réparée)', 'voile d\'énergie, piliers et clé de voûte allumés')):
        ms, offs = [], {}
        for it in gate_layout(active):
            name, pos = it[0], it[1]
            mm = mirror_x(M[name]) if len(it) > 2 else M[name]
            offs[len(ms)] = (pos[0] * 16, pos[1] * 16, (pos[2] if len(pos) > 2 else 0) * 16)
            ms.append(mm)
        im = render(ms, offsets=offs, yaw=30, pitch=22, S=5)
        cards.append((title, sub, im))
    pieces = ['rift_gate_stone_lit', 'rift_gate_keystone', 'rift_gate_arch_active', 'rift_gate_socle_active', 'rift_gate_socle']
    ims = [render([M[n]], S=7) for n in pieces]
    W = sum(i.width for i in ims) + 10 * len(ims); H = max(i.height for i in ims)
    im = Image.new('RGBA', (W, H)); x = 0
    for i in ims:
        im.alpha_composite(i, (x, H - i.height)); x += i.width + 10
    cards.append(('Blocs de la porte', 'pilier allumé, clé de voûte, coin d\'arche, socle allumé et éteint', im))
    for t, s, im in cards:
        im.save(os.path.join(HERE, 'rendus', t.split(' (')[0].replace(' ', '_').lower() + ('_reparee' if 'réparée' in t else '_ruine' if 'ruine' in t else '') + '.png'))
    board('THE RIFT — déplacements (modèles v1)',
          'Modèles Minecraft (Blockbench), textures 16 px · la faille naturelle reprend le rendu des failles du mod (voir NOTES.md)',
          cards, os.path.join(HERE, 'planche_deplacements_v1.png'), cols=3, cw=600, ch=520)


if __name__ == '__main__':
    main()
