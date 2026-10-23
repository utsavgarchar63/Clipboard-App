param([switch]$Offline)
$ErrorActionPreference = 'Stop'
$lumaRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $lumaRoot
try {
    $lumaArgs = @('--no-daemon', 'assembleDebug', 'assembleDebugAndroidTest', 'testDebugUnitTest', 'lintDebug')
    if ($Offline) { $lumaArgs = @('--offline') + $lumaArgs }
    & .\gradlew.bat @lumaArgs
    if ($LASTEXITCODE -ne 0) { throw "Build failed with exit code $LASTEXITCODE" }
    New-Item -ItemType Directory -Path './artifacts' -Force | Out-Null
    Copy-Item -LiteralPath './app/build/outputs/apk/debug/app-debug.apk' -Destination './artifacts/LumaKeys-0.1.0-debug.apk'
} finally { Pop-Location }
