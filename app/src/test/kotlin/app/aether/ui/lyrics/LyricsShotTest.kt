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
 * The picture is written to build/shots so CI can publish it and the page can be looked at without
 * installing anything.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsShotTest {

    @get:Rule
    val compose = createComposeRule()

    /** A Japanese song with kanji in every line, and the line being sung in the middle of the page. */
    private val lines = listOf(
        LyricsLine(0, "夜の窓に映る私"),
        LyricsLine(4_000, "君に綴る言葉を探して"),
        LyricsLine(8_000, "今日はいい天気ですね"),
        LyricsLine(12_000, "切なくて泣いた"),
        LyricsLine(16_000, "東京タワーを見上げた"),
        LyricsLine(20_000, "ラララ、歌うよ。"),
    )

    @Test
    fun japaneseLyrics() {
        val glosses = Romaniser.lines(lines)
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
        FileOutputStream(File(folder, "letras-japones.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
