# dentaku – the calculator

An ad-free Bauhaus **tape calculator** for Android with a scrolling paper tape and a 5×7 dot-matrix display.
100 % offline – no internet, no tracking, no ads. The only permission is Bluetooth, for the optional receipt printer.

## Features
- **Paper tape:** every calculation is printed and scrolls along automatically. Tap a number to reuse it.
  - Negative entries and subtractions print in **red**, like the black/red ribbon of a real desk calculator.
  - Double-tap the tape to switch between dark and warm cream paper.
  - Feed blank lines with ↑ or by swiping up at the end of the tape.
  - Copy the whole tape as text, or cut it off with the scissors.
- **Dot-matrix display:** a 5×7 VFD look with small `M` and operator indicators. Double-tap it for classic matrix green.
- **Real desk-calculator logic:** chain calculation from left to right.
  - Percent: `200 + 19 %` = 238 (printed as `+ 19 % [38]`), `200 − 15 %` = 170, `200 × 15 %` = 30.
  - Also `π`, `√`, `MC MR M− M+`, `00`, `+/−`, `⌫`, `C`, `AC`.
  - 34-digit internal precision, German number format (`1.234,56`).
  - Classic decimal and rounding switches: `F` (floating), `0`, `2`, `3`, `4` decimals, and `5/4`, `↑`, `↓` rounding.
- **Sound:** synthesized key click, paper feed and paper tear, generated in the app with no audio files. Mute it in the menu; the app also stays silent when the phone is in silent or vibrate mode.
- **Bluetooth LE receipt printer (Android, new in 1.2.0):** print the whole tape as a real paper receipt.
  - **Supported right now:** the `MKW01` / `MXW01` mini thermal printer and identical 57 mm models (384 px print width). Other printers are not supported yet.
  - The receipt is printed in one go: header, every tape line close together, footer and one tear-off feed at the end.
  - Tap the printer icon: the first time it searches for the printer and remembers it; after that every tap prints the tape at once.
  - Long-press the icon for the printer menu: driver profile (*Auto* or *MKW01 · MXW01*), density *Light / Normal / Dark*, test print, search again or forget the printer.
  - Bluetooth permission is only requested when you first tap the printer icon. On Android 8–11, searching also needs location access (an Android rule for Bluetooth scans). Nothing goes to the internet.
  - **For developers:** printers plug in through the `ThermalPrinterDriver` interface. A new model needs one driver class registered in `PrinterDriverRegistry`; the UI and the receipt renderer stay the same. Header and footer graphics are replaceable too (`ReceiptHeader` / `ReceiptFooter`, e.g. text or your own image), in code, not in the app menu.
- **Themes:** Light/Dark and four colour schemes (Bauhaus Classic, Warm Paper, High Contrast, Monochrome).

## Install
Current version: **1.2.0**. Download `dentaku-v1.2.0-release.apk` from the [latest release](../../releases/latest) and check its SHA-256 checksum.
Requires Android 8.0 (API 26) or newer.

## Linux desktop
dentaku also runs as a native Linux desktop app with the same design and features, except the Bluetooth printer (Android only). It is built with Compose for Desktop and includes its own Java runtime.
- **Keyboard and numeric keypad:** `0–9`, `,` or `.`, `+ - * /`, `%`, Enter for `=`, Backspace for `⌫`, Delete for `C`, Escape for `AC`.
- **Paper feed** with the mouse wheel at the end of the tape.
- **Install (Debian/Ubuntu):** `sudo apt install ./dentaku_1.2.0_amd64.deb`. This installs to `/opt/dentaku`, adds the `dentaku` command, and puts dentaku in the start menu under *Office*. Remove it with `sudo apt remove dentaku`.
- **Other distributions:** unpack `dentaku-linux-*.tar.gz` and run `./dentaku-linux/install.sh` to add a menu entry. Start it with `./dentaku-linux/bin/dentaku`.

## Build
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug assembleRelease
./gradlew :desktop:test :desktop:createReleaseDistributable   # Linux desktop
```
Release signing reads `keystore.properties` (not part of the repository). Without it, the release APK is signed with the debug key.

## Privacy
See [PRIVACY.md](PRIVACY.md): there is no network access and no data collection; settings stay on the device.

## License
🄯2026 AHGH – licensed under the [GNU General Public License v3.0](LICENSE) (GPL-3.0).
Built with Kotlin, Jetpack Compose, AndroidX and Material Icons (© The Android Open Source Project / Google, Apache License 2.0).
