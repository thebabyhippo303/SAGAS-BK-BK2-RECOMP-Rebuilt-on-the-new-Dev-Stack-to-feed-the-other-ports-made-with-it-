# Provenance

## Game input (not in this repository)

- Dragon Ball Z: Sagas, GameCube `GZEE70`, SHA-256 of `main.dol`: `eaa4457d9c67647ce6901aecf3bc53681b12bc44b7c09532145d4f1b064efdf1`
- Dragon Ball Z: Budokai, GameCube `GD7E70`, SHA-256 of `main.dol`: `0a18b011bfa636664932fbdeb1677fa5c6af660d298f2f0c6eeb9294252962cd`
- Dragon Ball Z: Budokai 2, GameCube `GZ3E70`, SHA-256 of `main.dol`: `e8940f32d9e91a34a0b4d7c3e67c1467bfd52f49ad8d9f476a516adbf3cebe17`

`build.py` checks the game ID and `main.dol` before it uses a disc.

## Finished programs, version 0.3.4

| System | File | SHA-256 |
| :--- | :--- | :--- |
| Linux x86-64 | `sbk-linux-x86_64.run` | `ac44dfca9881d7fb983c76bd6336de98e7211dbcf631e5fa548e3b92dcef6689` |
| Windows x64 | `sbk-windows-x86_64.exe` | `9043674e8e374cbda1c797001979a8f650d549af8dfa732172e47509cc534e18` |
| Android arm64 | `sbk-android-arm64.apk` | `b6e16171c40d63df4db714efa83e51eda38e2e467843d63ba079947c00663d4d` |

These record how the programs were made. They don't say how far the game has been played.

## Parts fetched when building

| Part | Source | Revision |
| :--- | :--- | :--- |
| Host | https://github.com/thebabyhippo303/Kami-No-Shinden | `6d4b5437bf5b5f779dc0931b54af9e8170af176b` |
| Renderer | https://github.com/thebabyhippo303/eye-of-providence | `v0.1.26` |
| Lifter | https://github.com/thebabyhippo303/Nimbus-Lifter | `66c75eb4c045be1be1324e05ce33ac24fa9ce8c0` |
| SDL 3.4.10 | https://github.com/libsdl-org/SDL | `12b34280415ec8418c864408b93d008a20a6530687ee613d60bfbd20411f2785` (archive SHA-256) |

## Third-party files in this repository

| File | What it is | License |
| :--- | :--- | :--- |
| `launcher/src/stb_truetype.h` | Font drawing, by Sean Barrett | MIT or Unlicense |
| `launcher/src/tnrp_fonts.inc` | The Lato font, by Łukasz Dziedzic | OFL-1.1 |
| `launcher/import/src/launcher/vendor/zstd` | zstd, for compressed discs and the program's own package, by Meta Platforms, Inc. and affiliates | BSD-3-Clause |
| `launcher/import/src/launcher/vendor/lzma` | LZMA SDK, for 7z archives and compressed discs, by Igor Pavlov | LZMA-SDK-9.22 |
| `launcher/import/src/launcher/vendor/bzip2` | bzip2, for compressed discs, by Julian R Seward | bzip2-1.0.6 |
| `launcher/import/src/third_party/unrar` | UnRAR 7.3.2, opens RAR archives. It may not be used to make a RAR archiver, by Alexander Roshal | LicenseRef-UnRAR |

The icons are drawn by a program from the game's name and code. They contain no game art.
