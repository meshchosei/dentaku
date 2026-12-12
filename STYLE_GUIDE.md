# dentaku – Style Guide

Verbindliche Gestaltungsregeln. Den technischen Ablauf für Build und Release beschreibt `CLAUDE.md`.

## 1. Grundsätze (Bauhaus)
- **Ruhig und geometrisch:** klare Flächen, kräftige Grundfarben, keine Verläufe und keine Schatten-Effekte.
- **Formen:** Ecken nur `RoundedCornerShape(2.dp)`, die einzige runde Form sind die Punkte von Logo und Matrix.
- **Ohne Rahmen:** Icons und Schalter haben keinen Rahmen und keinen Unterstrich. Aktiv heißt volle Deckkraft, inaktiv gedimmt.
- **Farbbedeutung:** Gelb heißt Löschen (AC/C), Blau heißt Rechenzeichen, Rot heißt Akzent (`+`) bzw. negativ, Fehler oder Subtraktion auf dem Bon.
- **Sprache:** Das Menü ist englisch. Zahlen im deutschen Format `1.234,56`.

## 2. Farben
| Rolle | Wert |
|---|---|
| Logo-Gelb / Blau / Rot / Grau | `#F2B705` / `#1D5BA6` / `#D62828` / `#3A3A3A` |
| Launcher-Icon-Hintergrund | `#121212` |
| Bon Creme / Schrift | `#F6F1E3` / `#1E1D1A` |
| Bon negativ auf Creme / auf Dunkel | `#C62828` / `#EF5350` |
| Untertitel `the calculator` hell / dunkel | `#D62828` / `#EF5350` |
| Matrix-Grün (Display-Doppeltipp) | `#00E676` |

- **Paletten** (`PaletteId`): Bauhaus Classic, Warm Paper, High Contrast, Monochrome, jeweils hell und dunkel.
- **Menü-Kopf** (`drawerHeader`): dezent dunkler als die Menüfläche, nie rein schwarz.

## 3. Titel-Signet
- **Aufbau:**
  - 3×3-Punktlogo, das in der App keinen Hintergrund hat.
  - `dentaku` in SemiBold.
  - Darunter `the calculator` in Rot; der Buchstabenabstand wird gemessen, damit es exakt so breit ist wie `dentaku` (`TitleFit`).
  - Daneben `+` aus einem gelben senkrechten und einem blauen waagerechten Balken, sowie `−` in Rot.
- **Größen:** Im Menü-Kopf gilt `SignetSize.Drawer` (Titel 26 sp, Abstand zum Signet 8 dp). In der Kopfzeile gilt `SignetSize.TopBar`, also Faktor 0,7.
- **Logo-Raster:** Linke Spalte Gelb/Grau/Grau, mittlere Spalte dreimal Grau, rechte Spalte Blau/Blau/Rot.

