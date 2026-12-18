# Field-recording audition

These are candidates, not approved assets. Each source page displayed CC0 on 18 Dec 2026.
Compare the existing procedural version with the field recording at a matched listening level.
Reject distracting voices, traffic, clipping, wind on the microphone, repeated obvious events,
harsh high frequencies and unnatural stereo. Use the lossless original for final mastering;
Freesound's lossy preview is only for selection. Retain the sound keys and original author credits.

| Sound | Candidate | Source | First listening window |
| --- | --- | --- | --- |
| Sea | Calm ocean waves — SamsterBirdies | https://freesound.org/people/SamsterBirdies/sounds/578524/ | 15–45 s |
| Rain | Tahoe Rain 1 — deadrobotmusic | https://freesound.org/people/deadrobotmusic/sounds/687087/ | 20–50 s |
| Rain (alternative) | Rain_Stereo_Mix — ChrisDisk | https://freesound.org/people/ChrisDisk/sounds/768339/ | 20–50 s |
| Wind | Clark's Tower Ambience 4 RX.flac — greysound | https://freesound.org/people/greysound/sounds/547922/ | 30–60 s; check distant birds |
| Waterfall | Waterfall — nsmusic | https://freesound.org/people/nsmusic/sounds/321886/ | 10–40 s |
| Night train | train interior ambience 2a — Yoyodaman234 | https://freesound.org/people/Yoyodaman234/sounds/341207/ | 2–32 s; short source, seek longer if accepted |
| Night train (alternative) | Ambience inside Train — binxa | https://freesound.org/people/binxa/sounds/595828/ | 60–90 s; reject speech/announcements |

## Generate comparison files

Run `./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.sound.NatureSourcesTest.writeSamples'`.
Then `python3 tools/audio_audition.py --download-previews --baseline app/build/sounds --out build/audio-audition`.
Alternatively place downloaded originals named by sound ID (e.g. `578524.flac`) under a local folder
and pass `--originals /path/to/folder`; no login or token is needed by the script.
The script writes 30-second stereo WAV comparisons, targeting -20 LUFS with -2 dBTP headroom.
No files are written to app assets. Preview availability is not guaranteed; failures are reported.
Listen at a fixed device volume. Choose a natural clean stretch, then master that original with
the preparation pipeline, verify encoded true peak, loop seam, size and loudness, and update the
credits and documentation only once the final file is selected.

## Try recorded water on a phone

The Audio audition workflow now also attempts to master the verified CC0 sea, rain and waterfall
sources as long loops (100, 100 and 48 seconds before the final codec-seam trim). It measures
all 19 current sounds with EBU R 128 and matches each candidate to the procedural baseline,
capped at -16 LUFS, with a six-second overlap, peak headroom and a 2 MB per-file budget.
It uploads `galene-recorded-water-masters` (OGGs and JSON measurements) and, if at least one
candidate succeeds, `galene-recorded-water-preview` (a debug APK). The JSON identifies exactly
which sounds were replaced. The preview has its own package ID, `cc.toolcrate.galene.audition`,
and launcher label, so it can be installed alongside the original. No generated assets or source
changes are committed by the workflow. No preview audio is approved for release.

To use lossless originals instead, copy a clean checkout and run
`python3 tools/stage_recorded_water.py --baseline app/build/sounds --originals /path/to/originals --out build/recorded-water --stage`,
then `./gradlew assembleDebug`. Only run the staging command in a disposable checkout.
If a source is unavailable or fails the mastering checks, its procedural version remains in the APK.
Compare the recorded and procedural builds at the same system volume and with Original tone.
Listen for realism, distracting details, abrupt transients, obvious repetition, and loop joins;
check playback in mixes and the file size. Select and master lossless originals before any production change.

## First measured comparison (18 December 2026)

[Actions run 50219416673](https://github.com/admintoolcrate/galene/actions/runs/50219416673)
produced all 12 30-second stereo WAVs (five current synths and seven field candidates).
Their measured integrated loudness ranges from -20.5 to -19.7 LUFS, with true peaks at or
below -2 dBTP. The previews were downloaded and level-matched successfully; listening has
not been done. Welch power spectra (8192-sample Hann windows, stereo mean, 50% overlap):

| Sound | Current energy below 250 Hz | Field candidate energy below 250 Hz | Current 250–2000 Hz | Candidate 250–2000 Hz |
| --- | ---: | ---: | ---: | ---: |
| Sea | 83.4% | 12.5% | 16.3% | 72.5% |
| Rain | 70.8% | 10.5% / 74.3% | 27.8% | 49.9% / 20.4% |
| Wind | 50.6% | 6.6% | 48.7% | 80.5% |
| Waterfall | 83.5% | 4.1% | 16.2% | 68.9% |
| Night train | 84.8% | 86.4% / 50.8% | 15.0% | 11.9% / 47.7% |

These are comparisons of particular excerpts, not a universal definition of natural sound.
Rather than copying the bright candidate's spectrum, apply partial low-frequency relief
only to the four water and wind synths. A numerical simulation on the audition WAVs
suggests bass shares of about 56%, 44%, 32% and 57% for sea, rain, wind and waterfall.
Gain compensation is conservative; actual generated-source RMS, stereo and peak checks
remain the responsibility of CI. The train is unchanged because one of its references closely
matches its existing spectrum. These changes do not replace listening or the recorded-water preview.
