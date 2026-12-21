#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# The Android app (arm64), as an APK: the host (libmain.so, built here with the NDK), Eye of Providence's Android
# release (the renderer, SDL3, the C++ runtime and SDL's Java side; downloaded and checked against the SHA-256 pinned
# below) and the launcher in app/.
#
#   android/build.sh            -> ../work/android/sbk.apk (DIY core picker)
# Set SBK_24_APK to the original arm64 Nimbus 2.4 APK to include all three
# approved cores. The launcher then needs only the player's disc.
# An explicit but empty or invalid input must never produce a DIY package.
# Optional SBK_SHADER_SEED points to initial_pipeline_cache.db.
# SBK_SHADER_SEED_SHA256 pins its digest for repeatable release builds.
#
# Environment: ANDROID_NDK (r29), ANDROID_BUILD_TOOLS (aapt2, d8, zipalign, apksigner: build-tools 35),
# ANDROID_JAR (android.jar of API 35), JAVA_HOME (JDK 17 or later),
# SBK_KEYSTORE / SBK_KEY_PASS (the signing key: created on the first build when missing; keep it to update the app).
set -euo pipefail
# Info-ZIP reads environment defaults as command arguments, including archive paths.
unset ZIP ZIPOPT UNZIP UNZIPOPT
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="${SBK_WORK:-$(dirname "$ROOT")/work}"
OUT="$WORK/android"
B="$OUT/build"
: "${ANDROID_NDK:?set ANDROID_NDK}" "${ANDROID_BUILD_TOOLS:?set ANDROID_BUILD_TOOLS}" "${ANDROID_JAR:?set ANDROID_JAR}"
: "${JAVA_HOME:?set JAVA_HOME}"
KEYSTORE="${SBK_KEYSTORE:-$OUT/sbk-release.keystore}"
mkdir -p "$OUT" "$B"

EOP_VERSION=0.1.10
EOP_ZIP=eye-of-providence-$EOP_VERSION-android-arm64.zip
EOP_ZIP_SHA256=a423a6d61f806da8edb8d02134f24601bd178bff976820bc483a0bfc54f063ac
echo "== Eye of Providence $EOP_VERSION for Android"
if [ ! -f "$WORK/$EOP_ZIP" ]; then
  curl -fL --retry 3 -o "$WORK/$EOP_ZIP.part" \
    "https://github.com/thebabyhippo303/eye-of-providence/releases/download/v$EOP_VERSION/$EOP_ZIP"
  mv "$WORK/$EOP_ZIP.part" "$WORK/$EOP_ZIP"
fi
echo "$EOP_ZIP_SHA256  $WORK/$EOP_ZIP" | sha256sum -c --quiet || { echo "android/build.sh: $EOP_ZIP does not match its pinned SHA-256" >&2; exit 1; }
EOP="$B/eye-of-providence-$EOP_VERSION-android-arm64"
rm -rf "$EOP"
unzip -q "$WORK/$EOP_ZIP" -d "$B"

echo "== host (libmain.so)"
KAMI="$(python3 -IB "$ROOT/scripts/kami.py" --work "$WORK")"
cmake -S "$ROOT/android" -DKAMI_HOST_DIR="$KAMI" -B "$B/native" -G Ninja -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-30 -DANDROID_STL=c++_shared -DCMAKE_BUILD_TYPE=Release >/dev/null
ninja -j "${JOBS:-2}" -C "$B/native" main

echo "== native libraries"
LIBS="$B/apk/lib/arm64-v8a"
rm -rf "$B/apk" && mkdir -p "$LIBS"
cp "$B/native/libmain.so" "$LIBS/"
cp "$EOP"/lib/arm64-v8a/{libSDL3,libc++_shared,libsagas_live_graphics}.so "$LIBS/"     # the renderer, SDL3 and the NDK's C++ runtime the host also uses
"$ANDROID_NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded "$LIBS/libmain.so"

echo "== disc and texture import checks"
mkdir -p "$B/tests"
"$JAVA_HOME/bin/javac" --release 11 -encoding UTF-8 -d "$B/tests" \
  "$ROOT/android/app/java/org/nimbusrecomp/sbk/Disc.java" "$ROOT/android/tests/DiscTest.java" \
  "$ROOT/android/app/java/org/nimbusrecomp/sbk/TexturePack.java" "$ROOT/android/tests/TexturePackTest.java" \
  "$ROOT/android/app/java/org/nimbusrecomp/sbk/ShaderSeed.java" "$ROOT/android/tests/ShaderSeedTest.java"
