"""Gestes du premier Gardien sylvestre (26 décembre 2026, commande du fil des donjons, accord de Luc) :
six animations ajoutées à sylvan_guardian.bbmodel sans toucher aux os, aux cubes, à l'UV ni aux 12 animations déjà là.

    python3 guardian_moves.py [dossier]      (par défaut ../ : blockbench/creatures/)

Les poses sont écrites en convention mathématique comme dans guardian.py (export converti par guardian.to_bb).
Instants imposés par le serveur (20 ticks = 1 s) :
  hurl 2,0 s       lâcher du rocher à 1,1 s, 2 blocs devant, 6,5 blocs de haut ; rocher au plus haut vers 0,8 s
  volley 2,4 s     bras droit replié jusqu'à 1,0 s, coups à 1,0 / 1,4 / 1,8 s, éclats à 2,2 blocs devant, 4,1 de haut
  gather 5,5 s     prépare le souffle (pose RAISED : bras levés en V ; DRAWN et CURL gardées), tremblement croissant, pieds immobiles
  burst 1,5 s      part de la dernière pose de gather, ouvert dès 0,05 s
  charge_start 1 s gratte le sol deux fois, finit sur la première pose de charge
  rooted 3 s       boucle, enraciné pendant les énigmes
"""
import json, math, os, sys
import guardian as G
from guardian import K
from bbent import uid


def merge(*parts):
    out = {}
    for part in parts:
        for b, ch in part.items():
            for c, ks in ch.items():
                out.setdefault(b, {}).setdefault(c, []).extend(ks)
    for b in out:
        for c in out[b]:
            d = {}
            for k in out[b][c]:
                d[round(k[0], 4)] = k[1]
            out[b][c] = sorted(d.items())
    return out


def at(t, pose):
    """Une image clé par canal d'une pose {os: {canal: (x, y, z)}}."""
    return {b: {c: [(t, v)] for c, v in ch.items()} for b, ch in pose.items()}


def zero_like(*poses):
    z = {}
    for p in poses:
        for b, ch in p.items():
            for c in ch:
                z.setdefault(b, {})[c] = (1, 1, 1) if c == "scale" else (0, 0, 0)
    return z


