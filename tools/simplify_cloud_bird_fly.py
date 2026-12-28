import json
import math
import shutil
from pathlib import Path

folder = Path(__file__).resolve().parents[1] / 'blockbench/creatures'
source = folder / 'cloud_bird.bbmodel'
backup = folder / 'backups/cloud_bird_before_fly_simplification.bbmodel'
model = json.loads((backup if backup.exists() else source).read_text(encoding='utf-8'))
clip = next(a for a in model['animations'] if a['name'] == 'animation.cloud_bird.fly')

def reduce_keys(keys, tolerance):
    def values(k):
        return [float(k['data_points'][0][axis]) for axis in 'xyz']
    def visit(lo, hi):
        if hi <= lo + 1:
            return [lo, hi]
        a, b = keys[lo], keys[hi]
        va, vb = values(a), values(b)
        worst, index = -1, lo
        for i in range(lo + 1, hi):
            f = (keys[i]['time'] - a['time']) / (b['time'] - a['time'])
            error = math.dist(values(keys[i]), [x + f * (y - x) for x, y in zip(va, vb)])
            if error > worst:
                worst, index = error, i
        if worst <= tolerance:
            return [lo, hi]
        return visit(lo, index)[:-1] + visit(index, hi)
    return [dict(keys[i], interpolation='linear') for i in visit(0, len(keys) - 1)]

for animator in clip['animators'].values():
    keys = sorted(animator['keyframes'], key=lambda k: k['time'])
    if not keys:
        continue
    if any(k['channel'] != 'rotation' or len(k['data_points']) != 1 for k in keys):
        raise SystemExit('Unexpected channel')
    if any(a['time'] >= b['time'] for a, b in zip(keys, keys[1:])):
        raise SystemExit('Duplicate times')
    if animator['name'].startswith(('wing', 'tail')):
        from bisect import bisect_right
        import uuid
        times = [k['time'] for k in keys]
        reduced = []
        for i in range(17):
            t = round(2.9 * i / 16, 5)
            j = min(max(bisect_right(times, t) - 1, 0), len(keys) - 2)
            a, b = keys[j:j+2]
            f = (t - a['time']) / (b['time'] - a['time'])
            point = {axis: round(float(a['data_points'][0][axis]) + f * (float(b['data_points'][0][axis]) - float(a['data_points'][0][axis])), 3) for axis in 'xyz'}
            reduced.append(dict(a, time=t, data_points=[point], uuid=str(uuid.uuid4()), interpolation='catmullrom'))
        animator['keyframes'] = reduced
    else:
        animator['keyframes'] = reduce_keys(keys, 1.0)
    print(animator['name'], len(keys), '->', len(animator['keyframes']))
if not backup.exists():
    shutil.copy2(source, backup)
source.write_text(json.dumps(model, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
