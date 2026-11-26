package app.amoenus.launcher

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/** Weiche Rampe (smoothstep) von unsichtbar zu sichtbar und zurück, wie im Plex Launcher. */
internal fun ramp(edge: Float, smoother: Boolean = false): Array<Pair<Float, Color>> {
    val steps = if (smoother) 20 else 12
    val list = ArrayList<Pair<Float, Color>>()
    // smoothstep (Leiste); smootherstep = durchsichtiger auslaufend (Neu bei Plex, Weiterschauen wie 0.12.9–0.13.2)
    fun smooth(t: Float) = if (smoother) t * t * t * (t * (t * 6 - 15) + 10) else t * t * (3 - 2 * t)
    for (i in 0..steps) { val t = i / steps.toFloat(); list += (edge * t) to Color.Black.copy(alpha = smooth(t)) }
    for (i in steps downTo 0) { val t = i / steps.toFloat(); list += (1 - edge * t) to Color.Black.copy(alpha = smooth(t)) }
    return list.toTypedArray()
}

/** Lässt den Inhalt zu allen vier Rändern weich auslaufen – ohne sichtbare Kante. */
fun Modifier.feather(horizontalEdge: Float = 0.22f, verticalEdge: Float = 0.30f, smoother: Boolean = false): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(Brush.horizontalGradient(*ramp(horizontalEdge, smoother)), blendMode = BlendMode.DstIn)
        drawRect(Brush.verticalGradient(*ramp(verticalEdge, smoother)), blendMode = BlendMode.DstIn)
    }

/**
 * Nur links und unten weich auslaufen (oben und rechts scharf bis zum Bildschirmrand) –
 * für das Vorschaubild auf „Weiterschauen“ in der oberen rechten Ecke.
 */
fun Modifier.featherLeftBottom(leftEdge: Float = 0.22f, bottomEdge: Float = 0.30f, smoother: Boolean = true): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val l = ramp(leftEdge, smoother).filter { it.first <= 0.5f }.toMutableList().apply { add(1f to Color.Black) }
        val b = ramp(bottomEdge, smoother).filter { it.first >= 0.5f }.toMutableList().apply { add(0, 0f to Color.Black) }
        drawRect(Brush.horizontalGradient(*l.toTypedArray()), blendMode = BlendMode.DstIn)
        drawRect(Brush.verticalGradient(*b.toTypedArray()), blendMode = BlendMode.DstIn)
    }
