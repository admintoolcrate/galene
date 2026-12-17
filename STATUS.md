# Galene: status

Where the app stands and what's next, so a new chat can pick it up. Read `CLAUDE.md` first
(rules, layout, design language), then this. Update this file when something here changes.
How it's built: `ARCHITECTURE.md`. The guide for people using it: `docs/guide.md`.

Last updated 17 December 2026, version 0.4.0.

## Sound and website review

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
- **Physical playback pending** — check Leaves and Night train separately and together
  on headphones and a phone speaker. Compare Fire with the previous build at matched
  volume. Check recorded joins and four simultaneous layers on a slower phone.
  See the full list below and `docs/play-store/RELEASE.md`.

## Playback during interruptions

- The service keeps listening for headphones coming out during a call. A disconnect or a
  Pause command cancels automatic resume. Play continues the remaining sleep timer.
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
- **Nature, made live** (`sound/NatureSources`): sea, rain, wind, bubbles, waterfall, thunder, wind
  chimes, leaves, night train and fan. They're in stereo,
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
- **UI:** the family's look, "precise and quiet": Geist and Geist Mono, black and white with a
  chosen accent (Mono by default), small corners. Home, top to bottom:
  - the header row (mark, name, a mono state or "28:14 left", Settings);
  - the sound or mix's name, large;
  - the sea line drawn from what's playing. It is smooth by design: at most eight waves across,
    no sharp bends (`HorizonShapeTest`). Drag it up for brighter, down for deeper. It's still
    with animations off and sinks as the timer runs;
  - Play/Pause with a small Stop;
  - Mixes: the eight ready-made ones and your own, as one-tap cards (hold your own to delete);
  - In the mix: each sound with its icon, a level slider and a remove button, then Save as preset;
  - every sound by group (Noise, Water, Weather, Outdoors, Indoors) with an icon: tap to add or
    remove, hold to play it alone;
  - volume and the sleep timer.

  Settings has Appearance (Theme Light · Dark, following the phone until chosen; Accent Mono ·
  Slate · Sage · Dusk · Tide; Cover on opening; Widget transparency with a preview), a Privacy
  line and About (credits, version).
- **Widget** (`widget/NoiseWidget`): the sound, its status and a Play/Pause button; the rest opens
  the app. Follows the theme, the accent and the transparency setting.
- **Site:** https://galene.toolcrate.cc (`docs/`). The opening is the heading and one smooth,
  sea line. The site plays no sound. Then the walkthrough with the app screens, What it does, the eight ready-made mixes (`SiteTest` keeps them in
  step with the app), Privacy, Questions. `/guide/` walks through every screen.
- **Documentation:** `ARCHITECTURE.md` (app and site) and `docs/guide.md` (for people using it).
  Keep both current with every change.
- **Play drafts:** `docs/play-store/` holds the listing, privacy policy and `RELEASE.md` with the
  on-device checks.
- **toolcrate.cc** (`toolcrate-site` repo): the noise generator page links to Galene, and the
  other-crates page has a Galene card.


## Sea-line rollout (Galene #16–#18)

- The family opening landed in #18, with Tide as the default; Galene now starts in Mono. The
  site's Web Audio preview was removed on 16 December (galene#27, toolcrate-family#13): no
  samples. Saved accents still win on Android.
- Android's home now has the sea line (`ui/home/HorizonShape`, drawn in `HomeScreen`): it follows
  the chosen sound, is drawn still with animations off, tunes by drag or by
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

## Cover off by default, outlines at 3:1 (17 December 2026)