## 4. Kopfzeile & Bon
- **Kopfzeile:** links das Titel-Signet (ein Tipp öffnet das Menü), rechts genau drei Icons: Vorschub ↑, Kopieren, Schere. Auf Android steht davor ein viertes, das Drucker-Symbol im Linienstil (`PrinterIcon`, gezeichnet: Papierfach, Gehäuse, Bon mit zwei Zeilen; Strich 1,8/24). Während des Drucks ist es gedimmt (`0.28f`).
- **Drucker-Menü** (`PrinterDialog`, langer Druck aufs Drucker-Symbol): rahmenlos, Ecken `2.dp`, Fläche `surface`. Die Schwärzung `Light | Normal | Dark` wird wie im Seitenmenü gewählt (aktiv fett, inaktiv `0.28f`). Darunter die Aktionen *Print tape*, *Test print* und *Forget* (während des Drucks gedimmt), dann die Suche. Die kurze Statusmeldung steht dezent am unteren Bon-Rand.
- **Gedruckter Bon** (`ReceiptRenderer`, 384 px, 1 Bit): Kopf mit Punktlogo (Farbpunkte voll, graue Punkte als Ring) und `+ −`, darunter `DENTAKU · RECHENSTREIFEN`, Datum und eine Doppellinie (5 px + 1 px). Die Zeilen sind 5×7-Punktmatrix in Skalierung 4 (3-px-Punkte mit 1 px Lücke), Zahlen rechtsbündig, Ergebnisse fett unter einem 3-px-Strich. Unten kommen die gespiegelte Doppellinie, `Copyleft 🄯 2026 AHGH` und 24 leere Vorschubzeilen.
- **Bon:**
  - Abrisskante oben, Monospace-Schrift.
  - Ergebniszeilen fett mit einer Linie darüber.
  - **Rote Zeile** komplett, inklusive `−`: bei negativem Wert, bei Subtraktion (`−`, `M−`) und bei Fehlern.
  - Ein Doppeltipp wechselt das Papier. Beim ersten Start erscheint einmalig der Hinweis „Double-tap tape to switch paper color“.
  - Vorschub fügt eine Leerzeile ein: per Icon oder per Wisch nach oben am Ende des Bons (56 dp je Zeile, höchstens 3 pro Geste).

## 5. Display & Tastenfeld
- **Display:** eigene 5×7-Punktmatrix mit dezenten inaktiven Punkten.
  - Komma und Punkt sind 2 Punkte breit.
  - Rechtsbündig, mindestens 10 Zeichenpositionen, lange Zahlen werden verkleinert.
  - Links kleine Matrix-Anzeigen für `M` und das Rechenzeichen.
- **Tastenfeld:** gleichmäßiges 5-Spalten-Raster, darüber die schmale Speicherreihe `MC MR M− M+`.
  ```
  AC  C   ⌫   %   ÷
  π   7   8   9   ×
  √   4   5   6   −
  +/− 1   2   3   =
  00  0   ,   [ + ]
  ```

## 6. Seitenmenü
- **Kopf:** Titel-Signet auf der dunkleren Kopffläche, darunter genau ein Trennstrich. Ein Klick auf den Kopf schließt das Menü.
- **About:** Version, Kurzbeschreibung, Datenschutz und Open-Source-Hinweise, einschließlich GPL-3.0.
- **Unten, ohne Trennstrich:**
  - Zwei rahmenlose Auswahlzeilen: Nachkommastellen `F 0 2 3 4` und Rundung `5/4 ↑ ↓`. Aktiv voll deckend und fett, inaktiv `0.28f`.
  - Light, Dark und Ton als rahmenlose Icons.
  - Darunter mit halbem Abstand vier dreifarbige Paletten-Balken: `height = 5.dp`, je `weight(1f)`, `spacedBy(10.dp)`, aktiv `alpha 1f`, inaktiv `0.28f`.
  - Ganz unten rechtsbündig `🄯2026 AHGH`.

## 7. Töne
Synthetisiert über `AudioTrack` `MODE_STATIC`, ohne Audiodateien:
- **Tastenklick:** etwa 15 ms.
- **Papiervorschub:** etwa 90 ms, tief.
- **Papier-Abriss:** etwa 165 ms, hell, nur bei der Schere.

Der Ton-Schalter und der Lautlosmodus des Telefons haben immer Vorrang.

## 8. Linux-Desktop
- **Design:** dieselbe Oberfläche wie auf Android (`CalculatorUi`), keine eigenen Desktop-Varianten.
- **Fenster:** hochkant 420 × 860 dp, frei skalierbar, Mindestgröße 380 × 820, damit das Seitenmenü ohne Scrollen passt. Das Fenster-Icon ist das 3×3-Punktlogo auf Anthrazit.
- **Bedienung:** Doppelklick entspricht dem Doppeltipp. Mausrad am Bon-Ende schiebt Papier vor. Die Tastatur bedient alle Rechentasten, Esc schließt zuerst das Menü.

