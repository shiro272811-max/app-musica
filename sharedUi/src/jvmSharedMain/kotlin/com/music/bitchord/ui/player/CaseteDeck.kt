package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * El tema Casete: el reproductor.
 *
 * La foto del aparato viene entera del APK (`casete-reproductor.webp`): el metal,
 * la puerta con el casete, la madera con las teclas, la etiqueta impresa. Encima
 * se dibuja solo lo que se mueve: lo que dice la pantalla del LCD, el nivel, la
 * linea de avance y los dos tiempos.
 *
 * Todo se mide sobre un marco de 1080 x 2340 y se escala al ancho real, asi las
 * posiciones son las de la lamina aprobada en cualquier telefono.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

/** Coordenadas del aparato tal como se midieron en su foto (941 px de ancho). */
private const val TRAZA_ANCHO = 941f
private const val ESCALA = MARCO_ANCHO / TRAZA_ANCHO

/** El aparato se centra en alto: la franja de arriba y la de abajo se estiran. */
private const val Y0 = (MARCO_ALTO - 1672f * ESCALA) / 2f

private val AMBAR = Color(0xFF2E1A00)
private val AMBAR_SUAVE = Color(0xFF3C2400)
private val BARRA = Color(0xFF3A2C1A)
private val BARRA_LLENA = Color(0xFFF0BE5A)
private val TIEMPO = Color(0xFFD2C8B4)

@Composable
fun CaseteDeck(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    playing: Boolean = false,
    progreso: Float = 0f,
    titulo: String = "",
    artista: String = "",
    transcurrido: String = "",
    restante: String = "",
    onPlayPause: () -> Unit = {},
    onAnterior: () -> Unit = {},
    onSiguiente: () -> Unit = {},
    onLetra: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                // Las teclas de la madera, en coordenadas del aparato.
                val alto = y - Y0
                // La etiqueta LETRA pegada en el papel del casete.
                if (alto in 566f * ESCALA..644f * ESCALA && x / ESCALA in 550f..740f) {
                    onLetra()
                    return@detectTapGestures
                }
                if (alto in 1240f * ESCALA..1350f * ESCALA) {
                    val traza = x / ESCALA
                    when {
                        traza < 345f -> onAnterior()
                        traza < 500f -> onAnterior()
                        traza < 700f -> onPlayPause()
                        else -> onSiguiente()
                    }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val e = size.width / MARCO_ANCHO
            fun px(v: Float) = v * e
            // Del aparato (941 px) a la pantalla.
            fun ax(v: Float) = px(v * ESCALA)
            fun ay(v: Float) = px(Y0 + v * ESCALA)

            if (base != null) {
                drawImage(
                    image = base,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(base.width, base.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), (MARCO_ALTO * e).roundToInt()),
                    filterQuality = FilterQuality.High,
                )
            } else {
                drawRect(Color(0xFF1A1512))
            }

            // 1) La pantalla del LCD: el titulo arriba y la linea de estado abajo.
            // Las dos lineas van corridas hacia abajo: con el titulo pegado al
            // borde, el marco de la ventanilla se comia la parte de arriba de
            // las letras.
            textoDeck(medidor, "01 - " + titulo.uppercase(), ax(116f), ay(158f), px(32f * ESCALA), AMBAR, negrita = true, mono = true)
            val estado = if (playing) "REPRODUCIENDO" else "EN PAUSA"
            textoDeck(
                medidor,
                estado + "  |  " + artista + "  |  " + transcurrido + " / " + restante,
                ax(116f),
                ay(202f),
                px(22f * ESCALA),
                AMBAR_SUAVE,
                mono = true,
            )

            // 2) El nivel: nueve barras que respiran con la cancion.
            // Corridas a la derecha: con la linea de estado larga, las barras
            // caian encima del tiempo que queda.
            val bx = ax(742f)
            val by = ay(198f)
            for (i in 0 until 9) {
                val altoBarra = px((6f + (i % 5) * 2f) * ESCALA)
                val encendida = playing && (i <= 5)
                drawRect(
                    if (encendida) Color(0xFF8A5A10) else Color(0xFF4A2E00),
                    topLeft = Offset(bx + px(i * 13f * ESCALA), by + px(16f * ESCALA) - altoBarra),
                    size = Size(px(8f * ESCALA), altoBarra),
                )
            }

            // 3) El avance: la linea hundida y su mando.
            val x0 = ax(130f)
            val x1 = ax(700f)
            val sy = ay(410f)
            drawRoundRect(
                color = BARRA,
                topLeft = Offset(x0, sy - px(3f * ESCALA)),
                size = Size(x1 - x0, px(6f * ESCALA)),
                cornerRadius = CornerRadius(px(3f * ESCALA)),
            )
            val recorrido = (x1 - x0) * progreso.coerceIn(0f, 1f)
            drawRoundRect(
                color = BARRA_LLENA,
                topLeft = Offset(x0, sy - px(3f * ESCALA)),
                size = Size(recorrido, px(6f * ESCALA)),
                cornerRadius = CornerRadius(px(3f * ESCALA)),
            )
            drawCircle(Color(0xFFFFE196), radius = px(5f * ESCALA), center = Offset(x0 + recorrido, sy))

            // 3b) La etiqueta LETRA, pegada sobre el papel del casete. Es la
            // unica tecla que no esta en el aparato, y va aqui porque el papel
            // es del casete, no del mueble: asi no se inventa una pieza nueva.
            val etx0 = ax(556f)
            val ety0 = ay(566f)
            val etAncho = ax(180f) - ax(0f)
            val etAlto = ay(644f) - ay(566f)
            drawRoundRect(
                color = Color(0xFFF3ECDA),
                topLeft = Offset(etx0, ety0),
                size = Size(etAncho, etAlto),
                cornerRadius = CornerRadius(px(6f * ESCALA)),
            )
            drawRoundRect(
                color = Color(0xFF9C8B63),
                topLeft = Offset(etx0, ety0),
                size = Size(etAncho, etAlto),
                cornerRadius = CornerRadius(px(6f * ESCALA)),
                style = Stroke(width = px(2f * ESCALA)),
            )
            textoDeck(
                medidor, "LETRA",
                etx0 + etAncho / 2f - 44f * ESCALA * e,
                ety0 + etAlto * 0.5f + 13f * ESCALA * e,
                px(30f * ESCALA), Color(0xFF2E1A00), negrita = true, mono = true,
            )

            // 4) Los dos tiempos bajo la linea.
            textoDeck(medidor, transcurrido, ax(140f), ay(424f), px(20f * ESCALA), TIEMPO, mono = true)
            textoDeck(medidor, restante, ax(660f), ay(424f), px(20f * ESCALA), TIEMPO, mono = true)
        }
    }
}

private fun DrawScope.textoDeck(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    color: Color,
    negrita: Boolean = false,
    mono: Boolean = false,
) {
    if (txt.isEmpty()) return
    val estilo = TextStyle(
        color = color,
        fontSize = (tam / density).sp,
        fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
    )
    drawText(medidor.measure(txt, estilo), topLeft = Offset(x, y - tam * 0.78f))
}
