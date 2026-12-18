#!/usr/bin/env python3
"""Prepare long-loop candidates from authenticated originals, never public previews.

Local files are accepted only with the explicit --confirm-originals flag. Codec,
duration, sample rate and stereo are checked against the reviewed source manifest.
That does not prove a local file's provenance. The optional authenticated download
checks CC0 and identity at retrieval, and never forwards credentials on redirects.
No command in this module edits app assets, stages an APK or approves a recording.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import html
import re
import time
from html.parser import HTMLParser
import subprocess
import tempfile
import urllib.request
from urllib.parse import urlparse, urljoin

from refine_audio import master

MANIFEST = Path(__file__).with_name("original_recordings.json")
PUBLIC_MANIFEST = Path(__file__).with_name("public_recordings.json")
LIMIT = 400 * 1024 * 1024
OVERLAP = 6

def source_url(c):
    return c.get("url") or f"https://freesound.org/people/{c['author']}/sounds/{c['id']}/"

def sha(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()

class SafeRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        parsed = urlparse(newurl)
        if parsed.scheme != "https" or parsed.hostname not in (
                "freesound.org", "www.freesound.org", "cdn.freesound.org"):
            raise ValueError("unexpected Freesound download redirect")
        redirect = super().redirect_request(req, fp, code, msg, headers, newurl)
        if redirect is not None:
            redirect.remove_header("Authorization")
        return redirect

def verify_metadata(c, meta):
    if (meta.get("id") != c["id"] or meta.get("username") != c["author"]
            or meta.get("license", "").rstrip("/") not in (
                "https://creativecommons.org/publicdomain/zero/1.0",
                "http://creativecommons.org/publicdomain/zero/1.0")):
        raise ValueError("original identity or CC0 license not verified")
    if abs(float(meta["duration"]) - c["duration"]) > 1:
        raise ValueError("source duration changed; review manifest again")

def fetch(c, destination, token):
    opener = urllib.request.build_opener(SafeRedirect())
    base = f"https://freesound.org/apiv2/sounds/{c['id']}/"
    def request(url):
        return opener.open(urllib.request.Request(url, headers={
            "Authorization": "Bearer " + token, "User-Agent": "Galene original audio mastering"
        }), timeout=45)
    with request(base + "?fields=id,username,license,duration") as r:
        verify_metadata(c, json.loads(r.read(65536)))
    partial = destination.with_suffix(".part")
    try:
        with request(base + "download/") as response, partial.open("wb") as out:
            while chunk := response.read(1024 * 1024):
                out.write(chunk)
                if out.tell() > LIMIT:
                    raise ValueError("original exceeds download budget")
        inspect_original(c, partial)
        partial.replace(destination)
    finally:
        partial.unlink(missing_ok=True)

class PublicRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if not public_host(newurl):
            raise ValueError("unexpected public download redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)

def public_host(url):
    p = urlparse(url)
    return p.scheme == "https" and p.hostname in ("bigsoundbank.com", "www.bigsoundbank.com") and not p.username and not p.password

class PageText(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts = []
    def handle_data(self, data):
        self.parts.append(data)

def public_wav_links(c, body):
    """Only use lossless file URLs actually published on the verified source page.
    Never guess a CDN path, request a preview, defeat a challenge, or submit a form.
    """
    parsed = PageText()
    parsed.feed(body)
    words = " ".join(" ".join(parsed.parts).split())
    if not re.search(r"CC0\s*\(public domain\)", words, re.I):
        raise ValueError("source page no longer explicitly labels the sound CC0")
    if c["title"].casefold() not in words.casefold():
        raise ValueError("source page title does not match the reviewed candidate")
    pattern = r"(?:(?:https://(?:www\.)?bigsoundbank\.com)?/)?UPLOAD/[A-Za-z0-9/_-]+\.wav\b"
    urls = []
    for match in re.findall(pattern, html.unescape(body).replace(r"\/", "/"), re.I):
        url = urljoin(source_url(c), match)
        if public_host(url) and Path(urlparse(url).path).stem.isdigit() and int(Path(urlparse(url).path).stem) == c["id"]:
            if url not in urls:
                urls.append(url)
    if not urls:
        raise ValueError("no published WAV link; use the site's normal WAV download and local intake")
    return urls

def fetch_public(c, destination):
    opener = urllib.request.build_opener(PublicRedirect())
    def request(url):
        if not public_host(url):
            raise ValueError("invalid public source host")
        return opener.open(urllib.request.Request(url, headers={
            "User-Agent": "Galene open-source audio mastering (one-time candidate review)"
        }), timeout=45)
    with request(source_url(c)) as response:
        if not public_host(response.geturl()):
            raise ValueError("unexpected source page redirect")
        body = response.read(4_000_000).decode("utf-8", errors="replace")
    links = public_wav_links(c, body)
    partial = destination.with_suffix(".part")
    # One public download attempt per sound; do not hammer the creator's server.
    try:
        deadline = time.monotonic() + 180
        with request(links[0]) as response, partial.open("wb") as out:
            while chunk := response.read(1024 * 1024):
                if time.monotonic() > deadline:
                    raise TimeoutError("public download timed out")
                out.write(chunk)
                if out.tell() > LIMIT:
                    raise ValueError("original exceeds download budget")
        inspect_original(c, partial)
        partial.replace(destination)
    finally:
        partial.unlink(missing_ok=True)

def inspect_original(c, path):
    if path.stat().st_size > LIMIT:
        raise ValueError("original exceeds size budget")
    raw = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "a:0",
        "-show_entries", "stream=codec_name,channels,sample_rate:format=duration",
        "-of", "json", str(path)], capture_output=True, text=True, check=True, timeout=30)
    info = json.loads(raw.stdout)
    stream = info["streams"][0]
    codec = stream["codec_name"]
    if not (codec == "flac" if c["format"] == "flac" else codec.startswith("pcm_")):
        raise ValueError("not the expected lossless original codec")
    duration = float(info["format"]["duration"])
    if abs(duration - c["duration"]) > 1:
        raise ValueError("duration does not match the full original")
    if int(stream["sample_rate"]) != c["sample_rate"] or stream["channels"] != 2:
        raise ValueError("sample rate or channels do not match original")
    if c["loop"] < 45 or c["start"] < 0 or c["start"] + c["loop"] + OVERLAP + .1 > duration:
        raise ValueError("not enough material for a long loop and overlap")
    return {"codec": codec, "seconds": duration, "sample_rate": int(stream["sample_rate"]), "channels": 2}

def prepare(c, path, dest):
    details = inspect_original(c, path)
    with tempfile.TemporaryDirectory() as work:
        crop = Path(work) / "crop.wav"
        subprocess.run(["ffmpeg","-nostdin","-v","error","-y","-ss",str(c["start"]),
            "-i",str(path),"-t",str(c["loop"] + OVERLAP),"-af",
            f"highpass=f={c['hp']}:p=2,lowpass=f={c['lp']}:p=2",
            "-ac","2","-ar","48000","-c:a","pcm_f32le",str(crop)],
            check=True, capture_output=True, timeout=120)
        before, after = master(crop, dest, c["target"], surge=c["surge"], excerpt=True)
    if after["seconds"] < c["loop"] - .2:
        raise ValueError("master shorter than intended loop")
    if abs(after["lufs"] - c["target"]) > .5:
        raise ValueError("master outside stricter original loudness target")
    return {"sound":c["sound"], "id":c["id"], "author":c["author"], "title":c["title"],
            "source_url":source_url(c), "license":"CC0-1.0", "original":details,
            "original_sha256":sha(path), "sha256":sha(dest), "cut_start":c["start"],
            "target_lufs":c["target"],"trim_db":c["trim"],
            "playback_lufs":round(after["lufs"]+c["trim"],1),"before":before,**after,
            "listening_status":"not approved","review":c["review"]}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--originals",type=Path,required=True)
    parser.add_argument("--out",type=Path,required=True)
    parser.add_argument("--provider",choices=("freesound","bigsoundbank"),default="freesound")
    parser.add_argument("--fetch",action="store_true",help="retrieve full originals from the selected provider")
    parser.add_argument("--confirm-originals",action="store_true",help="confirm local input files came directly from the credited source")
    parser.add_argument("--sound",choices=("sea","rain","waterfall","wind","train"))
    parser.add_argument("--start",type=float,help="override cut start for a single selected sound")
    a=parser.parse_args()
    if a.start is not None and not a.sound:
        parser.error("--start requires --sound")
    token=os.environ.get("FREESOUND_ACCESS_TOKEN") if a.fetch and a.provider=="freesound" else None
    if a.fetch and a.provider=="freesound" and not token:
        parser.error("--fetch requires FREESOUND_ACCESS_TOKEN in the environment")
    if not a.fetch and not a.confirm_originals:
        parser.error("confirm provenance of local originals with --confirm-originals")
    # Keep outputs separate from tracked app audio.
    app=Path(__file__).resolve().parents[1]/"app"
    if a.out.resolve().is_relative_to(app.resolve()) or a.originals.resolve().is_relative_to(app.resolve()):
        parser.error("use directories outside app/")
    a.originals.mkdir(parents=True,exist_ok=True)
    a.out.mkdir(parents=True,exist_ok=True)
    manifest = PUBLIC_MANIFEST if a.provider=="bigsoundbank" else MANIFEST
    candidates=json.loads(manifest.read_text())["candidates"]
    entries=[]; errors=[]
    for c in candidates:
        if a.sound and c["sound"]!=a.sound: continue
        if a.start is not None: c["start"]=a.start
        src=a.originals/f"{c['id']}.{c['format']}"
        dest=a.out/f"{c['sound']}.ogg"
        dest.unlink(missing_ok=True)
        try:
            if a.fetch:
                if a.provider=="bigsoundbank": fetch_public(c,src)
                else: fetch(c,src,token)
            row=prepare(c,src,dest)
            row["provider"]=a.provider
            row["provenance"]=("public source WAV download" if a.provider=="bigsoundbank" else "authenticated original download") if a.fetch else "operator-confirmed original"
            entries.append(row)
            print(c["sound"],row["seconds"],row["playback_lufs"],row["dbtp"],flush=True)
        except (OSError,ValueError,KeyError,IndexError,subprocess.SubprocessError) as e:
            dest.unlink(missing_ok=True)
            errors.append({"sound":c["sound"],"error":type(e).__name__+": "+str(e)})
    (a.out/"original-candidate-report.json").write_text(json.dumps({"candidates":entries,"errors":errors},indent=2)+"\n")
    for e in errors: print(e["sound"]+": "+e["error"])
    return int(bool(errors))

if __name__=="__main__": raise SystemExit(main())
