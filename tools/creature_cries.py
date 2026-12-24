"""Cris des creatures paisibles de The Rift, par synthese (numpy). Propositions a ecouter : rien n'est encore branche dans le mod.

Deuxieme version (Luc a refuse la premiere, et ne veut pas de vrais cris d'animaux : "le rendu rendra pas bien dans Minecraft") :
cris courts, secs, un peu bruts, comme ceux du jeu. Une vraie gorge est simulee (impulsions des cordes vocales, irregulieres,
passees dans des resonances qui bougent avec la bouche), au lieu d'une somme de notes pures noyee dans l'echo.
Trois propositions par creature pour que Luc choisisse : A et B par synthese, C tiree des bruits de creatures inventees de
rubberduck (opengameart.org, "80 CC0 creature SFX" 1 et 2, domaine public CC0), ralentis ou acceleres. C demande soundfile dans
PYTHONPATH et la variable RIFT_CC0 = dossier qui contient pack1 et pack2 ; sans elle, la planche n'a que A et B.

Usage : python -B tools/creature_cries.py <dossier>   ecrit un WAV par son et la planche d'ecoute cris.html
Une fois valides : garder la proposition choisie, encoder en Ogg, enregistrer les evenements dans SoundContent et remplacer les
SoundEvents de Minecraft dans dimension/entity.
"""
import base64
import concurrent.futures
import io
import os
import sys
import wave

import numpy as np

from make_sounds import SR, TAU, at, bell, bp, env_ad, fade, lerp_curve, lp, noise, normalize, reverb, tanh_sat, trim_tail

VOICES = {}


def voice(creature, style, label):
    def deco(fn):
        VOICES[creature, style] = (fn, label)
        return fn
    return deco


def curve(points, n):
    """Points (part de la duree, valeur)."""
    return lerp_curve([(a * n / SR, v) for a, v in points], n)


def wander(n, hz, rng):
    """Hasard lisse entre -1 et 1."""
    k = max(4, int(n / SR * hz) + 2)
    return np.interp(np.arange(n), np.linspace(0, n, k), rng.uniform(-1, 1, k))


def resonate(x, freq, width):
    """Resonance dont la frequence (tableau) bouge."""
    r = np.exp(-np.pi * width / SR)
    b, c = (2 * r * np.cos(TAU * freq / SR)).tolist(), -r * r
    gain, y1, y2, out = 1 - r, 0.0, 0.0, []
    for v, k in zip(x.tolist(), b):
        y1, y2 = gain * v + k * y1 + c * y2, y1
        out.append(y1)
    return np.array(out)


def hiss(n, centre, rng, q=0.9):
    return noise(n / SR + 0.02, lambda t, f: bp(f, centre, q), rng)[:n]


def throat(dur, pitch, mouth, rng, rough=0.2, breath=0.1, attack=0.03, release=0.4):
    """Un souffle de voix. pitch : points (part, Hz) ; mouth : resonances [(points, largeur, force)] ; rough : raucite."""
    n = int(dur * SR)
    f0 = curve(pitch, n) * (1 + 0.02 * wander(n, 9, rng) + 0.06 * rough * wander(n, 70, rng))
    turns = np.cumsum(f0) / SR
    beat, phase = np.floor(turns).astype(int), turns % 1
    # impulsion des cordes vocales : ouverture douce, fermeture brusque ; une sur deux plus faible quand la voix est rauque
    pulse = np.where(phase < 0.62, np.sin(np.pi * (phase / 0.62) ** 1.7), 0)
    force = 1 - rough * (0.45 * (beat % 2) + 0.5 * rng.uniform(0, 1, beat[-1] + 1)[beat])
    source = np.diff(pulse * force, prepend=0) * SR / f0 * 0.12
    source += breath * hiss(n, 1800, rng, 0.5) * (0.35 + 0.65 * pulse)
    out = sum(a * resonate(source, curve(points, n), w) * np.sqrt(300 / w) for points, w, a in mouth)
    t = np.arange(n) / n
    return out / (np.max(np.abs(out)) + 1e-9) * np.clip(t * dur / attack, 0, 1) * np.clip((1 - t) / release, 0, 1) ** 1.3


