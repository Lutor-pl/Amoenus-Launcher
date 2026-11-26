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
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Wetter aus freien, öffentlichen Quellen ohne Konto und ohne API-Schlüssel:
 *  - Open-Meteo (open-meteo.com, Daten unter CC BY 4.0) inkl. Ortssuche
 *  - MET Norway (api.met.no, der Dienst hinter yr.no, Daten unter CC BY 4.0)
 */
enum class WeatherProvider(val title: String, val description: String, val source: String) {
    Auto("Automatisch", "Open-Meteo, bei Ausfall MET Norway", "Open-Meteo"),
    OpenMeteo("Open-Meteo", "Weltweit · frei und ohne Anmeldung", "Open-Meteo"),
    MetNorway("MET Norway", "Weltweit · Wetterdienst hinter yr.no", "MET Norway"),
}

data class WeatherPlace(val name: String, val region: String?, val lat: Double, val lon: Double)

/** Ein Tag: aktuelle Werte nur für heute. */
data class WeatherDay(
    val label: String,         // „HEUTE“ / „MORGEN“
    val code: Int,             // WMO-Wettercode (Open-Meteo-Schema, MET wird umgerechnet)
    val now: Double?,          // aktuelle Temperatur
    val max: Double?,
    val min: Double?,
    val rainChance: Int?,      // %
    val wind: Double?,         // km/h bzw. mph
)

data class WeatherReport(val days: List<WeatherDay>, val source: String)

class WeatherController(context: Context) {
    private val sp = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    var provider by mutableStateOf(runCatching { WeatherProvider.valueOf(sp.getString("provider", "Auto")!!) }.getOrDefault(WeatherProvider.Auto)); private set
    var imperial by mutableStateOf(sp.getBoolean("imperial", false)); private set
    var locationName by mutableStateOf(sp.getString("name", null)); private set
    private var lat by mutableStateOf(sp.getFloat("lat", Float.NaN).toDouble())
    private var lon by mutableStateOf(sp.getFloat("lon", Float.NaN).toDouble())

    var report by mutableStateOf<WeatherReport?>(null); private set
    var loading by mutableStateOf(false); private set
    var failed by mutableStateOf(false); private set
    private var lastLoad = 0L

    val hasLocation get() = !lat.isNaN() && !lon.isNaN()

    fun chooseProvider(p: WeatherProvider) { provider = p; sp.edit().putString("provider", p.name).apply(); lastLoad = 0 }
    fun toggleUnits() { imperial = !imperial; sp.edit().putBoolean("imperial", imperial).apply(); lastLoad = 0 }
    fun choosePlace(p: WeatherPlace) {
        lat = p.lat; lon = p.lon; locationName = p.name
        sp.edit().putFloat("lat", p.lat.toFloat()).putFloat("lon", p.lon.toFloat()).putString("name", p.name).apply()
        lastLoad = 0
    }

    /** Ortssuche über Open-Meteo (Stadt oder Postleitzahl). */
    suspend fun search(query: String): Result<List<WeatherPlace>> = withContext(Dispatchers.IO) {
        runCatching {
            val lang = Locale.getDefault().language
            val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&format=json&language=$lang&name=" + URLEncoder.encode(query.trim(), "UTF-8")))
            val arr = o.optJSONArray("results") ?: return@runCatching emptyList()
            List(arr.length()) { arr.getJSONObject(it) }.map { r ->
                WeatherPlace(
                    name = r.optString("name"),
                    region = listOf(r.optString("admin1"), r.optString("country")).filter { it.isNotBlank() }.joinToString(", ").ifBlank { null },
                    lat = r.getDouble("latitude"), lon = r.getDouble("longitude"),
                )
            }
        }
    }

    /** Höchstens alle 30 Minuten neu laden. */
    suspend fun refreshIfStale() {
        if (!hasLocation || loading) return
        if (report != null && System.currentTimeMillis() - lastLoad < 30 * 60_000L) return
        loading = true
        val r = withContext(Dispatchers.IO) {
            when (provider) {
                WeatherProvider.OpenMeteo -> runCatching { openMeteo() }
                WeatherProvider.MetNorway -> runCatching { metNorway() }
                WeatherProvider.Auto -> runCatching { openMeteo() }.recoverCatching { metNorway() }
            }
        }
        loading = false
        failed = r.isFailure
        r.exceptionOrNull()?.let { android.util.Log.w("AmoenusWeather", "Wetter-Abruf fehlgeschlagen ($provider, $lat/$lon)", it) }
        r.getOrNull()?.let {
            report = it; lastLoad = System.currentTimeMillis()
            android.util.Log.i("AmoenusWeather", "Wetter geladen: ${it.source}, ${it.days.size} Tage")
        }
    }

