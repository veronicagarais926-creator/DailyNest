#!/bin/sh
# Compile DailyNest (requires JDK 17+).
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROJECT_DIR=$(dirname "$SCRIPT_DIR")
cd "$PROJECT_DIR"
JAVA_VERSION=$(javac -version 2>&1 | sed 's/.* //')
JAVA_MAJOR=${JAVA_VERSION%%.*}
if [ "$JAVA_MAJOR" -lt 17 ]; then
  echo "JDK 17 or newer is required. Found Java $JAVA_VERSION." >&2
  exit 1
fi
mkdir -p out
javac -encoding UTF-8 -d out src/dailynest/*.java
echo "Build OK"
