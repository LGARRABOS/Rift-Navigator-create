"""Effets du Gardien réactivé (boss EX), bleu électrique #78D2FF (26 décembre 2026, commande du fil des donjons).

    python3 guardian_ex_fx.py [racine du dépôt]

Écrit dans blockbench/dungeons/effets_boss/ :
  particle/electric_spark_0..5.png   étincelle, 8 px, 6 images de la naissance à l'extinction
  effect/quake_wave.png              crête de l'onde au sol, 64 x 48, 4 images empilées, raccordable à gauche et à droite
  effect/grasp_beam.png              trait d'énergie, 32 x 16, 4 images empilées, raccordable à gauche et à droite
  effect/electric_arc.png            arc qui court, 64 x 32, 4 images empilées, raccordable à gauche et à droite
  effect/reactivated_shell.png       coque quand il est intouchable, 64 x 64, raccordable, fond noir (rendu additif)
et dans blockbench/creatures/textures/ : petrified_root_spike_blue.png et petrified_root_spike_blue_glow.png
(même UV que petrified_root_spike, seules les parties lumineuses passent au bleu).
Pixel art : teintes franches, alpha 0 ou 255 sauf les bords du trait et l'extinction de l'étincelle.
"""
import math, os, random, sys
import numpy as np
from PIL import Image

E = (120, 210, 255)                 # #78D2FF, teinte de référence du jeu
EW, EL, ED, EDD = (240, 252, 255), (180, 232, 255), (50, 128, 220), (22, 54, 130)
S1, S2, S3, SD = (122, 132, 125), (98, 108, 112), (76, 85, 93), (57, 64, 73)


def sprite(rows, pal, alpha=255):
    im = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in pal:
                im.putpixel((x, y), pal[ch] + (alpha,))
    return im


SPARKS = [
    ["........", "........", "...W....", "..WWW...", "...W....", "........", "........", "........"],
    ["...L....", "...W....", ".L.W..L.", "..WWW...", "LWWWWWL.", "..WWW...", ".L.W..L.", "...L...."],
    ["...E....", "....L...", "E..W..E.", "..LWW...", ".EWWWLE.", "...WL...", ".E..W.E.", "....E..."],
    ["....E...", "........", ".E.L....", "...WL.E.", "..LW....", ".E..L...", "......E.", "...E...."],
    ["........", ".....D..", "..E.....", "...L....", "....E...", ".D......", "......D.", "........"],
    ["........", "........", "...D....", "........", ".....D..", "........", "..D.....", "........"],
]
PAL = {"W": EW, "L": EL, "E": E, "D": ED}


def zigzag(rng, W, y0, amp, step=4):
    """Points d'un éclair qui traverse la largeur et revient à y0 aux deux bords (raccordable)."""
    pts = [(0, y0)]
    x = 0
    while x < W - step:
        x += rng.randint(step - 1, step + 2)
        x = min(x, W - step)
        pts.append((x, y0 + rng.randint(-amp, amp)))
    pts.append((W, y0))
    return pts


