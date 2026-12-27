@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Flash the mask board
if not exist limiar-light.bin goto extract
set FE=tool\esptool-win64\esptool.exe
if exist "%FE%" goto board
echo Downloading the official Espressif tool...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://github.com/espressif/esptool/releases/download/v4.8.1/esptool-v4.8.1-win64.zip -OutFile et.zip; Expand-Archive et.zip tool -Force; Remove-Item et.zip"
if exist "%FE%" goto board
echo Download failed. Check your internet connection and open this file again.
goto end

:extract
echo Extract the whole ZIP to a folder and open flash.bat from inside it.
goto end

:board
echo.
echo Connect only the ESP32-C3 board to the computer, with a USB cable that carries data.
echo Unplug other development boards, so the right one gets flashed.
pause
"%FE%" --chip esp32c3 --baud 460800 write_flash 0x0 limiar-light.bin
if errorlevel 1 goto error
echo.
echo [OK] Board flashed. Unplug and replug the USB cable.
echo In the app: Settings, Light mask, Search for the mask.
goto end
:error
echo.
echo [!] Flashing failed. Hold BOOT on the board, tap RESET, release BOOT and try again.
echo     If it keeps failing, change the cable: some only charge.
goto board

:end
echo.
pause
