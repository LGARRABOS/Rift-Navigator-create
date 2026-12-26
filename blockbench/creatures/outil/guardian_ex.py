"""Gestes du Gardien réactivé (boss EX des Cryptes, 26 décembre 2026, accord de Luc, commande du fil des donjons).

    python3 guardian_ex.py [dossier]      (par défaut ../ : blockbench/creatures/)

Même modèle et mêmes os que sylvan_guardian.bbmodel ; le jeu lui met la texture sylvan_guardian_reactivated_blue.
Ajoute sept animations sans toucher aux autres. Minutage du serveur, 20 ticks = 1 s :
  quake 76 t (3,8 s)        trois frappes des deux poings, impacts pile à 22, 46, 70 t (1,1 / 2,3 / 3,5 s)
  rain 80 t (4,0 s)         bras levés avant 10 t, tenus jusqu'à 70 t (petite poussée tous les 6 t), retour à 80 t
  grasp 46 t (2,3 s)        bras droit tendu vers la cible de 0 à 30 t, traction sèche de 30 à 42 t, retour à 46 t
  spiral 130 t (6,5 s)      poings plantés à 15 t, torse qui suit la spirale jusqu'à 120 t, dégagé à 130 t
  overload 100 t (5,0 s)    enraciné, poings au sol ; charge 0-32 t, décharge à 32 t, charge 50-82 t, décharge à 82 t
  recharge_start 20 t (1 s) puis recharge (boucle 2 s) : bras ouverts vers les bobines, cœur découvert
  recharge_break 20 t (1 s) rupture, finit sur la première image de stunned
Il ne se replie jamais sur lui-même ; gestes amples.
"""
import math, os, sys
import guardian as G
from guardian import K
from guardian_moves import at, merge, zero_like, inject_more, RAISED

# ---- poses
STAND = {}
SLAM_UP = {   # bras au-dessus de la tête avant une frappe
    "body": {"rot": (12, 0, 0), "pos": (0, 2, 0)}, "head": {"rot": (16, 0, 0)},
    "arm_left": {"rot": (168, 0, -8)}, "arm_right": {"rot": (168, 0, 8)},
    "forearm_left": {"rot": (22, 0, 0)}, "forearm_right": {"rot": (22, 0, 0)},
    "leg_left": {"rot": (0, 0, 0), "pos": (0, 0, 0)}, "leg_right": {"rot": (0, 0, 0), "pos": (0, 0, 0)},
    "shin_left": {"rot": (0, 0, 0)}, "shin_right": {"rot": (0, 0, 0)},
    "crown": {"rot": (6, 0, 0)},
}
SLAM_HIT = {  # deux poings au sol
    "body": {"rot": (-32, 0, 0), "pos": (0, -10, -4)}, "head": {"rot": (12, 0, 0)},
    "arm_left": {"rot": (62, 0, -2)}, "arm_right": {"rot": (62, 0, 2)},
    "forearm_left": {"rot": (0, 0, 0)}, "forearm_right": {"rot": (0, 0, 0)},
    "leg_left": {"rot": (28, 0, 0), "pos": (0, -3, 0)}, "leg_right": {"rot": (28, 0, 0), "pos": (0, -3, 0)},
    "shin_left": {"rot": (-42, 0, 0)}, "shin_right": {"rot": (-42, 0, 0)},
    "crown": {"rot": (-12, 0, 0)},
}
ROOTED = {    # enraciné, poings plantés (comme rooted du premier Gardien, poings un peu plus écartés)
    "body": {"rot": (-34, 0, 0), "pos": (0, -12, -2)}, "head": {"rot": (22, 0, 0)},
    "arm_left": {"rot": (64, 0, 6)}, "arm_right": {"rot": (64, 0, -6)},
    "forearm_left": {"rot": (0, 0, 0), "pos": (0, -8, 0)}, "forearm_right": {"rot": (0, 0, 0), "pos": (0, -8, 0)},
    "leg_left": {"rot": (30, 0, 6), "pos": (0, -3, 0)}, "leg_right": {"rot": (30, 0, -6), "pos": (0, -3, 0)},
    "shin_left": {"rot": (-45, 0, 0)}, "shin_right": {"rot": (-45, 0, 0)},
}
OPEN_ARMS = { # recharge : bras ouverts vers les bobines, paumes en avant, cœur découvert, tête levée
    "body": {"rot": (12, 0, 0), "pos": (0, 1, 1)}, "head": {"rot": (24, 0, 0)},
    "arm_left": {"rot": (26, 0, 78)}, "arm_right": {"rot": (26, 0, -78)},
    "forearm_left": {"rot": (24, 0, 0)}, "forearm_right": {"rot": (24, 0, 0)},
    "fist_left": {"rot": (-30, 0, 0)}, "fist_right": {"rot": (-30, 0, 0)},
    "leg_left": {"rot": (6, 0, 8)}, "leg_right": {"rot": (6, 0, -8)},
    "heart_bark_left": {"rot": (0, -100, 0)}, "heart_bark_right": {"rot": (0, 100, 0)},
    "heart": {"scale": (1.15, 1.15, 1.15)},
    "crown": {"rot": (10, 0, 0)}, "branch_1": {"rot": (0, 0, -12)}, "branch_4": {"rot": (0, 0, 12)},
    "debris": {"pos": (0, 12, 0)},
}
STUN0 = {     # première image de animation.sylvan_guardian.stunned
    "body": {"rot": (-8, 0, 6), "pos": (0, -4, 0)}, "head": {"rot": (-18, 10, 8)},
    "arm_left": {"rot": (8, 0, 4)}, "arm_right": {"rot": (14, 0, -2)},
    "leg_left": {"rot": (10, 0, 0), "pos": (0, -4, 0)}, "leg_right": {"rot": (10, 0, 0), "pos": (0, -4, 0)},
    "shin_left": {"rot": (-20, 0, 0)}, "shin_right": {"rot": (-20, 0, 0)},
    "crown": {"rot": (-12, 0, 6)},
    "heart_bark_left": {"rot": (0, -105, 0)}, "heart_bark_right": {"rot": (0, 105, 0)},
}


