@echo off
rem Double-click to test or publish a release, see RELEASING.md
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0release.ps1" %*
pause
