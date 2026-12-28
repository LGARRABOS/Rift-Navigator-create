"""Rig en cinématique inverse des jambes et des bras, à la manière du rôdeur de Thibaud (abyss_prowler.bbmodel).

Règles de Luc (27 décembre 2026) : une chaîne par membre qui plie au genou ou au coude, rien d'autre (queue, tête, mâchoire,
pinces, doigts, décors restent en os simples). Par membre :
  os du haut -> os du bas -> groupe vide `<membre>_tip` au bout ;
  null `<membre>_ik` (cible le bout, racine = os du haut), null `<membre>_pole` (le genou ou le coude plie de son côté).
Contrôles des jambes à la racine de l'arbre (un pied posé reste au sol quand le corps bouge) ; contrôles des bras dans le
corps (la main suit le torse).

    python3 rig_ik.py <créature> [--out dossier]

Une seule fois par fichier. Ce qui change :
- bouts, contrôles et pôles ajoutés ; modèle, textures, noms des clips, durées et moments de frappe inchangés
  (exception : forgeron, jambe coupée au genou, voir split_leg) ;
- bras : chaque main suit exactement son ancien trajet ;
- jambes : le pas `walk` est refait (pied posé qui recule, pied levé en arc) ; dans les autres clips, chaque pied suit son
  ancien trajet mais reste posé tant que l'ancienne animation ne le levait pas (le corps s'accroupit, se cabre ou pivote,
  les pieds ne glissent pas).
Blockbench calcule les rotations des os des membres ; tools/blockbench_ik.py refait ce calcul pour le jeu.
"""
import base64
import io
import math
import os
import sys
import uuid

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bbanim  # noqa: E402

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')


def uid():
    return str(uuid.uuid4())


def hermit(stride, lift):
    legs = [dict(upper=f'leg_{s}_{i}', lower=f'foot_{s}_{i}', name=f'foot_{s}_{i}', kind='leg', parent=None,
                 phase=(0 if (s == 1) == (i != 1) else .5)) for s in (1, -1) for i in (0, 1, 2)]
    arms = [dict(upper=f'arm{s}', lower=f'claw{s}', name=f'claw{s}', kind='arm', parent='root') for s in ('1', '-1')]
    return dict(limbs=legs + arms, stride=stride, lift=lift)


CREATURES = {
    # stride : recul du pied posé pendant un demi-cycle de marche (px), d'après la vitesse du jeu
    # (0,21 bloc/tick, échelle 1,4 : 9,4 px) ; sans coquille il court (0,3) ; celui des profondeurs est plus grand (2,2).
    'reef_hermit': hermit(9.4, 6.0),
    'reef_hermit_bare': hermit(13.0, 6.0),
    'reef_hermit_deep': hermit(5.5, 7.0),
    'stone_watcher': dict(
        split=[('leg_left', 'shin_left', 6), ('leg_right', 'shin_right', 6)],
        limbs=[dict(upper='leg_left', lower='shin_left', name='foot_left', kind='leg', parent=None, phase=0,
                    tip=(4, 0, 0), pole=(0, 0, -12)),
               dict(upper='leg_right', lower='shin_right', name='foot_right', kind='leg', parent=None, phase=.5,
                    tip=(-4, 0, 0), pole=(0, 0, -12)),
               dict(upper='arm_left', lower='fist_left', name='hand_left', kind='arm', parent='body', tip=(11, 8, 0),
                    pole=(0, 0, 12)),
               dict(upper='arm_right', lower='fist_right', name='hand_right', kind='arm', parent='body', tip=(-11, 8, 0),
                    pole=(0, 0, 12))],
        stride=10.0, lift=4.0),
}


# --------------------------------------------------------------------------------------------- outils sur l'arbre

def entry(outliner, u):
    for c in outliner:
        if isinstance(c, dict):
            if c['uuid'] == u:
                return c
            r = entry(c.get('children', []), u)
            if r:
                return r
    return None


def new_group(model, like, name, origin):
    g = {k: v for k, v in like.items() if k not in ('_static', 'children')}
    g.update(name=name, uuid=uid(), origin=[round(float(v), 4) for v in origin], rotation=[0, 0, 0])
    model['groups'].append(g)
    return g


def far_point(rig, group):
    """Bout du membre au repos : bout du plus long cube du groupe, le plus loin du pivot."""
    o = rig.origin(group)
    best = None
    for u, b in rig.cubes.items():
        if b != group:
            continue
        e = rig.elements[u]
        f, t = np.array(e['from'], float), np.array(e['to'], float)
        c = (f + t) / 2
        for ax in range(3):
            for v in (f[ax], t[ax]):
                p = c.copy()
                p[ax] = v
                if best is None or np.linalg.norm(p - o) > np.linalg.norm(best - o):
                    best = p
    return best


