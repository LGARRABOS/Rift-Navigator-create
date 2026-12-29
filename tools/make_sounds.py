"""Sons de The Rift, faits par synthese (numpy), encodes en Ogg Vorbis par ffmpeg.

Usage : python tools/make_sounds.py [dossier de sortie] [--only nom,nom]
Sortie par defaut : src/main/resources/assets/therift/sounds/<partie>/<son>[_<n>].ogg
Chaque son est une fonction qui rend un tableau numpy (mono) ou (2, n) (stereo), a 44,1 kHz.
Les sons en boucle sont periodiques : frequences multiples de 1/duree, bruit circulaire,
reverberation circulaire, pour que la boucle ne claque pas.
Modifier ce script puis le relancer, ne pas retoucher les .ogg.
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

SR = 44100
TAU = 2 * np.pi
SOUNDS = {}


def sound(part, name, variants=1, loop=False, stereo=False, sub=None):
    """sub = (sous-titre francais, anglais). Evenement : therift:<partie>.<nom>."""
    def deco(fn):
        SOUNDS[f"{part}/{name}"] = dict(fn=fn, part=part, name=name, variants=variants, loop=loop, stereo=stereo, sub=sub)
        return fn
    return deco


# ---------------------------------------------------------------- outils

def T(dur):
    return np.arange(int(dur * SR)) / SR


def osc(freq, dur=None, phase=0.0):
    """Sinus de frequence constante ou variable (tableau)."""
    if np.isscalar(freq):
        return np.sin(TAU * freq * T(dur) + phase)
    return np.sin(np.cumsum(TAU * np.asarray(freq) / SR) + phase)


def lerp_curve(points, n, shape=1.0):
    """Courbe par points (temps en s, valeur), interpolee sur n echantillons."""
    t = np.arange(n) / SR
    xs, ys = zip(*points)
    u = np.interp(t, xs, ys)
    return u if shape == 1.0 else np.sign(u) * np.abs(u) ** shape


def env_ad(n, attack, decay, curve=4.0):
    t = np.arange(n) / SR
    a = np.clip(t / max(attack, 1e-4), 0, 1)
    d = np.exp(-np.maximum(t - attack, 0) * curve / max(decay, 1e-4))
    return a * d


def fade(x, fin=0.005, fout=0.02):
    n = x.shape[-1]
    e = np.ones(n)
    a, b = int(fin * SR), int(fout * SR)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if b:
        e[-b:] = np.minimum(e[-b:], np.linspace(1, 0, b))
    return x * e


def lp(f, fc, order=2):
    return 1 / np.sqrt(1 + (f / fc) ** (2 * order))


def hp(f, fc, order=2):
    f = np.maximum(f, 1e-3)
    return 1 / np.sqrt(1 + (fc / f) ** (2 * order))


def bp(f, fc, q):
    f = np.maximum(f, 1e-3)
    fc = np.maximum(fc, 1e-3)
    return 1 / np.sqrt(1 + (q * (f / fc - fc / f)) ** 2)


def noise(dur, gain, rng, loop=False, win=2048, hop=256):
    """Bruit dont le spectre suit gain(t, f) (tableaux : t (trames, 1), f (1, bandes))."""
    n = int(dur * SR)
    frames = (-(-n // hop)) if loop else n // hop + win // hop + 1
    f = np.fft.rfftfreq(win, 1 / SR)[None, :]
    tc = (np.arange(frames) * hop + (0 if loop else -win // 2 + hop))[:, None] / SR
    if loop:
        tc = tc % dur
    mag = np.broadcast_to(gain(np.clip(tc, 0, dur), f), (frames, f.shape[1]))
    spec = mag * np.exp(1j * rng.uniform(0, TAU, mag.shape))
    blocks = np.fft.irfft(spec, n=win, axis=1) * np.hanning(win)[None, :]
    out = np.zeros(frames * hop + win * 2)
    for i in range(frames):
        out[i * hop:i * hop + win] += blocks[i]
    if loop:
        res = out[:n].copy()
        k = n
        while k < len(out):
            seg = out[k:k + n]
            res[:len(seg)] += seg
            k += n
        out = res
    else:
        out = out[win // 2 - hop:win // 2 - hop + n]
    return out / (np.std(out) + 1e-9)


def reverb(x, decay=1.2, mix=0.3, rng=None, loop=False, tone=4000):
    """Reverberation par convolution avec un bruit qui s'eteint."""
    rng = rng or np.random.default_rng(7)
    n = int(decay * SR)
    ir = rng.standard_normal(n) * np.exp(-np.arange(n) / SR * 6.9 / decay)
    ir = np.real(np.fft.ifft(np.fft.fft(ir) * lp(np.abs(np.fft.fftfreq(n, 1 / SR)), tone, 1)))
    ir /= np.sqrt(np.sum(ir ** 2))
    if loop:
        L = x.shape[-1]
        irL = np.zeros(L)
        irL[:min(n, L)] = ir[:L]
        wet = np.real(np.fft.ifft(np.fft.fft(x) * np.fft.fft(irL)))
        return x * (1 - mix) + wet * mix
    L = x.shape[-1] + n
    m = 1 << int(np.ceil(np.log2(L)))
    wet = np.real(np.fft.ifft(np.fft.fft(x, m) * np.fft.fft(ir, m)))[:L]
    dry = np.concatenate([x, np.zeros(n)])
    return dry * (1 - mix) + wet * mix


def trim_tail(x, thresh=1e-3):
    a = np.abs(x)
    idx = np.nonzero(a > thresh * a.max())[0]
    return x[: idx[-1] + int(0.02 * SR)] if len(idx) else x


