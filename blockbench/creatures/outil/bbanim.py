"""Lecture d'un .bbmodel (Blockbench 5) et pose d'une animation : matrices des os dans le repère de Blockbench.

Sert à l'aperçu (bbgif.py) et au rig en cinématique inverse (rig_ik.py). Même calcul que Blockbench :
os = parent · T(origine + position) · R(rotation au repos + clé) · S(échelle) · T(-origine), rotation Z·Y·X en degrés.
"""
import json
import math

import numpy as np


def load(path):
    with open(path, encoding='utf8') as fh:
        return json.load(fh)


def save(model, path):
    with open(path, 'w', encoding='utf8', newline='\n') as fh:
        json.dump(model, fh, indent='\t', ensure_ascii=False)
        fh.write('\n')


def rot(deg):
    x, y, z = np.radians(deg)
    cx, cy, cz, sx, sy, sz = math.cos(x), math.cos(y), math.cos(z), math.sin(x), math.sin(y), math.sin(z)
    return np.array([[cz*cy, cz*sy*sx-sz*cx, cz*sy*cx+sz*sx],
                     [sz*cy, sz*sy*sx+cz*cx, sz*sy*cx-cz*sx], [-sy, cy*sx, cy*cx]])


class Rig:
    def __init__(self, model):
        self.m = model
        self.groups = {g['uuid']: g for g in model.get('groups', [])}
        self.elements = {e['uuid']: e for e in model['elements']}
        self.parent, self.order, self.cubes = {}, [], {}

        def visit(children, parent):
            for c in children:
                if isinstance(c, dict):
                    u = c['uuid']
                    self.parent[u] = parent
                    self.order.append(u)
                    visit(c.get('children', []), u)
                else:
                    self.parent[c] = parent
                    e = self.elements.get(c)
                    if e is None:
                        continue
                    if e.get('type') == 'null_object':
                        self.order.append(c)
                    elif e.get('type', 'cube') == 'cube':
                        self.cubes[c] = parent
        visit(model['outliner'], None)
        self.by_name = {}
        for u in self.order:
            n = self.node(u)
            self.by_name.setdefault(n['name'], u)

    def node(self, u):
        return self.groups.get(u) or self.elements[u]

    def origin(self, u):
        n = self.node(u)
        return np.array(n.get('origin', n.get('position', [0, 0, 0])), float)

    def anim(self, name):
        for a in self.m['animations']:
            if a['name'].split('.')[-1] == name:
                return a
        raise KeyError(name)

    def pose(self, animation, t, extra=None):
        """Matrices 4x4 monde de chaque os / null à l'instant t (secondes). extra : liste de (animation, temps, poids)."""
        layers = [(animation, t, 1.0)] if animation is not None else []
        layers += extra or []
        mats = {}
        for u in self.order:
            n = self.node(u)
            o = self.origin(u)
            pos, r, sc = np.zeros(3), np.array(n.get('rotation', [0, 0, 0]), float), np.ones(3)
            for a, ta, w in layers:
                tr = a.get('animators', {}).get(u)
                if not tr:
                    continue
                keys = tr.get('keyframes', [])
                pos += w * sample(a, keys, 'position', ta)
                r += w * sample(a, keys, 'rotation', ta)
                sc += w * (sample(a, keys, 'scale', ta) - 1)
            m = np.eye(4)
            m[:3, :3] = rot(r) @ np.diag(sc)
            m[:3, 3] = o + pos - m[:3, :3] @ o
            p = self.parent.get(u)
            mats[u] = (mats[p] @ m) if p is not None else m
        return mats

    def point(self, mats, u, local=None):
        p = self.origin(u) if local is None else np.array(local, float)
        return (mats[u] @ np.r_[p, 1])[:3]


def vec(key, channel):
    d = key['data_points'][0]
    out = []
    for a in 'xyz':
        try:
            out.append(float(d.get(a, 1 if channel == 'scale' else 0)))
        except (TypeError, ValueError):
            out.append(1.0 if channel == 'scale' else 0.0)
    return np.array(out)


def sample(animation, keys, channel, t):
    ks = sorted((k for k in keys if k['channel'] == channel), key=lambda k: k['time'])
    if not ks:
        return np.ones(3) if channel == 'scale' else np.zeros(3)
    loop = animation.get('loop') == 'loop'
    if loop and animation['length'] > 0:
        t = t % animation['length']
    if t <= ks[0]['time']:
        return vec(ks[0], channel)
    if t >= ks[-1]['time']:
        return vec(ks[-1], channel)
    j = next(i for i, k in enumerate(ks) if k['time'] >= t)
    a, b = ks[j-1], ks[j]
    u = (t - a['time']) / max(1e-9, b['time'] - a['time'])
    p1, p2 = vec(a, channel), vec(b, channel)
    if a.get('interpolation') == 'step':
        return p1
    if a.get('interpolation') == 'catmullrom' or b.get('interpolation') == 'catmullrom':
        p0 = vec(ks[j-2], channel) if j >= 2 else (vec(ks[-2], channel) if loop and len(ks) >= 3 else p1)
        p3 = vec(ks[j+1], channel) if j+1 < len(ks) else (vec(ks[1], channel) if loop and len(ks) >= 3 else p2)
        return .5 * ((2*p1) + (-p0+p2)*u + (2*p0-5*p1+4*p2-p3)*u*u + (-p0+3*p1-3*p2+p3)*u*u*u)
    return p1 + (p2 - p1) * u
