#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# One-time setup: check the tools, get Eye of Providence and the shared Kami-No-Shinden host,
# and, when you give your disc, stage it and lift the game (unless a bundled or supplied core
# is already present). Nothing game-derived is written into this repository; everything goes
# to ../work.
#
#   scripts/setup.sh [DISC.iso | DISC.rvz | ARCHIVE.7z/.zip]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="${SBK_WORK:-$(dirname "$ROOT")/work}"
export SBK_WORK="$WORK"

mkdir -p "$WORK"

BUNDLED_HOST=0
[ -x "$ROOT/bin/kami-gc" ] && [ "${SBK_REBUILD_HOST:-0}" != 1 ] && BUNDLED_HOST=1
BUNDLED_EOP=0
ls "$ROOT"/eye-of-providence-*-linux-x86_64/lib/libsagas_live_graphics.so >/dev/null 2>&1 && BUNDLED_EOP=1

if [ "$BUNDLED_HOST" = 0 ]; then
  missing=()
  for c in git cmake ninja python3 patch nm curl tar sha256sum; do command -v "$c" >/dev/null || missing+=("$c"); done
  command -v clang-20 >/dev/null || command -v clang >/dev/null || missing+=("clang-20")
  python3 -c 'import gi; gi.require_version("Gtk", "3.0")' 2>/dev/null || echo "setup: note: python3-gi with GTK 3 is needed for the launcher window" >&2
  command -v 7z >/dev/null || echo "setup: note: 7z (p7zip-full) is needed to open a disc kept in a .7z archive" >&2
  if [ ${#missing[@]} -gt 0 ]; then
    echo "setup: missing: ${missing[*]}" >&2
    echo "On Ubuntu: sudo apt-get install build-essential git cmake ninja-build clang-20 python3 python3-gi gir1.2-gtk-3.0 \\" >&2
    echo "  p7zip-full curl libvulkan1 libpng16-16t64 libfreetype6" >&2
    exit 1
  fi
fi

echo "== Eye of Providence 0.1.10 (renderer)"
if [ "$BUNDLED_EOP" = 1 ]; then
  echo "setup: using included Eye of Providence"
elif [ -n "${EOP_LIB:-}" ] && [ -f "$EOP_LIB" ]; then
  echo "setup: using EOP_LIB=$EOP_LIB"
else
  "$ROOT/scripts/build_eop.sh"
fi

echo "== Kami-No-Shinden host"
if [ "$BUNDLED_HOST" = 1 ]; then
  echo "setup: using included $ROOT/bin/kami-gc"
else
  "$ROOT/scripts/build_host.sh"
fi

if [ $# -gt 0 ]; then
  echo "== disc"
  DISC="$(python3 -I "$ROOT/scripts/sbkdisc.py" import "$1")"
  GAME="$(python3 -I "$ROOT/scripts/sbkdisc.py" info "$DISC" | cut -d" " -f1)"
  GW="$WORK/$GAME"
  echo "== core ($GAME)"
  if ls "$GW"/core/*.so >/dev/null 2>&1; then
    echo "setup: using the core you supplied in $GW/core"
  elif ls "$ROOT/cores/$GAME"/*.so >/dev/null 2>&1; then
    echo "setup: using bundled 2.4 native core for $GAME"
  elif ls "$GW"/ppc/native/*.so >/dev/null 2>&1; then
    META="$(python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); print(d.get("optimization","?"), int(bool((d.get("core_build_ids") or {}).get("main"))), int(bool(d.get("fastmem"))))' "$GW/ppc/result.json" 2>/dev/null || echo "? 0 1")"
    read -r OPT HAS_ID FASTMEM <<<"$META"
    if [ "$HAS_ID" != "1" ] || [ "$FASTMEM" != "0" ] || { [ "$OPT" != "O2" ] && [ "$OPT" != "O3" ]; } || { [ -n "${SBK_OPT:-}" ] && [ "$OPT" != "$SBK_OPT" ]; }; then
      echo "setup: rebuilding $GAME with checked memory from cached source"
      "$ROOT/scripts/make_core.sh" "$DISC"
    else
      echo "setup: core already lifted in $GW (-$OPT)"
    fi
  elif [ -f "$ROOT/lift/$GAME/lift-profile.json" ]; then
    echo "== lift (Nimbus Lifter 70c9e2c, pinned)"
    "$ROOT/scripts/make_core.sh" "$DISC"
  else
    echo "setup: $GAME has no lift profile yet (lift/README.md): put its core in $GW/core/ to play it" >&2
  fi
  echo "setup: done. Play with scripts/launcher.sh, or scripts/run.sh"
else
  echo "setup: done. Give your disc to the launcher (scripts/launcher.sh) or run scripts/setup.sh DISC"
fi
