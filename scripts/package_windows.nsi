# SPDX-License-Identifier: GPL-3.0-only
# Wrap the existing staged SBK.exe + app/ directory without repacking its DLLs.
# makensis -DPAYLOAD=/absolute/path/to/sbk-windows-x86_64 -DBUILD_ID=<zip-sha256> \
#          -DOUTPUT=/absolute/path/to/sbk-windows-x86_64.exe scripts/package_windows.nsi
Target amd64-unicode
RequestExecutionLevel user
ManifestDPIAware true
CRCCheck force
SetCompressor /FINAL zlib
Name "Dragon Ball Z: Sagas, Budokai and Budokai 2"
Caption "SBK  /  The Nimbus Recompilation Project"
BrandingText "TNRP  /  GameCube"
OutFile "${OUTPUT}"
AutoCloseWindow true
ShowInstDetails hide
Page instfiles
!ifdef ICON_FILE
  Icon "${ICON_FILE}"
!endif
!ifndef BUILD_ID
  !error "Set BUILD_ID to the SHA-256 of the verified portable ZIP"
!endif

Section
    SetShellVarContext current
    StrCpy $INSTDIR "$LOCALAPPDATA\TNRP\SBK"
    StrCpy $1 "$INSTDIR\${BUILD_ID}"
    CreateDirectory "$INSTDIR\work"
    IfErrors failed
    # Keep disc links, saves and settings in one stable work directory across upgrades.
    System::Call 'kernel32::SetEnvironmentVariableW(w "SBK_WORK", w "$INSTDIR\work") i.r0'
    StrCmp $0 0 failed
    IfFileExists "$1\SBK.exe" 0 unpack
    IfFileExists "$1\app\python\pythonw.exe" 0 unpack
    IfFileExists "$1\app\launcher\launcher.py" 0 unpack
    IfFileExists "$1\app\bin\kami-gc.exe" 0 unpack
    IfFileExists "$1\app\cores\GD7E70\GD7E70.dll" 0 unpack
    IfFileExists "$1\app\cores\GZ3E70\GZ3E70.dll" 0 unpack
    IfFileExists "$1\app\cores\GZEE70\GZEE70.dll" launch

  unpack:
    DetailPrint "Preparing the local runtime, renderer and game cores..."
    SetOutPath "$1\app"
    SetOverwrite on
    File /r "${PAYLOAD}/app/*"
    SetOutPath "$1"
    File "${PAYLOAD}/LICENSE"
    File "${PAYLOAD}/PROVENANCE.md"
    File "${PAYLOAD}/README.md"
    File "${PAYLOAD}/PLAY.cmd"
    # The launcher is the final file so an interrupted first launch retries the extraction.
    File "${PAYLOAD}/SBK.exe"
    IfErrors failed

  launch:
    SetOutPath "$1"
    DetailPrint "Opening SBK..."
    Exec '"$1\SBK.exe"'
    IfErrors failed
    Return
  failed:
    MessageBox MB_OK|MB_ICONSTOP "SBK could not start. Check the free space and write access to your local application data folder."
    SetErrorLevel 1
SectionEnd
