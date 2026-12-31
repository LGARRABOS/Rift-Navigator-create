# Premier jet des reperes des quartiers : bornes (quarter_post.bbmodel), emblemes des services (emblems.bbmodel) et socles ajoutes aux blocs de service.
# Textures dessinees ici, embarquees dans les .bbmodel ; ensuite, tout se retouche dans Blockbench. Depuis la racine :
# python blockbench/quarters/outil/signs.py
import base64, io, json, sys
from pathlib import Path
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "invasion/outil"))
from model import ROOT, SIDES, TEX, Model, uid  # noqa: E402

OUT = ROOT / "blockbench/quarters"


def grey(v, a=255):
    return (v, v, min(255, v + 4), a)


def cloth():
    """Toile claire, teintee par le jeu : plis verticaux, ourlets, losange au milieu."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = [214, 226, 238, 228, 210, 196][(x + (y // 7)) % 6]
            if y in (0, 15) or x in (0, 15):
                v = 150
            d = abs(x - 7.5) + abs(y - 7.5)
            if d < 5:
                v = 255 if d < 3.2 else 120
            im.putpixel((x, y), grey(v))
    return im


def crystal():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 255 - y * 5 - (36 if (x // 4) % 2 else 0)
            if x % 4 == 0:
                v = min(255, v + 40)
            if (x + 2 * y) % 13 == 0:
                v = 255
            im.putpixel((x, y), grey(v))
    return im


ICONS = {
    "salvage": ["................", "................", ".oooooooooooooo.", ".oOOOOoOOoOOOOo.", ".oOxxOoOOoOxxOo.", ".oooooooooooooo.", ".oOOOOOxxOOOOOo.", ".oOOOOxooxOOOOo.",
                ".oOOOOxooxOOOOo.", ".oOOOOOxxOOOOOo.", ".oOOOOOOOOOOOOo.", ".oooooooooooooo.", ".oOxxOoOOoOxxOo.", ".oooooooooooooo.", "................", "................"],
    "lookout": ["................", ".......oo.......", "......oOOo......", "......oOOo......", ".....oOOOoo.....", "....oOOOOooo....", "....oOOOOooo....", "....oOOOOooo....",
                "....oOOOOooo....", "...oOOOOOoooo...", "...oOOOOOoooo...", "..oOOOOOOooooo..", "..xxxxxxxxxxxx..", ".......OO.......", ".......oo.......", "................"],
    "repair": ["................", "....oooooooo....", "...oOOOOOOOOoo..", "...oOOOOOOOOooo.", "...oOOOOOOOOoo..", "....ooooooooo...", "......xoox......", "......xOox......",
               "......xOox......", "......xOox......", "......xOox......", "......xOox......", "......xOox......", "......xOox......", "......xxxx......", "................"],
    "trade": ["................", ".....oooooo.....", "...ooOOOOOOoo...", "..oOOOoooooOOo..", "..oOooOOOOooOo..", ".oOOoOOxxOOoOOo.", ".oOoOOxOOxOOoOo.", ".oOoOOxOOOOOoOo.",
              ".oOoOOOxxOOOoOo.", ".oOoOOOOOxOOoOo.", ".oOOoOxOOxOoOOo.", "..oOooOxxOooOo..", "..oOOOoooooOOo..", "...ooOOOOOOoo...", ".....oooooo.....", "................"],
    "growth": ["................", "..OOO...........", "..OoOOO....OOO..", "..OooOOO.OOOoO..", "...OooOO.OOooO..", "...OOooOOOooO...", "....OOoOOooOO...", "......OOoOO.....",
               ".......xx.......", ".......xx.......", ".......xx.......", ".......xx.......", "....ooooooooo...", "...oxxxxxxxxxo..", "..ooooooooooooo.", "................"],
    "forecast": ["................", ".......OO.......", ".......OO.......", "......OOOO......", "......OooO......", "..OOOOOooOOOOO..", "...OOooooooOO...", "....OOooooOO....",
                 "....OOooooOO....", "....OooooooO....", "...OOooOOooOO...", "...OoOOOOOOoO...", "..OOOO....OOOO..", "..OO........OO..", "................", "................"],
    "healing": ["................", "................", "...ooo....ooo...", "..oOOOo..oooxo..", ".oOOOOOooooooxo.", ".oOOOOOOoooooxo.", ".oOOOOOOoooooxo.", ".oOOOOOOoooooxo.",
                "..oOOOOOooooxo..", "...oOOOOoooxo...", "....oOOOooxo....", ".....oOOoxo.....", "......oOxo......", ".......oo.......", "................", "................"],
    "ore": ["................", "....oooooo......", "..ooOOOOOOoo....", "..xxxxxooOOOo...", ".......xxoOOOo..", "........xxoOOo..", ".......xOOxoOOo.", "......xOOx.xoOo.",
            ".....xOOx..xoOo.", "....xOOx...xoOo.", "...xOOx....xoOo.", "..xOOx......xo..", "..xOx.......xo..", "...x............", "................", "................"],
    "meal": ["....O....O......", "...O....O..O....", "...O....O...O...", "....O....O..O...", ".....O....O.....", "................", ".oooooooooooooo.", ".oOOOOOOOOOOOOo.",
             ".xooooooooooooox", "..oOOOOOOOOooo..", "..oOOOOOOOoooo..", "...oOOOOOoooo...", "....oOOOoooo....", ".....xxxxxx.....", "....xxxxxxxx....", "................"],
    "store": ["................", ".......oo.......", ".....ooOOoo.....", "...ooOOOOOOoo...", ".ooOOOOOOOOOOoo.", ".xxxxxxxxxxxxxx.", "..OO........OO..", "..OO.oooooo.OO..",
              "..OO.oOOOOo.OO..", "..OO.oOxxOo.OO..", "..OO.oOOOOo.OO..", "..OOooooooooOO..", "..OOoOOooOOoOO..", "..OOoOxooxOoOO..", ".oooooooooooooo.", "................"],
    "timber": ["................", "........oo......", ".......oOOo.....", "......oOOOOo....", ".....oOOOOOOo...", ".....oOOOOOOOo..", "......oOOOOOo...", "......xOOOOo....",
               ".....xOxooo.....", "....xOx..o......", "...xOx..........", "..xOx...........", ".xOx............", ".xx.............", "................", "................"]}


def icon(rows):
    im = Image.new("RGBA", (16, 16))
    solid = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and rows[y][x] != "."
    for y in range(16):
        for x in range(16):
            if solid(x, y):
                im.putpixel((x, y), grey({"O": 255, "o": 188, "x": 112}[rows[y][x]]))
            elif any(solid(x + a, y + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), (20, 14, 26, 255))
    return im


def packed(im):
    data = io.BytesIO()
    im.save(data, "PNG")
    return "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()


def embed(path, images):
    """Textures nouvelles : le dessin est dans le .bbmodel, l'export le copie."""
    doc = json.loads(path.read_text(encoding="utf-8"))
    for t in doc["textures"]:
        if t["name"].removesuffix(".png") in images:
            t["source"] = packed(images[t["name"].removesuffix(".png")])
    path.write_text(json.dumps(doc), encoding="utf-8")


