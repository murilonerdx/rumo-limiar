@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Gravar a placa da máscara
if not exist limiar-luz.bin goto extrair
set FE=ferramenta\esptool-win64\esptool.exe
if exist "%FE%" goto placa
echo Baixando a ferramenta oficial da Espressif...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://github.com/espressif/esptool/releases/download/v4.8.1/esptool-v4.8.1-win64.zip -OutFile et.zip; Expand-Archive et.zip ferramenta -Force; Remove-Item et.zip"
if exist "%FE%" goto placa
echo Não consegui baixar. Confira a internet e abra este arquivo de novo.
goto fim

:extrair
echo Extraia o ZIP inteiro para uma pasta e abra o gravar.bat de dentro dela.
goto fim

:placa
echo.
echo Conecte só a placa ESP32-C3 ao computador, com um cabo USB que transmita dados.
echo Tire outros aparelhos USB de desenvolvimento, para gravar na placa certa.
pause
"%FE%" --chip esp32c3 --baud 460800 write_flash 0x0 limiar-luz.bin
if errorlevel 1 goto erro
echo.
echo [OK] Placa gravada. Tire e ponha o cabo USB.
echo No app: Ajustes, Máscara de luz, Procurar a máscara.
goto fim
:erro
echo.
echo [!] Não gravou. Segure o botão BOOT da placa, toque em RESET, solte BOOT e tente de novo.
echo     Se continuar, troque o cabo: alguns só carregam.
goto placa

:fim
echo.
pause
