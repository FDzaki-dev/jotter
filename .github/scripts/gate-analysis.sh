#!/usr/bin/env bash
# Gerbang non-blocking: analisis statis. Hasil dilaporkan, tidak menggagalkan gerbang.
# Pakai: gate-analysis.sh <lint|guard|test|detekt|spotbugs>
#   lint     : Android Lint (:app:lintDebug), hitung error/warning dari XML.
#   guard    : pemeriksaan invarian repo (tanpa Gradle).
#   test     : :app:testDebugUnitTest; menulis DUA status: analysis-test (semua tes) + analysis-archunit (kelas ArchitectureTest).
#   detekt   : detekt-cli 1.23.8 (jar diunduh) + config/detekt (baseline: hanya temuan BARU yang gagal).
#   spotbugs : SpotBugs 4.10.5 (tgz diunduh) atas bytecode debug + config/spotbugs/exclude.xml.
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
  covered="$(grep -rhE 'containerColor = (OpaqueSurfaceContainer|LocalRelief\.current\.raised|relief\.raised)' app/src --include=*.kt | grep -vE '^\s*//' | wc -l)"
  uncovered=$((total - covered))
  note "dialog/sheet: total=${total} opaque=${covered} tanpa-opaque=${uncovered} (baseline ${BASELINE})"
  [ "$uncovered" -gt "$BASELINE" ] && { bad="${bad}dialog/sheet tanpa containerColor opaque bertambah (${uncovered} > ${BASELINE}); "; }

  if [ -n "$bad" ]; then
    ci_write_status analysis guard FAIL "$START" "$bad"
  else
    ci_write_status analysis guard PASS "$START" "8 pemeriksaan invarian lolos; dialog/sheet tanpa opaque=${uncovered}"
  fi
}

sum_attr() { # attr file... -> jumlah atribut <testsuite attr="N">
  local attr="$1"; shift
  grep -ho "<testsuite [^>]*" "$@" 2>/dev/null | grep -o " ${attr}=\"[0-9]*\"" | grep -o '[0-9]*' | awk '{s+=$1} END{print s+0}'
}

run_test() {
  local log="$PARTS_DIR/analysis-test.log" dir="app/build/test-results/testDebugUnitTest" rc t f e k at af ae
  gradle :app:testDebugUnitTest --no-daemon --warning-mode all --continue > "$log" 2>&1
  rc=$?
  ci_cap "$log"
  if ! ls "$dir"/TEST-*.xml > /dev/null 2>&1; then
    if grep -qE '^e: |Compilation error|compileDebugUnitTest.*FAILED' "$log"; then
      ci_write_status analysis test FAIL "$START" "tes gagal dikompilasi (gradle exit ${rc})"
    else
      ci_write_status analysis test NOT_VERIFIED "$START" "laporan tes tidak ada (gradle exit ${rc})"
    fi
    ci_write_status analysis archunit NOT_VERIFIED "$START" "laporan tes tidak ada"
    return 0
  fi
  mkdir -p "$PARTS_DIR/test-results" && cp "$dir"/TEST-*.xml "$PARTS_DIR/test-results/"
  t="$(sum_attr tests "$dir"/TEST-*.xml)"; f="$(sum_attr failures "$dir"/TEST-*.xml)"
  e="$(sum_attr errors "$dir"/TEST-*.xml)"; k="$(sum_attr skipped "$dir"/TEST-*.xml)"
  if [ "${t:-0}" -eq 0 ]; then
    ci_write_status analysis test NOT_VERIFIED "$START" "0 tes dieksekusi"
  elif [ "$((f + e))" -gt 0 ]; then
    ci_write_status analysis test FAIL "$START" "${t} tes, ${f} gagal, ${e} error, ${k} dilewati"
  else
    ci_write_status analysis test PASS "$START" "${t} tes, ${k} dilewati"
  fi
  local arch="$dir/TEST-com.jotter.notes.ArchitectureTest.xml"
  if [ -f "$arch" ]; then
    at="$(sum_attr tests "$arch")"; af="$(sum_attr failures "$arch")"; ae="$(sum_attr errors "$arch")"
    if [ "${at:-0}" -eq 0 ]; then ci_write_status analysis archunit NOT_VERIFIED "$START" "0 aturan dieksekusi"
    elif [ "$((af + ae))" -gt 0 ]; then ci_write_status analysis archunit FAIL "$START" "${at} aturan, $((af + ae)) pelanggaran"
    else ci_write_status analysis archunit PASS "$START" "${at} aturan, 0 pelanggaran"; fi
  else
    ci_write_status analysis archunit NOT_VERIFIED "$START" "laporan ArchitectureTest tidak ada"
  fi
}