- The cover on opening is off until chosen (`cover_on_opening` absent = off), so Galene opens
  straight to home; anyone who turned it on keeps it. A new outline grey (`#8E8E8E` by day,
  `#636363` at night) is the Material outline role, so buttons, chips and the accent choices have
  3:1 edges; `ContrastTest` checks it. Follows the family guide (toolcrate-family#17).
- When the store screenshots are next redrawn, slide 7 will show the cover switched off: update its
  alt text in `docs/index.html` then.

## To do, in order
The next release checks require a phone and the owner’s listening review.

1. **On a phone** (can't be done here; no emulator has run the MediaCodec decoder yet). Install
   the debug APK and go through `docs/play-store/RELEASE.md` in order. Above all:
   - long playback with the screen locked; notification and lock-screen controls;
   - headphones out, a phone call, the sleep timer across a pause;
   - mixing: four sounds at once on a slower phone (no stutter), crossfades when adding or
     removing one, a ready-made mix starts at once from a tap;
   - the new sounds (leaves, night train, waterfall, thunder, wind chimes, fan) and the louder fire: does anything
     startle, is the fire too dull? (Other fire recordings already measured, cleanest first:
     `martats` 138018 in use, `NoOneIsReal` 387128 mono, `mcmikai` 532191 60 s only,
     `uniuniversal` 620007; `tools/fire_candidates.py OUT` remakes the compared versions.)
   - a recording starts within about a second, with no click at the loop;
   - the sea line: the drag feels right (40 dp a step), little battery with the screen on;
   - the widget in a launcher; TalkBack; the largest font.
2. **Release to Play** (owner only): steps in `RELEASE.md`. The store slides are current.
3. **Owner's choice, any time:**
   - The Play feature graphic's tagline still reads "Steady noise for focus and sleep." (the
     family's table in `family-look.md`). Say if it should mention mixing; then remake it with
     `tools/family_graphics.py`.
   - Dependency updates lint lists (AGP 9, Kotlin 2.5, Compose BOM 2026.12 and others) touch the
     whole build; choose a moment.
   - The other four sites get toolcrate-family#13's `site.css`/`site.js` at their next sync
     (`tools/sync.py pr` there); it only changes Galene's parts.
   - Mention the nature sounds and mixing on the toolcrate.cc noise generator page and Galene
     card (`toolcrate-site` repo, not reachable from a Galene session).
4. **Visuals:** see the brief below. Optional; only where they help.

## Brief: visuals for the site and app (for ChatGPT, or anyone making images)

The owner would like a few visuals added to the site, and to the app only where they fit
quietly. This brief is for ChatGPT (or another image maker) to draw them; a Galene coding
session then wires them in, runs the tests and redraws the screenshots. Read
`docs/family-look.md` first: it is the design language for the app and the site.

**The look, in short.** Precise and quiet. Black line drawings on white, and the same drawings
white on true black (#000) in dark mode. Neutral greys only; no colour except, at most, the
person's chosen accent, which the code applies (so draw in one ink). Strokes about 1.5 px at
24 px (scale up evenly), round caps and joins, no fills or only flat ones. No gradients, glows,
shadows, textures, 3D, photos, people, faces, hands, babies, beds, brands, text or lettering in
the image, red, or anything that startles. Calm, still, a lot of empty space. The motif is
Galene's own: a low moon over a level sea line; long, smooth swells, never jagged.

**Deliver** SVG (preferred: strokes only, `stroke="currentColor"`, `fill="none"`, a `viewBox`, no
embedded raster, under 10 KB each) or, only where SVG can't work, PNG at 2x with a transparent
background (under 150 KB). Give each a file name, one line of alt text in plain words (what it
shows, not what it means), and where it goes from the list below. Own work only, or CC0 with
the source named (it is then credited on the site's FAQ).

**Where visuals would help (pick a few, not all):**
1. **Done in the sound review.** *Site, Ready-made mixes* (`docs/index.html`, `#mixes`): a small line icon beside each of the
   eight mixes, built from the app's own sound icons (`ui/components/SoundIcon.kt` draws them:
   colours as sine waves, sea, rain, wind, brook, birds, crickets, fire, bubbles, waterfall,
   thunder, chimes, fan). 24 px, same stroke. File names `docs/assets/mix-<name>.svg`.
2. *Site, The name* (the γαλήνη passage): one wide, quiet drawing of a still sea at night, a
   low moon and its line on the water. About 1200x300, mostly empty. `docs/assets/calm-sea.svg`.
3. *Site, How it works*: three tiny drawings for the three steps (a card tapped, a timer dial
   with a short arc, a phone face down). 48 px. `docs/assets/step-1.svg` to `step-3.svg`.
4. *Share image* (`docs/assets/og.jpg`, 1200x630, the picture link previews show): the mark,
   "Galene" and "Noise that never loops." on true black, with one smooth sea line. Text is
   allowed here only, in Geist (`docs/assets/fonts/`). JPG under 120 KB.
5. *App, only if it reads as calm:* one small drawing at the top of About (the moon over the sea
   line, 120 dp wide), and perhaps the same, smaller, on the cover shown on opening. Android vector
   drawables are made from the SVG (`res/drawable/`, `android:strokeColor="?attr/colorOnSurface"`
   or set in code), so keep paths simple: no masks, no filters, no text.

**Don't:**
- change the shared files (`docs/assets/site.css`, `site.js`, `docs/_layouts/default.html`, fonts,
  family marks): style changes go through `admintoolcrate/toolcrate-family`;
- add anything that loads from the internet (the app has no network permission; the site
  serves its own files);
- add pictures to the sea line, the header or the sound list: those are kept bare on purpose;
- add health claims in alt text or captions ("for better sleep", "soothes").

**Wiring in (the coding session's part):** put the files in place, add `alt` (or `aria-hidden`
when a picture only repeats the text), check light, dark and phone width with `cd docs && jekyll
build`, add a test if a list of images must match the app (as `SiteTest` does for the mixes),
then update `ARCHITECTURE.md`, this file and, if the app changed, the screenshots and the guide.

## Decisions made with the owner
- Name: Galene (γαλήνη, a calm sea). Scope: a full app, site and Play drafts.
- Sounds are listed by group (Noise, Water, Weather, Outdoors, Indoors), and any of them mix
  with any other, up to four (the owner: "mix and match or use them solo").
- Synthesize where it sounds right; use CC0 recordings where it can't (birds, crickets, fire, a
  brook). Recordings are bundled, never downloaded. Thunder was added at the owner's request, far
  off and without cracks, so it doesn't startle.
- Default accent Mono (the owner found Tide too blue). No colour scale or tick bar on home (the
  owner found them redundant). Fussy baby is brown noise and a fan (the owner's choice over white).
  The sea line is smooth. The site plays no sound.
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
- `python3 tools/prepare_recordings.py --check` measures the bundled files offline.
- `prepare_recordings.py` needs ffmpeg and numpy, and caches downloads in the system temp folder.
