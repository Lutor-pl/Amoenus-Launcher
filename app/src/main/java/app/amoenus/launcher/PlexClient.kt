package app.amoenus.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Ein Film oder eine Serie für die große Vorschau auf der Startseite. */
data class PlexItem(
    val ratingKey: String,
    val kind: String, // „Film“, „Serie“ oder „Folge“
    val title: String,
    val year: Int?,
    val contentRating: String?,
    val durationMs: Long?,
    val rating: Double?,
    val genres: List<String>,
    val summary: String,
    val art: String,
    val continueWatching: Boolean = false,
    val remainingMs: Long? = null,
    val episodeLabel: String? = null, // z. B. „S2 · F5 · Der Plan“
    val openKey: String = ratingKey,  // was in Plex geöffnet wird (bei Folgen die Folge selbst)
)

/** Altersfreigabe lesbar machen: „de/12“ → „FSK 12“, sonst unverändert (z. B. „PG-13“). */
fun formatRating(raw: String?): String? {
    val r = raw?.trim().orEmpty()
    if (r.isEmpty()) return null
    val de = r.removePrefix("de/").removePrefix("DE/")
    return if (de != r || de.all { it.isDigit() }) "FSK $de" else r.substringAfterLast('/')
}

data class PlexServer(val uri: String, val token: String, val machineId: String, val name: String)
data class PlexPin(val id: Long, val code: String)

/** Kleiner Plex-Client ohne Fremdbibliotheken (HttpURLConnection + org.json aus Android). */
class PlexClient(private val clientId: String) {

