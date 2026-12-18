#!/usr/bin/env python3
"""Stage a side-by-side, debug-only Galene field-recording audition in a disposable checkout.

Never modifies the normal application ID or assets unless --stage is explicitly supplied.
Use lossless originals for production; preview audio is solely for the test APK.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import tempfile

import numpy as np
from audio_audition import preview
from prepare_recordings import RATE, SEAM, check_master, limit, lufs, pcm, seamless
from check_loudness import trims

# sound, ID, author, credited title, start, preferred loop length, high-pass, low-pass
# Ordered alternatives are attempted only if a candidate fails retrieval or technical checks.
WATER = [
    ("sea", 578524, "SamsterBirdies", "Calm ocean waves", 15, 100, 45, 11000),
    ("rain", 687087, "deadrobotmusic", "Tahoe Rain 1", 20, 100, 65, 11000),
    ("rain", 768339, "ChrisDisk", "Rain_Stereo_Mix", 20, 100, 65, 10000),
    ("waterfall", 321886, "nsmusic", "Waterfall", 5, 48, 40, 10000),
    ("wind", 547922, "greysound", "Clark's Tower Ambience 4 RX.flac", 30, 100, 70, 8500),
    ("train", 595828, "binxa", "Ambience inside Train", 60, 100, 45, 8500),
    ("train", 341207, "Yoyodaman234", "train interior ambience 2a", 2, 60, 45, 8500),
]

def loop_length(src, start, preferred, minimum=30):
    """Allow a shorter, still useful loop rather than failing on a short source.
    Reserve the overlap plus half a second of decoded-duration tolerance.
    """
    report = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(src)], check=True,
        capture_output=True, text=True, timeout=30)
    length = min(preferred, int(float(report.stdout) - start - SEAM - 0.5))
    if length < minimum:
        raise ValueError(f"source only permits a {length}s loop; need {minimum}s")
    return length

def playback_target(baseline, trim, recorded_trim=None):
    """Match the calibrated baseline, accounting for the new recording's own trim."""
    if recorded_trim is None:
        recorded_trim = trim
    return min(baseline + trim, -17.5) - recorded_trim


def run(*args):
    return subprocess.run(["ffmpeg", "-nostdin", "-hide_banner", "-y", *map(str, args)],
                          check=True, capture_output=True, timeout=120).stderr.decode()

def measure(path):
    report = run("-i", path, "-af", "ebur128=peak=true", "-f", "null", "-")
    level = float(re.findall(r"I:\s+(-?[\d.]+) LUFS", report)[-1])
    peak = float(re.findall(r"Peak:\s+(-?[\d.]+) dBFS", report)[-1])
    return {"lufs": level, "dbtp": peak}

def master(src, start, length, hp, lp, target, out):
    x = pcm(str(src), start, length, hp, lp)
    if len(x) < (length + SEAM - 0.05) * RATE:
        raise ValueError("not enough source audio for the selected loop and overlap")
    x = seamless(x[:int((length + SEAM) * RATE)])
    x -= x.mean(axis=0)
    if not np.isfinite(x).all() or np.sqrt(np.mean(x ** 2)) < 1e-5:
        raise ValueError("invalid or silent source")
    # Match the existing synthesized sound by integrated loudness, not RMS.
    # Limit only as needed and leave space for codec overshoots.
    level = lufs(x)
    g = 10 ** ((target - level) / 20)
    for _ in range(5):
        y = x * g
        if np.max(np.abs(y)) > 0.68:
            y = limit(y, 0.68, attack=2, release=100)
        offset = target - lufs(y)
        if abs(offset) <= 0.2:
            break
        g *= 10 ** (offset / 20)
    if abs(offset) > 0.5:
        raise ValueError("could not reach loudness target without excessive limiting")
    # alimiter can introduce latency; rejoin the seam after processing so the wrap
    # does not contain its startup transient. The original 6-second overlap remains.
    if len(y) > RATE:
        n = int(RATE * 0.05)
        # Bridge the final 50 ms into the first 50 ms; adjacent samples wrap.
        t = np.linspace(0, np.pi / 2, n)[:, None]
        body = y[:-n].copy()
        body[:n] = body[:n] * np.sin(t) + y[-n:] * np.cos(t)
        y = body
    with tempfile.TemporaryDirectory() as work:
        raw = Path(work) / "loop.f32"
        y.astype(np.float32).tofile(raw)
        for q in (4, 3, 2):
            run("-f", "f32le", "-ar", RATE, "-ac", 2, "-i", raw,
                "-c:a", "libvorbis", "-q:a", q, out)
            if out.stat().st_size < 2_000_000:
                break
        else:
            raise ValueError("encoded loop exceeds 2 MB")
    check_master(str(out), target)
    return {**measure(out), "seconds": len(y) / RATE, "bytes": out.stat().st_size}

