# Gamme decorative de Rift Navigator : textures 16x16 et scenes d'apercu (.bbmodel).
# Lancer depuis blockbench/deco : python -I deco.py
import base64, io, json, random, uuid
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent
TEX = HERE / "textures"
TEX.mkdir(exist_ok=True)

def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

# Palettes reprises des blocs existants
CRY = [hx(c) for c in ("3e1462", "602496", "8a3ec8", "b468ec", "dea8ff", "fae4ff")]
BRASS_EDGE = dict(hi=hx("ffeb8c"), mid=hx("f7cb6c"), lo=hx("cea05a"), sh=hx("9e6947"), dk=hx("724731"), cn=hx("592424"))
BRASS = [hx(c) for c in ("724731", "9e6947", "bf8e55", "cea05a", "d7aa5e", "e4b763", "f7cb6c", "ffeb8c")]
DARK = [hx(c) for c in ("291a0c", "301e0e", "3a2411", "442b15", "492f17", "4f3218", "53381a")]
# Pierre de faille : palette du terrain de The Rift (blockbench/terrain/terrain.py ; fusion decidee par Luc le
# 20 decembre 2026). Pierre, polie et briques sont reprises telles quelles de la planche du terrain.
STONE = [hx(c) for c in ("2e263c", "423854", "544968", "625678", "74688c", "867aa0")]
TERRAIN = HERE.parent / "terrain" / "textures"
CLEAR = (0, 0, 0, 0)

def new():
    return Image.new("RGBA", (16, 16), CLEAR)

def rnd(seed):
    return random.Random(seed)

def noise_fill(im, pal, seed, weights=None, box=(0, 0, 16, 16)):
    r = rnd(seed)
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            im.putpixel((x, y), r.choices(pal, weights=weights)[0])

def save(im, name):
    im.save(TEX / f"{name}.png")
    return name

def brass_frame(im, inner=None):
    """Cadre de laiton facon boitier de Create (bord 2 px)."""
    e = BRASS_EDGE
    for i in range(16):
        im.putpixel((i, 0), e["sh"]); im.putpixel((0, i), e["sh"])
        im.putpixel((i, 15), e["dk"]); im.putpixel((15, i), e["dk"])
    for i in range(1, 15):
        im.putpixel((i, 1), e["hi"] if i % 5 else e["mid"]); im.putpixel((1, i), e["hi"] if i % 6 else e["mid"])
        im.putpixel((i, 14), e["lo"] if i % 3 else e["mid"]); im.putpixel((14, i), e["lo"] if i % 4 else e["mid"])
    for p in ((0, 15), (15, 0)):
        im.putpixel(p, e["cn"])
    im.putpixel((0, 0), e["dk"]); im.putpixel((15, 15), e["cn"])

# ---------------------------------------------------------------- pierre
def from_terrain(src, name):
    return save(Image.open(TERRAIN / f"{src}.png").convert("RGBA"), name)

def riftstone():
    return from_terrain("pierre_de_faille", "riftstone")

def bevel(im, pal, box, seed):
    x0, y0, x1, y1 = box
    noise_fill(im, pal[2:4], seed, [3, 2], (x0, y0, x1, y1))
    for x in range(x0, x1):
        im.putpixel((x, y0), pal[4]); im.putpixel((x, y1 - 1), pal[1])
    for y in range(y0, y1):
        im.putpixel((x0, y), pal[4]); im.putpixel((x1 - 1, y), pal[1])
    im.putpixel((x1 - 1, y0), pal[3]); im.putpixel((x0, y1 - 1), pal[2])

def polished():
    im = new(); bevel(im, STONE, (0, 0, 16, 16), 21)
    for x in range(1, 15):
        for y in range(1, 15):
            if (x + y) % 7 == 0 and 3 < x < 13:
                im.putpixel((x, y), STONE[3])
    return save(im, "polished_riftstone")

