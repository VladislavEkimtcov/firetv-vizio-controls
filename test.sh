#!/usr/bin/env bash
# Host tests: NEC encoding, KeyMapService payloads, the catalog, and every code against tests/irdb.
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

"$JAVA_HOME/bin/javac" --release 8 -Xlint:all -Xlint:-options -Werror -encoding UTF-8 \
  -d "$WORK" \
  src/io/github/vladislavekimtcov/vizioir/NecIr.java \
  src/io/github/vladislavekimtcov/vizioir/Catalog.java \
  tests/NecIrTest.java

"$JAVA_HOME/bin/java" -cp "$WORK" io.github.vladislavekimtcov.vizioir.NecIrTest tests/irdb
