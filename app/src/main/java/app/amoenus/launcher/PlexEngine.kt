// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * Ein Titel vom Plex-Server. Übertragen aus der Engine des Plex Launchers (dort Dart/Flutter).
 * `raw` wird nicht gehalten; nur die Felder, die Amoenus anzeigt oder zum Öffnen braucht.
 */
data class PlexMediaItem(
    val key: String,
    val ratingKey: String?,
    val type: String?,
    val title: String,
    val summary: String?,
    val year: String?,
    val contentRating: String?,
    val rating: Double?,
    val genres: List<String>,
    val duration: Long?,
    val viewOffset: Long?,
    val addedAt: Long?,
    val thumb: String?,
    val art: String?,
    val grandparentTitle: String?,
    val grandparentArt: String?,
    val grandparentThumb: String?,
    val index: Int?,
    val parentIndex: Int?,
    val slug: String?,
    val grandparentSlug: String?,
    var openEpisodeRatingKey: String? = null,
) {
    val isEpisode get() = type == "episode"
    val isShow get() = type == "show"
    val isMovie get() = type == "movie"

    /** Bei Folgen der Serientitel, sonst der Titel. */
    val displayTitle get() = if (isEpisode) grandparentTitle ?: title else title

    /** „S2 · F5 · Titel der Folge“ */
    val episodeLine get() = if (!isEpisode) null else buildString {
        parentIndex?.let { append("S").append(it).append(" · ") }
        index?.let { append("F").append(it).append(" · ") }
        append(title)
    }

    val remainingMinutes: Int? get() {
        val d = duration ?: return null; val o = viewOffset ?: return null
        if (o <= 0) return null
        return ((d - o) / 60000.0).let { kotlin.math.round(it).toInt() }.coerceAtLeast(1)
    }
    val progress: Float? get() {
        val d = duration ?: return null; val o = viewOffset ?: return null
        return if (d > 0 && o > 0) (o.toFloat() / d).coerceIn(0f, 1f) else null
    }
    val durationMinutes: Int? get() = if (duration == null || duration <= 0 || isEpisode) null else (duration / 60000).toInt()

    /** Großes Bild hinter dem Text. */
    val backdropImage get() = if (isEpisode) grandparentArt ?: art ?: thumb else art ?: thumb
    /** Bild für die Kacheln in „Weiterschauen“. */
    val landscapeImage get() = if (isEpisode) thumb ?: grandparentArt ?: art else art ?: thumb

    fun toJson(): JSONObject = JSONObject().apply {
        put("key", key); put("ratingKey", ratingKey); put("type", type); put("title", title); put("summary", summary)
        put("year", year); put("contentRating", contentRating); put("rating", rating); put("genres", JSONArray(genres))
        put("duration", duration); put("viewOffset", viewOffset); put("addedAt", addedAt); put("thumb", thumb); put("art", art)
        put("grandparentTitle", grandparentTitle); put("grandparentArt", grandparentArt); put("grandparentThumb", grandparentThumb)
        put("index", index); put("parentIndex", parentIndex); put("slug", slug); put("grandparentSlug", grandparentSlug)
        put("openEpisode", openEpisodeRatingKey)
    }

    companion object {
        private fun JSONObject.str(k: String) = if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }
        private fun JSONObject.lng(k: String) = if (has(k) && !isNull(k)) optLong(k) else null
        private fun JSONObject.int(k: String) = if (has(k) && !isNull(k)) optInt(k) else null

        fun fromJson(m: JSONObject): PlexMediaItem {
            val genres = when (val g = m.opt("Genre") ?: m.opt("genres")) {
                is JSONArray -> List(g.length()) { i -> (g.opt(i) as? JSONObject)?.optString("tag") ?: g.optString(i) }.filter { it.isNotBlank() }
                else -> emptyList()
            }
            val rating = listOf("audienceRating", "rating").firstNotNullOfOrNull { k -> if (m.has(k) && !m.isNull(k)) m.optDouble(k).takeIf { !it.isNaN() && it > 0 } else null }
            return PlexMediaItem(
                key = m.optString("key"), ratingKey = m.str("ratingKey"), type = m.str("type"), title = m.optString("title"),
                summary = m.str("summary"), year = m.str("year"), contentRating = m.str("contentRating"), rating = rating,
                genres = genres, duration = m.lng("duration"), viewOffset = m.lng("viewOffset"), addedAt = m.lng("addedAt"),
                thumb = m.str("thumb"), art = m.str("art"), grandparentTitle = m.str("grandparentTitle"),
                grandparentArt = m.str("grandparentArt"), grandparentThumb = m.str("grandparentThumb"),
                index = m.int("index"), parentIndex = m.int("parentIndex"), slug = m.str("slug"), grandparentSlug = m.str("grandparentSlug"),
                openEpisodeRatingKey = m.str("openEpisode"),
            )
        }
    }
}

