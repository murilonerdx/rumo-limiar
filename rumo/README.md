# Rumo

A configurable everyday companion for Wear OS watches and Android phones. The interface is in Brazilian Portuguese.

The watch app is standalone: home screen with the live sky, round menu, all settings, location and alerts on the wrist. The phone app is optional and adds the 3D map, the theft protection and SOS.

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
| Nearby subway, food, pharmacies and more on a 3D map, with walking route | yes | radar with streets |
| Ritual dates (tradition only, no promised results) | yes | yes |
| Live location for theft or loss, SOS, daily path | yes | SOS and ring the phone, only with the phone app |

## Layout

- `nucleo/`: plain Kotlin rules (sky, work clock, places, encryption) and their tests
- `comum/`: code shared by both apps
- `edicao/`: what differs between the two editions
- `celular/`, `relogio/`: phone and watch apps
- `servidor/`: SQL for the location server and its tests
- `install/`: Windows installer scripts (`install-watch.bat` for the watch alone)

## Build and test

```
gradle :nucleo:test :celular:testCompletoReleaseUnitTest :relogio:testCompletoReleaseUnitTest
gradle :celular:testAstralReleaseUnitTest :relogio:testAstralReleaseUnitTest
gradle :celular:assembleRelease :relogio:assembleRelease               # APKs of both editions
gradle :celular:bundleAstralRelease :relogio:bundleAstralRelease       # Google Play
servidor/testar.sh   # needs a local PostgreSQL
```

Keys come from environment variables or an ignored `secrets.properties`: `LIMIAR_KEYSTORE_PASSWORD`, `LIMIAR_SUPABASE_URL` and `LIMIAR_SUPABASE_KEY` (publishable key only). Put the keystore at `limiar.keystore`, also ignored. Without them the apps still build, unsigned and without live location. The live location also needs `servidor/rumo.sql` applied to the database.

## Privacy

Live location is off by default. Positions are encrypted on the phone with AES-GCM, using a key derived from a 26 character code that never leaves it. The server deletes points after 48 hours. A notification stays visible while location is in use. The daily path stays on the phone for 30 days.

To load the map and find places, the app requests map tiles for the surrounding area. Walking routes send the start and end points to the routing service, and place names use the system geocoder.

## Limits

- Live location stops if the phone is off, offline or the app is removed. Use Google's Find Hub as well.
- How busy a place is comes from Google Maps, opened from the app.
- Only national Brazilian holidays are included. The work clock is a personal record.

## Credits

Map: OpenFreeMap, OpenMapTiles and OpenStreetMap contributors. Walking routes: OSRM hosted by FOSSGIS. Ritual correspondences: *The Key of Solomon*, ed. Mathers, book I, chapters 2 and 18. Lunar mansions and correspondences: Agrippa, *Three Books of Occult Philosophy*. Planet positions: JPL approximate elements (Standish), within 0.2 degrees from 1930 to 2050 in the tests. Symbols: outlines from DejaVu Sans.
