#!/usr/bin/env bash
# Installs FireTV Vizio Controls over ADB. Doesn't open it (or wake the TV) unless --launch is given.
#   ADB_SERIAL=<fire-tv-ip>:5555 ./install.sh [--build] [--launch]
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"

PKG=io.github.vladislavekimtcov.vizioir
BUILD=0
LAUNCH=0
for arg in "$@"; do
  case "$arg" in
    --build) BUILD=1 ;;
    --launch) LAUNCH=1 ;;
    *) echo "usage: $0 [--build] [--launch]" >&2; exit 1 ;;
  esac
done

adb_() { adb ${ADB_SERIAL:+-s "$ADB_SERIAL"} "$@"; }

if [[ $BUILD -eq 1 ]]; then
  ./build.sh
fi
[[ -f build/vizio-ir.apk ]] || { echo "no build/vizio-ir.apk: run ./build.sh (or ./install.sh --build)" >&2; exit 1; }

adb_ install --no-incremental -r build/vizio-ir.apk
if [[ $LAUNCH -eq 1 ]]; then
  adb_ shell am start -n "$PKG/.Main" >/dev/null
  echo "installed and opened $PKG"
else
  echo "installed $PKG (not launched; TV sleep state preserved)"
fi
