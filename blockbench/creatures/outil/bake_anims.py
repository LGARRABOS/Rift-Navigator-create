"""Met dans les .bbmodel les animations que le jeu calcule par formules (client/CreatureAnimations.java), en images
clés lisibles dans l'onglet Animate de Blockbench, au même format que les fichiers de Thibaud (abyss_prowler,
bark_golem) : repère de Blockbench 5, rotations X et Y de signe opposé au jeu, positions X et Y aussi.

    python3 bake_anims.py <dossier blockbench/creatures> [créature ...]   (sans nom : toutes celles de CLIPS)

Le modèle n'est pas touché : seules les animations du nom choisi sont ajoutées ou remplacées (les autres restent).
Ce qui dépend du jeu en direct (regard, virage, vitesse de marche, état) ne peut pas aller dans un clip : voir NOTES.
"""
import json
import math
import sys
import uuid

S = math.sin
C = math.cos
PI = math.pi


class Pose:
    """Même calcul que CreatureModel.Pose : rotations en radians et déplacements en pixels, repère du jeu.
    Les vitesses de wave(), spin() et cs() sont arrondies à un nombre entier de cycles sur la durée du clip, pour qu'une
    boucle se referme (écart noté dans NOTES quand il dépasse 5 %)."""

    def __init__(self, t=0.0, length=None, step_rate=0.0, stride=0.0, attack=0.0):
        self.age, self.length = t, length
        self.step, self.step_rate, self.stride, self.attack = t * step_rate, step_rate, stride, attack
        self.headYaw = self.headPitch = 0.0
        self.r, self.p, self.s, self.speeds = {}, {}, {}, []

    def snap(self, speed, per_tick=1.0):
        """Vitesse en radians par tick (per_tick : radians de la fonction par tick du clip)."""
        self.speeds.append(abs(speed * per_tick))
        if not self.length or speed == 0:
            return speed
        w = speed * per_tick
        k = max(1, round(abs(w) * self.length / (2 * PI)))
        return math.copysign(k * 2 * PI / self.length, w) / per_tick

    def wave(self, speed, phase):
        return S(self.age * self.snap(speed) + phase)

    def spin(self, speed):
        return self.age * self.snap(speed)

    def cs(self, f, phase=0.0, fn=None):
        """cos(step * f - phase) des pattes : step avance de step_rate par tick dans un clip de marche."""
        fn = fn or C
        if self.step_rate == 0:
            return fn(self.step * f - phase)
        return fn(self.step * self.snap(f, self.step_rate) - phase)

    def rot(self, n, x, y, z):
        a = self.r.setdefault(n, [0.0, 0.0, 0.0])
        a[0] += x; a[1] += y; a[2] += z

    def move(self, n, x, y, z):
        a = self.p.setdefault(n, [0.0, 0.0, 0.0])
        a[0] += x; a[1] += y; a[2] += z

    def scale(self, n, x, y, z):
        self.s[n] = [x, y, z]

    def pair(self, n, x, y, z):
        self.rot(n + "_left", x, y, z)
        self.rot(n + "_right", x, -y, -z)

    def walk(self, reach):
        s = self.cs(0.6662) * reach * self.stride
        self.rot("leg_front_left", s, 0, 0); self.rot("leg_back_right", s, 0, 0)
        self.rot("leg_front_right", -s, 0, 0); self.rot("leg_back_left", -s, 0, 0)


def clamp(v, a, b):
    return max(a, min(b, v))


def hit(p):
    return S(p.attack * PI)


# ------------------------------------------------------------------ formules du jeu, recopiées de CreatureAnimations
# Chaque créature est coupée en clips : « idle » (au repos, regard et virage exclus), « walk » (seulement ce que la
# marche ajoute, à jouer par-dessus idle selon la vitesse), « attack » (seulement le coup), etc.

def whale(p):
    p.move("body", 0, p.wave(0.04, 0) * 1.5, 0)
    p.pair("fin", 0, 0, p.wave(0.05, 0) * 0.3)
    p.rot("fin_left_tip", 0, 0, p.wave(0.05, -0.9) * 0.35)
    p.rot("fin_right_tip", 0, 0, -p.wave(0.05, -0.9) * 0.35)
    p.rot("tail", p.wave(0.05, 0.5) * 0.12, 0, 0)
    p.rot("tail_mid", p.wave(0.05, 0) * 0.16, 0, 0)
    p.rot("fluke", p.wave(0.05, -0.6) * 0.25, 0, 0)
    p.rot("jaw", max(0, S(p.age * 2 * PI / p.length) - 0.8), 0, 0)   # 0,013 en jeu : un cycle par boucle ici
    p.rot("tree", p.wave(0.04, 0.6) * 0.03, 0, p.wave(0.05, 0) * 0.025)
    p.rot("lantern", p.wave(0.05, -0.8) * 0.12, 0, p.wave(0.06, 0) * 0.1)


