@echo off
REM ---------------------------------------------------------------
REM  Start the backend (Spring Boot, port 8080).
REM  The jar must exist first: open backend\pom.xml in IDEA and
REM  run Maven -> package (skip tests is fine for a demo).
REM  JDK is auto-detected (C:\Program Files\Java\jdk-21, IDEA's
REM  bundled JBR, or set JAVA_HOME manually / ZUOYE_JAVA_HOME).
REM ---------------------------------------------------------------

if not defined JAVA_HOME (
    for /f "usebackq delims=" %%J in (`powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0resolve-env.ps1" java`) do set "JAVA_HOME=%%J"
)
cd /d "%~dp0..\backend"

if not exist "target\lab-equipment-0.0.1-SNAPSHOT.jar" (
    echo [ERROR] jar not found: backend\target\lab-equipment-0.0.1-SNAPSHOT.jar
    echo Open backend\pom.xml in IDEA and run Maven -^> package
    pause
    exit /b 1
)

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] JDK 17+ not found, JDK 21 is recommended.
    echo         Install JDK 21, or set JAVA_HOME to a JDK folder, e.g.:
    echo         set JAVA_HOME=D:\downloads\IJ\IntelliJ IDEA 2025.3.3\jbr
    pause
    exit /b 1
)

echo Starting backend, wait for "Started LabApplication" ...
echo Swagger UI will open automatically: http://localhost:8080/swagger-ui/index.html

REM Background helper: wait until 8080 is listening, then open Swagger in the browser
start "" /b powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden ^
  -File "%~dp0open-browser.ps1" -Url http://localhost:8080/swagger-ui/index.html -Port 8080

"%JAVA_HOME%\bin\java.exe" "-Dfile.encoding=UTF-8" -jar "target\lab-equipment-0.0.1-SNAPSHOT.jar"
pause
