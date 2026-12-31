# Dragon Ball Z: Sagas, Budokai and Budokai 2 · GameCube on the new dev stack

[![License: GPL-3.0-only](https://img.shields.io/badge/license-GPL--3.0--only-blue.svg)](LICENSE)
[![Release: v0.3.4](https://img.shields.io/badge/Release-v0.3.4%20(Linux%20%2B%20Windows%20%2B%20Android)-brightgreen)](https://github.com/thebabyhippo303/SAGAS-BK-BK2-RECOMP-Rebuilt-on-the-new-Dev-Stack-to-feed-the-other-ports-made-with-it-/releases/tag/v0.3.4)
[![Platform](https://img.shields.io/badge/platform-Linux%20x86--64%20%7C%20Windows%2011%20x64%20%7C%20Android%20arm64-2f81f7.svg)](docs/STATUS.md)
[![Host: Kami-No-Shinden](https://img.shields.io/badge/host-Kami--No--Shinden%206d4b543-8957e5.svg)](https://github.com/thebabyhippo303/Kami-No-Shinden)
[![Lifter: Nimbus Lifter](https://img.shields.io/badge/lifter-Nimbus%20Lifter%2066c75eb-d29922.svg)](https://github.com/thebabyhippo303/Nimbus-Lifter)
[![Renderer: Eye of Providence](https://img.shields.io/badge/renderer-Eye%20of%20Providence%20v0.1.26-0e8a16.svg)](https://github.com/thebabyhippo303/eye-of-providence)
[![Multiplayer](https://img.shields.io/badge/multiplayer-Local%202P%20%2B%20UDP%20LAN%20lockstep-8957e5.svg)](#playing-together)
[![Visit nimbusrecomp.org](https://img.shields.io/badge/web-nimbusrecomp.org-ff69b4.svg)](https://nimbusrecomp.org)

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
requiring just your legally required roms to be able to play 24 games from 3 apps across three platforms together. One thing that is still private is how TNRP converts a ROM into the frozen core without shipping game assets or machine code. This instead shows the traditional way everyone is used to. But obviously if you have 6000 games with different components, cores, hosts etc crossplay between those games with that set up is incomprehensible and that's why it's simply not done. Lifting machine code is just a small part of recompilation. 

---

> **Android Touch Controls:** On-screen touch controls are available in every game on Android — and always have been — alongside Bluetooth/USB controllers and handheld rumble (`F1` / on-screen Eye button → **Controls**). Any source reporting on a week-old `v0.1.x` build as an official release or claiming touch controls are missing is fake news; nothing has been publicly announced outside our personal subreddit (~12 weekly visitors).

A native port of three GameCube games — **Dragon Ball Z: Sagas** (`GZEE70`),
**Dragon Ball Z: Budokai** (`GD7E70`) and **Dragon Ball Z: Budokai 2**
(`GZ3E70`) — rebuilt on the public GPL-3.0 stack: one clean-room host, the
[**Eye of Providence**](https://github.com/thebabyhippo303/eye-of-providence)
Vulkan renderer, and the
[**Nimbus Lifter**](https://github.com/thebabyhippo303/Nimbus-Lifter). The
games' PowerPC code is lifted ahead of time to portable C and compiled to a
native core; the host supplies guest memory, Flipper device registers, timing
and interrupts, pads, memory cards, disc streaming, and audio DSP work. There
is no emulator, no interpreter, and no fallback path: an unknown address,
register, instruction, or DSP command is a loud stop that names itself.

> **Status (`v0.3.4`):** Released across **Linux x86-64**, **Windows x64**, and **Android arm64** on [`Kami-No-Shinden 6d4b543`](https://github.com/thebabyhippo303/Kami-No-Shinden), **Eye of Providence `v0.1.26`**, and the public Nimbus Lifter (`70c9e2c`) — with a pre-boot loading screen, pre-warmed `383/383` shader pipelines (`0` mid-game shader/pipeline compiles in live runs), HD texture pack support, native 30/60 FPS telemetry HUD, live speed selector, redesigned Android GameCube touch controls, **Local 2 Players**, and **cross-platform LAN lockstep** (Linux ↔ Android, Windows ↔ Android, and Linux ↔ Windows verified with 0 desyncs). There is no online relay, lobby, or friend system: nothing leaves your local network. See [`docs/STATUS.md`](docs/STATUS.md) for the full bring-up and verification log.

---

## Screenshots

### Rumble

Game vibration reaches controllers and Android handhelds, at 33% strength by default; `F1` → Controls → Rumble switches it off or changes the strength.

### Real-Time AI (A.P.I.S)

Eye of Providence `v0.1.26` integrates **[A.P.I.S — Asynchronous Pyramid Inference Shaders](https://github.com/thebabyhippo303/A.P.I.S-Asynchronous-Pyramid-Inference-Shaders)** for zero-stall real-time 4× texture upscaling directly on the GPU:

- **APIS Scout V2.1 (4×):** lightweight embedded real-time upscaler (~380K folded FP16 parameters) tailored for handhelds, iGPUs, and everyday GPUs.
- **APIS Worker V2 (4×):** higher-quality embedded real-time upscaler (~4.09M folded FP16 parameters) tailored for discrete GPUs.
- **Async off-thread compute & HD-pack lock:** runs on a dedicated worker thread and secondary GPU device so gameplay holds target frame rate without stalls. Press **`F9`** (or open **`F1` → AI**) to cycle **Off → Scout V2.1 → Worker V2 → Off**. When an HD texture pack is loaded, live AI locks off automatically (`Off (HD pack loaded)`).
- **Alpha & format accuracy:** preserves specular/matte alpha masks, dual-IA8 alpha pairing, tiled Wrap/Mirror borders, and skips streaming FMV frames cleanly. See the [A.P.I.S repository](https://github.com/thebabyhippo303/A.P.I.S-Asynchronous-Pyramid-Inference-Shaders) for architecture details, visual comparisons, the technical write-up, and Pack Forge releases.

## Gameplay (lifted natively with public Nimbus Lifter `70c9e2c` + Eye of Providence)

| Dragon Ball Z: Budokai 2 (`GZ3E70`) | Dragon Ball Z: Budokai (`GD7E70`) | Dragon Ball Z: Sagas (`GZEE70`) |
| :---: | :---: | :---: |
| ![Dragon Ball Z: Budokai 2 live gameplay on Island at 60 FPS](docs/screenshots/gameplay-budokai2.jpg) | ![Dragon Ball Z: Budokai live Goku vs Raditz fight with shadows at 60 FPS](docs/screenshots/gameplay-budokai.jpg) | ![Dragon Ball Z: Sagas live Saiyan Saga field at 30 FPS](docs/screenshots/gameplay-sagas.jpg) |
| *Island 1P vs COM · 1280×960 · 60 FPS* | *Story Episode 1 (Goku vs Raditz) · 1280×960 · 60 FPS* | *Saiyan Saga: The Arrival · 1280×960 · 30 FPS* |

### GameCube touch controls on Android

![Goku and Gohan fighting on Island in Budokai 2 with both sticks, the D-pad, shoulder buttons, and the A, B, X, Y and Z controls visible](docs/screenshots/android-gamecube-touch.webp)

*Budokai 2 on a Retroid Pocket 5 · 3× internal resolution · 2× HD textures · Eye of Providence 0.1.10*

Tap the eye to open **Controls**. On a handheld with a built-in gamepad, turn off
**Hide them when a controller is connected** to show the touch buttons. Hold the eye to move
or resize a control, then choose **Done**. Each game remembers its own layout and button assignments.

### Sagas with HD textures and cel shading

![Sagas running on a Retroid Pocket 5 with HD scenery, cel shading and the GameCube touch layout](docs/screenshots/android-sagas-hd-cel.webp)

*The Arrival on a Retroid Pocket 5 · Snapdragon 865 · 3× internal resolution (1920×1440) · Android HD pack*

In this frame the HUD reads **29.5 / 30 FPS** at **34% CPU**. The **297% Max** figure estimates
how fast the game could run without frame pacing under that load. The game is running at normal speed.
This capture uses a custom button mapping.

### Launchers & In-Game Overlay

| Linux GTK3 Launcher | Windows 11 Launcher (`sbk-windows-x86_64.exe`) | Android Launcher (Retroid Pocket 5 · `sbk.apk`) |
| :---: | :---: | :---: |
| ![Linux GTK3 launcher with game picker, LAN buttons, and controller menu selector](docs/screenshots/launcher-desktop.jpg) | ![Windows 11 Tk launcher from extracted downloadable package](docs/screenshots/launcher-windows.jpg) | ![Android app launcher on Retroid Pocket 5](docs/screenshots/launcher-android.jpg) |
| *Linux GTK3 · Set up, Local 2P, Host/Join LAN, Steam Deck menu selector* | *Windows 11 · Tk launcher (earlier 0.1.7 capture), Set up, Local 2P & LAN* | *Android arm64 · App launcher (earlier 0.1.8 capture), Local 2P & LAN* |

| Eye of Providence In-Game Menu (`F1` / `Esc` / `Back + Start`) | Android arm64 Live Gameplay (Snapdragon 865) |
| :---: | :---: |
| ![Eye of Providence in-game video and effects overlay menu](docs/screenshots/eop-menu.jpg) | ![Dragon Ball Z: Sagas running live on Retroid Pocket 5 Android arm64](docs/screenshots/gameplay-android-sagas.jpg) |
| *Resolution scaling, effects, controls, saves, shortcuts & LAN status* | *DBZ: Sagas public lifted arm64 core · 30 FPS (133–144% max headroom)* |

---

## Supported Games & Platform Matrix

| Game | Disc ID | Lifted Functions | Direct GX Sites | Linux x86-64 | Windows x64 | Android arm64 | Cross-Platform LAN |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Dragon Ball Z: Sagas** | `GZEE70` | 10,024 | 233 | ✅ 30 FPS | ✅ 30 FPS | ✅ 30 FPS | ✅ Linux ↔ Android, Windows ↔ Android |
| **Dragon Ball Z: Budokai** | `GD7E70` | 5,285 | 276 | ✅ 60 FPS | ✅ 60 FPS | ✅ Playable* | ✅ Linux ↔ Android, Windows ↔ Android, Linux ↔ Windows |
| **Dragon Ball Z: Budokai 2** | `GZ3E70` | 7,060 | 284 | ✅ 60 FPS | ✅ 60 FPS | ✅ Playable* | ✅ Linux ↔ Android, Windows ↔ Android |

*\*The standalone `v0.2.0` Android release runs full 60 FPS on Snapdragon 865; plain DIY `-O2` source builds run ~51 FPS in Budokai 2 and ~39–47 FPS in Budokai.*

### Uncapped gameplay on Android

On a **Retroid Pocket 5** (Snapdragon 865, Android 13) at **3× internal resolution (1920×1440)**,
SBK `v0.2.0` reached the following frame rates in play. Each row uses five
readings from the Eye of Providence FPS overlay. Select a scene to see the original screen capture.

| Game | Scene | Normal speed | Median uncapped | Observed range |
| :--- | :--- | ---: | ---: | ---: |
| Sagas | [The Arrival, moving through the opening field](docs/screenshots/rp5-sagas-3x.webp) | 30 FPS | **79.6 FPS** | 76.9–82.9 FPS |
| Budokai | [Duel, Goku vs. Piccolo](docs/screenshots/rp5-budokai-3x.webp) | 60 FPS | **94.3 FPS** | 92.6–99.0 FPS |
| Budokai 2 | [Dueling, Goku vs. Goku on Island](docs/screenshots/rp5-budokai-2-3x.webp) | 60 FPS | **112.9 FPS** | 107.5–120.5 FPS |

To repeat the test offline, open **Performance → Game speed** and set it to **0%**.
This removes the frame limiter and speeds up the entire game. Return to **100%** for normal timing.
The overlay counts frames rendered by the game. The display refresh rate is a separate limit.

<details>
<summary>Build, test conditions and all 15 readings</summary>

SBK Android 0.2.0 candidate (`6ab56632`), Kami-No-Shinden 6d4b543`, Eye of Providence 0.1.9.
The handheld was plugged in. CPU clusters reported 1.42–1.80, 2.15–2.42 and 2.84 GHz.
Screen recording was off. The samples exclude menus, movies, transitions and background media scans.
They are spot readings from these scenes. Results elsewhere in a game can vary.

| Game | FPS readings in capture order |
| :--- | :--- |
| Sagas | 79.6, 76.9, 78.5, 80.9, 82.9 |
| Budokai | 94.3, 92.6, 93.5, 99.0, 99.0 |
| Budokai 2 | 112.9, 120.5, 112.4, 107.5, 117.5 |

</details>

---

## How it starts

The host started from the newest public GameCube port's host and launcher
(Darkened Skye, which came down the line Beyblade VForce → Super Mario Sunshine
→ Harvest Moon → Yu-Gi-Oh! The Falsebound Kingdom → Dino Thunder → BIONICLE
Heroes → Finding Nemo). Every game now has a data-only public lift profile
under [`lift/`](lift/README.md) (`GZEE70/`, `GD7E70/`, `GZ3E70/`) that lifts
directly from your USA disc with the pinned Nimbus Lifter (`70c9e2c`). The host
also keeps compatibility with prebuilt Nimbus 2.4 cores placed in
`../work/<game id>/core/` (including fastmem fault handling and system
instruction hooks).

---

## Linux

- **Downloadable launcher ([`sbk-linux-x86_64.run` on Releases](https://github.com/thebabyhippo303/SAGAS-BK-BK2-RECOMP-Rebuilt-on-the-new-Dev-Stack-to-feed-the-other-ports-made-with-it-/releases/tag/v0.3.4)):** standalone Linux x86-64 app with Eye of Providence `v0.1.26`, pre-boot loading screen, and pre-warmed `383/383` shader pipelines — bring your own supported USA disc (`.iso`, `.gcm`, `.rvz`, `.wia`, `.ciso`, `.nkit.iso`, or `.zip`). Run `chmod +x sbk-linux-x86_64.run && ./sbk-linux-x86_64.run`.
- **From a git checkout:** with `clang-20` (or `clang`), `cmake`, `ninja`, `python3`, `python3-gi` (GTK 3)
  and a Vulkan driver installed:

```bash
scripts/setup.sh /path/to/game.iso
scripts/launcher.sh
```

`scripts/setup.sh` downloads and verifies Eye of Providence `v0.1.26`, builds the
host (`build/kami-gc`), verifies your USA disc, and lifts + compiles its native
`-O2` core into `../work/<game id>/ppc/native/<game id>.so` using the pinned
Nimbus Lifter (`70c9e2c`). You can also lift any of the three games directly
with `scripts/make_core.sh /path/to/game.iso` or click **Set up…** inside the
launcher.

---

## Windows

On Windows 10 or 11 (x64), with [Python 3](https://www.python.org/downloads/windows/) (with Tcl/Tk) and
[Git](https://git-scm.com/download/win) installed:

- **Downloadable launcher ([`sbk-windows-x86_64.exe` on Releases](https://github.com/thebabyhippo303/SAGAS-BK-BK2-RECOMP-Rebuilt-on-the-new-Dev-Stack-to-feed-the-other-ports-made-with-it-/releases/tag/v0.3.4)):** standalone Windows x64 app with Eye of Providence `v0.1.26`, pre-boot loading screen, and pre-warmed `383/383` shader pipelines — bring your own supported USA disc, no Python or extra setup required. Double-click `sbk-windows-x86_64.exe`, pick a game and your disc with **Choose disc…**, and click **PLAY**.
- **From a git checkout** (Windows 10/11 x64 with [Python 3](https://www.python.org/downloads/windows/) + Tcl/Tk and [Git](https://git-scm.com/download/win)):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\setup.ps1
```

It downloads the pinned [LLVM-MinGW](https://github.com/mstorsjo/llvm-mingw) compiler and builds the host with it,
downloads the Eye of Providence Windows release, and checks every download against its pinned SHA-256 (pass a disc
path to `scripts\setup.ps1` or `scripts\make_core.ps1` to lift its `.dll` core right away, or click **Set up…** inside
`scripts\launcher.cmd`). If using Nimbus 2.4 cores instead of lifting locally, put the released relink `.dll` in
`..\work\<game id>\core\` (the original `c19wr1` DLLs export a missing function at an address outside themselves, and
the host refuses them by name). The launcher on Windows is the same window as on Linux; it needs no GTK. A GPU driver
with Vulkan is required.

---

## Android

### Prebuilt app ([`sbk-android-arm64.apk` on Releases](https://github.com/thebabyhippo303/SAGAS-BK-BK2-RECOMP-Rebuilt-on-the-new-Dev-Stack-to-feed-the-other-ports-made-with-it-/releases/tag/v0.3.4))

Choose a game and tap **Choose disc…** to link your own supported USA ISO, GCM or NKit ISO.
Powered by Eye of Providence `v0.1.26` with pre-warmed `383/383` shader pipelines and redesigned GameCube touch controls.
The disc stays in place. Pick **PLAY**, **LOCAL 2 PLAYERS**, **HOST ON LAN** or **JOIN ON LAN**.

**HD textures…** accepts an Android texture ZIP or an extracted pack folder. The app imports
textures into private storage and keeps a separate selection for each game. In **Video → Textures**,
check the active tier or switch to the original artwork. To free the space, select **HD textures…**
and remove the imported pack. Your original files and saves stay in place.

### Building from source

The default source build and the earlier [0.1.0 APK](https://github.com/thebabyhippo303/SAGAS-BK-BK2-RECOMP-Rebuilt-on-the-new-Dev-Stack-to-feed-the-other-ports-made-with-it-/releases/tag/v0.1.0)
use a separate core picker. Use Android NDK r29, build-tools 35, Android API 35 and JDK 17 or later.
Set `ANDROID_NDK`, `ANDROID_BUILD_TOOLS`, `ANDROID_JAR` and `JAVA_HOME`, then run

```bash
android/build.sh
android/make_core.sh /path/to/game.iso
```

Install `../work/android/sbk.apk`, copy `../work/<game id>/android-core/<game id>.so` to your device
and use **Choose core…** for that game. Keep the signing identity from your first build for updates.

---

## Controls and Steam Deck / Controllers

- **Keyboard:** `F1` or `Escape` opens the in-game Eye of Providence menu (video, audio, controls, saves), `F3` toggles
  the performance overlay, and `F11` toggles full screen. The launcher's **Controls** button lists the GameCube pad keys.
- **Controllers and Steam Deck:** pressing **Back (View / Select) + Start (Menu)** together opens the in-game Eye of
  Providence menu immediately on any controller (GameCube has no Select button, so nothing in the game is disturbed,
  even when SteamOS or the desktop intercepts the Guide / Home button). You can also pick a single **Controller menu**
  button in the launcher's Settings (`Guide / Home`, `Back / View / Select`, `Left stick (L3)`, `Right stick (R3)`,
  `Share / Capture`, or `Back + Start only`), or rebind it in the in-game menu under **Shortcuts**.

---

## Playing Together

- **LOCAL 2 PLAYERS** (launcher, under PLAY): two people, one screen. Controller 1
  is player 1 and controller 2 is player 2; with one controller the keyboard is
  player 2. Choose the game's own two-player mode in its menus (`1P vs 2P` in
  Budokai and Budokai 2, `Two Players` in Sagas).
- **HOST ON LAN / JOIN ON LAN**: two devices on the same local network (Linux,
  Windows, or Android, including cross-platform pairs), each with its own screen.
  The host is player 1 and the joiner is player 2. The joiner needs no IP address:
  the host announces itself on the local network (directed subnet broadcast plus
  global broadcast) and **JOIN ON LAN** takes the first host of the same game. Both
  devices need the same disc dump, compatible core ABI, and host protocol version;
  the host refuses a joiner that differs and says why. The joiner plays on a copy
  of the host's memory card, so its own card is not used or changed.

  **How it works (`Kami-No-Shinden` `src/gc_lan.cpp`):** both devices run the same game from
  power-on in deterministic lockstep. At the start of every video field each device
  sends its own pad for that field plus 3 (the input delay), repeating the last 16
  fields in every packet so a dropped packet costs nothing, and the field waits
  until the other device's pad arrives. A hash of all 24 MiB of main memory is
  compared every 60 fields; if the two games ever differ the session ends loudly
  with `DESYNC`. Save states are disabled during a session, and depth peeks are
  answered 0 on both devices. UDP port `52370` carries the game and `52371` the
  host's announcements; a firewall must allow both on the local network. Nothing
  is sent beyond it.

---

## No Game Code or Assets Are in This Repository

You need your own discs of the USA releases. Everything made from a disc
(lifted C, cores, saves, renderer caches) stays in `../work` next to this
checkout and is never committed (see `.gitignore`).

## License

The host, scripts, launcher, and documents are **GPL-3.0-only** (`LICENSE`).
Exact sources and borrowed components are listed in [`PROVENANCE.md`](PROVENANCE.md).
