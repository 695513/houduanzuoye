@echo off
REM ---------------------------------------------------------------
REM  Start the frontend (Vite dev server, port 5173)
REM  and open the browser automatically once the port is ready.
REM  First run installs dependencies once (node_modules).
REM  Note: use "npm run dev" for the demo, not "npm run build".
REM ---------------------------------------------------------------

if not defined NODE_DIR (
    for /f "usebackq delims=" %%N in (`powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0resolve-env.ps1" node`) do set "NODE_DIR=%%N"
)
if not exist "%NODE_DIR%\npm.cmd" (
    echo [ERROR] Node.js npm.cmd not found. Install Node 18+, or set NODE_DIR to the folder containing node.exe and npm.cmd
    pause
    exit /b 1
)
cd /d "%~dp0..\frontend"

if not exist "package.json" (
    echo [ERROR] frontend\package.json not found
    pause
    exit /b 1
)

REM If 5173 is already taken, Vite silently moves to 5174 and the
REM auto-open helper (which waits for 5173) would open the OLD page.
netstat -ano | findstr ":5173" | findstr "LISTENING" >nul 2>&1
if errorlevel 1 goto PORT_FREE

echo.
echo [WARN] Port 5173 is already in use - another frontend window is probably still open.
echo        If you continue, Vite will use 5174 and the browser will NOT open automatically.
echo        Recommended: close the old frontend window, then run this script again.
echo.
choice /c YN /n /m "Continue anyway? [Y/N] "
if errorlevel 2 exit /b 1

:PORT_FREE
if not exist "node_modules" (
    echo First run - installing dependencies, this takes a few minutes ...
    call "%NODE_DIR%\npm.cmd" install
)

REM Background helper: wait until 5173 is listening, then open the default browser
start "" /b powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden ^
  -File "%~dp0open-browser.ps1" -Url "http://localhost:5173/?from=start" -Port 5173

echo Starting frontend, wait for "Local: http://localhost:5173/" ...
echo The browser will open automatically when it is ready.
call "%NODE_DIR%\npm.cmd" run dev
pause
