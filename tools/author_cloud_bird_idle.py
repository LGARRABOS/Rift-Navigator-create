import json
import uuid
from pathlib import Path

folder = Path(__file__).resolve().parents[1] / 'blockbench/creatures'
source = folder / 'cloud_bird.bbmodel'
model = json.loads((folder / 'backups/cloud_bird_before_idle_rework.bbmodel').read_text(encoding='utf-8'))
clip = next(a for a in model['animations'] if a['name'] == 'animation.cloud_bird.idle')
groups = {g['name']: g['uuid'] for g in model['groups']}
clip['length'] = 4.4
clip['animators'] = {}
for name in ('body', 'head', 'tail', 'wing_left', 'wing_right'):
    clip['animators'][groups[name]] = {
        'name': name, 'type': 'bone', 'keyframes': [
            {'channel': 'position', 'data_points': [{'x': 0, 'y': height, 'z': 0}],
             'uuid': str(uuid.uuid4()), 'time': time, 'color': -1,
             'interpolation': 'catmullrom'}
            for time, height in zip([0, 1.1, 2.2, 3.3, 4.4], [0, 0.24, 0.36, 0.12, 0])]}
clip['animators'][groups['body']]['keyframes'].extend(
    {'channel': 'scale', 'data_points': [{'x': width, 'y': width, 'z': 1}],
     'uuid': str(uuid.uuid4()), 'time': time, 'color': -1, 'interpolation': 'catmullrom'}
    for time, width in zip([0, 1.1, 2.2, 3.3, 4.4], [1, 1.015, 1.025, 1.01, 1]))
source.write_text(json.dumps(model, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
