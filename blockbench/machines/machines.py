"""Modèles 3D des machines du Rift Create (d'après les concept arts validés par Luc le 20 décembre 2026).

python3 -I -B blockbench/machines/machines.py
-> blockbench/machines/models/*.json (modèles Minecraft, textures therift:block/machine/*),
   bbmodel/*.bbmodel (à ouvrir dans Blockbench), textures/*.png, rendus/*.png et planches.
Les parties animées (roues, tête de presse, fouet, mèche, hologramme, cristal) sont des modèles à part,
centrés sur leur pivot indiqué dans PARTS.
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from blockmodel import Model, render, board, save
from textures_gen import make

T = make()
MODELS = {}
PARTS = {}   # nom de partie -> (modèle de base, pivot en pixels, axe de rotation, note)


def model(name):
    m = Model(name, T)
    MODELS[name] = m
    return m


def casing_shell(m, y0=0, y1=16, tex='casing', faces=None):
    m.box((0, y0, 0), (16, y1, 16), tex, 'boitier', faces=faces)


def frame_posts(m, y0, y1, w=2, tex='trim', inset=0):
    a, b = inset, 16 - inset - w
    for (x, z) in ((a, a), (b, a), (a, b), (b, b)):
        m.box((x, y0, z), (x + w, y1, z + w), tex, 'montant')


# =================== ÉNERGIE ===================
def condenser(broken=False):
    m = model('broken_rift_condenser' if broken else 'rift_condenser')
    cas = 'casing_broken' if broken else 'casing'
    m.box((0, 0, 0), (16, 3, 16), cas, 'socle')
    m.box((0, 13, 0), (16, 16, 16), cas, 'toit')
    frame_posts(m, 3, 13, 2, cas if broken else 'trim')
    # barreaux sur les quatre côtés (quelques-uns tordus ou absents si en panne)
    import random
    r = random.Random(3)
    for side in range(4):
        for k, p in enumerate((4.5, 7.5, 10.5)):
            if broken and r.random() < 0.3:
                continue
            if side == 0:
                f, t = (p, 3, 0.5), (p + 1, 13, 1.5)
            elif side == 1:
                f, t = (p, 3, 14.5), (p + 1, 13, 15.5)
            elif side == 2:
                f, t = (0.5, 3, p), (1.5, 13, p + 1)
            else:
                f, t = (14.5, 3, p), (15.5, 13, p + 1)
            rot = None
            if broken and r.random() < 0.4:
                rot = ('z' if side < 2 else 'x', r.choice([-22.5, 22.5]), ((f[0] + t[0]) / 2, 8, (f[2] + t[2]) / 2))
            m.box(f, t, 'rust' if broken else 'metal', 'barreau', rot=rot)
    if broken:
        m.box((5, 4, 5), (11, 11, 11), 'dead_core', 'coeur_eteint')
        m.box((6.5, 11, 6.5), (9.5, 12, 9.5), 'dead_core', 'coeur_eteint_haut')
        for (x, z, h) in ((2, 2, 5), (13, 2, 2), (2, 13, 3)):
            m.box((x, 16, z), (x + 1, 16 + h, z + 1), 'rust', 'antenne_cassee')
        m.box((6, 16, 6), (10, 17, 10), 'rust', 'support')
        m.box((16, 8, 5), (19, 12, 11), 'rust', 'tremie', rot=('z', -22.5, (16, 10, 8)))
    else:
        m.glow((5, 4, 5), (11, 12, 11), 'energy_violet', 'coeur')
        m.glow((4, 6, 6.5), (12, 10, 9.5), 'energy_violet', 'coeur_x')
        m.glow((6.5, 6, 4), (9.5, 10, 12), 'energy_violet', 'coeur_z')
        for (x, z) in ((2, 2), (13, 2), (2, 13), (13, 13)):
            m.box((x, 16, z), (x + 1, 22, z + 1), 'trim', 'antenne')
            m.glow((x - 0.25, 22, z - 0.25), (x + 1.25, 23.5, z + 1.25), 'energy_cyan', 'pointe')
        m.box((6, 16, 6), (10, 18, 10), 'trim', 'support')
        m.glow((7, 18, 7), (9, 21, 9), 'energy_violet', 'cristal')
        m.box((16, 8, 5), (19, 13, 11), 'casing_dark', 'tremie')
        m.box((16.5, 13, 6), (19, 14, 10), 'trim', 'tremie_bord')
        for (x, z) in ((-0.1, -0.1), (15.1, -0.1), (-0.1, 15.1), (15.1, 15.1)):
            for y in (5, 8, 11):
                m.glow((x, y, z), (x + 1, y + 1, z + 1), 'energy_violet', 'voyant')
    return m


def conduit(tier):
    w = {1: 4, 2: 6, 3: 8}[tier]
    core_tex = {1: 'energy_dim', 2: 'energy_violet', 3: 'energy_cyan'}[tier]
    a, b = 8 - w / 2, 8 + w / 2
    g = max(1, w / 4)
    # centre
    c = model('rift_conduit_t%d_core' % tier)
    lo, hi = a - 0.5, b + 0.5   # cadre : les 12 arêtes d'un cube
    for (p, q) in ((lo, lo), (hi - 1, lo), (lo, hi - 1), (hi - 1, hi - 1)):
        c.box((p, lo, q), (p + 1, hi, q + 1), 'trim', 'arete_y')
        c.box((lo, p, q), (hi, p + 1, q + 1), 'trim', 'arete_x')
        c.box((p, q, lo), (p + 1, q + 1, hi), 'trim', 'arete_z')
    c.glow((8 - g, 8 - g, 8 - g), (8 + g, 8 + g, 8 + g), core_tex, 'coeur')
    # branche vers le nord (tournée par le blockstate multipart)
    s = model('rift_conduit_t%d_side' % tier)
    for (x, y) in ((a, a), (b - 1, a), (a, b - 1), (b - 1, b - 1)):
        s.box((x, y, 0), (x + 1, y + 1, a - 0.5), 'trim' if tier > 1 else 'metal', 'rail')
    s.glow((8 - g, 8 - g, 0), (8 + g, 8 + g, a), core_tex, 'flux')
    s.box((a - 1, a - 1, 0), (b + 1, b + 1, 1), 'casing_dark', 'collier', faces={'north': None, 'south': 'casing_dark',
          'east': 'casing_dark', 'west': 'casing_dark', 'up': 'casing_dark', 'down': 'casing_dark'})
    s.glow((8 - g, 8 - g, -0.01), (8 + g, 8 + g, 1.01), core_tex, 'flux_collier')
    # modèle d'objet : centre + deux branches nord / sud
    it = model('rift_conduit_t%d_item' % tier)
    it.elements += [e for e in c.elements]
    import copy
    for e in s.elements:
        it.elements.append(e)
        e2 = copy.deepcopy(e)
        e2.f, e2.t = [e.f[0], e.f[1], 16 - e.t[2]], [e.t[0], e.t[1], 16 - e.f[2]]
        from blockmodel import auto_uv
        e2.faces = {('south' if fc == 'north' else 'north' if fc == 'south' else fc): (k, auto_uv(
            'south' if fc == 'north' else 'north' if fc == 'south' else fc, e2.f, e2.t)) for fc, (k, uv) in e.faces.items()}
        it.elements.append(e2)
    it.particle = 'trim'


def battery():
    for lvl in range(5):
        m = model('rift_battery' if lvl == 0 else 'rift_battery_level_%d' % lvl)
        casing_shell(m)
        for face, f, t in (('north', (0, 0, -0.01), (16, 16, 0)), ('south', (0, 0, 16), (16, 16, 16.01)),
                           ('west', (-0.01, 0, 0), (0, 16, 16)), ('east', (16, 0, 0), (16.01, 16, 16))):
            m.glow(f, t, 'battery_gauge_%d' % lvl, 'jauge', faces={face: 'battery_gauge_%d' % lvl})
        m.box((5, 16, 5), (11, 17, 11), 'trim', 'plaque')
        m.glow((7, 17, 7), (9, 18, 9), 'energy_cyan', 'voyant')
        m.particle = 'casing'


def converter(to_rift):
    m = model('rotation_to_rift_converter' if to_rift else 'rift_to_rotation_converter')
    casing_shell(m)
    port = 'port_violet' if to_rift else 'port_cyan'
    # sortie / entrée d'énergie de faille à l'avant (nord)
    m.box((3, 3, -1), (13, 13, 0), 'casing_dark', 'bride')
    m.glow((3, 3, -1.01), (13, 13, -1), port, 'pastille', faces={'north': port})
    # flèches de flux sur les côtés (vers l'avant si rotation -> faille, vers l'arrière sinon)
    from blockmodel import auto_uv
    for face, f, t in (('west', (-0.01, 0, 0), (0, 16, 16)), ('east', (16, 0, 0), (16.01, 16, 16))):
        e = m.glow(f, t, 'flow_lines', 'fleches', faces={face: 'flow_lines'})
    # collier de laiton à l'arrière (sud) : l'arbre de Create y entre
    m.box((4, 4, 16), (12, 12, 17), 'brass', 'collier')
    m.particle = 'casing'


# =================== MACHINES ===================
def crusher():
    m = model('rift_crusher')
    m.box((0, 0, 0), (16, 8, 16), 'casing', 'socle')
    m.box((0, 8, 0), (2, 13, 16), 'casing_plain', 'joue_ouest')
    m.box((14, 8, 0), (16, 13, 16), 'casing_plain', 'joue_est')
    for (x0, x1) in ((0, 16),):
        m.box((x0, 13, 0), (x1, 15, 2), 'casing_dark', 'cadre_n')
        m.box((x0, 13, 14), (x1, 15, 16), 'casing_dark', 'cadre_s')
    m.box((0, 13, 2), (2, 15, 14), 'casing_dark', 'cadre_o')
    m.box((14, 13, 2), (16, 15, 14), 'casing_dark', 'cadre_e')
    for z in (5.5, 10.5):   # paliers des roues
        for x in (-0.5, 16):
            m.box((x, 8.5, z - 1.5), (x + 0.5, 11.5, z + 1.5), 'trim', 'palier')
            m.glow((x - 0.01 if x < 0 else x + 0.01, 9.5, z - 0.5), (x + 0.49 if x < 0 else x + 0.51, 10.5, z + 0.5), 'energy_violet', 'palier_voyant')
    for i, x in enumerate((2, 5, 8, 11, 14)):   # voyants du socle
        m.glow((x - 0.5, 3.5, -0.2), (x + 0.5, 4.5, 0), 'energy_violet', 'voyant_n')
        m.glow((x - 0.5, 3.5, 16), (x + 0.5, 4.5, 16.2), 'energy_violet', 'voyant_s')
    w = model('rift_crusher_wheel')   # une roue, axe X, centrée sur (8, 8, 8)
    w.box((2, 4.5, 6), (14, 11.5, 10), 'crusher_wheel', 'roue_a')
    w.box((2, 6, 4.5), (14, 10, 11.5), 'crusher_wheel', 'roue_b')
    w.box((2, 5, 5), (14, 11, 11), 'crystal_cyan', 'roue_c', rot=('x', 45, (8, 8, 8)))
    w.glow((1.5, 7, 7), (14.5, 9, 9), 'energy_violet', 'axe')
    PARTS['rift_crusher_wheel'] = ('rift_crusher', [(8, 10, 5.5), (8, 10, 10.5)], 'x',
                                   'deux roues, sens opposés (comme le concasseur de Create)')


def press():
    m = model('rift_press')
    m.box((0, 0, 0), (16, 4, 16), 'casing', 'socle')
    m.box((0, 14, 0), (16, 16, 16), 'casing', 'toit')
    frame_posts(m, 4, 14, 2, 'trim')
    m.box((4, 4, 4), (12, 5, 12), 'metal', 'enclume')
    m.box((3, 4, 3), (13, 4.5, 13), 'casing_dark', 'bac')
    h = model('rift_press_head')   # tête mobile, position haute
    h.box((3, 7.5, 3), (13, 9.5, 13), 'trim', 'plateau')
    for i in range(3):
        for j in range(3):
            x, z = 4 + i * 3, 4 + j * 3
            h.glow((x + 0.25, 9.5, z + 0.25), (x + 1.75, 13.5, z + 1.75), 'coil', 'bobine')
    h.box((6, 6, 6), (10, 7.5, 10), 'metal', 'tampon')
    h.box((3.5, 13.5, 3.5), (12.5, 14, 12.5), 'casing_dark', 'tete')
    PARTS['rift_press_head'] = ('rift_press', [(8, 8, 8)], '-y', 'descend de 3,5 px pour presser')


def mixer():
    m = model('rift_mixer')
    m.box((0, 0, 0), (16, 6, 16), 'casing', 'cuve')
    m.box((0, 14, 0), (16, 16, 16), 'casing', 'toit')
    frame_posts(m, 6, 14, 1.5, 'trim')
    m.glow((1, 5.9, 1), (15, 6.01, 15), 'liquid_violet', 'liquide', faces={'up': 'liquid_violet'})
    for k in range(6):   # chauffe intégrée : braises sur le bas de chaque face
        p = 1.5 + k * 2.6
        m.glow((p, 0.8, -0.2), (p + 1, 1.8, 0), 'energy_orange', 'braise_n')
        m.glow((p, 0.8, 16), (p + 1, 1.8, 16.2), 'energy_orange', 'braise_s')
        m.glow((-0.2, 0.8, p), (0, 1.8, p + 1), 'energy_orange', 'braise_o')
        m.glow((16, 0.8, p), (16.2, 1.8, p + 1), 'energy_orange', 'braise_e')
    f = model('rift_mixer_whisk')   # fouet, tourne autour de Y
    f.box((7.5, 7, 7.5), (8.5, 14, 8.5), 'metal', 'tige')
    f.glow((4, 7, 7.5), (12, 9, 8.5), 'crystal_cyan', 'pale_x')
    f.glow((7.5, 7, 4), (8.5, 9, 12), 'crystal_cyan', 'pale_z')
    f.glow((5, 9.5, 7.5), (11, 10.5, 8.5), 'crystal_cyan', 'pale_x2', rot=('y', 45, (8, 8, 8)))
    PARTS['rift_mixer_whisk'] = ('rift_mixer', [(8, 8, 8)], 'y', 'tourne, peut aussi descendre comme le mélangeur de Create')


def drill():
    m = model('rift_drill')   # tournée vers le nord
    m.box((0, 0, 8), (16, 16, 16), 'casing', 'corps')
    m.box((1, 1, 7), (15, 15, 8), 'casing_dark', 'bride')
    for y in (3.5, 6.5, 9.5, 12.5):
        m.glow((-0.2, y - 0.5, 11), (0, y + 0.5, 12), 'energy_violet', 'voyant_o')
        m.glow((16, y - 0.5, 11), (16.2, y + 0.5, 12), 'energy_violet', 'voyant_e')
    b = model('rift_drill_bit')   # mèche, axe Z, centrée sur (8, 8, 8)
    for i, (s, z0, z1) in enumerate(((12, 5, 7), (9.5, 3.5, 5), (7, 2, 3.5), (4.5, 0.75, 2), (2, -0.5, 0.75))):
        b.box((8 - s / 2, 8 - s / 2, z0), (8 + s / 2, 8 + s / 2, z1), 'drill_spiral', 'etage%d' % i,
              rot=('z', 22.5 if i % 2 else 0, (8, 8, 8)))
    b.glow((7.5, 7.5, -1.5), (8.5, 8.5, -0.5), 'energy_pink', 'pointe')
    PARTS['rift_drill_bit'] = ('rift_drill', [(8, 8, 8)], 'z', 'tourne autour de l\'axe avant')


def workshop():
    m = model('rift_workshop')
    m.box((0, 11, 0), (16, 13, 16), 'table_top', 'plateau')
    for (x, z) in ((1, 1), (13, 1), (1, 13), (13, 13)):
        m.box((x, 0, z), (x + 2, 11, z + 2), 'casing_dark', 'pied')
    m.box((2, 3, 2), (14, 4, 14), 'casing_plain', 'etagere')
    m.box((9, 13, 9), (12, 15, 12), 'metal', 'bloc')
    m.glow((5, 13, 10), (6.5, 14, 11.5), 'energy_pink', 'eclat')
    m.box((3, 13, 3), (5, 13.5, 6), 'trim', 'outil')
    hgr = model('rift_workshop_hologram')   # hologramme du plan, tourne lentement autour de Y
    hgr.glow((6, 15, 6), (10, 19, 10), 'energy_violet', 'plan', rot=('y', 45, (8, 8, 8)))
    hgr.glow((5, 16, 7), (11, 18, 9), 'energy_violet', 'plan_x', rot=('y', 45, (8, 8, 8)))
    for (x, y, z) in ((4, 16, 5), (11.5, 18, 6), (5, 19, 11), (11, 15.5, 11)):
        hgr.glow((x, y, z), (x + 1, y + 1, z + 1), 'energy_cyan', 'eclat')
    PARTS['rift_workshop_hologram'] = ('rift_workshop', [(8, 17, 8)], 'y', 'tourne et flotte, visible pendant l\'assemblage')


# =================== OBJETS MAJEURS ===================
def protector():
    m = model('rift_protector')
    m.box((2, 0, 2), (14, 3, 14), 'casing_dark', 'socle')
    m.box((6, 3, 6), (10, 13, 10), 'casing_dark', 'fut')
    for i, (s, y) in enumerate(((11, 3.5), (9.5, 5.5), (8, 7.5), (6.5, 9.5), (5, 11.5))):
        m.box((8 - s / 2, y, 8 - s / 2), (8 + s / 2, y + 1.2, 8 + s / 2), 'metal', 'anneau%d' % i)
    m.glow((6.8, 3, 6.8), (9.2, 13, 9.2), 'energy_cyan', 'flux', faces={'up': 'energy_cyan'})
    c = model('rift_protector_crystal')   # cristal au sommet, tourne et pulse
    c.glow((6.5, 13.5, 6.5), (9.5, 19, 9.5), 'crystal_cyan', 'cristal', rot=('y', 45, (8, 15.5, 8)))
    c.glow((5.5, 15, 5.5), (10.5, 17.5, 10.5), 'crystal_cyan', 'cristal_milieu', rot=('y', 45, (8, 15.5, 8)))
    c.glow((7.25, 19, 7.25), (8.75, 20, 8.75), 'crystal_cyan', 'cristal_pointe', rot=('y', 45, (8, 15.5, 8)))
    for (x, z) in ((3.5, 7.5), (11.5, 7.5)):
        c.glow((x, 15, z), (x + 1, 16, z + 1), 'energy_cyan', 'eclat')
    PARTS['rift_protector_crystal'] = ('rift_protector', [(8, 15.5, 8)], 'y', 'tourne ; le dôme est un effet à part')


def rift_anchor():
    m = model('the_rift_anchor')
    m.box((0, 0, 0), (16, 3, 16), 'rift_obsidian', 'socle')
    m.glow((2, 3, 2), (14, 3.2, 14), 'energy_red', 'sol', faces={'up': 'energy_red'})
    for (x, z, h) in ((1, 1, 15), (12, 1, 12), (1, 12, 12), (12, 12, 13)):
        m.box((x, 3, z), (x + 3, h, z + 3), 'rift_obsidian', 'pilier')
        m.glow((x + 0.75, h + 0.75, z + 0.75), (x + 2.25, h + 2.25, z + 2.25), 'crystal_red', 'pointe')
    m.glow((5, 6, 5), (11, 12, 11), 'crystal_red', 'coeur')
    m.glow((4, 7.5, 6.5), (12, 10.5, 9.5), 'crystal_red', 'coeur_x')
    m.glow((6.5, 7.5, 4), (9.5, 10.5, 12), 'crystal_red', 'coeur_z')
    m.glow((6.5, 12, 6.5), (9.5, 14, 9.5), 'crystal_red', 'coeur_haut')
    for (x, y, z) in ((3.5, 11, 8), (12, 9, 5), (8, 13.5, 12.5)):
        m.glow((x, y, z), (x + 1, y + 1, z + 1), 'energy_red', 'eclat')
    m.particle = 'rift_obsidian'


def build():
    condenser(False); condenser(True)
    for t in (1, 2, 3):
        conduit(t)
    battery(); converter(True); converter(False)
    crusher(); press(); mixer(); drill(); workshop(); protector(); rift_anchor()


def main():
    build()
    os.makedirs(os.path.join(HERE, 'textures'), exist_ok=True)
    os.makedirs(os.path.join(HERE, 'rendus'), exist_ok=True)
    for k, im in T.items():
        im.save(os.path.join(HERE, 'textures', k + '.png'))
    for m in MODELS.values():
        save(m, HERE)
    with open(os.path.join(HERE, 'PARTS.md'), 'w') as f:
        f.write('# Parties animées\n\nModèle | bloc | pivot(s) en pixels | axe | note\n--- | --- | --- | --- | ---\n')
        for p, (base, pivots, ax, note) in PARTS.items():
            f.write('%s | %s | %s | %s | %s\n' % (p, base, pivots, ax, note))
    if '--no-render' in sys.argv:
        return
    M = MODELS

    def assembled(base, parts):
        ms, offs = [M[base]], {}
        for p, (b, pivots, ax, note) in PARTS.items():
            if b != base:
                continue
            for pv in pivots:
                offs[len(ms)] = (pv[0] - 8, pv[1] - 8, pv[2] - 8) if p == 'rift_crusher_wheel' else (0, 0, 0)
                ms.append(M[p])
        return ms, offs

    def shot(names, **kw):
        if isinstance(names, str):
            ms, offs = assembled(names, True)
        else:
            ms, offs = [M[n] for n in names], {}
        im = render(ms, offsets=offs, **kw)
        return im

    E = [('Condensateur', 'rift_condenser', 'rift_condenser'),
         ('Condensateur en panne', 'broken_rift_condenser', 'broken_rift_condenser'),
         ('Conduits 1 à 3', 'conduits', None),
         ('Batterie de faille', 'rift_battery_level_3 (jauges 0 à 4)', 'rift_battery_level_3'),
         ('Convertisseur rotation → faille', 'rotation_to_rift_converter', 'rotation_to_rift_converter'),
         ('Convertisseur faille → rotation', 'rift_to_rotation_converter', 'rift_to_rotation_converter')]
    cards = []
    for title, sub, name in E:
        if name is None:
            # trois conduits en L : centre + branches nord et est
            from blockmodel import Model as _M
            ims = []
            for t in (1, 2, 3):
                ims.append(render([M['rift_conduit_t%d_item' % t]]))
            W = sum(i.width for i in ims); H = max(i.height for i in ims)
            from PIL import Image
            im = Image.new('RGBA', (W, H))
            x = 0
            for i in ims:
                im.alpha_composite(i, (x, H - i.height)); x += i.width
        else:
            im = shot(name)
        im.save(os.path.join(HERE, 'rendus', (name or 'conduits') + '.png'))
        cards.append((title, sub, im))
    board('THE RIFT — Rift Create : énergie et passerelles (modèles v1)',
          'Modèles de blocs Minecraft (Blockbench), textures 16 px · vue de trois quarts nord-ouest · lueurs = énergie de faille',
          cards, os.path.join(HERE, 'planche_energie_v1.png'))
    C = [('Broyeur', 'roues de cristal animées', 'rift_crusher'), ('Presse', 'tête à bobines animée (vue plus basse)', 'rift_press'),
         ('Mélangeur', 'chauffe intégrée, fouet animé (vue plus basse)', 'rift_mixer'), ('Foreuse', 'mèche spirale animée', 'rift_drill'),
         ('Atelier', 'hologramme du plan animé', 'rift_workshop'), ('Protecteur de faille', 'cristal tournant (dôme à part)', 'rift_protector'),
         ('Ancre de The Rift', 'famille des ancres, en rouge', 'the_rift_anchor')]
    cards = []
    for title, sub, name in C:
        im = shot(name, pitch=14) if name in ('rift_press', 'rift_mixer') else shot(name)
        im.save(os.path.join(HERE, 'rendus', name + '.png'))
        cards.append((title, sub, im))
    board('THE RIFT — Rift Create : machines et objets majeurs (modèles v1)',
          'Modèles de blocs Minecraft (Blockbench), textures 16 px · parties animées montrées en place',
          cards, os.path.join(HERE, 'planche_machines_v1.png'), cols=4, cw=470, ch=520)


if __name__ == '__main__':
    main()
