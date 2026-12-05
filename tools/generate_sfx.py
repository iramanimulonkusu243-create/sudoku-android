#!/usr/bin/env python3
"""Generates the provisional sound effects (original, synthesised, no third-party material).

Usage: python3 tools/generate_sfx.py app/src/main/res/raw
Needs numpy and ffmpeg. Replace any generated file by your own .ogg with the same name.
"""
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

SR = 44100


def env(n, attack=0.004, decay=6.0):
    t = np.arange(n) / SR
    a = np.minimum(1.0, t / attack) if attack > 0 else 1.0
    return a * np.exp(-t * decay)


def bell(freq, dur, amp=1.0, decay=7.0):
    n = int(SR * dur)
    t = np.arange(n) / SR
    s = (np.sin(2 * np.pi * freq * t)
         + 0.35 * np.sin(2 * np.pi * freq * 2.0 * t)
         + 0.18 * np.sin(2 * np.pi * freq * 2.76 * t)
         + 0.08 * np.sin(2 * np.pi * freq * 5.4 * t))
    return amp * s * env(n, 0.003, decay) / 1.6


def sweep(f0, f1, dur, amp=1.0, decay=5.0):
    n = int(SR * dur)
    t = np.arange(n) / SR
    f = f0 + (f1 - f0) * (t / dur)
    phase = 2 * np.pi * np.cumsum(f) / SR
    return amp * np.sin(phase) * env(n, 0.006, decay)


def noise(dur, amp=1.0, decay=40.0, seed=1):
    n = int(SR * dur)
    rng = np.random.default_rng(seed)
    x = rng.standard_normal(n)
    x = np.convolve(x, np.ones(6) / 6, mode="same")  # soften
    return amp * x * env(n, 0.001, decay)


def mix(parts, total):
    out = np.zeros(int(SR * total))
    for start, sig in parts:
        i = int(SR * start)
        j = min(len(out), i + len(sig))
        out[i:j] += sig[: j - i]
    return out


C5, D5, E5, G5, A5, C6, E6, G6, C7 = 523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1318.5, 1568.0, 2093.0

EFFECTS = {
    "sfx_click": mix([(0, bell(1900, 0.05, 1.0, 70))], 0.06),
    "sfx_correct": mix([(0, bell(A5, 0.25, 0.8, 9)), (0.07, bell(E6, 0.3, 1.0, 9))], 0.4),
    "sfx_error": mix([(0, sweep(260, 190, 0.22, 1.0, 9)), (0, sweep(130, 95, 0.22, 0.6, 9))], 0.25),
    "sfx_victory": mix([(0.12 * i, bell(f, 0.7, 0.9, 4.5)) for i, f in enumerate([C5, E5, G5, C6])] + [(0.5, bell(E6, 0.5, 0.7, 4))], 1.2),
    "sfx_stars": mix([(0.12 * i, bell(f, 0.35, 0.9, 6)) for i, f in enumerate([E6, G6, C7])], 0.7),
    "sfx_timer_warning": mix([(0, bell(660, 0.2, 0.7, 14)), (0.22, bell(660, 0.2, 0.55, 14))], 0.5),
    "sfx_hint": mix([(0, sweep(1100, 1900, 0.18, 0.7, 10)), (0.1, bell(C7, 0.25, 0.6, 10))], 0.38),
    "sfx_erase": mix([(0, noise(0.1, 0.6, 35)), (0, sweep(500, 260, 0.1, 0.4, 25))], 0.12),
    "sfx_undo": mix([(0, bell(E6, 0.14, 0.8, 18)), (0.08, bell(A5, 0.2, 0.8, 14))], 0.3),
    "sfx_redo": mix([(0, bell(A5, 0.14, 0.8, 18)), (0.08, bell(E6, 0.2, 0.8, 14))], 0.3),
    "sfx_pause": mix([(0, bell(G5, 0.18, 0.7, 14)), (0.09, bell(C5, 0.28, 0.7, 11))], 0.4),
    "sfx_resume": mix([(0, bell(C5, 0.16, 0.7, 14)), (0.08, bell(G5, 0.18, 0.8, 12)), (0.16, bell(C6, 0.3, 0.9, 10))], 0.5),
    "sfx_open": mix([(0, sweep(500, 1100, 0.11, 0.6, 18)), (0.05, bell(C6, 0.15, 0.5, 18))], 0.22),
    "sfx_close": mix([(0, sweep(1100, 500, 0.11, 0.6, 18)), (0.04, bell(G5, 0.15, 0.45, 18))], 0.22),
    "sfx_unlock": mix([(0.09 * i, bell(f, 0.5, 0.9, 6)) for i, f in enumerate([C5, G5, C6, E6, G6])], 0.95),
    "sfx_record": mix([(0.14 * i, bell(f, 0.6, 0.9, 5)) for i, f in enumerate([G5, C6, E6, G6])] + [(0.56, bell(C7, 0.8, 0.8, 4))], 1.5),
    "sfx_daily_complete": mix([(0.1 * i, bell(f, 0.7, 0.85, 4.5)) for i, f in enumerate([C5, E5, G5, C6, E6])] + [(0.5, bell(G6, 1.0, 0.7, 3.5)), (0.5, bell(C6, 1.0, 0.6, 3.5))], 1.6),
    "sfx_wheel_start": mix([(0, sweep(300, 1400, 0.26, 0.7, 6)), (0.22, bell(C6, 0.2, 0.7, 12))], 0.45),
    "sfx_wheel_tick": mix([(0, noise(0.012, 0.6, 200, 3)), (0, bell(1250, 0.03, 0.9, 90))], 0.035),
    "sfx_wheel_result": mix([(0, bell(f, 1.0, 0.75, 3.5)) for f in (C6, E6, G6)] + [(0.12, bell(C7, 0.9, 0.55, 4))], 1.2),
}


def main(out_dir):
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    for name, sig in EFFECTS.items():
        peak = float(np.max(np.abs(sig))) or 1.0
        pcm = (sig / peak * 0.85 * 32767).astype("<i2")
        with tempfile.TemporaryDirectory() as tmp:
            wav = Path(tmp) / f"{name}.wav"
            with wave.open(str(wav), "wb") as w:
                w.setnchannels(1)
                w.setsampwidth(2)
                w.setframerate(SR)
                w.writeframes(pcm.tobytes())
            subprocess.run(
                ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-ar", "32000",
                 "-c:a", "libvorbis", "-q:a", "2", str(out / f"{name}.ogg")],
                check=True,
            )


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/raw")
