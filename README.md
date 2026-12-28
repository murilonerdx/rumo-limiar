# Limiar

Lucid dream training for Android and Wear OS. The watch estimates when you are in REM sleep, and the phone plays a soft cue you learned before bed. An optional ESP32 mask adds a slow red light.

*Limiar* is Portuguese for "threshold". The app is available in **English and Portuguese**.

> **Safety.** Sounds and light during sleep can make sleep more restless. Do not use without professional advice if you have epilepsy, psychosis, mania or dissociation. Do not use the light if you or a close relative has ever had epilepsy or a seizure. This is a personal project, not a medical device. Lucid dreams are not guaranteed.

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

## Repository

| Folder | Content |
|---|---|
| `android/celular` | Phone app |
| `android/relogio` | Wear OS app |
| `android/nucleo` | Shared logic: detector, training, rules, encryption |
| `android/install` | Windows installer and guide |
| `mask` | ESP32-C3 firmware, 3D parts, wiring and safety limits |
| `rumo` | Rumo, a separate everyday app: compass, moon, work clock, places and live location. See [its README](rumo/README.md) |
| `detector` | Python training and evaluation of the REM detector |
| `supabase` | Database for the optional backup and anonymous sharing |
| `docs/research.md` | What the research supports, and what it does not |
| `index.html`, `tests` | First visual version, in one file, with its tests (Portuguese only) |

Identifiers and comments in the code are mostly in Portuguese.

## Install

Follow [`android/install/README.txt`](android/install/README.txt). You need Windows, a USB cable and a watch with Wear OS on the same Wi-Fi.

The app follows the phone language. To change it: **Settings > Language**.

## Build

Requires JDK 17, Gradle 8.14 and Android SDK 35.

```
cd android
gradle :nucleo:test :celular:testReleaseUnitTest :relogio:testReleaseUnitTest
gradle :celular:assembleRelease :relogio:assembleRelease
```

No passwords or keys are stored in this repository. Without them, the app builds with your local debug key and without the cloud.

| Secret | Use |
|---|---|
| `LIMIAR_KEYSTORE_BASE64` | Signing key file, in base64 (GitHub Actions only) |
| `LIMIAR_KEYSTORE_PASSWORD` | Password of the signing key, alias `limiar` |
| `LIMIAR_SUPABASE_URL` | Supabase project address |
| `LIMIAR_SUPABASE_KEY` | Supabase **publishable** key. Never use the secret key |

- **On GitHub:** Settings > Secrets and variables > Actions. Running the **Release** workflow tests, signs and publishes the app.
- **On your computer:** copy `android/secrets.example.properties` to `android/secrets.properties` and put the key in `android/limiar.keystore`. Git ignores both.

The Supabase address and publishable key end up inside the published app, where anyone can read them. The database rules are what protect the data.

Every text is written as `tr("Portuguese", "English")`, side by side. Saved nights always keep the Portuguese names, so changing the language does not affect old data.

## Detector

Trained on 31 nights from [sleep-accel](https://physionet.org/content/sleep-accel/1.0.0/) (Walch et al., ODC-By license). On people left out of training, 60% of cues land in REM, against 37% by clock time alone. Accuracy on Galaxy and Pixel watches is unknown.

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
