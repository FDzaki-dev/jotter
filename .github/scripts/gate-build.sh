#!/usr/bin/env bash
# Gerbang blocking: kompilasi varian + validasi hasil kompilasi (APK, integritas, manifest, mapping R8).
# Pakai: gate-build.sh <debug|release>
# set +e + exit 0 sengaja: hasil dilaporkan lewat ci-parts/build-<varian>.status, bukan exit code.
set +e
. "$(dirname "$0")/ci-common.sh"

VARIANT="${1:-}"
START="$(ci_now)"
case "$VARIANT" in
  debug)   TASK=":app:assembleDebug" ;;
  release) TASK=":app:assembleRelease" ;;
  *) ci_write_status build "${VARIANT:-unknown}" NOT_VERIFIED "$START" "varian tidak dikenal"; exit 0 ;;
esac

LOG="$PARTS_DIR/build-${VARIANT}.log"
gradle "$TASK" --no-daemon --stacktrace --warning-mode all > "$LOG" 2>&1
RC=$?
ci_cap "$LOG"

STATUS=PASS
DETAIL=""
if [ "$RC" -ne 0 ]; then
  STATUS=FAIL
  DETAIL="gradle exit ${RC}"
else
  APK_DIR="app/build/outputs/apk/${VARIANT}"
  for ABI in armeabi-v7a arm64-v8a x86_64; do
    F="${APK_DIR}/app-${ABI}-${VARIANT}.apk"
    if [ ! -s "$F" ]; then
      STATUS=FAIL; DETAIL="${DETAIL}APK hilang: ${ABI}; "; continue
    fi
    unzip -tq "$F" > /dev/null 2>&1 || { STATUS=FAIL; DETAIL="${DETAIL}APK korup: ${ABI}; "; }
    printf '%s %s bytes\n' "$(basename "$F")" "$(wc -c < "$F")" >> "$PARTS_DIR/build-${VARIANT}.apks.txt"
  done

  # Validasi manifest hasil kompilasi (package + minSdk) lewat aapt2 bila tersedia.
  SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  AAPT2=""
  [ -n "$SDK" ] && AAPT2="$(ls -d "$SDK"/build-tools/*/aapt2 2>/dev/null | sort -V | tail -1)"
  PROBE="${APK_DIR}/app-arm64-v8a-${VARIANT}.apk"
  if [ -n "$AAPT2" ] && [ -s "$PROBE" ]; then
    BADGING="$("$AAPT2" dump badging "$PROBE" 2>/dev/null)"
    printf '%s\n' "$BADGING" | head -5 > "$PARTS_DIR/build-${VARIANT}.badging.txt"
    printf '%s\n' "$BADGING" | grep -q "^package: name='com.jotter.notes'" || { STATUS=FAIL; DETAIL="${DETAIL}package != com.jotter.notes; "; }
    printf '%s\n' "$BADGING" | grep -q "^minSdkVersion:'31'" || { STATUS=FAIL; DETAIL="${DETAIL}minSdk != 31; "; }
  elif [ "$STATUS" = "PASS" ]; then
    STATUS=NOT_VERIFIED; DETAIL="${DETAIL}aapt2 tidak tersedia, cek manifest dilewati; "
  fi

  # Release: R8 wajib menghasilkan mapping.txt (bukti minify benar-benar jalan).
  if [ "$VARIANT" = "release" ] && [ ! -s "app/build/outputs/mapping/release/mapping.txt" ]; then
    STATUS=FAIL; DETAIL="${DETAIL}mapping.txt R8 tidak ada; "
  else
    [ "$VARIANT" = "release" ] && cp "app/build/outputs/mapping/release/mapping.txt" "$PARTS_DIR/build-release.mapping.txt" 2>/dev/null
  fi
  [ -z "$DETAIL" ] && DETAIL="3 APK (armeabi-v7a, arm64-v8a, x86_64) valid"
fi

ci_write_status build "$VARIANT" "$STATUS" "$START" "$DETAIL"
exit 0
