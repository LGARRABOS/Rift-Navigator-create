"""Petit outil pour écrire des modèles d'entité Blockbench (format « Modded Entity », UV en boîte)
avec leur texture pixel-art, et pour en faire des rendus de contrôle.

Repère Blockbench : unités en pixels (16 = 1 bloc), Y vers le haut, pieds de l'entité en (0, 0, 0),
avant de la créature vers le nord (-Z). Rotations des os en degrés (X, Y, Z), ordre de Blockbench.
"""
import base64, io, json, math, random, uuid
import numpy as np
from PIL import Image, ImageDraw, ImageFilter


def uid():
    return str(uuid.uuid4())


def clamp(c):
    return tuple(int(max(0, min(255, v))) for v in c)


def mix(a, b, t):
    return tuple(a[i] * (1 - t) + b[i] * t for i in range(3))


def scale(c, f):
    return tuple(v * f for v in c)


class Bone:
    def __init__(self, model, name, pivot, rot, parent):
        self.model, self.name, self.pivot, self.rot, self.parent = model, name, list(pivot), list(rot), parent
        self.children = []  # bones et cubes, dans l'ordre
        self.uuid = uid()
        if parent:
            parent.children.append(self)

    def cube(self, frm, size, color, **kw):
        return self.model.cube(self, frm, size, color, **kw)

    def bone(self, name, pivot, rot=(0, 0, 0)):
        return self.model.bone(name, pivot, rot, self)


class Cube:
    def __init__(self, bone, frm, size, color, name=None, glow=False, var=0.07, speck=None, grad=None,
                 paint=None, inflate=0.0, alpha=255, edge=None, faces=None, top=None, seed=None, skin=None):
        self.bone, self.frm, self.size = bone, list(frm), [int(round(s)) for s in size]
        self.color, self.glow, self.var, self.speck, self.grad = color, glow, var, speck, grad
        self.paint = paint or {}
        self.inflate, self.alpha, self.edge, self.top = inflate, alpha, edge, top
        self.faces = faces  # couleurs par face (facultatif)
        self.skin = skin  # fonction (x, y, z, face) -> couleur ou (couleur, lumineux), pour un décor continu d'un cube à l'autre
        self.name = name or bone.name
        self.uuid = uid()
        self.uv = (0, 0)
        import zlib
        self.seed = seed if seed is not None else zlib.crc32(f'{bone.name}|{self.name}|{frm}|{size}'.encode()) / 2**32
        bone.children.append(self)

    @property
    def to(self):
        return [self.frm[i] + self.size[i] for i in range(3)]

    def footprint(self):
        w, h, d = self.size
        return 2 * (w + d), d + h


FACES = ("north", "east", "south", "west", "up", "down")


def face_rects(c):
    """Rectangles UV (u0, v0, w, h) de chaque face en UV boîte (convention Blockbench)."""
    u, v = c.uv
    w, h, d = c.size
    return {
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
    }


