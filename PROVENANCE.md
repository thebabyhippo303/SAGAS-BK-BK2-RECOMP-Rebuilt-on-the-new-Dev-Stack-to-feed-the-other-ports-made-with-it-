# Provenance

Everything in this repository is GPL-3.0-only unless a file says otherwise.

## Started from

- **Darkened Skye GameCube port** (same owner, GPL-3.0-only,
  https://github.com/thebabyhippo303/Darkened-Sky-Recomp-Bring-Up) at
  `88dfc99ca86d01b7851383b93e0ac6dc58112136`: the host (`host/`), scripts,
  launcher, tests and build files, renamed (`sbk-gc`, `SBK_*` switches,
  `scripts/sbkdisc.py`). Its own provenance carries over with the files: it
  started from the Finding Nemo port, which came down the line BIONICLE Heroes
  → Power Rangers: Dino Thunder → Yu-Gi-Oh! The Falsebound Kingdom → Harvest
  Moon: A Wonderful Life → Super Mario Sunshine → Beyblade VForce (Hashi
  components under MIT in `third_party/hashi`, the DejaVu font for the IPL ROM
  font).
- **Not carried over:** that port's lift profile, its Direct GX descriptor,
  its disc identity and its screenshots, which belong to that game.

## From the Nimbus 2.4 GameCube host (same owner)

Adapted into `host/gc_host.cpp` and released here under GPL-3.0-only, so that
the GameCube cores these three games already had run on this host unchanged:

- **Fastmem** (namespace `fm`): the guest-memory window at the core's
  `sagas_fastmem_base`, the shared mapping of guest RAM and the VMEM window, and
  the SIGSEGV handler that decodes a faulting access and completes it through
  the core's slow path, falling back to the core's exception table.
- **System instructions** a core hands back (`instruction_fallback`): cache and
  sync instructions, `mfspr`/`mtspr`, `mftb`, `mfmsr`/`mtmsr`, the segment
  registers and `dcbz`. Unknown instructions stay a loud stop here, where the
  2.4 host logged them.

## Not in this repository

No disc, executable, lifted code, core, save or renderer cache. Those are made
from your own discs and stay in `../work`. No emulator code is used.
