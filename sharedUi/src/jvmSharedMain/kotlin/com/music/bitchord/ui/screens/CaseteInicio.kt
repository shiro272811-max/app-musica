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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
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
import kotlin.math.roundToInt

/**
 * El tema Casete: la pantalla de Inicio, calcada de la lamina aprobada.
 *
 * El fondo (papel, las tres bandejas de madera, la fila de teclas y el pie) es
 * una foto sola: `assets/turntable/casete-inicio.webp`, sacada de las mismas
 * piezas que su referencia. Encima se dibuja solo lo que cambia: los titulos,
 * las portadas de verdad, los lomos de los casetes y la fila de lo ultimo
 * escuchado. Nada de texto viene dentro de la foto.
 *
 * Todo se mide en un marco fijo de 1080 x 2340 y se escala al ancho real, asi
 * las posiciones son las de la lamina en cualquier telefono.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

private val TINTA = Color(0xFF1A1816)
private val GRIS = Color(0xFF605B54)
private val REGLA = Color(0xFFC4BCAE)
private val PAPEL_ETIQUETA = Color(0xFFECE5D5)
private val BORDE_ETIQUETA = Color(0xFFA8A092)
/** El pie claro del estuche, y la tinta que se imprime en el. */
private val PIE_CAJA_TEXTO_FONDO = Color(0xFFF6F1E6)
private val TINTA_ESTUCHE = Color(0xFF1C1814)

/** Un estante: portadas con su etiqueta impresa debajo. */
data class CaseteArte(
    val titulo: String,
    val subtitulo: String = "",
    val arte: ImageBitmap? = null,
)

/** Un casete del estante de mezclas: el lomo con su nombre escrito. */
data class CaseteCinta(
    val nombre: String,
    val codigo: String = "",
    val minutos: String = "",
    val lomo: Color = Color(0xFFE2C478),
    val papel: Color = Color(0xFFEEE8D8),
)

/** Los cuatro lomos de la lamina aprobada, para cuando no hay datos. */
private val CINTAS_DE_LA_LAMINA = listOf(
    CaseteCinta("80s Pop Favorites", "C-90", "45 min", Color(0xFFE2C478), Color(0xFFEEE8D8)),
    CaseteCinta("Summer Road Trip Mix", "", "", Color(0xFFD27870), Color(0xFFEEE8D8)),
    CaseteCinta("Late Night Synth", "", "", Color(0xFF46403A), Color(0xFF242220)),
    CaseteCinta("Disco Classics Vol. 1", "", "", Color(0xFFC83C3C), Color(0xFFEEE8D8)),
)