class Model:
    def __init__(self, name, texture_size=None):
        self.name = name
        self.bones = []
        self.cubes = []
        self.refs = []  # cubes de repère (joueur pour l'échelle), pas exportés
        self.tex_size = texture_size
        self.root = None

    def bone(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), parent=None):
        b = Bone(self, name, pivot, rot, parent)
        self.bones.append(b)
        return b

    def cube(self, bone, frm, size, color, **kw):
        c = Cube(bone, frm, size, color, **kw)
        self.cubes.append(c)
        return c

    def scale(self, k):
        """Agrandit tout le modèle d'un facteur entier k (géométrie, pivots, décors peints) : même densité de texels."""
        for b in self.bones:
            b.pivot = [v * k for v in b.pivot]
        for c in self.cubes:
            c.frm = [v * k for v in c.frm]
            c.size = [s * k for s in c.size]
            c.paint = {f: [(d[0] * k, d[1] * k, d[2] * k, d[3] * k) + tuple(d[4:]) for d in ds] for f, ds in c.paint.items()}
        return self

    # ------------------------------------------------------------------ texture
    def pack(self):
        items = sorted(self.cubes, key=lambda c: (-c.footprint()[1], -c.footprint()[0]))
        widest = max(c.footprint()[0] for c in items)
        best = None
        for W in (16, 32, 64, 128, 256, 512):
            if W < widest:
                continue
            x = y = row = 0
            pos = []
            for c in items:
                fw, fh = c.footprint()
                if x + fw > W:
                    x, y, row = 0, y + row, 0
                pos.append((x, y))
                x += fw
                row = max(row, fh)
            H = 16
            while H < y + row:
                H *= 2
            if H > 2 * W:
                continue
            key = (W * H, H > W, abs(W - H))
            if best is None or key < best[0]:
                best = (key, W, H, pos)
        _, W, H, pos = best
        for c, p in zip(items, pos):
            c.uv = p
        self.tw, self.th = W, H

    def paint(self):
        self.pack()
        tex = np.zeros((self.th, self.tw, 4), np.uint8)
        glow = np.zeros((self.th, self.tw, 4), np.uint8)
        for c in self.cubes:
            rng = random.Random(int(c.seed * 1e9))
            rects = face_rects(c)
            for f in FACES:
                u0, v0, fw, fh = rects[f]
                base = (c.faces or {}).get(f, c.color)
                for j in range(fh):
                    for i in range(fw):
                        if c.skin is not None:
                            o, ua, va = FACE_GEOM[f]
                            ends = {"0": c.frm, "1": c.to}
                            p = [ends[o[k][1]][k] + ua[k] * (i + 0.5) + va[k] * (j + 0.5) for k in range(3)]
                            col = c.skin(*p, f)
                            g = False
                            if isinstance(col[0], tuple):
                                col, g = col
                            tex[v0 + j, u0 + i] = clamp(col) + (255,)
                            if g:
                                glow[v0 + j, u0 + i] = clamp(col) + (255,)
                            continue
                        col = base
                        if c.grad is not None and f not in ("up", "down"):
                            t = j / max(1, fh - 1)
                            col = mix(c.grad, base, t)
                        if c.top is not None and f == "up":
                            col = c.top
                        n = 1 + rng.uniform(-c.var, c.var)
                        if c.speck and rng.random() < c.speck[1]:
                            col = c.speck[0]
                        if f == "up":
                            n *= 1.06
                        elif f == "down":
                            n *= 0.82
                        col = scale(col, n)
                        if c.edge is not None and (i in (0, fw - 1) or j in (0, fh - 1)):
                            col = c.edge
                        a = c.alpha
                        g = c.glow
                        tex[v0 + j, u0 + i] = clamp(col) + (a,)
                        if g:
                            glow[v0 + j, u0 + i] = clamp(col) + (255,)
                for spec in c.paint.get(f, []):
                    x, y, w, h, pc = spec[:5]
                    pg = spec[5] if len(spec) > 5 else False
                    if x < 0:
                        x = fw + x
                    for jj in range(y, y + h):
                        for ii in range(x, x + w):
                            if 0 <= ii < fw and 0 <= jj < fh:
                                tex[v0 + jj, u0 + ii] = clamp(pc) + (255,)
                                if pg:
                                    glow[v0 + jj, u0 + ii] = clamp(pc) + (255,)
                                else:
                                    glow[v0 + jj, u0 + ii] = (0, 0, 0, 0)
        self.tex = Image.fromarray(tex, "RGBA")
        self.glow = Image.fromarray(glow, "RGBA")
        self.has_glow = bool(glow[..., 3].any())

    # ------------------------------------------------------------------ export
    def save(self, folder):
        import os
        os.makedirs(f"{folder}/textures", exist_ok=True)
        self.paint()
        self.tex.save(f"{folder}/textures/{self.name}.png")
        if self.has_glow:
            self.glow.save(f"{folder}/textures/{self.name}_glow.png")

        def b64(img):
            buf = io.BytesIO()
            img.save(buf, "PNG")
            return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()

        elements, groups = [], []
        for c in self.cubes:
            rects = face_rects(c)
            faces = {}
            for f in FACES:
                u0, v0, fw, fh = rects[f]
                uvr = [u0, v0, u0 + fw, v0 + fh]
                if f == "down":
                    uvr = [u0, v0 + fh, u0 + fw, v0]
                faces[f] = {"uv": uvr, "texture": 0}
            elements.append({
                "name": c.name, "box_uv": True, "rescale": False, "locked": False, "light_emission": 0,
                "render_order": "default", "allow_mirror_modeling": True,
                "from": c.frm, "to": c.to, "autouv": 0, "color": 0, "inflate": c.inflate,
                "origin": c.bone.pivot, "uv_offset": list(c.uv), "faces": faces, "type": "cube", "uuid": c.uuid,
            })

        def outline(b):
            groups.append({"uuid": b.uuid, "name": b.name, "origin": b.pivot, "rotation": b.rot, "export": True,
                           "visibility": True, "mirror_uv": False, "reset": False, "color": 0, "autouv": 0,
                           "shade": True, "locked": False})
            ch = []
            for x in b.children:
                ch.append(outline(x) if isinstance(x, Bone) else x.uuid)
            return {"uuid": b.uuid, "isOpen": False, "children": ch}

        roots = [outline(b) for b in self.bones if b.parent is None]
        tex = {"uuid": uid(), "name": f"{self.name}.png", "path": "", "relative_path": f"textures/{self.name}.png",
               "folder": "", "namespace": "", "id": "0", "width": self.tw, "height": self.th,
               "uv_width": self.tw, "uv_height": self.th, "particle": False, "use_as_default": False,
               "layers_enabled": False, "render_mode": "default", "render_sides": "auto", "frame_time": 1,
               "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True,
               "internal": True, "saved": True, "source": b64(self.tex)}
        data = {
            "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
            "name": self.name, "model_identifier": self.name, "modded_entity_version": "1.17",
            "modded_entity_flip_y": True, "visible_box": [2, 2, 0],
            "resolution": {"width": self.tw, "height": self.th},
            "elements": elements, "groups": groups, "outliner": roots, "textures": [tex], "animations": [],
        }
        with open(f"{folder}/{self.name}.bbmodel", "w", encoding="utf-8") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=1)

    # ------------------------------------------------------------------ rendu
    def player_ref(self, x, z=0):
        """Silhouette de joueur (32 px de haut) pour l'échelle."""
        g = (150, 146, 160)
        p = Model("_ref")
        b = p.bone("ref")
        b.cube((x - 4, 24, z - 4), (8, 8, 8), g, var=0.03)
        b.cube((x - 4, 12, z - 2), (8, 12, 4), g, var=0.03)
        b.cube((x - 8, 12, z - 2), (4, 12, 4), g, var=0.03)
        b.cube((x + 4, 12, z - 2), (4, 12, 4), g, var=0.03)
        b.cube((x - 4, 0, z - 2), (4, 12, 4), g, var=0.03)
        b.cube((x, 0, z - 2), (4, 12, 4), g, var=0.03)
        p.paint()
        self.refs.append(p)


