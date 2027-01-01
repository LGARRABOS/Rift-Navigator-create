"""Lightens the clips of a .bbmodel: a few key poses in Catmull-Rom instead of a key every 1/20 s (asked by the team,
28 December 2026: "too many animation points"). Plain Python, without numpy: also runs on the team's PC.

    python reduce_keys.py <file.bbmodel> [...] [--dry]

Per channel (rotation, position, scale of each bone):
- channel that never moves (always at rest): removed;
- otherwise, we start from the first and last keys and add the worst rendered pose until the motion is the same to
  the eye (0.75° in rotation, 0.15 px in position, 0.01 in scale);
- we start from the extreme poses (where an axis changes direction), like an animator, then complete;
- Blockbench's computation (js/animations/timeline_animators.js): uniform Catmull-Rom, and in a looping clip the keys
  next to the edge are taken from the other end. The game's exports add these neighbours (make_creature_clips.py,
  make_guardian.py), so the curve is the same in game.
Does not touch inverse kinematics controls or non-numeric keys (Molang). Keys named "impact" or markers: nothing
to do, the animation's markers are not keys.
"""
import json
import math
import sys
import uuid

# difference allowed: the larger of the fixed value and a share of the channel's amplitude (invisible to the eye)
TOL = {'rotation': 0.75, 'position': 0.15, 'scale': 0.01}
SHARE = 0.03
REST = {'rotation': 0.0, 'position': 0.0, 'scale': 1.0}
RATE = 60


def num(k, ch):
    out = []
    for a in 'xyz':
        v = k['data_points'][0].get(a, REST[ch])
        try:
            out.append(float(v))
        except (TypeError, ValueError):
            return None
    return out


def cat(p0, p1, p2, p3, u):
    return [.5 * ((2 * b) + (-a + c) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (-a + 3 * b - 3 * c + d) * u ** 3)
            for a, b, c, d in zip(p0, p1, p2, p3)]


def evaluate(keys, t, wrap, interps=None):
    """keys: sorted list of (time, value). interps: interpolation of each key (otherwise Catmull-Rom everywhere)."""
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    j = 0
    while keys[j + 1][0] < t:
        j += 1
    (t1, p1), (t2, p2) = keys[j], keys[j + 1]
    u = (t - t1) / max(1e-9, t2 - t1)
    mode = interps[j] if interps else 'catmullrom'
    if interps and interps[j + 1] == 'catmullrom':
        mode = 'catmullrom' if mode != 'step' else mode
    if mode == 'step':
        return p1
    if mode != 'catmullrom':
        return [a + (b - a) * u for a, b in zip(p1, p2)]
    n = len(keys)
    p0 = keys[j - 1][1] if j > 0 else (keys[-2][1] if wrap and n >= 3 else p1)
    p3 = keys[j + 2][1] if j + 2 < n else (keys[1][1] if wrap and n >= 3 else p2)
    return cat(p0, p1, p2, p3, u)


def reduce_channel(keys, interps, length, loop, ch, mode='catmullrom'):
    tol = TOL[ch]
    times = sorted({round(min(length, i / RATE), 5) for i in range(int(math.ceil(length * RATE)) + 1)} | {k[0] for k in keys})
    times = [t for t in times if 0 <= t <= max(length, keys[-1][0])]
    target = [(t, evaluate(keys, t, loop, interps)) for t in times]
    if all(abs(v - REST[ch]) < tol * .2 for _, p in target for v in p):
        return []
    span = max(max(p[a] for _, p in target) - min(p[a] for _, p in target) for a in range(3))
    tol = max(tol, SHARE * span)
    chosen = {0, len(target) - 1}
    for a in range(3):  # extreme poses
        vals = [p[a] for _, p in target]
        for i in range(1, len(vals) - 1):
            if (vals[i] - vals[i - 1]) * (vals[i + 1] - vals[i]) < 0 and abs(vals[i] - vals[i - 1]) + abs(vals[i + 1] - vals[i]) > 1e-6:
                if not any(abs(target[i][0] - target[j][0]) < 0.06 for j in chosen):
                    chosen.add(i)
    while True:
        ks = [target[i] for i in sorted(chosen)]
        worst, wi = 0, None
        lin = ['linear'] * len(ks) if mode == 'linear' else None
        for i, (t, p) in enumerate(target):
            q = evaluate(ks, t, loop, lin)
            e = max(abs(a - b) for a, b in zip(p, q))
            if e > worst:
                worst, wi = e, i
        if worst <= tol or wi in chosen or wi is None:
            return ks
        chosen.add(wi)


def reduce_model(model, controls=False, only=None):
    """only: if given, set of uuids of bones or controls to lighten (the others do not move)."""
    nulls = {e['uuid'] for e in model['elements'] if e.get('type') == 'null_object'}
    before = after = 0
    for anim in model.get('animations', []):
        length, loop = anim.get('length', 0), anim.get('loop') == 'loop'
        for u, tr in anim.get('animators', {}).items():
            if (u in nulls and not controls) or (only is not None and u not in only):
                continue
            kept = []
            for ch in ('rotation', 'position', 'scale'):
                ks = sorted((k for k in tr.get('keyframes', []) if k['channel'] == ch), key=lambda k: k['time'])
                if not ks:
                    continue
                before += len(ks)
                vals = [num(k, ch) for k in ks]
                if any(v is None for v in vals) or len(ks) < 3:
                    kept += ks
                    after += len(ks)
                    continue
                args = ([(k['time'], v) for k, v in zip(ks, vals)], [k.get('interpolation', 'linear') for k in ks], length or ks[-1]['time'], loop, ch)
                red, mode = reduce_channel(*args), 'catmullrom'
                straight = reduce_channel(*args, mode='linear')
                if len(straight) < len(red):  # motion made of straight segments (steps of a run): linear keys, fewer of them
                    red, mode = straight, 'linear'
                if len(red) >= len(ks) and red:
                    # nothing to gain (keys already sparse, often linear): we keep the animator's
                    kept += ks
                    after += len(ks)
                    continue
                after += len(red)
                for t, v in red:
                    kept.append({'channel': ch, 'data_points': [{a: f'{x:.4f}'.rstrip('0').rstrip('.') or '0' for a, x in zip('xyz', v)}],
                                 'uuid': str(uuid.uuid4()), 'time': round(t, 4), 'color': -1, 'interpolation': mode})
            tr['keyframes'] = kept + [k for k in tr.get('keyframes', []) if k['channel'] not in ('rotation', 'position', 'scale')]
    return before, after


if __name__ == '__main__':
    files = [a for a in sys.argv[1:] if not a.startswith('--')]
    for f in files:
        with open(f, encoding='utf8') as fh:
            text = fh.read()
        m = json.loads(text)
        compact = '\n' not in text.strip()[:2000]  # keep the file's formatting (Blockbench writes it compact)
        b, a = reduce_model(m)
        print(f'{f} : {b} clés -> {a}')
        if '--dry' not in sys.argv:
            with open(f, 'w', encoding='utf8', newline='\n') as fh:
                if compact:
                    json.dump(m, fh, separators=(',', ':'), ensure_ascii=False)
                else:
                    json.dump(m, fh, indent='\t', ensure_ascii=False)
                fh.write('\n')
