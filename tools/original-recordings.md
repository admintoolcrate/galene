# Long-loop original recording intake

The existing refined preview is already technically verified. It is not the final sound library. The rain, wind and train in that preview are short excerpts. The new intake uses full lossless originals, checked against source metadata, and creates **review candidates only**. All five source pages were reviewed on 18 December 2026 for their CC0 dedication and original format.

| Sound | Original source | Duration | Planned loop |
| --- | --- | ---: | ---: |
| Sea | [SamsterBirdies — Calm ocean waves](https://freesound.org/s/578524/) | 2:59.710 FLAC | 100 s |
| Rain | [deadrobotmusic — Tahoe Rain 1](https://freesound.org/s/687087/) | 3:52.611 WAV | 100 s |
| Waterfall | [nsmusic — Waterfall](https://freesound.org/s/321886/) | 1:03.958 WAV | 48 s |
| Wind | [greysound — Clark's Tower Ambience 4 RX.flac](https://freesound.org/s/547922/) | 7:40 FLAC | 100 s |
| Train | [binxa — Ambience inside Train](https://freesound.org/s/595828/) | 13:54.562 WAV | 100 s (provisional cut) |

The wind includes occasional birds and tree creaks; the train source mentions announcements and stations. Reject distracting or intelligible speech, or choose another section with `--sound train --start SECONDS`. The previous 35.8 s train original is too short for this long-loop policy. No algorithm can establish subjective suitability or absence of all distracting sounds.

## Obtain originals

Freesound's [original-download API](https://freesound.org/docs/api/resources_apiv2.html) requires OAuth2. A normal public preview URL or API key is not enough. No account is needed to run tests or play Galene. For CI, configure the optional repository Actions secret `FREESOUND_ACCESS_TOKEN` with an authorized OAuth2 access token, then run **Original recording mastering** manually. The job checks source identity and CC0 in authenticated metadata. Do not send the token in chat, commit it, or include it in reports. This workflow does not upload the original WAV/FLAC files.

Alternatively, download originals while signed in at Freesound, place them outside the app directory as `578524.flac`, `687087.wav`, `321886.wav`, `547922.flac` and `595828.wav`, then run:

```sh
python3 tools/master_originals.py --originals /path/to/originals --out /path/to/candidates --confirm-originals
```

Local provenance is operator-confirmed; matching metadata does not prove authenticity. The tool rejects shortened or lossy inputs, mismatched duration/sample rate/channels and loops under 45 seconds. It masters through the previously verified balance, sea surge control, overlap and true-peak pipeline, and records the original and resulting SHA-256, selected start, playback calibration and source URL. Strict final gates include +/-0.5 dB channel balance, -2 dBTP maximum, +/-0.5 LU from target and <2 MB per encoded file. No application files are changed. All entries remain marked not approved.

## Approval

1. Confirm the original provenance, candidate report and exact cut. Listen to the full loop and repeated join, in headphones and on a phone speaker; reject intrusive events, recurring rhythm, harshness or imbalance.
2. Select the approved masters individually. Change Sound.kt, assets and credits in a reviewed PR. Keep the existing synth for any rejected candidate. Do not call a preview or transcode a lossless original.
3. Re-run the actual mixer QA and review all affected presets on device. The release workflow enforces digital QA before signing/uploading, not listening approval.

Originals are not required for the existing offline synthesized library. No production recording is promoted by this workflow.

## Alternative: BigSoundBank (no account)

Joseph SARDIN's BigSoundBank explicitly identifies these five stereo recordings as CC0, offers WAV downloads without an account, and permits modification and redistribution in apps. The source pages were reviewed on 18 December 2026. All are 48 kHz; sea is 24-bit and the other four are 16-bit. Durations are rounded as shown on the source pages. Cuts are provisional until listening approval.

| Sound | Source | Full duration | Planned loop |
| --- | --- | ---: | ---: |
| sea | [Small waves and beach #1](https://bigsoundbank.com/small-waves-and-beach-1-s1446.html) | 4:10 | 100 s |
| rain | [Summer Rain on Terrace](https://bigsoundbank.com/summer-rain-on-terrace-s1019.html) | 2:37 | 100 s |
| waterfall | [Small dam](https://bigsoundbank.com/small-dam-s0871.html) | 1:10 | 55 s |
| wind | [Wind in the Trees](https://bigsoundbank.com/forest-wind-in-the-trees-s0904.html) | 3:39 | 100 s |
| train | [Eurostar car in a tunnel](https://bigsoundbank.com/eurostar-car-in-a-tunnel-s0636.html) | 3:36 | 100 s |

The [official download guide](https://bigsoundbank.com/articles/download-use-sounds-and-music-f12.html) explains how to select WAV. The public intake workflow attempts only exact WAV URLs published on each source page, checks identity and CC0, and stops if the page requires manual interaction. It does not guess URLs or bypass challenges. If a link is unavailable, download using the normal site controls and save as `1446.wav`, `1019.wav`, `871.wav`, `904.wav`, `636.wav`. No Freesound token is required.

```sh
python3 tools/master_originals.py --provider bigsoundbank --originals /path/to/originals --out /path/to/candidates --confirm-originals
```

No new source is approved until the decoded quality gates and listening review are complete. Credit Joseph SARDIN and the specific source page if promoted. Keep output directories separate for each provider.

## Public retrieval result

Run 50230520943 succeeded without credentials: all five originals were decoded and mastered; no errors. Artifact `galene-public-recording-candidates` (17197257400) contains the actual long loops and report. Sea, rain, wind and train are 100 seconds; waterfall is 55 seconds. True peak range -6.7 to -2.6 dBTP; independent decoded balance check found maximum absolute imbalance 0.13 dB. The `Full-length field recording preview` workflow uses these exact masters (not a further lossy transcode), validates provenance/hash and builds a separately installable APK with actual playback QA. The artifact is subject to GitHub retention; if expired, retrieve the originals again and review any changed hashes before updating pins. Subjective listening remains outstanding.
