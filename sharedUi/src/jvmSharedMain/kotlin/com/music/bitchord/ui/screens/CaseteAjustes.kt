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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * El tema Casete: Configuración, la hoja de tarjetas.
 *
 * La base (`assets/turntable/casete-ajustes.webp`) es el papel con el pie del
 * equipo: las teclas, la regla, el volumen y el jack. Encima se dibujan la
 * cabecera, la chapa del usuario, las cuatro tarjetas con sus filas y los
 * controles: selectores, la llave ON/OFF, el deslizador de laton, los dos
 * vumetros, el segmentado y las flechas.
 *
 * Medidas en el marco de 1080 x 2340.
 */
private const val MARCO_ANCHO = 1080f
private const val MARCO_ALTO = 2340f

private const val MARGEN = 60f
private const val ANCHO_UTIL = 960f
private const val CABECERA_ALTO = 62f

private val TINTA = Color(0xFF1A1816)
private val GRIS = Color(0xFF6A6459)
private val REGLA = Color(0xFF96918A)
private val PAPEL_TARJETA = Color(0xFFF4EEE1)
private val PAPEL_CABECERA = Color(0xFFE7DDC6)
private val BORDE = Color(0xFFD6CBB2)
private val LATON = Color(0xFFB79A5E)
private val LATON_OSCURO = Color(0xFF8A7134)
private val ACTIVO = Color(0xFF57503F)
private val INACTIVO = Color(0xFFEDE6D4)

@Composable
fun CaseteAjustes(
    modifier: Modifier = Modifier,
    base: ImageBitmap? = null,
    usuario: String = "USUARIO ANALÓGICO • TAPE ENTHUSIAST",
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

            // 1) Cabecera.
            textoAjuste(
                medidor, "CASSETTE PLAYER // CONFIGURACIÓN",
                px(60f), px(160f), px(33f), TINTA, negrita = true, espaciado = px(1.4f),
            )
            engranajeAjuste(px(986f), px(150f), px(17f), px(2.6f))
            drawLine(REGLA, Offset(px(60f), px(196f)), Offset(px(1020f), px(196f)), strokeWidth = px(2f))

            // 2) La chapa del usuario.
            chapa(px(60f), px(206f), px(960f), px(80f))
            textoAjuste(
                medidor, usuario, px(540f), px(258f), px(26f), TINTA,
                centrado = true, negrita = true, espaciado = px(1.6f),
            )

            // 3) Las cuatro tarjetas.
            val audioY0 = 306f
            val audioY1 = 900f
            tarjeta(px(MARGEN), px(audioY0), px(ANCHO_UTIL), px(audioY1 - audioY0))
            cabeceraTarjeta(medidor, "AJUSTES DE AUDIO // TAPE DECK", px(MARGEN), px(audioY0), px(ANCHO_UTIL))

            var fy = audioY0 + CABECERA_ALTO
            filaTitulo(medidor, "Tipo de Cinta / Bias", null, px(84f), px(fy + 44f))
            selectorTriple(
                medidor, px(84f), px(fy + 58f), px(912f), px(88f),
                listOf("Normal Fe I", "Chrome CrO2", "Metal Type IV"), 0,
            )
            separador(px(84f), px(996f), px(fy + 156f))

            fy += 133f
            filaTitulo(medidor, "Reducción de Ruido", "Dolby B / C", px(84f), px(fy + 44f))
            llave(medidor, px(770f), px(fy + 40f), px(200f), px(44f), encendida = true)
            separador(px(84f), px(996f), px(fy + 106f))

            fy += 133f
            filaTitulo(medidor, "Efecto de Siseo & Motor", "Tape Hiss & Flutter)", px(84f), px(fy + 44f))
            deslizador(px(660f), px(fy + 62f), px(320f), 0.62f)
            separador(px(84f), px(996f), px(fy + 106f))

            fy += 133f
            filaTitulo(medidor, "Ecualizador Gráfico", "Graphic EQ setup", px(84f), px(fy + 44f))
            vumetro(px(700f), px(fy + 44f), px(140f), px(64f), 0.55f)
            vumetro(px(856f), px(fy + 44f), px(140f), px(64f), 0.72f)

            // Estilo y diseño.
            val estiloY0 = 920f
            val estiloY1 = 1250f
            tarjeta(px(MARGEN), px(estiloY0), px(ANCHO_UTIL), px(estiloY1 - estiloY0))
            cabeceraTarjeta(medidor, "ESTILO & DISEÑO // CASSETTE SKIN", px(MARGEN), px(estiloY0), px(ANCHO_UTIL))
            filaTitulo(medidor, "Diseño de Carátula / J-Cards", null, px(84f), px(estiloY0 + 62f + 40f))
            selectorTriple(
                medidor, px(84f), px(estiloY0 + 62f + 52f), px(912f), px(88f),
                listOf("Clásica", "Vintage", "Moderna"), 0,
            )
            separador(px(84f), px(996f), px(estiloY0 + 62f + 148f))
            filaTitulo(medidor, "Material del Estuche", null, px(84f), px(estiloY0 + 62f + 190f))
            selectorTriple(
                medidor, px(84f), px(estiloY0 + 62f + 202f), px(912f), px(88f),
                listOf("Madera", "Plástico Ahumado", "Metal"), 0,
            )

            // Almacenamiento y descargas.
            val almaY0 = 1270f
            val almaY1 = 1520f
            tarjeta(px(MARGEN), px(almaY0), px(ANCHO_UTIL), px(almaY1 - almaY0))
            cabeceraTarjeta(medidor, "ALMACENAMIENTO & DESCARGAS", px(MARGEN), px(almaY0), px(ANCHO_UTIL))
            filaTitulo(medidor, "Calidad de Grabación", "Analog Rip)", px(84f), px(almaY0 + 62f + 40f))
            segmentado(
                medidor, px(84f), px(almaY0 + 62f + 52f), px(700f), px(52f),
                listOf("Hi-Fi 320kbps", "Tape Warmth"), 0,
            )
            flecha(px(986f), px(almaY0 + 62f + 62f))
            separador(px(84f), px(996f), px(almaY0 + 62f + 120f))
            filaTitulo(medidor, "Uso de Memoria", "Espacio en cinta", px(84f), px(almaY0 + 62f + 166f))
            flecha(px(986f), px(almaY0 + 62f + 176f))

            // Sistema y cuenta.
            val sistY0 = 1540f
            val sistY1 = 1760f
            tarjeta(px(MARGEN), px(sistY0), px(ANCHO_UTIL), px(sistY1 - sistY0))
            cabeceraTarjeta(medidor, "SISTEMA & CUENTA", px(MARGEN), px(sistY0), px(ANCHO_UTIL))
            filaTitulo(medidor, "Suscripción Premium", "Tape Club", px(84f), px(sistY0 + 62f + 44f))
            flecha(px(986f), px(sistY0 + 62f + 54f))
            separador(px(84f), px(996f), px(sistY0 + 62f + 100f))
            filaTitulo(medidor, "Acerca de / Licencias", null, px(84f), px(sistY0 + 62f + 150f))
            flecha(px(986f), px(sistY0 + 62f + 160f))

            // 4) Los rotulos de las teclas.
            for ((txt, xx) in listOf(
                "RECORD" to 246.6f,
                "REWIND" to 509.1f,
                "PLAY / PAUSE" to 689.2f,
                "FAST FORWARD" to 868.7f,
            )) {
                textoAjuste(medidor, txt, px(xx), px(2070f), px(21f), TINTA, centrado = true)
            }
            drawLine(REGLA, Offset(px(92f), px(2105f)), Offset(px(1006f), px(2105f)), strokeWidth = px(2f))
        }
    }
}

