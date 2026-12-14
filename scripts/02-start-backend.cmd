@echo off
REM ---------------------------------------------------------------
REM  Start the backend (Spring Boot, port 8080).
REM  The jar must exist first: open backend\pom.xml in IDEA and
REM  run Maven -> package (skip tests is fine for a demo).
REM  The java on PATH is 1.8, so JDK 21 is set explicitly here.
REM ---------------------------------------------------------------

set "JAVA_HOME=C:\Program Files\Java\jdk-21"
cd /d "%~dp0..\backend"

if not exist "target\lab-equipment-0.0.1-SNAPSHOT.jar" (
    echo [ERROR] jar not found: backend\target\lab-equipment-0.0.1-SNAPSHOT.jar
    echo Open backend\pom.xml in IDEA and run Maven -^> package
    pause
    exit /b 1
)

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] JDK 21 not found at %JAVA_HOME%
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
