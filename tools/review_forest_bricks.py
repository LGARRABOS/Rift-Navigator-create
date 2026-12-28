"""Verifie les raccords des briques de foret, normales ou de toute la famille.

Depuis la racine : python -B tools/review_forest_bricks.py [--family] [--apply] [--output DOSSIER]
Sans --apply, les PNG du mod ne sont pas modifies. Les planches et le rapport
sont ecrits dans build/texture-review/forest-bricks-v2 (hors du jar).
"""
import argparse
import importlib.util
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/therift"
OUT = ROOT / "build/texture-review/forest-bricks-v2"


def texture_name(v):
    return "forest_dungeon_bricks" + (f"_{v}" if v else "")


def enlarged(im, scale=6):
    return im.resize((im.width * scale, im.height * scale), Image.Resampling.NEAREST)


def wall(images, layout):
    result = Image.new("RGBA", (layout.shape[1] * 16, layout.shape[0] * 16))
    for (y, x), v in np.ndenumerate(layout):
        result.paste(images[int(v)], (x * 16, y * 16))
    return result


def review():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="Met aussi a jour les sources PNG et les assets du mod")
    parser.add_argument("--family", action="store_true", help="Inclut les briques fissurees et enracinees")
    parser.add_argument("--output", type=Path, default=OUT, help="Dossier des planches et du rapport")
    args = parser.parse_args()
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=True)
    spec = importlib.util.spec_from_file_location("dungeon3", ROOT / "blockbench/dungeons/dungeon3.py")
    generator = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(generator)

    entries = [(f"N{v}", texture_name(v), f"briques_foret_{v}", generator.bricks_moss, v) for v in range(3)]
    if args.family:
        for label, asset, source, factory in (
                ("F", "cracked_forest_dungeon_bricks", "briques_fissurees_foret", generator.cracked),
                ("R", "rooted_forest_dungeon_bricks", "briques_speciales_foret", generator.rooted)):
            entries += [(f"{label}{v}", asset + (f"_{v}" if v else ""), f"{source}_{v}", factory, v) for v in range(2)]
    count = len(entries)
    before = [Image.open(ASSETS / f"textures/block/{asset}.png").convert("RGBA") for _, asset, _, _, _ in entries]
    fields = [factory(generator.THEMES["foret"], v) for _, _, _, factory, v in entries]
    images = [t.image() for t in fields]
    yy, xx = np.mgrid[0:16, 0:16]
    report = []
    for a in range(count):
        for b in range(count):
            # Les grands motifs occupent 12 px ; les normales gardent leur
            # marge de 3 px. Un pixel de plus protege les ombres du raccord.
            margin = 3 if a < 3 and b < 3 else 2
            rim = (xx < margin) | (xx >= 16 - margin) | (yy < margin) | (yy >= 16 - margin)
            root_a, root_b = entries[a][0].startswith("R"), entries[b][0].startswith("R")
            # Une racine couvre volontairement le joint haut/bas. Avec un
            # bloc ordinaire, on verifie la maconnerie autour de ce passage.
            if root_a != root_b:
                rim &= ~((xx >= 7) & (xx <= 9))
            # Meme profil de relief, de teinte et de matiere au raccord.
            for attr in ("h", "tone", "mat", "fix"):
                assert np.array_equal(getattr(fields[a], attr)[rim], getattr(fields[b], attr)[rim]), (a, b, attr)
            # Verification des PNG rendus : les ombres ne doivent pas varier
            # non plus, meme si elles echantillonnent les pixels voisins.
            pa, pb = np.array(images[a]), np.array(images[b])
            edge = (xx < margin - 1) | (xx > 16 - margin) | (yy < margin - 1) | (yy > 16 - margin)
            if root_a != root_b:
                edge &= ~((xx >= 6) & (xx <= 10))
            assert np.array_equal(pa[edge], pb[edge]), (a, b, "pixels des raccords")
            if root_a and root_b:
                assert np.array_equal(pa[-1, 7:9], pb[0, 7:9]), (a, b, "continuite verticale de la racine")
            # La pierre basse traverse le bord sans changement de hauteur
            # ou de couleur : aucune barre verticale n'y ferme la brique.
            assert np.array_equal(fields[a].h[9:14, -1], fields[b].h[9:14, 0])
            assert np.array_equal(pa[9:14, -1], pb[9:14, 0]), (a, b, "pierre traversante")
            report.append({"left_or_top": entries[a][0], "right_or_bottom": entries[b][0], "horizontal": "OK", "vertical": "OK"})
    for v, im in enumerate(images):
        assert im.size == (16, 16) and im.getextrema()[3] == (255, 255)
        # Mousse et racines peuvent couvrir un joint, une fissure le creuser.
        assert np.all(fields[v].h[7, fields[v].mat[7] == "stone"] <= 0)
        assert np.all(fields[v].h[15, fields[v].mat[15] == "stone"] == 0)
        assert np.all(fields[v].h[1:6, 15] == 0)
        assert np.all(fields[v].h[9:14, 7][fields[v].mat[9:14, 7] == "stone"] <= 0)
        assert len(np.unique(np.array(im).reshape(-1, 4), axis=0)) > 12, "Le grain doit etre visible dans les PNG"
        if entries[v][0].startswith("R"):
            # Un chemin continu de pixels de racine doit relier le haut au bas.
            vein = fields[v].mat == "vein"
            pending, seen = [(0, 7)], set()
            while pending:
                y, x = pending.pop()
                if (y, x) in seen or not (0 <= y < 16 and 0 <= x < 16) or not vein[y, x]:
                    continue
                seen.add((y, x))
                pending.extend(((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)))
            assert (15, 7) in seen, "La racine doit traverser toute la hauteur du bloc"
        im.save(out / f"{entries[v][1]}.png")

    rng = np.random.default_rng(2026)
    weights = [.5, .3, .2] if count == 3 else [.25, .15, .10, .125, .125, .125, .125]
    layout = rng.choice(count, size=(7, 10), p=weights)
    comparison = Image.new("RGB", (1320, 620), "#242424")
    draw = ImageDraw.Draw(comparison)
    for x, group, title in ((10, before, "AVANT"), (670, images, "APRES")):
        draw.text((x, 12), title, fill="white")
        comparison.paste(enlarged(wall(group, layout), 4), (x, 36))
        for v, im in enumerate(group[:3]):
            comparison.paste(enlarged(im, 6), (x + v * 210, 505))
            draw.text((x + v * 210 + 105, 545), f"V{v}", fill="white")
    comparison.save(out / "before-after.png")

    variants = Image.new("RGB", (count * 180 + 16, 410), "#242424")
    draw = ImageDraw.Draw(variants)
    for v, (old, new) in enumerate(zip(before, images)):
        x = 8 + v * 180
        draw.text((x, 12), f"{entries[v][0]} AVANT", fill="white")
        variants.paste(enlarged(old, 10), (x, 34))
        draw.text((x, 214), f"{entries[v][0]} APRES", fill="white")
        variants.paste(enlarged(new, 10), (x, 236))
    variants.save(out / "all-variants.png")

    roots = [i for i, entry in enumerate(entries) if entry[0].startswith("R")]
    if roots:
        stacks = Image.new("RGB", (560, 600), "#242424")
        draw = ImageDraw.Draw(stacks)
        for i, a in enumerate(roots):
            for j, b in enumerate(roots):
                x, y = 16 + j * 280, 14 + i * 300
                draw.text((x, y), f"{entries[a][0]} / {entries[b][0]} / {entries[a][0]}", fill="white")
                layout = np.array([[0, a, 0], [0, b, 0], [0, a, 0]])
                stacks.paste(enlarged(wall(images, layout), 5), (x, y + 30))
        stacks.save(out / "root-stacks.png")

    # Chaque case contient a/b au-dessus de b/a : les deux sens de raccord
    # horizontal et vertical sont visibles, sans traits sur les coutures.
    sheet = Image.new("RGB", (count * 240, count * 260), "#242424")
    draw = ImageDraw.Draw(sheet)
    for a in range(count):
        for b in range(count):
            x, y = 16 + b * 240, 14 + a * 260
            la, lb = entries[a][0], entries[b][0]
            draw.text((x, y), f"{la} + {lb} / horizontal et vertical", fill="white")
            draw.text((x, y + 16), f"{la} {lb} / {lb} {la}", fill="#aaaaaa")
            sheet.paste(enlarged(wall(images, np.array([[a, b], [b, a]])), 6), (x, y + 40))
    sheet.save(out / "all-associations.png")
    (out / "report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")

    if args.apply:
        for v, im in enumerate(images):
            im.save(generator.OUT / f"{entries[v][2]}.png")
            im.save(ASSETS / f"textures/block/{entries[v][1]}.png")
    print(f"{count * count} associations horizontales + {count * count} verticales : OK. PNG 16x16 opaques, joints et couleurs des raccords verifies.")
    print("Sources et assets mis a jour." if args.apply else "Aucun asset du mod modifie. Utiliser --apply pour appliquer.")
    print(out)


if __name__ == "__main__":
    review()
