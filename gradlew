#!/usr/bin/env sh
# Lightweight wrapper bootstrap. The official Gradle wrapper JAR is intentionally
# not committed in this starter archive. This script downloads the pinned Gradle
# distribution once, then executes it. Requires curl and unzip.
set -eu
VERSION="9.6.0"
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/rubiks-wrapper"
DIST="$BASE/gradle-$VERSION"
if [ ! -x "$DIST/bin/gradle" ]; then
  mkdir -p "$BASE"
  TMP="$BASE/gradle-$VERSION.zip"
  echo "Downloading Gradle $VERSION..."
  curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$TMP"
  unzip -q -o "$TMP" -d "$BASE"
  rm -f "$TMP"
fi
exec "$DIST/bin/gradle" "$@"
