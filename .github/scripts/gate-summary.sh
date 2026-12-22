#!/usr/bin/env bash
# Fan-in: baca semua bagian (ci-parts/*.status), tentukan status gerbang, tulis laporan + timeline,
# lalu gabungkan semuanya ke SATU file laporan-untuk-claude.txt (isi tunggal artifact final).
# Blocking = build-debug, build-release. Non-blocking = analysis-lint, guard, archunit, spotbugs, detekt, test.
# Bagian yang hilang -> NOT_VERIFIED (strict). Gerbang hanya PASS bila SEMUA blocking PASS.
set +e
PARTS_DIR="${PARTS_DIR:-ci-parts}"
BLOCKING="build-debug build-release"
NONBLOCKING="analysis-archunit analysis-spotbugs analysis-detekt analysis-lint analysis-test analysis-guard"
REPORT="$PARTS_DIR/gate-report.md"
mkdir -p "$PARTS_DIR"

field() { sed -n "s/^$2=//p" "$PARTS_DIR/$1.status" 2>/dev/null | head -1; }

row() { # part
  local p="$1" s d t
  if [ -f "$PARTS_DIR/$p.status" ]; then
    s="$(field "$p" STATUS)"; d="$(field "$p" DURATION_S)"; t="$(field "$p" DETAIL)"
  else
    s="NOT_VERIFIED"; d="-"; t="bagian tidak ditemukan (job dibatalkan/dilewati/gagal sebelum upload)"
  fi
  [ "$d" = "-" ] && d="-" || d="${d}s"
  printf '| %s | %s | %s | %s |\n' "$p" "${s:-NOT_VERIFIED}" "$d" "$t"
}
status_of() { [ -f "$PARTS_DIR/$1.status" ] && field "$1" STATUS || echo NOT_VERIFIED; }

GATE=PASS
for p in $BLOCKING; do
  s="$(status_of "$p")"
  case "$s" in
    PASS) ;;
    FAIL) GATE=FAIL ;;
    *) [ "$GATE" = "PASS" ] && GATE=NOT_VERIFIED ;;
  esac
done

# Nama artifact tunggal: PASS -> laporan biasa; selain PASS (FAIL / NOT_VERIFIED) -> LogFail.
RUN_N="${GITHUB_RUN_NUMBER:-0}"
if [ "$GATE" = "PASS" ]; then ART_NAME="Jotter_laporan-untuk-claude_run${RUN_N}"; else ART_NAME="LogFail_Jotter_debug_run${RUN_N}"; fi

# Ringkasan gaya "Laporan untuk Claude": satu baris per pemeriksaan, status LULUS / GAGAL / BELUM TERVERIFIKASI.
lbl() { case "$1" in PASS) printf '✅ LULUS' ;; FAIL) printf '❌ GAGAL' ;; *) printf '⚠️ BELUM TERVERIFIKASI' ;; esac; }
part_line() { # label part [detail]
  local s d
  s="$(status_of "$2")"; d="${3-$(field "$2" DETAIL)}"
  if [ -n "$d" ]; then printf -- '- %s: %s (%s)\n' "$1" "$(lbl "$s")" "$d"; else printf -- '- %s: %s\n' "$1" "$(lbl "$s")"; fi
}
LINT_D="$(field analysis-lint DETAIL | sed -E 's/error=([0-9]+) warning=([0-9]+)/\1 error, \2 warning/')"
GUARD_D="$(field analysis-guard DETAIL)"
[ "$(status_of analysis-guard)" = "PASS" ] && GUARD_D="8 pemeriksaan, 0 pelanggaran"
BD_D="$(field build-debug DETAIL)"; [ "$(status_of build-debug)" = "PASS" ] && BD_D="3 APK valid"
BR_D="$(field build-release DETAIL)"; [ "$(status_of build-release)" = "PASS" ] && BR_D="3 APK valid, R8 mapping ada"
KW_LOG="$PARTS_DIR/build-debug.log"
if [ -f "$KW_LOG" ]; then
  KW_N="$(grep -c '^w: ' "$KW_LOG")"
  KW_NOTE=""; grep -q '^\[\.\.\. dipotong' "$KW_LOG" && KW_NOTE=", log dipotong: hitungan minimal"
  if [ "${KW_N:-0}" -eq 0 ]; then KW_LINE="- Peringatan kompilator Kotlin: ✅ LULUS (0${KW_NOTE})"
  else KW_LINE="- Peringatan kompilator Kotlin: ❌ GAGAL (${KW_N}${KW_NOTE})"; fi
