# Galene: status

Where the app stands and what's next, so a new chat can pick it up. Read `CLAUDE.md` first
(rules, layout, design language), then this. Update this file when something here changes.
How it's built: `ARCHITECTURE.md`. The guide for people using it: `docs/guide.md`.

Last updated: 16 December 2026, version 0.4.0.

## Playback during interruptions

- The service keeps listening for headphones coming out during a call. A disconnect or a
  Pause command cancels automatic resume. Play continues the remaining sleep timer.
- **Automated Android checks** — debug APK built, 72 tests passed including two new
  interruption cases. All 26 screenshot tests passed on Robolectric API 35. Reviewed
  home and settings in light, dark and 2× text, plus all seven Play slides.
- **Automated website checks** — Jekyll built the site. Chromium measured signal and silence
  for all five samples, keyboard navigation, reduced motion and responsive layouts from 320
  to 1440 px, in both themes. The preview explains that the browser repeats a short sample.
- **On a phone — pending.** Follow `docs/play-store/RELEASE.md`. Check ordinary call recovery
  and unplugging during a call separately, with the timer running. Confirm the speaker stays
  silent until Play in the second case. Also check the launcher widget and recorded sounds.

## Branches
- The repo has no `main`. `claude/exciting-euler-mjnfev` is the default branch. **Every push to
  it publishes the website**: the repo's deployments show a GitHub Pages build ("pages build and
  deployment", environment `github-pages`) after each push, from `docs/`. The repo is public.
  So a chat doesn't push there unless the owner says so: it merges on its own branch, which then
  fast-forwards the default branch.
- 0.4.0 (Settings, widget, guide, `ARCHITECTURE.md`, redrawn slides, and the shared family look
  and graphics script from `ccr-b8a48d60-dtjtr9`) was worked on in `claude/confident-clarke-nyvti0`
  and merged into the default branch on 14 December 2026, which put it live on
  galene.toolcrate.cc. The Build workflow doesn't release anything from a branch push (only a
  `v*` tag or a manual run with release ticked does).
- **Shared files** (`docs/family-look.md`, the site's CSS, script and layout, fonts, family marks,
  `tools/family_graphics.py`) now come from one place, `admintoolcrate/toolcrate-family` (since
  14 December 2026). Changes are made there and arrive as a pull request from `family/sync`
  (the first, galene#3, is merged). The older design branches, `claude/intelligent-bohr-hgyu1x`
  ("Visual Style") and `ccr-b8a48d60-dtjtr9`, are superseded: everything in them is in
  toolcrate-family.

## Hardening before release (14 and 15 December 2026, galene#6 to #9 and #14)
The owner asked for no release and no visual changes while the family look is reworked in
toolcrate-family. Work since then is non-visual:
- A damaged or unreadable settings file gives the defaults instead of crashing (`Prefs`).
- The end of every fade plays out (it used to drop the last quarter second); a refused or lost
  audio output no longer crashes or spins; Play during a call asks again instead of playing over it.
- The notification shows whole minutes left and is redrawn about once a minute, not every second.
- A widget or notification press with the app closed no longer stops the service before it runs.
- A recording that fails to decode is tried again the next time it's chosen (it stayed silent
  until a restart). The widget's words and TalkBack labels, and the sound order, are tested.
- A recording starts decoding when it's chosen or loaded as the last sound, not on Play, so
  Play is heard at once.
- With Galene open, the volume buttons set the media volume even before Play, so it can be
  turned down before anything sounds.
- Without a sleep timer, nothing wakes the phone once a second while it plays (the timer's
  check runs only when a timer is set).
- CI runs lint (errors fail the build, findings print in the log); unused code removed.
- Lint's remaining warnings are dependency updates (AGP 9, Kotlin 2.5, Compose BOM 2026.12 and
  others), an unused colour and widget layout hints. The updates touch the whole build, so they wait for the owner
  to choose a moment.
