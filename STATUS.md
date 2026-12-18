# Galene: status

Where the app stands and what's next, written so a new assistant (or person) can take over cold.
Read this first, then `CLAUDE.md` (rules, layout, design language; they apply to any assistant,
not only Claude), then `ARCHITECTURE.md` (how it's built). The guide for people using the app is
`docs/guide.md`. Update this file in the same commit as any change it describes.

Last updated: 18 December 2026. Version 0.4.0 (not yet on Google Play).

## Handoff in one screen

- **What it is:** Galene, a free, offline noise machine for Android (Kotlin, Jetpack Compose,
  min SDK 26, target 36), package `cc.toolcrate.galene`. 19 sounds in five groups, up to
  four mixed at once, presets, eight ready-made mixes, a sleep timer, a widget. No ads, no
  accounts, no analytics, no internet permission. Part of the ToolCrate family (Stagira, Lyceum,
  Telos, Kairos, Galene) which shares one design language.
- **Repo:** `admintoolcrate/galene` (public). There is no `main`: the default branch is
  `claude/exciting-euler-mjnfev`, and **every push to it publishes galene.toolcrate.cc** (GitHub
  Pages from `docs/`). Work on a feature branch and open a PR; the owner authorized Galene merges after relevant checks pass on 18 Dec 2026.
- **Last verified** on 17 December 2026. The default branch included #29, #31 and the
  reconciled handover in #30 (`addfe20`). Check `git ls-remote --symref origin HEAD` and
  review open PRs before starting work.
- **Before release**, check playback on a real phone, refresh the Settings slide and follow
  the owner-only Play Console steps in `docs/play-store/RELEASE.md`.
- **The owner** is the only one who releases, deletes branches or touches Play Console. Galene PR merges are authorized after relevant checks pass; do not bypass CI.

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

### 18 Dec — Explicit sound selection and tuning

- #50 merged; Android build and visual review passed, large-text header fixed, all seven store images refreshed. Added visible noise tuning buttons, meaningful disabled/full-mix states, and a one-shot Replace mix choice in the sound library. Long press remains an available shortcut. Added UI interaction tests and replacement screenshot; guide and site text updated. No audio or preference schema change. Initial visual review passed; independently inspected compact and 200% font, full-mix replacement, library and timer renders. Build exposed a stale initial gallery caption; fixed caption to match first slide. All seven published-size PNGs refreshed and their Git blob hashes independently matched against the reviewed artifact. Remove temporary branch-only writer; final build pending.

### 18 Dec — Interaction and visual hierarchy

- Reorganised home around a single fixed transport, immediate volume and timer, active mix, compact presets and filterable sound library. Advanced layer controls disclose on demand; visible state and sea line reflect solo/mute. Kept family palette, Geist, horizon and reduced-motion behavior. Added navigation/filter tests and compact/large-font screenshots; new visual CI runs actual screens. Updated guide and website walkthrough. No audio asset or DSP changes. First build and visual rendering passed; 2x-font inspection exposed a split app name. Responsive header now measures text and moves timer status to a second line when required. Disclosure values stack at large text. Revised Build, visual review and screenshot refresh all passed. Independently inspected the 320 dp / 200% render: the app name and timer are now on separate readable lines. Reframed and regenerated all seven 1080 × 1920 store/website screenshots; checked the actual images against their captions. Physical TalkBack and device checks remain outstanding.
- #49 merged after Build and full-length field preview QA passed (40 cases, 4.6 dB solo spread, all five APK hashes verified).

### 18 Dec — Full-length public recording masters

- #48 merged; ordinary Android build, original intake tests and credential-free public retrieval all passed. All five full WAV originals were downloaded and mastered, with 100 s loops for sea, rain, wind and train and 55 s waterfall. Independently verified all five hashes and decoded stereo balance (worst absolute imbalance 0.13 dB), finite samples, and sample peaks below -2 dBFS. CI true peaks -2.6 to -6.7 dBTP. Source provenance and metrics are in artifact 17197257400 from run 50230520943.
- New full-length field preview workflow pins original and master hashes, preserves accurate BigSoundBank credits, runs actual mixer QA and verifies APK contents. Separate package cc.toolcrate.galene.fieldpreview; no production asset change and no listening approval yet. Build pending.
- Owner explicitly authorized merging Galene PRs after checks pass; keep independent branches, do not bypass CI, and do not initiate releases without separate approval.

### 18 Dec — Public-source alternatives

- #47 merged; Android build passed, original-mastering fixture failed because its 55 s duration was exactly the cut plus overlap and lacked the required 0.1 s margin. Corrected fixture to 56 s; CI pending.
- Reviewed five BigSoundBank stereo 48 kHz CC0 WAV candidates as a no-account alternative: sea 1446, rain 1019, waterfall 871, wind 904, train 636. Added separate manifest, provider-specific local and public-download intake, source-page license/title checks and exact published WAV link discovery. Public workflow attempts one download per sound, never guesses URLs or circumvents download controls, and uploads candidate reports even on failures. No audio files acquired yet, no production changes; listening and new CI pending.

### 18 Dec — Original recording intake and release QA gate

- #46 merged with green ordinary Android build, loudness audit and actual mixer QA: 40 renders, ordinary solo spread 3.0 dB; refined preview spread 3.2 dB, no failures. Both listening packs and refined APK were built.
- Reviewed the five candidate source pages, CC0 licenses and full original formats. Added original-only intake with authenticated metadata checks or explicit operator-confirmed local files, exact duration/rate/channel checks, longer loop targets, provenance hashes and stricter decoded mastering checks. No preview fallback. Manual Actions workflow needs optional Freesound OAuth2 token; local path works without CI credentials. Offline tests added; no original retrieved yet. All candidates require listening approval.
- Release CI now requires the actual mixer QA before signing/uploading. No release triggered or assets changed.

### 18 Dec — Fix the real wind playback outlier

- #45 ordinary Build passed (run 50227324814), fixing earlier UI regressions. Its preview actual-playback QA passed all 34 renders with 3.0 dB solo spread and exact packaged asset hashes. The ordinary actual-playback QA exposed a real problem: Wind at seed 317 measured -11.4 LUFS, versus -19.9 at seed 5, while the other solos were -19.7 to -17.2. Do not waive that failure.
- Reproduced the exact procedural wind algorithm independently with local Kotlin and FFmpeg at seven seeds. Tightened the gust range from 0.15–1.0 to 0.40–0.76 and added a -4.5 dB synth-only trim. Local 30-second source measurements predict -20.2 to -17.2 LUFS (3.0 dB spread, versus 8.5 before); the actual revised integrated mixer checks are pending. Recorded wind is already separately mastered and receives no extra trim. No boost or dynamic compressor.
- New QA renders six additional random wind sessions and gates their spread at 4 dB, retaining the 5 dB all-solo limit. Seed each voice independently in presets. Both ordinary and preview workflows export actual unnormalized mixer samples as FLAC listening packs. Added regression checks for seed-dependent wind level and recorded-vs-synth target handling. Device checks and production lossless originals still outstanding.

### 18 Dec — Playback acceptance and release readiness

- #44's isolated five-recording APK and loudness audit succeeded. Independently checked the exact APK: all five mastered asset hashes match its report. Ordinary build failed on two preset UI interaction tests; move preset management outside the nested horizontal scroller, preserve long press, and test the visible shelf separately. Do not claim ordinary build green until verified.
- New offline acceptance workflow renders actual Kotlin Mixer output (19 solos, eight presets, three tones, mute, left/right balance, half volume) from decoded bundled PCM using the same seam repair. Verify clipping, true peak, loudness span and controls, also in isolated preview; verify packaged masters by SHA-256. Not a substitute for Android codec/device listening.
- Handle short AudioTrack writes without dropping their tail; stop route recovery promptly when a pause/stop is pending. Limit decoded recordings to 120 seconds, validate sample rate/channels and close extractor on setup failure. Added writer regression tests. Physical route-change, memory and accessibility tests remain outstanding.
- Normal production sound assets remain unchanged; 24-second rain, wind and train loops are experimental excerpts, not final lossless sources.

### 18 Dec — Audio verification fixes

- Independently remastered the actual preview files and comparison excerpts: sea balance +2.75 to +0.09 dB (left minus right), loudness range 11.8 to 8.6 LU; waterfall -4.45 to -0.01 dB. Rain, wind and train now have 24-second audition-only loops from previously retrieved excerpts, not lossless originals. All five decoded masters passed local loudness, peak, size and balance gates. Reproducible isolated preview workflow reuses prior artifacts, avoiding timed-out downloads. No lossy candidate is promoted to production.
- Production Birds now uses a fixed gentle treble filter (2600 Hz one-pole, 65% wet). Decoded EQ measurement -14.3 LUFS; adjust its trim to -3.2 dB and include EQ in the loudness audit. Other sounds unchanged. Fixed nested preset click targets and ambiguous balance reset label after actual #42/#43 UI test failures; retest in CI.
- Physical listening and final lossless sources remain outstanding.

### 18 Dec — Mixer studio controls and efficiency

- Per-layer mute, temporary solo and smooth stereo balance. Mute and balance persist in mixes and presets; solo never persists and is cleared by selecting another mix or stopping. Legacy mix encoding is preserved for unchanged layers. Fully inaudible sources skip per-frame DSP. Added model, mixer, controller and UI regression tests. Device, accessibility, battery and CI checks pending.
- #42 merged; build still running when checked. Expanded field-recording audition remains independent; no production audio replacements.

### 18 Dec — Personal preset management

- Personal mix cards expose an Edit button and long-press action. Rename a saved preset without changing its sound, optionally replace it with the current mix, or delete after confirmation. Case-insensitive duplicate names are rejected during edits; save shows an explicit Replace action for existing names and allows replacement at the 12-slot limit. Edits and replacements keep the original position, do not start playback, and leave the ready-made presets intact. Added controller and Compose tests; UI screenshots and device checks pending.
- #41 Android build and tests passed and merged. The expanded recording audition remains separate and has not yet produced new assets.

### 18 Dec — Adjustable sleep fade

- Settings → Audio → Sleep fade now offers 5 or 20 seconds, or 1, 3 or 5 minutes. Default is unchanged. The fade counts within the timer, not after it, and changing the setting during an active fade applies to the next one. Added a generation guard against stale completion callbacks and controller, preference and Compose tests. Updated public and privacy documentation. Screenshots, accessibility, device listening and new build still need verification.
- #40 merged: Android build and audit passed; 9.2 dB raw versus 2.4 dB calibrated predicted spread, all 19 measured. The expanded recording audition was mastering candidates when checked; no production recordings changed.

### 18 Dec — Final calibration and expanded recording audition

- #39 merged; Android build and loudness audit passed. Raw span 9.2 dB; calibrated prediction 3.5 dB. Fresh measurements now support a further 1.1 dB rain, 0.6 dB sea and 0.5 dB waterfall attenuation. Expected span 2.4 dB; verify the new audit. Wind remains unboosted.
- Preview tooling now attempts sea, rain, waterfall, wind and night train, with alternative candidates for rain and train, download retries, job-local reuse and duration-aware loops. Masters account for current mixer trims. Added five offline Python regression tests. Still conditional on retrieval/mastering; no new assets are committed to the normal app. Listen on device before production selection; no release.

### 18 Dec — Perceived loudness consistency

- Actual measurements from the recorded-water artifact covered all 19 sounds: -20.6 to -10.7 LUFS before #38. Added fixed attenuation-only source trims towards -17.5 LUFS (no boost). Retuned water/wind remain untrimmed pending current measurements. Raw synthesis, saved mix levels, and tone controls are unchanged. Added mixer regression tests and a reproducible Loudness audit workflow. Verify new CI results and physical listening before merge.
- #38's Android build passed. #37's recorded-water preview succeeded for sea and waterfall; rain timed out. The preview uses lossy CC0 audio solely for audition; no production assets changed.

### 18 Dec — Measured source balance refinement

- Audition run 50219416673 succeeded: 12/12 level-matched samples available as the `galene-audio-audition` artifact. Analysis of the actual WAVs showed excess low-frequency energy in sea, rain, wind and waterfall versus the nearer field-recording candidates. Added source-specific bass relief and conservative gain compensation; noise colours and the train are unchanged. Added shelf and spectrum regression checks. Full details in `tools/audio-audition.md`.
- PR #37's normal Android build passed and merged. The separate recorded-water APK job was mastering candidates when last checked. No production recording was replaced and no physical listening was performed; verify new gain calibration on CI before merging.

### 18 Dec — Recorded-water audition APK

- Audio audition now attempts separate, level-matched water masters (sea, rain, waterfall) from verified CC0 sources, measures the full current sound library, and stages successful candidates into a separately installable debug APK. The ordinary app's source, assets and package ID are not changed by the committed tooling. Generated audio is not approved for production. The workflow reports per-source failures; previews are not a substitute for final lossless originals.
- PR #36's Android build job passed. The previous comparison job was still processing at the last check; listen to the candidate APK and verify the reports before selecting any replacements. On-device and accessibility checks remain pending.

### 18 Dec — Playback tone options

- Audio settings offer Original (unchanged), Soft and Deep. Two gentle low-pass filters are blended into the stereo mix with 150 ms ramps; there is no boost, no network, and no change to the original noise filters. The choice is global, not stored in individual presets, and persists locally.
- Added signal-level tests for transparency, spectral attenuation, channel balance and rapid changes, plus controller and persistence tests. Updated public copy and privacy/deletion descriptions. Review listening, screenshots (Settings and timer) and TalkBack before merge. PR #35's Android Build passed; the audition job was still in progress at the last check.

### 18 Dec — Custom sleep duration and audio audition preparation

- Custom sleep timer accepts 1–480 minutes (eight hours), with the original quick choices and Off retained. Duration persists across restarts. Layer sliders respond with a 100 ms ramp when the sounds are unchanged.
- Added regression checks for custom duration entry, bounds, persistence and responsive level edits. Updated app guidance and site copy. Refresh the timer store screenshot and verify light/dark, large type and TalkBack before merging.
- PR #34 passed the GitHub Build workflow. Physical listening and four-recording memory checks still pending. The field-recording shortlist and level-matched audition workflow below are for review, not approved app assets.

### 18 Dec — Audio quality and playback polish (draft)

- Sea and thunder event tails taper smoothly instead of resetting at a nonzero level.
  Rain has less prominent synthetic puddle pings and sharp close drops; chimes have a gentler onset and softer upper partials.
- While playing, transitions wait for new recordings to decode. Master volume changes glide over 80 ms; the cache holds up to four clips to avoid redundant decoding when preparing a full recorded mix.
- Added regression coverage for deferred crossfades, superseding a pending selection, volume ramps and event tails. Android build, source RMS remeasurement and listening remain pending; do not merge before those checks. Check four-recording memory use on a lower-memory phone.
- Next audio direction: compare the sea, rain, wind, waterfall and train against clean CC0 field recordings. Prefer natural texture to synthetic hiss; retain offline playback, stable sound keys, credit provenance, and a small APK. Master and audition any replacement before bundling it.

### 17 Dec, [#32](https://github.com/admintoolcrate/galene/pull/32) — Website copy

- The homepage explains the name once. “Galene comes from γαλήνη, the ancient Greek
  word for a calm sea.” The homepage and support page no longer quote the app’s About
  screen. The support page explains optional donations and what to include in a playback
  report.
- The walkthrough, gallery and FAQ describe how to mix sounds, adjust levels and use
  the sleep timer. They also explain what happens when a call interrupts playback.
  The changes are local to Galene. Android playback and shared family files are unchanged.
- **Automated checks.** The debug APK built and all 114 tests passed, including a new
  check that the gallery’s initial caption matches the first slide. Lint found 24 warnings
  and no errors. Jekyll built the site. Chromium checked both pages in light and dark
  at seven widths from 320 to 1440 px, keyboard navigation through all seven slides,
  FAQ expansion, reduced motion and the one-time swell. The external Ko-fi frame was
  stubbed during testing.
- **Physical playback remains pending.** Follow the phone checklist below, including
  listening to Leaves, Night train and Fire. Refresh the Settings slide separately.

### 17 Dec, #31 — Sound and website review

- 19 sounds, 15 made live. Leaves uses separate clusters of rustles in each ear under a
  shared gust. Night train pairs the wheel sounds over a low carriage rumble. Both are
  synthesized offline. The old site count was one short before these additions.
- The same CC0 fire master was rebuilt from the source with more headroom. FFmpeg measured
  the decoded Vorbis at −12.6 LUFS and −1.5 dBTP, previously −12.5 LUFS and +3.1 dBTP.
  The preparation script now checks the encoded files. All four passed the −1 dBTP ceiling.
- On the decoder worker, the final 50 ms overlaps the start to smooth codec boundaries.
  Linked stereo peak control protects the balance when layers peak together. The sleep
  fade calculates from its endpoint to avoid accumulated rounding over 960,000 frames.
- **Automated checks** — the debug APK built. All 112 tests and 30 screenshot tests passed.
  Lint reported 24 warnings and zero errors. The one-minute seeded renders
  of both new sounds measured within 0.01 dB of target RMS. In the 20-second clipping
  check all synthesized nature sounds had zero clipped samples. This is a sample-level
  check, separate from the decoded recording true peaks above.
- A follow-up to audition is optional loudness matching. At the same RMS, 30-second
  renders measured −20.6 LUFS for Wind and −10.7 LUFS for Blue. Preserve existing
  preset balances by default and compare on real speakers before changing gain policy.
- **Website** — the gallery now sits beside the steps on wide screens. The opening moves
  once for 4.5 seconds unless reduced motion is on. The site stays silent. The eight
  mix icons, animation and gallery styling live only on the Galene page. Jekyll and
  Chromium checked light and dark, arrow keys and all seven slides at 320–1440 px.

### 17 Dec, #29 — Cover and contrast

- Galene opens straight to Home by default. People who turned on the cover keep it
  (`AppearanceTest`). Buttons, chips and accent choices now have outlines with 3:1 contrast
  (`Mono.Outline` #8E8E8E by day, `Mono.NightOutline` #636363 at night). `ContrastTest` checks
  the contrast required by toolcrate-family#17.

### Earlier work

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

### Refresh the Settings slide

Store slide 7 still shows the cover switched on. When redrawing the screenshots, check
that `docs/play-store/screenshots/7-settings.png` shows it off and update its alt text in
`docs/index.html`. Check the caption against the new image too.

### The "Mature Galene for later Play release" work (waiting for the owner)
A long-running stream that hardens the app without visual changes or a release (PRs #6 to #9,
#14, #20 to #22, all merged). Its last report (15 December) asked the owner for: the on-phone
checks below, a decision on stale branches, a moment for dependency updates, and a listen to the
fire's loudness (since raised in #25). Nothing from it is open in the repo.

## To do before the Play release, in order

1. **On a phone** (can't be done in CI; no emulator has run the MediaCodec decoder yet). Install
   the debug APK and go through `docs/play-store/RELEASE.md` ("On-device checks"). Above all:
   - long playback with the screen locked; notification and lock-screen controls;
   - with the sleep timer running, test an ordinary call and a second call during which
     headphones are unplugged. Unplugging or pressing Pause must cancel automatic resume.
     Confirm the speaker stays silent until Play and the timer continues from the time left.
   - mixing four sounds on a slower phone (no stutter), crossfades when adding or removing one,
     a ready-made mix starting at once from a tap;
   - **Physical playback pending.** Listen to Leaves and Night train separately and together
     on headphones and a phone speaker. Compare Fire with the previous build at matched
     volume. Listen for sudden peaks in waterfall, thunder, wind chimes and fan.
     (Other fire recordings already measured, cleanest first: `martats` 138018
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
- **Sound count.** The app, README and website list 19 sounds (five noise colours, ten
  synthesized nature sounds and four recordings). Keep the site description, slide 3
  and feature list in step with the app.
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
  numpy). Run `python3 tools/prepare_recordings.py --check` to measure the bundled files offline.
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
  waterfall, thunder (far off, no cracks), wind chimes, leaves, night train and fan.
  Stereo, never loop, soft at the top.
- **Nature, recorded** (`sound/Recordings`, `playback/AssetClips`): brook, birds, crickets, fire;
  CC0 from Freesound in `app/src/main/assets/sounds/`; decoded in the background, up to four
  kept. The decoder worker crossfades the join and `LoopSource` starts at a random point.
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
- **Site** (https://galene.toolcrate.cc, `docs/`, Jekyll): the sea line settles after one
  swell and stays still with reduced motion. The compact gallery sits beside How it works
  on wide screens. The site includes What it does, the eight mixes, Privacy, Questions,
  `/guide/`, privacy policy and delete-your-data pages. Plays no sound.
- **Play drafts** (`docs/play-store/`): `store-listing.md`, `privacy-policy.md`, `data-safety.md`,
  `RELEASE.md`, `graphics/`, `screenshots/` (seven slides).

## Brief for site and app visuals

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
1. **Done in #31.** *Site, Ready-made mixes* (`docs/index.html`, `#mixes`): a 24 px line icon per mix, built from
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

Audio output ownership: retiring audio threads cannot continue rendering into a new session or replace its track. Decode loops now abandon a stalled codec rather than monopolising the single worker. These changes require physical route-change and battery testing.
