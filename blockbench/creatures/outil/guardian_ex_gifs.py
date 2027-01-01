"""GIFs of the gestures of the reactivated Guardian (EX boss), real speed, front and three-quarter views side by side.

    python3 guardian_ex_gifs.py <output folder> <red body texture> [gesture ...]
    gestures: quake rain grasp spiral overload recharge

Body: sylvan_guardian_reactivated_red (the mod's texture). Effects in electric blue #78D2FF. No mark on the ground
(the game already draws the danger in red), no text in the scene. 10 frames per second.
"""
import math, os, random, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw
import bbent
from bbent import Model
import guardian as G
import guardian_ex as X
import guardian_fx as F
from guardian_gifs import markers, BG

FPS = 10
E, EW, EL, ED = (120, 210, 255), (240, 252, 255), (180, 232, 255), (50, 128, 220)
ROOT = (106, 97, 91)
TEX = None


def bolt(fx, a, b, rng, amp=4, step=4, size=2, col=E):
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    L = np.linalg.norm(d)
    if L < 1:
        return
    n = max(2, int(L / step))
    perp1 = np.cross(d, [0, 1, 0]); perp1 = perp1 / (np.linalg.norm(perp1) + 1e-9)
    perp2 = np.cross(d, perp1); perp2 = perp2 / (np.linalg.norm(perp2) + 1e-9)
    prev = a
    for i in range(1, n + 1):
        p = a + d * i / n
        if i < n:
            p = p + perp1 * rng.uniform(-amp, amp) + perp2 * rng.uniform(-amp, amp)
        seg = p - prev
        m = max(1, int(np.linalg.norm(seg) / 2))
        for j in range(m):
            q = prev + seg * (j + 0.5) / m
            fx.box(q, (size, size, size), col if j % 4 else EL, glow=True, var=0)
        prev = p


def sparks(fx, c, n, r, rng):
    for _ in range(n):
        fx.box((c[0] + rng.uniform(-r, r), c[1] + rng.uniform(0, r), c[2] + rng.uniform(-r, r)), (2, 2, 2), rng.choice((EW, EL, E)), glow=True, var=0)


def wave_ring(fx, c, radius, rng, h=7):
    for a in range(0, 360, 6):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        hh = h + (a * 7 % 5)
        fx.box((c[0] + ca * radius, hh / 2, c[2] + sa * radius), (7, hh, 4), F.S2, rot=(0, -a + 90, 0), var=0.08)
        if a % 18 == 0:
            fx.box((c[0] + ca * radius, hh + 1, c[2] + sa * radius), (5, 1, 2), EL, glow=True, rot=(0, -a + 90, 0), var=0)


def fist_tip(g, side):
    return F.local_world(g, "fist_" + side, (30.5 if side == "left" else -30.5, 9, 0))


def crystal(fx, c):
    fx.box(c, (3, 11, 3), E, glow=True, grad=EW, var=0)
    fx.box((c[0], c[1] + 6.5, c[2]), (1, 2, 1), EW, glow=True, var=0)
    fx.box((c[0], c[1] - 6.5, c[2]), (1, 2, 1), EL, glow=True, var=0)


def player(fx, p):
    x, y, z = p
    col = (150, 146, 160)
    fx.box((x, y + 28, z), (8, 8, 8), col); fx.box((x, y + 18, z), (8, 12, 4), col)
    fx.box((x - 6, y + 18, z), (4, 12, 4), col); fx.box((x + 6, y + 18, z), (4, 12, 4), col)
    fx.box((x - 2, y + 6, z), (4, 12, 4), col); fx.box((x + 2, y + 6, z), (4, 12, 4), col)


# --------------------------------------------------------------------------- effects per gesture
def quake_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    for h in (1.1, 2.3, 3.5):
        dt = t - h
        if 0 <= dt < 1.2:
            mid = (fist_tip(g, "left") + fist_tip(g, "right")) / 2 if dt < 0.2 else np.array([0, 0, -52])
            wave_ring(fx, (0, 0, -52), 18 + dt * 95, rng)
            if dt < 0.3:
                sparks(fx, (0, 2, -52), 14, 20, rng)
                F.puff(fx, (0, 1, -52), 6, 16, rng)
    return [fx.done()]


RAIN_POS = [(rng_x, rng_z) for rng_x, rng_z in [(random.Random(i).uniform(-70, 70), random.Random(i + 99).uniform(-100, 40)) for i in range(11)]]


