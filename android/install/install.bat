@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Install Limiar
set ADB=platform-tools\adb.exe
if not exist limiar-phone.apk goto extract
if exist %ADB% goto phone
echo Downloading the official Google tool...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto phone
echo Download failed. Check your internet connection and open this file again.
goto end

:extract
echo Extract the whole ZIP to a folder and open install.bat from inside it.
goto end

:phone
echo.
echo ============ PART 1: PHONE ============
echo 1. Turn on USB debugging on the phone.
echo 2. Connect the USB cable.
echo 3. Accept the "Allow USB debugging" prompt on the phone.
echo.
set OP=
set /p OP=Press Enter when ready, or type S to skip: 
if /i "%OP%"=="S" goto watch
%ADB% -d get-state >nul 2>&1
if not errorlevel 1 goto phone2
echo.
echo [!] The computer does not see the phone yet. Check:
echo     - Did you accept the permission prompt on the phone?
echo     - Is Auto Blocker turned off?
echo     - Does the cable carry data? Some only charge.
goto phone
:phone2
echo Installing on the phone...
%ADB% -d install -r limiar-phone.apk
if errorlevel 1 goto phoneerror
%ADB% -d shell dumpsys deviceidle whitelist +app.limiar >nul 2>&1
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
%ADB% -s %CON% install -r limiar-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS >nul 2>&1
echo [OK] Watch ready.
echo.
echo Done. Turn off Wireless debugging on the watch and USB debugging on the phone.
echo Turn Auto Blocker back on if you turned it off.
goto end
:connecterror
echo [!] Could not connect. Check the Wi-Fi and the port.
goto connect
:watcherror
echo [!] Installation failed. The message above says why.
goto connect

:end
echo.
pause
