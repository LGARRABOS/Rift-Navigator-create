"""Icônes 16 x 16 des créatures des récifs (27 décembre 2026), même style que ICONS de tools/make_creatures.py.

    python3 reef_icons.py <dossier>      écrit <nom>.png (16 px) et planche_icones_recifs.png (agrandie)

Les lettres absentes de la palette de make_creatures.py sont dans EXTRA : à ajouter à PALETTE en recopiant ICONS.
Œufs : couleurs EGGS (base, taches) pour DeferredSpawnEggItem, comme les autres créatures (modèle template_spawn_egg).
"""
import os, sys
from PIL import Image, ImageDraw

BASE = {  # palette existante de tools/make_creatures.py (sous-ensemble utilisé)
    ".": None, "k": (30, 20, 44), "w": (248, 236, 250), "b": (120, 66, 40), "B": (166, 98, 56), "o": (204, 136, 78),
    "O": (232, 178, 112), "y": (240, 200, 110), "g": (150, 150, 165), "G": (208, 208, 220), "s": (96, 96, 112),
    "c": (130, 230, 255), "C": (214, 248, 255), "m": (74, 38, 26),
}
EXTRA = {
    "z": (226, 120, 130), "Z": (250, 172, 168), "f": (232, 92, 140), "F": (172, 56, 104), "A": (255, 226, 192),
    "i": (84, 228, 212), "x": (40, 188, 200), "X": (120, 226, 232), "j": (24, 52, 96), "J": (244, 230, 140), "Y": (250, 214, 80),
}
PALETTE = dict(BASE, **EXTRA)

ICONS = {
    "raw_tide_grazer": """
................
................
.....kkkkkk.....
...kkZZZZZZkk...
..kZZzzzzzzZZk..
.kZzzfzzzzfzzZk.
.kZzzzzzzzzzzzk.
kZzzzzAAzzzfzzZk
kzzfzzAAAzzzzzzk
kzzzzzzAzzzfzzFk
.kFzzzzzzzzzzFk.
.kFFzzfzzzzzFFk.
..kkFFzzzzFFkk..
....kkFFFFkk....
......kkkk......
................""",
    "cooked_tide_grazer": """
................
................
.....kkkkkk.....
...kkOOOOOOkk...
..kOOooooooOOk..
.kOooBooooBooOk.
.kOooooooooobok.
kOoobooyyooBooOk
kooBooyyyobooook
koooobooyoooBobk
.kbooooboooooBk.
.kbbooBooobobbk.
..kkbbooooBbkk..
....kkbbbbkk....
......kkkk......
................""",
    "reef_angelfish": """
................
......kk........
.....kJJk.......
....kJxxJk......
...kxxjxxjk..kk.
..kxXxjxxjxk.kJk
.kYxXxjxxjxxkJJk
kYwkxxjxxjxxxJJk
kYkkxxjxxjxxxJJk
.kYxxxjxxjxxkJJk
..kxxxjxxjxk.kJk
...kxxjxxjk..kk.
....kJxxJk......
.....kJJk.......
......kk........
................""",
    "cooked_reef_angelfish": """
................
......kk........
.....kBBk.......
....kBooBk......
...kooboobk..kk.
..koOoboobok.kBk
.kOooOobooookBBk
kOwkooboobooobBk
kOkkoobooboooBBk
.kOooobooboookBk
..koooboobok.kBk
...koobooBk..kk.
....kBooBk......
.....kBBk.......
......kk........
................""",
    "reef_angelfish_bucket": """
.........kkk....
.....kkkkjxjk...
...kkGGkjxxxjk..
..kGCckxxCkxck..
..kGccckxkkxkcGk
..kGgccjxxxxcgGk
..kGGggccccggGk.
..kGGGGggggGgsk.
..kGCGGGGggggsk.
...kGCGGGgggsk..
...kGCGGGgggsk..
...kGGGGGgggsk..
....kGGGgggsk...
....kGGGgggsk...
.....kkkkkkk....
................""",
}

EGGS = {  # (base, taches)
    "tide_grazer": (0xF4C496, 0x54E4D4), "air_minnow": (0x4E86D6, 0xE2ECFA), "coralback_turtle": (0xAC6C3E, 0xF06EAA),
    "mist_seahorse": (0xB084E6, 0xE2FAFF), "lantern_jelly": (0xFFB040, 0xFFF8CE), "rift_moray": (0x36583E, 0xCCC456),
    "reef_angelfish": (0x28BCC8, 0xF4E68C),
}
EGG = """
......kkkk......
.....kaaaak.....
....kaaaaaak....
....kaaabaak....
...kaabaaaaak...
...kaaaaaabak...
..kaaaaaaaaaak..
..kabaaabaaaak..
..kaaaaaaaaaak..
..kaaaabaaabak..
..kaabaaaaaaak..
..kaaaaaaaabak..
...kaaabaaaak...
....kaaaaaak....
.....kkkkkk.....
................"""


def draw(art, pal):
    rows = art.strip("\n").split("\n")
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if pal[ch]:
                img.putpixel((x, y), pal[ch] + (255,))
    return img


def hexrgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def main(out):
    os.makedirs(out, exist_ok=True)
    tiles = []
    for name, art in ICONS.items():
        im = draw(art, PALETTE)
        im.save(f"{out}/{name}.png")
        tiles.append((name, im))
    for name, (a, b) in EGGS.items():
        tiles.append((name + "_spawn_egg (aperçu)", draw(EGG, {".": None, "k": (30, 20, 44), "a": hexrgb(a), "b": hexrgb(b)})))
    from PIL import ImageFont
    F = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
    cols, cw, chh = 4, 230, 170
    rows = (len(tiles) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cw, rows * chh), (22, 14, 40))
    d = ImageDraw.Draw(sheet)
    for i, (name, im) in enumerate(tiles):
        x, y = (i % cols) * cw, (i // cols) * chh
        big = im.resize((128, 128), Image.NEAREST)
        sheet.paste(big, (x + (cw - 128) // 2, y + 8), big)
        d.text((x + 8, y + 144), name, font=F, fill=(210, 200, 235))
    sheet.save(f"{out}/planche_icones_recifs.png")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "/tmp/rf/icons")