def tint(model, index, start):
    for c in model.cubes[start:]:
        for face in c["faces"].values():
            face["tint"] = index


def post():
    for n, im in (("quarter_pennant", cloth()), ("quarter_glass", crystal())):
        im.save(TEX / f"{n}.png")
    m = Model("quarters", "quarter_post", ["polished_rift_slate", "machine/casing_dark", "machine/brass", "rift_log", "quarter_pennant", "quarter_glass"])
    m.cube("lower", "socle", "polished_rift_slate", [2, 0, 2], [14, 3, 14])
    m.cube("lower", "marche", "polished_rift_slate", [3.5, 3, 3.5], [12.5, 6, 12.5])
    m.cube("lower", "bague", "machine/brass", [4.5, 6, 4.5], [11.5, 7.5, 11.5])
    m.cube("lower", "fut", "machine/casing_dark", [5.5, 7.5, 5.5], [10.5, 16, 10.5])
    m.cube("upper", "fut", "machine/casing_dark", [6, 0, 6], [10, 19, 10])
    m.cube("upper", "bague", "machine/brass", [5.4, 15, 5.4], [10.6, 16.5, 10.6])
    m.cube("upper", "traverse", "rift_log", [7, 16.8, -4], [9, 18.8, 20])
    for z in (-4.8, 19.6):
        m.cube("upper", "embout", "machine/brass", [6.5, 16.3, z], [9.5, 19.3, z + 1.2])
    m.cube("upper", "coupelle", "machine/brass", [5, 19, 5], [11, 20.5, 11])
    for x, z in ((5, 5), (10, 5), (5, 10), (10, 10)):
        m.cube("upper", "griffe", "machine/brass", [x, 20.5, z], [x + 1, 24, z + 1])
    for name, cuts in (("whole", ((0, 7, 3),)), ("torn", ((0, 3, 9), (3, 5, 6), (5, 7, 11)))):
        for z in (-3.2, 12.2):
            for a, b, low in cuts:
                start = len(m.cubes)
                faces = {s: {"uv": [a * 16 / 7, 0, b * 16 / 7, (16.8 - low) * 16 / 13.8], "texture": 4 if s in ("east", "west") else None} for s in SIDES}
                m.add(name, "fanion", [7.6, low, z + a], [8.4, 16.8, z + b], faces, None, 4)
                tint(m, 0, start)
            if name == "whole":
                # pointe du fanion
                for i in range(3):
                    start = len(m.cubes)
                    m.add(name, "pointe", [7.6, 3 - (i + 1) * 1.2, z + 1 + i], [8.4, 3 - i * 1.2, z + 6 - i],
                          {s: {"uv": [2, 1, 14, 3], "texture": 4 if s in ("east", "west", "down") else None} for s in SIDES}, None, 4)
                    tint(m, 0, start)
    start = len(m.cubes)
    m.cube("upper", "cristal", "quarter_glass", [6, 21, 6], [10, 29, 10], None, 15)
    m.cube("upper", "pointe", "quarter_glass", [7, 29, 7], [9, 31.5, 9], None, 15)
    m.cube("upper", "eclat", "quarter_glass", [6.6, 20.5, 6.6], [9.4, 25.5, 9.4], ("y", 45, [8, 20.5, 8]), 15)
    tint(m, 1, start)
    m.save()


