#!/usr/bin/env python3
"""Fabrique les sons assortis aux thèmes : sonnerie, notification et réveil.

Tout est synthétisé ici, sans échantillon ni enregistrement : une boîte à musique douce, un
peu de basse feutrée et une réverbération. Sortie : th_<id>_s_<nom>.ogg dans res/raw.
Demande numpy et ffmpeg.

    python3 -B -I tools/build_sounds.py
"""
import os, subprocess
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "app/src/main/res/raw")
SR = 44100


def hz(note):
    """Do central = 60 ; la3 = 69 = 440 Hz."""
    return 440.0 * 2 ** ((note - 69) / 12)


def box(note, dur=2.2):
    """Une lame de boîte à musique : partiels légèrement faux, qui s'éteignent d'autant plus vite qu'ils sont aigus."""
    t = np.arange(int(dur * SR)) / SR
    f, out = hz(note), 0
    for ratio, level, decay in ((1, 1.0, 2.6), (2.003, 0.32, 4.2), (3.01, 0.10, 7.0), (5.42, 0.07, 16.0)):
        if f * ratio < SR * 0.45:
            out = out + level * np.sin(2 * np.pi * f * ratio * t) * np.exp(-decay * t)
    return out * np.minimum(1, t / 0.003) * np.minimum(1, (dur - t) / 0.05)


def bass(note, dur=1.0):
    t = np.arange(int(dur * SR)) / SR
    f = hz(note)
    return (np.sin(2 * np.pi * f * t) + 0.25 * np.sin(4 * np.pi * f * t)) * np.exp(-2.4 * t) * np.minimum(1, t / 0.012) * np.minimum(1, (dur - t) / 0.05)


def mix(events, length, loop):
    """Pose les notes (début, son, volume, place de -1 à 1). En boucle, ce qui dépasse la fin revient au début."""
    n = int(length * SR)
    room = np.zeros((n + 4 * SR, 2))
    for start, wave, gain, pan in events:
        i = int(start * SR)
        room[i: i + len(wave), 0] += wave * gain * np.sqrt((1 - pan) / 2)
        room[i: i + len(wave), 1] += wave * gain * np.sqrt((1 + pan) / 2)
    # Réverbération : un souffle de bruit qui s'éteint, adouci dans l'aigu.
    rng = np.random.default_rng(7)
    m = int(1.3 * SR)
    ir = rng.normal(0, 1, (m, 2)) * np.exp(-5.0 * np.arange(m) / SR)[:, None]
    size = 1 << int(np.ceil(np.log2(len(room) + m)))
    low = 1 / (1 + (np.fft.rfftfreq(size, 1 / SR) / 3200) ** 2)
    wet = np.stack([np.fft.irfft(np.fft.rfft(room[:, c], size) * np.fft.rfft(ir[:, c], size) * low, size)[: len(room)] for c in (0, 1)], 1)
    out = room + wet * 0.16 * np.abs(room).max() / np.abs(wet).max() * 2
    if loop:
        tail = out[n:]
        out = out[:n]
        out[: len(tail)] += tail[:n]
    else:
        out = out[:n] * np.minimum(1, (n - np.arange(n)) / (0.25 * SR))[:, None]
    return out


def write(name, audio, peak):
    audio = audio / np.abs(audio).max() * peak
    path = os.path.join(RAW, name + ".ogg")
    # ANDROID_LOOP : les sonneries Android reprennent alors sans blanc.
    meta = ["-metadata", "ANDROID_LOOP=true"] if not name.endswith("notif") else []
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1", "-fflags", "+bitexact", *meta, path],
                   input=audio.astype("<f4").tobytes(), check=True)
    print(f"{name:24s} {len(audio) / SR:5.1f} s  {os.path.getsize(path) / 1000:5.0f} ko")


def cerise():
    """Fa majeur, une petite valse légère. Les notes vont souvent par deux, comme les cerises."""
    beat = 60 / 132
    chords = [(41, 65, 69, 72), (38, 65, 69, 74), (46, 65, 70, 74), (36, 64, 70, 72)]
    tune = [  # (temps, note) sur huit mesures à trois temps
        (0, 84), (1, 81), (2, 84), (3, 86), (4.5, 84), (5, 81),
        (6, 82), (7, 86), (8, 89), (9, 88), (10.5, 86), (11, 84),
        (12, 84), (13, 81), (14, 84), (15, 89), (16.5, 88), (17, 86),
        (18, 86), (19, 82), (20, 79), (21, 77), (22, 81), (22.5, 84),
    ]
    ring = []
    for bar in range(8):
        low, *high = chords[bar % 4]
        ring.append((bar * 3 * beat, bass(low + 12), 0.30, 0.0))
        for k in (1, 2):
            for note in high[k - 1: k + 1]:
                ring.append(((bar * 3 + k) * beat, box(note, 1.2), 0.13, -0.35))
    ring += [(b * beat, box(n), 0.42, 0.2) for b, n in tune]
    write("th_cerise_s_ring", mix(ring, 24 * beat, True), 0.80)

    # Deux cerises : deux notes qui se répondent, puis leur queue.
    write("th_cerise_s_notif", mix([(0.0, box(84), 0.5, -0.3), (0.13, box(89), 0.5, 0.3), (0.13, box(77), 0.18, 0.0)], 1.6, False), 0.70)

    # Réveil : le même air, ralenti, de plus en plus fourni.
    slow = 60 / 92
    alarm = []
    for turn in range(2):
        for bar in range(8):
            at = (turn * 24 + bar * 3) * slow
            grow = 0.35 + 0.65 * (turn * 8 + bar) / 15
            low, *high = chords[bar % 4]
            for k, note in enumerate(high):
                alarm.append((at + k * slow, box(note + 12), 0.34 * grow, (-0.4, 0.0, 0.4)[k]))
            if turn:
                alarm.append((at, bass(low + 12, 1.6), 0.3 * grow, 0.0))
        if turn:
            alarm += [((24 + b) * slow, box(n), 0.40, 0.15) for b, n in tune]
    write("th_cerise_s_alarm", mix(alarm, 48 * slow, True), 0.85)


cerise()
