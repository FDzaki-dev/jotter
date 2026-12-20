#!/usr/bin/env bash
# Gerbang non-blocking: analisis statis. Hasil dilaporkan, tidak menggagalkan gerbang.
# Pakai: gate-analysis.sh <lint|guard>
#   lint  : Android Lint (:app:lintDebug), hitung error/warning dari XML.
#   guard : pemeriksaan invarian repo (tanpa Gradle).
# Status: PASS (jalan & bersih) | FAIL (jalan & ada temuan) | NOT_VERIFIED (tidak bisa dijalankan / laporan tidak ada).
set +e
. "$(dirname "$0")/ci-common.sh"

CHECK="${1:-}"
START="$(ci_now)"

run_lint() {
  local log="$PARTS_DIR/analysis-lint.log" xml="app/build/reports/lint-results-debug.xml" rc err warn
  gradle :app:lintDebug --no-daemon --warning-mode all > "$log" 2>&1
  rc=$?
  ci_cap "$log"
  [ -f "$xml" ] && cp "$xml" "$PARTS_DIR/analysis-lint.xml"
  if [ ! -f "$xml" ]; then
    ci_write_status analysis lint NOT_VERIFIED "$START" "laporan lint XML tidak ada (gradle exit ${rc})"; return 0
  fi
  err="$(grep -c 'severity="Error"' "$xml")"
  warn="$(grep -c 'severity="Warning"' "$xml")"
  if [ "${err:-0}" -gt 0 ]; then
    ci_write_status analysis lint FAIL "$START" "error=${err} warning=${warn}"
  else
    ci_write_status analysis lint PASS "$START" "error=0 warning=${warn}"
  fi
}

run_guard() {
  local out="$PARTS_DIR/analysis-guard.log" bad="" total covered uncovered BASELINE=0
  : > "$out"
  note() { echo "$1" >> "$out"; }

  # 1. Secret tidak boleh ter-track di git.
  if git rev-parse --git-dir > /dev/null 2>&1; then
    T="$(git ls-files | grep -E '(^|/)key\.properties$|\.keystore$|\.jks$')"
    [ -n "$T" ] && { bad="${bad}secret ter-track di git; "; note "TRACKED: $T"; }
  fi
  # 2. .gitignore melindungi secret + dotfile kritis ada.
  for P in 'key.properties' 'release.keystore'; do
    grep -qxF "$P" .gitignore 2>/dev/null || { bad="${bad}.gitignore tanpa ${P}; "; }
  done
  for F in .gitignore .gitattributes .github/workflows/release.yml; do
    [ -f "$F" ] || { bad="${bad}file kritis hilang: ${F}; "; }
  done
  # 3. Versioning Lock: versionCode/versionName tidak boleh hardcode.
  grep -qE '^\s*versionCode\s*=\s*[0-9]+\s*$' app/build.gradle.kts && { bad="${bad}versionCode hardcoded; "; }
  grep -q 'appVersionCode' app/build.gradle.kts || { bad="${bad}injeksi appVersionCode hilang; "; }
  # 4. androidx.fragment harus dipin eksplisit (crash requestCode 16-bit, Batch43).
  grep -q 'androidx.fragment:fragment:' app/build.gradle.kts || { bad="${bad}pin androidx.fragment hilang; "; }
  # 5. Room: ketiga artefak satu versi dan >= 2.7.0 (bug KSP2, Batch2).
  RV="$(grep -oE 'androidx\.room:room-(runtime|ktx|compiler):[0-9.]+' app/build.gradle.kts | sed -E 's/.*://' | sort -u)"
  if [ "$(printf '%s\n' "$RV" | grep -c .)" -ne 1 ]; then
    bad="${bad}versi Room tidak seragam (${RV//$'\n'/,}); "
  elif [ "$(printf '%s\n%s\n' "$RV" "2.7.0" | sort -V | head -1)" != "2.7.0" ]; then
    bad="${bad}Room < 2.7.0; "
  fi
  # 6. Transisi NavHost: TANPA animasi alpha (fade/crossfade) dan setiap destinasi root wajib lewat screen()
  #    (latar opak) agar slide tidak menampakkan layar di bawahnya (komentar diabaikan).
  NG=app/src/main/java/com/jotter/notes/ui/navigation/NavGraph.kt
  if grep -vE '^\s*//' "$NG" | grep -qE 'fadeIn\(|fadeOut\(|Crossfade\('; then
    bad="${bad}NavGraph memakai animasi alpha (lihat PROJECT_STATE invarian 3); "
  fi
  if [ "$(grep -vE '^\s*//' "$NG" | grep -c 'composable(')" -gt 1 ]; then
    bad="${bad}NavGraph: destinasi root harus lewat screen() (latar opak), bukan composable() langsung; "
  fi
  # 7. Ratchet: AlertDialog/ModalBottomSheet tanpa containerColor opaque tidak boleh bertambah (baseline ${BASELINE}).
  total="$(grep -rhE '(AlertDialog|ModalBottomSheet)\(' app/src --include=*.kt | grep -vE '^\s*//' | wc -l)"
  covered="$(grep -rh 'containerColor = OpaqueSurfaceContainer' app/src --include=*.kt | grep -vE '^\s*//' | wc -l)"
  uncovered=$((total - covered))
  note "dialog/sheet: total=${total} opaque=${covered} tanpa-opaque=${uncovered} (baseline ${BASELINE})"
  [ "$uncovered" -gt "$BASELINE" ] && { bad="${bad}dialog/sheet tanpa containerColor opaque bertambah (${uncovered} > ${BASELINE}); "; }

  if [ -n "$bad" ]; then
    ci_write_status analysis guard FAIL "$START" "$bad"
  else
    ci_write_status analysis guard PASS "$START" "8 pemeriksaan invarian lolos; dialog/sheet tanpa opaque=${uncovered}"
  fi
}

case "$CHECK" in
  lint)  run_lint ;;
  guard) run_guard ;;
  *) ci_write_status analysis "${CHECK:-unknown}" NOT_VERIFIED "$START" "pemeriksaan tidak dikenal" ;;
esac
exit 0
