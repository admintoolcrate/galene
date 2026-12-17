# Galene: status

Where the app stands and what's next, written so a new assistant (or person) can take over cold.
Read this first, then `CLAUDE.md` (rules, layout, design language; they apply to any assistant,
not only Claude), then `ARCHITECTURE.md` (how it's built). The guide for people using the app is
`docs/guide.md`. Update this file in the same commit as any change it describes.

Last updated: 17 December 2026. Version 0.4.0 (not yet on Google Play).

## Handoff in one screen

- **What it is:** Galene, a free, offline noise machine for Android (Kotlin, Jetpack Compose,
  min SDK 26, target 36), package `cc.toolcrate.galene`. Seventeen sounds in five groups, up to
  four mixed at once, presets, eight ready-made mixes, a sleep timer, a widget. No ads, no
  accounts, no analytics, no internet permission. Part of the ToolCrate family (Stagira, Lyceum,
  Telos, Kairos, Galene) which shares one design language.
- **Repo:** `admintoolcrate/galene` (public). There is no `main`: the default branch is
  `claude/exciting-euler-mjnfev`, and **every push to it publishes galene.toolcrate.cc** (GitHub
  Pages from `docs/`). Work on your own branch and open a PR; merge only with the owner's say-so.
- **Default branch now:** `3bca507` (PR #28, 16 December 2026). CI (`.github/workflows/build.yml`)
  is green on it: tests, lint and a debug build on every push.
- **Open PR:** [#29](https://github.com/admintoolcrate/galene/pull/29) "Cover off by default,
  outlines at 3:1 contrast" (branch `claude/project-thread-egj51y`, CI green, mergeable, waiting
  for the owner). See "Open work" below.
- **Code is done for a first release.** What's left needs the owner and a real phone: the
  on-device checks and the Play Console steps in `docs/play-store/RELEASE.md`.
- **The owner** is the only one who releases, merges to the default branch, deletes branches or
  touches Play Console. Ask; don't assume.

## Build, run, test

```sh
./gradlew assembleDebug testDebugUnitTest          # must pass before every commit
./gradlew lintDebug                                # CI runs it too; errors fail the build
./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.screenshots.*'
#   -> app/build/screenshots/ (light, dark, 2x font) and app/build/store-screenshots/ (1080x1920,
#      copy to docs/play-store/screenshots/), plus 30 s of each synthesized sound in app/build/sounds/
cd docs && jekyll build                            # preview the website
```

- JDK 17 and Android platform 36. Builds fetch from Google's Maven Central mirror first
  (`settings.gradle.kts`); Robolectric runs the screenshot and UI tests on the JVM.
- The debug APK is `app/build/outputs/apk/debug/app-debug.apk`; CI also uploads it as the
  `galene-debug` artifact on each run.
- `versionCode` is 1000 + the CI run number; bump `versionName` in `app/build.gradle.kts` by hand.
- Releases: the Build workflow only builds a signed bundle and uploads to Internal testing on a
  `v*` tag or a manual run with **release** ticked. A branch push releases nothing.
- Never commit `local.properties`, `keystore.properties` or `*.jks`.

## Recent work (newest first)

- **16 Dec, #28:** this file's to-do list and a brief for visuals (below).
- **16 Dec, #27:** polish: mix cards one height, plain sliders (`QuietSlider`), a smoother sea
  line (at most eight waves, no sharp bends; `HorizonShapeTest`); the site lists the eight
  ready-made mixes (`SiteTest` keeps them in step with the app) and plays no sound samples.
- **16 Dec, #25 and #26:** mixing (up to four sounds, each at its own level, `sound/Mix`, one
  voice per sound in `Mixer`), named presets (`Prefs` keys `mix` and `presets`), eight ready-made
  mixes (`Preset.ReadyMade`: Fussy baby, Deep focus, Rainy night, By the sea, Cabin, Summer night,
  Woodland stream, Open office), a line icon for every sound (`ui/components/SoundIcon`), five
  groups, four new synthesized sounds (waterfall, thunder, wind chimes, fan), a louder fire.
  Home lost the colour scale and the timer tick bar; the timer is "28:14 left" in the header.
  Default accent is Mono.
- **15 Dec, #23 and #24:** the owner's approved copy (store listing, site, About, family row);
  the sea line on home (`ui/home/HorizonShape`): drawn from what's playing, drag up for
  brighter and down for deeper, still with animations off, sinks as the timer runs.
- **14 and 15 Dec, #6 to #22 (hardening, no visual change):** a damaged settings file gives
  defaults instead of crashing; fades play to the end; a lost audio output no longer crashes;
  Play during a call asks for focus again; the notification redraws once a minute; widget and
  notification presses with the app closed work; a failed decode is retried; recordings decode
  when chosen, so Play is heard at once; volume buttons set media volume before Play; no
  once-a-second wake-up without a sleep timer; headphones unplugged during a call keep Galene
  paused until Play (#19); CI runs lint.
- **14 Dec:** 0.4.0 (Settings, widget, guide, `ARCHITECTURE.md`, the family look, redrawn store
  slides including slide 7, Settings and the widget) merged into the default branch and went live
  on the site. Shared family files now come only from `admintoolcrate/toolcrate-family`.

## Open work

### PR #29: cover off by default, outlines at 3:1 (waiting for the owner)
"Cover on opening" becomes off by default (people who turned it on keep it, `AppearanceTest`), and
a new outline grey (`Mono.Outline` #8E8E8E, `Mono.NightOutline` #636363) brings buttons, chips and
accent choices to 3:1 contrast (`ContrastTest`). It follows toolcrate-family#17. CI is green but
the screens weren't redrawn. Merging it publishes the site (the guide changes). After merging:
redraw the screenshots, and fix store slide 7's alt text and caption in `docs/index.html` (it
shows the cover switched on).

### The "Mature Galene for later Play release" work (waiting for the owner)
A long-running stream that hardens the app without visual changes or a release (PRs #6 to #9,
#14, #20 to #22, all merged). Its last report (15 December) asked the owner for: the on-phone
checks below, a decision on stale branches, a moment for dependency updates, and a listen to the
fire's loudness (since raised in #25). Nothing from it is open in the repo.

## To do before the Play release, in order

1. **On a phone** (can't be done in CI; no emulator has run the MediaCodec decoder yet). Install
   the debug APK and go through `docs/play-store/RELEASE.md` ("On-device checks"). Above all:
   - long playback with the screen locked; notification and lock-screen controls;
   - headphones out, a phone call, unplugging during a call (stays silent until Play), the sleep
     timer across a pause;
   - mixing four sounds on a slower phone (no stutter), crossfades when adding or removing one,
     a ready-made mix starting at once from a tap;
   - the new sounds (waterfall, thunder, chimes, fan) and the louder fire: nothing startles, the
     fire isn't dull. (Other fire recordings already measured, cleanest first: `martats` 138018
     in use, `NoOneIsReal` 387128 mono, `mcmikai` 532191 60 s only, `uniuniversal` 620007;
     `tools/fire_candidates.py OUT` remakes them.)
   - a recording starts within about a second with no click at the loop; with Fire as the last
     sound, Play is heard at once; volume buttons lower media volume before Play;
   - the sea line drag feels right (40 dp a step) and costs little battery with the screen on;
   - the widget in a launcher; TalkBack; the largest font.
2. **Release to Play** (owner only), `docs/play-store/RELEASE.md`: create the app in Play Console,
   make the upload key and add the GitHub secrets, first release by hand to Internal testing, the
   App content forms (answers suggested there; `data-safety.md`), privacy policy URL, listing
   from `store-listing.md`, slides in `docs/play-store/screenshots/`, graphics in
   `docs/play-store/graphics/`.
3. **Owner's choices, any time:**
   - Merge PR #29 (above).
   - Feature graphic tagline still reads "Steady noise for focus and sleep."; say if it should
     mention mixing, then remake it with `tools/family_graphics.py` (command in `CLAUDE.md`).
   - Dependency updates lint lists (AGP 9, Kotlin 2.5, Compose BOM 2026.12 and others) touch the
     whole build; choose a moment.
   - Stale branches (none deleted; the owner decides). Fully merged: `ccr-b8a48d60-dtjtr9`,
     `claude/intelligent-bohr-hgyu1x`, `claude/confident-clarke-nyvti0`, `claude/merge-0.4.0`,
     `claude/admiring-tesla-cjy5sl`, `claude/project-thread-dtun29`,
     `chatgpt/handover-audit-20261215`. Unmerged and superseded: `claude/zen-goodall-2wl491`
     (old site wording), `claude/lyceum-android-journal-rwvg9x` (belongs to Lyceum).
   - The toolcrate.cc noise generator page and its Galene card (`toolcrate-site` repo) could
     mention nature sounds and mixing.
4. **Visuals** (optional): the brief below.

## Gotchas

- **Pushing to the default branch publishes the website.** The repo is public.
- **Shared files are not edited here.** `docs/family-look.md`, `docs/assets/site.css`, `site.js`,
  `docs/_layouts/default.html`, the fonts and family marks under `docs/assets/`, and
  `tools/family_graphics.py` come from `admintoolcrate/toolcrate-family` (`files/`, then its
  `tools/sync.py pr`, which opens a `family/sync` PR here).
- **The copy says "Sixteen sounds" but the app has seventeen** (5 noise + sea, rain, wind,
  bubbles, waterfall, thunder, chimes, fan + brook, birds, crickets, fire). It's in `README.md`
  and `docs/index.html` (meta description, slide 3, features). The wording was approved by the
  owner, so ask before changing it.
- **`AGENTS.md`'s "First assignment"** (the horizon opening and Tide accent) is done and out of
  date: the default accent is now Mono, not Tide. Its other rules still hold.
- **`PrivacyTest` fails the build** if `java.net`, sockets or WebViews appear in `src/main`. The
  manifest removes `INTERNET`. No microphone. `allowBackup` stays false.
- **Sound levels are tested.** Every sound sits at `NoiseSource.TARGET_RMS` (0.14);
  `NoiseSourceTest` and `NatureSourcesTest` check slope, loudness, clipping, stereo and hiss. If
  you touch a source, re-measure its `GAIN` (the test prints offsets) and listen to the WAVs.
- **`SiteTest`** checks the site's mix list against `Preset.ReadyMade`; change both together.
- **`Sound.fromKey("stream")` gives Bubbles** (old saved settings). Don't remove it.
- **Recordings are CC0 only**, bundled (about 6 MB, stored uncompressed in the APK), credited in
  `Sound.kt`, About and the site FAQ, made with `tools/prepare_recordings.py` (needs ffmpeg and
  numpy). Think twice before a fifth.
- **Docs move with code**: `ARCHITECTURE.md` (its last table says which docs each kind of change
  touches), `docs/guide.md`, the site's home page, README, store listing and privacy policy, in
  the same change.
- **House style**: no health claims, no gamification, no red, no exclamation marks, nothing that
  startles (every change fades). No model names in commits, code or docs.
- **Environment**: a cloud session needs the Android SDK and Maven hosts allowed (the
  "toolcrate Android" environment also allows freesound.org and Wikimedia for recordings). Some
  sessions can't reach the SDK and so can't draw screenshots; say so in the PR when that happens.

## What's built (reference)

- **Noise:** white, pink, brown, blue and violet (`sound/NoiseSource`), the same filters as the
  toolcrate.cc noise generator.
- **Nature, made live** (`sound/NatureSources`, built from `Dsp`): sea, rain, wind, bubbles,
  waterfall, thunder (far off, no cracks), wind chimes, fan. Stereo, never loop, soft at the top.
- **Nature, recorded** (`sound/Recordings`, `playback/AssetClips`): brook, birds, crickets, fire;
  CC0 from Freesound in `app/src/main/assets/sounds/`; decoded in the background, the last two
  kept; `LoopSource` plays from a random point with the end crossfaded into the start.
- **Playback** (`playback/`): one AudioTrack, stereo 48 kHz, a foreground media service with
  notification and lock-screen controls, audio focus, headphones-out, a wake lock. Crossfades and
  fades everywhere. The sleep timer (15 to 90 min) counts only while playing and fades out over
  the last 20 s. Previous/next go through the presets (your own, else the ready-made ones).
- **Home**, top to bottom: header (mark, name, a mono state or "28:14 left", Settings); the
  sound or mix name; the sea line; Play/Pause with a small Stop; Mixes (ready-made and your own,
  hold your own to delete); In the mix (icon, level slider, remove, then Save as preset); every
  sound by group (tap to add or remove, hold to play alone); volume and sleep timer.
- **Settings**: Appearance (Theme Light · Dark, Accent Mono · Slate · Sage · Dusk · Tide, Cover on
  opening, Widget transparency with a preview), Privacy, About (credits, version).
- **Widget** (`widget/NoiseWidget`): the sound, its status, Play/Pause; follows theme, accent and
  transparency.
- **Site** (https://galene.toolcrate.cc, `docs/`, Jekyll): heading and a still sea line, the
  app's screens in a phone, How it works, What it does, the eight mixes, Privacy, Questions;
  `/guide/`; privacy policy and delete-your-data pages. Plays no sound.
- **Play drafts** (`docs/play-store/`): `store-listing.md`, `privacy-policy.md`, `data-safety.md`,
  `RELEASE.md`, `graphics/`, `screenshots/` (seven slides).

## Brief: visuals for the site and app (for ChatGPT, or anyone making images)

The owner would like a few visuals added to the site, and to the app only where they fit
quietly. Draw them, then a coding session wires them in, runs the tests and redraws the
screenshots. Read `docs/family-look.md` first.

**The look.** Precise and quiet. Black line drawings on white, and the same drawings white on
true black (#000) in dark mode. Neutral greys only; at most the person's chosen accent, which the
code applies (so draw in one ink). Strokes about 1.5 px at 24 px, round caps and joins, no fills
or only flat ones. No gradients, glows, shadows, textures, 3D, photos, people, faces, hands,
babies, beds, brands, lettering, red, or anything that startles. Calm, still, much empty space.
The motif: a low moon over a level sea line; long, smooth swells, never jagged.

**Deliver** SVG (preferred: strokes only, `stroke="currentColor"`, `fill="none"`, a `viewBox`,
no embedded raster, under 10 KB) or, only where SVG can't work, PNG at 2x with a transparent
background (under 150 KB). Give each a file name, one line of plain alt text (what it shows), and
where it goes. Own work only, or CC0 with the source named (then credited on the site's FAQ).

**Where visuals would help (pick a few):**
1. *Site, Ready-made mixes* (`docs/index.html`, `#mixes`): a 24 px line icon per mix, built from
   the app's sound icons (`ui/components/SoundIcon.kt`). `docs/assets/mix-<name>.svg`.
2. *Site, The name* (the γαλήνη passage): a wide, quiet still sea at night, a low moon and its
   line on the water, about 1200x300. `docs/assets/calm-sea.svg`.
3. *Site, How it works*: three 48 px drawings (a card tapped, a timer dial with a short arc, a
   phone face down). `docs/assets/step-1.svg` to `step-3.svg`.
4. *Share image* (`docs/assets/og.jpg`, 1200x630): the mark, "Galene" and "Noise that never
   loops." on true black with one smooth sea line, text in Geist. JPG under 120 KB.
5. *App, only if calm:* a small moon-over-sea drawing at the top of About (120 dp wide), perhaps
   on the cover too. Android vector drawables from the SVG: no masks, filters or text.

**Don't** change the shared files, add anything loaded from the internet, add pictures to the
sea line, header or sound list, or put health claims in alt text or captions.

**Wiring in:** put files in place, add `alt` (or `aria-hidden` when decorative), check light,
dark and phone width with `cd docs && jekyll build`, add a test if a list must match the app,
then update `ARCHITECTURE.md`, this file and, if the app changed, the screenshots and guide.

## Decisions made with the owner

- Name: Galene (γαλήνη, a calm sea). Scope: a full app, site and Play drafts.
- Sounds by group (Noise, Water, Weather, Outdoors, Indoors); any mix with any, up to four ("mix
  and match or use them solo").
- Synthesize where it sounds right; CC0 recordings where it can't, bundled, never downloaded.
  Thunder far off and without cracks. The synthesized stream became Bubbles; the synthesized fire
  was replaced by a recording, and the first recording by a cleaner one.
- Default accent Mono (Tide read too blue). No colour scale or tick bar on home. Fussy baby is
  brown noise and a fan. The sea line is smooth. The site plays no sound.
- No release and no visual changes without the owner's say-so while the family look settles.
- Galene is first in the family's work order (Galene, Stagira, Lyceum, Kairos, Telos); see
  `STATUS.md` and `NEXT.md` in `admintoolcrate/toolcrate-family`.
