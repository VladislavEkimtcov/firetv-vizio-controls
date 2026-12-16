#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"

if [[ -z ${JAVA_HOME:-} || ! -x ${JAVA_HOME:-}/bin/javac ]]; then
  for j in /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home /usr/lib/jvm/java-17-openjdk \
           "$(/usr/libexec/java_home -v 17 2>/dev/null || true)"; do
    if [[ -n $j && -x $j/bin/javac ]]; then JAVA_HOME=$j; break; fi
  done
fi
[[ -x ${JAVA_HOME:-}/bin/javac ]] || { echo "error: no JDK 17 found" >&2; exit 1; }

WORK=$(mktemp -d "${TMPDIR:-/tmp}/vizio-ir-test.XXXXXX")
trap 'rm -rf "$WORK"' EXIT

"$JAVA_HOME/bin/javac" --release 8 -Xlint:all -Werror -encoding UTF-8 \
  -d "$WORK" \
  src/io/github/vladislavekimtcov/vizioir/NecIr.java \
  src/io/github/vladislavekimtcov/vizioir/VizioCodes.java \
  tests/NecIrTest.java

"$JAVA_HOME/bin/java" -cp "$WORK" io.github.vladislavekimtcov.vizioir.NecIrTest
