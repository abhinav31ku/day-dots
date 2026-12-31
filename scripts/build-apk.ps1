# Optional helper script to build and sign DayDots.apk on Windows
# without launching Android Studio or Gradle.
#
# Requirements:
#   - JDK 17 (set $env:JAVA_HOME or pass -JdkPath)
#   - Android SDK with platforms/android-36 and build-tools/36.0.0
#   - Signing keystore (pass -KeystorePath, -KeyAlias, -StorePass, -KeyPass)

param(
    [string]$JdkPath = "$env:LOCALAPPDATA\Android\jdk17",
    [string]$SdkPath = "$env:LOCALAPPDATA\Android\Sdk",
    [string]$BuildToolsVersion = "36.0.0",
    [int]$CompileSdk = 36,
    [int]$MinSdk = 26,
    [int]$VersionCode = 2,
    [string]$VersionName = "2.0.0",
    [string]$KeystorePath = "",
    [string]$KeyAlias = "",
    [string]$StorePass = "",
    [string]$KeyPass = ""
)

$ErrorActionPreference = "Stop"

$Root = Split-Path -Parent $PSScriptRoot
$Bt = Join-Path $SdkPath "build-tools\$BuildToolsVersion"
$AndroidJar = Join-Path $SdkPath "platforms\android-$CompileSdk\android.jar"
$Work = Join-Path $Root "build\manual-apk"
$OutApk = Join-Path $Root "releases\DayDots.apk"

if (-not (Test-Path $AndroidJar)) { throw "android.jar not found at $AndroidJar" }
if (-not (Test-Path "$JdkPath\bin\javac.exe")) { throw "javac.exe not found in $JdkPath\bin" }

if (Test-Path $Work) { Remove-Item -Recurse -Force $Work }
New-Item -ItemType Directory -Force -Path "$Work\gen", "$Work\classes", "$Work\dex", (Split-Path -Parent $OutApk) | Out-Null

$env:JAVA_HOME = $JdkPath
$env:PATH = "$JdkPath\bin;$env:PATH"

Write-Host "[1/6] Compiling resources (aapt2 compile)..."
& "$Bt\aapt2.exe" compile --dir "$Root\app\src\main\res" -o "$Work\compiled_res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/6] Linking resources (aapt2 link)..."
$manifestText = Get-Content "$Root\app\src\main\AndroidManifest.xml" -Raw
$manifestText = $manifestText -replace '<manifest\s+xmlns:android=', '<manifest package="com.minimal.daydots" xmlns:android='
[System.IO.File]::WriteAllText("$Work\AndroidManifest.xml", $manifestText, [System.Text.UTF8Encoding]::new($false))

& "$Bt\aapt2.exe" link `
    -I "$AndroidJar" `
    --manifest "$Work\AndroidManifest.xml" `
    --min-sdk-version $MinSdk `
    --target-sdk-version $CompileSdk `
    --version-code $VersionCode `
    --version-name "$VersionName" `
    -R "$Work\compiled_res.zip" `
    --java "$Work\gen" `
    -o "$Work\unaligned.apk" `
    --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources (javac)..."
$javaFiles = @(Get-ChildItem -Recurse "$Root\app\src\main\java" -Filter *.java | ForEach-Object { $_.FullName })
$genFiles = @(Get-ChildItem -Recurse "$Work\gen" -Filter *.java | ForEach-Object { $_.FullName })
& "$JdkPath\bin\javac.exe" -source 17 -target 17 -encoding UTF-8 -Xlint:all,-options `
    -cp "$AndroidJar" `
    -d "$Work\classes" `
    ($javaFiles + $genFiles)
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Converting bytecode to DEX (d8)..."
$classFiles = @(Get-ChildItem -Recurse "$Work\classes" -Filter *.class | ForEach-Object { $_.FullName })
& "$Bt\d8.bat" --min-api $MinSdk --release --lib "$AndroidJar" --output "$Work\dex" $classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/6] Packaging & aligning APK (jar + zipalign)..."
Copy-Item "$Work\unaligned.apk" "$Work\with_dex.apk" -Force
& "$JdkPath\bin\jar.exe" uf "$Work\with_dex.apk" -C "$Work\dex" classes.dex
if ($LASTEXITCODE -ne 0) { throw "jar uf failed" }

& "$Bt\zipalign.exe" -f -p 4 "$Work\with_dex.apk" "$Work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing APK (apksigner)..."
if ([string]::IsNullOrWhiteSpace($KeystorePath)) {
    $KeystorePath = "$Work\debug.keystore"
    $KeyAlias = "androiddebugkey"
    $StorePass = "android"
    $KeyPass = "android"
    & "$JdkPath\bin\keytool.exe" -genkeypair `
        -keystore "$KeystorePath" -storepass $StorePass -keypass $KeyPass `
        -alias $KeyAlias -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=Android Debug,O=Android,C=US"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}

& "$Bt\apksigner.bat" sign `
    --ks "$KeystorePath" `
    --ks-key-alias "$KeyAlias" `
    --ks-pass "pass:$StorePass" `
    --key-pass "pass:$KeyPass" `
    --v1-signing-enabled true `
    --v2-signing-enabled true `
    --v3-signing-enabled true `
    --out "$OutApk" `
    "$Work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

Remove-Item "$OutApk.idsig" -ErrorAction SilentlyContinue
Write-Host "Build complete: $OutApk"
