# Getting Galene into Internal testing on Google Play

Items marked **(you)** need your accounts or decisions; everything else is set up in this repo.
This follows Stagira's `docs/play-store/RELEASE.md` (same developer account, ToolCrate) and the
Play rules it cites as of October 2026. Re-check anything marked *verify* in Play Console itself.

Internal testing is the right first step: a release reaches the testers you list within minutes,
without store review, and the store listing doesn't have to be finished. It's also the first time
Galene runs on real phones, so use it for the on-device checks at the end.

## 1. Create the app (you)

In [Play Console](https://play.google.com/console) (the ToolCrate account): **Create app** →
name *Galene – White Noise & Nature*, **App**, **Free**. The package name `cc.toolcrate.galene` is fixed
forever once the first bundle is uploaded.

## 2. Upload key (you, once)

On your own computer:

```sh
keytool -genkeypair -v -keystore upload-keystore.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Keep the file and passwords in your password manager; never commit them (`.gitignore` blocks
`*.jks` and `keystore.properties`). Then either build locally (copy `keystore.properties.example`
to `keystore.properties`, run `./gradlew bundleRelease`) or add these GitHub secrets
(**Settings → Secrets and variables → Actions**) so CI builds it:

- `UPLOAD_KEYSTORE_BASE64` — output of `base64 -w0 upload-keystore.jks`
- `UPLOAD_STORE_PASSWORD`, `UPLOAD_KEY_ALIAS` (`upload`), `UPLOAD_KEY_PASSWORD`

## 3. First release, by hand (you)

Play's upload API can't make an app's very first release, so the first bundle goes in manually:

1. **Actions → Build → Run workflow**, tick **release**. Download the `galene-play-bundle` artifact.
2. Play Console → **Testing → Internal testing → Create new release**, accept **Play App Signing**,
   upload `app-release.aab`, save, roll out.
3. **Testers** tab: create an email list (up to 100 people), copy the **opt-in link** and send it.

### Later releases, automatically (optional)

Create a Google Cloud service account, invite it in Play Console (**Users and permissions**) with
release rights for Galene, and add its JSON key as the secret `PLAY_SERVICE_ACCOUNT_JSON`. After
that, pushing a tag like `v0.1.1` builds, signs and uploads to Internal testing on its own.
Nothing goes further than Internal testing without you pressing **Promote release**.

## 4. App content (you, before testers can install — about 20 minutes)

Play asks for these even for internal tests. Suggested answers:

| Section | Answer |
|---|---|
| Privacy policy | Public URL of `privacy-policy.md` (step 5) |
| Ads | No |
| App access | All functionality available without special access |
| Content rating | All other app types; no violence, no user-to-user content, no purchases |
| Target audience | **18 and over** (keeps it out of the Families programme; your call) |
| Data safety | See [`data-safety.md`](data-safety.md) |
| Health apps | None: Galene plays noise and makes no health claims |
| Foreground service | `mediaPlayback`; description and a short video, see [`data-safety.md`](data-safety.md) |
| Government, financial features, news | No |

## 5. Privacy policy URL (you)

Play needs it at a public web address. `docs/` is the Galene website (galene.toolcrate.cc), which
also carries the policy. This is done: GitHub Pages publishes `docs/` from the default branch,
`claude/exciting-euler-mjnfev`, on every push, and the domain is set up (`docs/CNAME`).

- Privacy policy: `https://galene.toolcrate.cc/privacy/`
- Delete your data: `https://galene.toolcrate.cc/delete-data/`

Before entering them in Play Console, open both to check they load over HTTPS.

## 6. Audio release acceptance

The release workflow now requires the actual Kotlin mixer audio QA before signing or uploading a bundle. Review the report (`release-audio-qa`) and still perform the physical checks below. This automated gate does not imply subjective listening approval. Experimental preview recordings are not release assets. See `tools/original-recordings.md` for the process to obtain, master and review longer lossless originals. Do not commit credentials or promote preview excerpts.

## 7. On-device checks for testers

These can't be done in CI:

- Play brown noise, lock the phone, wait ten minutes: it is still playing, with no gaps or clicks.
- Pause, play, stop and previous/next from the notification and from the lock screen (next
  stays within Noise or Nature).
- Pull headphones out while it plays: it pauses. Take a phone call: it pauses, then resumes.
- With a timer running, unplug headphones during a call. End the call and check the speaker
  stays silent and the timer stays paused. Press Play and check the countdown continues.
  Repeat with Pause from a headset during the call instead of unplugging.
- Set a 15 minute timer, pause halfway for a while, resume: it stops 15 minutes of playing after
  it started, fading out over the last twenty seconds.
- The sea line: it moves while playing and stops when paused; with animations off (Settings →
  Accessibility) it is drawn still. Drag it up and down: one colour per small step, the name
  and scale follow, and while paused it doesn't start playing. With TalkBack, the line offers
  Brighter and Deeper. With a timer on, it sinks slowly as the time runs out.
- Mixing: while playing, tap Rain into brown noise, then Fire: each fades in, and the whole stays
  as loud as one sound. Move a level slider: it glides, no steps or clicks. Take sounds out: they
  fade. Hold a sound: it plays alone. Try four at once on a slow phone: no crackle or stutter.
- With the phone locked and nothing playing, open Galene and tap Fussy baby: it plays at once.
  Swipe the Mixes row; each card plays its mix. Hold a ready-made one: nothing to delete.
- Save a mix as a preset, close the app, open it: the mix and the preset are there. Next and
  previous in the notification go through the presets. Delete one.
- The new sounds, a few minutes each on headphones: thunder never startles (rolls swell in, no
  crack), leaves rustle without sharp ticks, the train rolls without jolts, wind chimes ring
  softly with no clicks, the fan is steady, the waterfall isn't hissy.
- Switch sounds while playing, within and across Noise and Nature: one fades into the next.
  Compare brighter noise with Wind and note any large perceived level changes.
- Listen to each nature sound for a few minutes, on headphones and on the speaker: nothing
  harsh, no clicks, nothing that sounds like a loop. For the recordings (brook, birds, crickets,
  fire), listen across the loop point (about a minute and a half in): no gap or click, and a
  first start takes under a second while it decodes.
- Add the widget: it shows the sound and Play. Tap Play with the app closed (swiped away): the
  last sound starts, not brown noise, and the widget turns to Pause. Change the sound in the app,
  pause from the notification: the widget follows. Tap anywhere else on it: Galene opens, with
  no cover.
- Settings: Light and Dark change the app, the status bar and the widget at once; with neither
  chosen, switching the phone's dark mode changes the widget too. Widget transparency 0 %, 50 %
  and 100 % look as the preview shows. Each Accent changes the buttons, the chosen tab and the
  widget's button; with the theme following the phone, the widget's accent follows the phone's
  dark mode too (on Android 12 and later). Cover on opening off: the app opens straight to home.
- TalkBack: every control is read with its name and state; largest font: nothing clipped.

## Before closed testing or production

- New **personal** developer accounts must run a closed test with **at least 12 testers opted in
  for 14 days** before production access (organisation accounts are exempt). Internal testing
  doesn't count toward it.
- Store listing text: [`store-listing.md`](store-listing.md); graphics in `graphics/` and
  `screenshots/`.
