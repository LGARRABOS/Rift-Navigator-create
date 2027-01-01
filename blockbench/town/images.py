# Images de l'ecran de la ville, d'apres les vues de vues.js : la ruine, ce que chaque reparation y change, et chaque quartier de pres.
# python blockbench/town/images.py <dossier des vues>
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

SRC, ROOT = Path(sys.argv[1]), Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/therift"
OUT = ASSETS / "textures/gui/town"
# cadre de la carte dans TownScreen : 1270 x 715, tout au-dessus du bandeau des quartiers
CROP, WIDE = (225, 112, 1985, 1103), 1270
# milieu des quartiers sur la vue entiere (2200 x 1300), ecarts choisis pour que les plaques ne se touchent pas
SPOTS = {"airship": (1010, 590), "market": (442, 616), "gardens": (669, 366), "watch": (1028, 367), "observatory": (1415, 320), "port": (1651, 558), "artisans": (1378, 750), "chapel": (903, 836),
         "quarry": (967, 973), "inn": (616, 740), "lumber": (460, 294), "warehouse": (555, 1010)}
SHIP = (620, 330, 1440, 843)  # le dirigeable sur la vue entiere
# du monde a la vue entiere (x puis y : une ligne de matrice chacun), d'apres la camera de vues.js : a refaire si elle change
WORLD = ((5.64294, 0, 1.35577, -443.4667), (-0.92230, -4.25374, 3.83876, 1386.8103))


def view_of(name):
    """Une vue de vues.js : rouge, vert, bleu (0 a 255) et opacite (0 a 1) en nombres a virgule."""
    f = next(SRC.glob(name + ".*x*.f32"))
    w, h = map(int, f.name.split(".")[1].split("x"))
    a = np.fromfile(f, "<f4").reshape(h, w, 4)
    return Image.fromarray(np.dstack([np.clip(a[..., :3], 0, 255), np.clip(a[..., 3:] * 255, 0, 255)]).astype("uint8"))


def light(im, path):
    """Palette de 255 couleurs et transparence franche : quatre fois plus leger, sans difference visible."""
    im.quantize(255, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG).save(path, optimize=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    k = WIDE / (CROP[2] - CROP[0])
    size = (WIDE, round((CROP[3] - CROP[1]) * k))
    ruin = view_of("ruine")
    light(ruin.crop(CROP).resize(size, Image.LANCZOS), OUT / "ruin.png")
    view = {"size": size, "labels": {q: [round((x - CROP[0]) * k), round((y - CROP[1]) * k)] for q, (x, y) in SPOTS.items()}, "over": {},
            "world": [round(v * k - (CROP[row] * k if i == 3 else 0), 5) for row, line in enumerate(WORLD) for i, v in enumerate(line)]}
    for q in SPOTS:
        now = view_of(q + "_1")
        for n in (0, 1):
            close = (now if n else ruin).crop(SHIP) if q == "airship" else view_of(f"pres_{q}_{n}")
            light(close.resize((480, 300), Image.LANCZOS), OUT / f"{q}_{n}_close.png")
        moved = np.abs(np.asarray(now).astype(int) - np.asarray(ruin).astype(int)).sum(2) > 12
        mask = Image.fromarray((moved * 255).astype("uint8")).filter(ImageFilter.MaxFilter(5))
        now.putalpha(Image.fromarray(np.minimum(np.asarray(mask), np.asarray(now)[..., 3])))
        small = now.crop(CROP).resize(size, Image.LANCZOS)
        box = small.getbbox()
        light(small.crop(box), OUT / f"{q}_1.png")
        view["over"][f"{q}_1"] = [box[0], box[1], box[2] - box[0], box[3] - box[1]]
    (ASSETS / "town_view.json").write_text(json.dumps(view) + "\n", encoding="utf-8")


main()
