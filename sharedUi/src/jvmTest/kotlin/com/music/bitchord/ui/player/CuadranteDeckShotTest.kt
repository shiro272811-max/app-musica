package com.music.bitchord.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Image as SkiaImage

/**
 * Dibuja el tema Cuadrante de verdad y guarda el cuadro.
 *
 * No es una lamina: corre el mismo composable que va en el reproductor, con las
 * placas del APK y una portada, y lo renderiza fuera de pantalla al tamano del
 * marco de la app (1080 x 2340).
 */
class CuadranteDeckShotTest {

    private fun imagen(ruta: String): ImageBitmap? {
        val f = File(ruta)
        if (!f.isFile) return null
        return SkiaImage.makeFromEncoded(f.readBytes()).toComposeImageBitmap()
    }

    @Test
    fun cuadrante() {
        val salida = File("build/cuadrante").apply { mkdirs() }
        val escena = ImageComposeScene(1080, 2340, Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                CuadranteDeck(
                    modifier = Modifier.fillMaxSize(),
                    playing = false,
                    progreso = 0.18f,
                    volumen = 0.5f,
                    caratula = imagen("/downloads/1000144115-86275b7f-bf7670a7.jpg"),
                    placa = imagen("/downloads/cuadrante-placa-a.png"),
                    titulo = "LA NUEVA VIOLENCIA",
                    artista = "Dillom",
                    formato = "FLAC 16-BIT 44.1 KHZ",
                    cola = "41 of 622",
                    transcurrido = "0:24",
                    restante = "-2:45",
                )
            }
        }
        File(salida, "cuadrante.png").writeBytes(escena.render(0L).encodeToData()!!.bytes)
        escena.close()
    }
}
