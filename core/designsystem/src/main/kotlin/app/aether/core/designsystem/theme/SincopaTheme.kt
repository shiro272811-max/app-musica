package app.aether.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * A theme is the room the app is shown in: its light and its dark, what is precious and what is
 * merely there. Síncopa ships one, Compás, and the others come later. A screen asks the theme for
 * its colours instead of naming them, so a new theme is a new set of values, not a new screen.
 */
data class Palette(
    /** The room. */
    val black: Color,
    /** What matters most, and nothing else. */
    val white: Color,
    /** Secondary type: artists, details. */
    val grey: Color,
    /** Tertiary type: timestamps, counts, straplines. */
    val dim: Color,
    /** Faint: placeholders, disabled. */
    val faint: Color,
    /** Raised surfaces: a sheet, a skeleton. */
    val charcoal: Color,
    val coal: Color,
    /** Hairlines and edges: white at a whisper. */
    val hairline: Color,
    val edge: Color,
    /** Glass tint over what it floats on. */
    val glassTint: Color,
    /** The one colour a theme owns: the red of the dial's hand, and nothing else. */
    val signal: Color,
)

/**
 * One theme. [id] never changes: it is what the settings remember. [label] is what a person reads.
 */
data class SincopaTheme(
    val id: String,
    val label: String,
    val palette: Palette,
)

/**
 * Compás: the base theme, and the one the app wears by default. A black room, white for what
 * matters, grey for the rest; artwork brings the only colour.
 */
val Compas = SincopaTheme(
    id = "compas",
    label = "Compás",
    palette = Palette(
        black = Ink.Black,
        white = Ink.White,
        grey = Ink.Grey,
        dim = Ink.Dim,
        faint = Ink.Faint,
        charcoal = Ink.Charcoal,
        coal = Ink.Coal,
        hairline = Ink.Hairline,
        edge = Ink.Edge,
        glassTint = Ink.GlassTint,
        signal = Ink.Signal,
    ),
)

/** Every theme the app can wear, in the order the settings will show them. */
val Themes: List<SincopaTheme> = listOf(Compas)

/** The theme with [id], or Compás when nothing matches, so a missing theme never leaves a screen bare. */
fun themeById(id: String?): SincopaTheme = Themes.firstOrNull { it.id == id } ?: Compas

/**
 * The theme in force. Screens read this; nothing names a colour of its own once it has moved over.
 * It falls back to Compás so a screen drawn outside the app — a shot, a preview — still has a room.
 */
val LocalSincopaTheme = staticCompositionLocalOf { Compas }