"$JAVA_HOME/bin/java" -cp "$B/tests" org.nimbusrecomp.sbk.DiscTest
"$JAVA_HOME/bin/java" -cp "$B/tests" org.nimbusrecomp.sbk.TexturePackTest "$ROOT/android/app/icon.png"

"$JAVA_HOME/bin/java" -cp "$B/tests" org.nimbusrecomp.sbk.ShaderSeedTest
echo "== resources and Java"
RES="$B/res"
rm -rf "$RES" "$B/java" "$B/classes" && mkdir -p "$RES/values" "$RES/mipmap-xxhdpi" "$B/classes"
# Share the desktop's accepted DOLs. Package only known native libraries,
# never an entire APK or any content from the player's storage.
python3 -IB - "$ROOT/scripts" "$RES/values/strings.xml" "$LIBS" "$EOP_VERSION" <<'PY'
import hashlib
import os
from pathlib import Path
import re
import sys
from xml.etree import ElementTree as ET
import zipfile

sys.path.insert(0, sys.argv[1])
from sbkdisc import GAMES

libs = Path(sys.argv[3])
source = os.environ.get("SBK_24_APK")
pins = {
    "GD7E70": "d1c4a3b829d2dfc7e738d3112656f2b26af18b7e09692aa9ab1a308ff61bc62d",
    "GZ3E70": "9a668da42f24e8018f0631097e29426663d47ed0c8bf77bb872e7086451343b2",
    "GZEE70": "de19029732679d5347e94cea53b4a8c62b21bbb7e41fc941b81cd2f2f0ac08f4",
}
if source is not None:
    if not Path(source).is_file() or not zipfile.is_zipfile(source):
        sys.exit("SBK_24_APK must point to the original 2.4 arm64 APK")
    if pins.keys() != GAMES.keys():
        sys.exit("The pinned core set does not match the launcher")
    with zipfile.ZipFile(source) as z:
        for game, expected in pins.items():
            name = "lib" + game + ".so"
            member = "lib/arm64-v8a/" + name
            if z.namelist().count(member) != 1 or z.getinfo(member).file_size > 256 << 20:
                sys.exit(f"Missing, duplicated or oversized 2.4 library: {name}")
            digest = hashlib.sha256()
            with z.open(member) as src, (libs / name).open("xb") as dst:
                for part in iter(lambda: src.read(1 << 20), b""):
                    digest.update(part)
                    dst.write(part)
            if digest.hexdigest() != expected:
                sys.exit(f"{name} does not match the approved 2.4 Android core")
            print(f"{name} verified")
r = ET.Element("resources")
seed = os.environ.get("SBK_SHADER_SEED")
pin = os.environ.get("SBK_SHADER_SEED_SHA256")
if pin and not seed:
    sys.exit("Set SBK_SHADER_SEED when providing its digest")
fingerprint = ""
if seed is not None:
    import sqlite3
    path = Path(seed)
    if not path.is_file() or path.stat().st_size > 64 << 20:
        sys.exit("SBK_SHADER_SEED must be a small, finalized Aurora database")
    payload = path.read_bytes()
    fingerprint = hashlib.sha256(payload).hexdigest()
    if pin and fingerprint != pin.lower():
        sys.exit("Shader seed SHA-256 mismatch")
    # Validate the exact copy being packaged. No live cache or SQLite sidecar is shipped.
    asset = libs.parents[1] / "assets" / "shaders" / "initial_pipeline_cache.db"
    asset.parent.mkdir(parents=True, exist_ok=True)
    asset.write_bytes(payload)
    db = sqlite3.connect(asset.resolve().as_uri() + "?mode=ro&immutable=1", uri=True)
    try:
        db.execute("PRAGMA trusted_schema=OFF")
        if db.execute("PRAGMA quick_check").fetchall() != [("ok",)]:
            sys.exit("Invalid shader seed database")
        if db.execute("SELECT value FROM aurora_schema").fetchall() != [(1,)]:
            sys.exit("Unsupported Aurora shader seed schema")
        if set(db.execute("SELECT name FROM sqlite_master WHERE type='table'")) != {("aurora_schema",),("pipeline_cache",)}:
            sys.exit("Unexpected table in shader seed")
        counts = list(db.execute("SELECT type,config_version,config_size,length(config),count(*) "
                                  "FROM pipeline_cache GROUP BY 1,2,3,4"))
        if not any(t == 3 for t, *_ in counts) or any(
                (t, v, n) not in {(3,20,876), (0,2,12), (4,2,16)} or n != size
                for t, v, n, size, count in counts):
            sys.exit("Shader seed contains incompatible pipeline descriptions")
        print("Verified shader seed:", sum(row[-1] for row in counts), "pipelines")
    finally:
        db.close()