def scaled(p, k):
    """Pose p atténuée (k = 0 : repos, 1 : pose)."""
    return {b: {c: tuple(v * k if c != "scale" else 1 + (v - 1) * k for v in val) for c, val in ch.items()} for b, ch in p.items()}


def ex_anims():
    A = {}
    # ------------------------------------------------------------------ quake (3,8 s)
    hits = (1.1, 2.3, 3.5)
    Z = zero_like(SLAM_UP, SLAM_HIT)
    parts = [at(0, Z)]
    for k, h in enumerate(hits):
        lift = 1.0 if k < 2 else 1.08   # la troisième frappe part de plus haut
        up = {b: dict(ch) for b, ch in SLAM_UP.items()}
        up["arm_left"] = {"rot": (168 * lift, 0, -8)}; up["arm_right"] = {"rot": (168 * lift, 0, 8)}
        parts += [at(h - 0.32, up), at(h - 0.12, scaled(SLAM_HIT, 0.55)), at(h, SLAM_HIT), at(h + 0.18, SLAM_HIT)]
    parts += [at(3.8, scaled(SLAM_HIT, 0.25))]
    tr = merge(*parts)
    tr["crown"] = {"rot": [K(0)] + [kk for h in hits for kk in (K(h - 0.02, -12, 0, 0), K(h + 0.08, -20, 0, 4), K(h + 0.2, -10, 0, -3))] + [K(3.8)]}
    tr["debris"] = {"pos": [K(0)] + [kk for h in hits for kk in (K(h), K(h + 0.12, 0, 10, 0), K(h + 0.4, 0, 2, 0))] + [K(3.8)]}
    tr["head_light"] = {"scale": [K(0, 1, 1, 1)] + [kk for h in hits for kk in (K(h, 1.4, 1.4, 1.4), K(h + 0.25, 1, 1, 1))] + [K(3.8, 1, 1, 1)]}
    A["quake"] = dict(length=3.8, loop="once", tracks=tr)

    # ------------------------------------------------------------------ rain (4,0 s)
    CALL = {b: dict(ch) for b, ch in RAISED.items()}
    CALL["arm_left"] = {"rot": (164, 0, -34)}; CALL["arm_right"] = {"rot": (164, 0, 34)}
    CALL["fist_left"] = {"rot": (-20, 0, 0)}; CALL["fist_right"] = {"rot": (-20, 0, 0)}   # paumes vers le plafond
    CALL["head"] = {"rot": (34, 0, 0)}
    Z = zero_like(CALL)
    tr = merge(at(0, Z), at(0.5, CALL), at(3.5, CALL), at(4.0, Z))
    # petite poussée des bras à chaque cristal appelé (tous les 6 ticks de 10 à 70)
    pushes = []
    t = 0.5
    while t <= 3.5 + 1e-6:
        pushes += [K(round(t, 2), 164, 0, -34), K(round(t + 0.1, 2), 170, 0, -38)]
        t += 0.3
    tr["arm_left"]["rot"] = [K(0)] + pushes + [K(3.5, 164, 0, -34), K(4.0)]
    tr["arm_right"]["rot"] = [K(0)] + [K(k[0], v[0], v[1], -v[2]) for k in pushes for v in [k[1]]] + [K(3.5, 164, 0, 34), K(4.0)]
    tr["heart"]["scale"] = [K(0, 1, 1, 1), K(0.5, 1.2, 1.2, 1.2)] + [kk for i in range(10) for kk in (K(round(0.62 + i * 0.3, 2), 1.3, 1.3, 1.3), K(round(0.75 + i * 0.3, 2), 1.2, 1.2, 1.2))] + [K(3.5, 1.2, 1.2, 1.2), K(4.0, 1, 1, 1)]
    A["rain"] = dict(length=4.0, loop="once", tracks=tr)

    # ------------------------------------------------------------------ grasp (2,3 s)
    REACH = {"arm_right": {"rot": (90, -20, 10)}, "forearm_right": {"rot": (0, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
             "body": {"rot": (-6, 0, 0), "pos": (0, 0, -1)}, "head": {"rot": (6, -8, 0)},
             "arm_left": {"rot": (-28, 0, 26)}, "forearm_left": {"rot": (24, 0, 0)},
             "leg_left": {"rot": (-16, 0, 0)}, "leg_right": {"rot": (20, 0, 0)}, "shin_right": {"rot": (-10, 0, 0)}}
    YANK = {"arm_right": {"rot": (20, -10, -40)}, "forearm_right": {"rot": (100, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
            "body": {"rot": (14, -24, 0), "pos": (0, 0, 2)}, "head": {"rot": (12, 12, 0)},
            "arm_left": {"rot": (30, 0, 30)}, "forearm_left": {"rot": (20, 0, 0)},
            "leg_left": {"rot": (12, 0, 0)}, "leg_right": {"rot": (-18, 0, 0)}, "shin_right": {"rot": (-24, 0, 0)}}
    Z = zero_like(REACH, YANK)
    shake = {"rot": [K(0.3, 90, -20, 10)] + [K(round(0.3 + i * 0.1, 2), 90 + (1.2 if i % 2 else -1.2), -20, 10) for i in range(1, 12)] + [K(1.5, 90, -20, 10)]}
    tr = merge(at(0, Z), at(0.3, REACH), at(1.5, REACH), at(1.62, scaled(YANK, 0.75)), at(2.1, YANK), at(2.3, scaled(YANK, 0.4)))
    tr["arm_right"]["rot"] = [K(0)] + shake["rot"] + [K(1.62, *[v * 0.75 for v in YANK["arm_right"]["rot"]]), K(2.1, *YANK["arm_right"]["rot"]),
                                                     K(2.3, *[v * 0.4 for v in YANK["arm_right"]["rot"]])]
    A["grasp"] = dict(length=2.3, loop="once", tracks=tr)

    # ------------------------------------------------------------------ spiral (6,5 s)
    Z = zero_like(ROOTED)
    tr = merge(at(0, Z), at(0.5, scaled(ROOTED, 0.8)), at(0.75, ROOTED), at(6.0, ROOTED), at(6.5, Z))
    # le torse suit la spirale (2 rad/s, soit un tour en 3,14 s) : balancement de ±9° autour de l'axe vertical
    tw = [K(0, 0, 0, 0), K(0.75, -34, 0, 0)]
    t = 0.75
    while t < 6.0 - 1e-6:
        tw.append(K(round(t, 3), -34, 9 * math.sin(2.0 * (t - 0.75)), 3 * math.cos(2.0 * (t - 0.75)) - 3))
        t += 0.25
    tw += [K(6.0, -34, 0, 0), K(6.5, 0, 0, 0)]
    tr["body"]["rot"] = tw
    tr["heart"] = {"scale": [K(0, 1, 1, 1)] + [kk for i in range(9) for kk in (K(round(0.85 + i * 0.6, 2), 1.18, 1.18, 1.18), K(round(1.05 + i * 0.6, 2), 1, 1, 1))] + [K(6.5, 1, 1, 1)]}
    tr["crown"] = {"rot": [K(0), K(0.75, -6, 0, 0)] + [K(round(1 + i * 0.5, 2), -6, 0, 5 if i % 2 else -5) for i in range(10)] + [K(6.0, -6, 0, 0), K(6.5)]}
    tr["debris"] = {"pos": [K(0), K(0.75, 0, -4, 0), K(6.0, 0, -4, 0), K(6.5)], "rot": [K(0), K(6.5, 0, -360, 0)]}
    A["spiral"] = dict(length=6.5, loop="once", tracks=tr)

    # ------------------------------------------------------------------ overload (5,0 s)
    Z = zero_like(ROOTED)
    POP = {**ROOTED, "body": {"rot": (-18, 0, 0), "pos": (0, -8, -1)}, "head": {"rot": (36, 0, 0)},
           "arm_left": {"rot": (58, 0, 10)}, "arm_right": {"rot": (58, 0, -10)}}
    parts = [at(0, Z), at(0.45, ROOTED)]
    for (c0, d) in ((0.45, 1.6), (2.5, 4.1)):
        parts += [at(d - 0.02, ROOTED), at(d + 0.06, POP), at(d + 0.4, ROOTED)]
    parts += [at(4.6, ROOTED), at(5.0, Z)]
    tr = merge(*parts)
    shake = []
    for (c0, d) in ((0.45, 1.6), (2.5, 4.1)):   # tremblement qui monte avant chaque décharge
        t, i = c0 + 0.1, 0
        while t < d - 0.05:
            amp = ((t - c0) / (d - c0)) ** 1.5
            shake.append(K(round(t, 3), (1 if i % 2 else -1) * 1.0 * amp, -12 - 0.8 * amp, -2))
            t += 0.14 - 0.08 * amp
            i += 1
    tr["body"]["pos"] = sorted(tr["body"]["pos"] + shake, key=lambda k: k[0])
    hs = [K(0, 1, 1, 1)]
    for (c0, d) in ((0.45, 1.6), (2.5, 4.1)):
        hs += [K(c0, 1, 1, 1), K(d - 0.02, 1.32, 1.32, 1.32), K(d + 0.06, 1.5, 1.5, 1.5), K(d + 0.35, 1, 1, 1)]
    hs += [K(5.0, 1, 1, 1)]
    tr["heart"] = {"scale": hs}
    tr["head_light"] = {"scale": [K(0, 1, 1, 1), K(1.58, 1.3, 1.3, 1.3), K(1.66, 1.6, 1.6, 1.6), K(1.9, 1, 1, 1),
                                  K(4.08, 1.3, 1.3, 1.3), K(4.16, 1.6, 1.6, 1.6), K(4.4, 1, 1, 1), K(5.0, 1, 1, 1)]}
    tr["debris"] = {"pos": [K(0), K(1.6), K(1.7, 0, 14, 0), K(2.2), K(4.1), K(4.2, 0, 14, 0), K(4.7), K(5.0)]}
    A["overload"] = dict(length=5.0, loop="once", tracks=tr)

    # ------------------------------------------------------------------ recharge_start (1 s), recharge (boucle 2 s)
    Z = zero_like(OPEN_ARMS)
    A["recharge_start"] = dict(length=1.0, loop="hold", tracks=merge(at(0, Z), at(0.6, scaled(OPEN_ARMS, 1.1)), at(1.0, OPEN_ARMS)))
    tr = merge(at(0, OPEN_ARMS), at(2.0, OPEN_ARMS))
    tr["body"]["pos"] = [K(0, 0, 1, 1), K(0.5, 0.4, 1.6, 1), K(1.0, 0, 1, 1), K(1.5, -0.4, 1.6, 1), K(2.0, 0, 1, 1)]
    tr["heart"]["scale"] = [K(0, 1.15, 1.15, 1.15), K(0.25, 1.3, 1.3, 1.3), K(0.5, 1.15, 1.15, 1.15), K(1.0, 1.15, 1.15, 1.15),
                            K(1.25, 1.3, 1.3, 1.3), K(1.5, 1.15, 1.15, 1.15), K(2.0, 1.15, 1.15, 1.15)]
    tr["fist_left"]["rot"] = [K(0, -30), K(1.0, -36, 0, 4), K(2.0, -30)]
    tr["fist_right"]["rot"] = [K(0, -30), K(1.0, -36, 0, -4), K(2.0, -30)]
    tr["crown"]["rot"] = [K(0, 10), K(0.5, 10, 0, 4), K(1.5, 10, 0, -4), K(2.0, 10)]
    A["recharge"] = dict(length=2.0, loop="loop", tracks=tr)

    # ------------------------------------------------------------------ recharge_break (1 s)
    JOLT = {**OPEN_ARMS, "body": {"rot": (22, 0, -6), "pos": (0, 3, 3)}, "head": {"rot": (40, -10, 0)},
            "arm_left": {"rot": (40, 0, 100)}, "arm_right": {"rot": (40, 0, -100)}, "heart": {"scale": (1.6, 1.6, 1.6)}}
    Z = zero_like(OPEN_ARMS, STUN0, JOLT)
    A["recharge_break"] = dict(length=1.0, loop="hold", tracks=merge(
        at(0, {**Z, **OPEN_ARMS}), at(0.12, JOLT), at(0.3, scaled(JOLT, 0.8)), at(0.65, scaled(STUN0, 1.25)), at(1.0, {**Z, **STUN0}),
        {"head_light": {"scale": [K(0, 1, 1, 1), K(0.12, 1.8, 1.8, 1.8), K(0.3, 0.2, 0.2, 0.2), K(0.45, 1, 1, 1), K(0.55, 0.3, 0.3, 0.3), K(0.7, 1, 1, 1), K(1.0, 1, 1, 1)]}}))
    return A


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    inject_more(os.path.join(out, "sylvan_guardian.bbmodel"), "sylvan_guardian", ex_anims())


if __name__ == "__main__":
    main()