@Composable
fun CaseteInicio(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    saludo: String = "BUENOS DÍAS",
    saludoIngles: String = "GOOD MORNING",
    avatar: ImageBitmap? = null,
    filtro: String = "ALL",
    estante1: List<CaseteArte> = emptyList(),
    cintas: List<CaseteCinta> = CINTAS_DE_LA_LAMINA,
    estante3: List<CaseteArte> = emptyList(),
    reciente: String = "",
    recienteTiempo: String = "",
    volumen: Float = 0.5f,
    onVolumen: (Float) -> Unit = {},
    onFiltro: (String) -> Unit = {},
    onSaludo: () -> Unit = {},
    onBuscar: () -> Unit = {},
    onRebobinar: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onAvanzar: () -> Unit = {},
    onReciente: () -> Unit = {},
    onPortada: (Int) -> Unit = {},
    onAlbum: (Int) -> Unit = {},
) {
    val medidor = rememberTextMeasurer()

    // Zonas que responden a un toque, en pixeles del marco.
    val filtros = listOf("ALL", "SONGS", "ALBUMS", "MIXTAPES")

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures { punto ->
                val e = size.width / MARCO_ANCHO
                val x = punto.x / e
                val y = punto.y / e
                // Las portadas: cada estuche abre lo que muestra.
                val i1 = indicePortada(x, y, 175f, 604f, 214f, 266f, 258f, estante1.size)
                if (i1 >= 0) { onPortada(i1); return@detectTapGestures }
                val i3 = indicePortada(x, y, 104f, 1376f, 206f, 148f, 222f, estante3.size)
                if (i3 >= 0) { onAlbum(i3); return@detectTapGestures }
                when {
                    y in 180f..270f && x in 880f..1070f -> onBuscar()
                    y in 190f..310f && x < 880f -> onSaludo()
                    y in 386f..456f -> {
                        var cx = 60f
                        var elegido: String? = null
                        for (t in filtros) {
                            val wt = 27f * 0.62f * t.length + 46f
                            if (x in cx..(cx + wt)) { elegido = t; break }
                            cx += wt + 18f
                        }
                        elegido?.let(onFiltro)
                    }
                    y in 1827f..2039f -> when {
                        x < 300f -> onRebobinar()
                        x < 600f -> onPlayPause()
                        else -> onAvanzar()
                    }
                    y in 1708f..1760f -> onReciente()
                    y in 2160f..2250f && x in 450f..620f -> {
                        val t = ((x - 462f) / (608f - 462f)).coerceIn(0f, 1f)
                        onVolumen(t)
                    }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val e = size.width / MARCO_ANCHO
            fun px(v: Float) = v * e

            // El labio delantero del cajon: la madera que pasa por delante del
            // pie de las caratulas. Se copia de la foto, del mismo cajon, para
            // que la veta sea la de su madera y no un rectangulo de color.
            fun labio(x0: Float, x1: Float, arriba: Float, alto: Float, srcArriba: Float, srcAlto: Float) {
                if (base == null) return
                val ancho = px(x1 - x0)
                // La sombra corta que el labio le hace a lo que tiene detras.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0f), Color.Black.copy(alpha = 0.34f)),
                        startY = px(arriba - 12f),
                        endY = px(arriba),
                    ),
                    topLeft = Offset(px(x0), px(arriba - 12f)),
                    size = Size(ancho, px(12f)),
                )
                drawImage(
                    image = base,
                    srcOffset = IntOffset(px(x0 + 6f).roundToInt(), px(srcArriba).roundToInt()),
                    srcSize = IntSize(px(x1 - x0 - 12f).roundToInt(), px(srcAlto).roundToInt()),
                    dstOffset = IntOffset(px(x0).roundToInt(), px(arriba).roundToInt()),
                    dstSize = IntSize(ancho.roundToInt(), px(alto).roundToInt()),
                    filterQuality = FilterQuality.High,
                )
                // El filo de arriba, donde la luz le pega al canto.
                drawRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(px(x0), px(arriba)),
                    size = Size(ancho, px(2f)),
                )
            }

            // 1) El papel, la madera y las teclas: una sola foto.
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

            // 2) Cabecera.
            texto(medidor, "CASSETTE PLAYER // HOME", px(60f), px(247f), 41f * e, TINTA, espaciado = 0.6f * e)
            texto(medidor, saludoIngles + "  •  " + saludo, px(60f), px(297f), 28f * e, GRIS, espaciado = 2.2f * e)

            // El avatar con sus iniciales y la lupa, dibujados: son de la app,
            // no del papel.
            drawCircle(Color(0xFF3E3228), radius = px(50f), center = Offset(px(872f), px(250f)))
            drawCircle(
                Color(0xFF7A6E60),
                radius = px(50f),
                center = Offset(px(872f), px(250f)),
                style = Stroke(width = px(3f)),
            )
            if (avatar != null) {
                // Su foto, recortada al circulo del avatar.
                val lado = px(100f)
                val cx0 = px(872f) - lado / 2f
                val cy0 = px(250f) - lado / 2f
                val forma = androidx.compose.ui.graphics.Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(cx0, cy0, cx0 + lado, cy0 + lado))
                }
                clipPath(forma) {
                    drawImage(
                        image = avatar,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(avatar.width, avatar.height),
                        dstOffset = IntOffset(cx0.roundToInt(), cy0.roundToInt()),
                        dstSize = IntSize(lado.roundToInt(), lado.roundToInt()),
                        filterQuality = FilterQuality.High,
                    )
                }
            } else {
                texto(medidor, "SG", px(872f), px(264f), 34f * e, Color(0xFFEEE8DC), centrado = true, negrita = true)
            }
            drawCircle(
                TINTA,
                radius = px(22f),
                center = Offset(px(1021f), px(236f)),
                style = Stroke(width = px(5f)),
            )
            drawLine(
                TINTA,
                Offset(px(1034f), px(249f)),
                Offset(px(1054f), px(269f)),
                strokeWidth = px(6f),
            )

            // 3) Las pastillas de filtro.
            var x = px(60f)
            for (t in filtros) {
                val wt = (27f * 0.62f * t.length + 46f) * e
                val alto = px(70f)
                val activo = t == filtro
                if (activo) {
                    drawRoundRect(
                        color = TINTA,
                        topLeft = Offset(x, px(386f)),
                        size = Size(wt, alto),
                        cornerRadius = CornerRadius(alto / 2f),
                    )
                } else {
                    drawRoundRect(
                        color = Color(0xFF7E766C),
                        topLeft = Offset(x, px(386f)),
                        size = Size(wt, alto),
                        cornerRadius = CornerRadius(alto / 2f),
                        style = Stroke(width = px(3f)),
                    )
                }
                texto(
                    medidor,
                    t,
                    x + wt / 2f,
                    px(456f) - px(10f),
                    27f * e,
                    if (activo) Color(0xFFF3EDDD) else TINTA,
                    centrado = true,
                    condensada = true,
                )
                x += wt + px(18f)
            }

            // 4) Estante 1: lo mas escuchado.
            tituloQueCabe(medidor, "MOST PLAYED  •  LO MÁS ESCUCHADO", px(60f), px(528f), 29f * e, px(961f))
            estante(
                medidor = medidor,
                piezas = estante1,
                x0 = 175f,
                y0 = 604f,
                ancho = 214f,
                alto = 266f,
                separacion = 44f,
                e = e,
                conFranja = true,
                conPie = true,
            )
            labio(100f, 980f, 880f, 30f, 936f, 16f)

            // 5) Estante 2: los casetes.
            tituloQueCabe(medidor, "YOUR MIXTAPES & PLAYLISTS  •  MIS CASETES", px(60f), px(1032f), 29f * e, px(961f))
            val lista = if (cintas.isEmpty()) CINTAS_DE_LA_LAMINA else cintas.take(4)
            for ((i, c) in lista.withIndex()) {
                val r = i / 2
                val col = i % 2
                val sx = px(97f + col * 452f)
                val sy = px(1080f + r * 69f)
                val sw = px(434f)
                val sh = px(63f)
                drawRect(c.papel, topLeft = Offset(sx, sy), size = Size(sw, sh))
                drawRect(c.lomo, topLeft = Offset(sx, sy), size = Size(px(26f), sh))
                drawRect(c.lomo, topLeft = Offset(sx + sw - px(26f), sy), size = Size(px(26f), sh))
                drawRect(
                    BORDE_ETIQUETA,
                    topLeft = Offset(sx, sy),
                    size = Size(sw, sh),
                    style = Stroke(width = px(1.5f)),
                )
                val tintaCinta = if (c.papel.red > 0.5f) Color(0xFF1C1814) else Color(0xFFECE6DA)
                texto(medidor, c.nombre, sx + sw / 2f, sy + sh / 2f + px(9f), sh * 0.42f, tintaCinta, centrado = true, italica = true)
                if (c.codigo.isNotBlank()) {
                    texto(medidor, c.codigo, sx + sw - px(40f), sy + sh / 2f + px(2f), sh * 0.30f, tintaCinta, derecha = true, mono = true)
                    texto(medidor, c.minutos, sx + sw - px(40f), sy + sh / 2f + px(18f), sh * 0.24f, tintaCinta, derecha = true, mono = true)
                }
            }

            labio(100f, 980f, 1205f, 20f, 1244f, 9f)

            // 6) Estante 3: albumes destacados.
            tituloQueCabe(medidor, "TOP ALBUMS  •  ÁLBUMES DESTACADOS", px(60f), px(1323f), 29f * e, px(961f))
            estante(
                medidor = medidor,
                piezas = estante3,
                x0 = 104f,
                y0 = 1376f,
                ancho = 206f,
                alto = 148f,
                separacion = 16f,
                e = e,
                conFranja = false,
                conPie = false,
            )
            labio(100f, 980f, 1530f, 30f, 1574f, 18f)

            // 7) Lo ultimo escuchado, en una pastilla con sus dos ruedecillas.
            tituloQueCabe(medidor, "RECENTLY PLAYED  •  REPRODUCIDOS RECIENTEMENTE", px(60f), px(1673f), 29f * e, px(961f))
            drawRoundRect(
                color = Color(0xFF968F86),
                topLeft = Offset(px(60f), px(1708f)),
                size = Size(px(961f), px(52f)),
                cornerRadius = CornerRadius(px(26f)),
                style = Stroke(width = px(3f)),
            )
            texto(medidor, "01", px(94f), px(1744f), 26f * e, GRIS, mono = true)
            texto(medidor, "•", px(140f), px(1744f), 26f * e, GRIS, mono = true)
            val suena = if (recienteTiempo.isBlank()) "" else "  •  Playing " + recienteTiempo
            etiquetaQueCabe(
                medidor,
                reciente + suena,
                px(172f),
                px(1744f),
                28f * e,
                px(620f),
            )
            for (k in 0..1) {
                val kx = px(835f + k * 46f)
                val ky = px(1734f)
                drawCircle(Color(0xFF58544E), radius = px(15f), center = Offset(kx, ky))
                drawCircle(Color(0xFF78746E), radius = px(9f), center = Offset(kx, ky))
            }
            // El chevron de la derecha, como en su maqueta.
            val chevron = androidx.compose.ui.graphics.Path().apply {
                moveTo(px(968f), px(1722f))
                lineTo(px(984f), px(1734f))
                lineTo(px(968f), px(1746f))
            }
            drawPath(chevron, TINTA, style = Stroke(width = px(3f)))

            // 7b) El pie: el altavoz con sus ondas y el control de volumen, que
            // mueve el volumen de verdad.
            val altavoz = androidx.compose.ui.graphics.Path().apply {
                moveTo(px(372f), px(2196f))
                lineTo(px(392f), px(2196f))
                lineTo(px(416f), px(2178f))
                lineTo(px(416f), px(2226f))
                lineTo(px(392f), px(2208f))
                lineTo(px(372f), px(2208f))
                close()
            }
            drawPath(altavoz, TINTA)
            // La rejilla estriada que trae la foto no esta en su maqueta: se
            // tapa con el papel y quedan el altavoz y la linea, como el la dibujo.
            // El papel de la foto es 0xFFF0EBDF ahi abajo: se tapa con ese
            // mismo color, hasta el borde, para que no quede un parche.
            drawRect(
                color = Color(0xFFF0EBDF),
                topLeft = Offset(px(626f), px(2155f)),
                size = Size(px(186f), px(110f)),
            )
            drawPath(altavoz, TINTA)
            // La pista y su mando.
            val pistaX0 = px(462f)
            // La pista termina antes del parche del pie: si no, con el volumen
            // al tope el punto quedaba medio tapado por el papel.
            val pistaX1 = px(592f)
            drawRoundRect(
                color = Color(0xFF9A9288),
                topLeft = Offset(pistaX0, px(2199f)),
                size = Size(pistaX1 - pistaX0, px(6f)),
                cornerRadius = CornerRadius(px(3f)),
            )
            val mandoX = pistaX0 + (pistaX1 - pistaX0) * volumen.coerceIn(0f, 1f)
            drawRoundRect(
                color = TINTA,
                topLeft = Offset(mandoX - px(9f), px(2190f)),
                size = Size(px(18f), px(24f)),
                cornerRadius = CornerRadius(px(9f)),
            )

            // 8) Los rotulos de las teclas.
            for ((txt, xx) in listOf(
                "RECORD" to 226.6f,
                "REWIND" to 516.3f,
                "PLAY / PAUSE" to 715.1f,
                "FAST FORWARD" to 913.2f,
            )) {
                texto(medidor, txt, px(xx), px(2091f), 22f * e, TINTA, centrado = true)
            }

            // La regla de la cabecera, si la foto no la trae.
            if (base == null) {
                drawLine(REGLA, Offset(px(60f), px(318f)), Offset(px(1021f), px(318f)), strokeWidth = px(2f))
            }
        }
    }
}

