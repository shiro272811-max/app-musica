package app.aether.ui.lyrics

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.theme.Ink
import app.aether.core.lyrics.LyricsLine
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The lyrics page drawn off the phone: the same Verse composable the app shows, with the same
 * typefaces, the same reading worked out by Romaniser, at a phone's size (411 × 914 dp at xxhdpi).
 * The pictures are written to build/shots so CI can publish them and the page can be looked at
 * without installing anything. The plain [android.app.Application] is used: the app's own would
 * load native libraries a unit test has no business loading.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsShotTest {

    @get:Rule
    val compose = createComposeRule()

    /** Lines short enough for one word to a line, and the readings under them with room to spare. */
    private val short = listOf(
        LyricsLine(0, "夜の窓に映る私"),
        LyricsLine(4_000, "君に綴る"),
        LyricsLine(8_000, "切なくて泣いた"),
        LyricsLine(12_000, "今日は学校へ行きます"),
        LyricsLine(16_000, "ラララ、歌うよ。"),
    )

    /** A line that runs the width of the phone, to see the readings keep their place and their size. */
    private val long = listOf(
        LyricsLine(0, "夜の窓に映る私"),
        LyricsLine(4_000, "君に綴る言葉を探して今夜もまた東京の街を歩いてる"),
        LyricsLine(8_000, "今日はいい天気ですね"),
        LyricsLine(12_000, "東京タワーを見上げた"),
    )

    @Test
    fun shortLines() = shoot("letras-japones-corta", short)

    @Test
    fun longLine() = shoot("letras-japones-larga", long)

    /** The same lines on the wheel, with the line being sung in the middle. */
    @Test
    fun odometer() = shootOdometer("letras-rodillo", short)

    /** The same wheel with a line long enough to wrap, to see it given its room instead of cut. */
    @Test
    fun odometerLongLine() = shootOdometer("letras-rodillo-larga", long)

    /**
     * The wheel caught in the middle of a turn: the second line is nine tenths sung, so the drum is
     * between the second line and the third. This is the moment that decides whether the change of
     * line reads as a turn or as a jump.
     */
    @Test
    fun odometerTurning() = shootOdometer("letras-rodillo-girando", short, at = 7_600L)

    /** The wheel with [lines], the second one being sung, written to build/shots. */
    private fun shootOdometer(name: String, lines: List<LyricsLine>, at: Long = 6_000L) {
        val glosses = Romaniser.lines(lines)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.size(411.dp, 914.dp).background(Ink.Black)) {
                Odometer(
                    lines,
                    glosses,
                    positionNow = { at },
                    playing = true,
                    onSeek = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(2_500)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(folder, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The page with [lines], the second one being sung, written to build/shots. */
    private fun shoot(name: String, lines: List<LyricsLine>) {
        val glosses = Romaniser.lines(lines)
        // The page reads the clock frame by frame, so it is driven by hand rather than waited on.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.size(411.dp, 914.dp).background(Ink.Black)) {
                Verse(
                    lines,
                    glosses,
                    positionNow = { 6_000L },
                    playing = true,
                    onSeek = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(2_500)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(folder, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
