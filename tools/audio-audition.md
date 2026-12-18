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

## Playback loudness calibration

The `current-levels.json` artifact from run 50220684390 measured all 19 raw sounds
before the bass-shelf change in #38. The range was -20.6 LUFS (wind) to -10.7 LUFS
(blue and violet), a 9.9 dB spread. Fixed attenuation in Loudness.kt is based on a
-17.5 LUFS ceiling for the louder sounds: no quiet source is boosted, and the original
spectra and transients are preserved. User gain percentages, preset data, tone and the
transport envelope remain separate. The four sources retuned in #38 (sea, rain, wind,
waterfall) are left untrimmed until new measurements exist. This table is the actual
pre-#38 reference; the last column is calculated, not a new output measurement.

| Sound | Reference LUFS | Trim dB | Estimated LUFS |
| --- | ---: | ---: | ---: |
| White | -10.9 | -6.6 | -17.5 |
| Pink | -14.4 | -3.1 | -17.5 |
| Brown | -15.6 | -1.9 | -17.5 |
| Blue | -10.7 | -6.8 | -17.5 |
| Violet | -10.7 | -6.8 | -17.5 |
| Sea | -18.4 | 0 | remeasure |
| Rain | -17.4 | 0 | remeasure |
| Wind | -20.6 | 0 | remeasure |
| Brook | -13.4 | -4.1 | -17.5 |
| Birds | -11.1 | -6.4 | -17.5 |
| Crickets | -12.3 | -5.2 | -17.5 |
| Fire | -12.6 | -4.9 | -17.5 |
| Bubbles | -17.1 | -0.4 | -17.5 |
| Waterfall | -18.1 | 0 | remeasure |
| Thunder | -17.8 | 0 | -17.8 |
| Chimes | -13.4 | -4.1 | -17.5 |
| Leaves | -13.9 | -3.6 | -17.5 |
| Train | -16.1 | -1.4 | -17.5 |
| Fan | -19.6 | 0 | -19.6 |

The Loudness audit workflow renders the current sources and uses ffmpeg to measure raw
and fixed-trim solo signals; tests independently check that Mixer applies the same
trim. This is a relative digital loudness audit, not a device SPL or a subjective
listening test. Any replacement recording needs its own calibration.

## Follow-up audit and expanded recording audition

The completed #39 audit ([run 50222496518](https://github.com/admintoolcrate/galene/actions/runs/50222496518))
measured the post-#38 raw spread at 9.2 dB and the predicted calibrated spread at 3.5 dB.
New raw measurements: rain -16.4, sea -16.9, waterfall -17.0, wind -19.9 LUFS.
Trim rain by 1.1 dB, sea by 0.6 dB and waterfall by 0.5 dB. Wind stays unchanged.
The expected spread becomes 2.4 dB, subject to the next audit. No source is boosted.

The debug-only recording audition now attempts five sounds, adding wind and night train,
with alternative CC0 recordings for rain and train. It retries transient downloads, reuses
completed previews within the job and permits a shorter loop if there is at least 30 seconds
plus overlap available. The preview master compensates for the current Kotlin source trim so
that the trim is not applied twice. Source IDs, final duration, raw and post-trim loudness,
and failed attempts are recorded in the JSON report. Candidate selection is a technical
fallback, not a judgment of audible quality: review especially wind noise, birds, voices,
announcements and train rhythms before approving an original. The existing artifact names
are retained for compatibility. No production recording is added by this tooling.

The #40 audit (run 50223064084) passed: 9.2 dB raw spread, 2.4 dB predicted after trims. All 19 sources were measured; device listening remains required.

## Verified remaster pass

`tools/refine_audio.py` was run locally on the actual long preview masters and earlier complete comparison WAVs. Results: sea LRA 11.8 → 8.6 LU, balance +2.75 → +0.09 dB; waterfall balance -4.45 → -0.01 dB. Rain, wind, train are 24-second loops of audition excerpts with six-second overlaps. All five encoded files met ±0.5 dB channel balance, -2 dBTP ceiling, <2 MB and within 1 LU of raw target. The workflow reuses the known artifacts, avoiding the failed network downloads. Excerpts are not original masters and remain for audition only. Birds in the normal app receives gentle 65% low-pass blend at 2600 Hz; its calibrated trim is adjusted from -6.4 to -3.2 dB based on measured filtered -14.3 LUFS. The audit models that exact filter. Listening approval is not implied by these objective measurements.

## Actual playback acceptance

The refined preview build from run 50226343081 succeeded. Independent ZIP extraction verified all five candidate SHA-256 hashes against the APK's bundled assets. The new playback QA pipeline feeds FFmpeg-decoded PCM to the actual Kotlin renderer, using runtime seam repair, source processing, mixer trims, tone, balance and peak control. Reports cover 34 renders (19 solo sounds, eight presets, seven controls), check sample/true peaks, a 5 dB solo spread limit and control invariants, and run in the ordinary and preview workflows. The source-only loudness audit is retained for diagnosis. This is a digital signal test, not headphone listening or an Android MediaCodec measurement. The new results are pending CI.

## Multi-session wind correction (after #45)

The first actual mixer audit found a failure, not a mere measurement disagreement: ordinary wind
seed 317 was -11.4 LUFS while the original seed 5 source was -19.9 LUFS. The isolated field
preview passed all 34 renders (3.0 dB solo spread). A local independent Kotlin reproduction of
WindSource and its DSP dependencies, rendered for 30 s at seven deterministic seeds after 1 s
settling, and measured with FFmpeg EBU R 128, produced the following results. Revised values
include the proposed fixed -4.5 dB synthesizer trim by subtraction; these are not the new CI results.

| Seed | Original raw LUFS | Revised raw LUFS | Revised estimated playback LUFS |
| --- | ---: | ---: | ---: |
| 5 | -19.9 | -15.7 | -20.2 |
| 9 | -13.7 | -13.7 | -18.2 |
| 17 | -12.2 | -13.0 | -17.5 |
| 42 | -13.3 | -13.4 | -17.9 |
| 317 | -11.4 | -12.7 | -17.2 |
| 913 | -16.6 | -14.8 | -19.3 |
| 1729 | -13.3 | -13.5 | -18.0 |

Restrict gust amplitude from 0.15–1.0 to 0.40–0.76 and leave filter architecture and raw gain
unchanged. The observed raw loudness range (LRA) went from 8.1–12.5 LU to 2.5–4.8 LU across
those 30-second samples. Apply a fixed trim only when wind is synthesized, never to the
already mastered wind recording. The actual mixer audit now renders 40 cases, with six extra
wind sessions and an independent 4 dB session-spread gate. The 5 dB library gate includes all
variants. Preset voices use independent deterministic seeds. Both workflows export first 15 s
of each non-silent actual mixer render as lossless FLAC (16-bit, no further normalization).
New integrated measurements and physical listening remain necessary before release.

## Follow-up results and originals

The #46 ordinary and refined preview actual mixer audits both passed all 40 renders: 3.0 dB and 3.2 dB solo spread respectively. The original source intake is documented in `tools/original-recordings.md`; full originals require authenticated retrieval or explicitly confirmed local inputs. This is separate from preview processing and cannot change the app assets. Release builds now gate signing on the actual mixer QA.