def puff(dur, centre, rng, attack=0.02, q=0.8):
    n = int(dur * SR)
    x = hiss(n, centre, rng, q)
    return x / (np.max(np.abs(x)) + 1e-9) * env_ad(n, attack, dur * 0.7, 3)


def tick(freq, dur, rng, dirt=0.4):
    """Claquement sec : langue, pierre ou carapace."""
    n = int(dur * SR)
    x = resonate(np.r_[1.0, np.zeros(n - 1)] + dirt * 0.1 * rng.normal(size=n) * np.exp(-np.arange(n) / SR * 400),
                 np.full(n, float(freq)), 3 / dur)
    return x / (np.max(np.abs(x)) + 1e-9)


def join(parts):
    """Parties (debut en secondes, force, son)."""
    total = max(int(s * SR) + len(x) for s, _, x in parts) + 1
    return sum(g * at(x, s, total) for s, g, x in parts)


def dirty(x, top=6500, drive=1.6):
    """Grain des sons du jeu : aigus coupes, legere saturation."""
    x = tanh_sat(x / (np.max(np.abs(x)) + 1e-9), drive)
    spec = np.fft.rfft(x)
    return np.fft.irfft(spec / (1 + (np.fft.rfftfreq(len(x), 1 / SR) / top) ** 6), n=len(x))


def mood(kind, rng):
    """Duree, hauteur, raucite en plus, chute finale de la hauteur, selon le cri."""
    k = rng.uniform(0.92, 1.09)
    return {"hurt": (0.5, 1.35 * k, 0.3, 0.85), "death": (1.35, 1.1 * k, 0.25, 0.5)}.get(kind, (1.0, k, 0.0, 1.0))


# ---------------------------------------------------------------- glaneur : grosse bete a carapace

@voice("rift_gleaner", "A", "gros mugissement rauque")
def gleaner_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    d *= rng.uniform(0.8, 1.05)
    return dirty(throat(d, [(0, 82 * p), (.25, 118 * p), (.6, 108 * p), (1, 76 * p * end)],
                        [([(0, 280), (.35, 560), (1, 320)], 90, 1), ([(0, 750), (.35, 1020), (1, 700)], 130, .6),
                         ([(0, 2300), (1, 2100)], 250, .15)], rng, .35 + r, .12, .05), 4000, 2)


@voice("rift_gleaner", "B", "grognements courts et souffle de naseaux")
def gleaner_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = [], 0
    for i in range({"idle": int(rng.integers(2, 4)), "hurt": 1}.get(kind, 2)):
        last = d if kind == "death" and i else min(d, 1)
        parts.append((s, 1 - .15 * i, throat(.24 * last, [(0, 70 * p), (.3, 98 * p), (1, 62 * p * end)],
                                             [([(0, 380), (1, 300)], 100, 1), ([(0, 1150), (1, 900)], 180, .5)], rng, .6 + r, .2, .015)))
        s += .24 * last + rng.uniform(.05, .1)
    parts.append((s, .3, puff(.3, 900, rng, .05)))
    return dirty(join(parts), 4000, 2)


# ---------------------------------------------------------------- oiseau des nuages : rond et duveteux

@voice("cloud_bird", "A", "petits « pou-ip » de gorge")
def bird_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = [], 0
    for i in range(int(rng.integers(2, 4)) if kind == "idle" else 1):
        n = d * rng.uniform(.13, .2) * (2 if kind != "idle" else 1)
        parts.append((s, 1, throat(n, [(0, 330 * p), (.55, 470 * p), (1, 560 * p * end)],
                                   [([(0, 480), (.5, 900), (1, 1200)], 160, 1), ([(0, 1700), (1, 2600)], 250, .45)], rng, .12 + r, .1, .015, .3)))
        s += n + rng.uniform(.04, .1)
    return dirty(join(parts), 7000, 1.4)


