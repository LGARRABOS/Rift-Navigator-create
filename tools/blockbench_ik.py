"""Bake the prowler's two-segment Blockbench IK chains into ordinary bone keys.

Works on an export copy: the editable controllers remain in the .bbmodel.
NumPy is only imported when an animation actually uses IK.
"""
import copy
import math
import statistics


def gait_distance_per_cycle(model, action='walk'):
    """Infer travelled blocks from the backward motion of feet during stance."""
    walk = next((a for a in model.get('animations', []) if a['name'].split('.')[-1] == action), None)
    if walk is None:
        raise ValueError(f'Prowler : animation {action} absente pour calibrer les appuis.')
    speeds = []
    for controller in model['elements']:
        if controller.get('type') != 'null_object' or not controller.get('ik_target'):
            continue
        track = walk.get('animators', {}).get(controller['uuid'], {})
        keys = sorted((k for k in track.get('keyframes', []) if k['channel'] == 'position'), key=lambda k: k['time'])
        for left, right in zip(keys, keys[1:]):
            a, b = left['data_points'][0], right['data_points'][0]
            dt = right['time']-left['time']
            if dt > 0 and abs(float(a.get('y', 0))) < 1e-4 and abs(float(b.get('y', 0))) < 1e-4:
                backward = float(b.get('z', 0))-float(a.get('z', 0))
                if backward > 1e-5:
                    speeds.append(backward/dt)
    if not speeds:
        raise ValueError(f'Prowler {action} : impossible de mesurer les appuis ; conserver des cles de pied au sol (Y = 0).')
    return statistics.median(speeds)*walk['length']/16


def walk_distance_per_cycle(model):
    return gait_distance_per_cycle(model, 'walk')


def gait_speed_for_preview(model, action='walk'):
    """Target blocks/s and mob attribute for flat, ordinary-friction ground.

    MoveControl supplies speed both as acceleration and forward input. Input is
    damped by .98; ordinary ground retains .6*.91 of horizontal velocity/tick.
    """
    walk = next(a for a in model['animations'] if a['name'].split('.')[-1] == action)
    blocks_per_second = gait_distance_per_cycle(model, action)/walk['length']
    attribute = math.sqrt(blocks_per_second/20*(1-.6*.91)/.98)
    return blocks_per_second, attribute


def walk_speed_for_preview(model):
    return gait_speed_for_preview(model, 'walk')


def attack_timing(model):
    attack = next(a for a in model['animations'] if a['name'].split('.')[-1] == 'attack')
    markers = [m for m in attack.get('markers', []) if str(m.get('name', '')).strip().lower() == 'impact']
    if len(markers) != 1:
        raise ValueError('Prowler attack : ajouter un unique marqueur de timeline nomme impact.')
    impact = float(markers[0]['time'])
    duration = float(attack['length'])
    if not 0 < impact < duration:
        raise ValueError('Prowler attack : le marqueur impact doit etre entre le debut et la fin du clip.')
    total_ticks = max(2, math.ceil(duration*20-1e-6))
    hit_ticks = min(total_ticks-1, max(1, math.floor(impact*20+.5)))
    return hit_ticks, total_ticks


