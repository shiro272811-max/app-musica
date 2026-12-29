package com.music.bitchord.ui.screens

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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * El tema Cuadrante: la ruleta de artistas.
 *
 * La foto viene limpia del APK (`cuadrante-ruleta.webp`): la rueda, la ficha del
 * disco, la tira de voz y el mini reproductor. Encima se dibuja lo que cambia:
 * los nombres en la rueda, el disco de la ficha, lo reciente, lo que dice la voz
 * y el mini reproductor.
 *
 * Las posiciones salen de la lamina aprobada
 * (`diseno/cuadrante_ruleta/cua_rl.py`, medida sobre 523 x 1149 y escalada).
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

/** La rueda: centro y radio de los nombres, medidos en la lamina. */
private const val RUEDA_CX = -120f
private const val RUEDA_CY = 1196f
private const val RUEDA_RADIO = 425f

private val TEXTO = Color(0xFFEEE8E2)
private val TEXTO_SUAVE = Color(0xFFBAB4AE)
private val ACENTO = Color(0xFFEC6054)
private val ROJO = Color(0xFFC6968E)

/** Un nombre de la rueda y el angulo en que va puesto. */
data class NombreRuleta(val angulo: Float, val nombre: String)

/** Una fila de lo reciente. */
data class RuletaReciente(val artista: String, val cancion: String)

@Composable
fun CuadranteRuleta(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    titulo: String = "RULETA DE ARTISTAS",
    contador: String = "",
    nombres: List<NombreRuleta> = emptyList(),
    fichaTitulo: String = "",
    fichaArtista: String = "",
    fichaChip: String = "",
    recientes: List<RuletaReciente> = emptyList(),
    miniTitulo: String = "",
    miniArtista: String = "",
    miniTranscurrido: String = "",
    miniTotal: String = "",
    miniProgreso: Float = 0f,
    hablando: Boolean = false,
    vozLinea1: String = "",
    vozLinea2: String = "",
    onVoz: () -> Unit = {},
    /** El nombre de la rueda que se toco, por su indice en [nombres]. */
    onNombre: (Int) -> Unit = {},
    onMiniPlayPause: () -> Unit = {},
    onCerrar: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                when {
                    y in 1776f..1951f && x > 800f -> onVoz()
                    y in 2100f..2260f && x > 760f -> onMiniPlayPause()
                    y in 150f..320f && x < 160f -> onCerrar()
                    // La rueda: el toque cae sobre el aro y se busca el nombre
                    // mas cercano a ese angulo. Tocar el nombre que se ve es
                    // lo que uno espera de una rueda.
                    else -> {
                        val dx = x - RUEDA_CX
                        val dy = y - RUEDA_CY
                        val radio = hypot(dx, dy)
                        if (radio in 140f..(RUEDA_RADIO + 80f)) {
                            val angulo = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                            var elegido = -1
                            var menor = 14f
                            for ((i, n) in nombres.withIndex()) {
                                // Distancia angular, con la vuelta de 360 ya resuelta.
                                val d = abs(((angulo - n.angulo + 540f) % 360f) - 180f)
                                if (d < menor) {
                                    menor = d
                                    elegido = i
                                }
                            }
                            if (elegido >= 0) onNombre(elegido)
                        }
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
                drawRect(Color(0xFF121013))
            }

            // 1) Cabecera.
            textoR(medidor, titulo, px(541f), px(232f), 22f * e, Color(0xFFE2DCD6), centrado = true, mono = true, espaciado = 1.1f * e)
            textoR(medidor, contador, px(541f), px(265f), 20f * e, Color(0xFFA8A29E), centrado = true)

            // 2) Los nombres de la rueda, cada uno girado como en la lamina.
            for (n in nombres) {
                val rad = n.angulo * (Math.PI / 180.0)
                val cx = px(RUEDA_CX + (cos(rad) * RUEDA_RADIO).toFloat())
                val cy = px(RUEDA_CY + (sin(rad) * RUEDA_RADIO).toFloat())
                rotate(degrees = n.angulo, pivot = Offset(cx, cy)) {
                    textoR(medidor, n.nombre, cx, cy + px(7f), 30f * e, Color(0xFFCEC8C2), centrado = true, negrita = true)
                }
            }

            // 3) La ficha del disco.
            textoR(medidor, fichaTitulo, px(595f), px(1032f), 30f * e, Color(0xFFF0EBE6), negrita = true)
            textoR(medidor, fichaArtista, px(595f), px(1079f), 26f * e, Color(0xFFBAB4AF))
            if (fichaChip.isNotBlank()) {
                drawRoundRect(
                    color = Color(0xFF3E3A36),
                    topLeft = Offset(px(632f), px(1112f)),
                    size = Size(px(334f), px(47f)),
                    cornerRadius = CornerRadius(px(19f)),
                )
                textoR(medidor, fichaChip, px(799f), px(1143f), 15f * e, Color(0xFFE0DAD4), centrado = true, mono = true)
            }
            textoR(medidor, "AHORA REPRODUCIENDO · RULETA", px(595f), px(1197f), 15f * e, ROJO, mono = true, espaciado = 0.6f * e)

            // 4) Lo reciente: tres filas con su punto y su pastilla.
            textoR(medidor, "RECIENTES", px(595f), px(1452f), 18f * e, Color(0xFFE0DAD4), mono = true, espaciado = 1f * e)
            for ((k, fila) in recientes.take(3).withIndex()) {
                val yb = px(1509f + k * 43f)
                val anchoArtista = medidor.measure(fila.artista, estiloR(16f * e, Color(0xFFEEE8E2), mono = true, negrita = true)).size.width
                val anchoCancion = medidor.measure("— " + fila.cancion, estiloR(22f * e, Color(0xFFC4BEB8))).size.width
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.05f),
                    topLeft = Offset(px(599f), yb - px(24f)),
                    size = Size(px(16f) + anchoArtista + px(12f) + anchoCancion + px(18f), px(37f)),
                    cornerRadius = CornerRadius(px(16f)),
                )
                drawCircle(Color(0xFFC4BEB8), radius = px(3.2f), center = Offset(px(611f), yb - px(7f)))
                textoR(medidor, fila.artista, px(628f), yb, 16f * e, Color(0xFFEEE8E2), mono = true, negrita = true)
                textoR(medidor, "— " + fila.cancion, px(628f) + anchoArtista + px(12f), yb, 22f * e, Color(0xFFC4BEB8))
            }

            // 5) El mini reproductor.
            textoR(medidor, miniTitulo, px(207f), px(2151f), 28f * e, Color(0xFFF0EBE6), negrita = true)
            textoR(medidor, miniArtista, px(207f), px(2179f), 22f * e, Color(0xFFB0AAA5))
            drawRoundRect(
                color = Color(0xFF605C58),
                topLeft = Offset(px(198f), px(2208f)),
                size = Size(px(306f), px(8f)),
                cornerRadius = CornerRadius(px(4f)),
            )
            drawRoundRect(
                color = Color(0xFFE2DCD6),
                topLeft = Offset(px(198f), px(2208f)),
                size = Size(px(306f) * miniProgreso.coerceIn(0f, 1f), px(8f)),
                cornerRadius = CornerRadius(px(4f)),
            )
            textoR(medidor, miniTranscurrido + " / " + miniTotal, px(620f), px(2232f), 17f * e, Color(0xFFBEB8B2), derecha = true, mono = true)

            // 6) La tira de voz: el microfono, lo que dice y el boton.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(px(83f), px(1776f)),
                size = Size(px(915f), px(175f)),
                cornerRadius = CornerRadius(px(29f)),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(px(83f), px(1776f)),
                size = Size(px(915f), px(175f)),
                cornerRadius = CornerRadius(px(29f)),
                style = Stroke(width = px(2f)),
            )
            microfono(px(124f), px(1843f), px(1f))
            textoR(
                medidor,
                if (hablando) "VOZ IA · HABLANDO" else "VOZ IA · CALLADA",
                px(190f),
                px(1845f),
                18f * e,
                if (hablando) Color(0xFFE4DED8) else Color(0xFF96908C),
                mono = true,
                espaciado = 0.6f * e,
            )
            if (hablando) {
                for ((i, h) in listOf(6f, 11f, 8f, 13f, 9f).withIndex()) {
                    drawRoundRect(
                        color = ACENTO,
                        topLeft = Offset(px(425f + i * 11.6f), px(1845f - h * 2f)),
                        size = Size(px(5.8f), px(h * 4f)),
                        cornerRadius = CornerRadius(px(2.5f)),
                    )
                }
            }
            val botonX0 = if (hablando) px(822f) else px(842f)
            val botonX1 = if (hablando) px(975f) else px(975f)
            drawRoundRect(
                color = Color(0xFF96908C),
                topLeft = Offset(botonX0, px(1819f)),
                size = Size(botonX1 - botonX0, px(44f)),
                cornerRadius = CornerRadius(px(16f)),
                style = Stroke(width = px(1.7f)),
            )
            textoR(
                medidor,
                if (hablando) "SILENCIAR" else "ACTIVAR",
                (botonX0 + botonX1) / 2f,
                px(1852f),
                14f * e,
                Color(0xFFCEC8C3),
                centrado = true,
                mono = true,
                espaciado = 0.3f * e,
            )
            textoR(medidor, vozLinea1, px(190f), px(1894f), 24f * e, Color(0xFFD6D0CA))
            textoR(medidor, vozLinea2, px(190f), px(1927f), 24f * e, Color(0xFFD6D0CA))
        }
    }
}

