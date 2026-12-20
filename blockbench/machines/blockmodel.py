"""Petit outil de modèles de blocs Minecraft (format java_block) : éléments, textures 16 x 16 générées,
export JSON Minecraft, export .bbmodel (textures intégrées) et rendus isométriques.

Utilisé par machines.py. Coordonnées en pixels (16 = 1 bloc), avant du bloc au nord (z = 0).
"""
import base64, io, json, math, os, uuid
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

NS = 'therift'
FACES = ('north', 'east', 'south', 'west', 'up', 'down')
NORMALS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0),
           'up': (0, 1, 0), 'down': (0, -1, 0)}


def auto_uv(face, f, t):
    """UV par défaut de Minecraft / Blockbench pour une face (projection des coordonnées)."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    if face == 'north':
        uv = [16 - x1, 16 - y1, 16 - x0, 16 - y0]
    elif face == 'south':
        uv = [x0, 16 - y1, x1, 16 - y0]
    elif face == 'east':
        uv = [16 - z1, 16 - y1, 16 - z0, 16 - y0]
    elif face == 'west':
        uv = [z0, 16 - y1, z1, 16 - y0]
    elif face == 'up':
        uv = [x0, z0, x1, z1]
    else:
        uv = [x0, 16 - z1, x1, 16 - z0]
    # ramène dans 0..16 (éléments qui dépassent du bloc)
    for a, b in ((0, 2), (1, 3)):
        lo, hi = uv[a], uv[b]
        span = min(hi - lo, 16)
        if lo < 0:
            lo, hi = 0, span
        if hi > 16:
            lo, hi = 16 - span, 16
        uv[a], uv[b] = lo, hi
    return [round(v, 4) for v in uv]


class Element:
    def __init__(self, name, f, t, tex, faces=None, uv=None, rot=None, glow=False, shade=True):
        self.name, self.f, self.t = name, list(f), list(t)
        self.rot = rot  # (axe, angle, origine)
        self.glow, self.shade = glow, shade
        self.faces = {}
        for face in FACES:
            key = tex
            if isinstance(faces, dict):
                if face not in faces:
                    continue
                key = faces[face]
                if key is None:
                    continue
            elif faces is not None and face not in faces:
                continue
            u = (uv or {}).get(face) if isinstance(uv, dict) else None
            self.faces[face] = (key, u or auto_uv(face, self.f, self.t))


class Model:
    def __init__(self, name, textures):
        self.name = name
        self.textures = textures  # dict clé -> Image 16 x 16 (partagé)
        self.elements = []
        self.particle = None
        self.render_type = 'minecraft:cutout'
        self.display = None

    def box(self, f, t, tex, name=None, **kw):
        e = Element(name or 'e%d' % len(self.elements), f, t, tex, **kw)
        self.elements.append(e)
        if self.particle is None:
            self.particle = tex
        return e

    def glow(self, f, t, tex, name=None, **kw):
        return self.box(f, t, tex, name, glow=True, shade=False, **kw)

    def used(self):
        keys = []
        for e in self.elements:
            for k, _ in e.faces.values():
                if k not in keys:
                    keys.append(k)
        return keys

    # ---------- export Minecraft
    def to_json(self, tex_prefix='block/machine/'):
        keys = self.used()
        out = {'parent': 'block/block', 'render_type': self.render_type,
               'textures': {'particle': '%s:%s%s' % (NS, tex_prefix, self.particle)}, 'elements': []}
        if self.display:
            out['display'] = self.display
        for k in keys:
            out['textures'][k] = '%s:%s%s' % (NS, tex_prefix, k)
        for e in self.elements:
            el = {'name': e.name, 'from': e.f, 'to': e.t}
            if e.rot:
                ax, ang, org = e.rot
                el['rotation'] = {'angle': ang, 'axis': ax, 'origin': list(org)}
            if not e.shade:
                el['shade'] = False
            if e.glow:
                el['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
            el['faces'] = {face: {'uv': uv, 'texture': '#' + k} for face, (k, uv) in e.faces.items()}
            out['elements'].append(el)
        return out

    def to_bbmodel(self):
        keys = self.used()
        texs = []
        for i, k in enumerate(keys):
            buf = io.BytesIO(); self.textures[k].save(buf, 'PNG')
            texs.append({'name': k + '.png', 'id': str(i), 'folder': 'block/machine', 'namespace': NS,
                         'width': 16, 'height': 16, 'uv_width': 16, 'uv_height': 16, 'particle': k == self.particle,
                         'render_mode': 'default', 'visible': True, 'saved': True, 'uuid': str(uuid.uuid4()),
                         'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()})
        els = []
        for e in self.elements:
            rot = [0, 0, 0]; org = [(a + b) / 2 for a, b in zip(e.f, e.t)]
            if e.rot:
                ax, ang, o = e.rot
                rot['xyz'.index(ax)] = ang; org = list(o)
            els.append({'name': e.name, 'uuid': str(uuid.uuid4()), 'type': 'cube', 'box_uv': False,
                        'from': e.f, 'to': e.t, 'origin': org, 'rotation': rot, 'shade': e.shade,
                        'light_emission': 15 if e.glow else 0, 'color': 0, 'export': True,
                        'faces': {face: {'uv': uv, 'texture': keys.index(k)} for face, (k, uv) in e.faces.items()}})
        return {'meta': {'format_version': '4.10', 'model_format': 'java_block', 'box_uv': False},
                'name': self.name, 'parent': 'block/block', 'ambientocclusion': True, 'front_gui_light': False,
                'resolution': {'width': 16, 'height': 16}, 'elements': els,
                'outliner': [x['uuid'] for x in els], 'textures': texs}


# ---------- rendu
def rot_point(p, rot):
    if not rot:
        return p
    ax, ang, o = rot
    a = math.radians(ang)
    c, s = math.cos(a), math.sin(a)
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    if ax == 'x':
        y, z = y * c - z * s, y * s + z * c
    elif ax == 'y':
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


def face_frame(face, f, t):
    """Coin d'origine de la face (coin haut-gauche de l'UV) et vecteurs le long de u et de v."""
    x0, y0, z0 = f; x1, y1, z1 = t
    if face == 'north':
        return (x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)
    if face == 'south':
        return (x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)
    if face == 'east':
        return (x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)
    if face == 'west':
        return (x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)
    if face == 'up':
        return (x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)
    return (x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1)


def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    fwd = np.array([math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)])
    right = np.cross(fwd, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    return right, up, fwd


def render(models, yaw=45, pitch=30, S=14, offsets=None):
    """yaw 45 : vue de trois quarts depuis le nord-ouest (on voit le nord et l'ouest)."""
    right, up, fwd = camera(yaw, pitch)
    L = np.array([-0.4, 1.0, -0.7]); L /= np.linalg.norm(L)
    quads = []
    for mi, m in enumerate(models):
        off = np.array((offsets or {}).get(mi, (0, 0, 0)), float)
        arrs = {k: np.asarray(v.convert('RGBA')) for k, v in m.textures.items()}
        for e in m.elements:
            for face, (k, uv) in e.faces.items():
                n = np.array(rot_point(NORMALS[face], (e.rot[0], e.rot[1], (0, 0, 0)) if e.rot else None), float)
                flat = any(e.f[i] == e.t[i] for i in range(3))
                if not flat and np.dot(n, fwd) > 0.02:
                    continue
                O, U, V = face_frame(face, e.f, e.t)
                O, U, V = np.array(O, float), np.array(U, float), np.array(V, float)
                u0, v0, u1, v1 = uv
                nu = max(1, int(round(abs(u1 - u0)))); nv = max(1, int(round(abs(v1 - v0))))
                tex = arrs[k]
                light = 1.0 if not e.shade else 0.6 + 0.4 * max(0.0, float(np.dot(n if np.dot(n, fwd) <= 0 else -n, L)))
                for j in range(nv):
                    for i in range(nu):
                        tu = int(min(15, max(0, math.floor(u0 + (u1 - u0) * (i + 0.5) / nu))))
                        tv = int(min(15, max(0, math.floor(v0 + (v1 - v0) * (j + 0.5) / nv))))
                        px = tex[tv, tu]
                        if px[3] < 16:
                            continue
                        pts = [O + U * (i / nu) + V * (j / nv), O + U * ((i + 1) / nu) + V * (j / nv),
                               O + U * ((i + 1) / nu) + V * ((j + 1) / nv), O + U * (i / nu) + V * ((j + 1) / nv)]
                        pts = [np.array(rot_point(p, e.rot)) + off for p in pts]
                        quads.append((pts, px, e.glow, light))
    proj, allp = [], []
    for pts, px, g, light in quads:
        sp = [(float(np.dot(p, right)), float(-np.dot(p, up))) for p in pts]
        d = float(np.mean([np.dot(p, fwd) for p in pts]))
        proj.append((d, sp, px, g, light)); allp += sp
    if not allp:
        return Image.new('RGBA', (10, 10))
    xs = [p[0] for p in allp]; ys = [p[1] for p in allp]
    minx, miny = min(xs), min(ys)
    pad = 30
    W = int((max(xs) - minx) * S) + 2 * pad; H = int((max(ys) - miny) * S) + 2 * pad
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    gl = Image.new('RGBA', (W // 4 + 1, H // 4 + 1), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, 'RGBA'); gd = ImageDraw.Draw(gl, 'RGBA')
    proj.sort(key=lambda q: -q[0])
    for depth, sp, px, g, light in proj:
        pts = [((x - minx) * S + pad, (y - miny) * S + pad) for x, y in sp]
        col = tuple(int(max(0, min(255, c * light))) for c in px[:3]) + (int(px[3]),)
        d.polygon(pts, fill=col, outline=col if px[3] == 255 else None)
        if g:
            cx = sum(p[0] for p in pts) / 16; cy = sum(p[1] for p in pts) / 16
            r = max(1.5, S * 0.18)
            gd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=tuple(int(v) for v in px[:3]) + (60,))
    gl = gl.filter(ImageFilter.GaussianBlur(max(2, S * 0.4))).resize((W, H), Image.BILINEAR)
    out = Image.alpha_composite(gl, img)
    return Image.alpha_composite(out, gl.point(lambda v: v * 5 // 10))


def font(size, bold=False):
    try:
        return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf' % ('-Bold' if bold else ''), size)
    except Exception:
        return ImageFont.load_default()


def board(title, subtitle, cards, path, cols=3, cw=600, ch=560):
    """Planche : cartes (titre, sous-titre, image)."""
    rows = (len(cards) + cols - 1) // cols
    W, H = cols * (cw + 20) + 20, rows * (ch + 20) + 120
    bg = Image.new('RGBA', (W, H), (20, 14, 38, 255))
    dr = ImageDraw.Draw(bg)
    for yy in range(H):
        t = yy / H
        dr.line([(0, yy), (W, yy)], fill=(int(18 + 40 * t), int(12 + 8 * t), int(36 + 40 * t), 255))
    dr.text((40, 28), title, font=font(30, True), fill=(255, 255, 255))
    dr.text((40, 72), subtitle, font=font(17), fill=(200, 190, 225))
    for i, (t, s, im) in enumerate(cards):
        x = 20 + (i % cols) * (cw + 20); y = 110 + (i // cols) * (ch + 20)
        dr.rounded_rectangle((x, y, x + cw, y + ch), 16, fill=(32, 20, 58, 255), outline=(150, 100, 230, 255), width=2)
        k = min((cw - 40) / im.width, (ch - 120) / im.height, 1.6)
        im2 = im.resize((max(1, int(im.width * k)), max(1, int(im.height * k))), Image.LANCZOS)
        bg.alpha_composite(im2, (x + (cw - im2.width) // 2, y + 20 + (ch - 120 - im2.height) // 2))
        dr.text((x + 24, y + ch - 86), t, font=font(23, True), fill=(255, 255, 255))
        dr.text((x + 24, y + ch - 50), s, font=font(15), fill=(205, 195, 230))
    bg.convert('RGB').save(path)


def save(model, out_dir):
    os.makedirs(os.path.join(out_dir, 'models'), exist_ok=True)
    os.makedirs(os.path.join(out_dir, 'bbmodel'), exist_ok=True)
    with open(os.path.join(out_dir, 'models', model.name + '.json'), 'w') as f:
        json.dump(model.to_json(), f, indent=1)
    with open(os.path.join(out_dir, 'bbmodel', model.name + '.bbmodel'), 'w') as f:
        json.dump(model.to_bbmodel(), f)
