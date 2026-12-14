@echo off
REM ---------------------------------------------------------------
REM  Start the local MySQL instance used by this project.
REM  It is a standalone process (NOT a Windows service),
REM  so run this first after every reboot.
REM  The launcher lives in scripts\mysql\, mysql itself lives in
REM  %LOCALAPPDATA%\Programs\MySQL\mysql-8.4.9-winx64
REM ---------------------------------------------------------------

set "HERE=%~dp0"

if not exist "%HERE%mysql\Start-MySql.ps1" (
    echo [ERROR] scripts\mysql\Start-MySql.ps1 is missing
    pause
    exit /b 1
)

call "%HERE%mysql\start-mysql.cmd"
if errorlevel 1 (
    echo [ERROR] MySQL failed to start
    pause
    exit /b 1
)

echo.
echo [OK] MySQL is ready on 127.0.0.1:3306 - keep this window open
pause
