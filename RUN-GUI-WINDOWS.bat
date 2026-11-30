@echo off
cd /d "%~dp0"
title Grid War - GUI
where javac >nul 2>nul
if errorlevel 1 (
  echo Java is not installed. Install "Temurin 21 JDK" from https://adoptium.net and run this file again.
  pause
  exit /b
)
if not exist lib\javafx-controls-21.0.5-win.jar (
  echo Downloading JavaFX - first time only, about 10 MB...
  if not exist lib mkdir lib
  curl -L -f -o lib\javafx-base-21.0.5-win.jar https://repo.maven.apache.org/maven2/org/openjfx/javafx-base/21.0.5/javafx-base-21.0.5-win.jar
  curl -L -f -o lib\javafx-graphics-21.0.5-win.jar https://repo.maven.apache.org/maven2/org/openjfx/javafx-graphics/21.0.5/javafx-graphics-21.0.5-win.jar
  curl -L -f -o lib\javafx-controls-21.0.5-win.jar https://repo.maven.apache.org/maven2/org/openjfx/javafx-controls/21.0.5/javafx-controls-21.0.5-win.jar
)
if not exist lib\javafx-controls-21.0.5-win.jar goto nofx
if not exist lib\javafx-graphics-21.0.5-win.jar goto nofx
if not exist lib\javafx-base-21.0.5-win.jar goto nofx
echo Compiling...
if exist out-gui rmdir /s /q out-gui
javac -encoding UTF-8 --module-path lib --add-modules javafx.controls -d out-gui src\main\java\war\sim\*.java src\main\java\war\world\*.java src\main\java\war\units\*.java src\main\java\war\spells\*.java src\main\java\war\army\*.java src\main\java\war\policies\*.java src\main\java\war\events\*.java src\main\java\war\report\*.java src\main\java\war\gui\*.java
if errorlevel 1 (
  echo Compile failed. Send a screenshot of this window to Claude.
  pause
  exit /b
)
echo Starting the GUI window...
java --module-path lib --add-modules javafx.controls -cp "out-gui;src\main\resources" war.gui.WarApp
if errorlevel 1 (
  echo The GUI stopped with an error. Send a screenshot of this window to Claude.
  pause
)
exit /b
:nofx
echo Could not download JavaFX. Check your internet connection, delete the "lib" folder, and run this file again.
pause
