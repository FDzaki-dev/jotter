#!/usr/bin/env bash
# Hapus artifact sementara lf-part-* milik run ini via API (dipanggil SETELAH upload laporan final berhasil).
set +e
[ -n "${GITHUB_REPOSITORY:-}" ] && [ -n "${GITHUB_RUN_ID:-}" ] || { echo "[cleanup] konteks run tidak ada, dilewati"; exit 0; }
IDS="$(gh api "repos/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}/artifacts?per_page=100" \
  --jq '.artifacts[] | select(.name | startswith("lf-part-")) | .id' 2>/dev/null)"
for ID in $IDS; do
  if gh api -X DELETE "repos/${GITHUB_REPOSITORY}/actions/artifacts/${ID}" > /dev/null 2>&1; then
    echo "[cleanup] dihapus artifact ${ID}"
  else
    echo "[cleanup] gagal hapus artifact ${ID} (retention 1 hari akan membersihkannya)"
  fi
done
exit 0
