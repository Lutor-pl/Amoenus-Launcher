package app.amoenus.launcher

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dehaze
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Thunderstorm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TileShape = RoundedCornerShape(14.dp)

/**
 * Startseite: großes Plex-Hintergrundbild mit Infos, Uhr oben rechts, Zahnrad oben links
 * und unten die Glasleiste mit Favoriten + „Alle Apps“.
 */
@Composable
fun HomeScreen(
    state: LauncherState,
    plex: PlexController,
    weather: WeatherController,
    wallpapers: Wallpapers,
    homeButtonReady: Boolean,
    focusTick: Int,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlexSetup: () -> Unit,
    onOpenPlexItem: (PlexItem) -> Unit,
    onRefreshPlex: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    onOpenInputs: () -> Unit = {},
    reorderPkg: String? = null,
    onReorderMove: (Int) -> Unit = {},
    onReorderDone: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Plex-Vorschau nur, wenn Plex verbunden ist und etwas zu zeigen hat; sonst ggf. Wetter
    val showHero = plex.isConnected && (state.showNewOnPlex.on || state.showContinueWatching.on)
    val showWeatherTiles = state.showWeather.on && !state.showNewOnPlex.on && weather.hasLocation
    LaunchedEffect(showWeatherTiles, weather.provider, weather.imperial, weather.locationName, focusTick) {
        if (showWeatherTiles) weather.refreshIfStale()
    }
    val heroItems = plex.heroItems(state.showContinueWatching.on, state.showNewOnPlex.on)
    var index by remember { mutableIntStateOf(0) }
    if (index >= heroItems.size) index = 0
    val current = heroItems.getOrNull(index)
    var heroFocused by remember { mutableStateOf(false) }
    val dockFocus = remember { FocusRequester() }

    LaunchedEffect(focusTick) { runCatching { dockFocus.requestFocus() } }

    // Automatisch weiterblättern, solange die Vorschau nicht ausgewählt ist
    LaunchedEffect(index, heroItems.size, heroFocused) {
        if (heroItems.size < 2 || heroFocused) return@LaunchedEffect
        delay(12_000)
        index = (index + 1) % heroItems.size
    }

    Box(modifier.fillMaxSize().launcherBackground(Backgrounds[state.background])) {
        state.customWallpaper?.let { CustomWallpaper(it, wallpapers) }
        if (current != null && showHero) HeroBackdrop(plex, current)

        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 26.dp)) {
            TopBar(state, homeButtonReady, onOpenSettings, onVoiceSearch, onOpenInputs)
            Spacer(Modifier.weight(0.35f))

            if (showHero && current != null) {
                HeroInfo(
                    item = current,
                    onOpen = { onOpenPlexItem(current) },
                    onStep = { d -> if (heroItems.isNotEmpty()) index = (index + d + heroItems.size) % heroItems.size },
                    onFocusChanged = { heroFocused = it },
                )
            } else if (showWeatherTiles) {
                WeatherTiles(weather)
            }
            Spacer(Modifier.weight(0.65f))

            if (showHero && heroItems.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    PagerDots(count = heroItems.size, current = index)
                    Spacer(Modifier.weight(1f))
                    plex.lastUpdated?.let {
                        Text(
                            tr("Zuletzt aktualisiert: ") + android.text.format.DateFormat.getTimeFormat(LocalContext.current).format(Date(it)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Glass.TextDim,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                    PillButton(tr("Aktualisieren"), onRefreshPlex)
                }
                Spacer(Modifier.height(14.dp))
            }

            Dock(state, dockFocus, onLaunch, onMenu, onOpenAllApps, reorderPkg, onReorderMove, onReorderDone)
        }
    }
}

// ---------------------------------------------------------------- Hintergrund

@Composable
private fun HeroBackdrop(plex: PlexController, item: PlexItem) {
    val enabled = LocalArtworkEnabled.current
    val bitmap by produceState(if (enabled) plex.cachedImage(item) else null, item.art, enabled) {
        value = if (enabled) plex.loadImage(item) else null
    }
    Crossfade(targetState = bitmap, animationSpec = tween(700), label = "backdrop") { bmp ->
        if (bmp != null) {
            Box(Modifier.fillMaxSize()) {
                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                // Abdunkeln: links für die Schrift, unten für die Leiste
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.78f), 0.55f to Color.Black.copy(alpha = 0.25f), 1f to Color.Transparent)))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.45f), 0.2f to Color.Transparent)))
            }
        }
    }
}

