#!/bin/sh
cd "$(dirname "$0")"
command -v javac >/dev/null 2>&1 || { echo "Java is not installed. Install Temurin 21 JDK from https://adoptium.net"; exit 1; }
echo "Compiling..."
rm -rf out
javac -encoding UTF-8 -d out src/main/java/war/sim/*.java src/main/java/war/world/*.java src/main/java/war/units/*.java src/main/java/war/spells/*.java src/main/java/war/army/*.java src/main/java/war/policies/*.java src/main/java/war/events/*.java src/main/java/war/report/*.java || exit 1
java -cp out war.sim.Main
echo "Finished. Your results are in the output folder."
