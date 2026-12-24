"""Sons du donjon de la foret petrifiee et du Gardien sylvestre (synthese numpy, doux pour l'oreille).
Usage : python forest.py <dossier> [--ogg]  (sinon WAV pour la planche)"""
import os, sys, numpy as np
import ms, vc
from ms import SR, T, osc, lerp_curve, env_ad, noise, lp, hp, bp, at, thump, pad
SOUNDS = {}
def sound(part, name, variants=1, loop=False):
    def deco(fn):
        SOUNDS[f"{part}/{name}"] = dict(fn=fn, part=part, name=name, variants=variants, loop=loop); return fn
    return deco

def creak(dur, rng, f0=55, f1=40, rough=0.6):
    """Grincement de bois : impulsions irregulieres (frottement), filtrees en resonances de bois."""
    n = int(dur * SR)
    f = lerp_curve([(0, f0), (dur, f1)], n) * (1 + 0.15 * np.sin(np.cumsum(2 * np.pi * rng.uniform(2, 5) / SR * np.ones(n))))
    ph = np.cumsum(f / SR)
    tick = np.diff(np.floor(ph), prepend=0) > 0
    x = tick * (1 + rough * rng.standard_normal(n))
    X = np.fft.rfft(x); fr = np.fft.rfftfreq(n, 1 / SR)
    g = bp(fr, 320, 2.5) + 0.7 * bp(fr, 680, 3) + 0.4 * bp(fr, 1300, 4)
    y = np.fft.irfft(X * g * lp(fr, 2200, 2), n=n)
    return y / (np.std(y) + 1e-9)

def crackles(dur, count, rng, fc=1500, size=0.004):
    def g(r):
        m = int(r.uniform(0.5, 1.5) * size * SR)
        return r.standard_normal(m) * np.exp(-np.arange(m) / m * 5) * r.uniform(0.3, 1)
    x = ms.grains(dur, count, g, rng)
    X = np.fft.rfft(x); fr = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X * bp(fr, fc, 1.2) * lp(fr, 3000, 2), n=len(x))

def rumble(dur, rng, fc=90, swell=None):
    sw = swell or (lambda t: 1.0)
    return noise(dur, lambda t, f: lp(f, fc, 3) * hp(f, 25, 2) * sw(t), rng)

def whoosh(dur, rng, f0=300, f1=900, peak=0.5):
    return noise(dur, lambda t, f: bp(f, f0 + (f1 - f0) * np.sin(np.pi * np.clip(t / dur, 0, 1)), 2.0)
                 * np.sin(np.pi * np.clip(t / dur, 0, 1)) ** 2, rng)

def chime(f0, dur, rng, decay=1.2):
    return vc.lowpass(vc.bell(f0, dur, rng, decay=decay), 3000)

def breath(dur, rng, inhale=True, fc=700):
    n = int(dur * SR)
    e = np.sin(np.pi * np.linspace(0, 1, n)) ** 1.5
    x = noise(dur, lambda t, f: bp(f, fc * (1.15 if inhale else 0.85) ** (t / dur), 1.3) * lp(f, 1600, 2), rng)
    return x * e

# ------------------------------------------------------------------ Gardien

@sound("guardian", "idle", 3)
def idle(rng):
    d = 4.0; n = int(d * SR)
    a = breath(1.6, rng, True, 500 + rng.uniform(-60, 60)); b = breath(2.0, rng, False, 420)
    c = creak(1.4, rng, 40, 34) * env_ad(int(1.4 * SR), 0.4, 1.0, 3) * 0.25
    hum = osc(lerp_curve([(0, 48), (d, 45)], n)) * np.sin(np.pi * np.linspace(0, 1, n)) * 0.25
    return at(a, 0, n) * 0.8 + at(b, 1.8, n) + at(c, rng.uniform(0.5, 2.0), n) + hum

