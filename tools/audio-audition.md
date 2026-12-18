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
