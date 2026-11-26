package app.amoenus.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Wetter-Engine, übertragen aus dem Plex Launcher (dort Dart/Flutter).
 *
 * Quellen (beide frei, ohne API-Schlüssel): Bright Sky (brightsky.dev) mit den offenen Daten des
 * Deutschen Wetterdienstes für Deutschland, und Open-Meteo (open-meteo.com) weltweit.
 * „Automatisch“ nimmt den DWD für Orte in Deutschland und Open-Meteo überall sonst.
 */
enum class WeatherProvider(val title: String, val description: String) {
    Auto("Automatisch", "Deutschland: Deutscher Wetterdienst · sonst Open-Meteo"),
    Dwd("Deutscher Wetterdienst", "Nur Deutschland · über Bright Sky"),
    OpenMeteo("Open-Meteo", "Weltweit · nutzt für Deutschland das DWD-Modell ICON"),
}

/** Wetterlage auf den Kacheln; Text und Symbol kommen aus der Oberfläche. */
enum class WeatherCondition(val title: String) {
    Clear("Klar"), PartlyCloudy("Teilweise bewölkt"), Cloudy("Bewölkt"), Fog("Nebel"), Drizzle("Nieselregen"),
    Rain("Regen"), HeavyRain("Starker Regen"), Sleet("Schneeregen"), Snow("Schnee"), Hail("Hagel"),
    Thunderstorm("Gewitter"), Wind("Windig"),
}

data class WeatherPlace(val name: String, val region: String?, val lat: Double, val lon: Double, val countryCode: String? = null)

/** Ein Tag: heute mit aktueller Temperatur, später mit dem Tageshöchstwert. */
data class WeatherDay(
    val label: String,         // „HEUTE“ / „MORGEN“
    val condition: WeatherCondition,
    val now: Double?,
    val max: Double?,
    val min: Double?,
    val rainChance: Int?,
    val wind: Double?,
)

data class WeatherReport(val days: List<WeatherDay>, val source: String)

class WeatherController(context: Context) {
    private val sp = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    var provider by mutableStateOf(runCatching { WeatherProvider.valueOf(sp.getString("provider", "Auto")!!) }.getOrDefault(WeatherProvider.Auto)); private set
    var imperial by mutableStateOf(sp.getBoolean("imperial", false)); private set
    var locationName by mutableStateOf(sp.getString("name", null)); private set
    private var lat by mutableStateOf(sp.getFloat("lat", Float.NaN).toDouble())
    private var lon by mutableStateOf(sp.getFloat("lon", Float.NaN).toDouble())
    private var countryCode by mutableStateOf(sp.getString("country", null))

    var report by mutableStateOf<WeatherReport?>(null); private set
    var loading by mutableStateOf(false); private set
    var failed by mutableStateOf(false); private set

    val hasLocation get() = !lat.isNaN() && !lon.isNaN()
    private val validLocation get() = validCoords(lat, lon)

    /** Ändert sich etwas davon, wird sofort neu geladen (wie im Plex Launcher). */
    val settingsKey get() = listOf(lat, lon, provider, imperial, I18n.lang).joinToString("|")

    fun chooseProvider(p: WeatherProvider) { provider = p; sp.edit().putString("provider", p.name).apply() }
    fun toggleUnits() { imperial = !imperial; sp.edit().putBoolean("imperial", imperial).apply() }
    fun choosePlace(p: WeatherPlace) {
        lat = p.lat; lon = p.lon; locationName = p.name; countryCode = p.countryCode
        sp.edit().putFloat("lat", p.lat.toFloat()).putFloat("lon", p.lon.toFloat())
            .putString("name", p.name).putString("country", p.countryCode).apply()
    }

    // ------------------------------------------------------------------ Abgleich

