# Privacy Policy – dentaku

**Short version: dentaku works 100 % offline. It collects nothing, sends nothing to the internet and only asks for Bluetooth when you use the receipt printer.**

- **No internet:** the app has no internet permission. It technically cannot send data to any server.
- **Bluetooth (optional, Android only):** only used to print the tape on a nearby `MXW01`/`MKW01` thermal printer. The permission is requested the first time you tap the printer icon, never at start-up.
  - Android 12 and newer: *Nearby devices* (`BLUETOOTH_SCAN` with `neverForLocation`, `BLUETOOTH_CONNECT`).
  - Android 8–11: Bluetooth scans require the *location* permission by Android rules. dentaku never reads your location.
  - The tape is sent only to the printer you selected. Its Bluetooth address and your density choice are kept in the app's private storage.
- **No tracking, no ads, no analytics:** there are no third-party SDKs, no advertising and no crash reporting.
- **What stays on your device:** only your settings, kept in the app's private storage:
  - light/dark mode, sound on/off, colour scheme, paper colour, matrix green;
  - whether the one-time tape hint has been shown.
- **Calculations and the paper tape** exist only in memory while the app runs. They are never saved to storage or sent anywhere.
- **Clipboard:** only when you tap *Copy tape* is the tape text placed on the system clipboard.
- **Backups:** Android cloud backup is disabled for this app (`allowBackup="false"`).
- **Deleting your data:** uninstalling the app, or clearing its storage, removes all settings.

Questions: please open an issue in this repository.