def rot_matrix(rx, ry, rz):
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(rx), -math.sin(rx)], [0, math.sin(rx), math.cos(rx)]])
    Y = np.array([[math.cos(ry), 0, math.sin(ry)], [0, 1, 0], [-math.sin(ry), 0, math.cos(ry)]])
    Z = np.array([[math.cos(rz), -math.sin(rz), 0], [math.sin(rz), math.cos(rz), 0], [0, 0, 1]])
    return Z @ Y @ X


def world_fn(bone):
    chain = []
    b = bone
    while b:
        chain.append(b)
        b = b.parent

    def f(p):
        p = np.array(p, float)
        for bb in chain:  # du plus proche au plus lointain
            if any(bb.rot):
                pv = np.array(bb.pivot, float)
                p = rot_matrix(*bb.rot) @ (p - pv) + pv
        return p
    return f


FACE_GEOM = {
    # origine (indices de coins min/max par axe), axe u, axe v (unités par texel le long de x, y, z)
    "north": (("x1", "y1", "z0"), (-1, 0, 0), (0, -1, 0)),
    "south": (("x0", "y1", "z1"), (1, 0, 0), (0, -1, 0)),
    "east": (("x1", "y1", "z1"), (0, 0, -1), (0, -1, 0)),
    "west": (("x0", "y1", "z0"), (0, 0, 1), (0, -1, 0)),
    "up": (("x1", "y1", "z1"), (-1, 0, 0), (0, 0, -1)),
    "down": (("x1", "y0", "z0"), (-1, 0, 0), (0, 0, 1)),
}
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0),
           "down": (0, -1, 0)}


def collect_quads(model, cam):
    right, up, fwd = cam
    L = np.array([-0.35, 1.0, -0.55]); L /= np.linalg.norm(L)
    tex = np.asarray(model.tex); glow = np.asarray(model.glow)
    quads = []
    for c in model.cubes:
        wf = world_fn(c.bone)
        inf = c.inflate
        lo = [c.frm[i] - inf for i in range(3)]
        hi = [c.to[i] + inf for i in range(3)]
        cor = {"x0": lo[0], "x1": hi[0], "y0": lo[1], "y1": hi[1], "z0": lo[2], "z1": hi[2]}
        rects = face_rects(c)
        R = np.eye(3)
        b = c.bone
        while b:
            if any(b.rot):
                R = rot_matrix(*b.rot) @ R
            b = b.parent
        for f in FACES:
            u0, v0, fw, fh = rects[f]
            if fw == 0 or fh == 0:
                continue
            n = R @ np.array(NORMALS[f], float)
            flat = (c.size[0] == 0 and f in ("east", "west")) or (c.size[1] == 0 and f in ("up", "down")) or (
                c.size[2] == 0 and f in ("north", "south"))
            if not flat and np.dot(n, fwd) > 0.02:
                continue
            o, ua, va = FACE_GEOM[f]
            P0 = np.array([cor[o[0]], cor[o[1]], cor[o[2]]], float)
            span_u = abs(np.dot(ua, [hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]]))
            span_v = abs(np.dot(va, [hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]]))
            U = np.array(ua, float) * span_u / fw
            V = np.array(va, float) * span_v / fh
            light = 0.62 + 0.38 * max(0.0, float(np.dot(n if np.dot(n, fwd) <= 0 else -n, L)))
            for j in range(fh):
                for i in range(fw):
                    px = tex[v0 + j, u0 + i]
                    if px[3] < 8:
                        continue
                    g = glow[v0 + j, u0 + i][3] > 0
                    pts = [P0 + U * i + V * j, P0 + U * (i + 1) + V * j, P0 + U * (i + 1) + V * (j + 1),
                           P0 + U * i + V * (j + 1)]
                    pts = [wf(p) for p in pts]
                    quads.append((pts, px, g, light))
    return quads


