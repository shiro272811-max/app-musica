package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * El tema Casete: la pantalla de letras.
 *
 * La foto es el estuche abierto con la hoja en blanco y la fila de teclas
 * (`casete-letras.webp`). La letra se dibuja encima de la hoja, recta y con la
 * inclinacion de la hoja medida en su referencia (10.2 grados, sube hacia la
 * derecha), dentro del bloque que el diseno dejo marcado.
 *
 * Marco fijo de 1080 x 2340 escalado al ancho real, como las demas pantallas.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

/** El bloque de texto sobre la hoja, medido en la lamina aprobada. */
private const val HOJA_CX = 550f
private const val HOJA_CY = 1080f
private const val HOJA_ANCHO = 620f
private const val HOJA_ALTO = 300f
private const val HOJA_GRADOS = 10.2f

private val TINTA = Color(0xFF1A1816)
private val GRIS = Color(0xFF5C5852)
private val REGLA = Color(0xFF96918A)

@Composable
fun CaseteLetras(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    titulo: String = "",
    subtitulo: String = "",
    lineas: List<String> = emptyList(),
    actual: Int = 0,
    transcurrido: String = "",
    restante: String = "",
    onCerrar: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onRebobinar: () -> Unit = {},
    onAvanzar: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                when {
                    y > 2140f -> if (x > 540f) onCerrar() else onCerrar()
                    y in 1833f..2056f -> when {
                        x < 400f -> onRebobinar()
                        x < 640f -> onPlayPause()
                        else -> onAvanzar()
                    }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val e = size.width / MARCO_ANCHO
            fun px(v: Float) = v * e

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
                drawRect(Color(0xFFF3EDDD))
            }

            // 1) La letra, montada sobre la hoja.
            val cx = px(HOJA_CX)
            val cy = px(HOJA_CY)
            val ancho = px(HOJA_ANCHO)
            val alto = px(HOJA_ALTO)
            rotate(degrees = HOJA_GRADOS, pivot = Offset(cx, cy)) {
                clipRect(cx - ancho / 2f, cy - alto / 2f, cx + ancho / 2f, cy + alto / 2f) {
                    val tam = px(34f)
                    val altoLinea = px(56f)
                    val visibles = (alto / altoLinea).toInt().coerceAtLeast(1)
                    // La linea que suena queda arriba del bloque; las que vienen
                    // detras se leen debajo, como en la lamina.
                    val desde = actual.coerceIn(0, (lineas.size - 1).coerceAtLeast(0))
                    val mostradas = lineas.drop(desde).take(visibles)
                    for ((i, linea) in mostradas.withIndex()) {
                        val color = if (i == 0) TINTA else TINTA.copy(alpha = 0.55f)
                        var tamLinea = if (i == 0) tam else tam * 0.92f
                        // La linea se encoge hasta caber en el papel: una letra
                        // cortada por la mitad no es una letra.
                        val cabe = ancho - px(40f)
                        while (tamLinea > px(18f) &&
                            medidor.measure(linea, estiloHoja(tamLinea, color, i == 0)).size.width > cabe
                        ) {
                            tamLinea -= px(0.6f)
                        }
                        textoHoja(
                            medidor,
                            linea,
                            cx,
                            cy - alto / 2f + px(56f) + altoLinea * i,
                            tamLinea,
                            color,
                            centrado = true,
                            negrita = i == 0,
                        )
                    }
                }
            }

            // 2) Cabecera.
            val chevron = androidx.compose.ui.graphics.Path().apply {
                moveTo(px(124f), px(190f))
                lineTo(px(110f), px(204f))
                lineTo(px(124f), px(218f))
            }
            drawPath(chevron, TINTA, style = androidx.compose.ui.graphics.drawscope.Stroke(width = px(3f)))
            textoHoja(medidor, "CASSETTE PLAYER // LYRICS", px(172f), px(210f), 37f * e, TINTA, negrita = true)
            drawLine(REGLA, Offset(px(102f), px(262f)), Offset(px(978f), px(262f)), strokeWidth = px(2f))

            // 3) Lo que suena.
            textoHoja(medidor, "NOW PLAYING", px(102f), px(304f), 22f * e, GRIS, espaciado = 2.2f * e)
            textoHoja(medidor, transcurrido + " / " + restante, px(978f), px(304f), 27f * e, GRIS, derecha = true, mono = true)
            textoHoja(medidor, titulo, px(102f), px(352f), 50f * e, TINTA, negrita = true)
            textoHoja(medidor, subtitulo, px(102f), px(412f), 39f * e, GRIS)

            // 4) Tiempos y reglas.
            textoHoja(medidor, transcurrido, px(102f), px(1698f), 27f * e, GRIS, mono = true)
            textoHoja(medidor, restante, px(978f), px(1698f), 27f * e, GRIS, derecha = true, mono = true)
            drawLine(REGLA, Offset(px(102f), px(1790f)), Offset(px(978f), px(1790f)), strokeWidth = px(2f))

            // 5) Los rotulos de las teclas y el pie.
            for ((txt, xx) in listOf(
                "RECORD" to 233.4f,
                "REWIND" to 516f,
                "PLAY / PAUSE" to 709.9f,
                "FAST FORWARD" to 903.1f,
            )) {
                textoHoja(medidor, txt, px(xx), px(2085f), 22f * e, TINTA, centrado = true)
            }
            drawLine(REGLA, Offset(px(102f), px(2165f)), Offset(px(978f), px(2165f)), strokeWidth = px(2f))
            textoHoja(medidor, "LYRICS / BACK TO TAPE", px(102f), px(2210f), 28f * e, TINTA)
            textoHoja(medidor, "CLOSE / VOLVER", px(978f), px(2210f), 28f * e, TINTA, derecha = true)
        }
    }
}

/** Un texto centrado en el bloque de la hoja. */
private fun DrawScope.textoHoja(
    medidor: TextMeasurer,
    txt: String,
    cx: Float,
    y: Float,
    tam: Float,
    color: Color,
    derecha: Boolean = false,
    centrado: Boolean = false,
    negrita: Boolean = false,
    mono: Boolean = false,
    espaciado: Float = 0f,
) {
    if (txt.isEmpty()) return
    val estilo = TextStyle(
        color = color,
        fontSize = (tam / density).sp,
        fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
        letterSpacing = (espaciado / density).sp,
    )
    val trazado = medidor.measure(txt, estilo)
    val ancho = trazado.size.width.toFloat()
    // Sobre la hoja todo va centrado; fuera de ella, [derecha] alinea al margen.
    val izq = when {
        centrado -> cx - ancho / 2f
        derecha -> cx - ancho
        else -> cx
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/** El estilo de una linea de la hoja, para medirla y dibujarla igual. */
private fun Density.estiloHoja(tam: Float, color: Color, negrita: Boolean): TextStyle = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
    fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
    fontFamily = FontFamily.SansSerif,
)
