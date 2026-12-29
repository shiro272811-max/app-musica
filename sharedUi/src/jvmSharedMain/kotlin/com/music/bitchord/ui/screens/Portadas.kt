package com.music.bitchord.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Cada tema muestra sus portadas con el objeto que le pertenece.
 *
 * El vinilo es del Tocadiscos y de la Rocola. El tema Casete muestra casetes, y
 * el Cuadrante una tarjeta limpia: antes los dos caian en el disco de la app de
 * origen y parecia que el tema era otro.
 */
private val CAJA = Color(0xFFE9E3D7)
private val BORDE_CAJA = Color(0xFFB4AC9E)
private val PIE_CAJA = Color(0xFFF6F1E6)
private val FRANJA_CAJA = Color(0xFF151210)
private val TARJETA_VACIA = Color(0xFF2A2521)
/** El relleno provisional de una portada que todavia no tiene caratula. */
val RELLENO_PORTADA = Color(0xFF57514A)

/** El filo de plastico que queda a la vista alrededor de la caratula. */
fun margenEstuche(w: Float): Float = w * 0.022f

/** El pie claro del estuche, donde va impreso el titulo. */
fun pieEstuche(h: Float): Float = h * 0.135f

/** La franja oscura que cruza la parte de abajo de la caratula. */
fun franjaEstuche(h: Float): Float = h * 0.16f

/**
 * Una portada dibujada como el estuche de un casete: la caja de plastico con la
 * caratula adentro, como en la maqueta. Sin buje ni carrete: es una portada de
 * album dentro de su estuche, no una cinta a la vista.
 *
 * Con [conFranja] el estuche lleva, sobre la parte de abajo de la caratula, la
 * franja oscura con el nombre (eso lo dibuja la pantalla, que tiene el texto) y
 * el pie claro debajo, fuera de la caratula.
 */
fun DrawScope.portadaCasete(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    arte: ImageBitmap?,
    e: Float,
    conFranja: Boolean = false,
) {
    val radio = w * 0.03f
    val borde = (e * 1.4f).coerceAtLeast(1f)
    val m = margenEstuche(w)
    val pie = if (conFranja) pieEstuche(h) else 0f

    // La sombra que lo asienta en la repisa: tres capas, cada una mas ancha y
    // mas suave, en vez de una linea dura.
    for (i in 3 downTo 1) {
        val d = i * e * 2.5f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.045f),
            topLeft = Offset(x - d, y - d * 0.4f + e * 4f),
            size = Size(w + d * 2f, h + d * 1.6f),
            cornerRadius = CornerRadius(radio + d * 0.5f),
        )
    }

    // La caja de plastico.
    drawRoundRect(
        color = CAJA,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radio),
    )

    // La caratula, adentro, dejando el filo de plastico a la vista.
    val ax = x + m
    val ay = y + m
    val aw = w - m * 2f
    val ah = h - m * 2f - pie
    if (aw > 1f && ah > 1f) {
        val forma = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    Rect(ax, ay, ax + aw, ay + ah),
                    CornerRadius(radio * 0.35f),
                ),
            )
        }
        clipPath(forma) {
            if (arte != null) {
                drawImage(
                    image = arte,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(arte.width, arte.height),
                    dstOffset = IntOffset(ax.roundToInt(), ay.roundToInt()),
                    dstSize = IntSize(aw.roundToInt(), ah.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            } else {
                drawRect(RELLENO_PORTADA, topLeft = Offset(ax, ay), size = Size(aw, ah))
            }
            // El brillo del plastico: una franja clara que cruza la esquina.
            val brillo = Path().apply {
                moveTo(ax, ay)
                lineTo(ax + aw * 0.62f, ay)
                lineTo(ax, ay + ah * 0.52f)
                close()
            }
            drawPath(brillo, Color.White.copy(alpha = 0.07f))
            // La franja oscura, encima de la parte de abajo de la caratula.
            if (conFranja) {
                val fh = franjaEstuche(h)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FRANJA_CAJA.copy(alpha = 0.55f),
                            FRANJA_CAJA.copy(alpha = 0.86f),
                        ),
                        startY = ay + ah - fh,
                        endY = ay + ah,
                    ),
                    topLeft = Offset(ax, ay + ah - fh),
                    size = Size(aw, fh),
                )
            }
        }
    }

    // El pie claro, fuera de la caratula.
    if (pie > 0f) {
        drawRect(
            color = PIE_CAJA,
            topLeft = Offset(ax, y + h - m - pie),
            size = Size(aw, pie),
        )
    }

    // El filo del plastico y el brillo del canto izquierdo.
    drawRoundRect(
        color = BORDE_CAJA,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radio),
        style = Stroke(width = borde),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = Offset(x + borde, y + borde),
        size = Size(borde * 1.4f, h - borde * 2f),
        cornerRadius = CornerRadius(borde),
    )
}

/**
 * Una portada como tarjeta limpia: la portada y nada mas. Para los temas que no
 * tienen un objeto propio que la sostenga, mejor una tarjeta sobria que un
 * objeto que no pertenece al tema.
 */
fun DrawScope.portadaTarjeta(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    arte: ImageBitmap?,
    e: Float,
    radio: Float = 18f,
    fondo: Color = Color(0xFF232120),
    borde: Color = Color(0xFF6C645C),
) {
    val r = pxCasete(radio * e)
    val forma = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(x, y, x + w, y + h), CornerRadius(r)))
    }
    clipPath(forma) {
        if (arte != null) {
            drawImage(
                image = arte,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(arte.width, arte.height),
                dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            drawRect(fondo, topLeft = Offset(x, y), size = Size(w, h))
            // Sin portada: un disco de luz apagado, sin dibujar un vinilo.
            drawCircle(
                Color.White.copy(alpha = 0.06f),
                radius = minOf(w, h) * 0.22f,
                center = Offset(x + w / 2f, y + h / 2f),
            )
        }
    }
    drawRoundRect(
        color = borde.copy(alpha = 0.45f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(r),
        style = Stroke(width = pxCasete(e * 1.4f)),
    )
}

/** Un valor ya en pixeles: se devuelve tal cual, para no volver a escalarlo. */
private fun pxCasete(v: Float): Float = if (v <= 0f) 1f else v
