# Lift profiles

One folder per game (`GZEE70/`, `GD7E70/`, `GZ3E70/`) holds its `lift-profile.json` and Direct GX
descriptor (`dgx.json`) for the public [Nimbus Lifter](https://github.com/thebabyhippo303/Nimbus-Lifter).
Run `scripts/make_core.sh /path/to/game.iso` to lift and compile a game's Linux x86-64 core into
`../work/<game id>/ppc`, `scripts\make_core.ps1 C:\path\to\game.iso` (or click **Set up…** in the
Windows launcher) to lift and compile its Windows x64 `.dll` core into `../work/<game id>/ppc`, or
`ANDROID_NDK=/path/to/android-ndk-r29 android/make_core.sh /path/to/game.iso` to cross-compile the
Android arm64 core into `../work/<game id>/android-core/<game id>.so`.

- `GZEE70/` (Dragon Ball Z: Sagas) — present and verified with Nimbus Lifter `70c9e2c`.
- `GD7E70/` (Dragon Ball Z: Budokai) — present and verified with Nimbus Lifter `70c9e2c`.
- `GZ3E70/` (Dragon Ball Z: Budokai 2) — present and verified with Nimbus Lifter `70c9e2c`.

All three games lift from the USA disc's `main.dol` with no matched C required. If you prefer to use
a prebuilt Nimbus 2.4 core instead of lifting locally, put it in `../work/<game id>/core/` and the
launcher and `scripts/run.sh` will use it (see `docs/STATUS.md`).
