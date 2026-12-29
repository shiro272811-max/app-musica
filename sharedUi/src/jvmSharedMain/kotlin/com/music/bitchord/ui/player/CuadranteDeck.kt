package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * El tema Cuadrante: un instrumento de aguja, copiado de la referencia que mando
 * Shiro, no interpretado.
 *
 * Estructura, de arriba abajo: la linea de "ahora suena" con el contador de la
 * cola, la portada grande con la pastilla del album encima, titulo, artista y la
 * linea del formato; y debajo el arco abierto de velocimetro con los controles y
 * los tiempos DENTRO del arco. La barra de progreso es la linea roja corta sobre
 * la escala, abajo a la izquierda.
 *
 * Todo se dibuja sobre un marco fijo de 1080 x 2340 y se escala al ancho real,
 * asi las posiciones son las de la lamina aprobada en cualquier telefono.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

/** El rojo del cuadrante: es de este tema y no cambia con la piel. */
private val ACENTO = Color(0xFFD6262C)
private val TEXTO = Color(0xFFF2F0F3)
private val TEXTO_SUAVE = Color(0xFF96919A)
private val TEXTO_TENUE = Color(0xFF807B84)

/** Zonas que responden a un toque, en pixeles del marco. */
private enum class ZonaCuadrante { PLAY, ANTERIOR, SIGUIENTE, COLA, LETRA, SALIDA, FAVORITO, ALEATORIO, MENU }

private data class BlancoCuadrante(val zona: ZonaCuadrante, val x: Float, val y: Float, val r: Float)

private val BLANCOS_CUADRANTE = listOf(
    BlancoCuadrante(ZonaCuadrante.FAVORITO, 150f, 1886f, 62f),
    BlancoCuadrante(ZonaCuadrante.ALEATORIO, 150f, 2000f, 62f),
    BlancoCuadrante(ZonaCuadrante.MENU, 950f, 1747f, 62f),
    BlancoCuadrante(ZonaCuadrante.ANTERIOR, 300f, 2250f, 70f),
    BlancoCuadrante(ZonaCuadrante.SIGUIENTE, 780f, 2250f, 70f),
    BlancoCuadrante(ZonaCuadrante.COLA, 372f, 1747f, 70f),
    BlancoCuadrante(ZonaCuadrante.PLAY, 540f, 1747f, 90f),
    BlancoCuadrante(ZonaCuadrante.LETRA, 700f, 1747f, 70f),
    BlancoCuadrante(ZonaCuadrante.SALIDA, 840f, 1747f, 70f),
)