def draw_line(px, W, H, a, b, col, thick=1):
    (x0, y0), (x1, y1) = a, b
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n); y = round(y0 + (y1 - y0) * i / n)
        for dx in range(-(thick // 2), thick - thick // 2):
            for dy in range(-(thick // 2), thick - thick // 2):
                xx, yy = (x + dx) % W, y + dy
                if 0 <= yy < H:
                    px[xx, yy] = col


def quake_wave():
    W, H = 64, 48
    sheet = Image.new("RGBA", (W, H * 4), (0, 0, 0, 0))
    rng = random.Random(4)
    rocks = []
    x = 0
    while x < W:
        w = rng.randint(6, 12)
        rocks.append((x, w, rng.randint(10, 26)))
        x += w - rng.randint(0, 2)
    for f in range(4):
        rise = [0.55, 0.9, 1.0, 0.8][f]
        im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        px = im.load()
        for (x0, w, h) in rocks:   # blocs de dalle soulevés, arêtes claires à gauche
            top = int(H - 12 - h * rise)
            for xx in range(x0, x0 + w):
                for yy in range(top, H):
                    c = S2 if (xx - x0) > 1 else S1
                    if yy == top:
                        c = S1
                    if (xx - x0) == w - 1:
                        c = S3
                    if (xx * 7 + yy * 3) % 17 == 0:
                        c = SD
                    px[xx % W, yy] = c + (255,)
        for yy in range(H - 12, H):   # bas plein : terre et dalles brisées
            for xx in range(W):
                c = S3 if (xx + 2 * yy) % 7 else SD
                if yy == H - 12:
                    c = S2
                px[xx, yy] = c + (255,)
        r2 = random.Random(f * 13 + 1)   # arcs bleus qui courent sur la crête
        pts = zigzag(r2, W, H - 14 - int(10 * rise), 5, 5)
        for a, b in zip(pts, pts[1:]):
            draw_line(px, W, H, a, b, ED + (255,), 2)
        for a, b in zip(pts, pts[1:]):
            draw_line(px, W, H, a, b, (EW if f == 2 else EL) + (255,), 1)
        for _ in range(6):
            x, y = r2.randrange(W), r2.randrange(4, H - 16)
            if px[x, y][3] == 0:
                px[x, y] = E + (255,)
        sheet.paste(im, (0, f * H))
    return sheet


def grasp_beam():
    W, H = 32, 16
    sheet = Image.new("RGBA", (W, H * 4), (0, 0, 0, 0))
    for f in range(4):
        im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        px = im.load()
        rng = random.Random(f * 7 + 3)
        c = H // 2
        for x in range(W):   # gaine : deux paliers d'alpha, coeur plein
            w = 3 + (1 if (x + f * 3) % 8 < 4 else 0)
            for y in range(c - w, c + w):
                d = abs(y + 0.5 - c)
                px[x, y] = (E + (110,)) if d > 2 else (EL + (200,)) if d > 1 else (EW + (255,))
        pts = zigzag(rng, W, c, 4, 4)   # filament qui s'enroule autour du coeur
        for a, b in zip(pts, pts[1:]):
            draw_line(px, W, H, a, b, EW + (255,), 1)
        for _ in range(4):
            x, y = rng.randrange(W), rng.choice((1, 2, H - 3, H - 2))
            px[x, y] = EL + (255,)
        sheet.paste(im, (0, f * H))
    return sheet


def electric_arc():
    W, H = 64, 32
    sheet = Image.new("RGBA", (W, H * 4), (0, 0, 0, 0))
    for f in range(4):
        im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        px = im.load()
        rng = random.Random(f * 31 + 9)
        main = zigzag(rng, W, H // 2, 9, 5)
        for a, b in zip(main, main[1:]):
            draw_line(px, W, H, a, b, ED + (255,), 3)
        for a, b in zip(main, main[1:]):
            draw_line(px, W, H, a, b, EL + (255,), 2)
        for a, b in zip(main, main[1:]):
            draw_line(px, W, H, a, b, EW + (255,), 1)
        for _ in range(3):   # branches
            i = rng.randrange(1, len(main) - 2)
            p = main[i]
            q = (p[0] + rng.randint(-6, 6), p[1] + rng.choice((-1, 1)) * rng.randint(5, 10))
            draw_line(px, W, H, p, q, E + (255,), 1)
        sheet.paste(im, (0, f * H))
    return sheet


def reactivated_shell():
    S = 64
    rng = random.Random(21)
    pts = [(rng.uniform(0, S), rng.uniform(0, S)) for _ in range(11)]
    shade = [rng.choice((0, 1, 1, 2)) for _ in pts]
    LV = [(0, 0, 0), (8, 22, 46), (16, 44, 86), (40, 100, 170), (120, 210, 255), (230, 248, 255)]
    im = Image.new("RGBA", (S, S), (0, 0, 0, 255))
    px = im.load()
    for y in range(S):
        for x in range(S):
            ds = sorted((math.hypot(min(abs(x + 0.5 - a), S - abs(x + 0.5 - a)), min(abs(y + 0.5 - b), S - abs(y + 0.5 - b))), i)
                        for i, (a, b) in enumerate(pts))
            edge = ds[1][0] - ds[0][0]
            i = ds[0][1]
            if edge < 0.9:
                c = LV[4]
            elif edge < 2.0:
                c = LV[3]
            else:
                c = LV[shade[i]]
            px[x, y] = c + (255,)
    # éclairs qui courent sur la coque (raccordables)
    for k, y0 in enumerate((10, 41)):
        r = random.Random(k + 50)
        z = zigzag(r, S, y0, 6, 5)
        for a, b in zip(z, z[1:]):
            draw_line(px, S, S, a, b, LV[5] + (255,), 1)
    return im


def blue_root(src_tex, src_glow):
    tex = np.array(Image.open(src_tex).convert("RGBA")).astype(np.int32)
    glow = np.array(Image.open(src_glow).convert("RGBA")).astype(np.int32)
    lit = glow[..., 3] > 0
    lum = (glow[..., :3].mean(axis=2) / 255.0)
    ramp = np.array([ED, E, EL])
    idx = np.clip((lum * 3).astype(int), 0, 2)
    col = ramp[idx]
    g2 = glow.copy(); g2[lit, :3] = col[lit]
    t2 = tex.copy(); t2[lit, :3] = col[lit]
    return Image.fromarray(t2.astype(np.uint8), "RGBA"), Image.fromarray(g2.astype(np.uint8), "RGBA")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..")
    fx = os.path.join(repo, "blockbench", "dungeons", "effets_boss")
    part, eff = os.path.join(fx, "particle"), os.path.join(fx, "effect")
    tex = os.path.join(repo, "blockbench", "creatures", "textures")
    for d in (part, eff, tex):
        os.makedirs(d, exist_ok=True)
    for i, r in enumerate(SPARKS):
        sprite(r, PAL, 255 if i < 4 else 170).save(os.path.join(part, f"electric_spark_{i}.png"))
    quake_wave().save(os.path.join(eff, "quake_wave.png"))
    grasp_beam().save(os.path.join(eff, "grasp_beam.png"))
    electric_arc().save(os.path.join(eff, "electric_arc.png"))
    reactivated_shell().save(os.path.join(eff, "reactivated_shell.png"))
    here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "textures")
    t, g = blue_root(os.path.join(here, "petrified_root_spike.png"), os.path.join(here, "petrified_root_spike_glow.png"))
    t.save(os.path.join(tex, "petrified_root_spike_blue.png")); g.save(os.path.join(tex, "petrified_root_spike_blue_glow.png"))


if __name__ == "__main__":
    main()
