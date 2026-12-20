# SPDX-License-Identifier: GPL-3.0-only
# Build the downloadable Windows x64 package (..\work\windows\sbk-windows-x86_64.zip):
#   - prebuilt host (app\bin\kami-gc.exe, built with pinned LLVM-MinGW 20261215) plus verified GPL-3.0 Kami-No-Shinden source
#   - pinned Eye of Providence 0.1.10 Windows x64 release (app\eye-of-providence-0.1.10-windows-x86_64\, SHA-256 checked)
#   - launcher, lift profiles (70c9e2c), setup/lift scripts, PLAY.cmd, and empty work\ folder
#   - optional SBK_BUNDLED_CORES_DIR: bundle verified 2.4 Windows DLLs into app\cores\<GID>\
#   - zero game data, discs, or saves
#
#   powershell -ExecutionPolicy Bypass -File scripts\package_windows.ps1
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$Root = Split-Path -Parent $PSScriptRoot
$Work = if ($env:SBK_WORK) { $env:SBK_WORK } else { Join-Path (Split-Path -Parent $Root) 'work' }

$env:SBK_WORK = $Work
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $Root 'scripts\setup.ps1')
if ($LASTEXITCODE) { throw 'package_windows: setup.ps1 failed' }

$HostExe = Join-Path $Root 'build\kami-gc.exe'
if (-not (Test-Path $HostExe)) { throw "package_windows: missing built host $HostExe" }

$EopVersion = '0.1.10'
$EopName = "eye-of-providence-$EopVersion-windows-x86_64"
$EopDir = Join-Path $Work $EopName
if (-not (Test-Path (Join-Path $EopDir 'bin\libsagas_live_graphics.dll'))) {
    throw "package_windows: missing $EopDir"
}

$OutDir = Join-Path $Work 'windows'
$Stage = Join-Path $OutDir 'stage\sbk-windows-x86_64'
$App = Join-Path $Stage 'app'
$ZipPath = Join-Path $OutDir 'sbk-windows-x86_64.zip'
if (Test-Path (Join-Path $OutDir 'stage')) { Remove-Item -Recurse -Force (Join-Path $OutDir 'stage') }
if (Test-Path $ZipPath) { Remove-Item -Force $ZipPath }

New-Item -ItemType Directory -Force (Join-Path $App 'bin'), (Join-Path $Stage 'work') | Out-Null
Copy-Item $HostExe (Join-Path $App 'bin\kami-gc.exe')

$Strip = Join-Path $Work 'tools\llvm-mingw-20261215-ucrt-x86_64\bin\llvm-strip.exe'
if (Test-Path $Strip) {
    & $Strip --strip-unneeded (Join-Path $App 'bin\kami-gc.exe')
}

foreach ($f in @('LICENSE', 'PROVENANCE.md', 'README.md')) {
    if (Test-Path (Join-Path $Root $f)) {
        Copy-Item (Join-Path $Root $f) (Join-Path $App $f)
        Copy-Item (Join-Path $Root $f) (Join-Path $Stage $f)
    }
}
foreach ($d in @('docs', 'launcher', 'lift', 'scripts')) {
    Copy-Item -Recurse (Join-Path $Root $d) (Join-Path $App $d)
}
& python -IB (Join-Path $Root 'scripts\kami.py') --work $Work --stage (Join-Path $App 'Kami-No-Shinden') | Out-Null
if ($LASTEXITCODE) { throw 'package_windows: staging Kami-No-Shinden source failed' }
Get-ChildItem -Recurse $App -Include '__pycache__', '*.pyc' -Force | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
Copy-Item -Recurse $EopDir (Join-Path $App $EopName)

if ($env:SBK_BUNDLED_CORES_DIR) {
    foreach ($g in @('GZEE70', 'GD7E70', 'GZ3E70')) {
        $src = Join-Path $env:SBK_BUNDLED_CORES_DIR "$g.dll"
        if (-not (Test-Path $src)) { $src = Join-Path $env:SBK_BUNDLED_CORES_DIR "$g\$g.dll" }
        if (-not (Test-Path $src)) { throw "package_windows: missing bundled core $g.dll" }
        $dstDir = Join-Path $App "cores\$g"
        New-Item -ItemType Directory -Force $dstDir | Out-Null
        Copy-Item $src (Join-Path $dstDir "$g.dll")
    }
}

@"
@echo off
rem SPDX-License-Identifier: GPL-3.0-only
rem Start the Dragon Ball Z: Sagas, Budokai and Budokai 2 launcher.
call "%~dp0app\scripts\launcher.cmd"
"@ | Set-Content -Encoding ASCII (Join-Path $Stage 'PLAY.cmd')

$Forbidden = Get-ChildItem -Recurse $Stage -File | Where-Object {
    $_.Extension -match '^\.(iso|gcm|rvz|dol|raw|so|7z)$' -or
    (-not $env:SBK_BUNDLED_CORES_DIR -and $_.Extension -eq '.dll' -and $_.FullName -notlike "*\$EopName\*")
}
if ($Forbidden) {
    throw "package_windows: refusing to package unexpected binary/game file(s): $($Forbidden.FullName -join ', ')"
}

Compress-Archive -Path $Stage -DestinationPath $ZipPath -Force
Remove-Item -Recurse -Force (Join-Path $OutDir 'stage')
$Hash = (Get-FileHash -Algorithm SHA256 $ZipPath).Hash.ToLower()
$Bytes = (Get-Item $ZipPath).Length
Write-Host "package_windows: wrote $ZipPath ($Bytes bytes, sha256 $Hash)"
