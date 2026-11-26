package app.amoenus.launcher

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Wie die App-Kacheln aussehen (Interface → Apps-Design). */
enum class AppsDesign(val title: String, val subtitle: String) {
    Standard("Standard", "Originale App-Farben"),
    Monochrome("Monochrome Apps", "Weiße Kacheln, dunkles Logo · 80 % Deckkraft"),
    Waterdrop("Wassertropfen", "App-Kacheln wölben sich beim Auswählen"),
}

/**
 * Alle Darstellungs-Einstellungen an einem Ort. Jedes Fenster, jede Kachel und die Favoritenleiste
 * liest nur hieraus – so wirkt eine Änderung unter „Darstellung“ überall gleich.
 */
data class Look(
    val glassWindows: Boolean = false,  // Darstellung → Glasfenster
    val waterdropMenus: Boolean = false, // Darstellung → Wassertropfen (Menüs + Statusleiste)
    val frosted: Boolean = true,         // Darstellung → Unschärfe
    val shadow: Boolean = true,          // Darstellung → Schatten
    val darkBackground: Boolean = false, // Darstellung → Dunkler Hintergrund
    val focusBorder: Dp = 2.dp,          // Darstellung → Fokusrahmen + Stärke
    val appsDesign: AppsDesign = AppsDesign.Standard,
) {
    val monochrome get() = appsDesign == AppsDesign.Monochrome
    val waterdropApps get() = appsDesign == AppsDesign.Waterdrop
}

val LocalLook = compositionLocalOf { Look() }

fun LauncherState.look() = Look(
    glassWindows = glassWindows.on,
    waterdropMenus = waterdropMenus.on,
    frosted = dockFrosted.on,
    shadow = dockShadow.on,
    darkBackground = dockDark.on,
    focusBorder = if (focusBorders.on) LauncherState.FOCUS_WIDTHS[focusThickness].dp else 0.dp,
    appsDesign = appsDesign,
)
