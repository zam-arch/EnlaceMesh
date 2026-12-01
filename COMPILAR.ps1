param([string]$SdkPath, [string]$JdkPath)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
try {
    if (!$SdkPath) { $SdkPath = $env:ANDROID_HOME }
    if (!$SdkPath) { $SdkPath = $env:ANDROID_SDK_ROOT }
    if (!$SdkPath) { $SdkPath = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
    if (!(Test-Path (Join-Path $SdkPath 'platforms\android-36\android.jar'))) {
        throw "Falta Android SDK Platform 36 en $SdkPath. Instalala desde SDK Manager o indica -SdkPath."
    }
    $env:ANDROID_HOME = $SdkPath
    $env:ANDROID_SDK_ROOT = $SdkPath
    if (!$JdkPath) { $JdkPath = $env:JAVA_HOME }
    if (!$JdkPath) {
        $studio = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
        if (Test-Path (Join-Path $studio 'bin\javac.exe')) { $JdkPath = $studio }
    }
    if ($JdkPath) {
        if (!(Test-Path (Join-Path $JdkPath 'bin\javac.exe'))) { throw 'JAVA_HOME no apunta a un JDK. Usa -JdkPath.' }
        $env:JAVA_HOME = $JdkPath
        $env:Path = (Join-Path $JdkPath 'bin') + ';' + $env:Path
    }
    $javac = Get-Command javac.exe -ErrorAction Stop
    & $javac.Source -version
    if ($LASTEXITCODE -ne 0) { throw 'Java no funciona. Usa JDK 17 o 21.' }
    $cache = Join-Path $env:LOCALAPPDATA 'EnlaceMesh\gradle'
    $gradle = Join-Path $cache 'gradle-8.13\bin\gradle.bat'
    if (!(Test-Path $gradle)) {
        New-Item -ItemType Directory -Force -Path $cache | Out-Null
        $zip = Join-Path $cache 'gradle-8.13-bin.zip'
        $expected = '20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78'
        if (!(Test-Path $zip) -or (Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) {
            Write-Host 'Descargando Gradle 8.13 desde el sitio oficial...'
            Invoke-WebRequest -UseBasicParsing -Uri 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' -OutFile $zip
        }
        if ((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'SHA256 de Gradle incorrecto. No se ejecutara.' }
        Expand-Archive -LiteralPath $zip -DestinationPath $cache -Force
    }
    & $gradle --no-daemon :app:assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Gradle fallo. Revisa el error anterior.' }
    $apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
    if (!(Test-Path $apk)) { throw 'No se encontro el APK.' }
    Copy-Item $apk (Join-Path $PSScriptRoot 'EnlaceMesh-v0.2.6-debug.apk') -Force
    Write-Host "APK: $PSScriptRoot\EnlaceMesh-v0.2.6-debug.apk" -ForegroundColor Green
    Get-FileHash $apk -Algorithm SHA256
} catch {
    Write-Host $_ -ForegroundColor Red
    exit 1
}
