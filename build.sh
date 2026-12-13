#!/bin/sh
# Compiles every .java file in this folder into ./out (macOS / Linux). Needs a JDK 17+.
set -e
mkdir -p out
javac --release 17 -cp "lib/*" -d out *.java
echo "Build OK  ->  ./out"
