"""Cris des creatures de The Rift : voix synthetiques (source glottale + formants), sans animaux reels."""
import numpy as np

SR = 44100
N_FFT = 2048
HOP = 256


def curve(points, n):
    """points [(t0..1, v)], interpolation lisse (cosinus) sur n echantillons."""
    t = np.linspace(0, 1, n)
    xs = np.array([p[0] for p in points]); ys = np.array([p[1] for p in points], dtype=float)
    out = np.empty(n)
    for i in range(len(xs) - 1):
        m = (t >= xs[i]) & (t <= xs[i + 1])
        u = (t[m] - xs[i]) / max(xs[i + 1] - xs[i], 1e-9)
        u = 0.5 - 0.5 * np.cos(np.pi * u)
        out[m] = ys[i] + (ys[i + 1] - ys[i]) * u
    out[t < xs[0]] = ys[0]; out[t > xs[-1]] = ys[-1]
    return out


def glottal(f0, oq=0.6, jitter=0.0, rng=None, breath=0.0):
    """Train d'impulsions glottales (Rosenberg) a f0 variable, derivee (bourdonnement) + souffle."""
    n = len(f0)
    if jitter and rng is not None:
        j = np.cumsum(rng.normal(0, 1, n)); j -= np.convolve(j, np.ones(400) / 400, 'same')
        f0 = f0 * (1 + jitter * j / (np.abs(j).max() + 1e-9))
    ph = np.cumsum(f0 / SR) % 1.0
    g = np.where(ph < oq, np.sin(np.pi * ph / oq) ** 2, 0.0)
    src = np.diff(g, prepend=0.0)
    src = 0.35 * src + 0.65 * (g - g.mean()) * 0.02
    src /= np.sqrt((src ** 2).mean()) + 1e-9
    if breath:
        nz = lowpass(highpass(rng.normal(0, 1, n), 300), 2500)
        src = src + breath * nz * (0.3 + 0.7 * g)
    return src


def stft(x):
    w = np.hanning(N_FFT)
    pad = np.concatenate([np.zeros(N_FFT), x, np.zeros(N_FFT)])
    frames = 1 + (len(pad) - N_FFT) // HOP
    idx = np.arange(N_FFT)[None, :] + HOP * np.arange(frames)[:, None]
    return np.fft.rfft(pad[idx] * w, axis=1), len(x)


def istft(S, n):
    w = np.hanning(N_FFT)
    frames = S.shape[0]
    out = np.zeros(N_FFT + HOP * (frames - 1)); norm = np.zeros_like(out)
    fr = np.fft.irfft(S, n=N_FFT, axis=1) * w
    for i in range(frames):
        out[i * HOP:i * HOP + N_FFT] += fr[i]; norm[i * HOP:i * HOP + N_FFT] += w * w
    out /= np.maximum(norm, 1e-6)
    return out[N_FFT:N_FFT + n]


VOWELS = {  # F1, F2, F3 (Hz) d'une voix "moyenne" ; mises a l'echelle par 'size'
    'a': (750, 1250, 2600), 'o': (500, 900, 2500), 'u': (330, 750, 2350),
    'e': (480, 1900, 2600), 'i': (300, 2300, 3000), 'oe': (480, 1450, 2400), 'm': (280, 1000, 2300),
}


def formants(x, vowel_track, size=1.0, bw=1.0, nasal=0.0):
    """Filtre x par 3 formants qui suivent vowel_track (liste [(t, voyelle)]), mises a l'echelle 1/size."""
    S, n = stft(x)
    frames = S.shape[0]
    freqs = np.fft.rfftfreq(N_FFT, 1 / SR)
    vt = vowel_track
    F = np.zeros((frames, 3))
    for k in range(3):
        F[:, k] = curve([(t, VOWELS[v][k] / size) for t, v in vt], frames)
    env = np.zeros((frames, len(freqs)))
    amps = (1.0, 0.6, 0.3)
    bws = (90, 120, 180)
    for k in range(3):
        b = bws[k] * bw / size ** 0.5
        env += amps[k] / (1 + ((freqs[None, :] - F[:, k:k + 1]) / b) ** 2)
    if nasal:
        env *= 1 - nasal * np.exp(-((freqs - 1100 / size) / 200) ** 2)[None, :]
    env += 0.003
    env *= 1 / (1 + (freqs / (1800 / size ** 0.5)) ** 2)[None, :]
    return istft(S * env, n)


def ad(n, a, d, sus=1.0):
    """Enveloppe attaque / decroissance (secondes)."""
    t = np.arange(n) / SR
    a = max(a, 0.025)
    e = 0.5 - 0.5 * np.cos(np.pi * np.minimum(1, t / a))
    tail = np.clip((n / SR - t) / max(d, 1e-4), 0, 1)
    return e * np.minimum(1, tail) ** 1.5 * sus


def norm(x, peak=0.85):
    m = np.abs(x).max()
    return x * (peak / m) if m > 0 else x


def lowpass(x, fc):
    S = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(S / (1 + (f / fc) ** 4), n=len(x))


def highpass(x, fc):
    S = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(S / (1 + (fc / np.maximum(f, 1)) ** 4), n=len(x))


def reverb(x, rng, decay=0.8, mix=0.25, tone=5000):
    n = int(SR * decay * 1.5)
    t = np.arange(n) / SR
    ir = rng.normal(0, 1, n) * np.exp(-6.9 * t / decay)
    ir = lowpass(ir, tone); ir[0] = 0
    L = len(x) + n
    wet = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), n=L)
    wet *= np.abs(x).max() / (np.abs(wet).max() + 1e-9)
    out = np.concatenate([x, np.zeros(n)]) * (1 - mix) + wet * mix
    # coupe la queue silencieuse
    e = np.abs(out) > 1e-3 * np.abs(out).max()
    last = np.nonzero(e)[0][-1] if e.any() else len(out)
    return out[:last + 1]


def bell(f, dur, rng, decay=0.6, ratios=(1, 2.32, 4.25, 6.63), amps=(1, .5, .3, .15)):
    n = int(SR * dur); t = np.arange(n) / SR
    out = np.zeros(n)
    for r, a in zip(ratios, amps):
        out += a * np.sin(2 * np.pi * f * r * t + rng.uniform(0, 6.28)) * np.exp(-t / (decay / r ** 0.5))
    return lowpass(out * np.minimum(1, t / 0.008), 3500)


def voice(dur, f0pts, vowels, rng, size=1.0, oq=0.6, jitter=0.02, breath=0.0, a=0.02, d=0.1,
          vib=0.0, vibrate=5.5, bw=1.0, nasal=0.0, amp=None):
    n = int(SR * dur)
    f0 = curve(f0pts, n)
    if vib:
        f0 = f0 * (1 + vib * np.sin(2 * np.pi * vibrate * np.arange(n) / SR))
    src = glottal(f0, oq=oq, jitter=jitter, rng=rng, breath=breath)
    y = formants(src, vowels, size=size, bw=bw, nasal=nasal)
    e = ad(n, a, d)
    if amp is not None:
        e = e * curve(amp, n)
    return y * e


def mix(total, *parts):
    """parts : (debut en s, signal, gain)."""
    n = int(SR * total)
    out = np.zeros(n)
    for s, x, g in parts:
        i = int(SR * s)
        m = min(len(x), n - i)
        if m > 0:
            out[i:i + m] += g * x[:m]
    return out
