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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Screen { Home, AllApps, Settings }

class MainActivity : ComponentActivity() {

    private lateinit var repo: AppRepository
    private lateinit var cache: ArtworkCache
    private lateinit var state: LauncherState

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

                    var screen by remember { mutableStateOf(Screen.Home) }
                    // Bei jeder Rückkehr neu prüfen (z. B. nach dem Einschalten der Bedienungshilfe)
                    val isDefault = remember(state.refreshTick) { HomeIntegration.isDefaultLauncher(this) }
                    val serviceOn = remember(state.refreshTick) { HomeIntegration.isServiceEnabled(this) }
                    var menuApp by remember { mutableStateOf<AppEntry?>(null) }

                    LaunchedEffect(state.homePressed) { screen = Screen.Home; menuApp = null }

                    // Zurück führt zur Startseite. Auf der Startseite selbst passiert nichts.
                    BackHandler { screen = Screen.Home }

                    Box(Modifier.fillMaxSize().launcherBackground(Backgrounds[state.background])) {
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                state = state,
                                onLaunch = ::launch,
                                onMenu = { menuApp = it },
                                onOpenAllApps = { screen = Screen.AllApps },
                                onOpenSettings = { screen = Screen.Settings },
                                homeButtonReady = isDefault || serviceOn,
                            )
                            Screen.AllApps -> AllAppsScreen(
                                state = state,
                                onLaunch = ::launch,
                                onMenu = { menuApp = it },
                            )
                            Screen.Settings -> SettingsScreen(
                                state = state,
                                versionName = versionName,
                                isDefaultLauncher = isDefault,
                                isServiceEnabled = serviceOn,
                                onOpenAccessibility = { openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                                onSetDefaultLauncher = { openSettings(Settings.ACTION_HOME_SETTINGS) },
                                onOpenSystemSettings = { openSettings(Settings.ACTION_SETTINGS) },
                            )
                        }
                    }

                    menuApp?.let { app ->
                        AppMenu(
                            app = app,
                            state = state,
                            onDismiss = { menuApp = null },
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
        if (Intent.ACTION_MAIN == intent.action) state.onHomePressed()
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
    }

    private fun launch(app: AppEntry) = safeStart(repo.launchIntent(app))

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
        if (toast) Toast.makeText(this, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show()
        false
    } catch (_: SecurityException) {
        if (toast) Toast.makeText(this, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show()
        false
    }

    private companion object {
        const val RELEASE_DELAY_MS = 30_000L
    }
}
