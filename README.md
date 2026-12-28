# Rumo + Limiar

🇺🇸 **English** · 🇧🇷 [Português](README.pt-BR.md)

![Rumo and Limiar on a watch](docs/images/en/banner.jpg)

Two apps for Android phones and Wear OS watches, in one project:

- **[Rumo](rumo/README.md), for when you are awake:** the live sky, tarot, rituals, compass, subway, work clock and SOS.
- **[Limiar](android/README.md), for when you sleep:** lucid dream training with cues timed to REM sleep.

They install together or separately, and each one works without the other. Both apps and the watch faces follow the device language: Portuguese when it is set to Portuguese, English in any other case.

## Install

**[Step-by-step guide with pictures](docs/INSTALL.md)** · [Which watches work](docs/INSTALL.md#watches-and-phones-that-work)

**⬇️ Direct download**

- **[RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe)** (70 MB): Windows program that installs everything. Start here.
- [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip) (37 MB): full package, to install by hand
- Phone only: [Rumo](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) (36 MB) · [Limiar](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk) (6 MB)

Download `RumoLimiar.exe` and open it: it finds the watch on the Wi-Fi and installs everything. To do it by hand, use `lucido-installer.zip`. You need a Windows computer and a watch with Wear OS 3 or newer, such as Galaxy Watch4 and later. The phone needs Android 9 or newer.

## Rumo

![Rumo on the watch](docs/images/en/rumowatch.jpg)

- Live sky chart, Moon, planetary hours, 28 lunar mansions and birth chart, computed on the device
- All 78 tarot cards with the 1909 art and their meanings, runes, pendulum and candle rituals
- 72 angels and 72 Goetia spirits, with their place in the sky right now
- Compass, nearest subway and food, work clock, SOS with encrypted live location
- A watch face with the current Moon, the signs and the planets, plus an analog one you customize

![Rumo on the phone](docs/images/en/rumophone.jpg)

![Rumo Mapa](docs/images/en/mapa.jpg)

![Watch face combinations](docs/images/en/faces.jpg)

## Limiar

![Limiar on the phone](docs/images/en/limiar.png)

- The watch reads movement and heart rate and estimates REM every 30 seconds
- The phone, earbuds or an optional ESP32 mask play a soft cue you learned before bed
- Sleep stages, dream journal and blinded personal tests to find out what works for you
- Optional encrypted backup without an account

> **Safety.** Sounds and light during sleep can make sleep more restless. Do not use Limiar without professional advice if you have epilepsy, psychosis, mania or dissociation. Do not use the light if you or a close relative has ever had epilepsy or a seizure. It is not a medical device, and lucid dreams are not guaranteed.

## Repository

| Folder | Content |
|---|---|
| [`rumo`](rumo/README.md) | Rumo: phone, watch, three watch faces and location server |
| [`android`](android/README.md) | Limiar: phone, watch and shared logic |
| [`mask`](mask/README.md) | Optional light mask: ESP32-C3 firmware, 3D parts and wiring |
| `install` | Windows installer for both apps, and the script that packs it |
| `docs` | Installation guides, images and [research notes](docs/research.md) |
| `detector` | Training and evaluation of the REM detector |
| `supabase` | Database for the optional Limiar backup |
| `index.html`, `tests` | First visual version of Limiar, with its tests |

Identifiers and comments in the code are mostly in Portuguese. Texts are written side by side as `tr("Portuguese", "English")`.

## Build

Requires JDK 17, Gradle 8.14 and Android SDK 35. Each app is its own Gradle project:

```
cd rumo    && gradle :celular:assembleCompletoRelease :relogio:assembleCompletoRelease :mostrador:assembleCompletoRelease :ponteiros:assembleRelease :mapa:assembleRelease
cd android && gradle :celular:assembleRelease :relogio:assembleRelease
pip install markdown && python3 install/pack.py    # joins everything in lucido-installer.zip
```

## Keys and secrets

No passwords or keys are stored in this repository. Without them, the apps build with your local debug key and without the cloud.

| Secret | Use |
|---|---|
| `LIMIAR_KEYSTORE_BASE64` | Signing key file, in base64 (GitHub Actions only) |
| `LIMIAR_KEYSTORE_PASSWORD` | Password of the signing key, alias `limiar` |
| `LIMIAR_SUPABASE_URL` | Supabase project address |
| `LIMIAR_SUPABASE_KEY` | Supabase **publishable** key. Never use the secret key |

- **On GitHub:** Settings > Secrets and variables > Actions. The **Release** workflow tests, signs and publishes both apps.
- **On your computer:** copy `android/secrets.example.properties` to `secrets.properties` in `android` and in `rumo`, and put the key in `limiar.keystore` in both. Git ignores these files.

The Supabase address and publishable key end up inside the published apps, where anyone can read them. The database rules are what protect the data.

## Status

- Automated tests pass, the watch faces pass Google's format validator and the mask firmware compiles.
- Tarot, runes and pendulum are random draws. Astrology, angels and spirits show what traditional books say, without promised results.
- **Still being tested on real devices.** Not yet verified: the latest Rumo version on a watch, a built mask, and whether Limiar increases lucid dreams.

## Credits

Sources and licenses are listed in [Rumo](rumo/README.md#credits) and in the [research notes](docs/research.md). REM detector data: [sleep-accel](https://physionet.org/content/sleep-accel/1.0.0/), Walch et al., ODC-By.

## License

Copyright 2026 murilonerdx. Free for noncommercial use, with credit. **Selling it is not allowed.** See [copyright and use](NOTICE.md) and the [license](LICENSE.md).
