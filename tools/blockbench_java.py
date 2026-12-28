import math

def f(v):
    return f'{round(float(v), 4) + 0.0}F'


def camel(s):
    h, *t = s.split('_')
    return h + ''.join(w.capitalize() for w in t)


def num(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return 0.0


def mesh(m):
    groups = {g['uuid']: g for g in m.get('groups', [])}
    elements = {e['uuid']: e for e in m['elements']}
    out, seen, count = [], set(), [0]
    top = [0.0]

    def box(e, p):
        w = [round(e['to'][i] - e['from'][i], 4) for i in range(3)]
        top[0] = max(top[0], e['to'][1])
        u, v = e.get('uv_offset', [0, 0])
        grow = f", new CubeDeformation({f(e['inflate'])})" if e.get('inflate') else ''
        mirror = '.mirror()' if e.get('mirror_uv') else ''
        back = '.mirror(false)' if e.get('mirror_uv') else ''
        return (f"\n                .texOffs({int(u)}, {int(v)}){mirror}.addBox({f(p[0] - e['to'][0])}, {f(p[1] - e['to'][1])}, "
                f"{f(e['from'][2] - p[2])}, {f(w[0])}, {f(w[1])}, {f(w[2])}{grow}){back}")

    def emit(name, pivot, rot, children, parent, origin):
        # le rocher a plusieurs racines du meme nom ; les os animes, eux, ont tous le leur
        while name in seen:
            name += '_'
        seen.add(name)
        count[0] += 1
        var = f'p{count[0]}'
        off = (-pivot[0], 24 - pivot[1], pivot[2]) if origin is None else (origin[0] - pivot[0], origin[1] - pivot[1], pivot[2] - origin[2])
        cubes, subs = 'CubeListBuilder.create()', []
        for c in children:
            if isinstance(c, str):
                e = elements.get(c)
                if e is None or e.get('type', 'cube') != 'cube' or e.get('export') is False:
                    continue
                if any(e.get('rotation') or [0]):
                    subs.append((f'cube_{len(subs)}_{name}', e['origin'], e['rotation'], [dict(e, rotation=[0, 0, 0])]))
                else:
                    cubes += box(e, pivot)
            elif 'from' in c:
                cubes += box(c, pivot)
            else:
                g = groups.get(c['uuid'], c)
                subs.append((g['name'], g['origin'], g.get('rotation') or [0, 0, 0], c['children']))
        r = [f(math.radians(-rot[0])), f(math.radians(-rot[1])), f(math.radians(rot[2]))]
        out.append(f'        PartDefinition {var} = {parent}.addOrReplaceChild("{name}", {cubes}, '
                   f'PartPose.offsetAndRotation({f(off[0])}, {f(off[1])}, {f(off[2])}, {", ".join(r)}));')
        for s in subs:
            emit(*s, var, pivot)

    for n in m['outliner']:
        if isinstance(n, str):
            continue
        g = groups.get(n['uuid'], n)
        emit(g['name'], g['origin'], g.get('rotation') or [0, 0, 0], n['children'], 'root', None)
    return out, seen, top[0]


def animations(m, bones, overrides=None, *, convert_axes=False, helper_prefix='animation'):
    overrides = overrides or {}
    available = {a['name'].split('.')[-1]: a for a in m.get('animations', [])}
    for action, source in overrides.items():
        if action not in available or source not in available:
            raise ValueError(f'Animation absente : {action} -> {source}')
    out, helpers = [], []
    for a in m.get('animations', []):
        name = a['name'].split('.')[-1]
        if name in overrides:
            a = available[overrides[name]]
        elif name in overrides.values():
            continue
        code = f'        map.put("{name}", AnimationDefinition.Builder.withLength({f(a["length"])})' + ('.looping()' if a.get('loop') == 'loop' else '')
        for an in a.get('animators', {}).values():
            if an.get('name') not in bones:
                continue
            for channel, target, vec in (('rotation', 'ROTATION', 'degreeVec'), ('position', 'POSITION', 'posVec'), ('scale', 'SCALE', 'scaleVec')):
                keys = sorted((k for k in an.get('keyframes', []) if k['channel'] == channel), key=lambda k: k['time'])
                if not keys:
                    continue
                rows = []
                for k in keys:
                    d = k['data_points'][0]
                    x, y, z = (num(d.get(c)) for c in 'xyz')
                    if convert_axes:
                        if channel == 'rotation':
                            x, y = -x, -y
                        elif channel == 'position':
                            # posVec inverse deja Y dans Minecraft ; pas X.
                            x = -x
                    v = ', '.join(f(c) for c in (x, y, z))
                    smooth = 'CATMULLROM' if k.get('interpolation') in ('catmullrom', 'bezier') else 'LINEAR'
                    rows.append(f'\n                new Keyframe({f(k["time"])}, KeyframeAnimations.{vec}({v}), AnimationChannel.Interpolations.{smooth})')
                expression = f'new AnimationChannel(AnimationChannel.Targets.{target},{",".join(rows)})'
                # Dense IK clips can exceed Java's 64 KiB method limit even
                # with one method per clip. Keep dense channels in helpers.
                if len(rows) > 96:
                    helper = f'{helper_prefix}Channel{len(helpers)}'
                    helpers.append(f'    private static AnimationChannel {helper}() {{\n        return {expression};\n    }}')
                    expression = helper+'()'
                code += f'\n            .addAnimation("{an["name"]}", {expression})'
        out.append(code + '.build());')
    return out, helpers


