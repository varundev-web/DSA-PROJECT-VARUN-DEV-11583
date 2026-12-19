#!/usr/bin/env bash
# Build + run.  Usage: ./run.sh [--demo]   |   ./run.sh test
set -e
mkdir -p out
javac -d out $(find src -name '*.java')
if [ "$1" = "test" ]; then java -cp out musicplayer.TestRunner; else java -cp out musicplayer.Main "$@"; fi