def gleaner_idle(p):
    p.move("body", 0, p.wave(0.1, 0) * 0.15, 0)


def gleaner_graze(p):
    graze = clamp((p.wave(0.012, 1) - 0.75) * 8, 0, 1)
    p.rot("head", graze * (0.7 + p.wave(0.5, 0) * 0.08), 0, 0)
    p.move("head", 0, graze * 3, 0)


def gleaner_walk(p):
    p.walk(1.2)


def bird_ground(p):
    peck = max(0, p.wave(0.03, 2) - 0.85) * 6
    p.rot("head", peck * (0.6 + p.wave(0.8, 0) * 0.3), 0, 0)


def bird_walk(p):
    swing = p.cs(1.1) * 1.1 * p.stride
    p.rot("leg_left", swing, 0, 0)
    p.rot("leg_right", -swing, 0, 0)


def bird_fly(p):
    p.pair("wing", 0, 0, -0.9 + p.wave(1.3, 0) * 0.8)
    p.rot("leg_left", 0.8, 0, 0)
    p.rot("leg_right", 0.8, 0, 0)
    p.rot("tail", p.wave(1.3, 1) * 0.15, 0, 0)


def turtle_idle(p):
    p.rot("tail", 0, p.wave(0.08, 0) * 0.2, 0)


def turtle_walk(p):
    p.walk(0.9)
    p.rot("shell", 0, 0, p.cs(0.6662) * 0.05 * p.stride)


def fish_swim(p):
    p.rot("body", 0, p.wave(0.6, 0) * 0.12, 0)
    p.rot("tail", 0, p.wave(0.6, -1) * 0.5, 0)
    p.rot("head", 0, p.wave(0.6, 1) * 0.1, 0)


def fish_flop(p):
    p.rot("body", 0, p.wave(1.3, 0) * 0.12, PI / 2)
    p.rot("tail", 0, p.wave(1.3, -1) * 0.5, 0)
    p.rot("head", 0, p.wave(1.3, 1) * 0.1, 0)
    p.move("body", 0, 3, 0)


def firefly_flap(p):
    p.pair("wing", 0, 0, p.wave(2.2, 0) * 0.7)


def firefly(p):
    p.move("body", 0, p.wave(0.15, 0) * 0.8, 0)
    p.pair("antenna", p.wave(0.2, 0) * 0.15, 0, 0)


def moth(p):
    p.move("body", 0, p.wave(0.6, 1.5) * 0.6, 0)
    p.rot("body", -0.15, 0, 0)
    p.pair("wing_front", 0, 0, -0.2 + p.wave(0.6, 0) * 0.9)
    p.pair("wing_back", 0, 0, -0.1 + p.wave(0.6, -0.5) * 0.7)
    p.pair("antenna", p.wave(0.1, 0) * 0.1, 0, 0)


def glider(p):
    flap = p.wave(0.12, 0) * 0.12 + max(0, p.wave(0.03, 0) - 0.6) * p.wave(0.45, 0) * 0.8
    p.pair("membrane", 0, 0, flap)
    p.pair("leg_front", 0, 0, flap)
    p.pair("leg_back", 0, 0, flap)
    p.rot("neck", 0, p.wave(0.05, 0) * 0.1, 0)
    p.rot("tail", p.wave(0.1, 1) * 0.08, p.wave(0.07, 0) * 0.15, 0)
    p.rot("tail_end", p.wave(0.1, 0) * 0.1, p.wave(0.07, -1) * 0.2, 0)
    p.pair("frill", 0, p.wave(0.06, 0) * 0.15, 0)


def ray_state(landed, tired):
    def f(p):
        pace = 0.12 if tired else 0.2
        reach = 0.06 if landed else 0.35
        p.pair("wing", 0, 0, p.wave(pace, 0) * reach)
        p.rot("wing_left_tip", 0, 0, p.wave(pace, -0.9) * reach * 1.2)
        p.rot("wing_right_tip", 0, 0, -p.wave(pace, -0.9) * reach * 1.2)
        p.rot("tail", p.wave(pace, 1) * 0.12, p.wave(0.08, 0) * 0.15, 0)
        p.rot("tail_end", p.wave(pace, 0) * 0.15, p.wave(0.08, -1) * 0.25, 0)
        p.pair("lobe", 0, p.wave(0.1, 0) * 0.12, 0)
    return f


def sentinel_idle(p):
    p.rot("neck", p.wave(0.05, 0) * 0.04, 0, 0)
    p.rot("tail", 0, p.wave(0.08, 0) * 0.2, 0)


