package app.tvlauncher

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

class BackgroundOption(val name: String, val brush: Brush)

val Backgrounds = listOf(
    BackgroundOption("Nachtblau", Brush.verticalGradient(listOf(Color(0xFF0F2027), Color(0xFF203A43)))),
    BackgroundOption("Graphit", Brush.verticalGradient(listOf(Color(0xFF232526), Color(0xFF414345)))),
    BackgroundOption("Aubergine", Brush.verticalGradient(listOf(Color(0xFF2B1036), Color(0xFF120A1A)))),
    BackgroundOption("Waldgrün", Brush.verticalGradient(listOf(Color(0xFF0B2B1F), Color(0xFF1C4532)))),
    BackgroundOption("Schwarz", Brush.verticalGradient(listOf(Color.Black, Color.Black))),
)
