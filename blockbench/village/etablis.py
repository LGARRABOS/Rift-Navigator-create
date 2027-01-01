# Specialised benches (1 January 2027): starting tools of the castaway (item icons), textures of the navigation table and of the mechanic's bench.
# Run: python blockbench/village/etablis.py  -> blockbench/village/textures (and textures/item)
import numpy as np
from PIL import Image

from toile import OUT, hexes

LINE = hexes("180e24")[0]; STEEL = hexes("8c869e b9b4c8 e6e2ee"); BRASS = hexes("9e6947 d7aa5e ffeb8c"); WOOD = hexes("6b4134 8a583f"); CLOTH = hexes("b0a290 f6f1e4")
# heads over a diagonal handle; 1 to 3: steel from shade to light, b B Y: brass from shade to light
TOOLS = {"pickaxe": (12, """
................
.....33332......
....33322222....
.........2BY2...
..........YB12..
..........Bb21..
............212.
.............21.
.............21.
.............21.
.............21.
.............1..
"""), "axe": (12, """
................
........33......
.......3322.....
......33222BY...
.....332222BB2..
.....32222YB221.
.....3221.bb211.
.....321....11..
......1.........
"""), "shovel": (9, """
................
..........332...
.........33222..
.........322221.
.........222211.
........YB2211..
........BBb11...
"""), "hoe": (11, """
................
......333333....
.....33222222Y..
.....32.....BB..
.....1.....Bb...
""")}


def tool(name):
    """Salvaged tool in the style of the castaway's blade: steel head, brass collar, handle wrapped in sailcloth, dark outline."""
    end, head = TOOLS[name]; im = np.zeros((16, 16, 3), int); on = np.zeros((16, 16), bool)
    for k in range(1, end):
        for j, shade in ((14 - k, 1), (15 - k, 0)): im[j, k] = (CLOTH if k in (1, 4, 5) else WOOD)[shade]; on[j, k] = True
    ink = {**{str(i + 1): STEEL[i] for i in range(3)}, "b": BRASS[0], "B": BRASS[1], "Y": BRASS[2]}
    for j, row in enumerate(head.strip("\n").split("\n")):
        for i, c in enumerate(row):
            if c != ".": im[j, i] = ink[c]; on[j, i] = True
    pad = np.pad(on, 1); near = (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]) & ~on; im[near] = LINE
    return np.dstack([im, (on | near) * 255]).astype(np.uint8)


NIGHT = hexes("141a38 1d2750 2a3a6c 3c5088"); GOLD = hexes("8a5a2c d7aa5e ffeb8c"); RIFT = hexes("7a3cc4 b46cf0 e8c4ff"); SHEET = hexes("1b3550 24486a 2f5c84 9cc8dc e4f4f4"); BOX = hexes("2a2030 3e3044 56445a 6f5b70 8c7688")


def chart():
    """Night chart of the rift: isles, gold course from one anchor to the other, violet tear, gold frame."""
    rows = """
YYYYYYYYYYYYYYYY
Y.....3........Y
Y.22......2....Y
Y.233...2.222..Y
Y..2..y..2223..Y
Y....y.y..22...Y
Y...Y...y....3.Y
Y.3......y.....Y
Y.....v...y....Y
Y....vwv...y...Y
Y....vwwv..Yy..Y
Y.2...vwwv.....Y
Y222...vwv..22.Y
Y232....v..2232Y
Y.2...3.....22.Y
YYYYYYYYYYYYYYYY
"""
    im = np.zeros((16, 16, 3), int); r = np.random.default_rng(2)
    for j, row in enumerate(rows.strip("\n").split("\n")):
        for i, c in enumerate(row):
            im[j, i] = {"Y": GOLD[1], "y": GOLD[2], "v": RIFT[0], "w": RIFT[2], "2": NIGHT[2], "3": NIGHT[3]}.get(c, NIGHT[1 if r.random() < .8 else 0])
    im[0, 0] = im[0, 15] = im[15, 0] = im[15, 15] = GOLD[2]; im[15, 1:15] = GOLD[0]; return im


def blueprint():
    """Blueprint pinned to the board: cog, shaft and measures in white lines."""
    im = np.zeros((16, 16, 3), int); y, x = np.mgrid[0:16, 0:16]; im[:] = SHEET[1]; im[(x % 4 == 0) | (y % 4 == 0)] = SHEET[2]; d = np.hypot(x - 6, y - 7); a = np.arctan2(y - 7, x - 6)
    im[(d < 4.9) & (d > 3.3)] = SHEET[3]; im[(d >= 4.3) & (d < 5.6) & (np.abs((a * 8 / (2 * np.pi)) % 1 - .5) > .3)] = SHEET[4]; im[(d < 1.3)] = SHEET[4]; im[7, 11:15] = SHEET[4]; im[5, 12:15] = SHEET[3]; im[9, 12:15] = SHEET[3]; im[14, 2:12] = SHEET[3]; im[13:16, 2] = SHEET[3]; im[13:16, 11] = SHEET[3]
    im[0] = im[:, 0] = SHEET[0]; im[15] = im[:, 15] = SHEET[0]; return im


