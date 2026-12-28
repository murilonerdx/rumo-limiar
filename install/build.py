"""Writes install.bat (English) and instalar.bat (Portuguese) from one template. Run: python3 install/build.py"""
from pathlib import Path
B = r'''@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title {title}
set ADB=platform-tools\adb.exe
if not exist apps\rumo-watch.apk goto extract
if exist %ADB% goto choose
echo {download}
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile pt.zip; Expand-Archive pt.zip . -Force; Remove-Item pt.zip"
if exist %ADB% goto choose
echo {nodownload}
goto end

:extract
echo {extract}
goto end

:choose
echo.
echo ============ {which} ============
echo 1. {both}
echo 2. {onlyrumo}
echo 3. {onlylimiar}
echo.
set APP=
set /p APP={choice} 
if "%APP%"=="1" goto phone
if "%APP%"=="2" goto phone
if "%APP%"=="3" goto phone
goto choose

:phone
echo.
echo ============ {part1} ============
echo 1. {p1}
echo 2. {p2}
echo 3. {p3}
echo.
set OP=
set /p OP={ready} 
if /i "%OP%"=="{skip}" goto watch
%ADB% -d get-state >nul 2>&1
if not errorlevel 1 goto phonerumo
echo.
echo [!] {nophone}
echo     - {n1}
echo     - {n2}
echo     - {n3}
goto phone
:phonerumo
echo {onphone}
if "%APP%"=="3" goto phonelimiar
%ADB% -d install -r apps\rumo-phone.apk
if errorlevel 1 goto phoneerror
if "%APP%"=="2" goto phoneok
:phonelimiar
%ADB% -d install -r apps\limiar-phone.apk
if errorlevel 1 goto phoneerror
%ADB% -d shell dumpsys deviceidle whitelist +app.limiar >nul 2>&1
:phoneok
echo [OK] {phoneok}
goto watch
:phoneerror
echo [!] {failed}
goto phone

:watch
echo.
echo ============ {part2} ============
echo {w1}
echo {w2}
echo {w3}
echo.
set PAR=
set /p PAR={pair} 
if "%PAR%"=="" goto watch
if /i "%PAR%"=="{skip}" goto done
if /i "%PAR%"=="P" goto connect
set COD=
set /p COD={code} 
%ADB% pair %PAR% %COD%
if errorlevel 1 goto pairerror
goto connect
:pairerror
echo [!] {pairfail}
goto watch
:connect
echo.
echo {back}
set CON=
set /p CON={port} 
if "%CON%"=="" goto connect
%ADB% connect %CON%
%ADB% -s %CON% get-state >nul 2>&1
if errorlevel 1 goto connecterror
echo {onwatch}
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
echo [!] {face}
:watchnext
if "%APP%"=="2" goto watchok
:watchlimiar
%ADB% -s %CON% install -r apps\limiar-watch.apk
if errorlevel 1 goto watcherror
%ADB% -s %CON% shell pm grant app.limiar android.permission.BODY_SENSORS >nul 2>&1
:watchok
echo [OK] {watchok}
goto done
:connecterror
echo [!] {noconnect}
goto connect
:watcherror
echo [!] {failed}
goto connect

:done
echo.
echo {off1}
echo {off2}
:end
echo.
pause
'''
EN = dict(title="Install Rumo and Limiar", download="Downloading the official Google tool...", nodownload="Download failed. Check your internet connection and open this file again.", extract="Extract the whole ZIP to a folder and open this file from inside it.",
  which="WHAT TO INSTALL", both="Rumo and Limiar", onlyrumo="Only Rumo: sky, tarot, rituals and daily tools", onlylimiar="Only Limiar: lucid dreams", choice="Type 1, 2 or 3 and press Enter:",
  part1="PART 1: PHONE", p1="Turn on USB debugging on the phone.", p2="Connect the USB cable.", p3="Accept the Allow USB debugging prompt on the phone.", ready="Press Enter when ready, or type S to skip the phone:", skip="S",
  nophone="The computer does not see the phone yet. Check:", n1="Did you accept the prompt on the phone?", n2="Is Auto Blocker turned off?", n3="Does the cable carry data? Some only charge.", onphone="Installing on the phone...", phoneok="Phone ready.", failed="Installation failed. The message above says why.",
  part2="PART 2: WATCH", w1="The watch and this computer must be on the SAME Wi-Fi.", w2="On the watch: Settings, Developer options, Wireless debugging.", w3="Tap Pair new device. A code and an address appear.", pair="Type the address with the port, P if already paired, or S to skip the watch:", code="Type the 6-digit code:",
  pairfail="Pairing failed. The code changes every time: open Pair new device again.", back="Go back ONE screen on the watch, to Wireless debugging. The port there is DIFFERENT.", port="Type the address with that port:", onwatch="Installing on the watch. This may take a few minutes...", face="A watch face was not installed. It needs Wear OS 4 or newer. The app works without it.",
  watchok="Watch ready.", noconnect="Could not connect. Check the Wi-Fi and the port.", off1="Done. Turn off Wireless debugging on the watch and USB debugging on the phone.", off2="Turn Auto Blocker back on if you turned it off.")
