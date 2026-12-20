#!/usr/bin/env bash
# Helper bersama untuk gerbang CI (android-ci.yml). Di-source, bukan dieksekusi langsung.
# Kebijakan: tanpa `set -e`; script pemanggil selalu exit 0 dan melaporkan hasil lewat file status.
# Status per bagian: PASS | FAIL | NOT_VERIFIED (strict: hilang / tidak bisa dijalankan != PASS).

PARTS_DIR="${PARTS_DIR:-ci-parts}"
LOG_CAP_BYTES="${LOG_CAP_BYTES:-200000}"
mkdir -p "$PARTS_DIR"

ci_now() { date +%s; }

# Potong log ke ekor LOG_CAP_BYTES byte (byte cap) agar artifact tetap kecil.
ci_cap() {
  local f="$1" sz
  [ -f "$f" ] || return 0
  sz="$(wc -c < "$f")"
  if [ "$sz" -gt "$LOG_CAP_BYTES" ]; then
    { echo "[... dipotong: ${sz} -> ${LOG_CAP_BYTES} byte (ekor log) ...]"; tail -c "$LOG_CAP_BYTES" "$f"; } > "$f.cap" && mv "$f.cap" "$f"
  fi
  return 0
}

# ci_write_status KIND NAME STATUS START_EPOCH DETAIL
ci_write_status() {
  local kind="$1" name="$2" status="$3" start="$4" detail="$5" end
  end="$(ci_now)"
  detail="$(printf '%s' "$detail" | tr '\n\r' '  ' | cut -c1-500)"
  printf 'KIND=%s\nNAME=%s\nSTATUS=%s\nDURATION_S=%s\nDETAIL=%s\n' \
    "$kind" "$name" "$status" "$((end - start))" "$detail" > "$PARTS_DIR/${kind}-${name}.status"
  echo "[ci] ${kind}-${name}: ${status} (${detail})"
  return 0
}
