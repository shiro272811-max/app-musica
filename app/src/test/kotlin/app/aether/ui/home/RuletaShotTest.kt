package app.aether.ui.home

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.theme.Ink
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The roulette drawn off the phone, at a phone's size, so the drum, the pointer, the colour field, a
 * person's slot and the roll key can be looked at before it is mounted on the home.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RuletaShotTest {

    @get:Rule
    val compose = createComposeRule()

    /** A stand-in sleeve: a field of two colours going to near black, a different one each time. */
    private fun sleeve(colours: IntArray): ImageBitmap {
        val size = 256
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                colours,
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        android.graphics.Canvas(bitmap).drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return bitmap.asImageBitmap()
    }

    /** Five songs and one person, the way the drum will hold them. */
    private fun entries(): List<RuletaEntry> = listOf(
        RuletaEntry(sleeve(intArrayOf(0xFF6B3A22.toInt(), 0xFFB4633A.toInt(), 0xFF1A0E08.toInt())), "Post Mortem", "Dillom"),
        RuletaEntry(sleeve(intArrayOf(0xFF123B4F.toInt(), 0xFF3E8FA8.toInt(), 0xFF07141A.toInt())), "Amigos", "Wos"),
        RuletaEntry(sleeve(intArrayOf(0xFF4A1230.toInt(), 0xFFB03A6E.toInt(), 0xFF150510.toInt())), "Ciudad de la furia", "Soda Stereo"),
        RuletaEntry(sleeve(intArrayOf(0xFF2C3A12.toInt(), 0xFF7FA83E.toInt(), 0xFF0C1207.toInt())), "De música ligera", "Soda Stereo"),
        RuletaEntry(
            sleeve(intArrayOf(0xFF3A2A6B.toInt(), 0xFF7C82B4.toInt(), 0xFF0F0C1A.toInt())),
            "María Cifuentes",
            person = true,
        ),
        RuletaEntry(sleeve(intArrayOf(0xFF6B1A1A.toInt(), 0xFFC0523A.toInt(), 0xFF1A0707.toInt())), "Lamento boliviano", "Los Enanitos Verdes"),
    )

    private fun shoot(name: String, state: RuletaState) {
        compose.mainClock.autoAdvance = false
        val entries = entries()
        compose.setContent {
            Box(Modifier.size(411.dp, 527.dp).background(Ink.Black)) {
                Ruleta(entries = entries, state = state)
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File("build/shots").apply { mkdirs() }
        FileOutputStream(File(folder, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** At rest: the pointer on the second cover, the drum waiting. */
    @Test
    fun idle() = shoot("ruleta", RuletaState().apply {
        reel = 1f
        phase = RuletaPhase.Idle
    })

    /** Mid-roll: the drum between two covers, the pointer knocked back by the one going past. */
    @Test
    fun rolling() = shoot("ruleta-girando", RuletaState().apply {
        reel = 2.4f
        phase = RuletaPhase.Rolling
        kick = 0.6f
        spin = 0.7f
    })

    /** Landed on a song: the drum on a whole cover, grown, the win ring going out. */
    @Test
    fun landed() = shoot("ruleta-gana", RuletaState().apply {
        reel = 3f
        phase = RuletaPhase.Landed
        result = 3
        pop = 1.04f
        burst = 0.42f
    })

    /** Landed on a person: their slot is round, and their music is what plays next. */
    @Test
    fun person() = shoot("ruleta-persona", RuletaState().apply {
        reel = 4f
        phase = RuletaPhase.Landed
        result = 4
        pop = 1.04f
        burst = 0.42f
    })
}
