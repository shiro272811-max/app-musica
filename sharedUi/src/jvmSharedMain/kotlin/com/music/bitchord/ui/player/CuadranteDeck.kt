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
    BlancoCuadrante(ZonaCuadrante.FAVORITO, 250f, 1847f, 62f),
    BlancoCuadrante(ZonaCuadrante.COLA, 397f, 1847f, 56f),
    BlancoCuadrante(ZonaCuadrante.PLAY, 537f, 1847f, 74f),
    BlancoCuadrante(ZonaCuadrante.LETRA, 722f, 1847f, 62f),
    BlancoCuadrante(ZonaCuadrante.ALEATORIO, 840f, 1847f, 60f),
    BlancoCuadrante(ZonaCuadrante.MENU, 957f, 1847f, 56f),
    BlancoCuadrante(ZonaCuadrante.ANTERIOR, 312f, 2210f, 62f),
    BlancoCuadrante(ZonaCuadrante.SIGUIENTE, 762f, 2210f, 62f),
    BlancoCuadrante(ZonaCuadrante.SALIDA, 84f, 240f, 62f),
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
                val t = ((ang - 180f) / 180f).coerceIn(0f, 1f)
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

            // 5) El cuadrante: el anillo de marcas. El centro cae fuera de la
            // pantalla, como en la lamina que el aprobo, y solo se ve el arco
            // de arriba con las marcas largas cada cinco cortas.
            val avance = progreso.coerceIn(0f, 1f)
            for (i in 0..60) {
                val ang = 180f + i * 3f
                val a = ang * PI.toFloat() / 180f
                val larga = i % 5 == 0
                val r1 = px(ARCO_R)
                val r2 = px(ARCO_R - if (larga) 104f else 56f)
                drawLine(
                    color = if (larga) Color(0xFFE8E5EA) else Color(0xFF8A868C),
                    start = Offset(px(ARCO_CX) + r1 * cos(a), px(ARCO_CY) + r1 * sin(a)),
                    end = Offset(px(ARCO_CX) + r2 * cos(a), px(ARCO_CY) + r2 * sin(a)),
                    strokeWidth = if (larga) px(5f) else px(3f),
                )
            }
            // Las agujas finas que separan los tramos y suben hasta la fila de
            // teclas, para que la fila se lea como parte del cuadrante.
            for (i in 0..12) {
                val a = (180f + i * 15f) * PI.toFloat() / 180f
                drawLine(
                    color = Color(0xFF3A363C),
                    start = Offset(px(ARCO_CX) + px(ARCO_R - 104f) * cos(a), px(ARCO_CY) + px(ARCO_R - 104f) * sin(a)),
                    end = Offset(px(ARCO_CX) + px(ARCO_R + 78f) * cos(a), px(ARCO_CY) + px(ARCO_R + 78f) * sin(a)),
                    strokeWidth = px(2f),
                )
            }

            // 6) La aguja roja: marca por donde va la cancion, con su punto en
            // la punta de adentro. Nace a la izquierda y barre hasta la derecha.
            val aAguja = (180f + 180f * avance) * PI.toFloat() / 180f
            val rAfuera = px(ARCO_R - 150f)
            val rAdentro = px(ARCO_R - 270f)
            drawLine(
                color = ACENTO,
                start = Offset(px(ARCO_CX) + rAfuera * cos(aAguja), px(ARCO_CY) + rAfuera * sin(aAguja)),
                end = Offset(px(ARCO_CX) + rAdentro * cos(aAguja), px(ARCO_CY) + rAdentro * sin(aAguja)),
                strokeWidth = px(7f),
            )
            drawCircle(
                color = ACENTO,
                radius = px(17f),
                center = Offset(px(ARCO_CX) + rAdentro * cos(aAguja), px(ARCO_CY) + rAdentro * sin(aAguja)),
            )

            // 7) La fila de teclas, encima del anillo, en el orden de la lamina:
            // corazon, cola, play, letra, repetir y menu.
            corazon(px(250f), px(1847f), escala, favorito)
            texto(medidor, cola, px(397f) - 30f * escala, px(1847f) - 20f * escala, 34f * escala, TEXTO)
            drawRoundRect(
                color = Color(0xFFE8E5EA),
                topLeft = Offset(px(537f - 54f), px(1847f - 50f)),
                size = Size(px(108f), px(100f)),
                cornerRadius = CornerRadius(px(10f), px(10f)),
                style = Stroke(width = px(3f)),
            )
            play(px(537f), px(1847f), escala, playing)
            letra(px(722f), px(1847f), escala)
            aleatorio(px(840f), px(1847f), escala, aleatorio)
            puntosSuspensivos(px(957f), px(1847f), escala)

            // 8) Los tiempos y el anterior/siguiente, dentro del cuadrante.
            texto(medidor, transcurrido, px(540f) - 60f * escala, px(2172f), 44f * escala, TEXTO, negrita = true)
            texto(medidor, restante, px(540f) - 40f * escala, px(2238f), 28f * escala, TEXTO_SUAVE)
            circulo(px(312f), px(2210f), px(58f))
            anterior(px(312f), px(2210f), escala)
            circulo(px(762f), px(2210f), px(58f))
            siguiente(px(762f), px(2210f), escala)

            // La salida y el cast, arriba, como en la lamina.
            cast(px(996f), px(228f), escala)
        }
    }
}

private const val ARCO_CX = 540f
private const val ARCO_CY = 2875f
private const val ARCO_R = 960f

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
/** La tecla de la letra: una burbuja con dos renglones dentro. */
private fun DrawScope.letra(x: Float, y: Float, escala: Float, activo: Boolean = false) {
    val color = if (activo) ACENTO else Color(0xFFF2F0F3)
    val w = 32f * escala
    val h = 26f * escala
    drawRoundRect(
        color = color,
        topLeft = Offset(x - w, y - h),
        size = Size(w * 2f, h * 1.5f),
        cornerRadius = CornerRadius(8f * escala, 8f * escala),
        style = Stroke(width = 3.2f * escala),
    )
    val pico = Path().apply {
        moveTo(x - w * 0.42f, y + h * 0.5f)
        lineTo(x - w * 0.30f, y + h * 0.95f)
        lineTo(x - w * 0.02f, y + h * 0.5f)
    }
    drawPath(pico, color, style = Stroke(width = 3.2f * escala))
    drawLine(color, Offset(x - w * 0.60f, y - h * 0.42f), Offset(x + w * 0.60f, y - h * 0.42f), strokeWidth = 3.2f * escala)
    drawLine(color, Offset(x - w * 0.60f, y - h * 0.02f), Offset(x + w * 0.18f, y - h * 0.02f), strokeWidth = 3.2f * escala)
}

private fun DrawScope.puntosSuspensivos(x: Float, y: Float, escala: Float) {
    for (i in -1..1) {
        drawCircle(
            color = Color(0xFFF2F0F3),
            radius = 3.4f * escala,
            center = Offset(x + i * 12f * escala, y),
        )
    }
}
