package app.aether.ui.player

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.component.Glyph
import app.aether.core.designsystem.component.Icon
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Type
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The speedometer face drawn off the phone, at a phone's size, so the arc, the marks, the hand and
 * the keys on the band can be looked at against the picture Shiro sent before anything is built
 * into the player.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VelocimetroShotTest {

    @get:Rule
    val compose = createComposeRule()

    /** The keys of the band, as the picture has them: the play key in the middle, and wider. */
    private val weights = listOf(1f, 1f, 1f, 1.7f, 1f, 1f, 1f)

    @Test
    fun face() = shoot("velocimetro", 0.18f)

    /** The whole page: the queue's rows above, the dial in front of them. */
    @Test
    fun page() = shootPage("velocimetro-pagina", 0.18f)

    /** The hand further round, to see the marks it has passed and the ones ahead. */
    @Test
    fun faceFar() = shoot("velocimetro-lejos", 0.62f)

    /**
     * A stand-in sleeve for the shots: a warm brown going to near black, so the light inside the
     * dial has something to come from. Not a picture of anything, and never shipped.
     */
    private fun sleeve(): ImageBitmap {
        val size = 256
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(0xFF6B3A22.toInt(), 0xFFB4633A.toInt(), 0xFF1A0E08.toInt()),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        android.graphics.Canvas(bitmap).drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return bitmap.asImageBitmap()
    }

    private val rows = listOf(
        VelocimetroRow("Post Mortem", "Dillom", "FLAC 16-BIT", "2:45", null),
        VelocimetroRow("Amigos", "Wos", "FLAC 24-BIT", "4:01", null, playing = true),
        VelocimetroRow("Ciudad de la furia", "Soda Stereo", null, "3:32", null),
        VelocimetroRow("De música ligera", "Soda Stereo", "FLAC 16-BIT", "3:31", null),
        VelocimetroRow("Triste", "Babasónicos", null, "3:04", null),
    )

    private fun shootPage(name: String, progress: Float) {
        compose.mainClock.autoAdvance = false
        val art = sleeve()
        compose.setContent {
            Box(Modifier.size(411.dp, 914.dp)) {
                VelocimetroScreen(
                    rows = rows,
                    progress = progress,
                    elapsed = "0:24",
                    remaining = "-2:45",
                    art = art,
                    onPrevious = {},
                    onNext = {},
                    weights = weights,
                ) { index ->
                    keys(index)
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(folder, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The seven keys of the band, as the picture has them. */
    @androidx.compose.runtime.Composable
    private fun keys(index: Int) {
        when (index) {
            0 -> Icon(Glyph.Shuffle, color = { Color.White.copy(alpha = 0.86f) }, size = 19.dp)
            1 -> Icon(Glyph.Heart, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
            2 -> BasicText("99", style = Type.Title, color = { Color.White.copy(alpha = 0.86f) })
            3 -> Icon(Glyph.Play, color = { Color.White }, size = 26.dp)
            4 -> Icon(Glyph.Queue, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
            5 -> Icon(Glyph.Repeat, color = { Color.White.copy(alpha = 0.86f) }, size = 19.dp)
            else -> Icon(Glyph.More, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
        }
    }

    private fun shoot(name: String, progress: Float) {
        compose.mainClock.autoAdvance = false
        val art = sleeve()
        compose.setContent {
            Box(Modifier.size(411.dp, 914.dp).background(Ink.Black)) {
                VelocimetroFace(
                    progress = progress,
                    elapsed = "0:24",
                    remaining = "-2:45",
                    weights = weights,
                    art = art,
                ) { index ->
                    when (index) {
                        0 -> Icon(Glyph.Shuffle, color = { Color.White.copy(alpha = 0.86f) }, size = 19.dp)
                        1 -> Icon(Glyph.Heart, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
                        2 -> BasicText("99", style = Type.Title, color = { Color.White.copy(alpha = 0.86f) })
                        3 -> Icon(Glyph.Play, color = { Color.White }, size = 26.dp)
                        4 -> Icon(Glyph.Queue, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
                        5 -> Icon(Glyph.Repeat, color = { Color.White.copy(alpha = 0.86f) }, size = 19.dp)
                        else -> Icon(Glyph.More, color = { Color.White.copy(alpha = 0.86f) }, size = 20.dp)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(folder, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
