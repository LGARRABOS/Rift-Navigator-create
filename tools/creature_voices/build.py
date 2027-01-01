"""Cries of The Rift's peaceful creatures (synthetic voices, without real animals).

Usage: python tools/creature_voices/build.py src/main/resources/assets/therift/sounds/creature --ogg
(ffmpeg required for --ogg). Sounds: therift:dimension.creature.<id>.<ambient|hurt|death>, declared in
dimension/content/SoundContent and sounds.json. Version approved by the team on 24 December 2026 (softened v2).
"""
import sys, os, json, subprocess, wave
import numpy as np
from voice import SR, norm, lowpass

def lowpass_soft(x):
    return lowpass(x, 4000)
from creatures import C

out = sys.argv[1]
OGG = '--ogg' in sys.argv
os.makedirs(out, exist_ok=True)
VARS = {"ambient": 4, "hurt": 2, "death": 1}
index = []
for name, (fn, fr, en) in C.items():
    for kind, k in VARS.items():
        for v in range(k):
            rng = np.random.default_rng(abs(hash((name, kind, v))) % 2**32 if False else (sum(map(ord, name + kind)) * 31 + v))
            x = fn(kind, rng)
            x = x - np.convolve(x, np.ones(64) / 64, 'same') * 0  # no DC
            fadeo = min(len(x), int(SR * 0.02)); x[-fadeo:] *= np.linspace(1, 0, fadeo)
            x = lowpass_soft(x)
            rms = np.sqrt((x ** 2).mean()) + 1e-9
            x = x * min(0.12 / rms, 0.6 / (np.abs(x).max() + 1e-9))
            path = f"{out}/{name}_{kind}{v + 1}.wav"
            with wave.open(path, "wb") as w:
                w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
                w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
            if OGG:
                subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '4',
                                path[:-4] + '.ogg'], check=True)
                os.remove(path)
            index.append((name, fr, kind, v + 1, len(x) / SR))
if not OGG:
    json.dump(index, open(f"{out}/index.json", "w"))
print(len(index))
