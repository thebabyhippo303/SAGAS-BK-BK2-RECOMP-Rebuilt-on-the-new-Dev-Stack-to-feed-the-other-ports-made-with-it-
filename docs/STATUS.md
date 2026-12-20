# Status

## Bring-up log (2026-12-19, CST)

- Repository started from the Darkened Skye port's tree at
  `88dfc99ca86d01b7851383b93e0ac6dc58112136`, renamed for this port (`sbk-gc`,
  `SBK_*`, `scripts/sbkdisc.py`). The disc check accepts the three games by the
  game ID in the disc header and the SHA-256 of their `main.dol`:
  `GZEE70` `eaa4457d…fdf1`, `GD7E70` `0a18b011…62cd`, `GZ3E70` `e8940f32…be17`.
  All three checked against the USA discs.
- The Nimbus 2.4 GameCube cores and this host agree on the CPU state
  (`NimbusCPU`, the same fields in the same order, 3,544 bytes) and on the
  module descriptor layout. The 2.4 cores export it as
  `staticrecomp_get_module`; the host now takes that name too.
- Budokai 1's 2.4 Linux core first stopped with a segmentation fault: those
  cores use fastmem, and this host had none. Fastmem added (`host/gc_host.cpp`,
  namespace `fm`): a 4 GiB guest window at the core's `sagas_fastmem_base`, guest
  RAM and the 32 MiB VMEM window from one shared memory file mapped at every view
  the core and the host use, and a SIGSEGV handler that decodes the faulting
  access and completes it through the core's own slow path. Linux x86-64 only so
  far; elsewhere it stops loudly.
- Next stop: `mfspr r3, HID0` at `0x8015c1d4`, handed back by the core. The host
  now answers the system instructions these cores hand back (cache and sync
  no-ops, `mfspr`/`mtspr`, `mftb`, `mfmsr`/`mtmsr`, segment registers, `dcbz`);
  anything else stays a loud stop.
- Budokai 1 then ran 900 fields (15 guest seconds) with no stop: the SDK
  started, the AX DSP microcode was accepted by its fingerprint, 2,119 draws
  went out as typed Direct GX records with zero FIFO bytes, and the Dimps logo
  showed in the game window. A direct host start, a quick test, not proof.

- Budokai 2 (its 2.4 Linux core) ran 900 fields with no stop on the same host:
  its AX microcode (the April 2004 library, the one Battalion Wars uses) accepted
  by fingerprint, 32,159 typed draws, zero FIFO bytes. Direct host start, quick test.
- Sagas (its 2.4 Linux core, 9,969 functions of which 5,935 are matched C) first
  stopped on `isync` inside the 0xC00 system-call stub, a stub word the runner
  did not know; `isync` is now a no-op there. It then ran 900 fields with no stop
  but drew nothing: its GX library reported a FIFO hang every field. Sagas runs
  its matched C through the 2.4 core bridge ("strands": the host loop runs on
  the core's fibers, and the core calls a host service when its cycle budget
  runs out inside matched C).
