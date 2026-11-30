#!/bin/sh
cd "$(dirname "$0")"
command -v javac >/dev/null 2>&1 || { echo "Java is not installed. Install Temurin 21 JDK from https://adoptium.net"; exit 1; }
case "$(uname -s)-$(uname -m)" in
  Darwin-arm64) CL=mac-aarch64 ;;
  Darwin-*) CL=mac ;;
  Linux-aarch64) CL=linux-aarch64 ;;
  *) CL=linux ;;
esac
V=21.0.5
mkdir -p lib
for m in base graphics controls; do
  f="lib/javafx-$m-$V-$CL.jar"
  [ -s "$f" ] || { echo "Downloading $f ..."; curl -L -f -o "$f" "https://repo.maven.apache.org/maven2/org/openjfx/javafx-$m/$V/javafx-$m-$V-$CL.jar" || { rm -f "$f"; echo "Download failed. Check the internet and try again."; exit 1; }; }
done
echo "Compiling..."
rm -rf out-gui
javac -encoding UTF-8 --module-path lib --add-modules javafx.controls -d out-gui src/main/java/war/sim/*.java src/main/java/war/world/*.java src/main/java/war/units/*.java src/main/java/war/spells/*.java src/main/java/war/army/*.java src/main/java/war/policies/*.java src/main/java/war/events/*.java src/main/java/war/report/*.java src/main/java/war/gui/*.java || exit 1
java --module-path lib --add-modules javafx.controls -cp "out-gui:src/main/resources" war.gui.WarApp
