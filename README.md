# Amoenus Launcher

🇩🇪 [Deutsche Version](README.de.md)

![Amoenus Launcher – home screen](screenshots/01-startseite.jpg)

**Amoenus** (Latin for "lovely, graceful") is a lightweight, modern launcher for Android TV, written in Kotlin with Jetpack Compose for TV. Its main focus is **integration with your own Plex server**: Continue watching, new movies and new shows appear large on the home screen, and one press of OK takes you straight into the Plex app. On top of that you get user profiles for the whole family, a customizable favorites bar, weather, your own wallpapers and windows in frosted glass. The launcher is fast and light, and can fully replace the stock launcher if you want.

### Demo
![Amoenus Launcher – demo: home screen with Plex, all apps and settings in frosted glass](screenshots/demo.gif)

**Tested on:**
- **Philips UHD Android TV (2021/22), Android 11:** runs as the main launcher, with the stock launcher disabled (see [Disabling the stock launcher](#disabling-the-stock-launcher-philips-tv))
- Xiaomi Mi Box 4, Android 9

## Features

### Plex integration
- Turn it on under Settings → Interface → Channels → **Plex channels** ("New on Plex" and "Plex Continue watching")
- **Simple sign-in via plex.tv/link:** the TV shows a 4-digit code, you enter it on your phone or computer – no token copying. The access is stored encrypted on the device and never shared.
- Finds your server automatically: at home on your local network, away (e.g. at a holiday flat) over the internet
- Large hero banner on the home screen: **Continue watching**, **New on Plex (movies)** and **New on Plex (shows)**, browse with ◀ ▶
- Title, year, runtime, age rating, score, genres and synopsis right in the launcher
- "Continue watching" row with progress ("1 hr 15 min left")
- OK opens the title in the Plex app; for shows it goes straight to the next episode
- Automatic refresh, a "Refresh" button and an image cache so the home screen shows up instantly

> 💡 **Tip for the best experience:** turn on automatic sign-in in the Plex app. Then OK takes you straight to your title, without the Plex user selection in between:
> 1. Open the **Plex app** on your TV and select **your user**.
> 2. Open **Settings**.
> 3. Go to **My account**.
> 4. Turn on **Sign in automatically**.
>
> The exact wording may differ slightly depending on the Plex app version and language.

### Home screen & favorites
- Time, date, network status, voice search and inputs in the status bar, each can be shown or hidden
- **Inputs** list only the real physical inputs (HDMI, antenna, …) – works on TVs of any brand
- **Favorites bar with 3 to 8 apps** plus an "All apps" tile; YouTube is in first place on first launch
- **Weather** for today and tomorrow: location by city or postcode, units °C · km/h or °F · mph, data from Deutscher Wetterdienst (Germany) and MET Norway (worldwide)

### User profiles
- **Several users** on one TV, each with their own background, favorites, language and Plex account
- First name and last name (optional), a **photo** from the TV storage or a USB stick, or initials with a color of your choice
- Optional **4-digit PIN** per user
- **"Who's watching?"** screen when the TV is switched on (can be turned off)
- Profile button in the top left corner of the home screen: switch user or sign out
- **Welcome screen** on first start: set up several users, or simply use one profile for everyone

### All apps
- All installed apps in a grid
- App menu with a long OK press or the Menu key: open, add to or remove from favorites, reorder, hide, app info, uninstall
- List of hidden apps to show them again

### Look & feel
- **Frosted glass:** all windows (settings, inputs, all apps, wallpaper picker, dialogs) are frosted glass – the home screen shines through softly blurred. Works on every Android TV, including Android 9 to 11 without live blur.
- **App design:** original app colors or **Monochrome apps** (white tiles, dark logos)
- **Magnifier:** app tiles bulge when selected
- **Wallpapers:** 8 built-in ones (Northern lights, Sunset, Ocean, Forest, Lavender, Midnight, Embers, Glacier) or **your own photos**: import, select and delete them from the TV's internal storage

### System
- **Languages:** German, English, Polish, Italian, French, Spanish
- Quick access to the TV settings
- **Info page** (Settings → Info): what Amoenus can do, plus an optional **tip** via PayPal QR code (5 €, 10 €, 20 € or a custom amount). Tips are voluntary and don't unlock any extra features – Amoenus is free and stays free.
- **Home button:** a dedicated accessibility service "Amoenus Home button" for devices without a launcher picker
- Lightweight: APK about 1.4 MB, images are released 30 s after the launcher goes to the background; own photos are scaled down to 1920 × 1080 on import

## Screenshots

### Home screen & Plex
| New on Plex | Continue watching |
|---|---|
| ![New on Plex](screenshots/01-startseite.jpg) | ![Continue watching](screenshots/02-continue-watching.jpg) |

| Continue watching row – movie | Continue watching row – show |
|---|---|
| ![Movie](screenshots/03-continue-movie.jpg) | ![Show](screenshots/04-continue-show.jpg) |

| Continue watching row | Inputs |
|---|---|
| ![Continue watching row](screenshots/05-continue-movie-2.jpg) | ![Inputs](screenshots/19-inputs.jpg) |

### User profiles
| Who's watching? | Add user |
|---|---|
| ![Who's watching?](screenshots/07-whos-watching.jpg) | ![Add user](screenshots/08-add-user.jpg) |

| Profile menu | Users |
|---|---|
| ![Profile menu](screenshots/06-profile-menu.jpg) | ![Users](screenshots/17-users.jpg) |

### Settings
| Settings | Interface |
|---|---|
| ![Settings](screenshots/09-settings.jpg) | ![Interface](screenshots/10-interface.jpg) |

| Weather | App design |
|---|---|
| ![Weather](screenshots/11-weather.jpg) | ![App design](screenshots/12-app-design.jpg) |

| Status bar | Language |
|---|---|
| ![Status bar](screenshots/15-status-bar.jpg) | ![Language](screenshots/18-language.jpg) |

### Wallpapers
| Your own pictures | Browse |
|---|---|
| ![Your own pictures](screenshots/14-wallpaper-own.jpg) | ![Browse](screenshots/13-wallpaper-browse.jpg) |

## Building
Requirements: JDK 17+, Android SDK (Platform 35).

```bash
./gradlew assembleRelease
```
The APK ends up in `app/build/outputs/apk/release/`. It is signed with your own key from `keystore.properties` in the project folder (not in Git). Without that file, the debug key is used (for testing only).

## Installing (Mi Box, Philips TV)
```bash
adb connect <device-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Disabling the stock launcher (Philips TV)
> ⚠️ **Disclaimer: everything in this section is at your own risk.** I accept no responsibility and no liability for any damage, data loss, malfunction or other problems caused by disabling the stock launcher or by the commands below. Anyone who runs these commands does so voluntarily and on their own responsibility.
>
> Without the stock launcher you lose its recommendations and tiles. If Amoenus crashes or is uninstalled, the TV only shows a basic fallback screen. Keep ADB over network enabled so you can turn everything back on.

Tested on a Philips UHD Android TV (2021/22) with Android 11. Two packages are involved:

| Package | What it is |
|---|---|
| `com.google.android.tvlauncher` | Stock launcher (Google TV home screen) |
| `com.google.android.tvrecommendations` | Google recommendations, shown only by the stock launcher |

The packages are only disabled, not deleted. You can turn them back on at any time.

### Connect
```bash
adb connect <TV-IP>:5555
```

### Disable
```bash
# 1. Set Amoenus as the home screen
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity

# 2. Disable the stock launcher
adb shell pm disable-user --user 0 com.google.android.tvlauncher

# 3. Disable Google recommendations (optional)
adb shell pm disable-user --user 0 com.google.android.tvrecommendations
```

### Re-enable
```bash
# 1. Re-enable the stock launcher
adb shell pm enable com.google.android.tvlauncher

# 2. Re-enable Google recommendations
adb shell pm enable com.google.android.tvrecommendations

# 3. Set the stock launcher as the home screen again
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

### Check
```bash
# Which launcher is active?
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

# Which packages are currently disabled?
adb shell pm list packages -d | grep -e tvlauncher -e tvrecommendations
```
If Amoenus is active, the first command prints `app.amoenus.launcher/.MainActivity`.

## Setting up the Home button
Permanently via ADB (recommended):
```bash
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity
```
Or on the device: Settings → Device Preferences → Accessibility → turn on "Amoenus Home button".
