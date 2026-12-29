# Premier jet des breches d'invasion : ecrit breach_reef, breach_forest et breach_crystal.bbmodel (formes, textures, clips). A partir de la, tout se
# retouche dans Blockbench ; relancer ce script efface les retouches. Lancer depuis la racine : python -I blockbench/invasion/outil/breach.py
# Repere : 16 pixels par bloc, le sol a y = 0, la gueule regarde le nord (-z), au milieu en (0, 38, 0) ; le couloir s'enfonce vers +z.
import base64
import io
import json
import math
import random
import uuid
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[1]
W, H, P = 256, 256, 40
MID = 38
CLAWS = 9
# materiau : rampe du plus sombre au plus clair (ombres froides, lumieres chaudes)
KINDS = {
    "reef": dict(hull=["#1d2b33", "#2b4146", "#3d5a55", "#587560", "#7b9366"], claw=["#5a2440", "#8a3753", "#b95464", "#de7f78", "#f3ab93"],
                 tip=["#a8512c", "#d9813a", "#f3b45a", "#ffdf96", "#fffbe6"], deep=["#04161f", "#07303c", "#0c5560", "#1b8f8f", "#5fd9c6"], core=["#1b8f8f", "#5fd9c6", "#b6fff0", "#ffffff"],
                 slab=["#241d33", "#352b47", "#4a3f5e", "#625775", "#7f7590"]),
    "forest": dict(hull=["#262231", "#383342", "#4f4957", "#6d6671", "#918a90"], claw=["#33283a", "#544456", "#7a6672", "#a38f92", "#cbb9b2"],
                   tip=["#5a2a86", "#8a45b8", "#b978e0", "#dfb6fa", "#fbf2ff"], deep=["#0a0614", "#1a0f2e", "#33205a", "#5f3d99", "#a383e0"], core=["#5f3d99", "#a383e0", "#dccbff", "#ffffff"],
                   slab=["#241d33", "#352b47", "#4a3f5e", "#625775", "#7f7590"]),
    "crystal": dict(hull=["#1f1830", "#322548", "#4a3663", "#684e80", "#8d6fa0"], claw=["#7a1f7c", "#ad2fa0", "#dc55bd", "#f58bd6", "#ffc4ec"],
                    tip=["#dc55bd", "#f58bd6", "#ffc4ec", "#ffe9f8", "#ffffff"], deep=["#1a0420", "#3d0a47", "#741a7c", "#bd3cb4", "#ff8be4"], core=["#bd3cb4", "#ff8be4", "#ffd2f6", "#ffffff"],
                    slab=["#241d33", "#352b47", "#4a3f5e", "#625775", "#7f7590"]),
}
# places dans la feuille : materiau et ton (0 eclaire, 1 cote, 2 dessous)
PATCHES = ["hull0", "hull1", "hull2", "claw0", "claw1", "claw2", "tip0", "tip1", "tip2", "slab0", "slab1", "slab2",
           "deep0", "deep1", "deep2", "deep3", "deep4", "core", "rim", "vein"]


def spot(name):
    i = PATCHES.index(name)
    return i % 6 * 42 + 1, i // 6 * 42 + 1


def rgb(c):
    return [int(c[i:i + 2], 16) for i in (1, 3, 5)]


def blobs(rng, scale):
    """Taches douces de quelques pixels, sans grain."""
    n = int(P / scale) + 3
    g = rng.random((n, n))
    y, x = np.mgrid[0:P, 0:P] / scale
    i, j, u, v = y.astype(int), x.astype(int), y % 1, x % 1
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (g[i, j] * (1 - v) + g[i, j + 1] * v) * (1 - u) + (g[i + 1, j] * (1 - v) + g[i + 1, j + 1] * v) * u