def bricks(name, seed, small=False):
    im = new(); noise_fill(im, [STONE[0]], 0)
    h = 4
    for row in range(4):
        off = 0 if row % 2 == 0 else (4 if small else 8)
        w = 8 if small else 16
        for bx in range(-w, 16 + w, w):
            x0 = bx + off
            box = (max(0, x0), row * h, min(16, x0 + w - 1), row * h + h - 1)
            if box[2] - box[0] >= 1:
                bevel(im, STONE, box, seed + row * 31 + bx)
    return save(im, name)

def chiseled():
    im = new(); bevel(im, STONE, (0, 0, 16, 16), 41)
    for i in range(2, 14):  # cadre interieur grave
        for p in ((i, 2), (2, i)):
            im.putpixel(p, STONE[0])
        for p in ((i, 13), (13, i)):
            im.putpixel(p, STONE[4])
    noise_fill(im, STONE[1:3], 42, None, (3, 3, 13, 13))
    glow = new()
    rune = [(8, 4), (7, 5), (9, 5), (6, 6), (10, 6), (5, 7), (11, 7), (5, 8), (11, 8), (6, 9), (10, 9), (7, 10), (9, 10), (8, 11),
            (8, 6), (8, 7), (8, 8), (8, 9), (7, 8), (9, 7)]
    for (x, y) in rune:
        im.putpixel((x, y), CRY[0])
        glow.putpixel((x, y), CRY[4] if (x, y) in ((8, 7), (8, 8)) else CRY[3])
    for p in ((3, 3), (12, 3), (3, 12), (12, 12)):
        glow.putpixel(p, CRY[2])
    save(glow, "chiseled_riftstone_glow")
    return save(im, "chiseled_riftstone")

def pillar():
    side = new()
    for x in range(16):
        c = STONE[4] if x in (0, 1) else STONE[1] if x in (14, 15) else STONE[2 + (x % 4 == 2)]
        for y in range(16):
            side.putpixel((x, y), c)
    r = rnd(51)
    for _ in range(14):
        side.putpixel((r.randrange(2, 14), r.randrange(16)), STONE[2])
    for x in range(16):  # bagues
        side.putpixel((x, 0), STONE[4]); side.putpixel((x, 15), STONE[0])
    top = new(); bevel(top, STONE, (0, 0, 16, 16), 52)
    for x in range(4, 12):
        for y in range(4, 12):
            top.putpixel((x, y), STONE[1] if (x in (4, 11) or y in (4, 11)) else STONE[3])
    save(top, "riftstone_pillar_top")
    return save(side, "riftstone_pillar")

def veined():
    base = Image.open(TEX / "riftstone_bricks.png").copy()
    glow = new()
    path = [(2, 0), (3, 1), (3, 2), (4, 3), (5, 4), (5, 5), (6, 6), (7, 7), (8, 7), (9, 8), (9, 9), (10, 10), (11, 11), (11, 12), (12, 13), (13, 14), (13, 15),
            (6, 5), (7, 4), (8, 3), (9, 9 - 7), (11, 8), (12, 8), (13, 7), (14, 7), (15, 6)]
    for i, (x, y) in enumerate(path):
        base.putpixel((x, y), CRY[0])
        glow.putpixel((x, y), CRY[4] if i % 5 == 0 else CRY[3])
    save(glow, "veined_riftstone_bricks_glow")
    return save(base, "veined_riftstone_bricks")

# ---------------------------------------------------------------- laiton
def hull_plating():
    """Deux toles horizontales qui se chevauchent, une ligne de rivets sous chaque joint."""
    im = new()
    for row, y0 in enumerate((0, 8)):
        noise_fill(im, BRASS[2:5], 61 + row, [2, 3, 3], (0, y0, 16, y0 + 8))
        for x in range(16):
            im.putpixel((x, y0), BRASS[7]); im.putpixel((x, y0 + 1), BRASS[5])
            im.putpixel((x, y0 + 7), BRASS[0]); im.putpixel((x, y0 + 6), BRASS[1])
        seam = 5 if row == 0 else 11  # joint vertical decale
        for y in range(y0 + 1, y0 + 7):
            im.putpixel((seam, y), BRASS[0]); im.putpixel((seam + 1, y), BRASS[6])
        for x in range(1, 16, 4):  # rivets
            if abs(x - seam) > 1:
                im.putpixel((x, y0 + 3), BRASS[7]); im.putpixel((x, y0 + 4), BRASS[1])
    return save(im, "brass_hull_plating")

