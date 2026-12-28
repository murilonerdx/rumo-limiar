@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Install Rumo and Limiar
set ADB=platform-tools\adb.exe
if not exist apps\rumo-watch.apk goto extract
if exist %ADB% goto choose
echo Downloading the official Google tool...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto choose
echo Download failed. Check your internet connection and open this file again.
goto end

:extract
echo Extract the whole ZIP to a folder and open this file from inside it.
goto end

:choose
echo.
echo ============ WHAT TO INSTALL ============
echo 1. Rumo and Limiar
echo 2. Only Rumo: sky, tarot, rituals and daily tools
echo 3. Only Limiar: lucid dreams
echo.
set APP=
set /p APP=Type 1, 2 or 3 and press Enter: 
if "%APP%"=="1" goto phone
if "%APP%"=="2" goto phone
if "%APP%"=="3" goto phone
goto choose

:phone
echo.
echo ============ PART 1: PHONE ============
echo 1. Turn on USB debugging on the phone.
echo 2. Connect the USB cable.
echo 3. Accept the Allow USB debugging prompt on the phone.
echo.
set OP=
set /p OP=Press Enter when ready, or type S to skip the phone: 
if /i "%OP%"=="S" goto watch
%ADB% -d get-state >nul 2>&1
if not errorlevel 1 goto phonerumo
echo.
echo [!] The computer does not see the phone yet. Check:
echo     - Did you accept the prompt on the phone?
echo     - Is Auto Blocker turned off?
echo     - Does the cable carry data? Some only charge.
goto phone
:phonerumo
echo Installing on the phone...
if "%APP%"=="3" goto phonelimiar
%ADB% -d install -r apps\rumo-phone.apk
if errorlevel 1 goto phoneerror
if "%APP%"=="2" goto phoneok
:phonelimiar
%ADB% -d install -r apps\limiar-phone.apk
if errorlevel 1 goto phoneerror
%ADB% -d shell dumpsys deviceidle whitelist +app.limiar >nul 2>&1
:phoneok
echo [OK] Phone ready.
goto watch
:phoneerror
echo [!] Installation failed. The message above says why.
goto phone

:watch
echo.
echo ============ PART 2: WATCH ============
echo The watch and this computer must be on the SAME Wi-Fi.
echo On the watch: Settings, Developer options, Wireless debugging.
echo Tap Pair new device. A code and an address appear.
echo.
set PAR=
set /p PAR=Type the address with the port, P if already paired, or S to skip the watch: 
if "%PAR%"=="" goto watch
if /i "%PAR%"=="S" goto done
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
echo [!] A watch face was not installed. It needs Wear OS 4 or newer. The app works without it.
:watchnext
if "%APP%"=="2" goto watchok
:watchlimiar
%ADB% -s %CON% install -r apps\limiar-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS >nul 2>&1
:watchok
echo [OK] Watch ready.
goto done
:connecterror
echo [!] Could not connect. Check the Wi-Fi and the port.
goto connect
:watcherror
echo [!] Installation failed. The message above says why.
goto connect

:done
echo.
echo Done. Turn off Wireless debugging on the watch and USB debugging on the phone.
echo Turn Auto Blocker back on if you turned it off.
:end
echo.
pause
