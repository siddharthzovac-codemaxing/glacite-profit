@echo off
setlocal
echo === Building Glacite Profit (Fabric 1.21.4) ===

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java 21 is not installed.
  echo Install Temurin JDK 21 from https://adoptium.net/ and re-run this script.
  pause
  exit /b 1
)

if exist "gradlew.bat" (
  call gradlew.bat build
) else (
  where gradle >nul 2>nul
  if errorlevel 1 (
    echo [ERROR] Gradle is not installed.
    echo Either install Gradle 8.11+ OR push this folder to a free GitHub repo and download the compiled .jar from the Actions tab.
    pause
    exit /b 1
  )
  call gradle build
)

if errorlevel 1 (
  echo [ERROR] Build failed. Review the log above.
  pause
  exit /b 1
)

echo.
echo [SUCCESS] Your Modrinth-ready .jar is inside build\libs\
echo Drop "glaciteprofit-2.0.0.jar" (NOT the -sources.jar or .zip) into your Modrinth Fabric 1.21.4 mods folder!
explorer build\libs
pause
