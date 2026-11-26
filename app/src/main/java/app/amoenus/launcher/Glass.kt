package app.amoenus.launcher

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

/** Farben des Designs. */
object Glass {
    /** Fokus-Rahmen und Leuchten: sehr helles Blau. */
    val Accent = Color(0xFFBFEFFF)
    val Glow = Color(0xFF9FE4FF)
    /** Grundton aller Fenster und der Favoritenleiste: Graphit. */
    val Graphite = Color(0xFF2A2C30)
    val Line = Color.White.copy(alpha = 0.16f)
    val TextDim = Color.White.copy(alpha = 0.72f)
    val PlexOrange = Color(0xFFE5A00D)

    /** Einheitliche Größen der Einstellungs-Fenster (30 % kleiner als zuvor). */
    val PanelWidth = 294.dp
    val TitleSize = 17.sp
    val RowTitle = 11.5.sp
    val RowSub = 9.sp
    val RowValue = 10.sp
    val IconBox = 28.dp
    val IconSize = 16.dp
}

/**
 * Fläche für jedes Fenster und die Favoritenleiste. Liest alle Darstellungs-Einstellungen:
 * Graphit mit fester Deckkraft (90 %), dazu Unschärfe und dunkler Hintergrund. (Glasfenster und Schatten entfernt.)
 */
fun Modifier.window(shape: Shape, opaque: Float = WindowOpacity): Modifier = composed {
    val look = LocalLook.current
    val base = opaque
    this
        .clip(shape)
        .background(Glass.Graphite.copy(alpha = base))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.07f))), shape)
}

/**
 * Fensterfläche ohne Rahmen, Schatten und Kante – nur die Füllung nach „Darstellung“
 * (Glasfenster, Dunkler Hintergrund, Unschärfe). Für Fenster, die weich in den Hintergrund auslaufen.
 */
fun Modifier.windowFill(opaque: Float = WindowOpacity): Modifier = composed {
    val look = LocalLook.current
    this
        .background(Glass.Graphite.copy(alpha = opaque))
}

/**
 * Fensterfläche ohne Rahmen, die sehr weich in das Hintergrundbild ausläuft – wie die Blase „Neu bei Plex“.
 * Die Fläche wird um [outset] über den eigentlichen Platz hinaus gezeichnet (auch über den Bildrand),
 * der Verlauf ist [fade] breit; so liegt der Inhalt auf voller Fläche, der Rand wird trotzdem ganz weich.
 * Nur der Hintergrund wird ausgeblendet, der Inhalt bleibt voll sichtbar.
 */
fun Modifier.softWindow(fade: Dp = 96.dp, outset: Dp = 72.dp, corner: Dp = 28.dp, opaque: Float = WindowOpacity): Modifier = composed {
    val look = LocalLook.current
    val dark = look.darkBackground
    val frosted = look.frosted
    // Leistung: Fläche samt weichem Rand wird nur einmal je Größe als Bild berechnet (Mi Box hat eine
    // schwache Grafik). Danach wird nur noch dieses Bild gezeigt – Navigation und Scrollen bleiben flüssig.
    drawWithCache {
        val o = outset.toPx()
        // halbe Auflösung genügt für den weichen Verlauf und spart Speicher (Vollbild ≈ 3 MB statt 11 MB)
        val q = 0.5f
        val w = ((size.width + o * 2) * q).toInt().coerceAtLeast(1)
        val h = ((size.height + o * 2) * q).toInt().coerceAtLeast(1)
        val img = softWindowBitmap(w, h, fade.toPx() * q, corner.toPx() * q, opaque, dark, frosted).asImageBitmap()
        val dstSize = IntSize((size.width + o * 2).toInt(), (size.height + o * 2).toInt())
        val dstOffset = IntOffset(-o.toInt(), -o.toInt())
        onDrawBehind { drawImage(img, dstOffset = dstOffset, dstSize = dstSize, filterQuality = FilterQuality.Low) }
    }
}

/**
 * Zeichnet Füllung und weichen, abgerundeten Rand einmalig in ein Bitmap.
 * Der Verlauf wird Punkt für Punkt berechnet (Abstand zu einem abgerundeten Rechteck, smootherstep),
 * ohne Mischmodi – die wirkten auf der Mi Box nicht, das Fenster war dann hart und eckig.
 */
