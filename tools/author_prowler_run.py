"""Author the prowler's extended gallop; keep other clips and model geometry intact.

Run with the project's Python (NumPy required). The previous model is backed up
once before writing. Coordinates are native Blockbench 5, in texture pixels.
"""
import copy
import json
import math
from pathlib import Path
import shutil
import uuid

import numpy as np
from test_blockbench_ik import transform

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT/'blockbench/creatures/abyss_prowler.bbmodel'
BACKUP = SOURCE.parent/'backups/abyss_prowler_run_before_extension.bbmodel'
if not BACKUP.exists():
    shutil.copy2(SOURCE, BACKUP)
model = json.loads(SOURCE.read_text(encoding='utf-8'))
clip = next(a for a in model['animations'] if a['name'].endswith('.run'))
nodes = {n['name']: n for n in model['groups']+model['elements']}
tracks = {}
TAU = math.tau
DUTY = .30
REACH = 5.0
OFFSETS = {'back_left': 0, 'back_right': .92, 'front_left': .52, 'front_right': .44}


def rotation(v):
    return transform([0, 0, 0], v, [1, 1, 1])[:3, :3]


def add(name, channel, time, values):
    tracks.setdefault((name, channel), []).append({
        'channel': channel, 'time': time, 'uuid': str(uuid.uuid4()),
        'data_points': [dict(zip(('x', 'y', 'z'), [str(round(float(v), 6)) for v in values]))],
        'color': -1, 'interpolation': 'linear',
    })


def hermite(t, points):
    for (a, va, da), (b, vb, db) in zip(points, points[1:]):
        if a <= t <= b:
            u = (t-a)/(b-a)
            return ((2*u**3-3*u*u+1)*va+(u**3-2*u*u+u)*(b-a)*da
                    +(-2*u**3+3*u*u)*vb+(u**3-u*u)*(b-a)*db)
    raise ValueError(t)


def foot(q):
    if q < DUTY:
        return -REACH+2*REACH*q/DUTY, 0, 0
    # Reach backwards after toe-off, fold underneath, then reach far forwards.
    # Ground velocity is unchanged: 33 1/3 pixels per cycle.
    z = hermite(q, [(DUTY, REACH, 2*REACH/DUTY), (.43, 10.8, 0),
                    (.63, 0, -85), (.82, -10.8, 0), (1, -REACH, 2*REACH/DUTY)])
    y = hermite(q, [(DUTY, 0, 38), (.43, 5.5, 0), (.63, 4.8, 0),
                    (.82, 5.5, 0), (1, 0, -38)])
    toe = 12*math.sin(math.pi*(q-DUTY)/(1-DUTY))
    return z, y, toe


def pitch(t):
    return 2.5*math.sin(TAU*(t-.08))


for frame in range(85):
    t = frame/84
    time = t*clip['length']
    bp, roll = pitch(t), .35*math.sin(TAU*t)
    add('body_motion', 'position', time,
        [.10*math.sin(TAU*t), -1.8+.65*math.cos(TAU*(t-.94)), 0])
    add('body_motion', 'rotation', time, [bp, 0, roll])
    for side, offset in OFFSETS.items():
        q = (t+offset)%1
        z, y, toe = foot(q)
        outward = (.15 if side.endswith('left') else -.15)*y/8.5
        add(side+'_ik', 'position', time, [outward, y, z])
        # Keep the bend guide above and behind the hip. The original low pole
        # lies inside the enlarged return arc and would flip the knee sideways.
        add(side+'_pole', 'position', time, [0, 6, 20])
        upper = 'leg_'+side
        parent = (rotation([bp, 0, roll]) @ rotation(nodes[upper].get('rotation', [0]*3))
                  @ rotation(nodes[upper+'_lower'].get('rotation', [0]*3)))
        r = parent.T @ rotation([toe, 0, 0])
        angles = np.degrees([math.atan2(r[2, 1], r[2, 2]),
                             math.asin(np.clip(-r[2, 0], -1, 1)), math.atan2(r[1, 0], r[0, 0])])
        add(side+'_tip', 'rotation', time, angles)
    # Torso extension follows the spread limbs; no change to the rig's scale.
    stretch = math.cos(2*TAU*(t-.27))
    add('body', 'scale', time, [1-.012*stretch, 1, 1+.035*stretch])
    add('neck', 'rotation', time, [-.65*pitch(t-.035), 0, -.7*roll])
    add('head', 'rotation', time, [-.3*pitch(t-.06), 0, -.3*roll])
    # Delayed vertical counterbalance propagated down the four tail segments.
    for j, name in enumerate(['tail', 'tail_2', 'tail_3', 'tail_4']):
        lag = t-.06-j*.045
        add(name, 'rotation', time,
            [(8+j*1.5)*math.sin(TAU*(lag+.25)),
             (3+j)*math.sin(TAU*lag), 0])
    for side, offset in [('left', 0), ('right', .035)]:
        # Ears lag the body's pitch and react twice per cycle to grouped landings.
        add('ear_'+side, 'rotation', time,
            [8+7*math.sin(2*TAU*(t-.09-offset)),
             1.5*math.sin(TAU*(t-offset)),
             (-1 if side == 'left' else 1)*(3+2*math.sin(2*TAU*(t-.12-offset)))])

for (name, channel), keys in tracks.items():
    keys[-1]['data_points'] = copy.deepcopy(keys[0]['data_points'])
    tr = clip['animators'].setdefault(nodes[name]['uuid'], {'name': name, 'type': 'bone', 'keyframes': []})
    tr['keyframes'] = [k for k in tr.get('keyframes', []) if k['channel'] != channel]+keys
SOURCE.write_text(json.dumps(model, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
print('Course exportee ; sauvegarde :', BACKUP)
