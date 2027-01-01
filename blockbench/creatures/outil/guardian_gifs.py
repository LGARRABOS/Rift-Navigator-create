"""Animated GIFs of the gestures of the first Sylvan Guardian, with their effects (asked by the team, 26 December 2026).

    python3 guardian_gifs.py <output folder> [name ...]      (names: rocher eclats souffle charge enracine)

10 frames per second, same camera for a whole animation (eight invisible markers at the corners of the scene fix the
framing), effects placed as on the sheets of guardian_fx.py. Linear interpolation between keyframes
(Blockbench smooths the loops with catmull-rom: in game, rooted is a little softer).
"""
import math, os, random, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw
import bbent
from bbent import Model
import guardian as G
import guardian_moves as M
import guardian_fx as F

BG = (22, 14, 40)
FPS = 10


def markers(box):
    (x0, x1), (y0, y1), (z0, z1) = box
    m = Model("_mark")
    b = m.bone("m")
    for x in (x0, x1):
        for y in (y0, y1):
            for z in (z0, z1):
                b.cube((x, y, z), (1, 1, 1), BG, var=0)
    m.paint()
    return m


# --------------------------------------------------------------------------- effects in continuous time
def hurl_fx(g, t):
    fx = F.FX(); refs = []
    l, r = F.fist_world(g, "left"), F.fist_world(g, "right")
    mid = (l + r) / 2
    rng = random.Random(int(t * FPS))
    if 0.15 <= t < 0.38:
        for p in (l, r):
            F.puff(fx, (p[0], 2, p[2]), 3, 6, rng)
    if 0.38 <= t <= 1.1:
        refs.append(F.placed_boulder(mid, (t * 40, t * 30, 0), True))
    if 0.38 <= t < 0.8:
        k = 1 - (t - 0.38) / 0.42
        F.puff(fx, (0, 2, -56), int(8 * k) + 1, 14, rng, rise=(t - 0.38) * 20)
        F.chips(fx, (0, 6 + (t - 0.38) * 40, -56), int(8 * k) + 1, 16, rng)
    if t >= 0.4:
        for k in range(6):   # hole left in the ground
            fx.box(((k - 3) * 5, 0.5, -56 + (k % 2) * 4), (4, 2, 4), F.SD)
    if t > 1.1:
        u = min(1.0, (t - 1.1) / 1.2)
        p0, p1 = np.array([0, 107.8, -31.8]), np.array([0, 12, -150])
        c = p0 + (p1 - p0) * u + np.array([0, 60 * 4 * u * (1 - u) * 0.6, 0])
        if u < 1:
            refs.append(F.placed_boulder(c, (-360 * u * 2, 160 * u, 0), True))
            for k in range(5):
                q = max(0.0, u - 0.04 * (k + 1))
                cc = p0 + (p1 - p0) * q + np.array([0, 60 * 4 * q * (1 - q) * 0.6, 0])
                fx.box(cc, (3, 3, 3), (156, 122, 196) if k % 2 else (112, 88, 72))
        else:
            for k, a in enumerate(range(0, 360, 40)):   # shards of the broken boulder
                s = 8 + (t - 2.3) * 60
                fx.box((s * math.cos(math.radians(a)), 3 + (k % 3) * 2, -150 + s * math.sin(math.radians(a))), (5, 4, 5), F.S2)
            F.puff(fx, (0, 1, -150), 12, 22, rng, rise=(t - 2.3) * 20)
        if u < 1:
            for a in range(0, 360, 12):
                fx.box((24 * math.cos(math.radians(a)), 0.4, -150 + 24 * math.sin(math.radians(a))), (3, 1, 3), F.PINKL, glow=True)
    refs.append(fx.done())
    return refs


FANS = ((1.0, -12), (1.4, 0), (1.8, 12))


def volley_fx(g, t):
    fx = F.FX()
    grow = min(1.0, max(0.0, (t - 0.2) / 0.7))
    shots = sum(1 for (tt, _) in FANS if t >= tt)
    size = grow * (1 - 0.2 * shots)
    if t > 2.1:
        size *= max(0.0, 1 - (t - 2.1) / 0.3)
    for (lp, rot) in [((-30.5, 40, -9), (-50, 0, 20)), ((-36, 34, -6), (-30, 0, 50)), ((-25, 30, -9.5), (-70, 0, -15)),
                      ((-38, 26, 2), (0, 0, 60)), ((-31, 44, 9), (40, 0, 30))]:
        if size > 0.08:
            fx.box(F.local_world(g, "forearm_right", lp), (4, max(1, round(10 * size)), 4), F.PINK, glow=True, grad=F.PINKW, rot=rot)
    for (tt, yaw) in FANS:
        dt = t - tt
        if dt < 0 or dt > 0.9:
            continue
        dist = 35 + dt * 160
        for k in (-2, -1, 0, 1, 2):
            a = math.radians(yaw + k * 11)
            F.shard(fx, (-math.sin(a) * dist, 65.6, -math.cos(a) * dist), -(yaw + k * 11))
    return [fx.done()]


