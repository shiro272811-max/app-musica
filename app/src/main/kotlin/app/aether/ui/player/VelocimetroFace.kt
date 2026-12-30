package app.aether.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.art.AmbientColors
import app.aether.core.designsystem.component.Glyph
import app.aether.core.designsystem.component.Icon
import app.aether.core.designsystem.theme.LocalSincopaTheme
import app.aether.core.designsystem.theme.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The dial's proportions, kept in one place: the page and the queue above it both need them. */
internal object VelocimetroGeometry {
    /** The dial's outer edge, as a share of the page's width: wider than the page, so the band leaves it. */
    const val OuterOfWidth = 0.66f

    /** How far down the page the band's crown stands, as a share of its height. */
    const val TopOfHeight = 0.30f
}

/**
 * The speedometer face: the arc the controls sit on, the marks of the dial under it, one thin hand
 * and the song's time at the heart. It is drawn, not photographed, because every part of it moves:
 * the hand follows the song, and the controls are placed by the same circle.
 *
 * Angles are in degrees, clockwise from three o'clock, the way a Canvas draws them: 200° is past
 * nine o'clock, 340° is past three, so the arc opens downward and its middle is the top of the
 * screen.
 *
 * [weights] are the widths of the cells along the band, in the order they go round it: the middle
 * one is wider where the middle one is the play key, as a dial's main control is.
 */
@Composable
internal fun VelocimetroFace(
    progress: Float,
    elapsed: String,
    remaining: String,
    modifier: Modifier = Modifier,
    weights: List<Float> = List(8) { 1f },
    startDeg: Float = 200f,
    endDeg: Float = 340f,
    cellInset: Float = 22f,
    thickness: Dp = 64.dp,
    art: ImageBitmap? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    cell: @Composable (index: Int) -> Unit = {},
) {
    val palette = LocalSincopaTheme.current.palette
    // The light inside the dial is the cover's own, as the app lights the rest of the player: the
    // four colours it draws out of the sleeve, already kept off mud and off glare. A cover with no
    // colour in it gives none, and the dial simply stays black.
    val lights = remember(art) { art?.let { AmbientColors.of(it) }.orEmpty() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val band = with(density) { thickness.toPx() }
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        // The dial is wider than the screen: its outer edge passes the sides, so the band leaves the
        // page at both ends as the picture Shiro sent has it, and its middle stands a third of the
        // way down, under the queue.
        val outer = width * VelocimetroGeometry.OuterOfWidth
        val inner = outer - band
        val middle = (outer + inner) / 2f
        val heart = Offset(width / 2f, height * VelocimetroGeometry.TopOfHeight + outer)
        val sweep = endDeg - startDeg
        // Where each cell begins, as a fraction of the sweep: 0, then each weight's share, to 1.
        val total = weights.sum().takeIf { it > 0f } ?: 1f
        val edges = buildList {
            add(0f)
            var running = 0f
            for (w in weights) {
                running += w / total
                add(running)
            }
        }
        // The keys sit in the middle of the band, not at its very ends: the band runs off the page at
        // both sides, so a key placed at its end would be half outside the screen. The band keeps its
        // full sweep; only the cells are pulled in.
        val cellStart = startDeg + cellInset
        val cellSweep = sweep - 2f * cellInset
        val angleAt = { fraction: Float -> cellStart + fraction * cellSweep }

        Canvas(Modifier.fillMaxSize()) {
            // The dial's face is solid: the queue runs behind it and must not show through, the way
            // a dial's own face hides what is behind the dashboard.
            drawCircle(palette.black, radius = inner, center = heart)
            // The light inside the dial, from the cover: warm where the sleeve is warm, and only in
            // the half above the heart, so it never creeps into the song's time.
            if (lights.isNotEmpty()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            lights[0].copy(alpha = 0.20f),
                            lights[0].copy(alpha = 0.09f),
                            Color.Transparent,
                        ),
                        center = Offset(heart.x, heart.y - inner * 0.30f),
                        radius = inner * 1.15f,
                    ),
                    radius = inner,
                    center = heart,
                )
                if (lights.size > 1) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(lights[1].copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(heart.x - inner * 0.45f, heart.y - inner * 0.45f),
                            radius = inner * 0.95f,
                        ),
                        radius = inner,
                        center = heart,
                    )
                }
                // The light stops well above the song's time: it ramps to black before the heart, so
                // the numbers always sit on black and the dial's lower half never glows.
                val ramp = inner * 0.42f
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to palette.black,
                        startY = heart.y - ramp,
                        endY = heart.y - ramp * 0.15f,
                    ),
                    topLeft = Offset(0f, heart.y - ramp),
                    size = Size(width, height - (heart.y - ramp)),
                )
            }
            // The band the controls sit on: a solid strip, so the queue running behind it is hidden
            // under it and not read through it, with a sheen on top and an edge at both sides.
            drawArc(
                color = palette.black,
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(heart.x - middle, heart.y - middle),
                size = Size(middle * 2f, middle * 2f),
                style = Stroke(width = band, cap = StrokeCap.Butt),
            )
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
            // One divider between two controls, at every edge.
            for (fraction in edges) {
                val a = angleAt(fraction)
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

        // One slot per control, standing upright on the band where its own cell's middle is.
        for (i in weights.indices) {
            val mid = angleAt((edges[i] + edges[i + 1]) / 2f)
            val point = onCircle(heart, middle, mid)
            val span = (edges[i + 1] - edges[i]) * cellSweep
            val chord = 2f * middle * sin((span / 2f) * PI.toFloat() / 180f)
            Box(
                Modifier
                    .offset { IntOffset((point.x - chord / 2f).roundToInt(), (point.y - band / 2f).roundToInt()) }
                    .size(with(density) { (chord * 0.98f).toDp() }, thickness),
                contentAlignment = Alignment.Center,
            ) { cell(i) }
        }

        // The two keys either side of the time, inside the dial, as the picture has them: rings of
        // light around the previous and the next song.
        val keySize = 56.dp
        val keyY = heart.y + with(density) { 6.dp.toPx() }
        val keyX = with(density) { 112.dp.toPx() }
        for ((sign, glyph, action) in listOf(
            Triple(-1f, Glyph.Previous, onPrevious),
            Triple(1f, Glyph.Next, onNext),
        )) {
            if (action == null) continue
            Box(
                Modifier
                    .offset { IntOffset((heart.x + sign * keyX - with(density) { keySize.toPx() } / 2f).roundToInt(), keyY.roundToInt()) }
                    .size(keySize)
                    .border(1.dp, palette.white.copy(alpha = 0.22f), CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = action),
                contentAlignment = Alignment.Center,
            ) { Icon(glyph, color = { palette.white.copy(alpha = 0.9f) }, size = 22.dp) }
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
