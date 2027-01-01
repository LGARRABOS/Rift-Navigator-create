# Cogs of the central temple of the reef dungeon: three cogs (OBJ: too wide and too many angles for a JSON model), empty axle, shaft, bearing, arrows, item icons.
# Textures: blockbench/dungeons/engrenages.py. Run from the root: python tools/make_reef_cogs.py [--check]
import json
import math
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent)); sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "blockbench/dungeons"))
from engrenages import COGS, TIP  # noqa: E402
from make_terrain import ASSETS, b, model, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/dungeons/textures_engrenages"
# a tooth: (radius from the pitch circle, half width in px); narrower than the gap all along, so the cogs never cut into each other
TOOTH = ((-4.2, 3.3), (0, 2.65), (TIP, 1.55))


class Mesh:
    """Quads of a cog seen from the north: +u to the viewer's right (west), centre in (8, 8); ``z`` grows towards the wall."""
    def __init__(self, side): self.q = []; self.side = side

    def face(self, pts, z, front=True):
        uv = [(.5 + u / self.side, .5 + v / self.side) for u, v in pts]; p = [(8 - u, 8 + v, z) for u, v in pts]
        self.q.append(("face", p, uv) if front else ("face", p[::-1], uv[::-1]))

    def wall(self, a, c, z0, z1):
        """Side between two points of the outline, the outside on the left of a -> c."""
        n = math.hypot(c[0] - a[0], c[1] - a[1]); w = min(1, n / 16); h = min(8, z1 - z0) / 16; P = lambda q, z: (8 - q[0], 8 + q[1], z)
        self.q.append(("edge", [P(c, z0), P(c, z1), P(a, z1), P(a, z0)], [(w, 1), (w, 1 - h), (0, 1 - h), (0, 1)]))

    def prism(self, pts, z0, z1, sides=None, back=True):
        """``pts`` counter-clockwise for the viewer."""
        self.face(pts, z0)
        if back: self.face(pts, z1, False)
        for k in range(len(pts)):
            if sides is None or k in sides: self.wall(pts[(k + 1) % len(pts)], pts[k], z0, z1)

    def ring(self, r1, r0, z0, z1, n, shift=0.):
        at = lambda r, k: (r * math.cos(2 * math.pi * (k + shift) / n), r * math.sin(2 * math.pi * (k + shift) / n))
        for k in range(n):
            if r0: self.prism([at(r0, k), at(r1, k), at(r1, k + 1), at(r0, k + 1)], z0, z1, {1, 3})
            elif k % 2 == 0: self.prism([(0, 0), at(r1, k), at(r1, k + 1), at(r1, k + 2)], z0, z1, {1, 2})

    def obj(self, name):
        out = [f"mtllib {name}.mtl"]; n = 0
        for m in ("face", "edge"):
            out.append(f"usemtl {m}")
            for t, p, uv in self.q:
                if t != m: continue
                u, v = [[p[i][k] - p[0][k] for k in range(3)] for i in (1, 2)]; w = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]]; s = math.hypot(*w)
                out += [f"v {x / 16:.5f} {y / 16:.5f} {z / 16:.5f}" for x, y, z in p] + [f"vt {a:.5f} {c:.5f}" for a, c in uv] + [f"vn {w[0] / s:.4f} {w[1] / s:.4f} {w[2] / s:.4f}"]
                out.append("f " + " ".join(f"{4 * n + i}/{4 * n + i}/{n + 1}" for i in range(1, 5))); n += 1
        return "\n".join(out) + "\n"


def turn(pts, a):
    c, s = math.cos(a), math.sin(a); return [(u * c - v * s, u * s + v * c) for u, v in pts]


def teeth(c):
    """Each tooth as two trapezoids."""
    r = c["r"]; out = []
    for k in range(c["teeth"]):
        for (d0, w0), (d1, w1) in zip(TOOTH, TOOTH[1:]): out.append(turn([(r + d0, -w0), (r + d1, -w1), (r + d1, w1), (r + d0, w0)], 2 * math.pi * k / c["teeth"]))
    return out


