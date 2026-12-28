# How to install

[Português](INSTALAR.md)

This guide installs **Rumo** (sky, tarot, rituals and daily tools) and **Limiar** (lucid dreams) on your phone and watch. It takes about 15 minutes. The settings pictures are illustrations: menu names may vary a little between devices.

## What you need

- A **Windows** computer with internet
- A phone with **Android 9** or newer and a USB cable that carries data
- A watch with **Wear OS 3** or newer, such as Galaxy Watch4 and later or Pixel Watch
- Watch and computer on the **same Wi-Fi**

The watch faces need Wear OS 4 or newer. iPhone, Apple Watch, Galaxy Watches with Tizen, Amazfit, Huawei and Garmin are not supported.

> **Before using Limiar:** sound and light during sleep can make sleep more restless. Do not use it without professional advice if you have epilepsy, psychosis, mania or dissociation. Do not drive right after a session or a bad night. It is not a medical device and does not guarantee lucid dreams.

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

1. Download `lucido-installer.zip` from [Releases](https://github.com/murilonerdx/lucido/releases/latest).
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

Press and hold the watch face, swipe to **Rumo Ponteiros** and tap it. To change color, background, hands, numbers and circles, hold again and tap **Customize**. The digital face is called **Rumo**.

## 8. First use

**Language:** the apps use the language of the phone and of the watch. Portuguese shows Portuguese, any other language shows English. To change it, change the language of the device.

**Rumo:**

1. Open it on the phone and allow location. Choose a color and your work hours, and tap **Start**.
2. Open it on the watch and allow location. The watch also receives the phone's location over Bluetooth and uses the newest one for planets, Moon and hours.
3. No location? Choose a city: on the phone in **Settings > Place**, on the watch in **Settings > Place**.
4. On the watch, tap the center of the home screen for the menu and swipe or turn the bezel for the pages. Tarot is in **Practices > Oracle**. On the phone, in **Ritual with cards**.
5. For your birth chart, enter date, time and city in **Birth** on the phone or **My birth chart** in the watch settings.
6. Turn on **SOS** only if you want it, and give the code only to people you trust. It sends your location and does not call the police.

**Limiar:** test it during the day.

1. Connect your earbuds, if you will use them.
2. On the phone, tap **Check everything before bed**.
3. Limiar opens on the watch. Allow the sensors. Your heart rate appears on the phone within a minute.
4. Lower the volume until you can barely hear it.
5. Tap **Allow it to run all night**, if the button appears.

At night, keep the watch above 60% battery and the phone plugged in, and tap **Start the night**.

## 9. When you finish

Turn off **Wireless debugging** on the watch and **USB debugging** on the phone. Turn **Auto Blocker** back on.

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

On the phone, download `rumo-phone.apk` or `limiar-phone.apk` from [Releases](https://github.com/murilonerdx/lucido/releases/latest), open the file and allow the installation. The watch still needs a computer.

## Update and uninstall

To update, run the new installer over the old version. Your data is kept. To remove an app, uninstall it as usual. That deletes the data stored in it.