def camera(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    fwd = np.array([math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)])
    right = np.cross(fwd, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    return right, up, fwd


def render(model, yaw=35, pitch=28, S=8, refs=True):
    """yaw 0 = on regarde la créature de face (caméra au nord, regard vers +Z)."""
    cam = camera(yaw, pitch)
    right, up, fwd = cam
    quads = collect_quads(model, cam)
    for r in (model.refs if refs else []):
        quads += collect_quads(r, cam)
    proj = []
    allp = []
    for pts, px, g, light in quads:
        sp = [(float(np.dot(p, right)), float(-np.dot(p, up))) for p in pts]
        d = float(np.mean([np.dot(p, fwd) for p in pts]))
        proj.append((d, sp, px, g, light))
        allp += sp
    xs = [p[0] for p in allp]; ys = [p[1] for p in allp]
    minx, maxx, miny, maxy = min(xs), max(xs), min(ys), max(ys)
    pad = 40
    W = int((maxx - minx) * S) + 2 * pad
    H = int((maxy - miny) * S) + 2 * pad
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gl = Image.new("RGBA", (W // 4 + 1, H // 4 + 1), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA"); gd = ImageDraw.Draw(gl, "RGBA")
    proj.sort(key=lambda q: -q[0])
    for depth, sp, px, g, light in proj:
        pts = [((x - minx) * S + pad, (y - miny) * S + pad) for x, y in sp]
        f = 1.0 if g else light
        col = clamp(scale(px[:3], f * (1.12 if g else 1.0))) + (int(px[3]),)
        d.polygon(pts, fill=col, outline=col if px[3] == 255 else None)
        if g:
            cx = sum(p[0] for p in pts) / 4 / 4; cy = sum(p[1] for p in pts) / 4 / 4
            r = max(1.5, S * 0.55 / 4)
            gd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=tuple(int(v) for v in px[:3]) + (70,))
    gl = gl.filter(ImageFilter.GaussianBlur(max(2, S * 0.8 / 4 * 3))).resize((W, H), Image.BILINEAR)
    out = Image.alpha_composite(gl, img)
    out = Image.alpha_composite(out, gl.point(lambda v: v * 6 // 10))
    return out


def sheet(model, title, subtitle, out_path, S=8, views=((35, 26), (-145, 26), (90, 4))):
    from PIL import ImageFont
    try:
        F1 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 30)
        F2 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 17)
    except Exception:
        F1 = F2 = ImageFont.load_default()
    imgs = [render(model, y, p, S, refs=(k == 0)) for k, (y, p) in enumerate(views)]
    texs = model.tex.resize((model.tw * max(1, 256 // model.tw), model.th * max(1, 256 // model.tw)), Image.NEAREST)
    gap = 30
    W = sum(i.width for i in imgs) + texs.width + gap * (len(imgs) + 2)
    H = max(max(i.height for i in imgs), texs.height + 40) + 130
    W = max(W, 900)
    bg = Image.new("RGBA", (W, H), (22, 14, 40, 255))
    dr = ImageDraw.Draw(bg)
    for yy in range(H):
        t = yy / H
        dr.line([(0, yy), (W, yy)], fill=(int(18 + 30 * t), int(12 + 8 * t), int(36 + 30 * t), 255))
    dr.text((30, 22), title, font=F1, fill=(255, 255, 255))
    dr.text((30, 62), subtitle, font=F2, fill=(200, 190, 225))
    x = gap
    top = 110
    for im in imgs:
        bg.alpha_composite(im, (x, top + (H - 130 - im.height) // 2))
        x += im.width + gap
    checker = Image.new("RGBA", texs.size, (40, 30, 60, 255))
    cd = ImageDraw.Draw(checker)
    for yy in range(0, texs.height, 16):
        for xx in range(0, texs.width, 16):
            if (xx // 16 + yy // 16) % 2:
                cd.rectangle((xx, yy, xx + 15, yy + 15), fill=(52, 42, 74, 255))
    checker.alpha_composite(texs)
    bg.alpha_composite(checker, (x, top + 24))
    dr.text((x, top), f"texture {model.tw} x {model.th}", font=F2, fill=(200, 190, 225))
    bg.convert("RGB").save(out_path)
    return bg
