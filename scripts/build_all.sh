#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Build the shared Kami-No-Shinden host (and, if given a disc, the lifted core).
#
#   scripts/build_all.sh [/path/to/game.iso] [path/to/libsagas_live_graphics.so]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

DISC="${1:-${SBK_DISC:-}}"
EOP_LIB="${2:-${EOP_LIB:-$HOME/eye-of-providence-public/build/renderer/base/native/sagas/libsagas_live_graphics.so}}"
WORK="${SBK_WORK:-$(dirname "$ROOT")/work}"

"$ROOT/scripts/build_host.sh"

if [ -n "$DISC" ]; then
  GAME="$(python3 -I "$ROOT/scripts/sbkdisc.py" info "$DISC" | cut -d" " -f1)"
  if [ ! -f "$WORK/$GAME/ppc/native/"*.so ] 2>/dev/null; then
    "$ROOT/scripts/make_core.sh" "$DISC"
  fi
  CORE="$(ls "$WORK/$GAME"/ppc/native/*.so | head -1)"
  echo "build_all: core=$CORE"
  echo "build_all: eop=$EOP_LIB"
  echo "build_all: run it with:"
  echo "  ./build/kami-gc --core $CORE --disc $DISC --eop $EOP_LIB"
fi
echo "build_all: host built at build/kami-gc"
