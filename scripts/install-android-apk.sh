#!/usr/bin/env bash
# Build Coffee release APK and install on a connected device via adb.
#
# Usage:
#   ./scripts/install-android-apk.sh
#   ./scripts/install-android-apk.sh --debug
#   ./scripts/install-android-apk.sh --skip-build
#   ADB_SERIAL=emulator-5554 ./scripts/install-android-apk.sh
#
# Release builds are signed when keystore.properties exists at the repo root.
# Use --debug for a quick unsigned debug APK if release install fails.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD_TYPE="release"
SKIP_BUILD=false
ADB=(adb)

usage() {
	cat <<'EOF'
Usage: install-android-apk.sh [OPTIONS]

Build the Android APK and install it with adb.

Options:
  --debug       Build and install debug APK (assembleDebug)
  --skip-build  Install the last built APK without running Gradle
  -h, --help    Show this help

Environment:
  ADB_SERIAL    Target a specific device (passed to adb -s)

Examples:
  ./scripts/install-android-apk.sh
  ./scripts/install-android-apk.sh --debug
  ADB_SERIAL=RFCX123 ./scripts/install-android-apk.sh
EOF
}

for arg in "$@"; do
	case "$arg" in
		--debug) BUILD_TYPE="debug" ;;
		--skip-build) SKIP_BUILD=true ;;
		-h | --help)
			usage
			exit 0
			;;
		*)
			echo "Unknown option: $arg" >&2
			usage >&2
			exit 1
			;;
	esac
done

if [[ -n "${ADB_SERIAL:-}" ]]; then
	ADB=(adb -s "$ADB_SERIAL")
fi

APK_DIR="$ROOT/composeApp/build/outputs/apk/$BUILD_TYPE"
GRADLE_TASK=":composeApp:assembleRelease"
if [[ "$BUILD_TYPE" == "debug" ]]; then
	GRADLE_TASK=":composeApp:assembleDebug"
fi

find_apk() {
	local apk
	apk="$(find "$APK_DIR" -maxdepth 1 -name '*.apk' -type f 2>/dev/null | sort | head -1)"
	if [[ -z "$apk" ]]; then
		echo "No APK found under $APK_DIR" >&2
		exit 1
	fi
	printf '%s' "$apk"
}

if [[ "$SKIP_BUILD" == true ]]; then
	if [[ ! -d "$APK_DIR" ]]; then
		echo "No build output at $APK_DIR — run without --skip-build first." >&2
		exit 1
	fi
	echo "Skipping build (--skip-build)."
else
	if [[ "$BUILD_TYPE" == "release" && ! -f "$ROOT/keystore.properties" ]]; then
		echo "Note: keystore.properties not found — release APK will be unsigned."
		echo "      Use --debug or add keystore.properties if install fails."
	fi
	echo "Building $BUILD_TYPE APK..."
	(
		cd "$ROOT"
		./gradlew --no-daemon \
			-Pkotlin.compiler.execution.strategy=in-process \
			"$GRADLE_TASK" --console=plain
	)
fi

APK="$(find_apk)"
echo "APK: $APK"

if ! "${ADB[@]}" get-state >/dev/null 2>&1; then
	echo "No adb device ready. Connect a phone or start an emulator." >&2
	"${ADB[@]}" devices >&2 || true
	exit 1
fi

echo "Installing on device..."
"${ADB[@]}" install -r -d "$APK"
echo "Done. Launch: ${ADB[*]} shell am start -n com.coffee.app/.MainActivity"
