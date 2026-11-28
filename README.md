# Amoenus Launcher

![Amoenus Launcher – Startseite](screenshots/01-startseite.jpg)

Schlanker Launcher für Android TV, geschrieben in Kotlin mit Jetpack Compose for TV. Der Schwerpunkt liegt auf der **Integration mit deinem eigenen Plex-Server**: Weiterschauen, neue Filme und neue Serien erscheinen direkt auf der Startseite.

**Getestet auf:**
- **Philips UHD Android TV (2021/22), Android 11:** läuft dort als Haupt-Launcher, ganz ohne den Original-Launcher (siehe [Original-Launcher deaktivieren](#original-launcher-deaktivieren-philips-tv))
- Xiaomi Mi Box

## Funktionen
### Plex
- Verbindung mit dem **eigenen Plex-Server** per Plex-Token. Der Token wird verschlüsselt auf dem Gerät gespeichert.
- Server wird automatisch gefunden (über das Plex-Konto oder im Heimnetz), alternativ Adresse manuell eintragen
- Startseite mit großem Titelbild: **Weiterschauen**, **neue Filme** und **neue Serien** aus deinen Bibliotheken
- Titel, Jahr, Laufzeit, Bewertung, Genres und Beschreibung direkt im Launcher
- OK öffnet den Titel in der Plex-App, bei Serien gleich die nächste Folge
- Automatische Aktualisierung und Bild-Cache, damit die Startseite sofort da ist

### Launcher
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

## Installieren (Mi Box, Philips TV)
```bash
adb connect <IP-des-Geräts>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Original-Launcher deaktivieren (Philips TV)
> ⚠️ **Haftungsausschluss: Alles in diesem Abschnitt geschieht auf eigene Gefahr.** Ich übernehme keine Verantwortung und keine Haftung für Schäden, Datenverlust, Fehlfunktionen oder sonstige Probleme, die durch das Deaktivieren des Original-Launchers oder durch die folgenden Befehle entstehen. Wer die Befehle ausführt, tut das freiwillig und in eigener Verantwortung.
>
> Ohne Original-Launcher fehlen dessen Empfehlungen und Kacheln. Stürzt Amoenus ab oder wird es deinstalliert, zeigt der Fernseher nur noch einen einfachen Ersatz-Bildschirm. Lass ADB über das Netzwerk eingeschaltet, damit du alles wieder aktivieren kannst.

Getestet auf einem Philips UHD Android TV (2021/22) mit Android 11. Betroffen sind zwei Pakete:

| Paket | Was es ist |
|---|---|
| `com.google.android.tvlauncher` | Original-Launcher (Google-TV-Startseite) |
| `com.google.android.tvrecommendations` | Google-Empfehlungen, die nur der Original-Launcher anzeigt |

Die Pakete werden nur deaktiviert, nicht gelöscht. Du kannst sie jederzeit wieder einschalten.

### Verbinden
```bash
adb connect <IP-des-TVs>:5555
```

### Deaktivieren
```bash
# 1. Amoenus als Startbildschirm festlegen
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity

# 2. Original-Launcher deaktivieren
adb shell pm disable-user --user 0 com.google.android.tvlauncher

# 3. Google-Empfehlungen deaktivieren (optional)
adb shell pm disable-user --user 0 com.google.android.tvrecommendations
```

### Wieder aktivieren
```bash
# 1. Original-Launcher wieder aktivieren
adb shell pm enable com.google.android.tvlauncher

# 2. Google-Empfehlungen wieder aktivieren
adb shell pm enable com.google.android.tvrecommendations

# 3. Original-Launcher wieder als Startbildschirm festlegen
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

### Prüfen
```bash
# Welcher Launcher ist aktiv?
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

# Welche Pakete sind gerade deaktiviert?
adb shell pm list packages -d | grep -e tvlauncher -e tvrecommendations
```
Bei aktivem Amoenus steht beim ersten Befehl `app.amoenus.launcher/.MainActivity`.

## Home-Taste einrichten
Dauerhaft per ADB (empfohlen):
```bash
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity
```
Oder auf der Box: Einstellungen → Geräteeinstellungen → Bedienungshilfen → „Amoenus Home-Taste“ einschalten.
