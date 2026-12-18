#!/usr/bin/env python3
"""Measure the raw library and predict solo playback after the Kotlin per-source trims.

Run the existing writeSamples Gradle test first. No network or asset changes.
The measurement uses EBU R 128 and decoded true peak, not device SPL.
"""
import argparse
import json
import math
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
TABLE = ROOT / "app/src/main/java/cc/toolcrate/galene/sound/Loudness.kt"

def trims():
    result = {}
    for names, db in re.findall(r"((?:Sound\.\w+(?:,\s*)?)+)\s*->\s*(-?[\d.]+)f", TABLE.read_text()):
        for sound in re.findall(r"Sound\.(\w+)", names):
            result[sound.lower()] = float(db)
    if len(result) != 19 or any(not -7 <= db <= 0 for db in result.values()):
        raise ValueError("invalid or incomplete trim table")
    return result

def measure(path, db, soften_birds=False):
    # Match the 48 kHz one-pole blend in LoopSource, not an unrelated EQ.
    a = 1 - math.exp(-2 * math.pi * 2600 / 48000)
    b = 1 - a
    eq = f"aiir=z='{0.35 + 0.65*a} {-0.35*b}':p='1 {-b}':f=tf:r=d:n=0," if soften_birds else ""
    result = subprocess.run(["ffmpeg", "-nostdin", "-hide_banner", "-i", str(path),
        "-af", f"{eq}volume={db}dB,ebur128=peak=true", "-f", "null", "-"],
        check=True, capture_output=True, text=True, timeout=90).stderr
    return {"lufs": float(re.findall(r"I:\s+(-?[\d.]+) LUFS", result)[-1]),
            "dbtp": float(re.findall(r"Peak:\s+(-?[\d.]+) dBFS", result)[-1])}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--baseline", type=Path, default=ROOT / "app/build/sounds")
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    sources = {p.stem: p for p in args.baseline.glob("*.wav")}
    sources.update({p.stem: p for p in (ROOT / "app/src/main/assets/sounds").glob("*.ogg")})
    table = trims()
    if sources.get("wind") is not None and sources["wind"].suffix == ".ogg":
        table["wind"] = 0.0  # separately mastered field recording
    if set(sources) != set(table):
        raise ValueError(f"source mismatch: {set(sources) ^ set(table)}")
    rows = {}
    for sound, path in sorted(sources.items()):
        raw = measure(path, 0)
        predicted = measure(path, table[sound], soften_birds=sound == 'birds')
        rows[sound] = {"raw": raw, "trim_db": table[sound], "predicted_solo": predicted}
        print(f"{sound:10} {raw['lufs']:6.1f} -> {predicted['lufs']:6.1f} LUFS")
    def span(field):
        levels = [v[field]["lufs"] for v in rows.values()]
        return round(max(levels) - min(levels), 1)
    report = {"raw_span_db": span("raw"), "predicted_span_db": span("predicted_solo"), "sounds": rows}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(report, indent=2) + "\n")
    print(f"Raw span {report['raw_span_db']} dB; predicted {report['predicted_span_db']} dB")
    if report["predicted_span_db"] >= report["raw_span_db"]:
        raise ValueError("calibration does not reduce loudness spread")

if __name__ == "__main__":
    main()
