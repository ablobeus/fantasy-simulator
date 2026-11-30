@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo.
  echo Java is not installed. Install "Temurin 21 JDK" from https://adoptium.net and run this file again.
  pause
  exit /b
)
echo Compiling...
if exist out rmdir /s /q out
javac -encoding UTF-8 -d out src\main\java\war\sim\*.java src\main\java\war\world\*.java src\main\java\war\units\*.java src\main\java\war\spells\*.java src\main\java\war\army\*.java src\main\java\war\policies\*.java src\main\java\war\events\*.java src\main\java\war\report\*.java
if errorlevel 1 (
  echo Compile failed. Send the error above to Claude.
  pause
  exit /b
)
cls
java -cp out war.sim.Main
echo.
echo Finished. Your results are in the "output" folder.
pause
