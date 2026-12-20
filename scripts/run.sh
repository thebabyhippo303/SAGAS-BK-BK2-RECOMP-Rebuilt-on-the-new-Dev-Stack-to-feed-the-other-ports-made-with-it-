#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Play from the command line.
#
#   scripts/run.sh [DISC.iso | DISC.nkit.iso | DISC.rvz | ARCHIVE.7z/.zip] [host options...]
#
# The disc is checked (GZEE70, GD7E70 or GZ3E70, main.dol digest); an archive or RVZ/WIA is
# unpacked once into ../work/disc. Without a disc argument the staged disc in ../work/disc
# is used. The game is the disc's: each game keeps its own saves under ../work/saves/<game id>.
# Core resolution prefers SBK_CORE, then ../work/<id>/core/*.so, then ../work/<id>/ppc/native/*.so,
# then a bundled prebuilt core in cores/<id>/ (selecting x86-64-v3 vs -base.so by CPU flags).
#
# Environment: SBK_WORK, SBK_CORE (main core .so), EOP_LIB (renderer library), SBK_HOST.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="${SBK_WORK:-$(dirname "$ROOT")/work}"
export SBK_WORK="$WORK"

DISC=""
if [ $# -gt 0 ] && [ "${1#-}" = "$1" ]; then DISC="$1"; shift; fi
DISC="${DISC:-${SBK_DISC:-}}"
if [ -z "$DISC" ]; then
  DISC="$(ls "$WORK"/disc/*.iso "$WORK"/disc/*.gcm 2>/dev/null | head -1 || true)"
  [ -n "$DISC" ] || { echo "run: give your disc (ISO, NKit ISO, RVZ/WIA, or the 7z/zip it came in)" >&2; exit 2; }
fi
DISC="$(python3 -I "$ROOT/scripts/sbkdisc.py" import "$DISC")"
GAME="$(python3 -I "$ROOT/scripts/sbkdisc.py" info "$DISC" | cut -d" " -f1)"
GW="$WORK/$GAME"

HOST="${SBK_HOST:-$ROOT/build/kami-gc}"
[ -x "$HOST" ] || [ ! -x "$ROOT/bin/kami-gc" ] || HOST="$ROOT/bin/kami-gc"
[ -x "$HOST" ] || "$ROOT/scripts/build_host.sh"

CORE="${SBK_CORE:-$(ls "$GW"/core/*.so "$GW"/ppc/native/*.so 2>/dev/null | head -1 || true)}"
if [ -z "$CORE" ] && [ -d "$ROOT/cores/$GAME" ]; then
  CPU_FLAGS="$(grep -m1 '^flags' /proc/cpuinfo 2>/dev/null || true)"
  if echo "$CPU_FLAGS" | grep -qw avx2 && echo "$CPU_FLAGS" | grep -qw bmi2 && echo "$CPU_FLAGS" | grep -qw fma && [ -f "$ROOT/cores/$GAME/$GAME.so" ]; then
    CORE="$ROOT/cores/$GAME/$GAME.so"
  elif [ -f "$ROOT/cores/$GAME/$GAME-base.so" ]; then
    CORE="$ROOT/cores/$GAME/$GAME-base.so"
  elif [ -f "$ROOT/cores/$GAME/$GAME.so" ]; then
    CORE="$ROOT/cores/$GAME/$GAME.so"
  fi
fi
if [ -z "$CORE" ]; then
  "$ROOT/scripts/make_core.sh" "$DISC"
  CORE="$(ls "$GW"/ppc/native/*.so | head -1)"
fi
# One core: main.dol. A core from an older lift (no Direct GX hooks) is refused.
if command -v nm >/dev/null; then
  SYMS="$(nm -D --defined-only "$CORE")"
  for s in nimbus_gx_stream; do
    printf '%s\n' "$SYMS" | grep -w "$s" >/dev/null || { echo "run: $CORE is an older lift (no $s); remove $GW/ppc and run scripts/make_core.sh" >&2; exit 1; }
  done
fi

if [ -z "${EOP_LIB:-}" ]; then
  # the newest downloaded or bundled release first (version order: 0.1.10 after 0.1.9)
  for c in $(ls -d "$WORK"/eye-of-providence-*-linux-x86_64 "$ROOT"/eye-of-providence-*-linux-x86_64 2>/dev/null | sort -rV | sed 's|$|/lib/libsagas_live_graphics.so|') \
           "$WORK/eye-of-providence/build/renderer/base/native/sagas/libsagas_live_graphics.so" \
           "$HOME/eye-of-providence-public/build/renderer/base/native/sagas/libsagas_live_graphics.so"; do
    [ -f "$c" ] && { EOP_LIB="$c"; break; }
  done
fi
[ -n "${EOP_LIB:-}" ] && [ -f "$EOP_LIB" ] || { echo "run: Eye of Providence is required: run scripts/setup.sh or set EOP_LIB" >&2; exit 1; }

# --idle ADDR:SDA: the SDK idle loop in SelectThread (lwz rD,SDA(r13); cmplwi rD,0; beq itself).
# Defaults to lift/<game id>/idle.txt when present; set SBK_IDLE=0 to disable or SBK_IDLE=ADDR:SDA to override.
IDLE=()
IDLE_SPEC="${SBK_IDLE:-}"
if [ -z "$IDLE_SPEC" ] && [ -f "$ROOT/lift/$GAME/idle.txt" ]; then
  IDLE_SPEC="$(tr -d ' \t\r\n' < "$ROOT/lift/$GAME/idle.txt")"
fi
[ -n "$IDLE_SPEC" ] && [ "$IDLE_SPEC" != "0" ] && IDLE=(--idle "$IDLE_SPEC")
# The performance overlay is on by default, as the launcher sets it (launcher.py: the rows of
# eop/user/performance.ini); a start from here writes the same rows when there are none yet.
if [ ! -f "$WORK/eop/user/performance.ini" ]; then
  mkdir -p "$WORK/eop/user"
  printf '%s=1\n' fps speed maximum load frametime vi resolution > "$WORK/eop/user/performance.ini"
fi
REL_IMAGES=()
[ -f "$GW/rel-images.txt" ] && while read -r spec; do REL_IMAGES+=(--rel-image "$spec"); done < "$GW/rel-images.txt"
TARGET_FPS_ARGS=()
case "$GAME" in
  GZEE70) TARGET_FPS_ARGS=(--target-fps 30) ;;
  GD7E70|GZ3E70) TARGET_FPS_ARGS=(--target-fps 60) ;;
