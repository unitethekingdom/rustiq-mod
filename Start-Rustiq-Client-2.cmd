@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not defined JAVA_HOME set "JAVA_HOME=D:\java"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Rustiq — второй клиент, RustiqPlayer2
echo В меню: Играть — Подключиться. Сначала запусти Start-Rustiq-Server.cmd.
call gradlew.bat runLocalClient2
if errorlevel 1 pause
