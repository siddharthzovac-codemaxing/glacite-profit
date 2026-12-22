#!/usr/bin/env bash
set -euo pipefail

echo "=== Building Glacite Profit (Fabric 1.21.4) ==="

if ! command -v java >/dev/null 2>&1; then
  echo "[ERROR] Java 21 is not installed. Install Temurin JDK 21 from https://adoptium.net/"
  exit 1
fi

if [ -x "./gradlew" ]; then
  ./gradlew build
elif command -v gradle >/dev/null 2>&1; then
  gradle build
else
  echo "[ERROR] Gradle is not installed."
  echo "Install Gradle 8.11+ OR push this folder to a free GitHub repo and download the compiled .jar from the Actions tab."
  exit 1
fi

echo ""
echo "[SUCCESS] Drop build/libs/glaciteprofit-2.0.0.jar (NOT -sources.jar or .zip) into your Modrinth Fabric 1.21.4 mods/ folder!"
ls -lh build/libs/