def pad(x, n):
    return np.concatenate([x, np.zeros(max(0, n - len(x)))])[:n]


def at(x, start, total):
    """Place x a partir de start secondes dans un tableau de total echantillons."""
    out = np.zeros(total)
    s = int(start * SR)
    e = min(total, s + len(x))
    out[s:e] = x[: e - s]
    return out


def periodic_f(f, dur):
    """Frequence arrondie pour etre periodique sur dur secondes."""
    return round(f * dur) / dur


def grains(dur, count, make, rng, loop=False):
    n = int(dur * SR)
    out = np.zeros(n)
    for _ in range(count):
        g = make(rng)
        s = rng.integers(0, n)
        if loop:
            idx = (s + np.arange(len(g))) % n
            np.add.at(out, idx, g)
        else:
            e = min(n, s + len(g))
            out[s:e] += g[: e - s]
    return out


def thump(freq0=90, freq1=35, dur=0.6, decay=0.35):
    n = int(dur * SR)
    f = lerp_curve([(0, freq0), (dur * 0.5, freq1), (dur, freq1)], n)
    return osc(f) * env_ad(n, 0.004, decay, 5)


def bell(f0, dur, ratios=(1, 2.0, 2.76, 3.0, 4.07, 5.4), amps=(1, .5, .45, .25, .2, .12), decay=2.0, rng=None):
    n = int(dur * SR)
    out = np.zeros(n)
    for i, (r, a) in enumerate(zip(ratios, amps)):
        out += a * osc(f0 * r * (1 + 0.0015 * i), dur, phase=i) * env_ad(n, 0.002, decay / (1 + 0.6 * i), 5)
    return out


def tanh_sat(x, drive=2.0):
    return np.tanh(x * drive) / np.tanh(drive)


# ------------------------------------------------------------ navigation

@sound("navigation", "generator_charge_start", variants=2, sub=('Le générateur de faille démarre', 'Rift generator starts'))
def generator_charge_start(rng):
    dur = 1.6
    n = int(dur * SR)
    click = noise(0.03, lambda t, f: bp(f, 3500, 1.5), rng) * env_ad(int(0.03 * SR), 0.0005, 0.02, 6)
    clunk = thump(140, 60, 0.4, 0.15)
    f = lerp_curve([(0, 180), (1.4, 640 * rng.uniform(0.97, 1.03)), (dur, 660)], n)
    whine = (osc(f) + 0.35 * osc(2 * f) + 0.15 * osc(3.01 * f)) * lerp_curve([(0, 0), (0.15, 0), (0.5, 0.5), (1.3, 0.6), (dur, 0)], n)
    buzz = np.sign(osc(lerp_curve([(0, 60), (dur, 120)], n))) * 0.08 * lerp_curve([(0, 0), (0.2, 1), (dur, 0)], n)
    hiss = noise(dur, lambda t, f: bp(f, 800 + 3000 * t / dur, 2), rng) * 0.08 * lerp_curve([(0, 0), (0.3, 1), (dur, 0)], n)
    x = at(click * 0.9, 0, n) + at(clunk * 0.9, 0.01, n) + 0.45 * whine + buzz + hiss
    return reverb(x, 0.8, 0.2, rng)


@sound("navigation", "generator_charge_loop", loop=True, sub=('Le générateur de faille bourdonne', 'Rift generator hums'))
def generator_charge_loop(rng):
    dur = 4.0
    n = int(dur * SR)
    t = T(dur)
    base = periodic_f(55, dur)
    x = np.zeros(n)
    for k, a in [(1, 1), (2, .6), (3, .35), (4, .25), (6, .12), (8, .08)]:
        x += a * osc(base * k + periodic_f(0.5, dur) * (k % 2), dur, phase=k)
    x *= 0.6 + 0.4 * (0.5 + 0.5 * np.sin(TAU * t / dur * 4))
    buzz = tanh_sat(osc(periodic_f(110, dur), dur) * 0.8 + 0.3 * osc(periodic_f(220.0, dur), dur), 3) * 0.25
    hum = noise(dur, lambda tt, f: bp(f, 520, 4) + 0.4 * bp(f, 1400, 6), rng, loop=True) * 0.18
    crackle = grains(dur, 24, lambda r: noise(0.01, lambda tt, f: hp(f, 3000), r) * env_ad(441, 0.0003, 0.006, 6) * r.uniform(0.1, 0.35), rng, loop=True)
    x = 0.5 * x + buzz + hum + crackle
    return reverb(x, 0.6, 0.15, rng, loop=True)


@sound("navigation", "generator_charge_ready", sub=('Générateur de faille chargé', 'Rift generator charged'))
def generator_charge_ready(rng):
    dur = 2.5
    n = int(dur * SR)
    x = np.zeros(n)
    for i, f0 in enumerate([523.25, 659.25, 783.99, 1046.5]):
        x += at(bell(f0, 2.2, decay=2.2) * (0.8 - 0.1 * i), 0.06 * i, n)
    shimmer = noise(dur, lambda t, f: bp(f, 6000, 1.5), rng) * env_ad(n, 0.05, 1.0, 4) * 0.05
    return reverb(x * 0.3 + shimmer, 1.5, 0.3, rng)


@sound("navigation", "jump_countdown", variants=2, sub=('Alarme de saut', 'Jump alarm beeps'))
def jump_countdown(rng):
    dur = 0.22
    n = int(dur * SR)
    f0 = 980 * rng.uniform(0.99, 1.01)
    x = osc(f0, dur) + 0.3 * osc(f0 * 2, dur) + 0.15 * osc(f0 * 3, dur)
    x = tanh_sat(x, 1.5) * env_ad(n, 0.004, 0.25, 2) * (np.arange(n) < int(0.17 * SR))
    return reverb(fade(x, 0.002, 0.01), 0.4, 0.15, rng)


