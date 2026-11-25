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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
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
    WeatherLocation("Weather"), WeatherProvider("Weather"), DockCount(tr("Interface")), Wallpaper(tr("Interface")),
    StatusBar(tr("Interface")), Appearance(tr("Interface")), FocusThickness("Appearance"), Language("Settings"),
    Plex("InterfaceApps"), HomeButton("Settings"), Apps("Settings"), AllApps(null), Inputs(null);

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
    .focusGroup()
    .focusProperties {
        @Suppress("DEPRECATION")
        exit = { FocusRequester.Cancel }
    }

/** Einstellungs-Fenster: links unter dem Zahnrad, schmal, mit Titel und Trennlinie. */
@Composable
fun GlassPanel(title: String, content: @Composable () -> Unit) {
    val back = LocalPanelBack.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.TopStart) {
        Column(
            Modifier
                .padding(start = 36.dp, top = 76.dp, bottom = 24.dp)
                .width(420.dp)
                .fillMaxHeight()
                .glass(RoundedCornerShape(30.dp), alpha = 0.93f)
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .panelKeys(back),
        ) {
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 6.dp))
            GlassDivider(Modifier.padding(top = 4.dp, bottom = 4.dp))
            content()
        }
    }
}

@Composable
fun rememberFirstFocus(): FocusRequester {
    val r = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { r.requestFocus() } }
    return r
}

/** Liste in einem Fenster: gleicher Abstand wie auf den Fotos. */
@Composable
private fun PanelList(content: LazyListScope.() -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp), content = content)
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
    Box(Modifier.size(40.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        AppsGridIcon(20.dp)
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
            item { GlassRow(tr("Sprache"), { onOpen(Panel.Language) }, icon = Icons.Outlined.Language, value = I18n.name()) }
            item { GlassDivider() }
            item { GlassRow(tr("Systemeinstellungen"), onSystemSettings, icon = Icons.Outlined.Settings) }
            item {
                GlassRow(tr("Home-Taste"), { onOpen(Panel.HomeButton) }, icon = Icons.Filled.Home, chevron = true,
                    value = if (homeButtonReady) tr("Eingerichtet") else tr("Einrichten"))
            }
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
            item { GlassRow(tr("Apps"), { onOpen(Panel.InterfaceApps) }, Modifier.focusRequester(first), leading = { AppsGridIconBox() }, chevron = true) }
            item { ToggleRow(tr("Monochrome Apps"), state.monochrome, icon = Icons.Outlined.Contrast) }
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

@Composable
fun InterfaceAppsPanel(state: LauncherState, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Apps")) {
        PanelList {
            item { ToggleRow(tr("Neu bei Plex anzeigen"), state.showNewOnPlex, Modifier.focusRequester(first), icon = Icons.Outlined.ViewCarousel) }
            item { ToggleRow(tr("Plex-Integration"), state.showContinueWatching, icon = Icons.Outlined.PlayCircleOutline) }
            item { GlassRow(tr("Wetter"), { onOpen(Panel.Weather) }, icon = Icons.Outlined.Cloud, chevron = true) }
        }
    }
}

// ---------------------------------------------------------------- Wetter

@Composable
fun WeatherPanel(state: LauncherState, weather: WeatherController, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Wetter")) {
        PanelList {
            item {
                ToggleRow(tr("Wetter anzeigen"), state.showWeather, Modifier.focusRequester(first), icon = Icons.Outlined.Cloud,
                    subtitle = tr("Erscheint auf der Startseite, wenn Neu bei Plex aus ist"))
            }
            item { GlassRow(tr("Ort"), { onOpen(Panel.WeatherLocation) }, icon = Icons.Outlined.Place, value = weather.locationName ?: tr("Nicht festgelegt")) }
            item { GlassRow(tr("Anbieter"), { onOpen(Panel.WeatherProvider) }, icon = Icons.Outlined.Cloud, value = tr(weather.provider.title)) }
            item { GlassRow(tr("Einheit"), weather::toggleUnits, icon = Icons.Outlined.Thermostat, value = if (weather.imperial) "°F · mph" else "°C · km/h") }
        }
    }
}

