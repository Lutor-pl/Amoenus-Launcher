# Amoenus Launcher

![Amoenus Launcher](branding/(amoenus-0.12-interface.png)

Schlanker Launcher für Android TV (getestet für Xiaomi Mi Box), geschrieben in Kotlin mit Jetpack Compose for TV.

## Funktionen
- Startseite mit Uhr, Datum und einer **Favoritenleiste mit 6 Kacheln**: 5 Favoriten + „Alle Apps“
- YouTube liegt beim ersten Start auf Platz 1
- „Alle Apps“ als Raster; App-Menü per langem OK-Druck oder Menü-Taste (anheften, verschieben, ausblenden, App-Info, deinstallieren)
- Hintergründe, darunter „Polarlicht“ (gezeichnet, kein Bild im Speicher)
- **Home-Taste:** eigene Bedienungshilfe „Amoenus Home-Taste“ für Boxen ohne Launcher-Auswahl
- Sparsam: APK unter 1 MB, App-Bilder werden 30 s nach dem Wechsel in den Hintergrund freigegeben

## Bauen
Voraussetzungen: JDK 17+, Android SDK (Platform 35).

```bash
./gradlew assembleRelease
```
Die APK liegt danach unter `app/build/outputs/apk/release/`. Der Release-Build ist derzeit mit dem Debug-Schlüssel signiert (nur zum Testen).

## Installieren auf der Mi Box
```bash
adb connect <IP-der-Box>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Home-Taste einrichten
Dauerhaft per ADB (empfohlen):
```bash
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity
```
Oder auf der Box: Einstellungen → Geräteeinstellungen → Bedienungshilfen → „Amoenus Home-Taste“ einschalten.
