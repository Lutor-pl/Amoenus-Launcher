package app.amoenus.launcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import java.util.Locale

/** Alle Fenster; `parentName` ist das Fenster, zu dem Zurück führt (null = Startseite). */
enum class Panel(val parentName: String?) {
    None(null), Settings(null), Interface("Settings"), InterfaceApps("Interface"), Weather("InterfaceApps"),
    WeatherLocation("Weather"), DockCount("Interface"), Wallpaper("Interface"),
    StatusBar("Interface"), Appearance("Interface"), Language("Settings"),
    AppsDesign("Interface"), PlexConnect("InterfaceApps"), TokenHelp("PlexConnect"),
    HomeButton("Settings"), Apps("Settings"), AllApps(null), Inputs(null);

    val parent: Panel get() = parentName?.let { valueOf(it) } ?: None
}
enum class AppsTab(val title: String) { All("Alle Apps"), Favorites("Favoriten"), Hidden("Ausgeblendete Apps") }

/** Was die Zurück-Taste in einem Fenster tut (von der Activity gesetzt). */
val LocalPanelBack = compositionLocalOf<() -> Unit> { {} }

/** Zurück abfangen, bevor Compose sie zum Verlassen des Fokus nutzt; Fokus bleibt im Fenster. */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.panelKeys(back: () -> Unit): Modifier = this
    .onPreviewKeyEvent {
        if (it.key != Key.Back) return@onPreviewKeyEvent false
        if (it.type == KeyEventType.KeyUp) back()
        true
    }
    // Reihenfolge wichtig: focusProperties gilt für das nächste Fokus-Ziel danach. Steht es VOR focusGroup,
    // sperrt es nur das Verlassen des Fensters. Stand es dahinter, landete die Sperre auf der ersten Liste
    // bzw. dem Raster im Fenster – dann kam man von dort nie zu den Reitern darüber.
    .focusProperties {
        @Suppress("DEPRECATION")
        exit = { FocusRequester.Cancel }
    }
    .focusGroup()

/** ▲ führt gezielt zu [target] (zuverlässiger als die automatische Suche, z. B. aus Listen und Rastern). */
fun Modifier.upTo(target: FocusRequester): Modifier = onPreviewKeyEvent { e ->
    if (e.key != Key.DirectionUp) return@onPreviewKeyEvent false
    if (e.type == KeyEventType.KeyDown) runCatching { target.requestFocus() }
    true
}

/**
 * Fokus auf ein Element einer Lazy-Liste/-Rasters setzen; ist es nicht im Bild, erst hinscrollen.
 * (Die automatische Suche findet aus dem Bild gescrollte Elemente nicht zuverlässig.)
 */
fun focusLazyItem(scope: kotlinx.coroutines.CoroutineScope, index: Int, requester: FocusRequester, visible: Boolean, scrollTo: suspend (Int) -> Unit) {
    if (visible) runCatching { requester.requestFocus() }
    else scope.launch {
        scrollTo(index)
        androidx.compose.runtime.withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}

/** Feste Ziele für ▲/▼ (null = Taste hier nicht weitergeben). */
fun Modifier.verticalKeys(up: FocusRequester?, down: FocusRequester?): Modifier = onPreviewKeyEvent { e ->
    val target = when (e.key) { Key.DirectionUp -> up; Key.DirectionDown -> down; else -> return@onPreviewKeyEvent false }
    if (e.type == KeyEventType.KeyDown) target?.let { runCatching { it.requestFocus() } }
    true
}

/** Auswahl darf diesen Bereich nicht betreten (z. B. Startseite, solange ein Fenster offen ist). */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.blockEnter(blocked: Boolean): Modifier = focusProperties {
    @Suppress("DEPRECATION")
    enter = { if (blocked) FocusRequester.Cancel else FocusRequester.Default }
}

/** Einstellungs-Fenster: links unter dem Zahnrad, schmal, mit Titel und Trennlinie. */
@Composable
fun GlassPanel(title: String, content: @Composable () -> Unit) {
    val back = LocalPanelBack.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.TopStart) {
        // Fenster ohne Rahmen: nur die Fläche, die zu allen Seiten weich in den Hintergrund verläuft.
        // Der Rand ist um PanelFade größer, damit der Verlauf vor den Kacheln endet (Inhalt bleibt an derselben Stelle).
        Box(
            Modifier
                .padding(start = PanelOuterStart, top = PanelOuterTop)
                .width(PanelInnerStart + Glass.PanelWidth - 24.dp + 12.dp + PanelFade),
        ) {
            // Fläche nur so groß wie der Inhalt (Titel + Kacheln), nicht bis zum unteren Bildrand
            Box(Modifier.matchParentSize().softWindow(PanelFade))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = PanelInnerStart, end = 12.dp + PanelFade, top = 64.dp - PanelOuterTop, bottom = 14.dp + PanelFade)
                    .panelKeys(back),
            ) {
                Text(title, fontSize = Glass.TitleSize, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 4.dp))
                GlassDivider(Modifier.padding(top = 4.dp, bottom = 4.dp))
                content()
            }
        }
    }
}