def sentinel_walk(p):
    p.walk(0.7)
    p.rot("leg_front_left_lower", max(0, -p.cs(0.6662)) * 0.5 * p.stride, 0, 0)
    p.rot("leg_front_right_lower", max(0, p.cs(0.6662)) * 0.5 * p.stride, 0, 0)


def sentinel_attack(p):
    h = hit(p)
    p.rot("neck", h * 1.1, 0, 0)
    p.rot("head", h * 0.5, 0, 0)


def bramble_idle(p):
    for i in range(1, 7):
        p.rot(f"tendril_{i}", -0.15 + p.wave(0.12, i) * 0.08, 0, 0)
        p.rot(f"tendril_{i}_tip", p.wave(0.15, i * 2) * 0.2 - 0.3, 0, 0)
    p.rot("stalk", p.wave(0.09, 0) * 0.08, 0, p.wave(0.07, 1) * 0.08)
    p.rot("jaw", 0.15 + p.wave(0.2, 0) * 0.15, 0, 0)


def bramble_buried(depth):
    """Ronce enfoncée de depth (0 : sortie, 1 : sous terre), vrilles refermées."""
    def f(p):
        d = depth(p) if callable(depth) else depth
        for part in ("base", "stalk"):
            p.move(part, 0, d * 30, 0)
        for i in range(1, 7):
            p.move(f"tendril_{i}", 0, d * 30, 0)
            p.rot(f"tendril_{i}", -d * 0.8, 0, 0)
    return f


def bramble_attack(p):
    p.rot("stalk", hit(p) * 0.6, 0, 0)


def larva_idle(p):
    for i in range(1, 8):
        p.rot(f"segment_{i}", 0, p.wave(0.08, -i) * 0.02, 0)
    p.pair("antenna", p.wave(0.2, 0) * 0.15, 0, 0)
    p.pair("mandible", 0, p.wave(0.25, 0) * 0.1, 0)


def larva_walk(p):
    for i in range(1, 8):
        p.rot(f"segment_{i}", 0, p.cs(0.9, i * 0.9) * 0.16 * p.stride, 0)


def larva_legs(p):
    for i in range(1, 7):
        swing = p.cs(1.6, i) * 0.6 * p.stride
        p.rot(f"leg_{i}_left", 0, swing, 0)
        p.rot(f"leg_{i}_right", 0, swing, 0)


def larva_attack(p):
    p.pair("mandible", 0, -hit(p) * 0.6, 0)


def swarm(p):
    p.move("core", 0, p.wave(0.2, 0) * 0.8, 0)
    p.rot("core", p.spin(0.07), p.spin(0.11), 0)
    p.rot("ring_1", 0, p.spin(0.3), 0)
    p.rot("ring_2", 0, -p.spin(0.24), 0)


def strider_idle(p):
    p.move("body", 0, p.wave(0.08, 0) * 0.6, 0)
    p.rot("body", 0, p.spin(0.02), 0)


def strider_walk(p):
    for i in range(1, 5):
        ph = (i % 2) * PI
        p.rot(f"leg_{i}", 0, p.cs(0.5, -ph) * 0.35 * p.stride, 0)
        p.rot(f"leg_{i}_upper", -max(0, p.cs(0.5, -ph, S)) * 0.45 * p.stride, 0, 0)


def strider_attack(p):
    p.rot("leg_1_upper", -hit(p) * 0.9, 0, 0)
    p.rot("leg_4_upper", -hit(p) * 0.9, 0, 0)


def shooter_idle(p):
    p.move("root", 0, p.wave(0.08, 0) * 1.2, 0)
    for side in ("north", "east", "south", "west"):
        p.rot(f"petal_{side}", 0.45 + p.wave(0.06, 0) * 0.04, 0, 0)
    p.rot("core", 0, p.spin(0.05), 0)
    p.rot("orbit", 0, p.spin(0.06), 0)


def shooter_open(p):
    for side in ("north", "east", "south", "west"):
        p.rot(f"petal_{side}", -min(1, p.age / 10) * 0.55, 0, 0)


def shooter_spin(p):
    p.rot("core", 0, p.spin(0.25), 0)


def jelly(p):
    pulse = p.wave(0.1, 0)
    p.move("bell", 0, -pulse * 1.2, 0)
    for i in range(1, 9):
        a = i * 2 * PI / 8
        sway = 0.08 + p.wave(0.1, -0.8) * 0.12
        p.move(f"tentacle_{i}", 0, -pulse * 1.2, 0)
        p.rot(f"tentacle_{i}", C(a) * sway + p.wave(0.05, i) * 0.05, 0, S(a) * sway)
        p.rot(f"tentacle_{i}_end", p.wave(0.09, i - 1) * 0.18, 0, p.wave(0.07, i) * 0.15)
    for i in range(1, 5):
        p.move(f"arm_{i}", 0, -pulse * 1.2, 0)
        p.rot(f"arm_{i}", p.wave(0.08, i) * 0.12, 0, p.wave(0.06, i * 2) * 0.1)


