#!/usr/bin/env bash
# CasaPlay · Designed by 𝐂𝓪sΔηⓞשα
#
# Writes AndroidTV/secrets.properties (git-ignored) from Config/Secrets.xcconfig, so the Android TV app
# uses the same IPTV login and TMDB key as the Apple apps. Nothing is printed.
#
#   bash Scripts/android-secrets.sh

set -euo pipefail
cd "$(dirname "$0")/.."

SRC="Config/Secrets.xcconfig"
OUT="AndroidTV/secrets.properties"
[ -f "$SRC" ] || { echo "✗ $SRC not found. Put your keys file there first." >&2; exit 1; }
grep -qx 'AndroidTV/secrets.properties' .gitignore || { echo "✗ $OUT is not in .gitignore, so I'm stopping." >&2; exit 1; }

value() { grep -E "^$1[[:space:]]*=" "$SRC" | head -1 | sed -E 's/^[^=]*=[[:space:]]*//' | tr -d '\r' | sed 's/\$()//g'; }

{
  echo "XTREAM_SERVER=$(value XTREAM_SERVER)"
  echo "XTREAM_USERNAME=$(value XTREAM_USERNAME)"
  echo "XTREAM_PASSWORD=$(value XTREAM_PASSWORD)"
  echo "TMDB_API_KEY=$(value TMDB_API_KEY)"
  echo "PERSONAL_ADDON_URL=$(value PERSONAL_ADDON_URL)"
} > "$OUT"
chmod 600 "$OUT"
echo "✓ Wrote $OUT"
