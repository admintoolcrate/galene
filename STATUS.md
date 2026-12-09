# Galene: status

Where the app stands and what's next, so a new chat can pick it up. Read `CLAUDE.md` first
(rules, layout, design language), then this. Update this file when something here changes.
How it's built: `ARCHITECTURE.md`. The guide for people using it: `docs/guide.md`.

Last updated: 9 December 2026, version 0.4.0.

## Branches
- The repo has no `main`. `claude/exciting-euler-mjnfev` is the default branch, and build work
  goes here. The site is live from `docs/`. Which branch Pages builds from is set in the repo's
  Settings → Pages; it couldn't be checked from here. `CLAUDE.md` still says `main`.
- `claude/intelligent-bohr-hgyu1x` is where the separate "Visual Style" chat pushes design changes
  shared by all five ToolCrate apps. It merges this branch into itself. **Before any UI, widget,
  store-graphic or website work, merge it in:**
  `git fetch origin claude/intelligent-bohr-hgyu1x && git merge FETCH_HEAD`.
- Work from chats also lands on `claude/<name>` branches (this update: `claude/confident-clarke-nyvti0`)
  until merged into the default branch.

## What's built
- **Noise:** white, pink, brown, blue and violet (`sound/NoiseSource`), the same as the
  toolcrate.cc noise generator.
- **Nature, made live** (`sound/NatureSources`): sea, rain, wind and bubbles. They're in stereo,
  never loop, are soft at the top, and every one plays at `NoiseSource.TARGET_RMS`. Bubbles was
  called Stream before 0.3.0: `Sound.fromKey("stream")` gives Bubbles. The synthesized fire was
  removed.
- **Nature, recorded** (`sound/Recordings`, `playback/AssetClips`): brook, birds, crickets and
  fire.
  - They're CC0 recordings from Freesound in `app/src/main/assets/sounds/`, about 6 MB in all,
    stored uncompressed in the APK.
  - `AssetClips` decodes them with MediaCodec in the background and keeps the last two.
  - `LoopSource` plays from a random point; the file's end is crossfaded into its start.
  - Credits are in `Sound.kt`, shown in About and in the site's FAQ.
  - `tools/prepare_recordings.py` makes the files: cut, clean, level, limit, loop, 48 kHz Vorbis.
  - `RecordingsTest` checks they're all bundled and credited.
- **Playback** (`playback/`): one AudioTrack in stereo at 48 kHz, a foreground media service,
  notification and lock-screen controls, audio focus and headphones-out handling, a wake lock.
  - Crossfades between sounds; fades on start, pause and stop.
  - The sleep timer (off, 15 to 90 min) counts only while playing and fades out over the last 20 s.
- **UI:** Home has the cover band (with a Settings button), a Noise | Nature switch, the sound
  list with small line drawings, volume and the timer. Settings has Appearance (Theme Light ·
  Dark, following the phone until chosen; Cover on opening, on by default and now wired up;
  Widget transparency with a preview), a Privacy line and About (opens the About page, version).
  About has the credits. The family look is slate cloth #181B21 and cream foil #E6D3A3, with the
  softer dark mode.
- **Widget** (`widget/NoiseWidget`): the sound, its status and a Play/Pause pill; the rest opens
  the app. Follows the theme and the transparency setting.
- **Site:** https://galene.toolcrate.cc (`docs/`). Its features and FAQ cover the eight nature
  sounds, the recordings, the widget and the theme choice. `/guide/` walks through every screen.
- **Documentation:** `ARCHITECTURE.md` (app and site) and `docs/guide.md` (for people using it).
  Keep both current with every change.
- **Play drafts:** `docs/play-store/` holds the listing, privacy policy and `RELEASE.md` with the
  on-device checks.
- **toolcrate.cc** (`toolcrate-site` repo): the noise generator page links to Galene, and the
  other-crates page has a Galene card.

## To do, in order
1. **Check the widget and settings on a phone** (with item 4): see the new lines in
   `docs/play-store/RELEASE.md`. Robolectric draws the widget, but no launcher has shown it yet.
2. **Redraw the store screenshots** after the design merges. The review screenshots (home,
   settings, widget, about; light, dark, 2x font) were drawn and looked at on 9 December; the
   store slides in `docs/play-store/screenshots/` are still the old ones. Consider a slide for
   Settings or the widget.
   - Run `./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.screenshots.*'`.
   - Copy the store slides to `docs/play-store/screenshots/` and check the captions and alt text
     in `docs/index.html`.
   - Remake the Play icon and feature graphic with `tools/family_graphics.py` (the command is in
     `CLAUDE.md`).
3. **Fire loudness.** Keeping its crackles clean (no squashing) leaves it about 8 dB under the
   others on average. Ask the owner to listen. If it's too quiet, find a denser recording or
   change its line in `prepare_recordings.py`. The candidates already measured, cleanest first:
   - `martats` 138018 (in use)
   - `NoOneIsReal` 387128 (mono)
   - `mcmikai` 532191 (60 s only)
   - `uniuniversal` 620007
4. **On a phone**, which can't be done here. No emulator has run the MediaCodec decoder yet.
   - A recorded sound starts within about a second.
   - There's no click at the loop point.
   - Then go through the checks in `docs/play-store/RELEASE.md`.
5. **Later, if wanted:**
   - Mixes (two or three sounds at once).
   - Mention the nature sounds on the toolcrate.cc noise generator page and Galene card.
   - Release to Play: steps in `RELEASE.md`.

## Decisions made with the owner
- Name: Galene (γαλήνη, a calm sea). Scope: a full app, site and Play drafts.
- Tabs: "Noise" and "Nature".
- Synthesize where it sounds right; use CC0 recordings where it can't (birds, crickets, fire, a
  brook). Recordings are bundled, never downloaded. No thunder: it startles.
- The synthesized stream "sounds like bubbles", so it's called Bubbles. The synthesized fire
  wasn't good enough, so it was replaced by a recording. The first fire recording had background
  noise, so it was replaced as well.

## Environment
- `./gradlew assembleDebug testDebugUnitTest` must pass before every commit. It passes at this
  update.
- If a session starts in the Default environment, Gradle can't reach Google's Maven: move to
  "toolcrate Android". Its setup script runs only on a fresh machine; on a kept one, install the
  SDK by hand (cmdline-tools, `platforms;android-36`, `build-tools;36.0.0`) and point
  `local.properties` at it.
- The cloud environment "toolcrate Android" allows the Android SDK and Maven hosts, plus
  freesound.org, cdn.freesound.org, commons.wikimedia.org and upload.wikimedia.org (for
  recordings).
- `prepare_recordings.py` needs ffmpeg and numpy, and caches downloads in the system temp folder.