/** El engranaje de la cabecera. */
private fun DrawScope.engranajeAjuste(cx: Float, cy: Float, r: Float, grosor: Float) {
    val col = TINTA
    drawCircle(col, r * 0.52f, Offset(cx, cy), style = Stroke(width = grosor))
    for (i in 0 until 8) {
        val a = (i * 45f) * (Math.PI.toFloat() / 180f)
        drawLine(
            col,
            Offset(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.62f),
            Offset(cx + cos(a) * r, cy + sin(a) * r),
            strokeWidth = grosor * 1.6f,
        )
    }
}

/** La chapa de laton con su papel adentro. */
private fun DrawScope.chapa(x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(LATON, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h * 0.14f))
    drawRoundRect(
        LATON_OSCURO, topLeft = Offset(x, y), size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.14f), style = Stroke(width = h * 0.05f),
    )
    drawRoundRect(
        Color(0xFFF0E7D2),
        topLeft = Offset(x + w * 0.012f, y + h * 0.11f),
        size = Size(w * 0.976f, h * 0.78f),
        cornerRadius = CornerRadius(h * 0.08f),
    )
    drawRoundRect(
        Color(0xFFB7A276),
        topLeft = Offset(x + w * 0.012f, y + h * 0.11f),
        size = Size(w * 0.976f, h * 0.78f),
        cornerRadius = CornerRadius(h * 0.08f), style = Stroke(width = h * 0.025f),
    )
}

