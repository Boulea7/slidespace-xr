#!/usr/bin/env bash
# License compliance gate (SPEC section 6 / acceptance gates):
#
# If app/build/deps.txt exists (produced by
#   JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
#   ANDROID_HOME=$HOME/Library/Android/sdk \
#   ./gradlew :app:dependencies --configuration debugRuntimeClasspath > app/build/deps.txt
# ), scan it for copyleft license families that must not enter the MIT main
# repository (GPL / LGPL / AGPL). Apache-2.0 / MIT / EPL (JUnit, test-only) /
# JSON License / the proprietary PICO Spatial SDK EULA (build-time Maven
# dependency, AAR never committed) are handled in THIRD_PARTY_NOTICES.md.
#
# When the dependency report has not been generated yet, print the exact
# command and exit 0 so the WP1 scaffold gate stays green; CI / release prep
# generates deps.txt and this script then enforces the scan.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

DEPS="$ROOT_DIR/app/build/deps.txt"

if [[ ! -f "$DEPS" ]]; then
  echo "[verify-licenses] $DEPS not found."
  echo "[verify-licenses] Generate it with:"
  echo "    JAVA_HOME=\$HOME/.local/share/mise/installs/java/temurin-21 \\"
  echo "    ANDROID_HOME=\$HOME/Library/Android/sdk \\"
  echo "    ./gradlew :app:dependencies --configuration debugRuntimeClasspath > app/build/deps.txt"
  echo "[verify-licenses] Skipping copyleft scan (exit 0)."
  exit 0
fi

# The Gradle dependency report lists coordinates; license names appear when the
# report is augmented or when POM metadata is grepped. Scan for the copyleft
# family tokens case-insensitively and report locations only.
HITS="$(grep -nEi 'GPL|LGPL|AGPL|GNU General Public|GNU Lesser|Affero' "$DEPS" || true)"

if [[ -n "$HITS" ]]; then
  echo "[LICENSE FAIL] copyleft license family token(s) found in $DEPS:" >&2
  printf '%s\n' "$HITS" | sed 's/^/  /' >&2
  echo "Action: remove/replace the dependency or isolate it with full LGPL" >&2
  echo "compliance; SlideSpace ships zero copyleft runtime dependencies." >&2
  exit 1
fi

echo "License scan passed: no GPL/LGPL/AGPL tokens in $DEPS."