/** Breite des weichen Übergangs am Fensterrand. */
private val PanelFade = 36.dp
// Inhalt bleibt an derselben Stelle (links 38 dp, oben 64 dp); der Rand wächst nach außen, soweit Platz ist
private val PanelOuterStart = (26.dp - PanelFade).coerceAtLeast(0.dp)
private val PanelOuterTop = (50.dp - PanelFade).coerceAtLeast(0.dp)
private val PanelInnerStart = 38.dp - PanelOuterStart

@Composable
fun rememberFirstFocus(): FocusRequester {
    val r = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { r.requestFocus() } }
    return r
}

/** Liste in einem Fenster: gleicher Abstand wie auf den Fotos. */
@Composable
private fun PanelList(content: LazyListScope.() -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(vertical = 6.dp), content = content)
}

@Composable
private fun ToggleRow(title: String, toggle: LauncherState.Toggle, modifier: Modifier = Modifier, subtitle: String? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    GlassRow(title, toggle::toggle, modifier, icon = icon, subtitle = subtitle, trailing = { GlassSwitch(toggle.on) })
}

@Composable
private fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    GlassRow(title, onClick, modifier, leading = { RadioDot(selected) }, subtitle = subtitle)
}

@Composable
private fun AppsGridIconBox() {
    Box(Modifier.size(Glass.IconBox).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
        AppsGridIcon(14.dp)
    }
}

// ---------------------------------------------------------------- Einstellungen

@Composable
fun SettingsPanel(
    homeButtonReady: Boolean,
    versionName: String,
    onOpen: (Panel) -> Unit,
    onSystemSettings: () -> Unit,
) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Einstellungen")) {
        PanelList {
            item { GlassRow(tr("Apps"), { onOpen(Panel.Apps) }, Modifier.focusRequester(first), leading = { AppsGridIconBox() }, chevron = true) }
            item { GlassRow(tr("Interface"), { onOpen(Panel.Interface) }, icon = Icons.Outlined.SpaceDashboard, chevron = true) }
            item { GlassRow(tr("Sprache"), { onOpen(Panel.Language) }, icon = Icons.Outlined.Language, value = I18n.name(), chevron = true) }
            item { GlassDivider() }
            item { GlassRow(tr("TV-Einstellungen"), onSystemSettings, icon = Icons.Outlined.Settings) }
            item {
                Text("Amoenus Launcher $versionName", style = MaterialTheme.typography.bodySmall, color = Glass.TextDim, modifier = Modifier.padding(start = 8.dp, top = 6.dp))
            }
        }
    }
}

