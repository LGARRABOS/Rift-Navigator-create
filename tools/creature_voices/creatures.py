import numpy as np
from voice import *

C = {}


def creature(name, fr, en):
    def deco(fn):
        C[name] = (fn, fr, en)
        return fn
    return deco


def snuff(rng, dur=0.12, fc=900):
    n = int(SR * dur)
    x = rng.normal(0, 1, n)
    x = lowpass(highpass(x, fc * 0.5), fc * 2)
    return x * ad(n, 0.005, dur * 0.8) * 0.4


# --- Glaneur : herbivore trapu qui broute ; grognements nasaux doux, reniflements.
@creature("gleaner", "Glaneur", "Gleaner")
def gleaner(kind, rng):
    s = rng.uniform(0.92, 1.08)
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:   # "hm-hmm" content
            a = voice(0.22, [(0, 110 * s), (1, 100 * s)], [(0, 'm'), (1, 'u')], rng, size=1.6, nasal=0.5, d=0.08)
            b = voice(0.38, [(0, 118 * s), (0.4, 126 * s), (1, 96 * s)], [(0, 'm'), (0.5, 'o'), (1, 'u')], rng, size=1.6, nasal=0.4)
            return mix(0.75, (0, a, 1), (0.3, b, 1))
        if p == 1:   # reniflements puis grognement
            return mix(0.8, (0, snuff(rng), 1), (0.15, snuff(rng), 0.8),
                       (0.32, voice(0.42, [(0, 95 * s), (1, 85 * s)], [(0, 'o'), (1, 'u')], rng, size=1.7, breath=0.04), 1))
        return voice(0.55, [(0, 100 * s), (0.3, 135 * s), (1, 105 * s)], [(0, 'u'), (0.4, 'o'), (1, 'm')], rng, size=1.6, vib=0.02, vibrate=7)
    if kind == "hurt":
        return voice(0.28, [(0, 210 * s), (0.3, 240 * s), (1, 150 * s)], [(0, 'a'), (1, 'o')], rng, size=1.4, a=0.005, d=0.1, jitter=0.06)
    return mix(1.2, (0, voice(0.3, [(0, 200 * s), (1, 170 * s)], [(0, 'a'), (1, 'o')], rng, size=1.4, a=0.005), 1),
               (0.3, voice(0.85, [(0, 140 * s), (1, 60 * s)], [(0, 'o'), (0.6, 'u'), (1, 'm')], rng, size=1.6, vib=0.04, vibrate=6, d=0.5, breath=0.05), 1))


# --- Oiseau des nuages : sifflements chantes, voyelle "i", tres doux.
@creature("cloud_bird", "Oiseau des nuages", "Cloud bird")
def cloud_bird(kind, rng):
    s = rng.uniform(0.94, 1.06)
    def note(d, f1, f2, v='i'):
        return voice(d, [(0, f1 * s * 0.6), (1, f2 * s * 0.6)], [(0, v), (1, v)], rng, size=0.45, oq=0.9, jitter=0.005, a=0.01, d=d * 0.4, bw=0.6)
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            return mix(0.6, (0, note(0.12, 1300, 1700), 1), (0.16, note(0.12, 1500, 1900), 1), (0.32, note(0.22, 1800, 1400), 1))
        if p == 1:
            return mix(0.7, (0, note(0.35, 1100, 1650, 'e'), 1), (0.4, note(0.18, 1650, 1550), 0.8))
        parts = [(i * 0.07, note(0.06, 1700 + 120 * i, 1900 + 120 * i), 0.8) for i in range(5)]
        return mix(0.55, *parts)
    if kind == "hurt":
        return note(0.18, 2300, 1500, 'e')
    return mix(1.0, (0, note(0.2, 2100, 1600, 'e'), 1), (0.25, note(0.3, 1500, 1000), 0.9), (0.6, note(0.35, 1000, 600, 'u'), 0.7))


