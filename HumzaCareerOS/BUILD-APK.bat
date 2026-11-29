@echo off
setlocal
cd /d "%~dp0"
echo Building HUMZA CAREER OS debug APK...
call gradlew.bat --no-daemon :app:assembleDebug
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Copy the complete Gradle error output before troubleshooting.
  pause
  exit /b 1
)
echo.
echo BUILD SUCCESS.
echo APK: app\build\outputs\apk\debug\app-debug.apk
pause
