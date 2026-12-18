# How Galene is built

The technical documentation for the app and its website. Rules and conventions are in
`CLAUDE.md`, where things stand is in `STATUS.md`, and the guide for people using Galene is
`docs/guide.md` (galene.toolcrate.cc/guide/). **Keep this file up to date:** when a change adds,
moves or removes a part described here, change this file in the same commit.

## The app at a glance

```
            screen (MainActivity, Compose)      notification / lock screen      widget
                        │                          (PlaybackService)          (NoiseWidget)
                        └──────────────┬───────────────────┴─────────────────────┘
                                       ▼
                         Playback: the one controller (state, timer, audio focus)
                                       │
                          NoiseEngine: one AudioTrack + one thread
                                       │
            sound/: Mixer ← Sound.source() ← NoiseSource / NatureSources / LoopSource(AssetClips)
```

- One `Playback` per process, made lazily by `GaleneApp`. Everything that can start, pause or
  change the sound goes through it, so the screen, the notification, the lock screen, headphone
  buttons, audio focus and the widget can never disagree.
- `PlayerState` (a `StateFlow`) is what everything draws from. Screens are stateless: state in,
  an actions object out (`HomeActions`, `SettingsActions`).
- Kotlin, Jetpack Compose (Material 3), DataStore, AndroidX Media (`MediaSessionCompat`).
  Min SDK 26, target 36. No Hilt, no Room, no navigation library, no network.

## Packages (`app/src/main/java/cc/toolcrate/galene/`)

### `sound/`: the sound itself, pure Kotlin

No Android imports, so every part is unit-tested on the JVM.

