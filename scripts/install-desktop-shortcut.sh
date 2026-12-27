#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIST="$ROOT/composeApp/build/compose/binaries/main/app/Coffee"
INSTALL_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/coffee-app"
ICON_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/icons/hicolor/256x256/apps"
APPS_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/applications"
DESKTOP_FILE="$APPS_DIR/com.coffee.app.desktop"
SKIP_BUILD=false

for arg in "$@"; do
  case "$arg" in
    --skip-build) SKIP_BUILD=true ;;
    -h|--help)
      echo "Usage: $(basename "$0") [--skip-build]"
      echo "  Rebuilds the desktop app, installs to ~/.local/share/coffee-app/, and refreshes the launcher entry."
      echo "  --skip-build  Copy an existing build without running Gradle (only if you know it is up to date)."
      echo ""
      echo "Build uses --no-daemon so no Gradle/Kotlin JVM is left running after install."
      exit 0
      ;;
  esac
done

if [[ "$SKIP_BUILD" == true ]]; then
  if [[ ! -x "$DIST/bin/Coffee" ]]; then
    echo "No build found at $DIST/bin/Coffee — run without --skip-build first." >&2
    exit 1
  fi
  echo "Skipping build (--skip-build)."
else
  echo "Building desktop distributable (Gradle exits when done; no background daemon)..."
  (cd "$ROOT" && ./gradlew --no-daemon \
    -Pkotlin.compiler.execution.strategy=in-process \
    :composeApp:createDistributable --console=plain)
fi

mkdir -p "$INSTALL_DIR" "$ICON_DIR" "$APPS_DIR"
rm -rf "$INSTALL_DIR/Coffee"
cp -a "$DIST" "$INSTALL_DIR/"
chmod +x "$INSTALL_DIR/Coffee/bin/Coffee"
cp "$ROOT/coffee-app-icon.png" "$ICON_DIR/com.coffee.app.png"

cat > "$DESKTOP_FILE" <<EOF
[Desktop Entry]
Version=1.0
Type=Application
Name=Coffee
GenericName=Personal life manager
Comment=Journal, tasks, reading, and daily quotes in a warm native desktop app
Exec=$INSTALL_DIR/Coffee/bin/Coffee
Icon=com.coffee.app
Terminal=false
Categories=Office;Utility;
Keywords=coffee;journal;diary;tasks;todo;reading;quotes;
StartupWMClass=Coffee
EOF

chmod +x "$DESKTOP_FILE"
if command -v update-desktop-database >/dev/null 2>&1; then
  update-desktop-database "$APPS_DIR"
fi
if command -v gtk-update-icon-cache >/dev/null 2>&1; then
  gtk-update-icon-cache -f -t "${XDG_DATA_HOME:-$HOME/.local/share}/icons/hicolor" 2>/dev/null || true
fi

if [[ "$SKIP_BUILD" != true ]]; then
  (cd "$ROOT" && ./gradlew --stop >/dev/null 2>&1 || true)
fi

echo "Installed Coffee desktop shortcut:"
echo "  App:    $INSTALL_DIR/Coffee/bin/Coffee"
echo "  Entry:  $DESKTOP_FILE"