- The bridge is in (`host/gc_host.cpp`, `host_service` and the loop run through
  the core's `sagas_bridge_run`; `SBK_NO_BRIDGE=1` turns it off). Sagas still drew
  nothing: from field 3 it waited in `Gfx__EndFrame` (`0x80242968`). That function
  issues the new frame's draw-sync token (`GXSetDrawSync`) and then polls the PE
  token register (`GXReadDrawSync`) until it shows the PREVIOUS frame's token,
  which only works while the GPU is behind the CPU. This host raised a token at
  once (the read flushes and syncs), so the register already held the new token
  and the wait never ended. A token now becomes visible 100,000 CPU cycles after
  it is published (deterministic, `kTokenLagCycles`), and a draw-done waits behind
  a token still in flight, in GPU order.
- Sagas then ran 2,400 fields with no stop: the Atari logo, then the title screen
  with "Press START" in the game window; 565 typed draws in the first 900 fields,
  zero FIFO bytes, no hang report. Budokai 1 and 2 re-run after the change: the
  same 2,119 and 32,159 draws, no stop. Direct host starts, quick tests, not proof.
- Eye of Providence 0.1.6 pinned in `scripts/build_eop.sh` (tag commit `d5b8fdf`). Budokai 1 sampled its shadow map, a half-size copy, as a texture twice that size; 0.1.5 stretched the copy over it, so the fighters' shadows came out twice as large and far from them. On 0.1.6, from a save state in the cutscene before the Raditz fight, each fighter's shadow is at his feet. Direct host start, quick test.

- The launcher takes the three games. A picker under the title chooses Sagas, Budokai or Budokai 2; each game keeps its
  own disc, core and memory card (`../work/<game id>/core` for a core you supply, `../work/<game id>/ppc` for a
  Nimbus Lifter lift once `lift/<game id>/` holds its profile, `../work/saves/<game id>`), and `scripts/run.sh` takes
  the game from the disc. Played through the launcher on Linux, with the 2.4 cores supplied and the Eye of Providence
  0.1.6 release: the three discs chosen with Choose disc, then Budokai 2 started with PLAY at 60 FPS: past the logos,
  New Game, the memory card's save data created ("Save data successfully created.", in `../work/saves/GZ3E70`), the
  Main Menu, Dueling, 1P vs COM, Goku against Goku, and the fight on the island stage with keyboard input, Goku
  knocked down by the computer. Then Budokai from the same launcher: past the logos, New Game, the card's file created
  ("Save file successfully created", in `../work/saves/GD7E70`), the story's first chapter, "Mysterious Alien Attack!!",
  the Raditz scene and the fight against Raditz at 60 FPS, each fighter's shadow at his feet. Then Sagas: the main menu,
  Play Sagas, Normal, One Player, the Saiyan Saga's "The Arrival", its movie, and Goku under control in the field at the
  game's 30 FPS, running when the stick is held. All on the laptop, input one key at a time with a picture before each.

- LOCAL 2 PLAYERS in the launcher, under PLAY: the game in one window with two players (Eye of Providence's
  `NIMBUS_LOCAL_2P=both`): controller 1 is player 1, controller 2 player 2, and with one controller the keyboard is
  player 2. Controllers are read whichever window has focus. PLAY stays one player. Budokai 2 started with LOCAL 2
  PLAYERS on Linux with two controllers (virtual kernel pads), all input from the controllers: past the logos and the
  intro movie with controller 1's START, Load Game ("Data successfully loaded."), the Main Menu, Dueling, 1P vs 2P;
  at Select Characters controller 2 moved only the 2P cursor (Goku to Gohan), each player confirmed his own
  fighter, and in the fight on the island at 60 FPS controller 2 walked Gohan to Goku and controller 1 walked Goku
  back. Budokai the same way: Load Game, Duel, 1P vs 2P; controller 2 moved only the 2P cursor (Krillin to Tien),
  each player confirmed his own fighter, and in the fight against Tien at 60 FPS controller 2 walked Tien to Goku and
  controller 1 walked Goku back. Sagas: Play Sagas, Normal, Two Players, "The Arrival"; "Player 2 Press START to
  Enter" answered with controller 2's START, then Goku and Piccolo in the field together at the game's 30 FPS, each
  with his own health bars: controller 2's stick ran Piccolo right while Goku stood, then controller 1's ran Goku
  after him. With plain PLAY a controller reaches the game only while its window has keyboard focus: SDL drops an
  unfocused window's controller events, and only LOCAL 2 PLAYERS asks for them anyway. On the desktop used here a
  window a program opens gets no focus until it receives a key; after one key, controller 1's START took Budokai 2
  from Press START to New Game / Load Game under plain PLAY.

- LAN play: HOST ON LAN and JOIN ON LAN in the launcher, input lockstep in the host (`host/gc_lan.cpp`; README,
  "Playing together"). Quick test first, two hosts started directly on one laptop: Budokai 2 found the host, the
  card arrived (2 MiB), and the two games stayed in step for 17,329 fields (4.8 minutes, 240 memory hash checks)
  from power-on through Load Game, Dueling, 1P vs 2P, the character select (the joiner's controller moved only the
  2P cursor) and the fight (the joiner walked Gohan to Goku); closing one ended the other with "The other player
  left." Then through the launcher: two launchers on the same laptop (the second with its own work folder), HOST ON
  LAN in one and JOIN ON LAN in the other; the joiner found the host by name, both started from power-on on the
  host's empty card, New Game created the save in both ("Save data successfully created."; the joiner's own card
  unchanged, byte for byte), Dueling, 1P vs 2P, each device's input moved only its own player's cursor, and in the
  fight on the island the joiner's player 2 walked up to player 1, the same on both screens, 14,399 fields in step.
  Stopping the joiner ended the host's game with "The other player left." shown in its launcher. Budokai and
  Sagas, quick tests (two hosts started directly on the laptop): Budokai in step for 60 memory checks through its
  title and demo; Sagas from power-on through Play Sagas, Normal, Two Players and "The Arrival", where the
  joiner's START entered Piccolo ("Player 2 Press START to Enter") and in the field the joiner's controller ran
  Piccolo while Goku stood, the same on both screens, 7,199 fields in step. Not yet: two separate machines, a
  Budokai fight over LAN, Windows and Android.
