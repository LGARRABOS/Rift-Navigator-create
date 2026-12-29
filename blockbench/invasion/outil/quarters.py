# Premier jet des blocs de service du village : ecrit blockbench/quarters/*.bbmodel. A partir de la, tout se retouche dans Blockbench ; relancer
# ce script efface les retouches. Face avant au nord. Groupes : base (toujours), off (stade 0), on (stades 1 a 3), s1 a s3 (un seul stade).
# Lancer depuis la racine : python -I blockbench/invasion/outil/quarters.py
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from model import Model, around, box, lean  # noqa: E402

WOOD, LOG, BRASS, IRON = "rift_planks", "rift_log", "machine/brass", "machine/metal"

# caisses echouees : une ouverte, une petite dessus
m = Model("quarters", "salvage_crates", [WOOD, LOG, BRASS, "airship_canvas_0", "mist_planks", "shard_wheat_stage3", "rift_ash"])
m.cube("base", "fond", WOOD, [1, 0, 2], [15, 1, 14])
for name, a, b in (("avant", [1, 1, 2], [15, 9, 3]), ("arriere", [1, 1, 13], [15, 9, 14]), ("gauche", [1, 1, 3], [2, 9, 13]), ("droite", [14, 1, 3], [15, 9, 13])):
    m.cube("base", name, WOOD, a, b)
for f in around(4):
    a, b = box(f, [0.5, 0, 1.5], [2.5, 9.5, 3.5]) if f(0, 0)[1] == f(0, 0)[0] else box(f, [1.5, 0, 0.5], [3.5, 9.5, 2.5])
    m.cube("base", "montant", LOG, a, b)
m.cube("base", "ferrure", BRASS, [6.5, 3, 1.4], [9.5, 6, 2])
m.cube("on", "toile", "airship_canvas_0", [2, 7, 3], [14, 9, 13])
m.cube("on", "petite_caisse", "mist_planks", [3, 9, 6], [10, 15, 12], ("y", 22.5, [6.5, 9, 9]))
m.cube("on", "sangle", BRASS, [6, 8.9, 5.8], [7, 15.2, 12.2], ("y", 22.5, [6.5, 9, 9]))
m.cube("on", "rouleau", "airship_canvas_0", [10.5, 9, 3.5], [13, 11.5, 12.5])
m.cube("off", "sable", "rift_ash", [2, 1, 3], [14, 2, 13])
m.cube("off", "couvercle", "mist_planks", [2, 1, 13.5], [14, 12, 14.5], ("x", 22.5, [8, 1, 14]))
m.save()

# cloche du guet, dans son portique
m = Model("quarters", "watch_bell", [LOG, WOOD, BRASS, "reef_bronze", "machine/crystal_violet"])
for x in (0, 13):
    m.cube("base", "pied", LOG, [x, 0, 6.5], [x + 3, 16, 9.5])
    m.cube("base", "semelle", WOOD, [x - 0.5, 0, 3], [x + 3.5, 2, 13])
m.cube("base", "poutre", LOG, [-1, 16, 6], [17, 19, 10])
m.cube("base", "faitage", WOOD, [-2, 19, 4.5], [18, 20, 11.5])
m.cube("base", "anse", BRASS, [7, 13.5, 7], [9, 16, 9])
m.cube("base", "calotte", "reef_bronze", [5.5, 11.5, 5.5], [10.5, 13.5, 10.5])
m.cube("base", "robe", "reef_bronze", [4.5, 5.5, 4.5], [11.5, 11.5, 11.5])
m.cube("base", "levre", "reef_bronze", [3.5, 3.5, 3.5], [12.5, 5.5, 12.5])
m.cube("base", "battant", BRASS, [7, 2, 7], [9, 4, 9])
m.cube("on", "eclat", "machine/crystal_violet", [7, 20, 7], [9, 23, 9], ("y", 45, [8, 20, 8]), 12)
m.save()

# etabli des artisans : etau, enclume, outils
m = Model("quarters", "craftsmen_bench", [WOOD, LOG, BRASS, IRON, "machine/table_top", "machine/casing_dark", "machine/energy_orange"])
m.cube("base", "plateau", WOOD, [-1, 11, 0], [17, 13, 16])
m.cube("base", "bord", BRASS, [-1.2, 11.5, -0.3], [17.2, 12.5, 0.3])
for x in (0, 13):
    for z in (1, 12):
        m.cube("base", "pied", LOG, [x, 0, z], [x + 3, 11, z + 3])
m.cube("base", "etagere", WOOD, [1, 3, 2], [15, 4, 14])
m.cube("base", "coffret", "machine/casing_dark", [3, 4, 4], [9, 8, 10])
m.cube("base", "enclume_pied", IRON, [8.5, 13, 6], [13.5, 14.5, 12])
m.cube("base", "enclume_corps", IRON, [9.5, 14.5, 7], [12.5, 16, 11])
m.cube("base", "enclume_table", IRON, [8.5, 16, 4], [13.5, 18.5, 13])
m.cube("base", "etau", BRASS, [1, 13, 1.5], [4, 16, 4.5])
m.cube("base", "etau_vis", IRON, [2, 14, 0], [3, 15, 6.5])
m.cube("base", "manche", LOG, [2, 13, 10], [3, 14, 16], ("y", 22.5, [2.5, 13, 13]))
m.cube("base", "marteau", IRON, [0.5, 13, 8.5], [4.5, 15, 10.5], ("y", 22.5, [2.5, 13, 13]))
m.cube("on", "piece", "machine/energy_orange", [10, 18.5, 6], [12, 19, 11], None, 12)
m.save()

