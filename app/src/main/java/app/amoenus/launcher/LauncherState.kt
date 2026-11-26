package app.amoenus.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class LauncherState(private val prefs: LauncherPrefs) {

    /** Eine Ein/Aus-Einstellung, die sich selbst speichert. */
    inner class Toggle(private val key: String, default: Boolean) {
        var on by mutableStateOf(prefs.bool(key, default)); private set
        fun toggle() { set(!on) }
        fun set(value: Boolean) { on = value; prefs.setBool(key, value) }
    }

    // Statusleiste
    val showVoiceSearch = Toggle("show_voice", true)
    val showInputs = Toggle("show_inputs", false)
    val showDate = Toggle("show_date", true)
    val showTime = Toggle("show_clock", true)
    val showNetwork = Toggle("show_network", true)

    // Darstellung
    val dockFrosted = Toggle("dock_frosted", true)
    val dockShadow = Toggle("dock_shadow", true)
    val dockDark = Toggle("dock_dark", false)
    val focusBorders = Toggle("focus_borders", true)
    var focusThickness by mutableIntStateOf(prefs.int("focus_thickness", 3).coerceIn(0, 3)); private set
    fun chooseFocusThickness(i: Int) { focusThickness = i; prefs.setInt("focus_thickness", i) }
    val glassWindows = Toggle("glass_windows", false)
    val waterdropMenus = Toggle("waterdrop_menus", false)

    /** Interface → Apps-Design (früher nur der Schalter „Monochrome Apps“). */
    var appsDesign by mutableStateOf(
        runCatching { AppsDesign.valueOf(prefs.string("apps_design") ?: "") }.getOrNull()
            ?: if (prefs.bool("monochrome", false)) AppsDesign.Monochrome else AppsDesign.Standard
    ); private set
    val waterdropApps = Toggle("waterdrop_apps", prefs.string("apps_design") == "Waterdrop")
    fun chooseAppsDesign(d: AppsDesign) { appsDesign = d; prefs.setString("apps_design", d.name) }

    // Apps auf der Startseite
    val showNewOnPlex = Toggle("plex_new", false)
    val showWeather = Toggle("show_weather", false)

    /** Eigenes Hintergrundbild (Pfad) oder null für einen eingebauten Verlauf. */
    var customWallpaper by mutableStateOf(prefs.string("custom_wallpaper")?.takeIf { java.io.File(it).exists() }); private set
    fun chooseCustomWallpaper(path: String) { customWallpaper = path; prefs.setString("custom_wallpaper", path) }
    val showContinueWatching = Toggle("plex_integration", false)

    var apps by mutableStateOf<List<AppEntry>>(emptyList())
    var favorites by mutableStateOf(prefs.favorites); private set
    var hidden by mutableStateOf(prefs.hidden); private set
    var background by mutableIntStateOf(prefs.background.coerceIn(0, Backgrounds.lastIndex)); private set

    /** Wie viele App-Plätze die Leiste hat (ohne die Kachel „Alle Apps“). */
    var dockSlots by mutableIntStateOf(prefs.dockSlots.coerceIn(MIN_SLOTS, MAX_SLOTS)); private set

    /** Wird erhöht, wenn Apps neu eingelesen werden sollen (Installation, Deinstallation, Rückkehr). */
    var refreshTick by mutableIntStateOf(0); private set

    /** Wird erhöht, wenn die Home-Taste gedrückt wird, während der Launcher schon vorne ist. */
    var homePressed by mutableIntStateOf(0); private set

    fun requestRefresh() { refreshTick++ }

    /** Neue App-Liste übernehmen. Beim allerersten Laden wird YouTube vorne in die Leiste gelegt. */
    fun onAppsLoaded(list: List<AppEntry>) {
        apps = list
        if (prefs.defaultsApplied || list.isEmpty()) return
        prefs.defaultsApplied = true
        val youtube = DEFAULT_FAVORITES.firstOrNull { pkg -> list.any { it.packageName == pkg } } ?: return
        if (youtube !in favorites) {
            favorites = (listOf(youtube) + favorites).take(MAX_SLOTS)
            prefs.favorites = favorites
        }
    }
    fun onHomePressed() { homePressed++ }

    /** Wird erhöht, wenn „Alle Apps“ von außen geöffnet werden soll (mi-Taste). */
    var allAppsRequested by mutableIntStateOf(0); private set
    fun requestAllApps() { allAppsRequested++ }

    fun favoriteApps(): List<AppEntry> {
        val byPkg = apps.associateBy { it.packageName }
        return favorites.mapNotNull { byPkg[it] }.take(dockSlots)
    }

    /** Leiste voll? Nicht mehr installierte Favoriten zählen nicht mit. */
    fun favoritesFull(): Boolean = favoriteApps().size >= dockSlots

    fun visibleApps(): List<AppEntry> = apps.filter { it.packageName !in hidden }
    fun hiddenApps(): List<AppEntry> = apps.filter { it.packageName in hidden }

    fun isFavorite(pkg: String) = pkg in favorites

    /** Gibt false zurück, wenn die Leiste schon voll ist. */
    fun toggleFavorite(pkg: String): Boolean {
        if (pkg !in favorites && favoritesFull()) return false
        // Einträge deinstallierter Apps dabei aufräumen
        val installed = apps.mapTo(HashSet()) { it.packageName }
        val current = if (installed.isEmpty()) favorites else favorites.filter { it in installed }
        favorites = if (pkg in current) current - pkg else current + pkg
        prefs.favorites = favorites
        return true
    }

    fun moveFavorite(pkg: String, delta: Int) {
        val list = favoriteApps().map { it.packageName }.toMutableList()
        val from = list.indexOf(pkg)
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        list.add(to, list.removeAt(from))
        favorites = list
        prefs.favorites = list
    }

    fun setHidden(pkg: String, hide: Boolean) {
        hidden = if (hide) hidden + pkg else hidden - pkg
        prefs.hidden = hidden
    }


    fun chooseDockSlots(n: Int) {
        dockSlots = n.coerceIn(MIN_SLOTS, MAX_SLOTS)
        prefs.dockSlots = dockSlots
    }

    /** 3 → 4 → … → 8 → 3. Favoriten über der Grenze bleiben gespeichert und kommen beim Vergrößern zurück. */
    fun nextDockSlots() {
        dockSlots = if (dockSlots >= MAX_SLOTS) MIN_SLOTS else dockSlots + 1
        prefs.dockSlots = dockSlots
    }


    fun chooseBackground(i: Int) {
        background = i.coerceIn(0, Backgrounds.lastIndex)
        prefs.background = background
        customWallpaper = null
        prefs.setString("custom_wallpaper", null)
    }

    fun nextBackground() {
        background = (background + 1) % Backgrounds.size
        prefs.background = background
    }

    companion object {
        /** Fokusrahmen-Stärken wie im Plex Launcher: Dezent, Standard, Mittel, Kräftig. */
        val FOCUS_WIDTHS = listOf(1.0f, 1.5f, 2.0f, 3.0f)
        val FOCUS_NAMES = listOf("Dezent", "Standard", "Mittel", "Kräftig")

        /** Einstellbare Zahl der App-Plätze in der Leiste; dazu kommt immer „Alle Apps“. */
        const val MIN_SLOTS = 3
        const val MAX_SLOTS = 8

        /** YouTube für Android TV, sonst die Handy-Version (z. B. auf manchen Sticks). */
        val DEFAULT_FAVORITES = listOf("com.google.android.youtube.tv", "com.google.android.youtube")
    }
}
