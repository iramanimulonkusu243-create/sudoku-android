#!/usr/bin/env python3
"""Generates the three ambient music loops (original, synthesised, no third-party material).

Usage: python3 tools/generate_music.py app/src/main/res/raw
Needs numpy and ffmpeg (libvorbis). Produces music_menu.ogg, music_game.ogg, music_daily.ogg.
Every track is rendered with a circular reverb so its tail wraps onto its start: the loop is
seamless in content. Replace any file by your own .ogg with the same name.
"""
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

SR = 32000
NOTE = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def midi(name):
    """'A3' -> midi number."""
    n = NOTE[name[0]]
    rest = name[1:]
    if rest[0] == "#":
        n += 1
        rest = rest[1:]
    elif rest[0] == "b":
        n -= 1
        rest = rest[1:]
    return 12 * (int(rest) + 1) + n


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12)


class Track:
    def __init__(self, seconds):
        self.n = int(SR * seconds)
        self.dry = np.zeros(self.n)
        self.rng = np.random.default_rng(7)

    def add(self, start, sig, gain=1.0):
        """Adds a signal at `start` seconds, wrapping around the end (seamless loop)."""
        i = int(start * SR) % self.n
        end = i + len(sig)
        if end <= self.n:
            self.dry[i:end] += gain * sig
        else:
            k = self.n - i
            self.dry[i:] += gain * sig[:k]
            self.dry[: end - self.n] += gain * sig[k:]

    def piano(self, start, m, dur=2.5, gain=0.5, soft=1.0):
        n = int(SR * dur)
        t = np.arange(n) / SR
        f = hz(m)
        s = np.zeros(n)
        for h in range(1, 8):
            if f * h > 9000:
                break
            amp = 1.0 / h ** 1.4
            s += amp * np.sin(2 * np.pi * f * h * t * (1 + 0.0004 * h * h)) * np.exp(-t * (1.6 + 1.1 * h) / soft)
        s *= np.minimum(1, t / 0.006)
        self.add(start, s * gain)

    def bell(self, start, m, dur=3.0, gain=0.25):
        n = int(SR * dur)
        t = np.arange(n) / SR
        f = hz(m)
        s = (np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * f * 2.76 * t)
             + 0.2 * np.sin(2 * np.pi * f * 5.4 * t)) * np.exp(-t * 2.2)
        s *= np.minimum(1, t / 0.003)
        self.add(start, s * gain)

    def pad(self, start, notes, dur, gain=0.12):
        n = int(SR * dur)
        t = np.arange(n) / SR
        s = np.zeros(n)
        for m in notes:
            f = hz(m)
            for det in (-0.004, 0.0, 0.004):
                s += np.sin(2 * np.pi * f * (1 + det) * t) + 0.3 * np.sin(2 * np.pi * 2 * f * (1 + det) * t)
        s /= max(1, len(notes) * 3)
        env = np.minimum(1, t / (dur * 0.35)) * np.minimum(1, (dur - t) / (dur * 0.35))
        self.add(start, s * env * gain)

    def bass(self, start, m, dur, gain=0.3):
        n = int(SR * dur)
        t = np.arange(n) / SR
        f = hz(m)
        s = np.sin(2 * np.pi * f * t) + 0.25 * np.sin(2 * np.pi * 2 * f * t)
        env = np.minimum(1, t / 0.02) * np.exp(-t * 0.9)
        self.add(start, s * env * gain)

    def kick(self, start, gain=0.35):
        n = int(SR * 0.22)
        t = np.arange(n) / SR
        f = 120 * np.exp(-t * 18) + 42
        s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 14)
        self.add(start, s * gain)

    def hat(self, start, gain=0.05):
        n = int(SR * 0.05)
        x = self.rng.standard_normal(n)
        x = np.diff(x, prepend=0)  # brighten
        self.add(start, x * np.exp(-np.arange(n) / SR * 90) * gain)

    def click(self, start, gain=0.07):
        n = int(SR * 0.04)
        t = np.arange(n) / SR
        self.add(start, np.sin(2 * np.pi * 1800 * t) * np.exp(-t * 120) * gain)

    def finish(self, wet=0.38, rt=2.6):
        n = self.n
        ir_n = int(SR * rt)
        t = np.arange(ir_n) / SR
        ir = self.rng.standard_normal(ir_n) * np.exp(-t * 6.9 / rt)
        ir[0] = 0
        ir_full = np.zeros(n)
        ir_full[:ir_n] = ir
        spec = np.fft.rfft(self.dry) * np.fft.rfft(ir_full)  # circular: the tail wraps
        rev = np.fft.irfft(spec, n)
        rev *= np.std(self.dry) / (np.std(rev) + 1e-9)
        out = (1 - wet) * self.dry + wet * rev
        # soft limiter then peak-normalise
        out = np.tanh(out * 1.4)
        out *= 0.89 / np.max(np.abs(out))
        # tiny fade at the very edges to avoid clicks if a player loops without gapless support
        e = int(SR * 0.004)
        out[:e] *= np.linspace(0, 1, e)
        out[-e:] *= np.linspace(1, 0, e)
        return out


