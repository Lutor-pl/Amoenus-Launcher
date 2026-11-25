package app.amoenus.launcher

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

/** Hält Plex-Anmeldung, Server und die Liste „Neu bei Plex“. */
class PlexController(context: Context) {
    enum class Status { NotConnected, Loading, Ready, Error }

    private val sp = context.getSharedPreferences("plex", Context.MODE_PRIVATE)
    private val client = PlexClient(
        sp.getString("client_id", null) ?: UUID.randomUUID().toString().also { sp.edit().putString("client_id", it).apply() }
    )

    private var server: PlexServer? = loadServer()

    /** „Neu bei Plex“ */
    var items by mutableStateOf<List<PlexItem>>(emptyList()); private set
    /** „Weiterschauen“ */
    var continueItems by mutableStateOf<List<PlexItem>>(emptyList()); private set
    var status by mutableStateOf(if (server == null) Status.NotConnected else Status.Loading); private set
    var message by mutableStateOf<String?>(null); private set
    var lastUpdated by mutableStateOf<Long?>(null); private set
    var pin by mutableStateOf<PlexPin?>(null); private set
    var serverName by mutableStateOf(server?.name); private set

    val isConnected get() = server != null
    val machineId get() = server?.machineId

    /** Liste für die große Vorschau: erst Weiterschauen, dann Neu bei Plex (ohne Doppelte). */
    fun heroItems(showContinue: Boolean, showNew: Boolean): List<PlexItem> {
        val list = (if (showContinue) continueItems else emptyList()) + (if (showNew) items else emptyList())
        val seenTitles = HashSet<String>()
        return list.filter { seenTitles.add(it.title) }
    }

    /** Höchstens 3 Hintergrundbilder (je ca. 1,8 MB) im Speicher. */
    private val images = object : LruCache<String, Bitmap>(3) {}

    suspend fun refresh() {
        val s = server ?: return
        status = Status.Loading
        message = null
        try {
            items = withContext(Dispatchers.IO) { client.recentlyAdded(s) }
            continueItems = withContext(Dispatchers.IO) { runCatching { client.onDeck(s) }.getOrDefault(emptyList()) }
            lastUpdated = System.currentTimeMillis()
            status = Status.Ready
        } catch (e: Exception) {
            status = Status.Error
            message = "Plex-Server gerade nicht erreichbar"
        }
    }

    fun isStale(maxAgeMs: Long) = lastUpdated?.let { System.currentTimeMillis() - it > maxAgeMs } ?: true

    /** Anmeldung per Code: Code anzeigen, auf Bestätigung warten, Server suchen. */
    suspend fun login() {
        message = null
        try {
            val p = withContext(Dispatchers.IO) { client.createPin() }
            pin = p
            repeat(150) { // ca. 5 Minuten
                delay(2_000)
                val token = withContext(Dispatchers.IO) { runCatching { client.checkPin(p.id) }.getOrNull() }
                if (token != null) {
                    pin = null
                    val s = withContext(Dispatchers.IO) { client.findServer(token) }
                    if (s == null) {
                        status = Status.Error
                        message = "Angemeldet, aber kein erreichbarer Plex-Server gefunden"
                        return
                    }
                    saveServer(s)
                    refresh()
                    return
                }
            }
            pin = null
            message = "Code abgelaufen. Bitte noch einmal versuchen."
        } catch (e: Exception) {
            pin = null
            message = "Anmeldung fehlgeschlagen: keine Verbindung zu plex.tv"
        }
    }

    fun cancelLogin() { pin = null }

    fun logout() {
        sp.edit().remove("uri").remove("token").remove("machine").remove("name").apply()
        server = null
        serverName = null
        items = emptyList()
        continueItems = emptyList()
        images.evictAll()
        status = Status.NotConnected
    }

    fun cachedImage(item: PlexItem): Bitmap? = images.get(item.art)

    suspend fun loadImage(item: PlexItem): Bitmap? {
        images.get(item.art)?.let { return it }
        val s = server ?: return null
        return withContext(Dispatchers.IO) { client.loadImage(s, item.art) }?.also { images.put(item.art, it) }
    }

    fun clearImages() = images.evictAll()

    private fun loadServer(): PlexServer? {
        val uri = sp.getString("uri", null) ?: return null
        return PlexServer(uri, sp.getString("token", "")!!, sp.getString("machine", "")!!, sp.getString("name", "Plex")!!)
    }

    private fun saveServer(s: PlexServer) {
        sp.edit().putString("uri", s.uri).putString("token", s.token)
            .putString("machine", s.machineId).putString("name", s.name).apply()
        server = s
        serverName = s.name
    }
}
