# Galene: working conventions

Galene is a free noise machine for Android: white, pink, brown, blue and violet noise for focus,
sleep or masking sound, with a sleep timer. It is the toolcrate.cc noise generator
(`toolcrate-site/tools/noise-generator.html`) as an app. Galene (γαλήνη): a calm sea.

## Design language (ToolCrate family)
- One design language covers this app **and its website**: `docs/family-look.md`, the same file in
  Stagira, Lyceum, Telos, Kairos and Galene. Read it before any UI, widget, store graphic or website
  change, and change it in all five repos together.
- In short: black on white, or white on true black; Galene's own colours are its cover's, night cloth
  `#181B21` and moonlight foil `#E6D3A3`, and nothing else. By day the accent is the cloth with foil on it, at night
  the foil with cloth on it; text stays ink. Accent lines under titles, above section names and
  beside passages. EB Garamond for display moments, Inter for the rest. No spaced capitals,
  gradients, glows, red or exclamation marks.
- Settings and widgets are the same in every app: Theme `Light · Dark` (follows the phone until
  chosen), a widget transparency slider (0–100 %), no accent picker or motion switch, the shared
  section order (Appearance, the app's own, Reminders, Privacy, Your data, About).
- Website: `docs/assets/site.css`, `site.js` and `_layouts/default.html` are identical in all five;
  the app's colours come only from `cloth` and `foil` in `docs/_config.yml`.

## Principles (non-negotiable)
- Free. No ads, no accounts, no analytics, no crash reporting, no tracking SDKs.
- **No network at all.** The manifest removes `INTERNET`; `PrivacyTest` fails the build if
  `java.net`, sockets or WebViews appear in `src/main`. Don't add a feature that needs them.
- No microphone, ever. Galene only plays sound.
- Stores only the last colour, volume and timer (`data/Prefs`). `allowBackup` stays false.
- Nothing that startles: every start, pause, stop and colour change fades (`sound/Mixer`).
  No sudden sounds, no alarms, no red, no exclamation marks.
- No health claims ("improves sleep", "treats tinnitus"). Say what it does, not what it cures.
- No gamification: no streaks, no "hours listened", no badges.

## Layout (`app/src/main/java/cc/toolcrate/galene/`)
- `sound/`: pure Kotlin, no Android imports, always unit-tested. `NoiseColour`, `NoiseSource`
  (the filters, same as the web tool, with per-colour gains for equal loudness), `Ramp`, `Mixer`
  (crossfades and fades), `SleepTimer` (counts only while playing), `formatDuration`.
- `playback/`: `NoiseEngine` (one `AudioTrack` + thread, only while sounding), `Playback` (the
  single controller: state, sleep timer, audio focus), `PlaybackService` (mediaPlayback
  foreground service, MediaSession, notification, wake lock, becoming-noisy).
- `data/Prefs`: DataStore.
- `ui/`: theme (family look), `home/HomeScreen`, `about/AboutScreen`. Screens are stateless:
  `PlayerState` in, `HomeActions` out.
- No Hilt, no Room, no navigation library: the app is small, keep it that way.

## Sound rules
- Keep every colour at `NoiseSource.TARGET_RMS`; `NoiseSourceTest` checks slope (±1 dB/octave of
  0, -3, -6, +3, +6) and loudness (±1 dB). If you touch a filter, re-measure its gain.
- Previous/next in media controls cycle colours in `NoiseColour` order.
- The sleep timer counts only while playing; the last `Mixer.SLEEP_FADE_MS` fades out.
- Pause on audio-focus loss and on headphones out; resume only after a transient loss.

## Look
Galene follows the ToolCrate family look shared with Stagira, Lyceum, Telos and Kairos:
**read `docs/family-look.md`** (the same file in all five repos; change it in all five).
Palette in `ui/theme/Color.kt` (black on white, true black at night; the cover's night cloth #181B21
by day and moonlight foil #E6D3A3 at night as the accent), EB Garamond only for display moments (the name, the playing
colour, passages, `ScreenTitle`), Inter for everything else, 24 dp cards, pill buttons, hairlines.
Mark: a low moon over a level sea line. Play icon and feature graphic:
`python3 tools/family_graphics.py Galene "THE NOISE MACHINE" "Steady noise for focus and sleep." app/src/main/res/font docs/play-store/graphics app/src/main/res/drawable/ic_launcher_foreground.xml`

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
pause, colour crossfades, TalkBack and the largest font.

## Website (galene.toolcrate.cc)
- `docs/` is the public website, served by GitHub Pages from `main` (`docs/CNAME`). It is Jekyll:
  `index.html` (home), `support.html`, `404.html`, the privacy policy and delete-your-data pages,
  all in `_layouts/default.html`; names, links and the family list live in `docs/_config.yml`.
- **Keep it true to the app.** When a change adds, removes or renames something a person would
  notice, update the home page's features, steps, FAQ or private panel in the same change, along
  with the README, store listing and privacy policy where they say the same thing.
- The phone on the home page shows `docs/play-store/screenshots/` directly; when you redraw the
  store screenshots, check each slide's alt text and caption (`data-name`, `data-desc`) still fits.
- `docs/assets/site.css`, `site.js` and `_layouts/default.html` are the same in Stagira, Lyceum, Telos,
  Kairos and Galene; change them in all five. Preview: `cd docs && jekyll build`, then look at
  the home page in light, dark and at phone width.
