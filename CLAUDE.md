# dentaku – Projektvorgaben

Werbefreier Bauhaus-Tischrechner mit Papierbon. Kotlin + Jetpack Compose, komplett offline.
Eigenständiges Projekt – **nicht** Teil des meshchosei-Repos.

## Identität & Version
- App-Name `dentaku` (`res/values/strings.xml`), keine Übersetzungsdateien; das Menü ist englisch.
- Veröffentlicht sind v1.0 und **`1.1`** (aktuell: `versionCode = 2`, `versionName = "1.1"`). Die Version erst für die nächste Veröffentlichung erhöhen und nur nach ausdrücklicher Push-Freigabe veröffentlichen. Der About-Bereich zeigt die Version aus `BuildConfig`, `VersionTest` prüft sie.
- `applicationId = "de.ahgh.dentaku"` (Paket `de.ahgh.dentaku`, Debug: `.debug`; pseudonym, keine Klarnamen), `minSdk 26`, `targetSdk/compileSdk 35`.
- **Null Berechtigungen**: kein Internet, kein Tracking, keine Werbung. Nach jedem Build mit `aapt2 dump badging` prüfen. Erlaubt ist nur die interne androidx-Berechtigung `…DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

## Design (Bauhaus)
- **Kein Rahmen und kein Unterstrich** um Icons und Schalter. Aktiv heißt volle Deckkraft, inaktiv gedimmt. Ecken nur `RoundedCornerShape(2.dp)`.
- **Kopfzeile:** links das komplette Titel-Signet aus dem Menü-Kopf (`TitleSignet`, Größe `SignetSize.TopBar`, also Faktor 0,7 von `SignetSize.Drawer`): Punktlogo, `dentaku` mit rotem `the calculator` und `+ −`. Ein Tipp darauf öffnet das Menü. Rechts nur drei Icons: `ArrowUpward` (Papiervorschub), `ContentCopy` (Bon kopieren) und `ContentCut` (Bon abschneiden). Kein „BON“-Text, kein Hinweistext im leeren Bon.
- **Seitenmenü** (Tipp aufs Logo oder Wisch von links):
  - Oben: About mit Version, „Ad-free Bauhaus tape calculator with dot-matrix display“, „100% offline – no tracking, no ads, no permissions“ und den Open-Source-Hinweisen.
  - Unten, direkt über den Icons, zwei rahmenlose Auswahlzeilen (aktiv `alpha 1f` und fett, inaktiv `0.28f`, keine Kästen):
    - **Nachkommastellen:** `F` (Standard) | `0` | `2` | `3` | `4`.
    - **Rundung:** `5/4` (Standard) | `↑` | `↓`.
    - Beide werden gespeichert (`decimals`, `rounding`).
  - Unten nebeneinander: Tag- und Nacht-Icon (`LightMode`/`DarkMode`) und Ton-Icon (`VolumeUp`/`VolumeOff`).
  - Darunter die **4 dreifarbigen waagerechten Paletten-Balken**: `height = 5.dp`, je `Modifier.weight(1f)`, `Arrangement.spacedBy(10.dp)` über die gesamte Menübreite. Drei gleich breite Segmente ohne Lücke (clearKey | opKey | equalsKey). Aktiv `alpha = 1f`, inaktiv `alpha = 0.28f`. Keine Überschrift, keine Namen sichtbar; der Name steht nur in der TalkBack-Beschreibung.
  - Abstand Icon-Zeile → Balken ist halbiert: sichtbar etwa 16 dp statt 33 dp (kein Spacing in der Spalte, `PALETTE_TOP_PAD = 5.dp`).
  - Ein Klick auf den Menü-Kopf (Logo oben links) schließt das Menü wieder, ebenso ein Klick daneben oder Esc auf dem Desktop.
  - Ganz unten exakt `🄯2026 AHGH`, ohne Leerzeichen, **rechtsbündig** (`Modifier.fillMaxWidth()`, `textAlign = TextAlign.End`). Der Abstand Balken → Fußzeile ist halbiert auf etwa 12 dp (`PALETTE_BOTTOM_PAD`).
  - Nur **ein** Trennstrich (`HorizontalDivider`) unter dem Menü-Kopf, kein Trennstrich über dem unteren Bereich.
  - Menü-Kopf: Punktlogo, daneben `dentaku` (26 sp, SemiBold) und darunter `the calculator` in Bauhaus-Rot (hell `#D62828`, dunkel `#EF5350`). Dessen `letterSpacing` wird gemessen (`TitleFit`), damit er exakt so breit ist wie `dentaku`. Mit 8 dp Abstand (halbiert) rechts daneben ein geometrisches Signet: `+` (senkrecht Gelb `#F2B705`, waagerecht Blau `#1D5BA6`) und `−` in Rot `#D62828`. Kein dreifarbiger Balken unter dem Titel.
  - Der Menü-Kopf über dem Trennstrich hat eine eigene, dezent dunklere Fläche `Palette.drawerHeader` (nie rein schwarz), die bis unter die Statusleiste reicht. Bauhaus Classic: hell `#E3DFD5`, dunkel `#161616` statt Menü-Grau `#1B1B1A`.