@Composable
fun LanguagePanel() {
    val first = rememberFirstFocus()
    GlassPanel(tr("Sprache")) {
        PanelList {
            I18n.LANGUAGES.forEach { (code, name, en) ->
                item {
                    RadioRow(name, selected = code == I18n.lang, onClick = { I18n.choose(code) },
                        modifier = if (code == I18n.lang) Modifier.focusRequester(first) else Modifier, subtitle = en)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Interface

@Composable
fun InterfacePanel(state: LauncherState, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Interface")) {
        PanelList {
            item { GlassRow(tr("Integrierte Apps"), { onOpen(Panel.InterfaceApps) }, Modifier.focusRequester(first), leading = { AppsGridIconBox() }, chevron = true) }
            item { GlassRow(tr("Apps-Design"), { onOpen(Panel.AppsDesign) }, icon = Icons.Outlined.Contrast, value = tr(state.appsDesign.title), chevron = true) }
            item {
                GlassRow(tr("Favoriten-Anzahl"), { onOpen(Panel.DockCount) }, icon = Icons.Outlined.StarBorder,
                    subtitle = tr("%d Apps in der Favoritenleiste").format(state.dockSlots), chevron = true)
            }
            item { GlassRow(tr("Hintergrundbild"), { onOpen(Panel.Wallpaper) }, icon = Icons.Outlined.Image, chevron = true) }
            item { GlassRow(tr("Statusleiste"), { onOpen(Panel.StatusBar) }, icon = Icons.Outlined.TipsAndUpdates, chevron = true) }
            item { GlassRow(tr("Darstellung"), { onOpen(Panel.Appearance) }, icon = Icons.Outlined.Brush, chevron = true) }
        }
    }
}

/** Interface → Apps-Design: Standard oder Monochrome Apps; Vergrößerungsglas wirkt zusätzlich auf die gewählte Variante. */
@Composable
fun AppsDesignPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Apps-Design")) {
        PanelList {
            AppsDesign.entries.forEach { d ->
                item {
                    RadioRow(tr(d.title), d == state.appsDesign, { state.chooseAppsDesign(d) },
                        if (d == state.appsDesign) Modifier.focusRequester(first) else Modifier, subtitle = tr(d.subtitle))
                }
            }
            item { GlassDivider() }
            item { ToggleRow(tr("Vergrößerungsglas"), state.waterdropApps, subtitle = tr("App-Kacheln wölben sich beim Auswählen"), icon = Icons.Outlined.ZoomIn) }
        }
    }
}

@Composable
fun DockCountPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Favoriten-Anzahl")) {
        PanelList {
            for (n in LauncherState.MIN_SLOTS..LauncherState.MAX_SLOTS) {
                item {
                    RadioRow(tr("%d Apps").format(n), n == state.dockSlots, { state.chooseDockSlots(n) },
                        if (n == state.dockSlots) Modifier.focusRequester(first) else Modifier,
                        subtitle = if (n == 5) tr("Standard") else null)
                }
            }
        }
    }
}

/**
 * Interface → Integrierte Apps. Einschalten von „Neu bei Plex“ oder „Plex-Integration“ ohne Verbindung
 * öffnet „Plex verbinden“; erst nach erfolgreicher Verbindung wird der Schalter eingeschaltet.
 */
@Composable
fun InterfaceAppsPanel(state: LauncherState, plex: PlexEngine, onConnectFor: (LauncherState.Toggle) -> Unit, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    fun flip(t: LauncherState.Toggle) { if (!t.on && !plex.configured) onConnectFor(t) else t.toggle() }
    GlassPanel(tr("Integrierte Apps")) {
        PanelList {
            item {
                GlassRow(tr("Neu bei Plex"), { flip(state.showNewOnPlex) }, Modifier.focusRequester(first), icon = Icons.Outlined.ViewCarousel,
                    trailing = { GlassSwitch(state.showNewOnPlex.on && plex.configured) })
            }
            item {
                GlassRow(tr("Plex-Integration"), { flip(state.showContinueWatching) }, icon = Icons.Outlined.PlayCircleOutline,
                    trailing = { GlassSwitch(state.showContinueWatching.on && plex.configured) })
            }
            item { GlassRow(tr("Wetter"), { onOpen(Panel.Weather) }, icon = Icons.Outlined.Cloud, chevron = true) }
        }
    }
}

