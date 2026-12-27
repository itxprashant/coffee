#!/usr/bin/env bash
# Regenerate Android launcher mipmaps from coffee-app-icon.png at repo root.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/coffee-app-icon.png"
RES="$ROOT/composeApp/src/androidMain/res"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

CREAM="#F5EFDF"

if [[ ! -f "$SRC" ]]; then
  echo "Missing $SRC" >&2
  exit 1
fi

# 1) Replace checkerboard / gray margins with cream (they were baked into the PNG).
# 2) Center-crop to square.
# 3) Re-center artwork on canvas (cup illustration sits low/right in the disc).
magick "$SRC" \
  -fuzz 30% -fill "$CREAM" -draw "color 0,0 floodfill" \
  -fuzz 30% -fill "$CREAM" -draw "color 1535,0 floodfill" \
  -fuzz 30% -fill "$CREAM" -draw "color 0,1023 floodfill" \
  -fuzz 30% -fill "$CREAM" -draw "color 1535,1023 floodfill" \
  -gravity center -crop 1024x1024+0+0 +repage \
  "$TMP/cropped.png"

magick -size 1024x1024 "canvas:$CREAM" \
  "$TMP/cropped.png" -geometry -106+93 -composite \
  "$TMP/square.png"

declare -A FOREGROUND=(
  [mipmap-mdpi]=108
  [mipmap-hdpi]=162
  [mipmap-xhdpi]=216
  [mipmap-xxhdpi]=324
  [mipmap-xxxhdpi]=432
)

declare -A LAUNCHER=(
  [mipmap-mdpi]=48
  [mipmap-hdpi]=72
  [mipmap-xhdpi]=96
  [mipmap-xxhdpi]=144
  [mipmap-xxxhdpi]=192
)

for dir in "${!FOREGROUND[@]}"; do
  size="${FOREGROUND[$dir]}"
  mkdir -p "$RES/$dir"
  magick "$TMP/square.png" -filter Lanczos -resize "${size}x${size}" "$RES/$dir/ic_launcher_foreground.png"
done

for dir in "${!LAUNCHER[@]}"; do
  size="${LAUNCHER[$dir]}"
  mkdir -p "$RES/$dir"
  magick "$TMP/square.png" -filter Lanczos -resize "${size}x${size}" "$RES/$dir/ic_launcher.png"
  cp "$RES/$dir/ic_launcher.png" "$RES/$dir/ic_launcher_round.png"
done

echo "Generated Android launcher icons in $RES/mipmap-*"
