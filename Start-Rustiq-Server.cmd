@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not defined JAVA_HOME set "JAVA_HOME=D:\java"
set "PATH=%JAVA_HOME%\bin;%PATH%"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\Check-Local-Server.ps1"
if errorlevel 10 exit /b 0
if errorlevel 1 (
    pause
    exit /b 1
)
echo Rustiq — локальный сервер 127.0.0.1:25565
echo Мир сервера: server-local\world. Остановка: stop в этой консоли.
call gradlew.bat runLocalServer
if errorlevel 1 pause
