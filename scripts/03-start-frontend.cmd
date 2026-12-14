@echo off
REM ---------------------------------------------------------------
REM  Start the frontend (Vite dev server, port 5173)
REM  and open the browser automatically once the port is ready.
REM  First run installs dependencies once (node_modules).
REM  Note: use "npm run dev" for the demo, not "npm run build".
REM ---------------------------------------------------------------

set "NODE_DIR=C:\Users\ljt69\AppData\Local\Programs\NodeJS\node-v22.23.4-win-x64"
cd /d "%~dp0..\frontend"

if not exist "package.json" (
    echo [ERROR] frontend\package.json not found
    pause
    exit /b 1
)

if not exist "node_modules" (
    echo First run - installing dependencies, this takes a few minutes ...
    call "%NODE_DIR%\npm.cmd" install
)

REM Background helper: wait until 5173 is listening, then open the default browser
start "" /b powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden ^
  -File "%~dp0open-browser.ps1" -Url http://localhost:5173/ -Port 5173

echo Starting frontend, wait for "Local: http://localhost:5173/" ...
echo The browser will open automatically when it is ready.
call "%NODE_DIR%\npm.cmd" run dev
pause
