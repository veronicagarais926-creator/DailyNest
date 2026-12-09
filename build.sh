#!/bin/sh
# Compile DailyNest (requires JDK 17+). Java source files are in this directory.
set -eu
cd "$(dirname "$0")"
mkdir -p out lib
javac -encoding UTF-8 -d out ./*.java
echo "Build OK"
