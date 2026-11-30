@echo off
chcp 65001 >nul
REM 启动前端。前端目录还没建之前跑这个会报错，属于正常。

set NODE_DIR=C:\Users\ljt69\AppData\Local\Programs\NodeJS\node-v22.23.4-win-x64
cd /d "%~dp0..\frontend"

if not exist "package.json" (
    echo [提示] frontend 目录还没有前端工程，等 T6 任务完成后再用。
    pause
    exit /b 1
)

if not exist "node_modules" (
    echo 首次运行，先安装依赖...
    call "%NODE_DIR%\npm.cmd" install
)

call "%NODE_DIR%\npm.cmd" run dev
pause
