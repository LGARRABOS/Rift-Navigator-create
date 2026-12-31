# Premier jet de la table de la ville (town_desk.bbmodel) : plan de la ville, dirigeable et maisons miniatures, lanterne, registre. Ensuite, tout se retouche
# dans Blockbench. Depuis la racine : python blockbench/town/outil/desk.py
import sys
from pathlib import Path
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "invasion/outil"))
from model import TEX, Model  # noqa: E402


def plan():
    """Le plan : l'ile, le dirigeable au milieu, les rues et les quartiers en taches de couleur."""
    rows = ["................", ".rrrr.....rrr...", ".rggrrrrrrrggrr.", ".rgGGrgggrgGGgr.", ".rggggrgrggggggr", "..rrrrrrrrrrrrrr", ".rgggobbbbbogggr", ".rgGobBBBBBBboGr",
            ".rggobBBBBBBboGr", ".rgggobbbbbogggr", "..rrrrrrrrrrrrr.", ".rGGgrgggrgGGgr.", ".rGGgrgGgrgGGr..", "..rrrrrrrrrrr...", ".....rrr........", "................"]
    ink = {".": (222, 205, 164), "r": (150, 116, 84), "g": (196, 190, 134), "G": (142, 92, 178), "o": (108, 74, 58), "b": (236, 226, 200), "B": (228, 183, 99)}
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            r, g, b = ink[c]
            k = 0.9 if x in (0, 15) or y in (0, 15) else 1
            im.putpixel((x, y), (int(r * k), int(g * k), int(b * k), 255))
    return im


def main():
    plan().save(TEX / "town_desk_plan.png")
    m = Model("town", "town_desk", ["town_desk_plan", "dusk_planks", "dusk_log", "rift_planks", "temple_brass_plate_0", "airship_canvas_0", "rift_lamp_on", "crystal_planks"])
    for x in (1, 12):
        for z in (1, 12):
            m.cube("table", "pied", "dusk_log", [x, 0, z], [x + 3, 9, z + 3])
    m.cube("table", "traverse", "dusk_planks", [4, 3, 6.5], [12, 5, 9.5])
    m.cube("table", "flanc", "dusk_planks", [1.5, 3, 4], [3.5, 5, 12])
    m.cube("table", "flanc", "dusk_planks", [12.5, 3, 4], [14.5, 5, 12])
    m.cube("table", "ceinture", "rift_planks", [0.5, 9, 0.5], [15.5, 10, 15.5])
    m.cube("table", "plateau", "dusk_planks", [0, 10, 0], [16, 11, 16])
    for a, b in (([0, 10, -0.1], [2, 11.1, 2]), ([14, 10, -0.1], [16.1, 11.1, 2]), ([-0.1, 10, 14], [2, 11.1, 16.1]), ([14, 10, 14], [16.1, 11.1, 16.1])):
        m.cube("table", "coin de laiton", "temple_brass_plate_0", a, b)
    face = {s: {"uv": [0, 0, 1, 1], "texture": 0} for s in ("north", "south", "east", "west")}
    m.add("plan", "plan", [1, 11, 2], [15, 11.3, 14], {**face, "up": {"uv": [0, 0, 16, 16], "texture": 0}, "down": {"uv": [0, 0, 16, 16], "texture": None}}, None, 0)
    # le dirigeable, au milieu du plan
    m.cube("maquette", "ballon", "airship_canvas_0", [5, 12.6, 6.5], [11, 14.8, 9.5])
    m.cube("maquette", "nez", "temple_brass_plate_0", [4.3, 13, 7], [5, 14.4, 9])
    m.cube("maquette", "queue", "temple_brass_plate_0", [11, 13, 7.2], [12.2, 14.4, 8.8])
    m.cube("maquette", "nacelle", "dusk_planks", [6.5, 11.6, 7.4], [10, 12.6, 8.6])
    for x, z, h in ((2.5, 4, 1.4), (4.6, 3, 1), (10.6, 3.2, 1.6), (12.6, 5, 1), (3, 11, 1.2), (6.2, 11.8, 1.5), (12.4, 11.4, 1.1)):
        m.cube("maquette", "maison", "rift_planks", [x, 11.3, z], [x + 1.2, 11.3 + h, z + 1.2])
        m.cube("maquette", "toit", "crystal_planks", [x - 0.2, 11.3 + h, z - 0.2], [x + 1.4, 11.7 + h, z + 1.4])
    m.cube("lampe", "lanterne", "rift_lamp_on", [12.8, 11, 12.2], [15, 14, 14.4], light=12)
    m.cube("lampe", "coiffe", "temple_brass_plate_0", [12.6, 14, 12], [15.2, 14.6, 14.6])
    m.cube("papiers", "registre", "crystal_planks", [0.6, 11.3, 11.8], [3.4, 12.2, 15.4], ("y", 22.5, (2, 11, 13.6)))
    m.cube("papiers", "pages", "airship_canvas_0", [0.9, 11.5, 12.1], [3.6, 12, 15.1], ("y", 22.5, (2, 11, 13.6)))
    m.cube("papiers", "rouleau", "airship_canvas_0", [4.6, 11.3, 14.2], [10.4, 12.3, 15.2])
    m.save()


main()