def engraved_brass():
    im = Image.open(HERE.parent / "ref/assets/create/textures/block/brass_block.png").convert("RGBA").copy()
    glow = new()
    groove = [(x, 7) for x in range(3, 13)] + [(x, 8) for x in range(3, 13)] + [(7, y) for y in range(3, 13)] + [(8, y) for y in range(3, 13)]
    ring = [(5, 5), (10, 5), (5, 10), (10, 10), (6, 4), (9, 4), (4, 6), (11, 6), (4, 9), (11, 9), (6, 11), (9, 11)]
    for p in groove + ring:
        im.putpixel(p, DARK[1])
    for p in groove:
        glow.putpixel(p, CRY[4] if p[0] in (7, 8) and p[1] in (7, 8) else CRY[3])
    for p in ring:
        glow.putpixel(p, CRY[2])
    save(glow, "engraved_brass_glow")
    return save(im, "engraved_brass")

def brass_pillar():
    side = new()
    for x in range(16):
        for y in range(16):
            c = BRASS[7] if x == 0 else BRASS[0] if x == 15 else BRASS[3 + ((x + y // 4) % 3)]
            side.putpixel((x, y), c)
    glow = new()
    for y in range(16):
        side.putpixel((5, y), DARK[1]); side.putpixel((10, y), DARK[1])
        for x in range(6, 10):
            c = CRY[2 + ((x + y) % 3)] if x in (7, 8) else CRY[1]
            side.putpixel((x, y), c); glow.putpixel((x, y), c)
    for x in range(16):  # bagues aux extremites
        for y in (0, 15):
            side.putpixel((x, y), BRASS[6] if y == 0 else BRASS[1]); glow.putpixel((x, y), CLEAR)
    top = new(); brass_frame(top)
    noise_fill(top, DARK[2:6], 71, None, (2, 2, 14, 14))
    tglow = new()
    for x in range(5, 11):
        for y in range(5, 11):
            if abs(x - 7.5) + abs(y - 7.5) <= 3.5:
                c = CRY[4] if abs(x - 7.5) + abs(y - 7.5) <= 1.5 else CRY[2]
                top.putpixel((x, y), c); tglow.putpixel((x, y), c)
    save(glow, "brass_crystal_pillar_glow"); save(tglow, "brass_crystal_pillar_top_glow")
    save(top, "brass_crystal_pillar_top")
    return save(side, "brass_crystal_pillar")

def grate():
    im = new(); brass_frame(im)
    for y in range(2, 14):
        for x in range(2, 14):
            if x % 3 == 1:
                im.putpixel((x, y), BRASS[5] if y % 4 else BRASS[3])
            elif y in (7, 8):
                im.putpixel((x, y), BRASS[4] if y == 7 else BRASS[1])
            else:
                im.putpixel((x, y), CLEAR)
    return save(im, "brass_grate")

# ---------------------------------------------------------------- cristal
def crystal_block():
    im = new(); r = rnd(81)
    # facettes : quelques losanges de teintes differentes
    centers = [(3, 3, 3), (11, 4, 2), (6, 10, 4), (13, 12, 3), (1, 13, 2), (9, 1, 1)]
    for y in range(16):
        for x in range(16):
            d = min(((abs(x - cx) + abs(y - cy)), i) for i, (cx, cy, _) in enumerate(centers))
            sh = centers[d[1]][2]
            v = max(0, sh - d[0] // 3)
            im.putpixel((x, y), CRY[1 + min(4, v)])
    for i in range(16):
        if r.random() < 0.6:
            im.putpixel((i, (i * 7) % 16), CRY[5])
    return save(im, "rift_crystal_block")

def glass():
    im = new()
    for x in range(16):
        for y in range(16):
            edge = x in (0, 15) or y in (0, 15)
            if edge:
                im.putpixel((x, y), BRASS[6] if (x == 0 or y == 0) else BRASS[1])
            else:
                im.putpixel((x, y), CRY[3][:3] + (70,))
    for i in range(3, 8):  # reflets
        im.putpixel((i, 10 - i), CRY[5][:3] + (170,)); im.putpixel((i + 5, 14 - i), CRY[4][:3] + (120,))
    for p in ((1, 1), (14, 1), (1, 14), (14, 14)):
        im.putpixel(p, BRASS[7])
    return save(im, "rift_glass")

def lamp(on):
    im = new(); brass_frame(im)
    pal = CRY[2:6] if on else [CRY[0], CRY[1], hx("4a2a66"), CRY[1]]
    for y in range(2, 14):
        for x in range(2, 14):
            if x in (2, 13) or y in (2, 13):
                im.putpixel((x, y), DARK[1])
            else:
                d = abs(x - 7.5) + abs(y - 7.5)
                im.putpixel((x, y), pal[3] if d < 2 else pal[2] if d < 4 else pal[1] if d < 6 else pal[0])
    for (x, y) in ((7, 3), (8, 3), (7, 12), (8, 12), (3, 7), (3, 8), (12, 7), (12, 8)):  # croisillon de laiton
        im.putpixel((x, y), BRASS[5])
    return save(im, "rift_lamp_on" if on else "rift_lamp")

def lantern():
    im = new()
    # cadre de laiton (rangee du haut), cristal (milieu), chaine
    noise_fill(im, BRASS[3:7], 91, None, (0, 0, 16, 4))
    for x in range(16):
        im.putpixel((x, 0), BRASS[7]); im.putpixel((x, 3), BRASS[1])
    for y in range(4, 12):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5) / 2
            im.putpixel((x, y), CRY[5] if d < 1.5 else CRY[4] if d < 3.5 else CRY[3] if d < 6 else CRY[2])
    for y in range(12, 16):
        for x in range(16):
            im.putpixel((x, y), (DARK[3] if (x + y) % 3 else DARK[1]) if x < 4 else CLEAR)
    return save(im, "rift_lantern")

# ---------------------------------------------------------------- scene .bbmodel
class Scene:
    def __init__(self, name):
        self.name = name; self.tex = {}; self.textures = []; self.elements = []

    def t(self, name, emissive=False):
        if name not in self.tex:
            png = (TEX / f"{name}.png").read_bytes()
            self.tex[name] = len(self.textures)
            self.textures.append({
                "uuid": str(uuid.uuid4()), "name": f"{name}.png", "id": name, "path": "",
                "source": "data:image/png;base64," + base64.b64encode(png).decode(),
                "width": 16, "height": 16, "uv_width": 16, "uv_height": 16,
                "render_mode": "default", "render_sides": "auto",
                "wrap_mode": "limited", "internal": True, "saved": False, "visible": True,
                "pbr_channel": "color", "particle": False, "use_as_default": False, "frame_time": 1,
            })
        return self.tex[name]

    def cube(self, ox, oz, frm, to, tex, top=None, inflate=0, emissive=False, name="cube", oy=0):
        """tex : texture des cotes ; top : texture du dessus et du dessous (sinon tex)."""
        a = [frm[0] + ox, frm[1] + oy, frm[2] + oz]; b = [to[0] + ox, to[1] + oy, to[2] + oz]
        x0, y0, z0 = frm; x1, y1, z1 = to
        side = self.t(tex, emissive); up = self.t(top or tex, emissive)
        uvs = {
            "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
            "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0],
        }
        faces = {f: {"uv": uv, "texture": up if f in ("up", "down") else side} for f, uv in uvs.items()}
        self.elements.append({
            "name": name, "box_uv": False, "rescale": False, "locked": False, "light_emission": 0,
            "render_order": "default", "allow_mirror_modeling": True, "from": a, "to": b, "autouv": 0, "color": 0,
            "inflate": inflate, "origin": [(a[i] + b[i]) / 2 for i in range(3)], "rotation": [0, 0, 0],
            "faces": faces, "type": "cube", "uuid": str(uuid.uuid4()),
        })

    def full(self, ox, oz, tex, top=None, glow=None, gtop=None):
        self.cube(ox, oz, (0, 0, 0), (16, 16, 16), tex, top)
        if glow:
            self.cube(ox, oz, (0, 0, 0), (16, 16, 16), glow, gtop or glow, inflate=0.02, emissive=True, name="glow")

    def slab(self, ox, oz, tex, top=None):
        self.cube(ox, oz, (0, 0, 0), (16, 8, 16), tex, top)

    def stairs(self, ox, oz, tex, top=None):
        self.cube(ox, oz, (0, 0, 0), (16, 8, 16), tex, top)
        self.cube(ox, oz, (0, 8, 8), (16, 16, 16), tex, top)

    def wall(self, ox, oz, tex, top=None):
        self.cube(ox, oz, (4, 0, 4), (12, 16, 12), tex, top)
        self.cube(ox, oz, (5, 0, 12), (11, 14, 16), tex, top)
        self.cube(ox, oz, (5, 0, 0), (11, 14, 4), tex, top)

    def pane(self, ox, oz, tex):
        self.cube(ox, oz, (7, 0, 0), (9, 16, 16), tex)
        self.cube(ox, oz, (0, 0, 7), (16, 16, 9), tex)

    def lantern(self, ox, oz, oy=0):
        self.cube(ox, oz, (4, 0, 4), (12, 2, 12), "brass_hull_plating", name="socle", oy=oy)
        self.cube(ox, oz, (5, 2, 5), (11, 9, 11), "rift_crystal_block", name="cristal", oy=oy)
        self.cube(ox, oz, (5, 2, 5), (11, 9, 11), "rift_crystal_block", inflate=0.02, emissive=True, name="glow", oy=oy)
        for (x, z) in ((4, 4), (11, 4), (4, 11), (11, 11)):
            self.cube(ox, oz, (x, 2, z), (x + 1, 9, z + 1), "brass_hull_plating", name="montant", oy=oy)
        self.cube(ox, oz, (4, 9, 4), (12, 11, 12), "brass_hull_plating", name="chapeau", oy=oy)
        self.cube(ox, oz, (6, 11, 6), (10, 12, 10), "brass_hull_plating", name="anneau", oy=oy)

    def write(self):
        data = {
            "meta": {"format_version": "5.0", "model_format": "free", "box_uv": False},
            "name": self.name, "model_identifier": "", "visible_box": [1, 1, 0],
            "resolution": {"width": 16, "height": 16}, "elements": self.elements,
            "outliner": [e["uuid"] for e in self.elements], "textures": self.textures,
        }
        (HERE / f"{self.name}.bbmodel").write_text(json.dumps(data), encoding="utf-8")


def main():
    riftstone(); from_terrain("pierre_de_faille_polie", "polished_riftstone")
    from_terrain("briques_de_faille", "riftstone_bricks"); bricks("small_riftstone_bricks", 35, small=True)
    chiseled(); pillar(); veined()
    hull_plating(); engraved_brass(); brass_pillar(); grate()
    crystal_block(); glass(); lamp(False); lamp(True)

    S = 24  # pas entre les pieces
    # Famille 1 : pierre de faille (une rangee par bloc de base, colonnes = bloc, dalle, escaliers, mur)
    s = Scene("gamme_pierre")
    for row, t in enumerate(["riftstone", "polished_riftstone", "riftstone_bricks", "small_riftstone_bricks"]):
        z = row * S
        s.full(0, z, t); s.slab(S, z, t); s.stairs(2 * S, z, t)
        if t != "polished_riftstone":
            s.wall(3 * S, z, t)
    z = 4 * S
    s.full(0, z, "chiseled_riftstone", "polished_riftstone", "chiseled_riftstone_glow", None)
    s.elements[-1]["faces"]["up"]["texture"] = None; s.elements[-1]["faces"]["down"]["texture"] = None
    s.full(S, z, "riftstone_pillar", "riftstone_pillar_top")
    s.full(2 * S, z, "veined_riftstone_bricks", None, "veined_riftstone_bricks_glow")
    s.write()

    # Famille 2 : laiton
    s = Scene("gamme_laiton")
    s.full(0, 0, "brass_hull_plating"); s.slab(S, 0, "brass_hull_plating"); s.stairs(2 * S, 0, "brass_hull_plating")
    s.full(0, S, "engraved_brass", None, "engraved_brass_glow")
    s.full(S, S, "brass_crystal_pillar", "brass_crystal_pillar_top", "brass_crystal_pillar_glow", "brass_crystal_pillar_top_glow")
    s.full(2 * S, S, "brass_grate"); s.slab(3 * S, S, "brass_grate")
    s.write()

    # Famille 3 : cristal et lumiere
    s = Scene("gamme_cristal")
    s.full(0, 0, "rift_crystal_block")
    s.full(S, 0, "rift_glass"); s.pane(2 * S, 0, "rift_glass")
    s.full(0, S, "rift_lamp"); s.full(S, S, "rift_lamp_on")
    s.lantern(2 * S, S)
    s.write()

    # Mise en situation : un petit coin de quai
    s = Scene("gamme_situation")
    B = (0, 0, 0); F = (16, 16, 16)
    for x in range(5):  # sol du quai
        for z in range(3):
            s.full(x * 16, z * 16, "polished_riftstone" if (x + z) % 2 else "riftstone_bricks")
    for x in (0, 4):  # piliers
        s.cube(x * 16, 32, B, F, "brass_crystal_pillar", "brass_crystal_pillar_top", oy=16)
        s.cube(x * 16, 32, B, F, "brass_crystal_pillar_glow", "brass_crystal_pillar_top_glow", inflate=0.02, oy=16)
        s.cube(x * 16, 32, B, F, "riftstone_pillar", "riftstone_pillar_top", oy=32)
        s.cube(x * 16, 32, B, F, "riftstone_pillar", "riftstone_pillar_top", oy=48)
    for x in (1, 2, 3):  # mur : briques, verre, bloc grave au centre
        s.cube(x * 16, 32, B, F, "veined_riftstone_bricks" if x == 3 else "riftstone_bricks", oy=16)
        if x == 3:
            s.cube(x * 16, 32, B, F, "veined_riftstone_bricks_glow", inflate=0.02, oy=16)
        s.cube(x * 16, 32, B, F, "rift_glass" if x != 2 else "chiseled_riftstone", "polished_riftstone", oy=32)
        if x == 2:
            s.cube(x * 16, 32, B, F, "chiseled_riftstone_glow", inflate=0.02, oy=32)
            s.elements[-1]["faces"]["up"]["texture"] = None; s.elements[-1]["faces"]["down"]["texture"] = None
        s.cube(x * 16, 32, B, F, "small_riftstone_bricks", oy=48)
    for x in range(5):  # corniche en toles de laiton
        s.cube(x * 16, 32, B, (16, 8, 16), "brass_hull_plating", oy=64)
    s.lantern(16, 8, oy=16); s.lantern(48, 8, oy=16)
    s.cube(32, 0, B, (16, 8, 16), "brass_grate", oy=16)
    s.cube(64, 0, B, F, "rift_lamp_on", oy=16)
    s.cube(0, 0, (0, 0, 8), (16, 8, 16), "brass_hull_plating", oy=16)
    s.cube(0, 0, (0, 8, 8), (16, 16, 16), "brass_hull_plating", oy=16)
    s.cube(0, 0, (0, 0, 0), (16, 8, 8), "brass_hull_plating", oy=16)
    s.write()

main()
