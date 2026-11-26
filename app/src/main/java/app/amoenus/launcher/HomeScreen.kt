package app.amoenus.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dehaze
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TileShape = RoundedCornerShape(14.dp)
private val PlexShadow = Shadow(Color(0x73000000), Offset(0f, 1f), 10f)
private fun plexStyle(size: Float, weight: FontWeight = FontWeight.Normal, color: Color = Color.White, line: Float = 0f) =
    TextStyle(fontSize = size.sp, fontWeight = weight, color = color, shadow = PlexShadow, lineHeight = if (line > 0) (size * line).sp else androidx.compose.ui.unit.TextUnit.Unspecified)

/**
 * Startseite. Seite 1: Statusleiste, Wetter oben mittig, „Neu bei Plex“ und die Favoritenleiste.
 * Seite 2 (mit ▼ aus der Leiste): „Weiterschauen“ aus der Plex-Integration.
 */
@Composable
fun HomeScreen(
    state: LauncherState,
    plex: PlexEngine,
    weather: WeatherController,
    wallpapers: Wallpapers,
    homeButtonReady: Boolean,
    focusTick: Int,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlexItem: (PlexMediaItem) -> Unit,
    onRefreshPlex: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    onOpenInputs: () -> Unit = {},
    reorderPkg: String? = null,
    onReorderMove: (Int) -> Unit = {},
    onReorderDone: () -> Unit = {},
    covered: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val showBanner = state.showNewOnPlex.on && plex.configured && plex.featured.isNotEmpty()
    val showContinue = state.showContinueWatching.on && plex.configured && plex.continueWatching.isNotEmpty()
    val showWeather = state.showWeather.on && weather.hasLocation
    // Wie im Plex Launcher: sofort bei jeder Änderung der Einstellungen, danach alle 30 Minuten
    LaunchedEffect(showWeather, weather.settingsKey) {
        while (showWeather) {
            weather.refresh()
            // Nach einem Fehler (z. B. kurze Störung beim Dienst) schon nach 1 Minute erneut versuchen
            delay(if (weather.failed) 60_000L else WeatherController.REFRESH_MS)
        }
    }

    val dockFocus = remember { FocusRequester() }
    val gearFocus = remember { FocusRequester() }
    val bannerFocus = remember { FocusRequester() }
    val refreshFocus = remember { FocusRequester() }
    val continueFocus = remember { FocusRequester() }
    val continueRefreshFocus = remember { FocusRequester() }
    LaunchedEffect(focusTick) {
        androidx.compose.runtime.withFrameNanos { } // Leiste ist nach dem Aufdecken erst ein Bild später da
        runCatching { dockFocus.requestFocus() }
    }

    // Fester Seitenwechsel statt Scrollen: ein Scroll-Bereich würde vergrößerte (fokussierte) Kacheln
    // automatisch ins Bild holen und dabei die zweite Seite aufblitzen lassen.
    var page by remember { mutableIntStateOf(0) }
    if (!showContinue) page = 0

    BoxWithConstraints(modifier.fillMaxSize().launcherBackground(Backgrounds[state.background])) {
        val pageH = maxHeight
        state.customWallpaper?.let { CustomWallpaper(it, wallpapers) }

        val shift by animateDpAsState(if (page == 1) pageH else 0.dp, tween(260), label = "page")
        // Leistung (Mi Box, Mali-450): Liegt ein großes Fenster (Alle Apps, Bild auswählen) darüber,
        // nur das Hintergrundbild zeichnen – Plex-Blase, Wetter und Leiste wären ohnehin kaum zu sehen.
        if (!covered) Box(Modifier.fillMaxSize().clipToBounds()) {
            // ------------------------------------------------ Seite 1
            Box(
                Modifier.fillMaxWidth().height(pageH).offset(y = -shift)
                    .onFocusChanged { if (it.hasFocus) page = 0 },
            ) {
                if (showBanner) {
                    NewOnPlexBanner(
                        plex = plex,
                        onOpen = onOpenPlexItem,
                        onRefresh = onRefreshPlex,
                        bannerFocus = bannerFocus, refreshFocus = refreshFocus, gearFocus = gearFocus, dockFocus = dockFocus,
                        modifier = Modifier.fillMaxWidth().padding(top = 56.dp).height(pageH - 56.dp - 140.dp),
                    )
                }
                TopBar(state, homeButtonReady, gearFocus, onOpenSettings, onVoiceSearch, onOpenInputs,
                    Modifier.align(Alignment.TopStart).verticalKeys(up = null, down = if (showBanner) bannerFocus else dockFocus))
                if (showWeather) WeatherTop(weather, Modifier.align(Alignment.TopCenter))
                Column(Modifier.align(Alignment.BottomCenter)) {
                    Dock(
                        state, dockFocus, onLaunch, onMenu, onOpenAllApps, reorderPkg, onReorderMove, onReorderDone,
                        upTarget = if (showBanner) bannerFocus else gearFocus,
                        downTarget = if (showContinue) continueFocus else null,
                    )
                }
            }
            // ------------------------------------------------ Seite 2: Weiterschauen
            if (showContinue) {
                Box(
                    Modifier.fillMaxWidth().height(pageH).offset(y = pageH - shift)
                        .onFocusChanged { if (it.hasFocus) page = 1 },
                ) {
                    ContinueWatchingPage(plex, onOpenPlexItem, onRefreshPlex, dockFocus, continueFocus, continueRefreshFocus)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Kopfzeile

@Composable
private fun TopBar(
    state: LauncherState,
    homeButtonReady: Boolean,
    gearFocus: FocusRequester,
    onOpenSettings: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenInputs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(start = 26.dp, end = 33.dp, top = 12.dp)) {
        val gap = Modifier.padding(end = 6.dp) // 20 % der Symbolbreite
        StatusButton(Icons.Outlined.Settings, tr("Einstellungen"), onOpenSettings, gap.focusRequester(gearFocus))
        if (state.showNetwork.on) NetworkIndicator(gap)
        if (state.showVoiceSearch.on) StatusButton(Icons.Outlined.Mic, tr("Sprachsuche"), onVoiceSearch, gap)
        if (state.showInputs.on) StatusButton(Icons.Outlined.Input, tr("Eingänge"), onOpenInputs, gap)
        if (!homeButtonReady) {
            Text(tr("Home-Taste einrichten"), fontSize = 10.sp, color = Color(0xFFFFC37A), modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.weight(1f))
        Clock(showDate = state.showDate.on, showTime = state.showTime.on)
    }
}

/** Symbol der Statusleiste (30 % kleiner). Mit „Lupe“ als kleine Glasblase. */
@Composable
private fun StatusButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (look.waterdropMenus) Color.White.copy(alpha = 0.10f) else Color.Transparent, contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.25f), focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (look.waterdropMenus) Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), shape = CircleShape) else Border.None,
            focusedBorder = Border(BorderStroke(look.focusBorder.coerceAtLeast(1.dp), Glass.Accent), shape = CircleShape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(Glass.Glow.copy(alpha = 0.6f), 8.dp)),
        modifier = modifier.size(30.dp).onFocusChanged { focused = it.isFocused },
    ) {
        Box(Modifier.fillMaxSize().waterdrop(look.waterdropMenus && focused, CircleShape, 1.6f), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp))
        }
    }
}