def drawers(metal):
    """Chest of drawers: three rows with brass handles (wood: thin chart drawers; metal: riveted tool chest)."""
    ramp = BOX if metal else hexes("2c1a22 4a2e33 64423f 7c5650 96706a"); im = np.zeros((16, 16, 3), int); im[:] = ramp[2]; r = np.random.default_rng(5)
    if not metal:
        for j in range(16): im[j, r.integers(0, 16, 5)] = ramp[1]
    h = 4
    for j in range(0, 16, h): im[j] = ramp[0]; im[j + 1, 1:15] = ramp[4 if metal else 3]; im[j + h - 1, 1:15] = ramp[1]
    im[:, 0] = im[:, 15] = ramp[0]
    for j in range(2, 16, h):
        if metal: im[j, 7:11] = BRASS[1]; im[j + 1, 7:11] = ramp[0]; im[j, 7] = BRASS[2]
        else:
            for i in (4, 11): im[j, i] = BRASS[2]; im[j + 1, i] = BRASS[0]
            im[j, 7:9] = CLOTH[1]; im[j + 1, 7:9] = CLOTH[0]
    return im


def board():
    """Perforated steel board: holes every four pixels."""
    im = np.zeros((16, 16, 3), int); im[:] = BOX[2]; r = np.random.default_rng(8); im[r.random((16, 16)) < .12] = BOX[3]; im[1::4, 1::4] = BOX[0]; im[2::4, 1::4] = BOX[4]; return im


def plate():
    """Top of the mechanic's bench: riveted sheet metal, scratches and an oil stain."""
    y, x = np.mgrid[0:16, 0:16]; r = np.random.default_rng(9); p = hexes("5b586c 737085 8c8a9e a5a3b6 c6c4d4"); lv = np.full((16, 16), 2); lv[r.random((16, 16)) < .12] = 3
    for j, i, n in ((4, 3, 5), (11, 7, 4), (7, 10, 3)): lv[j + np.arange(n) // 2, i + np.arange(n)] = 4
    lv[np.hypot(x - 11, (y - 11) * 1.3) < 2.6] = 1; lv[np.hypot(x - 11, (y - 11) * 1.3) < 1.3] = 0
    im = p[lv]; im[0] = im[:, 0] = p[4]; im[15] = im[:, 15] = p[0]
    for j, i in ((2, 2), (2, 13), (13, 2), (13, 13)): im[j, i] = p[4]; im[j + 1, i] = p[0]
    return im


SHELL = hexes("4a322c 9a6a48 d0a06c f0cc96 fbe4b8 fff6dc"); NACRE = hexes("2f6f78 489092 78beb4 b4e6dc f4fff8"); PINK = hexes("e8c4dc")[0]; BARK = hexes("363143 4e4c5c 666476 8c8a9c b0aec0"); SAP = hexes("2fb0cc 8cf0ff e8ffff")


def carapace():
    """Level II: overlapping scutes of the hermit's shell, lit from the top left, turquoise in the joints."""
    im = np.zeros((16, 16, 3), int)
    for j in range(16):
        for i in range(16):
            row = j // 4; u = (i + 4 * (row % 2)) % 8; v = j % 4; edge = (v == 3) or (v == 2 and u in (0, 7)); lv = 4 if v == 0 else 3
            if v == 0 and u in (2, 3): lv = 5
            if u > 5 or v == 2: lv = min(lv, 2 if u > 5 and v == 2 else 3)
            im[j, i] = (NACRE[1] if u in (3, 4) else SHELL[1]) if v == 3 else SHELL[1] if edge else SHELL[lv]
    return im


def nacre():
    """Level II: mother-of-pearl, diagonal bands from turquoise to white with a touch of pink."""
    y, x = np.mgrid[0:16, 0:16]; k = (x + y * 2) % 16; im = NACRE[np.select([k < 3, k < 7, k < 11, k < 13], [2, 3, 4, 3], 2)].astype(int); im[k == 11] = PINK; im[15] = NACRE[1]; return im


def bark():
    """Level III: petrified bark, deep vertical cracks and ridges lit on the left."""
    r = np.random.default_rng(4); lv = np.array([3, 2, 2, 0, 3, 2, 1, 4, 3, 2, 0, 1, 3, 2, 2, 0])[None].repeat(16, 0)
    for c in range(16):
        for j in r.integers(0, 16, 3): lv[j, c] = np.clip(lv[j, c] + r.choice([-1, 1]), 0, 4)
    for j, c in ((3, 3), (4, 3), (11, 10), (12, 10), (7, 15)): lv[j, c] = 1
    return BARK[lv]


def sap():
    """Level III: glowing sap and crystal, white heart."""
    y, x = np.mgrid[0:16, 0:16]; k = (x * 3 + y) % 8; return SAP[np.select([k < 2, k < 6], [2, 1], 0)]


if __name__ == "__main__":
    for n, im in {"navigation_chart": chart(), "mechanic_blueprint": blueprint(), "navigation_drawers": drawers(False), "mechanic_drawers": drawers(True), "mechanic_board": board(), "mechanic_plate": plate(), "bench_carapace": carapace(), "bench_nacre": nacre(), "bench_bark": bark(), "bench_sap": sap()}.items(): Image.fromarray(np.asarray(im).astype(np.uint8), "RGB").save(OUT / f"{n}.png")
    (OUT / "item").mkdir(exist_ok=True)
    for n in TOOLS: Image.fromarray(tool(n), "RGBA").save(OUT / f"item/castaway_{n}.png")