- With a controller on port 1, the keyboard's stick (arrow keys) does not reach the game: Eye of Providence takes
  the controller's stick values for that port in place of the keyboard's (buttons from both count). The D-pad keys
  and the controller's stick work.

- Windows x64. The host builds with LLVM-MinGW (cross-built on Linux here), Eye of Providence 0.1.6 builds for Windows
  against the same patched Dawn (its Windows build, MSVC), and the launcher opens a Tk window where GTK is missing, with
  `scripts/run.py` in place of `run.sh`. Played through that launcher on a Windows 11 PC (RTX 2080 SUPER), with the 2.4
  Windows Budokai 2 core supplied and a local Eye of Providence build: Budokai 2 chosen, the disc chosen with Choose
  disc (main.dol verified), PLAY, the game at 60 FPS on Vulkan with fastmem, keyboard input taking it past the card
  notice and the logos into the intro movie (54 FPS there: that PC's CPU is near its limit in movies), closing the
  window back to the launcher ("Game closed."), the game's output in the launcher's log. Not yet on Windows: a
  controller, LOCAL 2 PLAYERS, LAN, Budokai and Sagas.
- Eye of Providence 0.1.7 pinned (tag commit `340f337`): its first Windows x64 release, and the keyboard's stick works
  again while a controller sits on the same port. Linux, through the launcher on 0.1.7: with virtual pad 1 attached,
  the Up arrow moved Budokai 2's New Game / Load Game cursor, then the pad's stick moved it back.
- Windows setup as a player does it, on the same Windows 11 PC in a fresh work folder: `scripts\setup.ps1` downloaded
  and checked LLVM-MinGW and Eye of Providence 0.1.7 for Windows and built the host (77 seconds); with the Budokai 2
  core put in `..\work\GZ3E70\core`, `scripts\launcher.cmd` opened the launcher (renderer "Eye of Providence 0.1.7
  (release)", host "built"), Choose disc took the disc, and PLAY started Budokai 2 at 60 FPS.
- Android (arm64). The host builds with the NDK as the app's `libmain.so` and runs as SDL's main in its own process,
  one process per game start. Android does not let an app run code from its data folder, so the core the player
  supplies is copied into memory and loaded from there; the disc is read through the file descriptor Android hands
  the app; on arm64 a fault in a core's guest access resumes through the core's own table of guest accesses, on a
  separate signal stack. Played on a Retroid Pocket 5 (Android 13, Snapdragon 865) through the app's own launcher,
  with the 2.4 Android Budokai 2 core and Eye of Providence 0.1.7 built for Android: Budokai 2 chosen, the disc and
  the core chosen with Choose disc and Choose core, PLAY. With the device's own controls, one press at a time: the
  card created ("Save data successfully created."), Dueling, 1P vs COM, Goku vs Goku on the island at 60 FPS
  (the intro movie dips to about 45 FPS); START in the fight brought up "1P PAUSE"; QUIT in Eye of Providence's
  menu went back to the launcher ("Game closed."). The app installed again over itself as an update kept the disc,
  the core and the card: Load Game read the save. LOCAL 2 PLAYERS with a second controller (a virtual one) beside
  the device's own: 1P vs 2P, the second controller moved only the 2P cursor (Goku to Gohan) and confirmed Gohan,
  the device's controls confirmed Goku; in the fight at 60 FPS the second controller walked Gohan up to Goku, then
  the device's controls walked Goku back. Not yet on Android: LAN (it needs two Android devices: a PC runs a
  different core and host, which the LAN check refuses), Budokai and Sagas.
- Eye of Providence 0.1.8 pinned for Android (tag commit `11ed42c`): its first Android release.
  `android/build.sh` downloads `eye-of-providence-0.1.8-android-arm64.zip` and checks it against the pinned SHA-256; the
  renderer keeps its usual name, `libsagas_live_graphics.so`. Built that way and installed on the Retroid Pocket 5 as an
  update: the launcher shows "Eye of Providence 0.1.8 (included)", and Budokai 2 went from PLAY through Load Game (the
  card from before the update), Dueling and 1P vs COM to a fight at 60 FPS, where the device's START brought up
  "1P PAUSE". The desktop builds stay on 0.1.7 (0.1.8 changes nothing there).
- Budokai and Sagas on Android, with the 2.4 Android cores (Budokai `c19a6-bolt`, Sagas `c19a3-bolt`), through the app's
  launcher on the Retroid Pocket 5. Budokai: New Game, its card file created ("Save file successfully created"), Duel,
  1P vs COM, Goku vs Krillin on Grassland at 60 FPS; START brought up "1P PAUSE". Sagas first stopped right after its
  start: the game polls a hardware register (EXI, 0xCC00680C) from a loop the core's exception table does not list
  (BOLT moved it), and on arm64 the host only resumed faults through the table. The host now completes such an
  access itself, as on x86: it decodes the one A64 load or store, runs it through the core's slow path and steps
  over it; the table still comes first. A fault neither knows now leaves one line in the log saying what was
  touched and by which code, and the app keeps its log where it can be copied off the device
  (`Android/data/org.nimbusrecomp.sbk/files/logs/last-run.log`). Sagas then: its copyright screen, title, Play Sagas,
  the card read, Normal, One Player, The Arrival, its movie, and Goku running in the field on the device's stick at
  the game's 30 FPS (about 3x headroom).
- All three games on Windows through the launcher (Windows 11, RTX 2080 SUPER held at 175 W while games ran), each
  disc chosen with Choose disc. Budokai: New Game, the card file created, Duel, 1P vs COM, Goku vs Krillin on Grassland
  at 60 FPS, Return (Start) brought up "1P PAUSE". Writing the card file stalled the game for about a second (1 FPS on
  the overlay, the CPU at 100%) before it went on. Sagas crashed right after its SDK banner with the 2.4 `c19wr1`
  core: those DLLs export `sagas_hy_direct_run` at RVA 0x80000000, outside the image (an unresolved optional symbol),
  and Sagas' direct-link path calls it. The released 2.4 relinks give it a return-zero body; with that DLL Sagas went
  from its logos through Play Sagas, the card, Normal, One Player and The Arrival to Goku running in the field on the
  keyboard's stick at 30 FPS. Budokai 2 on its relink: New Game, the card created, Dueling, 1P vs COM, Goku vs Goku on
  the island at 60 FPS, "1P PAUSE". The host now refuses a Windows core that exports outside its own image, naming the
  export, and prints one line before any crash it cannot resume; the launchers show that line (or a loud stop's reason)
  instead of the log's last lines. Not yet on Windows: a controller, LOCAL 2 PLAYERS.

- Cross-platform LAN play (`host/gc_host.cpp`, `host/gc_lan.cpp`): LAN identity now compares platform-independent
  fields — `game_id`, disc header + FST fingerprint, logical core ABI/layout (`module_version`, `state_version`,
  `state_bytes`, `has_gx`), host protocol/determinism tag (`sbk-gc-lan-v1`), and REL/idle options — rather than
  OS-specific host/core executable bytes, while keeping the 60-field main-RAM hash check to catch any divergence.
  Host beacons now also send to directed IPv4 subnet broadcast addresses (`getifaddrs` on Linux/Android,
  `SIO_GET_INTERFACE_LIST` on Windows) alongside `255.255.255.255` and loopback.
- Cross-platform LAN proof — all three games (Laptop Linux x86-64 ↔ Retroid Pocket 5 Android arm64, over Wi-Fi
  LAN, through both launchers, updated APK keeping discs/cores/saves intact):
  - **Budokai 2 (`GZ3E70`, Linux host → Android joiner):** Linux clicked HOST ON LAN, RP5 tapped JOIN ON LAN
    (auto-discovered over Wi-Fi). The 2 MiB memory card transferred from Linux to Android, Load Game loaded the
    save on both, Dueling → 1P vs 2P opened Character Select where the RP5's physical D-pad RIGHT moved only the
    2P cursor from Goku to Gohan on both screens; both confirmed into a live Island fight (60.0 FPS at 100% speed,
    ~17–32 ms ping, delay 3 direct), RP5 2P punched and knocked 1P Goku ring-out, and both sides stayed
    bit-identical through 46,523 fields (776.16 guest seconds, 720+ consecutive 24 MiB RAM hash checks, 0 desyncs).
    Quitting on Linux ended the RP5 session cleanly with "The other player left."
  - **Budokai (`GD7E70`, Linux host → Android joiner):** Linux HOST ON LAN, RP5 JOIN ON LAN (auto-discovered,
    2 MiB card transferred). Load Game → Main Menu → Duel → 1P vs 2P: RP5's physical D-pad LEFT moved only the 2P
    cursor from Krillin to Tien on both screens; both confirmed into a live Grassland fight (60.0 FPS at 100%
    speed, ~16–19 ms ping, delay 3 direct), both fighters closed in and exchanged live input, staying bit-identical
    through 76,900 fields (1,282.95 guest seconds, 1,260+ consecutive 24 MiB RAM hash checks, 0 desyncs). Quitting
    on Linux ended the RP5 session cleanly with "The other player left."
  - **Sagas (`GZEE70`, reverse direction: Android host → Linux joiner):** RP5 tapped HOST ON LAN, Linux clicked
    JOIN ON LAN (auto-discovered over Wi-Fi, proving Android subnet broadcasts reach Linux and Android's 2 MiB card
    transfers cleanly to Linux). RP5 (Player 1) drove Main Menu → Play Sagas → Normal → Two Players → The Arrival;
    at "Player 2 Press START to Enter", Linux pressed Start (`Return`) and Piccolo lit up green on both screens.
    In The Arrival (30.0 FPS at 100% speed, ~16–32 ms ping, delay 3 direct), Linux Player 2 ran Piccolo across the
    field with cape billowing while Goku stood on both screens, staying bit-identical through 28,864 fields
    (481.55 guest seconds, 480+ consecutive 24 MiB RAM hash checks, 0 desyncs). Quitting on Linux ended the RP5
    session cleanly with "The other player left."

- Public Nimbus Lifter profiles (`lift/GZ3E70/`, `lift/GD7E70/`, `lift/GZEE70/`, pinned Nimbus Lifter
  `70c9e2c`), lifted and compiled at `-O2` on Linux x86-64 and played through the launcher with Eye of
  Providence 0.1.7 in a fresh isolated work folder (no supplied 2.4 cores):
  - **Budokai 2 (`GZ3E70`):** 7,060 functions, 216 compilation units, 284 Direct GX sites (1 `gxbegin-lift`),
    10 yield points (`GZ3E70.so` SHA-256 `b4a3afd4…0bcb8`). Launcher detected `lifted: one core (main.dol)`.
    Booted past logos and intro movie (45.7 FPS during software movie decode on un-PGO'd `-O2` lifted C),
    created save data on Memory Card Slot A ("Save data successfully created."), navigated Main Menu → Dueling →
    1P vs COM → Goku vs Gohan on Island, and fought live with keyboard input at 59.9–60.0 FPS (`1280x960`,
    183–192% max headroom, 44,706 fields, 2,493,603 typed draws, 0 FIFO bytes, 0 loud stops, clean quit from
    Eye of Providence menu).
  - **Budokai (`GD7E70`):** 5,285 functions, 185 compilation units, 276 Direct GX sites (1 `gxbegin-lift`),
    10 yield points (`GD7E70.so` SHA-256 `21b62b4b…d2d70b`). Launcher detected `lifted: one core (main.dol)`.
    Booted past logos, entered New Game → Story Episode 1 ("Mysterious Alien Attack!!", Goku vs Raditz),
    confirmed each fighter's shadow at his feet and live combat input at 58.5–60.1 FPS (`1280x960`, 132–162%
    max headroom, 21,597 fields, 591,819 typed draws, 0 FIFO bytes, 0 loud stops, clean quit from Eye of
    Providence menu).
  - **Sagas (`GZEE70`):** 10,024 functions (all lifted C, no matched C), 317 compilation units, 233 Direct GX
    sites (1 `gxbegin-lift`), 12 yield points, 24 `known_stops` (`80168944:00000000` stripped callee word and 23
    `00000001` illegal-instruction assert traps; `GZEE70.so` SHA-256 `7de91cec…567c`). First boot on a portable
    (no-fastmem) core stopped writing to Dolphin OS's virtual-memory window (`0x7E000000`, `VMInit`), which the
    host previously mapped only inside fastmem. `host/gc_host.cpp` now provides the 32 MiB VMEM window
    (`0x7E000000–0x7FFFFFFF`) to both portable and fastmem cores (binding `sagas_vmem` and servicing
    `ext_read`/`ext_write`/`external_pointer`; Linux x86-64 and Windows x64 builds checked). Sagas then booted
    from the launcher (`lifted: one core (main.dol)`) past logos and intro movies through Main Menu → Play Sagas
    → Normal → One Player → Saiyan Saga: The Arrival, where Goku ran across the field under keyboard control at
    the game's 30.0 FPS (`1280x960`, 286–315% max headroom, 16,119 fields, 142,682 typed draws, 0 FIFO bytes,
    0 loud stops, clean quit from Eye of Providence menu).

- Cross-platform LAN proof with Windows 11 (Windows 11 x64, RTX 5070, Eye of Providence 0.1.7 ↔ Retroid Pocket 5
  Android arm64, Eye of Providence 0.1.8, over Wi-Fi LAN, through both launchers, with UDP 52370–52371 allowed on
  the local subnet in Windows Firewall):
  - **Sagas (`GZEE70`, Android host → Windows 11 joiner):** RP5 tapped HOST ON LAN, Windows 11 clicked JOIN ON LAN
    (auto-discovered over Wi-Fi, 2 MiB card transferred Android → Windows). RP5 (Player 1) drove Main Menu →
    Play Sagas → Normal → Two Players → The Arrival; at "Player 2 Press START to Enter", Windows 11 pressed Start
    (`Return`) and Piccolo lit up green on both screens. In The Arrival (30.0 FPS at 100% speed, ~17–29 ms ping,
    delay 3 direct), Windows 11 Player 2 ran Piccolo left past Goku while Goku stood on both screens, then RP5
    Player 1 ran Goku up the hill while Piccolo stood on both screens, staying bit-identical through 41,522 fields
    (692.73 guest seconds, 690+ consecutive 24 MiB RAM hash checks, 0 desyncs). Closing the Windows 11 window ended
    the RP5 session cleanly with "The other player left."
  - **Budokai 2 (`GZ3E70`, reverse direction: Windows 11 host → Android joiner):** Windows 11 clicked HOST ON LAN,
    RP5 tapped JOIN ON LAN (auto-discovered via Windows `SIO_GET_INTERFACE_LIST` directed subnet broadcast, 2 MiB
    empty card transferred Windows → RP5 temporary session card, leaving RP5's own save untouched). Windows 11
    (Player 1) created save data in New Game ("Save data successfully created." on both without desync), navigated
    Main Menu → Dueling → 1P vs 2P → Select Characters where RP5's D-pad RIGHT moved only the 2P cursor (Goku →
    Gohan) on both screens; both confirmed into a live Island fight (55–60 FPS at `1280x960` / `640x480`, ~17–25 ms
    ping, delay 3 direct), RP5 2P Gohan landed a 2-hit `-155` combo on Goku and Windows 11 1P Goku countered with a
    2-hit combo on Gohan, staying bit-identical through 76,563 fields (1,277.33 guest seconds, 1,260+ consecutive
    24 MiB RAM hash checks, 4,183,241 typed draws, 0 FIFO bytes, 0 desyncs). Quitting on RP5 ended the Windows 11
    session cleanly with "The other player left." shown in the Windows launcher.
  - **Budokai (`GD7E70`, Android host → Windows 11 joiner):** RP5 tapped HOST ON LAN, Windows 11 clicked JOIN ON LAN
    (auto-discovered over Wi-Fi, 2 MiB card transferred Android → Windows). RP5 (Player 1) drove Load Game ("Load
    successful." on both without desync) → Main Menu → Duel → 1P vs 2P → Select Characters where Windows 11's Left
    arrow moved only the 2P cursor (Krillin → Tien) while 1P stayed on Goku on both screens; both confirmed into a
    live Grassland fight with character shadows at both fighters' feet (60.0 FPS at `1280x960` / `640x480`, ~17–25 ms
    ping, delay 3 direct), 1P Goku landed a punch-kick combo on Tien and Windows 11 2P Tien countered on Goku,
    staying bit-identical through 37,566 fields (626.73 guest seconds, 626 consecutive 24 MiB RAM hash checks,
    951,834 typed draws, 0 FIFO bytes, 0 desyncs). Closing the Windows 11 window ended the RP5 session cleanly back
    to the Android launcher.
  - **Budokai (`GD7E70`, Linux x86-64 host → Windows 11 x64 joiner, completing all three OS pairs):** Laptop Linux
    (Intel Arc, Eye of Providence 0.1.7) clicked HOST ON LAN, Windows 11 (RTX 5070, Eye of Providence 0.1.7) clicked
    JOIN ON LAN (auto-discovered over Wi-Fi, 2 MiB card transferred Linux → Windows). Linux (Player 1) drove Load
    Game ("Load successful." on both) → Main Menu → Duel → 1P vs 2P → Select Characters where Windows 11's Left arrow
    moved only the 2P cursor (Krillin → Tien) while 1P stayed on Goku on both screens; both confirmed into a live
    Grassland fight with character shadows at both fighters' feet (59.8–60.2 FPS at `640x480` / `1280x960`, ~16–24 ms
    ping, delay 3 direct), Linux 1P Goku landed a `2 HIT!` combo on Tien and Windows 11 2P Tien countered on Goku,
    staying bit-identical through 22,142 fields (369.40 guest seconds, 369 consecutive 24 MiB RAM hash checks,
    701,509 typed draws, 0 FIFO bytes, 0 desyncs). Closing the Windows 11 window ended the Linux session cleanly with
    "The other player left." shown in the Linux launcher.
  - Windows launcher fix (`launcher/launcher_tk.py`): `STOP LAN GAME` on Windows now terminates the whole child
    process tree (`taskkill /F /T /PID`) so stopping a hosted LAN wait does not leave `sbk-gc.exe --lan-host`
    running under `run.py`.