private fun softWindowBitmap(w: Int, h: Int, fadePx: Float, cornerPx: Float, opaque: Float, dark: Boolean, frosted: Boolean): android.graphics.Bitmap {
    val f = fadePx.coerceIn(1f, minOf(w, h) / 2f)
    // inneres Rechteck (volle Deckkraft) mit Eckenradius; außen davon läuft die Fläche über f aus
    val left = f; val top = f; val right = w - f; val bottom = h - f
    val r = cornerPx.coerceAtMost(minOf(right - left, bottom - top) / 2f).coerceAtLeast(0f)
    val g = Glass.Graphite
    val px = IntArray(w * h)
    for (y in 0 until h) {
        // Füllfarbe dieser Zeile: Graphit (opaque) → optional 30 % Schwarz → optional heller Schleier (oben 10 %, unten 3 %)
        var cr = g.red; var cg = g.green; var cb = g.blue; var ca = opaque
        fun over(r2: Float, g2: Float, b2: Float, a2: Float) {
            val na = a2 + ca * (1 - a2)
            if (na > 0f) {
                cr = (r2 * a2 + cr * ca * (1 - a2)) / na; cg = (g2 * a2 + cg * ca * (1 - a2)) / na; cb = (b2 * a2 + cb * ca * (1 - a2)) / na
            }
            ca = na
        }
        if (dark) over(0f, 0f, 0f, 0.30f)
        if (frosted) over(1f, 1f, 1f, 0.10f + (0.03f - 0.10f) * (y / (h - 1f).coerceAtLeast(1f)))
        val rgb = ((cr * 255).toInt() shl 16) or ((cg * 255).toInt() shl 8) or (cb * 255).toInt()
        val fy = y + 0.5f
        for (x in 0 until w) {
            val fx = x + 0.5f
            // Abstand zum inneren abgerundeten Rechteck (0 = innen)
            val qx = maxOf(left + r - fx, 0f, fx - (right - r))
            val qy = maxOf(top + r - fy, 0f, fy - (bottom - r))
            val d = (kotlin.math.sqrt(qx * qx + qy * qy) - r).coerceAtLeast(0f)
            val t = (1f - d / f).coerceIn(0f, 1f)
            val m = t * t * t * (t * (t * 6 - 15) + 10) // smootherstep
            val a = (ca * m * 255f + 0.5f).toInt().coerceIn(0, 255)
            px[y * w + x] = (a shl 24) or rgb
        }
    }
    return android.graphics.Bitmap.createBitmap(px, w, h, android.graphics.Bitmap.Config.ARGB_8888)
}

/** Grundfarbe der Kacheln; mit „Dunkler Hintergrund“ deutlich dunkler. */
fun tileBase(look: Look): Color = if (look.darkBackground) Color(0xFF0E0F11) else Color(0xFF1C1E22)

/** „Unschärfe“: matter heller Schleier (echte Weichzeichnung gibt es unter Android 9 nicht), etwas stärker als früher. */
fun Modifier.frostVeil(on: Boolean): Modifier = if (!on) this else drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))))
}

/** Deckkraft aller Fensterflächen (vorher 80 %, auf Wunsch 10 % mehr). */
const val WindowOpacity = 0.90f

/** Kompatibel zu älterem Code. */
fun Modifier.glass(shape: Shape, alpha: Float = WindowOpacity): Modifier = window(shape, alpha)

/**
 * „Vergrößerungsglas“ (intern waterdrop): Glanz von oben, Schatten nach unten, leichte Wölbung und etwas größer.
 * Ähnlich wie „Liquid Glass“, soweit Android 9 das zeichnen kann.
 */
/** Vergrößerungsglas um 7 % verstärkt (Menüs/Statusleiste und App-Kacheln). */
private const val BOOST = 1.07f

fun Modifier.waterdrop(active: Boolean, shape: Shape, strength: Float = 1f): Modifier = composed {
    val t by animateFloatAsState(if (active) 1f else 0f, tween(220), label = "drop")
    val k = strength * BOOST
    this
        .graphicsLayer {
            val s = 1f + 0.05f * t * k
            scaleX = s; scaleY = s
            rotationX = -6f * t * k
            cameraDistance = 14f * density
        }
        .drawWithContent {
            drawContent()
            if (t > 0f) {
                drawRect(Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.42f * t * BOOST), 0.45f to Color.White.copy(alpha = 0.10f * t * BOOST),
                    0.75f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.18f * t * BOOST),
                ))
                drawRect(Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.30f * t * BOOST), Color.Transparent),
                    center = Offset(size.width * 0.5f, 0f), radius = size.width * 0.6f,
                ))
            }
        }
}

