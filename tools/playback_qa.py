#!/usr/bin/env python3
"""Offline end-to-end mixer acceptance checks for ordinary and audition builds."""
import argparse
import hashlib
import json
import math
from pathlib import Path
import re
import subprocess
import zipfile
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app"
BUILD = APP / "build/audio-qa"
ASSETS = APP / "src/main/assets/sounds"

def ff(*args):
    return subprocess.run(["ffmpeg", "-nostdin", "-hide_banner", "-y", *map(str,args)],
        check=True, capture_output=True, timeout=120)

def prepare():
    directory = BUILD / "input"
    directory.mkdir(parents=True, exist_ok=True)
    for old in directory.glob("*.pcm"): old.unlink()
    render = BUILD / "render"
    if render.exists():
        for old in render.glob("*.f32"): old.unlink()
    for path in sorted(ASSETS.glob("*.ogg")):
        ff("-i", path, "-ac", 2, "-ar", 48000, "-f", "s16le", directory / (path.stem + ".pcm"))

def measure(path):
    x = np.fromfile(path, dtype="<f4").reshape(-1, 2)
    if not len(x) or not np.isfinite(x).all():
        raise ValueError(f"{path}: missing or non-finite signal")
    rms = np.sqrt(np.mean(x.astype(np.float64)**2, axis=0))
    report = {"seconds":round(len(x)/48000,2), "sample_peak":float(np.max(np.abs(x))),
        "channel_rms":rms.tolist()}
    if report["sample_peak"] == 0:
        report.update(lufs=None, dbtp=None, lra=None)
        return report
    log = ff("-f","f32le","-ar",48000,"-ac",2,"-i",path,
             "-af","ebur128=peak=true","-f","null","-").stderr.decode()
    def last(pattern):
        result = re.findall(pattern,log)[-1]
        value = float(result)
        return value if math.isfinite(value) else None
    report.update(lufs=last(r"I:\s+(-?[\d.]+) LUFS"),
        dbtp=last(r"Peak:\s+(-?[\d.]+) dBFS"),
        lra=last(r"LRA:\s+([\d.]+) LU"))
    if min(rms)>0: report["balance_db"]=round(float(20*np.log10(rms[0]/rms[1])),2)
    return report

def check():
    rows = {p.stem:measure(p) for p in sorted((BUILD/"render").glob("*.f32"))}
    failures=[]
    wind_keys={f"wind-seed-{seed}" for seed in (5,9,17,42,913,1729)}
    solos={k:v for k,v in rows.items() if k.startswith("solo-")}
    presets={k:v for k,v in rows.items() if k.startswith("preset-")}
    expected={"tone-original","tone-soft","tone-deep","muted","balance-left","balance-right","half-volume"}
    if len(solos)!=19 or len(presets)!=8 or not (expected | wind_keys) <= rows.keys():
        failures.append("expected 19 solos, eight presets, seven controls and six wind variants")
    for name,r in rows.items():
        if r["sample_peak"]>=1: failures.append(f"{name}: clipped sample")
        # A reconstructed true peak over full scale is a separate failure from sample clipping.
        if r["dbtp"] is not None and r["dbtp"]>0: failures.append(f"{name}: true peak above 0 dBTP")
        if name!="muted" and r["lufs"] is None: failures.append(f"{name}: unintended silence")
    variants={k:rows[k] for k in sorted(wind_keys) if k in rows}
    levels=[r["lufs"] for r in list(solos.values()) + list(variants.values()) if r["lufs"] is not None]
    wind_levels=[r["lufs"] for r in [solos.get("solo-wind", {})] + list(variants.values()) if r.get("lufs") is not None]
    wind_span=round(max(wind_levels)-min(wind_levels),1) if wind_levels else None
    if wind_span is None or wind_span>4: failures.append(f"wind session loudness span {wind_span}: exceeds 4 dB")
    span=round(max(levels)-min(levels),1) if levels else None
    if span is None or span>5: failures.append(f"solo loudness span {span}: exceeds 5 dB")
    if expected <= rows.keys():
        if rows["muted"]["sample_peak"]!=0: failures.append("mute leaked audio")
        if rows["balance-left"]["channel_rms"][1]!=0 or rows["balance-right"]["channel_rms"][0]!=0:
            failures.append("full stereo balance leaked into opposite channel")
        t=[rows[k]["lufs"] for k in ("tone-original","tone-soft","tone-deep")]
        if not (None not in t and t[0]>t[1]>t[2]): failures.append("tone profiles not progressively softer")
        half=rows["half-volume"]["lufs"]
        if half is None or t[0] is None or abs((t[0]-half)-6.02)>.3:
            failures.append("half-volume gain differs from -6 dB")
    report={"solo_span_db":span,"wind_session_span_db":wind_span,"render_count":len(rows),"failures":failures,"sounds":rows}
    (BUILD/"report.json").write_text(json.dumps(report,indent=2)+"\n")
    for name,r in rows.items(): print(name,r["lufs"],r["dbtp"])
    print(f"Actual mixer: {len(rows)} renders, solo span {span} dB, {len(failures)} failures")
    print(f"Wind across sessions: {wind_span} dB")
    for error in failures: print(error)
    return int(bool(failures))

def listening_pack():
    """Export the exact calibrated playback, not independently normalized source files."""
    output = BUILD / "listening"
    output.mkdir(parents=True, exist_ok=True)
    for old in output.glob("*.flac"): old.unlink()
    for path in sorted((BUILD/"render").glob("*.f32")):
        if path.stem == "muted": continue
        ff("-f","f32le","-ar",48000,"-ac",2,"-i",path,"-t",15,
           "-c:a","flac","-sample_fmt","s16",output/(path.stem+".flac"))
    (output/"README.txt").write_text(
        "Actual Kotlin mixer output at its calibrated digital playback level.\n"
        "First 15 seconds of each render (shorter for control checks).\n"
        "No additional loudness normalization. Start at a low device volume.\n"
        "Digital samples only; no physical speaker/headphone listening is implied.\n")
    report=BUILD/"report.json"
    if report.is_file(): (output/"report.json").write_bytes(report.read_bytes())
    return 0

def verify_apk(apk, report):
    candidates=json.loads(report.read_text())["candidates"]
    if len(candidates)!=5: raise ValueError("expected five refined masters")
    with zipfile.ZipFile(apk) as z:
        for c in candidates:
            name=f"assets/sounds/{c['sound']}.ogg"
            actual=hashlib.sha256(z.read(name)).hexdigest()
            if actual!=c["sha256"]: raise ValueError(f"APK master hash mismatch: {name}")
            print(f"{name}: SHA-256 verified")
    return 0

def main():
    p=argparse.ArgumentParser()
    p.add_argument("action",choices=("prepare","check","listening-pack","verify-apk"))
    p.add_argument("--apk",type=Path)
    p.add_argument("--masters",type=Path)
    a=p.parse_args()
    if a.action=="prepare": prepare(); return 0
    if a.action=="check": return check()
    if a.action=="listening-pack": return listening_pack()
    return verify_apk(a.apk,a.masters)
if __name__=="__main__": raise SystemExit(main())