// ---------------------------------------------------------------- Kopfzeile

@Composable
private fun TopBar(
    state: LauncherState,
    homeButtonReady: Boolean,
    onOpenSettings: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenInputs: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        RoundIconButton(Icons.Outlined.Settings, tr("Einstellungen"), onOpenSettings)
        if (state.showVoiceSearch.on) RoundIconButton(Icons.Outlined.Mic, tr("Sprachsuche"), onVoiceSearch, Modifier.padding(start = 8.dp))
        if (state.showInputs.on) RoundIconButton(Icons.Outlined.Input, tr("Eingänge"), onOpenInputs, Modifier.padding(start = 8.dp))
        if (!homeButtonReady) {
            Text(
                tr("Home-Taste einrichten"),
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFFFC37A),
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (state.showNetwork.on) NetworkIndicator(Modifier.padding(end = 22.dp))
        Clock(showDate = state.showDate.on, showTime = state.showTime.on)
    }
}

@Composable
private fun RoundIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.25f), focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Glass.Accent), shape = CircleShape)),
        modifier = modifier.size(52.dp),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.align(Alignment.Center).size(30.dp))
    }
}

/** WLAN, LAN oder offline; wird alle 10 Sekunden geprüft. */
@Composable
private fun NetworkIndicator(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val kind by produceState(networkKind(context)) {
        while (true) { value = networkKind(context); delay(10_000) }
    }
    val icon = when (kind) {
        1 -> Icons.Filled.Wifi
        2 -> Icons.Filled.SettingsEthernet
        else -> Icons.Filled.WifiOff
    }
    Icon(icon, contentDescription = null, tint = Color.White, modifier = modifier.size(30.dp))
}

@Suppress("DEPRECATION")
private fun networkKind(context: android.content.Context): Int {
    val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val info = cm.activeNetworkInfo ?: return 0
    if (!info.isConnected) return 0
    return if (info.type == android.net.ConnectivityManager.TYPE_ETHERNET) 2 else 1
}

@Composable
private fun Clock(showDate: Boolean, showTime: Boolean) {
    if (!showDate && !showTime) return
    val context = LocalContext.current
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val dayFormat = remember(I18n.lang) { SimpleDateFormat("EEEE d", I18n.locale) }
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(1000L - System.currentTimeMillis() % 1000L + 5L)
        }
    }
    Row(verticalAlignment = Alignment.Bottom) {
        if (showDate) Text(dayFormat.format(now), fontSize = 30.sp, color = Color.White)
        if (showTime) Text(timeFormat.format(now), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = if (showDate) 22.dp else 0.dp))
    }
}

// ---------------------------------------------------------------- Vorschau (Hero)

