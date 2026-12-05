@echo off
setlocal
cd /d "%~dp0"
echo Building The Stalker for Minecraft Forge 1.20.1...
echo Requires Java JDK 17 and Gradle 8.1 or newer available on PATH.
gradle --version >nul 2>&1
if errorlevel 1 (
  echo ERROR: Gradle was not found. Install Gradle 8.x and add it to PATH, then run this file again.
  pause
  exit /b 1
)
gradle build
if errorlevel 1 (
  echo.
  echo Build failed. Check the error messages above.
  pause
  exit /b 1
)
echo.
echo SUCCESS. Your playable mod JAR is in:
echo %~dp0build\libs\stalkermod-1.20.1-1.0.0.jar
echo Copy that JAR into .minecraft\mods with Forge 1.20.1 installed.
pause
