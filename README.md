# Amoenus Launcher

![Amoenus Launcher – Startseite](screenshots/01-startseite.jpg)

Schlanker Launcher für Android TV (getestet für Xiaomi Mi Box), geschrieben in Kotlin mit Jetpack Compose for TV.

## Funktionen
- Startseite mit Uhr, Datum und einer **Favoritenleiste mit 6 Kacheln**: 5 Favoriten + „Alle Apps“
- YouTube liegt beim ersten Start auf Platz 1
- „Alle Apps“ als Raster; App-Menü per langem OK-Druck oder Menü-Taste (anheften, verschieben, ausblenden, App-Info, deinstallieren)
- Hintergründe, darunter „Polarlicht“ (gezeichnet, kein Bild im Speicher)
- **Home-Taste:** eigene Bedienungshilfe „Amoenus Home-Taste“ für Boxen ohne Launcher-Auswahl
- Sparsam: APK unter 1 MB, App-Bilder werden 30 s nach dem Wechsel in den Hintergrund freigegeben

## Screenshots

### Startseite
| Weiterschauen | Film |
|---|---|
| ![Weiterschauen](screenshots/02-weiterschauen.jpg) | ![Film](screenshots/03-weiterschauen-film.jpg) |

| Serie | Favoritenleiste |
|---|---|
| ![Serie](screenshots/04-weiterschauen-serie.jpg) | ![Favoritenleiste](screenshots/05-startseite-favoriten.jpg) |

### Apps & Einstellungen
| Alle Apps | Einstellungen |
|---|---|
| ![Alle Apps](screenshots/06-alle-apps.jpg) | ![Einstellungen](screenshots/07-einstellungen.jpg) |

| Interface | Apps-Design |
|---|---|
| ![Interface](screenshots/08-interface.jpg) | ![Apps-Design](screenshots/09-apps-design.jpg) |

| Favoriten-Anzahl | Wetter |
|---|---|
| ![Favoriten-Anzahl](screenshots/10-favoriten-anzahl.jpg) | ![Wetter](screenshots/11-wetter.jpg) |

### Hintergründe
| Bild auswählen | Eigene Bilder |
|---|---|
| ![Bild auswählen](screenshots/12-hintergrund-auswahl.jpg) | ![Eigene Bilder](screenshots/13-eigene-hintergruende.jpg) |

| Durchsuchen | |
|---|---|
| ![Durchsuchen](screenshots/14-hintergrund-durchsuchen.jpg) | |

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
