LIMIAR: HOW TO INSTALL

You need a Windows computer, a USB cable, and the watch on the same Wi-Fi as the computer.
Menu names may vary a little between versions.

FIRST, ON THE PHONE
1. Settings > Security and privacy > Auto Blocker: turn it off. It blocks installation over USB.
2. Settings > About phone > Software information: tap "Build number" 7 times.
3. Settings > Developer options: turn on "USB debugging".

FIRST, ON THE WATCH
1. Settings > About watch > Software information: tap "Software version" 7 times.
2. Settings > Developer options: turn on "ADB debugging" and "Wireless debugging".
   On a Pixel Watch: Settings > System > About > Versions > tap "Build number" 7 times.

INSTALL
1. Extract the whole ZIP to a folder.
2. Open install.bat and answer the questions. If Windows warns you, click "More info" and "Run anyway".
3. Already have version 6.6 or later? Install over it. Your nights are kept.

COMING FROM VERSION 6.5 OR EARLIER
The signing key changed, so Android asks you to uninstall first. That deletes your nights from the phone.
1. Settings > Cloud backup: turn it on, wait for it to finish and write down the code.
2. Uninstall Limiar from the phone and the watch.
3. Install the new version and enter the code in Settings > Cloud backup.

LANGUAGE
The app follows the phone language. To change it: Settings > Language. The watch follows the phone.
The training voice needs an English voice in the phone's text-to-speech settings.

FIRST TEST (during the day, 5 minutes)
1. Connect your earbuds to the phone.
2. On the phone: Limiar > "Check everything before bed".
3. Limiar opens by itself on the watch. Allow the sensors. Your heart rate appears on the phone within a minute.
   If it does not open, open it yourself and tap Start.
4. Tap the earbud 1, 2 and 3 times. Each one should appear on the screen.
5. Set the earbud and speaker volumes until you can barely hear them.
6. Tap "Allow it to run all night", if the button appears.

EARBUDS DURING THE NIGHT
- Turn off noise cancelling. It uses more battery.
- If the earbuds run out or fall off, the sound moves to the phone, with its own volume.
- Tip: sleep without the earbuds and put them in if you wake during the night. The longest REM comes at the end.
- If the pillow presses the earbud and triggers taps, turn off "Use earbud taps" in Settings.
- Remove the earbuds if your ears hurt or get irritated.

EVERY NIGHT
1. Watch above 60% battery, strap snug. Phone plugged in, beside the pillow.
2. On the phone, tap Start the night. The watch starts with it. Close your eyes.
   To stop on the watch, tap Stop twice.
3. Woke up during the night? 1 tap on the earbud, or "I just woke up" on the watch.
4. In the morning, tap "I am up. Report the night".

MODES
- Cues in REM: you sleep all night.
- Wake back to bed: the watch wakes you after a likely dream. Up to 2 nights per week.
- Nap: short training and about 90 minutes of sleep. Do not use it as an alarm clock.

FIND OUT WHAT WORKS (Test tab)
1. Week 1: no cues. Every morning, tap "Log this morning without the app".
2. Settings > Customize: choose the sound or record your voice, mark your dream signs and write your phrase.
3. Test tab: start with "Does the sound work for me?". The app draws nights with and without sound.
4. Do up to 4 nights per week and report every morning, including those without a lucid dream.
5. Do not change settings during a test. Run one test at a time.
6. The app tells you when there is a strong result. It may take months.

YOUR REM PATTERN (Nights tab)
The app learns from each night with the watch. With 3 nights, the detector is already tuned.
Each phone learns from one person only.

LIGHT MASK (Settings, optional)
Two slow red LEDs go with the sound during REM. You build it with an ESP32 board: see the mask folder.
To flash the board, open mask\flash.bat.
Do not use it if you or a close relative has ever had epilepsy or a seizure.

CLOUD BACKUP (Settings, optional)
Keeps nights, journal and settings so you can recover them on another phone. Audio is not sent.
Everything leaves the phone encrypted. You get a code: write it on paper. Without it, nobody can recover the backup.

IMPROVE THE DETECTOR (Settings, optional)
Sends movement, heart rate and sleep stages, without name, date or text. You can stop and delete at any time.

SAFETY
Do not use without professional advice if you have epilepsy, psychosis, mania or dissociation.
Do not drive right after a session or a bad night. Lucid dreams are not guaranteed.
