"""Premier jet des habitants de la ville : un seul modèle riggé (deux segments par bras et par jambe), une texture par personne, les
coiffures, vêtements et outils dans des os à part que le jeu montre ou cache.

    python3 residents.py [--out dossier]

Écrit blockbench/creatures/resident.bbmodel, textures et clips compris. Ensuite le .bbmodel est la source : une retouche se fait dans
Blockbench, puis tools/make_town.py exporte. Ne plus relancer ce script sur un fichier retouché, il l'écraserait.
"""
import base64
import io
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import bbanim  # noqa: E402
from bbent import Model, uid  # noqa: E402

OUT = os.path.join(HERE, '..')


def hexa(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*tones):
    """Du plus sombre au plus clair ; l'ombre est plus bleue, la lumière plus chaude."""
    return [hexa(t) for t in tones]


BRASS = ramp('4a2f24', '80552f', 'b98a3e', 'e4b763', 'ffe7a0')
LEATHER = ramp('241622', '3d2430', '5c3838', '7d5040', 'a0704e')
STEEL = ramp('2c2c44', '4b4f6c', '7a8099', 'aab0c4', 'e0e6f0')
WOOD = ramp('2a1a30', '452c44', '664258', '87606e', 'a88488')
BOOT = ramp('16101e', '241a2c', '37283a', '4d3a48', '665058')
CREAM = ramp('7a6a78', 'a4958f', 'cfc2ab', 'e8dec6', 'fbf6e6')
FAIR, TAN, BROWN, DEEP = (ramp('7d4350', 'a9654f', 'd39a76', 'ecbd94', 'fbdcb6'), ramp('6b3a44', '93583f', 'bd8458', 'd9a672', 'efc796'),
                          ramp('432434', '653c38', '8a5a44', 'a87552', 'c69468'), ramp('2c1a2a', '472c34', '654239', '805845', '9c7256'))
NAVY = ramp('141636', '20264e', '2f3a6c', '43548c', '6078ae')
RED = ramp('3c1026', '641c2c', '943034', 'ba4a3c', 'dc7450')
GREEN = ramp('12302e', '1e4a3a', '2f6c48', '4c9058', '7cb874')
PURPLE = ramp('2a1450', '44247a', '6638a4', '8c58c8', 'b88ae6')
YELLOW = ramp('6a3c24', '9c6426', 'cc922e', 'ecbc48', 'ffe184')
ORANGE = ramp('4c2028', '7c3a26', 'b05e2c', 'd8843c', 'f2ae5e')
GREY = ramp('26263a', '3c3e54', '5a5e74', '7e8496', 'aab0bc')
TEAL = ramp('0e2c3e', '184a58', '2a6e74', '489490', '7cbcb0')
STRAW = ramp('6a4830', '96703a', 'c49c50', 'e2c274', 'f8e4a4')
GINGER, HBROWN, BLACK, WHITE, BLOND = (ramp('4c1820', '7c2c1e', 'b04a26', 'd46c34', 'ec9450'), ramp('2e1a24', '4c2e2a', '704832', '93643e', 'b48450'),
                                       ramp('120e1c', '1e1828', '2e2636', '423846', '5a4e58'), ramp('6c6a80', '9492a4', 'bcbcc6', 'dcdce0', 'f8f8f4'),
                                       ramp('6c4430', '9c6c38', 'cc9c4c', 'e8c46c', 'fce49c'))