def rain_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    if 0.3 <= t <= 3.6:
        for side in ("left", "right"):
            p = fist_tip(g, side)
            sparks(fx, p, 3, 5, rng)
            bolt(fx, p, (p[0] * 0.4, p[1] + 30, p[2]), rng, 3, 5, 2)
    for i in range(11):
        t0 = 0.5 + i * 0.3
        dt = t - t0
        x, z = RAIN_POS[i]
        if 0 <= dt < 0.9:
            u = dt / 0.9
            crystal(fx, (x, 224 * (1 - u * u) + 8, z))
        elif 0.9 <= dt < 1.3:
            crystal(fx, (x, 6, z))
            if dt < 1.1:
                sparks(fx, (x, 1, z), 6, 8, rng)
    return [fx.done()]


def grasp_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    if t < 1.5:
        target = np.array([0, 0, -150])
    elif t < 2.1:
        u = (t - 1.5) / 0.6
        target = np.array([0, 10 * math.sin(math.pi * u), -150 + 95 * u ** 0.6])
    else:
        target = np.array([0, 0, -55])
    player(fx, target)
    p = fist_tip(g, "right")
    if 0.25 <= t < 2.1:
        bolt(fx, p, target + np.array([0, 18, 0]), rng, 2 if t < 1.5 else 4, 5, 2 if t < 1.5 else 3)
        sparks(fx, target + np.array([0, 16, 0]), 4, 8, rng)
    return [fx.done()]


def spiral_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    step = int((t - 0.75) / 0.3) if t >= 0.75 else -1
    for n in range(0, max(0, min(step, 17)) + 1):
        if t < 0.75:
            break
        age = t - (0.75 + n * 0.3)
        if age > 1.2 or age < 0:
            continue
        hgt = min(1.0, age / 0.15) * (1.0 if age < 0.9 else max(0.0, 1 - (age - 0.9) / 0.3))
        for arm in range(3):
            ang = arm * 2 * math.pi / 3 + 0.2 * n
            r = 22 + n * 7
            x, z = r * math.cos(ang), -r * math.sin(ang)
            h = max(1, round(22 * hgt))
            fx.box((x, h / 2, z), (6, h, 6), ROOT, var=0.1)
            fx.box((x, h + 1, z), (3, 3, 3), E, glow=True, var=0)
    if 0.75 <= t < 6.0:
        for side in ("left", "right"):
            sparks(fx, fist_tip(g, side), 2, 6, rng)
    return [fx.done()]


def overload_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    for (c0, d) in ((0.45, 1.6), (2.5, 4.1)):
        if c0 <= t < d:
            k = (t - c0) / (d - c0)
            for side in ("left", "right"):
                p = fist_tip(g, side)
                for _ in range(1 + int(3 * k)):
                    a = rng.uniform(0, 6.28); r = 10 + 30 * k
                    bolt(fx, (p[0], 1, p[2]), (p[0] + r * math.cos(a), 1, p[2] + r * math.sin(a)), rng, 3, 4, 2)
            h = F.local_world(g, "heart", (0, 62, -17))
            sparks(fx, h, int(2 + 8 * k), 10, rng)
        if d <= t < d + 0.6:
            u = (t - d) / 0.6
            R = 20 + u * 120
            for a in range(0, 360, 30):
                ca, sa = math.cos(math.radians(a + u * 40)), math.sin(math.radians(a + u * 40))
                cb, sb = math.cos(math.radians(a + 30 + u * 40)), math.sin(math.radians(a + 30 + u * 40))
                bolt(fx, (ca * R, 1, -40 + sa * R), (cb * R, 1, -40 + sb * R), rng, 3, 5, 2)
            if u < 0.3:
                h = F.local_world(g, "heart", (0, 62, -17))
                fx.box((h[0], h[1], h[2] - 3), (14, 14, 1), EW, glow=True, var=0)
    return [fx.done()]


COILS = [(-110, -60), (110, -60), (-110, 60), (110, 60)]


def recharge_fx(g, t):
    fx = F.FX(); rng = random.Random(int(t * FPS))
    broken = t >= 5.0
    for (x, z) in COILS:
        for k in range(5):
            fx.box((x, 6 + k * 12, z), (12 - (k % 2) * 4, 12, 12 - (k % 2) * 4), (90, 84, 96) if k % 2 else (60, 56, 70), var=0.05)
        fx.box((x, 66, z), (8, 4, 8), (60, 70, 90) if broken else E, glow=not broken, var=0)
    if 0.4 <= t < 5.0:
        for i, (x, z) in enumerate(COILS):
            side = "left" if x > 0 else "right"
            target = fist_tip(g, side) if i < 2 else F.local_world(g, "heart", (0, 62, -17))
            bolt(fx, (x, 68, z), target, rng, 5, 6, 2)
        h = F.local_world(g, "heart", (0, 62, -17))
        sparks(fx, h, 5, 8, rng)
    if 5.0 <= t < 5.6:
        h = F.local_world(g, "heart", (0, 62, -17))
        sparks(fx, h, 26, 30, rng)
        for (x, z) in COILS:
            sparks(fx, (x, 66, z), 6, 8, rng)
    return [fx.done()]


