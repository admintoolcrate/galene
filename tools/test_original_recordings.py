import json
from pathlib import Path
import tempfile
import subprocess
import hashlib
import unittest
from unittest.mock import patch, Mock

from master_originals import MANIFEST, PUBLIC_MANIFEST, inspect_original, verify_metadata, prepare, public_wav_links, source_url

class OriginalTest(unittest.TestCase):
    def setUp(self):
        self.c=json.loads(MANIFEST.read_text())["candidates"][0]

    def test_license_is_verified_not_assumed(self):
        meta={"id":self.c["id"],"username":self.c["author"],"duration":self.c["duration"],
              "license":"https://creativecommons.org/publicdomain/zero/1.0/"}
        verify_metadata(self.c,meta)
        with self.assertRaises(ValueError):
            verify_metadata(self.c,{**meta,"license":"https://creativecommons.org/licenses/by/4.0/"})
        with self.assertRaises(ValueError):
            verify_metadata(self.c,{**meta,"id":2})

    @patch("master_originals.subprocess.run")
    def test_reject_short_or_lossy_input(self, run):
        with tempfile.TemporaryDirectory() as work:
            path=Path(work)/"source.flac"
            path.write_bytes(b"fixture")
            def result(codec,duration,channels=2,rate=48000):
                return Mock(stdout=json.dumps({"streams":[{"codec_name":codec,"sample_rate":str(rate),"channels":channels}],
                    "format":{"duration":str(duration)}}))
            run.return_value=result("flac",self.c["duration"])
            self.assertEqual(inspect_original(self.c,path)["codec"],"flac")
            for bad in (result("vorbis",self.c["duration"]),result("flac",30),
                        result("flac",self.c["duration"],1),result("flac",self.c["duration"],44100)):
                run.return_value=bad
                with self.assertRaises(ValueError): inspect_original(self.c,path)

    def test_manifest_has_long_stereo_cuts(self):
        candidates=json.loads(MANIFEST.read_text())["candidates"]
        self.assertEqual({c["sound"] for c in candidates},{"sea","rain","waterfall","wind","train"})
        for c in candidates:
            self.assertGreaterEqual(c["loop"],45)
            self.assertLess(c["start"]+c["loop"]+6,c["duration"])
            self.assertLessEqual(c["target"]+c["trim"],-17.5)
            self.assertTrue(c["review"])

    def test_real_lossless_fixture_master(self):
        # Synthetic test signal checks the actual decoder/master/encoder chain.
        # It is never an approved field recording or committed sound asset.
        with tempfile.TemporaryDirectory() as work:
            root=Path(work)
            source=root/"fixture.wav"
            output=root/"master.ogg"
            subprocess.run(["ffmpeg","-v","error","-y","-f","lavfi","-i",
                "anoisesrc=color=pink:amplitude=0.25:seed=27:r=48000:d=56",
                "-f","lavfi","-i","anoisesrc=color=pink:amplitude=0.18:seed=72:r=48000:d=56",
                "-filter_complex","[0:a][1:a]amerge=inputs=2[a]","-map","[a]",
                "-c:a","pcm_s16le",str(source)],check=True,capture_output=True,timeout=60)
            c={**self.c,"format":"wav","duration":56,"start":1,"loop":48,
                "hp":45,"lp":10000,"target":-17.5,"trim":0,"surge":False}
            row=prepare(c,source,output)
            self.assertAlmostEqual(row["seconds"],48,delta=.2)
            self.assertLessEqual(row["dbtp"],-2)
            self.assertLessEqual(abs(row["balance_db"]),.5)
            self.assertLessEqual(abs(row["lufs"]+17.5),.5)
            self.assertEqual(row["sha256"],hashlib.sha256(output.read_bytes()).hexdigest())
            self.assertEqual(row["listening_status"],"not approved")

    def test_public_manifest_and_explicit_wav_link(self):
        rows=json.loads(PUBLIC_MANIFEST.read_text())["candidates"]
        self.assertEqual(len(rows),5)
        for c in rows:
            self.assertLess(c["start"]+c["loop"]+6,c["duration"])
            self.assertEqual(c["sample_rate"],48000)
            self.assertTrue(source_url(c).startswith("https://bigsoundbank.com/"))
            path=f"/UPLOAD/bwf-en/{c['id']:04d}.wav"
            body=f'<h1>{c["title"]}</h1><p>CC0 (public domain)</p><option value="{path}">WAV</option>'
            self.assertEqual(public_wav_links(c,body),["https://bigsoundbank.com"+path])
            for bad in (body.replace("CC0 (public domain)","CC BY"),body.replace(".wav",".mp3"),
                        body.replace(path,"/UPLOAD/bwf-en/9999.wav")):
                with self.assertRaises(ValueError): public_wav_links(c,bad)
