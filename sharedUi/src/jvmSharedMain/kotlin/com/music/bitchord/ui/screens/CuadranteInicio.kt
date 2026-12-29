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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * El tema Cuadrante: la pantalla de Inicio.
 *
 * Calcada de la lamina aprobada (`diseno/cuadrante_inicio/ini_cuad.py`): arriba
 * el titulo con su contador y los tres circulos, la fila de pastillas, dos
 * estantes de tarjetas, la lista de recientes y abajo el cuadrante de aguja con
 * los controles dentro del arco.
 *
 * Todo se dibuja sobre un marco fijo de 1080 x 2340 y se escala al ancho real,
 * asi las posiciones son las de la lamina en cualquier telefono. Las fracciones
 * del diseno estan puestas como fraccion de ese marco, no como pixeles sueltos.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

private val TEXTO = Color(0xFFF2F0F3)
private val TEXTO_SUAVE = Color(0xFFCEC5BE)
private val TEXTO_TENUE = Color(0xFFD0C7C0)
private val ACENTO = Color(0xFFD6262C)

/** Una tarjeta de estante: portada, titulo, artista y, si la hay, la pastilla del formato. */
data class CuadranteTarjeta(
    val titulo: String,
    val artista: String,
    val genero: String = "",
    val chip: String = "",
    val arte: ImageBitmap? = null,
)

private enum class ToqueCuadrante { ATRAS, BUSCAR, CUENTA, PILLA, VER_TODO, PLAY, ANTERIOR, SIGUIENTE, FAVORITO, ALEATORIO, COLA }

private data class Blanco(val zona: ToqueCuadrante, val x: Float, val y: Float, val r: Float)

private val BLANCOS = listOf(
    Blanco(ToqueCuadrante.ATRAS, 92f, 259f, 60f),
    Blanco(ToqueCuadrante.BUSCAR, 889f, 259f, 60f),
    Blanco(ToqueCuadrante.CUENTA, 1000f, 259f, 60f),
    Blanco(ToqueCuadrante.PLAY, 543f, 1816f, 90f),
    Blanco(ToqueCuadrante.ANTERIOR, 313f, 2216f, 70f),
    Blanco(ToqueCuadrante.SIGUIENTE, 767f, 2216f, 70f),
    Blanco(ToqueCuadrante.FAVORITO, 254f, 1856f, 50f),
    Blanco(ToqueCuadrante.ALEATORIO, 113f, 1936f, 60f),
    Blanco(ToqueCuadrante.COLA, 945f, 1925f, 50f),
)