/** WLAN, LAN oder offline; wird alle 10 Sekunden geprüft. */
@Composable
private fun NetworkIndicator(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val kind by produceState(networkKind(context)) {
        while (true) { value = networkKind(context); delay(10_000) }
    }
    val icon = when (kind) { 1 -> Icons.Filled.Wifi; 2 -> Icons.Filled.SettingsEthernet; else -> Icons.Filled.WifiOff }
    Box(modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(14.dp))
    }
}

/** Wochentag, Tag und Uhrzeit in einem Schriftbild, dezent. */
@Composable
private fun Clock(showDate: Boolean, showTime: Boolean) {
    if (!showDate && !showTime) return
    val context = LocalContext.current
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val dayFormat = remember(I18n.lang) { SimpleDateFormat("EEEE d", I18n.locale) }
    val now by produceState(Date()) {
        while (true) { value = Date(); delay(1000L - System.currentTimeMillis() % 1000L + 5L) }
    }
    val text = listOfNotNull(if (showDate) dayFormat.format(now) else null, if (showTime) timeFormat.format(now) else null).joinToString("   ")
    Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.72f), letterSpacing = 0.3.sp)
}

// ---------------------------------------------------------------- Wetter

/** Größe der Wetteranzeige (15 % kleiner als zuvor); die Quellenangabe bleibt gut lesbar bei 7 sp. */
private const val WX = 0.85f