/** El microfono de la tira de voz: el cuerpo y sus tres ondas. */
private fun DrawScope.microfono(x: Float, y: Float, escala: Float) {
    val s = 14f * escala
    val cuerpo = androidx.compose.ui.graphics.Path().apply {
        moveTo(x - s, y - s * 0.6f)
        lineTo(x - s * 0.4f, y - s * 0.6f)
        lineTo(x + s * 0.15f, y - s * 1.5f)
        lineTo(x + s * 0.15f, y + s * 1.5f)
        lineTo(x - s * 0.4f, y + s * 0.6f)
        lineTo(x - s, y + s * 0.6f)
        close()
    }
    drawPath(cuerpo, Color(0xFFC6C0BA))
    for (r in listOf(9f, 16f, 23f)) {
        drawArc(
            color = Color(0xFFC6C0BA),
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(x - r * escala, y - r * escala),
            size = Size(2 * r * escala, 2 * r * escala),
            style = Stroke(width = 2f * escala),
        )
    }
}

private fun Density.estiloR(
    tam: Float,
    color: Color,
    negrita: Boolean = false,
    mono: Boolean = false,
    espaciado: Float = 0f,
): TextStyle = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
    fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
    fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
    letterSpacing = (espaciado / density).sp,
)

private fun DrawScope.textoR(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    color: Color,
    centrado: Boolean = false,
    derecha: Boolean = false,
    negrita: Boolean = false,
    mono: Boolean = false,
    espaciado: Float = 0f,
) {
    if (txt.isEmpty()) return
    val trazado = medidor.measure(txt, estiloR(tam, color, negrita, mono, espaciado))
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}