@Composable
fun CuadranteInicio(
    modifier: Modifier = Modifier,
    placa: ImageBitmap? = null,
    fondo: ImageBitmap? = null,
    titulo: String = "INICIO",
    subtitulo: String = "",
    filtro: String = "TODO",
    estante1: List<CuadranteTarjeta> = emptyList(),
    estante2: List<CuadranteTarjeta> = emptyList(),
    recientes: List<CuadranteTarjeta> = emptyList(),
    transcurrido: String = "",
    restante: String = "",
    progreso: Float = 0f,
    favorito: Boolean = false,
    onAtras: () -> Unit = {},
    onBuscar: () -> Unit = {},
    onCuenta: () -> Unit = {},
    onFiltro: (String) -> Unit = {},
    onVerTodo: (String) -> Unit = {},
    onTarjeta: (CuadranteTarjeta) -> Unit = {},
    onPlayPause: () -> Unit = {},
    onAnterior: () -> Unit = {},
    onSiguiente: () -> Unit = {},
    onFavorito: () -> Unit = {},
    onAleatorio: () -> Unit = {},
    onCola: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()
    val filtros = listOf("TODO", "RECIENTES", "ÁLBUMES", "LISTAS")

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                val golpe = BLANCOS.firstOrNull { hypot(x - it.x, y - it.y) <= it.r }
                when (golpe?.zona) {
                    ToqueCuadrante.ATRAS -> onAtras()
                    ToqueCuadrante.BUSCAR -> onBuscar()
                    ToqueCuadrante.CUENTA -> onCuenta()
                    ToqueCuadrante.PLAY -> onPlayPause()
                    ToqueCuadrante.ANTERIOR -> onAnterior()
                    ToqueCuadrante.SIGUIENTE -> onSiguiente()
                    ToqueCuadrante.FAVORITO -> onFavorito()
                    ToqueCuadrante.ALEATORIO -> onAleatorio()
                    ToqueCuadrante.COLA -> onCola()
                    else -> {
                        // Las pastillas y las tarjetas se tocan por zona, no por
                        // circulo: van por franjas.
                        if (y in 367f..440f) {
                            val rangos = listOf(
                                0.046f to 0.169f, 0.185f to 0.330f,
                                0.355f to 0.500f, 0.525f to 0.645f,
                            )
                            for ((i, r) in rangos.withIndex()) {
                                if (x >= r.first * MARCO_ANCHO && x <= r.second * MARCO_ANCHO) {
                                    onFiltro(filtros[i])
                                    return@detectTapGestures
                                }
                            }
                        }
                        if (y in 572f..831f) {
                            val ancho = 0.264f * MARCO_ANCHO
                            val i = ((x - 0.048f * MARCO_ANCHO) / ancho).toInt()
                            estante1.getOrNull(i)?.let(onTarjeta)
                        } else if (y in 1072f..1346f) {
                            val ancho = 0.280f * MARCO_ANCHO
                            val i = ((x - 0.050f * MARCO_ANCHO) / ancho).toInt()
                            estante2.getOrNull(i)?.let(onTarjeta)
                        } else if (y in 1510f..1750f) {
                            val i = if (y < 1635f) 0 else 1
                            recientes.getOrNull(i)?.let(onTarjeta)
                        }
                    }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val e = size.width / MARCO_ANCHO
            fun px(v: Float) = v * e

            // 1) El fondo: la placa de metal o la portada borroneada, y un velo
            // que deja leer los textos.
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
            if (fondo != null) {
                clipPath(Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) }) {
                    drawImage(
                        image = fondo,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(fondo.width, fondo.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), (MARCO_ALTO * e).roundToInt()),
                        alpha = 0.55f,
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
            drawRect(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.45f),
                        Color.Black.copy(alpha = 0.30f),
                        Color.Black.copy(alpha = 0.55f),
                    ),
                ),
            )

            // 2) El cuadrante: dos discos y la escala. Va debajo de las filas de
            // recientes, como en la lamina.
            val cx = px(540f)
            val cy = px(2720f)
            drawCircle(Color(0xFF181716), radius = px(954f), center = Offset(cx, cy))
            drawCircle(Color(0xFF16110E), radius = px(797f), center = Offset(cx, cy))
            drawCircle(Color(0xFF565049), radius = px(954f), center = Offset(cx, cy), style = Stroke(width = px(3f)))
            drawCircle(Color(0xFF686058), radius = px(797f), center = Offset(cx, cy), style = Stroke(width = px(3f)))
            for (ang in listOf(-60.3f, -46.9f, -33.5f, -20.1f, -6.7f, 6.7f, 20.1f, 33.5f, 46.9f, 60.3f)) {
                val a = ang * PI.toFloat() / 180f
                drawLine(
                    Color(0xFF403B36),
                    Offset(cx + px(797f) * sin(a), cy - px(797f) * cos(a)),
                    Offset(cx + px(954f) * sin(a), cy - px(954f) * cos(a)),
                    strokeWidth = px(2f),
                )
            }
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

            // 3) Cabecera.
            circulo(px(92f), px(259f), px(44f))
            val ch = Path().apply {
                moveTo(px(80f), px(253f)); lineTo(px(92f), px(265f)); lineTo(px(104f), px(253f))
            }
            drawPath(ch, TEXTO, style = Stroke(width = px(4f)))
            texto(medidor, titulo, px(540f), px(246f), 34f * e, TEXTO, centrado = true, negrita = true)
            texto(medidor, subtitulo, px(540f), px(293f), 25f * e, TEXTO_SUAVE, centrado = true)
            circulo(px(889f), px(259f), px(44f))
            drawCircle(TEXTO, radius = px(13f), center = Offset(px(889f), px(259f)), style = Stroke(width = px(4f)))
            drawLine(TEXTO, Offset(px(898f), px(268f)), Offset(px(910f), px(280f)), strokeWidth = px(5f))
            circulo(px(1000f), px(259f), px(44f))
            drawCircle(TEXTO, radius = px(10f), center = Offset(px(1000f), px(250f)), style = Stroke(width = px(4f)))
            val hombros = Path().apply {
                moveTo(px(984f), px(284f))
                quadraticBezierTo(px(1000f), px(262f), px(1016f), px(284f))
            }
            drawPath(hombros, TEXTO, style = Stroke(width = px(4f)))

            // 4) Las pastillas.
            for ((i, txt) in filtros.withIndex()) {
                val r = listOf(0.046f to 0.169f, 0.185f to 0.330f, 0.355f to 0.500f, 0.525f to 0.645f)[i]
                val x0 = px(r.first * MARCO_ANCHO)
                val x1 = px(r.second * MARCO_ANCHO)
                if (txt == filtro) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f),
                        topLeft = Offset(x0, px(367f)),
                        size = Size(x1 - x0, px(73f)),
                        cornerRadius = CornerRadius(px(36f)),
                    )
                    texto(medidor, txt, (x0 + x1) / 2f, px(405f), 26f * e, TEXTO, centrado = true, negrita = true)
                } else {
                    texto(medidor, txt, (x0 + x1) / 2f, px(405f), 26f * e, TEXTO_TENUE, centrado = true, negrita = true)
                }
            }

            // 5) Estantes.
            seccion(medidor, "MÁS ESCUCHADAS", px(52f), px(528f), 36f * e)
            verTodo(medidor, px(1028f), px(528f), 25f * e)
            estante(medidor, estante1, 0.048f, 0.2445f, 0.264f, 0.1105f, 30f, { v -> px(v) }, e, genero = true, chipFila = true, baseTitulo = 883f, baseArtista = 915f, baseGenero = 623f)
            seccion(medidor, "ÁLBUMES", px(52f), px(1026f), 36f * e)
            verTodo(medidor, px(1028f), px(1026f), 25f * e)
            estante(medidor, estante2, 0.050f, 0.4583f, 0.280f, 0.1169f, 32f, { v -> px(v) }, e, genero = false, chipFila = false, baseTitulo = 1390f, baseArtista = 1420f, baseGenero = 0f)

            // 6) Recientes: dos filas de cristal con su miniatura y su formato.
            seccion(medidor, "RECIENTES", px(52f), px(1482f), 31f * e)
            for ((i, fila) in recientes.take(2).withIndex()) {
                val y0 = px(if (i == 0) 1510f else 1636f)
                val h = px(115f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.13f),
                    topLeft = Offset(px(52f), y0),
                    size = Size(px(976f), h),
                    cornerRadius = CornerRadius(px(30f)),
                )
                val lado = px(99f)
                val arte = fila.arte
                val tx = px(63f)
                val ty = y0 + px(9f)
                if (arte != null) {
                    recortado(tx, ty, lado, h - px(19f), px(16f)) {
                        drawImage(
                            image = arte,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(arte.width, arte.height),
                            dstOffset = IntOffset(tx.roundToInt(), ty.roundToInt()),
                            dstSize = IntSize(lado.roundToInt(), (h - px(19f)).roundToInt()),
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
                texto(medidor, fila.titulo, px(186f), y0 + px(48f), 26f * e, TEXTO, negrita = true)
                texto(medidor, fila.artista, px(186f), y0 + px(83f), 22f * e, TEXTO_SUAVE)
                if (fila.chip.isNotBlank()) {
                    pastilla(medidor, fila.chip, px(1020f), y0 + px(44f), y0 + px(75f), px(7f), e)
                }
            }

            // 7) Los controles dentro del arco.
            corazon(px(254f), px(1856f), px(30f))
            texto(medidor, "99", px(394f), px(1845f), 42f * e, TEXTO, centrado = true, negrita = true)
            drawLine(TEXTO, Offset(px(83f), px(1906f)), Offset(px(143f), px(1966f)), strokeWidth = px(4f))
            drawLine(TEXTO, Offset(px(83f), px(1966f)), Offset(px(143f), px(1906f)), strokeWidth = px(4f))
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
            for (i in 0..2) {
                drawLine(TEXTO, Offset(px(681f), px(1804f + i * 15f)), Offset(px(733f), px(1804f + i * 15f)), strokeWidth = px(4f))
            }
            val next = Path().apply {
                moveTo(px(733f), px(1792f)); lineTo(px(733f), px(1826f)); lineTo(px(763f), px(1809f)); close()
            }
            drawPath(next, TEXTO)
            drawArc(
                color = TEXTO,
                startAngle = 300f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(px(813f), px(1827f)),
                size = Size(px(48f), px(48f)),
                style = Stroke(width = px(4f)),
            )
            for (i in 0..2) {
                drawCircle(TEXTO, radius = px(5f), center = Offset(px(945f + i * 16f), px(1925f)))
            }
            // La aguja que corria al reves se fue: la escala queda quieta, de
            // adorno. El avance lo dicen los tiempos.
            // El boton de favorito se rellena cuando la cancion esta en favoritos.
            if (favorito) corazonRelleno(px(254f), px(1856f), px(30f))

            transporte(px(313f), px(2216f), px(60f), adelante = false)
            transporte(px(767f), px(2216f), px(60f), adelante = true)
            texto(medidor, transcurrido, px(540f), px(2209f), 46f * e, Color(0xFFF8F4F0), centrado = true, negrita = true)
            texto(medidor, restante, px(540f), px(2264f), 34f * e, TEXTO_SUAVE, centrado = true)
        }
    }
}

