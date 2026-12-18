#!/usr/bin/env python3
"""Build a level-matched comparison pack. Never modifies the app's bundled assets."""
import argparse
import html
import json
from pathlib import Path
import re
import subprocess
import tempfile
import time
import urllib.request
from urllib.parse import urlparse

CANDIDATES = [
    ("sea", 578524, "SamsterBirdies", 15),
    ("rain", 687087, "deadrobotmusic", 20),
    ("rain", 768339, "ChrisDisk", 20),
    ("wind", 547922, "greysound", 30),
    ("waterfall", 321886, "nsmusic", 10),
    ("train", 341207, "Yoyodaman234", 2),
    ("train", 595828, "binxa", 60),
]
TARGET = -20
PEAK = -2
SECONDS = 30

def ffmpeg(*args):
    return subprocess.run(["ffmpeg", "-nostdin", "-hide_banner", "-y", *map(str, args)],
                          check=True, capture_output=True, text=True, timeout=90).stderr

def normalize(src, start, dst):
    common = ["-ss", start, "-i", src, "-vn", "-ac", 2, "-ar", 48000]
    cut = f"atrim=duration={SECONDS},asetpts=PTS-STARTPTS,"
    norm = f"loudnorm=I={TARGET}:TP={PEAK}:LRA=11"
    # Two passes: measure the excerpt, then use its measured properties.
    report = ffmpeg(*common, "-af", cut + norm + ":print_format=json", "-f", "null", "-")
    measured = json.loads(report[report.rfind("{"):report.rfind("}") + 1])
    if measured["input_i"] == "-inf":
        raise ValueError("silent source")
    params = ":".join(f"{key}={measured[field]}" for key, field in (
        ("measured_I", "input_i"), ("measured_TP", "input_tp"),
        ("measured_LRA", "input_lra"), ("measured_thresh", "input_thresh"),
        ("offset", "target_offset"),
    ))
    ffmpeg(*common, "-af", cut + norm + ":" + params + ":linear=true", "-c:a", "pcm_s16le", dst)
    check = ffmpeg("-i", dst, "-af", "ebur128=peak=true", "-f", "null", "-")
    level = float(re.findall(r"I:\s+(-?[\d.]+) LUFS", check)[-1])
    peak = float(re.findall(r"Peak:\s+(-?[\d.]+) dBFS", check)[-1])
    if abs(level - TARGET) > 1 or peak > PEAK + 0.3:
        raise ValueError(f"outside audition targets: {level} LUFS, {peak} dBTP")
    import wave
    with wave.open(str(dst)) as wav:
        if wav.getnframes() < (SECONDS - 0.1) * wav.getframerate():
            raise ValueError("source is shorter than the requested excerpt")
    return f"{level:.1f} LUFS / {peak:.1f} dBTP"

def preview(sound_id, author, temp):
    temp.mkdir(parents=True, exist_ok=True)
    for ext in (".ogg", ".mp3"):
        cached = temp / (str(sound_id) + ext)
        if cached.is_file() and cached.stat().st_size > 0:
            return cached
    errors = []
    for attempt in range(2):
        try:
            return download_preview(sound_id, author, temp)
        except (OSError, ValueError) as e:
            errors.append(str(e))
            if attempt == 0:
                time.sleep(2)
    raise ValueError(f"preview {sound_id} failed: {'; '.join(errors)}")

def download_preview(sound_id, author, temp):
    page = f"https://freesound.org/people/{author}/sounds/{sound_id}/"
    request = urllib.request.Request(page, headers={"User-Agent": "Galene audio audition (CC0 review)"})
    with urllib.request.urlopen(request, timeout=15) as response:
        body = html.unescape(response.read(4_000_000).decode("utf-8", errors="replace")).replace(r"\/", "/")
    # Select only the official CDN, matching this exact source ID.
    pattern = rf"https://(?:cdn|previews)\.freesound\.org/previews/\d+/{sound_id}_\d+-hq\.(?:ogg|mp3)"
    urls = sorted(set(re.findall(pattern, body)), key=lambda u: not u.endswith(".ogg"))
    if not urls:
        raise ValueError("public high-quality preview URL not present; supply the original instead")
    errors = []
    for url in urls:
        dest = temp / (str(sound_id) + Path(url).suffix)
        partial = dest.with_suffix(dest.suffix + ".part")
        deadline = time.monotonic() + 60
        try:
            with urllib.request.urlopen(url, timeout=15) as response, partial.open("wb") as out:
                if urlparse(response.geturl()).hostname not in ("cdn.freesound.org", "previews.freesound.org"):
                    raise ValueError("unexpected preview redirect")
                while chunk := response.read(64 * 1024):
                    if time.monotonic() > deadline:
                        raise TimeoutError("preview download exceeded 60 seconds")
                    out.write(chunk)
                    if out.tell() > 100_000_000:
                        raise ValueError("preview exceeds 100 MB")
            if partial.stat().st_size == 0:
                raise ValueError("empty preview")
            partial.replace(dest)
            return dest
        except (OSError, ValueError) as e:
            errors.append(str(e))
        finally:
            partial.unlink(missing_ok=True)
    raise ValueError(f"no usable preview: {'; '.join(errors)}")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--originals", type=Path)
    parser.add_argument("--download-previews", action="store_true")
    parser.add_argument("--cache", type=Path)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    rows = ["File | Source | Measured level | Status", "--- | --- | --- | ---"]
    failures = 0
    with tempfile.TemporaryDirectory() as work:
        jobs = [(s, None, None, 0) for s in dict.fromkeys(row[0] for row in CANDIDATES)] + CANDIDATES
        for sound, sound_id, author, start in jobs:
            name = f"{sound}-{sound_id}" if sound_id else f"{sound}-current"
            dst = args.out / (name + ".wav")
            dst.unlink(missing_ok=True)
            source = f"https://freesound.org/people/{author}/sounds/{sound_id}/" if sound_id else "Current synthesis"
            try:
                if sound_id is None:
                    src = args.baseline / (sound + ".wav")
                else:
                    originals = sorted(args.originals.glob(f"{sound_id}.*")) if args.originals else []
                    if originals:
                        src = originals[0]
                    elif args.download_previews:
                        src = preview(sound_id, author, args.cache or Path(work))
                        source += " (lossy preview)"
                    else:
                        raise ValueError("original missing")
                level = normalize(src, start, dst)
                rows.append(f"{dst.name} | {source} | {level} | Audition required")
            except (OSError, ValueError, subprocess.SubprocessError) as e:
                dst.unlink(missing_ok=True)
                failures += 1
                detail = (e.stderr or "").splitlines()[-1] if isinstance(e, subprocess.CalledProcessError) and e.stderr else str(e)
                rows.append(f"{name} | {source} | — | {detail.replace('|', '/').replace(chr(10), ' ')}")
    (args.out / "REPORT.md").write_text("\n".join(rows) + "\n", encoding="utf-8")
    print(f"Audition files: {len(jobs) - failures}/{len(jobs)}. See {args.out / 'REPORT.md'}")
    return int(failures > 0)

if __name__ == "__main__":
    raise SystemExit(main())
