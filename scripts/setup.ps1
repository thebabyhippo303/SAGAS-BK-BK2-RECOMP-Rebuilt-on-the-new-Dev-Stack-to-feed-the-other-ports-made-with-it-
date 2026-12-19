# SPDX-License-Identifier: GPL-3.0-only
# One-time setup on Windows x64: download the pinned LLVM-MinGW compiler and build the host with it, and download the
# Eye of Providence Windows release. Every download is checked against its pinned SHA-256. Nothing game-derived is
# written into this repository; everything goes to ..\work. Then put each game's core in ..\work\<game id>\core\ and
# start scripts\launcher.cmd.
#
#   powershell -ExecutionPolicy Bypass -File scripts\setup.ps1
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # (the progress bar slows downloads down a lot)
$Root = Split-Path -Parent $PSScriptRoot
$Work = if ($env:SBK_WORK) { $env:SBK_WORK } else { Join-Path (Split-Path -Parent $Root) 'work' }
New-Item -ItemType Directory -Force $Work | Out-Null

$LlvmMingw = 'llvm-mingw-20261215-ucrt-x86_64'
$LlvmMingwSha256 = '3a8a99a53ba23f48e8f9c41214e3170a97aeb1b0b7d9dd2eb4e2c514669a2797'
$EopVersion = '0.1.7'
$EopZip = "eye-of-providence-$EopVersion-windows-x86_64"
$EopZipSha256 = '81a0f6bbeaec8e59b46475b4b3897d7bcba9974f2e07256de2ec904d61273c22'

function Get-Checked($Url, $File, $Sha256) {
    if (-not (Test-Path $File)) {
        Write-Host "setup: downloading $Url"
        Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile "$File.part"
        Move-Item -Force "$File.part" $File
    }
    $got = (Get-FileHash -Algorithm SHA256 $File).Hash.ToLower()
    if ($got -ne $Sha256) { Remove-Item -Force $File; throw "setup: $File does not match its pinned SHA-256" }
}

Write-Host '== Python (the launcher)'
$py = Get-Command pyw.exe, pythonw.exe -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $py) { Write-Warning 'setup: Python 3 (python.org, with tcl/tk) is needed for the launcher window' }

Write-Host '== compiler (LLVM-MinGW 20261215)'
$Tools = Join-Path $Work 'tools'
New-Item -ItemType Directory -Force $Tools | Out-Null
$Cc = Join-Path $Tools "$LlvmMingw\bin\clang.exe"
if (-not (Test-Path $Cc)) {
    $zip = Join-Path $Tools "$LlvmMingw.zip"
    Get-Checked "https://github.com/mstorsjo/llvm-mingw/releases/download/20261215/$LlvmMingw.zip" $zip $LlvmMingwSha256
    Expand-Archive -Force $zip $Tools
    Remove-Item -Force $zip
}
$Cxx = Join-Path $Tools "$LlvmMingw\bin\clang++.exe"

Write-Host '== host'
$Build = Join-Path $Root 'build'
$Obj = Join-Path $Build 'obj'
New-Item -ItemType Directory -Force $Obj | Out-Null
$hashi = Join-Path $Root 'third_party\hashi\components'
$inc = @('-I', (Join-Path $Root 'host'), '-I', "$hashi\gc-dev\include", '-I', "$hashi\gc-cheats\include")
$objs = @()
foreach ($c in @("$hashi\gc-dev\src\gc_dev.c", "$hashi\gc-cheats\src\gc_cheats.c")) {
    $o = Join-Path $Obj ([IO.Path]::GetFileNameWithoutExtension($c) + '.o')
    & $Cc -std=c11 -O2 -DNDEBUG @inc -c $c -o $o
    if ($LASTEXITCODE) { throw "setup: compiling $c failed" }
    $objs += $o
}
foreach ($s in @('gc_ax', 'gc_host', 'gc_disc', 'gc_lan')) {
    $o = Join-Path $Obj "$s.o"
    & $Cxx -std=c++17 -O3 -DNDEBUG @inc -c (Join-Path $Root "host\$s.cpp") -o $o
    if ($LASTEXITCODE) { throw "setup: compiling host\$s.cpp failed" }
    $objs += $o
}
& $Cxx -static -o (Join-Path $Build 'sbk-gc.exe') @objs -lws2_32
if ($LASTEXITCODE) { throw 'setup: linking the host failed' }
Write-Host "setup: built $(Join-Path $Build 'sbk-gc.exe')"

Write-Host "== Eye of Providence $EopVersion (renderer)"
$Eop = Join-Path $Work $EopZip
if (-not (Test-Path (Join-Path $Eop 'bin\libsagas_live_graphics.dll'))) {
    $zip = Join-Path $Work "$EopZip.zip"
    Get-Checked "https://github.com/thebabyhippo303/eye-of-providence/releases/download/v$EopVersion/$EopZip.zip" $zip $EopZipSha256
    Expand-Archive -Force $zip $Work
    Remove-Item -Force $zip
}

foreach ($g in @('GZEE70', 'GD7E70', 'GZ3E70')) {
    $core = Join-Path $Work "$g\core"
    New-Item -ItemType Directory -Force $core | Out-Null
    if (-not (Get-ChildItem $core -Filter *.dll -ErrorAction SilentlyContinue)) {
        Write-Host "setup: $g has no core yet: put its Windows core (.dll) in $core"
    }
}
Write-Host 'setup: done. Start scripts\launcher.cmd, choose the game and its disc, then PLAY.'
