package app.amoenus.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text

@Composable
fun SettingsScreen(
    state: LauncherState,
    versionName: String,
    onSetDefaultLauncher: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val hiddenApps = state.hiddenApps()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(640.dp).fillMaxHeight(),
    ) {
        item { Header("Einstellungen", MaterialTheme.typography.headlineMedium) }

        item {
            ListItem(
                selected = false,
                onClick = state::toggleClock,
                headlineContent = { Text("Uhr anzeigen") },
                trailingContent = { Switch(checked = state.showClock, onCheckedChange = null) },
                modifier = Modifier.focusRequester(first),
            )
        }
        item {
            ListItem(
                selected = false,
                onClick = state::nextBackground,
                headlineContent = { Text("Hintergrund") },
                supportingContent = { Text(Backgrounds[state.background].name) },
            )
        }
        item {
            ListItem(
                selected = false,
                onClick = onSetDefaultLauncher,
                headlineContent = { Text("Als Standard-Launcher festlegen") },
            )
        }
        item {
            ListItem(
                selected = false,
                onClick = onOpenSystemSettings,
                headlineContent = { Text("Android-Einstellungen öffnen") },
            )
        }

        item { Header("Ausgeblendete Apps", MaterialTheme.typography.titleLarge) }
        if (hiddenApps.isEmpty()) {
            item { Text("Keine.", color = Color.White.copy(alpha = 0.7f)) }
        } else {
            items(hiddenApps, key = { it.packageName }) { app ->
                ListItem(
                    selected = false,
                    onClick = { state.setHidden(app.packageName, false) },
                    headlineContent = { Text(app.label) },
                    supportingContent = { Text("Auswählen zum Einblenden") },
                )
            }
        }

        item {
            Text(
                "Version $versionName",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

@Composable
private fun Header(text: String, style: androidx.compose.ui.text.TextStyle) {
    Text(text, style = style, color = Color.White, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}
