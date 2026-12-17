#!/usr/bin/env python3
"""Make Galene's recorded sounds from CC0 recordings on Freesound.

Each recording is cut to a calm stretch, cleaned (low rumble and the harshest top removed),
set to the same loudness as the noise colours (NoiseSource.TARGET_RMS per channel), made
to loop without a seam (its end crossfades into its start), and saved as 48 kHz stereo
Ogg Vorbis in app/src/main/assets/sounds/. Credits: app/src/main/java/.../sound/Recordings.kt.

Needs ffmpeg and numpy. Run from the repository root:  python3 tools/prepare_recordings.py
To check the bundled files without downloading anything:  python3 tools/prepare_recordings.py --check
"""
import os, re, subprocess, sys, tempfile
import numpy as np

RATE = 48000
TARGET_RMS = 0.14
PEAK = 4.0  # times TARGET_RMS
SEAM = 6.0  # seconds of crossfade at the loop point

# name: (Freesound preview, start s, length s, high-pass Hz, low-pass Hz[, level dB, peak ceiling[, LUFS]])
# Sharp, sparse sounds (crackles) keep their peaks: they're limited only near full scale. Levelled and limited like the steady sounds, the quiet
# between crackles would be pushed up into a background hiss.
# The fire then needs a loudness target of its own: limited only, it was 8 dB quieter than the
# rest to the ear (-20.8 LUFS against about -12.3). It is raised to match, with a fast limiter
# leaving room for Vorbis overs (the owner chose this by ear over the original and a halfway
# version; tools/fire_candidates.py makes those to compare).
SOUNDS = {
    "fire": ("https://cdn.freesound.org/previews/138/138018_464357-hq.ogg", 8, 90, 80, 10000, 0.0, 0.65, -12.3),
    "birds": ("https://cdn.freesound.org/previews/573/573080_1149179-hq.ogg", 90, 100, 150, 11000),
    "crickets": ("https://cdn.freesound.org/previews/522/522299_9084007-hq.ogg", 30, 100, 300, 9000),
    "brook": ("https://cdn.freesound.org/previews/337/337614_2774517-hq.ogg", 6, 90, 60, 10000),
}

def pcm(path, start, length, hp, lp):
    f = f"highpass=f={hp}:p=2,lowpass=f={lp}:p=2"
    b = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(start), "-t", str(length + SEAM), "-i", path,
                        "-af", f, "-ac", "2", "-ar", str(RATE), "-f", "f32le", "-"],
                       check=True, capture_output=True).stdout
    return np.frombuffer(b, np.float32).reshape(-1, 2).astype(np.float64)

def limit(x, ceiling, attack=2, release=80):
    """A look-ahead limiter (ffmpeg alimiter): turns peaks down smoothly instead of clipping them."""
    b = subprocess.run(["ffmpeg", "-v", "error", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-",
                        "-af", f"alimiter=limit={ceiling:.4f}:attack={attack}:release={release}:level=false:asc={int(release > 20)}",
                        "-f", "f32le", "-"], input=x.astype(np.float32).tobytes(), check=True,
                       capture_output=True).stdout
    return np.frombuffer(b, np.float32).reshape(-1, 2).astype(np.float64)

def seamless(x):
    """Crossfade the extra SEAM seconds at the end into the start, so the loop has no join."""
    n = int(SEAM * RATE)
    body, tail = x[:-n].copy(), x[-n:]
    t = np.linspace(0, np.pi / 2, n)[:, None]
    body[:n] = body[:n] * np.sin(t) + tail * np.cos(t)  # equal power: unrelated material
    return body

def lufs(y):
    """Integrated loudness, as the ear hears it (EBU R 128)."""
    r = subprocess.run(["ffmpeg", "-nostats", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-af", "ebur128", "-f", "null", "-"],
                       input=y.astype(np.float32).tobytes(), capture_output=True).stderr.decode()
    return float(re.findall(r"I:\s+(-?[\d.]+) LUFS", r)[-1])

def to_lufs(x, target):
    """Match the fire by ear level while reserving headroom for the lossy encode."""
    g = 2.8  # initial estimate for the CC0 fireplace

    for _ in range(8):
        y = limit(x * g, PEAK * TARGET_RMS, attack=0.5, release=5)
        d = target - lufs(y)
        if abs(d) < 0.15: break
        g *= 10 ** (d / 20)
    return y

def check_master(path, target=None):
    """Measure the decoded file. A safe input peak alone does not guarantee a safe Ogg."""
    report = subprocess.run(["ffmpeg", "-nostats", "-hide_banner", "-i", path, "-af",
                             "ebur128=peak=true", "-f", "null", "-"],
                            text=True, capture_output=True, check=True).stderr
    level = float(re.findall(r"I:\s+(-?[\d.]+) LUFS", report)[-1])
    peak = float(re.findall(r"Peak:\s+(-?[\d.]+) dBFS", report)[-1])
    print(f"{path}: {level:.1f} LUFS, {peak:.1f} dBTP")
    if peak > -1 or (target is not None and abs(level - target) > 0.5):
        raise ValueError(f"{path}: check the decoded peak and loudness before bundling")


def main(out="app/src/main/assets/sounds", cache=os.path.join(tempfile.gettempdir(), "galene-recordings")):
    os.makedirs(out, exist_ok=True); os.makedirs(cache, exist_ok=True)
    for name, (url, start, length, hp, lp, *rest) in SOUNDS.items():
        level_db, ceiling, loudness = (list(rest) + [None])[:3] if rest else (0.0, PEAK * TARGET_RMS, None)
        target = TARGET_RMS * 10 ** (level_db / 20)
        src = os.path.join(cache, os.path.basename(url))
        if not os.path.exists(src):
            subprocess.run(["curl", "-sSfL", "-m", "600", "-o", src, url], check=True)
        x = seamless(pcm(src, start, length, hp, lp))
        x -= x.mean(0)
        x *= target / np.sqrt((x ** 2).mean())
        # Round off sharp peaks (a loud crackle, a close bird) so nothing startles and the
        # encoder has headroom.
        if rest:
            # Once, fast (only the crackle itself is turned down), and no levelling back up
            # after: that would lift the quiet between crackles. So these end up a few dB
            # under TARGET_RMS, which sparse clicks don't notice.
            x = limit(x, ceiling, attack=0.5, release=5)
            if loudness is not None:
                x = to_lufs(x, loudness)
        else:
            for _ in range(3):
                x = limit(x, ceiling)
                x *= target / np.sqrt((x ** 2).mean())
        raw = os.path.join(cache, name + ".f32")
        x.astype(np.float32).tofile(raw)
        encoded = os.path.join(out, name + ".ogg")
        quality = "4.5" if name == "fire" else "3"
        with tempfile.TemporaryDirectory(dir=out) as staging:
            candidate = os.path.join(staging, name + ".ogg")
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE),
                            "-ac", "2", "-i", raw, "-c:a", "libvorbis", "-q:a", quality,
                            candidate], check=True)
            check_master(candidate, loudness)
            os.replace(candidate, encoded)
        print(f"{name}: {len(x) / RATE:.0f} s, peak {np.abs(x).max():.2f}, "
              f"{os.path.getsize(os.path.join(out, name + '.ogg')) / 1e6:.1f} MB")

if __name__ == "__main__":
    if sys.argv[1:] == ["--check"]:
        for name, spec in SOUNDS.items():
            check_master(f"app/src/main/assets/sounds/{name}.ogg", spec[7] if len(spec) > 7 else None)
    else:
        main(*sys.argv[1:])