@voice("cloud_bird", "B", "caquètement doux et nasillard")
def bird_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = [], 0
    for i in range(int(rng.integers(3, 6)) if kind == "idle" else 2):
        n = .075 * (1 + i * .25) * (d if kind == "death" else 1) * (2 if kind == "death" and i else 1)
        parts.append((s, .7 + .1 * i, throat(n, [(0, 390 * p), (.3, 440 * p), (1, 300 * p * end)],
                                             [([(0, 1150), (1, 950)], 140, 1), ([(0, 2500), (1, 2200)], 250, .6)], rng, .4 + r, .1, .006, .4)))
        s += n + rng.uniform(.03, .07)
    return dirty(join(parts), 7000, 1.7)


# ---------------------------------------------------------------- tortue de cristal : lente, minerale

@voice("crystal_turtle", "A", "grincement de gorge très lent")
def turtle_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    x = throat(.7 * d, [(0, 26 * p), (.5, 44 * p), (1, 30 * p * end)],
               [([(0, 420), (.5, 620), (1, 400)], 110, 1), ([(0, 1300), (.5, 1600), (1, 1200)], 160, .55)], rng, .4 + r, .06, .04)
    return dirty(join([(0, 1, x), (.7 * d * .8, .35, tick(rng.uniform(2300, 2900), .12, rng))]), 5500, 1.8)


@voice("crystal_turtle", "B", "souffle grave et cailloux")
def turtle_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    x = throat(.45 * d, [(0, 92 * p), (.3, 110 * p), (1, 70 * p * end)], [([(0, 300), (1, 260)], 90, 1), ([(0, 850), (1, 700)], 150, .4)],
               rng, .5 + r, .45, .05)
    stones = [(.1 + i * rng.uniform(.05, .08), .4, tick(rng.uniform(1100, 2100), .05, rng, 1)) for i in range(3)]
    return dirty(join([(0, 1, x)] + stones), 5000, 1.6)


# ---------------------------------------------------------------- poisson de faille

def slap(rng, low):
    n = int(.11 * SR)
    x = noise(.13, lambda t, f: lp(f, 3200 * np.exp(-t * 30) + low), rng)[:n] * env_ad(n, .001, .07, 5)
    return x / np.max(np.abs(x))


def blob(rng, f, dur, up):
    n = int(dur * SR)
    return np.sin(TAU * np.cumsum(curve([(0, f), (1, f * up)], n)) / SR) * env_ad(n, .004, dur * .8, 4)


@voice("rift_fish", "A", "claques mouillées")
def fish_a(kind, rng):
    k = rng.uniform(.9, 1.15)
    parts = [(0, 1, slap(rng, 260 * k)), (.07, .6, slap(rng, 420 * k))]
    if kind != "flop":
        parts.append((.03, .7, blob(rng, 330 * k, .1, .55)))
    if kind == "death":
        parts += [(.2 + .09 * i, .5 - .1 * i, blob(rng, (420 - 70 * i) * k, .07, 1.7)) for i in range(3)]
    return dirty(join(parts), 6000, 1.6)


@voice("rift_fish", "B", "« bloup » caoutchouteux")
def fish_b(kind, rng):
    k = rng.uniform(.88, 1.15) * (1.3 if kind == "hurt" else 1)
    parts = [(0, 1, blob(rng, 210 * k, .09, 2.3)), (0, .35, slap(rng, 300))]
    if kind != "hurt":
        parts.append((.11, .7, blob(rng, 260 * k, .07, 2)))
    if kind == "death":
        parts.append((.22, .9, blob(rng, 380, .3, .3)))
    return dirty(join(parts), 6000, 1.5)