def ledger():
    """Registre de l'entrepot : pupitre du magasinier, grand livre ouvert et lampe."""
    m = Model("quarters", "warehouse_ledger", ["dusk_planks", "dusk_log", "machine/brass", "airship_canvas_0", "quarter_glass", "rift_planks"])
    m.cube("base", "coffre", "dusk_planks", [2, 1, 3], [14, 11, 13])
    for x in (1.4, 12.6):
        for z in (2.4, 11.6):
            m.cube("base", "montant", "dusk_log", [x, 1, z], [x + 2, 11.6, z + 2])
    m.cube("base", "plinthe", "machine/brass", [1.8, 2, 2.8], [14.2, 3, 13.2])
    m.cube("base", "plateau", "rift_planks", [0.5, 11.6, 1.5], [15.5, 13, 14.5])
    m.cube("base", "poignee", "machine/brass", [6.5, 7, 2.4], [9.5, 8, 3])
    m.cube("base", "couverture", "dusk_planks", [2.4, 13, 3.6], [13.6, 13.5, 11.4])
    for x in (2.8, 8.2):
        m.cube("base", "pages", "airship_canvas_0", [x, 13.5, 4], [x + 5, 14.4, 11])
    m.cube("base", "signet", "machine/brass", [7.7, 13.5, 3.2], [8.3, 14.6, 11.6])
    m.cube("base", "pied", "machine/brass", [12.6, 13, 11.8], [14.4, 14, 13.6])
    m.cube("base", "bras", "machine/brass", [13.2, 14, 12.4], [13.8, 18, 13])
    start = len(m.cubes)
    m.cube("on", "lampe", "quarter_glass", [12.3, 18, 11.5], [14.7, 21, 13.9], None, 15)
    m.cube("off", "lampe", "quarter_glass", [12.3, 18, 11.5], [14.7, 21, 13.9])
    tint(m, 0, start)
    m.save()
    plinth("warehouse_ledger")