/** Un circulo de cristal con su contorno: los tres de la cabecera. */
private fun DrawScope.circulo(x: Float, y: Float, r: Float) {
    drawCircle(Color.White.copy(alpha = 0.10f), radius = r, center = Offset(x, y))
    drawCircle(Color(0xFF4A443F), radius = r, center = Offset(x, y), style = Stroke(width = r * 0.08f))
}

private fun DrawScope.seccion(medidor: TextMeasurer, txt: String, x: Float, base: Float, tam: Float) {
    texto(medidor, txt, x, base, tam, TEXTO, negrita = true)
}

private fun DrawScope.verTodo(medidor: TextMeasurer, x: Float, base: Float, tam: Float) {
    texto(medidor, "VER TODO", x, base, tam, TEXTO_SUAVE, derecha = true)
}

/** Una pastilla con el formato del archivo (FLAC, 24 bits). */
private fun DrawScope.pastilla(medidor: TextMeasurer, txt: String, derecha: Float, arriba: Float, abajo: Float, radio: Float, e: Float) {
    val trazado = medidor.measure(txt, estilo(txt, 15f * e, Color(0xFFF0EAE4), negrita = true))
    val ancho = trazado.size.width + 16f * e
    drawRoundRect(
        color = Color(0xFF604E3F),
        topLeft = Offset(derecha - ancho, arriba),
        size = Size(ancho, abajo - arriba),
        cornerRadius = CornerRadius(radio),
    )
    drawText(trazado, topLeft = Offset(derecha - ancho + 8f * e, (arriba + abajo) / 2f - trazado.size.height / 2f))
}

