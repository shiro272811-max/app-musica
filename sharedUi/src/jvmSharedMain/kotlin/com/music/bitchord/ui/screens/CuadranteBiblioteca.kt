package com.music.bitchord.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

/**
 * El tema Cuadrante: la Biblioteca.
 *
 * Calcada de la lamina aprobada (`diseno/cuadrante_biblioteca/bib3.py`): el
 * titulo con el total de canciones, el buscador, las cinco pastillas, el
 * estante de albumes con su pastilla de formato, la fila de listas y las
 * canciones recientes con su duracion; abajo, el mismo cuadrante de aguja que
 * el Inicio, con los controles dentro del arco.
 *
 * Marco fijo de 1080 x 2340 escalado al ancho real, como las demas pantallas.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

private val TEXTO = Color(0xFFFAF8F5)
private val TEXTO_SUAVE = Color(0xFFBEB6AE)
private val SECCION = Color(0xFFEEEBE7)
private val ACENTO = Color(0xFFD6262C)

/** Un album o una lista: lo que se ve en el estante. */
data class CuadranteAlbum(
    val titulo: String,
    val artista: String,
    val chip: String = "",
    val arte: ImageBitmap? = null,
)

/** Una cancion de la lista de recientes, con su formato y su duracion. */
data class CuadranteCancion(
    val titulo: String,
    val artista: String,
    val chip: String = "",
    val duracion: String = "",
    val arte: ImageBitmap? = null,
)