/** „Plex verbinden“ mit Token – übernommen aus dem Plex Launcher. */
@Composable
fun PlexConnectDialog(plex: PlexEngine, onConnected: () -> Unit, onCancel: () -> Unit) {
    val first = rememberFirstFocus()
    val helpButton = remember { FocusRequester() }
    var showHelp by remember { mutableStateOf(false) }
    var helpClosed by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf(plex.manualServerUrl.orEmpty()) }
    var showManual by remember { mutableStateOf(plex.manualServerUrl != null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    fun connect() {
        if (token.isBlank()) { message = tr("Plex-Token eingeben"); return }
        busy = true; message = null
        scope.launch {
            val ok = plex.configure(token, if (showManual) manual else null)
            busy = false
            if (ok) onConnected()
            else message = if (plex.serverUnreachable) tr("Plex-Server gerade nicht erreichbar – ist der Server-Rechner eingeschaltet?") else tr("Plex: %s").format(plex.error ?: "")
        }
    }
    // Zurück schließt erst die Hilfe, dann den Dialog (= Abbrechen)
    CompositionLocalProvider(LocalPanelBack provides { if (showHelp) { showHelp = false; helpClosed++ } else onCancel() }) {
    CenterWindow(width = 400.dp, focusable = !showHelp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).background(Color(0xFF111111), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Text("›", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Glass.PlexOrange)
            }
            Column(Modifier.padding(start = 10.dp)) {
                Text(tr("Plex verbinden"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(tr("Weiterschauen aus deiner Plex-Mediathek"), fontSize = 9.sp, color = Glass.TextDim)
            }
        }
        GlassTextField(token, { token = it }, tr("Plex-Token"), onSearch = { connect() }, modifier = Modifier.padding(top = 10.dp).focusRequester(first), password = true)
        Text(tr("Der Token wird verschlüsselt auf diesem Gerät gespeichert und nicht weitergegeben."), fontSize = 8.sp, color = Glass.TextDim, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 8.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp)).padding(8.dp)) {
            Icon(Icons.Filled.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Column(Modifier.padding(start = 8.dp)) {
                Text(tr("Server wird automatisch gefunden"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(tr("Über dein Plex-Konto: zu Hause direkt im Heimnetz, unterwegs (z. B. Ferienwohnung) über das Internet. Keine Adresse nötig."), fontSize = 8.5.sp, color = Glass.TextDim)
            }
        }
        if (showManual) GlassTextField(manual, { manual = it }, tr("Server-Adresse manuell (optional)"), onSearch = { connect() }, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (!showManual) GlassButton("＋ " + tr("Server-Adresse manuell (optional)"), { showManual = true })
            GlassButton("? " + tr("Token finden"), { showHelp = true }, Modifier.focusRequester(helpButton))
        }
        message?.let { Text(it, fontSize = 9.sp, color = Color(0xFFFFC37A), modifier = Modifier.padding(top = 8.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp).align(Alignment.End)) {
            GlassButton(tr("Abbrechen"), onCancel)
            GlassButton(if (busy) tr("Verbinde …") else tr("Verbinden"), { if (!busy) connect() }, primary = true)
        }
    }
    if (showHelp) TokenHelpDialog { showHelp = false; helpClosed++ }
    }
    // Nach dem Schließen der Hilfe wieder auf „Token finden“
    LaunchedEffect(helpClosed) { if (helpClosed > 0) runCatching { helpButton.requestFocus() } }
}

/** Kleines Fenster hinter „? Token finden“. */
@Composable
fun TokenHelpDialog(onClose: () -> Unit) {
    val first = rememberFirstFocus()
    CenterWindow(width = 220.dp, scrim = false) {
        Text(tr("So findest du deinen Plex-Token"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(tr("Fragen Sie KI."), fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally))
        GlassButton(tr("Schließen"), onClose, Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally).focusRequester(first))
    }
}

/** Fenster in der Mitte (Dialoge) – gleiche Fensterfläche wie alle anderen. */
@Composable
fun CenterWindow(width: androidx.compose.ui.unit.Dp, scrim: Boolean = true, focusable: Boolean = true, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val back = LocalPanelBack.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (scrim) 0.45f else 0.25f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(width).window(RoundedCornerShape(18.dp), opaque = 0.97f).padding(16.dp)
                .blockEnter(!focusable)
                .panelKeys(back),
            content = content,
        )
    }
}

// ---------------------------------------------------------------- Wetter

@Composable
fun WeatherPanel(state: LauncherState, weather: WeatherController, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Wetter")) {
        PanelList {
            item {
                ToggleRow(tr("Wetter anzeigen"), state.showWeather, Modifier.focusRequester(first), icon = Icons.Outlined.Cloud)
            }
            item { GlassRow(tr("Ort"), { onOpen(Panel.WeatherLocation) }, icon = Icons.Outlined.Place, value = weather.locationName ?: tr("Nicht festgelegt"), chevron = true) }
            item { GlassRow(tr("Einheit"), weather::toggleUnits, icon = Icons.Outlined.Thermostat, value = if (weather.imperial) "°F · mph" else "°C · km/h") }
        }
    }
}

