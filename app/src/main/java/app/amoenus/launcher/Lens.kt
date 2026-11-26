package app.amoenus.launcher

import android.graphics.Bitmap
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

/**
 * „Lupe“ für App-Kacheln (Apps-Design): wölbt das Bild wie unter einer Lupe.
 * In der Mitte am stärksten vergrößert ([center]-fach), zu allen vier Außenkanten gleichmäßig weniger,
 * an jeder Kante (auch den Ecken) unverändert. Dazu ein dezenter Glanz oben und eine leichte Abdunklung
 * an den Kanten. Android 9 kann solche Verzerrungen nicht beim Zeichnen – deshalb wird je App einmal ein
 * fertiges Bild berechnet und zwischengespeichert.
 */
object Lens {
    const val CENTER_ZOOM = 1.4f
    private const val MAX_SIDE = 480

    fun apply(source: Bitmap, center: Float = CENTER_ZOOM): Bitmap {
        val src = if (maxOf(source.width, source.height) > MAX_SIDE) {
            val s = MAX_SIDE.toFloat() / maxOf(source.width, source.height)
            Bitmap.createScaledBitmap(source, (source.width * s).toInt().coerceAtLeast(1), (source.height * s).toInt().coerceAtLeast(1), true)
        } else source
        val w = src.width; val h = src.height
        val inPx = IntArray(w * h); src.getPixels(inPx, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        val a = 1f / center
        val cx = (w - 1) / 2f; val cy = (h - 1) / 2f
        val hw = w / 2f; val hh = h / 2f
        for (y in 0 until h) {
            val ny = (y - cy) / hh
            for (x in 0 until w) {
                val nx = (x - cx) / hw
                // Norm, die an allen Außenkanten 1 ist (fast rechteckig) → Wölbung bis in jede Kante
                val r = min(1f, sqrtSqrt(nx * nx * nx * nx + ny * ny * ny * ny))
                val f = a + (1 - a) * r * r
                val sx = (cx + nx * f * hw).coerceIn(0f, w - 1f)
                val sy = (cy + ny * f * hh).coerceIn(0f, h - 1f)
                val c = bilinear(inPx, w, h, sx, sy)
                // Glanz oben (dezent) und Abdunklung zu den Kanten
                val gx = nx / 0.95f; val gy = (ny + 0.6f) / 0.5f
                val hl = (1f - (gx * gx + gy * gy)).coerceAtLeast(0f).let { it * it * 38f }
                val vig = (r - 0.8f).coerceAtLeast(0f) * 30f
                val add = hl - vig
                val al = c ushr 24
                val rr = ((c shr 16 and 0xFF) + add).toInt().coerceIn(0, 255)
                val gg = ((c shr 8 and 0xFF) + add).toInt().coerceIn(0, 255)
                val bb = ((c and 0xFF) + add).toInt().coerceIn(0, 255)
                out[y * w + x] = (al shl 24) or (rr shl 16) or (gg shl 8) or bb
            }
        }
        if (src !== source) src.recycle()
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun sqrtSqrt(v: Float) = sqrt(sqrt(v))

    private fun bilinear(px: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val x0 = floor(x).toInt(); val y0 = floor(y).toInt()
        val x1 = min(x0 + 1, w - 1); val y1 = min(y0 + 1, h - 1)
        val fx = x - x0; val fy = y - y0
        val c00 = px[y0 * w + x0]; val c10 = px[y0 * w + x1]; val c01 = px[y1 * w + x0]; val c11 = px[y1 * w + x1]
        var res = 0
        for (sh in intArrayOf(24, 16, 8, 0)) {
            val v = ((c00 shr sh and 0xFF) * (1 - fx) * (1 - fy) + (c10 shr sh and 0xFF) * fx * (1 - fy) +
                (c01 shr sh and 0xFF) * (1 - fx) * fy + (c11 shr sh and 0xFF) * fx * fy)
            res = res or ((v + 0.5f).toInt().coerceIn(0, 255) shl sh)
        }
        return res
    }

}