/** Eine Anzeige für heute und morgen, ganz oben mittig; der Hintergrund läuft weich ins Bild aus. */
@Composable
private fun WeatherTop(weather: WeatherController, modifier: Modifier = Modifier) {
    val report = weather.report
    if (report == null) {
        Text(
            if (weather.loading || !weather.failed) tr("Wetter wird geladen …") else tr("Wetter nicht verfügbar"),
            fontSize = 11.sp * WX, color = Color.White.copy(alpha = 0.75f), modifier = modifier.padding(top = 14.dp * WX),
        )
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(31.dp * WX),
        modifier = modifier
            .drawBehind {
                // elliptischer Verlauf: oben mittig 60 % Graphit, nach außen ganz weich auf 0
                val r = size.width / 2f
                scale(scaleX = 1f, scaleY = size.height / r, pivot = Offset(size.width / 2f, 0f)) {
                    drawCircle(
                        Brush.radialGradient(
                            0f to Glass.Graphite.copy(alpha = 0.6f), 0.45f to Glass.Graphite.copy(alpha = 0.6f),
                            0.70f to Glass.Graphite.copy(alpha = 0.35f), 0.88f to Glass.Graphite.copy(alpha = 0.12f), 1f to Color.Transparent,
                            center = Offset(size.width / 2f, 0f), radius = r,
                        ),
                        radius = r, center = Offset(size.width / 2f, 0f),
                    )
                }
            }
            .padding(start = 55.dp * WX, end = 55.dp * WX, top = 5.dp * WX, bottom = 24.dp * WX),
    ) {
        report.days.forEach { d -> WeatherDayView(d, weather.imperial) }
    }
    Text(tr("Daten: %s").format(tr(report.source)), fontSize = 7.sp, color = Color.White.copy(alpha = 0.55f),
        modifier = modifier.padding(top = 86.dp * WX))
}

@Composable
private fun WeatherDayView(d: WeatherDay, imperial: Boolean) {
    val unit = if (imperial) "°F" else "°"
    fun t(v: Double?) = v?.let { "%.0f".format(Locale.getDefault(), it) + unit } ?: "–"
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tr(d.label), fontSize = 10.sp * WX, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp * WX, color = Color.White.copy(alpha = 0.75f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(weatherIcon(d.condition), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp * WX))
            Text(if (d.now != null) t(d.now) else t(d.max), fontSize = 27.sp * WX, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 6.dp * WX))
        }
        Text("${tr(d.condition.title)} · ${t(d.max)} / ${t(d.min)}", fontSize = 11.sp * WX, color = Color.White.copy(alpha = 0.78f))
    }
}

private fun weatherIcon(c: WeatherCondition) = when (c) {
    WeatherCondition.Clear -> Icons.Outlined.WbSunny
    WeatherCondition.PartlyCloudy -> Icons.Outlined.WbCloudy
    WeatherCondition.Cloudy -> Icons.Outlined.Cloud
    WeatherCondition.Fog -> Icons.Outlined.Dehaze
    WeatherCondition.Drizzle, WeatherCondition.Rain, WeatherCondition.HeavyRain -> Icons.Outlined.WaterDrop
    WeatherCondition.Sleet, WeatherCondition.Snow, WeatherCondition.Hail -> Icons.Outlined.AcUnit
    WeatherCondition.Thunderstorm -> Icons.Outlined.Thunderstorm
    WeatherCondition.Wind -> Icons.Outlined.Air
}

// ---------------------------------------------------------------- Plex: gemeinsame Bausteine

@Composable
fun PlexKicker(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.22f))
            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
        Text(text, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp, color = Color.White), modifier = Modifier.padding(start = 6.dp))
    }
}