@Composable
private fun HeroInfo(item: PlexItem, onOpen: () -> Unit, onStep: (Int) -> Unit, onFocusChanged: (Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.06f), focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .onFocusChanged { focused = it.isFocused; onFocusChanged(it.isFocused) }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionLeft -> { onStep(-1); true }
                    Key.DirectionRight -> { onStep(+1); true }
                    else -> false
                }
            },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            // Etikett „● NEU BEI PLEX · FILM“
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .border(1.dp, if (focused) Glass.Accent else Color.White.copy(alpha = 0.5f), CircleShape)
                    .background(if (focused) Glass.Accent.copy(alpha = 0.2f) else Color.Transparent, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Box(Modifier.size(7.dp).background(Color.White, CircleShape))
                Text(
                    (if (item.continueWatching) tr("WEITERSCHAUEN · ") else tr("NEU BEI PLEX · ")) + tr(item.kind).uppercase(I18n.locale),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
                    color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(
                item.title,
                fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 14.dp),
            )
            item.episodeLabel?.let {
                Text(it, style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            MetaRow(item)
            if (item.summary.isNotBlank()) {
                Text(
                    item.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            if (focused) {
                Text(
                    tr("OK: in Plex öffnen   ◀ ▶ blättern"),
                    style = MaterialTheme.typography.labelLarge, color = Glass.Accent,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun MetaRow(item: PlexItem) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(top = 10.dp),
    ) {
        val meta = MaterialTheme.typography.titleMedium
        item.year?.let { Text("$it", style = meta, color = Color.White) }
        item.contentRating?.let {
            Text(
                it, style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        val remaining = item.remainingMs
        if (remaining != null) Text(tr("noch ") + formatDuration(remaining), style = meta, color = Glass.Accent)
        else item.durationMs?.let { Text(formatDuration(it), style = meta, color = Color.White) }
        item.rating?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(String.format(Locale.getDefault(), " %.1f", it), style = meta, color = Color.White)
            }
        }
        if (item.genres.isNotEmpty()) Text(item.genres.joinToString(" · "), style = meta, color = Color.White)
    }
}

private fun formatDuration(ms: Long): String {
    val h = ms / 3_600_000
    val m = (ms / 60_000) % 60
    return if (h > 0) tr("%d Std. %d Min.").format(h, m) else tr("%d Min.").format(m)
}

@Composable
private fun PagerDots(count: Int, current: Int) {
    if (count < 2) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            Box(
                Modifier
                    .height(8.dp)
                    .width(if (i == current) 30.dp else 8.dp)
                    .background(Color.White.copy(alpha = if (i == current) 0.95f else 0.5f), CircleShape),
            )
        }
    }
}

/** Eigenes Hintergrundbild; wird im Hintergrund (nach 30 s) wie alle Bilder freigegeben. */
@Composable
private fun CustomWallpaper(path: String, wallpapers: Wallpapers) {
    val enabled = LocalArtworkEnabled.current
    val bmp by produceState<android.graphics.Bitmap?>(null, path, enabled) {
        value = if (enabled) withContext(Dispatchers.IO) { wallpapers.fullImage(path) } else null
    }
    bmp?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
}

/** Zwei Glas-Kacheln „HEUTE“ und „MORGEN“ mit Symbol, Temperatur und Regenwahrscheinlichkeit. */
@Composable
private fun WeatherTiles(weather: WeatherController) {
    val report = weather.report
    Column(Modifier.padding(horizontal = 16.dp)) {
        weather.locationName?.let { Text(it, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 14.dp)) }
        when {
            report == null && weather.loading -> Text(tr("Wetter wird geladen …"), style = MaterialTheme.typography.titleMedium, color = Glass.TextDim)
            report == null -> Text(tr("Wetter nicht verfügbar"), style = MaterialTheme.typography.titleMedium, color = Glass.TextDim)
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    report.days.forEach { d -> WeatherTile(d, weather.imperial) }
                }
                Text(tr("Daten: %s").format(report.source), style = MaterialTheme.typography.bodySmall, color = Glass.TextDim, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

@Composable
private fun WeatherTile(d: WeatherDay, imperial: Boolean) {
    val unit = if (imperial) "°F" else "°"
    fun t(v: Double?) = v?.let { "%.0f".format(Locale.getDefault(), it) + unit } ?: "–"
    Column(Modifier.width(250.dp).glass(RoundedCornerShape(24.dp), alpha = 0.6f).padding(18.dp)) {
        Text(tr(d.label), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = Color.White.copy(alpha = 0.85f))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Icon(weatherIcon(d.code), contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
            Text(if (d.now != null) t(d.now) else t(d.max), fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 12.dp))
        }
        Text(tr(WeatherController.describe(d.code)), style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(top = 4.dp))
        Text("${t(d.max)} / ${t(d.min)}", style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim)
        d.rainChance?.let { Text(tr("Regen %d %%").format(it), style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim) }
        d.wind?.let { Text(tr("Wind %.0f %s").format(Locale.getDefault(), it, if (imperial) "mph" else "km/h"), style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim) }
    }
}

private fun weatherIcon(code: Int) = when (code) {
    0 -> Icons.Outlined.WbSunny
    1, 2 -> Icons.Outlined.WbCloudy
    3 -> Icons.Outlined.Cloud
    45, 48 -> Icons.Outlined.Dehaze
    in 51..67, in 80..82 -> Icons.Outlined.WaterDrop
    in 71..77, 85, 86 -> Icons.Outlined.AcUnit
    in 95..99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, icon: Boolean = true) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f), contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.28f), focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)), shape = RoundedCornerShape(16.dp)),
            focusedBorder = Border(BorderStroke(2.dp, Glass.Accent), shape = RoundedCornerShape(16.dp)),
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)) {
            if (icon) Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(22.dp).padding(end = 2.dp))
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = if (icon) 8.dp else 0.dp))
        }
    }
}

// ---------------------------------------------------------------- Leiste