    private fun openMeteo(): WeatherReport {
        val units = if (imperial) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else ""
        val o = JSONObject(get(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=2" +
                "&current=temperature_2m,weather_code,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max$units"
        ))
        val cur = o.optJSONObject("current")
        val d = o.getJSONObject("daily")
        fun dbl(name: String, i: Int) = d.optJSONArray(name)?.optDouble(i)?.takeIf { !it.isNaN() }
        fun int(name: String, i: Int) = d.optJSONArray(name)?.optInt(i, -1)?.takeIf { it >= 0 }
        val days = (0..1).map { i ->
            WeatherDay(
                label = if (i == 0) "HEUTE" else "MORGEN",
                code = if (i == 0) cur?.optInt("weather_code", int("weather_code", 0) ?: 0) ?: 0 else int("weather_code", i) ?: 0,
                now = if (i == 0) cur?.optDouble("temperature_2m")?.takeIf { !it.isNaN() } else null,
                max = dbl("temperature_2m_max", i), min = dbl("temperature_2m_min", i),
                rainChance = int("precipitation_probability_max", i),
                wind = if (i == 0) cur?.optDouble("wind_speed_10m")?.takeIf { !it.isNaN() } else null,
            )
        }
        return WeatherReport(days, "Open-Meteo")
    }

    private fun metNorway(): WeatherReport {
        val o = JSONObject(get("https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%.4f&lon=%.4f".format(Locale.US, lat, lon)))
        val series = o.getJSONObject("properties").getJSONArray("timeseries")
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getDefault() }
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val today = dayFmt.format(Date())
        val tomorrow = dayFmt.format(Date(System.currentTimeMillis() + 86_400_000L))
        class Acc { var max = -999.0; var min = 999.0; var symbol: String? = null }
        val acc = mapOf(today to Acc(), tomorrow to Acc())
        var nowT: Double? = null; var nowWind: Double? = null; var nowSym: String? = null
        for (i in 0 until series.length()) {
            val e = series.getJSONObject(i)
            val day = dayFmt.format(iso.parse(e.getString("time"))!!)
            val data = e.getJSONObject("data")
            val t = data.getJSONObject("instant").getJSONObject("details").optDouble("air_temperature")
            val sym = data.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code")
                ?: data.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code")
            if (i == 0) {
                nowT = t; nowSym = sym
                nowWind = data.getJSONObject("instant").getJSONObject("details").optDouble("wind_speed") * 3.6 // m/s → km/h
            }
            acc[day]?.let { a ->
                if (t > a.max) a.max = t
                if (t < a.min) a.min = t
                if (a.symbol == null || e.getString("time").contains("T12:")) sym?.let { a.symbol = it }
            }
        }
        fun conv(c: Double?) = c?.let { if (imperial) it * 9 / 5 + 32 else it }
        fun convWind(k: Double?) = k?.let { if (imperial) it / 1.609 else it }
        val days = listOf(today to "HEUTE", tomorrow to "MORGEN").map { (key, label) ->
            val a = acc.getValue(key)
            WeatherDay(
                label = label,
                code = metToWmo(if (label == "HEUTE") nowSym ?: a.symbol else a.symbol),
                now = if (label == "HEUTE") conv(nowT) else null,
                max = conv(a.max.takeIf { it > -999 }), min = conv(a.min.takeIf { it < 999 }),
                rainChance = null,
                wind = if (label == "HEUTE") convWind(nowWind) else null,
            )
        }
        return WeatherReport(days, "MET Norway")
    }

    /** MET-Symbolnamen grob auf WMO-Codes abbilden, damit beide Quellen gleich aussehen. */
    private fun metToWmo(symbol: String?): Int {
        val s = symbol.orEmpty()
        return when {
            s.startsWith("clearsky") || s.startsWith("fair") -> if (s.startsWith("fair")) 1 else 0
            s.startsWith("partlycloudy") -> 2
            s.startsWith("cloudy") -> 3
            s.startsWith("fog") -> 45
            s.contains("thunder") -> 95
            s.contains("sleet") -> 66
            s.contains("snow") -> 73
            s.startsWith("heavyrain") || s.startsWith("heavyrainshowers") -> 65
            s.contains("drizzle") || s.startsWith("lightrain") -> 51
            s.contains("rain") -> 61
            else -> 3
        }
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000; c.readTimeout = 12_000
        c.setRequestProperty("Accept", "application/json")
        // MET Norway verlangt eine erkennbare App-Kennung
        c.setRequestProperty("User-Agent", "AmoenusLauncher/1.0 (Android TV launcher)")
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    companion object {
        /** WMO-Wettercode → deutscher Text. */
        fun describe(code: Int) = when (code) {
            0 -> "Klar"
            1, 2 -> "Teilweise bewölkt"
            3 -> "Bewölkt"
            45, 48 -> "Nebel"
            51, 53, 55, 56, 57 -> "Nieselregen"
            61, 63, 80, 81 -> "Regen"
            65, 82 -> "Starker Regen"
            66, 67 -> "Schneeregen"
            71, 73, 75, 77, 85, 86 -> "Schnee"
            96, 99 -> "Hagel"
            95 -> "Gewitter"
            else -> "Bewölkt"
        }
    }
}