# --------------------------------------------------------------------------------------------- jambe coupée au genou

def box_rects(u, v, w, h, d):
    return {'east': (u, v + d, d, h), 'north': (u + d, v + d, w, h), 'west': (u + d + w, v + d, d, h),
            'south': (u + 2 * d + w, v + d, w, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d)}


def free_spot(arr, w, h, taken):
    H, W = arr.shape[:2]
    for y in range(0, H - h + 1):
        for x in range(0, W - w + 1):
            if any(not (x + w <= a or a + c <= x or y + h <= b or b + e <= y) for a, b, c, e in taken):
                continue
            if (arr[y:y + h, x:x + w, 3] == 0).all():
                return x, y
    raise SystemExit('pas de place libre dans la texture')


def split_leg(model, upper, lower_name, knee_y, images):
    """Coupe le cube de la jambe à knee_y : le haut garde son UV, le bas (et la botte) passe dans un nouveau groupe au genou.
    UV boîte (Minecraft) : le bas reçoit une nouvelle zone de texture, recopiée de l'ancienne (même dessin à l'écran)."""
    rig = bbanim.Rig(model)
    gu = rig.by_name[upper]
    leg = [rig.elements[u] for u, b in rig.cubes.items() if b == gu and rig.elements[u]['name'] == upper][0]
    others = [rig.elements[u] for u, b in rig.cubes.items() if b == gu and rig.elements[u] is not leg]
    f, t = leg['from'], leg['to']
    w, h, d = (int(round(t[i] - f[i])) for i in range(3))
    h_low = int(round(knee_y - f[1]))
    u0, v0 = leg['uv_offset']
    old = box_rects(u0, v0, w, h, d)
    knee = [(f[0] + t[0]) / 2, knee_y, (f[2] + t[2]) / 2]
    lg = new_group(model, rig.groups[gu], lower_name, knee)
    ent = entry(model['outliner'], gu)
    low = dict(leg, uuid=uid(), name=lower_name, **{'from': [f[0], f[1], f[2]], 'to': [t[0], knee_y, t[2]]})
    leg['from'] = [f[0], knee_y, f[2]]
    sx = images[0].shape[1] / model['resolution']['width']
    taken = []
    nu, nv = free_spot(images[0], int((2 * (w + d)) * sx), int((d + h_low) * sx), taken)
    low['uv_offset'] = [nu / sx, nv / sx]
    new = box_rects(nu / sx, nv / sx, w, h_low, d)
    for img in images:
        k = img.shape[1] / model['resolution']['width']

        def blit(src, dst, row0=0):
            x, y, ww, hh = src
            X, Y = dst[0], dst[1]
            img[int(Y * k):int((Y + hh) * k), int(X * k):int((X + ww) * k)] = \
                img[int((y + row0) * k):int((y + row0 + hh) * k), int(x * k):int((x + ww) * k)].copy()
        for side in ('east', 'north', 'west', 'south'):
            x, y, ww, _ = old[side]
            blit((x, y, ww, h_low), new[side], h - h_low)
        blit(old['down'], new['down'])
        blit(old['up'], new['up'])
    # cubes rangés dans la jambe : la botte descend dans le bas
    keep = []
    for c in ent['children']:
        e = rig.elements.get(c) if isinstance(c, str) else None
        if e is not None and e in others and e['to'][1] <= knee_y:
            continue
        keep.append(c)
    moved = [e['uuid'] for e in others if e['to'][1] <= knee_y]
    for e in others:
        if e['uuid'] in moved and e.get('origin'):
            pass
    model['elements'].append(low)
    ent['children'] = keep + [{'uuid': lg['uuid'], 'isOpen': True, 'children': [low['uuid']] + moved}]
    return lg


# --------------------------------------------------------------------------------------------- rig

