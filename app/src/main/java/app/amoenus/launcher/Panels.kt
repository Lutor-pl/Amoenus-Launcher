package app.amoenus.launcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Input
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import java.util.Locale

/** Alle Glasfenster; `parent` ist das Fenster, zu dem Zurück führt. */
enum class Panel(val parentName: String?) {
    None(null), Settings(null), Interface("Settings"), InterfaceApps("Interface"), Wallpaper("Interface"),
    StatusBar("Interface"), Appearance("Interface"), FocusThickness("Appearance"), Plex("InterfaceApps"),
    HomeButton("Settings"), Apps(null), Inputs(null);

    val parent: Panel get() = parentName?.let { valueOf(it) } ?: None
}

/** Was die Zurück-Taste in einem Glasfenster tut (von der Activity gesetzt). */
val LocalPanelBack = compositionLocalOf<() -> Unit> { {} }
enum class AppsTab(val title: String) { All("Alle Apps"), Favorites("Favoriten"), Hidden("Ausgeblendete Apps") }

/** Rahmen für alle Glasfenster: mittig, volle Höhe, Fokus bleibt im Fenster. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GlassPanel(title: String, content: @Composable () -> Unit) {
    val back = LocalPanelBack.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .padding(vertical = 22.dp)
                .width(540.dp)
                .fillMaxHeight()
                .glass(RoundedCornerShape(34.dp), alpha = 0.93f)
                .padding(horizontal = 30.dp, vertical = 26.dp)
                // Zurück zuerst hier abfangen: Compose würde sie sonst nutzen, um den Fokus
                // aus dem Fenster zu bewegen, was die Fokus-Sperre unten verhindert.
                .onPreviewKeyEvent {
                    if (it.key != Key.Back) return@onPreviewKeyEvent false
                    if (it.type == KeyEventType.KeyUp) back()
                    true
                }
                .focusGroup()
                .focusProperties {
                    @Suppress("DEPRECATION")
                    exit = { FocusRequester.Cancel }
                },
        ) {
            Text(title, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 6.dp))
            GlassDivider(Modifier.padding(top = 6.dp, bottom = 6.dp))
            content()
        }
    }
}

@Composable
private fun rememberFirstFocus(): FocusRequester {
    val r = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { r.requestFocus() } }
    return r
}

// ---------------------------------------------------------------- Einstellungen

@Composable
fun SettingsPanel(
    homeButtonReady: Boolean,
    versionName: String,
    onOpen: (Panel) -> Unit,
    onLanguage: () -> Unit,
    onSystemSettings: () -> Unit,
) {
    val first = rememberFirstFocus()
    GlassPanel("Einstellungen") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item { GlassRow("Apps", { onOpen(Panel.Apps) }, Modifier.focusRequester(first), leading = { AppsGridIconBox() }, chevron = true) }
            item { GlassRow("Interface", { onOpen(Panel.Interface) }, icon = Icons.Outlined.SpaceDashboard, chevron = true) }
            item {
                GlassRow("Home-Taste", { onOpen(Panel.HomeButton) }, icon = Icons.Filled.Home, chevron = true,
                    value = if (homeButtonReady) "Eingerichtet" else "Einrichten")
            }
            item {
                GlassRow("Sprache", onLanguage, icon = Icons.Outlined.Language,
                    value = Locale.getDefault().getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.titlecase() })
            }
            item { GlassDivider() }
            item { GlassRow("Systemeinstellungen", onSystemSettings, icon = Icons.Outlined.Settings) }
            item {
                Text("Amoenus Launcher $versionName", style = MaterialTheme.typography.bodySmall, color = Glass.TextDim, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
            }
        }
    }
}

@Composable
private fun AppsGridIconBox() {
    Box(Modifier.size(48.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        AppsGridIcon(22.dp)
    }
}

@Composable
private fun ToggleRow(title: String, toggle: LauncherState.Toggle, modifier: Modifier = Modifier, subtitle: String? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    GlassRow(title, toggle::toggle, modifier, icon = icon, subtitle = subtitle, trailing = { Switch(checked = toggle.on, onCheckedChange = null) })
}

@Composable
private fun CheckMark(on: Boolean) {
    if (on) Icon(Icons.Filled.Check, contentDescription = "ausgewählt", tint = Glass.Accent)
}

@Composable
fun InterfacePanel(state: LauncherState, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel("Interface") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item { GlassRow("Apps", { onOpen(Panel.InterfaceApps) }, Modifier.focusRequester(first), icon = Icons.Outlined.Movie, subtitle = "Plex auf der Startseite", chevron = true) }
            item { ToggleRow("Monochrome Apps", state.monochrome, subtitle = "Favoritenleiste & Menüs", icon = Icons.Outlined.Contrast) }
            item { GlassRow("Favoriten-Anzahl", state::nextDockSlots, icon = Icons.Outlined.ViewWeek, subtitle = "${state.dockSlots} Apps in der Favoritenleiste", value = "${state.dockSlots} Apps") }
            item { GlassRow("Hintergrundbild", { onOpen(Panel.Wallpaper) }, icon = Icons.Outlined.Wallpaper, value = Backgrounds[state.background].name, chevron = true) }
            item { GlassRow("Statusleiste", { onOpen(Panel.StatusBar) }, icon = Icons.Outlined.ViewDay, chevron = true) }
            item { GlassRow("Darstellung", { onOpen(Panel.Appearance) }, icon = Icons.Outlined.Palette, chevron = true) }
        }
    }
}

@Composable
fun InterfaceAppsPanel(state: LauncherState, plex: PlexController, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel("Apps") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                GlassRow("Plex-Integration", { onOpen(Panel.Plex) }, Modifier.focusRequester(first), icon = Icons.Outlined.Movie, chevron = true,
                    value = if (plex.isConnected) "Verbunden" else "Einrichten")
            }
            item { ToggleRow("Neu bei Plex anzeigen", state.showNewOnPlex, subtitle = "Neue Filme und Serien als großes Bild") }
            item { ToggleRow("Weiterschauen anzeigen", state.showContinueWatching, subtitle = "Angefangene Filme und Folgen zuerst") }
        }
    }
}

@Composable
fun WallpaperPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel("Hintergrundbild") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            Backgrounds.forEachIndexed { i, bg ->
                item(key = bg.name) {
                    GlassRow(
                        bg.name, { state.chooseBackground(i) },
                        if (i == state.background) Modifier.focusRequester(first) else Modifier,
                        leading = { Box(Modifier.size(width = 64.dp, height = 40.dp).clip(RoundedCornerShape(10.dp)).launcherBackground(bg)) },
                        trailing = { CheckMark(i == state.background) },
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBarPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel("Statusleiste") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item { ToggleRow("Sprachsuche anzeigen", state.showVoiceSearch, Modifier.focusRequester(first), icon = Icons.Outlined.Mic) }
            item { ToggleRow("Eingänge anzeigen", state.showInputs, icon = Icons.Outlined.Input) }
            item { ToggleRow("Datum", state.showDate, icon = Icons.Outlined.CalendarToday) }
            item { ToggleRow("Uhrzeit", state.showTime, icon = Icons.Outlined.Schedule) }
            item { ToggleRow("Netzwerkanzeige", state.showNetwork, icon = Icons.Filled.Wifi) }
        }
    }
}

@Composable
fun AppearancePanel(state: LauncherState, onOpen: (Panel) -> Unit) {
    val first = rememberFirstFocus()
    GlassPanel("Darstellung") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            item { ToggleRow("Unschärfe", state.dockFrosted, Modifier.focusRequester(first), subtitle = "Favoritenleiste & Menüs") }
            item { ToggleRow("Schatten", state.dockShadow) }
            item { ToggleRow("Dunkler Hintergrund", state.dockDark) }
            item { ToggleRow("Fokusrahmen anzeigen", state.focusBorders) }
            item {
                GlassRow("Stärke des Fokusrahmens", { onOpen(Panel.FocusThickness) }, chevron = true,
                    value = LauncherState.FOCUS_NAMES[state.focusThickness])
            }
        }
    }
}

@Composable
fun FocusThicknessPanel(state: LauncherState) {
    val first = rememberFirstFocus()
    GlassPanel("Stärke des Fokusrahmens") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            LauncherState.FOCUS_NAMES.forEachIndexed { i, name ->
                item {
                    val w = LauncherState.FOCUS_WIDTHS[i].toString().replace('.', ',')
                    GlassRow("$name ($w dp)", { state.chooseFocusThickness(i) },
                        if (i == state.focusThickness) Modifier.focusRequester(first) else Modifier,
                        trailing = { CheckMark(i == state.focusThickness) })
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
    GlassPanel("Eingänge") {
        if (inputs.isEmpty()) {
            Text("Keine Eingänge gefunden", style = MaterialTheme.typography.titleMedium, color = Glass.TextDim, modifier = Modifier.padding(8.dp).focusRequester(first).focusable())
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            inputs.forEachIndexed { i, (id, label) ->
                item(key = id) {
                    GlassRow(label, { onOpenInput(id) }, if (i == 0) Modifier.focusRequester(first) else Modifier, icon = Icons.Outlined.Input)
                }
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
    GlassPanel("Home-Taste") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            Text(
                when {
                    isDefault -> "✓ Eingerichtet: Amoenus ist der Standard-Launcher."
                    serviceOn -> "✓ Eingerichtet: Die Bedienungshilfe leitet die Home-Taste zu Amoenus."
                    else -> "Die Home-Taste öffnet noch den Original-Launcher."
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isDefault || serviceOn) Color(0xFF8BE0B0) else Color(0xFFFFC37A),
            )
            GlassRow(
                "Bedienungshilfe „Amoenus Home-Taste“", onOpenAccessibility, Modifier.focusRequester(first),
                subtitle = if (serviceOn) "Ein" else "Aus. Auswählen öffnet die Bedienungshilfen (falls vorhanden).",
                trailing = { Switch(checked = serviceOn, onCheckedChange = null) },
            )
            Text(
                "Manche Boxen (z. B. Xiaomi Mi Box) haben keine Seite für Bedienungshilfen. " +
                    "Dann einmalig vom Computer per ADB einschalten:",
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
    GlassPanel(tab.title) {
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
                        AppsTab.Favorites -> Icon(Icons.Filled.Star, contentDescription = t.title)
                        AppsTab.Hidden -> Icon(Icons.Filled.VisibilityOff, contentDescription = t.title)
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
                    AppsTab.Favorites -> "Noch keine Favoriten. Halte OK auf einer App gedrückt, um sie anzuheften."
                    AppsTab.Hidden -> "Keine ausgeblendeten Apps."
                    AppsTab.All -> "Apps werden geladen …"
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