/**
 * Que portada se toco. Devuelve -1 si el dedo cayo entre dos o fuera del
 * estante. Las cuentas van en pixeles del marco, igual que el dibujo.
 */
private fun indicePortada(
    x: Float,
    y: Float,
    x0: Float,
    y0: Float,
    ancho: Float,
    alto: Float,
    paso: Float,
    cuantas: Int,
): Int {
    if (cuantas <= 0) return -1
    if (y < y0 || y > y0 + alto) return -1
    if (x < x0) return -1
    val i = ((x - x0) / paso).toInt()
    if (i < 0 || i >= cuantas) return -1
    if (x > x0 + i * paso + ancho) return -1
    return i
}

/**
 * Un estante de portadas. Las portadas son las de verdad: si no hay arte, el
 * hueco queda con un relleno neutro, nunca con una imagen inventada.
 *
 * Con [conFranja] cada estuche lleva la franja oscura sobre la caratula con el
 * nombre a la izquierda y la pastilla PLAY a la derecha, y el pie claro debajo
 * con "titulo • artista", como en la maqueta.
 */
private fun DrawScope.estante(
    medidor: TextMeasurer,
    piezas: List<CaseteArte>,
    x0: Float,
    y0: Float,
    ancho: Float,
    alto: Float,
    separacion: Float,
    e: Float,
    conFranja: Boolean,
    conPie: Boolean,
) {
    for ((i, p) in piezas.withIndex()) {
        val cx = (x0 + i * (ancho + separacion)) * e
        val cy = y0 * e
        val w = ancho * e
        val h = alto * e
        portadaCasete(cx, cy, w, h, p.arte, e, conFranja = conFranja)

        if (conFranja) {
            val m = margenEstuche(w)
            val pie = pieEstuche(h)
            val fr = franjaEstuche(h)
            val ax = cx + m
            val aw = w - m * 2f
            val ah = h - m * 2f - pie
            val frAbajo = cy + m + ah
            val frArriba = frAbajo - fr

            // La pastilla PLAY, a la derecha y dentro de la franja.
            val ph = fr * 0.58f
            val pw = w * 0.26f
            val px0 = ax + aw - pw - w * 0.028f
            val py0 = frArriba + (fr - ph) / 2f
            drawRoundRect(
                color = PIE_CAJA_TEXTO_FONDO,
                topLeft = Offset(px0, py0),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(ph / 2f),
            )
            val tri = ph * 0.34f
            val triangulo = androidx.compose.ui.graphics.Path().apply {
                moveTo(px0 + ph * 0.30f, py0 + (ph - tri) / 2f)
                lineTo(px0 + ph * 0.30f, py0 + (ph + tri) / 2f)
                lineTo(px0 + ph * 0.30f + tri * 0.9f, py0 + ph / 2f)
                close()
            }
            drawPath(triangulo, TINTA_ESTUCHE)
            texto(
                medidor,
                "PLAY",
                px0 + ph * 0.30f + tri * 0.9f + ph * 0.22f,
                py0 + ph / 2f + (ph * 0.30f) * 0.36f,
                ph * 0.42f,
                TINTA_ESTUCHE,
            )

            // El nombre, adentro de la franja, a la izquierda.
            val tamNombre = fr * 0.38f
            val anchoNombre = px0 - (ax + w * 0.032f) - w * 0.02f
            val (nombre, tamN) = ajustar(medidor, p.titulo, tamNombre, anchoNombre)
            texto(
                medidor,
                nombre,
                ax + w * 0.032f,
                frArriba + fr / 2f + tamN * 0.36f,
                tamN,
                Color(0xFFF4EEE2),
            )
        }

        if (!conPie) continue
        // "titulo • artista", centrado en el pie claro del estuche.
        val m2 = margenEstuche(w)
        val pie2 = pieEstuche(h)
        val linea = if (p.subtitulo.isBlank()) p.titulo else p.titulo + " • " + p.subtitulo
        val tamPie = pie2 * 0.34f
        val (rotulo, tamP) = ajustar(medidor, linea, tamPie, w - m2 * 2f - w * 0.03f)
        texto(
            medidor,
            rotulo,
            cx + w / 2f,
            cy + h - m2 - pie2 / 2f + tamP * 0.36f,
            tamP,
            TINTA_ESTUCHE,
            centrado = true,
        )
    }
}

