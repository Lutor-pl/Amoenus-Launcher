package app.tvlauncher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import java.util.Date

private val CardWidth = 168.dp

@Composable
fun HomeScreen(
    state: LauncherState,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val favorites = state.favoriteApps()
    val apps = state.visibleApps()
    val gridState = rememberLazyGridState()
    val firstFocus = remember { FocusRequester() }

    // Beim ersten Laden und nach Home-Taste: nach oben springen und erste Kachel fokussieren.
    LaunchedEffect(apps.isNotEmpty(), state.homePressed) {
        if (apps.isEmpty()) return@LaunchedEffect
        gridState.scrollToItem(0)
        runCatching { firstFocus.requestFocus() }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(CardWidth),
        state = gridState,
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "top") {
            TopBar(showClock = state.showClock, onOpenSettings = onOpenSettings)
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "fav-title") { SectionTitle("Favoriten") }
        item(span = { GridItemSpan(maxLineSpan) }, key = "fav-row") {
            if (favorites.isEmpty()) {
                Text(
                    "Halte OK auf einer App gedrückt (oder drücke die Menü-Taste), um sie hier anzuheften.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    items(favorites, key = { "fav-" + it.packageName }) { app ->
                        val m = Modifier.width(CardWidth)
                        AppCard(
                            app = app,
                            onClick = { onLaunch(app) },
                            onMenu = { onMenu(app) },
                            modifier = if (app == favorites.first()) m.focusRequester(firstFocus) else m,
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "all-title") { SectionTitle("Alle Apps") }
        items(apps, key = { it.packageName }) { app ->
            val m = Modifier
            AppCard(
                app = app,
                onClick = { onLaunch(app) },
                onMenu = { onMenu(app) },
                modifier = if (favorites.isEmpty() && app == apps.first()) m.focusRequester(firstFocus) else m,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun TopBar(showClock: Boolean, onOpenSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (showClock) Clock()
        Spacer(Modifier.weight(1f))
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
        Text(timeFormat.format(now), style = MaterialTheme.typography.displaySmall, color = Color.White)
        Text(dateFormat.format(now), style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.8f))
    }
}
