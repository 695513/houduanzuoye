@echo off
chcp 65001 >nul
REM 启动后端。需要先打包：在 IDEA 里执行 Maven 的 package，或用 mvnw package。
REM 默认用 JDK 21（本机 PATH 里的 java 是 1.8，必须显式指定）。

set JAVA_HOME=C:\Program Files\Java\jdk-21
cd /d "%~dp0..\backend"

if not exist "target\lab-equipment-0.0.1-SNAPSHOT.jar" (
    echo [错误] 未找到 jar 包，请先打包：
    echo   在 IDEA 中打开 backend\pom.xml，Maven 面板执行 package
    pause
    exit /b 1
)

"%JAVA_HOME%\bin\java.exe" "-Dfile.encoding=UTF-8" -jar "target\lab-equipment-0.0.1-SNAPSHOT.jar"
pause