def cog(name):
    c = COGS[name]; m = Mesh(c["side"]); n = 16 if name == "small" else c["teeth"] * 2 if name == "medium" else 48; root, rim, hub = c["root"], c["rim"], c["hub"]; mid = (root + rim) / 2
    for i, q in enumerate(teeth(c)): m.prism(q, 9.2, 14.8, {0, 2} | ({1} if i % 2 else set()))
    m.ring(root, rim, 8.8, 15.6, n, .5)
    m.ring(root - .05, mid + .5, 8, 8.9, n, .5)           # raised half of the rim
    if name == "small": m.ring(rim + .1, 0, 10.6, 13.6, 16, .5)
    for k in range(c["spokes"]):                         # spokes, thinner towards the rim, and their shoe
        a = 2 * math.pi * (k + .5) / c["spokes"]; w0, w1 = (3.2, 2.2) if name == "medium" else (3.8, 2.4)
        m.prism(turn([(hub - 1, -w0), (rim + .4, -w1), (rim + .4, w1), (hub - 1, w0)], a), 10, 13.6, {0, 2}); m.prism(turn([(rim - 2.6, -w1 - 1.3), (rim + .6, -w1 - 1.3), (rim + .6, w1 + 1.3), (rim - 2.6, w1 + 1.3)], a), 9.3, 14.2, {0, 2, 3})
    if c["ring"]: m.ring(*c["ring"], 9.2, 14, 24, .5)
    m.ring(hub, 0, 8.4, 13.9, 16 if name != "small" else 8, .5); m.ring(hub * .55, 0, 7.4, 8.5, 8, .5)
    return m


def box(a, c, tex, turn=None):
    faces = {}
    for f, (w, h) in {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}.items():
        n = [min(16, c[i] - a[i]) for i in (w, h)]; u = min(max(0, a[w]), 16 - n[0]); v = min(max(0, 16 - c[h] if h == 1 else a[h]), 16 - n[1]); faces[f] = {"uv": [round(q, 3) for q in (u, v, u + n[0], v + n[1])], "texture": "#" + tex}
    return {"from": [round(q, 3) for q in a], "to": [round(q, 3) for q in c], "faces": faces, **({"rotation": turn} if turn else {})}


def octagon(r, lo, hi, tex, axis="z", c=8.):
    """Regular octagon around an axis going through the centre of the block: four crossed bars."""
    h = r * .41421; out = []
    for k, (w, t, g) in enumerate(((h, r, 0), (r, h, 0), (h, r, 45), (h, r, -45))):
        e = .01 * k; a, d = ([c - w, c - t, lo - e], [c + w, c + t, hi + e]) if axis == "z" else ([c - w, lo - e, c - t], [c + w, hi + e, c + t]); out.append(box(a, d, tex, {"origin": [8, 8, 8], "axis": axis, "angle": g} if g else None))
    return out


def glow(e): return [{**q, "neoforge_data": {"block_light": 15, "sky_light": 15}} for q in e]


TEX = {"bronze": "reef_machine_bronze", "trim": "reef_machine_trim", "edge": "reef_cog_edge", "stone": "smooth_reef_dungeon_stone", "sea": "reef_panel", "pearl": "reef_pearl", "particle": "reef_bronze"}


def block(name, e, **more): model(name, {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in TEX.items()}, "elements": e, **more})


def axle():
    """Empty axle on a wall (back to the south): plate with a hollow faience ring, square pin waiting for a cog, glowing pearl at its end."""
    e = octagon(7.4, 14.6, 16, "stone") + octagon(6.4, 14, 15, "trim") + octagon(5.4, 13.9, 14.4, "sea") + octagon(3.2, 12.6, 15, "trim") + [box([6.3, 6.3, 7.6], [9.7, 9.7, 13], "bronze"), box([5.9, 5.9, 11.2], [10.1, 10.1, 12.2], "trim"), box([5.9, 5.9, 7.2], [10.1, 10.1, 8.4], "trim")]
    e += glow([box([6.8, 6.8, 6.4], [9.2, 9.2, 7.4], "pearl")])
    for a, c in ((-4.3, -4.3), (4.3, -4.3), (-4.3, 4.3), (4.3, 4.3)): e.append(box([8 + a - .7, 8 + c - .7, 13.3], [8 + a + .7, 8 + c + .7, 14.5], "trim"))
    for f in e[-5]["faces"].values(): f["uv"] = [6, 6, 10, 10]
    block("reef_cog_axle", e, ambientocclusion=False)