run_detekt() {
  local log="$PARTS_DIR/analysis-detekt.log" jar="${RUNNER_TEMP:-/tmp}/detekt-cli-1.23.8-all.jar" rc n base
  if ! curl -fsSL --retry 3 -o "$jar" "https://github.com/detekt/detekt/releases/download/v1.23.8/detekt-cli-1.23.8-all.jar" > "$log" 2>&1; then
    ci_write_status analysis detekt NOT_VERIFIED "$START" "unduh detekt-cli gagal"; return 0
  fi
  java -jar "$jar" --input app/src/main/java --config config/detekt/detekt.yml --build-upon-default-config \
    --baseline config/detekt/baseline.xml --report "txt:$PARTS_DIR/analysis-detekt.txt" >> "$log" 2>&1
  rc=$?
  ci_cap "$log"
  base="$(grep -c '<ID>' config/detekt/baseline.xml 2>/dev/null)"
  n="$(grep -c . "$PARTS_DIR/analysis-detekt.txt" 2>/dev/null)"
  if [ "$rc" -eq 0 ]; then
    ci_write_status analysis detekt PASS "$START" "0 temuan baru; baseline ${base:-0} temuan lama"
  elif [ "$rc" -eq 2 ] || [ "$rc" -eq 3 ]; then
    ci_write_status analysis detekt FAIL "$START" "${n:-?} temuan baru (baseline ${base:-0})"
  else
    ci_write_status analysis detekt NOT_VERIFIED "$START" "detekt tidak bisa dijalankan (exit ${rc})"
  fi
}