    private fun open(url: String, token: String? = null, method: String = "GET", timeoutMs: Int = 10_000): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs + 5_000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("X-Plex-Product", "Amoenus Launcher")
        c.setRequestProperty("X-Plex-Client-Identifier", clientId)
        c.setRequestProperty("X-Plex-Language", Locale.getDefault().language)
        if (token != null) c.setRequestProperty("X-Plex-Token", token)
        return c
    }

    private fun read(c: HttpURLConnection): String = try {
        val code = c.responseCode
        if (code !in 200..299) throw IOException("HTTP $code")
        c.inputStream.bufferedReader().use { it.readText() }
    } finally {
        c.disconnect()
    }

    // ---- Anmeldung per Code (plex.tv/link) ----

    fun createPin(): PlexPin {
        val c = open("https://plex.tv/api/v2/pins?strong=false", method = "POST")
        c.doOutput = true
        c.setFixedLengthStreamingMode(0)
        c.outputStream.close()
        val o = JSONObject(read(c))
        return PlexPin(o.getLong("id"), o.getString("code"))
    }

    /** Liefert den Token, sobald der Code auf plex.tv/link bestätigt wurde, sonst null. */
    fun checkPin(id: Long): String? {
        val o = JSONObject(read(open("https://plex.tv/api/v2/pins/$id")))
        if (o.isNull("authToken")) return null
        return o.optString("authToken").takeIf { it.isNotBlank() }
    }

    // ---- Server automatisch finden ----

    fun findServer(userToken: String): PlexServer? {
        val arr = JSONArray(read(open("https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1", userToken)))
        val candidates = mutableListOf<Pair<Int, PlexServer>>()
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            if (!r.optString("provides").contains("server")) continue
            val token = r.optString("accessToken").ifBlank { userToken }
            val conns = r.optJSONArray("connections") ?: continue
            for (j in 0 until conns.length()) {
                val cn = conns.getJSONObject(j)
                val uri = cn.optString("uri")
                if (uri.isBlank()) continue
                // Lokal vor Internet, direkt vor Relay, eigener Server vor geteiltem
                val score = (if (cn.optBoolean("local")) 0 else 10) +
                    (if (cn.optBoolean("relay")) 20 else 0) +
                    (if (r.optBoolean("owned")) 0 else 5)
                candidates += score to PlexServer(uri, token, r.optString("clientIdentifier"), r.optString("name"))
            }
        }
        return candidates.sortedBy { it.first }.map { it.second }.firstOrNull(::isReachable)
    }

    fun isReachable(s: PlexServer): Boolean =
        runCatching { read(open("${s.uri}/identity", s.token, timeoutMs = 3_000)); true }.getOrDefault(false)

    // ---- Inhalte ----

    fun recentlyAdded(s: PlexServer, limit: Int = 15): List<PlexItem> {
        val o = JSONObject(read(open("${s.uri}/library/recentlyAdded?X-Plex-Container-Start=0&X-Plex-Container-Size=40", s.token)))
        val md = o.optJSONObject("MediaContainer")?.optJSONArray("Metadata") ?: return emptyList()
        val out = LinkedHashMap<String, PlexItem>()
        for (i in 0 until md.length()) {
            if (out.size >= limit) break
            val m = md.getJSONObject(i)
            val item = when (m.optString("type")) {
                "movie" -> parse(m, m.optString("ratingKey"), "Film")
                "show" -> parse(m, m.optString("ratingKey"), "Serie")
                // Neue Staffel oder Folge: die Serie selbst zeigen (Titel, Bild und Beschreibung der Serie)
                "season" -> m.optString("parentRatingKey").takeIf { it !in out }?.let { metadata(s, it) }
                "episode" -> m.optString("grandparentRatingKey").takeIf { it !in out }?.let { metadata(s, it) }
                else -> null
            } ?: continue
            if (item.art.isNotBlank() && item.ratingKey !in out) out[item.ratingKey] = item
        }
        return out.values.toList()
    }

    private fun metadata(s: PlexServer, key: String): PlexItem? = runCatching {
        val o = JSONObject(read(open("${s.uri}/library/metadata/$key", s.token)))
        val m = o.getJSONObject("MediaContainer").getJSONArray("Metadata").getJSONObject(0)
        parse(m, key, "Serie")
    }.getOrNull()

    private fun parse(m: JSONObject, key: String, kind: String): PlexItem {
        val genres = m.optJSONArray("Genre")?.let { g -> List(g.length()) { g.getJSONObject(it).optString("tag") } }.orEmpty()
        val rating = when {
            m.has("audienceRating") -> m.optDouble("audienceRating")
            m.has("rating") -> m.optDouble("rating")
            else -> null
        }?.takeIf { !it.isNaN() && it > 0 }
        return PlexItem(
            ratingKey = key,
            kind = kind,
            title = m.optString("title"),
            year = m.optInt("year").takeIf { it > 0 },
            contentRating = formatRating(m.optString("contentRating")),
            durationMs = m.optLong("duration").takeIf { it > 0 },
            rating = rating,
            genres = genres.filter { it.isNotBlank() }.take(3),
            summary = m.optString("summary"),
            art = m.optString("art"),
        )
    }

    /** „Weiterschauen“: angefangene Filme und Folgen. */
    fun onDeck(s: PlexServer, limit: Int = 10): List<PlexItem> {
        val o = JSONObject(read(open("${s.uri}/library/onDeck?X-Plex-Container-Start=0&X-Plex-Container-Size=$limit", s.token)))
        val md = o.optJSONObject("MediaContainer")?.optJSONArray("Metadata") ?: return emptyList()
        return List(md.length()) { md.getJSONObject(it) }.mapNotNull { m ->
            val duration = m.optLong("duration").takeIf { it > 0 }
            val remaining = duration?.let { d -> (d - m.optLong("viewOffset")).coerceAtLeast(0) }
            when (m.optString("type")) {
                "movie" -> parse(m, m.optString("ratingKey"), "Film").copy(continueWatching = true, remainingMs = remaining)
                "episode" -> {
                    val label = buildString {
                        if (m.has("parentIndex")) append("S").append(m.optInt("parentIndex")).append(" · ")
                        if (m.has("index")) append("F").append(m.optInt("index")).append(" · ")
                        append(m.optString("title"))
                    }
                    parse(m, m.optString("ratingKey"), "Folge").copy(
                        title = m.optString("grandparentTitle").ifBlank { m.optString("title") },
                        art = m.optString("grandparentArt").ifBlank { m.optString("art") },
                        continueWatching = true,
                        remainingMs = remaining,
                        episodeLabel = label,
                        year = m.optInt("year").takeIf { it > 0 },
                    )
                }
                else -> null
            }?.takeIf { it.art.isNotBlank() }
        }
    }

    /** Hintergrundbild vom Server bereits verkleinert holen; RGB_565 halbiert den Speicherbedarf. */
    fun loadImage(s: PlexServer, path: String, w: Int = 1280, h: Int = 720): Bitmap? = runCatching {
        val url = "${s.uri}/photo/:/transcode?width=$w&height=$h&minSize=1&upscale=1&url=" +
            URLEncoder.encode(path, "UTF-8")
        val c = open(url, s.token)
        c.setRequestProperty("Accept", "image/jpeg,image/*")
        try {
            if (c.responseCode !in 200..299) return@runCatching null
            c.inputStream.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })
            }
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}