ET.SubElement(r, "string", name="shader_seed_digest").text = fingerprint
ET.SubElement(r, "bool", name="bundled_cores").text = "true" if source is not None else "false"
ET.SubElement(r, "string", name="eop_version").text = sys.argv[4]
# The LAN handshake includes the same per-game idle option as the desktop.
profiles = ET.SubElement(r, "string-array", name="idle_specs")
for game in GAMES:
    path = Path(sys.argv[1]).parent / "lift" / game / "idle.txt"
    spec = path.read_text().strip() if path.is_file() else ""
    if not spec or spec == "0":
        continue
    if not re.fullmatch(r"0x[0-9a-fA-F]+:-?[0-9]+", spec):
        sys.exit(f"Invalid idle specification for {game}")
    ET.SubElement(profiles, "item").text = game + "=" + spec
discs = ET.SubElement(r, "string-array", name="disc_digests")
for game, (_, digest) in GAMES.items():
    ET.SubElement(discs, "item").text = game + "=" + digest
ET.ElementTree(r).write(sys.argv[2], encoding="utf-8")
PY
cp "$ROOT/android/app/icon.png" "$RES/mipmap-xxhdpi/icon.png"
"$ANDROID_BUILD_TOOLS/aapt2" compile --dir "$RES" -o "$B/res.zip"
"$ANDROID_BUILD_TOOLS/aapt2" link -o "$B/base.apk" -I "$ANDROID_JAR" --manifest "$ROOT/android/app/AndroidManifest.xml" \
  --java "$B/java" --auto-add-overlay "$B/res.zip" --min-sdk-version 30 --target-sdk-version 33
SDLJ="$EOP/java"
mapfile -d "" -t java_files < <(find "$ROOT/android/app/java" "$SDLJ" "$B/java" -name '*.java' -print0)
"$JAVA_HOME/bin/javac" -source 11 -target 11 -nowarn -encoding UTF-8 -cp "$ANDROID_JAR" -d "$B/classes" "${java_files[@]}"
mapfile -d "" -t classes < <(find "$B/classes" -name '*.class' -print0)
"$ANDROID_BUILD_TOOLS/d8" --release --min-api 30 --lib "$ANDROID_JAR" --output "$B" "${classes[@]}"

echo "== APK"
cp "$B/base.apk" "$B/unsigned.apk"
(cd "$B" && zip -qj unsigned.apk classes.dex && cd apk
  zip -qr ../unsigned.apk lib
  if [ -f assets/shaders/initial_pipeline_cache.db ]; then
    zip -q ../unsigned.apk assets/shaders/initial_pipeline_cache.db
  fi
)
"$ANDROID_BUILD_TOOLS/zipalign" -f -P 16 4 "$B/unsigned.apk" "$B/aligned.apk"
if [ ! -f "$KEYSTORE" ]; then
  echo "android/build.sh: no signing key yet: making $KEYSTORE (keep it: updates must be signed with the same key)"
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass "${SBK_KEY_PASS:-sbk-android}" -alias sbk \
    -keyalg RSA -keysize 3072 -validity 20000 -dname "CN=DBZ Sagas Budokai port" >/dev/null 2>&1
fi
"$ANDROID_BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:${SBK_KEY_PASS:-sbk-android}" --ks-key-alias sbk \
  --out "$OUT/sbk.apk" "$B/aligned.apk"
"$ANDROID_BUILD_TOOLS/apksigner" verify "$OUT/sbk.apk"
"$ANDROID_BUILD_TOOLS/zipalign" -c -P 16 4 "$OUT/sbk.apk"
for lib in "$LIBS"/*.so; do
  unzip -p "$OUT/sbk.apk" "lib/arm64-v8a/${lib##*/}" | cmp - "$lib"
done
if [ -n "${SBK_SHADER_SEED:-}" ]; then
  unzip -p "$OUT/sbk.apk" assets/shaders/initial_pipeline_cache.db | cmp - "$SBK_SHADER_SEED"
fi
ls -lh "$OUT/sbk.apk"
