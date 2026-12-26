# patro

## Radio

Open News → Radio and choose a station. Playback starts on demand in a Media3 session. The service keeps playing when the radio screen closes. Use the notification to pause or return to the player, or tap the square Stop button in the player to clear the station.

### Directory maintenance

- Run `python3 tools/import_radio.py` from the repository root to refresh Nepal station metadata from [Hamro Patro](https://www.hamropatro.com/en/radio) and [Niguro](https://www.niguro.com/radio). The importer reads directory HTML only. Review changes to station IDs, province order, endpoints and the generated HTTP host list before shipping.
- `app/src/main/assets/radio_extra.tsv` contains Classic FM and ten Indian stations. These entries are maintained separately using [Radio Browser](https://www.radio-browser.info/), Niguro and [Online Radio Box](https://onlineradiobox.com/in/). Each line contains a saved station ID and one or more tab-separated broadcast URLs. Re-run the importer after changing HTTP hosts.
- `./gradlew testDebugUnitTest assembleRelease` checks bundled metadata and builds the signed release when signing credentials are configured. The tests do not connect to broadcasts. Station availability and regional access can change.
