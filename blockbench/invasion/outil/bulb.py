# Premier jet du bulbe des pousses : textures dessinees ici, embarquees dans bulb_reef.bbmodel et bulb_forest.bbmodel. Ensuite, tout se retouche dans
# Blockbench. Lancer depuis la racine : python blockbench/invasion/outil/bulb.py
import base64, io, json, sys
from pathlib import Path
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parent))
from model import ROOT, uid  # noqa: E402

RAMPS = {"reef": ["#8f3a4e", "#cf6a4a", "#f0a04c", "#ffd27a", "#fff4cf"], "forest": ["#3b2a55", "#6a45a8", "#9b6ee8", "#cfaeff", "#f7edff"]}
#  0 : nervure sombre ... 4 : coeur
SHAPE = ["0011111111111100", "0122222222222210", "1222333333332221", "1223333443333221", "1233344444433321", "1233444444443321", "1233444444443321", "1234444444444321",
         "1234444444444321", "1233444444443321", "1233444444443321", "1223344444433221", "1222333443332221", "1122233333322211", "0112222222222110", "0011111111111100"]
for kind, ramp in RAMPS.items():
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SHAPE):
        for x, c in enumerate(row):
            k = int(c)
            if kind == "forest" and (x + y in (9, 10, 21, 22) or x - y in (5, 6, -6, -7)) and k > 1:
                k -= 2  # ecorce fendue sur le coeur
            if kind == "reef" and (x in (4, 11) or y in (4, 11)) and 1 < k < 4:
                k -= 1  # cotes du corail
            image.putpixel((x, y), tuple(int(ramp[k][i:i + 2], 16) for i in (1, 3, 5)) + (255,))
    data = io.BytesIO()
    image.save(data, "PNG")
    name = f"invasion_bulb_{kind}"
    cube = {"name": "bulbe", "box_uv": False, "rescale": False, "locked": False, "light_emission": 15, "from": [0, 0, 0], "to": [16, 16, 16], "autouv": 0, "color": 0,
            "rotation": [0, 0, 0], "origin": [8, 8, 8], "faces": {s: {"uv": [0, 0, 16, 16], "texture": 0} for s in ("north", "south", "east", "west", "up", "down")},
            "type": "cube", "uuid": uid(name, "cube")}
    doc = {"meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False}, "name": name, "resolution": {"width": 16, "height": 16}, "elements": [cube],
           "groups": [], "outliner": [cube["uuid"]], "textures": [{"uuid": uid(name, "t"), "id": "0", "name": name + ".png", "folder": "block", "namespace": "therift",
           "width": 16, "height": 16, "uv_width": 16, "uv_height": 16, "source": "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()}]}
    (ROOT / f"blockbench/invasion/bulb_{kind}.bbmodel").write_text(json.dumps(doc), encoding="utf-8")