/** Fokussierbare Zeile in allen Menüs: Symbol, Text, rechts Wert, Schalter oder Pfeil. */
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
    enabled: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val look = LocalLook.current
    val shape = RoundedCornerShape(17.dp)
    var focused by remember { mutableStateOf(false) }
    val drop = look.waterdropMenus && focused
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.okKeys(onClick, onLongClick),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            // eigene dunkle Fläche (97 %), damit die Kacheln frei schwebend auf jedem Bild lesbar sind;
            // „Dunkler Hintergrund“ dunkelt sie weiter ab. Ausgewählt: hell, aber genauso deckend.
            containerColor = tileBase(look).copy(alpha = 0.97f),
            contentColor = Color.White,
            focusedContainerColor = lerp(tileBase(look), Color.White, if (look.waterdropMenus) 0.20f else 0.28f).copy(alpha = 0.97f),
            focusedContentColor = Color.White,
            pressedContainerColor = lerp(tileBase(look), Color.White, 0.34f).copy(alpha = 0.97f),
            disabledContainerColor = tileBase(look).copy(alpha = 0.80f),
            disabledContentColor = Color.White.copy(alpha = 0.4f),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), shape = shape),
            focusedBorder = Border(BorderStroke(look.focusBorder.coerceAtLeast(1.dp), Color.White.copy(alpha = 0.75f)), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (look.waterdropMenus) 1f else 1.02f),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(Glass.Glow.copy(alpha = 0.40f), 8.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.frostVeil(look.frosted).waterdrop(drop, shape).padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            when {
                leading != null -> Box(Modifier.size(Glass.IconBox), contentAlignment = Alignment.Center, content = leading)
                icon != null -> IconBox(icon)
            }
            Box(Modifier.padding(start = if (leading != null || icon != null) 10.dp else 3.dp).weight(1f)) {
                Column {
                    Text(title, fontSize = if (drop) Glass.RowTitle * 1.12f else Glass.RowTitle, fontWeight = FontWeight.Medium)
                    if (subtitle != null) Text(subtitle, fontSize = Glass.RowSub, color = Glass.TextDim, lineHeight = 11.sp)
                }
            }
            if (value != null) Text(value, fontSize = Glass.RowValue, color = Glass.TextDim)
            trailing?.invoke(this)
            if (chevron) Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.padding(start = 4.dp).size(17.dp))
        }
    }
}

@Composable
fun IconBox(icon: ImageVector, size: Dp = Glass.IconBox) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(Glass.IconSize))
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 7.dp).height(1.dp).background(Glass.Line))
}

/** Schalter: aus = heller Knopf links, an = dunkler Knopf rechts auf weißer Bahn. */
@Composable
fun GlassSwitch(on: Boolean) {
    Box(
        Modifier
            .size(width = 35.dp, height = 20.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (on) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.22f))
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(if (on) Color(0xFF101418) else Color.White.copy(alpha = 0.9f)))
    }
}

/** Auswahlkreis für Listen mit einer Auswahl. */
@Composable
fun RadioDot(selected: Boolean) {
    Box(
        Modifier.size(18.dp).border(2.dp, Color.White, RoundedCornerShape(9.dp)).padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp)).background(Color.White))
    }
}

/** Knopf im Fenster-Design (Verbinden, Abbrechen, Aktualisieren …). */
@Composable
fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, icon: ImageVector? = null, enabled: Boolean = true, styled: Boolean = false) {
    val look = LocalLook.current
    val shape = RoundedCornerShape(12.dp)
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            // styled (Aktualisieren bei Plex): „Dunkler Hintergrund“ dunkelt den Knopf ab, „Unschärfe“ gibt einen Schleier
            containerColor = if (primary) Glass.PlexOrange else if (styled && look.darkBackground) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
            contentColor = if (primary) Color(0xFF111111) else Color.White,
            focusedContainerColor = if (primary) Glass.PlexOrange else Color.White.copy(alpha = 0.28f),
            focusedContentColor = if (primary) Color(0xFF111111) else Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = if (primary) 0f else 0.5f)), shape = shape),
            focusedBorder = Border(BorderStroke(look.focusBorder.coerceAtLeast(1.dp), Glass.Accent), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(Glass.Glow.copy(alpha = 0.55f), 10.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.frostVeil(styled && look.frosted).waterdrop(look.waterdropMenus && focused, shape).padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp).padding(end = 2.dp))
            Text(text, style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = if (icon != null) 4.dp else 0.dp))
        }
    }
}

/** Texteingabe im Glas-Stil (öffnet die Bildschirmtastatur des Fernsehers). */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    password: Boolean = false,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = interaction,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontSize = 12.sp),
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Glass.Accent),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = if (focused) 0.22f else 0.08f))
            .border(if (focused) 2.dp else 1.dp, if (focused) Glass.Accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, fontSize = 12.sp, color = Glass.TextDim)
                inner()
            }
        },
    )
}