/** Plex-Anbindung: Token, Server-Suche, Abgleich (automatisch alle 6 h), Bild-Zwischenspeicher. */
class PlexEngine(private val context: Context) {
    private val sp = context.getSharedPreferences("plex_engine" + Profiles.suffix, Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "plex_cache" + Profiles.suffix).apply { mkdirs() }

    private var token: String? = SecureStore.read(sp, "token")
    private var serverToken: String? = SecureStore.read(sp, "server_token")
    private var serverUrl: String = sp.getString("server_url", "").orEmpty()
    private var machineIdentifier: String? = sp.getString("machine_id", null)

    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var serverUnreachable by mutableStateOf(false); private set
    var lastUpdated by mutableStateOf<Long?>(null); private set
    var continueWatching by mutableStateOf<List<PlexMediaItem>>(emptyList()); private set
    var featured by mutableStateOf<List<PlexMediaItem>>(emptyList()); private set
    var configured by mutableStateOf(!token.isNullOrEmpty()); private set

    private val accessToken get() = serverToken ?: token.orEmpty()

    init { loadCache() }

    // ------------------------------------------------------------------ Einrichtung

    /**
     * „Mit Plex anmelden“: holt bei plex.tv einen 4-stelligen Code (anzeigen; der Benutzer gibt ihn unter
     * plex.tv/link ein). Rückgabe: Pin-ID und Code, oder null bei Fehler.
     */
    suspend fun requestLinkPin(): Pair<Long, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val c = open("https://plex.tv/api/v2/pins?strong=false", null, 10_000).apply {
                requestMethod = "POST"; doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                outputStream.use { it.write(ByteArray(0)) }
            }
            val o = JSONObject(read(c))
            o.getLong("id") to o.getString("code")
        }.getOrNull()
    }

    /** Fragt plex.tv, ob der Code schon eingegeben wurde. Rückgabe: Zugangs-Token oder null (noch nicht). */
    suspend fun checkLinkPin(id: Long): String? = withContext(Dispatchers.IO) {
        runCatching {
            JSONObject(read(open("https://plex.tv/api/v2/pins/$id", null, 10_000)))
                .optString("authToken").takeIf { it.isNotEmpty() && it != "null" }
        }.getOrNull()
    }

    /** Zugangs-Token aus der Anmeldung speichern (verschlüsselt) und sofort abgleichen. Gibt false zurück, wenn kein Server antwortet. */
    suspend fun configure(newToken: String): Boolean {
        token = newToken.trim()
        SecureStore.write(sp, "token", token)
        serverUrl = ""; serverToken = null
        configured = true
        refresh()
        return !serverUnreachable && error == null
    }

    fun disconnect() {
        token = null; serverToken = null; serverUrl = ""; machineIdentifier = null
        SecureStore.write(sp, "token", null); SecureStore.write(sp, "server_token", null)
        sp.edit().clear().apply()
        continueWatching = emptyList(); featured = emptyList(); lastUpdated = null; configured = false
        cacheDir.listFiles()?.forEach { it.delete() }
        memory.evictAll()
    }

    /** Automatischer Abgleich nur, wenn der letzte länger als 6 Stunden her ist. */
    /** Automatischer Abgleich fällig? Zählt auch fehlgeschlagene automatische Versuche – also höchstens alle 6 Stunden. */
    fun isDue(): Boolean {
        if (!configured) return false
        val last = maxOf(lastUpdated ?: 0L, sp.getLong("last_auto_attempt", 0L))
        val now = System.currentTimeMillis()
        return last == 0L || now - last >= AUTO_REFRESH_MS || now < last
    }

    /** Automatischer Abgleich (nur wenn fällig). „Aktualisieren“ ruft dagegen [refresh] direkt auf – jederzeit erlaubt. */
    suspend fun autoRefresh() {
        if (!isDue() || loading) return
        sp.edit().putLong("last_auto_attempt", System.currentTimeMillis()).apply()
        refresh()
    }

    // ------------------------------------------------------------------ Abgleich

    suspend fun refresh() {
        if (!configured || loading) return
        loading = true; error = null
        try {
            withContext(Dispatchers.IO) { refreshBlocking() }
        } catch (e: Exception) {
            error = e.message ?: e.javaClass.simpleName
        } finally {
            loading = false
        }
    }

    private fun refreshBlocking() {
        // Heimnetz, Ferienwohnung oder Relay: die Adresse nehmen, die gerade antwortet.
        val found = findServer()
        serverUnreachable = !found
        if (!found) return
        runCatching {
            machineIdentifier = get("/identity").optJSONObject("MediaContainer")?.optString("machineIdentifier")
            sp.edit().putString("machine_id", machineIdentifier).apply()
        }

        val continuing = mutableListOf<PlexMediaItem>()
        get("/hubs/continueWatching").optJSONObject("MediaContainer")?.optJSONArray("Hub")?.let { hubs ->
            for (i in 0 until hubs.length()) {
                val hub = hubs.optJSONObject(i) ?: continue
                continuing += metadata(hub.optJSONObject("Directory") ?: hub)
            }
        }

        val newMovies = mutableListOf<PlexMediaItem>()
        val newShows = mutableListOf<PlexMediaItem>()
        get("/library/sections").optJSONObject("MediaContainer")?.optJSONArray("Directory")?.let { dirs ->
            for (i in 0 until dirs.length()) {
                val section = dirs.optJSONObject(i) ?: continue
                val key = section.optString("key")
                if (key.isBlank()) continue
                runCatching {
                    when (section.optString("type")) {
                        "movie" -> newMovies += metadata(get("/library/sections/$key/all?type=1&sort=addedAt:desc&X-Plex-Container-Start=0&X-Plex-Container-Size=$FEATURED_COUNT").optJSONObject("MediaContainer"))
                        "show" -> newShows += metadata(get("/library/sections/$key/all?type=2&sort=addedAt:desc&X-Plex-Container-Start=0&X-Plex-Container-Size=$FEATURED_COUNT").optJSONObject("MediaContainer"))
                    }
                }
            }
        }
        newMovies.sortByDescending { it.addedAt ?: 0 }
        newShows.sortByDescending { it.addedAt ?: 0 }
        // Abwechselnd Film und Serie, bis 20 Titel zusammen sind
        val feat = mutableListOf<PlexMediaItem>()
        var i = 0
        while (feat.size < FEATURED_COUNT && (i < newMovies.size || i < newShows.size)) {
            if (i < newMovies.size) feat += newMovies[i]
            if (feat.size < FEATURED_COUNT && i < newShows.size) feat += newShows[i]
            i++
        }
        val featuredList = feat.filter { it.backdropImage != null }
        for (show in featuredList.filter { it.isShow && it.ratingKey != null }) {
            runCatching { show.openEpisodeRatingKey = episodeToOpen(show.ratingKey!!) }
        }

        continueWatching = continuing.take(20)
        featured = featuredList
        lastUpdated = System.currentTimeMillis()
        saveCache()
        cacheImages()
    }

    /** Nächste ungesehene Folge („On Deck“), sonst die erste Folge von Staffel 1. */
    private fun episodeToOpen(showKey: String): String? {
        val show = get("/library/metadata/$showKey?includeOnDeck=1").optJSONObject("MediaContainer")?.optJSONArray("Metadata")?.optJSONObject(0)
        show?.optJSONObject("OnDeck")?.let { metadata(it).firstOrNull()?.ratingKey?.let { k -> return k } }
        val seasons = metadata(get("/library/metadata/$showKey/children").optJSONObject("MediaContainer"))
        val season = seasons.firstOrNull { (it.index ?: 0) >= 1 } ?: seasons.firstOrNull() ?: return null
        return metadata(get("/library/metadata/${season.ratingKey}/children").optJSONObject("MediaContainer")).firstOrNull()?.ratingKey
    }

    // ------------------------------------------------------------------ Server finden

    private fun answers(url: String, tok: String): Boolean = runCatching {
        val c = open("$url/identity", tok, 5_000)
        try { c.responseCode == 200 } finally { c.disconnect() }
    }.getOrDefault(false)

    private fun findServer(): Boolean {
        if (serverUrl.isNotEmpty() && answers(serverUrl, accessToken)) return true
        val candidates = buildList {
            addAll(discoverServerAddresses())
            searchLocalNetwork().forEach { add(it to accessToken) }
            if (serverUrl.isNotEmpty()) add(serverUrl to accessToken)
        }
        val tried = HashSet<String>()
        for ((url, tok) in candidates) {
            if (!tried.add(url)) continue
            if (answers(url, tok)) {
                serverUrl = url
                serverToken = if (tok == token) null else tok
                sp.edit().putString("server_url", url).apply()
                SecureStore.write(sp, "server_token", serverToken)
                return true
            }
        }
        return false
    }

    /** Adressen aus dem Plex-Konto: eigener Server vor geteiltem, lokal vor Internet vor Relay. */
    private fun discoverServerAddresses(): List<Pair<String, String>> = runCatching {
        val c = open("https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1", token, 10_000)
        val devices = JSONArray(read(c))
        val ranked = mutableListOf<Triple<Int, String, String>>()
        for (d in 0 until devices.length()) {
            val server = devices.optJSONObject(d) ?: continue
            if (!server.optString("provides").contains("server")) continue
            val owned = server.optBoolean("owned")
            val tok = server.optString("accessToken").ifBlank { token.orEmpty() }
            val conns = server.optJSONArray("connections") ?: continue
            for (j in 0 until conns.length()) {
                val cn = conns.optJSONObject(j) ?: continue
                val uri = cn.optString("uri")
                if (uri.isBlank()) continue
                val local = cn.optBoolean("local")
                val kind = if (local) 0 else if (cn.optBoolean("relay")) 2 else 1
                ranked += Triple((if (owned) 0 else 10) + kind, uri, tok)
                // Lokal zusätzlich die nackte http-Adresse (ohne Zertifikat), falls https im Heimnetz nicht geht
                val address = cn.optString("address")
                if (local && address.isNotBlank()) ranked += Triple((if (owned) 0 else 10) + kind, "http://$address:${cn.optInt("port", 32400)}", tok)
            }
        }
        ranked.sortedBy { it.first }.map { it.second to it.third }
    }.getOrDefault(emptyList())

    /** Plex-Suche im Heimnetz (GDM), funktioniert auch ohne plex.tv. */
    private fun searchLocalNetwork(timeoutMs: Int = 1500): List<String> {
        val found = mutableListOf<String>()
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 300
                val msg = "M-SEARCH * HTTP/1.1\r\n\r\n".toByteArray()
                for (target in listOf("255.255.255.255", "239.0.0.250")) {
                    runCatching { socket.send(DatagramPacket(msg, msg.size, InetAddress.getByName(target), 32414)) }
                }
                val end = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(2048)
                while (System.currentTimeMillis() < end) {
                    val p = DatagramPacket(buf, buf.size)
                    try { socket.receive(p) } catch (_: SocketTimeoutException) { continue }
                    val reply = String(p.data, 0, p.length)
                    if (!reply.contains("plex", ignoreCase = true)) continue
                    val port = Regex("^Port:\\s*(\\d+)", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)).find(reply)?.groupValues?.get(1) ?: "32400"
                    val url = "http://${p.address.hostAddress}:$port"
                    if (url !in found) found += url
                }
            }
        }
        return found
    }

    // ------------------------------------------------------------------ Öffnen in Plex

    /**
     * Öffnet die Seite des Titels auf dem eigenen Server in der Plex-App; dort drückt man selbst Abspielen.
     * Serien öffnen eine Folge (nächste ungesehene oder S1 F1), wie im Plex Launcher.
     */
    /**
     * Link, mit dem die Plex-App den Titel sofort abspielt (bei Weiterschauen an der gemerkten Stelle),
     * statt nur die Infoseite zu öffnen. Ohne Server-Kennung oder ratingKey: null (dann Infoseite).
     */
    fun playLink(item: PlexMediaItem): String? {
        val id = machineIdentifier?.takeIf { it.isNotEmpty() } ?: return null
        val rk = (if (item.isShow) item.openEpisodeRatingKey ?: item.ratingKey else item.ratingKey)?.takeIf { it.isNotEmpty() } ?: return null
        val offset = item.viewOffset?.takeIf { it > 0 }?.let { "viewOffset=$it&" } ?: ""
        return "plex://server://$id/com.plexapp.plugins.library/library/metadata/$rk?${offset}autoPlay=1"
    }

    fun deepLink(item: PlexMediaItem): String? {
        val rk = if (item.isShow) item.openEpisodeRatingKey ?: item.ratingKey else item.ratingKey
        val metadataKey = if (!rk.isNullOrEmpty()) "/library/metadata/$rk" else item.key
        machineIdentifier?.takeIf { it.isNotEmpty() }?.let { id ->
            val path = if (item.isMovie) "unmatched" else "unmatched/tv"
            return "plex://libraries/$id/$path/${URLEncoder.encode(metadataKey, "UTF-8")}"
        }
        item.grandparentSlug?.takeIf { item.isEpisode && it.isNotEmpty() }?.let { return "https://watch.plex.tv/show/$it" }
        item.slug?.takeIf { it.isNotEmpty() }?.let { return "https://watch.plex.tv/${if (item.isMovie) "movie" else "show"}/$it" }
        return null
    }

    // ------------------------------------------------------------------ Bilder

    private val memory = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun imageName(path: String, w: Int, h: Int) = "img_${(path + w + "x" + h).hashCode().toUInt()}.jpg"

    /** Bilder beim Abgleich vorladen und auf der Box speichern; alte löschen. */
    private fun cacheImages() {
        val wanted = HashMap<String, Triple<String, Int, Int>>()
        featured.forEach { it.backdropImage?.let { p -> wanted[imageName(p, BACKDROP.first, BACKDROP.second)] = Triple(p, BACKDROP.first, BACKDROP.second) } }
        continueWatching.forEach {
            it.backdropImage?.let { p -> wanted[imageName(p, BACKDROP.first, BACKDROP.second)] = Triple(p, BACKDROP.first, BACKDROP.second) }
            it.landscapeImage?.let { p -> wanted[imageName(p, CARD.first, CARD.second)] = Triple(p, CARD.first, CARD.second) }
        }
        for ((name, spec) in wanted) {
            val f = File(cacheDir, name)
            if (f.exists()) continue
            runCatching {
                val c = open(transcodeUrl(spec.first, spec.second, spec.third), null, 15_000)
                try { if (c.responseCode == 200) c.inputStream.use { inp -> f.outputStream().use { inp.copyTo(it) } } } finally { c.disconnect() }
            }
        }
        cacheDir.listFiles()?.filter { it.name.startsWith("img_") && it.name !in wanted }?.forEach { it.delete() }
        memory.evictAll()
    }

    fun cachedImage(path: String?, backdrop: Boolean): Bitmap? {
        path ?: return null
        val (w, h) = if (backdrop) BACKDROP else CARD
        return memory.get(imageName(path, w, h))
    }

    /** Erst vom Speicher der Box, sonst vom Server; RGB_565 halbiert den Speicherbedarf. */
    suspend fun image(path: String?, backdrop: Boolean): Bitmap? {
        path ?: return null
        val (w, h) = if (backdrop) BACKDROP else CARD
        val name = imageName(path, w, h)
        memory.get(name)?.let { return it }
        return withContext(Dispatchers.IO) {
            val f = File(cacheDir, name)
            if (!f.exists()) runCatching {
                val c = open(transcodeUrl(path, w, h), null, 15_000)
                try { if (c.responseCode == 200) c.inputStream.use { inp -> f.outputStream().use { inp.copyTo(it) } } } finally { c.disconnect() }
            }
            if (!f.exists()) return@withContext null
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })
        }?.also { memory.put(name, it) }
    }

    fun clearMemory() = memory.evictAll()

    private fun transcodeUrl(path: String, w: Int, h: Int) =
        "$serverUrl/photo/:/transcode?width=$w&height=$h&minSize=1&upscale=1&url=${URLEncoder.encode(path, "UTF-8")}&X-Plex-Token=${URLEncoder.encode(accessToken, "UTF-8")}"

    // ------------------------------------------------------------------ Zwischenspeicher der Daten

    private fun saveCache() = runCatching {
        File(cacheDir, CACHE_FILE).writeText(JSONObject().apply {
            put("lastUpdated", lastUpdated)
            put("continue", JSONArray(continueWatching.map { it.toJson() }))
            put("featured", JSONArray(featured.map { it.toJson() }))
        }.toString())
    }

    private fun loadCache() = runCatching {
        val f = File(cacheDir, CACHE_FILE)
        if (!f.exists() || !configured) return@runCatching
        val o = JSONObject(f.readText())
        fun list(k: String) = o.optJSONArray(k)?.let { a -> List(a.length()) { PlexMediaItem.fromJson(a.getJSONObject(it)) } }.orEmpty()
        continueWatching = list("continue"); featured = list("featured")
        lastUpdated = o.optLong("lastUpdated").takeIf { it > 0 }
    }

    // ------------------------------------------------------------------ HTTP

    private fun open(url: String, tok: String?, timeout: Int): HttpURLConnection {
        val withToken = if (tok == null || url.contains("X-Plex-Token=")) url
            else url + (if (url.contains('?')) "&" else "?") + "X-Plex-Token=" + URLEncoder.encode(tok, "UTF-8")
        return (URL(withToken).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeout; readTimeout = timeout + 5_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Plex-Product", "Amoenus Launcher")
            setRequestProperty("X-Plex-Client-Identifier", "amoenus-launcher-tv")
            setRequestProperty("X-Plex-Language", I18n.lang)
        }
    }

    private fun read(c: HttpURLConnection): String = try {
        if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
        c.inputStream.bufferedReader().use { it.readText() }
    } finally { c.disconnect() }

    private fun get(path: String) = JSONObject(read(open("$serverUrl$path", accessToken, 12_000)))

    private fun metadata(container: JSONObject?): List<PlexMediaItem> {
        val md = container?.optJSONArray("Metadata") ?: return emptyList()
        return List(md.length()) { md.optJSONObject(it) }.filterNotNull().map(PlexMediaItem::fromJson).filter { it.key.isNotEmpty() }
    }

    companion object {
        const val FEATURED_COUNT = 20
        const val AUTO_REFRESH_MS = 6 * 60 * 60 * 1000L
        val BACKDROP = 1024 to 576
        val CARD = 480 to 270
        private const val CACHE_FILE = "plex_cache.json"
    }
}