@sound("guardian", "awaken")
def awaken(rng):
    d = 4.5; n = int(d * SR)
    g = vc.voice(3.0, [(0, 52), (0.5, 72), (1, 62)], [(0, 'u'), (0.5, 'o'), (1, 'a')], rng, size=2.5, breath=0.05, a=0.6, d=0.8)
    c = creak(3.5, rng, 30, 60) * np.linspace(0.2, 1, int(3.5 * SR)) * 0.35
    k = crackles(3.5, 60, rng, 1200) * np.linspace(0.3, 1, int(3.5 * SR)) * 0.7
    shimmer = sum(chime(f, 2.5, rng, 2.0) for f in (330, 495, 660)) * 0.25
    return at(g, 0.5, n) * 0.9 + at(c, 0, n) + at(k, 0, n) + at(rumble(4.5, rng, 70), 0, n) * 0.4 \
        + at(thump(70, 30, 1.2, 0.6), 3.0, n) * 1.2 + at(shimmer, 3.1, n)

@sound("guardian", "slam", 2)
def slam(rng):
    d = 2.6; n = int(d * SR)
    w = whoosh(0.6, rng, 200, 500) * 0.35
    t = thump(rng.uniform(60, 70), 28, 1.4, 0.7) * 1.3
    debris = noise(1.6, lambda tt, f: lp(f, 900, 2) * np.exp(-tt * 3), rng) * 0.3
    k = crackles(1.0, 30, rng, 900) * np.exp(-np.arange(int(SR)) / SR * 3) * 0.5
    return at(w, 0, n) + at(t, 0.55, n) + at(debris, 0.56, n) + at(k, 0.6, n) + at(rumble(2.0, rng, 60), 0.55, n) * 0.5 * np.exp(-np.maximum(T(d) - 0.55, 0) * 1.5)

@sound("guardian", "sweep", 2)
def sweep(rng):
    d = 1.6; n = int(d * SR)
    w = whoosh(1.0, rng, 180, rng.uniform(600, 800)) * 0.8
    c = creak(1.0, rng, 50, 70) * env_ad(int(SR), 0.2, 0.6, 3) * 0.3
    return at(w, 0.1, n) + at(c, 0, n)

@sound("guardian", "roots", 2)
def roots(rng):
    d = 2.2; n = int(d * SR)
    r = rumble(2.0, rng, 110, lambda t: np.clip(t / 0.5, 0, 1) * np.exp(-np.maximum(t - 0.9, 0) * 2)) * 0.6
    k = crackles(1.6, 90, rng, 700, 0.006) * 0.9
    burst = noise(0.8, lambda t, f: lp(f, 1200, 2) * np.exp(-t * 5), rng) * 0.5
    return at(r, 0, n) + at(k, 0.3, n) + at(burst, 0.9, n) + at(thump(90, 45, 0.5, 0.25), 0.9, n) * 0.7

@sound("guardian", "exhausted")
def exhausted(rng):
    d = 3.5; n = int(d * SR)
    g = vc.voice(1.8, [(0, 60), (1, 38)], [(0, 'a'), (1, 'u')], rng, size=3.0, breath=0.25, a=0.1, d=1.2)
    b = breath(2.0, rng, False, 450) * 0.9
    open_ = sum(chime(f, 3.0, rng, 2.5) * 0.3 for f in (392, 523, 784))
    hum = osc(lerp_curve([(0, 196), (3, 200)], int(3 * SR))) * env_ad(int(3 * SR), 0.6, 2.0, 2) * 0.15
    return at(g, 0, n) * 0.8 + at(b, 0.2, n) + at(open_, 1.0, n) + at(hum, 1.0, n) + at(crackles(1.0, 20, rng, 2000), 0.9, n) * 0.4

@sound("guardian", "heart_hit", 3)
def heart_hit(rng):
    d = 1.6; n = int(d * SR); f0 = rng.choice([440, 494, 523])
    c = chime(f0, 1.5, rng, 0.9) + pad(chime(f0 * 1.5, 1.2, rng, 0.6), int(1.5 * SR)) * 0.4
    glass = noise(0.15, lambda t, f: bp(f, 2200, 1.5) * np.exp(-t * 30), rng) * 0.25
    return at(c, 0, n) + at(glass, 0, n) + at(thump(140, 80, 0.3, 0.12), 0, n) * 0.4