# ---------------------------------------------------------------- luciole de faille : minuscule

@voice("rift_firefly", "A", "petit bourdonnement curieux")
def firefly_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = [], 0
    for n in ([.09, .16] if kind == "idle" else [.3 * d]):
        parts.append((s, 1, throat(n, [(0, 190 * p), (.6, 255 * p), (1, 290 * p * end)],
                                   [([(0, 1900), (1, 2700)], 350, 1), ([(0, 4200), (1, 4600)], 600, .5)], rng, .3 + r, .05, .015, .3)))
        s += n + .04
    return dirty(join(parts), 8000, 1.5)


@voice("rift_firefly", "B", "cliquetis d'insecte")
def firefly_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    count = {"idle": int(rng.integers(3, 6)), "hurt": 4}.get(kind, 7)
    step = {"idle": .055, "hurt": .022}.get(kind, .05)
    return dirty(join([(i * step * (1 + (.12 * i if kind == "death" else 0)), 1 - i / count * .5,
                        tick(3100 * p * end ** (i / count) * rng.uniform(.96, 1.04), .035, rng, .6)) for i in range(count)]), 9000, 1.3)


# ---------------------------------------------------------------- phalene prismatique : ailes seches

def flaps(rng, count, rate, centre, fall=1.0):
    parts, s = [], 0
    for i in range(count):
        parts.append((s, rng.uniform(.6, 1) * (1 - .5 * i / count), puff(.05, centre * rng.uniform(.85, 1.15), rng, .008, 1.1)))
        s += 1 / rate * fall ** -i * rng.uniform(.9, 1.1)
    return parts


@voice("prism_moth", "A", "battement d'ailes de papier")
def moth_a(kind, rng):
    if kind == "hurt":
        return dirty(join(flaps(rng, 3, 30, 2600) + [(0, .8, throat(.1, [(0, 620), (1, 480)], [([(0, 2600), (1, 2200)], 300, 1)],
                                                                         rng, .5, .2, .004))]), 8000)
    return dirty(join(flaps(rng, *((int(rng.integers(5, 8)), 19, 1500) if kind == "idle" else (8, 20, 1200, .88)))), 7000)


@voice("prism_moth", "B", "petits couinements grinçants")
def moth_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = flaps(rng, 3, 22, 1700), 0
    for i in range(2 if kind == "idle" else 1):
        n = .07 if kind == "idle" else .17 * d
        parts.append((s, 1.2, throat(n, [(0, 560 * p), (.4, 720 * p), (1, 600 * p * end)],
                                     [([(0, 2300), (1, 3000)], 280, 1), ([(0, 4300), (1, 4000)], 500, .3)], rng, .35 + r, .1, .008)))
        s += .12
    return dirty(join(parts), 8000, 1.5)


# ---------------------------------------------------------------- planeur des iles : lezard a membranes

@voice("isle_glider", "A", "« tok-kéh » de gecko géant")
def glider_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    parts, s = [], 0
    if kind == "idle":
        for i in range(int(rng.integers(2, 4))):
            parts.append((s, .8, tick(720 * p * rng.uniform(.95, 1.05), .05, rng, .8)))
            s += rng.uniform(.07, .1)
    parts.append((s, 1, throat(.32 * d, [(0, 210 * p), (.2, 330 * p), (1, 180 * p * end)],
                               [([(0, 700), (.25, 1250), (1, 800)], 150, 1), ([(0, 1900), (.25, 2500), (1, 1900)], 260, .6)], rng, .4 + r, .2, .008)))
    return dirty(join(parts), 6000, 1.9)


@voice("isle_glider", "B", "croassement et sifflement de reptile")
def glider_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    x = throat(.5 * d, [(0, 60 * p), (.4, 105 * p), (1, 70 * p * end)],
               [([(0, 800), (.4, 1150), (1, 750)], 170, 1), ([(0, 2100), (.4, 2700), (1, 2000)], 300, .7)], rng, .6 + r, .25, .02)
    return dirty(join([(0, 1, x), (.3 * d, .35, puff(.35, 3400, rng, .08))]), 6500, 1.9)


