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
 * The room Síncopa is built in, written out: black is the room, white is precious, most type is grey,
 * and the one colour the app owns is the red of the dial's hand. Every theme starts from a set of
 * these, and [Ink] wears whichever one is in force.
 */
val DefaultPalette = Palette(
    black = Color(0xFF000000),
    white = Color(0xFFFFFFFF),
    grey = Color(0xFF9A9A9A),
    dim = Color(0xFF828282),
    faint = Color(0xFF3A3A3A),
    charcoal = Color(0xFF0D0D0D),
    coal = Color(0xFF161616),
    hairline = Color(0x1AFFFFFF),
    edge = Color(0x33FFFFFF),
    glassTint = Color(0x52000000),
    signal = Color(0xFFFF3B30),
)

/**
 * Compás: the base theme, and the one the app wears by default. A black room, white for what
 * matters, grey for the rest; artwork brings the only colour.
 */
val Compas = SincopaTheme(
    id = "compas",
    label = "Compás",
    palette = DefaultPalette,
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