/** Un estante de tarjetas con su portada y sus dos lineas de texto. */
private fun DrawScope.estante(
    medidor: TextMeasurer,
    piezas: List<CuadranteTarjeta>,
    x0f: Float,
    y0f: Float,
    anchoF: Float,
    altoF: Float,
    radio: Float,
    px: (Float) -> Float,
    e: Float,
    genero: Boolean,
    chipFila: Boolean,
    baseTitulo: Float,
    baseArtista: Float,
    baseGenero: Float,
) {
    for ((i, p) in piezas.take(4).withIndex()) {
        val x = px((x0f + i * anchoF) * MARCO_ANCHO)
        val y = px(y0f * MARCO_ALTO)
        val w = px(anchoF * MARCO_ANCHO)
        val h = px(altoF * MARCO_ALTO)
        // En este tema la portada va en una tarjeta limpia: el vinilo no tiene
        // nada que ver con un cuadrante, y la tarjeta no inventa un objeto.
        portadaTarjeta(
            x = x,
            y = y,
            w = w,
            h = h,
            arte = p.arte,
            e = e,
            radio = radio,
            fondo = Color.White.copy(alpha = 0.10f),
        )
        if (genero && p.genero.isNotBlank()) {
            texto(medidor, p.genero, x + px(14f), px(baseGenero), 16f * e, Color(0xFFE8E2DC), negrita = true)
        }
        textoQueCabe(medidor, p.titulo, x + px(13f), px(baseTitulo), 26f * e, TEXTO, w - px(26f), negrita = true)
        if (p.artista.isNotBlank()) {
            textoQueCabe(medidor, p.artista, x + px(13f), px(baseArtista), 23f * e, TEXTO_SUAVE, w - px(26f))
        }
        if (chipFila && p.chip.isNotBlank()) {
            val anchoTexto = medidor.measure(p.artista, estilo(p.artista, 23f * e, TEXTO_SUAVE)).size.width
            val tx = x + px(13f) + anchoTexto + px(12f)
            pastilla(medidor, p.chip, tx + medidor.measure(p.chip, estilo(p.chip, 15f * e, Color(0xFFF0EAE4), negrita = true)).size.width + px(16f), px(890f), px(916f), px(6f), e)
        }
    }
}

