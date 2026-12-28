@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Install Rumo
set ADB=platform-tools\adb.exe
if not exist rumo-watch.apk goto extract
if exist %ADB% goto watch
echo Downloading the official Google tool...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto watch
echo Download failed. Check your internet connection and open this file again.
goto end

:extract
echo Extract the whole ZIP to a folder and open install-watch.bat from inside it.
goto end

:watch
echo.
echo ============ RUMO ON THE WATCH ============
echo The watch and this computer must be on the SAME Wi-Fi.
echo On the watch: Settings, Developer options, Wireless debugging.
echo Tap Pair new device. A code and an address appear.
echo.
set PAR=
set /p PAR=Type the address with the port (e.g. 192.168.0.20:41234), or P if already paired: 
if "%PAR%"=="" goto watch
if /i "%PAR%"=="P" goto connect
set COD=
set /p COD=Type the 6-digit code: 
%ADB% pair %PAR% %COD%
if errorlevel 1 goto pairerror
goto connect
:pairerror
echo [!] Pairing failed. The code changes every time: open Pair new device again.
goto watch
:connect
echo.
echo Go back ONE screen on the watch, to Wireless debugging. The port there is DIFFERENT.
set CON=
set /p CON=Type the address with that port: 
if "%CON%"=="" goto connect
%ADB% connect %CON%
%ADB% -s %CON% get-state >nul 2>&1
if errorlevel 1 goto connecterror
echo Installing on the watch. This may take a few minutes...
%ADB% -s %CON% install -r rumo-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.rumo android.permission.ACCESS_FINE_LOCATION >nul 2>&1
if not exist rumo-face.apk goto ready
%ADB% -s %CON% install -r rumo-face.apk
if errorlevel 1 goto faceerror
:ready
echo [OK] Watch ready.
echo.
echo Done. Turn off Wireless debugging on the watch.
goto end
:faceerror
echo [!] The app is installed, but the watch face is not. It needs Wear OS 4 or newer.
goto ready
:connecterror
echo [!] Could not connect. Check the Wi-Fi and the port.
goto connect
:watcherror
echo [!] Installation failed. The message above says why.
goto connect

:end
echo.
pause
