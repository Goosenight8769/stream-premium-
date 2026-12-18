#!/bin/sh
# Streamer Premium - build and install
cd "$(dirname "$0")" || exit 1
echo "Building Streamer Premium (first time takes a few minutes)..."
chmod +x gradlew
if ! ./gradlew build; then
  echo "Build failed. Make sure JDK 25 is installed (https://adoptium.net)."
  echo "If it still fails, send the error text to Claude."
  exit 1
fi
if [ "$(uname)" = "Darwin" ]; then
  MODS="$HOME/Library/Application Support/minecraft/mods"
else
  MODS="$HOME/.minecraft/mods"
fi
mkdir -p "$MODS"
cp build/libs/streamer-premium-1.0.0.jar "$MODS/"
echo "Done! Streamer Premium was put in: $MODS"
echo "Also make sure Fabric API and Mod Menu for 26.3 are in that folder."