@sound("guardian", "bark_hit", 3)
def bark_hit(rng):
    d = 0.6; n = int(d * SR)
    k = thump(rng.uniform(150, 190), 90, 0.4, 0.09)
    wood = noise(0.3, lambda t, f: (bp(f, 380, 3) + 0.5 * bp(f, 800, 4)) * np.exp(-t * 25), rng) * 0.6
    return at(k, 0, n) + at(wood, 0, n)

@sound("guardian", "roar")
def roar(rng):
    d = 3.2; n = int(d * SR)
    v1 = vc.voice(2.6, [(0, 65), (0.25, 92), (0.7, 85), (1, 55)], [(0, 'o'), (0.3, 'a'), (1, 'o')], rng, size=2.4, breath=0.12, a=0.25, d=0.9, jitter=0.04)
    v2 = vc.voice(2.6, [(0, 98), (0.25, 138), (0.7, 128), (1, 82)], [(0, 'o'), (0.3, 'a'), (1, 'o')], rng, size=2.0, breath=0.08, a=0.3, d=0.9, jitter=0.03)
    c = creak(2.6, rng, 35, 30) * env_ad(int(2.6 * SR), 0.3, 1.8, 2) * 0.3
    return vc.lowpass(at(v1, 0, n) + 0.5 * at(v2, 0, n) + at(c, 0, n) + at(rumble(2.8, rng, 70), 0, n) * 0.25, 3000)

@sound("guardian", "step", 4)
def step(rng):
    d = 1.0; n = int(d * SR)
    t = thump(rng.uniform(50, 60), 30, 0.8, 0.35)
    soil = noise(0.4, lambda tt, f: lp(f, 600, 2) * np.exp(-tt * 10), rng) * 0.3
    c = creak(0.4, rng, 60, 50) * env_ad(int(0.4 * SR), 0.05, 0.3, 3) * 0.15
    return at(t, 0, n) + at(soil, 0, n) + at(c, 0.05, n)

@sound("guardian", "death")
def death(rng):
    d = 7.0; n = int(d * SR)
    g = vc.voice(3.5, [(0, 85), (0.3, 75), (1, 38)], [(0, 'a'), (0.5, 'o'), (1, 'u')], rng, size=2.5, breath=0.15, a=0.2, d=2.0, jitter=0.05)
    c = creak(4.0, rng, 50, 25) * np.linspace(1, 0.3, int(4 * SR)) * 0.4
    k = crackles(4.0, 140, rng, 1000, 0.006) * 0.8
    fall = thump(55, 25, 2.0, 1.0) * 1.3
    shatter = sum(chime(f, 3.5, rng, 2.5) * 0.22 for f in (523, 659, 784, 1047))
    fade_hum = osc(lerp_curve([(0, 262), (3, 258)], int(3 * SR))) * env_ad(int(3 * SR), 0.2, 2.5, 3) * 0.1
    return at(g, 0, n) * 0.9 + at(c, 0.3, n) + at(k, 0.5, n) + at(rumble(5.0, rng, 80), 1.0, n) * 0.5 \
        + at(fall, 3.4, n) + at(shatter, 3.6, n) + at(fade_hum, 3.8, n)

# ------------------------------------------------------------------ donjon

@sound("dungeon", "mechanism_insert", 2)
def mechanism_insert(rng):
    d = 1.2; n = int(d * SR)
    clunk = thump(rng.uniform(220, 260), 140, 0.25, 0.06)
    stone = noise(0.2, lambda t, f: bp(f, 900, 2) * np.exp(-t * 30), rng) * 0.5
    click = noise(0.03, lambda t, f: bp(f, 2500, 3), rng) * 0.25
    return at(clunk, 0, n) + at(stone, 0, n) + at(click, 0.18, n) + at(chime(rng.choice([587, 659]), 1.0, rng, 0.8), 0.2, n) * 0.35