def paint(kind, colors):
    rng = np.random.default_rng(7)
    body, glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)

    def put(name, ramp, tone, light=None):
        x, y = spot(name)
        tones = np.array([rgb(c) for c in ramp])
        k = np.clip(np.round(tone), 0, len(ramp) - 1).astype(int)
        body[y:y + P, x:x + P, :3], body[y:y + P, x:x + P, 3] = tones[k], 255
        if light is not None:
            glow[y:y + P, x:x + P, :3], glow[y:y + P, x:x + P, 3] = tones[k], np.clip(light, 0, 1) * 255
    down = np.linspace(0, 1, P)[:, None] * np.ones((1, P))
    across = np.abs(np.linspace(-1, 1, P))[None, :] * np.ones((P, 1))
    for i in range(3):
        base = (3.2, 2.4 - 1.0 * down, 0.8)[i]
        put(f"hull{i}", colors["hull"], base + 1.7 * (blobs(rng, 7) - 0.5) + 0.9 * (blobs(rng, 4) - 0.5))
        put(f"slab{i}", colors["slab"], base + 1.7 * (blobs(rng, 7) - 0.5))
        if kind == "forest":
            # fibres dans le sens de la racine
            stripes = blobs(rng, 5)[0:1, :] * np.ones((P, 1)) + 0.35 * blobs(rng, 9)
            put(f"claw{i}", colors["claw"], base + 0.2 + 3.0 * (stripes - 0.65))
        elif kind == "reef":
            dots = blobs(rng, 5)
            put(f"claw{i}", colors["claw"], base + 0.4 + 1.2 * (blobs(rng, 9) - 0.5) + 1.5 * (dots > 0.74))
        else:
            # facettes : bandes nettes, clair en haut
            put(f"claw{i}", colors["claw"], (3.9, 3.2, 1.6)[i] - 2.0 * down + 1.1 * ((np.arange(P)[None, :] // 5 * 3 % 7 % 3) - 1) * 0.6 + 0.8 * (blobs(rng, 11) - 0.5), 0.35 - 0.2 * down)
        put(f"tip{i}", colors["tip"], (4.4, 4.2, 3.0)[i] - 3.6 * down, 0.9 - 0.5 * down)
    for i in range(5):
        # le couloir : de plus en plus clair vers le fond, en filets qui s'enroulent
        swirl = 0.5 + 0.5 * np.sin((np.arange(P)[None, :] * 0.32 + np.arange(P)[:, None] * 0.55) + 3 * blobs(rng, 10))
        tone = i * 0.72 + 1.5 * swirl
        put(f"deep{i}", colors["deep"], tone, np.clip(0.25 + 0.17 * i + 0.4 * swirl, 0, 1))
    r = np.hypot(*(np.mgrid[0:P, 0:P] - (P - 1) / 2)) / (P / 2)
    angle = np.arctan2(*(np.mgrid[0:P, 0:P] - (P - 1) / 2))
    put("core", colors["core"], 3.6 - 3.4 * r + 0.7 * np.sin(angle * 3 + r * 7), np.ones((P, P)))
    put("rim", colors["core"], 2.6 - 1.6 * across, np.ones((P, P)) * (1 - 0.5 * across))
    put("vein", colors["tip"], 3 - 2 * across, np.ones((P, P)) * 0.9)
    return Image.fromarray(body), Image.fromarray(glow)


def uid(*key):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "breach/" + "/".join(map(str, key))))


class Breach:
    def __init__(self, kind):
        self.kind, self.cubes, self.groups, self.children, self.rng = kind, [], [], {}, random.Random(11)
        self.clips = []

    def bone(self, name, parent, pivot, rotation=(0, 0, 0)):
        one = uid(self.kind, name)
        self.groups.append({"name": name, "uuid": one, "export": True, "locked": False, "scope": 0, "selected": False, "visibility": True, "origin": list(pivot),
                            "rotation": list(rotation), "color": 0, "children": [], "reset": False, "shade": True, "mirror_uv": False, "autouv": 0, "isOpen": True})
        self.children[name] = []
        if parent:
            self.children[parent].append(name)
        return name

    def cube(self, bone, mat, a, b, turn=(0, 0, 0), origin=None, faces=None, whole=False):
        """mat : materiau eclaire selon la face (hull, claw, tip, slab) ou place exacte ; faces : place d'une face ou None ; whole : dessin entier."""
        size = [abs(b[i] - a[i]) for i in range(3)]
        spans = {"north": (0, 1), "east": (2, 1), "south": (0, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
        out = {}
        for side, (i, j) in spans.items():
            name = (faces or {}).get(side, mat)
            if name in ("hull", "claw", "tip", "slab"):
                name += {"up": "0", "down": "2"}.get(side, "1")
            if name is None or size[i] == 0 or size[j] == 0:
                out[side] = {"uv": [0, 0, 0, 0], "texture": None}
                continue
            x, y = spot(name)
            w, h = min(P, size[i]), min(P, size[j])
            if whole or name[:3] in ("tip", "cor", "rim"):
                w, h, u, v = (P if whole or name[:3] == "cor" else w), P, 0, 0
            else:
                u, v = self.rng.randint(0, int(P - w)), self.rng.randint(0, int(P - h))
            out[side] = {"uv": [x + u, y + v, x + u + w, y + v + h], "texture": 0}
        one = uid(self.kind, bone, len(self.cubes))
        self.cubes.append({"name": mat, "box_uv": False, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
                           "from": list(a), "to": list(b), "autouv": 0, "color": 0, "origin": list(origin or [(a[i] + b[i]) / 2 for i in range(3)]), "rotation": list(turn),
                           "faces": out, "type": "cube", "uuid": one})
        self.children[bone].append(one)

    def hoop(self, bone, count, rx, ry, cy, z0, z1, thick, mat, inner=None, jitter=0.0, low=None, start=0.5):
        """Anneau de blocs autour de (0, cy) ; inner : place des faces qui regardent le milieu."""
        for i in range(count):
            t = (i + start) / count * math.tau
            r = 1 + jitter * (self.rng.random() - 0.5)
            x, y = math.cos(t) * rx * r, cy + math.sin(t) * ry * r
            if low is not None and y < low:
                continue
            # la normale de l'ellipse, pour poser chaque bloc a plat sur son bord
            turn = math.degrees(math.atan2(math.sin(t) * rx, math.cos(t) * ry)) - 90
            half = math.hypot(math.sin(t) * rx, math.cos(t) * ry) * math.tau / count / 2 * 1.16 + 0.6
            d = jitter * 6 * self.rng.random()
            self.cube(bone, mat, [x - half, y, z0 - d], [x + half, y + thick, z1], (0, 0, round(turn, 2)), [x, y, (z0 + z1) / 2],
                      {"down": inner, "north": inner} if inner else None)

    # --- clips : {temps: valeur} par os et canal --------------------------------------------------------------------------

    def clip(self, name, length, loop, moves, linear=()):
        ids = {g["name"]: g["uuid"] for g in self.groups}
        animators = {}
        for bone, channels in moves.items():
            keys = []
            for channel, points in channels.items():
                for time, value in sorted(points.items()):
                    keys.append({"channel": channel, "data_points": [{a: f"{round(v, 3):g}" for a, v in zip("xyz", value)}], "uuid": uid(self.kind, name, bone, channel, time),
                                 "time": round(time, 3), "color": -1, "interpolation": "linear" if bone in linear else "catmullrom"})
            animators[ids[bone]] = {"name": bone, "type": "bone", "rotation_global": False, "quaternion_interpolation": False, "keyframes": keys}
        self.clips.append({"uuid": uid(self.kind, "clip", name), "name": f"animation.breach_{self.kind}.{name}", "loop": "loop" if loop else "hold", "override": False,
                           "length": length, "snapping": 20, "selected": False, "group_name": "", "scope": 0, "anim_time_update": "", "blend_weight": "", "start_delay": "",
                           "loop_delay": "", "animators": animators})

    def save(self, colors):
        ids = {g["name"]: g["uuid"] for g in self.groups}

        def node(name):
            return {"uuid": ids[name], "isOpen": name == "root", "children": [node(c) if c in ids else c for c in self.children[name]]}
        sheets = []
        for i, (suffix, image) in enumerate(zip(("", "_glow"), paint(self.kind, colors))):
            data = io.BytesIO()
            image.save(data, "PNG")
            sheets.append({"name": f"breach_{self.kind}{suffix}.png", "folder": "entity", "namespace": "therift", "id": str(i), "width": W, "height": H, "uv_width": W, "uv_height": H,
                           "particle": i == 0, "visible": True, "internal": True, "saved": False, "uuid": uid(self.kind, "sheet", i),
                           "source": "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()})
        doc = {"meta": {"format_version": "5.0", "model_format": "free", "box_uv": False}, "name": f"breach_{self.kind}", "model_identifier": "", "visible_box": [8, 8, 0],
               "resolution": {"width": W, "height": H}, "elements": self.cubes, "groups": self.groups, "outliner": [node("root")], "textures": sheets, "animations": self.clips}
        (OUT / f"breach_{self.kind}.bbmodel").write_text(json.dumps(doc), encoding="utf-8")


def build(kind):
    m, rng = Breach(kind), random.Random(5)
    m.bone("root", None, (0, 0, 0))
    m.bone("mound", "root", (0, 0, 0))
    m.bone("body", "root", (0, 0, 0))
    # coque : quatre anneaux de roche qui se resserrent vers l'arriere, puis le fond
    for k, (rx, ry, cy, z0, z1) in enumerate(((35, 42, MID, -3, 11), (32, 37, 35, 9, 23), (26, 29, 30, 21, 34), (18, 20, 24, 32, 43))):
        m.hoop("body", 13 - k, rx, ry, cy, z0, z1, 9, "hull", jitter=0.12, low=-14, start=0.5 + 0.3 * k)
    m.cube("body", "hull", [-17, 6, 42], [17, 44, 48], (0, 0, 12))
    # couloir : anneaux qui tournent, chacun dans son sens, jusqu'a la lumiere du fond
    for k, (r, cy, z0, z1) in enumerate(((33, 37, 1, 12), (27, 34, 11, 21), (21, 31, 20, 30), (15, 28, 29, 40))):
        name = m.bone(f"ring_{k}", "body", (0, cy, z0))
        m.hoop(name, 12 - k, r, r * (1.14 if k == 0 else 1), cy, z0, z1, 6, f"deep{k + 1 if k else 0}", f"deep{k + 1}", 0.16)
    m.bone("core", "body", (0, 28, 40))
    m.cube("core", "core", [-15, 13, 39], [15, 43, 39.4], faces={s: None for s in ("south", "east", "west", "up", "down")}, whole=True)
    m.cube("core", "core", [-11, 17, 34], [11, 39, 34.2], (0, 0, 45), faces={s: None for s in ("south", "east", "west", "up", "down")}, whole=True)
    # bord de la dechirure, dents de lumiere entre la coque et le couloir
    for i in range(22):
        t = (i + rng.random() * 0.5) / 22 * math.tau
        x, y, long = math.cos(t) * 34, MID + math.sin(t) * 41, 4 + 7 * rng.random()
        if y > 0:
            m.cube("body", "rim", [x - 1.5, y - long, -1], [x + 1.5, y + 2, 1.5], (0, 0, round(math.degrees(math.atan2(math.sin(t) * 34, math.cos(t) * 41)) - 90, 1)), [x, y, 0])
    # griffes : ouvertes au repos ; elles se referment sur la gueule
    claws = []
    for i in range(CLAWS):
        t = math.radians(-32 + 244 * i / (CLAWS - 1))
        top = math.sin(t)
        x, y = math.cos(t) * 38, MID + top * 45
        turn = math.degrees(math.atan2(math.sin(t) * 38, math.cos(t) * 45)) - 90
        size = 0.86 + 0.2 * rng.random() + (0.12 if i % 2 == 0 else 0)
        a = m.bone(f"claw_{i}", "body", (x, y, 0), (0, 0, round(turn, 2)))
        b = m.bone(f"claw_{i}_a", a, (x, y, 0), (-52, 0, 0))
        l1, l2, l3 = 20 * size, 17 * size, 15 * size
        c = m.bone(f"claw_{i}_b", b, (x, y + l1, 0), (0 if kind == "crystal" else -30, 0, 0))
        d = m.bone(f"claw_{i}_c", c, (x, y + l1 + l2, 0), (0 if kind == "crystal" else -28, 0, 0))
        claws.append((a, b, c, d))
        w1, w2, w3 = (9.5, 7, 4) if kind != "forest" else (8.8, 6.2, 3.4)
        w1, w2, w3 = w1 * size, w2 * size, w3 * size

        def seg(bone, mat, base, w, length, thick, **more):
            m.cube(bone, mat, [x - w, base, -thick], [x + w, base + length, thick], **more)
        if kind == "crystal":
            # prismes : le pied sature, la pointe blanche, un petit cristal colle au flanc
            seg(b, "claw", y - 4, w1 * 0.8, l1 + 5, w1 * 0.55)
            seg(c, "claw", y + l1, w2 * 0.8, l2 + 1, w2 * 0.6)
            seg(d, "tip", y + l1 + l2, w3 * 0.9, l3, w3 * 0.7)
            m.cube(b, "claw", [x + w1 * 0.5, y, -4], [x + w1 * 0.5 + 6, y + l1 * 0.9, 2], (0, 0, -20), [x + w1 * 0.5, y, 0])
            m.cube(b, "tip", [x + w1 * 0.5 + 1, y + l1 * 0.9, -3], [x + w1 * 0.5 + 5, y + l1 * 0.9 + 7, 1], (0, 0, -20), [x + w1 * 0.5, y, 0])
        else:
            seg(b, "claw", y - 5, w1, l1 + 6, w1 * 0.5)
            seg(c, "claw", y + l1 - 1, w2, l2 + 2, w2 * 0.52)
            seg(d, "claw" if kind == "forest" else "tip", y + l1 + l2 - 1, w3, l3, w3 * 0.6)
            if kind == "reef":
                # rameaux et perles
                side = 1 if i % 2 else -1
                m.cube(b, "claw", [x + side * w1 - 2.5, y + 6, -2.5], [x + side * w1 + 2.5, y + 20, 2.5], (0, 0, -side * 38), [x + side * w1, y + 6, 0])
                m.cube(b, "tip", [x + side * w1 - 2, y + 20, -2], [x + side * w1 + 2, y + 26, 2], (0, 0, -side * 38), [x + side * w1, y + 6, 0])
                m.cube(c, "tip", [x - side * w2 - 1.5, y + l1 + 4, -1.5], [x - side * w2 + 1.5, y + l1 + 15, 1.5], (0, 0, side * 35), [x - side * w2, y + l1 + 4, 0])
                m.cube(b, "vein", [x - 2.5, y + 3, w1 * 0.5 - 1], [x + 2.5, y + 8, w1 * 0.5 + 2])
                m.cube(c, "vein", [x - 2, y + l1 + 5, w2 * 0.5 - 1], [x + 2, y + l1 + 9, w2 * 0.5 + 1.5])
            else:
                # racines : epines de cristal sur le dos, radicelle
                m.cube(b, "tip", [x - 2, y + 5, w1 * 0.4], [x + 2, y + 17, w1 * 0.4 + 4], (38, 0, 0), [x, y + 5, w1 * 0.4])
                m.cube(c, "tip", [x - 1.5, y + l1 + 3, w2 * 0.4], [x + 1.5, y + l1 + 13, w2 * 0.4 + 3], (38, 0, 0), [x, y + l1 + 3, w2 * 0.4])
                side = 1 if i % 2 else -1
                m.cube(b, "claw", [x + side * w1 - 1.5, y + 2, -1.5], [x + side * w1 + 1.5, y + 19, 1.5], (0, 0, -side * 30), [x + side * w1, y + 2, 0])
                m.cube(d, "tip", [x - w3 * 0.6, y + l1 + l2 + l3 - 2, -w3 * 0.4], [x + w3 * 0.6, y + l1 + l2 + l3 + 7, w3 * 0.4])
    # dos : ce que ce biome fait pousser
    for i in range(14):
        k = i / 14 * 3
        t = math.radians(8 + 164 * rng.random())
        r = (40, 34, 26)[int(k)]
        x, y, z = math.cos(t) * r, 34 + math.sin(t) * r * 1.12, 6 + 11 * k
        turn = math.degrees(math.atan2(math.sin(t), math.cos(t))) - 90
        long = 8 + 12 * rng.random()
        w = 2 + 2 * rng.random()
        if kind == "forest":
            m.cube("body", "claw", [x - w, y - 4, z - w], [x + w, y + long, z + w], (rng.randint(10, 45), 0, round(turn + rng.randint(-25, 25))), [x, y, z])
        else:
            m.cube("body", "claw", [x - w, y - 3, z - w], [x + w, y + long, z + w], (rng.randint(5, 35), 0, round(turn)), [x, y, z])
            m.cube("body", "tip", [x - w * .7, y + long, z - w * .7], [x + w * .7, y + long + 6, z + w * .7], (self_turn := m.cubes[-1]["rotation"]), [x, y, z])
    # mottes de sol soulevees autour
    slabs = []
    for i in range(11):
        t = i / 11 * math.tau + 0.2 * rng.random()
        x, z = math.cos(t) * (45 + 7 * rng.random()), 14 + math.sin(t) * (38 + 6 * rng.random())
        if z < 0 and abs(x) < 24:
            continue
        s = m.bone(f"slab_{i}", "mound", (round(x, 1), 0, round(z, 1)), (0, round(-math.degrees(t) + 90, 1), 0))
        s2 = m.bone(f"slab_{i}_a", s, (round(x, 1), 0, round(z, 1)), (24 + 14 * rng.random(), 0, 0))
        w, d = 8 + 5 * rng.random(), 7 + 4 * rng.random()
        m.cube(s2, "slab", [x - w, -9, z - d], [x + w, 5, z + d])
        m.cube(s2, "slab", [x - w * .5, 3, z - d * .6], [x + w * .7, 9, z + d * .3], (0, 20, 0))
        slabs.append(s2)

    # --- mouvements ---
    # fermees, les griffes passent devant la gueule : elles tournent de plus de cent degres vers le dedans
    shut_a, shut_b, shut_c = (-84, 0, 0), (12 if kind != "crystal" else -8, 0, 0), (12 if kind != "crystal" else -6, 0, 0)

    def mix(v, k):
        return tuple(c * k for c in v)

    def all_claws(times):
        """times : {temps: part de fermeture}, un peu decale d'une griffe a l'autre."""
        out = {}
        for i, (_, a, b, c) in enumerate(claws):
            late = 0.045 * ((i * 4) % CLAWS)
            for bone, shut in ((a, shut_a), (b, shut_b), (c, shut_c)):
                out[bone] = {"rotation": {(time + late if 0 < time < max(times) else time): mix(shut, k) for time, k in times.items()}}
        return out
    low, bud = -100, -40
    down = {s: {"position": {0: (0, -16, 0), 0.5: (0, -16, 0), 1.6: (0, -7, 0), 3: (0, -5, 0)}} for s in slabs}
    m.clip("rise", 3, False, {"body": {"position": {0: (0, low, 0), 0.6: (0, -84, 0), 1.0: (0, -80, 0), 1.7: (0, -58, 0), 2.1: (0, -56, 0), 3: (0, bud, 0)}}, **all_claws({0: 1.12, 3: 1}), **down})
    held = {s: {"position": {0: (0, -5, 0), 2: (0, -4.4, 0), 4: (0, -5, 0)}} for s in slabs}
    m.clip("bud", 4, True, {"body": {"position": {0: (0, bud, 0), 1: (0, bud + 2, 0), 2: (0, bud, 0), 3: (0, bud + 2, 0), 4: (0, bud, 0)}},
                            **all_claws({0: 1, 1: 0.93, 2: 1, 3: 0.93, 4: 1}), **held})
    pop = {s: {"position": {0: (0, -5, 0), 0.2: (0, -5, 0), 0.5: (0, 7, 0), 0.8: (0, 0, 0), 1.6: (0, 0, 0)}, "rotation": {0: (0, 0, 0), 0.5: (16, 0, 0), 0.9: (0, 0, 0), 1.6: (0, 0, 0)}} for s in slabs}
    m.clip("open", 1.6, False, {"body": {"position": {0: (0, bud, 0), 0.2: (0, bud - 6, 0), 0.6: (0, 5, 0), 0.8: (0, -1, 0), 1: (0, 0, 0), 1.6: (0, 0, 0)}},
                                "core": {"scale": {0: (.2, .2, 1), .7: (.2, .2, 1), 1.05: (1.2, 1.2, 1), 1.6: (1, 1, 1)}},
                                **all_claws({0: 1, 0.55: 1.05, 0.95: -0.22, 1.2: 0.04, 1.6: 0}), **pop})
    m.clip("shut", 1.2, False, {"body": {"position": {0: (0, 0, 0), 0.5: (0, 0, 0), 1.2: (0, bud, 0)}}, "core": {"scale": {0: (1, 1, 1), 0.5: (.2, .2, 1), 1.2: (.2, .2, 1)}},
                                **all_claws({0: 0, 0.15: -0.1, 0.5: 1.05, 1.2: 1}), **{s: {"position": {0: (0, 0, 0), 0.5: (0, 0, 0), 1.2: (0, -5, 0)}} for s in slabs}})
    m.clip("sink", 1.4, False, {"body": {"position": {0: (0, bud, 0), 0.2: (0, bud + 5, 0), 1.4: (0, low - 6, 0)}}, **all_claws({0: 1, 1.4: 1.12}),
                                **{s: {"position": {0: (0, -5, 0), 0.4: (0, -5, 0), 1.4: (0, -26, 0)}} for s in slabs}})
    # s'ajoutent aux autres
    sway = {}
    for i, (_, a, b, c) in enumerate(claws):
        f = i * 2.4
        for j, bone in enumerate((a, b, c)):
            sway[bone] = {"rotation": {t: ((3 + 1.5 * j) * math.sin(math.tau * t / 12 * 3 + f - j * 0.8), 0, 0) for t in [n * 0.5 for n in range(25)]}}
    m.clip("idle", 12, True, {**sway, **{f"ring_{k}": {"rotation": {0: (0, 0, 0), 12: (0, 0, (360, -360, 720, -720)[k])}} for k in range(1, 4)},
                              "core": {"rotation": {0: (0, 0, 0), 12: (0, 0, -720)}}}, linear=("ring_0", "ring_1", "ring_2", "ring_3", "core"))
    m.clip("spit", 0.8, False, {"core": {"scale": {0: (1, 1, 1), .25: (.55, .55, 1), .42: (1.5, 1.5, 1), .8: (1, 1, 1)}},
                                **{f"ring_{k}": {"scale": {0: (1, 1, 1), .25: (.93, .93, 1), .42 + .04 * (3 - k): (1.09, 1.09, 1), .8: (1, 1, 1)}} for k in range(4)},
                                **{a: {"rotation": {0: (0, 0, 0), .25: (-9, 0, 0), .45: (15, 0, 0), .8: (0, 0, 0)}} for _, a, _, _ in claws}})
    m.save(KINDS[kind])
    print(kind, len(m.cubes), "cubes")


for each in KINDS:
    build(each)
