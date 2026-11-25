package app.amoenus.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text

@Composable
fun AppMenu(
    app: AppEntry,
    state: LauncherState,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val isFavorite = state.isFavorite(app.packageName)
    val isHidden = app.packageName in state.hidden
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    // Das Menü öffnet sich, während OK noch gedrückt ist (langer Druck). Das Loslassen darf hier
    // keinen Knopf auslösen: OK zählt erst, wenn der Druck im Menü selbst begonnen hat.
    val okArmed = remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(containerColor = Glass.Tint.copy(alpha = 0.97f)),
            border = androidx.tv.material3.Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)), shape = RoundedCornerShape(28.dp)),
            modifier = Modifier.onPreviewKeyEvent { e ->
                val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                when {
                    !ok -> false
                    e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0 -> { okArmed.value = true; false }
                    !okArmed.value -> true // Wiederholungen und Loslassen vom langen Druck schlucken
                    else -> false
                }
            },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(24.dp).width(380.dp),
            ) {
                Text(app.label, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))

                val full = !isFavorite && state.favoritesFull()
                MenuButton(
                    when {
                        isFavorite -> "Aus Favoritenleiste entfernen"
                        full -> "Leiste voll (${state.dockSlots} Plätze, mehr unter Interface)"
                        else -> "In Favoritenleiste legen"
                    },
                    Modifier.focusRequester(first),
                    enabled = !full,
                ) { state.toggleFavorite(app.packageName); onDismiss() }

                if (isFavorite) {
                    // Menü bleibt offen, damit man mehrmals verschieben kann.
                    MenuButton("In der Leiste nach links") { state.moveFavorite(app.packageName, -1) }
                    MenuButton("In der Leiste nach rechts") { state.moveFavorite(app.packageName, +1) }
                }
                MenuButton(if (isHidden) "Wieder einblenden" else "Ausblenden") {
                    state.setHidden(app.packageName, !isHidden); onDismiss()
                }
                MenuButton("App-Info") { onAppInfo(); onDismiss() }
                MenuButton("Deinstallieren") { onUninstall(); onDismiss() }
            }
        }
    }
}

@Composable
private fun MenuButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.fillMaxWidth(), enabled = enabled) { Text(text) }
}
