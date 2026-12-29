package com.music.bitchord.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import java.util.Locale

/** El margen lateral de los grupos de Ajustes, el mismo del modulo app. */
private val GRUPO_MARGEN = 16.dp

/**
 * El grupo de Ajustes con el vestido del tema Casete: la cabecera es una franja
 * de madera y el cuerpo es una hoja de papel, como la lamina aprobada. Los
 * controles son los mismos de siempre y siguen conectados; solo cambia el
 * vestido.
 *
 * Vive aca, en el modulo que se puede dibujar fuera de pantalla, para que la
 * pantalla de Ajustes se pueda capturar sin un telefono. El modulo app lo usa
 * tal cual: no hay dos versiones del vestido.
 */
@Composable
fun GrupoAjustesCasete(
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    franja: ImageBitmap? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GRUPO_MARGEN)
            .padding(top = if (header != null) 22.dp else topSpacing),
    ) {
        if (header != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                if (franja != null) {
                    // Solo el primer tablon, estirado al alto de la cabecera.
                    // La foto trae dos tablones y una sombra oscura entre ellos:
                    // estirada entera, esa sombra cruzaba el rotulo por el medio
                    // y lo dejaba leido a medias.
                    Canvas(Modifier.fillMaxSize()) {
                        val alto = (franja.height * 0.34f).roundToInt().coerceAtLeast(1)
                        drawImage(
                            image = franja,
                            srcOffset = IntOffset(0, 0),
                            srcSize = IntSize(franja.width, alto),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize().background(Color(0xFFB08A5A)))
                }
                Text(
                    text = header.uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.labelMedium,
                    // Tinta clara sobre la madera: la oscura se perdia en la
                    // sombra de los tablones.
                    color = Color(0xFFF7F1E4),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF1EBDC)),
        ) {
            content()
        }
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
            )
        }
    }
}
