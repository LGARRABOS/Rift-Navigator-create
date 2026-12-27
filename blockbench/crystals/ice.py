# Cristaux facon glace (27 decembre 2026, demande de Luc : partir de l'aspect de la glace, et que la difference entre deux blocs d'un pic
# soit moins tranchee). Dessin a nous, rien n'est repris de la texture de Minecraft. Contraste tres faible, aucun trait sur les bords,
# quatre variantes identiques sur leur pourtour : un pic se lit comme une seule masse de glace.
# Lancer : python blockbench/crystals/ice.py <dossier de sortie>
import sys
from pathlib import Path

import numpy as np

from directions import buds, fans, hexes, pick, poly, save, x, y

ICE = {"cyan": hexes("4fb4dc 6cc6e8 8ad6f0 aae5f7 cdf3fc f0fdff"), "magenta": hexes("cc6cc4 da84d2 e79de0 f1b7eb f8d2f4 fff0fd"), "rift": hexes("8a6ade 9d80e8 b198f0 c5b1f6 dacdfb f4eeff")}
NAMES = {"cyan": "cyan_crystal_block", "magenta": "magenta_crystal_block", "rift": "rift_crystal_block"}
F = 2 * np.pi / 16
# distance au bord : 0 sur le pourtour, 1 au centre ; tout ce qui change d'une variante a l'autre est multiplie par ce fondu
FADE = np.clip(np.minimum(np.minimum(x, 15 - x), np.minimum(y, 15 - y)) / 3, 0, 1)


def ice(k):
    """Nappes larges et obliques, raccordees partout, puis quelques reflets fins en biais qui s'eteignent avant le bord."""
    lv = 1.9 + .2 * np.sin(F * (x + y) + .6) + .15 * np.sin(F * (2 * x + y) + 2.1) + .12 * np.sin(F * (x - 2 * y) + 4)
    r = np.random.default_rng(70 + k); lv += FADE * .3 * np.sin(F * (x + 2 * y) * .7 + r.uniform(0, 6.28))
    for _ in range((3, 1, 2, 0)[k]):
        cx, cy, n, s = r.uniform(4, 11), r.uniform(4, 11), r.integers(3, 6), r.uniform(.5, .95)
        for i in range(n):
            px, py = int(cx + i - n / 2), int(cy - i + n / 2)
            if 1 < px < 14 and 1 < py < 14: lv[py, px] += s; lv[py, px + 1] += s * .45
    return np.round(lv * 3) / 3


def main(d):
    d.mkdir(parents=True, exist_ok=True)
    for c, n in NAMES.items():
        for k in range(4): save(d, f"{n}_{k}", pick(ICE[c], ice(k)))
        save(d, f"{n}_top", pick(ICE[c], ice(3)))
    fans(d, lambda c, h, s: pick(ICE[c], np.round((.2 + h * 3.4 + (s < 0) * 1.1) * 2) / 2))
    lv = ice(0) + .6; e = np.minimum(np.minimum(x, 15 - x), np.minimum(y, 15 - y)); lv[e == 0] -= .5; lv[(e > 3) & (e < 5)] += .5; lv[e >= 5] += 1.1
    save(d, "floating_crystal", pick(ICE["cyan"], lv)); buds(d, pick(ICE["magenta"], ice(3) - .5), ICE["magenta"][3], ICE["magenta"][5])


if __name__ == "__main__":
    main(Path(sys.argv[1]))