- **Stale branches** (none deleted; the owner decides): `ccr-b8a48d60-dtjtr9`,
  `claude/intelligent-bohr-hgyu1x`, `claude/confident-clarke-nyvti0`, `claude/merge-0.4.0`,
  `claude/admiring-tesla-cjy5sl` are fully merged. `claude/zen-goodall-2wl491` (a site wording
  change, superseded) and `claude/lyceum-android-journal-rwvg9x` (a Lyceum quotation note that
  doesn't belong here) are unmerged and a week old.

## Where Galene sits in the family's plan
- Galene is **first** in the family's work order (Galene, Stagira, Lyceum, Kairos, Telos): see
  `STATUS.md` and `NEXT.md` in `admintoolcrate/toolcrate-family`. Its to-do items there (and in
  Todoist, 🧰 ToolCrate › Galene) are the ones below; the lead tracks them there.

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
  notification and lock-screen controls (the timer in whole minutes there), audio focus and
  headphones-out handling, a wake lock.
  - Crossfades between sounds; fades on start, pause and stop.
  - The sleep timer (off, 15 to 90 min) counts only while playing and fades out over the last 20 s.
- **UI:** the family's new look, "precise and quiet" (merged in galene#11): Geist and Geist Mono, black and white with a chosen accent, small corners. Home has the
  header row (mark, name, the state in mono, Settings), the sound's name large, the sea line
  drawn from the sound (drag up for brighter, down for deeper; TalkBack actions; still with
  animations off; sinks as the timer runs; the sea under it runs to the bottom of the page), the
  colour scale (the only place colours are listed), the timer as tally ticks, Play/Pause with a
  small Stop, the nature sounds as plain names, volume and the timer. Settings has Appearance (Theme Light · Dark, following the phone until chosen;
  Accent Mono · Slate · Sage · Dusk · Tide; Cover on opening, on by default; Widget transparency
  with a preview), a Privacy line and About (opens the About page, version). About has the credits.
- **Widget** (`widget/NoiseWidget`): the sound, its status and a Play/Pause button; the rest opens
  the app. Follows the theme, the accent and the transparency setting.
- **Site:** https://galene.toolcrate.cc (`docs/`). Its features and FAQ cover the eight nature
  sounds, the recordings, the widget and the theme choice. `/guide/` walks through every screen.
- **Documentation:** `ARCHITECTURE.md` (app and site) and `docs/guide.md` (for people using it).
  Keep both current with every change.
- **Play drafts:** `docs/play-store/` holds the listing, privacy policy and `RELEASE.md` with the
  on-device checks.
- **toolcrate.cc** (`toolcrate-site` repo): the noise generator page links to Galene, and the
  other-crates page has a Galene card.


## Sea-line rollout (Galene #16–#18)

- The family opening landed in #18, with Tide as the default; Galene now starts in Mono. The site uses the synced Web Audio
  player. Only Listen starts a preview. Saved accents, including Mono, still win on Android.
- Android's home now has the sea line (`ui/home/HorizonShape`, drawn in `HomeScreen`): it follows
  the chosen sound, is drawn still with animations off, tunes by drag, by the scale or by
  TalkBack's Brighter / Deeper, and never starts playback. The store slides were redrawn with
  it (dark first). Still to check on a phone: the drag feels right (40 dp a step) and the line
  costs little battery while playing with the screen on.

## Mixing, presets, groups (galene#25 and #26, live 16 December 2026)

- Up to four sounds at once (`sound/Mix`, `Mixer` with a voice per sound), each at its own
  level, saved as named presets (`Prefs` keys `mix`, `presets`; privacy policy and delete-data
  updated). Every sound has a line icon (`ui/components/SoundIcon`). Sounds are listed in five
  groups (Noise, Water, Weather, Outdoors, Indoors). Four new synthesized sounds: waterfall,
  thunder (far off, no cracks), wind chimes, fan. The colour scale and the timer's tick bar are
  gone from home (the owner found them redundant); the timer shows as "28:14 left" in the header.
- Eight ready-made mixes (`Preset.ReadyMade`: Fussy baby, Deep focus, Rainy night, By the sea,
  Cabin, Summer night, Woodland stream, Open office) as one-tap cards under Pause; a tap plays.
  Next/previous go through your own mixes, else these.
- Polish (16 December): mix cards in a row are one height; sliders have no end dot and share one
  look (`QuietSlider`); "Save as preset" lines up with the names. The site lists the eight mixes
  (checked against the app by `SiteTest`), answers "more than one sound at once?", and its phone
  of screenshots is phone-sized on wide screens (shared `site.css`, from toolcrate-family, which
  also now names Mono and no tick bar for Galene).
- Phone checks for all of it are in `RELEASE.md`.

## To do, in order
1. **Check the widget and settings on a phone** (with item 4): see the new lines in
   `docs/play-store/RELEASE.md`. Robolectric draws the widget, but no launcher has shown it yet.
2. **Store graphics** — the seven slides, now in Mono, match the website carousel. Galene
   starts in Mono: the owner found Tide too blue. `docs/family-look.md` still lists Tide as
   Galene's accent; change that in toolcrate-family. The shared icon and feature graphic are unchanged.
3. **Fire loudness: done, the owner chose the matched fire over the original.** The old fire was
   -20.8 LUFS, the other recordings about -12.3, with crackles already peaking at 0.94, so it
   could only get louder by turning the crackles down. `prepare_recordings.py` now raises it to
   -12.3 LUFS with a fast limiter (the bundled file measures -12.5). Still to do: listen on a
   phone. `tools/fire_candidates.py OUT` remakes the candidates that were compared:
   - `fire-matched.ogg`: -12.4 LUFS; crest factor 23.7 → 14.2 dB, and less top end (energy above
     6 kHz 18 % → 8 %): the crackles are softer and duller.
   - `fire-halfway.ogg`: -16.6 LUFS; crest 19.0 dB, above 6 kHz 12 %.
   If the matched fire sounds too dull on a phone, try a denser recording. The candidates already measured, cleanest first:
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
  update. CI also runs `lintDebug`.
- Local checks used JDK 17, Android platform 36 and a writable Gradle cache. If direct
  downloads fail, check the Java HTTPS proxy settings. Keep SDK paths outside version control.
- The cloud environment "toolcrate Android" allows the Android SDK and Maven hosts, plus
  freesound.org, cdn.freesound.org, commons.wikimedia.org and upload.wikimedia.org (for
  recordings).
- `prepare_recordings.py` needs ffmpeg and numpy, and caches downloads in the system temp folder.