# ---------------------------------------------------------------- raie de faille : monture, douce et grave

@voice("rift_ray", "A", "« hou-ooh » chaud et grave")
def ray_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    return dirty(throat(.85 * d, [(0, 135 * p), (.35, 205 * p), (.55, 190 * p), (1, 128 * p * end)],
                        [([(0, 320), (.35, 520), (1, 330)], 80, 1), ([(0, 700), (.35, 980), (1, 680)], 120, .5),
                         ([(0, 2500), (1, 2300)], 300, .08)], rng, .12 + r, .14, .08), 4000, 1.5)


@voice("rift_ray", "B", "ronronnement qui monte en question")
def ray_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    purr = throat(.4 * d, [(0, 34 * p), (1, 52 * p)], [([(0, 330), (1, 420)], 100, 1), ([(0, 900), (1, 1100)], 160, .4)], rng, .3 + r, .1, .05, .15)
    call = throat(.38 * d, [(0, 150 * p), (1, 270 * p * end)], [([(0, 420), (1, 720)], 110, 1), ([(0, 1000), (1, 1500)], 180, .4)],
                  rng, .15 + r, .12, .03, .35)
    return dirty(join([(0, .8, purr), (.34 * d, 1, call)] if kind != "hurt" else [(0, 1, call)]), 4500, 1.6)


# ---------------------------------------------------------------- baleine des nues : enorme, entendue de loin

@voice("sky_whale", "A", "longue corne de gorge")
def whale_a(kind, rng):
    d, p, r, end = mood(kind, rng)
    x = throat(2.6 * d, [(0, 40 * p), (.2, 66 * p), (.65, 60 * p), (.8, 88 * p), (1, 50 * p * end)],
               [([(0, 180), (.3, 330), (.8, 420), (1, 200)], 70, 1), ([(0, 520), (.8, 860), (1, 500)], 120, .45)], rng, .3 + r, .12, .3, .35)
    return reverb(dirty(x, 2500, 1.8), 1.4, .22, rng, tone=1500)


@voice("sky_whale", "B", "deux appels, grave puis plaintif")
def whale_b(kind, rng):
    d, p, r, end = mood(kind, rng)
    low = throat(1.1 * d, [(0, 58 * p), (.4, 74 * p), (1, 52 * p)], [([(0, 240), (.4, 380), (1, 240)], 80, 1), ([(0, 650), (1, 600)], 130, .4)],
                 rng, .4 + r, .1, .12)
    high = throat(1.3 * d, [(0, 120 * p), (.3, 185 * p), (1, 105 * p * end)], [([(0, 360), (.3, 620), (1, 340)], 90, 1), ([(0, 900), (1, 800)], 150, .35)],
                  rng, .15 + r, .12, .12)
    return reverb(dirty(join([(0, 1, low), (.95 * d, .8, high)]), 3000, 1.6), 1.4, .22, rng, tone=1800)


# ---------------------------------------------------------------- proposition C : bruits CC0, (fichier, vitesse)

