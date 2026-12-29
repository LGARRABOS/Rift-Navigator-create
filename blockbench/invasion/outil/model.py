# Dessin d'un premier jet de .bbmodel (bloc) avec des textures deja faites ; ensuite, tout se retouche dans Blockbench.
import base64
import json
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
TEX = ROOT / "src/main/resources/assets/therift/textures/block"
SIDES = ("north", "south", "east", "west", "up", "down")


def uid(*key):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "/".join(map(str, key))))


class Model:
    """Un .bbmodel de blockbench/<folder> ; chaque groupe est un morceau que l'export assemble."""

    def __init__(self, folder, name, textures):
        self.folder, self.name, self.textures, self.cubes, self.groups = folder, name, textures, [], {}

    def cube(self, group, name, tex, a, b, turn=None, light=0):
        size = [b[i] - a[i] for i in range(3)]
        spans = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
        faces = {}
        for k, side in enumerate(SIDES):
            w, h = (min(16, size[i]) for i in spans[side])
            u, v = (7 * len(self.cubes) + 3 * k) % (17 - int(w) if w < 16 else 1), (5 * len(self.cubes)) % (17 - int(h) if h < 16 else 1)
            faces[side] = {"uv": [u, v, u + w, v + h], "texture": self.textures.index(tex) if w and h else None}
        self.add(group, name, a, b, faces, turn, light)

    def cross(self, group, name, tex, middle, size, turn=0, light=0):
        """Deux plans croises, dessin entier."""
        x, y, z = middle
        for flat, sides in ((2, ("north", "south")), (0, ("east", "west"))):
            a, b = [x - size / 2, y, z - size / 2], [x + size / 2, y + size, z + size / 2]
            a[flat] = b[flat] = middle[flat]
            faces = {s: {"uv": [0, 0, 16, 16], "texture": self.textures.index(tex) if s in sides else None} for s in SIDES}
            self.add(group, name, a, b, faces, ("y", turn, middle), light)

    def add(self, group, name, a, b, faces, turn, light):
        rotation, origin = [0, 0, 0], [8, 0, 8]
        if turn:
            rotation["xyz".index(turn[0])], origin = turn[1], list(turn[2])
        one = uid(self.name, group, name, len(self.cubes))
        self.cubes.append({"name": name, "box_uv": False, "rescale": False, "locked": False, "light_emission": light, "render_order": "default",
                           "allow_mirror_modeling": True, "from": a, "to": b, "autouv": 0, "color": 0, "rotation": rotation, "origin": origin,
                           "faces": faces, "type": "cube", "uuid": one})
        self.groups.setdefault(group, []).append(one)

    def save(self):
        groups = [{"name": g, "uuid": uid(self.name, g), "origin": [8, 0, 8], "rotation": [0, 0, 0], "export": True, "visibility": True} for g in self.groups]
        doc = {"meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False}, "name": self.name, "resolution": {"width": 16, "height": 16},
               "elements": self.cubes, "groups": groups, "outliner": [{"uuid": g["uuid"], "isOpen": True, "children": self.groups[g["name"]]} for g in groups],
               "textures": [{"uuid": uid(self.name, t), "id": str(i), "name": t + ".png", "folder": "block", "namespace": "therift", "width": 16, "height": 16,
                             "uv_width": 16, "uv_height": 16, "source": "data:image/png;base64," + base64.b64encode((TEX / (t + ".png")).read_bytes()).decode()}
                            for i, t in enumerate(self.textures)]}
        out = ROOT / "blockbench" / self.folder / (self.name + ".bbmodel")
        out.parent.mkdir(exist_ok=True)
        out.write_text(json.dumps(doc), encoding="utf-8")


def around(n, first=0):
    """Quarts de tour autour du milieu : (x, z) -> (x, z)."""
    return [lambda x, z, k=k: [(x, z), (16 - z, x), (16 - x, 16 - z), (z, 16 - x)][k] for k in range(first, first + n)]


def box(f, a, b):
    (x0, z0), (x1, z1) = f(a[0], a[2]), f(b[0], b[2])
    return [min(x0, x1), a[1], min(z0, z1)], [max(x0, x1), b[1], max(z0, z1)]


LEAN = [("x", -1), ("z", -1), ("x", 1), ("z", 1)]


def lean(k, angle, a, b):
    """Penche vers le dehors (angle > 0) le bras du cote k, autour de son pied."""
    axis, sign = LEAN[k]
    return axis, sign * angle, [(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2]
