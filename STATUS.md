# Galene: status

Where the app stands and what's next, so a new chat can pick it up. Read `CLAUDE.md` first
(rules, layout, design language), then this. Update this file when something here changes.
How it's built: `ARCHITECTURE.md`. The guide for people using it: `docs/guide.md`.

Last updated: 15 December 2026, version 0.4.0.

## Horizon and Tide (in review)

- The site uses the synced family horizon and approved copy. Choosing a colour while
  paused stays silent. Listen starts a local looping Web Audio sample and Pause fades it out.
- Tide is the default for the site, app and widget. All saved accents, including Mono, win.
  The Android horizon, accessible tuning and timer animation are still ahead.
- Chromium checked all five samples, keyboard activation, rapid toggles and reduced motion
  across phone and desktop layouts using a Liquid preview. Jekyll is unavailable here.
- Gradle distribution download refused. Check branch CI and regenerate Android screenshots
  on an SDK machine before replacing the current Mono examples and updating slide 7 alt text.
  Phone checks below remain open. Merging to the default branch publishes the site.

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
- CI runs lint (errors fail the build, findings print in the log); unused code removed.
- Lint's remaining warnings are dependency updates (AGP 9, Kotlin 2.5, Compose BOM 2026.12 and
  others), an unused colour and widget layout hints; they wait for the family rework, since they
  touch the build or the look.
- **Stale branches** (none deleted; the owner decides): `ccr-b8a48d60-dtjtr9`,
  `claude/intelligent-bohr-hgyu1x`, `claude/confident-clarke-nyvti0`, `claude/merge-0.4.0`,
  `claude/admiring-tesla-cjy5sl` are fully merged. `claude/zen-goodall-2wl491` (a site wording
  change, superseded) and `claude/lyceum-android-journal-rwvg9x` (a Lyceum quotation note that
  doesn't belong here) are unmerged and a week old.

## Where Galene sits in the family's plan
- Galene is **first** in the family's work order (Galene, Stagira, Lyceum, Kairos, Telos): see
  `STATUS.md` and `NEXT.md` in `admintoolcrate/toolcrate-family`. Its to-do items there (and in
  Todoist, 🧰 ToolCrate › Galene) are the ones below; tick them there when they're done.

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
- **UI:** the family's new look, "precise and quiet" (branch `claude/new-look-galene`, not yet
  merged): Geist and Geist Mono, black and white with a chosen accent, small corners. Home has the
  header row (mark, name, the state in mono, Settings), the sound as its title with the sleep
  timer as tally ticks, a Noise | Nature switch, the sound list with small line drawings, volume
  and the timer. Settings has Appearance (Theme Light · Dark, following the phone until chosen;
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


## Cross-developer handover (15 December 2026)

- A second development session inspected Galene's conventions, architecture and current priorities, alongside the shared `toolcrate-family/STATUS.md`, `NEXT.md` and approved `design/identities.md`.
- The approved sea-line identity (horizon home, tuning interaction, Tide default, website opening) is the next substantial code/design item. **Not implemented in this branch.** The shared family components and site openings belong in `toolcrate-family` first; do not make competing edits to copied assets in Galene.
- Before changing the horizon UI, resolve the interaction safely: direct dragging should not unexpectedly play audio, should have accessible alternatives for TalkBack and motor accessibility, and must preserve fade behaviour, the five sound colours and the existing noise/nature controls. Respect reduced-motion settings.
- Device-dependent checks remain blocked on an actual Android phone: widget, MediaCodec recordings, timer and audio focus. Do not mark them passed from Robolectric alone.
- **Coordination:** review the current shared-family identity rollout and other in-flight branches before coding. Work on a separate branch and PR; never push the Galene default branch (it publishes the site). No release without owner approval.
- **Verification:** this is a documentation-only handover; Android build and tests have **not** been run for this note.

## To do, in order
1. **Check the widget and settings on a phone** (with item 4): see the new lines in
   `docs/play-store/RELEASE.md`. Robolectric draws the widget, but no launcher has shown it yet.
2. **Store graphics** are current as of 14 December: seven slides (the seventh is Settings with the
   widget preview), captions and alt text checked in `docs/index.html`;
   `tools/family_graphics.py` reproduces the committed icon and feature graphic. (The shared
   script can now draw in the cover's colours; only Kairos uses that so far.)
3. **Fire loudness: the owner is choosing by ear.** The bundled fire is -20.8 LUFS, the other
   recordings about -12.3 (8.5 dB quieter; -7.2 dB by RMS), with crackles already peaking at
   0.94, so it can only get louder by turning the crackles down. `tools/fire_candidates.py OUT`
   makes two candidates without touching the bundled file:
   - `fire-matched.ogg`: -12.4 LUFS; crest factor 23.7 → 14.2 dB, and less top end (energy above
     6 kHz 18 % → 8 %): the crackles are softer and duller.
   - `fire-halfway.ogg`: -16.6 LUFS; crest 19.0 dB, above 6 kHz 12 %.
   When the owner picks one, copy it over `app/src/main/assets/sounds/fire.ogg`, put the LUFS
   step into `prepare_recordings.py` (so a rebuild gives the same file), and play it on a phone.
   If neither is right, try a denser recording. The candidates already measured, cleanest first:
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
- A session without the Android SDK (the Default environment can't download it) can't build
  here: push to its branch and let CI build and test.
- If a session starts in the Default environment, Gradle can't reach Google's Maven: move to
  "toolcrate Android". Its setup script runs only on a fresh machine; on a kept one, install the
  SDK by hand (cmdline-tools, `platforms;android-36`, `build-tools;36.0.0`) and point
  `local.properties` at it.
- The cloud environment "toolcrate Android" allows the Android SDK and Maven hosts, plus
  freesound.org, cdn.freesound.org, commons.wikimedia.org and upload.wikimedia.org (for
  recordings).
- `prepare_recordings.py` needs ffmpeg and numpy, and caches downloads in the system temp folder.
