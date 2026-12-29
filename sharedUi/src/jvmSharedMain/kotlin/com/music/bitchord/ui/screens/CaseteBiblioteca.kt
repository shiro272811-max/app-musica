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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * El tema Casete: la Biblioteca, el mueble de cuatro cajones.
 *
 * La base (`assets/turntable/casete-biblioteca.webp`) es el mueble ya armado:
 * cuatro cajones con su madera, los lomos y los casetes adentro, las placas de
 * laton y la repisa de novedades. Encima se dibuja solo lo que cambia: la
 * cabecera, el buscador, las pestañas, lo que dice cada placa, las portadas de
 * la repisa, la fila de lo que suena y los rotulos de las teclas.
 *
 * Medidas en el marco de 1080 x 2340.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

/** El mueble de cuatro cajones, tal como quedo en la foto base. */
private const val MUEBLE_X = 60f
private const val MUEBLE_ANCHO = 960f
private const val MUEBLE_Y = 470f
private const val CAJON_ALTO = 202f
private const val CAJON_ABERTURA = 110f
private const val MUEBLE_INTERIOR_Y = 496f

/** La placa de laton de cada cajon, en el marco. */
private const val PLACA_X = 338f
private const val PLACA_ANCHO = 404f
private const val PLACA_ALTO = 82f

/** La repisa de novedades y su labio. */
private const val REPISA_Y = 1400f
private const val REPISA_LABIO_Y = 1554f
private const val PORTADA_ANCHO = 240f

private val TINTA = Color(0xFF1A1816)
private val GRIS = Color(0xFF5C5852)
private val REGLA = Color(0xFF96918A)
private val PAPEL_BUSCADOR = Color(0xFFEFE9DC)
private val BORDE_BUSCADOR = Color(0xFFC9C1AF)
private val GRIS_CLARO = Color(0xFF8A8478)

/** Un lomo: el disco que vive en el mueble. */
data class CaseteLomo(
    val artista: String,
    val album: String,
    val codigo: String = "",
    val arte: ImageBitmap? = null,
    /** El color del lomo, a los dos costados de la etiqueta. */
    val lomo: Color = Color(0xFFE2C478),
    /** El papel de la etiqueta: de su claridad depende la tinta. */
    val papel: Color = Color(0xFFEEE8D8),
)

