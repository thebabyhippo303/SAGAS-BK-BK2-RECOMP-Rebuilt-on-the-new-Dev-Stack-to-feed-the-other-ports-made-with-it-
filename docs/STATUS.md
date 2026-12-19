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
  runs out inside matched C). This host does not run the bridge yet; that is next.

## Not done yet

The title, menus and a fight in Budokai 1; Budokai 2; Sagas (it needs the 2.4
fiber bridge for its matched C); the launcher for three games; split screen
and LAN play; Windows and Android; lifting the cores with the Nimbus Lifter.