@Composable
fun CuadranteDeck(
    modifier: Modifier = Modifier,
    playing: Boolean = false,
    progreso: Float = 0f,
    volumen: Float = 0.5f,
    caratula: ImageBitmap? = null,
    placa: ImageBitmap? = null,
    titulo: String = "",
    artista: String = "",
    formato: String = "",
    cola: String = "",
    transcurrido: String = "",
    restante: String = "",
    onPlayPause: () -> Unit = {},
    onAnterior: () -> Unit = {},
    onSiguiente: () -> Unit = {},
    onLetra: () -> Unit = {},
    onCola: () -> Unit = {},
    onSalida: () -> Unit = {},
    onVolumen: (Float) -> Unit = {},
    favorito: Boolean = false,
    aleatorio: Boolean = false,
    onFavorito: () -> Unit = {},
    onAleatorio: () -> Unit = {},
    onMenu: () -> Unit = {},
) {
    val medidor = rememberTextMeasurer()
    var arrastrando by remember { mutableFloatStateOf(0f) }

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val escala = size.width / MARCO_ANCHO
                val x = punto.x / escala
                val y = punto.y / escala
                val golpe = BLANCOS_CUADRANTE.firstOrNull { hypot(x - it.x, y - it.y) <= it.r }
                when (golpe?.zona) {
                    ZonaCuadrante.PLAY -> onPlayPause()
                    ZonaCuadrante.ANTERIOR -> onAnterior()
                    ZonaCuadrante.SIGUIENTE -> onSiguiente()
                    ZonaCuadrante.COLA -> onCola()
                    ZonaCuadrante.LETRA -> onLetra()
                    ZonaCuadrante.SALIDA -> onSalida()
                    ZonaCuadrante.FAVORITO -> onFavorito()
                    ZonaCuadrante.ALEATORIO -> onAleatorio()
                    ZonaCuadrante.MENU -> onMenu()
                    null -> Unit
                }
            }
        }.pointerInput(Unit) {
            // Arrastrar sobre el arco cambia el volumen: el angulo se lleva al
            // tramo del arco y se convierte en 0..1.
            detectDragGestures(
                onDragStart = { arrastrando = 1f },
                onDragEnd = { arrastrando = 0f },
                onDragCancel = { arrastrando = 0f },
            ) { cambio, _ ->
                val escala = size.width / MARCO_ANCHO
                val x = cambio.position.x / escala
                val y = cambio.position.y / escala
                var ang = (atan2(y - ARCO_CY, x - ARCO_CX) * 180f / PI.toFloat() + 360f) % 360f
                if (ang < 180f) ang += 360f
                val t = ((ang - ARCO_INICIO) / (ARCO_FIN - ARCO_INICIO)).coerceIn(0f, 1f)
                onVolumen(t)
            }
        },
    ) {
        // 1) El fondo: la portada misma, estirada y borroneada como cristal, para
        // que la pantalla tome su color. Si cambia la caratula, cambia el fondo.
        if (caratula != null) {
            Image(
                bitmap = caratula,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(64.dp),
            )
        } else if (placa != null) {
            Image(
                bitmap = placa,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // El velo: sin el, el cristal se come los textos. Arriba menos, abajo
        // mas, que es donde viven los controles.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.60f),
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.90f),
                        ),
                    ),
                ),
        )
        Canvas(Modifier.fillMaxSize()) {
            val escala = size.width / MARCO_ANCHO
            val alto = MARCO_ALTO * escala
            fun px(v: Float) = v * escala

            // 2) Linea de arriba.
            circulo(px(84f), px(240f), px(40f))
            chevron(px(84f), px(240f), escala)
            texto(medidor, "AHORA SUENA", px(540f), px(196f), 26f * escala, TEXTO_SUAVE, centrado = true, espaciado = 3f)
            texto(medidor, cola, px(540f), px(238f), 24f * escala, TEXTO_TENUE, centrado = true)
            circulo(px(996f), px(228f), px(40f))
            cast(px(996f), px(228f), escala)

            // 3) La portada, grande, con las pastillas encima del borde.
            val arte = px(980f)
            val ax = px(50f)
            val ay = px(405f)
            if (caratula != null) {
                // Zoom al centro: la caratula ocupa todo el cuadrado, sin el
                // marco claro que traen muchas portadas.
                val m = (minOf(caratula.width, caratula.height) / ZOOM_PORTADA).toInt()
                val recorte = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            Rect(Offset(ax, ay), Size(arte, arte)),
                            CornerRadius(px(28f), px(28f)),
                        ),
                    )
                }
                clipPath(recorte) {
                    drawImage(
                        image = caratula,
                        srcOffset = IntOffset((caratula.width - m) / 2, (caratula.height - m) / 2),
                        srcSize = IntSize(m, m),
                        dstOffset = IntOffset(ax.roundToInt(), ay.roundToInt()),
                        dstSize = IntSize(arte.roundToInt(), arte.roundToInt()),
                        filterQuality = FilterQuality.High,
                    )
                }
            }
            // Pastilla del album, sobre el borde superior del arte.
            pastilla(medidor, titulo, px(540f), ay + px(34f), escala)
            // Pastilla chica de la fuente, arriba a la izquierda del arte.
            drawRoundRect(
                color = Color(0xFF141315),
                topLeft = Offset(ax + px(24f), ay - px(8f)),
                size = Size(px(118f), px(38f)),
                cornerRadius = CornerRadius(px(6f), px(6f)),
            )
            texto(medidor, "SINT", ax + px(36f), ay + px(2f), 20f * escala, Color(0xFFE6E2E8), espaciado = 2f)

            // 4) Titulo, artista y formato, pegados debajo del arte.
            val abajo = ay + arte
            texto(medidor, titulo, px(540f), abajo + px(134f), 46f * escala, TEXTO, centrado = true, negrita = true)
            texto(medidor, artista, px(540f), abajo + px(210f), 28f * escala, TEXTO_SUAVE, centrado = true)
            texto(medidor, formato, px(540f), abajo + px(286f), 20f * escala, TEXTO_TENUE, centrado = true, espaciado = 2f)

            // 5) El arco: escala de marcas de un velocimetro abierto.
            val paso = (ARCO_FIN - ARCO_INICIO) / 72f
            for (i in 0..72) {
                val a = (ARCO_INICIO + paso * i) * PI.toFloat() / 180f
                val larga = i % 12 == 0
                val r2 = ARCO_R - if (larga) px(52f) else px(30f)
                drawLine(
                    color = if (larga) Color(0xFF9E9AA0) else Color(0xFF68646A),
                    start = Offset(px(ARCO_CX) + px(ARCO_R) * cos(a), px(ARCO_CY) + px(ARCO_R) * sin(a)),
                    end = Offset(px(ARCO_CX) + r2 * cos(a), px(ARCO_CY) + r2 * sin(a)),
                    strokeWidth = if (larga) px(5f) else px(3f),
                )
            }

            // 6) El progreso: la linea roja nace en el extremo izquierdo, corre
            // PEGADA a la circunferencia de las marcas y termina en un punto.
            val avance = progreso.coerceIn(0f, 1f)
            val desde = ARCO_FIN - 3f
            val hasta = desde - (desde - ARCO_INICIO) * avance
            val rRojo = px(ARCO_R - 14f)
            val puntos = 24
            val camino = Path()
            for (i in 0..puntos) {
                val a = (desde - (desde - hasta) * i / puntos) * PI.toFloat() / 180f
                val x = px(ARCO_CX) + rRojo * cos(a)
                val y = px(ARCO_CY) + rRojo * sin(a)
                if (i == 0) camino.moveTo(x, y) else camino.lineTo(x, y)
            }
            drawPath(camino, ACENTO, style = Stroke(width = px(5f)))
            if (avance > 0f) {
                val aFin = hasta * PI.toFloat() / 180f
                drawCircle(
                    color = ACENTO,
                    radius = px(8f),
                    center = Offset(px(ARCO_CX) + rRojo * cos(aFin), px(ARCO_CY) + rRojo * sin(aFin)),
                )
            }

            // 7) Los controles, dentro del arco.
            // Corazon y aleatorio: por ahora no se dibujan, porque todavia no
            // tienen funcion en este tema. Una tecla sin funcion no se dibuja.
            // Capsula con el contador de la cola, el play y el ecualizador.
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(px(372f - 130f), px(1520f - 48f)),
                size = Size(px(300f), px(96f)),
                cornerRadius = CornerRadius(px(48f), px(48f)),
                style = Stroke(width = px(3f)),
                blendMode = androidx.compose.ui.graphics.BlendMode.SrcOver,
            )
            texto(medidor, "99", px(372f - 90f), px(1747f - 22f), 30f * escala, TEXTO)
            play(px(540f), px(1747f), escala, playing)
            ecualizador(px(700f - 40f), px(1747f), escala)
            cast(px(840f), px(1747f), escala)

            // 8) Los tiempos, dentro del arco, centrados.
            texto(medidor, transcurrido, px(540f), px(2146f), 42f * escala, TEXTO, centrado = true, negrita = true)
            texto(medidor, restante, px(540f), px(2206f), 30f * escala, TEXTO_SUAVE, centrado = true)
            puntosSuspensivos(px(950f), px(1747f), escala)
            corazon(px(150f), px(1886f), escala, favorito)
            aleatorio(px(150f), px(2000f), escala, aleatorio)
            circulo(px(300f), px(2178f), px(46f))
            anterior(px(300f), px(2208f), escala)
            circulo(px(780f), px(2208f), px(46f))
            siguiente(px(780f), px(2208f), escala)

            // El volumen se dibuja como una aguja corta sobre el arco, para que
            // se vea que el arco responde.
            val av = (ARCO_INICIO + (ARCO_FIN - ARCO_INICIO) * volumen.coerceIn(0f, 1f)) * PI.toFloat() / 180f
            drawLine(
                color = Color(0xFFCFCDD2),
                start = Offset(px(ARCO_CX) + px(ARCO_R - 66f) * cos(av), px(ARCO_CY) + px(ARCO_R - 66f) * sin(av)),
                end = Offset(px(ARCO_CX) + px(ARCO_R - 40f) * cos(av), px(ARCO_CY) + px(ARCO_R - 40f) * sin(av)),
                strokeWidth = px(3f),
            )
        }
    }
}