def shade_idle(p):
    for part in ("body", "head", "arm_left", "arm_right"):
        p.move(part, 0, p.wave(0.07, 0) * 1.2, 0)
    p.rot("head", 0, 0, p.wave(0.05, 0) * 0.06)
    p.rot("arm_left", p.wave(0.08, 0) * 0.08, 0, 0)
    p.rot("arm_right", p.wave(0.08, 1) * 0.08, 0, 0)
    for i in range(1, 5):
        p.rot(f"tatter_{i}", p.wave(0.12, i * 1.3) * 0.2, 0, 0)


def shade_walk(p):
    p.rot("body", 0.3, 0, 0)
    for i in range(1, 5):
        p.rot(f"tatter_{i}", 0.4, 0, 0)


def shade_aggressive(p):
    p.rot("arm_left", -1.1, 0, 0)
    p.rot("arm_right", -1.1, 0, 0)


def shade_attack(p):
    h = hit(p) * 1.2
    p.rot("arm_left", -h, 0, 0)
    p.rot("arm_right", -h, 0, 0)


# ------------------------------------------------------------------ clips
# (nom, durée en ticks ou None = choisie pour refermer la boucle, boucle, fonction, mode)
# mode : "idle" (âge), "walk" (pas : un cycle de jambes = WALK_TICKS, stride 1), "attack" (attack 0 -> 1 en
# ATTACK_TICKS), "once" (âge depuis le début de l'état)
WALK_TICKS = 20
ATTACK_TICKS = 6     # balancement de coup des créatures de Minecraft : attackTime monte de 0 à 1 en 6 ticks



# ------------------------------------------------------------------ Ermites et petites créatures du donjon des récifs
# (client/ReefDungeonClient.java). Chaque action du boss est un clip joué une fois, temps = ticks depuis le début de
# l'action ; « idle » (antennes, souffle, pinces) se joue en dessous. Les clips d'action ne contiennent que l'action.

def ease(time, start, ticks):
    t = clamp((time - start) / ticks, 0, 1)
    return t * t * (3 - 2 * t)