FOLK = {  # peau, cheveux, chemise, manteau, pantalon, foulard, coiffe
    'varga': dict(skin=TAN, hair=WHITE, shirt=CREAM, coat=NAVY, legs=GREY, scarf=PURPLE, hat=NAVY, open=True, cuffs=BRASS),
    'holt': dict(skin=FAIR, hair=HBROWN, shirt=RED, coat=RED, legs=NAVY, scarf=CREAM, hat=ORANGE, check=True, straps=True, rolled=True),
    'mira': dict(skin=FAIR, hair=GINGER, shirt=CREAM, coat=CREAM, legs=PURPLE, scarf=PURPLE, hat=PURPLE, rolled=True),
    'ferren': dict(skin=BROWN, hair=BLACK, shirt=GREEN, coat=GREEN, legs=LEATHER, scarf=YELLOW, hat=STRAW, rolled=True),
    'vale': dict(skin=FAIR, hair=HBROWN, shirt=CREAM, coat=CREAM, legs=NAVY, scarf=RED, hat=NAVY, stripes=NAVY),
    'reed': dict(skin=DEEP, hair=BLACK, shirt=CREAM, coat=ORANGE, legs=GREY, scarf=TEAL, hat=RED, open=True, rolled=True),
    'brant': dict(skin=TAN, hair=BLOND, shirt=TEAL, coat=TEAL, legs=LEATHER, scarf=CREAM, hat=TEAL, straps=True),
    'sorel': dict(skin=BROWN, hair=GREY, shirt=CREAM, coat=GREY, legs=LEATHER, scarf=RED, hat=GREY, open=True, cuffs=LEATHER),
    'lowe': dict(skin=TAN, hair=BLACK, shirt=ORANGE, coat=ORANGE, legs=NAVY, scarf=TEAL, hat=NAVY, straps=True, rolled=True),
    'winter': dict(skin=FAIR, hair=WHITE, shirt=PURPLE, coat=PURPLE, legs=GREY, scarf=CREAM, hat=CREAM),
    'ashe': dict(skin=DEEP, hair=GREY, shirt=CREAM, coat=CREAM, legs=GREEN, scarf=ORANGE, hat=STRAW, stripes=GREEN, rolled=True),
    'harrow': dict(skin=FAIR, hair=GINGER, shirt=CREAM, coat=NAVY, legs=LEATHER, scarf=YELLOW, hat=NAVY, open=True, rolled=True),
    'pike': dict(skin=BROWN, hair=HBROWN, shirt=GREEN, coat=GREEN, legs=GREY, scarf=RED, hat=RED, check=True, straps=True, rolled=True),
    'crane': dict(skin=TAN, hair=GINGER, shirt=YELLOW, coat=YELLOW, legs=TEAL, scarf=TEAL, hat=TEAL, rolled=True),
}


def tone(rel, f, n=5):
    if f == 'up':
        return 4
    if f == 'down':
        return 0
    return 3 if rel > .72 else 2 if rel > .22 else 1