def souffle_fx(g, t):
    fx = F.FX()
    h = F.local_world(g, "heart", (0, 62, -17))
    rng = random.Random(int(t * FPS))
    if t < 5.5:
        r3 = random.Random(11)
        for k in range(int(4 + min(t, 5) * 3)):   # light drawn towards the heart
            ang, el, ph = r3.uniform(0, 6.283), r3.uniform(-0.8, 1.1), r3.random()
            u = (t * (0.6 + 0.25 * min(t, 5) / 5) + ph) % 1.0
            rad = 70 * (1 - u) + 4
            fx.box((h[0] + rad * math.cos(ang) * math.cos(el), h[1] + rad * math.sin(el), h[2] - 4 + rad * math.sin(ang) * math.cos(el)),
                   (2, 2, 2), F.PINKL if u < 0.7 else F.PINKW, glow=True)
        n = int(1 + t * 1.2)
        for _ in range(n):
            fx.box((h[0] + rng.uniform(-10, 10), h[1] + rng.uniform(-16, 4), h[2] - rng.uniform(1, 8)), (2, 3, 2), F.PINKW, glow=True)
        if t > 2:
            F.chips(fx, (h[0], h[1] - 12, h[2] - 4), int(t - 1), 14, rng)
        if t > 4.5:   # the heart pierces the bark
            fx.box((h[0], h[1], h[2] - 3), (3, 3, 1), F.PINKW, glow=True)
    else:
        u = t - 5.5
        if u < 0.4:
            k = 1 - u / 0.4
            for a in range(0, 360, 45):
                L = (30 if a % 90 == 0 else 18) * (0.6 + 0.4 * k)
                ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
                for s in range(4, int(L), 3):
                    fx.box((h[0] + ca * s, h[1] + sa * s, h[2] - 3), (2, 2, 1), F.PINKW if s < L / 2 else F.PINKL, glow=True)
            fx.box((h[0], h[1], h[2] - 3), (round(10 * k) + 2, round(10 * k) + 2, 1), F.PINKW, glow=True)
            F.chips(fx, (h[0], h[1], h[2] - 10 - u * 60), 10, 14 + u * 60, rng)
        if 0.1 <= u < 1.5:
            wr = min(128, 20 + (u - 0.1) * 95)
            hh0 = 1.0 if u < 1.1 else max(0.2, 1 - (u - 1.1) / 0.4)
            r2 = random.Random(5)
            for a in range(0, 360, 5):
                hh = max(2, round(r2.choice((8, 11, 14, 17)) * hh0))
                ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
                fx.box((ca * wr, hh / 2, sa * wr), (6, hh, 3), F.PINK, glow=True, grad=F.PINKW, rot=(0, -a + 90, 0))
    return [fx.done()]


def charge_fx(g, t):
    fx = F.FX()
    rng = random.Random(int(t * FPS))
    if t < 1.0:
        p = F.foot_world(g, "right")
        if 0.2 <= t < 0.42 or 0.52 <= t < 0.74:
            F.puff(fx, (p[0], 1, p[2] + 6), 8, 10, rng)
            F.chips(fx, (p[0], 4, p[2] + 10), 3, 6, rng)
    else:
        for k in range(12):
            F.puff(fx, (rng.uniform(-14, 14), 1 + k * 0.5, 24 + k * 7), 2, 5, rng)
    return [fx.done()]


def rooted_fx(g, t):
    fx = F.FX()
    for p in (F.fist_world(g, "left"), F.fist_world(g, "right")):
        for k in range(5):
            a = k * 72
            fx.box((p[0] + 9 * math.cos(math.radians(a)), 1.5, p[2] + 9 * math.sin(math.radians(a))), (3, 3, 10), F.ROOT, rot=(0, -a, 0))
    h = F.local_world(g, "heart", (0, 62, -17))
    if int(t * FPS) % 6 < 3:
        fx.box((h[0], h[1] - 3, h[2] - 2), (2, 2, 1), F.PINKW, glow=True)
    return [fx.done()]