def emblems():
    m = Model("quarters", "emblems", ["quarter_glass"])
    for i in range(len(ICONS)):
        m.add("emblems", list(ICONS)[i], [i * 18 - 16, 0, 8], [i * 18, 16, 8], {s: {"uv": [0, 0, 16, 16], "texture": i if s in ("north", "south") else None} for s in SIDES}, None, 15)
    m.textures = ["quarter_glass"] * len(ICONS)
    m.save()
    path = OUT / "emblems.bbmodel"
    doc = json.loads(path.read_text(encoding="utf-8"))
    while len(doc["textures"]) < len(ICONS):
        doc["textures"].append({**doc["textures"][-1], "id": str(len(doc["textures"]))})
    for t, (name, rows) in zip(doc["textures"], ICONS.items()):
        t.update(name=f"emblem_{name}.png", uuid=uid("emblem", name), source=packed(icon(rows)))
    path.write_text(json.dumps(doc), encoding="utf-8")


def plinth(name):
    """Socle commun : dalle sombre, coins de laiton, filet de lumiere a la couleur du quartier. Ajoute une seule fois."""
    path = OUT / f"{name}.bbmodel"
    doc = json.loads(path.read_text(encoding="utf-8"))
    if any(g["name"] == "socle" for g in doc["groups"]):
        return
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    used = ["polished_rift_slate", "machine/brass", "quarter_glass"]
    m = Model("quarters", name + "_socle", names + [u for u in used if u not in names])
    a, b = -5, 21
    m.cube("socle", "dalle", "polished_rift_slate", [a, 0, a], [b, 1, b])
    for x in (a - 0.5, b - 3.5):
        for z in (a - 0.5, b - 3.5):
            m.cube("socle", "coin", "machine/brass", [x, 0, z], [x + 4, 1.6, z + 4])
    start = len(m.cubes)
    for p, q in (([a + 4, a + 1], [b - 4, a + 2]), ([a + 4, b - 2], [b - 4, b - 1]), ([a + 1, a + 4], [a + 2, b - 4]), ([b - 2, a + 4], [b - 1, b - 4])):
        m.cube("socle", "filet", "quarter_glass", [p[0], 0.9, p[1]], [q[0], 1.25, q[1]], None, 15)
    tint(m, 0, start)
    m.save()
    extra_path = OUT / f"{name}_socle.bbmodel"
    extra = json.loads(extra_path.read_text(encoding="utf-8"))
    extra_path.unlink()
    doc["elements"] += extra["elements"]
    doc["groups"] += extra["groups"]
    doc["outliner"] += extra["outliner"]
    doc["textures"] += extra["textures"][len(names):]
    for i, t in enumerate(doc["textures"]):
        t["id"] = str(i)
    path.write_text(json.dumps(doc), encoding="utf-8")


def stack():
    """Le bois coupe du dixieme quartier : une pile qui monte, sur un chevalet."""
    m = Model("quarters", "timber_stack", ["rift_log", "rift_log_top", "rift_planks", "machine/brass"])
    for x in (0.5, 13.5):
        m.cube("base", "montant", "rift_planks", [x, 1, 6.5], [x + 2, 22, 9.5])
        m.cube("base", "ferrure", "machine/brass", [x - 0.3, 20, 6.2], [x + 2.3, 21.5, 9.8])
    for z in (2, 12):
        m.cube("base", "longeron", "rift_planks", [0, 1, z], [16, 2.5, z + 2])

    def log(group, x, y, r=4.4):
        start = len(m.cubes)
        m.cube(group, "buche", "rift_log", [x, y, -2], [x + r, y + r, 18])
        for side in ("north", "south"):
            m.cubes[start]["faces"][side] = {"uv": [0, 0, 16, 16], "texture": 1}
    for x in (2.7, 8.6):
        log("s1", x, 2.5)
        log("s2", x, 2.5)
        log("s3", x, 2.5)
    log("s2", 5.7, 6.9)
    for x in (3.0, 8.4):
        log("s3", x, 6.9)
        log("s3", x + (0.4 if x < 5 else -0.4), 11.3)
    log("s3", 5.8, 15.7)
    m.save()


if __name__ == "__main__":
    post()
    emblems()
    if not (OUT / "timber_stack.bbmodel").exists():
        stack()
    for name in ("salvage_crates", "watch_bell", "craftsmen_bench", "barter_counter", "observatory_eyepiece", "healing_crystal", "common_pot", "timber_stack"):
        plinth(name)
