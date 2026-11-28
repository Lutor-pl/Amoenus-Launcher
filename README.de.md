# Amoenus Launcher

🇬🇧 [English version](README.md)

![Amoenus Launcher – Startseite](screenshots/01-startseite.jpg)

**Amoenus** (lateinisch für „lieblich, anmutig“) ist ein schlanker, moderner Launcher für Android TV, geschrieben in Kotlin mit Jetpack Compose for TV. Der Schwerpunkt liegt auf der **Integration mit deinem eigenen Plex-Server**: Weiterschauen, neue Filme und neue Serien erscheinen groß auf der Startseite, und mit einem Druck auf OK geht es direkt in die Plex-App. Dazu kommen Benutzerprofile für die ganze Familie, eine frei einstellbare Favoritenleiste, Wetter, eigene Hintergrundbilder und eine Oberfläche im Glas-Look. Der Launcher ist schnell und sparsam und ersetzt auf Wunsch den Original-Launcher komplett.

**Getestet auf:**
- **Philips UHD Android TV (2021/22), Android 11:** läuft dort als Haupt-Launcher, ganz ohne den Original-Launcher (siehe [Original-Launcher deaktivieren](#original-launcher-deaktivieren-philips-tv))
- Xiaomi Mi Box 4, Android 9

## Funktionen

### Plex-Integration
- Einschalten unter Einstellungen → Interface → Kanäle → **Plex-Kanäle** („Neu bei Plex“ und „Plex Weiterschauen“)
- **Einfache Anmeldung über plex.tv/link:** Der Fernseher zeigt einen 4-stelligen Code, den du am Handy oder Computer eingibst – kein Token-Kopieren. Der Zugang wird verschlüsselt auf dem Gerät gespeichert und nicht weitergegeben.
- Der Server wird automatisch gefunden: zu Hause im Heimnetz, unterwegs (z. B. in der Ferienwohnung) über das Internet
- Großes Titelbild auf der Startseite: **Weiterschauen**, **neu bei Plex (Filme)** und **neu bei Plex (Serien)**, mit ◀ ▶ zum Blättern
- Titel, Jahr, Laufzeit, FSK, Bewertung, Genres und Beschreibung direkt im Launcher
- Reihe „Weiterschauen“ mit Fortschritt („noch 1 Std. 15 Min.“)
- OK öffnet den Titel in der Plex-App, bei Serien gleich die nächste Folge
- Automatische Aktualisierung, Knopf „Aktualisieren“ und Bild-Cache, damit die Startseite sofort da ist

### Startseite & Favoriten
- Uhrzeit, Datum, Netzwerkanzeige, Sprachsuche und Eingänge in der Statusleiste, alles einzeln ein- und ausblendbar
- **Eingänge** zeigen nur die echten Anschlüsse (HDMI, Antenne, …) – funktioniert auf Fernsehern jeder Marke
- **Favoritenleiste mit 3 bis 8 Apps** plus Kachel „Alle Apps“, beim ersten Start liegt YouTube auf Platz 1
- **Wetter** für heute und morgen: Ort per Stadt oder Postleitzahl, Einheit °C · km/h oder °F · mph, Daten vom Deutschen Wetterdienst bzw. MET Norway

### Benutzerprofile
- **Mehrere Benutzer** auf einem Fernseher, jeder mit eigenem Hintergrund, eigenen Favoriten, eigener Sprache und eigenem Plex-Konto
- Vorname und Nachname (optional), **Foto** aus dem TV-Speicher oder vom USB-Stick oder Anfangsbuchstaben in einer Wunschfarbe
- Optionale **4-stellige PIN** pro Benutzer
- **„Wer schaut gerade?“** beim Einschalten des Fernsehers (abschaltbar)
- Profil-Knopf oben links auf der Startseite: Benutzer wechseln oder abmelden
- **Willkommensbildschirm** beim ersten Start: mehrere Benutzer einrichten oder einfach ein Profil für alle nutzen

### Alle Apps
- Alle installierten Apps als Raster
- App-Menü per langem OK-Druck oder Menü-Taste: öffnen, zu Favoriten hinzufügen oder entfernen, neu anordnen, ausblenden, App-Info, deinstallieren
- Liste der ausgeblendeten Apps zum Wiedereinblenden

### Aussehen
- Oberfläche im Glas-Look mit einstellbarer Unschärfe und dunklem Hintergrund
- **Apps-Design:** originale App-Farben oder **Monochrome Apps** (weiße Kacheln, dunkle Logos)
- **Lupe:** App-Kacheln wölben sich beim Auswählen
- **Hintergrundbilder:** 8 eingebaute (Nordlicht, Sonnenuntergang, Ozean, Wald, Lavendel, Mitternacht, Glut, Gletscher) oder **eigene Fotos** aus dem internen Speicher des Fernsehers importieren, auswählen und löschen

### System
- **Sprachen:** Deutsch, Englisch, Polnisch, Italienisch, Französisch, Spanisch
- Direkter Weg zu den TV-Einstellungen
- **Info-Seite** (Einstellungen → Info): was Amoenus kann, dazu ein freiwilliges **Trinkgeld** per PayPal-QR-Code (5 €, 10 €, 20 € oder eigener Betrag). Das Trinkgeld schaltet keine zusätzlichen Funktionen frei – Amoenus ist kostenlos und bleibt es auch.
- **Home-Taste:** eigene Bedienungshilfe „Amoenus Home-Taste“ für Geräte ohne Launcher-Auswahl
- Sparsam: APK etwa 1,4 MB, App-Bilder werden 30 s nach dem Wechsel in den Hintergrund freigegeben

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
Die APK liegt danach unter `app/build/outputs/apk/release/`. Signiert wird mit dem eigenen Schlüssel aus `keystore.properties` im Projektordner (nicht im Git). Fehlt die Datei, wird mit dem Debug-Schlüssel signiert (nur zum Testen).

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