run_spotbugs() {
  local log="$PARTS_DIR/analysis-spotbugs.log" tgz="${RUNNER_TEMP:-/tmp}/spotbugs.tgz" home="${RUNNER_TEMP:-/tmp}/spotbugs-4.10.5" xml="$PARTS_DIR/analysis-spotbugs.xml" n rc dirs=""
  gradle :app:compileDebugKotlin :app:compileDebugJavaWithJavac --no-daemon --warning-mode all > "$log" 2>&1
  rc=$?
  for d in app/build/tmp/kotlin-classes/debug app/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes; do
    [ -d "$d" ] && dirs="$dirs $d"
  done
  if [ -z "$dirs" ]; then
    ci_cap "$log"; ci_write_status analysis spotbugs NOT_VERIFIED "$START" "bytecode debug tidak ada (gradle exit ${rc})"; return 0
  fi
  if ! curl -fsSL --retry 3 -o "$tgz" "https://github.com/spotbugs/spotbugs/releases/download/4.10.5/spotbugs-4.10.5.tgz" >> "$log" 2>&1 \
     || ! tar -xzf "$tgz" -C "${RUNNER_TEMP:-/tmp}" >> "$log" 2>&1; then
    ci_cap "$log"; ci_write_status analysis spotbugs NOT_VERIFIED "$START" "unduh SpotBugs gagal"; return 0
  fi
  # Tahap 3: auxclasspath = android.jar (compileSdk) + classpath runtime debug (JAR/AAR) agar SpotBugs bisa
  # menelusuri hirarki kelas Android/library (sebelumnya ~495 kelas "missing" = analisis setengah buta).
  local sdk csdk aj aux="${RUNNER_TEMP:-/tmp}/aux-classpath.txt" auxcp=""
  sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  csdk="$(grep -oE 'compileSdk\s*=\s*[0-9]+' app/build.gradle.kts | grep -oE '[0-9]+' | head -1)"
  aj="$sdk/platforms/android-${csdk}/android.jar"
  [ -f "$aj" ] && auxcp="$aj"
  rm -f "$aux"
  AUX_CP_OUT="$aux" gradle -I .github/scripts/aux-classpath.init.gradle :app:printAuxClasspath --no-daemon -q >> "$log" 2>&1
  [ -s "$aux" ] && auxcp="${auxcp:+$auxcp:}$(cat "$aux")"
  echo "[spotbugs] auxclasspath: android.jar=$([ -f "$aj" ] && echo ada || echo tidak) deps=$([ -s "$aux" ] && tr ':' '\n' < "$aux" | grep -c . || echo 0)" >> "$log"
  local auxopt=()
  [ -n "$auxcp" ] && auxopt=(-auxclasspath "$auxcp")
  # shellcheck disable=SC2086
  "$home/bin/spotbugs" -textui -effort:default -xml:withMessages -exclude config/spotbugs/exclude.xml "${auxopt[@]}" -output "$xml" $dirs >> "$log" 2>&1
  rc=$?
  ci_cap "$log"
  if [ ! -s "$xml" ]; then
    ci_write_status analysis spotbugs NOT_VERIFIED "$START" "laporan SpotBugs tidak ada (exit ${rc})"; return 0
  fi
  n="$(grep -c '<BugInstance' "$xml")"
  local miss
  miss="$(grep -o 'missingClasses="[0-9]*"' "$xml" | head -1 | grep -o '[0-9]*')"
  # Daftar ringkas SEMUA temuan (tipe | kelas.metode | file:baris | pesan) — XML mentah terpotong di laporan.
  python3 - "$xml" > "$PARTS_DIR/analysis-spotbugs.txt" 2>/dev/null <<'PY'
import sys, xml.etree.ElementTree as ET
try:
    root = ET.parse(sys.argv[1]).getroot()
    rows = []
    for b in root.iter("BugInstance"):
        c, m, s, lm = b.find("Class"), b.find("Method"), b.find("SourceLine"), b.find("LongMessage")
        cls = (c.get("classname") if c is not None else "?").replace("com.jotter.notes.", "")
        meth = m.get("name") if m is not None else "-"
        src = "%s:%s" % (s.get("sourcefile", "?"), s.get("start", "?")) if s is not None else "?"
        rows.append((int(b.get("priority", "9")), b.get("type"), cls, meth, src, (lm.text or "") if lm is not None else ""))
    rows.sort()
    print("SPOTBUGS TEMUAN: %d (P1=tinggi, P2=sedang)" % len(rows))
    for p, t, cls, meth, src, msg in rows:
        print("P%d | %s | %s.%s | %s | %s" % (p, t, cls, meth, src, msg))
except Exception as e:
    print("gagal membaca XML SpotBugs: %s" % e)
PY
  if [ "${n:-0}" -eq 0 ]; then ci_write_status analysis spotbugs PASS "$START" "0 temuan; kelas tak ditemukan ${miss:-?}"
  else ci_write_status analysis spotbugs FAIL "$START" "${n} temuan; kelas tak ditemukan ${miss:-?}; lihat analysis-spotbugs.txt"; fi
}

case "$CHECK" in
  lint)  run_lint ;;
  guard) run_guard ;;
  test) run_test ;;
  detekt) run_detekt ;;
  spotbugs) run_spotbugs ;;
  *) ci_write_status analysis "${CHECK:-unknown}" NOT_VERIFIED "$START" "pemeriksaan tidak dikenal" ;;
esac
exit 0
