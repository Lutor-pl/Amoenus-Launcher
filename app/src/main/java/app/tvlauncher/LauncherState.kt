package app.tvlauncher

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

    /** Wird erhöht, wenn Apps neu eingelesen werden sollen (Installation, Deinstallation, Rückkehr). */
    var refreshTick by mutableIntStateOf(0); private set

    /** Wird erhöht, wenn die Home-Taste gedrückt wird, während der Launcher schon vorne ist. */
    var homePressed by mutableIntStateOf(0); private set

    fun requestRefresh() { refreshTick++ }
    fun onHomePressed() { homePressed++ }

    fun favoriteApps(): List<AppEntry> {
        val byPkg = apps.associateBy { it.packageName }
        return favorites.mapNotNull { byPkg[it] }
    }

    fun visibleApps(): List<AppEntry> = apps.filter { it.packageName !in hidden }
    fun hiddenApps(): List<AppEntry> = apps.filter { it.packageName in hidden }

    fun isFavorite(pkg: String) = pkg in favorites

    fun toggleFavorite(pkg: String) {
        favorites = if (pkg in favorites) favorites - pkg else favorites + pkg
        prefs.favorites = favorites
    }

    fun moveFavorite(pkg: String, delta: Int) {
        val list = favorites.toMutableList()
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

    fun nextBackground() {
        background = (background + 1) % Backgrounds.size
        prefs.background = background
    }
}