@Composable
fun WeatherProviderPanel(weather: WeatherController) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Anbieter")) {
        PanelList {
            WeatherProvider.entries.forEach { p ->
                item {
                    RadioRow(tr(p.title), p == weather.provider, { weather.chooseProvider(p) },
                        if (p == weather.provider) Modifier.focusRequester(first) else Modifier, subtitle = tr(p.description))
                }
            }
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
fun AppearancePanel(state: LauncherState, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    val both = tr("Favoritenleiste & Menüs")
    GlassPanel(tr("Darstellung")) {
        PanelList {
            item { ToggleRow(tr("Unschärfe"), state.dockFrosted, Modifier.focusRequester(first), subtitle = both, icon = Icons.Outlined.BlurOn) }
            item { ToggleRow(tr("Schatten"), state.dockShadow, subtitle = both, icon = Icons.Outlined.Layers) }
            item { ToggleRow(tr("Dunkler Hintergrund"), state.dockDark, subtitle = both, icon = Icons.Outlined.DarkMode) }
            item { ToggleRow(tr("Fokusrahmen anzeigen"), state.focusBorders, icon = Icons.Outlined.CenterFocusStrong) }
            item {
                GlassRow(tr("Stärke des Fokusrahmens"), { onOpen(Panel.FocusThickness) }, icon = Icons.Outlined.CropFree, chevron = true,
                    subtitle = focusLabel(state.focusThickness))
            }
        }
    }
}

private fun focusLabel(i: Int) =
    "${tr(LauncherState.FOCUS_NAMES[i])} (${LauncherState.FOCUS_WIDTHS[i].toString().replace('.', ',')} dp)"

@Composable
fun FocusThicknessPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel(tr("Stärke des Fokusrahmens")) {
        PanelList {
            LauncherState.FOCUS_NAMES.indices.forEach { i ->
                item {
                    RadioRow(focusLabel(i), i == state.focusThickness, { state.chooseFocusThickness(i) },
                        if (i == state.focusThickness) Modifier.focusRequester(first) else Modifier)
                }
            }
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

// ---------------------------------------------------------------- Plex

@Composable
fun PlexPanel(plex: PlexController) {
    val first = rememberFirstFocus()
    val scope = rememberCoroutineScope()
    GlassPanel("Plex") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            val pin = plex.pin
            when {
                pin != null -> {
                    Text("Öffne auf Handy oder Computer", style = MaterialTheme.typography.titleMedium, color = Glass.TextDim)
                    Text("plex.tv/link", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Glass.Accent)
                    Text("und gib diesen Code ein:", style = MaterialTheme.typography.titleMedium, color = Glass.TextDim)
                    Text(pin.code, fontSize = 64.sp, fontWeight = FontWeight.Bold, letterSpacing = 12.sp, color = Color.White, modifier = Modifier.padding(vertical = 8.dp))
                    Text("Warte auf Bestätigung …", style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim)
                    GlassRow("Abbrechen", plex::cancelLogin, Modifier.focusRequester(first))
                }
                plex.isConnected -> {
                    GlassRow("Server", {}, Modifier.focusRequester(first), value = plex.serverName ?: "Plex")
                    GlassRow("Jetzt aktualisieren", { scope.launch { plex.refresh() } },
                        subtitle = when (plex.status) {
                            PlexController.Status.Loading -> "Wird geladen …"
                            PlexController.Status.Error -> plex.message
                            else -> "${plex.items.size} neue Filme und Serien"
                        })
                    GlassRow("Abmelden", plex::logout, subtitle = "Plex-Verbindung von diesem Gerät entfernen")
                }
                else -> {
                    Text(
                        "Melde dich mit deinem Plex-Konto an. Der Server wird danach automatisch gefunden, du musst keinen Token eingeben.",
                        style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim,
                    )
                    GlassRow("Mit Plex anmelden", { scope.launch { plex.login() } }, Modifier.focusRequester(first), icon = Icons.Outlined.Movie)
                }
            }
            plex.message?.takeIf { plex.pin == null && plex.status != PlexController.Status.Ready }?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFFFC37A))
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
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
) {
    val first = rememberFirstFocus()
    GlassPanel(tr(tab.title)) {
        // Reiter: Alle / Favoriten / Ausgeblendet
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(26.dp))
                .padding(6.dp),
        ) {
            AppsTab.entries.forEach { t ->
                TabButton(selected = t == tab, onClick = { onTab(t) }, modifier = Modifier.weight(1f).let { if (t == tab) it.focusRequester(first) else it }) {
                    when (t) {
                        AppsTab.All -> AppsGridIcon(22.dp)
                        AppsTab.Favorites -> Icon(Icons.Filled.Star, contentDescription = tr(t.title))
                        AppsTab.Hidden -> Icon(Icons.Filled.VisibilityOff, contentDescription = tr(t.title))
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
                style = MaterialTheme.typography.bodyLarge, color = Glass.TextDim, modifier = Modifier.padding(8.dp),
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            items(apps, key = { tab.name + it.packageName }) { app ->
                GlassRow(
                    title = app.label,
                    // In „Ausgeblendet“ öffnet OK das Menü (zum Einblenden), sonst startet die App
                    onClick = { if (tab == AppsTab.Hidden) onMenu(app) else onLaunch(app) },
                    onLongClick = { onMenu(app) },
                    leading = { AppIcon(app) },
                    chevron = true,
                )
            }
        }
    }
}

@Composable
private fun TabButton(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.height(56.dp),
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