@sound("navigation", "rift_warning", variants=2, sub=('La faille avertit', 'Rift warning beeps'))
def rift_warning(rng):
    dur = 0.3
    n = int(dur * SR)
    x = np.zeros(n)
    for i in range(2):
        f0 = 1560 * rng.uniform(0.99, 1.01)
        b = (osc(f0, 0.07) + 0.2 * osc(f0 * 3, 0.07)) * env_ad(int(0.07 * SR), 0.002, 0.08, 2)
        x += at(fade(b, 0.002, 0.01), 0.11 * i, n)
    return reverb(x, 0.3, 0.12, rng)


@sound("navigation", "rift_open", variants=2, sub=('Une faille se déchire', 'Rift tears open'))
def rift_open(rng):
    dur = 4.0
    n = int(dur * SR)
    boom_f = lerp_curve([(0, 70), (1.5, 32), (dur, 28)], n)
    boom = osc(boom_f) * env_ad(n, 0.02, 2.2, 4) * 1.1
    rumble = noise(dur, lambda t, f: lp(f, 140, 3), rng) * env_ad(n, 0.05, 3.0, 3) * 0.6
    # dechirure : bruit hache, bande qui monte
    tear = noise(dur, lambda t, f: bp(f, 400 + 2600 * np.minimum(t / 0.8, 1), 1.2) * np.exp(-np.maximum(t - 0.6, 0) * 2.5), rng)
    chop = np.repeat(rng.uniform(0.2, 1, n // 300 + 1) ** 3, 300)[:n]
    tear *= chop * lerp_curve([(0, 0), (0.05, 1), (0.8, 0.8), (2.0, 0)], n) * 0.45
    crack = noise(0.05, lambda t, f: hp(f, 1200), rng) * env_ad(int(0.05 * SR), 0.0005, 0.04, 6) * 1.4
    drone = (osc(110.0, dur) + osc(110.9, dur) + 0.5 * osc(164.8, dur)) * lerp_curve([(0, 0), (0.6, 0.12), (dur, 0)], n)
    x = boom + rumble + tear + at(crack, 0.02, n) + drone
    return reverb(tanh_sat(x * 0.7, 1.5), 2.5, 0.35, rng, tone=2500)


@sound("navigation", "rift_ambient", loop=True, sub=('La faille gronde', 'Rift rumbles'))
def rift_ambient(rng):
    dur = 6.0
    n = int(dur * SR)
    t = T(dur)
    lfo = 0.5 + 0.5 * np.sin(TAU * t / dur * 2)
    rumble = noise(dur, lambda tt, f: lp(f, 120, 3), rng, loop=True) * (0.5 + 0.3 * lfo)
    tones = np.zeros(n)
    for f0, a in [(98, .5), (98.5, .5), (147, .3), (196.3, .15)]:
        tones += a * osc(periodic_f(f0, dur), dur, phase=f0)
    tones *= 0.25 * (0.6 + 0.4 * np.sin(TAU * t / dur * 3 + 1))

    def creak(r):
        d = r.uniform(0.25, 0.6)
        m = int(d * SR)
        fc = r.uniform(300, 900)
        g = noise(d, lambda tt, f: bp(f, fc * (1 + 0.5 * tt / d), 8), r)
        am = np.repeat(r.uniform(0.3, 1, m // 120 + 1), 120)[:m]
        return g * am * env_ad(m, d * 0.4, d * 0.6, 3) * r.uniform(0.08, 0.2)
    x = rumble * 0.5 + tones + grains(dur, 7, creak, rng, loop=True)
    return reverb(x, 1.8, 0.35, rng, loop=True, tone=2500)


@sound("navigation", "rift_close", variants=2, sub=('La faille se referme', 'Rift closes'))
def rift_close(rng):
    dur = 2.4
    n = int(dur * SR)
    suck = noise(dur, lambda t, f: bp(f, 300 + 2500 * (t / 1.4) ** 2, 1.5), rng)
    suck *= lerp_curve([(0, 0), (1.3, 0.6), (1.42, 0.0), (dur, 0)], n, 1.5)
    tone = osc(lerp_curve([(0, 400), (1.4, 90), (dur, 90)], n)) * lerp_curve([(0, 0), (1.0, 0.15), (1.4, 0)], n)
    x = suck + tone + at(thump(110, 40, 0.8, 0.4) * 1.2, 1.4, n)
    return reverb(x, 1.6, 0.3, rng, tone=3000)


@sound("navigation", "jump_depart", variants=2, sub=('Le vaisseau est aspiré', 'Ship is pulled through'))
def jump_depart(rng):
    dur = 2.8
    n = int(dur * SR)
    w = noise(dur, lambda t, f: bp(f, 3500 * np.exp(-t * 1.6) + 120, 1.6), rng)
    w *= lerp_curve([(0, 0), (0.4, 1), (1.8, 0.5), (dur, 0)], n) * 0.6
    drop = osc(lerp_curve([(0, 420), (2.0, 55), (dur, 50)], n)) * lerp_curve([(0, 0), (0.1, 0.4), (2.2, 0.1), (dur, 0)], n)
    sub = osc(lerp_curve([(0, 60), (dur, 30)], n)) * env_ad(n, 0.3, 2.0, 3) * 0.5
    return reverb(w + drop * 0.6 + sub, 1.8, 0.3, rng)


@sound("navigation", "jump_arrive", variants=2, sub=('Un vaisseau surgit', 'Ship emerges'))
def jump_arrive(rng):
    dur = 3.2
    n = int(dur * SR)
    burst = noise(dur, lambda t, f: bp(f, 250 + 1800 * np.minimum(t / 0.5, 1) * np.exp(-t), 1.2), rng)
    burst *= env_ad(n, 0.03, 1.8, 4) * 0.7
    x = at(thump(80, 30, 1.2, 0.7) * 1.2, 0, n) + burst
    x += noise(dur, lambda t, f: lp(f, 100, 3), rng) * env_ad(n, 0.1, 2.8, 3) * 0.4
    return reverb(tanh_sat(x, 1.3), 2.2, 0.35, rng, tone=2500)


@sound("navigation", "arrival_siren", sub=("Sirène d'arrivée", 'Arrival siren wails'))
def arrival_siren(rng):
    dur = 2.6
    n = int(dur * SR)
    t = T(dur)
    f = lerp_curve([(0, 280), (1.1, 560), (1.6, 560), (dur, 300)], n) * (1 + 0.012 * np.sin(TAU * 5.5 * t))
    x = osc(f) + 0.5 * osc(2 * f) + 0.3 * osc(3 * f) + 0.15 * osc(4 * f)
    x = tanh_sat(x, 1.2) * lerp_curve([(0, 0), (0.3, 1), (2.1, 1), (dur, 0)], n)
    x = np.real(np.fft.irfft(np.fft.rfft(x) * lp(np.fft.rfftfreq(n, 1 / SR), 1800, 2), n))
    return reverb(x, 2.5, 0.45, rng, tone=2000)


@sound("navigation", "arrival_bell", sub=("Cloche d'arrivée", 'Arrival bell rings'))
def arrival_bell(rng):
    dur = 4.0
    n = int(dur * SR)
    x = bell(392, dur, decay=3.5) + 0.6 * at(bell(392, dur - 0.9, decay=3.0), 0.9, n)
    return reverb(x * 0.5, 2.5, 0.4, rng, tone=3500)


@sound("navigation", "rift_tear", variants=3, sub=('Déchiré par la faille', 'Torn by the rift'))
def rift_tear(rng):
    dur = 1.2
    n = int(dur * SR)
    r = noise(dur, lambda t, f: bp(f, 2200 * np.exp(-t * 2) + 300, 0.9), rng)
    chop = np.repeat(rng.uniform(0, 1, n // 150 + 1) ** 2, 150)[:n]
    r *= chop * env_ad(n, 0.003, 0.5, 4) * 0.9
    x = r + pad(thump(120, 45, 0.6, 0.25), n) * 0.8
    x += osc(lerp_curve([(0, 700 * rng.uniform(0.9, 1.1)), (0.6, 150), (dur, 150)], n)) * env_ad(n, 0.01, 0.4, 4) * 0.25
    return reverb(tanh_sat(x, 2), 1.2, 0.25, rng)


@sound("navigation", "rift_transit", variants=2, sub=('Passage par la faille', 'Rift crossing'))
def rift_transit(rng):
    dur = 0.9
    n = int(dur * SR)
    w = noise(dur, lambda t, f: bp(f, 400 + 3000 * np.sin(np.pi * t / dur), 1.8), rng)
    w *= np.sin(np.pi * np.arange(n) / n) ** 2 * 0.7
    tone = osc(lerp_curve([(0, 300), (dur, 900)], n)) * np.sin(np.pi * np.arange(n) / n) * 0.15
    return reverb(w + tone, 0.8, 0.25, rng)


@sound("navigation", "passage_vortex", loop=True, stereo=True, sub=('Le vortex hurle', 'Vortex roars'))
def passage_vortex(rng):
    dur = 8.0
    n = int(dur * SR)
    chans = []
    for side in range(2):
        r = np.random.default_rng(rng.integers(1 << 30) + side)
        wind = noise(dur, lambda t, f: (bp(f, 500 + 250 * np.sin(TAU * t / dur * 2 + side), 1.2)
                                        + 0.6 * bp(f, 1600 + 600 * np.sin(TAU * t / dur * 3 + 2 * side), 3)
                                        + 0.8 * lp(f, 90, 3)), r, loop=True)
        wind *= 0.6 + 0.4 * np.sin(TAU * T(dur) / dur * 4 + side * 1.5)
        chans.append(wind * 0.5)
    roar = noise(dur, lambda t, f: lp(f, 60, 4), rng, loop=True) * 0.5

    def thunder(r):
        d = r.uniform(1.0, 1.8)
        m = int(d * SR)
        g = noise(d, lambda t, f: lp(f, 300 + 900 * np.exp(-t * 4), 2), r)
        crack = np.repeat(r.uniform(0, 1, m // 400 + 1) ** 4, 400)[:m]
        return g * (0.4 + crack) * env_ad(m, 0.01, d, 4) * r.uniform(0.3, 0.6)
    th = grains(dur, 3, thunder, rng, loop=True)
    x = np.stack([chans[0] + roar + th * 0.8, chans[1] + roar + th])
    return np.stack([reverb(c, 1.5, 0.3, rng, loop=True, tone=2500) for c in x])


@sound("navigation", "emitter_beam", loop=True, sub=("L'émetteur siffle", 'Emitter beam whistles'))
def emitter_beam(rng):
    dur = 3.0
    t = T(dur)
    x = np.zeros_like(t)
    for f0, a in [(1200, 1), (1803, .5), (2410, .3), (1205, .7)]:
        x += a * osc(periodic_f(f0, dur), dur, phase=f0)
    x *= 0.6 + 0.4 * np.sin(TAU * periodic_f(6, dur) * t)
    shimmer = noise(dur, lambda tt, f: bp(f, 7000, 2), rng, loop=True) * 0.2
    hum = osc(periodic_f(100, dur), dur) * 0.25
    return reverb(x * 0.2 + shimmer * 0.3 + hum, 0.8, 0.25, rng, loop=True)


@sound("navigation", "console_learn", variants=2, sub=('La console apprend une ancre', 'Console learns an anchor'))
def console_learn(rng):
    dur = 1.8
    n = int(dur * SR)
    notes = [659.25, 830.61, 987.77] if rng.uniform() < 0.5 else [587.33, 739.99, 880.0]
    x = np.zeros(n)
    for i, f0 in enumerate(notes):
        x += at(bell(f0 * 2, 1.5, decay=1.2) * 0.6, 0.09 * i, n)
    return reverb(x * 0.4, 1.2, 0.3, rng)


@sound("navigation", "anchor_engrave", variants=2, sub=("Clé d'ancre gravée", 'Anchor key engraved'))
def anchor_engrave(rng):
    dur = 1.1
    n = int(dur * SR)
    scrape = noise(dur, lambda t, f: bp(f, 2400, 5) + bp(f, 3900, 7) + 0.5 * bp(f, 1300, 3), rng)
    scrape *= np.repeat(rng.uniform(0.3, 1, n // 400 + 1), 400)[:n] * lerp_curve([(0, 0), (0.05, 1), (0.6, 0.8), (0.7, 0), (dur, 0)], n) * 0.4
    ting = at(bell(1760, 0.5, decay=0.5) * 0.4, 0.72, n)
    return reverb(scrape + ting, 0.7, 0.2, rng)


@sound("navigation", "anchor_scan", sub=("Scan de l'ancre", 'Anchor scan pings'))
def anchor_scan(rng):
    dur = 2.0
    n = int(dur * SR)
    f = lerp_curve([(0, 1150), (0.6, 980), (dur, 980)], n)
    ping = (osc(f) + 0.2 * osc(2 * f)) * env_ad(n, 0.003, 1.2, 4)
    x = ping + 0.35 * at(ping, 0.35, n) + 0.15 * at(ping, 0.7, n)
    return reverb(x * 0.5, 1.5, 0.35, rng)


@sound("navigation", "connector_extend", sub=('Le connecteur se déploie', 'Connector extends'))
def connector_extend(rng):
    dur = 0.9
    n = int(dur * SR)
    hiss = noise(dur, lambda t, f: hp(f, 2500) * lp(f, 9000), rng) * lerp_curve([(0, 0), (0.05, 0.3), (0.6, 0.2), (0.75, 0), (dur, 0)], n)
    motor = osc(lerp_curve([(0, 260), (0.7, 420), (dur, 420)], n))
    motor = tanh_sat(motor + 0.4 * osc(lerp_curve([(0, 520), (0.7, 840), (dur, 840)], n)), 2) * lerp_curve([(0, 0), (0.05, 0.2), (0.65, 0.2), (0.72, 0), (dur, 0)], n)
    return reverb(hiss + motor, 0.5, 0.2, rng)


@sound("navigation", "connector_dock", variants=2, sub=('Connecteur amarré', 'Connector docks'))
def connector_dock(rng):
    dur = 0.8
    n = int(dur * SR)
    clank = bell(310 * rng.uniform(0.95, 1.05), dur, ratios=(1, 1.47, 2.09, 2.56, 3.9), amps=(1, .7, .5, .4, .2), decay=0.4)
    click = noise(0.02, lambda t, f: bp(f, 4000, 1), rng) * env_ad(int(0.02 * SR), 0.0003, 0.01, 6)
    x = clank * 0.4 + pad(thump(150, 70, 0.3, 0.1), n) * 0.7 + at(click, 0.0, n) * 0.6 + at(click * 0.5, 0.12, n)
    return reverb(x, 0.6, 0.2, rng)


@sound("navigation", "charger_work", loop=True, sub=('Le chargeur grésille', 'Cell charger crackles'))
def charger_work(rng):
    dur = 2.0
    hum = tanh_sat(osc(periodic_f(100, dur), dur) + 0.5 * osc(periodic_f(200, dur), dur), 2) * 0.15
    zap = grains(dur, 30, lambda r: noise(0.015, lambda t, f: bp(f, r.uniform(2000, 6000), 1), r) * env_ad(661, 0.0003, 0.01, 6) * r.uniform(0.1, 0.5), rng, loop=True)
    fizz = noise(dur, lambda t, f: bp(f, 5000, 1), rng, loop=True) * 0.04
    return reverb(hum + zap + fizz, 0.4, 0.15, rng, loop=True)


@sound("navigation", "flywheel_spin", loop=True, sub=('Le volant ronronne', 'Flywheel whirs'))
def flywheel_spin(rng):
    dur = 2.0
    t = T(dur)
    rot = periodic_f(4, dur)
    x = (osc(periodic_f(45, dur), dur) + 0.5 * osc(periodic_f(90, dur), dur) + 0.2 * osc(periodic_f(135, dur), dur))
    x *= 0.75 + 0.25 * np.sin(TAU * rot * t)
    whirr = noise(dur, lambda tt, f: bp(f, 350, 2), rng, loop=True) * (0.6 + 0.4 * np.sin(TAU * rot * 2 * t)) * 0.15
    return reverb(x * 0.4 + whirr, 0.5, 0.15, rng, loop=True)


# ------------------------------------------------------------ dimension

@sound("dimension", "waking_stone", sub=("Une pierre s'éveille", 'A stone wakes'))
def waking_stone(rng):
    """Pierre de reapparition : les petales de pierre s'ecartent, puis un accord chaud monte avec le cristal."""
    dur = 3.4
    n = int(dur * SR)
    grind = noise(1.2, lambda t, f: bp(f, 260, 1.2) + 0.4 * bp(f, 900, 2), rng) * lerp_curve(
        [(0, 0), (0.08, 0.7), (0.5, 0.45), (0.9, 0.6), (1.2, 0)], int(1.2 * SR))
    x = at(grind * 0.5, 0.05, n) + at(thump(95, 42, 0.5, 0.25) * 0.8, 0, n) + at(thump(80, 38, 0.5, 0.2) * 0.45, 0.95, n)
    for i, f0 in enumerate([220.0, 329.63, 440.0, 554.37, 659.25]):
        x += at(bell(f0, 2.4, ratios=(1, 2, 3), amps=(1, .3, .08), decay=2.2) * (0.3 - 0.035 * i), 0.35 + 0.14 * i, n)
    return reverb(x, 1.6, 0.3, rng)


@sound("dimension", "waking_cocoon", sub=("Un cocon de pierre se referme", "A stone cocoon closes"))
def waking_cocoon(rng):
    """Voyage par la carte : huit petales sortent du sol, montent, puis claquent au-dessus de la tete a 1,7 s."""
    dur = 3.2
    n = int(dur * SR)
    grind = noise(1.8, lambda t, f: bp(f, 180 + 160 * t, 1.1) + 0.35 * bp(f, 800, 2), rng) * lerp_curve(
        [(0, 0), (0.15, 0.5), (0.7, 0.6), (1.0, 0.35), (1.55, 0.8), (1.8, 0)], int(1.8 * SR))
    x = at(grind * 0.5, 0, n)
    for i in range(8):
        x += at(thump(90 + 6 * i, 45, 0.25, 0.1) * 0.22, 0.12 + 0.065 * i, n)
    x += at(thump(120, 36, 0.7, 0.3), 1.62, n) + at(thump(210, 90, 0.2, 0.05) * 0.6, 1.72, n)
    for i, f0 in enumerate([220.0, 277.18, 329.63, 440.0, 554.37, 659.25]):
        x += at(bell(f0, 1.8, ratios=(1, 2, 3), amps=(1, .3, .08), decay=1.5) * 0.14, 0.25 + 0.21 * i, n)
    return reverb(x, 1.4, 0.3, rng)


@sound("dimension", "waking_cocoon_open", sub=("Un cocon de pierre s'ouvre", "A stone cocoon opens"))
def waking_cocoon_open(rng):
    """Arrivee : la pierre craque, le cocon eclot sur un accord plein, puis rentre dans le sol."""
    dur = 3.4
    n = int(dur * SR)
    snap = noise(0.12, lambda t, f: bp(f, 1400, 0.8), rng) * env_ad(int(0.12 * SR), 0.001, 0.06, 5)
    slide = noise(0.9, lambda t, f: bp(f, 320 - 180 * t, 1.1), rng) * lerp_curve([(0, 0), (0.2, 0.5), (0.7, 0.4), (0.9, 0)], int(0.9 * SR))
    x = at(snap * 0.8, 0, n) + at(thump(130, 40, 0.6, 0.25) * 0.8, 0.02, n) + at(slide * 0.35, 1.15, n)
    for i, f0 in enumerate([220.0, 329.63, 440.0, 554.37, 659.25, 880.0]):
        x += at(bell(f0, 2.6, ratios=(1, 2, 3), amps=(1, .3, .08), decay=2.4) * (0.28 - 0.03 * i), 0.05 + 0.035 * i, n)
    return reverb(x, 1.8, 0.35, rng)


@sound("dimension", "voice", variants=3, sub=('Une voix immense gronde', 'A vast voice rumbles'))
def voice(rng):
    """Voix du boss final, sans paroles : harmoniques graves passees dans des formants qui glissent, par syllabes."""
    dur = 3.2
    n = int(dur * SR)
    t = T(dur)
    count = int(rng.integers(5, 8))
    cuts = np.linspace(0.15, 2.5, count + 1) + rng.uniform(-0.06, 0.06, count + 1)
    knots = np.linspace(0, dur, count + 2)
    f0 = lerp_curve([(k, rng.uniform(42, 58)) for k in knots], n) * (1 + 0.012 * np.sin(TAU * 5.1 * t))
    f0 *= lerp_curve([(0, 1.08), (dur, 0.85)], n)
    formants = [(lerp_curve([(k, rng.uniform(lo, hi)) for k in knots], n), bw, a)
                for lo, hi, bw, a in ((260, 620, 90, 1.0), (750, 1500, 140, 0.45), (2200, 2700, 250, 0.12))]
    x = np.zeros(n)
    phase = TAU * np.cumsum(f0) / SR
    for k in range(1, 55):
        fk = f0 * k
        amp = 0.12 / k + sum(a * np.exp(-((fk - fc) / bw) ** 2) for fc, bw, a in formants) / k ** 0.35
        x += amp * np.sin(phase * k + rng.uniform(0, TAU))
    x *= 0.8 + 0.2 * np.sin(phase / 2)
    env = np.zeros(n)
    for a, b in zip(cuts[:-1], cuts[1:]):
        m = (t >= a) & (t < b)
        env[m] = np.sin(np.pi * (t[m] - a) / (b - a)) ** 0.6 * rng.uniform(0.7, 1.0)
    breath = noise(dur, lambda tt, f: bp(f, 900, 1.2), rng) * env * 0.12
    sub = osc(lerp_curve([(0, 34), (dur, 28)], n)) * lerp_curve([(0, 0), (0.4, 0.35), (2.4, 0.3), (dur, 0)], n)
    x = tanh_sat(x / np.max(np.abs(x)) * env, 2.2) * 0.8 + breath + sub
    return reverb(x, 2.6, 0.45, rng, tone=2200)


@sound("dimension", "voice_letter", variants=4)
def voice_letter(rng):
    """Une lettre dite par le boss : syllabe grave et tres courte (pas de sous-titre, il y en aurait un par lettre)."""
    dur = 0.11
    n = int(dur * SR)
    f0 = lerp_curve([(0, rng.uniform(118, 135)), (dur, rng.uniform(92, 104))], n)
    phase = TAU * np.cumsum(f0) / SR
    f1, f2 = rng.uniform(420, 640), rng.uniform(1000, 1500)
    x = np.zeros(n)
    for k in range(1, 26):
        fk = k * 110
        x += (0.1 / k + np.exp(-((fk - f1) / 130) ** 2) + 0.5 * np.exp(-((fk - f2) / 200) ** 2)) * np.sin(phase * k)
    x = x / np.max(np.abs(x)) + 0.4 * np.sin(phase / 2)
    return reverb(tanh_sat(x, 1.8) * env_ad(n, 0.006, 0.08, 4), 0.35, 0.18, rng, tone=2500)


@sound("dimension", "voice_music", loop=True, stereo=True)
def voice_music(rng):
    """Musique de la scene : nappe grave et triton (re, la bemol), battement de coeur, cloches fausses, souffles."""
    dur = 32.0
    n = int(dur * SR)
    t = T(dur)

    def swell(cycles, phase):
        return 0.55 + 0.45 * np.sin(TAU * cycles * t / dur + phase)

    def channel(r):
        pad_ = np.zeros(n)
        for f, a in ((36.7, .9), (55.0, .35), (73.4, .55), (103.8, .4), (110.0, .18), (146.8, .16), (155.6, .14), (207.7, .08)):
            for cents in (-9, 7):
                fd = periodic_f(f * 2 ** (cents / 1200), dur)
                p = r.uniform(0, TAU)
                tone = sum(np.sin(TAU * fd * h * t + p * h) / h ** 1.4 for h in range(1, 7))
                pad_ += a * tone * swell(int(r.integers(1, 5)), r.uniform(0, TAU))
        wind = noise(dur, lambda tt, f: bp(f, 700 + 350 * np.sin(TAU * 3 * tt / dur), 3), r, loop=True) * swell(4, 1.0)
        return pad_ * 0.16 + wind * 0.1

    left, right = channel(np.random.default_rng(11)), channel(np.random.default_rng(12))
    both = np.zeros(n)
    beat = thump(62, 34, 0.7, 0.3)

    def put(sample, start, gain):
        i = (int(start * SR) + np.arange(len(sample))) % n
        np.add.at(both, i, sample * gain)

    for k in range(16):
        put(beat, k * 2.0, 0.75)
        put(beat, k * 2.0 + 0.34, 0.45)
    # Comptine desaccordee : re, fa, la bemol, sol, re, do diese...
    notes = (293.7, 349.2, 415.3, 392.0, 293.7, 277.2, 415.3, 311.1)
    for k, f in enumerate(notes):
        put(bell(f * 2 ** (rng.uniform(-22, 22) / 1200), 3.5, decay=1.6, rng=rng), 1.0 + k * 4.0, 0.16)
        put(bell(f * 2 ** (-1 / 12) / 2, 3.5, decay=1.8, rng=rng), 2.5 + k * 4.0, 0.07)
    return np.stack([reverb(c + both, 3.0, 0.4, rng, loop=True, tone=2200) for c in (left, right)])


# ----------------------------------------------------------------- musique

# Musique : morceaux libres convertis, pas de synthese. Source : blockbench/music/<fichier>.mp3 (CREDITS.md a cote).
# Evenement therift:dimension.music.<nom>, fichier sounds/music/<nom>.ogg (stereo, lu en flux). Boss : etape 6f.
MUSIC = {
    "abyss": "katabasis_i",  # 'Katabasis I' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au
    "crash_island": "the_spaces_between",  # 'The Spaces Between' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au
    "reefs": "aurora",  # 'Aurora' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au (recifs et iles ordinaires)
    "title": "celestial",  # 'Celestial' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au (ecran titre)
    "forest_boss": "juggernaut",  # 'Juggernaut' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au (Gardien sylvestre)
}


# ---------------------------------------------- coups critiques du Gardien sylvestre (24-26 decembre 2026)
# Pas de @sound : les sons du Gardien vivent dans sounds/creature/sylvan_guardian_<nom><n>.ogg avec des evenements
# dimension.creature.sylvan_guardian.<nom>, ce que write_index ne sait pas nommer. Rendu : passe-bas 5 kHz,
# RMS 0,16 (coeur) / 0,13 (ecorce), crete <= 0,7 ; graines : sum(map(ord, nom)) * 101 + variante * 7919.
def crack(dur, rng, fc, q=1.4, decay=60):
    return noise(dur, lambda t, f: bp(f, fc, q) * lp(f, 4500, 2) * np.exp(-t * decay), rng)

def glass(f0, dur, decay, rng):
    n = int(dur * SR); out = np.zeros(n)
    for i, (r, a) in enumerate(((1, 1), (2.32, .45), (4.25, .09))):
        out += a * osc(f0 * r * (1 + rng.uniform(-.002, .002)), dur, phase=i) * env_ad(n, 0.002, decay / (1 + i), 5)
    return out

def crit_heart(rng):
    """Cristal qui se fend : attaque seche, grave court, resonance aigue qui retombe vite (une quinte au-dessus de hurt_heart)."""
    d = 0.75; n = int(d * SR); f0 = rng.choice([784.0, 830.6, 880.0])
    out = at(crack(0.05, rng, 2600, 1.2, 80), 0, n) * 0.55            # fente nette
    out += at(crack(0.12, rng, 1300, 1.0, 35), 0.004, n) * 0.35        # corps du coup
    out += at(thump(120, 55, 0.25, 0.08), 0, n) * 0.45                  # grave court
    out += at(glass(f0, 0.7, 0.32, rng), 0.006, n) * 0.5               # resonance qui retombe vite
    out += at(glass(f0 * 1.5, 0.5, 0.18, rng), 0.012, n) * 0.22
    for k in range(3):                                                 # petits eclats qui suivent
        out += at(glass(f0 * rng.uniform(1.9, 2.4), 0.15, 0.06, rng), 0.03 + 0.035 * k + rng.uniform(0, .01), n) * 0.08
    return out

def crit_bark(rng):
    """Bois petrifie qui craque, plus sec et plus fort que hurt_bark, avec un petit eclat de cristal."""
    d = 0.42; n = int(d * SR)
    out = at(crack(0.04, rng, 1500, 1.5, 90), 0, n) * 0.6
    out += at(thump(rng.uniform(210, 240), 110, 0.3, 0.06), 0, n)
    out += at(noise(0.2, lambda t, f: (bp(f, 450, 3) + 0.6 * bp(f, 950, 4)) * np.exp(-t * 30), rng), 0, n) * 0.6
    out += at(crackles_short(0.12, rng), 0.01, n) * 0.35
    out += at(glass(rng.uniform(1050, 1180), 0.25, 0.08, rng), 0.008, n) * 0.12
    return out

def crackles_short(dur, rng):
    def g(r):
        m = int(r.uniform(0.002, 0.004) * SR)
        return r.standard_normal(m) * np.exp(-np.arange(m) / m * 5) * r.uniform(0.4, 1)
    x = grains(dur, 10, g, rng)
    X = np.fft.rfft(x); fr = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X * bp(fr, 1400, 1.2) * lp(fr, 3500, 2), n=len(x))


def convert_music(root, out):
    for name, src in MUSIC.items():
        mp3 = os.path.join(root, "blockbench", "music", src + ".mp3")
        path = os.path.join(out, "music", name + ".ogg")
        if not os.path.exists(mp3):
            print(f"musique {name} : {mp3} absent, fichier existant garde")
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", mp3, "-map_metadata", "-1", "-vn",
                        "-ac", "2", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "3", path], check=True)
        print(f"{path}  (musique)")


# ----------------------------------------------------------------- sortie

def normalize(x, peak=0.89):
    return x * (peak / (np.max(np.abs(x)) + 1e-9))


def write_ogg(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    x = np.atleast_2d(x)
    pcm = (np.clip(x.T, -1, 1) * 32767).astype("<i2")
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wav = tmp.name
    with wave.open(wav, "wb") as w:
        w.setnchannels(x.shape[0])
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "5", path], check=True)
    os.remove(wav)


def write_json(path, obj):
    import json
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def write_index(assets):
    """sounds.json et sous-titres (fusionnes dans les fichiers de langue)."""
    import json
    events = {}
    for s in SOUNDS.values():
        key = f"{s['part']}.{s['name']}"
        files = [f"therift:{s['part']}/{s['name']}" + (f"_{v + 1}" if s["variants"] > 1 else "")
                 for v in range(s["variants"])]
        entry = {"sounds": [{"name": f, "stream": True} if s["stereo"] else f for f in files]}
        if s["sub"]:
            entry["subtitle"] = f"subtitles.therift.{key}"
        events[key] = entry
    for name in MUSIC:
        events[f"dimension.music.{name}"] = {"sounds": [{"name": f"therift:music/{name}", "stream": True}]}
    # les autres scripts (cris, donjons) ecrivent aussi dans ce fichier : on garde leurs entrees
    index = os.path.join(assets, "sounds.json")
    if os.path.exists(index):
        with open(index, encoding="utf-8") as fh:
            events = {**json.load(fh), **events}
    write_json(index, events)
    for file, idx in (("fr_fr", 0), ("en_us", 1)):
        path = os.path.join(assets, "lang", file + ".json")
        with open(path, encoding="utf-8") as fh:
            obj = json.load(fh)
        for s in SOUNDS.values():
            if s["sub"]:
                obj[f"subtitles.therift.{s['part']}.{s['name']}"] = s["sub"][idx]
        write_json(path, obj)


def main():
    args = sys.argv[1:]
    only = None
    if "--only" in args:
        i = args.index("--only")
        only = set(args[i + 1].split(","))
        del args[i:i + 2]
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    assets = os.path.join(root, "src/main/resources/assets/therift")
    out = args[0] if args else os.path.join(assets, "sounds")
    if not args:
        write_index(assets)
    if not only:
        convert_music(root, out)
    for key, s in SOUNDS.items():
        if only and s["name"] not in only:
            continue
        for v in range(s["variants"]):
            rng = np.random.default_rng(sum(map(ord, key)) * 101 + v * 7919)
            x = s["fn"](rng)
            if not s["loop"]:
                x = trim_tail(x) if x.ndim == 1 else x
                x = fade(x, 0.002, 0.03)
            x = normalize(x)
            suffix = f"_{v + 1}" if s["variants"] > 1 else ""
            path = os.path.join(out, s["part"], s["name"] + suffix + ".ogg")
            write_ogg(path, x)
            print(f"{path}  {x.shape[-1] / SR:.2f} s")


if __name__ == "__main__":
    main()