| File | What it does |
|---|---|
| `Sound.kt` | Every sound, in two `Category`s (Noise, Nature) and five display `Group`s (Noise, Water, Weather, Outdoors, Indoors), with its label, line, key (stored in prefs) and, for recordings, its `Recording` credit. `next()`/`previous()` cycle within a category. `fromKey("stream")` gives Bubbles (renamed in 0.3.0). |
| `Mix.kt` | `Mix`: one to four `Layer`s (a sound and its level), never empty, no repeats; `gains()` adds levels by power and scales them so the whole is as loud as one sound. `withColour` (the line's tuning), `encode`/`decode`. Layers also carry mute and signed stereo balance; legacy two-field encoding stays valid, extended fields appear only when needed. `Preset`: a named mix, at most 12, saved one a line; `ReadyMade` are the eight that come with the app (with a plain line each, never a health claim; `MixTest` checks). |
| `NoiseSource.kt` | The five colours: white, then filters for -3, -6, +3 and +6 dB/octave, the same as the toolcrate.cc noise generator. `TARGET_RMS` is the loudness every sound is set to. |
| `NatureSources.kt` | Sea, rain, wind, bubbles, waterfall, thunder (slow rolls, no cracks), wind chimes (inharmonic partials, pentatonic, soft onsets), leaves (clusters of filtered rustles), night train (paired axle pulses and carriage resonance) and fan, in stereo, built from `Dsp.kt` (`Svf`, `OnePole`, `Drift`, `Bubbles`, `Ticks`). Each has a measured `GAIN`. |
| `Recordings.kt` | `Recording` (credit), `Clip` (decoded PCM), `ClipLibrary`, and `LoopSource`, which plays a clip from a random point and loops it. The decoder worker overlaps 50 ms of stereo PCM at the join before publishing a clip. |
| `Mixer.kt`, `Ramp.kt` | Plays a `Mix`: a voice per sound, each with its power (gain squared) ramping in a straight line, so sounds coming and going keep a steady loudness; voices faded out are let go. Fades on start, pause and stop (`FADE_MS`), and the configurable sleep fade (5, 20, 60, 180 or 300 seconds, default 20). Ramps compute from the endpoint. Fully inaudible voices skip DSP; stereo balance ramps with level changes, attenuating only the opposite channel. Wind synthesis limits gust amplitude to reduce session-to-session loudness variance; the recorded wind preview has its own mastering calibration. Fixed per-source loudness trims (`Loudness.kt`) attenuate louder sources before applying user layer gain; the raw synthesis remains unchanged and the trim never boosts. A stereo soft knee above 0.8 controls peaks without shifting the stereo image. Optional post-mix Tone EQ blends the dry signal with gentle low-pass filters over 150 ms (Original is transparent); master volume has a separate 80 ms ramp; level-only edits use a 100 ms ramp, while adding/removing sounds keeps the full crossfade. While playing, a mix change waits for incoming recordings to finish decoding before fading the outgoing voices. |
| `SleepTimer.kt` | The timer: `Choices` (0, 15, 30, 45, 60, 90 min); counts only while running. |
| `Clock.kt`, `Format.kt` | A `Ticker` for tests; `formatDuration`. |

### `playback/`: Android audio

| File | What it does |
|---|---|
| `Playback.kt` | The controller: `play`, `pause`, `stop`, `toggle`, `selectSound`, `setVolume`, `setTimer`; the sleep timer tick (once a second, only while playing with a timer set); audio focus (pause on loss, resume after a transient loss unless paused by hand or headphones came out; Play during a call asks again instead of playing over it); saving to `Prefs`. `whenLoaded` runs a command only after the last sound has been read, so a press from the widget after the app was killed plays the last sound, not the default. |
| `NoiseEngine.kt` | One stereo 48 kHz `AudioTrack` and one thread, only while sounding. If Android refuses a track, `start` returns false and `Playback` stays as it was; if the track dies mid-play (the audio system restarted), a new one is opened. At the end of a fade it queues a buffer of silence before letting go, so the fade's tail is never cut. |
| `AssetClips.kt` | Decodes the bundled `.ogg` recordings with MediaCodec in the background and keeps up to four. A decode that fails isn't kept, so choosing the sound again tries again. A recording is decoded as soon as it's chosen (or loaded as the last sound), before Play, so it starts at once. |
| `PlaybackService.kt` | The `mediaPlayback` foreground service: media session, notification (Previous, Play/Pause, Next, Stop), wake lock while playing, headphones-out receiver while playing or paused. Lives only while playing or paused (a command still waiting for the saved sound keeps it). The notification shows the timer in whole minutes and is redrawn only when what it shows changes, so about once a minute with the screen off. Commands arrive as intents (`ACTION_PLAY`, `ACTION_PAUSE`, `ACTION_TOGGLE`, `ACTION_STOP`, `ACTION_NEXT`, `ACTION_PREVIOUS`). |

### `data/Prefs.kt`: what's stored

One DataStore file, `galene`, in the app's private storage (`allowBackup` is false):

| Key | Type | Meaning |
|---|---|---|
| `sound` | string | the last mix's lead `Sound.key` (read only when `mix` is absent, from before mixing) |
| `mix` | string | the last mix, `Mix.encode()`: `brown:100,rain:60` |
| `presets` | string | `Preset.encode()`: one a line, name, tab, mix |
| `volume` | int | 0..100 |
| `timer_minutes` | int | 0 (off) or 1–480 minutes |
| `sleep_fade_seconds` | int | one of `SleepTimer.FadeChoices`, default 20 |
| `theme` | string | `light` or `dark`; absent = follow the phone |
| `accent` | string | chosen accent, Mono if absent or unknown |
| `cover_on_opening` | bool | absent = off |
| `widget_transparency` | int | 0..100, steps of 10 |

`Settings` holds the sound, mix, volume and timer (saved by `Playback`); presets are read and written on their own (`loadPresets`, `savePresets`); `Appearance` the rest, read as a flow
(`Prefs.appearance`) and written by the settings page. Adding a key means updating the privacy
policy, the delete-your-data page, the site's privacy panel, the guide and this table.

Nothing in `Prefs` throws. A damaged file is replaced with an empty one (`StartAfresh`), a file
that can't be read gives the defaults, and a write that fails is dropped, so a bad file or a full
disk never stops Galene from opening or playing.

### `widget/NoiseWidget.kt`: the home-screen widget

An `AppWidgetProvider` drawing `res/layout/widget.xml` with `RemoteViews` (no Glance). It shows
the sound, its status and one button, Play or Pause, which sends `ACTION_TOGGLE` to
`PlaybackService` through `PendingIntent.getForegroundService` (a widget tap may start a
foreground service from the background). The rest of the widget opens `MainActivity`.

- Kept in step by `GaleneApp`: when `Playback` is made, it collects `PlayerState` and
  `Prefs.appearance`, reduced to `NoiseWidget.Shown` so it redraws only when something visible
  changes, and calls `NoiseWidget.push`. `onUpdate` (adding a widget, a reboot) draws from the
  same sources.
- Colours are set in code from `Mono` and the chosen accent (`NoiseWidget.colour`): fixed when a
  theme is chosen; when it follows the phone, Android 12+ gets a day and a night colour
  (`setColorInt`) so the launcher switches them with the phone, and older versions take the
  phone's mode at the time. The layout's own `@color/widget_*` are the Mono fallback. The ground
  is a tinted shape whose alpha comes from the transparency setting (`alphaFor`). Corners: 14 dp,
  or the launcher's radius on Android 12+ (`values-v31`); the button 10 dp. Text is the system
  sans with tabular figures (widgets can't load Geist).
- The picker's preview is `widget_preview.xml`, the same layout with sample text.

### `ui/`: the screens

- `MainActivity` holds the page (`Page.Home`, `Settings`, `About`) in saved state, reads
  `Appearance` to choose light or dark and the accent (`GaleneTheme(dark = …, accent = …)`) and
  the system-bar icons, and wraps everything in `CoverGate`, which shows the black opening cover
  for 1.4 s on a launcher start if "Cover on opening" is on.
- `home/HomeScreen`: `AppHeader` (mark, name, and in mono the state or, with the timer on, the
  time left); what's playing (`PlayerState.shortTitle`: a preset's name or the mix's short names)
  in Geist ExtraLight at 88 sp, shrunk to fit but never under 44 sp (it wraps instead); the sea
  line (a `Canvas`: the ink line with the card colour below it, which the rest of the page
  continues, so the sea has no edge; it sinks as the sleep timer runs; it animates with
  `withInfiniteAnimationFrameNanos` only while playing and not with animations off, so tests and
  screenshots see it still); Play/Pause with a small square Stop; In the mix (a row per `Layer`:
  `SoundTile`, name, level slider saved when let go, a cross); Save as preset (a dialog for the
  name); Mixes (a scrolling row of cards, your presets then `Preset.ReadyMade`; a tap plays it
  via `Playback.playPreset`, Manage presets or holding a personal preset opens rename, replace with current mix and confirmed deletion; edits preserve its position); every sound by `Group`, tap to toggle into the mix, hold
  (or TalkBack's long-press action) to play it alone; volume, timer. Dragging the line 40 dp
  steps the mix's colour (`Mix.withColour`) brighter or deeper; the same two are TalkBack custom
  actions. Nothing here starts playback. There is no colour scale or tick bar any more: the
  owner found them redundant beside the list and the line.
- `components/SoundIcon.kt`: each sound's line icon on a tile (`SoundTile`); the colours are
  sine waves, finer from brown to violet, the rest small pictures.
- `home/HorizonShape`: the line's shape, pure Kotlin (`horizon(sound, t)`, heights in -1..1;
  `horizon(mix, t)` weights each sound's shape by its gain).
  A colour is eight sines with amplitudes k^(slope/6 - 1), small ones faster: brown rolls, white
  shivers. Each nature sound has its own (swells, drops, gusts, ripples, calls, pulse, flicker,
  bubbles). `HorizonShapeTest` keeps it in range, moving and ordered brightest to smoothest.
- `settings/SettingsScreen`: Appearance (Theme, Accent, Cover on opening, Widget transparency
  with a preview), Privacy (one line), About (opens `AboutScreen`, version). The family's sections it has
  nothing for (Reminders, app lock, Your data) are left out, as `docs/family-look.md` allows.
- `about/AboutScreen`: the name, the colours, nature, recording credits, how it plays, the timer,
  privacy, the family, licences, version.
- `components/Cover.kt` (`AppHeader`, the opening cover and `CoverGate`), `components/Common.kt`
  (section headings, `TickBar`, `PassageLine`, hairlines), `theme/` (palette `Mono`
  and `accentOf`, Geist type, shapes).

## Resources and assets

- `assets/sounds/*.ogg`: the four CC0 recordings, stored uncompressed in the APK. Made by
  `tools/prepare_recordings.py`; credits in `Sound.kt`. The fire, sparse crackles, is
  levelled towards −12.3 LUFS and encoded at Vorbis quality 4.5. All four decoded files
  must measure at or below −1 dBTP before bundling. The script
  `tools/fire_candidates.py` remakes the versions that were compared by ear.
- `res/font`: Geist and Geist Mono, variable (`geist.ttf`, `geist_mono.ttf`; licence in
  `third_party/geist-OFL.txt`).
- `res/drawable/ic_launcher_foreground.xml`: the mark, also used by the cover. Store graphics come
  from `tools/family_graphics.py`.
- `AndroidManifest.xml` removes `INTERNET` and `AD_ID`; `PrivacyTest` fails the build if network
  classes appear in `src/main`.

## Tests (`app/src/test`)

| Test | Checks |
|---|---|
| `NoiseSourceTest`, `NatureSourcesTest`, `Spectrum` | slopes, loudness, clipping, stereo, hiss, movement |
| `RecordingsTest` | every recording is bundled and credited |
| `MixerTest`, `SleepTimerTest` | fades and the timer |
| `PlaybackTest` (Robolectric) | the controller with a fake output |
| `AppearanceTest` | theme choice, transparency steps, widget alpha |
| `SoundTest` | previous and next stay in their category, saved keys, old and unknown keys |
| `NoiseWidgetTest` (Robolectric) | the widget's words and TalkBack label in each state, theme colours, when it redraws |
| `FormatTest` | timer durations and minutes left |
| `PrefsTest` | settings and appearance round trip; a damaged or unreadable file gives the defaults |
| `PrivacyTest` | no network code |
| `SiteTest` | catalogue counts, mix icons, home page descriptions and guide entries |
| `screenshots/` (only with `-Pscreenshots=true`) | draws every screen and the widget to `app/build/screenshots`, store slides to `app/build/store-screenshots`, and 30 s of each synthesized sound |

`./gradlew assembleDebug testDebugUnitTest` must pass before every commit. CI
(`.github/workflows/build.yml`) runs the same on every push, and on a `v*` tag builds the signed
bundle for Play (`docs/play-store/RELEASE.md`).

## The website (`docs/`, galene.toolcrate.cc)

Jekyll on GitHub Pages, with a custom domain (`docs/CNAME`).

| Path | What it is |
|---|---|
| `_config.yml` | name, links, Mono accent, the family list, excluded files |
| `_layouts/default.html`, `assets/site.css`, `assets/site.js` | the shared family layout: identical in all five apps' repos, copied from `admintoolcrate/toolcrate-family`; change them there and sync |
| `index.html` | home: horizon (one swell that settles, still with reduced motion, no audio), the phone showing `play-store/screenshots/`, How it works, the name band, What it does, Privacy, Questions, The family |
| `assets/galene.css`, `assets/mix-*.svg` | Galene-only walkthrough, opening motion and eight original mix icons |
| `guide.md` | `/guide/`: how to use every part of the app |
| `support.html` | `/support/`: Ko-fi |
| `play-store/privacy-policy.md` | `/privacy/` |
| `delete-data.md` | `/delete-data/` |
| `404.html`, `robots.txt` | |
| `play-store/` | store listing, data safety answers and `RELEASE.md` (not published), graphics and screenshots (published, used by the home page) |
| `family-look.md` | the shared design language (not published) |

Preview with `cd docs && jekyll build`. Pushes that touch only `docs/` don't build the app.
GitHub Pages builds from the default branch, `claude/exciting-euler-mjnfev`: every push there
publishes the site.

### Keeping the documentation true

| When you change… | also update |
|---|---|
| a feature a person would notice | `docs/guide.md`, the home page (features, steps, FAQ), README, store listing |
| what's stored | `Prefs` table above, privacy policy, delete-data, home page privacy panel, guide, data safety |
| a screen's look | screenshots, store slides and their captions in `index.html` |
| a package, file or flow | this file |
| what's done or next | `STATUS.md` |

### Home interaction hierarchy

The home header and one bottom transport stay fixed while the content scrolls. The sea line and tuning hint precede volume, a summary/disclosure for sleep timer, active mix rows with per-layer controls disclosed on demand, compact preset cards, and a category-filtered sound library. Filters/disclosures are saveable UI state, not persisted audio preferences. The line follows the audible mix; transport, timer, and mix mutations still use the same Playback controller. Compact 320 dp and 2x-font renders are review targets.

The noise tuning buttons and horizon use the same controller action and stop at the scale endpoints or a full nature-only mix. The sound browser offers a one-shot, explicit Replace mix selection (transient UI state, cleared on choice), so full mixes never require a hidden gesture; unavailable additions expose disabled semantics.
