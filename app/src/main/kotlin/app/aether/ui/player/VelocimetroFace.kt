package app.aether.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.theme.LocalSincopaTheme
import app.aether.core.designsystem.theme.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The speedometer face: the arc the controls sit on, the marks of the dial under it, one thin hand
 * and the song's time at the heart. It is drawn, not photographed, because every part of it moves:
 * the hand follows the song, the marks it has passed light up, and the controls are placed by the
 * same circle.
 *
 * Angles are in degrees, clockwise from three o'clock, the way a Canvas draws them: 200° is past
 * nine o'clock, 340° is past three, so the arc opens downward and its middle is the top of the
 * screen.
 */
@Composable
internal fun VelocimetroFace(
    progress: Float,
    elapsed: String,
    remaining: String,
    modifier: Modifier = Modifier,
    cells: Int = 8,
    startDeg: Float = 200f,
    endDeg: Float = 340f,
    thickness: Dp = 64.dp,
    cell: @Composable (index: Int, midDeg: Float) -> Unit = { _, _ -> },
) {
    val palette = LocalSincopaTheme.current.palette
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val band = with(density) { thickness.toPx() }
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        // The dial is wider than the screen: its outer edge passes the sides, so the band leaves the
        // page at both ends as the picture Shiro sent has it, and its middle stands a third of the
        // way down, under the queue.
        val outer = width * 0.66f
        val inner = outer - band
        val middle = (outer + inner) / 2f
        val heart = Offset(width / 2f, height * 0.30f + outer)
        val sweep = endDeg - startDeg
        val cellDeg = sweep / cells

        Canvas(Modifier.fillMaxSize()) {
            // The band the controls sit on: a dark strip with an edge at both sides.
            drawArc(
                color = palette.white.copy(alpha = 0.035f),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(heart.x - middle, heart.y - middle),
                size = Size(middle * 2f, middle * 2f),
                style = Stroke(width = band, cap = StrokeCap.Butt),
            )
            drawArc(
                color = palette.white.copy(alpha = 0.20f),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(heart.x - outer, heart.y - outer),
                size = Size(outer * 2f, outer * 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawArc(
                color = palette.white.copy(alpha = 0.20f),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(heart.x - inner, heart.y - inner),
                size = Size(inner * 2f, inner * 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
            // One divider between two controls, every cell.
            for (i in 0..cells) {
                val a = startDeg + i * cellDeg
                drawLine(
                    color = palette.white.copy(alpha = 0.16f),
                    start = onCircle(heart, inner, a),
                    end = onCircle(heart, outer, a),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            // The marks of the dial, inside the band: every third of a degree a hair, every fifth a
            // long one, so the eye can count its way round.
            var a = startDeg + 2f
            var mark = 0
            while (a < endDeg - 1.5f) {
                val long = mark % 5 == 0
                val length = if (long) 11.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = palette.white.copy(alpha = if (long) 0.62f else 0.28f),
                    start = onCircle(heart, inner - 6.dp.toPx(), a),
                    end = onCircle(heart, inner - 6.dp.toPx() - length, a),
                    strokeWidth = (if (long) 1.6f else 1f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
                a += 3f
                mark++
            }
            // The hand: one red hair from near the heart to the marks, and the pin it turns on.
            val hand = startDeg + progress.coerceIn(0f, 1f) * sweep
            drawLine(
                color = palette.signal,
                start = onCircle(heart, inner * 0.10f, hand),
                end = onCircle(heart, inner - 4.dp.toPx(), hand),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(palette.signal, radius = 3.5.dp.toPx(), center = onCircle(heart, inner * 0.10f, hand))
        }

        // One slot per control, standing upright on the band where its cell's middle is.
        val chord = 2f * middle * sin((cellDeg / 2f) * PI.toFloat() / 180f)
        for (i in 0 until cells) {
            val mid = startDeg + (i + 0.5f) * cellDeg
            val point = onCircle(heart, middle, mid)
            val slotW = with(density) { (chord * 0.98f).toDp() }
            Box(
                Modifier
                    .offset { IntOffset((point.x - chord / 2f).roundToInt(), (point.y - band / 2f).roundToInt()) }
                    .size(slotW, thickness),
                contentAlignment = Alignment.Center,
            ) { cell(i, mid) }
        }

        // The song's time just under the heart of the dial, where the hand never crosses it: gone,
        // and what is left beneath.
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, (heart.y + with(density) { 22.dp.toPx() }).roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(elapsed, style = Type.Title.copy(textAlign = TextAlign.Center), color = { palette.white })
            BasicText(remaining, style = Type.Meta.copy(textAlign = TextAlign.Center), color = { palette.grey })
        }
    }
}

/** A point [radius] from [centre], [degrees] clockwise from three o'clock. */
private fun onCircle(centre: Offset, radius: Float, degrees: Float): Offset {
    val r = degrees * PI.toFloat() / 180f
    return Offset(centre.x + radius * cos(r), centre.y + radius * sin(r))
}