/** Ort suchen: Stadt oder Postleitzahl eingeben (Bildschirmtastatur), Treffer auswählen. */
@Composable
fun WeatherLocationPanel(weather: WeatherController, onDone: () -> Unit) {
    val first = rememberFirstFocus()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherPlace>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    fun search() = scope.launch {
        if (query.isBlank()) return@launch
        message = tr("Suche …")
        val r = weather.search(query)
        results = r.getOrDefault(emptyList())
        message = when {
            r.isFailure -> tr("Suche fehlgeschlagen. Bitte Verbindung prüfen.")
            results.isEmpty() -> tr("Keine Orte gefunden")
            else -> null
        }
    }
    GlassPanel(tr("Ort")) {
        GlassTextField(query, { query = it }, tr("Stadt oder Postleitzahl"), onSearch = { search() }, modifier = Modifier.focusRequester(first))
        GlassRow(tr("Suchen"), { search() }, Modifier.padding(top = 10.dp), icon = Icons.Outlined.Place)
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Glass.TextDim, modifier = Modifier.padding(8.dp)) }
        PanelList {
            items(results, key = { "${it.lat},${it.lon}" }) { place ->
                GlassRow(place.name, { weather.choosePlace(place); onDone() }, subtitle = place.region)
            }
        }
        // Quellenangabe der Ortssuche (OpenStreetMap, ODbL)
        Text(tr("Ortssuche: © OpenStreetMap-Mitwirkende"), fontSize = 8.sp, color = Glass.TextDim, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
    }
}

// ---------------------------------------------------------------- Statusleiste & Darstellung

@Composable
fun StatusBarPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Statusleiste")) {
        PanelList {
            item { ToggleRow(tr("Sprachsuche anzeigen"), state.showVoiceSearch, Modifier.focusRequester(first), icon = Icons.Outlined.Mic) }
            item { ToggleRow(tr("Eingänge anzeigen"), state.showInputs, icon = Icons.Outlined.Input) }
            item { ToggleRow(tr("Datum"), state.showDate, icon = Icons.Outlined.CalendarToday) }
            item { ToggleRow(tr("Uhrzeit"), state.showTime, icon = Icons.Outlined.Schedule) }
            item { ToggleRow(tr("Netzwerkanzeige"), state.showNetwork, icon = Icons.Filled.Wifi) }
        }
    }
}

