# Galene

Noise that never loops. A free noise machine for Android, in the ToolCrate family
with Stagira, Lyceum, Telos and Kairos. Website: https://galene.toolcrate.cc

- Nineteen sounds in five groups: Noise (white, pink, brown, blue, violet), Water (sea, rain,
  brook, bubbles, waterfall), Weather (wind, thunder), Outdoors (birds, crickets, wind chimes, leaves)
  and Indoors (fire, a night train, a fan). All but four are made live on the phone from random numbers, so
  they never loop; brook, birds, crickets and fire are CC0 recordings from Freesound, bundled
  and looped without a seam (`tools/prepare_recordings.py`; credits in the app's About). Sounds
  crossfade when you switch. Stereo peak control keeps loud transients within range.
- Mix them: up to four sounds at once, any together, each at its own level. Eight ready-made
  mixes (Fussy baby, Deep focus, Rainy night, …) play with one tap; save your own beside them. Use the fixed transport, immediate volume and timer, category filters and one-shot Replace mix selection. Brighter and Deeper tune the noise colour without requiring a gesture.
- Plays with the screen locked; play, pause, stop and next sound in the notification and on the lock
  screen, and a home-screen widget with Play or Pause. Pauses when headphones come out or a call
  comes in. Unplugging headphones during a call keeps Galene paused until you press Play.
- Optional Soft and Deep tone settings reduce high frequencies across the whole mix; Original leaves it unchanged.
- A sleep timer (1 to 480 minutes) that counts only while playing and fades out at the end with an adjustable 5-second to 5-minute fade.
- Settings in the family's order: Theme (Light · Dark, follows the phone until chosen), Accent
  (Mono, the default, Slate, Sage, Dusk or Tide), Cover on opening, Widget transparency.
- No ads, no accounts. Everything stays on your phone. No internet permission at all.

Galene (γαλήνη) is the ancient Greek word for a calm sea.

## Build

```sh
./gradlew assembleDebug testDebugUnitTest
```

Kotlin, Jetpack Compose (Material 3), DataStore, AndroidX Media. Min SDK 26, target 36.
Conventions are in `CLAUDE.md`; how the app and the website are built is in `ARCHITECTURE.md`;
where things stand is in `STATUS.md`; releasing is in `docs/play-store/RELEASE.md`. The guide for
people using Galene is `docs/guide.md` (https://galene.toolcrate.cc/guide/).

Fonts: Geist and Geist Mono, SIL Open Font License 1.1 (`third_party/`).
