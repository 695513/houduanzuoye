@echo off
REM ---------------------------------------------------------------
REM  Environment self-check: run this before the demo.
REM  Reports JDK / MySQL / jar / config / node_modules / DB access.
REM ---------------------------------------------------------------

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0check-env.ps1"
pause