- **Paletten** (`PaletteId`): Bauhaus Classic, Warm Paper, High Contrast, Monochrome, jeweils hell und dunkel (`paletteFor`).
- **Einstellungen** werden dauerhaft in SharedPreferences gespeichert (`SettingsRepository`): Theme, Ton (Standard an), Palette, Papierfarbe.
- **Tastenfeld:** gleichmäßiges 5-Spalten-Raster (`KeypadLayout`). Die schmale Speicherreihe `MC MR M− M+` steht oben.
  ```
  AC  C   ⌫   %   ÷
  π   7   8   9   ×
  √   4   5   6   −
  +/− 1   2   3   =
  00  0   ,   [ + ]      (+ 2 Spalten breit, rot)
  ```
  AC und C gelb, Rechenzeichen und `=` blau.
- **Display-Doppeltipp:** schaltet die Leuchtpunkte auf VFD-/Matrix-Grün `#00E676` und wieder zurück (`AppSettings.displayGreen`, Schlüssel `display_green`). Fehler bleiben in der Akzentfarbe.
- **Display:** eigene 5×7-Punktmatrix (`DotMatrixFont`, `DotMatrixDisplay.kt`) mit dezenten inaktiven Punkten. Links kleine Matrix-Anzeigen für `M` und das aktive Rechenzeichen. Bei langen Zahlen (bis 15 Stellen) skaliert sie automatisch.
- **Bon:**
  - Ein Doppeltipp schaltet das Papier um zwischen Creme `#F6F1E3` mit Schrift `#1E1D1A` und dunklem Papier.
  - **Rote Zeilen** (`TapeStyle.isRedLine`) sind negative Werte (Eingabe, Zwischen- oder Endergebnis), Subtraktionen (`−`, `M−`) und Fehler. Rot ist dann die **ganze** Zeile inklusive `−`: `#C62828` auf Creme, `#EF5350` auf Dunkel.
  - **Einmaliger Start-Hinweis:** `Double-tap tape to switch paper color` steht dezent mittig auf dem leeren Bon, solange `hasSeenTapeHint == false` (SharedPreferences, Schlüssel `has_seen_tape_hint`). Der erste Doppeltipp setzt ihn dauerhaft auf `true` (`AppSettings.togglePaper`), danach erscheint der Hinweis nie wieder, auch nicht nach Schere oder Neustart.
  - **Papiervorschub (Line Feed):** Das Feed-Icon oder ein Wisch nach oben am Bon-Ende hängt eine Leerzeile an (`CalcEngine.feed`, `TapeLine.isFeed`) und spielt den Vorschub-Ton. Die Rechnung bleibt unberührt. Beim Wisch löst jede 56 dp Überzug eine Zeile aus, höchstens 3 pro Geste (`FeedGesture`, NestedScroll). Beim Kopieren wird daraus eine leere Zeile.
  - Ein Tipp auf eine Zahl übernimmt den Wert. Neue Zeilen scrollen automatisch ins Bild.
- **Logo:** ein 3×3-Raster.
  - Linke Spalte: Gelb `#F2B705`, Grau, Grau.
  - Mittlere Spalte: dreimal Grau `#3A3A3A`.
  - Rechte Spalte: Blau `#1D5BA6`, Blau, Rot `#D62828`.
  - Es steckt in `BrailleLogoSpec`/`BrailleLogo` und im Launcher-Icon `ic_launcher`/`ic_launcher_round`.
  - Das Compose-Logo in Kopfzeile und Menü hat **keinen** Hintergrund, die 9 Punkte stehen transparent auf der Leiste. Nur das Launcher-Icon behält Anthrazit `#121212`.
