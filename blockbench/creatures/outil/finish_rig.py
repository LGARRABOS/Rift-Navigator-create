"""Finit un modèle riggé par rig_ik.py (28 décembre 2026, demandes de Luc : « trop de points d'animation », rig aux genoux et aux coudes).

    python finish_rig.py <nom du modèle> <entrée.bbmodel> <sortie.bbmodel>

- marche : 4 points par pied (posé devant, glissé jusqu'à l'arrière en ligne droite, haut du pas, retour devant) ;
- dans les clips qui animent les contrôles, aucune clé sur les os des chaînes (l'IK les plie) ;
- le reste allégé par reduce_keys (2,5° ou 3 % de l'amplitude... voir TOL plus bas), contrôles compris.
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
                if u in chain:  # rotations seulement : position et échelle (pattes rentrées, jambes qui s'enfoncent) restent
                    t['keyframes'] = [k for k in t.get('keyframes', []) if k['channel'] != 'rotation']
    kept = copy.deepcopy(walk['animators']) if walk else None
    # os simples : 1,2° ou 4 % de l'amplitude (à 2,5°, écarts de 4 à 7 px au bout des pinces et des pattes : visibles) ; contrôles des pieds et des mains : 0,8 px ou 1,5 % (frappes des pinces : 90 px d'amplitude)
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
