# Rumo

[Project home](../README.md) · [How to install](../docs/INSTALL.md) · [Como instalar](../docs/INSTALAR.md)

![Rumo on the watch](../docs/images/en/rumowatch.jpg)

A configurable everyday companion for Wear OS watches and Android phones. The interface follows the device language: Portuguese when the phone or watch is set to Portuguese, English in any other case. Holidays in the work clock are Brazil's national ones.

The watch app is standalone: home screen with the live sky, round menu, all settings, location, alerts, walking directions and SOS on the wrist. The phone app is optional and adds the 3D map and continuous theft protection.

The sky is computed on each device from its location. When the watch opens the app, it asks the phone for its latest location over the Wear OS connection (usually Bluetooth) and uses whichever position is newer, its own or the phone's. Without a phone it uses its own GPS or a chosen city.

There are two editions built from the same code:

- **completo** (`app.rumo`): everything below.
- **astral** (`app.rumo.astral`, "Rumo Astral"): the public edition, with only the sky, magic, rituals and compass tools. It has no internet permission and asks only for approximate location. The store listing and privacy policy are in `loja/`.

| Tool | Phone | Watch |
| --- | --- | --- |
| Compass to east, sunrise or any bearing (true north) | yes | yes |
| Moon phase, signs, sunrise, sunset and planetary hours, computed offline | yes | summary |
| Live sky chart: traditional, tropical or sidereal (Lahiri), with dignities, aspects and houses | yes | yes |
| Magic panel: planet of the day and hour, Moon sign, void of course, 28 lunar mansions and correspondences | yes | yes |
| Birth chart | yes, with today's contacts | yes |
| Work clock, balance, payday, holidays and vacation | yes | clock in and out |
| Nearby subway, food, pharmacies and more, with walking route | 3D map | radar with streets, route drawn on it, a buzz before each turn |
| Ritual dates (tradition only, no promised results) | yes | yes |
| SOS with encrypted live location | yes | yes, without the phone, when the watch has internet |
| Theft protection, daily path | yes | ring the phone |
| Ritual mode with a candle, best moment, tarot, runes and pendulum, diary | candle, tarot, diary | yes |
| All 78 tarot cards with art, meanings and spreads (cards drawn on the watch show up here) | yes | draw, art and meaning |
| 72 angels and 72 Goetia spirits, with their place in the sky right now | yes | no |
| Eclipses until 2045 and pointing at planets | alerts only | yes |
| Alerts: eclipses, retrograde stations, void of course Moon, transits to the birth chart | yes | yes |
| Tiles, complications, a digital and an analog watch face | no | yes |

## Layout

- `nucleo/`: plain Kotlin rules (sky, work clock, places, encryption) and their tests
- `comum/`: code shared by both apps
- `edicao/`: what differs between the two editions
- `celular/`, `relogio/`: phone and watch apps
- `mostrador/`: watch face in Watch Face Format, resources only, Wear OS 4 or newer
- `ponteiros/`: standalone analog watch face (`app.rumo.ponteiros`), customizable on the watch, no permissions, works without the Rumo app. `python3 gera.py` writes the face definition; `PonteirosTest` draws the art
- `mapa/`: analog watch face (`app.rumo.mapa`) with the signs and the planets around the dial. The formulas live in `gera.py`, so the Moon and the planets work without the app (within 3 degrees; the Moon assumes Brasilia time and can be off by up to about 8 degrees elsewhere). `MapaTest` checks them against the app and draws the art
- `servidor/`: SQL for the location server and its tests
- `../install/`: Windows installer for Rumo and Limiar

## Watch faces

![Rumo Ponteiros](../docs/images/en/faces.jpg)

**Rumo Ponteiros** has 7 colors, 4 backgrounds, 3 hand styles, 3 hour styles, the Moon, a second hand and 3 circles for any data. Everything is changed on the watch.

## Build and test

```
gradle :nucleo:test :celular:testCompletoReleaseUnitTest :relogio:testCompletoReleaseUnitTest
gradle :celular:testAstralReleaseUnitTest :relogio:testAstralReleaseUnitTest
gradle :relogio:testCompletoDebugUnitTest                              # also draws the tiles
gradle :celular:assembleRelease :relogio:assembleRelease :mostrador:assembleRelease :ponteiros:assembleRelease :mapa:assembleRelease               # APKs of both editions
gradle :celular:bundleAstralRelease :relogio:bundleAstralRelease       # Google Play
servidor/testar.sh   # needs a local PostgreSQL
```

Keys come from environment variables or an ignored `secrets.properties`: `LIMIAR_KEYSTORE_PASSWORD`, `LIMIAR_SUPABASE_URL` and `LIMIAR_SUPABASE_KEY` (publishable key only). Put the keystore at `limiar.keystore`, also ignored. Without them the apps still build, unsigned and without live location. The live location also needs `servidor/rumo.sql` applied to the database.

## Privacy

Live location is off by default. Positions are encrypted on the device with AES-GCM, using a key derived from a 26 character code that never leaves it. The server deletes points after 48 hours. A notification stays visible while location is in use. The watch sends its position only while SOS is on. The daily path stays on the phone for 30 days.

The diary stays on the watch. Dictation uses the speech service of the watch.

To load the map and find places, the app requests map tiles for the surrounding area. Walking routes send the start and end points to the routing service, and place names use the system geocoder.

## Limits

- SOS needs internet on the watch: Wi-Fi, LTE or a phone nearby. Without it, positions wait in a queue. It does not replace emergency services.
- Solar eclipse visibility is calculated for the 27 Brazilian capitals and used within 300 km of them.
- Tarot, runes and pendulum are random draws.
- Angels and spirits show what the old books say. The app never speaks for them. Tables of decans and hours differ between authors.
- Live location stops if the phone is off, offline or the app is removed. Use Google's Find Hub as well.
- How busy a place is comes from Google Maps, opened from the app.
- Only national Brazilian holidays are included. The work clock is a personal record.

## Credits

Map: OpenFreeMap, OpenMapTiles and OpenStreetMap contributors. Walking routes: OSRM hosted by FOSSGIS. Ritual correspondences: *The Key of Solomon*, ed. Mathers, book I, chapters 2 and 18. Lunar mansions and correspondences: Agrippa, *Three Books of Occult Philosophy*. Planet positions: JPL approximate elements (Standish), within 0.2 degrees from 1930 to 2050 in the tests. Eclipse dates and types: Fred Espenak, NASA/GSFC; local visibility computed with PyEphem. Symbols: outlines from DejaVu Sans. Tarot art: Pamela Colman Smith, 1909, from Wikimedia Commons, public domain; meanings summarised from A. E. Waite, 1911. Angels: Papus, *La Cabbale*, 1903. Spirits: *Lemegeton, Goetia*, ed. Joseph Peterson. Decan attributions: Golden Dawn and Crowley, *777*.
