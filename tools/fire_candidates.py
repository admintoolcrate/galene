#!/usr/bin/env python3
"""Fire candidates to compare by ear, without touching app/src/main/assets/sounds/fire.ogg.

This reproduces the original loudness comparison. The release master keeps the matched
target with more headroom for Vorbis encoding.

The fire is made as in prepare_recordings.py, then raised to a loudness target (LUFS, as the ear
hears it) with a fast look-ahead limiter catching the crackles at 0.9. The other recordings
average -12.3 LUFS; the original fire was -20.8.

    python3 tools/fire_candidates.py OUT_DIR

writes OUT_DIR/fire-matched.ogg (-12.3 LUFS) and fire-halfway.ogg (-16.5 LUFS). These are historical comparisons.
Use prepare_recordings.py for the release master and its post-encode peak check.
"""
import os, re, subprocess, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
import prepare_recordings as pr

out = sys.argv[1]; os.makedirs(out, exist_ok=True)
url, start, length, hp, lp, level_db, ceiling, _ = pr.SOUNDS["fire"]
src = os.path.join(out, "src-" + os.path.basename(url))  # cached download
if not os.path.exists(src):
    subprocess.run(["curl", "-sSfL", "-m", "600", "-o", src, url], check=True)
x = pr.seamless(pr.pcm(src, start, length, hp, lp)); x -= x.mean(0)
x *= pr.TARGET_RMS / np.sqrt((x ** 2).mean())

def lufs(y):
    r = subprocess.run(["ffmpeg", "-nostats", "-f", "f32le", "-ar", "48000", "-ac", "2", "-i", "-", "-af", "ebur128", "-f", "null", "-"],
                       input=y.astype(np.float32).tobytes(), capture_output=True).stderr.decode()
    return float(re.findall(r"I:\s+(-?[\d.]+) LUFS", r)[-1])

def high_share(y):
    """Share of energy above 6 kHz (NatureSourcesTest's hiss check)."""
    m = y.mean(1); s = np.abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / 48000)
    return s[f > 6000].sum() / s.sum()

def make(target_lufs, name):
    g = 1.0
    for _ in range(8):
        y = pr.limit(x * g, 0.9, attack=0.5, release=5)
        d = target_lufs - lufs(y)
        if abs(d) < 0.15: break
        g *= 10 ** (d / 20)
    path = os.path.join(out, name + ".ogg")
    raw = path + ".f32"; y.astype(np.float32).tofile(raw)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", "48000", "-ac", "2", "-i", raw,
                    "-c:a", "libvorbis", "-q:a", "3", path], check=True); os.remove(raw)
    rms = np.sqrt((y ** 2).mean())
    print(f"{name}: {lufs(y):.1f} LUFS, rms {rms:.3f} ({20*np.log10(rms/pr.TARGET_RMS):+.1f} dB), "
          f"peak {np.abs(y).max():.2f}, crest {20*np.log10(np.abs(y).max()/rms):.1f} dB, "
          f">6 kHz {100*high_share(y):.1f} %, {os.path.getsize(path)/1e6:.2f} MB")

make(-12.3, "fire-matched")   # the other recordings average -12.3 LUFS
make(-16.5, "fire-halfway")