SCENES = {
    "quake": dict(title="quake (76 ticks)", length=3.8, pose=lambda A, t: (A["quake"], t), fx=quake_fx,
                  box=((-130, 130), (-2, 165), (-180, 90))),
    "rain": dict(title="rain (80 ticks)", length=4.0, pose=lambda A, t: (A["rain"], t), fx=rain_fx,
                 box=((-90, 90), (-2, 240), (-120, 60))),
    "grasp": dict(title="grasp (46 ticks)", length=2.3, pose=lambda A, t: (A["grasp"], t), fx=grasp_fx,
                  box=((-70, 70), (-2, 165), (-165, 50))),
    "spiral": dict(title="spiral (130 ticks)", length=6.5, pose=lambda A, t: (A["spiral"], t), fx=spiral_fx,
                   box=((-150, 150), (-2, 165), (-150, 150))),
    "overload": dict(title="overload (100 ticks)", length=5.0, pose=lambda A, t: (A["overload"], t), fx=overload_fx,
                     box=((-150, 150), (-2, 165), (-170, 110))),
    "recharge": dict(title="recharge : début, boucle, rupture", length=7.0,
                     pose=lambda A, t: (A["recharge_start"], t) if t < 1.0 else (A["recharge"], (t - 1.0) % 2.0) if t < 5.0
                     else (A["recharge_break"], t - 5.0) if t < 6.0 else (A["stunned"], t - 6.0), fx=recharge_fx,
                     box=((-125, 125), (-2, 165), (-75, 75))),
}
VIEWS = ((0, 22, "face"), (38, 20, "trois quarts"))
_C = {}


def frame(args):
    name, i, texpath = args
    if "g" not in _C:
        g = G.guardian(); g.paint()
        g.tex = Image.open(texpath).convert("RGBA")
        g.glow = Image.open(texpath.replace(".png", "_glow.png")).convert("RGBA")
        A = X.ex_anims(); A["stunned"] = G.anim_defs()["stunned"]
        _C.update(g=g, A=A, gr={})
    g, A = _C["g"], _C["A"]
    sc = SCENES[name]
    if name not in _C["gr"]:
        _C["gr"][name] = (F.ground(radius_tiles=3), markers(sc["box"]))
    gr, mk = _C["gr"][name]
    t = i / FPS
    anim, ta = sc["pose"](A, t)
    base = G.pose(g, anim, ta)
    g.refs = [gr, mk] + [r for r in sc["fx"](g, t) if r.cubes]
    ims = [bbent.render(g, yaw, pitch, 1.35, refs=True) for (yaw, pitch, _) in VIEWS]
    G.unpose(g, base)
    W = sum(im.width for im in ims) + 10
    H = max(im.height for im in ims) + 34
    out = Image.new("RGBA", (W, H), BG + (255,))
    x = 0
    for im, (_, _, lab) in zip(ims, VIEWS):
        out.alpha_composite(im, (x, 34))
        ImageDraw.Draw(out).text((x + 12, 36), lab, font=G.font(13), fill=(205, 192, 232))
        x += im.width + 10
    d = ImageDraw.Draw(out)
    d.text((12, 8), f"Gardien réactivé · {sc['title']}", font=G.font(15, True), fill=(255, 255, 255))
    d.text((W - 160, 8), f"{t:.2f} s · tick {round(t * 20)}", font=G.font(14), fill=(205, 192, 232))
    return i, out.convert("RGB")


def make(name, outdir, texpath, pool):
    sc = SCENES[name]
    n = int(round(sc["length"] * FPS)) + 1
    frames = dict(pool.map(frame, [(name, i, texpath) for i in range(n)]))
    ims = [frames[i] for i in range(n)]
    pick = ims[::max(1, n // 12)]
    strip = Image.new("RGB", (pick[0].width, pick[0].height * len(pick)))
    for k, im in enumerate(pick):
        strip.paste(im, (0, k * im.height))
    pal = strip.quantize(colors=255, method=Image.Quantize.MEDIANCUT)
    q = [im.quantize(palette=pal, dither=Image.Dither.NONE) for im in ims]
    path = os.path.join(outdir, f"gardien_ex_{name}.gif")
    q[0].save(path, save_all=True, append_images=q[1:], duration=int(1000 / FPS), loop=0, disposal=1)
    print(name, n, "images", ims[0].size, os.path.getsize(path) // 1024, "Ko")


def main():
    outdir, texpath = sys.argv[1], sys.argv[2]
    os.makedirs(outdir, exist_ok=True)
    names = sys.argv[3:] or list(SCENES)
    with Pool(os.cpu_count() or 2) as pool:
        for n in names:
            make(n, outdir, texpath, pool)


if __name__ == "__main__":
    main()
