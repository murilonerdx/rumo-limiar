# Limiar

[Project home](../README.md) · [How to install](../docs/INSTALL.md) · [Como instalar](../docs/INSTALAR.md)

Lucid dream training for Android and Wear OS, in English and Portuguese. The watch estimates when you are in REM sleep, and the phone plays a soft cue you learned before bed. An optional ESP32 mask adds a slow red light. *Limiar* is Portuguese for "threshold".

![Limiar on the phone](../docs/images/en/limiar.png)

> **Safety.** Sounds and light during sleep can make sleep more restless. Do not use without professional advice if you have epilepsy, psychosis, mania or dissociation. Do not use the light if you or a close relative has ever had epilepsy or a seizure. Do not drive right after a session or a bad night. This is a personal project, not a medical device. Lucid dreams are not guaranteed.

## How it works

1. **Before sleep:** a calm voice links a sound to the idea "this may be a dream".
2. **During the night:** the watch reads movement and heart rate and estimates REM every 30 seconds.
3. **When REM is likely:** the phone, earbuds or mask play the cue softly. If you move, it stops.
4. **In the morning:** you report the night, and the app changes at most one setting at a time.

## Features

- Three modes: cues in REM, wake back to bed, and nap
- Guided training, 16 imagined places, your own voice, phrase and dream signs
- Sleep stages, REM pattern and journal, with optional Samsung Health comparison
- Randomized personal tests, some of them blinded, to find out what works for you
- Optional encrypted cloud backup without an account
- Optional light mask with fixed safety limits in the firmware

## User guide

### Every night

1. Watch above 60% battery, strap snug. Phone plugged in, beside the pillow.
2. On the phone, tap Start the night. The watch starts with it. Close your eyes.
   To stop on the watch, tap Stop twice.
3. Woke up during the night? 1 tap on the earbud, or "I just woke up" on the watch.
4. In the morning, tap "I am up. Report the night".

### Modes

- Cues in REM: you sleep all night.
- Wake back to bed: the watch wakes you after a likely dream. Up to 2 nights per week.
- Nap: short training and about 90 minutes of sleep. Do not use it as an alarm clock.

### Find out what works (Test tab)

1. Week 1: no cues. Every morning, tap "Log this morning without the app".
2. Settings > Customize: choose the sound or record your voice, mark your dream signs and write your phrase.
3. Test tab: start with "Does the sound work for me?". The app draws nights with and without sound.
4. Do up to 4 nights per week and report every morning, including those without a lucid dream.
5. Do not change settings during a test. Run one test at a time.
6. The app tells you when there is a strong result. It may take months.

### Your REM pattern (Nights tab)

The app learns from each night with the watch. With 3 nights, the detector is already tuned. Each phone learns from one person only.

### Earbuds during the night

- Turn off noise cancelling. It uses more battery.
- If the earbuds run out or fall off, the sound moves to the phone, with its own volume.
- Tip: sleep without the earbuds and put them in if you wake during the night. The longest REM comes at the end.
- If the pillow presses the earbud and triggers taps, turn off "Use earbud taps" in Settings.
- Remove the earbuds if your ears hurt or get irritated.

### Language

The app follows the phone language. To change it: **Settings > Language**. The training voice needs a matching voice in the phone's text-to-speech settings.

### Coming from version 6.5 or earlier

The signing key changed, so Android asks you to uninstall first, which deletes your nights. Turn on **Settings > Cloud backup**, wait for it to finish and write down the code. Then uninstall, install the new version and enter the code.

## Folders

| Folder | Content |
|---|---|
| `celular`, `relogio` | Phone and Wear OS apps |
| `nucleo` | Shared logic: detector, training, rules, encryption |
| [`../mask`](../mask/README.md) | ESP32-C3 firmware, 3D parts, wiring and safety limits |
| `../detector` | Python training and evaluation of the REM detector |
| `../supabase` | Database for the optional backup and anonymous sharing |
| [`../docs/research.md`](../docs/research.md) | What the research supports, and what it does not |
| `../index.html`, `../tests` | First visual version, in one file, with its tests (Portuguese only) |

## Build

Requires JDK 17, Gradle 8.14 and Android SDK 35.

```
gradle :nucleo:test :celular:testReleaseUnitTest :relogio:testReleaseUnitTest
gradle :celular:assembleRelease :relogio:assembleRelease
```

Keys: see [Keys and secrets](../README.md#keys-and-secrets).

Every text is written as `tr("Portuguese", "English")`, side by side. Saved nights always keep the Portuguese names, so changing the language does not affect old data.

## Detector

Trained on 31 nights from [sleep-accel](https://physionet.org/content/sleep-accel/1.0.0/) (Walch et al., ODC-By license). On people left out of training, 60% of cues land in REM, against 37% by clock time alone. Accuracy on Galaxy and Pixel watches is unknown.

Run from the repository root:

```
pip install numpy scikit-learn
python detector/baixar.py data && python detector/treinar.py data
python detector/fases.py data        # sleep stage model for the morning summary
python detector/sessoes.py data      # wake-up time and nap evaluation
python detector/exigencia.py data    # threshold learned for each person
python detector/ciclo.py data        # an attempt that did not improve the detector
python detector/pessoal.py hypnograms  # does REM timing repeat? Uses SC4*Hypnogram.edf from Sleep-EDF
python detector/poder.py             # how many nights the personal test needs
node detector/lugares.js             # copies the scenes from index.html to the app
```

`treinar.py` writes `modelo_rem.txt` and `noite_teste.csv`. Copy them to `android/nucleo/src/main/resources` and `src/test/resources`.

## Cloud backup

Optional and off by default. The phone encrypts nights, journal and settings (AES-256-GCM) with a recovery code that only the user has. Audio is never sent.

- `supabase/limiar.sql`: tables and functions. Everything starts with `limiar_`, because the project is shared with other apps. Nobody accesses the tables directly.
- `supabase/testar.sh`: checks the SQL on a temporary Postgres.
- `LIMIAR_NUVEM=1 gradle :celular:testReleaseUnitTest --tests '*NuvemTest*'`: tests against the real cloud and deletes what it created.
- Limits: 10 MB per person, 100 MB in total and 100 new backups per day.

## Anonymous sharing

Optional, separate from the backup and off by default. It sends only numbers from nights with Samsung Health stages, without dates or text. The server rejects any text.

- `supabase/doacoes.sql`: table, functions and limits (400 nights per person, 500 per day, 50 MB).
- `python detector/doacoes.py nights.csv data`: evaluates the detector on shared nights. Do not store the exported file in the repository.

## Visual version tests

Require Node and Playwright.

```
node tests/regras.js          # script, safety, journal, cards, night watch
node tests/audio.js           # frequencies, duration, peaks and final silence
node tests/flash.js fogo      # flashes in a full session (eter, ar, fogo, agua, terra, controle)
node tests/flash.js lugar:ponte
node tests/cenarios.js folder # scenes
node tests/sessao.js 30       # full session at 30x speed
node tests/fumaca.js folder   # screenshots of each scene
```

## Status

- Unit and simulated-night tests pass, and the firmware compiles.
- **Not yet verified:** real phones and watches, a built mask, and whether the app increases lucid dreams.