@Composable
fun CuadranteBiblioteca(
    modifier: Modifier = Modifier,
    placa: ImageBitmap? = null,
    titulo: String = "BIBLIOTECA",
    subtitulo: String = "",
    filtro: String = "TODO",
    albumes: List<CuadranteAlbum> = emptyList(),
    listas: List<CuadranteAlbum> = emptyList(),
    canciones: List<CuadranteCancion> = emptyList(),
    transcurrido: String = "",
    restante: String = "",
    progreso: Float = 0f,
    onBuscar: () -> Unit = {},
    onFiltro: (String) -> Unit = {},
    onAlbum: (CuadranteAlbum) -> Unit = {},
    onLista: (CuadranteAlbum) -> Unit = {},
    onCancion: (CuadranteCancion) -> Unit = {},
    onPlayPause: () -> Unit = {},
    onAnterior: () -> Unit = {},
    onSiguiente: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()
    val filtros = listOf("TODO", "ÁLBUMES", "ARTISTAS", "LISTAS", "DESCARGAS")
    val rangos = listOf(
        0.0330f to 0.1615f, 0.1761f to 0.3560f, 0.3780f to 0.5431f,
        0.5615f to 0.7156f, 0.7339f to 0.9321f,
    )

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                when {
                    y in 320f..404f -> onBuscar()
                    y in 442f..500f -> {
                        for ((i, r) in rangos.withIndex()) {
                            if (x >= r.first * MARCO_ANCHO && x <= r.second * MARCO_ANCHO) {
                                onFiltro(filtros[i])
                                return@detectTapGestures
                            }
                        }
                    }
                    y in 643f..1068f -> {
                        val i = ((x - 0.0330f * MARCO_ANCHO) / (0.3156f * MARCO_ANCHO)).toInt()
                        albumes.getOrNull(i)?.let(onAlbum)
                    }
                    y in 1198f..1358f -> {
                        val i = ((x - 0.0330f * MARCO_ANCHO) / (0.3431f * MARCO_ANCHO)).toInt()
                        listas.getOrNull(i)?.let(onLista)
                    }
                    y in 1417f..1706f -> {
                        val i = if (y < 1521f) 0 else if (y < 1625f) 1 else 2
                        canciones.getOrNull(i)?.let(onCancion)
                    }
                    y in 2180f..2260f -> when {
                        x < 540f -> onAnterior()
                        else -> onSiguiente()
                    }
                    y in 1757f..1875f -> onPlayPause()
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val e = size.width / MARCO_ANCHO
            fun px(v: Float) = v * e

            // 1) El fondo: la placa de metal con su velo.
            if (placa != null) {
                drawImage(
                    image = placa,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(placa.width, placa.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), (MARCO_ALTO * e).roundToInt()),
                    filterQuality = FilterQuality.High,
                )
            } else {
                drawRect(Color(0xFF151413))
            }
            drawRect(Color.Black.copy(alpha = 0.30f))

            // 2) El cuadrante, debajo de todo lo demas.
            cuadrante({ v -> px(v) }, progreso)

            // 3) Cabecera.
            circulo(px(92f), px(235f), px(44f))
            val ch = Path().apply {
                moveTo(px(80f), px(229f)); lineTo(px(92f), px(241f)); lineTo(px(104f), px(229f))
            }
            drawPath(ch, TEXTO, style = Stroke(width = px(4f)))
            texto(medidor, titulo, px(540f), px(228f), 30f * e, SECCION, centrado = true, negrita = true, espaciado = 3.4f * e)
            texto(medidor, subtitulo, px(540f), px(270f), 24f * e, Color(0xFFB0A8A0), centrado = true, espaciado = 1.6f * e)
            circulo(px(889f), px(235f), px(44f))
            drawCircle(TEXTO, radius = px(13f), center = Offset(px(889f), px(235f)), style = Stroke(width = px(4f)))
            drawLine(TEXTO, Offset(px(898f), px(244f)), Offset(px(910f), px(256f)), strokeWidth = px(5f))
            circulo(px(1000f), px(235f), px(44f))
            for (i in 0..2) {
                drawLine(TEXTO, Offset(px(982f), px(224f + i * 11f)), Offset(px(1018f), px(224f + i * 11f)), strokeWidth = px(4f))
            }

            // 4) El buscador.
            drawRoundRect(
                color = Color(0xFF3A332E),
                topLeft = Offset(px(40f), px(320f)),
                size = Size(px(1000f), px(84f)),
                cornerRadius = CornerRadius(px(42f)),
            )
            drawRoundRect(
                color = Color(0xFF665E56),
                topLeft = Offset(px(40f), px(320f)),
                size = Size(px(1000f), px(84f)),
                cornerRadius = CornerRadius(px(42f)),
                style = Stroke(width = px(2f)),
            )
            drawCircle(Color(0xFFC4BEB6), radius = px(14f), center = Offset(px(77f), px(362f)), style = Stroke(width = px(4f)))
            drawLine(Color(0xFFC4BEB6), Offset(px(86f), px(371f)), Offset(px(99f), px(384f)), strokeWidth = px(5f))
            texto(medidor, "Buscar en tu biblioteca...", px(126f), px(383f), 33f * e, Color(0xFF989088))

            // 5) Las pastillas.
            for ((i, txt) in filtros.withIndex()) {
                val r = rangos[i]
                val x0 = px(r.first * MARCO_ANCHO)
                val x1 = px(r.second * MARCO_ANCHO)
                val activo = txt == filtro
                drawRoundRect(
                    color = if (activo) Color(0xFF605C5A) else Color(0xFF38383A),
                    topLeft = Offset(x0, px(442f)),
                    size = Size(x1 - x0, px(58f)),
                    cornerRadius = CornerRadius(px(29f)),
                )
                drawRoundRect(
                    color = if (activo) Color(0xFFB2AEA9) else Color(0xFF68686A),
                    topLeft = Offset(x0, px(442f)),
                    size = Size(x1 - x0, px(58f)),
                    cornerRadius = CornerRadius(px(29f)),
                    style = Stroke(width = px(2f)),
                )
                texto(
                    medidor,
                    txt,
                    (x0 + x1) / 2f,
                    px(482f),
                    24f * e,
                    if (activo) Color(0xFFF7F4F0) else Color(0xFFB0ACA8),
                    centrado = true,
                    espaciado = 1.4f * e,
                )
            }

            // 6) TUS ALBUMES: tarjeta, portada, titulo, artista y formato.
            texto(medidor, "TUS ÁLBUMES", px(40f), px(572f), 26f * e, SECCION, negrita = true, espaciado = 1.2f * e)
            for ((i, alb) in albumes.take(4).withIndex()) {
                val x0 = px((0.0330f + i * 0.3156f) * MARCO_ANCHO)
                val x1 = px((0.3156f + i * 0.3156f) * MARCO_ANCHO)
                drawRoundRect(
                    color = Color(0xFF3A383A),
                    topLeft = Offset(x0, px(643f)),
                    size = Size(x1 - x0, px(1068f) - px(643f)),
                    cornerRadius = CornerRadius(px(17f)),
                )
                drawRoundRect(
                    color = Color(0xFF7A726A),
                    topLeft = Offset(x0, px(643f)),
                    size = Size(x1 - x0, px(1068f) - px(643f)),
                    cornerRadius = CornerRadius(px(17f)),
                    style = Stroke(width = px(2f)),
                )
                val arte = alb.arte
                val ax = x0 + px(12f)
                val aw = (x1 - x0) - px(24f)
                if (arte != null) {
                    recortado(ax, px(654f), aw, px(938f) - px(654f), px(20f)) {
                        drawImage(
                            image = arte,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(arte.width, arte.height),
                            dstOffset = IntOffset(ax.roundToInt(), px(654f).roundToInt()),
                            dstSize = IntSize(aw.roundToInt(), (px(938f) - px(654f)).roundToInt()),
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
                textoQueCabe(medidor, alb.titulo, x0 + px(14f), px(988f), 24f * e, TEXTO, (x1 - x0) - px(28f), negrita = true)
                texto(medidor, alb.artista, x0 + px(14f), px(1022f), 26f * e, TEXTO_SUAVE)
                if (alb.chip.isNotBlank()) {
                    pastilla(medidor, alb.chip, x0 + px(14f), px(1033f), px(1064f), e)
                }
            }

            // 7) LISTAS DE REPRODUCCION: tarjeta ancha con su portada arriba.
            texto(medidor, "LISTAS DE REPRODUCCIÓN", px(40f), px(1163f), 26f * e, SECCION, negrita = true, espaciado = 1.2f * e)
            for ((i, lista) in listas.take(3).withIndex()) {
                val x0 = px((0.0330f + i * 0.3633f) * MARCO_ANCHO)
                val x1 = px((0.3761f + i * 0.3633f) * MARCO_ANCHO)
                drawRoundRect(
                    color = Color(0xFF2E2D30),
                    topLeft = Offset(x0, px(1198f)),
                    size = Size(x1 - x0, px(1358f) - px(1198f)),
                    cornerRadius = CornerRadius(px(15f)),
                )
                drawRoundRect(
                    color = Color(0xFF6E6862),
                    topLeft = Offset(x0, px(1198f)),
                    size = Size(x1 - x0, px(1358f) - px(1198f)),
                    cornerRadius = CornerRadius(px(15f)),
                    style = Stroke(width = px(2f)),
                )
                val arte = lista.arte
                val ax = x0 + px(16f)
                val aw = (x1 - x0) - px(32f)
                if (arte != null) {
                    recortado(ax, px(1205f), aw, px(1274f) - px(1205f), px(12f)) {
                        drawImage(
                            image = arte,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(arte.width, arte.height),
                            dstOffset = IntOffset(ax.roundToInt(), px(1205f).roundToInt()),
                            dstSize = IntSize(aw.roundToInt(), (px(1274f) - px(1205f)).roundToInt()),
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
                textoQueCabe(medidor, lista.titulo, x0 + px(19f), px(1312f), 26f * e, TEXTO, (x1 - x0) - px(38f), negrita = true)
                texto(medidor, "• " + lista.artista, x0 + px(19f), px(1346f), 23f * e, TEXTO_SUAVE)
            }

            // 8) CANCIONES RECIENTES: fila con miniatura, formato y duracion.
            texto(medidor, "CANCIONES RECIENTES", px(40f), px(1398f), 26f * e, SECCION, negrita = true, espaciado = 1.2f * e)
            val tops = listOf(1417f, 1521f, 1625f)
            for ((i, cancion) in canciones.take(3).withIndex()) {
                val top = px(tops[i])
                val h = px(81f)
                drawRoundRect(
                    color = Color(0xFF3E3228),
                    topLeft = Offset(px(40f), top),
                    size = Size(px(1000f), h),
                    cornerRadius = CornerRadius(px(13f)),
                )
                drawRoundRect(
                    color = Color(0xFF6C645C),
                    topLeft = Offset(px(40f), top),
                    size = Size(px(1000f), h),
                    cornerRadius = CornerRadius(px(13f)),
                    style = Stroke(width = px(2f)),
                )
                val arte = cancion.arte
                val tx = px(50f)
                val ty = top + px(8f)
                val lado = px(78f)
                if (arte != null) {
                    recortado(tx, ty, lado, lado, px(10f)) {
                        drawImage(
                            image = arte,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(arte.width, arte.height),
                            dstOffset = IntOffset(tx.roundToInt(), ty.roundToInt()),
                            dstSize = IntSize(lado.roundToInt(), lado.roundToInt()),
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
                textoQueCabe(medidor, cancion.titulo, px(143f), top + px(39f), 26f * e, TEXTO, px(600f), negrita = true)
                texto(medidor, cancion.artista, px(143f), top + px(67f), 23f * e, TEXTO_SUAVE)
                // La duracion y la pastilla van pegadas al borde derecho de la
                // fila, las dos dentro de ella: la pastilla se alinea por su
                // derecha y encoge si no entra, en vez de salirse del renglon.
                if (cancion.chip.isNotBlank()) {
                    pastillaDerecha(medidor, cancion.chip, px(1000f), px(520f), top + px(8f), top + px(36f), e)
                }
                if (cancion.duracion.isNotBlank()) {
                    // `texto` toma la linea de base: con la base en 70 el
                    // numero queda entero dentro de la fila, debajo de la
                    // pastilla y sin que ella lo tape.
                    texto(medidor, cancion.duracion, px(1000f), top + px(70f), 24f * e, Color(0xFFC8C0B8), derecha = true)
                }
            }

            // 9) Los tiempos dentro del disco.
            texto(medidor, transcurrido, px(540f), px(2235f), 44f * e, Color(0xFFF8F5F1), centrado = true, negrita = true)
            texto(medidor, restante, px(540f), px(2283f), 36f * e, Color(0xFFBAB4AE), centrado = true)
        }
    }
}

/**
 * El cuadrante de aguja del tema: los dos discos, la escala y la aguja roja que
 * el avance de la cancion mueve. Va debajo de todo lo demas.
 */
private fun DrawScope.cuadrante(px: (Float) -> Float, progreso: Float) {
    val cx = px(540f)
    val cy = px(2720f)
    drawCircle(Color(0xFF181716), radius = px(954f), center = Offset(cx, cy))
    drawCircle(Color(0xFF16110E), radius = px(797f), center = Offset(cx, cy))
    drawCircle(Color(0xFF565049), radius = px(954f), center = Offset(cx, cy), style = Stroke(width = px(3f)))
    drawCircle(Color(0xFF686058), radius = px(797f), center = Offset(cx, cy), style = Stroke(width = px(3f)))
    for (i in -34..34) {
        val a = (i * 1.75f) * PI.toFloat() / 180f
        val mayor = i % 5 == 0
        val r1 = if (mayor) 690f else 725f
        drawLine(
            if (mayor) Color(0xFFDED8D0) else Color(0xFF948D86),
            Offset(cx + px(r1) * sin(a), cy - px(r1) * cos(a)),
            Offset(cx + px(791f) * sin(a), cy - px(791f) * cos(a)),
            strokeWidth = px(if (mayor) 4f else 2f),
        )
    }
    // Sin aguja: la que corria al reves la rechazo el, y la escala queda de
    // adorno.
    // El boton de play va dentro del arco, como en la lamina.
    drawRoundRect(
        color = Color(0xFFECE7E1),
        topLeft = Offset(px(443f), px(1757f)),
        size = Size(px(200f), px(118f)),
        cornerRadius = CornerRadius(px(10f)),
        style = Stroke(width = px(3f)),
    )
    val play = Path().apply {
        moveTo(px(526f), px(1789f))
        lineTo(px(526f), px(1843f))
        lineTo(px(570f), px(1816f))
        close()
    }
    drawPath(play, Color(0xFFF6F2EE))
    transporte(px(313f), px(2216f), px(60f), adelante = false)
    transporte(px(767f), px(2216f), px(60f), adelante = true)
}

private fun DrawScope.circulo(x: Float, y: Float, r: Float) {
    drawCircle(Color.White.copy(alpha = 0.10f), radius = r, center = Offset(x, y))
    drawCircle(Color(0xFF4A443F), radius = r, center = Offset(x, y), style = Stroke(width = r * 0.08f))
}

/** La pastilla pegada a un borde derecho: crece hacia la izquierda. */
private fun DrawScope.pastillaDerecha(
    medidor: TextMeasurer,
    txt: String,
    derecha: Float,
    izquierda: Float,
    arriba: Float,
    abajo: Float,
    e: Float,
) {
    var tam = 19f * e
    var trazado = medidor.measure(txt, estilo(tam, Color(0xFFEAE4DE), density))
    // Si no entra en lo que queda del renglon, encoge: nunca se sale.
    while (tam > 12f * e && trazado.size.width + 22f * e > derecha - izquierda) {
        tam -= 0.5f * e
        trazado = medidor.measure(txt, estilo(tam, Color(0xFFEAE4DE), density))
    }
    val ancho = trazado.size.width + 22f * e
    val x = derecha - ancho
    drawRoundRect(
        color = Color(0xFF60544C),
        topLeft = Offset(x, arriba),
        size = Size(ancho, abajo - arriba),
        cornerRadius = CornerRadius((abajo - arriba) / 2f),
    )
    drawText(trazado, topLeft = Offset(x + 11f * e, (arriba + abajo) / 2f - trazado.size.height / 2f))
}

private fun DrawScope.pastilla(medidor: TextMeasurer, txt: String, x: Float, arriba: Float, abajo: Float, e: Float) {
    val trazado = medidor.measure(txt, estilo(19f * e, Color(0xFFEAE4DE), density))
    val ancho = trazado.size.width + 22f * e
    drawRoundRect(
        color = Color(0xFF60544C),
        topLeft = Offset(x, arriba),
        size = Size(ancho, abajo - arriba),
        cornerRadius = CornerRadius((abajo - arriba) / 2f),
    )
    drawText(trazado, topLeft = Offset(x + 11f * e, (arriba + abajo) / 2f - trazado.size.height / 2f))
}

private fun DrawScope.recortado(x: Float, y: Float, w: Float, h: Float, radio: Float, bloque: DrawScope.() -> Unit) {
    val forma = Path().apply { addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(radio))) }
    clipPath(forma) { bloque() }
}

private fun DrawScope.transporte(x: Float, y: Float, r: Float, adelante: Boolean) {
    drawCircle(Color(0xFFCEC6BE), radius = r, center = Offset(x, y), style = Stroke(width = r * 0.05f))
    val s = r * 0.22f
    val signo = if (adelante) 1f else -1f
    val triangulo = Path().apply {
        moveTo(x - signo * s * 0.5f, y - s)
        lineTo(x - signo * s * 0.5f, y + s)
        lineTo(x + signo * s * 1.2f, y)
        close()
    }
    drawPath(triangulo, Color(0xFFF6F2EE))
    drawRect(
        Color(0xFFF6F2EE),
        topLeft = Offset(x - signo * s * 1.4f - (if (adelante) s * 0.5f else 0f), y - s),
        size = Size(s * 0.5f, s * 2f),
    )
}

private fun estilo(tam: Float, color: Color, densidad: Float, negrita: Boolean = false): TextStyle = TextStyle(
    color = color,
    // El tamano llega en pixeles del marco de 1080: se pasa a sp dividiendo por
    // la densidad, o en un telefono con densidad 2.75 sale 2.75 veces mas grande.
    fontSize = (tam / densidad).sp,
    fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
    fontFamily = FontFamily.SansSerif,
)

private fun DrawScope.texto(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    color: Color,
    centrado: Boolean = false,
    derecha: Boolean = false,
    negrita: Boolean = false,
    espaciado: Float = 0f,
) {
    if (txt.isEmpty()) return
    val trazado = medidor.measure(
        txt,
        TextStyle(
            color = color,
            fontSize = (tam / density).sp,
            fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = (espaciado / density).sp,
        ),
    )
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/** Un texto que cabe en [ancho]: se encoge y se corta con puntos. */
private fun DrawScope.textoQueCabe(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    color: Color,
    ancho: Float,
    negrita: Boolean = false,
) {
    if (txt.isEmpty()) return
    var t = tam
    var texto = txt
    while (t > tam * 0.62f && medidor.measure(texto, estilo(t, color, density, negrita)).size.width > ancho) {
        t -= tam * 0.04f
    }
    while (texto.length > 3 && medidor.measure(texto + "…", estilo(t, color, density, negrita)).size.width > ancho) {
        texto = texto.dropLast(1)
    }
    texto(medidor, if (texto == txt) txt else texto + "…", x, y, t, color, negrita = negrita)
}
