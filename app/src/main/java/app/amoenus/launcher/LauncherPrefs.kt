package app.amoenus.launcher

import android.content.Context

class LauncherPrefs(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var favorites: List<String>
        get() = sp.getString(KEY_FAVORITES, "").orEmpty().split(',').filter { it.isNotEmpty() }
        set(value) = sp.edit().putString(KEY_FAVORITES, value.joinToString(",")).apply()

    var hidden: Set<String>
        get() = sp.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet()
        set(value) = sp.edit().putStringSet(KEY_HIDDEN, value).apply()

    var showClock: Boolean
        get() = sp.getBoolean(KEY_CLOCK, true)
        set(value) = sp.edit().putBoolean(KEY_CLOCK, value).apply()

    var background: Int
        get() = sp.getInt(KEY_BACKGROUND, 0)
        set(value) = sp.edit().putInt(KEY_BACKGROUND, value).apply()

    var dockSlots: Int
        get() = sp.getInt("dock_slots", 5)
        set(value) = sp.edit().putInt("dock_slots", value).apply()

    var showHero: Boolean
        get() = sp.getBoolean("show_hero", true)
        set(value) = sp.edit().putBoolean("show_hero", value).apply()

    /** Wurden die Standard-Favoriten (YouTube) schon einmal eingetragen? */
    var defaultsApplied: Boolean
        get() = sp.getBoolean(KEY_DEFAULTS, false)
        set(value) = sp.edit().putBoolean(KEY_DEFAULTS, value).apply()

    fun bool(key: String, default: Boolean) = sp.getBoolean(key, default)
    fun setBool(key: String, value: Boolean) = sp.edit().putBoolean(key, value).apply()
    fun string(key: String): String? = sp.getString(key, null)
    fun setString(key: String, value: String?) = sp.edit().putString(key, value).apply()
    fun int(key: String, default: Int) = sp.getInt(key, default)
    fun setInt(key: String, value: Int) = sp.edit().putInt(key, value).apply()

    private companion object {
        const val KEY_DEFAULTS = "defaults_applied"

        const val KEY_FAVORITES = "favorites"
        const val KEY_HIDDEN = "hidden"
        const val KEY_CLOCK = "show_clock"
        const val KEY_BACKGROUND = "background"
    }
}
