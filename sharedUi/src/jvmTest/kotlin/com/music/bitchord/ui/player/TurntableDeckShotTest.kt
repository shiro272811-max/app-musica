package com.music.bitchord.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image as SkiaImage

/**
 * Dibuja el tocadiscos de verdad y guarda los cuadros como PNG.
 *
 * No es un mockup: corre el mismo composable que va en el reproductor, con las
 * mismas capas del APK, y lo renderiza fuera de pantalla. Lo que sale de aca es
 * lo que la app dibuja.
 */
class TurntableDeckShotTest {

    private val assets = File("src/../app/src/main/assets/turntable")

    private fun capa(nombre: String): ImageBitmap? {
        val carpeta = listOf(
            File("../app/src/main/assets/turntable"),
            File("app/src/main/assets/turntable"),
            assets,
        ).firstOrNull { File(it, "$nombre.webp").isFile } ?: return null
        val bytes = File(carpeta, "$nombre.webp").readBytes()
        return SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }

    private val capas = HashMap<String, ImageBitmap?>()

    @Test
    fun cuadros() {
        val salida = File("build/tocadiscos").apply { mkdirs() }
        val ancho = 1080
        val alto = (ancho / Tocadiscos.MARCO_ASPECTO).toInt()
        var playing by mutableStateOf(false)
        var hayPista by mutableStateOf(false)

        val escena = ImageComposeScene(ancho, alto, Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                TurntableDeck(
                    modifier = Modifier.fillMaxSize(),
                    playing = playing,
                    hayPista = hayPista,
                    layer = { nombre -> capas.getOrPut(nombre) { capa(nombre) } },
                )
            }
        }

        fun cuadro(ms: Long, nombre: String) {
            val imagen = escena.render(ms * 1_000_000L)
            File(salida, "$nombre.png").writeBytes(imagen.encodeToData()!!.bytes)
        }

        // Apagado: nada cargado, el brazo en su descanso y el plato quieto.
        cuadro(0, "1-apagado")
        cuadro(1_000, "1-apagado-1s")

        // Suena: el brazo baja y el disco agarra velocidad.
        hayPista = true
        playing = true
        var t = 1_000L
        repeat(40) {
            t += 16
            cuadro(t, "2-suena-$t")
        }
        // Un par de cuadros ya en regimen, separados un tercio de vuelta.
        cuadro(t + 600, "3-girando-a")
        cuadro(t + 1200, "3-girando-b")

        // Pausa: frena y el brazo vuelve.
        playing = false
        var p = t + 1200
        repeat(40) {
            p += 16
            cuadro(p, "4-pausa-$p")
        }
        cuadro(p + 1_500, "5-pausado")
        escena.close()
    }
}
