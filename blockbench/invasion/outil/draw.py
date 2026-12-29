# Premier jet des greffes d'invasion : ecrit graft_reef.bbmodel et graft_forest.bbmodel avec des textures deja faites. A partir de la, tout se retouche
# dans Blockbench ; relancer ce script efface les retouches. Lancer depuis la racine : python -I blockbench/invasion/outil/draw.py
# Trois groupes : young (tout juste plantee), grown (quartier pris), shell (gardee : ferme le coeur, s'ajoute a grown).
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from model import Model, around, box, lean  # noqa: E402

reef = Model("invasion", "graft_reef", ["golden_moss_block_top", "rose_coral_block", "amber_coral_block", "reef_pearl", "rose_coral", "sea_anemone", "turquoise_coral"])
# jeune pousse : une perle entre quatre doigts de corail
reef.cube("young", "pied", "golden_moss_block_top", [3, 0, 3], [13, 2, 13])
reef.cube("young", "tige", "rose_coral_block", [6, 2, 6], [10, 5, 10])
reef.cube("young", "perle", "reef_pearl", [5.5, 5, 5.5], [10.5, 10, 10.5], light=15)
for k, f in enumerate(around(4)):
    a, b = box(f, [6.5, 2, 2.5], [9.5, 11, 4.5])
    reef.cube("young", "doigt", "rose_coral_block", a, b, lean(k, 22.5, a, b))
reef.cross("young", "corail", "rose_coral", [8, 1, 8], 15, 45)
# adulte : un recif de deux blocs, la perle au milieu
reef.cube("grown", "socle", "golden_moss_block_top", [-3, 0, -3], [19, 2, 19])
reef.cube("grown", "socle_haut", "golden_moss_block_top", [0, 2, 0], [16, 4, 16])
reef.cube("grown", "tronc", "rose_coral_block", [4, 4, 4], [12, 10, 12])
reef.cube("grown", "perle", "reef_pearl", [3.5, 10, 3.5], [12.5, 19, 12.5], light=15)
for k, f in enumerate(around(4)):
    a, b = box(f, [-1, 2, -1], [3, 15, 3])
    reef.cube("grown", "branche", "amber_coral_block" if k % 2 else "rose_coral_block", a, b, lean(k, 22.5, a, b))
    x, z = f(-3, 15)
    reef.cross("grown", "anemone", "sea_anemone", [x, 1.5, z], 10, 45)
    x, z = f(1, -2)
    reef.cross("grown", "corail", "turquoise_coral" if k % 2 else "rose_coral", [x, 1.5, z], 14, 45)
# gardee : quatre griffes fermees sur la perle
for k, f in enumerate(around(4)):
    a, b = box(f, [4.5, 4, 0], [11.5, 21, 2.5])
    reef.cube("shell", "griffe", "rose_coral_block", a, b)
    a, b = box(f, [5.5, 19.5, 1.5], [10.5, 22, 7.5])
    reef.cube("shell", "griffe_haut", "rose_coral_block", a, b)
    a, b = box(f, [6.5, 21, 0.5], [9.5, 27, 2.5])
    reef.cube("shell", "pointe", "amber_coral_block", a, b, lean(k, 22.5, a, b))
reef.save()

forest = Model("invasion", "graft_forest", ["petrified_log", "petrified_log_top", "rift_ash", "magenta_crystal_block_0", "rift_crystal_block_0", "dead_rift_bush", "magenta_crystal_cluster"])
# jeune pousse : un eclat plante dans une souche
forest.cube("young", "cendre", "rift_ash", [3, 0, 3], [13, 1, 13])
forest.cube("young", "souche", "petrified_log", [5, 1, 5], [11, 5, 11])
forest.cube("young", "coeur", "magenta_crystal_block_0", [6, 5, 6], [10, 12, 10], ("y", 45, [8, 5, 8]), 15)
for k, f in enumerate(around(4)):
    a, b = box(f, [6.5, 0, 1.5], [9.5, 8, 4])
    forest.cube("young", "racine", "petrified_log", a, b, lean(k, -22.5, a, b))
forest.cross("young", "ronces", "dead_rift_bush", [8, 0, 8], 14, 45)
# adulte : une souche eventree d'ou monte le cristal
forest.cube("grown", "cendre", "rift_ash", [-3, 0, -3], [19, 1, 19])
forest.cube("grown", "souche", "petrified_log", [2, 1, 2], [14, 9, 14])
forest.cube("grown", "coeur", "magenta_crystal_block_0", [4.5, 9, 4.5], [11.5, 22, 11.5], ("y", 45, [8, 9, 8]), 15)
forest.cube("grown", "coeur_haut", "magenta_crystal_block_0", [6, 22, 6], [10, 26, 10], ("y", 45, [8, 22, 8]), 15)
for k, f in enumerate(around(4)):
    a, b = box(f, [5.5, 0, -4], [10.5, 9, 0])
    forest.cube("grown", "racine", "petrified_log", a, b, lean(k, -22.5, a, b))
    a, b = box(f, [1, 5, 1], [3.5, 15, 3.5])
    forest.cube("grown", "eclat", "rift_crystal_block_0", a, b, lean(k, 22.5, a, b), 8)
    x, z = f(-2, -2)
    forest.cross("grown", "ronces", "dead_rift_bush", [x, 0.5, z], 12, 45)
# gardee : l'ecorce s'est refermee sur le cristal
for k, f in enumerate(around(4)):
    a, b = box(f, [2.5, 8, 0.5], [13.5, 23, 3.5])
    forest.cube("shell", "ecorce", "petrified_log", a, b)
    a, b = box(f, [5, 22, 2], [11, 28, 4.5])
    forest.cube("shell", "ecorce_haut", "petrified_log", a, b, lean(k, -22.5, a, b))
    a, b = box(f, [7, 12, -3], [9, 20, 0.5])
    forest.cube("shell", "epine", "rift_crystal_block_0", a, b, lean(k, 45, a, b), 8)
forest.save()