- **Töne** werden über `AudioTrack` `MODE_STATIC` synthetisiert, ganz ohne Audiodateien (`SoundSynth`, `CalculatorSoundEngine`):
  - Tastenklick bei jedem Tastendruck, etwa 15 ms.
  - Papiervorschub bei jeder gedruckten Zeile, etwa 90 ms.
  - Papier-Abriss `playPaperTear()` nur beim Scheren-Icon, etwa 165 ms: hochpass- (2,5 kHz) und bandpassgefiltertes (5,5 kHz) Rauschen, Faserkörner mit beschleunigendem „Ratsch“, sauberes Ausklingen. Es ist hörbar heller als das tiefpassgefilterte Vorschub-Rattern, Test über `SoundSynth.brightness`.
  - Sie gehorchen dem Ton-Schalter und bleiben im Lautlos- und Vibrationsmodus still.

## Lizenz & Dokumente
- Lizenz GPL-3.0 (`LICENSE`), Fußzeile `🄯2026 AHGH`. Im About-Bereich steht unter OPEN SOURCE „Licensed under the GNU General Public License v3.0 (GPL-3.0).“
- `README.md` (englisch), `PRIVACY.md`, `STYLE_GUIDE.md` (Gestaltungsregeln). Bei Designänderungen den STYLE_GUIDE mitpflegen.
- Projektseite über GitHub Pages (Branch `main`, Pfad `/`): `https://meshchosei.github.io/dentaku/`. Dazu gehören `index.html` (eigenständig, keine CDNs oder Tracker), `sitemap.xml`, `robots.txt` und `.nojekyll`.
- GitHub: `meshchosei/dentaku`. Commits als `AHGH <178297952+meshchosei@users.noreply.github.com>`. Erst nach ausdrücklicher Freigabe pushen.

## Linux-Desktop (`:desktop`, Compose for Desktop 1.6.11)
- **Gemeinsamer Code:** `:desktop` kompiliert die Quellen aus `app/src/main/java` mit. Ausgeschlossen sind nur die Android-Teile: `MainActivity`, `CalcViewModel`, `AudioTrackPlayer`, `SharedPrefsStore` und `ui/CalculatorScreen.kt`.
  - Logik und Zustand liegen in `CalculatorController`, die komplette Oberfläche in `ui/CalculatorUi.kt`. Beide gelten für **beide** Plattformen.
  - Neuer gemeinsamer Code darf deshalb **keine** Android-APIs verwenden. Android-Spezifisches gehört in die Hüllen `CalcViewModel` bzw. `CalculatorScreen` (Toast, Haptik, Zurück-Taste).
- **Desktop-Teile** in `desktop/src/main/kotlin`:
  - Kopfzeile auf dem Desktop: schlichter Menü-Button `≡` (drei Linien in Schriftfarbe, öffnet und schließt das Menü) statt des 3×3-Farblogos (`CalculatorUi(menuButton = true)`), weil die Titelleiste das Logo als Fenster-Icon zeigt. Android behält das Logo.
  - `Main.kt`: Fenster 420 × 860, Minimum 380 × 820, Icon `LogoPainter`. Damit passt das Seitenmenü ohne Scrollen.
  - `DesktopKeyMap`: `0–9`, `,`/`.`, `+ - * /`, `%`, Enter/`=`, Backspace = ⌫, Entf = C, Esc = Menü schließen, sonst AC.
  - `JavaSoundPlayer` (`javax.sound` `Clip`).
  - `PropertiesStore`: `~/.config/dentaku/settings.properties`.
  - `BuildConfig.VERSION_NAME` wird aus `app/build.gradle.kts` generiert.
- **Mausrad bzw. Touchpad am Bon-Ende** löst wie der Wisch einen Papiervorschub aus (`FeedGesture`, eine neue Geste nach 350 ms Pause).
- **Tests:** `./gradlew :desktop:test`. Darin rendert `ScreenshotTest` die Oberfläche offscreen nach `desktop/build/screenshots/` – auf dem AWT-Thread, sonst Deadlock.
- **Linux-Bundle bauen:** `./gradlew :desktop:createReleaseDistributable`. Das ist ein app-image mit eigener Java-Laufzeit, mit ProGuard 7.4.2 verkleinert. Optimierung ist **aus**, weil sie mit Compose zu einem VerifyError führt.
  ```bash
  rm -rf /mnt/bunker/dentaku-linux && mkdir -p /mnt/bunker/dentaku-linux
  cp -rL desktop/build/compose/binaries/main-release/app/dentaku/. /mnt/bunker/dentaku-linux/
  cp desktop/packaging/{dentaku.desktop.in,install.sh} LICENSE /mnt/bunker/dentaku-linux/
  (cd /mnt/bunker && tar -czf dentaku-linux-v<VERSION>.tar.gz dentaku-linux)
  /mnt/bunker/dentaku-linux/install.sh   # Starter in ~/.local/share/applications
  ```
