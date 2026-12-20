#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Lift one of this port's games (GZEE70, GD7E70, GZ3E70) with the Nimbus Lifter (pinned commit 70c9e2c)
# into one native core. The disc image and everything generated from it stay OUTSIDE this repository.
#
#   scripts/make_core.sh /path/to/game.iso
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
exec python3 -IB "$REPO_ROOT/scripts/make_core.py" "${1:?usage: make_core.sh /path/to/game.iso}"