# ---- poses partagées
CROUCH = {  # deux poings au sol devant lui (comme roots), pieds à plat
    "body": {"rot": (-34, 0, 0), "pos": (0, -12, -2)},
    "head": {"rot": (20, 0, 0)},
    "arm_left": {"rot": (64, 0, -4)}, "arm_right": {"rot": (64, 0, 4)},
    "forearm_left": {"rot": (0, 0, 0), "pos": (0, -6, 0)}, "forearm_right": {"rot": (0, 0, 0), "pos": (0, -6, 0)},
    "leg_left": {"rot": (30, 0, 0), "pos": (0, -3, 0)}, "leg_right": {"rot": (30, 0, 0), "pos": (0, -3, 0)},
    "shin_left": {"rot": (-45, 0, 0)}, "shin_right": {"rot": (-45, 0, 0)},
}
CHARGE0 = {  # première image de animation.sylvan_guardian.charge
    "body": {"rot": (-28, 0, 0), "pos": (0, -3, -4)}, "head": {"rot": (-10, 0, 0)},
    "leg_left": {"rot": (38, 0, 0)}, "leg_right": {"rot": (-30, 0, 0)},
    "shin_left": {"rot": (-10, 0, 0)}, "shin_right": {"rot": (-10, 0, 0)},
    "arm_left": {"rot": (-35, 0, 10)}, "arm_right": {"rot": (10, 0, -10)},
    "heart_bark_left": {"rot": (0, -105, 0)}, "heart_bark_right": {"rot": (0, 105, 0)},
}
CURL = {  # fin de gather = début de burst
    "body": {"rot": (-22, 0, 0), "pos": (0, -9, 1)},
    "head": {"rot": (-12, 0, 0)},
    "arm_left": {"rot": (20, 30, -60)}, "arm_right": {"rot": (20, -30, 60)},
    "forearm_left": {"rot": (40, 0, 0)}, "forearm_right": {"rot": (40, 0, 0)},
    "fist_left": {"rot": (10, 0, 0)}, "fist_right": {"rot": (10, 0, 0)},
    "leg_left": {"rot": (24, 0, 0), "pos": (0, -2, 0)}, "leg_right": {"rot": (24, 0, 0), "pos": (0, -2, 0)},
    "shin_left": {"rot": (-38, 0, 0)}, "shin_right": {"rot": (-38, 0, 0)},
    "heart_bark": {"scale": (0.94, 0.94, 1.0), "pos": (0, 0, 1.2)},
    "heart_bark_left": {"rot": (0, 6, 0)}, "heart_bark_right": {"rot": (0, -6, 0)},
    "heart": {"scale": (0.9, 0.9, 0.9)},
    "crown": {"rot": (-4, 0, 0)}, "branch_1": {"rot": (0, 0, 14)}, "branch_2": {"rot": (0, 0, 8)},
    "branch_3": {"rot": (0, 0, -8)}, "branch_4": {"rot": (0, 0, -14)},
    "debris": {"pos": (0, -10, 0), "scale": (0.7, 0.7, 0.7)},
}
OPEN = {  # souffle : ouvert d'un coup
    "body": {"rot": (16, 0, 0), "pos": (0, 1, -3)},
    "head": {"rot": (30, 0, 0)},
    "arm_left": {"rot": (18, 0, 82)}, "arm_right": {"rot": (18, 0, -82)},
    "forearm_left": {"rot": (14, 0, 0)}, "forearm_right": {"rot": (14, 0, 0)},
    "fist_left": {"rot": (0, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
    "leg_left": {"rot": (-6, 0, 8), "pos": (0, 0, 0)}, "leg_right": {"rot": (-6, 0, -8), "pos": (0, 0, 0)},
    "shin_left": {"rot": (0, 0, 0)}, "shin_right": {"rot": (0, 0, 0)},
    "heart_bark": {"scale": (1, 1, 1), "pos": (0, 0, 0)},
    "heart_bark_left": {"rot": (0, -112, 0)}, "heart_bark_right": {"rot": (0, 112, 0)},
    "heart": {"scale": (1.35, 1.35, 1.35)},
    "crown": {"rot": (14, 0, 0)}, "branch_1": {"rot": (0, 0, -16)}, "branch_2": {"rot": (0, 0, -8)},
    "branch_3": {"rot": (0, 0, 8)}, "branch_4": {"rot": (0, 0, 16)},
    "debris": {"pos": (0, 18, 0), "scale": (1.4, 1.4, 1.4)},
}


RAISED = {  # proposition A : debout, bras levés en V, il tire la lumière vers son cœur
    "body": {"rot": (10, 0, 0), "pos": (0, -1, 1)},
    "head": {"rot": (26, 0, 0)},
    "arm_left": {"rot": (158, 0, -30)}, "arm_right": {"rot": (158, 0, 30)},
    "forearm_left": {"rot": (16, 0, 0)}, "forearm_right": {"rot": (16, 0, 0)},
    "fist_left": {"rot": (0, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
    "leg_left": {"rot": (10, 0, 0), "pos": (0, -1, 0)}, "leg_right": {"rot": (10, 0, 0), "pos": (0, -1, 0)},
    "shin_left": {"rot": (-18, 0, 0)}, "shin_right": {"rot": (-18, 0, 0)},
    "heart_bark": {"scale": (1, 1, 1), "pos": (0, 0, 0)},
    "heart_bark_left": {"rot": (0, -22, 0)}, "heart_bark_right": {"rot": (0, 22, 0)},
    "heart": {"scale": (1.2, 1.2, 1.2)},
    "crown": {"rot": (10, 0, 0)}, "branch_1": {"rot": (0, 0, -14)}, "branch_2": {"rot": (0, 0, -6)},
    "branch_3": {"rot": (0, 0, 6)}, "branch_4": {"rot": (0, 0, 14)},
    "debris": {"pos": (0, 16, 0), "scale": (1.2, 1.2, 1.2)},
}
DRAWN = {  # proposition B : bras ramenés en arrière, torse bombé, cœur offert, tête baissée vers les joueurs
    "body": {"rot": (14, 0, 0), "pos": (0, -3, 2)},
    "head": {"rot": (-10, 0, 0)},
    "arm_left": {"rot": (-62, 0, 28)}, "arm_right": {"rot": (-62, 0, -28)},
    "forearm_left": {"rot": (30, 0, 0)}, "forearm_right": {"rot": (30, 0, 0)},
    "fist_left": {"rot": (0, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
    "leg_left": {"rot": (16, 0, 0), "pos": (0, -2, 0)}, "leg_right": {"rot": (16, 0, 0), "pos": (0, -2, 0)},
    "shin_left": {"rot": (-28, 0, 0)}, "shin_right": {"rot": (-28, 0, 0)},
    "heart_bark": {"scale": (1, 1, 1), "pos": (0, 0, 0)},
    "heart_bark_left": {"rot": (0, -22, 0)}, "heart_bark_right": {"rot": (0, 22, 0)},
    "heart": {"scale": (1.2, 1.2, 1.2)},
    "crown": {"rot": (-6, 0, 0)}, "branch_1": {"rot": (0, 0, 10)}, "branch_2": {"rot": (0, 0, 4)},
    "branch_3": {"rot": (0, 0, -4)}, "branch_4": {"rot": (0, 0, -10)},
    "debris": {"pos": (0, 6, 0), "scale": (1, 1, 1)},
}
GATHER_POSES = {"curl": CURL, "raised": RAISED, "drawn": DRAWN}


def gather_burst(P):
    """gather (5,5 s) vers la pose P, tremblement croissant de 1,2 à 5,4 s ; burst (1,5 s) part de P."""
    Z = zero_like(P)
    shake = {"body": {"rot": [], "pos": []}, "head": {"rot": []}, "crown": {"rot": []}}
    t, i = 1.2, 0
    while t < 5.4 - 1e-6:
        amp = ((t - 1.2) / (5.4 - 1.2)) ** 1.4
        s = 1 if i % 2 == 0 else -1
        shake["body"]["rot"].append((t, (P["body"]["rot"][0] - 0.6 * amp, 0, s * 2.6 * amp)))
        shake["body"]["pos"].append((t, (s * 0.9 * amp, P["body"]["pos"][1] - 0.5 * amp, P["body"]["pos"][2])))
        shake["head"]["rot"].append((t, (P["head"]["rot"][0], s * 3 * amp, -s * 2 * amp)))
        shake["crown"]["rot"].append((t, (P["crown"]["rot"][0], 0, -s * 5 * amp)))
        t = round(t + (0.2 - 0.12 * amp), 3)
        i += 1
    pulse = [K(0, 1, 1, 1), K(0.9, *P["heart"]["scale"])]
    for k in range(1, 9):   # le cœur bat de plus en plus vite
        t0 = 0.9 + 4.6 * (1 - (1 - k / 9) ** 1.6)
        pulse.append(K(round(t0, 3), *(v * 1.12 for v in P["heart"]["scale"])))
        pulse.append(K(round(t0 + 0.12, 3), *P["heart"]["scale"]))
    pulse.append(K(5.5, *P["heart"]["scale"]))
    gather = dict(length=5.5, loop="once", tracks=merge(
        at(0, Z), at(0.9, P), {b: {c: [(1.2, P[b][c])] for c in ("rot", "pos") if c in P[b]} for b in shake},
        shake, at(5.5, P), {"heart": {"scale": pulse}}))
    Z = zero_like(P, OPEN)
    burst = dict(length=1.5, loop="once", tracks=merge(
        at(0, {**Z, **P}), at(0.05, OPEN), at(0.45, OPEN), at(1.1, {**Z, "heart_bark_left": {"rot": (0, -30, 0)},
                                                                    "heart_bark_right": {"rot": (0, 30, 0)}}), at(1.5, Z),
        {"head_light": {"scale": [K(0, 1, 1, 1), K(0.05, 1.4, 1.4, 1.4), K(0.45, 1.2, 1.2, 1.2), K(0.8, 1, 1, 1), K(1.5, 1, 1, 1)]}}))
    return gather, burst


def new_anims(gather_style="raised"):
    A = {}
    # ------------------------------------------------------------------ hurl (2,0 s)
    hold_up = {  # rocher au-dessus de la tête, au plus haut à 0,8 s
        "body": {"rot": (12, 0, 0), "pos": (0, 0, 2)}, "head": {"rot": (14, 0, 0)},
        "arm_left": {"rot": (150, 0, -5)}, "arm_right": {"rot": (150, 0, 5)},
        "forearm_left": {"rot": (40, 0, 0), "pos": (0, 0, 0)}, "forearm_right": {"rot": (40, 0, 0), "pos": (0, 0, 0)},
        "leg_left": {"rot": (-8, 0, 0), "pos": (0, 0, 0)}, "leg_right": {"rot": (14, 0, 0), "pos": (0, 0, 0)},
        "shin_left": {"rot": (0, 0, 0)}, "shin_right": {"rot": (-14, 0, 0)},
    }
    release = {  # lâcher à 1,1 s : bras tendus vers l'avant et le haut
        "body": {"rot": (-14, 0, 0), "pos": (0, -2, -4)}, "head": {"rot": (12, 0, 0)},
        "arm_left": {"rot": (115, -10, -5)}, "arm_right": {"rot": (115, 10, 5)},
        "forearm_left": {"rot": (90, 0, 0), "pos": (0, 0, 0)}, "forearm_right": {"rot": (90, 0, 0), "pos": (0, 0, 0)},
        "leg_left": {"rot": (22, 0, 0), "pos": (0, -1.4, 0)}, "leg_right": {"rot": (-14, 0, 0), "pos": (0, -1.4, 0)},
        "shin_left": {"rot": (-20, 0, 0)}, "shin_right": {"rot": (-6, 0, 0)},
    }
    follow = {
        "body": {"rot": (-26, 0, 0), "pos": (0, -6, -5)}, "head": {"rot": (8, 0, 0)},
        "arm_left": {"rot": (58, 0, -6)}, "arm_right": {"rot": (58, 0, 6)},
        "forearm_left": {"rot": (8, 0, 0), "pos": (0, 0, 0)}, "forearm_right": {"rot": (8, 0, 0), "pos": (0, 0, 0)},
        "leg_left": {"rot": (26, 0, 0), "pos": (0, -2, 0)}, "leg_right": {"rot": (-10, 0, 0), "pos": (0, -2, 0)},
        "shin_left": {"rot": (-28, 0, 0)}, "shin_right": {"rot": (-12, 0, 0)},
    }
    rip = {  # arrache le bloc : se redresse, poings encore bas
        "body": {"rot": (-16, 0, 0), "pos": (0, -7, -1)}, "head": {"rot": (22, 0, 0)},
        "arm_left": {"rot": (58, 0, -8)}, "arm_right": {"rot": (58, 0, 8)},
        "forearm_left": {"rot": (30, 0, 0), "pos": (0, -2, 0)}, "forearm_right": {"rot": (30, 0, 0), "pos": (0, -2, 0)},
        "leg_left": {"rot": (20, 0, 0), "pos": (0, -1, 0)}, "leg_right": {"rot": (20, 0, 0), "pos": (0, -1, 0)},
        "shin_left": {"rot": (-30, 0, 0)}, "shin_right": {"rot": (-30, 0, 0)},
    }
    Z = zero_like(CROUCH, hold_up, release, follow, rip)
    A["hurl"] = dict(length=2.0, loop="once", tracks=merge(
        at(0, Z), at(0.3, CROUCH), at(0.38, CROUCH), at(0.55, rip), at(0.8, hold_up), at(0.9, hold_up),
        at(1.1, release), at(1.35, follow), at(1.6, follow), at(2.0, Z),
        {"crown": {"rot": [K(0), K(0.38), K(0.45, 0, 0, 5), K(0.52, 0, 0, -5), K(0.6), K(1.1), K(1.2, -12, 0, 0), K(1.45), K(2.0)]},
         "debris": {"pos": [K(0), K(0.38), K(0.5, 0, 9, 0), K(1.1, 0, 4, 0), K(2.0)]}}))

    # ------------------------------------------------------------------ volley (2,4 s)
    coil = {  # bras droit replié contre la poitrine, les cristaux y poussent
        "arm_right": {"rot": (0, -30, 0)}, "forearm_right": {"rot": (120, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
        "body": {"rot": (-4, -18, 0)}, "head": {"rot": (6, 14, 0)},
        "arm_left": {"rot": (-6, 0, 18)}, "forearm_left": {"rot": (20, 0, 0)},
        "leg_left": {"rot": (14, 0, 0)}, "leg_right": {"rot": (-12, 0, 0)},
    }

    def punch(yaw):  # bras droit tendu vers l'avant, à hauteur du cœur ; yaw = éventail
        arm = {-12: (50, -30, 10), 0: (50, -40, 10), 12: (50, -40, 30)}[yaw]
        fx = {-12: 60, 0: 60, 12: 30}[yaw]
        return {"arm_right": {"rot": arm}, "forearm_right": {"rot": (fx, 0, 0)}, "fist_right": {"rot": (-8, 0, 0)},
                "body": {"rot": (-10, 14 + yaw, 0)}, "head": {"rot": (2, -8 - yaw * 0.5, 0)},
                "arm_left": {"rot": (-24, 0, 22)}, "forearm_left": {"rot": (30, 0, 0)},
                "leg_left": {"rot": (20, 0, 0)}, "leg_right": {"rot": (-18, 0, 0)}}

    def back(yaw):
        return {"arm_right": {"rot": (20, -30, 0)}, "forearm_right": {"rot": (105, 0, 0)}, "fist_right": {"rot": (0, 0, 0)},
                "body": {"rot": (-4, -10 + yaw * 0.5, 0)}, "head": {"rot": (4, 6, 0)},
                "arm_left": {"rot": (-10, 0, 20)}, "forearm_left": {"rot": (24, 0, 0)},
                "leg_left": {"rot": (16, 0, 0)}, "leg_right": {"rot": (-14, 0, 0)}}
    Z = zero_like(coil, punch(0))
    A["volley"] = dict(length=2.4, loop="once", tracks=merge(
        at(0, Z), at(0.35, coil), at(0.85, coil), at(0.92, back(-12)), at(1.0, punch(-12)), at(1.08, punch(-12)),
        at(1.25, back(0)), at(1.4, punch(0)), at(1.48, punch(0)), at(1.65, back(12)), at(1.8, punch(12)),
        at(1.95, punch(12)), at(2.4, Z),
        {"forearm_right": {"scale": [K(0, 1, 1, 1), K(0.35, 1, 1, 1), K(0.6, 1.03, 1.03, 1.03), K(0.85, 1, 1, 1),
                                     K(0.9, 1.05, 1.05, 1.05), K(1.0, 1, 1, 1), K(2.4, 1, 1, 1)]},
         "crown": {"rot": [K(0), K(0.35, 0, 0, -4), K(0.85, 0, 0, -4), K(1.0, -6, 0, 3), K(1.4, -6, 0, -3), K(1.8, -6, 0, 3), K(2.4)]}}))

    # ------------------------------------------------------------------ gather (5,5 s) et burst (1,5 s)
    A["gather"], A["burst"] = gather_burst(GATHER_POSES[gather_style])
    # ------------------------------------------------------------------ charge_start (1,0 s)
    scrape_back = {"leg_right": {"rot": (-32, 0, 0)}, "shin_right": {"rot": (-34, 0, 0)}}
    scrape_fwd = {"leg_right": {"rot": (6, 0, 0)}, "shin_right": {"rot": (-4, 0, 0)}}
    low = {"body": {"rot": (-10, 0, 0), "pos": (0, -3, -1)}, "head": {"rot": (-24, 0, 0)},
           "arm_left": {"rot": (-14, 0, 14)}, "arm_right": {"rot": (-14, 0, -14)},
           "leg_left": {"rot": (14, 0, 0)}, "shin_left": {"rot": (-16, 0, 0)}}
    Z = zero_like(CHARGE0, scrape_back, low)
    A["charge_start"] = dict(length=1.0, loop="once", tracks=merge(
        at(0, Z), at(0.15, {**low, **scrape_fwd}), at(0.3, {**low, **scrape_back}), at(0.45, {**low, **scrape_fwd}),
        at(0.62, {**low, **scrape_back}), at(0.78, {**low, "leg_right": {"rot": (-30, 0, 0)}, "shin_right": {"rot": (-14, 0, 0)}}),
        at(1.0, CHARGE0),
        {"heart_bark_left": {"rot": [K(0), K(0.75), K(1.0, 0, -105, 0)]},
         "heart_bark_right": {"rot": [K(0), K(0.75), K(1.0, 0, 105, 0)]},
         "crown": {"rot": [K(0), K(0.3, -8, 0, 0), K(0.62, -8, 0, 0), K(1.0)]},
         "debris": {"pos": [K(0), K(0.3, 0, -2, 0), K(0.62, 0, -2, 0), K(1.0)]}}))

    # ------------------------------------------------------------------ rooted (boucle 3 s)
    R = dict(CROUCH)
    R["forearm_left"] = {"rot": (0, 0, 0), "pos": (0, -9, 0)}
    R["forearm_right"] = {"rot": (0, 0, 0), "pos": (0, -9, 0)}
    tracks = merge(at(0, R), at(3.0, R))
    tracks["body"] = {"rot": [K(0, -34), K(1.5, -37, 0, 0), K(3.0, -34)], "pos": [K(0, 0, -12, -2), K(1.5, 0, -13.5, -2), K(3.0, 0, -12, -2)]}
    tracks["head"] = {"rot": [K(0, 20), K(1.5, 16, 0, 0), K(3.0, 20)]}
    tracks["heart"] = {"scale": [K(0, 1, 1, 1), K(1.5, 1.1, 1.1, 1.1), K(3.0, 1, 1, 1)]}
    tracks["crown"] = {"rot": [K(0), K(1.5, -6, 0, 3), K(3.0)]}
    tracks["debris"] = {"pos": [K(0, 0, -6, 0), K(1.5, 0, -3, 0), K(3.0, 0, -6, 0)], "rot": [K(0), K(3.0, 0, -45, 0)]}
    A["rooted"] = dict(length=3.0, loop="loop", tracks=tracks)
    return A


def inject_more(path, model, anims):
    """Ajoute (ou remplace) seulement ces animations ; les autres restent telles quelles dans le fichier."""
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    tmp = path + ".tmp.bbmodel"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(data, f)
    G.inject(tmp, model, anims)
    with open(tmp, encoding="utf-8") as f:
        fresh = json.load(f)
    with open(tmp.replace(".bbmodel", ".animations.json"), encoding="utf-8") as f:
        fresh_simple = json.load(f)
    os.remove(tmp)
    os.remove(tmp.replace(".bbmodel", ".animations.json"))
    names = {a["name"] for a in fresh["animations"]}
    data["animations"] = [a for a in data["animations"] if a["name"] not in names] + fresh["animations"]
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
    sp = path.replace(".bbmodel", ".animations.json")
    simple = dict(fresh_simple, animations={})
    for a in data["animations"]:   # forme simple de toutes les animations du fichier, anciennes comprises
        bones = {}
        for an in a["animators"].values():
            for k in an["keyframes"]:
                d = k["data_points"][0]
                bones.setdefault(an["name"], {}).setdefault(k["channel"], []).append(
                    [k["time"], float(d["x"]), float(d["y"]), float(d["z"])])
        for ch in bones.values():
            for ks in ch.values():
                ks.sort(key=lambda k: k[0])
        simple["animations"][a["name"].split(".")[-1]] = {"length": a["length"], "loop": a["loop"], "bones": bones}
    with open(sp, "w", encoding="utf-8") as f:
        json.dump(simple, f, ensure_ascii=False, indent=1)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    inject_more(os.path.join(out, "sylvan_guardian.bbmodel"), "sylvan_guardian", new_anims())


if __name__ == "__main__":
    main()
