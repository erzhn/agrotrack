@echo off
rem Double-click: runs check.ps1 and keeps the window open.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0check.ps1"
pause
