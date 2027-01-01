"""Finishes a model rigged by rig_ik.py (28 December 2026, asked by the team: "too many animation points", rig at the knees and elbows).

    python finish_rig.py <model name> <input.bbmodel> <output.bbmodel>

- walk: 4 points per foot (placed in front, slid to the back in a straight line, top of the step, back to the front);
- in clips that animate the controls, no key on the bones of the chains (the IK bends them);
- the rest lightened by reduce_keys (2.5° or 3% of the amplitude... see TOL below), controls included.
"""
import copy
import json
import sys
import uuid

import rig_ik
import reduce_keys as R


def key(t, z, y, interp):
    return {'channel': 'position', 'data_points': [{'x': '0', 'y': f'{y:g}', 'z': f'{z:g}'}], 'uuid': str(uuid.uuid4()),
            'time': t, 'color': -1, 'interpolation': interp}


def find(tree, u, path=()):
    for n in tree:
        if isinstance(n, dict):
            p = path + (n['uuid'],)
            if n['uuid'] == u:
                return p
            r = find(n.get('children', []), u, p)
            if r:
                return r


def finish(name, model):
    cfg = rig_ik.CREATURES[name]
    s, h = cfg['stride'] / 2, cfg['lift']
    nulls = {e['uuid']: e for e in model['elements'] if e.get('type') == 'null_object'}
    by_name = {e['name']: u for u, e in nulls.items()}
    chain = set()
    for e in nulls.values():
        if e.get('ik_source'):
            p = find(model['outliner'], e['ik_target'])
            chain.update(p[p.index(e['ik_source']):-1])
    walk = None
    for a in model['animations']:
        if a['name'].endswith('.walk'):
            walk = a
            L = a['length']
            for limb in cfg['limbs']:
                if limb['kind'] != 'leg':
                    continue
                tr = a['animators'].get(by_name[limb['name'] + '_ik'])
                if limb['phase'] == 0:
                    keys = [key(0, -s, 0, 'linear'), key(L / 2, s, 0, 'linear'), key(L * .75, 0, h, 'catmullrom'), key(L, -s, 0, 'catmullrom')]
                else:
                    keys = [key(0, s, 0, 'catmullrom'), key(L / 4, 0, h, 'catmullrom'), key(L / 2, -s, 0, 'linear'), key(L, s, 0, 'linear')]
                tr['keyframes'] = keys
        if any(u in nulls and t.get('keyframes') for u, t in a['animators'].items()):
            for u, t in a['animators'].items():
                if u in chain:  # rotations only: position and scale (tucked legs, legs sinking in) stay
                    t['keyframes'] = [k for k in t.get('keyframes', []) if k['channel'] != 'rotation']
    kept = copy.deepcopy(walk['animators']) if walk else None
    # plain bones: 1.2° or 4% of the amplitude (at 2.5°, differences of 4 to 7 px at the tips of claws and legs: visible); controls of feet and hands: 0.8 px or
    # 1.5% (claw strikes: 90 px of amplitude)
    R.TOL.update({'rotation': 1.2, 'position': 0.3, 'scale': 0.02})
    R.SHARE = 0.04
    R.reduce_model(model, controls=False)
    R.TOL.update({'position': 0.8})
    R.SHARE = 0.015
    R.reduce_model(model, controls=True, only=set(nulls))
    if walk:
        for u, t in kept.items():
            if u in nulls:
                walk['animators'][u] = t
    return model


if __name__ == '__main__':
    name, src, out = sys.argv[1:4]
    with open(src, encoding='utf8') as fh:
        m = json.load(fh)
    finish(name, m)
    with open(out, 'w', encoding='utf8', newline='\n') as fh:
        json.dump(m, fh, separators=(',', ':'), ensure_ascii=False)
    for a in m['animations']:
        print(a['name'].split('.')[-1], sum(len(t.get('keyframes', [])) for t in a['animators'].values()))
    print('total', sum(len(t.get('keyframes', [])) for a in m['animations'] for t in a['animators'].values()))
