#!/bin/sh
# Run DailyNest. Requires MySQL Connector/J in lib/ and MySQL running.
set -eu
cd "$(dirname "$0")"
[ -d out ] || ./build.sh
java -cp "out:lib/*" dailynest.Main
