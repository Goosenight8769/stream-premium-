@echo off
title Streamer Premium - build and install
cd /d "%~dp0"
echo Building Streamer Premium (first time takes a few minutes)...
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo Build failed. Make sure JDK 25 is installed: https://adoptium.net
  echo If it still fails, copy the red error text above and send it to Claude.
  pause
  exit /b 1
)
set MODS=%APPDATA%\.minecraft\mods
if not exist "%MODS%" mkdir "%MODS%"
copy /y "build\libs\streamer-premium-1.0.0.jar" "%MODS%\" >nul
echo.
echo Done! Streamer Premium was put in: %MODS%
echo Also make sure Fabric API and Mod Menu for 26.3 are in that folder.
pause
