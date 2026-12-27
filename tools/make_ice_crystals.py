# Cristaux facon glace (essai demande par Luc le 27 decembre 2026) : textures de blockbench/crystals/textures_glace, modeles et blockstates.
# A lancer APRES make_deco.py, make_biomes.py, make_crystals.py et make_mechanics.py, qui remettent les anciens cristaux.
#   python tools/make_ice_crystals.py
# Un pic doit se lire comme une seule masse de glace : pas d'ombre de contact, ecart de lumiere entre les faces reduit (LIGHT, au lieu de
# 1 / 0,8 / 0,6 / 0,5 dans Minecraft), quatre variantes identiques sur leur pourtour, lueur douce (GLOW) en phase sombre.
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/crystals/textures_glace"
ASSETS = ROOT / "src/main/resources/assets/therift"
GLOW = 10
LIGHT = {"up": 1.0, "down": 0.82, "north": 0.93, "south": 0.93, "east": 0.86, "west": 0.86}
BLOCKS = {"cyan_crystal_block": 4, "magenta_crystal_block": 4, "rift_crystal_block": 4, "budding_magenta_crystal": 1, "floating_crystal": 1}


def write(path, data):
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def model(name, texture):
    faces = {}
    for face, light in LIGHT.items():
        g = round(255 * light)
        faces[face] = {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": face,
                       "neoforge_data": {"color": f"FF{g:02X}{g:02X}{g:02X}", "block_light": GLOW, "ambient_occlusion": False}}
    tex = f"therift:block/{texture}"
    write(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"all": tex, "particle": tex},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "faces": faces}]})


def main():
    for png in SRC.glob("*.png"):
        shutil.copyfile(png, ASSETS / "textures/block" / png.name)
    for name, count in BLOCKS.items():
        if count == 1:
            model(name, name)
            continue
        model(name, f"{name}_0")   # l'objet en main garde ce modele
        for k in range(1, count):
            model(f"{name}_{k}", f"{name}_{k}")
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": [
            {"model": f"therift:block/{name}" + (f"_{k}" if k else "")} for k in range(count)]}})
    for k in range(2):
        tex = f"therift:block/geode_shell_{k}"
        write(ASSETS / ("models/block/geode_shell" + (f"_{k}" if k else "") + ".json"),
              {"parent": "minecraft:block/cube_all", "textures": {"all": tex}})
    write(ASSETS / "blockstates/geode_shell.json", {"variants": {"": [
        {"model": "therift:block/geode_shell"}, {"model": "therift:block/geode_shell_1"}]}})


if __name__ == "__main__":
    main()