private const val ARCO_CX = 540f
private const val ARCO_CY = 1738f
private const val ARCO_R = 542f
private const val ARCO_INICIO = -5f
private const val ARCO_FIN = 185f

private fun DrawScope.texto(
    medidor: TextMeasurer,
    texto: String,
    x: Float,
    y: Float,
    tamano: Float,
    color: Color,
    centrado: Boolean = false,
    negrita: Boolean = false,
    espaciado: Float = 0f,
) {
    if (texto.isEmpty()) return
    val medida = medidor.measure(
        text = texto,
        style = TextStyle(
            color = color,
            fontSize = (tamano / density).sp,
            fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
            letterSpacing = (espaciado / density).sp,
        ),
    )
    val dx = if (centrado) x - medida.size.width / 2f else x
    drawText(medida, topLeft = Offset(dx, y))
}

private fun DrawScope.circulo(x: Float, y: Float, r: Float) {
    drawCircle(color = Color(0xFF78747A), radius = r, center = Offset(x, y), style = Stroke(width = 3f))
}

private fun DrawScope.chevron(x: Float, y: Float, escala: Float) {
    val p = Path().apply {
        moveTo(x - 12f * escala, y - 6f * escala)
        lineTo(x, y + 8f * escala)
        lineTo(x + 12f * escala, y - 6f * escala)
    }
    drawPath(p, Color(0xFFF2F0F3), style = Stroke(width = 4f * escala))
}

