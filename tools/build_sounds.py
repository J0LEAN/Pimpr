#!/usr/bin/env python3
"""Met les sons d'un thème au format du téléphone.

Entrée : sonnerie.*, notification.* et reveil.* (mp3, wav, m4a ou ogg) dans <dossier>/<id>/. Ce sont
des morceaux entiers : on n'en garde que le passage utile. Sortie : th_<id>_s_<nom>.ogg dans
res/raw. Lancer ensuite build_themes.py, qui ajoute la section Sons au thème.
Demande numpy et ffmpeg.

    python3 -B -I tools/build_sounds.py <dossier des sources> <id> [nom=début[:durée]] [notification=#n]

Sans réglage, la sonnerie et le réveil partent de la première note. `sonnerie=12.4:20` choisit un
autre passage, en secondes. `notification=#3` prend le troisième signal séparé par du silence ; la
liste des signaux trouvés est affichée.
"""
import os, subprocess, sys
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "app/src/main/res/raw")
SR = 44100
# nom : (partie dans l'appli, durée gardée, fondu de fin, volume moyen visé et crête maximale en dB)
KINDS = {"sonnerie": ("ring", 25.0, 1.5, -16, -1.5), "notification": ("notif", 2.5, 0.25, -18, -3), "reveil": ("alarm", 45.0, 2.0, -16, -1.5)}
STEP = SR // 100


def read(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-vn", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, "<f4").reshape(-1, 2)


def loud(audio):
    """Pour chaque centième de seconde : y a-t-il du son ? (moins de 40 dB sous le passage le plus fort)"""
    n = len(audio) // STEP
    rms = np.sqrt((audio[: n * STEP].reshape(n, -1) ** 2).mean(1))
    return rms > rms.max() * 0.01


def signals(audio, gap=0.4):
    """Les passages séparés par au moins `gap` seconde de silence : (début, fin) en secondes."""
    on = np.nonzero(loud(audio))[0]
    cuts = np.nonzero(np.diff(on) > gap * 100)[0]
    return [(on[a] / 100, (on[b] + 1) / 100) for a, b in zip(np.r_[0, cuts + 1], np.r_[cuts, len(on) - 1])]


def main():
    folder, theme, *options = sys.argv[1:]
    options = dict(o.split("=", 1) for o in options)
    unknown = set(options) - set(KINDS)
    if unknown:
        sys.exit("inconnu : " + ", ".join(sorted(unknown)))
    for name, (part, keep, fade, target, ceiling) in KINDS.items():
        source = next((p for ext in ("mp3", "wav", "m4a", "ogg") if os.path.exists(p := os.path.join(folder, theme, f"{name}.{ext}"))), None)
        if not source:
            print("absent :", name)
            continue
        audio, option = read(source), options.get(name, "")
        found = signals(audio)
        if name == "notification":
            print("  signaux :", ", ".join(f"#{i} {a:.2f}-{b:.2f} s" for i, (a, b) in enumerate(found, 1)))
        if option and not option.startswith("#"):
            start, _, length = option.partition(":")
            start, end = float(start), float(start) + float(length or keep)
        else:
            start, end = found[int(option[1:] or 1) - 1 if option else 0]
            end = min(end if name == "notification" else len(audio) / SR, start + keep)
        cut = audio[round(max(0, start - 0.01) * SR): round(end * SR)].copy()
        ramp = min(round(fade * SR), len(cut) // 2)
        cut[-ramp:] *= np.linspace(1, 0, ramp)[:, None] ** 2
        cut[:220] *= np.linspace(0, 1, 220)[:, None]
        gain = min(10 ** (target / 20) / np.sqrt((cut ** 2).mean()), 10 ** (ceiling / 20) / np.abs(cut).max())
        out = os.path.join(RAW, f"th_{theme.replace('-', '_')}_s_{part}.ogg")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "5",
                        "-map_metadata", "-1", "-fflags", "+bitexact", out], input=(cut * gain).astype("<f4").tobytes(), check=True)
        print(f"{name:13s} {start:6.2f} s, {len(cut) / SR:5.2f} s gardées, {os.path.getsize(out) / 1000:.0f} ko")


main()