    suspend fun refresh() {
        if (!hasLocation || loading) return
        // Kaputt gespeicherter Ort (z. B. vertauschte Koordinaten aus der Postleitzahl-Suche): über den Namen neu ermitteln
        if (!validLocation) {
            val name = locationName ?: return
            android.util.Log.w(TAG, "Ungültige Koordinaten $lat/$lon für $name, ermittle neu")
            search(name).getOrNull()?.firstOrNull { it.countryCode == null || countryCode == null || it.countryCode.equals(countryCode, true) }
                ?.let { choosePlace(it.copy(name = name)) } ?: run { failed = true; return }
        }
        loading = true
        android.util.Log.i(TAG, "Wetter wird abgerufen ($provider, $lat/$lon, $countryCode)")
        try {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    if (resolveProvider() == WeatherProvider.Dwd) {
                        try {
                            WeatherReport(loadBrightSky(), "Deutscher Wetterdienst")
                        } catch (e: Exception) {
                            // Kein DWD außerhalb Deutschlands oder nicht erreichbar: Open-Meteo
                            android.util.Log.w(TAG, "Bright Sky fehlgeschlagen, nehme Open-Meteo", e)
                            WeatherReport(loadOpenMeteo(), "Open-Meteo")
                        }
                    } else WeatherReport(loadOpenMeteo(), "Open-Meteo")
                }
            }
            failed = r.isFailure
            r.exceptionOrNull()?.let { android.util.Log.w(TAG, "Wetter-Abruf fehlgeschlagen", it) }
            r.getOrNull()?.let { report = it; android.util.Log.i(TAG, "Wetter geladen: ${it.source}, ${it.days.size} Tage") }
        } finally {
            loading = false
        }
    }

    /** Kompatibel zu älterem Aufruf. */
    suspend fun refreshIfStale() = refresh()

    private fun resolveProvider(): WeatherProvider {
        if (provider != WeatherProvider.Auto) return provider
        return if (countryCode.orEmpty().uppercase() == "DE") WeatherProvider.Dwd else WeatherProvider.OpenMeteo
    }

    private fun temp(c: Double) = if (imperial) c * 9 / 5 + 32 else c
    private fun windOf(kmh: Double) = if (imperial) kmh / 1.609344 else kmh

    // ------------------------------------------------------------------ Open-Meteo

    private fun loadOpenMeteo(): List<WeatherDay> {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max" +
            "&timezone=auto&forecast_days=2"
        val json = JSONObject(get(url))
        val daily = json.getJSONObject("daily")
        val times = daily.getJSONArray("time")
        val current = json.optJSONObject("current")?.let { if (it.isNull("temperature_2m")) null else it.optDouble("temperature_2m") }
        fun arr(k: String) = daily.optJSONArray(k)
        val days = ArrayList<WeatherDay>()
        for (i in 0 until minOf(times.length(), 2)) {
            val high = arr("temperature_2m_max")!!.getDouble(i)
            val low = arr("temperature_2m_min")!!.getDouble(i)
            val rain = arr("precipitation_probability_max")?.let { if (it.isNull(i)) null else Math.round(it.getDouble(i)).toInt() }
            val wind = arr("wind_speed_10m_max")?.let { if (it.isNull(i)) null else windOf(it.getDouble(i)) }
            days += WeatherDay(
                label = if (i == 0) "HEUTE" else "MORGEN",
                condition = fromWmo(arr("weather_code")?.optInt(i, 0) ?: 0),
                now = temp(if (i == 0 && current != null) current else high),
                max = temp(high), min = temp(low), rainChance = rain, wind = wind,
            )
        }
        return days
    }

    // ------------------------------------------------------------------ Bright Sky (DWD)

    private fun loadBrightSky(): List<WeatherDay> {
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val today = cal.time
        val last = Date(today.time + 2 * 86_400_000L)
        val url = "https://api.brightsky.dev/weather?lat=$lat&lon=$lon&date=${dayFmt.format(today)}&last_date=${dayFmt.format(last)}&tz=Europe/Berlin"
        val records = JSONObject(get(url)).optJSONArray("weather") ?: throw java.io.IOException("Keine DWD-Daten")
        if (records.length() == 0) throw java.io.IOException("Keine DWD-Daten für diesen Ort")

        // „2026-11-26T00:00:00+01:00“ → Doppelpunkt im Versatz entfernen (Muster „X“ gibt es erst ab Android 7)
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
        class Rec(val cal: Calendar, val o: JSONObject)
        val recs = (0 until records.length()).mapNotNull { i ->
            val o = records.optJSONObject(i) ?: return@mapNotNull null
            val raw = o.optString("timestamp").replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2").replace(Regex("Z$"), "+0000")
            val t = runCatching { iso.parse(raw) }.getOrNull() ?: return@mapNotNull null
            Rec(Calendar.getInstance().apply { time = t }, o)
        }
        fun num(o: JSONObject, k: String) = if (o.isNull(k) || !o.has(k)) null else o.optDouble(k).takeIf { !it.isNaN() }
        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val days = ArrayList<WeatherDay>()
        for (offset in 0..1) {
            val day = Calendar.getInstance().apply { time = Date(today.time + offset * 86_400_000L) }
            val hours = recs.filter { it.cal.get(Calendar.YEAR) == day.get(Calendar.YEAR) && it.cal.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR) }
            if (hours.isEmpty()) continue
            val temps = hours.mapNotNull { num(it.o, "temperature") }
            if (temps.isEmpty()) continue
            val precip = hours.mapNotNull { num(it.o, "precipitation_probability") }
            val winds = hours.mapNotNull { num(it.o, "wind_speed") }
            // Heute: Temperatur der aktuellen Stunde; später: Tageshöchstwert
            var current = temps.max()
            if (offset == 0) hours.firstOrNull { it.cal.get(Calendar.HOUR_OF_DAY) == nowHour }?.let { h -> num(h.o, "temperature")?.let { current = it } }
            days += WeatherDay(
                label = if (offset == 0) "HEUTE" else "MORGEN",
                condition = dominantBrightSky(hours.map { it.cal to it.o }),
                now = temp(current), max = temp(temps.max()), min = temp(temps.min()),
                rainChance = precip.maxOrNull()?.let { Math.round(it).toInt() },
                wind = winds.maxOrNull()?.let { windOf(it) },
            )
        }
        if (days.isEmpty()) throw java.io.IOException("Keine DWD-Daten für diesen Ort")
        return days
    }

    /** Häufigste Wetterlage am Tag (7–20 Uhr); Gewitter, Hagel, Schnee, Schneeregen und Starkregen haben Vorrang. */
    private fun dominantBrightSky(hours: List<Pair<Calendar, JSONObject>>): WeatherCondition {
        val counts = HashMap<WeatherCondition, Int>()
        for ((c, o) in hours) {
            val h = c.get(Calendar.HOUR_OF_DAY)
            if (h < 7 || h > 20) continue
            val cond = fromBrightSkyIcon(o.optString("icon"), if (o.isNull("precipitation")) 0.0 else o.optDouble("precipitation", 0.0))
            counts[cond] = (counts[cond] ?: 0) + 1
        }
        if (counts.isEmpty()) return WeatherCondition.Cloudy
        for (severe in listOf(WeatherCondition.Thunderstorm, WeatherCondition.Hail, WeatherCondition.Snow, WeatherCondition.Sleet, WeatherCondition.HeavyRain)) {
            if ((counts[severe] ?: 0) >= 2) return severe
        }
        return counts.entries.maxByOrNull { it.value }!!.key
    }

    // ------------------------------------------------------------------ Ortssuche

    /**
     * Sucht Orte nach Name (Open-Meteo, weltweit) oder nach Postleitzahl.
     * Postleitzahlen („10115“, „00-001“) gehen über Zippopotam für DE, PL, AT/CH,
     * weil Open-Meteo sie ungenau trifft (10115 → New York).
     */
    suspend fun search(query: String): Result<List<WeatherPlace>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            if (q.length < 2) return@runCatching emptyList()
            if (Regex("^[0-9][0-9 -]{2,9}$").matches(q)) {
                val byPostcode = searchPostcode(q)
                if (byPostcode.isNotEmpty()) return@runCatching byPostcode
            }
            val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&format=json&language=${I18n.lang}&name=" + URLEncoder.encode(q, "UTF-8")))
            val arr = o.optJSONArray("results") ?: return@runCatching emptyList()
            List(arr.length()) { arr.getJSONObject(it) }.map { r ->
                val name = r.optString("name")
                val region = r.optString("admin1").takeIf { it.isNotBlank() && it != name }
                WeatherPlace(
                    name = name,
                    region = listOfNotNull(region, r.optString("country").takeIf { it.isNotBlank() }).joinToString(", ").ifBlank { null },
                    lat = r.getDouble("latitude"), lon = r.getDouble("longitude"),
                    countryCode = r.optString("country_code").takeIf { it.isNotBlank() },
                )
            }
        }
    }

    private fun searchPostcode(code: String): List<WeatherPlace> {
        val countries = if (code.contains('-')) listOf("pl") else if (code.length == 4) listOf("at", "ch") else listOf("de", "pl")
        val out = ArrayList<WeatherPlace>()
        for (country in countries) {
            runCatching {
                val json = JSONObject(get("https://api.zippopotam.us/$country/${code.replace(" ", "")}", timeout = 8_000))
                val places = json.optJSONArray("places") ?: return@runCatching
                val cc = json.optString("country abbreviation").takeIf { it.isNotBlank() }
                for (i in 0 until places.length()) {
                    val p = places.getJSONObject(i)
                    val name = p.optString("place name")
                    var la = p.optString("latitude").toDoubleOrNull() ?: Double.NaN
                    var lo = p.optString("longitude").toDoubleOrNull() ?: Double.NaN
                    // Zippopotam liefert manchmal kaputte Werte (z. B. Wiesbaden 65185: latitude „06414“):
                    // dann die Koordinaten über den Ortsnamen bei Open-Meteo holen
                    if (!validCoords(la, lo)) {
                        geocodeName(name, cc)?.let { la = it.first; lo = it.second } ?: continue
                    }
                    out += WeatherPlace(
                        name = name,
                        region = "${json.optString("post code")} · ${p.optString("state")}",
                        lat = la, lon = lo, countryCode = cc,
                    )
                }
            }
        }
        return out
    }

    /** Koordinaten eines Ortsnamens (Open-Meteo), bevorzugt im angegebenen Land. */
    private fun geocodeName(name: String, cc: String?): Pair<Double, Double>? = runCatching {
        val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=10&format=json&language=${I18n.lang}&name=" + URLEncoder.encode(name, "UTF-8")))
        val arr = o.optJSONArray("results") ?: return@runCatching null
        val all = List(arr.length()) { arr.getJSONObject(it) }
        val best = all.firstOrNull { cc != null && it.optString("country_code").equals(cc, true) } ?: all.firstOrNull() ?: return@runCatching null
        best.getDouble("latitude") to best.getDouble("longitude")
    }.getOrNull()

    private fun get(url: String, timeout: Int = 12_000): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeout; c.readTimeout = timeout
        c.setRequestProperty("Accept", "application/json")
        try {
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    companion object {
        private const val TAG = "AmoenusWeather"
        const val REFRESH_MS = 30 * 60_000L

        fun validCoords(la: Double, lo: Double) = !la.isNaN() && !lo.isNaN() && la in -90.0..90.0 && lo in -180.0..180.0

        fun fromWmo(code: Int): WeatherCondition = when {
            code == 0 || code == 1 -> WeatherCondition.Clear
            code == 2 -> WeatherCondition.PartlyCloudy
            code == 3 -> WeatherCondition.Cloudy
            code == 45 || code == 48 -> WeatherCondition.Fog
            code in 51..57 -> WeatherCondition.Drizzle
            code == 66 || code == 67 -> WeatherCondition.Sleet
            code == 65 || code == 82 -> WeatherCondition.HeavyRain
            code in 61..63 || code == 80 || code == 81 -> WeatherCondition.Rain
            code in 71..77 || code == 85 || code == 86 -> WeatherCondition.Snow
            code == 96 || code == 99 -> WeatherCondition.Hail
            code == 95 -> WeatherCondition.Thunderstorm
            else -> WeatherCondition.Cloudy
        }

        fun fromBrightSkyIcon(icon: String, precipitation: Double): WeatherCondition = when (icon) {
            "clear-day", "clear-night" -> WeatherCondition.Clear
            "partly-cloudy-day", "partly-cloudy-night" -> WeatherCondition.PartlyCloudy
            "cloudy" -> WeatherCondition.Cloudy
            "fog" -> WeatherCondition.Fog
            "wind" -> WeatherCondition.Wind
            "rain" -> if (precipitation >= 2.5) WeatherCondition.HeavyRain else WeatherCondition.Rain
            "sleet" -> WeatherCondition.Sleet
            "snow" -> WeatherCondition.Snow
            "hail" -> WeatherCondition.Hail
            "thunderstorm" -> WeatherCondition.Thunderstorm
            else -> WeatherCondition.Cloudy
        }
    }
}