# No accents: some Windows consoles show them wrong.
PT = dict(title="Instalar Rumo e Limiar", download="Baixando a ferramenta oficial do Google...", nodownload="Nao consegui baixar. Confira a internet e abra este arquivo de novo.", extract="Extraia o ZIP inteiro em uma pasta e abra este arquivo de dentro dela.",
  which="O QUE INSTALAR", both="Rumo e Limiar", onlyrumo="So o Rumo: ceu, taro, rituais e dia a dia", onlylimiar="So o Limiar: sonho lucido", choice="Digite 1, 2 ou 3 e aperte Enter:",
  part1="PARTE 1: CELULAR", p1="Ligue a Depuracao USB no celular.", p2="Conecte o cabo USB.", p3="Aceite o aviso Permitir depuracao USB no celular.", ready="Aperte Enter quando estiver pronto, ou digite S para pular o celular:", skip="S",
  nophone="O computador ainda nao ve o celular. Confira:", n1="Voce aceitou o aviso no celular?", n2="O Bloqueador automatico esta desligado?", n3="O cabo passa dados? Alguns so carregam.", onphone="Instalando no celular...", phoneok="Celular pronto.", failed="A instalacao falhou. A mensagem acima diz o motivo.",
  part2="PARTE 2: RELOGIO", w1="O relogio e este computador precisam estar no MESMO Wi-Fi.", w2="No relogio: Configuracoes, Opcoes do desenvolvedor, Depuracao sem fio.", w3="Toque em Parear novo dispositivo. Aparecem um codigo e um endereco.", pair="Digite o endereco com a porta, P se ja pareou antes, ou S para pular o relogio:", code="Digite o codigo de 6 numeros:",
  pairfail="Nao pareou. O codigo muda toda vez: abra Parear novo dispositivo de novo.", back="Volte UMA tela no relogio, para Depuracao sem fio. A porta ali e OUTRA.", port="Digite o endereco com essa porta:", onwatch="Instalando no relogio. Pode levar alguns minutos...", face="Um mostrador nao foi instalado. Ele precisa de Wear OS 4 ou mais novo. O app funciona sem ele.",
  watchok="Relogio pronto.", noconnect="Nao consegui conectar. Confira o Wi-Fi e a porta.", off1="Pronto. Desligue a Depuracao sem fio no relogio e a Depuracao USB no celular.", off2="Ligue de novo o Bloqueador automatico, se voce desligou.")
for name, t in (("install.bat", EN), ("instalar.bat", PT)):
    s = B
    for k, v in t.items(): assert not set(v) & set('%&|<>^"()!') and v.isascii(), v; s = s.replace("{" + k + "}", v)
    labels = {l[1:].split()[0] for l in s.split("\n") if l.startswith(":")}; import re
    assert not {g for g in re.findall(r"goto (\w+)", s)} - labels and not re.search(r"\{[a-z]\w*\}", s)
    Path(__file__).with_name(name).write_bytes(s.replace("\n", "\r\n").encode())
