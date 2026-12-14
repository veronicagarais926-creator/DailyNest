#!/bin/sh
# Run DailyNest. Requires MySQL Connector/J in lib/ and MySQL running.
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROJECT_DIR=$(dirname "$SCRIPT_DIR")
cd "$PROJECT_DIR"
if [ ! -f out/dailynest/Main.class ]; then
  ./lib/build.sh
fi
java -cp "out:lib/*" dailynest.Main