@Composable
fun AppearancePanel(state: LauncherState) {
    val first = rememberFirstFocus()
    val both = tr("Alle Fenster")
    GlassPanel(tr("Darstellung")) {
        PanelList {
            item { ToggleRow(tr("Glasfenster"), state.glassWindows, Modifier.focusRequester(first), subtitle = tr("Alle Fenster als dunkles Glas"), icon = Icons.Outlined.SpaceDashboard) }
            item { ToggleRow(tr("Vergrößerungsglas"), state.waterdropMenus, subtitle = tr("Kacheln in Menüs & Symbole der Statusleiste"), icon = Icons.Outlined.ZoomIn) }
            item { ToggleRow(tr("Unschärfe"), state.dockFrosted, subtitle = both, icon = Icons.Outlined.BlurOn) }
            item { ToggleRow(tr("Schatten"), state.dockShadow, subtitle = both, icon = Icons.Outlined.Layers) }
            item { ToggleRow(tr("Dunkler Hintergrund"), state.dockDark, subtitle = both, icon = Icons.Outlined.DarkMode) }
        }
    }
}

/** TV-Eingänge (HDMI, Antenne …), falls das Gerät welche hat. */
@Composable
fun InputsPanel(onOpenInput: (String) -> Unit) {
    val first = rememberFirstFocus()
    val context = androidx.compose.ui.platform.LocalContext.current
    val inputs = remember {
        runCatching {
            (context.getSystemService(android.content.Context.TV_INPUT_SERVICE) as android.media.tv.TvInputManager)
                .tvInputList.map { it.id to (it.loadLabel(context)?.toString() ?: it.id) }
        }.getOrDefault(emptyList())
    }
    GlassPanel(tr("Eingänge")) {
        if (inputs.isEmpty()) {
            GlassRow(tr("Keine Eingänge gefunden"), {}, Modifier.focusRequester(first), icon = Icons.Outlined.Input)
        }
        PanelList {
            inputs.forEachIndexed { i, (id, label) ->
                item(key = id) { GlassRow(label, { onOpenInput(id) }, if (i == 0) Modifier.focusRequester(first) else Modifier, icon = Icons.Outlined.Input) }
            }
        }
    }
}

// ---------------------------------------------------------------- Home-Taste

