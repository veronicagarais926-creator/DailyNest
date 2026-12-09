#!/bin/sh
# Run DailyNest. Requires mysql-connector-j-*.jar inside lib/ and MySQL running.
cd "$(dirname "$0")"
[ -d out ] || ./build.sh || exit 1
java -cp "out:lib/*" dailynest.Main
