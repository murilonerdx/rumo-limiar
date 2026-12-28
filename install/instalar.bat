@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Instalar Rumo e Limiar
set ADB=platform-tools\adb.exe
if not exist apps\rumo-watch.apk goto extract
if exist %ADB% goto choose
echo Baixando a ferramenta oficial do Google...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto choose
echo Nao consegui baixar. Confira a internet e abra este arquivo de novo.
goto end

:extract
echo Extraia o ZIP inteiro em uma pasta e abra este arquivo de dentro dela.
goto end

:choose
echo.
echo ============ O QUE INSTALAR ============
echo 1. Rumo e Limiar
echo 2. So o Rumo: ceu, taro, rituais e dia a dia
echo 3. So o Limiar: sonho lucido
echo.
set APP=
set /p APP=Digite 1, 2 ou 3 e aperte Enter: 
if "%APP%"=="1" goto phone
if "%APP%"=="2" goto phone
if "%APP%"=="3" goto phone
goto choose

:phone
echo.
echo ============ PARTE 1: CELULAR ============
echo 1. Ligue a Depuracao USB no celular.
echo 2. Conecte o cabo USB.
echo 3. Aceite o aviso Permitir depuracao USB no celular.
echo.
set OP=
set /p OP=Aperte Enter quando estiver pronto, ou digite S para pular o celular: 
if /i "%OP%"=="S" goto watch
%ADB% -d get-state >nul 2>&1
if not errorlevel 1 goto phonerumo
echo.
echo [!] O computador ainda nao ve o celular. Confira:
echo     - Voce aceitou o aviso no celular?
echo     - O Bloqueador automatico esta desligado?
echo     - O cabo passa dados? Alguns so carregam.
goto phone
:phonerumo
echo Instalando no celular...
if "%APP%"=="3" goto phonelimiar
%ADB% -d install -r apps\rumo-phone.apk
if errorlevel 1 goto phoneerror
if "%APP%"=="2" goto phoneok
:phonelimiar
%ADB% -d install -r apps\limiar-phone.apk
if errorlevel 1 goto phoneerror
%ADB% -d shell dumpsys deviceidle whitelist +app.limiar >nul 2>&1
:phoneok
echo [OK] Celular pronto.
goto watch
:phoneerror
echo [!] A instalacao falhou. A mensagem acima diz o motivo.
goto phone

:watch
echo.
echo ============ PARTE 2: RELOGIO ============
echo O relogio e este computador precisam estar no MESMO Wi-Fi.
echo No relogio: Configuracoes, Opcoes do desenvolvedor, Depuracao sem fio.
echo Toque em Parear novo dispositivo. Aparecem um codigo e um endereco.
echo.
set PAR=
set /p PAR=Digite o endereco com a porta, P se ja pareou antes, ou S para pular o relogio: 
if "%PAR%"=="" goto watch
if /i "%PAR%"=="S" goto done
if /i "%PAR%"=="P" goto connect
set COD=
set /p COD=Digite o codigo de 6 numeros: 
%ADB% pair %PAR% %COD%
if errorlevel 1 goto pairerror
goto connect
:pairerror
echo [!] Nao pareou. O codigo muda toda vez: abra Parear novo dispositivo de novo.
goto watch
:connect
echo.
echo Volte UMA tela no relogio, para Depuracao sem fio. A porta ali e OUTRA.
set CON=
set /p CON=Digite o endereco com essa porta: 
if "%CON%"=="" goto connect
%ADB% connect %CON%
%ADB% -s %CON% get-state >nul 2>&1
if errorlevel 1 goto connecterror
echo Instalando no relogio. Pode levar alguns minutos...
if "%APP%"=="3" goto watchlimiar
%ADB% -s %CON% install -r apps\rumo-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.rumo android.permission.ACCESS_FINE_LOCATION >nul 2>&1
%ADB% -s %CON% install -r apps\rumo-face.apk
if errorlevel 1 goto faceerror
%ADB% -s %CON% install -r apps\rumo-ponteiros.apk
if errorlevel 1 goto faceerror
%ADB% -s %CON% install -r apps\rumo-mapa.apk
if errorlevel 1 goto faceerror
%ADB% -s %CON% shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE --es operation set-watchface --es watchFaceId app.rumo.mapa >nul 2>&1
goto watchnext
:faceerror
echo [!] Um mostrador nao foi instalado. Ele precisa de Wear OS 4 ou mais novo. O app funciona sem ele.
:watchnext
if "%APP%"=="2" goto watchok
:watchlimiar
%ADB% -s %CON% install -r apps\limiar-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS >nul 2>&1
:watchok
echo [OK] Relogio pronto.
goto done
:connecterror
echo [!] Nao consegui conectar. Confira o Wi-Fi e a porta.
goto connect
:watcherror
echo [!] A instalacao falhou. A mensagem acima diz o motivo.
goto connect

:done
echo.
echo Pronto. Desligue a Depuracao sem fio no relogio e a Depuracao USB no celular.
echo Ligue de novo o Bloqueador automatico, se voce desligou.
:end
echo.
pause