# --- Tortue de cristal : murmure grave + tintements de verre.
@creature("crystal_turtle", "Tortue de cristal", "Crystal turtle")
def crystal_turtle(kind, rng):
    s = rng.uniform(0.95, 1.05)
    def hum(d, f1, f2, v=(('m', 'o'))):
        return voice(d, [(0, f1 * s), (1, f2 * s)], [(0, v[0]), (1, v[1])], rng, size=2.0, nasal=0.3, a=0.08, d=d * 0.5, breath=0.03)
    def chime(f, d=0.8, g=1.0):
        return bell(f * rng.uniform(0.98, 1.02), d, rng, decay=0.5) * g
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            return mix(1.1, (0, hum(0.7, 75, 70), 1), (0.35, chime(880), 0.12))
        if p == 1:
            return mix(1.0, (0, chime(659), 0.15), (0.12, chime(988), 0.1), (0.25, hum(0.5, 82, 74, ('o', 'u')), 1))
        return mix(1.0, (0, hum(0.85, 70, 78, ('u', 'm')), 1), (0.5, chime(1319, 0.6), 0.08))
    if kind == "hurt":
        return mix(0.6, (0, chime(1109, 0.5), 0.3), (0, voice(0.25, [(0, 150 * s), (1, 110 * s)], [(0, 'o'), (1, 'u')], rng, size=1.8, a=0.005), 1))
    parts = [(0.05 * i + rng.uniform(0, 0.03), chime(rng.uniform(700, 1600), 0.6), 0.12) for i in range(8)]
    return mix(1.5, (0, hum(1.2, 90, 45, ('o', 'm')), 1), *parts)


# --- Poisson : "bloup" (formant qui monte vite), bulles.
@creature("rift_fish", "Poisson", "Fish")
def rift_fish(kind, rng):
    s = rng.uniform(0.9, 1.1)
    def bloop(f, d=0.07):
        return voice(d, [(0, f * s), (1, f * 1.15 * s)], [(0, 'u'), (1, 'a')], rng, size=0.7, oq=0.8, a=0.004, d=d * 0.6)
    if kind == "ambient":
        k = rng.integers(2, 5)
        return mix(0.5, *[(i * rng.uniform(0.07, 0.12), bloop(rng.uniform(280, 420)), rng.uniform(0.6, 1)) for i in range(k)])
    if kind == "hurt":
        return mix(0.2, (0, bloop(600, 0.06), 1), (0.06, bloop(480, 0.06), 0.8))
    return mix(0.9, *[(i * 0.09, bloop(520 - 50 * i, 0.08), 1 - 0.1 * i) for i in range(7)])


# --- Luciole : minuscules tintements chantants.
@creature("firefly", "Luciole", "Firefly")
def firefly(kind, rng):
    def ping(f, d=0.25, g=1):
        return bell(f, d, rng, decay=0.12, ratios=(1, 2.0, 3.01), amps=(1, .3, .1)) * g
    if kind == "ambient":
        base = rng.choice([1047, 1175, 1319, 1397, 1568])
        k = rng.integers(1, 4)
        return mix(0.45, *[(i * 0.08, ping(base * [1, 1.25, 1.5][i]), 0.6) for i in range(k)])
    if kind == "hurt":
        return mix(0.3, (0, ping(1760, 0.2), 0.6), (0.07, ping(1397, 0.2), 0.5))
    return mix(0.9, *[(i * 0.1, ping(1568 / 2 ** (i / 6)), 0.6 - 0.1 * i) for i in range(5)])


# --- Phalene prismatique : battements d'ailes feutres + petit roucoulement souffle.
@creature("prism_moth", "Phalène prismatique", "Prismatic moth")
def prism_moth(kind, rng):
    def flutter(d, rate=28, g=1):
        n = int(SR * d); t = np.arange(n) / SR
        x = lowpass(highpass(rng.normal(0, 1, n), 200), 1200)
        am = (0.5 + 0.5 * np.sin(2 * np.pi * rate * t)) ** 3
        return x * am * ad(n, 0.03, d * 0.5) * 0.3 * g
    def coo(d, f1, f2):
        return voice(d, [(0, f1), (1, f2)], [(0, 'i'), (1, 'u')], rng, size=0.6, oq=0.85, breath=0.25, a=0.03, d=d * 0.5, jitter=0.01)
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            return flutter(0.5, rng.uniform(24, 32))
        if p == 1:
            return mix(0.6, (0, flutter(0.3), 0.8), (0.2, coo(0.3, 900, 1100), 0.6))
        return coo(0.35, 1000, 820)
    if kind == "hurt":
        return mix(0.3, (0, flutter(0.2, 40), 1.2), (0, coo(0.15, 1500, 1200), 0.7))
    return mix(1.0, (0, flutter(0.4, 34), 1), (0.25, coo(0.6, 1100, 500), 0.7))


