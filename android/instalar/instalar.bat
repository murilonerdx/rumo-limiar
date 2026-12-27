@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Instalar Limiar
if not exist platform-tools\adb.exe (
  echo Baixando a ferramenta do Google...
  powershell -NoProfile -Command "Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
)
if not exist platform-tools\adb.exe ( echo Nao consegui baixar. Confira a internet e abra de novo. & pause & exit /b 1 )
set ADB=platform-tools\adb.exe
echo.
echo === CELULAR ===
echo Ligue a Depuracao USB no celular, conecte o cabo e aceite o aviso na tela.
pause
%ADB% -d install -r limiar-celular.apk
if errorlevel 1 ( echo O celular nao instalou. Confira o cabo e o aviso na tela. & pause )
echo.
echo === RELOGIO ===
echo No relogio: Opcoes do desenvolvedor, Depuracao sem fio, Parear novo dispositivo.
echo O relogio e o computador precisam estar no mesmo Wi-Fi.
set /p PAR=Endereco e porta que aparecem na tela de parear (ex. 192.168.0.20:41234): 
set /p COD=Codigo de 6 numeros: 
%ADB% pair %PAR% %COD%
echo Volte uma tela no relogio. A porta agora e outra.
set /p CON=Endereco e porta da tela Depuracao sem fio: 
%ADB% connect %CON%
%ADB% -s %CON% install -r limiar-relogio.apk
if errorlevel 1 ( echo O relogio nao instalou. Confira o Wi-Fi e a porta. & pause & exit /b 1 )
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS
echo.
echo Pronto. Desligue a Depuracao sem fio no relogio para poupar bateria.
pause
