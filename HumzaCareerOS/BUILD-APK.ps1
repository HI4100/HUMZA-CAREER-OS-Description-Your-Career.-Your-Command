$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Write-Host 'Building HUMZA CAREER OS debug APK...'
& .\gradlew.bat --no-daemon :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
Write-Host "Build complete: $apk"