@Composable
fun HomeButtonPanel(isDefault: Boolean, serviceOn: Boolean, onOpenAccessibility: () -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Home-Taste")) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            Text(
                when {
                    isDefault -> tr("✓ Eingerichtet: Amoenus ist der Standard-Launcher.")
                    serviceOn -> tr("✓ Eingerichtet: Die Bedienungshilfe leitet die Home-Taste zu Amoenus.")
                    else -> tr("Die Home-Taste öffnet noch den Original-Launcher.")
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isDefault || serviceOn) Color(0xFF8BE0B0) else Color(0xFFFFC37A),
            )
            GlassRow(
                tr("Bedienungshilfe „Amoenus Home-Taste“"), onOpenAccessibility, Modifier.focusRequester(first),
                subtitle = if (serviceOn) tr("Ein") else tr("Aus. Auswählen öffnet die Bedienungshilfen (falls vorhanden)."),
                trailing = { GlassSwitch(serviceOn) },
            )
            Text(
                tr("Manche Boxen (z. B. Xiaomi Mi Box) haben keine Seite für Bedienungshilfen. ") +
                    tr("Dann einmalig vom Computer per ADB einschalten:"),
                style = MaterialTheme.typography.bodyMedium, color = Glass.TextDim, modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                "adb shell settings put secure enabled_accessibility_services app.amoenus.launcher/app.amoenus.launcher.HomeButtonService\n" +
                    "adb shell settings put secure accessibility_enabled 1",
                style = MaterialTheme.typography.bodySmall, color = Color.White,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp)).padding(12.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- Alle Apps

@Composable
fun AppsPanel(
    state: LauncherState,
    tab: AppsTab,
    onTab: (AppsTab) -> Unit,
    onMenu: (AppEntry) -> Unit,
    menuOpen: Boolean = false,
) {
    val tabFocus = remember { AppsTab.entries.associateWith { FocusRequester() } }
    var lastRow by remember(tab) { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) { runCatching { tabFocus.getValue(tab).requestFocus() } }
    GlassPanel(tr(tab.title)) {
        // Reiter: Alle / Favoriten / Ausgeblendet
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                .padding(4.dp),
        ) {
            AppsTab.entries.forEach { t ->
                TabButton(selected = t == tab, onClick = { onTab(t) }, modifier = Modifier.weight(1f).focusRequester(tabFocus.getValue(t))) {
                    when (t) {
                        AppsTab.All -> AppsGridIcon(15.dp)
                        AppsTab.Favorites -> Icon(Icons.Filled.Star, contentDescription = tr(t.title), modifier = Modifier.size(17.dp))
                        AppsTab.Hidden -> Icon(Icons.Filled.VisibilityOff, contentDescription = tr(t.title), modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        val apps = when (tab) {
            AppsTab.All -> state.visibleApps()
            AppsTab.Favorites -> state.favoriteApps()
            AppsTab.Hidden -> state.hiddenApps()
        }
        if (apps.isEmpty()) {
            Text(
                when (tab) {
                    AppsTab.Favorites -> tr("Noch keine Favoriten. Halte OK auf einer App gedrückt, um sie anzuheften.")
                    AppsTab.Hidden -> tr("Keine ausgeblendeten Apps.")
                    AppsTab.All -> tr("Apps werden geladen …")
                },
                fontSize = Glass.RowValue, color = Glass.TextDim, modifier = Modifier.padding(6.dp),
            )
        }
        // ▲ fest verdrahtet: vorherige Zeile (bei Bedarf erst hinscrollen), aus der ersten Zeile zu den Reitern.
        // Die automatische Suche verlor nach längerem Scrollen den Weg nach oben.
        val listState = remember(tab) { LazyListState() }
        val scope = rememberCoroutineScope()
        val rowFocus = remember(tab, apps.size) { List(apps.size) { FocusRequester() } }
        // Nach dem App-Menü die Auswahl zurückholen: Wurde die App ausgeblendet/eingeblendet/abgeheftet,
        // ist ihre Zeile weg – dann die nächste Zeile nehmen, bei leerer Liste den aktiven Reiter.
        LaunchedEffect(menuOpen) {
            if (menuOpen || lastRow < 0) return@LaunchedEffect
            androidx.compose.runtime.withFrameNanos { }
            if (rowFocus.isEmpty()) runCatching { tabFocus.getValue(tab).requestFocus() }
            else {
                val i = lastRow.coerceAtMost(rowFocus.lastIndex)
                focusLazyItem(scope, i, rowFocus[i], listState.layoutInfo.visibleItemsInfo.any { it.index == i }) { listState.scrollToItem(it) }
            }
        }
        fun goUp(i: Int) {
            if (i <= 0) { runCatching { tabFocus.getValue(tab).requestFocus() }; return }
            val prev = i - 1
            focusLazyItem(scope, prev, rowFocus[prev], listState.layoutInfo.visibleItemsInfo.any { it.index == prev }) { listState.scrollToItem(it) }
        }
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
            itemsIndexed(apps, key = { _, it -> tab.name + it.packageName }) { i, app ->
                GlassRow(
                    title = app.label,
                    // Kurzer Druck öffnet das App-Menü (ohne „Neu anordnen“), startet die App nicht
                    onClick = { onMenu(app) },
                    onLongClick = { onMenu(app) },
                    leading = { AppIcon(app) },
                    modifier = Modifier.focusRequester(rowFocus[i]).onFocusChanged { if (it.isFocused) lastRow = i }.onPreviewKeyEvent { e ->
                        if (e.key != Key.DirectionUp) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) goUp(i)
                        true
                    },
                )
            }
        }
    }
}

@Composable
private fun TabButton(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
            contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.34f),
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Color.White.copy(alpha = 0.8f)), shape = shape)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}
