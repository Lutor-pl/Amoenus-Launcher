package app.amoenus.launcher

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.exp

/** Ein Hintergrund besteht aus übereinandergelegten Verläufen. Er wird gezeichnet, nicht als Bild geladen. */
class BackgroundOption(val name: String, val layers: List<Brush>)

fun Modifier.launcherBackground(option: BackgroundOption): Modifier =
    option.layers.fold(this) { m, brush -> m.background(brush) }

/** Weicher Leuchtfleck. x/y relativ zur Bildschirmgröße, Radius relativ zur Breite. */
private fun glow(x: Float, y: Float, radius: Float, color: Color, alpha: Float): Brush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val stops = List(8) { it / 7f }
        return RadialGradientShader(
            center = Offset(x * size.width, y * size.height),
            radius = radius * size.width,
            colors = stops.map { t -> color.copy(alpha = alpha * (exp(-4f * t * t) * (1f - t * t))) },
            colorStops = stops,
        )
    }
}

private fun vertical(top: Long, bottom: Long) = Brush.verticalGradient(listOf(Color(top), Color(bottom)))

val Backgrounds = listOf(
    BackgroundOption(
        "Polarlicht",
        listOf(
            vertical(0xFF070B18, 0xFF0C1528),
            glow(0.55f, -0.05f, 0.50f, Color(0xFF6A3FD1), 0.45f),
            glow(0.84f, 0.16f, 0.55f, Color(0xFF1FB5A8), 0.55f),
            glow(0.08f, 1.05f, 0.60f, Color(0xFF1E4FA8), 0.50f),
            glow(0.98f, 0.95f, 0.35f, Color(0xFFB03A8C), 0.28f),
        ),
    ),
    BackgroundOption("Nachtblau", listOf(vertical(0xFF0F2027, 0xFF203A43))),
    BackgroundOption("Graphit", listOf(vertical(0xFF232526, 0xFF414345))),
    BackgroundOption("Aubergine", listOf(vertical(0xFF2B1036, 0xFF120A1A))),
    BackgroundOption("Waldgrün", listOf(vertical(0xFF0B2B1F, 0xFF1C4532))),
    BackgroundOption("Schwarz", listOf(vertical(0xFF000000, 0xFF000000))),
)