class Hermit:
    def __init__(self, deep):
        self.k = 2.2 if deep else 1.4
        self.deep = deep

    def legs(self, p, phase, walk, fold):
        for side in (1, -1):
            for i in range(3):
                q = phase + i * PI * 0.66 + (0 if side > 0 else PI)
                p.rot(f"leg_{side}_{i}", 0, side * S(q) * 0.34 * walk, side * (max(0, C(q)) * 0.3 * walk + fold * 0.7))
                p.rot(f"foot_{side}_{i}", 0, 0, -side * fold * 1.5)

    def claw(self, p, side, up, inward, open_):
        p.rot(f"arm{side}", -up, -side * inward, 0)
        p.rot(f"claw{side}", -up * 0.35, 0, 0)
        p.rot(f"jaw{side}", open_, 0, 0)

    def sink(self, p, blocks):
        p.move("root", 0, blocks * 16 / self.k, 0)

    def hide(self, p, t):
        k = max(0.05, 1 - t)
        for n in ("body", "arm1", "arm-1"):
            p.scale(n, k, k, k)
            p.move(n, 0, 0, 14 * t)
        for side in (1, -1):
            for i in range(3):
                p.scale(f"leg_{side}_{i}", k, k, k)
        p.move("shell", 0, 14 * t, -14 * t)

    # --- clips
    def idle(self, p):
        for side in (1, -1):
            p.rot(f"ant{side}", p.wave(0.11, side) * 0.12, 0, C(p.age * p.snap(0.09) + side) * 0.08)
        b = p.wave(0.07, 0)
        p.move("body", 0, b * 0.5, 0)
        p.move("shell", 0, b * 0.4, 0)

    def rest(self, p):
        """Pinces au repos : seulement sans action (IDLE, RETURN)."""
        b = p.wave(0.07, 0)
        self.claw(p, 1, b * 0.04, 0, 0.08 + b * 0.06)
        self.claw(p, -1, -b * 0.04, 0, 0.08 - b * 0.06)

    def waddle(self, p):
        """Coquille qui balance et petits sauts : un balancement par clip, donc deux sauts."""
        p.rot("shell", 0, 0, p.cs(0.55, 0, S) * 0.05)
        p.move("root", 0, -abs(S(p.step * 0.55)) * 1.2, 0)

    def walk(self, p):
        for side in (1, -1):
            for i in range(3):
                q = i * PI * 0.66 + (0 if side > 0 else PI)
                p.rot(f"leg_{side}_{i}", 0, side * p.cs(0.8, -q, S) * 0.34, side * max(0, p.cs(0.8, -q)) * 0.3)

    def action(self, name):
        def fn(p):
            t, age = p.age, p.age
            fold, legs, speed = 0, 0, 0
            if name == "death":
                e = ease(t, 0, 50)
                self.legs(p, 0, 0, e)
                self.claw(p, 1, -0.35 * e, 0, 0.4 * e)
                self.claw(p, -1, -0.35 * e, 0, 0.4 * e)
                p.rot("root", 0, 0, 0.28 * e + S(age * 1.4) * 0.05 * (1 - e))
                self.sink(p, 1.3 * e)
                return
            if name == "sleep":
                fold = 1
                self.claw(p, 1, -0.1, 0.5, 0)
                self.claw(p, -1, -0.1, 0.5, 0)
                self.sink(p, 1.1)
            elif name in ("wake", "roar"):
                rise = ease(t, 0, 28) if name == "wake" else 1
                fold = 1 - rise
                self.sink(p, 1.1 * (1 - rise))
                up = ease(t, 26, 14) * (1 - ease(t, 58, 12)) if name == "wake" else ease(t, 0, 10) * (1 - ease(t, 30, 10))
                for side in (1, -1):
                    self.claw(p, side, 0.6 * up - 0.1 * fold, -0.7 * up + 0.5 * fold, 0.6 * up * (0.7 + 0.3 * S(age * 1.1)))
                p.rot("root", -0.14 * up, 0, 0)
            elif name in ("claw", "vice"):
                up = ease(t, 2, 18) * (1 - ease(t, 25, 4))
                down = ease(t, 25, 4) * (1 - ease(t, 46, 8))
                self.claw(p, 1, 1.1 * up - 0.42 * down, -0.5 * up + 0.45 * down if name == "vice" else 0, 0.55 * up)
                if name == "vice":
                    self.claw(p, -1, 1.1 * up - 0.42 * down, -0.5 * up + 0.45 * down, 0.55 * up)
                else:
                    self.claw(p, -1, 0.2 * up, 0, 0.2)
                p.rot("root", -0.16 * up + 0.12 * down, 0, 0)
            elif name == "stuck":
                out = ease(t, 88, 12)
                tug = S(age * 0.8) * 0.08 * (1 - out)
                self.claw(p, 1, -0.42 * (1 - out) + tug, 0, 0)
                self.claw(p, -1, 0.35 * (1 - out) + tug, 0.2, 0.3)
                p.rot("root", (0.12 - tug) * (1 - out), tug * 1.2, 0)
            elif name == "sweep":
                back = ease(t, 2, 18) * (1 - ease(t, 24, 6))
                through = ease(t, 24, 6) * (1 - ease(t, 34, 8))
                self.claw(p, 1, 0.15 * back, -1.0 * back + 1.1 * through, 0.5 * back)
                p.rot("root", 0, 0.35 * back - 0.45 * through, 0)
            elif name in ("jets", "ink", "swell"):
                sw = ease(t, 4, 30) * (1 - ease(t, 90 if name == "swell" else 40, 10))
                for side in (1, -1):
                    self.claw(p, side, 0.25 * sw, -0.5 * sw, 0.2)
                p.scale("body", 1 + 0.12 * sw, 1 + 0.12 * sw, 1)
                p.rot("root", -0.12 * sw, 0, 0)
                p.move("root", 0, 0, S(age * 2) * 0.4 * sw)
            elif name in ("roll", "flood"):
                fold = ease(t, 0, 16)
                self.hide(p, fold)
            elif name == "back":
                legs, speed = 1, 0.7
                self.claw(p, 1, 0.5 + S(age * 0.5) * 0.3, -0.4, 0.4)
                self.claw(p, -1, 0.5 + C(age * 0.5) * 0.3, -0.4, 0.4)
            elif name == "stunned":
                e = ease(t, 0, 6) * (1 - ease(t, 90, 10) * (0 if self.deep else 1))
                for side in (1, -1):
                    self.claw(p, side, -0.3 * e, -0.5 * e, 0.5 * e)
                p.rot("root", 0.13 * e, 0, S(age * 0.18) * 0.09 * e)
                fold = 0.35 * e
                self.sink(p, 0.7 * e)
            elif name == "run":
                for side in (1, -1):
                    self.claw(p, side, 0.7, -0.2, 0.3)
                legs, speed = 1.2, 1.1
            elif name == "dress":
                e = ease(t, 0, 24)
                fold = 0.6 * (1 - abs(2 * e - 1))
                self.sink(p, 0.8 * fold)
            elif name == "surge":
                beat = max(0, S((t - 8) * PI / 12))
                for side in (1, -1):
                    self.claw(p, side, 0.9 * beat - 0.2, 0, 0.2)
                p.move("root", 0, -3 * beat, 0)
            elif name in ("bubbles", "pearls"):
                up = ease(t, 0, 12)
                self.claw(p, 1, 0.8 * up + S(age * 0.3) * 0.1, -0.2, 0.3)
                self.claw(p, -1, 0.8 * up + C(age * 0.3) * 0.1, -0.2, 0.3)
            elif name == "maelstrom":
                up = ease(t, 0, 20) * (1 - ease(t, 174, 5))
                for side in (1, -1):
                    self.claw(p, side, 0.5 * up, -0.9 * up, 0.4 * up)
            if speed:
                p.speeds.append(speed)   # pattes rapides : assez d'images clés
            self.legs(p, age * speed, legs, fold)
        return fn


