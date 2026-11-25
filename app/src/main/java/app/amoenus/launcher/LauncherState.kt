package app.amoenus.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class LauncherState(private val prefs: LauncherPrefs) {
    var apps by mutableStateOf<List<AppEntry>>(emptyList())
    var favorites by mutableStateOf(prefs.favorites); private set
    var hidden by mutableStateOf(prefs.hidden); private set
    var showClock by mutableStateOf(prefs.showClock); private set
    var background by mutableIntStateOf(prefs.background); private set
    var showHero by mutableStateOf(prefs.showHero); private set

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
            favorites = (listOf(youtube) + favorites).take(MAX_FAVORITES)
            prefs.favorites = favorites
        }
    }
    fun onHomePressed() { homePressed++ }

    fun favoriteApps(): List<AppEntry> {
        val byPkg = apps.associateBy { it.packageName }
        return favorites.mapNotNull { byPkg[it] }.take(MAX_FAVORITES)
    }

    /** Leiste voll? Nicht mehr installierte Favoriten zählen nicht mit. */
    fun favoritesFull(): Boolean = favoriteApps().size >= MAX_FAVORITES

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

    fun toggleClock() {
        showClock = !showClock
        prefs.showClock = showClock
    }

    fun toggleHero() {
        showHero = !showHero
        prefs.showHero = showHero
    }

    fun nextBackground() {
        background = (background + 1) % Backgrounds.size
        prefs.background = background
    }

    companion object {
        /** 5 Favoriten + 1 Kachel „Alle Apps“ = 6 Kacheln in der Leiste. */
        const val MAX_FAVORITES = 5

        /** YouTube für Android TV, sonst die Handy-Version (z. B. auf manchen Sticks). */
        val DEFAULT_FAVORITES = listOf("com.google.android.youtube.tv", "com.google.android.youtube")
    }
}
