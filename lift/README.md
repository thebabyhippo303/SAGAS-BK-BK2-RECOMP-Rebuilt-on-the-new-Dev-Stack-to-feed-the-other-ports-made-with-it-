# Lift profiles

One folder per game (`GZEE70/`, `GD7E70/`, `GZ3E70/`) holds its `lift-profile.json` and Direct GX
descriptor (`dgx.json`) for the public [Nimbus Lifter](https://github.com/thebabyhippo303/Nimbus-Lifter).
Run `scripts/make_core.sh /path/to/game.iso` to lift and compile a game's core into
`../work/<game id>/ppc`.

- `GD7E70/` (Dragon Ball Z: Budokai) — present and verified with Nimbus Lifter `70c9e2c`.
- `GZ3E70/` (Dragon Ball Z: Budokai 2) — present and verified with Nimbus Lifter `70c9e2c`.
- `GZEE70/` (Dragon Ball Z: Sagas) — pending build-machine verification.

When a game's core has not been lifted yet, put a prebuilt Nimbus 2.4 core in
`../work/<game id>/core/` and the launcher and `scripts/run.sh` will use it (see `docs/STATUS.md`).