HERMIT_ACTIONS = {"sleep": 20, "wake": 70, "roar": 40, "claw": 56, "stuck": 100, "sweep": 42, "jets": 64,
                  "roll": 170, "flood": 60, "back": 160, "stunned": 100, "run": 260, "dress": 30, "death": 60}
DEEP_ACTIONS = {"vice": 52, "ink": 46, "surge": 90, "swell": 110, "bubbles": 60, "pearls": 90, "maelstrom": 200}


def hermit_clips(deep, bare=False):
    h = Hermit(deep)
    acts = dict(HERMIT_ACTIONS, **DEEP_ACTIONS)   # toutes les actions partout : le jeu choisit, un clip ne manque jamais
    out = [("idle", None, "loop", h.idle, 0), ("rest", None, "loop", h.rest, 0),
           ("walk", WALK_TICKS, "loop", h.walk, 2 * PI / 0.8 / WALK_TICKS),
           ("waddle", WALK_TICKS, "loop", h.waddle, 2 * PI / 0.55 / WALK_TICKS)]
    for n, ticks in acts.items():
        loop = "loop" if n == "sleep" else ("hold" if n in ("flood", "death", "sleep") else "once")
        out.append((n, ticks, loop, h.action(n), 0))
    return out


def crab_idle(p):
    for side in (1, -1):
        p.rot(f"c{side}", -(0.15 + p.wave(0.12, side) * 0.08), 0, 0)


def crab_walk(p):
    for side in (1, -1):
        for i in range(3):
            q = i * 2.1 + (0 if side > 0 else PI)
            p.rot(f"l{side * (10 + i)}", 0, side * p.cs(1.6, -q, S) * 0.4, side * max(0, p.cs(1.6, -q)) * 0.4)
    p.move("body", 0, -abs(S(p.step * 0.8)), 0)   # même période que les pattes : pas d'arrondi


def crab_attack(p):
    for side in (1, -1):
        p.rot(f"c{side}", -hit(p) * 0.9, 0, 0)


def jar_idle(p):
    p.scale("body", 1, 1 + 0.01 * p.wave(0.1, 0), 1)


def jar_swollen(p):
    k = 1 + 0.08 * p.wave(1.6, 0)
    p.scale("body", 1.12 * k, 0.94 / k, 1.12 * k)
    p.rot("body", 0, 0, p.wave(2.2, 0) * 0.06)


def shell_hurt(p):
    p.rot("shell", 0, 0, p.wave(2.5, 0) * 0.05)


def W(fn, f=0.6662):
    return ("walk", WALK_TICKS, "loop", fn, 2 * PI / f / WALK_TICKS)


def A_(fn):
    return ("attack", ATTACK_TICKS, "once", fn, 0)


def I(name, fn, ticks=None):
    return (name, ticks, "loop", fn, 0)