# --- Planeur des iles : lezard ; trilles grincants (voix en friture) et cliquetis.
@creature("isle_glider", "Planeur des îles", "Isle glider")
def isle_glider(kind, rng):
    s = rng.uniform(0.93, 1.07)
    def creak(d, f1, f2, r1=30, r2=30, v=('a', 'e')):
        # friture : f0 tres bas (impulsions espacees) filtre par formants aigus
        return voice(d, [(0, r1), (1, r2)], [(0, v[0]), (1, v[1])], rng, size=0.8 / s, oq=0.15, jitter=0.15, a=0.01, d=d * 0.3)
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            return creak(0.45, 0, 0, 28, 40)
        if p == 1:
            return mix(0.7, (0, creak(0.2, 0, 0, 35, 35, ('e', 'i')), 1), (0.3, creak(0.3, 0, 0, 40, 24, ('a', 'o')), 1))
        return voice(0.4, [(0, 380 * s), (0.5, 520 * s), (1, 420 * s)], [(0, 'a'), (1, 'e')], rng, size=0.9, jitter=0.08, breath=0.15)
    if kind == "hurt":
        return voice(0.22, [(0, 700 * s), (1, 500 * s)], [(0, 'e'), (1, 'a')], rng, size=0.85, jitter=0.1, breath=0.3, a=0.003)
    return mix(1.1, (0, voice(0.3, [(0, 600 * s), (1, 400 * s)], [(0, 'e'), (1, 'a')], rng, size=0.85, breath=0.2, a=0.003), 1),
               (0.3, creak(0.7, 0, 0, 40, 12, ('a', 'o')), 1))


# --- Raie : souffle chante "ouou" ample, comme un chant lointain.
@creature("rift_ray", "Raie", "Ray")
def rift_ray(kind, rng):
    s = rng.uniform(0.95, 1.05)
    def whoo(d, pts, v=(('u', 'o')), g=1):
        return voice(d, [(t, f * s) for t, f in pts], [(0, v[0]), (1, v[1])], rng, size=1.1, oq=0.75, breath=0.12, vib=0.01, vibrate=4.5, a=d * 0.3, d=d * 0.4) * g
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            return reverb(whoo(1.0, [(0, 200), (0.5, 250), (1, 210)]), rng, 1.0, 0.3)
        if p == 1:
            return reverb(mix(1.2, (0, whoo(0.5, [(0, 230), (1, 260)]), 1), (0.55, whoo(0.6, [(0, 250), (1, 195)], ('o', 'u')), 1)), rng, 1.0, 0.3)
        return reverb(whoo(0.8, [(0, 180), (0.7, 240), (1, 230)], ('o', 'a')), rng, 1.0, 0.3)
    if kind == "hurt":
        return reverb(whoo(0.3, [(0, 340), (1, 270)], ('a', 'o')), rng, 0.6, 0.2)
    return reverb(whoo(1.6, [(0, 280), (0.3, 300), (1, 110)], ('o', 'u')), rng, 1.4, 0.35)


# --- Baleine des nues : chant tres grave, long, glissandos de voyelles, grand echo.
@creature("sky_whale", "Baleine des nues", "Sky whale")
def sky_whale(kind, rng):
    s = rng.uniform(0.95, 1.05)
    def moan(d, pts, vt, g=1):
        sub = voice(d, [(t, f * s / 2) for t, f in pts], vt, rng, size=3.0, oq=0.7, breath=0.02, a=d * 0.25, d=d * 0.35)
        top = voice(d, [(t, f * s) for t, f in pts], vt, rng, size=2.6, oq=0.6, breath=0.05, vib=0.012, vibrate=3.5, a=d * 0.25, d=d * 0.35)
        return (top + 0.5 * sub) * g
    if kind == "ambient":
        p = rng.integers(3)
        if p == 0:
            x = moan(2.4, [(0, 70), (0.4, 95), (1, 80)], [(0, 'u'), (0.5, 'o'), (1, 'a')])
        elif p == 1:
            x = mix(3.0, (0, moan(1.2, [(0, 85), (1, 110)], [(0, 'o'), (1, 'a')]), 1),
                    (1.3, moan(1.6, [(0, 105), (0.5, 90), (1, 70)], [(0, 'a'), (0.6, 'o'), (1, 'u')]), 1))
        else:
            x = moan(2.0, [(0, 60), (0.6, 75), (1, 72)], [(0, 'm'), (0.5, 'u'), (1, 'o')])
        return reverb(x, rng, 2.2, 0.4, tone=2500)
    if kind == "hurt":
        return reverb(moan(0.7, [(0, 130), (1, 100)], [(0, 'a'), (1, 'o')]), rng, 1.5, 0.3, tone=2500)
    return reverb(moan(3.2, [(0, 110), (0.3, 120), (1, 40)], [(0, 'a'), (0.5, 'o'), (1, 'u')]), rng, 2.5, 0.45, tone=2000)
