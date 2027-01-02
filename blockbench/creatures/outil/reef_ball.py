"""Ball of the reef dungeon's lesson room (1 January 2027): shell limestone cut round, a bronze tyre, a scallop on each side.

Writes blockbench/creatures/reef_ball.bbmodel; then tools/make_reef_dungeon_mobs.py exports it. Radius 19 pixels, middle at the origin: the
game turns it around its middle. The pattern is a function of the position, continuous from one cube to the next.
"""
import math
import os
import sys

from bbent import Model

HERE = os.path.dirname(os.path.abspath(__file__))
STONE = [(118, 89, 75), (152, 118, 89), (184, 148, 109), (211, 177, 133), (230, 203, 159), (243, 223, 185)]
BRONZE = [(56, 39, 31), (92, 63, 43), (134, 93, 54), (173, 128, 70), (203, 162, 95), (229, 200, 140)]
PATINA = [(48, 123, 115), (84, 161, 145)]
R = 19


def patch(x, y, z):
    """Soft stains of several pixels."""
    return math.sin(x * .33 + 1.3) * math.sin(y * .29 + .4) * math.sin(z * .31 + 2.1)


def skin(x, y, z, face):
    n = math.sqrt(x * x + y * y + z * z)
    x, y, z = x / n * R, y / n * R, z / n * R
    side = abs(x)
    around = math.degrees(math.atan2(y, z)) % 360
    stain = patch(x, y, z)
    if side < 4:  # tyre: two rims, rivets, patina in the hollow
        if side > 3:
            return BRONZE[1]
        if side > 2:
            return BRONZE[5] if around % 30 < 15 else BRONZE[4]
        if around % 30 < 9:
            return BRONZE[5] if side < 1 else BRONZE[4]
        return PATINA[1] if stain > .3 else PATINA[0] if stain > .12 else BRONZE[2]
    if side < 5:
        return STONE[0]
    ring = math.hypot(y, z)
    if ring < 12.5:  # scallop: ribs that spread from its hinge
        hinge = (-9.5, 0)
        dy, dz = y - hinge[0], z - hinge[1]
        far, fan = math.hypot(dy, dz), math.degrees(math.atan2(dz, dy))
        if ring > 11.3:
            return STONE[0]
        if abs(fan) < 68 and far < 19.5:
            rib = (fan + 68) % 22.7
            return BRONZE[2] if rib < 5 else BRONZE[5] if rib < 13 else BRONZE[4] if far < 16 else BRONZE[3]
        return STONE[1]
    joint = around % 60  # six voussoirs
    if joint < 4:
        return STONE[0]
    if joint < 8:
        return STONE[5]
    return STONE[4] if stain > .25 else STONE[2] if stain < -.3 else STONE[3]


def build():
    m = Model("reef_ball")
    ball = m.bone("ball")
    sizes = set()
    for a, b, c in ((19, 7, 5), (17, 9, 7), (15, 12, 5), (13, 11, 10)):
        sizes |= {(a, b, c), (a, c, b), (b, a, c), (b, c, a), (c, a, b), (c, b, a)}
    for w, h, d in sorted(sizes):
        ball.cube((-w, -h, -d), (2 * w, 2 * h, 2 * d), STONE[3], skin=skin)
    return m


if __name__ == "__main__":
    model = build()
    model.save(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, ".."))
    print(len(model.cubes), "cubes, texture", model.tw, "x", model.th)
