package app.amoenus.launcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

/** Farben des Glas-Designs. */
object Glass {
    val Accent = Color(0xFF4FD8FF)          // Türkis für Fokus-Rahmen und Leuchten
    val Tint = Color(0xFF0C2731)            // dunkles Petrol als Grundton der Glasflächen
    val Line = Color.White.copy(alpha = 0.16f)
    val TextDim = Color.White.copy(alpha = 0.72f)
}

/**
 * Glasfläche: halbtransparenter Grundton, heller Verlauf oben und feiner Rand.
 * Echte Weichzeichnung (Blur) gibt es auf TV-Boxen mit Android 9 nicht, der Verlauf wirkt ähnlich.
 */
fun Modifier.glass(shape: Shape, alpha: Float = 0.78f): Modifier = this
    .clip(shape)
    .background(Glass.Tint.copy(alpha = alpha))
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))))
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))), shape)

/** Fokussierbare Glas-Zeile wie in den Einstellungen: Symbol, Text, rechts Wert oder Pfeil. */
@Composable
fun GlassRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable BoxScope.() -> Unit)? = null,
    icon: ImageVector? = null,
    value: String? = null,
    subtitle: String? = null,
    chevron: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth().okKeys(onClick, onLongClick),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.07f),
            contentColor = Color.White,
            focusedContainerColor = Color.White.copy(alpha = 0.30f),
            focusedContentColor = Color.White,
            pressedContainerColor = Color.White.copy(alpha = 0.36f),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, Color.White.copy(alpha = 0.75f)), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(Glass.Accent.copy(alpha = 0.35f), 10.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            when {
                leading != null -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center, content = leading)
                icon != null -> IconBox(icon)
            }
            Box(Modifier.padding(start = if (leading != null || icon != null) 18.dp else 4.dp).weight(1f)) {
                androidx.compose.foundation.layout.Column {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Glass.TextDim)
                    }
                }
            }
            if (value != null) Text(value, style = MaterialTheme.typography.titleMedium, color = Glass.TextDim)
            trailing?.invoke(this)
            if (chevron) Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
fun IconBox(icon: ImageVector, size: Dp = 48.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 10.dp).size(height = 1.dp, width = 1.dp).background(Glass.Line))
}