def build(look):
    k = FOLK[look]
    m = Model('resident')

    def part(b, frm, size, mat, detail=None, inflate=0.0, name=None):
        """detail(x, y, z, face, ton) -> ton, (matière, ton), (matière, ton, lumineux) ou None"""
        y0, h = frm[1], max(1, size[1])

        def skin(x, y, z, f):
            t = tone((y - y0) / h, f)
            r = detail(x - frm[0], y - frm[1], z - frm[2], f, t) if detail else None
            if r is None:
                return mat[t]
            if isinstance(r, tuple):
                c = r[0][max(0, min(4, r[1]))]
                return (c, True) if len(r) > 2 else c
            return mat[max(0, min(4, r))]
        return b.cube(frm, size, mat[2], skin=skin, inflate=inflate, name=name)

    root = m.bone('root', (0, 0, 0))
    pelvis = root.bone('pelvis', (0, 12, 0))
    for s, side in ((1, 'left'), (-1, 'right')):
        x = 0 if s > 0 else -4
        leg = pelvis.bone('leg_' + side, (2 * s, 12, 0))
        part(leg, (x, 6, -2), (4, 6, 4), k['legs'], lambda a, b, c, f, t: t - 1 if f in 'northsouth' and (a < 1 if s > 0 else a > 3) else None)
        shin = leg.bone('shin_' + side, (2 * s, 6, -0.8))
        part(shin, (x, 0, -2), (4, 6, 4), k['legs'])
        part(shin, (x, 0, -2), (4, 5, 4), BOOT, lambda a, b, c, f, t: (LEATHER, 3) if b > 4 and f not in ('up', 'down') else 0 if b < 1 else None, .35, 'boot_' + side)
        part(shin, (x, 0, -4), (4, 2, 2), BOOT, lambda a, b, c, f, t: 0 if b < 1 and f != 'up' else 3 if f == 'up' else None, .3, 'toe_' + side)
        shin.bone('foot_' + side + '_tip', (2 * s, 0, 0))
    body = pelvis.bone('body', (0, 12, 0))
    coat, shirt = k['coat'], k['shirt']

    def torso(a, b, c, f, t):
        if f in ('up', 'down'):
            return (shirt, t)
        if f == 'north' and k.get('open') and 2 < a < 6:
            return (shirt, 2 if a < 3 or a > 5 else t + 1)
        if k.get('stripes') and int(b) % 3 == 0:
            return (k['stripes'], t)
        if k.get('straps') and f in ('north', 'south') and (1 < a < 2 or 6 < a < 7):
            return (LEATHER, 3 if f == 'north' and 8 < b < 9 else 2)
        if k.get('check') and (int(a) // 2 + int(b) // 2) % 2 == 0:
            return t - 1
        if f == 'north' and k.get('open') and (2 > a > 1 or 6 < a < 7) and int(b) % 3 == 1:
            return (BRASS, 3)
        return (coat, t - 1) if f in ('east', 'west') and b > 9 else None
    part(body, (-4, 12, -2), (8, 12, 4), coat, torso)
    part(body, (-4, 12, -2), (8, 2, 4), LEATHER, lambda a, b, c, f, t: (BRASS, 3 if b > 1 else 2) if f == 'north' and 3 <= a <= 5 else 3 if b > 1 else 1, .45, 'belt')
    part(body, (-3, 22, -3), (6, 2, 6), k['scarf'], lambda a, b, c, f, t: 3 if b > 1 else 1, .35, 'scarf')
    knot = body.bone('scarf_end', (-2, 22, -3))
    part(knot, (-3, 17, -3.4), (2, 5, 1), k['scarf'], lambda a, b, c, f, t: 1 if b < 1 else 3 if a < 1 else 2)

    for s, side in ((1, 'left'), (-1, 'right')):
        x = 4 if s > 0 else -8
        arm = body.bone('arm_' + side, (6 * s, 22, 0))
        part(arm, (x, 17, -2), (4, 7, 4), coat if not k.get('straps') or k.get('check') else shirt,
             lambda a, b, c, f, t: (k['stripes'], t) if k.get('stripes') and f not in ('up', 'down') and int(b) % 3 == 1 else
             t - 1 if k.get('check') and f not in ('up', 'down') and (int(a + c) // 2 + int(b) // 2) % 2 == 0 else None, .02)
        low = arm.bone('fist_' + side, (6 * s, 17, 0.8))
        sleeve = k['skin'] if k.get('rolled') else coat
        part(low, (x, 12, -2), (4, 5, 4), k['skin'], lambda a, b, c, f, t: None if b < 2 or f == 'down' else (sleeve, t))
        cuff = k.get('cuffs') or (coat if k.get('rolled') else k['scarf'])
        part(low, (x, 15 if k.get('rolled') else 14, -2), (4, 1, 4), cuff, lambda a, b, c, f, t: 3, .3, 'cuff_' + side)
        low.bone('hand_' + side + '_tip', (6 * s, 12, 0))
        if s < 0:
            hand = low

    head = body.bone('head', (0, 24, 0))
    skin, hair = k['skin'], k['hair']

    def face(a, b, c, f, t):
        # a part de x = -4 ; sur la face avant, l'image va de la gauche du personnage à sa droite
        if f == 'up':
            return (hair, 4)
        if f == 'down':
            return 1
        if f == 'south' or f in ('east', 'west') and (c > 3 or b > 5):
            return (hair, 3 if b > 6 else 2 if b > 2 else 1)
        if f in ('east', 'west'):
            return (skin, 3) if b > 2 else (skin, 2)
        i, j = int(a), int(b)
        if j >= 7 or j == 6 and i in (0, 1, 7):
            return (hair, 3 if j == 7 else 2)
        if j == 5 and i in (1, 2, 5, 6):
            return (hair, 1)
        if j == 4 and i in (1, 6):
            return (WHITE, 4)
        if j == 4 and i in (2, 5):
            return (k.get('eyes', PURPLE), 0)
        if j == 1 and i in (3, 4):
            return (skin, 0)
        if j == 3 and i in (1, 6):
            return (skin, 2)
        return (skin, 3 if j > 2 else 2)
    part(head, (-4, 24, -4), (8, 8, 8), skin, face)
    part(head, (-1, 26, -5), (2, 2, 1), skin, lambda a, b, c, f, t: 4 if f == 'up' or f == 'north' and b > 1 else 2 if b > 1 else 1, 0, 'nose')

    # ---------------------------------------------------------------- coiffures et vêtements, montrés selon la personne
    def lock(a, b, c, f, t):
        return None if f in ('up', 'down') else t - 1 if int(a + c) % 3 == 0 and b < 6 else t
    q = head.bone('hair_long', (0, 30, 2))
    part(q, (-4, 21, 1), (8, 11, 3), hair, lock, .4)
    part(q, (-4, 22, -2), (1, 9, 3), hair, lock, .4, 'hair_side_right')
    part(q, (3, 22, -2), (1, 9, 3), hair, lock, .4, 'hair_side_left')
    q = head.bone('hair_bun', (0, 31, 3))
    part(q, (-2, 29, 4), (4, 4, 3), hair, lambda a, b, c, f, t: (k['scarf'], 3) if c < 1 and f != 'south' else None)
    part(q, (-4, 27, -1), (1, 4, 5), hair, lock, .3, 'hair_side_right')
    part(q, (3, 27, -1), (1, 4, 5), hair, lock, .3, 'hair_side_left')
    q = head.bone('hair_tail', (0, 28, 4))
    part(q, (-1, 20, 4), (2, 8, 2), hair, lambda a, b, c, f, t: (k['scarf'], 3) if 6 < b < 7 else lock(a, b, c, f, t))
    q = head.bone('beard', (0, 26, -4))
    part(q, (-4, 23, -5), (8, 4, 3), hair, lambda a, b, c, f, t: (skin, 0) if f == 'north' and 2 < b < 3 and 3 < a < 5 else t - 1 if int(a) % 3 == 1 and b < 2 and f == 'north' else None, .1)
    q = head.bone('moustache', (0, 26, -4))
    part(q, (-3, 25, -5), (6, 1, 1), hair, lambda a, b, c, f, t: 3 if 1 < a < 5 else 2, .15)

    hat = k['hat']
    q = head.bone('hat_captain', (0, 31, 0))
    part(q, (-4, 31, -4), (8, 3, 8), hat, lambda a, b, c, f, t: (BRASS, 4 if b > 1 else 2) if f == 'north' and 3 <= a <= 5 and b < 2.5 else (BRASS, 3) if f != 'up' and f != 'down' and b < 1 else None, .5)
    part(q, (-5, 33, -5), (10, 2, 10), hat, lambda a, b, c, f, t: 3 if f == 'up' and 2 < a < 8 and 2 < c < 8 else 3 if b > 1 else 1, .2, 'hat_top')
    part(q, (-4, 30.5, -7), (8, 1, 3), BOOT, lambda a, b, c, f, t: 4 if f == 'up' and c < 1 else 3 if f == 'up' else 1, 0, 'hat_peak')
    q = head.bone('hat_knit', (0, 31, 0))
    part(q, (-4, 30, -4), (8, 3, 8), hat, lambda a, b, c, f, t: None if f in ('up', 'down') else (3 if b > 1 else 4) - int(a + c) % 2, .5)
    part(q, (-1, 33, -1), (2, 2, 2), k['scarf'], None, .2, 'hat_bobble')
    q = head.bone('hat_straw', (0, 31, 0))
    part(q, (-8, 30, -8), (16, 1, 16), hat, lambda a, b, c, f, t: (3 if (int(a / 2) + int(c / 2)) % 2 else 2) if f == 'up' and 1 < a < 15 and 1 < c < 15 else 4 if f == 'up' else 1)
    part(q, (-4, 31, -4), (8, 3, 8), hat, lambda a, b, c, f, t: (k['scarf'], 2) if f not in ('up', 'down') and b < 1 else None, .4, 'hat_crown')
    q = head.bone('hat_sailor', (0, 31, 0))
    part(q, (-4, 30, -4), (8, 3, 8), CREAM if look == 'vale' else hat, lambda a, b, c, f, t: (hat, 3 if b > .5 else 2) if f not in ('up', 'down') and b < 1 else None, .5)
    part(q, (-1, 33, -1), (2, 1, 2), k['scarf'], None, .1, 'hat_pompon')
    q = head.bone('bandana', (0, 30, 0))
    part(q, (-4, 29, -4), (8, 3, 8), hat, lambda a, b, c, f, t: 1 if f not in ('up', 'down') and b < 1 else None, .45)
    part(q, (1, 26, 4), (2, 4, 1), hat, lambda a, b, c, f, t: 2 if a < 1 else 3, .1, 'bandana_knot')
    q = head.bone('goggles', (0, 30, -4))
    part(q, (-4, 29, -4), (8, 1, 8), LEATHER, None, .6, 'goggles_strap')
    for x in (-4, 1):
        part(q, (x, 28, -6), (3, 3, 2), BRASS, lambda a, b, c, f, t: (TEAL, 4 if b > 1 else 3) if f == 'north' and 1 <= a <= 2 and 1 <= b <= 2 else None, 0, 'goggles_lens')
    q = body.bone('apron', (0, 20, -2))
    part(q, (-3, 17, -3), (6, 4, 1), CREAM, lambda a, b, c, f, t: 2 if b < 1 else 4 if b > 3 else 3, .1)
    q2 = q.bone('apron_low', (0, 14, -2))
    part(q2, (-4, 6, -3), (8, 9, 1), CREAM, lambda a, b, c, f, t: (k['scarf'], 2) if b < 1 else (CREAM, 1) if 3 < b < 6 and (2 < a < 3 or 5 < a < 6) or 2 < b < 3 and 2 < a < 6 else 3, .15)
    q = body.bone('coat_tail', (0, 13, 2))
    part(q, (-4, 4, 1.5), (8, 9, 1), coat, lambda a, b, c, f, t: (k.get('cuffs') or coat, 2) if b < 1 else t - 1 if 3 < a < 5 else None, .2)
    q = body.bone('epaulettes', (0, 24, 0))
    for x in (4, -8):
        part(q, (x, 23, -2), (4, 2, 4), BRASS, lambda a, b, c, f, t: None if b > 1 else (BRASS, 1 + int(a + c) % 2), .3)
    q = body.bone('satchel', (4, 13, 0))
    part(q, (4, 8, -2), (2, 5, 5), LEATHER, lambda a, b, c, f, t: (BRASS, 3) if f == 'east' and 2 < b < 3 and 2 < c < 3 else 3 if b > 2 else 1, .1)

    # ---------------------------------------------------------------- outils, dans la main droite
    tool = hand.bone('tool', (-6, 13, 0))

    def handle(b, z0, n, name):
        part(b, (-6.5, 12.5, z0), (1, 1, n), WOOD, lambda a, bb, c, f, t: (LEATHER, 2) if n - 4 < c < n - 1 else 3 if f == 'up' else 1 if f == 'down' else 2, 0, name)
    q = tool.bone('tool_axe', (-6, 13, 0))
    handle(q, -11, 15, 'axe_handle')
    part(q, (-7, 9, -11), (2, 5, 4), STEEL, lambda a, b, c, f, t: 4 if b < 1 else 3 if b < 2 else 1 if b > 4 else 2)
    q = tool.bone('tool_hoe', (-6, 13, 0))
    handle(q, -14, 18, 'hoe_handle')
    part(q, (-8, 9, -15), (4, 4, 1), STEEL, lambda a, b, c, f, t: 4 if b < 1 else 2 if b < 3 else 1)
    q = tool.bone('tool_hammer', (-6, 13, 0))
    handle(q, -8, 11, 'hammer_handle')
    part(q, (-7.5, 10, -10), (3, 6, 3), STEEL, lambda a, b, c, f, t: 4 if b < 1 or b > 5 else 1 if 2 < b < 4 else 2)
    q = tool.bone('tool_ladle', (-6, 13, 0))
    handle(q, -8, 10, 'ladle_handle')
    part(q, (-7.5, 11, -11), (3, 2, 3), BRASS)
    q = tool.bone('tool_mug', (-6, 13, 0))
    part(q, (-7.5, 11, -5), (3, 4, 3), WOOD, lambda a, b, c, f, t: (CREAM, 4) if f == 'up' else (BRASS, 3) if 1 < b < 2 or b > 3 else None)
    q = tool.bone('tool_sabre', (-6, 13, 0))
    part(q, (-7, 11.5, -3), (2, 3, 1), BRASS, None, .1, 'sabre_guard')
    part(q, (-6.5, 12, -16), (1, 2, 13), STEEL, lambda a, b, c, f, t: 4 if b < 1 else 2 if f != 'up' else 3, 0, 'sabre_blade')
    q = body.bone('crate', (0, 15, -7))
    part(q, (-5, 13, -11), (10, 7, 7), WOOD, lambda a, b, c, f, t: 4 if f == 'up' and int(c) % 3 == 0 else (BRASS, 2) if f not in ('up', 'down') and (a < 1 or a > 9) and (b < 1 or b > 6) else t - 1 if int(b) % 3 == 2 and f != 'up' else None)
    return m


# -------------------------------------------------------------------------------------------------------- squelette et clips

def rig(model):
    r = bbanim.Rig(model)
    names = {g['name']: g['uuid'] for g in model['groups']}
    tree = {}

    def walk(items):
        for i in items:
            if isinstance(i, dict):
                tree[i['uuid']] = i
                walk(i['children'])
    walk(model['outliner'])
    base = dict(ik_target='', ik_source='', ik_pole='', lock_ik_target_rotation=False, visibility=True, locked=False, scope=0, type='null_object')
    ctrl = {}
    for s, side in ((1, 'left'), (-1, 'right')):
        for limb, up, tip, pole, parent in (('foot', 'leg', (2 * s, 0, 0), (2 * s, 6, -14), 'root'), ('hand', 'arm', (6 * s, 12, 0), (9 * s, 15, 13), 'body')):
            pu, cu = uid(), uid()
            model['elements'] += [dict(base, name=f'{limb}_{side}_pole', position=list(pole), uuid=pu),
                                  dict(base, name=f'{limb}_{side}_ik', position=list(tip), uuid=cu, ik_target=names[f'{limb}_{side}_tip'], ik_source=names[f'{up}_{side}'], ik_pole=pu)]
            tree[names[parent]]['children'] += [cu, pu]
            ctrl[f'{limb}_{side}'] = cu
    return names, ctrl


def clips(model, names, ctrl):
    def clip(name, length, loop, **tracks):
        """piste = os (rotation), os__p (position) ou membre (position du contrôle) : [(temps, x, y, z), ...]"""
        an = {}
        for key, rows in tracks.items():
            node, ch = (key[:-3], 'position') if key.endswith('__p') else (key, 'position' if key in ctrl else 'rotation')
            u = ctrl.get(node) or names[node]
            a = an.setdefault(u, dict(name=node + ('_ik' if node in ctrl else ''), type='null_object' if node in ctrl else 'bone', rotation_global=False,
                                      quaternion_interpolation=False, keyframes=[]))
            if isinstance(rows, tuple):
                rows = [(0,) + rows]
            elif loop == 'loop' and rows[-1][0] < length:
                rows = rows + [(length,) + tuple(rows[0][1:])]
            a['keyframes'] += [dict(channel=ch, data_points=[dict(x=x, y=y, z=z)], uuid=uid(), time=t, color=-1, interpolation='catmullrom') for t, x, y, z in rows]
        model['animations'].append(dict(uuid=uid(), name='animation.resident.' + name, loop=loop, override=False, length=length, snapping=20, selected=False,
                                        anim_time_update='', blend_weight='', start_delay='', loop_delay='', animators=an))

    H = (0, .5, -.8)  # main au repos, coude à peine plié
    clip('idle', 4.0, 'loop', body=[(0, 0, 0, 0), (2, -1.5, 0, 0)], head=[(0, 0, 0, 0), (1.2, 1, 5, 0), (2.8, 1, -4, 0)],
         hand_left=[(0, *H), (2, .4, .9, -1)], hand_right=[(0, *H), (2, -.4, .9, -1)], foot_left=(.6, 0, 0), foot_right=(-.6, 0, .6))
    clip('walk', 1.0, 'loop', foot_left=[(0, 0, 0, -5), (.25, 0, 0, 0), (.5, 0, 0, 5), (.75, 0, 3, 0)], foot_right=[(0, 0, 0, 5), (.25, 0, 3, 0), (.5, 0, 0, -5), (.75, 0, 0, 0)],
         hand_left=[(0, 0, 1, 4), (.5, 0, 1.2, -4.5)], hand_right=[(0, 0, 1.2, -4.5), (.5, 0, 1, 4)],
         pelvis__p=[(0, 0, -1.2, 0), (.25, 0, -.4, 0), (.5, 0, -1.2, 0), (.75, 0, -.4, 0)], body=[(0, -4, 6, 0), (.5, -4, -6, 0)], head=[(0, 3, -5, 0), (.5, 3, 5, 0)],
         coat_tail=[(0, 14, 0, 0), (.25, 8, 0, 0), (.5, 14, 0, 0), (.75, 8, 0, 0)], apron_low=[(0, -12, 0, 0), (.25, -5, 0, 0), (.5, -12, 0, 0), (.75, -5, 0, 0)])
    # hache tenue à deux mains, coup porté à 0,9 s
    clip('chop', 2.0, 'loop', foot_left=(1, 0, -3), foot_right=(-1, 0, 2.5), pelvis__p=[(0, 0, -.6, 0), (.6, 0, -.3, .4), (.9, 0, -1.6, -.8), (1.2, 0, -1.4, -.6)],
         body=[(0, -8, -8, 0), (.6, 8, -26, 0), (.9, -26, 16, 0), (1.2, -24, 14, 0)], head=[(0, 4, 8, 0), (.6, -4, 22, 0), (.9, 12, -14, 0), (1.2, 10, -12, 0)],
         hand_right=[(0, 4, 4, -6), (.6, 1, 15, -3), (.9, 5, 5, -7), (1.2, 5, 4.5, -6.5)], hand_left=[(0, -5, 3, -5.5), (.6, -7, 13, -5), (.9, -5, 3.5, -6.5), (1.2, -5, 3, -6)],
         tool=[(0, 10, 0, 0), (.6, 50, 0, 0), (.9, -8, 0, 0), (1.2, -8, 0, 0)])
    clip('hammer', 1.0, 'loop', foot_left=(1, 0, -2), foot_right=(-.6, 0, 1.5), pelvis__p=(0, -.5, 0), body=[(0, -12, 0, 0), (.3, -4, -12, 0), (.5, -16, 6, 0), (.7, -15, 4, 0)],
         head=[(0, -6, 0, 0), (.3, -8, 8, 0), (.5, -4, -4, 0)], hand_right=[(0, 2, 7, -6), (.3, 0, 14, -4), (.5, 3, 6, -8), (.7, 3, 6.5, -7.5)],
         hand_left=(-3, 6, -7), tool=[(0, 10, 0, 0), (.3, 40, 0, 0), (.5, -5, 0, 0)])
    clip('farm', 2.0, 'loop', foot_left=(1, 0, -3), foot_right=(-1, 0, 2.5), pelvis__p=[(0, 0, -.8, 0), (.6, 0, -.4, 0), (1, 0, -1.6, 0)],
         body=[(0, -18, 0, 0), (.6, -4, -10, 0), (1, -30, 6, 0), (1.5, -26, 2, 0)], head=[(0, 4, 0, 0), (.6, -4, 6, 0), (1, 8, 0, 0)],
         hand_right=[(0, 4, 4, -5), (.6, 3, 11, -5), (1, 4, 4, -7), (1.5, 4, 3.5, -4.5)], hand_left=[(0, -5, 4.5, -7), (.6, -6, 10, -8), (1, -5, 4, -8.5), (1.5, -5, 4, -7)],
         tool=[(0, -20, 0, 0), (.6, 15, 0, 0), (1, -28, 0, 0), (1.5, -24, 0, 0)])
    clip('cook', 2.0, 'loop', pelvis__p=(0, 0, 0), body=[(0, -8, 4, 0), (1, -8, -4, 0)], head=[(0, -14, 0, 0), (1, -12, 6, 0)],
         hand_right=[(0, 4, 7, -7), (.5, 2, 7, -8), (1, 0, 7, -7), (1.5, 2, 7, -6)], hand_left=(-3, 5, -6), tool=(-35, 0, 0))
    clip('eat', 2.0, 'loop', body=[(0, -5, 0, 0), (1, -2, 0, 0)], head=[(0, -8, 0, 0), (.7, 2, 0, 0), (1, 8, 0, 0), (1.3, 2, 0, 0)],
         hand_right=[(0, 1, 5, -7), (.7, 4.5, 11, -6), (1, 4.8, 11.5, -6), (1.3, 4.5, 11, -6)], hand_left=(-2, 5, -7), tool=[(0, -50, 0, 0), (.7, -60, 0, 0), (1, -40, 0, 0), (1.3, -60, 0, 0)])
    seated = dict(pelvis__p=(0, -10, 3), foot_left=(.5, -8, -4), foot_right=(-.5, -8, -4))
    clip('sit', 4.0, 'loop', **seated, body=[(0, 2, 0, 0), (2, 0, 0, 0)], head=[(0, -4, 0, 0), (1.3, -2, 8, 0), (2.8, -4, -6, 0)], hand_left=(-1.5, 2, -5), hand_right=(1.5, 2, -5), coat_tail=(60, 0, 0), apron_low=(-70, 0, 0))
    clip('sleep', 4.0, 'loop', root=(90, 180, 0), root__p=(0, 3.5, 24), body__p=[(0, 0, 0, 0), (2, 0, 0, -.35)], head=(0, 14, 0), hand_left=(-3, 2, -3.4), hand_right=(3, 2, -3.4), foot_left=(.3, 0, 0), foot_right=(-.3, 0, 0))
    clip('carry', 2.0, 'loop', body=[(0, 5, 0, 0), (1, 4, 0, 0)], head=(-3, 0, 0), hand_left=(-1, 4, -6), hand_right=(1, 4, -6))
    clip('fight', 1.2, 'once', foot_left=[(0, 1, 0, -2), (.3, 1, 0, -2), (.45, 1, 0, -5), (1.2, 1, 0, -2)], foot_right=(-1, 0, 2.5), pelvis__p=[(0, 0, -1, 0), (.3, 0, -.6, 1), (.45, 0, -2, -2), (1.2, 0, -1, 0)],
         body=[(0, -6, -10, 0), (.3, 4, -32, 0), (.45, -18, 26, 0), (.7, -14, 20, 0), (1.2, -6, -10, 0)], head=[(0, 4, 10, 0), (.3, 0, 26, 0), (.45, 10, -20, 0), (1.2, 4, 10, 0)],
         hand_right=[(0, 1, 6, -6), (.3, -1, 15, 0), (.45, 5, 5, -7.5), (.7, 6, 4, -6), (1.2, 1, 6, -6)], hand_left=(-1, 6, -5), tool=[(0, 30, 0, 0), (.3, 60, 0, 0), (.45, 0, 0, 0), (1.2, 30, 0, 0)])
    clip('guard', 3.0, 'loop', foot_left=(1, 0, -2), foot_right=(-1, 0, 2.5), pelvis__p=[(0, 0, -1, 0), (1.5, 0, -1.4, 0)], body=[(0, -6, -10, 0), (1.5, -7, -8, 0)], head=[(0, 4, 10, 0), (1.5, 4, 6, 0)],
         hand_right=[(0, 1, 6, -6), (1.5, 1, 5.6, -6)], hand_left=(-1, 6, -5), tool=(30, 0, 0))
    clip('cower', 1.0, 'loop', foot_left=(.5, 0, -2), foot_right=(-.5, 0, 2), pelvis__p=[(0, 0, -5, 1), (.5, 0, -5.3, 1)], body=[(0, -30, 1.5, 0), (.5, -31, -1.5, 0)], head=(-14, 0, 0),
         hand_left=[(0, -4, 17, -4.5), (.5, -4, 17.4, -4.5)], hand_right=[(0, 4, 17.4, -4.5), (.5, 4, 17, -4.5)], coat_tail=(30, 0, 0), apron_low=(-20, 0, 0))
    clip('talk', 3.0, 'loop', foot_left=(.6, 0, 0), foot_right=(-.6, 0, .6), body=[(0, -2, 4, 0), (1.5, -3, -4, 0)], head=[(0, 2, -4, 0), (.8, -4, 2, 2), (1.6, 2, 5, 0), (2.3, -3, 0, -2)],
         hand_left=[(0, *H), (.8, 0, 4, -6), (1.5, 1, 5, -6), (2.2, *H)], hand_right=[(0, -1, 5, -6), (.8, *H), (1.6, -.5, 1, -2), (2.2, -1, 5, -6)])
    clip('hurt', .35, 'once', body=[(0, 0, 0, 0), (.1, 14, 6, 0), (.35, 0, 0, 0)], head=[(0, 0, 0, 0), (.1, 12, 0, 0), (.35, 0, 0, 0)])


def main():
    out = sys.argv[sys.argv.index('--out') + 1] if '--out' in sys.argv else OUT
    first = build('varga')
    first.save(out)
    path = os.path.join(out, 'resident.bbmodel')
    model = bbanim.load(path)
    os.remove(os.path.join(out, 'textures/resident.png'))
    like, model['textures'] = model['textures'][0], []
    for i, look in enumerate(FOLK):
        m = build(look)
        m.paint()
        assert [c.uv for c in m.cubes] == [c.uv for c in first.cubes]
        name = f'resident_{look}.png'
        buf = io.BytesIO()
        m.tex.save(buf, 'PNG')
        model['textures'].append(dict(like, uuid=uid(), id=str(i), name=name, relative_path='textures/' + name, source='data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()))
    clips(model, *rig(model))
    bbanim.save(model, path)
    print(path, model['resolution'], len(model['elements']), 'éléments')


if __name__ == '__main__':
    main()