# --------------------------------------------------------------------------- scenes
def scene(name):
    A = M.new_anims()
    OLD = G.anim_defs()
    if name == "rocher":
        return dict(title="Rocher (hurl, 2 s)", yaw=52, pitch=14, S=2.0, length=2.6,
                    box=((-60, 60), (-2, 165), (-180, 70)), gkw=dict(radius_tiles=3, cz=-48),
                    pose=lambda t: (A["hurl"], min(t, 2.0)), fx=hurl_fx)
    if name == "eclats":
        return dict(title="Éclats (volley, 2,4 s)", yaw=55, pitch=18, S=2.0, length=2.8,
                    box=((-130, 90), (-2, 160), (-180, 60)), gkw=dict(radius_tiles=2, cz=-32),
                    pose=lambda t: (A["volley"], min(t, 2.4)), fx=volley_fx)
    if name.startswith("souffle"):
        style = {"souffle": "raised", "souffle_a": "raised", "souffle_b": "drawn", "souffle_c": "curl"}[name]
        A = M.new_anims(style)
        label = {"raised": "A, bras levés", "drawn": "B, bras en arrière", "curl": "repli (ancien)"}[style]
        return dict(title=f"Souffle {label} (gather 5,5 s puis burst 1,5 s)", yaw=30, pitch=20, S=1.6, length=7.0,
                    box=((-135, 135), (-2, 165), (-135, 135)), gkw=dict(radius_tiles=3),
                    pose=lambda t: (A["gather"], t) if t < 5.5 else (A["burst"], t - 5.5), fx=souffle_fx)
    if name == "charge":
        return dict(title="Charge (charge_start 1 s, puis charge)", yaw=75, pitch=14, S=2.0, length=3.0,
                    box=((-60, 60), (-2, 160), (-90, 110)), gkw={},
                    pose=lambda t: (A["charge_start"], t) if t < 1.0 else (OLD["charge"], (t - 1.0) % 1.0), fx=charge_fx)
    if name == "enracine":
        return dict(title="Enraciné (rooted, boucle 3 s)", yaw=35, pitch=18, S=2.0, length=3.0,
                    box=((-80, 80), (-2, 160), (-90, 70)), gkw={},
                    pose=lambda t: (A["rooted"], t % 3.0), fx=rooted_fx)
    raise KeyError(name)


_G = {}


def frame(args):
    name, i = args
    sc = scene(name)
    if "g" not in _G:
        g = G.guardian(); g.paint(); _G["g"] = g
        _G["ground"] = {}
    g = _G["g"]
    key = (name,)
    if key not in _G["ground"]:
        _G["ground"][key] = (F.ground(**sc["gkw"]), markers(sc["box"]))
    gr, mk = _G["ground"][key]
    t = i / FPS
    anim, ta = sc["pose"](t)
    base = G.pose(g, anim, ta)
    refs = [gr, mk] + [r for r in sc["fx"](g, t) if r is not None and r.cubes]
    tops = [r for r in refs if getattr(r, "on_top", False)]
    g.refs = refs
    im = bbent.render(g, sc["yaw"], sc["pitch"], sc["S"], refs=True)
    for r in tops:
        im = F.overlay(im, g, r, sc["yaw"], sc["pitch"], sc["S"])
    G.unpose(g, base)
    out = Image.new("RGBA", im.size, BG + (255,))
    out.alpha_composite(im)
    d = ImageDraw.Draw(out)
    d.text((14, 10), sc["title"], font=G.font(16, True), fill=(255, 255, 255))
    d.text((14, 36), f"{t:.1f} s", font=G.font(15), fill=(205, 192, 232))
    return i, out.convert("RGB")


def make(name, outdir, pool):
    sc = scene(name)
    n = int(round(sc["length"] * FPS))
    frames = dict(pool.map(frame, [(name, i) for i in range(n)]))
    ims = [frames[i] for i in range(n)]
    # common palette: quantisation of the first frame full of effects, applied to all
    pick = ims[::max(1, n // 12)]
    strip = Image.new("RGB", (pick[0].width, pick[0].height * len(pick)))
    for k, im in enumerate(pick):
        strip.paste(im, (0, k * im.height))
    pal = strip.quantize(colors=255, method=Image.Quantize.MEDIANCUT)
    q = [im.quantize(palette=pal, dither=Image.Dither.NONE) for im in ims]
    path = os.path.join(outdir, f"gardien_{name}.gif")
    q[0].save(path, save_all=True, append_images=q[1:], duration=int(1000 / FPS), loop=0, optimize=False, disposal=1)
    print(name, n, "images", ims[0].size, os.path.getsize(path) // 1024, "Ko")


def main():
    outdir = sys.argv[1]
    os.makedirs(outdir, exist_ok=True)
    names = sys.argv[2:] or ["rocher", "eclats", "souffle", "charge", "enracine"]
    with Pool(os.cpu_count() or 2) as pool:
        for n in names:
            make(n, outdir, pool)


if __name__ == "__main__":
    main()