def bake_model(model, rate=30):
    controllers = [e for e in model['elements'] if e.get('type') == 'null_object' and e.get('ik_target')]
    active = [a for a in model.get('animations', []) if any(
        a.get('animators', {}).get(c['uuid'], {}).get('keyframes') for c in controllers)]
    if not active:
        return model
    import numpy as np

    result = copy.deepcopy(model)
    modern = int(model['meta']['format_version'].split('.')[0]) >= 5
    groups = {g['uuid']: g for g in model.get('groups', [])}
    elements = {e['uuid']: e for e in model['elements']}
    nodes, parents = {}, {}

    def visit(children, parent=None):
        for item in children:
            if isinstance(item, dict):
                g = groups.get(item['uuid'], item)
                nodes[g['uuid']] = g
                parents[g['uuid']] = parent
                visit(item.get('children', []), g['uuid'])
            elif item in elements and elements[item].get('type') == 'null_object':
                nodes[item] = elements[item]
                parents[item] = parent
    visit(model['outliner'])

    def origin(node):
        return np.array(node.get('origin', node.get('position', [0, 0, 0])), dtype=float)

    def unit(v):
        n = np.linalg.norm(v)
        return v / n if n > 1e-12 else np.zeros(3)

    def rotation(degrees):
        x, y, z = np.radians(degrees)
        cx, cy, cz, sx, sy, sz = math.cos(x), math.cos(y), math.cos(z), math.sin(x), math.sin(y), math.sin(z)
        return np.array([[cz*cy, cz*sy*sx-sz*cx, cz*sy*cx+sz*sx],
                         [sz*cy, sz*sy*sx+cz*cx, sz*sy*cx-cz*sx], [-sy, cy*sx, cy*cx]])

    def euler(r):
        y = math.asin(float(np.clip(-r[2, 0], -1, 1)))
        if abs(r[2, 0]) < .9999999:
            x, z = math.atan2(r[2, 1], r[2, 2]), math.atan2(r[1, 0], r[0, 0])
        else:
            x, z = 0, math.atan2(-r[0, 1], r[1, 1])
        return np.degrees([x, y, z])

    def align(a, b):
        a, b = unit(a), unit(b)
        dot = float(np.clip(np.dot(a, b), -1, 1))
        if dot < -.999999:
            axis = unit(np.cross(a, [1, 0, 0] if abs(a[0]) < .9 else [0, 1, 0]))
            return 2 * np.outer(axis, axis) - np.eye(3)
        cross = np.cross(a, b)
        skew = np.array([[0, -cross[2], cross[1]], [cross[2], 0, -cross[0]], [-cross[1], cross[0], 0]])
        return np.eye(3) + skew + skew @ skew / (1 + dot)

    def solve(points, goal, pole):
        """Blockbench's FABRIK steps (including pole seeding and tolerance)."""
        points = [p.copy() for p in points]
        start = points[0].copy()
        lengths = [np.linalg.norm(points[i+1]-points[i]) for i in range(len(points)-1)]
        total, distance = sum(lengths), np.linalg.norm(goal-start)
        if distance > total:
            for i, length in enumerate(lengths):
                fraction = length / np.linalg.norm(goal-points[i])
                points[i+1] = points[i]*(1-fraction)+goal*fraction
        else:
            axis = unit(goal-start)
            if pole is not None and np.linalg.norm(axis) >= .5:
                deviation = max(np.linalg.norm(p-start-axis*np.dot(p-start, axis)) for p in points[1:-1])
                bend = pole-start-axis*np.dot(pole-start, axis)
                if deviation <= total*.05 and np.dot(bend, bend) >= 1e-8:
                    for i in range(1, len(points)-1):
                        points[i] += unit(bend)*min(lengths[i-1], lengths[i])*.25
            for _ in range(100):
                if np.linalg.norm(goal-points[-1]) <= .001: break
                points[-1] = goal.copy()
                for i in range(len(points)-2, -1, -1):
                    delta = points[i]-points[i+1]
                    points[i] = points[i+1]+delta*lengths[i]/max(np.linalg.norm(delta), 1e-4)
                points[0] = start.copy()
                for i, length in enumerate(lengths):
                    delta = points[i+1]-points[i]
                    points[i+1] = points[i]+delta*length/max(np.linalg.norm(delta), 1e-4)
        if pole is not None and distance < total:
            axis = unit(points[-1]-points[0])
            if np.dot(axis, axis) >= 1e-6:
                middle = points[(len(points)-1)//2]-points[0]
                current = unit(middle-axis*np.dot(middle, axis))
                desired = pole-points[0]
                desired = unit(desired-axis*np.dot(desired, axis))
                if np.dot(current, current) > 1e-4 and np.dot(desired, desired) > 1e-4:
                    turn = align(current, desired)
                    for i in range(1, len(points)-1):
                        points[i] = points[0]+turn @ (points[i]-points[0])
        return points

    def vector(key, channel):
        try:
            v = np.array([float(key['data_points'][0].get(axis, 1 if channel == 'scale' else 0)) for axis in 'xyz'])
        except (ValueError, TypeError) as exc:
            raise ValueError('IK : les cles doivent etre numeriques (pas de formule Molang).') from exc
        if not np.all(np.isfinite(v)):
            raise ValueError('IK : cle non finie.')
        if not modern:
            if channel in ('position', 'rotation'): v[0] *= -1
            if channel == 'rotation': v[1] *= -1
        return v

    def interpolate(keys, channel, time):
        keys = sorted((k for k in keys if k['channel'] == channel), key=lambda k: k['time'])
        if not keys:
            return np.ones(3) if channel == 'scale' else np.zeros(3)
        if time <= keys[0]['time']: return vector(keys[0], channel)
        if time >= keys[-1]['time']: return vector(keys[-1], channel)
        j = next(i for i, k in enumerate(keys) if k['time'] >= time)
        left, right = keys[j-1], keys[j]
        u = (time-left['time']) / (right['time']-left['time'])
        p1, p2 = vector(left, channel), vector(right, channel)
        mode = left.get('interpolation', 'linear')
        if mode == 'step': return p1
        if mode == 'bezier' or right.get('interpolation') == 'bezier':
            raise ValueError('IK : utiliser Linear ou Catmull-Rom sur les controles et leurs parents ; Bezier non pris en charge.')
        if mode == 'catmullrom' or right.get('interpolation') == 'catmullrom':
            looping = animation.get('loop') == 'loop' and len(keys) >= 3
            previous = keys[j-2] if j >= 2 else keys[-2] if looping else keys[0]
            following = keys[j+1] if j+1 < len(keys) else keys[1] if looping else keys[-1]
            p0, p3 = vector(previous, channel), vector(following, channel)
            return .5 * ((2*p1) + (-p0+p2)*u + (2*p0-5*p1+4*p2-p3)*u*u + (-p0+3*p1-3*p2+p3)*u*u*u)
        return p1*(1-u)+p2*u

    for animation in result.get('animations', []):
        controls = [c for c in controllers if animation.get('animators', {}).get(c['uuid'], {}).get('keyframes')]
        if not controls:
            continue
        chains = []
        for c in controls:
            target, source = c['ik_target'], c.get('ik_source')
            chain, n = [target], parents.get(target)
            while n is not None:
                chain.insert(0, n)
                if n == source: break
                n = parents.get(n)
            # two segments (leg: knee or elbow) or a single one (fin, antenna: the bone points at the target, like
            # Blockbench)
            if not source or len(chain) not in (2, 3) or chain[0] != source:
                raise ValueError(f'IK {c["name"]} : attendu un ou deux segments et un tip, avec une racine explicite.')
            if any(set(chain[:-1]) & set(other[:-1]) for _, other in chains):
                raise ValueError('IK : les pattes doivent avoir des chaines independantes.')
            chains.append((c, chain))
        source_tracks = copy.deepcopy(animation['animators'])
        length = animation['length']
        # Fast whole-body attacks need finer sampling to keep their supporting feet stable.
        sample_rate = max(rate, 60) if animation['name'].split('.')[-1] in ('attack', 'run') else rate
        times = {round(min(length, i/sample_rate), 8) for i in range(math.ceil(length*sample_rate)+1)}
        times.update(k['time'] for tr in source_tracks.values() for k in tr.get('keyframes', []) if 0 <= k['time'] <= length)
        samples = {}
        for time in sorted(times):
            local = {}
            for uid, node in nodes.items():
                track = source_tracks.get(uid, {})
                if track.get('rotation_global'):
                    raise ValueError('IK : utiliser les rotations locales sur ce rig.')
                keys = track.get('keyframes', [])
                pos = origin(node) - (origin(nodes[parents[uid]]) if parents[uid] else 0)
                pos += interpolate(keys, 'position', time)
                rot = rotation(np.array(node.get('rotation', [0, 0, 0])) + interpolate(keys, 'rotation', time))
                local[uid] = [pos, rot, interpolate(keys, 'scale', time)]

            def world(uid):
                if uid is None: return np.eye(4)
                pos, rot, scale = local[uid]
                matrix = np.eye(4)
                matrix[:3, :3], matrix[:3, 3] = rot @ np.diag(scale), pos
                return world(parents[uid]) @ matrix

            for controller, chain in chains:
                desired_rotation = None
                if controller.get('lock_ik_target_rotation'):
                    desired_rotation = world(chain[-1])[:3, :3].copy()
                    desired_rotation /= np.linalg.norm(desired_rotation, axis=0)
                for uid in chain:
                    # Blockbench resets chain rotations before solving IK.
                    local[uid][1] = rotation(nodes[uid].get('rotation', [0, 0, 0]))
                points = [world(uid)[:3, 3].copy() for uid in chain]
                start = points[0]
                goal = world(controller['uuid'])[:3, 3]
                lengths = [np.linalg.norm(points[i+1]-points[i]) for i in range(len(points)-1)]
                if min(lengths) < 1e-6:
                    raise ValueError('IK : segment de longueur nulle.')
                pole_id = controller.get('ik_pole')
                pole = world(pole_id)[:3, 3]+[.0017, 0, .0017] if pole_id in nodes else None
                solved = solve(points, goal, pole)
                for i, uid in enumerate(chain[:-1]):
                    parent_inverse = np.linalg.inv(world(parents[uid]))
                    current_direction = (parent_inverse @ np.r_[world(chain[i+1])[:3, 3], 1])[:3]-local[uid][0]
                    wanted_direction = (parent_inverse @ np.r_[solved[i+1], 1])[:3]-local[uid][0]
                    local[uid][1] = align(current_direction, wanted_direction) @ local[uid][1]
                    value = euler(local[uid][1])-np.array(nodes[uid].get('rotation', [0, 0, 0]))
                    samples.setdefault(uid, []).append((time, value))
                error = np.linalg.norm(world(chain[-1])[:3, 3]-solved[-1])
                if error > .005:
                    raise ValueError(f'IK {controller["name"]} : erreur {error:.4f}px ; verifier les echelles des parents.')
                if desired_rotation is not None:
                    uid = chain[-1]
                    parent_rotation = world(parents[uid])[:3, :3].copy()
                    parent_rotation /= np.linalg.norm(parent_rotation, axis=0)
                    local[uid][1] = parent_rotation.T @ desired_rotation
                    value = euler(local[uid][1])-np.array(nodes[uid].get('rotation', [0, 0, 0]))
                    samples.setdefault(uid, []).append((time, value))
        for uid, rows in samples.items():
            track = animation['animators'].setdefault(uid, {'name': nodes[uid]['name'], 'type': 'bone', 'keyframes': []})
            track['keyframes'] = [k for k in track.get('keyframes', []) if k['channel'] != 'rotation']
            previous = None
            for time, value in rows:
                if previous is not None:
                    value += 360 * np.round((previous-value)/360)
                previous = value.copy()
                if not modern: value[:2] *= -1
                track['keyframes'].append({'channel': 'rotation', 'time': time, 'interpolation': 'linear',
                                          'data_points': [dict(zip('xyz', (str(round(v, 6)) for v in value)))]})
        print(f'  IK : {animation["name"]}, {len(times)} poses, {len(chains)} pattes')
    return result