PACKS = os.environ.get("RIFT_CC0")
TAKES = {
    "rift_gleaner": ("grosses bêtes grognonnes", [("grunt_01", .7), ("grunt_07", .6), ("troll_02", .65)],
                     [("grunt_03", .8), ("troll_03", .8)], ("monster_20", .75)),
    "cloud_bird": ("petites voix mignonnes", [("cute_10", 1.3), ("cute_07", 1.35), ("cute_04", 1.25)],
                   [("cute_06", 1.6), ("cute_01", 1.5)], ("cute_09", 1.1)),
    "crystal_turtle": ("grommellements et cailloux", [("burp_01", .5), ("grunt_05", .75), ("misc_10", .9)],
                       [("misc_09", .9), ("grunt_02", .8)], ("roar_06", .7)),
    "rift_fish": ("bruits gluants", [("slime_02", 1.2), ("slime_07", 1.1), ("slime_08", 1.3)],
                  [("slime_03", 1.5), ("misc_12", 1.6)], ("burble_02", 1.2)),
    "rift_firefly": ("insecte minuscule", [("bug_02", 1.4), ("bug_04", 1.6), ("bug_10", 1.7)],
                     [("bug_12", 1.5), ("bug_08", 1.6)], ("bug_01", 1.2)),
    "prism_moth": ("insecte sec", [("bug_05", .9), ("bug_06", .9), ("bug_13", 1)], [("bug_09", 1.1), ("hurt_02", 1.7)], ("bug_07", .8)),
    "isle_glider": ("reptile étrange", [("weird_06", 1.2), ("barking_02", .9), ("alien_02", 1)],
                    [("hurt_02", .9), ("barking_01", 1.2)], ("die_01", .8)),
    "rift_ray": ("« ooh » grave", [("ooh", .65), ("howl", .5), ("weird_05", 1.1)], [("howl", .75), ("hurt_04", .8)], ("monster_12", .55)),
    "sky_whale": ("voix géante très ralentie", [("ooh", .42), ("howl", .3), ("weird_05", .7)],
                  [("monster_06", .6), ("hurt_04", .5)], ("monster_20", .45)),
}


def take(creature, kind, v, rng):
    import soundfile
    _, idle, hurt, death = TAKES[creature]
    name, speed = {"hurt": hurt, "death": [death]}.get(kind, idle)[v]
    path = next(os.path.join(d, name + ".ogg") for d, _, files in os.walk(PACKS) if name + ".ogg" in files)
    x, rate = soundfile.read(path, always_2d=True)
    x = x.mean(axis=1)
    x = np.interp(np.arange(0, len(x) - 1, speed * rate / SR), np.arange(len(x)), x)
    loud = np.nonzero(np.abs(x) > .02 * np.max(np.abs(x)))[0]
    x = fade(x[loud[0]:loud[-1] + 1], .004, .06)
    if creature == "crystal_turtle":
        x = join([(0, 1, x / np.max(np.abs(x))), (len(x) / SR * .6, .3, tick(rng.uniform(2300, 2900), .12, rng))])
    if creature == "sky_whale":
        return reverb(dirty(x, 3000, 1.4), 1.4, .22, rng, tone=1800)
    return dirty(x, 7500, 1.3)


if PACKS:
    for _creature, _take in TAKES.items():
        VOICES[_creature, "C"] = (None, _take[0])


# ---------------------------------------------------------------- planche d'ecoute

FR = {"rift_gleaner": "Glaneur", "cloud_bird": "Oiseau des nuages", "crystal_turtle": "Tortue de cristal",
      "rift_fish": "Poisson de faille", "rift_firefly": "Luciole de faille", "prism_moth": "Phalène prismatique",
      "isle_glider": "Planeur des îles", "rift_ray": "Raie de faille", "sky_whale": "Baleine des nues"}
KIND = {"idle": "Cri habituel", "flop": "Hors de l'eau", "hurt": "Blessé", "death": "Mort"}


def render(key, v):
    creature, style, kind = key
    rng = np.random.default_rng(sum(map(ord, creature + style + kind)) * 101 + v * 7919)
    x = take(creature, kind, v, rng) if style == "C" else VOICES[creature, style][0](kind, rng)
    return normalize(fade(trim_tail(x), 0.002, 0.03))


