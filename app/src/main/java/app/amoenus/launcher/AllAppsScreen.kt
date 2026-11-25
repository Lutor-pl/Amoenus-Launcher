package app.amoenus.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

/** „Alle Apps“ aus der Favoritenleiste: ganzer Bildschirm, alle installierten Apps als Banner in 6 Spalten. */
@Composable
fun AllAppsScreen(state: LauncherState, onLaunch: (AppEntry) -> Unit, onMenu: (AppEntry) -> Unit, onBack: () -> Unit) {
    val apps = state.visibleApps()
    val first = rememberFirstFocus()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1430).copy(alpha = 0.94f))
            .panelKeys(onBack),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onBack,
                    shape = ClickableSurfaceDefaults.shape(CircleShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = Color.Transparent, contentColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.25f), focusedContentColor = Color.White,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Zurück"), modifier = Modifier.align(Alignment.Center).size(30.dp))
                }
                Text(tr("Alle Apps"), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(start = 40.dp))
                Text(tr("%d Einträge").format(apps.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(start = 16.dp, top = 6.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(top = 26.dp, bottom = 26.dp, start = 10.dp, end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppCard(
                        app = app,
                        onClick = { onLaunch(app) },
                        onMenu = { onMenu(app) },
                        modifier = if (app == apps.firstOrNull()) Modifier.focusRequester(first) else Modifier,
                    )
                }
            }
        }
    }
}
