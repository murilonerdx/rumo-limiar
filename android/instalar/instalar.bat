@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Instalar Limiar
set ADB=platform-tools\adb.exe
if not exist limiar-celular.apk goto extrair
if exist %ADB% goto celular
echo Baixando a ferramenta oficial do Google...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto celular
echo Não consegui baixar. Confira a internet e abra este arquivo de novo.
goto fim

:extrair
echo Extraia o ZIP inteiro para uma pasta e abra o instalar.bat de dentro dela.
goto fim

:celular
echo.
echo ============ PARTE 1: CELULAR ============
echo 1. Ligue a Depuração USB no celular.
echo 2. Conecte o cabo USB.
echo 3. Aceite o aviso "Permitir depuração USB" na tela do celular.
echo.
set OP=
set /p OP=Aperte Enter quando estiver pronto, ou digite P para pular: 
if /i "%OP%"=="P" goto relogio
%ADB% -d get-state >nul 2>&1
if not errorlevel 1 goto celular2
echo.
echo [!] O computador ainda não vê o celular. Confira:
echo     - O aviso de permissão na tela do celular foi aceito?
echo     - O Bloqueador automático está desligado?
echo     - O cabo transmite dados? Alguns só carregam.
goto celular
:celular2
echo Instalando no celular...
%ADB% -d install -r limiar-celular.apk
if errorlevel 1 goto celularerro
%ADB% -d shell dumpsys deviceidle whitelist +app.limiar >nul 2>&1
echo [OK] Celular pronto.
goto relogio
:celularerro
echo [!] A instalação falhou. Copie a mensagem acima e mande na conversa.
goto celular

:relogio
echo.
echo ============ PARTE 2: RELÓGIO ============
echo O relógio e este computador precisam estar no MESMO Wi-Fi.
echo No relógio: Configurações, Opções do desenvolvedor, Depuração sem fio.
echo Toque em Parear novo dispositivo. Aparecem um código e um endereço.
echo.
set PAR=
set /p PAR=Digite o endereço com a porta (ex. 192.168.0.20:41234), ou P se já pareou: 
if "%PAR%"=="" goto relogio
if /i "%PAR%"=="P" goto conectar
set COD=
set /p COD=Digite o código de 6 números: 
%ADB% pair %PAR% %COD%
if errorlevel 1 goto parearerro
goto conectar
:parearerro
echo [!] Não pareou. O código muda a cada tentativa: abra Parear novo dispositivo de novo.
goto relogio
:conectar
echo.
echo Volte UMA tela no relógio, para Depuração sem fio. A porta de lá é DIFERENTE.
set CON=
set /p CON=Digite o endereço com essa porta: 
if "%CON%"=="" goto conectar
%ADB% connect %CON%
%ADB% -s %CON% get-state >nul 2>&1
if errorlevel 1 goto conectarerro
echo Instalando no relógio. Pode levar alguns minutos...
%ADB% -s %CON% install -r limiar-relogio.apk
if errorlevel 1 goto relogioerro
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS >nul 2>&1
echo [OK] Relógio pronto.
echo.
echo Terminou. Desligue a Depuração sem fio no relógio e a Depuração USB no celular.
echo Religue o Bloqueador automático, se você desligou.
goto fim
:conectarerro
echo [!] Não conectou. Confira o Wi-Fi e a porta.
goto conectar
:relogioerro
echo [!] A instalação falhou. Copie a mensagem acima e mande na conversa.
goto conectar

:fim
echo.
pause
