# Lift profiles

One folder per game (`GZEE70/`, `GD7E70/`, `GZ3E70/`) with its `lift-profile.json` and Direct GX
descriptor goes here once that game is lifted with the Nimbus Lifter; `scripts/make_core.sh` lifts it
into `../work/<game id>/ppc`. Until then the port runs the cores these games already had in the Nimbus
2.4 project (see `docs/STATUS.md`): put a game's core in `../work/<game id>/core/` and the launcher and
`scripts/run.sh` use it.
