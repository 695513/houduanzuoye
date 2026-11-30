@echo off
chcp 65001 >nul
REM 启动本机 MySQL（独立进程，不是 Windows 服务）。重启电脑后需要先跑这个。
REM 如果你移动过任务1目录，改下面这行的路径即可。

set MYSQL_START=C:\Users\ljt69\Desktop\java\任务1\quickstart\database\start-mysql.cmd

if not exist "%MYSQL_START%" (
    echo [错误] 找不到 MySQL 启动脚本：
    echo %MYSQL_START%
    echo 请修改 scripts\01-start-mysql.cmd 里的 MYSQL_START 路径
    pause
    exit /b 1
)

call "%MYSQL_START%"
pause