def add_rig(model, cfg):
    if any(e.get('type') == 'null_object' for e in model['elements']):
        raise SystemExit('déjà riggé')
    rig = bbanim.Rig(model)
    rest = rig.pose(None, 0)
    made = []
    for L in cfg['limbs']:
        uu, lu = rig.by_name[L['upper']], rig.by_name[L['lower']]
        tip_local = np.array(L['tip'], float) if 'tip' in L else far_point(rig, lu)
        tg = new_group(model, rig.groups[lu], L['name'] + '_tip', tip_local)
        entry(model['outliner'], lu)['children'].append({'uuid': tg['uuid'], 'isOpen': False, 'children': []})
        hip, knee, tip = rig.point(rest, uu), rig.point(rest, lu), rig.point(rest, lu, tip_local)
        axis = (tip - hip) / np.linalg.norm(tip - hip)
        if 'pole' in L and np.linalg.norm(knee - hip - axis * np.dot(knee - hip, axis)) < 0.05:
            # membre tout droit au repos : le pied (ou la main) serait juste à bout de portée, et l'IK, qui plie vers le pôle,
            # ne l'atteindrait plus (erreur de bake_model). Genou (coude) avancé de 0,8 px vers le pôle : légère flexion (au-delà de 5 % de la longueur, sinon bake_model
            # plie la chaîne puis s arrête sans la résoudre).
            side = np.array(L['pole'], float)
            side -= axis * np.dot(side, axis)
            shift = side / np.linalg.norm(side) * 0.8
            g = rig.groups[lu]
            g['origin'] = [round(float(v), 4) for v in np.array(g['origin'], float) + shift]
            knee = knee + shift
        if 'pole' in L:
            pole = knee + np.array(L['pole'], float)
        else:
            axis = (tip - hip) / np.linalg.norm(tip - hip)
            bend = knee - hip - axis * np.dot(knee - hip, axis)
            pole = knee + bend / np.linalg.norm(bend) * 12
        parent = rig.by_name[L['parent']] if L['parent'] else None
        # position d'un null = position au repos dans le modèle (comme les groupes)
        base = dict(ik_target='', ik_source='', ik_pole='', lock_ik_target_rotation=False, visibility=True, locked=False, scope=0,
                    type='null_object')
        pu, cu = uid(), uid()
        model['elements'].append(dict(base, name=L['name'] + '_pole', position=[round(float(v), 4) for v in pole], uuid=pu))
        model['elements'].append(dict(base, name=L['name'] + '_ik', position=[round(float(v), 4) for v in tip], uuid=cu,
                                      ik_target=tg['uuid'], ik_source=uu, ik_pole=pu))
        if parent:
            entry(model['outliner'], parent)['children'] += [cu, pu]
        else:
            model['outliner'] += [cu, pu]
        made.append(dict(L, ctrl=cu, tip_uuid=tg['uuid'], rest_tip=tip, parent_uuid=parent))
    return made


def simplify(rows, tol=0.05):
    """Garde le moins d'images clés possible (écart de tol px au plus en linéaire) : plus facile à retoucher dans Blockbench."""
    if len(rows) <= 2:
        return rows
    t = np.array([r[0] for r in rows])
    v = np.array([r[1] for r in rows], float)
    keep = {0, len(rows) - 1}

    def rec(a, b):
        if b - a < 2:
            return
        u = (t[a + 1:b] - t[a]) / max(1e-9, t[b] - t[a])
        lin = v[a] + (v[b] - v[a]) * u[:, None]
        err = np.abs(v[a + 1:b] - lin).max(1)
        i = int(err.argmax())
        if err[i] > tol:
            keep.add(a + 1 + i)
            rec(a, a + 1 + i)
            rec(a + 1 + i, b)
    rec(0, len(rows) - 1)
    return [rows[i] for i in sorted(keep)]


def track(rows):
    rows = simplify(rows)
    return [{'channel': 'position', 'data_points': [{'x': f'{v[0]:.4f}', 'y': f'{v[1]:.4f}', 'z': f'{v[2]:.4f}'}],
             'uuid': uid(), 'time': round(t, 5), 'color': -1, 'interpolation': 'linear'} for t, v in rows]


def put(anim, m, rows):
    anim.setdefault('animators', {})[m['ctrl']] = {'name': m['name'] + '_ik', 'type': 'null_object', 'rotation_global': False,
                                                   'quaternion_interpolation': False, 'keyframes': track(rows)}


def moves(anim, uuids):
    return any(k for u in uuids for k in anim.get('animators', {}).get(u, {}).get('keyframes', []))


