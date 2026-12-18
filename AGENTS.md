# Galene specialist

Start with `CLAUDE.md`, `STATUS.md` and `ARCHITECTURE.md`. Read the
[family working conventions](https://github.com/admintoolcrate/toolcrate-family/blob/main/CLAUDE.md)
and the lead instructions and approved identity and copy in `toolcrate-family`. Use `docs/family-look.md` for the
shared rules in this checkout. Treat the Android app and its website in `docs/` as one product.

Preserve the sea line. Android sources live under `app/src/main/java/cc/toolcrate/galene/`. Start under `ui/home` for the Compose experience and follow the playback service and sound pipeline. Preserve offline audio, media controls, background playback and sleep fade. Keep sound generation out of rendering and honor reduced motion.

Run `./gradlew assembleDebug testDebugUnitTest` and follow the test and screenshot instructions in `CLAUDE.md`.
For visible changes, verify accessibility and responsive behavior where applicable. Use an
independent branch and open a PR against the current published branch. Leave shared files and
family Todoist coordination with the lead.

## First assignment

Review galene#16 for overlap, then implement the approved horizon website opening and Tide accent. Verify explicit audio start and stop, keyboard controls, responsive layout and reduced motion.

## Merge authorization (18 Dec 2026)
The owner authorizes merging Galene pull requests once the relevant build, test and audio gates pass. Resolve ordinary failures independently; keep a feature branch and PR, do not force-push the published branch, and do not trigger a Play release without separate approval. This is specific to Galene and does not change shared family files or rules for other repositories.
