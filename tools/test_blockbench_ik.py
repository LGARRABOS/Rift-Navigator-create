"""Checks the complete saved rig -> baked rotations -> forward kinematics path."""
import copy
import json
import math
import unittest
from pathlib import Path

import numpy as np
from blockbench_ik import bake_model, walk_distance_per_cycle, walk_speed_for_preview, attack_timing, gait_distance_per_cycle, gait_speed_for_preview

ROOT = Path(__file__).resolve().parents[1]


def transform(pivot, rotation, scale):
    x, y, z = np.radians(rotation)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    matrix = np.eye(4)
    matrix[:3, :3], matrix[:3, 3] = rz @ ry @ rx @ np.diag(scale), pivot
    return matrix


def positions(model, animation, time, matrices=False):
    """Independent forward evaluator; tests intentionally use linear keys."""
    nodes = {g['uuid']: g for g in model['groups']}
    nodes.update({e['uuid']: e for e in model['elements'] if e.get('type') == 'null_object'})
    world, by_name = {}, {}

    def origin(node):
        return np.array(node.get('origin', node.get('position', [0, 0, 0])), dtype=float)

    def channel(uid, name):
        keys = sorted((k for k in animation['animators'].get(uid, {}).get('keyframes', []) if k['channel'] == name), key=lambda k: k['time'])
        if not keys: return np.ones(3) if name == 'scale' else np.zeros(3)
        values = [[float(k['data_points'][0][axis]) for axis in 'xyz'] for k in keys]
        return np.array([np.interp(time, [k['time'] for k in keys], [v[i] for v in values]) for i in range(3)])

    def visit(children, parent=None):
        for item in children:
            uid = item['uuid'] if isinstance(item, dict) else item
            if uid not in nodes: continue
            node = nodes[uid]
            pivot = origin(node)-(origin(nodes[parent]) if parent else 0)+channel(uid, 'position')
            matrix = transform(pivot, np.array(node.get('rotation', [0, 0, 0]))+channel(uid, 'rotation'), channel(uid, 'scale'))
            world[uid] = (world[parent] if parent else np.eye(4)) @ matrix
            by_name[node['name']] = world[uid][:3, 3]
            if isinstance(item, dict): visit(item.get('children', []), uid)
    visit(model['outliner'])
    return {nodes[uid]['name']: matrix for uid, matrix in world.items()} if matrices else by_name


def blend_clips(idle, idle_time, walk, walk_time, weight):
    """Ordinary additive animation-channel blend, as used by the game renderer."""
    clip = {'length': 1, 'animators': {}}
    for uid in set(idle['animators']) | set(walk['animators']):
        left, right = idle['animators'].get(uid, {}), walk['animators'].get(uid, {})
        channels = {k['channel'] for tr in (left, right) for k in tr.get('keyframes', [])}
        track = {'name': (left or right)['name'], 'type': (left or right).get('type', 'bone'), 'keyframes': []}
        for channel in channels:
            def sample(tr, time):
                keys = sorted((k for k in tr.get('keyframes', []) if k['channel'] == channel), key=lambda k: k['time'])
                if not keys: return np.ones(3) if channel == 'scale' else np.zeros(3)
                return np.array([np.interp(time, [k['time'] for k in keys],
                                          [float(k['data_points'][0][axis]) for k in keys]) for axis in 'xyz'])
            value = sample(left, idle_time)*(1-weight)+sample(right, walk_time)*weight
            track['keyframes'].append({'channel': channel, 'time': 0, 'data_points': [dict(zip('xyz', map(str, value)))]})
        clip['animators'][uid] = track
    return clip