def retarget(model, before, made, cfg, rate=30):
    """Clip par clip, d'après le modèle d'avant le rig (mêmes uuid)."""
    rig_old = bbanim.Rig(before)
    rig = bbanim.Rig(model)
    body = [rig.by_name['root' if 'root' in rig.by_name else 'body']]
    for anim, old in zip(model['animations'], before['animations']):
        clip = anim['name'].split('.')[-1]
        L = anim['length']
        times = [min(L, i / rate) for i in range(int(math.ceil(L * rate)) + 1)]
        rows = {m['ctrl']: [] for m in made}
        todo = []
        for m in made:
            limb = [rig.by_name[m['upper']], rig.by_name[m['lower']]]
            if m['kind'] == 'leg' and clip == 'walk':
                todo.append(m)
                continue
            if moves(old, limb) or (m['kind'] == 'leg' and moves(old, body)):
                todo.append(m)
        if not todo:
            continue
        for t in times:
            mats_old = rig_old.pose(old, t)
            for m in todo:
                if m['kind'] == 'leg' and clip == 'walk':
                    continue
                # bout du membre dans l'ancien clip (le groupe du bout n'existe pas encore : calcul par le bas du membre)
                lu = rig_old.by_name[m['lower']]
                tip_local = np.array(model_groups(model)[m['tip_uuid']]['origin'], float)
                old_tip = rig_old.point(mats_old, lu, tip_local)
                if m['parent_uuid']:
                    # contrôle rangé dans le corps : décalage exprimé dans le repère du corps au repos
                    pm = mats_old[m['parent_uuid']]
                    local = np.linalg.inv(pm) @ np.r_[old_tip, 1]
                    off = local[:3] - m['rest_tip']
                else:
                    root = rig_old.by_name.get('root')
                    if root and root != lu:
                        lift = (np.linalg.inv(mats_old[root]) @ np.r_[old_tip, 1])[1] - m['rest_tip'][1]
                    else:
                        lift = old_tip[1] - m['rest_tip'][1]
                    w = float(np.clip((lift - 1.0) / 4.0, 0, 1))
                    w = w * w * (3 - 2 * w)
                    off = (old_tip - m['rest_tip']) * w
                rows[m['ctrl']].append((t, tuple(off)))
        for m in todo:
            if m['kind'] == 'leg' and clip == 'walk':
                rows[m['ctrl']] = gait(L, m['phase'], cfg['stride'], cfg['lift'])
            put(anim, m, rows[m['ctrl']])
            for b in (m['upper'], m['lower']):
                tr = anim['animators'].get(rig.by_name[b])
                if tr:
                    tr['keyframes'] = [k for k in tr['keyframes'] if k['channel'] != 'rotation']


def model_groups(model):
    return {g['uuid']: g for g in model['groups']}


def gait(L, phase, s, h, n=24):
    rows = []
    for i in range(n + 1):
        u = (i / n + phase) % 1.0
        if u < .5:  # posé : recule (l'avant est vers -Z)
            z, y = -s / 2 + s * u / .5, 0.0
        else:  # levé : revient en arc
            w = (u - .5) / .5
            z, y = s / 2 - s * (.5 - .5 * math.cos(math.pi * w)), h * math.sin(math.pi * w)
        rows.append((L * i / n, (0.0, y, z)))
    return rows


# --------------------------------------------------------------------------------------------- textures

def load_images(model, name):
    """Texture intégrée + PNG du dossier textures (calques compris) : la coupe de la jambe les modifie tous pareil."""
    out = []
    for t in model['textures']:
        out.append(('embed', t, np.array(Image.open(io.BytesIO(base64.b64decode(t['source'].split(',', 1)[1]))).convert('RGBA'))))
    folder = os.path.join(HERE, 'textures')
    for f in sorted(os.listdir(folder)):
        if f == name + '.png' or (f.startswith(name + '_') and f.endswith('.png') and not f.startswith(name + '_bare')
                                  and not f.startswith(name + '_deep')):
            out.append(('png', os.path.join(folder, f), np.array(Image.open(os.path.join(folder, f)).convert('RGBA'))))
    return out


def store_images(images, out_dir):
    for kind, ref, arr in images:
        img = Image.fromarray(arr)
        if kind == 'embed':
            b = io.BytesIO()
            img.save(b, 'PNG')
            ref['source'] = 'data:image/png;base64,' + base64.b64encode(b.getvalue()).decode()
        else:
            img.save(os.path.join(out_dir, 'textures', os.path.basename(ref)) if out_dir else ref)


def rig_creature(name, out_dir=None):
    path = os.path.join(HERE, name + '.bbmodel')
    model = bbanim.load(path)
    cfg = CREATURES[name]
    images = None
    if cfg.get('split'):
        images = load_images(model, name)
        for upper, lower, knee in cfg['split']:
            split_leg(model, upper, lower, knee, [a for _, _, a in images])
        store_images(images, out_dir)
    before = bbanim.load(path) if not cfg.get('split') else _rest_copy(model)
    made = add_rig(model, cfg)
    retarget(model, before, made, cfg)
    bbanim.save(model, os.path.join(out_dir, name + '.bbmodel') if out_dir else path)
    return model


def _rest_copy(model):
    import copy
    return copy.deepcopy(model)


if __name__ == '__main__':
    args = sys.argv[1:]
    out = None
    if '--out' in args:
        i = args.index('--out')
        out = args[i + 1]
        del args[i:i + 2]
        os.makedirs(os.path.join(out, 'textures'), exist_ok=True)
    for a in args:
        rig_creature(a, out)
        print('riggé :', a)