@sound("dungeon", "mechanism_repaired")
def mechanism_repaired(rng):
    d = 3.0; n = int(d * SR); out = np.zeros(n)
    for i in range(8):
        tick = noise(0.04, lambda t, f: bp(f, 1300 + 80 * i, 3) * np.exp(-t * 60), rng) * 0.3
        out += at(tick, 0.08 * i + 0.05, n)
    out += at(thump(120, 70, 0.4, 0.15), 0.75, n) * 0.6
    for j, f in enumerate((392, 494, 587, 784)):
        out += at(chime(f, 2.0, rng, 1.5), 0.85 + 0.12 * j, n) * 0.3
    return out

@sound("dungeon", "mechanism_charge", loop=True)
def mechanism_charge(rng):
    d = 2.0; n = int(d * SR); t = T(d)
    beat = np.zeros(n)
    for s0, g in ((0.0, 1.0), (0.28, 0.6)):
        k = thump(75, 50, 0.5, 0.2) * g
        idx = (int(s0 * SR) + np.arange(len(k))) % n
        np.add.at(beat, idx, k)
    hum = (np.sin(2 * np.pi * 98 * t) + 0.4 * np.sin(2 * np.pi * 196 * t) + 0.15 * np.sin(2 * np.pi * 294 * t)) \
        * (0.55 + 0.45 * np.cos(2 * np.pi * t / d) ** 2)
    shim = noise(d, lambda tt, f: bp(f, 1600, 2), rng, loop=True) * 0.05
    return beat + 0.22 * hum + shim

@sound("dungeon", "great_door_open")
def great_door_open(rng):
    d = 7.0; n = int(d * SR)
    grind = noise(5.0, lambda t, f: (bp(f, 180, 1.5) + 0.4 * bp(f, 450, 2)) * lp(f, 1200, 2)
                  * np.clip(t / 0.8, 0, 1) * np.clip((5 - t) / 0.8, 0, 1), rng)
    wob = 0.75 + 0.25 * np.sin(2 * np.pi * 3.1 * T(5.0)) * np.sin(2 * np.pi * 0.7 * T(5.0))
    air = noise(2.0, lambda t, f: bp(f, 600, 1) * np.sin(np.pi * np.clip(t / 2, 0, 1)), rng) * 0.25
    return at(thump(60, 35, 1.0, 0.4), 0, n) + at(grind * wob, 0.2, n) * 0.7 + at(rumble(5.5, rng, 60), 0.2, n) * 0.4 \
        + at(thump(55, 28, 1.5, 0.7), 5.1, n) * 1.2 + at(air, 0.5, n) \
        + at(sum(chime(f, 2.5, rng, 2.0) * 0.18 for f in (262, 392)), 5.2, n)

def finish(x, loop):
    x = vc.lowpass(x, 4000)
    if not loop:
        x = ms.trim_tail(x); x = ms.fade(x, 0.002, 0.05)
    g = min(0.13 / (np.sqrt(np.mean(x ** 2)) + 1e-9), 0.6 / (np.abs(x).max() + 1e-9))
    x = x * g
    return x

if __name__ == "__main__":
    out = sys.argv[1]; ogg = "--ogg" in sys.argv
    import wave
    for key, s in SOUNDS.items():
        for v in range(s["variants"]):
            rng = np.random.default_rng(sum(map(ord, key)) * 101 + v * 7919)
            x = finish(s["fn"](rng), s["loop"])
            name = f"{s['name']}{v + 1}" if s["variants"] > 1 else s["name"]
            p = os.path.join(out, s["part"], name + (".ogg" if ogg else ".wav"))
            os.makedirs(os.path.dirname(p), exist_ok=True)
            if ogg: ms.write_ogg(p, x)
            else:
                with wave.open(p, "wb") as w:
                    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
                    w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
            print(p, f"{len(x)/SR:.2f}s peak {np.abs(x).max():.2f}")
