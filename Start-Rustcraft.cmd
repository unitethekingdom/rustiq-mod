@echo off
chcp 65001 >nul
echo Rustiq 0.8.29 — команды игроков и локальный сервер
echo Сначала запусти Start-Rustiq-Server.cmd. Второй клиент: Start-Rustiq-Client-2.cmd.
echo Наборы: /rustguns, /rusttools, /rustraid. Руда: /rustores stone^|sulfur^|metal [число].
echo Оружие: ЛКМ — огонь, ПКМ — прицел, R — зарядить, удерживать R — выбор боеприпаса.
echo Двери и шкаф: ЛКМ — установить. Shift со шкафом — прижать к стене. Замки: ЛКМ.
echo E — действие, удерживать E — круг действий. Tab — инвентарь и крафт. Shift — бег, Ctrl — присесть, F — факел.
echo В креативе инвентарь ванильный; кнопка ИНВЕНТАРЬ RUST переключает режим.
cd /d "%~dp0"
if not defined JAVA_HOME set "JAVA_HOME=D:\java"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call gradlew.bat runLocalClient1
if errorlevel 1 pause
