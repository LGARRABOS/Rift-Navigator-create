"""Alliage de faille (lingot, pepite, plaque) et caisses de la colonie. Lance : python3 alliage.py <textures/block du mod>"""
import sys
from pathlib import Path
from PIL import Image

OUT = Path(__file__).parent
BLOCKS = Path(sys.argv[1])
P = {'.': (0, 0, 0, 0), 'o': (38, 27, 66, 255), 'd': (74, 64, 120, 255), 'm': (118, 112, 172, 255),
     'l': (164, 165, 216, 255), 'h': (226, 232, 255, 255), 'c': (127, 227, 232, 255), 'v': (150, 90, 220, 255)}


def draw(name, rows):
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y, len(row))
        for x, c in enumerate(row):
            im.putpixel((x, y), P[c])
    im.save(OUT / f'{name}.png')


E16 = '.' * 16
draw('rift_alloy_ingot', [E16, E16, E16,
     '.........ooo....',
     '.......oohhlo...',
     '.....oohhlllmo..',
     '...oohhlllcllmo.',
     '..ohhlllcclllmdo',
     '..olmllcclllmddo',
     '..odmmllllmmdddo',
     '..odvmmlmmddddo.',
     '..oddvmmdddoo...',
     '...oddvddoo.....',
     '....oddoo.......',
     '.....oo.........', E16])
draw('rift_alloy_nugget', [E16, E16, E16, E16, E16,
     '......oooo......',
     '.....ohhllo.....',
     '....ohllclmo....',
     '....olmccmdo....',
     '....odmmmddo....',
     '.....odvddo.....',
     '......oooo......', E16, E16, E16, E16])
draw('rift_alloy_sheet', [E16, E16,
     '..........oo....',
     '........oohho...',
     '......oohhllho..',
     '....oohhllllllo.',
     '..oohhllllcclllo',
     '.ohhllllcclllmmo',
     '.ohlllcclllmmddo',
     '.oollclllmmddoo.',
     '..odmllmmddoo...',
     '...oddmddoo.....',
     '....odvoo.......',
     '.....oo.........', E16, E16])


def crate(name, base, frame, corners):
    src = Image.open(BLOCKS / f'{base}.png').convert('RGBA').crop((0, 0, 16, 16))
    fr = Image.open(BLOCKS / f'{frame}.png').convert('RGBA').crop((0, 0, 16, 16))
    im = src.copy()
    dark = lambda p, k: tuple(int(v * k) for v in p[:3]) + (255,)
    for y in range(16):
        for x in range(16):
            e = min(x, y, 15 - x, 15 - y)
            brace = abs((x - y)) <= 1 and e > 2
            if e <= 2 or brace:
                p = fr.getpixel((x, y) if e <= 2 else (y, 3))
                k = 1.12 if (e == 0 and (y == 0 or x == 0)) else 0.72 if e == 2 or (brace and x - y == -1) else 0.95
                im.putpixel((x, y), tuple(min(255, int(v * k)) for v in p[:3]) + (255,))
            elif e == 3 or abs(x - y) == 2:
                im.putpixel((x, y), dark(src.getpixel((x, y)), 0.62))
    if corners:
        for cx in (0, 11):
            for cy in (0, 11):
                for y in range(5):
                    for x in range(5):
                        ox, oy = (x if cx == 0 else 4 - x), (y if cy == 0 else 4 - y)
                        if ox > 2 and oy > 2:
                            continue
                        c = 'h' if (cx + x == 0 or cy + y == 0) else 'd' if (ox in (2,) and oy >= 2 or oy == 2 and ox >= 2) else 'l' if ox + oy < 4 else 'm'
                        im.putpixel((cx + x, cy + y), P[c])
                im.putpixel((cx + (1 if cx == 0 else 3), cy + (1 if cy == 0 else 3)), P['o'])
        for y in range(6, 10):
            for x in range(6, 10):
                im.putpixel((x, y), P['o'] if x in (6, 9) or y in (6, 9) else P['c'] if x + y < 15 else P['v'])
    im.save(OUT / f'{name}.png')


crate('colony_crate', 'dusk_planks', 'rift_planks', False)
crate('reinforced_colony_crate', 'dusk_planks', 'dusk_planks', True)

names = ['rift_alloy_ingot', 'rift_alloy_nugget', 'rift_alloy_sheet', 'colony_crate', 'reinforced_colony_crate']
S = 192
board = Image.new('RGB', (len(names) * (S + 24) + 24, S + 48), (43, 38, 58))
for i, n in enumerate(names):
    im = Image.open(OUT / f'{n}.png').resize((S, S), 0)
    board.paste(im, (24 + i * (S + 24), 24), im)
board.save(OUT / 'planche_alliage_v1.png')
