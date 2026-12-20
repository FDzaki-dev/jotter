#!/usr/bin/env bash
# Sisakan SATU artifact di run ini: laporan final ($FINAL_ARTIFACT). Semua artifact lain milik run ini
# (lf-part-* dan sisa lain) dihapus via API, dipanggil SETELAH upload laporan final berhasil.
# Verifikasi ulang + retry agar jumlah akhir = 1 (list API bisa terlambat konsisten).
set +e
[ -n "${GITHUB_REPOSITORY:-}" ] && [ -n "${GITHUB_RUN_ID:-}" ] || { echo "[cleanup] konteks run tidak ada, dilewati"; exit 0; }
FINAL="${FINAL_ARTIFACT:-}"
[ -n "$FINAL" ] || { echo "[cleanup] FINAL_ARTIFACT kosong, dilewati (aman: tidak menghapus apa pun)"; exit 0; }
API="repos/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}/artifacts?per_page=100"
for ATTEMPT in 1 2 3; do
  IDS="$(gh api "$API" --jq ".artifacts[] | select(.name != \"${FINAL}\") | .id" 2>/dev/null)"
  for ID in $IDS; do
    if gh api -X DELETE "repos/${GITHUB_REPOSITORY}/actions/artifacts/${ID}" > /dev/null 2>&1; then
      echo "[cleanup] dihapus artifact ${ID}"
    else
      echo "[cleanup] gagal hapus artifact ${ID} (percobaan ${ATTEMPT})"
    fi
  done
  NAMES="$(gh api "$API" --jq '.artifacts[].name' 2>/dev/null)"
  COUNT="$(printf '%s\n' "$NAMES" | grep -c .)"
  if [ "$COUNT" -eq 1 ] && [ "$NAMES" = "$FINAL" ]; then
    echo "[cleanup] OK: tersisa 1 artifact (${FINAL})"; exit 0
  fi
  sleep 4
done
echo "[cleanup] PERINGATAN: sisa artifact run ini = ${COUNT:-?} (target 1): $(printf '%s' "$NAMES" | tr '\n' ' ')"
exit 0
