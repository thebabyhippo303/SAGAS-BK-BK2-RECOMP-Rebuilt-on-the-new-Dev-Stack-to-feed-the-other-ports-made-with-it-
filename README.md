# Dragon Ball Z: Sagas, Budokai and Budokai 2 · GameCube on the new dev stack


This port is actively in progress being converted from TNRP to our public tooling, please be patient.

https://nimbusrecomp.org/textbook/#p=0

https://nimbusrecomp.org/hybrid-core-architecture/#p=0

https://nimbusrecomp.org/gamecube-handbook/#p=0

This shows how to build a port across three platforms with cross play.
Cross play requires determinism across cores especially in floating point math.
We will have plain core recipes with determinism for all three platforms (they will lack training replays etc)

For crossplay you have to have the same host, same disc, same deterministic core.
For online crossplay we used relays from digital ocean and Vultr. 
So TNRP cleverly solved these issues by having one executable for each platform built from the same tree, same frozen host and components-
requiring just your legally required roms to be able to play 24 games from 3 apps across three platforms together. One thing that is still private is how TNRP converts a ROM into the frozen core without shipping game assets or machine code. This instead shows the traditional way everyone is used to. But obviously if you have 6000 games with different components, cores, hosts etc crossplay between those games with that set up is incomprehensible and that's why it's simply not done. Too good to be true? No, we just handed out the keys besides our own automated work flow. I laugh at the "emulator wrapper" theories because most gamecube recomps run DOL Recomp and Modern Gekko Template which is dolphin derived (explained in the books above). Ours is our own clean room run time, fully native. Direct GX typed records straight to the gpu etc. Lifting machine code is just a small part of recompilation. 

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

## Windows

On Windows 10 or 11 (x64), with [Python 3](https://www.python.org/downloads/windows/) (with Tcl/Tk) and
[Git](https://git-scm.com/download/win) installed:

- **Downloadable package (`../work/windows/sbk-windows-x86_64.zip`, built by `scripts/package_windows.sh` or
  `scripts\package_windows.ps1`):** holds the prebuilt host (`app\bin\sbk-gc.exe`), the pinned Eye of Providence
  0.1.7 Windows x64 release, the full GPL-3.0 host source, the launcher and the Nimbus Lifter profiles, with zero
  game code, discs, cores or saves. Extract the zip, run `PLAY.cmd`, choose a game and its disc with **Choose disc…**,
  and click **Set up…** to lift and compile its `.dll` core into `work\<game id>\ppc\native\<game id>.dll` with the
  pinned Nimbus Lifter (`70c9e2c`) and [LLVM-MinGW](https://github.com/mstorsjo/llvm-mingw) (or place a prebuilt `.dll`
  core in `work\<game id>\core\`), then **PLAY**.
- **From a git checkout:**

```
powershell -ExecutionPolicy Bypass -File scripts\setup.ps1
```

It downloads the pinned [LLVM-MinGW](https://github.com/mstorsjo/llvm-mingw) compiler and builds the host with it,
downloads the Eye of Providence Windows release, and checks every download against its pinned SHA-256 (pass a disc
path to `scripts\setup.ps1` or `scripts\make_core.ps1` to lift its `.dll` core right away, or click **Set up…** inside
`scripts\launcher.cmd`). If using Nimbus 2.4 cores instead of lifting locally, put the released relink `.dll` in
`..\work\<game id>\core\` (the original `c19wr1` DLLs export a missing function at an address outside themselves, and
the host refuses them by name). The launcher on Windows is the same window as on Linux; it needs no GTK. A GPU driver
with Vulkan is required.

## Android

The Android app (arm64, Android 11 or later, a GPU with Vulkan) is built on Linux with `android/build.sh`: the
Android NDK r29, build-tools 35 and a JDK 17 or later (the script's header lists what it needs). The APK holds the
host, Eye of Providence 0.1.8 for Android (the renderer with SDL3, downloaded from its release and checked against
the pinned SHA-256), and a launcher like the desktop one. To lift and cross-compile a game's Android arm64 core
from your USA disc using the public Nimbus Lifter (`70c9e2c`) and NDK r29, run:

```
ANDROID_NDK=/path/to/android-ndk-r29 android/make_core.sh /path/to/game.iso
```

It writes the stripped arm64 core to `../work/<game id>/android-core/<game id>.so` (copy it onto the device).
In the launcher choose the game, then Choose disc (the disc stays where it is; the app reads it through the
permission Android gives) and Choose core (the game's Android core, copied into the app), then PLAY, LOCAL 2
PLAYERS, HOST ON LAN or JOIN ON LAN. In a game, the Eye of Providence button at the top left opens its menu;
QUIT there goes back to the launcher. `android/build.sh` makes a signing key on its first build: keep it, an
update must be signed with the same key.

## Controls and Steam Deck / controllers

- **Keyboard:** `F1` or `Escape` opens the in-game Eye of Providence menu (video, audio, controls, saves), `F3` toggles
  the performance overlay, and `F11` toggles full screen. The launcher's **Controls** button lists the GameCube pad keys.
- **Controllers and Steam Deck:** pressing **Back (View / Select) + Start (Menu)** together opens the in-game Eye of
  Providence menu immediately on any controller (GameCube has no Select button, so nothing in the game is disturbed,
  even when SteamOS or the desktop keeps the Guide / Home button). You can also pick a single **Controller menu** button
  in the launcher's Settings (`Guide / Home`, `Back / View / Select`, `Left stick (L3)`, `Right stick (R3)`,
  `Share / Capture`, or `Back + Start only`), or rebind it in the in-game menu under Shortcuts.

## Playing together

- **LOCAL 2 PLAYERS** (launcher, under PLAY): two people, one screen. Controller 1
  is player 1 and controller 2 is player 2; with one controller the keyboard is
  player 2. Choose the game's own two-player mode in its menus (1P vs 2P in
  Budokai and Budokai 2, Two Players in Sagas).
- **HOST ON LAN / JOIN ON LAN**: two devices on the same local network (Linux,
  Windows or Android, including cross-platform pairs), each with its own screen.
  The host is player 1 and the joiner player 2. The joiner needs no address: the
  host announces itself on the local network (directed subnet broadcast plus
  global broadcast) and JOIN ON LAN takes the first host of the same game. Both
  devices need the same disc dump, compatible core ABI and host protocol version;
  the host refuses a joiner that differs and says why. The joiner plays on a copy
  of the host's memory card, so its own card is not used or changed.

  How it works (`host/gc_lan.cpp`): both devices run the same game from
  power-on in lockstep. At the start of every video field each device sends
  its own pad for that field plus 3 (the input delay), repeating the last 16
  fields in every packet so a lost packet costs nothing, and the field waits
  until the other device's pad is there. A hash of main memory is compared
  every 60 fields; if the two games ever differ the session ends with
  "DESYNC". Save states are off during a session, and the depth reads some
  games make from the picture are answered 0 on both devices. UDP port 52370
  carries the game and 52371 the host's announcements; a firewall must let
  both through on the local network. Nothing is sent beyond it.

## No game code or assets are in this repository

You need your own discs of the USA releases. Everything made from a disc
(lifted C, cores, saves, renderer caches) stays in `../work` next to this
checkout and is never committed (see `.gitignore`).

## License

The host, scripts, launcher and documents are **GPL-3.0-only** (`LICENSE`).
Exact sources and borrowed components are in `PROVENANCE.md`.