else
  KW_LINE="- Peringatan kompilator Kotlin: ⚠️ BELUM TERVERIFIKASI (log build debug tidak ada)"
fi
BULLETS="$(
  echo "## 🔎 Laporan untuk Claude"
  echo
  echo "- Gerbang: $(lbl "$GATE") (blocking: build debug + release)"
  echo "- Mode: penuh, selalu (build + lint + SpotBugs + tes + ArchUnit + detekt + guard)"
  part_line "Build debug" build-debug "$BD_D"
  part_line "Build release" build-release "$BR_D"
  part_line "ArchUnit" analysis-archunit
  part_line "SpotBugs" analysis-spotbugs
  part_line "detekt" analysis-detekt
  part_line "lintDebug" analysis-lint "$LINT_D"
  part_line "Tes unit" analysis-test
  echo "$KW_LINE"
  part_line "Guard invarian" analysis-guard "$GUARD_D"
  echo "- Artifact: \`${ART_NAME}\`"
)"

{
  printf '%s\n\n' "$BULLETS"
  echo "## Detail gerbang: ${GATE}"
  echo
  echo "Run #${GITHUB_RUN_NUMBER:-?} | commit \`${GITHUB_SHA:-?}\` | event \`${GITHUB_EVENT_NAME:-?}\`"
  echo
  echo "## Blocking (kompilasi dan validasi hasil)"
  echo "| Bagian | Status | Durasi | Detail |"
  echo "|---|---|---|---|"
  for p in $BLOCKING; do row "$p"; done
  echo
  echo "## Non-blocking (analisis)"
  echo "| Bagian | Status | Durasi | Detail |"
  echo "|---|---|---|---|"
  for p in $NONBLOCKING; do row "$p"; done
  echo
  echo "## Timeline job"
  if [ -n "${GITHUB_REPOSITORY:-}" ] && [ -n "${GITHUB_RUN_ID:-}" ] && command -v gh > /dev/null 2>&1; then
    TL="$(gh api "repos/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}/jobs?per_page=100" \
      --jq '.jobs[] | select(.completed_at != null) | [.started_at, .name, (.conclusion // "-"), ((.completed_at|fromdateiso8601) - (.started_at|fromdateiso8601))] | @tsv' 2>/dev/null | sort)"
    if [ -n "$TL" ]; then
      echo "| Mulai (UTC) | Job | Hasil | Durasi |"
      echo "|---|---|---|---|"
      printf '%s\n' "$TL" | awk -F'\t' '{printf "| %s | %s | %s | %ss |\n", $1, $2, $3, $4}'
    else
      echo "_Timeline tidak tersedia (gh api gagal atau belum ada job selesai)._"
    fi
  else
    echo "_Timeline tidak tersedia (gh/konteks run tidak ada)._"
  fi
  echo
  echo "STATUS=${GATE}"
} > "$REPORT"

