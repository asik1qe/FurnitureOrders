@echo off
setlocal
cd /d "%~dp0" || exit /b 1
chcp 65001 >nul
set "PYTHONUTF8=1"
set "PY=.venv\Scripts\python.exe"
set "JAR=java\target\furniture.jar"

if /i "%~1"=="setup" goto setup
if /i "%~1"=="java" goto app
if /i "%~1"=="python" goto script
if /i "%~1"=="test" goto test
if /i "%~1"=="static" goto static
echo Usage: run.bat [setup ^| java ^| python ^| test ^| static]
exit /b 1

:setup
where java >nul 2>nul || goto missingJava
where javac >nul 2>nul || goto missingJava
where mvn >nul 2>nul || goto missingMaven
if exist "%PY%" goto install
where py >nul 2>nul
if errorlevel 1 goto pythonPath
py -3 -m venv .venv
if errorlevel 1 goto pythonPath
goto install

:pythonPath
python -m venv .venv
if errorlevel 1 goto missingPython

:install
"%PY%" -m pip install -r python\requirements.txt
if errorlevel 1 exit /b 1
call mvn -B -ntp -f java\pom.xml clean package -DskipTests
if errorlevel 1 exit /b 1
echo Setup complete.
exit /b 0

:app
if not exist "%JAR%" goto needSetup
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "%JAR%"
exit /b %errorlevel%

:script
if not exist "%PY%" goto needSetup
"%PY%" python\main.py
exit /b %errorlevel%

:test
if not exist "%PY%" goto needSetup
call mvn -B -ntp -f java\pom.xml clean package
if errorlevel 1 exit /b 1
"%PY%" -m pytest -q python\tests
exit /b %errorlevel%

:static
if not exist "%PY%" goto needSetup
call mvn -B -ntp -f java\pom.xml checkstyle:check
if errorlevel 1 exit /b 1
"%PY%" -m ruff check python
exit /b %errorlevel%

:missingJava
echo Install JDK 21 and add its bin directory to PATH.
exit /b 1
:missingMaven
echo Install Maven and add its bin directory to PATH.
exit /b 1
:missingPython
echo Install Python 3.12 and add it to PATH.
exit /b 1
:needSetup
echo Run .\run.bat setup first.
exit /b 1
