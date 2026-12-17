@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0open-wildscape.ps1"
if errorlevel 1 (
    echo.
    echo WildScape could not start. See the error message above.
    pause
)
