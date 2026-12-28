"""GIF des créatures des récifs : une case par animation, vitesse réelle, vue de trois quarts.

    python3 reef_gifs.py <dossier de sortie> [créature ...]

Les cases tournent chacune en boucle ; une animation « once » ou « hold » est rejouée après une pause.
Certaines cases enchaînent plusieurs animations (murène : sortie, guet, morsure, retrait).
"""
import math, os, sys, copy
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw
import bbent
from bbent import Model
import guardian as G
import reefs as RF

BG = (22, 14, 40)
FPS = 15
DUR = 6.0
YAW, PITCH = 35, 22


def shift(m, d):
    for b in m.bones:
        b.pivot = [b.pivot[i] + d[i] for i in range(3)]
    for c in m.cubes:
        c.frm = [c.frm[i] + d[i] for i in range(3)]
    return m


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


def ground(box, col=(52, 40, 78), col2=(60, 48, 88)):
    (x0, x1), _, (z0, z1) = box
    m = Model("_ground")
    b = m.bone("g")
    w, d = int(x1 - x0), int(z1 - z0)
    paint = [(i, j, 4, 4, col2) for i in range(0, w, 8) for j in range(0, d, 8)] + \
            [(i + 4, j + 4, 4, 4, col2) for i in range(0, w, 8) for j in range(0, d, 8)]
    b.cube((x0, -0.01, z0), (w, 0, d), col, var=0.02, paint={"up": paint})
    m.paint()
    return m


def rock_hole():
    """Rocher percé d'un trou face au nord, pour la murène (trou de 8 x 9 à l'origine)."""
    m = Model("_rock")
    b = m.bone("r")
    RK, RKD = (92, 84, 110), (70, 62, 88)
    kw = dict(var=0.1, speck=(RKD, 0.3))
    b.cube((-14, 0, 0), (10, 22, 72), RK, **kw)
    b.cube((4, 0, 0), (10, 22, 72), RK, **kw)
    b.cube((-4, 10, 0), (8, 12, 72), RK, **kw)
    b.cube((-4, 0, 0), (8, 1, 72), RK, **kw)
    m.paint()
    return m


def seq(parts, t):
    """parts = [(anim, durée affichée)] ; renvoie (anim, temps local) à l'instant t (boucle)."""
    total = sum(d for _, d in parts)
    t %= total
    for a, d in parts:
        if t < d:
            return a, (t % a["length"]) if a["loop"] == "loop" else min(t, a["length"])
        t -= d
    return parts[-1][0], parts[-1][0]["length"]


# --------------------------------------------------------------------------- cases
class Cell:
    def __init__(self, title, items, box, S, floor=False, extra=None):
        """items = [(fonction modèle, décalage, fonction t -> (anim, temps local))]."""
        self.title, self.items, self.box, self.S, self.floor, self.extra = title, items, box, S, floor, extra


def one(name, aname, pause=0.8):
    def f(t, a=None):
        an = RF.A[name]()[aname]
        if an["loop"] == "loop":
            return an, t % an["length"]
        return seq([(an, an["length"] + pause)], t)
    return f


def build_models(cell):
    ms = []
    for fn, off, _ in cell.items:
        m = fn()
        m.paint()
        shift(m, off)
        ms.append(m)
    return ms


def render_cell(cell, models, t):
    refs = [markers(cell.box)]
    if cell.floor:
        refs.append(ground(cell.box))
    if cell.extra:
        refs += cell.extra()
    bases = []
    for m, (_, _, tf) in zip(models, cell.items):
        an, lt = tf(t)
        bases.append(G.pose(m, an, lt))
    main = models[0]
    main.refs = refs + models[1:]
    img = bbent.render(main, YAW, PITCH, cell.S, refs=True)
    for m, b in zip(models, bases):
        G.unpose(m, b)
    return img


CELLS = {}


def cells(name):
    def deco(fn):
        CELLS[name] = fn
        return fn
    return deco


def model_fn(name, robe=None):
    if robe:
        return lambda: RF.angelfish_model(robe)
    return lambda: RF.R[name]()[0]


def phased(f, dt):
    return lambda t: f(t + dt)


@cells("tide_grazer")
def grazer_cells():
    box = ((-24, 20), (0, 24), (-22, 24))
    out = []
    for a in ("idle", "walk", "graze"):
        out.append(Cell(a, [(model_fn("tide_grazer"), (6, 0, -4), one("tide_grazer", a)),
                            (model_fn("tide_grazer_baby"), (-14, 0, 10), phased(one("tide_grazer_baby", a), 0.4))], box, 7, True))
    return out


@cells("air_minnow")
def minnow_cells():
    box = ((-28, 28), (0, 38), (-24, 26))
    offs = [(0, 18, 0), (-14, 24, 8), (12, 26, 10), (-10, 10, -10), (14, 12, -6), (2, 30, -14), (-20, 16, 18), (22, 20, 20)]
    items = [(model_fn("air_minnow"), o, phased(one("air_minnow", "swim"), 0.13 * k)) for k, o in enumerate(offs)]
    return [Cell("swim (banc de 8)", items, box, 9)]


@cells("coralback_turtle")
def turtle_cells():
    box = ((-30, 30), (-2, 34), (-32, 22))
    T = lambda a: RF.A["coralback_turtle"]()[a]
    out = [Cell(a, [(model_fn("coralback_turtle"), (0, 0, 0), one("coralback_turtle", a))], box, 5.5, a != "swim")
           for a in ("idle", "walk", "swim", "rest")]
    story = lambda t: seq([(T("idle"), 1.0), (T("hide"), 2.0), (T("emerge"), 1.6)], t)
    out.append(Cell("hide puis emerge", [(model_fn("coralback_turtle"), (0, 0, 0), story)], box, 5.5, True))
    return out