def overlay_clip(base, base_time, attack, attack_time, weight, additive=False):
    empty = {'animators': {}}
    posed = blend_clips(base, base_time, empty, 0, 0)
    strike = blend_clips(attack, attack_time, empty, 0, 0)
    for uid, target in strike['animators'].items():
        if not target['keyframes']: continue
        current = posed['animators'].setdefault(uid, {'name': target['name'], 'type': target['type'], 'keyframes': []})
        for channel in ('position', 'rotation', 'scale'):
            neutral = np.ones(3) if channel == 'scale' else np.zeros(3)
            def value(track):
                key = next((k for k in track['keyframes'] if k['channel'] == channel), None)
                return np.array([float(key['data_points'][0][axis]) for axis in 'xyz']) if key else neutral
            previous, following = value(current), value(target)
            following = previous+weight*(following-neutral) if additive else previous*(1-weight)+following*weight
            current['keyframes'] = [k for k in current['keyframes'] if k['channel'] != channel]
            current['keyframes'].append({'channel': channel, 'time': 0, 'data_points': [dict(zip('xyz', map(str, following)))]})
    return posed


class RigTests(unittest.TestCase):
    def setUp(self):
        self.model = json.loads((ROOT/'blockbench/creatures/abyss_prowler.bbmodel').read_text(encoding='utf-8'))
        self.template = next(a for a in self.model['animations'] if a['name'].endswith('.rig_test'))

    def assert_feet(self, model):
        baked = bake_model(model)
        clip = next(a for a in baked['animations'] if a['name'].endswith('.rig_test'))
        for frame in range(61):
            pose = positions(baked, clip, frame/30)
            for side in ('front_left', 'front_right', 'back_left', 'back_right'):
                self.assertLess(np.linalg.norm(pose[side+'_tip']-pose[side+'_ik']), .004, (frame, side))
        return baked

    def test_four_fixed_contacts_and_no_source_changes(self):
        original = copy.deepcopy(self.model)
        baked = self.assert_feet(self.model)
        self.assertEqual(self.model, original)
        # Seuls les clips contenant des controles IK sont convertis.
        self.assertEqual([a for a in baked['animations'] if a['name'].endswith(('.crouch', '.leap'))],
                         [a for a in self.model['animations'] if a['name'].endswith(('.crouch', '.leap'))])

    def test_feet_keep_rest_orientation_and_knees_follow_poles(self):
        baked = bake_model(self.model)
        clip = baked['animations'][-1]
        rest = positions(self.model, {'animators': {}}, 0, matrices=True)
        for frame in range(61):
            pose = positions(baked, clip, frame/30, matrices=True)
            for side in ('front_left', 'front_right', 'back_left', 'back_right'):
                np.testing.assert_allclose(pose[side+'_tip'][:3, :3], rest[side+'_tip'][:3, :3], atol=1e-6)
                knee = pose['leg_'+side+'_lower'][2, 3]
                shoulder = pose['leg_'+side][2, 3]
                # Avant : coude vers l'arriere ; arriere : illusion d'un jarret.
                self.assertGreater(knee-shoulder, 0)

    def test_geometry_and_original_clips_are_preserved(self):
        # Compare with the user's latest Blockbench save (which may normalize old JSON fields).
        before = json.loads((ROOT/'blockbench/creatures/backups/abyss_prowler_before_combat_speed_balance.bbmodel').read_text(encoding='utf-8'))
        cubes = {e['uuid']: e for e in self.model['elements'] if e.get('type', 'cube') == 'cube'}
        self.assertEqual(cubes, {e['uuid']: e for e in before['elements'] if e.get('type', 'cube') == 'cube'})
        unchanged = lambda clips: [a for a in clips if a['name'].split('.')[-1] not in ('run', 'attack')]
        self.assertEqual(unchanged(self.model['animations']), unchanged(before['animations']))

    def test_walk_contacts_follow_ground_without_slipping(self):
        baked = bake_model(self.model)
        clip = next(a for a in baked['animations'] if a['name'].endswith('.walk'))
        offsets = {'back_left': 0, 'front_left': .75, 'back_right': .5, 'front_right': .25}
        previous = {}
        height = {side: 0 for side in offsets}
        for frame in range(40):
            phase = frame/39
            pose = positions(baked, clip, phase*clip['length'])
            for side, offset in offsets.items():
                point, goal = pose[side+'_tip'], pose[side+'_ik']
                self.assertLess(np.linalg.norm(point-goal), .004, (frame, side))
                self.assertGreaterEqual(point[1], -.004)
                height[side] = max(height[side], point[1])
                local_phase = (phase+offset)%1
                if local_phase < .66:
                    self.assertLess(abs(point[1]), .004)
                    if side in previous and 0 < local_phase-previous[side][0] < .05:
                        delta = point-previous[side][1]
                        np.testing.assert_allclose(delta, [0, 0, 10.5/.66/39], atol=.004)
                    previous[side] = (local_phase, point)
                else:
                    previous.pop(side, None)
        self.assertTrue(all(value > 1 for value in height.values()))

    def test_distance_calibration_follows_blockbench_keys(self):
        distance = walk_distance_per_cycle(self.model)
        before = json.loads((ROOT/'blockbench/creatures/backups/abyss_prowler_relaxed_before_longer_stride.bbmodel').read_text(encoding='utf-8'))
        self.assertAlmostEqual(distance, walk_distance_per_cycle(before)*10.5/9.5, delta=.002)
        scaled = copy.deepcopy(self.model)
        walk = next(a for a in scaled['animations'] if a['name'].endswith('.walk'))
        for track in walk['animators'].values():
            if track['type'] == 'null_object':
                for key in track.get('keyframes', []):
                    key['data_points'][0]['z'] = str(float(key['data_points'][0]['z'])*1.5)
        self.assertAlmostEqual(walk_distance_per_cycle(scaled), distance*1.5)

    def test_preview_cadence_matches_ground_speed(self):
        target, attribute = walk_speed_for_preview(self.model)
        before = json.loads((ROOT/'blockbench/creatures/backups/abyss_prowler_relaxed_before_longer_stride.bbmodel').read_text(encoding='utf-8'))
        self.assertAlmostEqual(target, walk_speed_for_preview(before)[0], delta=.002)
        velocity = 0
        for _ in range(100):
            travelled = velocity+.98*attribute*attribute
            velocity = travelled*.6*.91
        self.assertAlmostEqual(travelled*20, target)
        retimed = copy.deepcopy(self.model)
        walk = next(a for a in retimed['animations'] if a['name'].endswith('.walk'))
        walk['length'] *= 2
        for tr in walk['animators'].values():
            for key in tr.get('keyframes', []): key['time'] *= 2
        slower, slower_attribute = walk_speed_for_preview(retimed)
        self.assertAlmostEqual(slower, target/2)
        self.assertAlmostEqual(slower_attribute, attribute/math.sqrt(2))

    def test_idle_contacts_and_transition_height(self):
        baked = bake_model(self.model)
        idle = next(a for a in baked['animations'] if a['name'].endswith('.idle'))
        walk = next(a for a in baked['animations'] if a['name'].endswith('.walk'))
        idle_pose = positions(baked, idle, 0)
        for i in range(40):
            time = i/39*walk['length']
            walking = positions(baked, walk, time)
            self.assertLess(abs(walking['body_motion'][1]-idle_pose['body_motion'][1]), .75)
            for weight in (0, .25, .5, .75, 1):
                mixed = positions(baked, blend_clips(idle, 0, walk, time, weight), 0)
                for side in ('front_left', 'front_right', 'back_left', 'back_right'):
                    # Ordinary bone blending is approximate: keep penetration below a third of a texel.
                    self.assertGreater(mixed[side+'_tip'][1], -1/3)
        for i in range(61):
            pose = positions(baked, idle, idle['length']*i/60)
            for side in ('front_left', 'front_right', 'back_left', 'back_right'):
                self.assertLess(np.linalg.norm(pose[side+'_tip']-pose[side+'_ik']), .004)

    def test_stalking_clip_is_preserved(self):
        before = json.loads((ROOT/'blockbench/creatures/backups/abyss_prowler_before_bite_swipe.bbmodel').read_text(encoding='utf-8'))
        old = copy.deepcopy(next(a for a in before['animations'] if a['name'].endswith('.stalk')))
        stalk = copy.deepcopy(next(a for a in self.model['animations'] if a['name'].endswith('.stalk')))
        for a in (old, stalk):
            a.pop('uuid', None); a.pop('name', None)
            for tr in a['animators'].values():
                for k in tr.get('keyframes', []): k.pop('uuid', None)
        self.assertEqual(old, stalk)

    def test_rearing_attack_supports_and_jaw_override(self):
        baked = bake_model(self.model)
        attack = next(a for a in baked['animations'] if a['name'].endswith('.attack'))
        idle = next(a for a in baked['animations'] if a['name'].endswith('.idle'))
        jaw = next(g['uuid'] for g in baked['groups'] if g['name'] == 'jaw')
        highest = 0
        for i in range(55):
            time = attack['length']*i/54
            pose = positions(baked, attack, time)
            for side in ('back_left', 'back_right'):
                self.assertLess(np.linalg.norm(pose[side+'_tip']-pose[side+'_ik']), .01)
                self.assertLess(abs(pose[side+'_tip'][1]), .01)
            highest = max(highest, min(pose['front_left_tip'][1], pose['front_right_tip'][1]))
            self.assertGreater(min(pose['front_left_tip'][1], pose['front_right_tip'][1]), -.01)
            mixed = overlay_clip(idle, time, attack, time, 1)
            rotation = next(k for k in mixed['animators'][jaw]['keyframes'] if k['channel'] == 'rotation')
            self.assertGreaterEqual(float(rotation['data_points'][0]['x']), -50.001)
        self.assertGreater(highest, 8)
        for side in ('front_left', 'front_right', 'back_left', 'back_right'):
            self.assertLess(np.linalg.norm(pose[side+'_tip']-pose[side+'_ik']), .01)

    def test_previous_attack_is_archived(self):
        before = json.loads((ROOT/'blockbench/creatures/backups/abyss_prowler_before_aggressive_attack.bbmodel').read_text(encoding='utf-8'))
        old = copy.deepcopy(next(a for a in before['animations'] if a['name'].endswith('.attack')))
        soft = copy.deepcopy(next(a for a in self.model['animations'] if a['name'].endswith('.attack_soft')))
        # Blockbench can add empty animators/default flags and round displayed keys on save.
        def motion(a):
            tracks = {}
            for tr in a['animators'].values():
                for k in tr.get('keyframes', []):
                    tracks.setdefault((tr['name'], k['channel']), []).append((round(k['time'], 4),
                        tuple(round(float(k['data_points'][0][axis]), 4) for axis in 'xyz'),
                        k.get('interpolation', 'linear')))
            return {key: sorted(values) for key, values in tracks.items()}
        self.assertEqual(old['length'], soft['length'])
        self.assertEqual(motion(old), motion(soft))

    def test_attack_impact_marker_controls_damage_timing(self):
        self.assertEqual(attack_timing(self.model), (7, 10))
        retimed = copy.deepcopy(self.model)
        attack = next(a for a in retimed['animations'] if a['name'].endswith('.attack'))
        attack['length'] *= 2
        for marker in attack['markers']: marker['time'] *= 2
        self.assertEqual(attack_timing(retimed), (14, 20))
        attack['markers'][0]['time'] = 0
        with self.assertRaises(ValueError): attack_timing(retimed)

    def test_running_contacts_and_grouped_footfalls(self):
        baked = bake_model(self.model)
        run = next(a for a in baked['animations'] if a['name'].endswith('.run'))
        heights = [positions(baked, run, frame/42*run['length'])['body_motion'][1] for frame in range(43)]
        self.assertGreater(max(heights)-min(heights), 1.2)
        self.assertLess(max(heights)-min(heights), 1.4)
        offsets = {'back_left': 0, 'back_right': .92, 'front_left': .52, 'front_right': .44}
        previous, patterns = {}, set()
        for frame in range(85):
            phase = frame/84
            pose = positions(baked, run, phase*run['length'])
            contacts = set()
            for side, offset in offsets.items():
                point, goal = pose[side+'_tip'], pose[side+'_ik']
                # The native FABRIK solver permits slightly looser tracking during the return arc.
                self.assertLess(np.linalg.norm(point-goal), .015, (frame, side))
                self.assertGreaterEqual(point[1], -.004)
                local_phase = (phase+offset)%1
                if local_phase < .30:
                    contacts.add(side)
                    self.assertLess(np.linalg.norm(point-goal), .004, (frame, side))
                    self.assertLess(abs(point[1]), .004)
                    if side in previous and 0 < local_phase-previous[side][0] < .05:
                        np.testing.assert_allclose(point-previous[side][1], [0, 0, 10/.30/84], atol=.004)
                    previous[side] = (local_phase, point)
                else:
                    previous.pop(side, None)
            patterns.add(frozenset(contacts))
        self.assertIn(frozenset(), patterns)  # visual suspension, no entity leap
        self.assertIn(frozenset(('back_left', 'back_right')), patterns)
        self.assertIn(frozenset(('front_left', 'front_right')), patterns)
        for side in offsets:
            relative_z = [positions(baked, run, frame/84*run['length'])[side+'_ik'][2]
                          for frame in range(85)]
            self.assertGreater(max(relative_z)-min(relative_z), 21)
        for name in ('tail', 'tail_2', 'tail_3', 'tail_4', 'ear_left', 'ear_right'):
            tr = next(tr for tr in run['animators'].values() if tr.get('name') == name)
            values = [float(k['data_points'][0]['x']) for k in tr['keyframes'] if k['channel'] == 'rotation']
            self.assertGreater(max(values)-min(values), 13)
        speed, attribute = gait_speed_for_preview(self.model, 'run')
        self.assertAlmostEqual(speed, 5.21, delta=.02)
        walk_speed, walk_attribute = walk_speed_for_preview(self.model)
        self.assertGreater(speed, walk_speed*2)
        self.assertGreater(gait_distance_per_cycle(self.model, 'run'), walk_distance_per_cycle(self.model)*1.5)
        multiplier = attribute/walk_attribute
        self.assertAlmostEqual(walk_speed*multiplier*multiplier, speed)
        for tr in run['animators'].values():
            for channel in {k['channel'] for k in tr.get('keyframes', [])}:
                keys = [k for k in tr['keyframes'] if k['channel'] == channel]
                self.assertEqual(keys[0]['data_points'], keys[-1]['data_points'])

    def test_independent_controller_and_rotating_body(self):
        for track in self.template['animators'].values():
            if track['name'] == 'body_motion':
                for key in track['keyframes']: key['data_points'][0]['y'] = '-2.5'
                track['keyframes'].append({'channel': 'rotation', 'time': 0, 'data_points': [{'x': '3', 'y': '4', 'z': '2'}]})
            elif track['name'] == 'front_left_ik':
                for key in track['keyframes']: key['data_points'][0]['z'] = '1'
        self.assert_feet(self.model)

    def test_rig_root_moves_contacts_with_body(self):
        root = next(g for g in self.model['groups'] if g['name'] == 'rig_root')
        self.template['animators'][root['uuid']] = {'name': 'rig_root', 'type': 'bone', 'keyframes': [
            {'channel': 'position', 'time': 0, 'data_points': [{'x': '5', 'y': '3', 'z': '-2'}]},
            {'channel': 'rotation', 'time': 0, 'data_points': [{'x': '0', 'y': '30', 'z': '0'}]}]}
        self.assert_feet(self.model)

    def test_chain_cannot_pull_the_body(self):
        controller = next(e for e in self.model['elements'] if e['name'] == 'front_left_ik')
        controller['ik_source'] = next(g['uuid'] for g in self.model['groups'] if g['name'] == 'body_motion')
        with self.assertRaisesRegex(ValueError, 'deux segments'):
            bake_model(self.model)


if __name__ == '__main__':
    unittest.main()