@Composable
private fun Dock(
    state: LauncherState,
    firstFocus: FocusRequester,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    reorderPkg: String?,
    onReorderMove: (Int) -> Unit,
    onReorderDone: () -> Unit,
) {
    val favorites = state.favoriteApps()
    val slots = state.dockSlots
    val requesters = remember(slots) { List(slots) { FocusRequester() } }
    // Beim Verschieben wandert der Fokus mit der App mit
    LaunchedEffect(reorderPkg, favorites) {
        val i = favorites.indexOfFirst { it.packageName == reorderPkg }
        if (i >= 0) runCatching { requesters[i].requestFocus() }
    }
    if (reorderPkg != null) {
        Text(
            tr("◀ ▶  verschieben      OK  fertig"),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Kachelbreite so wählen, dass Plätze + „Alle Apps“ immer in eine Reihe passen (max. 150 dp)
        val gap = if (slots >= 7) 12.dp else 16.dp
        val tiles = slots + 1
        val tileWidth = ((maxWidth - 36.dp - gap * (tiles - 1)) / tiles).coerceAtMost(150.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier
                .let { if (state.dockShadow.on) it.shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black, spotColor = Color.Black) else it }
                .let { if (state.dockDark.on) it.background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(28.dp)) else it }
                // „Unschärfe“: echte Weichzeichnung gibt es unter Android 9 nicht, eine dichtere Glasfläche wirkt ähnlich
                .glass(RoundedCornerShape(28.dp), alpha = if (state.dockFrosted.on) 0.72f else 0.35f)
                .padding(horizontal = 18.dp, vertical = 16.dp)
                // Im Verschiebe-Modus gehören alle Tasten der Leiste
                .onPreviewKeyEvent { e ->
                    if (reorderPkg == null) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> if (e.type == KeyEventType.KeyDown) onReorderMove(-1)
                        Key.DirectionRight -> if (e.type == KeyEventType.KeyDown) onReorderMove(+1)
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Back ->
                            if (e.type == KeyEventType.KeyUp) onReorderDone()
                        else -> Unit
                    }
                    true
                },
        ) {
            for (slot in 0 until slots) {
                val tile = Modifier.width(tileWidth).focusRequester(requesters[slot]).let { if (slot == 0) it.focusRequester(firstFocus) else it }
                val app = favorites.getOrNull(slot)
                if (app != null) {
                    val moving = app.packageName == reorderPkg
                    AppCard(
                        app = app, onClick = { onLaunch(app) }, onMenu = { onMenu(app) },
                        modifier = if (moving) tile.border(4.dp, Color.White, TileShape) else tile,
                    )
                } else {
                    DockTile(onClick = onOpenAllApps, onLongClick = onOpenAllApps, modifier = tile) {
                        Icon(Icons.Filled.Add, contentDescription = tr("App hinzufügen"), tint = Color.White.copy(alpha = 0.6f))
                    }
                }
            }
            DockTile(onClick = onOpenAllApps, modifier = Modifier.width(tileWidth)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppsGridIcon(if (tileWidth < 100.dp) 20.dp else 24.dp)
                    // Bei sehr schmalen Kacheln nur das Symbol
                    if (tileWidth >= 100.dp) Text(tr("Alle Apps"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun DockTile(onClick: () -> Unit, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(16f / 9f).okKeys(onClick, onLongClick),
        shape = CardDefaults.shape(TileShape),
        colors = CardDefaults.colors(containerColor = Color.White.copy(alpha = 0.12f)),
        scale = CardDefaults.scale(focusedScale = 1.1f),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), shape = TileShape),
            focusedBorder = LocalLook.current.focusBorder.let { w -> if (w > 0.dp) Border(BorderStroke(w, Glass.Accent), shape = TileShape) else Border.None },
        ),
        glow = CardDefaults.glow(focusedGlow = Glow(Glass.Accent.copy(alpha = 0.6f), 14.dp)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** 3×3 Quadrate, das Symbol für „Alle Apps“. */
@Composable
fun AppsGridIcon(size: androidx.compose.ui.unit.Dp = 24.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val step = this.size.width / 3f
        val s = step * 0.72f
        for (row in 0..2) for (col in 0..2) {
            drawRoundRect(
                color, topLeft = Offset(step * col + (step - s) / 2, step * row + (step - s) / 2),
                size = androidx.compose.ui.geometry.Size(s, s),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.2f),
            )
        }
    }
}
