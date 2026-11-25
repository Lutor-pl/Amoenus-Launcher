package app.amoenus.launcher

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Darstellungs-Einstellungen, die viele Bausteine brauchen (Fokusrahmen, Monochrom). */
data class Look(val focusBorder: Dp = 1.5.dp, val monochrome: Boolean = false) {
    /** Graustufen-Filter für „Monochrome Apps“ (Leiste und Menüs). */
    val iconFilter: ColorFilter? = if (monochrome) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
}

val LocalLook = compositionLocalOf { Look() }

fun LauncherState.look() = Look(
    focusBorder = if (focusBorders.on) LauncherState.FOCUS_WIDTHS[focusThickness].dp else 0.dp,
    monochrome = monochrome.on,
)
