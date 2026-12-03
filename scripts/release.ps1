[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$AndroidProject,
    [string]$Gradle = 'gradle',
    [string]$Aapt2Override
)

$ErrorActionPreference = 'Stop'
function Check-Exit([string]$Step) {
    if ($LASTEXITCODE -ne 0) { throw "$Step gagal (exit $LASTEXITCODE)." }
}

$repo = 'alvnfaiz/suka-uang-android'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$android = (Resolve-Path $AndroidProject).Path
if (!(Test-Path (Join-Path $android 'app/build.gradle'))) { throw 'Direktori Android tidak valid.' }
if (!$env:SUKA_UANG_API_URL) { throw 'Set SUKA_UANG_API_URL sebelum menjalankan rilis.' }
$status = git -C $root status --porcelain
Check-Exit 'Memeriksa workspace Flutter'
if ($status) { throw 'Commit perubahan Flutter sebelum rilis.' }
$head = git -C $root rev-parse HEAD
Check-Exit 'Membaca commit Flutter'
$versionLine = Select-String -Path (Join-Path $root 'pubspec.yaml') -Pattern '^version: ([0-9]+\.[0-9]+\.[0-9]+)(\+[0-9]+)?$'
if (!$versionLine) { throw 'Versi Flutter tidak valid.' }
$version = $versionLine.Matches[0].Groups[1].Value
$tag = "release-$version-$($head.Substring(0,12))"

$arguments = @('-p', $android, 'assembleDebug')
if ($Aapt2Override) { $arguments += "-Pandroid.aapt2FromMavenOverride=$Aapt2Override" }
& $Gradle @arguments
Check-Exit 'Build Android lokal'

$directory = New-Item -ItemType Directory -Force (Join-Path $root "build/releases/$tag")
$apk = Join-Path $directory.FullName 'SukaUang-Android.apk'
Copy-Item -LiteralPath (Join-Path $android 'app/build/outputs/apk/debug/app-debug.apk') -Destination $apk
$sha = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
$checksum = "$apk.sha256"
Set-Content -LiteralPath $checksum -Encoding ascii "$sha  SukaUang-Android.apk"
$androidVersion = Select-String -Path (Join-Path $android 'app/build.gradle') -Pattern 'versionName\s+[''"]([^''"]+)[''"]'
if (!$androidVersion) { throw 'Versi APK Android tidak ditemukan.' }
$androidVersion = $androidVersion.Matches[0].Groups[1].Value
$draft = gh release view $tag --repo $repo --json isDraft,targetCommitish 2>$null
if ($LASTEXITCODE -eq 0) {
    $draft = $draft | ConvertFrom-Json
    if (!$draft.isDraft -or $draft.targetCommitish -ne $head) { throw 'Tag rilis sudah dipakai.' }
    gh release upload $tag $apk $checksum --repo $repo --clobber
    Check-Exit 'Memperbarui APK di draft'
} else {
    gh release create $tag $apk $checksum --repo $repo --target $head --draft --prerelease --title "Suka Uang $version" --notes "Android $androidVersion dibangun lokal dengan signing debug proyek."
    Check-Exit 'Menyiapkan draft APK'
}
git -C $root -c credential.helper= -c 'credential.https://github.com.helper=!gh auth git-credential' push origin "HEAD:refs/heads/release"
Check-Exit 'Memicu workflow branch release'