esac
TEX_PACK="${SBK_TEX_PACK:-}"
if [ -z "$TEX_PACK" ] && [ -f "$WORK/launcher-settings.json" ]; then
  TEX_PACK="$(python3 -I -c 'import json,sys; d=json.load(open(sys.argv[1])); print((d.get("texture_packs") or {}).get(sys.argv[2], ""))' "$WORK/launcher-settings.json" "$GAME" 2>/dev/null || true)"
fi
TEX_ARGS=()
[ -n "$TEX_PACK" ] && [ -d "$TEX_PACK" ] && TEX_ARGS=(--texture-pack "$TEX_PACK")
SEED_DIR="${SBK_SHADER_SEED:-}"
if [ -z "$SEED_DIR" ]; then
  for d in "$ROOT/shaders" "$ROOT/bin"; do
    [ -f "$d/initial_pipeline_cache.db" ] && { SEED_DIR="$d"; break; }
  done
fi
SEED_ARGS=()
[ -n "$SEED_DIR" ] && [ -f "$SEED_DIR/initial_pipeline_cache.db" ] && SEED_ARGS=(--shader-seed "$SEED_DIR")
mkdir -p "$WORK/saves/$GAME"
exec "$HOST" --core "$CORE" "${REL_IMAGES[@]}" "${IDLE[@]}" "${TARGET_FPS_ARGS[@]}" "${TEX_ARGS[@]}" "${SEED_ARGS[@]}" \
  --disc "$DISC" --eop "$EOP_LIB" \
  --eop-dir "$WORK/eop" --save-dir "$WORK/saves/$GAME" "$@"
