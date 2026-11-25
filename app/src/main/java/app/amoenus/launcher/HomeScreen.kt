package app.amoenus.launcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import java.util.Date

private val DockTileWidth = 124.dp
private val DockGap = 16.dp
private val TileShape = RoundedCornerShape(10.dp)

/** Startseite: Uhr oben, unten eine Leiste mit 6 Kacheln (5 Favoriten + „Alle Apps“). */
@Composable
fun HomeScreen(
    state: LauncherState,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    homeButtonReady: Boolean = true,
) {
    val favorites = state.favoriteApps()
    val firstFocus = remember { FocusRequester() }
    var focusedLabel by remember { mutableStateOf("") }

    LaunchedEffect(state.homePressed) { runCatching { firstFocus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
        TopBar(showClock = state.showClock, homeButtonReady = homeButtonReady, onOpenSettings = onOpenSettings)
        Spacer(Modifier.weight(1f))

        // Name der fokussierten Kachel über der Leiste, wie ein Tooltip
        Text(
            focusedLabel,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        )

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DockGap),
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
            ) {
                for (slot in 0 until LauncherState.MAX_FAVORITES) {
                    val tile = Modifier
                        .width(DockTileWidth)
                        .let { if (slot == 0) it.focusRequester(firstFocus) else it }
                    val app = favorites.getOrNull(slot)
                    if (app != null) {
                        AppCard(
                            app = app,
                            onClick = { onLaunch(app) },
                            onMenu = { onMenu(app) },
                            modifier = tile.onFocusChanged { if (it.isFocused) focusedLabel = app.label },
                        )
                    } else {
                        DockTile(
                            onClick = onOpenAllApps,
                            modifier = tile.onFocusChanged { if (it.isFocused) focusedLabel = "App hinzufügen" },
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "App hinzufügen", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
                DockTile(
                    onClick = onOpenAllApps,
                    modifier = Modifier
                        .width(DockTileWidth)
                        .onFocusChanged { if (it.isFocused) focusedLabel = "Alle Apps" },
                ) {
                    AppsGridIcon()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DockTile(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(16f / 9f),
        shape = CardDefaults.shape(TileShape),
        colors = CardDefaults.colors(containerColor = Color(0x22FFFFFF)),
        scale = CardDefaults.scale(focusedScale = 1.1f),
        border = CardDefaults.border(focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = TileShape)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** 3×3 Punkte, das übliche Symbol für „Alle Apps“. */
@Composable
private fun AppsGridIcon() {
    Canvas(Modifier.size(28.dp)) {
        val step = size.width / 3f
        val r = step * 0.22f
        for (row in 0..2) for (col in 0..2) {
            drawCircle(Color.White, r, Offset(step * (col + 0.5f), step * (row + 0.5f)))
        }
    }
}

@Composable
private fun TopBar(showClock: Boolean, homeButtonReady: Boolean, onOpenSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        if (showClock) Clock()
        Spacer(Modifier.weight(1f))
        if (!homeButtonReady) {
            Text(
                "Home-Taste einrichten →",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFFFC37A),
                modifier = Modifier.padding(top = 12.dp, end = 8.dp),
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Einstellungen")
        }
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val dateFormat = remember { android.text.format.DateFormat.getLongDateFormat(context) }
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(1000L - System.currentTimeMillis() % 1000L + 5L)
        }
    }
    Column {
        Text(timeFormat.format(now), style = MaterialTheme.typography.displayMedium, color = Color.White)
        Text(dateFormat.format(now), style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.8f))
    }
}