CLIPS = {
    "reef_hermit": hermit_clips(False),
    "reef_hermit_bare": hermit_clips(False, bare=True),
    "reef_hermit_deep": hermit_clips(True),
    "moss_crab": [I("idle", crab_idle), W(crab_walk, 1.6), A_(crab_attack)],
    "spitting_jar": [I("idle", jar_idle), I("swollen", jar_swollen)],
    "reef_shell": [I("hurt", shell_hurt)],
    "sky_whale": [I("swim", whale, 628)],
    "rift_gleaner": [I("idle", gleaner_idle), I("graze", gleaner_graze), W(gleaner_walk)],
    "cloud_bird": [I("idle", bird_ground), W(bird_walk, 1.1), I("fly", bird_fly)],
    "crystal_turtle": [I("idle", turtle_idle), W(turtle_walk)],
    "rift_fish": [I("swim", fish_swim), I("flop", fish_flop)],
    "rift_firefly": [I("fly", firefly), I("flap", firefly_flap)],
    "prism_moth": [I("fly", moth)],
    "isle_glider": [I("glide", glider)],
    "rift_ray": [I("fly", ray_state(False, False)), I("fly_tired", ray_state(False, True)), I("landed", ray_state(True, False)),
                 I("landed_tired", ray_state(True, True))],
    "petrified_sentinel": [I("idle", sentinel_idle), W(sentinel_walk), A_(sentinel_attack)],
    "crystal_bramble": [I("idle", bramble_idle),
                        ("emerge", 4, "hold", bramble_buried(lambda p: 1 - min(1, p.age / 4)), 0),
                        I("warning", bramble_buried(lambda p: 0.88 - p.wave(1.5, 0) * 0.04), 21),
                        ("retreat", 8, "hold", bramble_buried(lambda p: min(1, p.age / 8)), 0),
                        A_(bramble_attack)],
    "bark_larva": [I("idle", larva_idle), W(larva_walk, 0.9), ("walk_legs", WALK_TICKS, "loop", larva_legs, 2 * PI / 1.6 / WALK_TICKS),
                   A_(larva_attack)],
    "shard_swarm": [I("idle", swarm)],
    "prismatic_strider": [I("idle", strider_idle), W(strider_walk, 0.5), A_(strider_attack)],
    "crystal_shooter": [I("idle", shooter_idle), ("aim", 10, "hold", shooter_open, 0), I("aim_spin", shooter_spin)],
    "void_jelly": [I("idle", jelly)],
    "torn_shade": [I("idle", shade_idle), ("walk", 20, "loop", shade_walk, 0), ("aggressive", 20, "loop", shade_aggressive, 0),
                   A_(shade_attack)],
}

NOTES = {
    "sky_whale": "Inclinaison du corps selon le regard et le virage : calculées en jeu. Mâchoire : une fois par boucle (31,4 s) au lieu de 24 s.",
    "rift_gleaner": "Regard calculé en jeu. graze = broutage, effacé par le jeu pendant la marche. walk = ce que la marche ajoute, dosé par la vitesse.",
    "cloud_bird": "Regard calculé en jeu. idle et walk au sol, fly en l'air.",
    "crystal_turtle": "Regard calculé en jeu ; cristaux montrés ou cachés par le jeu (tonte).",
    "rift_fish": "swim dans l'eau, flop hors de l'eau.",
    "isle_glider": "Inclinaison selon le regard et le virage : calculées en jeu.",
    "rift_ray": "Inclinaison selon le regard et le virage : calculées en jeu. Quatre états : en vol, fatiguée, posée, posée fatiguée.",
    "petrified_sentinel": "Regard (cou et tête) calculé en jeu. attack = coup de 6 ticks.",
    "crystal_bramble": "emerge (4 ticks) et retreat (8 ticks) suivent les phases du serveur, warning tant qu'elle guette ; ce sont des ajouts à idle. Regard et disparition sous terre (transparence) calculés en jeu.",
    "bark_larva": "Regard calculé en jeu ; walk (corps) et walk_legs (pattes) suivent la distance parcourue.",
    "shard_swarm": "Rotations continues : vitesses arrondies pour que la boucle se referme.",
    "prismatic_strider": "Le corps tourne sans fin : vitesse arrondie pour refermer la boucle.",
    "crystal_shooter": "aim = ouverture des pétales (10 ticks) ; aim_spin = cœur qui tourne plus vite, dosé par l'ouverture. Minutés par le serveur.",
    "reef_hermit": "Un clip par action du serveur, temps = depuis le début de l'action. Toujours : idle (antennes, souffle) ; waddle (coquille, petits sauts) et walk (pattes) dosés par le pas ; rest = pinces au repos sans action. Roulade et renversement : le corps entier tourne dans le rendu, hors des clips.",
    "reef_hermit_deep": "Comme reef_hermit, plus les attaques du second Ermite ; étourdi sans fin (stunned ne se relève pas).",
    "reef_hermit_bare": "Comme reef_hermit, sans coquille (toutes les actions sont là, le jeu choisit).",
    "moss_crab": "Marche suivant la distance parcourue ; attack = pinces levées.",
    "spitting_jar": "swollen = gonflée avant de cracher.",
    "reef_shell": "hurt = tremblement quand on la frappe ; la taille (petite ou grande) est donnée par le rendu.",
    "torn_shade": "Transparence qui vacille et regard : calculés en jeu. walk (dosé par la vitesse) et aggressive (bras levés) s'ajoutent à idle.",
}


