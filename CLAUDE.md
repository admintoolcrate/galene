# Galene: working conventions

Galene is a free noise machine for Android: white, pink, brown, blue and violet noise, and
other sounds in four groups (Water, Weather, Outdoors, Indoors: sea, rain, waterfall, bubbles, wind,
thunder, wind chimes, leaves, night train and fan synthesized; brook, birds, crickets and fire recorded), mixed up to four
at once and saved as presets, for focus, sleep or masking sound,
with a sleep timer. It is the toolcrate.cc noise generator
(`toolcrate-site/tools/noise-generator.html`) as an app. Galene (γαλήνη): a calm sea.

Where things stand and what's next: **`STATUS.md`**. Keep it up to date as work lands.

## Documentation (keep it current, in the same commit as the change)
- **`ARCHITECTURE.md`**: how the app and the website are built (packages, flows, what's stored,
  the widget, tests, the site's files). Its last table says which docs a kind of change touches.
- **`docs/guide.md`** (galene.toolcrate.cc/guide/): the guide for people using Galene, every
  screen, setting and control. Plain words, the same voice as the site.

## Design language (ToolCrate family)
- One design language covers this app **and its website**: `docs/family-look.md`, the same file in
  Stagira, Lyceum, Telos, Kairos and Galene. Read it before any UI, widget, store graphic or website
  change.
- **Shared files have one source: `admintoolcrate/toolcrate-family`.** `docs/family-look.md`,
  `docs/assets/site.css`, `site.js`, `docs/_layouts/default.html`, the fonts and family marks under
  `docs/assets/`, and `tools/family_graphics.py` are copied from its `files/`. Change them there and
  run its `tools/sync.py pr`, which opens a pull request in each app; never edit them here.
- In short ("precise and quiet"): black on white, or white on true black, neutral greys, and one
  quiet accent the person chooses (Mono, Slate, Sage, Dusk or Tide, the default).
  Galene's old cover colours (night cloth and moonlight foil) are no longer used anywhere. Geist for
  everything, Geist Mono for figures and short lower-case metadata. Small corners (10 dp buttons,
  14 dp cards), progress as tally ticks (`TickBar`; Galene's home no longer shows one: the owner found it read as loading, so the timer is a mono figure in the header), a 2 dp accent line beside
  a passage (`PassageLine`), no rules under titles or above section names. No spaced capitals,
  gradients, glows, red or exclamation marks.
- Settings and widgets are the same in every app: Theme `Light · Dark` (follows the phone until
  chosen), Accent `Mono · Slate · Sage · Dusk · Tide`, a widget transparency slider (0–100 %), no
  motion switch, the shared
  section order (Appearance, the app's own, Reminders, Privacy, Your data, About).
- Website: `docs/assets/site.css`, `site.js` and `_layouts/default.html` are shared (from
  toolcrate-family). The site uses Tide on black and white; `cloth` and `foil` in `docs/_config.yml` no
  longer colour them.

## Principles (non-negotiable)
- Free. No ads, no accounts, no analytics, no crash reporting, no tracking SDKs.
- **No network at all.** The manifest removes `INTERNET`; `PrivacyTest` fails the build if
  `java.net`, sockets or WebViews appear in `src/main`. Don't add a feature that needs them.
- No microphone, ever. Galene only plays sound.
- Stores only the last mix, volume, tone, timer and sleep fade, the presets, and the Appearance settings (theme, accent, cover
  on opening, widget transparency) (`data/Prefs`). `allowBackup` stays false.
- Nothing that startles: every start, pause, stop and sound change fades (`sound/Mixer`).
  No sudden sounds, no alarms, no red, no exclamation marks.
- No health claims ("improves sleep", "treats tinnitus"). Say what it does, not what it cures.
- No gamification: no streaks, no "hours listened", no badges.

## Layout (`app/src/main/java/cc/toolcrate/galene/`)
- `sound/`: pure Kotlin, no Android imports, always unit-tested. `Sound` (every sound, in two
  `Category`s, Noise and Nature, listed by `Group`), `NoiseSource` (the colour filters, same as the web tool),
  `Mix` (up to four `Layer`s, power-normalized gains) and `Preset`,
  `NatureSources` (sea, rain, wind, bubbles, waterfall, thunder, chimes, fan, in stereo, built from `Dsp`: `Svf`, `OnePole`,
  `Drift`, `Bubbles` for water, `Ticks` for drops), `Recordings` (`Recording` credits, `Clip`,
  `LoopSource`),
  `Ramp`, `Mixer` (plays a mix; crossfades and fades), `SleepTimer` (counts only while playing),
  `formatDuration`.
- `playback/`: `NoiseEngine` (one `AudioTrack` + thread, only while sounding), `AssetClips`
  (decodes the bundled recordings with MediaCodec in the background, keeps up to four), `Playback` (the
  single controller: state, sleep timer, audio focus), `PlaybackService` (mediaPlayback
  foreground service, MediaSession, notification, wake lock, becoming-noisy).
- `data/Prefs`: DataStore (`Settings` for what's playing, `Appearance` for the settings page).
- `widget/NoiseWidget`: the home-screen widget (RemoteViews): the sound, its status, Play/Pause.
- `ui/`: theme (family look), `home/HomeScreen`, `settings/SettingsScreen`, `about/AboutScreen`.
  Screens are stateless: state in, `HomeActions` / `SettingsActions` out. `MainActivity` holds
  the page and wraps it in `CoverGate`.
- No Hilt, no Room, no navigation library: the app is small, keep it that way.

## Sound rules
- Keep every sound at `NoiseSource.TARGET_RMS`; `NoiseSourceTest` checks the colours' slopes
  (±1 dB/octave of 0, -3, -6, +3, +6) and loudness (±1 dB); `NatureSourcesTest` checks nature
  loudness (±1.5 dB), clipping, that the sea swells, rain is steady and nothing repeats, that nature is stereo and that it isn't hissy (little energy above 6 kHz). If you
  touch a source, re-measure its `GAIN` (the test prints the offsets).
- Water is made of bubbles (a decaying, rising sine per drop), not filtered noise: filtered
  noise alone sounds like static. Keep the top end soft; harshness reads as artificial.
- Synthesize when it sounds right; record when it can't (birds, crickets, a real fire).
  Recordings are **CC0 only**, bundled in the APK under `assets/sounds/` (never downloaded),
  credited in `Sound` (shown in About) and on the site's FAQ. Make them with
  `tools/prepare_recordings.py` (cut, high/low-pass, level to `TARGET_RMS`, look-ahead limit
  peaks to 4x that (sparse crackles: only near full scale, or the quiet between them
  becomes a hiss), crossfade end into start, 48 kHz stereo Vorbis q3 (fire q4.5), under 2 MB each).
  Verify the decoded peak with `check_master` in the same script.
  `RecordingsTest` checks they're all bundled and credited. Keep the APK small: think twice
  before a fifth.
- Listen after changing a sound: `-Pscreenshots=true` also writes 30 s of each synthesized sound
  to `app/build/sounds/*.wav` (the recordings are the `.ogg` files themselves).
- Previous/next in media controls go through the presets; with none, within the current category, in `Sound` order.
- The sleep timer counts only while playing; it fades out over the chosen `SleepTimer.FadeChoices` duration (20 seconds by default), capped by remaining time.
- Pause on audio-focus loss and on headphones out; resume only after a transient loss.

## Look
Galene follows the ToolCrate family look shared with Stagira, Lyceum, Telos and Kairos:
**read `docs/family-look.md`** (the same file in all five repos; change it in toolcrate-family).
Palette in `ui/theme/Color.kt` (`Mono`, the neutral greys, and `accentOf` for the five accent
themes), type in `Type.kt` (Geist and Geist Mono, `res/font/geist.ttf` and `geist_mono.ttf`), shapes
`Shapes(4, 8, 10, 14, 20)`, hairlines between rows. The first page starts with `AppHeader` (mark,
name, a mono state, Settings); "Cover on opening" is true black with the mark and name in white.
Home hierarchy: header and fixed bottom transport, horizon and tuning hint, volume and timer, active mix, compact presets, filtered library. Disclose advanced controls rather than filling the default view. Mark: a low moon over a level sea line. Play icon and feature graphic:
`python3 tools/family_graphics.py Galene "the noise machine" "Steady noise for focus and sleep." app/src/main/res/font docs/play-store/graphics app/src/main/res/drawable/ic_launcher_foreground.xml`

## Build, test, commit
- Before every commit: `./gradlew assembleDebug testDebugUnitTest` must pass.
- After visual changes, draw and look at the screens (light, dark, 2x font):
  `./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.screenshots.*'`
  → `app/build/screenshots/`; store slides (1080x1920) → `app/build/store-screenshots/`, copied
  to `docs/play-store/screenshots/`.
- Builds fetch from Google's Maven Central mirror first (`settings.gradle.kts`); Robolectric too.
- `versionCode` is 1000 + the CI run number; bump `versionName` by hand.
- Never put model names or identifiers in commits, code or docs. `local.properties`,
  `keystore.properties` and `*.jks` are never committed.

## Testing on a device (can't be done in CI)
See `docs/play-store/RELEASE.md` ("On-device checks"): long playback with the screen locked,
notification and lock-screen controls, headphones out, a phone call, the sleep timer across a
pause, sound crossfades, TalkBack and the largest font.

## Website (galene.toolcrate.cc)
- `docs/` is the public website, served by GitHub Pages from the default branch,
  `claude/exciting-euler-mjnfev` (`docs/CNAME`): **every push there publishes it.** Don't push to
  it without the owner's say-so. The owner authorized Galene pull-request merges on 18 Dec 2026 after relevant CI checks pass. Use reviewed branch PRs and never bypass branch protections or initiate a release without separate approval. It is Jekyll:
  `index.html` (home), `support.html`, `404.html`, the privacy policy and delete-your-data pages,
  all in `_layouts/default.html`; names, links and the family list live in `docs/_config.yml`.
- `guide.md` is the user guide; keep it matching the app.
- **Keep it true to the app.** When a change adds, removes or renames something a person would
  notice, update the home page's features, steps, FAQ or private panel in the same change, along
  with the README, store listing and privacy policy where they say the same thing.
- The phone on the home page shows `docs/play-store/screenshots/` directly; when you redraw the
  store screenshots, check each slide's alt text and caption (`data-name`, `data-desc`) still fits.
- `docs/assets/site.css`, `site.js` and `_layouts/default.html` are the same in Stagira, Lyceum, Telos,
  Kairos and Galene; change them in toolcrate-family and sync. Preview: `cd docs && jekyll build`, then look at
  the home page in light, dark and at phone width.
