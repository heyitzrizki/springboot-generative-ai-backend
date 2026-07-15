#!/usr/bin/env sh
set -eu

BASE_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
MAVEN_HOME="$BASE_DIR/.mvn/wrapper/apache-maven-3.9.9"
PROPERTIES="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  URL="$(sed -n 's/^distributionUrl=//p' "$PROPERTIES")"
  ZIP="${TMPDIR:-/tmp}/apache-maven-3.9.9-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$URL" -o "$ZIP"
  else
    wget -q "$URL" -O "$ZIP"
  fi
  mkdir -p "$BASE_DIR/.mvn/wrapper"
  unzip -q -o "$ZIP" -d "$BASE_DIR/.mvn/wrapper"
  rm -f "$ZIP"
fi

exec "$MAVEN_HOME/bin/mvn" "$@"
