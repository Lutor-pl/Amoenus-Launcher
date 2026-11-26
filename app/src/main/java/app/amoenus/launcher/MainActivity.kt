package app.amoenus.launcher

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.core.content.ContextCompat
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var repo: AppRepository
    private lateinit var cache: ArtworkCache
    private lateinit var state: LauncherState
    private lateinit var plex: PlexEngine
    private lateinit var weather: WeatherController
    private lateinit var wallpapers: Wallpapers
    private var afterStoragePermission: (() -> Unit)? = null

    private val artworkEnabled = mutableStateOf(true)
    private val handler = Handler(Looper.getMainLooper())

    /** Bilder erst nach einer Weile im Hintergrund freigeben, damit kurze App-Wechsel flüssig bleiben. */
    private val releaseArtwork = Runnable { freeArtwork() }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            intent.data?.schemeSpecificPart?.let { cache.clear() }
            state.requestRefresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = AppRepository(this)
        state = LauncherState(LauncherPrefs(this))
        I18n.init(this)
        plex = PlexEngine(this)
        weather = WeatherController(this)
        wallpapers = Wallpapers(this)
        if (intent?.getBooleanExtra(HomeIntegration.EXTRA_OPEN_ALL_APPS, false) == true) state.requestAllApps()

        val memoryClassMb = (getSystemService(ACTIVITY_SERVICE) as ActivityManager).memoryClass
        cache = ArtworkCache(minOf(memoryClassMb * 1024 * 1024 / 8, 16 * 1024 * 1024))
        val source = ArtworkSource(repo, cache)

        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_EXPORTED,
        )

        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CompositionLocalProvider(
                    LocalArtworkEnabled provides artworkEnabled.value,
                    LocalArtworkSource provides source,
                ) {
                    LaunchedEffect(state.refreshTick) {
                        state.onAppsLoaded(withContext(Dispatchers.IO) { repo.loadApps() })
                    }

                    var panel by remember { mutableStateOf(Panel.None) }
                    var appsTab by remember { mutableStateOf(AppsTab.All) }
                    // Nach dem Schließen eines Fensters den Fokus zurück in die Leiste holen
                    var dockFocusTick by remember { mutableIntStateOf(0) }
                    val scope = rememberCoroutineScope()
                    // Bei jeder Rückkehr neu prüfen (z. B. nach dem Einschalten der Bedienungshilfe)
                    val isDefault = remember(state.refreshTick) { HomeIntegration.isDefaultLauncher(this) }
                    val serviceOn = remember(state.refreshTick) { HomeIntegration.isServiceEnabled(this) }
                    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
                    var menuFromSettings by remember { mutableStateOf(false) }
                    var reorderPkg by remember { mutableStateOf<String?>(null) }

                    fun closeAll() { panel = Panel.None; menuApp = null; reorderPkg = null; dockFocusTick++ }
                    LaunchedEffect(state.homePressed) { closeAll() }
                    LaunchedEffect(state.allAppsRequested) {
                        if (state.allAppsRequested > 0) { menuApp = null; reorderPkg = null; panel = Panel.AllApps }
                    }

                    // Plex: automatisch höchstens alle 6 Stunden abgleichen (Daten und Vorschaubilder).
                    // Dazwischen zeigt Amoenus den Zwischenspeicher; „Aktualisieren“ gleicht sofort ab.
                    val plexWanted = plex.configured && (state.showNewOnPlex.on || state.showContinueWatching.on)
                    LaunchedEffect(plexWanted) {
                        while (plexWanted) {
                            plex.autoRefresh()
                            kotlinx.coroutines.delay(15 * 60_000L)
                        }
                    }
                    LaunchedEffect(state.refreshTick) { if (plexWanted) plex.autoRefresh() }
                    // Welcher Schalter nach erfolgreicher Plex-Verbindung eingeschaltet wird
                    var plexToggle by remember { mutableStateOf<LauncherState.Toggle?>(null) }

                    // Zurück: jeweils eine Ebene höher, ganz oben zur Startseite. Auf der Startseite passiert nichts.
                    val goBack: () -> Unit = {
                        when (panel) {
                            Panel.None -> Unit
                            else -> if (panel.parent == Panel.None) closeAll() else panel = panel.parent
                        }
                    }
                    BackHandler(onBack = goBack)

                    Box(Modifier.fillMaxSize()) {
                      CompositionLocalProvider(LocalPanelBack provides goBack, LocalLook provides state.look()) {
                        // Solange ein Fenster offen ist, kann die Auswahl die Startseite nicht betreten
                        val windowOpen = panel != Panel.None || menuApp != null
                        HomeScreen(
                            modifier = Modifier.blockEnter(windowOpen).focusGroup(),
                            // Alle Apps / Bild auswählen füllen den ganzen Bildschirm: Startseite darunter nicht zeichnen
                            covered = panel == Panel.AllApps || panel == Panel.Wallpaper,
                            state = state,
                            plex = plex,
                            weather = weather,
                            wallpapers = wallpapers,
                            homeButtonReady = isDefault || serviceOn,
                            focusTick = dockFocusTick,
                            onLaunch = ::launch,
                            onMenu = { menuFromSettings = false; menuApp = it },
                            onOpenAllApps = { panel = Panel.AllApps },
                            onOpenSettings = { panel = Panel.Settings },
                            onOpenPlexItem = ::openInPlex,
                            onRefreshPlex = { scope.launch { plex.refresh() } },
                            onVoiceSearch = ::voiceSearch,
                            onOpenInputs = { panel = Panel.Inputs },
                            reorderPkg = reorderPkg,
                            onReorderMove = { d -> reorderPkg?.let { state.moveFavorite(it, d) } },
                            onReorderDone = { reorderPkg = null },
                        )
                        when (panel) {
                            Panel.None -> Unit
                            Panel.Settings -> SettingsPanel(
                                homeButtonReady = isDefault || serviceOn,
                                versionName = versionName,
                                onOpen = { if (it == Panel.Apps) appsTab = AppsTab.All; panel = it },
                                onSystemSettings = { openSettings(Settings.ACTION_SETTINGS) },
                            )
                            Panel.Language -> LanguagePanel()
                            Panel.Interface -> InterfacePanel(state) { panel = it }
                            Panel.InterfaceApps -> InterfaceAppsPanel(state, plex, onConnectFor = { plexToggle = it; panel = Panel.PlexConnect }) { panel = it }
                            Panel.AppsDesign -> AppsDesignPanel(state)
                            Panel.PlexConnect, Panel.TokenHelp -> PlexConnectDialog(
                                plex,
                                onConnected = { plexToggle?.set(true); plexToggle = null; panel = Panel.InterfaceApps },
                                onCancel = { plexToggle = null; panel = Panel.InterfaceApps },
                            )
                            Panel.Weather -> WeatherPanel(state, weather) { panel = it }
                            Panel.WeatherLocation -> WeatherLocationPanel(weather) { panel = Panel.Weather }
                            Panel.DockCount -> DockCountPanel(state)
                            Panel.Wallpaper -> WallpaperPicker(state, wallpapers, onBack = goBack, requestStorage = ::withStoragePermission)
                            Panel.StatusBar -> StatusBarPanel(state)
                            Panel.Appearance -> AppearancePanel(state)
                            Panel.HomeButton -> HomeButtonPanel(isDefault, serviceOn) {
                                openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            }
                            Panel.Apps -> AppsPanel(
                                state = state,
                                tab = appsTab,
                                onTab = { appsTab = it },
                                onMenu = { menuFromSettings = true; menuApp = it },
                                menuOpen = menuApp != null,
                            )
                            Panel.AllApps -> AllAppsScreen(state, onLaunch = ::launch, onMenu = { menuApp = it }, onBack = goBack, menuOpen = menuApp != null)
                            Panel.Inputs -> InputsPanel(::openInput)
                        }
                      }
                    }

                    menuApp?.let { app ->
                        AppMenu(
                            app = app,
                            state = state,
                            onDismiss = {
                                // Menü aus der Favoritenleiste: Ist die App danach nicht mehr in der Leiste
                                // (abgeheftet oder ausgeblendet), die Auswahl zurück auf die Leiste setzen
                                val gone = state.favoriteApps().none { it.packageName == app.packageName }
                                menuApp = null
                                if (panel == Panel.None && gone) dockFocusTick++
                            },
                            onOpen = { launch(app) },
                            allowReorder = !menuFromSettings,
                            onReorder = { panel = Panel.None; reorderPkg = app.packageName },
                            onAppInfo = { openAppInfo(app.packageName) },
                            onUninstall = { uninstall(app.packageName) },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(HomeIntegration.EXTRA_OPEN_ALL_APPS, false)) state.requestAllApps()
        else if (Intent.ACTION_MAIN == intent.action) state.onHomePressed()
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(releaseArtwork)
        artworkEnabled.value = true
        state.requestRefresh()
    }

    override fun onStop() {
        super.onStop()
        handler.postDelayed(releaseArtwork, RELEASE_DELAY_MS)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Das System braucht Speicher: Bilder sofort freigeben, wenn wir nicht sichtbar sind.
        @Suppress("DEPRECATION")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND && !isVisibleToUser()) freeArtwork()
    }

    override fun onDestroy() {
        handler.removeCallbacks(releaseArtwork)
        unregisterReceiver(packageReceiver)
        super.onDestroy()
    }

    private fun isVisibleToUser() = lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)

    private fun freeArtwork() {
        artworkEnabled.value = false // Kacheln lassen ihre Bitmaps los
        cache.clear()                // Cache gibt seine Referenzen frei
        plex.clearMemory()           // Plex-Bilder ebenso (liegen weiter auf der Box)
        wallpapers.clearThumbs()     // Vorschaubilder eigener Hintergründe
    }

    private fun launch(app: AppEntry) = safeStart(repo.launchIntent(app))

    /** Zum Durchsuchen von TV-Speicher und USB-Stick braucht es die Leseberechtigung. */
    private fun withStoragePermission(then: () -> Unit) {
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33) "android.permission.READ_MEDIA_IMAGES" else android.Manifest.permission.READ_EXTERNAL_STORAGE
        if (android.os.Build.VERSION.SDK_INT < 23 || checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED) { then(); return }
        afterStoragePermission = then
        requestPermissions(arrayOf(perm), REQUEST_STORAGE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_STORAGE) return
        if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) afterStoragePermission?.invoke()
        else Toast.makeText(this, tr("Zugriff auf Medien erforderlich"), Toast.LENGTH_SHORT).show()
        afterStoragePermission = null
    }

    /** Sprachsuche: Google Assistant bzw. Sprachsuche des Systems. */
    private fun voiceSearch() {
        if (safeStart(Intent(Intent.ACTION_ASSIST), toast = false)) return
        if (safeStart(Intent(Intent.ACTION_VOICE_COMMAND), toast = false)) return
        safeStart(Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH))
    }

    /** TV-Eingang (HDMI, Antenne …) über das System öffnen. */
    private fun openInput(inputId: String) {
        safeStart(Intent(Intent.ACTION_VIEW, android.media.tv.TvContract.buildChannelUriForPassthroughInput(inputId)))
    }

    /** Öffnet die Seite des Titels in der Plex-App (Link wie im Plex Launcher); danach wird nicht neu geladen. */
    private fun openInPlex(item: PlexMediaItem) {
        val link = plex.deepLink(item)
        if (link != null) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(link))
            if (link.startsWith("plex://")) view.setPackage(PLEX_PACKAGE)
            if (safeStart(view, toast = false)) return
        }
        val launch = packageManager.getLeanbackLaunchIntentForPackage(PLEX_PACKAGE)
            ?: packageManager.getLaunchIntentForPackage(PLEX_PACKAGE)
        if (launch != null) safeStart(launch)
        else Toast.makeText(this, tr("Plex-App ist nicht installiert"), Toast.LENGTH_SHORT).show()
    }

    private fun openAppInfo(pkg: String) = safeStart(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))
    )

    @Suppress("DEPRECATION")
    private fun uninstall(pkg: String) = safeStart(
        Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.fromParts("package", pkg, null))
    )

    private fun openSettings(action: String) {
        if (!safeStart(Intent(action), toast = false)) safeStart(Intent(Settings.ACTION_SETTINGS))
    }

    private fun safeStart(intent: Intent, toast: Boolean = true): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        if (toast) Toast.makeText(this, tr("Kann nicht geöffnet werden"), Toast.LENGTH_SHORT).show()
        false
    } catch (_: SecurityException) {
        if (toast) Toast.makeText(this, tr("Kann nicht geöffnet werden"), Toast.LENGTH_SHORT).show()
        false
    }

    private companion object {
        const val RELEASE_DELAY_MS = 30_000L
        const val REQUEST_STORAGE = 7
        const val PLEX_PACKAGE = "com.plexapp.android"
    }
}