def shaft():
    block("reef_cog_shaft", octagon(2.6, 0, 16, "bronze", "y") + octagon(3.3, 0, 1.4, "trim", "y") + octagon(3.3, 14.6, 16, "trim", "y") + octagon(3, 7.2, 8.8, "edge", "y") + [box([7.2, 1.4, 4.8], [8.8, 7.2, 11.2], "trim"), box([4.8, 8.8, 7.2], [11.2, 14.6, 8.8], "trim")])
    block("reef_cog_bearing", [box([1, 0, 1], [15, 2, 15], "stone"), box([2.4, 1.9, 2.4], [13.6, 3, 13.6], "trim")] + octagon(5, 2.9, 6.4, "bronze", "y") + octagon(5.5, 5.6, 7, "trim", "y") + [box([a, 2.9, c], [a + 1.6, 4, c + 1.6], "trim") for a in (2.8, 11.6) for c in (2.8, 11.6)] + octagon(2.6, 6.5, 16, "bronze", "y") + octagon(3.3, 14.6, 16, "trim", "y"))


def check():
    """Turn every pair of cogs through one tooth, at the exact distance: no corner of one may enter a tooth or the rim of the other."""
    inside = lambda p, q: all((q[(i + 1) % 4][0] - q[i][0]) * (p[1] - q[i][1]) - (q[(i + 1) % 4][1] - q[i][1]) * (p[0] - q[i][0]) > 1e-6 for i in range(4))
    line = lambda q, n=7: [(q[i][0] + (q[(i + 1) % 4][0] - q[i][0]) * t / n, q[i][1] + (q[(i + 1) % 4][1] - q[i][1]) * t / n) for i in range(4) for t in range(n)]
    for na, nb in (("small", "small"), ("small", "medium"), ("small", "large"), ("medium", "medium"), ("medium", "large"), ("large", "large")):
        A, B = COGS[na], COGS[nb]; gap = A["r"] + B["r"]; ta, tb = teeth(A), teeth(B); hits = 0; near = 0
        for s in range(60):
            a = 2 * math.pi / A["teeth"] * s / 60; bb = math.pi - a * A["teeth"] / B["teeth"] + math.pi / B["teeth"]
            qa = [q for q in (turn(t, a) for t in ta) if max(p[0] for p in q) > A["r"] - 5]; qb = [[(u + gap, v) for u, v in turn(t, bb)] for t in tb]; qb = [q for q in qb if min(p[0] for p in q) < A["r"] + 5]
            bad = [1 for x, y in ((qa, qb), (qb, qa)) for q in x for p in line(q) if any(inside(p, o) for o in y)]; bad += [1 for q in qa for p in q if math.hypot(p[0] - gap, p[1]) < B["root"]] + [1 for q in qb for p in q if math.hypot(*p) < A["root"]]
            hits += bool(bad); near += bool(qa and qb)
        print(f"{na} + {nb}: {hits} collisions in {near} positions")


if __name__ == "__main__":
    if "--check" in sys.argv: check()
    for f in SRC.glob("*.png"): shutil.copyfile(f, ASSETS / f"textures/block/{f.name}")
    for f in (SRC / "item").glob("*.png"): shutil.copyfile(f, ASSETS / f"textures/item/{f.name}")
    preview = {}
    for name in COGS:
        m = cog(name); full = f"reef_cog_{name}"; path = ASSETS / f"models/block/{full}.obj"; path.write_text(m.obj(full), encoding="utf-8")
        path.with_suffix(".mtl").write_text("newmtl face\nmap_Kd #face\nnewmtl edge\nmap_Kd #edge\n", encoding="utf-8")
        model(full, {"parent": "minecraft:block/block", "loader": "neoforge:obj", "model": b(full).replace("block/", "models/block/") + ".obj", "flip_v": True, "automatic_culling": False, "ambientocclusion": False, "textures": {"face": b(full), "edge": b("reef_cog_edge"), "particle": b("reef_bronze")}})
        write(ASSETS / f"models/item/{full}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b(full).replace("block/", "item/")}}); preview[full] = m.q; print(full, len(m.q), "faces")
    axle(); shaft()
    for side in ("left", "right"): model(f"reef_cog_arrow_{side}", {"parent": "minecraft:block/orientable", "textures": {"front": b(f"reef_cog_arrow_{side}"), "side": b("smooth_reef_dungeon_stone"), "top": b("smooth_reef_dungeon_stone")}})
    if "--preview" in sys.argv: Path(sys.argv[sys.argv.index("--preview") + 1]).write_text(json.dumps(preview))