private fun DrawScope.cast(x: Float, y: Float, escala: Float) {
    val w = 14f * escala
    val h = 12f * escala
    drawRect(
        color = Color(0xFFF2F0F3),
        topLeft = Offset(x - w, y - h),
        size = Size(w * 2f, h * 2f),
        style = Stroke(width = 3f * escala),
    )
    drawArc(
        color = Color(0xFFF2F0F3),
        startAngle = 180f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(x - 22f * escala, y - 2f * escala),
        size = Size(24f * escala, 24f * escala),
        style = Stroke(width = 3f * escala),
    )
}

private fun DrawScope.play(x: Float, y: Float, escala: Float, playing: Boolean) {
    if (playing) {
        drawRect(
            color = Color(0xFFF2F0F3),
            topLeft = Offset(x - 12f * escala, y - 22f * escala),
            size = Size(9f * escala, 44f * escala),
        )
        drawRect(
            color = Color(0xFFF2F0F3),
            topLeft = Offset(x + 3f * escala, y - 22f * escala),
            size = Size(9f * escala, 44f * escala),
        )
    } else {
        val p = Path().apply {
            moveTo(x - 14f * escala, y - 26f * escala)
            lineTo(x - 14f * escala, y + 26f * escala)
            lineTo(x + 30f * escala, y)
            close()
        }
        drawPath(p, Color(0xFFF2F0F3))
    }
}

private fun DrawScope.ecualizador(x: Float, y: Float, escala: Float) {
    val alturas = listOf(18f, 34f, 12f, 28f)
    alturas.forEachIndexed { i, h ->
        val cx = x + i * 16f * escala
        drawLine(
            color = Color(0xFFF2F0F3),
            start = Offset(cx, y - h / 2f * escala),
            end = Offset(cx, y + h / 2f * escala),
            strokeWidth = 5f * escala,
        )
    }
}

private fun DrawScope.anterior(x: Float, y: Float, escala: Float) {
    drawRect(
        color = Color(0xFFF2F0F3),
        topLeft = Offset(x - 22f * escala, y - 16f * escala),
        size = Size(6f * escala, 32f * escala),
    )
    val p = Path().apply {
        moveTo(x + 10f * escala, y - 16f * escala)
        lineTo(x + 10f * escala, y + 16f * escala)
        lineTo(x - 16f * escala, y)
        close()
    }
    drawPath(p, Color(0xFFF2F0F3))
}

private fun DrawScope.siguiente(x: Float, y: Float, escala: Float) {
    drawRect(
        color = Color(0xFFF2F0F3),
        topLeft = Offset(x + 16f * escala, y - 16f * escala),
        size = Size(6f * escala, 32f * escala),
    )
    val p = Path().apply {
        moveTo(x - 10f * escala, y - 16f * escala)
        lineTo(x - 10f * escala, y + 16f * escala)
        lineTo(x + 16f * escala, y)
        close()
    }
    drawPath(p, Color(0xFFF2F0F3))
}