def write_ogg(sig, path):
    with tempfile.TemporaryDirectory() as d:
        wav = Path(d) / "x.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((np.clip(sig, -1, 1) * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "libvorbis",
                        "-q:a", "1", "-ac", "1", str(path)], check=True)


# Chords as (bass, [pad notes], [arpeggio notes]) -- midi names.
AM = ("A2", ["A3", "C4", "E4"], ["A3", "C4", "E4", "A4", "C5", "E5"])
F = ("F2", ["F3", "A3", "C4"], ["F3", "A3", "C4", "F4", "A4", "C5"])
C = ("C3", ["G3", "C4", "E4"], ["C4", "E4", "G4", "C5", "E5", "G5"])
G = ("G2", ["G3", "B3", "D4"], ["G3", "B3", "D4", "G4", "B4", "D5"])
CMAJ7 = ("C3", ["E3", "G3", "B3"], ["E4", "G4", "B4", "E5", "G5", "B5"])
AM7 = ("A2", ["E3", "G3", "C4"], ["A3", "C4", "E4", "G4", "C5", "E5"])
FMAJ7 = ("F2", ["E3", "A3", "C4"], ["F3", "A3", "C4", "E4", "A4", "C5"])
G6 = ("G2", ["E3", "B3", "D4"], ["G3", "B3", "D4", "E4", "B4", "D5"])
PENTA = ["C5", "D5", "E5", "G5", "A5", "C6", "D6", "E6"]


def menu_track():
    bpm, bars = 72, 36
    beat = 60 / bpm
    bar = 4 * beat
    tr = Track(bars * bar)
    prog = [AM, F, C, G]
    for b in range(bars):
        bass, pad, arp = prog[b % 4]
        t0 = b * bar
        tr.pad(t0, [midi(x) for x in pad], bar * 1.15, 0.13)
        tr.piano(t0, midi(bass), 3.5, 0.35, 1.3)
        for i in range(8):
            if b % 8 >= 4 or i % 2 == 0:
                tr.piano(t0 + i * beat / 2, midi(arp[i % len(arp)]), 2.0, 0.22 + 0.04 * (i % 2))
        # sparse crystalline bells
        for i in range(2):
            if tr.rng.random() < 0.7:
                tr.bell(t0 + (1 + 2 * i + tr.rng.random()) * beat, midi(PENTA[tr.rng.integers(len(PENTA))]), 3.5, 0.16)
    return tr.finish(wet=0.42)


def game_track():
    bpm, bars = 60, 36
    beat = 60 / bpm
    bar = 4 * beat
    tr = Track(bars * bar)
    prog = [CMAJ7, AM7, FMAJ7, G6]
    for b in range(bars):
        bass, pad, arp = prog[b % 4]
        t0 = b * bar
        tr.pad(t0, [midi(x) for x in pad], bar * 1.3, 0.16)
        tr.bass(t0, midi(bass), bar * 0.95, 0.34)
        # minimal piano: a few quiet notes per bar
        picks = [0, 2, 4] if b % 2 == 0 else [1, 3]
        for k, p in enumerate(picks):
            tr.piano(t0 + (k * 1.25 + (0.5 if b % 2 else 0)) * beat, midi(arp[p % len(arp)]), 3.2, 0.22, 1.5)
        if b % 4 == 3 and tr.rng.random() < 0.8:
            tr.bell(t0 + 2.5 * beat, midi(PENTA[tr.rng.integers(len(PENTA))]), 4.0, 0.1)
    return tr.finish(wet=0.5, rt=3.2)


def daily_track():
    bpm, bars = 100, 44
    beat = 60 / bpm
    bar = 4 * beat
    tr = Track(bars * bar)
    prog = [AM, F, C, G]
    for b in range(bars):
        bass, pad, arp = prog[b % 4]
        t0 = b * bar
        tr.pad(t0, [midi(x) for x in pad], bar * 1.1, 0.1)
        tr.bass(t0, midi(bass), beat * 1.8, 0.28)
        tr.bass(t0 + 2 * beat, midi(bass), beat * 1.8, 0.24)
        for i in range(16):  # 16th-note rhythmic piano figure
            if i in (0, 3, 6, 8, 10, 12, 14):
                tr.piano(t0 + i * beat / 4, midi(arp[(i // 2) % len(arp)]), 1.2, 0.2 + 0.05 * (i % 4 == 0), 0.8)
        for i in range(4):
            tr.kick(t0 + i * beat, 0.3 if i % 2 == 0 else 0.2)
        for i in range(8):
            tr.hat(t0 + i * beat / 2 + (beat / 4 if i % 2 else 0), 0.045)
        tr.click(t0 + beat, 0.06)
        tr.click(t0 + 3 * beat, 0.06)
        if b % 2 == 1:
            tr.bell(t0 + (1 + tr.rng.random() * 2) * beat, midi(PENTA[tr.rng.integers(len(PENTA))]), 2.5, 0.14)
    return tr.finish(wet=0.3, rt=1.8)


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
    out.mkdir(parents=True, exist_ok=True)
    for name, fn in (("music_menu", menu_track), ("music_game", game_track), ("music_daily", daily_track)):
        sig = fn()
        write_ogg(sig, out / f"{name}.ogg")
        print(name, round(len(sig) / SR, 1), "s")


if __name__ == "__main__":
    main()
