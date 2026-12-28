@echo off
setlocal
chcp 65001 >nul <nul
cd /d "%~dp0"
title Rumo on the watch
set ADB=platform-tools\adb.exe
if not exist apps\rumo-watch.apk goto extract
if exist %ADB% goto find
echo Downloading the official Google tool...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto find
echo Download failed. Check your internet connection and open this file again.
goto end
:extract
echo Extract the whole ZIP to a folder and open this file from inside it.
goto end

:find
echo.
echo The watch and this computer must be on the SAME Wi-Fi.
echo Turn on Wireless debugging and leave that screen open. First time? Use install.bat.
echo Looking for the watch...
set CON=
%ADB% start-server >nul 2>&1 <nul
ping -n 5 127.0.0.1 >nul <nul
for /f "tokens=3" %%a in ('%ADB% mdns services 2^>nul ^<nul ^| findstr _adb-tls-connect') do call :try %%a
if not "%CON%"=="" goto menu
:ask
echo.
echo [!] Watch not found.
set ADDR=
set /p ADDR=Type the address with that port: 
if "%ADDR%"=="" goto end
call :try %ADDR%
if "%CON%"=="" goto ask

:menu
echo.
echo ============ WATCH: %CON% ============
echo 1. Update Rumo and the watch faces
echo 2. Use Rumo Mapa: sky chart
echo 3. Use Rumo Ponteiros: hands
echo 4. Use Rumo: digital
echo 5. Show the watch screen here
echo 6. Record the watch screen
echo 0. Leave
echo.
set OP=
set /p OP=Type a number and press Enter: 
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
echo Installing on the watch. This may take a few minutes...
for %%f in (rumo-watch rumo-face rumo-ponteiros rumo-mapa) do %ADB% -s %CON% install -r apps\%%f.apk <nul
set FACE=app.rumo.mapa
:face
%ADB% -s %CON% shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE --es operation set-watchface --es watchFaceId %FACE% <nul | findstr /c:"Broadcast completed" >nul
if errorlevel 1 goto facefail
echo [OK] Watch face changed. Look at the watch.
goto menu
:facefail
echo [!] Could not switch. Is the face installed? Option 1 installs it.
goto menu

:screen
where scrcpy >nul 2>&1 <nul
if not errorlevel 1 goto show
echo Installing scrcpy, the program that shows the screen...
winget install --exact --id Genymobile.scrcpy
echo When it finishes, close this window and open the file again.
goto end
:show
echo Close the watch window to come back here.
if "%OP%"=="5" scrcpy -s %CON% --no-audio
if "%OP%"=="5" goto menu
set VIDEO=%USERPROFILE%\Videos\watch-%RANDOM%.mp4
scrcpy -s %CON% --no-audio --record "%VIDEO%"
echo Video saved in %VIDEO%
goto menu

:try
if not "%CON%"=="" exit /b
%ADB% connect %1 >nul 2>&1 <nul
%ADB% -s %1 shell getprop ro.build.characteristics 2>nul <nul | findstr watch >nul
if not errorlevel 1 set CON=%1
exit /b

:done
echo.
echo Done. Turn off Wireless debugging on the watch.
:end
echo.
pause