def wav(x, rate):
    if rate != SR:   # la planche est plus legere a mi-frequence
        spec = np.fft.rfft(x)
        m = int(len(x) * rate / SR)
        x = np.fft.irfft(spec[:m // 2 + 1], n=m) * m / len(x)
    out = io.BytesIO()
    with wave.open(out, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    return out.getvalue()


def main(out):
    os.makedirs(out, exist_ok=True)
    jobs = [((c, style, kind), v) for c, style in VOICES for kind, count in
            (("flop" if c == "rift_fish" else "idle", 3), ("hurt", 2), ("death", 1)) for v in range(count)]
    with concurrent.futures.ProcessPoolExecutor(6) as pool:
        done = dict(zip(jobs, pool.map(render, *zip(*jobs))))
    cards = []
    for creature, name in FR.items():
        rows = []
        for style in "ABC":
            if (creature, style) not in VOICES:
                continue
            rows.append(f"<h3>{style} : {VOICES[creature, style][1]}</h3>")
            for kind in KIND:
                players = []
                for (key, v), x in done.items():
                    if key != (creature, style, kind):
                        continue
                    with open(os.path.join(out, f"{creature}_{style}_{kind}_{v + 1}.wav"), "wb") as fh:
                        fh.write(wav(x, SR))
                    spec, f = np.abs(np.fft.rfft(x)) ** 2, np.fft.rfftfreq(len(x), 1 / SR)
                    print(f"{creature:15} {style} {kind:6} {v + 1}  {len(x) / SR:5.2f} s  centre {np.sum(spec * f) / np.sum(spec):6.0f} Hz  "
                          f"niveau {np.sqrt(np.mean(x * x)):.2f}")
                    src = base64.b64encode(wav(x, SR // 2)).decode()
                    players.append(f'<button aria-label="{name}, {style}, {KIND[kind]}, variante {v + 1}" onclick="play(this)">{v + 1}'
                                   f'<audio src="data:audio/wav;base64,{src}"></audio></button>')
                if players:
                    rows.append(f"<div class=row><span>{KIND[kind]}</span>{''.join(players)}</div>")
        cards.append(f"<section><h2>{name}</h2>{''.join(rows)}</section>")
    html = """<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>Cris des créatures paisibles</title>
<meta name="claude:search" content="Planche d'écoute des cris de neuf créatures paisibles, une carte par créature, trois propositions A, B et C, avec des boutons numérotés qui jouent chaque variante. Fond violet sombre."><style>
body{font:16px/1.5 system-ui,sans-serif;background:#17121f;color:#ece6f5;margin:0 auto;max-width:60rem;padding:1.5rem}
main{display:grid;grid-template-columns:repeat(auto-fill,minmax(16rem,1fr));gap:1rem}
section{background:#231b30;border-radius:8px;padding:1rem}h1{font-size:1.5rem}h2{font-size:1.1rem;margin:0 0 .5rem}
h3{font-size:.95rem;font-weight:600;margin:.9rem 0 .2rem}
.row{display:flex;align-items:center;gap:.5rem;margin:.4rem 0}.row span{width:7rem;color:#b9adca}
button{min-width:44px;min-height:44px;border:1px solid #8f6fd0;border-radius:6px;background:#33264a;color:#fff;font:inherit;cursor:pointer}
button.on{background:#7d4fe0}button:focus-visible{outline:2px solid #82e6ff}</style></head><body>
<h1>Cris des neuf créatures paisibles</h1><p>Deuxième version, sans animaux réels. Pour chaque créature, choisissez A, B ou C. A et B sont fabriqués par calcul, C vient de bruits de créatures inventées, libres de droits. Chaque bouton est une variante : le jeu en tire une au hasard.</p><main>""" + "".join(cards) + """</main><script>
let last;function play(b){if(last){const a=last.querySelector('audio');a.pause();a.currentTime=0;last.classList.remove('on')}
const a=b.querySelector('audio');last=b;b.classList.add('on');a.onended=()=>b.classList.remove('on');a.play()}</script></body></html>"""
    with open(os.path.join(out, "cris.html"), "w", encoding="utf-8", newline="\n") as fh:
        fh.write(html)


if __name__ == "__main__":
    main(sys.argv[1])
