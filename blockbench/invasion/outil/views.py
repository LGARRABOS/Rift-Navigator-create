# Vues des biomes dans la gueule des breches : decoupe une image du jeu en trois (ciel, loin, pres) d'apres sa profondeur et les range dans
# breach_views.bbmodel. Relancer efface les retouches. Lancer : python -I blockbench/invasion/outil/views.py <dossier>
# Le dossier contient, pour reef, forest et crystal : <nom>.rgba et <nom>.depth (glReadPixels du client, champ vertical de 90 degres),
# <nom>.txt (largeur, hauteur, distance du plan lointain, puis distance en blocs qui separe pres et loin).
import base64
import io
import json
import sys
import uuid
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[1]
SIZE = 512
LAYERS = ("sky", "far", "near")


def spread(values, known):
    """Remplit ce qui n'est pas connu d'apres les alentours, du plus fin au plus large."""
    if known.all() or min(known.shape) < 2:
        return values
    h, w = known.shape
    pad = ((0, h % 2), (0, w % 2))
    v, k = np.pad(values * known[..., None], (*pad, (0, 0))), np.pad(known.astype(float), pad)
    weight = k[::2, ::2] + k[1::2, ::2] + k[::2, 1::2] + k[1::2, 1::2]
    small = (v[::2, ::2] + v[1::2, ::2] + v[::2, 1::2] + v[1::2, 1::2]) / np.maximum(weight, 1e-6)[..., None]
    small = spread(small, weight > 0)
    wide = np.asarray([np.asarray(Image.fromarray(small[..., c].astype(np.float32)).resize((w, h), Image.BILINEAR)) for c in range(values.shape[2])]).transpose(1, 2, 0)
    return np.where(known[..., None], values, wide)


def mirror(near):
    """Colonne ou lire chaque point cache par ce qui est pres : le decor d'a cote, retourne ; -1 s'il n'y en a pas."""
    h, w = near.shape
    x = np.arange(w)
    left = np.maximum.accumulate(np.where(near, -1, x), 1)
    right = np.minimum.accumulate(np.where(near, 2 * w, x)[:, ::-1], 1)[:, ::-1]
    out = np.full((h, w), -1)
    for edge in np.where(right - x < x - left, right, left), np.where(right - x < x - left, left, right):
        at = 2 * edge - x
        good = (edge >= 0) & (edge < w) & (at >= 0) & (at < w)
        good &= ~near[np.arange(h)[:, None], np.clip(at, 0, w - 1)]
        out = np.where((out < 0) & good, at, out)
    return out


def shrink(values, mask):
    """Reduit a SIZE ; un point est plein si la moitie de ce qu'il couvre l'est."""
    def small(plane):
        return np.asarray(Image.fromarray(plane.astype(np.float32)).resize((SIZE, SIZE), Image.BOX))
    share = small(mask)
    color = np.stack([small(values[..., c] * mask) for c in range(3)], 2) / np.maximum(share, 1e-6)[..., None]
    return np.dstack([np.clip(color, 0, 255), np.where(share >= 0.5, 255, 0)]).round().astype(np.uint8)


def tones(image):
    """Une palette de 128 couleurs suffit, et la feuille reste legere."""
    alpha = image[..., 3]
    flat = Image.fromarray(image[..., :3]).quantize(128, dither=Image.Dither.NONE).convert("RGB")
    return Image.merge("RGBA", (*flat.split(), Image.fromarray(alpha)))


def cut(folder, name):
    width, height, last, limit = map(float, (folder / f"{name}.txt").read_text().split())
    width, height = int(width), int(height)
    color = np.frombuffer((folder / f"{name}.rgba").read_bytes(), np.uint8).reshape(height, width, 4)[::-1, :, :3].astype(float)
    depth = np.frombuffer((folder / f"{name}.depth").read_bytes(), np.float32).reshape(height, width)[::-1]
    side = (width - height) // 2
    color, depth = color[:, side:side + height], depth[:, side:side + height]
    away = 0.05 * last / (last - depth * (last - 0.05))
    sky, near = depth >= 1, away < limit
    at = mirror(near)
    rows = np.arange(height)[:, None]
    found = near & (at >= 0)
    color2 = np.where(found[..., None], color[rows, at], color)
    sky2, near2 = np.where(found, sky[rows, at], sky), near & ~found
    # derriere ce qui est pres, le lointain continue, et le sol jusqu'en bas
    filled = spread(np.dstack([color2, np.where(sky2, 0, 255)]), ~near2)
    low = np.arange(height)[:, None] > 0.55 * height
    behind = ~sky2 & ~near2 | near2 & (low | (filled[..., 3] > 127))
    ground = spread(color2, ~sky2 & ~near2)
    return {"sky": shrink(spread(color, sky), np.ones_like(sky)), "far": shrink(ground, behind), "near": shrink(color, near)}


def main(folder):
    sheets, cubes, groups, tree = [], [], [], []
    for row, name in enumerate(("reef", "forest", "crystal")):
        children = []
        for i, (layer, image) in enumerate(cut(folder, name).items()):
            data = io.BytesIO()
            tones(image).save(data, "PNG", optimize=True)
            index, one = len(sheets), str(uuid.uuid5(uuid.NAMESPACE_URL, f"breach_views/{name}/{layer}"))
            sheets.append({"name": f"{name}_{layer}.png", "folder": "misc/breach", "namespace": "therift", "id": str(index), "width": SIZE, "height": SIZE, "uv_width": SIZE,
                           "uv_height": SIZE, "visible": True, "internal": True, "saved": False, "uuid": str(uuid.uuid5(uuid.NAMESPACE_URL, one)),
                           "source": "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()})
            x, z = row * 120, (2 - i) * 16
            faces = {s: {"uv": [0, 0, 0, 0], "texture": None} for s in ("south", "east", "west", "up", "down")}
            cubes.append({"name": layer, "box_uv": False, "from": [x, 0, z], "to": [x + 105, 105, z], "origin": [x, 0, z], "rotation": [0, 0, 0], "autouv": 0, "color": 0,
                          "faces": {**faces, "north": {"uv": [0, 0, SIZE, SIZE], "texture": index}}, "type": "cube", "uuid": one})
            children.append(one)
        group = str(uuid.uuid5(uuid.NAMESPACE_URL, f"breach_views/{name}"))
        groups.append({"name": name, "uuid": group, "export": True, "origin": [row * 120, 0, 0], "rotation": [0, 0, 0], "color": 0, "visibility": True, "isOpen": True})
        tree.append({"uuid": group, "isOpen": True, "children": children})
    doc = {"meta": {"format_version": "5.0", "model_format": "free", "box_uv": False}, "name": "breach_views", "model_identifier": "", "visible_box": [8, 8, 0],
           "resolution": {"width": SIZE, "height": SIZE}, "elements": cubes, "groups": groups, "outliner": tree, "textures": sheets, "animations": []}
    (OUT / "breach_views.bbmodel").write_text(json.dumps(doc), encoding="utf-8")


main(Path(sys.argv[1]))
