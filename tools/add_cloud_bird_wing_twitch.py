import json
import shutil
import uuid
from pathlib import Path

folder = Path(__file__).resolve().parents[1] / 'blockbench/creatures'
source = folder / 'cloud_bird.bbmodel'
backup = folder / 'backups/cloud_bird_before_wing_twitch.bbmodel'
if backup.exists():
    raise SystemExit('Backup already exists')
model = json.loads(source.read_text(encoding='utf-8'))
clip = next(a for a in model['animations'] if a['name'] == 'animation.cloud_bird.idle')
groups = {g['name']: g['uuid'] for g in model['groups']}
events = {
    'wing_left': [(0, 0), (0.72, 0), (0.88, 5), (1.04, 2), (1.24, 0), (4.4, 0)],
    'wing_right': [(0, 0), (2.65, 0), (2.81, -4), (2.97, -1.5), (3.17, 0), (4.4, 0)],
}
for name, points in events.items():
    keys = clip['animators'][groups[name]]['keyframes']
    if any(k['channel'] == 'rotation' for k in keys):
        raise SystemExit('Existing wing rotation')
    keys.extend({'channel': 'rotation', 'data_points': [{'x': 0, 'y': 0, 'z': angle}],
                 'uuid': str(uuid.uuid4()), 'time': time, 'color': -1,
                 'interpolation': 'catmullrom'} for time, angle in points)
shutil.copy2(source, backup)
source.write_text(json.dumps(model, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