@Composable
fun CaseteBiblioteca(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    lomos: List<CaseteLomo> = emptyList(),
    recientes: List<CaseteLomo> = emptyList(),
    ahoraTitulo: String = "",
    ahoraSub: String = "",
    ahoraTiempo: String = "",
    transcurrido: String = "",
    total: String = "",
    onLomo: (Int) -> Unit = {},
    onPlayPause: () -> Unit = {},
    onRebobinar: () -> Unit = {},
    onAvanzar: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()
    val enRepisa = if (recientes.isNotEmpty()) recientes else lomos

    Box(
        modifier.pointerInput(enRepisa.size) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                // las portadas de la repisa
                if (y >= REPISA_Y && y <= REPISA_LABIO_Y && x >= 90f && x <= 1020f) {
                    val i = ((x - 106f) / 310f).toInt()
                    if (i in enRepisa.indices) {
                        onLomo(i)
                        return@detectTapGestures
                    }
                }
                // los cuatro cajones
                if (x in MUEBLE_X..(MUEBLE_X + MUEBLE_ANCHO) && y >= MUEBLE_Y && y <= MUEBLE_Y + CAJON_ALTO * 4f) {
                    val i = ((y - MUEBLE_INTERIOR_Y) / CAJON_ALTO).toInt()
                    onLomo(i.coerceIn(0, 3))
                    return@detectTapGestures
                }
                if (y in 1805f..2012f) {
                    when {
                        x < 380f -> onRebobinar()
                        x < 620f -> onPlayPause()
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
                drawRect(Color(0xFFEEEADF))
            }

            // 1) Cabecera y su regla.
            textoLomo(
                medidor, "CASSETTE PLAYER // BIBLIOTECA",
                px(60f), px(160f), px(33f), TINTA, negrita = true, espaciado = px(1.4f),
            )
            engranaje(px(986f), px(150f), px(17f), px(2.6f))
            drawLine(REGLA, Offset(px(60f), px(196f)), Offset(px(1020f), px(196f)), strokeWidth = px(2f))

            // 2) El buscador.
            drawRoundRect(
                PAPEL_BUSCADOR,
                topLeft = Offset(px(60f), px(214f)),
                size = Size(px(960f), px(76f)),
                cornerRadius = CornerRadius(px(38f)),
            )
            drawRoundRect(
                BORDE_BUSCADOR,
                topLeft = Offset(px(60f), px(214f)),
                size = Size(px(960f), px(76f)),
                cornerRadius = CornerRadius(px(38f)),
                style = Stroke(width = px(2f)),
            )
            drawCircle(GRIS, px(15f), Offset(px(114f), px(248f)), style = Stroke(width = px(3f)))
            drawLine(GRIS, Offset(px(125f), px(259f)), Offset(px(136f), px(270f)), strokeWidth = px(3f))
            drawRoundRect(
                Color(0xFFE6DDC8),
                topLeft = Offset(px(884f), px(226f)),
                size = Size(px(114f), px(52f)),
                cornerRadius = CornerRadius(px(7f)),
            )
            textoLomo(medidor, "Buscar en tu colección…", px(162f), px(262f), px(30f), GRIS_CLARO)
            drawLine(REGLA, Offset(px(60f), px(308f)), Offset(px(1020f), px(308f)), strokeWidth = px(2f))

            // 3) Las pestañas, entre corchetes.
            var xt = px(60f)
            for ((i, rotulo) in listOf("Mi Colección", "Mixtapes", "Álbumes", "Descargas").withIndex()) {
                val activa = i == 0
                val txt = "[ $rotulo ]"
                val tam = px(27f)
                val ancho = medidor.measure(txt, estiloLomo(tam, TINTA, px(0.6f), activa)).size.width
                textoLomo(
                    medidor, txt, xt, px(378f), tam,
                    if (activa) TINTA else GRIS, negrita = activa, espaciado = px(0.6f),
                )
                xt += ancho + px(22f)
            }

            // 4) El rotulo del mueble.
            textoLomo(
                medidor, "TUS CAJONES DE CINTAS",
                px(60f), px(452f), px(26f), TINTA, negrita = true, espaciado = px(2.2f),
            )

            // 5) Lo que dice cada placa de laton.
            val placas = listOf(
                "01 · FAVORITOS" to "REC",
                "02 · MIXTAPAS" to "PERSONALIZADAS",
                "03 · ÁLBUMES" to "COMPLETOS",
                "04 · GRABACIONES" to "PROPIAS (MIC)",
            )
            for ((i, par) in placas.withIndex()) {
                val py = MUEBLE_INTERIOR_Y + CAJON_ALTO * i + CAJON_ABERTURA + 7f
                val cx = PLACA_X + PLACA_ANCHO / 2f
                textoLomo(
                    medidor, par.first, px(cx), px(py + 36f), px(26f), TINTA,
                    centrado = true, negrita = true, espaciado = px(0.8f),
                )
                textoLomo(
                    medidor, par.second, px(cx), px(py + 63f), px(21f), Color(0xFF4A443A),
                    centrado = true, espaciado = px(0.6f),
                )
            }

            // 6) La repisa de novedades: tres portadas paradas, cortadas por el labio.
            textoLomo(
                medidor, "ÚLTIMAS ADQUISICIONES / RECIENTES",
                px(60f), px(1372f), px(26f), TINTA, negrita = true, espaciado = px(2.2f),
            )
            clipRect(0f, 0f, size.width, px(REPISA_LABIO_Y)) {
                for (i in 0 until 3) {
                    val lomo = enRepisa.getOrNull(i)
                    val x0 = px(106f + i * 310f)
                    val y0 = px(REPISA_Y + 4f)
                    val lado = px(PORTADA_ANCHO)
                    drawRect(
                        Color(0x33000000),
                        topLeft = Offset(x0 + px(6f), y0 + px(8f)),
                        size = Size(lado, lado),
                    )
                    val arte = lomo?.arte
                    if (arte != null) {
                        drawImage(
                            image = arte,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(arte.width, arte.height),
                            dstOffset = IntOffset(x0.roundToInt(), y0.roundToInt()),
                            dstSize = IntSize(lado.roundToInt(), lado.roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                    } else {
                        drawRect(RELLENO_PORTADA, topLeft = Offset(x0, y0), size = Size(lado, lado))
                    }
                    drawRect(
                        Color(0x22000000),
                        topLeft = Offset(x0, y0),
                        size = Size(lado, lado),
                        style = Stroke(width = px(2f)),
                    )
                }
            }

            // 7) Lo que suena.
            drawLine(REGLA, Offset(px(60f), px(1626f)), Offset(px(1020f), px(1626f)), strokeWidth = px(2f))
            if (ahoraTitulo.isNotBlank()) {
                val lado = px(88f)
                val arte = enRepisa.firstOrNull()?.arte
                if (arte != null) {
                    drawImage(
                        image = arte,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(arte.width, arte.height),
                        dstOffset = IntOffset(px(60f).roundToInt(), px(1642f).roundToInt()),
                        dstSize = IntSize(lado.roundToInt(), lado.roundToInt()),
                        filterQuality = FilterQuality.High,
                    )
                } else {
                    drawRect(RELLENO_PORTADA, topLeft = Offset(px(60f), px(1642f)), size = Size(lado, lado))
                }
                textoLomo(medidor, "NOW PLAYING:", px(172f), px(1676f), px(23f), GRIS, espaciado = px(1.2f))
                textoLomo(medidor, ahoraTitulo, px(172f), px(1716f), px(31f), TINTA, negrita = true)
                cintaIcono(px(916f), px(1652f), px(104f), px(64f))
            }

            // 8) Los rotulos de las teclas.
            for ((txt, xx) in listOf(
                "RECORD" to 246.6f,
                "REWIND" to 509.1f,
                "PLAY / PAUSE" to 689.2f,
                "FAST FORWARD" to 868.7f,
            )) {
                textoLomo(medidor, txt, px(xx), px(2070f), px(21f), TINTA, centrado = true)
            }
            drawLine(REGLA, Offset(px(92f), px(2105f)), Offset(px(1006f), px(2105f)), strokeWidth = px(2f))
        }
    }
}

/** El engranaje de la cabecera. */
private fun DrawScope.engranaje(cx: Float, cy: Float, r: Float, grosor: Float) {
    val col = TINTA
    drawCircle(col, r * 0.52f, Offset(cx, cy), style = Stroke(width = grosor))
    for (i in 0 until 8) {
        val a = (i * 45f) * (Math.PI.toFloat() / 180f)
        val x0 = cx + cos(a) * r * 0.62f
        val y0 = cy + sin(a) * r * 0.62f
        val x1 = cx + cos(a) * r
        val y1 = cy + sin(a) * r
        drawLine(col, Offset(x0, y0), Offset(x1, y1), strokeWidth = grosor * 1.6f)
    }
}

/** El casete chiquito de la fila de lo que suena. */
private fun DrawScope.cintaIcono(x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(Color(0xFF2A2622), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h * 0.12f))
    drawRoundRect(
        Color(0xFFE9E2D0),
        topLeft = Offset(x + w * 0.06f, y + h * 0.14f),
        size = Size(w * 0.88f, h * 0.46f),
        cornerRadius = CornerRadius(h * 0.08f),
    )
    drawCircle(Color(0xFF3A342E), h * 0.13f, Offset(x + w * 0.34f, y + h * 0.37f))
    drawCircle(Color(0xFF3A342E), h * 0.13f, Offset(x + w * 0.66f, y + h * 0.37f))
    drawRoundRect(
        Color(0xFFE9E2D0),
        topLeft = Offset(x + w * 0.14f, y + h * 0.66f),
        size = Size(w * 0.72f, h * 0.2f),
        cornerRadius = CornerRadius(h * 0.06f),
    )
}

/**
 * Un texto en el marco de 1080. [y] es la linea base, como en la lamina; el
 * alto de la caja se estima desde el tamano para caer donde cae alli.
 */
private fun DrawScope.textoLomo(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    color: Color,
    centrado: Boolean = false,
    derecha: Boolean = false,
    espaciado: Float = 0f,
    negrita: Boolean = false,
    italica: Boolean = false,
    mono: Boolean = false,
) {
    if (txt.isEmpty()) return
    val trazado = medidor.measure(txt, estiloLomo(tam, color, espaciado, negrita, italica, mono))
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/** El estilo de un texto del tema Casete, para medirlo y dibujarlo igual. */
private fun Density.estiloLomo(
    tam: Float,
    color: Color,
    espaciado: Float = 0f,
    negrita: Boolean = false,
    italica: Boolean = false,
    mono: Boolean = false,
): TextStyle = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
    fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
    fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
    fontStyle = if (italica) FontStyle.Italic else FontStyle.Normal,
    letterSpacing = (espaciado / density).sp,
)