/** Token verschlüsselt ablegen (AES-GCM, Schlüssel im Android-Keystore). */
object SecureStore {
    private const val ALIAS = "amoenus_plex_key"

    @androidx.annotation.RequiresApi(23)
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    fun write(sp: android.content.SharedPreferences, name: String, value: String?) {
        if (value == null) { sp.edit().remove(name).apply(); return }
        if (android.os.Build.VERSION.SDK_INT < 23) { // Keystore-AES erst ab Android 6
            sp.edit().putString(name, "p:" + Base64.encodeToString(value.toByteArray(), Base64.NO_WRAP)).apply(); return
        }
        runCatching {
            val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            val data = c.iv + c.doFinal(value.toByteArray())
            sp.edit().putString(name, Base64.encodeToString(data, Base64.NO_WRAP)).apply()
        }
    }

    fun read(sp: android.content.SharedPreferences, name: String): String? = runCatching {
        val stored = sp.getString(name, null) ?: return null
        if (stored.startsWith("p:")) return String(Base64.decode(stored.substring(2), Base64.NO_WRAP))
        if (android.os.Build.VERSION.SDK_INT < 23) return null
        val data = Base64.decode(stored, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data, 0, 12)) }
        String(c.doFinal(data, 12, data.size - 12))
    }.getOrNull()
}
