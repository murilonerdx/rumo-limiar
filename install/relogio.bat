@echo off
setlocal
chcp 65001 >nul <nul
cd /d "%~dp0"
title Rumo no relogio
set ADB=platform-tools\adb.exe
if not exist apps\rumo-watch.apk goto extract
if exist %ADB% goto find
echo Baixando a ferramenta oficial do Google...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto find
echo Nao consegui baixar. Confira a internet e abra este arquivo de novo.
goto end
:extract
echo Extraia o ZIP inteiro em uma pasta e abra este arquivo de dentro dela.
goto end

:find
echo.
echo O relogio e este computador precisam estar no MESMO Wi-Fi.
echo Ligue a Depuracao sem fio e deixe essa tela aberta. Primeira vez? Use instalar.bat.
echo Procurando o relogio...
set CON=
%ADB% start-server >nul 2>&1 <nul
ping -n 5 127.0.0.1 >nul <nul
for /f "tokens=3" %%a in ('%ADB% mdns services 2^>nul ^<nul ^| findstr _adb-tls-connect') do call :try %%a
if not "%CON%"=="" goto menu
:ask
echo.
echo [!] Nao achei o relogio.
set ADDR=
set /p ADDR=Digite o endereco com essa porta: 
if "%ADDR%"=="" goto end
call :try %ADDR%
if "%CON%"=="" goto ask

:menu
echo.
echo ============ RELOGIO: %CON% ============
echo 1. Atualizar o Rumo e os mostradores
echo 2. Usar o Rumo Mapa: mapa astral
echo 3. Usar o Rumo Ponteiros
echo 4. Usar o Rumo digital
echo 5. Ver a tela do relogio aqui
echo 6. Gravar a tela do relogio
echo 0. Sair
echo.
set OP=
set /p OP=Digite um numero e aperte Enter: 
if "%OP%"=="1" goto update
if "%OP%"=="2" set FACE=app.rumo.mapa
if "%OP%"=="3" set FACE=app.rumo.ponteiros
if "%OP%"=="4" set FACE=app.rumo.mostrador
if "%OP%"=="2" goto face
if "%OP%"=="3" goto face
if "%OP%"=="4" goto face
if "%OP%"=="5" goto screen
if "%OP%"=="6" goto screen
if "%OP%"=="0" goto done
if "%OP%"=="" goto done
goto menu

:update
echo Instalando no relogio. Pode levar alguns minutos...
for %%f in (rumo-watch rumo-face rumo-ponteiros rumo-mapa) do %ADB% -s %CON% install -r apps\%%f.apk <nul
set FACE=app.rumo.mapa
:face
%ADB% -s %CON% shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE --es operation set-watchface --es watchFaceId %FACE% <nul | findstr /c:"Broadcast completed" >nul
if errorlevel 1 goto facefail
echo [OK] Mostrador trocado. Olhe o relogio.
goto menu
:facefail
echo [!] Nao consegui trocar. O mostrador esta instalado? A opcao 1 instala.
goto menu

:screen
where scrcpy >nul 2>&1 <nul
if not errorlevel 1 goto show
echo Instalando o scrcpy, o programa que mostra a tela...
winget install --exact --id Genymobile.scrcpy
echo Quando terminar, feche esta janela e abra o arquivo de novo.
goto end
:show
echo Feche a janela do relogio para voltar aqui.
if "%OP%"=="5" scrcpy -s %CON% --no-audio
if "%OP%"=="5" goto menu
set VIDEO=%USERPROFILE%\Videos\relogio-%RANDOM%.mp4
scrcpy -s %CON% --no-audio --record "%VIDEO%"
echo Video salvo em %VIDEO%
goto menu

:try
if not "%CON%"=="" exit /b
%ADB% connect %1 >nul 2>&1 <nul
%ADB% -s %1 shell getprop ro.build.characteristics 2>nul <nul | findstr watch >nul
if not errorlevel 1 set CON=%1
exit /b

:done
echo.
echo Pronto. Desligue a Depuracao sem fio no relogio.
:end
echo.
pause