echo "STATUS=${GATE}" > "$PARTS_DIR/gate.status"
# Halaman Summary dibuat ringkas: judul + hitungan, pemeriksaan bermasalah saja yang terbuka, sisanya bisa diciutkan.
# (laporan-untuk-claude.txt tetap lengkap.)
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  CHECKS="$(printf '%s\n' "$BULLETS" | grep '^- ' | grep -vE '^- (Gerbang|Mode|Artifact):')"
  TOTAL="$(printf '%s\n' "$CHECKS" | grep -c '^- ')"
  OKN="$(printf '%s\n' "$CHECKS" | grep -c '✅')"
  BAD="$(printf '%s\n' "$CHECKS" | grep -v '✅')"
  REPO_URL="${GITHUB_SERVER_URL:-https://github.com}/${GITHUB_REPOSITORY:-}"
  OPEN=""; [ -n "$BAD" ] && OPEN=" open"
  {
    echo "## Jotter CI: $(lbl "$GATE") · ${OKN}/${TOTAL} pemeriksaan lulus"
    if [ -n "$BAD" ]; then echo; printf '%s\n' "$BAD"; fi
    echo
    echo "[Rilis](${REPO_URL}/releases/latest) · [Riwayat run](${REPO_URL}/actions) · [Changelog](${REPO_URL}/blob/main/CHANGELOG.md) · [Lapor bug](${REPO_URL}/issues/new?template=bug_report.md)"
    echo
    echo "Artifact: \`${ART_NAME}\`"
    echo
    echo "<details${OPEN}><summary><b>Daftar pemeriksaan (${TOTAL})</b></summary>"
    echo
    printf '%s\n' "$CHECKS"
    echo
    echo "</details>"
    echo
    echo "<details><summary><b>Detail: durasi dan timeline</b></summary>"
    echo
    sed -n '/^## Detail gerbang/,$p' "$REPORT" | sed 's/^## /#### /'
    echo
    echo "</details>"
  } >> "$GITHUB_STEP_SUMMARY"
fi
[ -n "${GITHUB_OUTPUT:-}" ] && { echo "gate_status=${GATE}"; echo "artifact_name=${ART_NAME}"; } >> "$GITHUB_OUTPUT"
# Laporan tunggal untuk Claude: SATU file teks = satu-satunya isi artifact final.
# Per file dipotong ke ekor PER_FILE_CAP byte; total dipotong ke MAX_REPORT_BYTES.
OUT="${REPORT_OUT:-laporan-untuk-claude.txt}"
MAX_REPORT_BYTES="${MAX_REPORT_BYTES:-600000}"
PER_FILE_CAP="${PER_FILE_CAP:-100000}"
TMP_OUT="$(mktemp)"
{
  echo "=== LAPORAN-UNTUK-CLAUDE ==="
  echo "PROJECT_MARKERS: BRANDING=Jotter | PACKAGE=com.jotter.notes | RUN=${GITHUB_RUN_NUMBER:-?} | SHA=${GITHUB_SHA:-?} | EVENT=${GITHUB_EVENT_NAME:-?} | REF=${GITHUB_REF_NAME:-?}"
  echo "ENV: $(uname -sr) | $(java -version 2>&1 | head -1) | gradle ${GRADLE_VERSION:-?}"
  echo "STATUS=${GATE}"
  echo
  cat "$REPORT"
  for f in "$PARTS_DIR"/*; do
    [ -f "$f" ] || continue
    b="$(basename "$f")"
    case "$b" in gate-report.md|gate.status) continue ;; esac
    sz="$(wc -c < "$f")"
    echo
    echo "===== FILE: ${b} (${sz} byte) ====="
    case "$b" in
      *.mapping.txt) echo "[mapping R8: hanya 40 baris pertama]"; head -n 40 "$f" ;;
      *)
        if [ "$sz" -gt "$PER_FILE_CAP" ]; then
          echo "[dipotong: ${sz} -> ${PER_FILE_CAP} byte (ekor)]"; tail -c "$PER_FILE_CAP" "$f"
        else
          cat "$f"
        fi ;;
    esac
  done
} > "$TMP_OUT" 2>/dev/null
if [ "$(wc -c < "$TMP_OUT")" -gt "$MAX_REPORT_BYTES" ]; then
  { head -c "$MAX_REPORT_BYTES" "$TMP_OUT"; printf '\n[... laporan dipotong ke %s byte ...]\n' "$MAX_REPORT_BYTES"; } > "$OUT"
else
  mv "$TMP_OUT" "$OUT"
fi
rm -f "$TMP_OUT"
echo "[summary] ${OUT}: $(wc -c < "$OUT") byte"

cat "$REPORT"
exit 0
