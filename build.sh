#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"

if ! command -v gradle >/dev/null 2>&1; then
  echo "ERROR: Gradle is not installed. Install Gradle 8.7+ or add a Gradle wrapper." >&2
  exit 2
fi
if [[ -z "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]]; then
  echo "ERROR: Set ANDROID_HOME or ANDROID_SDK_ROOT to an installed Android SDK." >&2
  exit 2
fi

cd "$ROOT"
gradle --no-daemon :app:assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
if [[ ! -f "$APK" ]]; then
  echo "ERROR: Gradle completed without producing $APK" >&2
  exit 3
fi
cp "$APK" "$ROOT/Uninstaller.apk"

BT_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT}}/build-tools"
ZIPALIGN="$(find "$BT_DIR" -mindepth 2 -maxdepth 2 -name zipalign -type f | sort -V | tail -1 || true)"
APKSIGNER="$(find "$BT_DIR" -mindepth 2 -maxdepth 2 -name apksigner -type f | sort -V | tail -1 || true)"
# Android Gradle Plugin already zipaligns before signing. Verify rather than
# modifying the signed APK afterwards (which would invalidate its signature).
if [[ -n "$ZIPALIGN" ]]; then
  "$ZIPALIGN" -c -v 4 "$ROOT/Uninstaller.apk"
fi
if [[ -n "$APKSIGNER" ]]; then
  "$APKSIGNER" verify --verbose "$ROOT/Uninstaller.apk"
fi
ls -lh "$ROOT/Uninstaller.apk"
