# Dragon Ball Z: Sagas, Budokai and Budokai 2 · GameCube on the new dev stack

A native port of three GameCube games, **Dragon Ball Z: Sagas** (`GZEE70`),
**Dragon Ball Z: Budokai** (`GD7E70`) and **Dragon Ball Z: Budokai 2**
(`GZ3E70`), rebuilt on the public stack the other ports use: one GPL-3.0 host,
the **Eye of Providence** renderer and the **Nimbus Lifter**. The games' PowerPC
code is lifted ahead of time to C and compiled to a native core; the host
supplies guest memory, the Flipper device registers, timing and interrupts,
pads, memory cards, the disc and the audio DSP's work. There is no emulator and
no interpreter, and no fallback path: an unknown address, register, instruction
or DSP command is a loud stop that names itself.

**Status: early bring-up.** See `docs/STATUS.md` for exactly what has been run.
The goal is Windows, Linux and Android, with local play (split screen, several
pads) and LAN play. There is no online play, relay, lobby or friend system:
nothing leaves your local network.

## How it starts

The host started from the newest public GameCube port's host and launcher
(Darkened Skye, which came down the line Beyblade VForce → Super Mario Sunshine
→ Harvest Moon → Yu-Gi-Oh! The Falsebound Kingdom → Dino Thunder → BIONICLE
Heroes → Finding Nemo). To get the three games playing early, the host also
runs the cores these games already had in the Nimbus 2.4 project. They are glued
to the new host unchanged. Two pieces of the 2.4 host were brought over for
them: fastmem, where guest memory is one host load or store and device
accesses fault into the host, and the answers to the system instructions those
cores hand back. The same core recipes then move into the Nimbus Lifter, so a
core you lift yourself gets them.

## No game code or assets are in this repository

You need your own discs of the USA releases. Everything made from a disc
(lifted C, cores, saves, renderer caches) stays in `../work` next to this
checkout and is never committed (see `.gitignore`).

## License

The host, scripts, launcher and documents are **GPL-3.0-only** (`LICENSE`).
Exact sources and borrowed components are in `PROVENANCE.md`.
