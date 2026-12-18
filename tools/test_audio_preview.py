"""Offline regression tests for field audition helpers."""
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch, Mock

from audio_audition import preview
from stage_recorded_water import loop_length, playback_target

class PreviewTest(unittest.TestCase):
    def test_completed_download_is_reused(self):
        with tempfile.TemporaryDirectory() as work:
            path = Path(work) / "42.ogg"
            path.write_bytes(b"test")
            with patch("audio_audition.download_preview") as download:
                self.assertEqual(preview(42, "author", Path(work)), path)
                download.assert_not_called()

    def test_transient_error_retries(self):
        with tempfile.TemporaryDirectory() as work:
            path = Path(work) / "42.ogg"
            with patch("audio_audition.download_preview", side_effect=[TimeoutError(), path]) as download:
                with patch("audio_audition.time.sleep"):
                    self.assertEqual(preview(42, "author", Path(work)), path)
                self.assertEqual(download.call_count, 2)

    def test_partial_download_not_reused(self):
        with tempfile.TemporaryDirectory() as work:
            path = Path(work) / "42.ogg"
            path.with_suffix(".ogg.part").write_bytes(b"partial")
            with patch("audio_audition.download_preview", return_value=path) as download:
                self.assertEqual(preview(42, "author", Path(work)), path)
                download.assert_called_once()

    @patch("stage_recorded_water.subprocess.run")
    def test_loop_duration_reserves_crossfade(self, run):
        run.return_value = Mock(stdout="76.0\n")
        self.assertEqual(loop_length(Path("rain.wav"), 20, 100), 49)
        with self.assertRaises(ValueError):
            loop_length(Path("rain.wav"), 45, 100)

    def test_master_target_accounts_for_mixer_trim(self):
        self.assertAlmostEqual(playback_target(-16.4, -1.1), -16.4)
        self.assertAlmostEqual(playback_target(-16.1, -1.4) - 1.4, -17.5)
        self.assertAlmostEqual(playback_target(-19.9, 0), -19.9)
        self.assertAlmostEqual(playback_target(-15.7, -4.5, 0), -20.2)

if __name__ == "__main__":
    unittest.main()
