# Images de l'ecran de la ville, d'apres les vues de vues.js : la ruine, ce que chaque niveau y change, et chaque quartier de pres.
# python blockbench/town/images.py <dossier des vues>
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

SRC, ROOT = Path(sys.argv[1]), Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/therift"
OUT = ASSETS / "textures/gui/town"
CROP, WIDE = (90, 60, 1760, 1200), 1270
# milieu des quartiers sur la vue entiere (1900 x 1300), ecarts choisis pour que les plaques ne se touchent pas
SPOTS = {"airship": (860, 590), "market": (292, 616), "gardens": (519, 366), "watch": (878, 367), "observatory": (1265, 320), "port": (1501, 558), "artisans": (1228, 750), "chapel": (753, 836),
         "quarry": (817, 973), "inn": (466, 740), "lumber": (310, 294), "warehouse": (405, 1010)}
SHIP = (470, 330, 1290, 843)  # le dirigeable sur la vue entiere
CLOSE = {"lumber": (60, 90, 960, 690), "inn": (60, 60, 960, 660), "gardens": (60, 100, 960, 700), "warehouse": (60, 85, 960, 685)}


def light(im, path):
    """Palette de 255 couleurs et transparence franche : quatre fois plus leger, sans difference visible."""
    im.quantize(255, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG).save(path, optimize=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    k = WIDE / (CROP[2] - CROP[0])
    size = (WIDE, round((CROP[3] - CROP[1]) * k))
    ruin = Image.open(SRC / "ruine.png").convert("RGBA")
    light(ruin.crop(CROP).resize(size, Image.LANCZOS), OUT / "ruin.png")
    view = {"size": size, "labels": {q: [round((x - CROP[0]) * k), round((y - CROP[1]) * k)] for q, (x, y) in SPOTS.items()}, "over": {},
            # du monde a l'image (x puis y : une ligne de matrice chacun), d'apres la camera de vues.js : a refaire si elle change
            "world": [4.29137, 0, 1.03104, -519.7621, -0.7014, -3.23489, 2.91933, 1009.01146]}
    for q, frame in {**CLOSE, "airship": SHIP}.items():
        for n in range(4 if q == "airship" else 3):
            if q == "airship":
                (ruin if n == 0 else Image.open(SRC / f"airship_{n}.png").convert("RGBA")).crop(frame).resize((480, 300), Image.LANCZOS).save(OUT / f"{q}_{n}_close.png", optimize=True)
                continue
            Image.open(SRC / f"pres_{q}_{n}.png").convert("RGBA").crop(frame).resize((480, 320), Image.LANCZOS).crop((0, 0, 480, 300)).save(OUT / f"{q}_{n}_close.png", optimize=True)
        for n in (1, 2, 3) if q == "airship" else (1, 2):
            now = Image.open(SRC / f"{q}_{n}.png").convert("RGBA")
            moved = np.abs(np.asarray(now).astype(int) - np.asarray(ruin).astype(int)).sum(2) > 12
            mask = Image.fromarray((moved * 255).astype("uint8")).filter(ImageFilter.MaxFilter(5))
            now.putalpha(Image.fromarray(np.minimum(np.asarray(mask), np.asarray(now)[..., 3])))
            small = now.crop(CROP).resize(size, Image.LANCZOS)
            box = small.getbbox()
            light(small.crop(box), OUT / f"{q}_{n}.png")
            view["over"][f"{q}_{n}"] = [box[0], box[1], box[2] - box[0], box[3] - box[1]]
    (ASSETS / "town_view.json").write_text(json.dumps(view) + "\n", encoding="utf-8")


main()