- **Debian-Paket** `dentaku_<VERSION>_amd64.deb`: `desktop/packaging/build-deb.sh` (Ziel standardmäßig `/mnt/bunker`), nach `createReleaseDistributable`. Inhalt:
  - `/opt/dentaku` mit eigener Java-Laufzeit.
  - Symlink `/usr/bin/dentaku`.
  - Icons unter `/usr/share/icons/hicolor/{256x256,scalable}/apps/dentaku.{png,svg}`.
  - `/usr/share/applications/dentaku.desktop` mit `Categories=Office;Calculator;`, also im Startmenü unter „Büro“.
  - Vorlagen: `desktop/packaging/{control.in,dentaku.desktop,copyright}`.
  - `Depends` nur auf Standard-X11-, Font- und ALSA-Bibliotheken.
- Mit installiertem `.deb` keinen zusätzlichen Test-Eintrag in `~/.local/share/applications/` anlegen (doppelte Menüeinträge).
- Das Linux-Bundle und das `.deb` werden erst nach ausdrücklicher Freigabe auf GitHub veröffentlicht.

## Rechenwerk
- `engine/CalcEngine.kt` ist rein funktional (BigDecimal, 34 Stellen) und rechnet wie ein Tischrechner von links nach rechts.
- **Prozent:** `200 + 19 %` = 238, gedruckt als `+ 19 % [38]`. `200 − 15 %` = 170. `200 × 15 %` = 30. `30 ÷ 15 %` = 200.
- π, √ (eigenes Newton-Verfahren), MC/MR/M+/M−. AC löscht die Rechnung, Speicher und Bon bleiben.
- **Nachkommastellen/Rundung** (`NumberMode`, `Rounding`):
  - Bei `F` bleibt alles wie bisher, also volle Genauigkeit und die Rundungsart wirkt nicht.
  - Bei 0/2/3/4 werden **berechnete** Werte gerundet: Ergebnisse, Zwischenergebnisse, Prozentbetrag und √. Gerundet wird mit `HALF_UP` (5/4), `UP` (↑, vom Nullpunkt weg) oder `DOWN` (↓, zum Nullpunkt hin).
  - Mit dem gerundeten Wert wird weitergerechnet: `1 ÷ 3 = × 3 =` ergibt `0,99`.
  - Display und Bon zeigen dann genau so viele Stellen (`5,00`). Getippte Zahlen erscheinen wie getippt.
  - Bereits Gedrucktes bleibt beim Umstellen unverändert (`TapeLine.valueMode`/`extraMode`).
- **Zahlenformat** deutsch: `1.234,56`, höchstens 10 Nachkommastellen, ab 10¹⁵ als `E`-Schreibweise.

## Arbeitsablauf nach jeder Code-Änderung
```bash
./gradlew --offline testDebugUnitTest          # alle Tests müssen grün sein
./gradlew --offline assembleDebug assembleRelease
cp app/build/outputs/apk/debug/app-debug.apk       /mnt/bunker/dentaku-v1.1.apk
cp app/build/outputs/apk/release/app-release.apk   /mnt/bunker/dentaku-v1.1-release.apk
~/android-sdk/build-tools/34.0.0/apksigner verify --print-certs /mnt/bunker/dentaku-v1.1-release.apk
```
- Das Release wird über `keystore.properties` signiert (in `.gitignore`). Der Keystore liegt in `~/tischrechner-dev/dentaku-release.jks`, CN=dentaku, O=AHGH. **Niemals committen und niemals verlieren.**
- Neue Logik kommt als reine, testbare Kotlin-Objekte (Muster: `KeypadLayout`, `TapeStyle`, `DotMatrixFont`, `SoundSynth`) mit Unit-Tests unter `app/src/test`.