def replace_once(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise ValueError(f"{path}: expected one occurrence of {old!r}")
    path.write_text(text.replace(old, new), encoding="utf-8")

def stage(root, entries, out, suffix='audition', name='Galene Audio Preview'):
    # Separate package and launcher name: can install beside the ordinary Galene.
    java = root / "app/src/main/java/cc/toolcrate/galene/sound/Sound.kt"
    res = root / "app/src/main/res/values/strings.xml"
    gradle = root / "app/build.gradle.kts"
    assets = root / "app/src/main/assets/sounds"
    replacements = {
        "sea": ('Sea("sea", "Sea", "Slow waves on a shore, never twice the same.", Category.Nature, group = Group.Water),',
                'Sea("sea", "Sea", "Recorded ocean waves on a shore.", Category.Nature, recording = {credit}, group = Group.Water),'),
        "rain": ('Rain("rain", "Rain", "Steady rain, close by.", Category.Nature, group = Group.Water),',
                 'Rain("rain", "Rain", "Recorded steady rain, close by.", Category.Nature, recording = {credit}, group = Group.Water),'),
        "waterfall": ('Waterfall("waterfall", "Waterfall", "A deep roar of falling water, and its spray.", Category.Nature, group = Group.Water),',
                      'Waterfall("waterfall", "Waterfall", "Recorded falling water and spray.", Category.Nature, recording = {credit}, group = Group.Water),'),
    }
    replacements.update({
        "wind": ('Wind("wind", "Wind", "Wind that rises and falls.", Category.Nature, group = Group.Weather),',
                 'Wind("wind", "Wind", "Recorded outdoor wind.", Category.Nature, recording = {credit}, group = Group.Weather),'),
        "train": ('Train("train", "Night train", "A low carriage rumble and the rhythm of the rails.", Category.Nature, group = Group.Indoors),',
                  'Train("train", "Night train", "Recorded carriage ambience.", Category.Nature, recording = {credit}, group = Group.Indoors),'),
    })
    for entry in entries:
        sound = entry["sound"]
        old, new = replacements[sound]
        # Use the actual provider URL; do not misattribute public-source candidates.
        url = entry.get("source_url") or f"https://freesound.org/s/{entry['id']}/"
        values = [f"{sound}.ogg", entry["title"], entry["author"], url]
        credit = "Recording(" + ", ".join(json.dumps(value, ensure_ascii=False).replace("$", r"\$") for value in values) + ")"
        replace_once(java, old, new.replace("{credit}", credit))
        (assets / f"{sound}.ogg").write_bytes((out / f"{sound}.ogg").read_bytes())
    # Only debug can build this modified checkout. No release task should be invoked.
    replace_once(gradle, 'applicationId = "cc.toolcrate.galene"', f'applicationId = "cc.toolcrate.galene.{suffix}"')
    replace_once(gradle, 'versionName = "0.4.0"', f'versionName = "0.4.0-{suffix}"')
    replace_once(res, '<string name="app_name">Galene</string>', f'<string name="app_name">{name}</string>')
    replace_once(res, '<string name="widget_name">Galene</string>', f'<string name="widget_name">{name}</string>')

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path("."))
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--originals", type=Path)
    parser.add_argument("--download-previews", action="store_true")
    parser.add_argument("--cache", type=Path, help="reuse public preview downloads during this audition")
    parser.add_argument("--stage", action="store_true", help="modify a disposable checkout for a debug APK only")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    entries, errors = [], []
    selected = set()
    table = trims()
    levels = {}
    # Measure every currently bundled sound before any edits. This is diagnostic,
    # not automatic gain correction: intentional spectral and dynamic differences matter.
    for path in sorted(list(args.baseline.glob("*.wav")) +
                       list((args.root / "app/src/main/assets/sounds").glob("*.ogg"))):
        try:
            levels[path.stem] = measure(path)
        except (OSError, ValueError, subprocess.SubprocessError) as e:
            errors.append(f"{path.name}: measurement failed: {e}")
    (args.out / "current-levels.json").write_text(json.dumps(levels, indent=2) + "\n")
    with tempfile.TemporaryDirectory() as work:
        for sound, sid, author, title, start, length, hp, lp in WATER:
            if sound in selected:
                continue
            dest = args.out / f"{sound}.ogg"
            dest.unlink(missing_ok=True)
            try:
                originals = sorted(args.originals.glob(f"{sid}.*")) if args.originals else []
                if originals:
                    src = originals[0]
                    if src.suffix.lower() not in (".wav", ".flac", ".aif", ".aiff"):
                        raise ValueError("use a lossless original, or explicitly enable previews")
                    kind = "original supplied locally"
                elif args.download_previews:
                    src = preview(sid, author, args.cache or Path(work))
                    kind = "lossy public preview (audition only)"
                else:
                    raise ValueError("original missing")
                baseline = levels[sound]["lufs"]
                baseline_trim = table[sound]
                trim = 0.0 if sound == "wind" else baseline_trim
                target = playback_target(baseline, baseline_trim, trim)
                length = loop_length(src, start, length)
                data = master(src, start, length, hp, lp, target, dest)
                entries.append({"sound": sound, "id": sid, "author": author, "title": title,
                                "source": kind, "baseline_lufs": baseline, "target_lufs": target,
                                "trim_db": trim, "playback_lufs": round(data["lufs"] + trim, 1),
                                "sha256": hashlib.sha256(dest.read_bytes()).hexdigest(), **data})
                selected.add(sound)
                print(f"{sound}: mastered source {sid}, {data['seconds']:.1f}s", flush=True)
            except (OSError, ValueError, KeyError, subprocess.SubprocessError) as e:
                dest.unlink(missing_ok=True)
                errors.append(f"{sound} ({sid}): {e}")
                print(f"{sound} ({sid}): {e}", flush=True)
    (args.out / "candidate-report.json").write_text(json.dumps({"candidates": entries, "errors": errors}, indent=2) + "\n")
    if not entries:
        print("No field-recording candidates could be mastered. See candidate-report.json.")
        return 1
    if args.stage:
        stage(args.root, entries, args.out)
    print(f"Mastered {len(entries)} of {len(set(row[0] for row in WATER))} sounds. Listening still required.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