def bake_clip(model, creature, clip):
    name, ticks, loop, fn, step_rate = clip
    mode = name if name in ("walk", "attack") and step_rate is not None else "idle"
    if ticks is None:   # durée qui referme au mieux toutes les ondes
        probe = Pose(0.0)
        fn(probe)
        speeds = [s for s in probe.speeds if s > 0]
        best = None
        for L in range(40, 801):
            err = max((abs(max(1, round(s * L / (2 * PI))) * 2 * PI / L - s) / s for s in speeds), default=0)
            if best is None or err < best[0] - 1e-9:
                best = (err, L)
            if err < 0.005:   # la plus courte boucle à moins de 0,5 % des vitesses du jeu
                break
        ticks = best[1]
        if best[0] > 0.05:
            print(f"  {creature}.{name} : vitesses arrondies jusqu'à {best[0] * 100:.0f} %")

    def at(t):
        if name == "attack":
            p = Pose(0, attack=min(1, t / ATTACK_TICKS))
        elif step_rate:
            p = Pose(t, ticks, step_rate=step_rate, stride=1.0)
        elif loop == "loop":
            p = Pose(t, ticks)
        else:
            p = Pose(t, None)
        fn(p)
        return p
    keys = 64 if loop == "loop" and ticks > 40 else max(8, ticks)
    probe = at(0.0)   # au moins 12 images clés par oscillation la plus rapide, sinon le clip perd des battements
    fastest = max(probe.speeds, default=0)
    keys = max(keys, math.ceil(12 * ticks * fastest / (2 * PI)))
    return bake(model, creature, name, ticks, loop, at, keys)


# ------------------------------------------------------------------ écriture

def to_bb(pose, bone):
    """Repère du jeu -> valeurs Blockbench 5 (même conversion inverse que tools/make_guardian.py, convert_axes)."""
    out = {}
    if bone in pose.r:
        x, y, z = pose.r[bone]
        out["rotation"] = (-math.degrees(x), -math.degrees(y), math.degrees(z))
    if bone in pose.p:
        x, y, z = pose.p[bone]
        out["position"] = (-x, -y, z)
    if bone in pose.s:
        out["scale"] = tuple(pose.s[bone])
    return out


def rnd(v):
    v = round(v, 3)
    return 0 if v == 0 else v


def keyframe(channel, t, v, interp="catmullrom"):
    return {"channel": channel, "data_points": [{"x": rnd(v[0]), "y": rnd(v[1]), "z": rnd(v[2])}],
            "uuid": str(uuid.uuid4()), "time": t, "color": -1, "interpolation": interp}


# Clips en rampe droite (sortie, retour, ouverture) : interpolation linéaire, sinon catmullrom les arrondit aux bouts.
LINEAR = {"emerge", "retreat", "aim"}


def bake(model, creature, name, ticks, loop, fn, keys=64):
    groups = {}
    for g in model["groups"]:
        groups.setdefault(g["name"], g["uuid"])      # nom en double (crêtes, cristaux) : le premier, comme le jeu
    length = round(ticks / 20, 2)
    while True:   # assez d'images clés pour qu'aucune rotation ne saute plus de 30° de l'une à la suivante
        times = sorted({round(length * i / keys, 2) for i in range(keys + 1)})
        poses = [(t, fn(t * 20)) for t in times]
        jump = max((abs(a - b) for (_, p), (_, q) in zip(poses, poses[1:]) for n in p.r
                    for a, b in zip(p.r[n], q.r.get(n, p.r[n]))), default=0)
        if math.degrees(jump) <= 30 or keys >= 640 or len(times) <= keys // 2:
            break
        keys *= 2
    animators = {}
    for bone, gid in groups.items():
        kfs = []
        for t, p in poses:
            for ch, v in to_bb(p, bone).items():
                kfs.append(keyframe(ch, t, v, "linear" if name in LINEAR else "catmullrom"))
        if not kfs:
            continue
        animators[gid] = {"name": bone, "type": "bone", "rotation_global": False, "quaternion_interpolation": False,
                          "keyframes": kfs}
    return {"uuid": str(uuid.uuid4()), "name": f"animation.{creature}.{name}", "loop": loop, "override": False,
            "length": length, "snapping": 20, "selected": False, "anim_time_update": "", "blend_weight": "",
            "start_delay": "", "loop_delay": "", "animators": animators}


def main(folder, names):
    for creature in names:
        path = f"{folder}/{creature}.bbmodel"
        with open(path, encoding="utf8") as fh:
            text = fh.read()
        model = json.loads(text)
        indent = len(text.split("\n")[1]) - len(text.split("\n")[1].lstrip(" ")) or None
        anims = model.get("animations", [])
        for clip in CLIPS[creature]:
            full = f"animation.{creature}.{clip[0]}"
            anims = [a for a in anims if a["name"] != full] + [bake_clip(model, creature, clip)]
        model["animations"] = anims
        with open(path, "w", encoding="utf8", newline="\n") as fh:
            json.dump(model, fh, indent=indent, ensure_ascii=False)
        print(creature, [a["name"] for a in anims])


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:] or list(CLIPS))
