#!/usr/bin/env python3
"""Stage the five verified public-source masters in a disposable debug checkout."""
import argparse
import hashlib
import json
from pathlib import Path
from stage_recorded_water import stage

# Pin the exact original and mastered bytes verified in run 50230520943.
PINS = {
    "sea": ("2cd71e663070e2a40a70a6c79a032db3e6c3194d819e0c0728ac9a26ce676db8", "4ee9f55535357db241637e19461bbe073006022ebe533b43e606036b4e0f45c1"),
    "rain": ("66ed2534bdde6c399426e568ce8f82c680d7644d19a7fcd4b73cd3fb3a4a07c8", "01a7a199e8dea4663ab6a9d4265d72895929bc07aaea3603e66ade2e21928a2e"),
    "waterfall": ("9ede48c4477f7540317f3576ec6b380eeeb1ca44cae664c4179d00522a877e3c", "709fd70fae26ae875785c3a16a05e3670b958ae5294cefbea96f77caea67c1e5"),
    "wind": ("0977950ade4efe3c1a975c4c7c983b1487bfeb4adb456895e4d0b637ba81373b", "55253c43d8dac056f9861667f29d00bf81f062870a120c5a554d6cdc0c36a581"),
    "train": ("507d110c800cfac0e673f7c0cd14df956e746cfaaef087ffc0893dc9b77a0561", "f180d6d68eefedc14dbc6f9fcf3df3a188fc44fcabd2e950715365c683163473"),
}

def verified_entries(directory):
    report = json.loads((directory / "original-candidate-report.json").read_text())
    rows = report["candidates"]
    if report["errors"] or len(rows) != len(PINS) or {r["sound"] for r in rows} != PINS.keys():
        raise ValueError("incomplete candidate report")
    manifest = json.loads(Path(__file__).with_name("public_recordings.json").read_text())
    candidates = {c["sound"]: c for c in manifest["candidates"]}
    for r in rows:
        c = candidates[r["sound"]]
        for field in ("id", "title", "author"):
            if r[field] != c[field]:
                raise ValueError("candidate identity mismatch")
        if r["source_url"] != c["url"] or r["license"] != "CC0-1.0" or r["provider"] != "bigsoundbank":
            raise ValueError("candidate provenance mismatch")
        if (r["original_sha256"], r["sha256"]) != PINS[r["sound"]]:
            raise ValueError("candidate hash differs from verified report")
        path = directory / (r["sound"] + ".ogg")
        if hashlib.sha256(path.read_bytes()).hexdigest() != r["sha256"]:
            raise ValueError("master file hash mismatch")
        if not (45 <= r["seconds"] <= 120 and abs(r["seconds"] - c["loop"]) <= .2
                and r["dbtp"] <= -2 and abs(r["balance_db"]) <= .5
                and abs(r["lufs"] - c["target"]) <= .5
                and path.stat().st_size == r["bytes"] < 2_000_000):
            raise ValueError("candidate outside mastering gates")
    return rows

if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--masters", type=Path, required=True)
    p.add_argument("--root", type=Path, default=Path("."))
    p.add_argument("--stage", action="store_true", help="modify disposable checkout only")
    a = p.parse_args()
    rows = verified_entries(a.masters)
    if a.stage:
        stage(a.root, rows, a.masters, suffix="fieldpreview", name="Galene Field Preview")
    print("All five original-source master hashes and metadata verified.")