/** „2025 · FSK 12 · 2 Std. 6 Min. · ★ 7,4 · Krimi“ wie im Plex Launcher. */
@Composable
fun PlexMetaLine(item: PlexMediaItem, showRemaining: Boolean = false, showGenres: Boolean = false) {
    val style = plexStyle(12f, color = Color(0xEBFFFFFF))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        item.episodeLine?.let { Text(it, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        item.year?.let { Text(it, style = style) }
        item.contentRating?.takeIf { it.isNotBlank() }?.let { raw ->
            val v = raw.substringAfterLast('/')
            val label = if (raw.lowercase().startsWith("de/")) tr("FSK %s").format(v) else v
            Text(label, style = style.copy(fontSize = 10.5.sp), modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp))
        }
        item.durationMinutes?.let { Text(formatMinutes(it), style = style) }
        item.rating?.let { Text("★ " + String.format(I18n.locale, "%.1f", it), style = style) }
        if (showRemaining) item.remainingMinutes?.let { Text(tr("noch %s").format(formatMinutes(it)), style = style) }
        if (showGenres && item.genres.isNotEmpty()) Text(item.genres.take(2).joinToString(" · "), style = style, maxLines = 1)
    }
}

fun formatMinutes(min: Int): String {
    val h = min / 60; val m = min % 60
    return if (h > 0) tr("%d Std. %d Min.").format(h, m) else tr("%d Min.").format(m)
}

