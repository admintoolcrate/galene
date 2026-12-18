import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch, Mock

from master_originals import MANIFEST, inspect_original, verify_metadata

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