/**
 * Un texto en el marco de 1080. [y] es la linea base, como en la lamina; el
 * alto de la caja se estima a partir del tamano para que caiga donde cae alli.
 */
private fun DrawScope.texto(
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
    condensada: Boolean = false,
) {
    if (txt.isEmpty()) return
    val estilo = TextStyle(
        color = color,
        fontSize = (tam / density).sp,
        fontWeight = if (negrita || condensada) FontWeight.Bold else FontWeight.Normal,
        fontFamily = when {
            mono -> FontFamily.Monospace
            else -> FontFamily.SansSerif
        },
        fontStyle = if (italica) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        letterSpacing = (espaciado / density).sp,
    )
    val trazado = medidor.measure(txt, estilo)
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    // 0.78 del tamano es, en la practica, de la linea base al borde de arriba
    // de una linea de mayusculas; sirve para caer donde caen los rotulos.
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/** Un estilo para medir, sin dibujar. */
private fun Density.estiloMedida(tam: Float, color: Color, negrita: Boolean = false, condensada: Boolean = false) = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
    fontWeight = if (negrita || condensada) FontWeight.Bold else FontWeight.Normal,
    fontFamily = FontFamily.SansSerif,
)

/**
 * El texto encogido hasta caber en [ancho], con puntos si hace falta, y el
 * tamano con el que se dibuja. Nunca baja de un minimo legible.
 */
