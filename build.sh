#!/bin/sh
# Compile DailyNest (needs JDK 17+)
cd "$(dirname "$0")" && mkdir -p out lib && javac -encoding UTF-8 -d out src/dailynest/*.java && echo "Build OK"
