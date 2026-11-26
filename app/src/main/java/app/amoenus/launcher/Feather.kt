package app.amoenus.launcher

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/** Weiche Rampe (smoothstep) von unsichtbar zu sichtbar und zurück, wie im Plex Launcher. */
private fun ramp(edge: Float): Array<Pair<Float, Color>> {
    val steps = 12
    val list = ArrayList<Pair<Float, Color>>()
    fun smooth(t: Float) = t * t * (3 - 2 * t)
    for (i in 0..steps) { val t = i / steps.toFloat(); list += (edge * t) to Color.Black.copy(alpha = smooth(t)) }
    for (i in steps downTo 0) { val t = i / steps.toFloat(); list += (1 - edge * t) to Color.Black.copy(alpha = smooth(t)) }
    return list.toTypedArray()
}

/** Lässt den Inhalt zu allen vier Rändern weich auslaufen – ohne sichtbare Kante. */
fun Modifier.feather(horizontalEdge: Float = 0.22f, verticalEdge: Float = 0.30f): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(Brush.horizontalGradient(*ramp(horizontalEdge)), blendMode = BlendMode.DstIn)
        drawRect(Brush.verticalGradient(*ramp(verticalEdge)), blendMode = BlendMode.DstIn)
    }

/** Bild nach links ausblenden (Banner: 0 → 63 % → 100 % bei 0 / 30 / 60 % der Breite). */
fun Modifier.fadeLeft(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, 0.3f to Color.Black.copy(alpha = 0.63f), 0.6f to Color.Black),
            blendMode = BlendMode.DstIn,
        )
    }