private fun Density.ajustar(
    medidor: TextMeasurer,
    txt: String,
    tam: Float,
    ancho: Float,
    minimo: Float = 13f,
): Pair<String, Float> {
    var t = tam
    var s = txt
    while (t > minimo && medidor.measure(s, estiloMedida(t, Color.Black)).size.width > ancho) {
        t -= tam * 0.03f
    }
    if (medidor.measure(s, estiloMedida(t, Color.Black)).size.width <= ancho) return txt to t
    while (s.length > 3 && medidor.measure(s + "\u2026", estiloMedida(t, Color.Black)).size.width > ancho) {
        s = s.dropLast(1)
    }
    // Se corta en el ultimo espacio, no en mitad de una palabra.
    val corte = s.lastIndexOf(' ')
    if (corte > 3) s = s.substring(0, corte)
    return (s.trimEnd() + "\u2026") to t
}

/** Un titulo de seccion que se encoge hasta caber en [ancho]. */
private fun DrawScope.tituloQueCabe(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    ancho: Float,
) {
    var t = tam
    while (t > tam * 0.6f && medidor.measure(txt, estiloMedida(t, TINTA)).size.width > ancho) {
        t -= tam * 0.02f
    }
    // Sin condensar y con aire entre letras: en su maqueta los encabezados son
    // mas livianos que los nuestros.
    texto(medidor, txt, x, y, t, TINTA, espaciado = 1.6f * t / 30f)
}

/** La etiqueta impresa bajo una portada: cabe o se corta con puntos. */
private fun DrawScope.etiquetaQueCabe(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    ancho: Float,
) {
    var t = tam
    var texto = txt
    // Nunca por debajo de 14 px de 1080: una etiqueta que no se lee no sirve
    // aunque quepa. Lo que sobre se corta con puntos.
    while (t > 14f && medidor.measure(texto, estiloMedida(t, Color(0xFF2C2620))).size.width > ancho) {
        t -= tam * 0.03f
    }
    while (texto.length > 3 && medidor.measure(texto + "…", estiloMedida(t, Color(0xFF2C2620))).size.width > ancho) {
        texto = texto.dropLast(1)
    }
    texto(medidor, if (texto == txt) txt else texto + "…", x, y, t, Color(0xFF2C2620))
}