/** Una tarjeta de papel. */
private fun DrawScope.tarjeta(x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(PAPEL_TARJETA, topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h * 0.03f))
    drawRoundRect(
        BORDE, topLeft = Offset(x, y), size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.03f), style = Stroke(width = 2f),
    )
}

/** La franja de arriba de cada tarjeta, con su rotulo. */
private fun DrawScope.cabeceraTarjeta(
    medidor: TextMeasurer,
    titulo: String,
    x: Float,
    y: Float,
    w: Float,
) {
    val alto = CABECERA_ALTO * (w / ANCHO_UTIL)
    drawRoundRect(
        PAPEL_CABECERA, topLeft = Offset(x, y), size = Size(w, alto),
        cornerRadius = CornerRadius(alto * 0.3f),
    )
    drawRect(PAPEL_CABECERA, topLeft = Offset(x, y + alto * 0.6f), size = Size(w, alto * 0.4f))
    drawLine(BORDE, Offset(x, y + alto), Offset(x + w, y + alto), strokeWidth = 2f)
    textoAjuste(medidor, titulo, x + w * 0.025f, y + alto * 0.68f, 25f * (w / ANCHO_UTIL), TINTA, negrita = true, espaciado = 1.2f)
}

/** El rotulo de una fila y su subtitulo. */
private fun DrawScope.filaTitulo(
    medidor: TextMeasurer,
    titulo: String,
    sub: String?,
    x: Float,
    y: Float,
) {
    textoAjuste(medidor, titulo, x, y, 27f, TINTA, negrita = true)
    if (sub != null) textoAjuste(medidor, sub, x, y + 28f, 21f, GRIS)
}

/** La linea fina entre filas. */
private fun DrawScope.separador(x0: Float, x1: Float, y: Float) {
    drawLine(BORDE, Offset(x0, y), Offset(x1, y), strokeWidth = 2f)
}

/** Tres selectores con su deslizador chiquito. */
private fun DrawScope.selectorTriple(
    medidor: TextMeasurer,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    opciones: List<String>,
    activa: Int,
) {
    val hueco = 14f
    val ancho = (w - hueco * (opciones.size - 1)) / opciones.size
    for ((i, txt) in opciones.withIndex()) {
        val x0 = x + i * (ancho + hueco)
        val on = i == activa
        drawRoundRect(
            if (on) Color(0xFFE2D8BF) else INACTIVO,
            topLeft = Offset(x0, y), size = Size(ancho, h),
            cornerRadius = CornerRadius(h * 0.18f),
        )
        drawRoundRect(
            BORDE, topLeft = Offset(x0, y), size = Size(ancho, h),
            cornerRadius = CornerRadius(h * 0.18f), style = Stroke(width = 2f),
        )
        // el deslizador chiquito
        val ty = y + h * 0.34f
        drawLine(
            Color(0xFFB9AE95), Offset(x0 + ancho * 0.14f, ty), Offset(x0 + ancho * 0.86f, ty),
            strokeWidth = h * 0.09f,
        )
        val kx = x0 + ancho * (0.24f + 0.52f * (i / 2f))
        drawCircle(LATON, h * 0.15f, Offset(kx, ty))
        drawCircle(LATON_OSCURO, h * 0.15f, Offset(kx, ty), style = Stroke(width = 2f))
        textoQueCabe(
            medidor, txt, x0 + ancho / 2f, y + h * 0.88f, 21f, ancho * 0.9f,
            if (on) TINTA else Color(0xFF4A443A), centrado = true,
        )
    }
}

/** La llave ON / OFF. */
private fun DrawScope.llave(
    medidor: TextMeasurer,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    encendida: Boolean,
) {
    textoAjuste(medidor, "ON", x - 54f, y + h * 0.72f, 22f, if (encendida) TINTA else GRIS, negrita = encendida, centrado = true)
    textoAjuste(medidor, "OFF", x + w + 56f, y + h * 0.72f, 22f, if (encendida) GRIS else TINTA, negrita = !encendida, centrado = true)
    drawRoundRect(Color(0xFFCFC5AC), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h / 2f))
    drawRoundRect(
        Color(0xFF9E947C), topLeft = Offset(x, y), size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f), style = Stroke(width = 2f),
    )
    val kx = if (encendida) x + w * 0.28f else x + w * 0.72f
    drawCircle(Color(0xFF4B453A), h * 0.44f, Offset(kx, y + h / 2f))
    drawCircle(Color(0xFF7C7362), h * 0.44f, Offset(kx, y + h / 2f), style = Stroke(width = 2f))
}

