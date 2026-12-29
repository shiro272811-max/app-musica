package com.music.bitchord.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * El acabado de Medianoche: cristal liquido, no una superficie plana.
 *
 * Lo que hace que algo se lea como vidrio sobre un fondo oscuro no es el
 * desenfoque del fondo, que en Compose obliga a capturar la capa de atras y
 * sale caro en un telefono modesto: es la suma de tres cosas.
 *
 *  1. El relleno es el color de superficie del tema, translucido, asi que el
 *     fondo se sigue viendo por debajo.
 *  2. Encima lleva un degradado muy suave de blanco a transparente, que es el
 *     reflejo de la luz. Sin el, el relleno parece plastico.
 *  3. Un borde de un pelo, tambien translucido, que marca el canto del vidrio.
 *
 * El resultado se ve igual en cualquier telefono y no cuesta un fotograma.
 */
private const val FILL_ALPHA = 0.55f
private const val SHEEN_TOP_ALPHA = 0.10f
private const val SHEEN_BOTTOM_ALPHA = 0.02f
private const val BORDER_ALPHA = 0.22f

/** El reflejo: de arriba a la izquierda, como la luz de toda la app. */
private fun sheen() = Brush.verticalGradient(
    colors = listOf(
        androidx.compose.ui.graphics.Color.White.copy(alpha = SHEEN_TOP_ALPHA),
        androidx.compose.ui.graphics.Color.White.copy(alpha = SHEEN_BOTTOM_ALPHA),
    ),
)

/**
 * Una superficie de cristal con la forma que se le pida.
 *
 * [shape] suele venir de `MaterialTheme.shapes`, que en Medianoche son
 * esquinas de 10, 16 y 22: nada cuadrado. Para pastillas, [CapsuleShape].
 */
@Composable
fun Modifier.glass(shape: Shape): Modifier = this
    .clip(shape)
    .background(MaterialTheme.colorScheme.surface.copy(alpha = FILL_ALPHA))
    .background(sheen())
    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = BORDER_ALPHA), shape)

/** La forma de pastilla: radio completo, para chips, botones y barras. */
val CapsuleShape = RoundedCornerShape(percent = 50)

/** Cristal en forma de capsula, para botones y la barra flotante. */
@Composable
fun Modifier.glassCapsule(): Modifier = glass(CapsuleShape)

/** El radio de las tarjetas de grupo, sacado del tema. */
@Composable
fun glassGroupShape(): Shape = MaterialTheme.shapes.large

/**
 * Una tarjeta de grupo de cristal: la pieza con la que Ajustes agrupa sus
 * filas. Sustituye al relleno plano por el cristal del tema.
 */
@Composable
fun GlassGroup(
    modifier: Modifier = Modifier,
    shape: Shape = glassGroupShape(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.glass(shape).padding(contentPadding)) {
        content()
    }
}