# comptoir de troc : balance et cristal
m = Model("quarters", "barter_counter", ["dusk_planks", LOG, BRASS, "worn_airship_canvas_0", "rift_crystal_block_0", "machine/crystal_violet"])
m.cube("base", "caisse", "dusk_planks", [0, 0, 3], [16, 12, 14])
m.cube("base", "plateau", LOG, [-1, 12, 1], [17, 14, 15])
m.cube("base", "tenture", "worn_airship_canvas_0", [2, 3, 2.5], [14, 12, 3])
m.cube("base", "socle", BRASS, [6, 14, 7], [10, 15, 11])
m.cube("base", "colonne", BRASS, [7.5, 15, 8.5], [8.5, 22, 9.5])
m.cube("base", "fleau", BRASS, [2, 21.5, 8.5], [14, 22.5, 9.5])
for x in (0.5, 11.5):
    m.cube("base", "plateau_balance", BRASS, [x, 16.5, 7], [x + 4, 17, 11])
    m.cube("base", "chaine", BRASS, [x + 1.8, 17, 8.8], [x + 2.2, 21.5, 9.2])
m.cube("on", "cristal", "machine/crystal_violet", [1.5, 17, 8], [3.5, 20, 10], ("y", 45, [2.5, 17, 9]), 14)
m.cube("on", "lots", "rift_crystal_block_0", [12.5, 17, 8], [14.5, 19, 10], ("y", 22.5, [13.5, 17, 9]), 10)
m.cube("off", "drap", "worn_airship_canvas_0", [-0.5, 14, 1.5], [16.5, 14.5, 14.5])
m.save()

# oculaire de la grande lunette
m = Model("quarters", "observatory_eyepiece", [BRASS, IRON, LOG, "engraved_brass", "machine/crystal_cyan", "machine/casing_dark"])
m.cube("base", "socle", "engraved_brass", [3, 0, 3], [13, 2, 13])
m.cube("base", "fut", LOG, [6, 2, 6], [10, 9, 10])
m.cube("base", "fourche_g", IRON, [4, 8, 6], [5.5, 15, 10])
m.cube("base", "fourche_d", IRON, [10.5, 8, 6], [12, 15, 10])
m.cube("base", "traverse", IRON, [4, 8, 6], [12, 9.5, 10])
TILT = ("x", 22.5, [8, 12.5, 8])
m.cube("base", "tube", BRASS, [5.5, 10, 2], [10.5, 15, 17], TILT)
m.cube("base", "bague", "engraved_brass", [5, 9.5, 12], [11, 15.5, 14], TILT)
m.cube("base", "bague_avant", "engraved_brass", [5, 9.5, 3], [11, 15.5, 5], TILT)
m.cube("base", "oeil", "machine/casing_dark", [6.5, 11, -1], [9.5, 14, 2], TILT)
m.cube("on", "verre", "machine/crystal_cyan", [6, 10.5, 16.9], [10, 14.5, 17.4], TILT, 14)
m.cube("base", "molette", BRASS, [12, 11.5, 7], [13.5, 14.5, 10])
m.save()

# cristal du bassin
m = Model("quarters", "healing_crystal", ["temple_stone_0", "temple_medallion", "cyan_crystal_block_0", "rift_crystal_block_0", "geode_shell"])
m.cube("base", "socle", "temple_stone_0", [2, 0, 2], [14, 3, 14])
m.cube("base", "col", "geode_shell", [4, 3, 4], [12, 5, 12])
for k, f in enumerate(around(4)):
    a, b = box(f, [6.5, 3, 1.5], [9.5, 7, 3.5])
    m.cube("base", "griffe", "temple_stone_0", a, b, lean(k, -22.5, a, b))
m.cube("on", "coeur", "cyan_crystal_block_0", [5.5, 5, 5.5], [10.5, 18, 10.5], ("y", 45, [8, 5, 8]), 15)
m.cube("on", "pointe", "cyan_crystal_block_0", [6.75, 18, 6.75], [9.25, 21, 9.25], ("y", 45, [8, 5, 8]), 15)
for k, f in enumerate(around(4)):
    a, b = box(f, [4, 5, 3.5], [6, 11 + k, 5.5])
    m.cube("on", "eclat", "rift_crystal_block_0", a, b, lean(k, 22.5, a, b), 11)
m.cube("off", "coeur_eteint", "geode_shell", [5.5, 5, 5.5], [10.5, 13, 10.5], ("y", 45, [8, 5, 8]))
m.save()

# marmite de l'auberge, sur son feu
m = Model("quarters", "common_pot", [LOG, BRASS, "machine/casing_dark", "machine/liquid_violet", "machine/energy_orange", "machine/rust", "lantern_berries_stage3"])
for k, f in enumerate(around(4)):
    a, b = box(f, [1, 0, 6.5], [8, 2, 9.5])
    m.cube("base", "buche", LOG, a, b)
m.cube("on", "braises", "machine/energy_orange", [5, 1.8, 5], [11, 2.6, 11], ("y", 45, [8, 2, 8]), 15)
m.cube("base", "fond", "machine/casing_dark", [3, 4, 3], [13, 5, 13])
for f in around(4):
    a, b = box(f, [2, 5, 1], [14, 13, 3])
    m.cube("base", "paroi", "machine/rust", a, b)
    a, b = box(f, [1.5, 12, 0.5], [14.5, 14, 2.5])
    m.cube("base", "bord", BRASS, a, b)
    a, b = box(f, [2, 0, 2], [4, 5, 4])
    m.cube("base", "pied", "machine/casing_dark", a, b)
for i, y in enumerate((7, 9.5, 12)):
    m.cube(f"s{i + 1}", "soupe", "machine/liquid_violet", [3, y - 0.5, 3], [13, y, 13], None, 8)
m.cube("base", "louche", BRASS, [10, 8, 9], [11, 19, 10], ("z", -22.5, [10.5, 8, 9.5]))
m.save()