private fun DrawScope.pastilla(medidor: TextMeasurer, texto: String, cx: Float, bordeSuperior: Float, escala: Float) {
    if (texto.isEmpty()) return
    val medida = medidor.measure(
        text = texto.uppercase(),
        style = TextStyle(color = Color(0xFF101012), fontSize = (34f / density).sp, fontWeight = FontWeight.Bold),
    )
    val ancho = medida.size.width + 52f * escala
    val alto = 66f * escala
    val izq = cx - ancho / 2f
    val arriba = bordeSuperior - alto / 2f
    drawRoundRect(
        color = Color(0xFFEEECEE),
        topLeft = Offset(izq, arriba),
        size = Size(ancho, alto),
        cornerRadius = CornerRadius(8f * escala, 8f * escala),
    )
    drawText(medida, topLeft = Offset(izq + 26f * escala, arriba + (alto - medida.size.height) / 2f))
}

/** Cuanto se acerca el centro de la caratula para que el arte vaya a sangre. */
private const val ZOOM_PORTADA = 1.30f

/** El play grande de encima de la portada: grande, centrado y con su sombra. */
private fun DrawScope.playGrande(x: Float, y: Float, escala: Float, playing: Boolean) {
    if (playing) {
        drawRect(
            color = Color(0xFFFAF8FA),
            topLeft = Offset(x - 26f * escala, y - 44f * escala),
            size = Size(20f * escala, 88f * escala),
        )
        drawRect(
            color = Color(0xFFFAF8FA),
            topLeft = Offset(x + 8f * escala, y - 44f * escala),
            size = Size(20f * escala, 88f * escala),
        )
    } else {
        val p = Path().apply {
            moveTo(x - 30f * escala, y - 52f * escala)
            lineTo(x - 30f * escala, y + 52f * escala)
            lineTo(x + 62f * escala, y)
            close()
        }
        drawPath(p, Color(0xFFFAF8FA))
    }
}

/**
 * El corazon: vacio cuando la cancion no esta en favoritos, lleno y rojo cuando
 * si. Es la misma accion que el corazon del reproductor de siempre.
 */
private fun DrawScope.corazon(x: Float, y: Float, escala: Float, lleno: Boolean) {
    val ancho = 30f * escala
    val alto = 27f * escala
    val p = Path().apply {
        moveTo(x, y + alto)
        cubicTo(x - ancho * 1.5f, y - alto * 0.2f, x - ancho * 0.7f, y - alto * 1.4f, x, y - alto * 0.45f)
        cubicTo(x + ancho * 0.7f, y - alto * 1.4f, x + ancho * 1.5f, y - alto * 0.2f, x, y + alto)
        close()
    }
    if (lleno) {
        drawPath(p, ACENTO)
    } else {
        drawPath(p, Color(0xFFF2F0F3), style = Stroke(width = 3.4f * escala))
    }
}

/**
 * El aleatorio: las dos flechas que se cruzan. Apagado es gris; prendido,
 * blanco, como las demas teclas activas.
 */
private fun DrawScope.aleatorio(x: Float, y: Float, escala: Float, prendido: Boolean) {
    val color = if (prendido) Color(0xFFF2F0F3) else Color(0xFF807B84)
    val w = 30f * escala
    val h = 18f * escala
    val grosor = 3.2f * escala
    drawLine(color, Offset(x - w, y - h), Offset(x + w * 0.7f, y + h), strokeWidth = grosor)
    drawLine(color, Offset(x - w, y + h), Offset(x + w * 0.7f, y - h), strokeWidth = grosor)
    // Las puntas de las dos flechas, a la derecha.
    drawLine(color, Offset(x + w * 0.7f, y + h), Offset(x + w * 0.45f, y + h * 0.25f), strokeWidth = grosor)
    drawLine(color, Offset(x + w * 0.7f, y + h), Offset(x + w * 0.3f, y + h * 0.9f), strokeWidth = grosor)
    drawLine(color, Offset(x + w * 0.7f, y - h), Offset(x + w * 0.45f, y - h * 0.25f), strokeWidth = grosor)
    drawLine(color, Offset(x + w * 0.7f, y - h), Offset(x + w * 0.3f, y - h * 0.9f), strokeWidth = grosor)
}

/** Los tres puntos: abren el menu del reproductor, como en el resto de la app. */
private fun DrawScope.puntosSuspensivos(x: Float, y: Float, escala: Float) {
    for (i in -1..1) {
        drawCircle(
            color = Color(0xFFF2F0F3),
            radius = 3.4f * escala,
            center = Offset(x + i * 12f * escala, y),
        )
    }
}