/** El deslizador de laton. */
private fun DrawScope.deslizador(x: Float, y: Float, w: Float, pos: Float) {
    drawLine(Color(0xFFB9AE95), Offset(x, y), Offset(x + w, y), strokeWidth = 6f)
    drawLine(Color(0xFF8C8268), Offset(x, y), Offset(x + w, y), strokeWidth = 1.5f)
    val kx = x + w * pos.coerceIn(0f, 1f)
    drawCircle(LATON, 17f, Offset(kx, y))
    drawCircle(LATON_OSCURO, 17f, Offset(kx, y), style = Stroke(width = 2f))
    drawCircle(Color(0xFFE4D3A6), 6f, Offset(kx - 4f, y - 5f))
}

/** Un vumetro chiquito. */
private fun DrawScope.vumetro(x: Float, y: Float, w: Float, h: Float, aguja: Float) {
    drawRoundRect(Color(0xFF6E6250), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h * 0.12f))
    drawRoundRect(
        Color(0xFFEDE2C6),
        topLeft = Offset(x + w * 0.06f, y + h * 0.12f),
        size = Size(w * 0.88f, h * 0.62f),
        cornerRadius = CornerRadius(h * 0.06f),
    )
    val cx = x + w / 2f
    val cy = y + h * 0.72f
    val r = w * 0.34f
    drawArc(
        Color(0xFF4A4238),
        startAngle = 200f, sweepAngle = 140f, useCenter = false,
        topLeft = Offset(cx - r, cy - r), size = Size(r * 2f, r * 2f),
        style = Stroke(width = 1.6f),
    )
    val a = (200f + 140f * aguja.coerceIn(0f, 1f)) * (Math.PI.toFloat() / 180f)
    drawLine(
        Color(0xFF2A2622),
        Offset(cx, cy),
        Offset(cx + cos(a) * r * 0.94f, cy + sin(a) * r * 0.94f),
        strokeWidth = 2.2f,
    )
}

/** El segmentado de dos opciones. */
private fun DrawScope.segmentado(
    medidor: TextMeasurer,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    opciones: List<String>,
    activa: Int,
) {
    drawRoundRect(Color(0xFFE7DFCB), topLeft = Offset(x, y), size = Size(w, h), cornerRadius = CornerRadius(h / 2f))
    val ancho = w / opciones.size
    for ((i, txt) in opciones.withIndex()) {
        val x0 = x + i * ancho
        if (i == activa) {
            drawRoundRect(
                ACTIVO, topLeft = Offset(x0 + 3f, y + 3f),
                size = Size(ancho - 6f, h - 6f), cornerRadius = CornerRadius((h - 6f) / 2f),
            )
        }
        textoQueCabe(
            medidor, txt, x0 + ancho / 2f, y + h * 0.66f, 20f, ancho * 0.9f,
            if (i == activa) Color(0xFFF3EDE0) else Color(0xFF4A443A), centrado = true,
        )
    }
    drawRoundRect(
        Color(0xFFC3B99F), topLeft = Offset(x, y), size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f), style = Stroke(width = 2f),
    )
}

/** La flecha de las filas que abren otra pantalla. */
private fun DrawScope.flecha(x: Float, y: Float) {
    val col = Color(0xFF8C8477)
    drawLine(col, Offset(x - 10f, y - 12f), Offset(x + 2f, y), strokeWidth = 3f)
    drawLine(col, Offset(x + 2f, y), Offset(x - 10f, y + 12f), strokeWidth = 3f)
}

/**
 * Un texto en el marco de 1080. [y] es la linea base, como en la lamina.
 */
private fun DrawScope.textoAjuste(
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
) {
    if (txt.isEmpty()) return
    val trazado = medidor.measure(txt, estiloAjuste(tam, color, espaciado, negrita))
    val ancho = trazado.size.width.toFloat()
    val izq = when {
        centrado -> x - ancho / 2f
        derecha -> x - ancho
        else -> x
    }
    drawText(trazado, topLeft = Offset(izq, y - tam * 0.78f))
}

/** Un texto que se achica hasta entrar en [maxAncho]. */
private fun DrawScope.textoQueCabe(
    medidor: TextMeasurer,
    txt: String,
    x: Float,
    y: Float,
    tam: Float,
    maxAncho: Float,
    color: Color,
    centrado: Boolean = false,
) {
    var t = tam
    while (t > 12f && medidor.measure(txt, estiloAjuste(t, color)).size.width > maxAncho) t -= 0.5f
    textoAjuste(medidor, txt, x, y, t, color, centrado = centrado)
}

private fun Density.estiloAjuste(
    tam: Float,
    color: Color,
    espaciado: Float = 0f,
    negrita: Boolean = false,
): TextStyle = TextStyle(
    color = color,
    fontSize = (tam / density).sp,
    fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
    fontFamily = FontFamily.SansSerif,
    letterSpacing = (espaciado / density).sp,
)
