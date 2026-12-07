# Galene

Steady noise and nature sounds for focus and sleep. A free noise machine for Android, in the ToolCrate family
with Stagira, Lyceum, Telos and Kairos. Website: https://galene.toolcrate.cc

- Five colours of noise (white, pink, brown, blue, violet) and eight sounds of nature. Sea, rain,
  wind and bubbles are made live on the phone from random numbers, so they never loop; brook,
  birds, crickets and fire are CC0 recordings from Freesound, bundled and looped without a seam
  (`tools/prepare_recordings.py`; credits in the app's About). Every sound at the same loudness,
  crossfading when you switch.
- Plays with the screen locked; play, pause, stop and next sound in the notification and on the lock
  screen. Pauses when headphones come out or a call comes in.
- A sleep timer (15 to 90 minutes) that counts only while playing and fades out at the end.
- No ads, no accounts. Everything stays on your phone. No internet permission at all.

Galene (γαλήνη) is the ancient Greek word for a calm sea.

## The family

Galene is one of five quiet, private Android apps from [ToolCrate](https://toolcrate.cc/other-crates.html),
with the same look and the same promise: free, no ads, no accounts. The others:

- [Stagira](https://stagira.toolcrate.cc), a habit tracker
- [Lyceum](https://lyceum.toolcrate.cc), a daily journal
- [Telos](https://telos.toolcrate.cc), tasks and goals
- [Kairos](https://kairos.toolcrate.cc), calm tools for urges and panic

## Build

```sh
./gradlew assembleDebug testDebugUnitTest
```

Kotlin, Jetpack Compose (Material 3), DataStore, AndroidX Media. Min SDK 26, target 36.
Conventions are in `CLAUDE.md`; releasing is in `docs/play-store/RELEASE.md`.

Fonts: EB Garamond and Inter, SIL Open Font License 1.1 (`third_party/`).
