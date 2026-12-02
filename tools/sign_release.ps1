param(
    [string]$Jdk = $env:JAVA_HOME
)

$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot
$unsigned = Join-Path $project 'app/build/outputs/bundle/release/app-release.aab'
$signed = Join-Path $project 'app/build/outputs/bundle/release/app-release-signed.aab'
$signing = Join-Path $project '.signing'
$keyPath = Join-Path $signing 'smart-blind-upload.jks'
$passwordFile = Join-Path $signing 'password.dpapi'

if (!(Test-Path -LiteralPath $unsigned -PathType Leaf)) {
    throw 'Run gradlew.bat :app:bundleRelease before signing.'
}
if (!$Jdk) {
    throw 'Specify the JDK directory with -Jdk or JAVA_HOME.'
}
$keytool = Join-Path $Jdk 'bin/keytool.exe'
$jarsigner = Join-Path $Jdk 'bin/jarsigner.exe'

$keyExists = Test-Path -LiteralPath $keyPath -PathType Leaf
$passwordExists = Test-Path -LiteralPath $passwordFile -PathType Leaf
if ($keyExists -ne $passwordExists) {
    throw 'The signing directory contains only one of the key or password files. Restore the matching file before signing.'
}

New-Item -ItemType Directory -Path $signing -Force | Out-Null
if ($keyExists) {
    $securePassword = (Get-Content -LiteralPath $passwordFile -Raw).Trim() | ConvertTo-SecureString
} else {
    $bytes = [byte[]]::new(32)
    [Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
    $securePassword = ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force
}

$secret = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:LR7_SIGNING_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($secret)
    if (!$keyExists) {
        $newKey = Join-Path $signing 'smart-blind-upload-new.jks'
        & $keytool -genkeypair -keystore $newKey -storetype JKS -alias smart-blind-upload -keyalg RSA -keysize 2048 `
            -validity 10000 -dname 'CN=Smart Blind LR7' -storepass:env LR7_SIGNING_PASSWORD -keypass:env LR7_SIGNING_PASSWORD
        if ($LASTEXITCODE) { throw "keytool failed ($LASTEXITCODE)." }
        $securePassword | ConvertFrom-SecureString | Set-Content -LiteralPath $passwordFile -Encoding ascii
        Move-Item -LiteralPath $newKey -Destination $keyPath
    }
    & $jarsigner -keystore $keyPath -storepass:env LR7_SIGNING_PASSWORD -keypass:env LR7_SIGNING_PASSWORD `
        -signedjar $signed $unsigned smart-blind-upload
    if ($LASTEXITCODE) { throw "jarsigner failed ($LASTEXITCODE)." }

    $verification = & $jarsigner '-J-Duser.language=en' -verify $signed
    if ($LASTEXITCODE -or !($verification -match '^jar verified\.$')) { throw 'AAB signature verification failed.' }
    $verification | Write-Output
    Write-Output $signed
} finally {
    $env:LR7_SIGNING_PASSWORD = $null
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($secret)
}