@cells("mist_seahorse")
def seahorse_cells():
    box = ((-22, 22), (-2, 56), (-22, 20))
    out = [Cell(a, [(model_fn("mist_seahorse"), (0, 0, 0), one("mist_seahorse", a))], box, 5.5, True) for a in ("float", "move")]

    def coral():
        m = Model("_coral")
        b = m.bone("c")
        b.cube((-1, -2, -2), (2, 10, 2), (240, 110, 170), var=0.05)   # branche autour de laquelle la queue s'enroule
        b.cube((-3, -2, -4), (6, 2, 6), (200, 80, 140), var=0.05)
        m.paint()
        return [m]
    out.append(Cell("cling", [(model_fn("mist_seahorse"), (0, 0, 0), one("mist_seahorse", "cling"))], box, 5.5, True, coral))
    return out


@cells("lantern_jelly")
def jelly_cells():
    box = ((-24, 24), (-2, 36), (-16, 16))
    items = [(model_fn("lantern_jelly"), (0, 10, 0), one("lantern_jelly", "pulse")),
             (model_fn("lantern_jelly"), (-13, 2, 9), phased(one("lantern_jelly", "pulse"), 0.7)),
             (model_fn("lantern_jelly"), (13, 4, -9), phased(one("lantern_jelly", "pulse"), 1.3))]
    return [Cell("pulse", items, box, 7)]


@cells("rift_moray")
def moray_cells():
    box = ((-24, 24), (0, 24), (-26, 74))
    Mo = lambda a: RF.A["rift_moray"]()[a]
    story = lambda t: seq([(Mo("retract"), 0.9), (Mo("emerge"), 0.9), (Mo("idle"), 2.4), (Mo("bite"), 0.6), (Mo("idle"), 1.2),
                           (Mo("retract"), 0.6)], t)
    out = [Cell("emerge, idle, bite, retract", [(model_fn("rift_moray"), (0, 0, 0), story)], box, 6, True, lambda: [rock_hole()])]
    box2 = ((-30, 30), (0, 16), (-20, 56))
    out.append(Cell("swim", [(model_fn("rift_moray"), (0, 4, 0), one("rift_moray", "swim"))], box2, 4.5))
    return out


@cells("reef_angelfish")
def angel_cells():
    box = ((-30, 30), (-2, 24), (-16, 16))
    out = [Cell("swim (3 robes)", [(model_fn("reef_angelfish", r), ((r - 2) * 18, 2, (r - 2) * 4), phased(one("reef_angelfish", "swim"), 0.3 * r))
                                   for r in (1, 2, 3)], box, 7)]
    out.append(Cell("flop (hors de l'eau)", [(model_fn("reef_angelfish", r), ((r - 2) * 18, 0, (r - 2) * 4),
                                              phased(one("reef_angelfish", "flop"), 0.27 * r)) for r in (1, 2, 3)], box, 7, True))
    return out


# --------------------------------------------------------------------------- assemblage
def font(sz):
    from PIL import ImageFont
    return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", sz)


def frame(args):
    name, k = args
    cs = CELLS[name]()
    t = k / FPS
    imgs = []
    for c in cs:
        ms = build_models(c)
        imgs.append(render_cell(c, ms, t))
    return imgs


def make(name, out):
    cs = CELLS[name]()
    n = int(DUR * FPS)
    with Pool(4) as p:
        frames = p.map(frame, [(name, k) for k in range(n)])
    cols = min(3, len(cs))
    cw = [max(f[i].width for f in frames) for i in range(len(cs))]
    ch = [max(f[i].height for f in frames) for i in range(len(cs))]
    colw = [max(cw[i] for i in range(c, len(cs), cols)) for c in range(cols)]
    rows = (len(cs) + cols - 1) // cols
    rowh = [max(ch[i] for i in range(r * cols, min(len(cs), (r + 1) * cols))) + 40 for r in range(rows)]
    W = sum(colw) + 20 * (cols + 1)
    H = sum(rowh) + 10
    F = font(16)
    out_frames = []
    for imgs in frames:
        can = Image.new("RGBA", (W, H), BG + (255,))
        d = ImageDraw.Draw(can)
        for i, (c, im) in enumerate(zip(cs, imgs)):
            r, k = divmod(i, cols)
            x = 20 + sum(colw[:k]) + 20 * k
            y = 10 + sum(rowh[:r])
            can.alpha_composite(im, (x + (colw[k] - im.width) // 2, y + (rowh[r] - 40 - im.height) // 2))
            d.text((x + 6, y + rowh[r] - 32), c.title, font=F, fill=(210, 200, 235))
        out_frames.append(can.convert("RGB"))
    strip = Image.new("RGB", (W, H * 6))
    for i in range(6):
        strip.paste(out_frames[i * n // 6], (0, H * i))
    pal = strip.quantize(255, method=Image.Quantize.MEDIANCUT)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in out_frames]
    q[0].save(f"{out}/{name}.gif", save_all=True, append_images=q[1:], duration=int(1000 / FPS), loop=0, optimize=False)
    print(name, W, H, n)


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for name in (sys.argv[2:] or list(CELLS)):
        make(name, out)