/** Dibuja dentro de una esquina redondeada. */
private fun DrawScope.recortado(x: Float, y: Float, w: Float, h: Float, radio: Float, bloque: DrawScope.() -> Unit) {
    val forma = Path().apply {
        addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(radio)))
    }
    clipPath(forma) { bloque() }
}

private fun DrawScope.corazon(x: Float, y: Float, s: Float) {
    val forma = Path().apply {
        moveTo(x, y + s * 0.9f)
        cubicTo(x - s * 1.6f, y - s * 0.2f, x - s * 0.7f, y - s * 1.1f, x, y - s * 0.35f)
        cubicTo(x + s * 0.7f, y - s * 1.1f, x + s * 1.6f, y - s * 0.2f, x, y + s * 0.9f)
        close()
    }
    drawPath(forma, TEXTO, style = Stroke(width = s * 0.13f))
}

private fun DrawScope.corazonRelleno(x: Float, y: Float, s: Float) {
    val forma = Path().apply {
        moveTo(x, y + s * 0.9f)
        cubicTo(x - s * 1.6f, y - s * 0.2f, x - s * 0.7f, y - s * 1.1f, x, y - s * 0.35f)
        cubicTo(x + s * 0.7f, y - s * 1.1f, x + s * 1.6f, y - s * 0.2f, x, y + s * 0.9f)
        close()
    }
    drawPath(forma, TEXTO)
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

private fun Density.estilo(txt: String, tam: Float, color: Color, negrita: Boolean = false): TextStyle = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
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
) {
    if (txt.isEmpty()) return
    val trazado = medidor.measure(txt, estilo(txt, tam, color, negrita))
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/**
 * Un texto que cabe en [ancho]: se encoge hasta un minimo legible y lo que
 * sobre se corta con puntos, para no pisar la tarjeta de al lado.
 */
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
    while (t > tam * 0.62f && medidor.measure(texto, estilo(texto, t, color, negrita)).size.width > ancho) {
        t -= tam * 0.04f
    }
    while (texto.length > 3 && medidor.measure(texto + "…", estilo(texto, t, color, negrita)).size.width > ancho) {
        texto = texto.dropLast(1)
    }
    texto(medidor, if (texto == txt) txt else texto + "…", x, y, t, color, negrita = negrita)
}