- Android arm64 public Nimbus Lifter cores (`android/make_core.sh`, pinned Nimbus Lifter `70c9e2c` + Android NDK
  r29, `-O2`) and updated signed `sbk.apk` (`8.9 MB`, Eye of Providence 0.1.8, including the portable 32 MiB
  VMEM window in `host/gc_host.cpp`, SHA-256 `4a9f7879…3754`). `android/make_core.sh` reuses a game's portable C
  tree in `../work/<game id>/ppc/source/build.json` (or lifts it fresh) and stages an AArch64 `"+w"` overlay for
  the one x86-only `"+x"` FP barrier constraint in `funcs/sagas_dc.h` without modifying `ppc/source/`. Update-installed
  onto the Retroid Pocket 5 (Android 13, Snapdragon 865, preserving discs and saves) and played through the app's
  launcher using "Choose core..." with all three freshly cross-compiled public arm64 cores (no supplied 2.4 cores):
  - **Sagas (`GZEE70`):** 317 compilation units, 171.1 MiB stripped (`GZEE70.so` SHA-256 `9fed3b0c…2224`). Booted
    past logos and intro movies through Main Menu → Play Sagas → Normal → One Player → Saiyan Saga: The Arrival,
    where Goku ran across the field under pad stick control at the game's 29.2–30.9 FPS (`640x480`, 133–144% max
    headroom, 18,504 fields, 165,657 typed draws, 0 FIFO bytes, 0 mid-game shader compiles, 0 loud stops, clean
    quit from Eye of Providence menu).
  - **Budokai 2 (`GZ3E70`):** 216 compilation units, 103.1 MiB stripped (`GZ3E70.so` SHA-256 `285e3771…aa37`).
    Booted past logos and intro movie (28.5 FPS during software movie decode on un-PGO'd `-O2` portable lifted C),
    loaded the existing Slot A save ("Data successfully loaded."), navigated Main Menu → Dueling → 1P vs COM →
    Goku vs Goku on Island into live combat at 50.6–51.6 FPS (`640x480`, 85% speed / 91% max headroom on
    un-PGO'd portable `-O2` vs 60 FPS on the 2.4 PGO+BOLT+fastmem core), START brought up "1P PAUSE" (29,179
    fields, 2,098,058 typed draws, 0 FIFO bytes, 0 loud stops, clean quit).
  - **Budokai (`GD7E70`):** 185 compilation units, 97.4 MiB stripped (`GD7E70.so` SHA-256 `65466c26…486f`).
    Booted past logos, loaded the existing Slot A save ("Load successful."), navigated Main Menu → Duel →
    1P vs COM → Goku vs Krillin on Grassland into live combat with each fighter's shadow at his feet at
    39.2–47.4 FPS (`640x480`, 68% speed / 75% max headroom on un-PGO'd portable `-O2` vs 60 FPS on the 2.4
    PGO+BOLT+fastmem core), START brought up "1P PAUSE" (30,900 fields, 1,178,421 typed draws, 0 FIFO bytes,
    0 loud stops, clean quit).

- Windows x64 public Nimbus Lifter cores (`scripts/make_core.ps1` / `scripts/make_core.py`, pinned Nimbus Lifter
  `70c9e2c` + LLVM-MinGW `20261215`, `-O2`) and downloadable Windows x64 package (`scripts/package_windows.ps1` /
  `scripts/package_windows.sh` → `../work/windows/sbk-windows-x86_64.zip`, `20.7 MiB` / `21,679,377` bytes, SHA-256
  `37ebd58a…e503`, bundling `app\bin\sbk-gc.exe`, pinned Eye of Providence `0.1.7`, full GPL-3.0 host source,
  launcher, lift profiles and `PLAY.cmd`, with zero game data, discs, cores or saves). On Windows PE/COFF + UCRT,
  `scripts/make_core.py` compiles one extra shim object outside `ppc/source/` (keeping `SOURCE-SHA256SUMS`
  unchanged) providing strong definitions for `nimbus_hand_gx.h`'s COFF weak externals (so all translation units
  share and export the Direct GX symbols) and an IEEE-754 bit-exact `roundeven(double)` matching glibc on baseline
  SSE2 x86-64. The Windows launcher (`launcher/launcher_tk.py`, `launcher/launcher.py`, `scripts/run.py`) now also
  provides **Set up…** and **About** buttons and detects both `../work/<id>/ppc/native/*.dll` and included package
  binaries. Played on Windows 11 x64 (Ryzen 7 5700X3D, RTX 5070, Eye of Providence 0.1.7) with zero supplied 2.4
  cores:
  - **Budokai (`GD7E70`, git-checkout launcher):** 185 compilation units, 106.5 MiB (`GD7E70.dll` SHA-256
    `d02a99a6…7643`, `SOURCE-SHA256SUMS` `21c0937b…bf82`). Launcher reported `lifted: one core (main.dol)`. Booted
    past logos, created a fresh Slot A save in New Game ("Save file successfully created"), entered Story Episode 1
    ("Mysterious Alien Attack!!", Goku vs Raditz), confirmed character shadows at both fighters' feet, `2 HIT!`
    combo and "1P PAUSE" at 59.9–60.1 FPS (`1280x960`, 100% speed, 124–143% max headroom, 61,932 fields,
    1,018,445 typed draws, 0 FIFO bytes, 0 loud stops, clean close).
  - **Extracted downloadable Windows package (`sbk-windows-x86_64.zip`):** extracted into a clean folder; before
    choosing discs, `--check` and the launcher window showed `Renderer: ✓ Eye of Providence 0.1.7 (included)`,
    `Host: ✓ included`, `Disc: ✗ no disc chosen`, `Game: ✗ not lifted yet (Set up)`. Then with the freshly lifted
    public `.dll` cores in the package's `work\` folder and discs chosen via **Choose disc…**:
  - **Sagas (`GZEE70`, extracted Windows package):** 317 compilation units, 186.9 MiB (`GZEE70.dll` SHA-256
    `1fc7ae88…2c9a`, `SOURCE-SHA256SUMS` `eee608ed…f24e5`). Booted through `PLAY` (`Host: ✓ included`,
    `Renderer: ✓ Eye of Providence 0.1.7 (included)`, `Game: ✓ lifted: one core (main.dol)`) past logos through
    Main Menu → Play Sagas → Memory Card Slot A → Normal → Goku: The Arrival, dismissed the mission objective card
    and ran Goku up the hill toward the Z-Coin rock at 30.0–31.0 FPS (`1280x960`, 100% speed, 188–196% max
    headroom, 17,256 fields, 136,699 typed draws, 0 FIFO bytes, 0 loud stops, clean close returning `"Game closed."`
    in the package launcher).
  - **Budokai 2 (`GZ3E70`, extracted Windows package):** 216 compilation units, 112.2 MiB (`GZ3E70.dll` SHA-256
    `0554701a…8913`, `SOURCE-SHA256SUMS` `d5d909c2…ab9c7`). Booted through `PLAY` past logos and opening movie
    (48.7–51.1 FPS during software movie decode on un-PGO'd `-O2` portable lifted C), created fresh Slot A save
    data in New Game ("Save data successfully created."), navigated Main Menu → Dueling → 1P vs COM → Goku vs Gohan
    on Island, and landed a `-110` combo + "1P PAUSE" at 60.0–61.4 FPS (`1280x960`, 100% speed, 150–163% max
    headroom, 35,765 fields, 2,043,605 typed draws, 0 FIFO bytes, 0 loud stops, clean close).

- GitHub Release `v0.1.0` published (`v0.1.0 - Windows x64 and Android arm64 packages (GPL-3.0, bring-your-own-disc)`),
  attaching the verified GPL-3.0 bring-your-own-disc packages and `SHA256SUMS.txt` (zero game code, discs, cores or
  saves):
  - `sbk-windows-x86_64.zip` (`21,679,377` bytes, SHA-256 `37ebd58aed96910765442579ea07bd7ea5489dd99ee560eeed633d5e58c9e503`)
  - `sbk.apk` (`8,885,113` bytes, SHA-256 `4a9f787947a547b7a44f2db617123d3e2ad3c106dda86007d2efbdb60a5a3754`)
  - `SHA256SUMS.txt` (`163` bytes, SHA-256 `bd777c222532d1847fb2c4971e58c7a28ab62fbe25d4b6bb850f826ed68f8469`)

## Not done yet

Initial `v0.1.0` bring-up, public Nimbus Lifter (`70c9e2c`) profiles across Linux x86-64 / Windows x64 / Android
arm64, cross-platform Wi-Fi LAN lockstep across all three OS pairs, and downloadable Windows / Android packages are
complete. Optional future work: PGO / fastmem tuning for portable `-O2` Android arm64 Budokai 1 & 2 builds, and
controller / `LOCAL 2 PLAYERS` multi-pad test on Windows.
