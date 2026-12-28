# How to install and set up

🇺🇸 **English** · 🇧🇷 [Ler em português](INSTALAR.md)

This guide installs and sets up **Rumo** (sky, tarot, rituals and daily tools) and **Limiar** (lucid dreams) on your phone and watch. It takes about 15 minutes. The pictures of system menus are illustrations: names may vary a little between devices.

**⬇️ Direct download**

- **[RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe)** (70 MB): Windows program that installs everything. Start here.
- [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip) (37 MB): full package, to install by hand
- Phone only: [Rumo](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) (36 MB) · [Limiar](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk) (6 MB)

**On this page**

- [Watches and phones that work](#watches-and-phones-that-work)
- Install: **[easy way, with the program](#easy-way-the-windows-program)** or by hand: [phone](#1-prepare-the-phone), [watch](#2-prepare-the-watch), [installer](#3-open-the-installer), [watch face](#7-choose-the-watch-face)
- Set up: [language](#8-language), [Rumo on the phone](#9-set-up-rumo-on-the-phone), [Rumo on the watch](#10-set-up-rumo-on-the-watch), [Limiar](#11-set-up-limiar)
- [Ready-made commands for the watch](#ready-made-commands-for-the-watch): update, switch the face, show and record the screen
- [Troubleshooting](#troubleshooting), [without a computer](#without-a-computer), [update and uninstall](#update-and-uninstall)

## Watches and phones that work

The watch needs **Wear OS 3 or newer**. The watch faces need **Wear OS 4 or newer**.

| Brand | Models | Apps | Watch faces |
|---|---|---|---|
| Samsung | Galaxy Watch4, 5, 6, 7, 8 and 9, including Classic and Pro; Watch FE; Watch Ultra and Ultra2 | yes | yes, with the system up to date |
| Google | Pixel Watch 1, 2, 3, 4 and 5 | yes | yes, with the system up to date |
| OnePlus | Watch 2, 2R and 3 | yes | yes |
| Xiaomi | Watch 2 and Watch 2 Pro | yes | with Wear OS 4 or newer |
| Mobvoi | TicWatch Pro 5, Pro 5 Enduro and Atlas | yes | with Wear OS 4 or newer |
| Others | any watch with Wear OS 3 or newer | yes | with Wear OS 4 or newer |

The table follows the system version. The installation was done for real on a **Galaxy Watch4**. The apps should work on the other models, but we have not tested them yet.

**Not supported:** Apple Watch, Galaxy Watch3 and older (Tizen), Galaxy Fit, Amazfit, Huawei, Garmin, Redmi Watch and Mi Band.

**How to see your version:** on the watch, **Settings > About watch > Software information > Wear OS version**. On a Pixel Watch, **Settings > System > About > Versions**.

**Phone:** Android 9 or newer, any brand. iPhone is not supported.

| Feature | What the watch needs |
|---|---|
| Sky, Moon, tarot, rituals, work clock | nothing special |
| Compass and Point at the sky | a compass sensor |
| SOS without the phone nearby | its own internet: Wi-Fi or a SIM |
| Limiar | a heart rate sensor |

To install, you also need a **Windows** computer, a USB cable that carries data, and the watch on the **same Wi-Fi** as the computer.

> **Before using Limiar:** sound and light during sleep can make sleep more restless. Do not use it without professional advice if you have epilepsy, psychosis, mania or dissociation. Do not drive right after a session or a bad night. It is not a medical device and does not guarantee lucid dreams.

## Easy way: the Windows program

`RumoLimiar.exe` finds the watch on the Wi-Fi, works out its address and port, and installs everything. You only type the 6 digits shown on the watch. The phone, the watch and the computer must be on the **same Wi-Fi**, and the computer needs Windows 10 or newer and internet.

### Step 1: open the program

Download [RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe) and open it. If Windows shows **Windows protected your PC**, choose **More info > Run anyway**. It appears because the program is new and has no paid signature.

### Step 2: choose what to install

![Screen to choose Rumo and Limiar](images/en/program-choose.jpg)

Keep checked what you want and click **Start**. The button in the corner changes the language.

### Step 3: phone

![Screen with the QR code for the phone](images/en/program-phone.jpg)

1. If Windows asks about the firewall, allow **private networks**.
2. Open the phone camera, point it at the QR code in the program and tap the link.
3. Download the apps, open each file and tap **Install**. If the phone asks, allow the browser to install apps.
4. On the computer, click **Installed on the phone**.

The code in the picture is blurred on purpose: use the one in your program. If you prefer the cable, turn on USB debugging and connect the phone: it appears on the screen by itself.

### Step 4: prepare the watch

![Screen with the 3 watch steps](images/en/program-watch.jpg)

1. In **Settings > About watch > Software information**, tap **Software version** 7 times.
2. Go back, open **Developer options** and turn on **ADB debugging** and **Wireless debugging**.
3. Inside **Wireless debugging**, tap **Pair new device** and keep that screen open.

### Step 5: type the code

![Screen asking for the 6-digit code](images/en/program.jpg)

The program shows **Watch found**. Type the 6 digits shown on the watch and click **Connect**. If the code is not accepted, open **Pair new device** again: it changes every time.

### Step 6: wait for the installation

![Screen with the installation progress](images/en/program-install.jpg)

The installation starts by itself and may take a few minutes. Keep the watch close with its screen on. If something fails, the screen says why and shows **Try again**.

### Step 7: finish

![Final screen](images/en/program-done.jpg)

Turn off debugging on the watch, for safety and to save battery. Then go to [Choose the watch face](#7-choose-the-watch-face).

### If the program does not find the watch

- Check that the watch is on the same Wi-Fi as the computer, not on a guest network.
- Turn off any VPN on the computer and keep the **Pair new device** screen open.
- Click **Watch not found?** and type the address and code shown on the watch.
- If it still does not work, do it by hand with steps 1 to 6 below.

### How the program works

- The apps come inside it. The first time, it downloads Google's official `adb` tool and keeps it in `%LocalAppData%\RumoLimiar`.
- It only looks for devices on the network with wireless debugging on, and nothing is installed without your code or your click.
- The QR code opens a page inside your network, only while the program is open.
- None of your data is sent. When it closes, it stops everything it started. To remove it, delete the program and the folder above.

## 1. Prepare the phone

![Auto Blocker off, 7 taps on Build number and USB debugging on](images/en/phone.png)

1. **Settings > Security and privacy > Auto Blocker:** turn it off. If your phone does not have it, move on.
2. **Settings > About phone > Software information:** tap **Build number** 7 times.
3. **Settings > Developer options:** turn on **USB debugging**.

## 2. Prepare the watch

![7 taps on Software version, ADB debugging and Wireless debugging on](images/en/watch.png)

1. **Settings > About watch > Software information:** tap **Software version** 7 times. On a Pixel Watch: **Settings > System > About > Versions**, 7 taps on **Build number**.
2. **Settings > Developer options:** turn on **ADB debugging**.
3. On the same screen, open **Wireless debugging** and turn it on.

## 3. Open the installer

![Extracted folder with install.bat and the question about what to install](images/en/start.png)

1. Download [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip).
2. Right-click the ZIP and choose **Extract All**.
3. Open `install.bat`. If Windows warns you, click **More info** and **Run anyway**.
4. Type **1** for both apps, **2** for Rumo only or **3** for Limiar only.

The first time, it downloads the official Google tool that talks to the devices.

## 4. Install on the phone

1. Connect the phone to the computer with the cable.
2. On the phone, accept **Allow USB debugging**.
3. Press **Enter** on the computer and wait for **[OK] Phone ready**.

To skip the phone, type **S**.

## 5. Pair the watch

![Code and address on the watch, typed on the computer](images/en/pair.png)

1. On the watch, in **Wireless debugging**, tap **Pair new device**.
2. On the computer, type the address with the port and press Enter.
3. Type the 6-digit code.

Already paired this watch with this computer? Type **P**.

## 6. Install on the watch

![The previous watch screen shows a different port](images/en/connect.png)

1. Go back **one screen** on the watch.
2. Type the address shown there. **The port is different**, and this is the most common mistake.
3. Wait for **[OK] Watch ready**.

## 7. Choose the watch face

![Hold the watch face, choose Rumo Ponteiros and customize](images/en/face.jpg)

**Note:** the Rumo app and the watch face are different things. The app opens, and later the watch goes back to the watch face. The watch face is the clock screen itself, and has to be chosen once.

![Rumo Mapa, with the live sky chart](images/en/mapa.jpg)

**Rumo Mapa** shows the current sky chart in the background, with the planets in their real places, and on top the Moon, the planetary hour, the Moon sign and the lunar mansion. Tapping each part opens its page in the app. The face works out the Moon and the planets by itself, even without the app. The planetary hour and the mansion come from the Rumo app on the watch; without it, the planet of the day and the date show instead.

The small icon at the top and the orange dot on the left are the watch's own signs: Do Not Disturb and an unread notification.

1. Press the top button to go back to the watch face.
2. Press and hold the screen, swipe to the end and tap **Add**.
3. Under **Downloaded**, choose **Rumo Mapa**.

The Windows program can also switch it for you, with the **Use the sky chart watch face** button on its last screen.

Prefer another one? Choose **Rumo Ponteiros**. To change color, background, hands, numbers and circles, hold again and tap **Customize**. The digital face is called **Rumo**.

## 8. Language

![The same screen in Portuguese and in English](images/en/language.jpg)

The apps follow the device language. Portuguese shows everything in Portuguese. Any other language shows everything in English. There is no button inside the app.

- **Phone:** Settings > General management > Language. Put the language you want first.
- **Samsung watch:** it follows the phone language. To change only the watch, look for **Language** in Settings > General.
- **Pixel Watch:** Settings > System > Language, or follow the phone language.

If the text does not change right away, close the app and open it again.

## 9. Set up Rumo on the phone

![First time, Settings and Birth on the phone](images/en/setup-phone.jpg)

1. **First time:** type your name if you like, choose a color and your work hours, and tap **Start**.
2. **Location:** tap **Allow**. It is used to calculate the sky where you are. Without permission, choose a city in **Settings > Place > Choose a city**.
3. **Home screen:** in **Settings > Home screen tools**, turn on what you use. The arrow changes the order, which is also used on the watch.
4. **Your chart:** in **Sky > Birth**, enter date, time and city. A wrong time changes the ascendant.
5. **Astrology:** in Settings, choose **Traditional**, **Tropical** or **Sidereal**. Also mark the planets you want alerts for.
6. **Alerts:** in Settings, turn on the ones for work, Moon, rituals and eclipses. Tap **Allow exact time** if the button appears.
7. **Tarot and ritual:** on the home screen, tap **Ritual with cards**, **Tarot**, **Angels** or **Daemons**.
8. **Protection (optional):** in **Now > Protect my phone**, turn on protection and keep the code somewhere outside the phone. Anyone with the code sees where it is, so give it only to people you trust. It does not call the police.

## 10. Set up Rumo on the watch

![Menu, Settings and planetary hour tile on the watch](images/en/setup-watch.jpg)

1. **Open Rumo** on the watch and accept location and notifications. The watch also receives the phone's location over Bluetooth and uses the newest one.
2. **Menu:** tap the center of the home screen. Tap the center again to go through **Sky**, **Practices** and **Daily**.
3. **Pages:** swipe up and down, or turn the bezel.
4. **Settings:** in the menu, tap **Settings**. It has zodiac, birth chart, work hours, alerts, rituals, place, tools and color.
5. **Which one rules:** the watch copies the phone's settings until you change something on the watch itself. After that it keeps its own, but still receives the location.
6. **Tarot:** **Practices > Oracle**. In a ritual with a free spread on the phone, the card drawn on the watch appears there by itself.
7. **Tiles:** on the watch face, swipe sideways to the end, tap **Add** and choose the ones from Rumo, such as planetary hour and Moon.
8. **Data on the watch face:** hold the watch face, tap **Customize** and choose what each circle shows. Planetary hour, Moon phase and lunar mansion are in the list.
9. **SOS (optional):** **Settings > SOS > Activate SOS**. In danger, hold the SOS button for 2 seconds. It sends your position to whoever has the code and does not call the police: for that, call your local emergency number.

## 11. Set up Limiar

Test it during the day, before the first night.

1. Connect your earbuds, if you will use them.
2. On the phone, tap **Check everything before bed**.
3. Limiar opens on the watch. Allow the sensors. Your heart rate appears on the phone within a minute.
4. Lower the volume until you can barely hear it.
5. Tap **Allow it to run all night**, if the button appears.

At night, keep the watch above 60% battery and snug on your wrist, and the phone plugged in. Tap **Start the night**. The watch starts with it. To stop on the watch, tap **Stop** twice. Full use is in [Limiar](../android/README.md).

## 12. When you finish

Turn off **Wireless debugging** on the watch and **USB debugging** on the phone. Turn **Auto Blocker** back on.

## Ready-made commands for the watch

For a watch you have already paired once. Turn on **Wireless debugging** and leave that screen open. In the extracted [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip), open **`watch.bat`**. It finds the watch on the network and shows a menu: update everything, switch the watch face, show the screen on the computer and record it.

### By hand, in the Command Prompt

Install scrcpy, which includes `adb`. Then close the Command Prompt and open it again, inside the extracted folder:

```
winget install --exact --id Genymobile.scrcpy
```

Replace the address with the one on the **Wireless debugging** screen. The port changes. Paste one line at a time:

```
set WATCH=192.168.0.10:40000
adb connect %WATCH%
```

Update the app and the watch faces. Each line should answer `Success`:

```
adb -s %WATCH% install -r apps\rumo-watch.apk
adb -s %WATCH% install -r apps\rumo-mapa.apk
adb -s %WATCH% install -r apps\rumo-ponteiros.apk
adb -s %WATCH% install -r apps\rumo-face.apk
```

Switch the watch face. Use `app.rumo.mapa` (sky chart), `app.rumo.ponteiros` (hands) or `app.rumo.mostrador` (digital):

```
set ACTION=com.google.android.wearable.app.DEBUG_SURFACE
set SWITCH=--es operation set-watchface --es watchFaceId app.rumo.mapa
adb -s %WATCH% shell am broadcast -a %ACTION% %SWITCH%
```

Show the watch screen on the computer, and record it:

```
scrcpy -s %WATCH% --no-audio
scrcpy -s %WATCH% --no-audio --record "%USERPROFILE%\Videos\watch.mp4"
```

If a circle shows something else, hold the watch face, tap **Customize** and choose **Planetary hour** on the left and **Lunar mansion** at the bottom.

## Troubleshooting

| What you see | What to do |
|---|---|
| The computer does not see the phone | Accept the prompt on the phone, turn off Auto Blocker and try another cable. Some only charge |
| Pairing failed | The code changes every time. Open **Pair new device** again |
| Cannot connect to the watch | Use the port from the **Wireless debugging** screen, not the pairing one. Check the Wi-Fi |
| A watch face was not installed | The watch has a Wear OS older than 4. The app still works |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | A version with another signature is installed. For Limiar, first turn on **Cloud backup** and write down the code: uninstalling deletes your nights. Then install again |
| Limiar stops during the night | Exclude it from battery saving and tap **Allow it to run all night** |

## Without a computer

On the phone, download [rumo-phone.apk](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) or [limiar-phone.apk](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk), open the file and allow the installation. The watch still needs a computer.

## Update and uninstall

To update, run the new installer over the old version. Your data is kept. To remove an app, uninstall it as usual. That deletes the data stored in it.