/** „⟳ Aktualisieren“ + „Zuletzt aktualisiert: 08:02“ (manueller Abgleich mit dem Plex-Server), links ausgerichtet. */
@Composable
private fun PlexRefreshRow(plex: PlexEngine, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        // Bleibt fokussierbar (sonst springt der Fokus aufs Banner und OK öffnet Plex); während des Abgleichs wirkungslos
        GlassButton(if (plex.loading) tr("Aktualisiere …") else tr("Aktualisieren"), { if (!plex.loading) onRefresh() }, icon = Icons.Filled.Refresh, styled = true)
        plex.lastUpdated?.let {
            Text(tr("Zuletzt aktualisiert: ") + android.text.format.DateFormat.getTimeFormat(context).format(Date(it)),
                style = plexStyle(10f, color = Color.White.copy(alpha = 0.8f)), modifier = Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
private fun PlexBackdrop(plex: PlexEngine, item: PlexMediaItem) {
    val enabled = LocalArtworkEnabled.current
    val bmp by produceState(if (enabled) plex.cachedImage(item.backdropImage, true) else null, item.backdropImage, enabled) {
        value = if (enabled) plex.image(item.backdropImage, true) else null
    }
    Crossfade(targetState = bmp, animationSpec = tween(600), label = "art") { b ->
        if (b != null) Image(b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize())
    }
}

// ---------------------------------------------------------------- Neu bei Plex

/**
 * Banner über der Favoritenleiste, wie im Plex Launcher: ◀ ▶ blättert (nur manuell), OK öffnet den Titel in Plex,
 * ▲ führt zum Zahnrad, ▼ zu „Aktualisieren“.
 */
@Composable
private fun NewOnPlexBanner(
    plex: PlexEngine,
    onOpen: (PlexMediaItem) -> Unit,
    onRefresh: () -> Unit,
    bannerFocus: FocusRequester,
    refreshFocus: FocusRequester,
    gearFocus: FocusRequester,
    dockFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val items = plex.featured
    var index by remember { mutableIntStateOf(0) }
    if (index >= items.size) index = 0
    val item = items.getOrNull(index) ?: return
    var focused by remember { mutableStateOf(false) }
    var okArmed by remember { mutableStateOf(false) }
    val look = LocalLook.current

    Box(
        modifier
            .focusRequester(bannerFocus)
            .onFocusChanged { focused = it.isFocused; if (!it.isFocused) okArmed = false }
            .onPreviewKeyEvent { e ->
                // Nur wenn das Banner selbst ausgewählt ist – sonst gehören die Tasten dem „Aktualisieren“-Knopf darin
                if (!focused) return@onPreviewKeyEvent false
                val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                // OK nur auslösen, wenn der Druck auch hier begonnen hat (nicht, wenn der Fokus mitten im Druck herkommt)
                if (ok) {
                    when (e.type) {
                        KeyEventType.KeyDown -> if (e.nativeKeyEvent.repeatCount == 0) okArmed = true
                        KeyEventType.KeyUp -> { if (okArmed) onOpen(item); okArmed = false }
                    }
                    return@onPreviewKeyEvent true
                }
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionRight -> { index = (index + 1) % items.size; true }
                    Key.DirectionLeft -> { index = (index - 1 + items.size) % items.size; true }
                    Key.DirectionUp -> { runCatching { gearFocus.requestFocus() }; true }
                    Key.DirectionDown -> { runCatching { refreshFocus.requestFocus() }; true }
                    else -> false
                }
            }
            .focusable(),
    ) {
        // Milchige Fläche + Bild + Glanz, zu allen Rändern weich ausgeblendet
        // Blase „Neu bei Plex“ (Fläche + Bild) mit 75 % Deckkraft; Text bleibt voll sichtbar
        Box(Modifier.fillMaxSize().alpha(0.75f).feather(smoother = true)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF96A6B6).copy(alpha = (if (focused) 0.72f else 0.65f) * 0.7f)))
            Box(Modifier.fillMaxHeight().fillMaxWidth(0.6f).align(Alignment.CenterEnd).fadeLeft()) { PlexBackdrop(plex, item) }
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x2EFFFFFF), Color.Transparent), center = Offset(200f, 0f), radius = 1400f)))
        }
        Column(Modifier.fillMaxSize().padding(start = 100.dp, end = 100.dp, top = 44.dp, bottom = 12.dp)) {
            // Titeltext oben; unten links Punkte, Hinweis und „Aktualisieren“
            Column(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(targetState = item, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) }, label = "text") { it ->
                    Column(Modifier.fillMaxWidth(0.5f)) {
                        PlexKicker(if (it.isMovie) tr("NEU BEI PLEX · FILM") else tr("NEU BEI PLEX · SERIE"))
                        Text(it.displayTitle, style = plexStyle(30f, FontWeight.ExtraBold, line = 1.05f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp))
                        Box(Modifier.padding(top = 8.dp)) { PlexMetaLine(it, showGenres = true) }
                        it.summary?.takeIf { s -> s.isNotBlank() }?.let { s ->
                            Text(s, style = plexStyle(12f, color = Color(0xE0FFFFFF), line = 1.45f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                }
            }
            // Unten links übereinander: Punkte der Vorschauen, Bedienhinweis, „Aktualisieren“
            Row(verticalAlignment = Alignment.CenterVertically) {
                items.indices.forEach { i ->
                    val w by animateDpAsState(if (i == index) 22.dp else 6.dp, tween(300), label = "dot")
                    Box(Modifier.padding(end = 6.dp).size(width = w, height = 6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = if (i == index) 0.95f else 0.5f)))
                }
            }
            // Platz bleibt immer reserviert, damit nichts springt; sichtbar nur, wenn die Blase ausgewählt ist
            Text(tr("OK: In Plex öffnen   ◀ ▶ blättern"), style = plexStyle(11f, color = Color(0xD9FFFFFF)),
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp).alpha(if (focused) 1f else 0f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlexRefreshRow(
                    plex, onRefresh,
                    Modifier.focusRequester(refreshFocus).verticalKeys(up = bannerFocus, down = dockFocus)
                        .focusProperties { left = FocusRequester.Cancel; right = FocusRequester.Cancel },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Plex-Integration: Weiterschauen

@Composable
private fun ContinueWatchingPage(
    plex: PlexEngine, onOpen: (PlexMediaItem) -> Unit, onRefresh: () -> Unit,
    dockFocus: FocusRequester, firstCard: FocusRequester, refreshFocus: FocusRequester,
) {
    val items = plex.continueWatching
    var focusedItem by remember(items) { mutableStateOf(items.firstOrNull()) }
    val item = focusedItem ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Bild des gewählten Titels: rechte Seite, zu allen Rändern weich
        Box(Modifier.align(Alignment.TopEnd).width(maxWidth * 0.62f).height(maxHeight * 0.74f).alpha(0.75f).feather(0.22f, 0.30f, smoother = true)) { PlexBackdrop(plex, item) } // Vorschaubild 75 % Deckkraft
        Column(Modifier.padding(start = 48.dp, top = 40.dp).width(maxWidth * 0.5f)) {
            AnimatedContent(targetState = item, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }, label = "info") { it ->
                Column {
                    PlexKicker(if (it.isEpisode) tr("WEITERSCHAUEN · FOLGE") else tr("WEITERSCHAUEN · FILM"))
                    Text(it.displayTitle, style = plexStyle(30f, FontWeight.ExtraBold, line = 1.05f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp))
                    Box(Modifier.padding(top = 8.dp)) { PlexMetaLine(it) }
                    it.summary?.takeIf { s -> s.isNotBlank() }?.let { s ->
                        Text(s, style = plexStyle(12f, color = Color(0xE0FFFFFF), line = 1.45f), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                    }
                    it.progress?.let { p ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                            Box(Modifier.width(210.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) {
                                Box(Modifier.fillMaxHeight().fillMaxWidth(p).background(Glass.PlexOrange))
                            }
                            it.remainingMinutes?.let { r -> Text(tr("noch %s").format(formatMinutes(r)), style = plexStyle(11f, FontWeight.Bold), modifier = Modifier.padding(start = 10.dp)) }
                        }
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 28.dp)) {
            // „Aktualisieren“ links über der Überschrift „Weiterschauen“
            Column(Modifier.fillMaxWidth().padding(start = 48.dp, end = 36.dp)) {
                PlexRefreshRow(plex, onRefresh, Modifier.focusRequester(refreshFocus).verticalKeys(up = dockFocus, down = firstCard))
                Text(tr("Weiterschauen"), style = plexStyle(13f, FontWeight.Bold), modifier = Modifier.padding(top = 14.dp))
            }
            LazyRow(
                modifier = Modifier.verticalKeys(up = refreshFocus, down = null),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 14.dp),
            ) {
                itemsIndexed(items, key = { _, it -> it.key }) { i, it ->
                    ContinueCard(plex, it, onFocus = { focusedItem = it }, onOpen = { onOpen(it) },
                        modifier = if (i == 0) Modifier.focusRequester(firstCard) else Modifier)
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(plex: PlexEngine, item: PlexMediaItem, onFocus: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val enabled = LocalArtworkEnabled.current
    val bmp by produceState(if (enabled) plex.cachedImage(item.landscapeImage, false) else null, item.landscapeImage, enabled) {
        value = if (enabled) plex.image(item.landscapeImage, false) else null
    }
    Column(Modifier.width(200.dp)) {
        Card(
            onClick = onOpen,
            modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f).onFocusChanged { if (it.isFocused) onFocus() },
            shape = CardDefaults.shape(TileShape),
            colors = CardDefaults.colors(containerColor = Color.White.copy(alpha = 0.10f)),
            scale = CardDefaults.scale(focusedScale = 1.06f),
            border = CardDefaults.border(focusedBorder = if (look.focusBorder > 0.dp) Border(BorderStroke(look.focusBorder + 1.dp, Glass.Accent), shape = TileShape) else Border.None),
            glow = CardDefaults.glow(focusedGlow = Glow(Glass.Glow.copy(alpha = 0.85f), 18.dp)),
        ) {
            Box(Modifier.fillMaxSize()) {
                bmp?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                item.progress?.let { p ->
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(Color.Black.copy(alpha = 0.4f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(p).background(Glass.PlexOrange))
                    }
                }
            }
        }
        Text(item.displayTitle, style = plexStyle(12f, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        val sub = listOfNotNull(item.episodeLine?.substringBeforeLast(" · "), item.remainingMinutes?.let { tr("noch %s").format(formatMinutes(it)) }).joinToString(" · ")
        if (sub.isNotBlank()) Text(sub, style = plexStyle(10f, color = Color.White.copy(alpha = 0.7f)), maxLines = 1)
    }
}

// ---------------------------------------------------------------- Hintergrund

/** Eigenes Hintergrundbild; wird im Hintergrund (nach 30 s) wie alle Bilder freigegeben. */
@Composable
private fun CustomWallpaper(path: String, wallpapers: Wallpapers) {
    val enabled = LocalArtworkEnabled.current
    val bmp by produceState<android.graphics.Bitmap?>(null, path, enabled) {
        value = if (enabled) withContext(Dispatchers.IO) { wallpapers.fullImage(path) } else null
    }
    bmp?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
}

// ---------------------------------------------------------------- Favoritenleiste

/** Nur echte Favoriten (keine Platzhalter) und „Alle Apps“; wächst bis zur eingestellten Anzahl. */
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
    upTarget: FocusRequester,
    downTarget: FocusRequester?,
) {
    val favorites = state.favoriteApps()
    val slots = state.dockSlots
    val requesters = remember(slots) { List(slots) { FocusRequester() } }
    LaunchedEffect(reorderPkg, favorites) {
        val i = favorites.indexOfFirst { it.packageName == reorderPkg }
        if (i >= 0) runCatching { requesters[i].requestFocus() }
    }
    val allAppsFocus = remember { FocusRequester() }
    if (reorderPkg != null) {
        Text(
            tr("◀ ▶  verschieben      OK  fertig"),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), textAlign = TextAlign.Center,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Kachelbreite nach der eingestellten Anzahl, damit die Leiste beim Hinzufügen nur wächst
        val gap = if (slots >= 7) 12.dp else 16.dp
        val tiles = slots + 1
        val tileWidth = ((maxWidth - DockPadH * 2 - gap * (tiles - 1)) / tiles).coerceAtMost(150.dp)
        // Festes Design der Leiste (unabhängig von „Darstellung“): halbdunkles Glas, 40 % Deckkraft,
        // ohne Rahmen und Schatten, zu allen Seiten weich in das Hintergrundbild auslaufend.
        Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier.matchParentSize().feather(horizontalEdge = 0.06f, verticalEdge = 0.32f)
                .background(Color(0xFF0A0C10).copy(alpha = 0.40f))
                .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f), 0.45f to Color.Transparent)),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier
                .padding(horizontal = DockPadH, vertical = 34.dp)
                .onPreviewKeyEvent { e ->
                    if (reorderPkg == null) {
                        // Feste Wege: ▲ Banner bzw. Zahnrad, ▼ Weiterschauen (falls an)
                        val target = when (e.key) { Key.DirectionUp -> upTarget; Key.DirectionDown -> downTarget; else -> return@onPreviewKeyEvent false }
                        if (e.type == KeyEventType.KeyDown) target?.let { runCatching { it.requestFocus() } }
                        return@onPreviewKeyEvent true
                    }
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
            favorites.forEachIndexed { slot, app ->
                val tile = Modifier.width(tileWidth).focusRequester(requesters[slot]).let { if (slot == 0) it.focusRequester(firstFocus) else it }
                AppCard(
                    app = app, onClick = { onLaunch(app) }, onMenu = { onMenu(app) },
                    modifier = if (app.packageName == reorderPkg) tile.border(4.dp, Color.White, TileShape) else tile,
                )
            }
            val allMod = Modifier.width(tileWidth).focusRequester(allAppsFocus).let { if (favorites.isEmpty()) it.focusRequester(firstFocus) else it }
            DockTile(onClick = onOpenAllApps, modifier = allMod) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppsGridIcon(if (tileWidth < 100.dp) 20.dp else 24.dp)
                    if (tileWidth >= 100.dp) Text(tr("Alle Apps"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        }
    }
}

/** Innenabstand der Leiste links/rechts (Platz für den weichen Übergang). */
private val DockPadH = 44.dp

@Composable
private fun DockTile(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val look = LocalLook.current
    var focused by remember { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(16f / 9f).onFocusChanged { focused = it.isFocused }.okKeys(onClick, onClick),
        shape = CardDefaults.shape(TileShape),
        colors = CardDefaults.colors(containerColor = Color.White.copy(alpha = 0.12f)),
        scale = CardDefaults.scale(focusedScale = if (look.waterdropApps) 1.13f else 1.1f),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), shape = TileShape),
            focusedBorder = if (look.focusBorder > 0.dp) Border(BorderStroke(look.focusBorder + 1.dp, Glass.Accent), shape = TileShape) else Border.None,
        ),
        glow = CardDefaults.glow(focusedGlow = Glow(Glass.Glow.copy(alpha = 0.85f), 18.dp)),
    ) {
        Box(Modifier.fillMaxSize().waterdrop(look.waterdropApps && focused, TileShape, 1.54f), contentAlignment = Alignment.Center) { content() }
    }
}

@Suppress("DEPRECATION")
private fun networkKind(context: android.content.Context): Int {
    val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val info = cm.activeNetworkInfo ?: return 0
    if (!info.isConnected) return 0
    return if (info.type == android.net.ConnectivityManager.TYPE_ETHERNET) 2 else 1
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
