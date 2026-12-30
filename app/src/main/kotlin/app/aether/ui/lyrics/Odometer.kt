package app.aether.ui.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aether.core.designsystem.theme.LocalSincopaTheme
import app.aether.core.designsystem.theme.Serif
import app.aether.core.lyrics.LyricsLine
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The song as a wheel: the line being sung stands in the middle of the page and the rest roll past
 * it, the way a mileometer's drums turn — the line arriving from below, the one just sung leaving
 * above. The wheel turns with the song, not in steps: between one line and the next it is already
 * moving, so the change of line is a turn and not a cut.
 *
 * Each line carries its reading in Latin letters underneath when the words are in another script,
 * as the other styles do. Touch a line to go to it.
 */
@Composable
internal fun Odometer(
    lines: List<LyricsLine>,
    glosses: List<String?>,
    positionNow: () -> Long,
    playing: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) return
    val clock = rememberOdometerClock(positionNow, playing)
    val now = clock.longValue
    // Which line is being sung and how far into it, as one number: 3.4 is the fourth line, four
    // tenths of the way through it. The wheel stands on that number.
    val sung = lines.indexOfLast { it.startMs <= now }.coerceAtLeast(0)
    val from = lines[sung].startMs
    val until = lines.getOrNull(sung + 1)?.startMs
    val through = if (until != null && until > from) ((now - from).toFloat() / (until - from)).coerceIn(0f, 1f) else 0f
    // A line stands in the middle while it is sung, and only turns near its end: the wheel moves
    // in the last fifth of the line, eased at both ends, so the song is read, not spun.
    val turn = ((through - 0.8f) / 0.2f).coerceIn(0f, 1f)
    val roll = sung + turn * turn * (3f - 2f * turn)

    // The room the wheel turns in: its colours come from the theme, not from this file.
    val palette = LocalSincopaTheme.current.palette
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val textWidth = with(density) { (maxWidth - 48.dp).roundToPx() }
        val lowest = with(density) { 132.dp.toPx() }
        val first = (roll - 2.9f).toInt().coerceAtLeast(0)
        val last = (roll + 2.9f).toInt().coerceAtMost(lines.lastIndex)
        // A drum has one height for every line on it, so the tallest line in view sets it: a line
        // that wraps onto three rows gets its room instead of being cut. Measured once per song,
        // not once per frame.
        val measuredFrom = (sung - 2).coerceAtLeast(0)
        val measuredTo = (sung + 3).coerceAtMost(lines.lastIndex)
        val rowPx = remember(lines, glosses, textWidth, lowest, sung) {
            (measuredFrom..measuredTo).maxOfOrNull { i ->
                val lead = measurer.measure(AnnotatedString(lines[i].text), OdoLead, constraints = Constraints(maxWidth = textWidth))
                val reading = glosses.getOrNull(i)?.takeIf { it.isNotBlank() }
                val gloss = if (reading != null) {
                    measurer.measure(AnnotatedString(reading), OdoGloss, constraints = Constraints(maxWidth = textWidth))
                } else {
                    null
                }
                (lead.size.height + (gloss?.size?.height ?: 0)).toFloat()
            }?.coerceAtLeast(lowest) ?: lowest
        }
        val rowHeight = with(density) { rowPx.toDp() }
        val centre = with(density) { maxHeight.toPx() } / 2f
        // The drum: every line sits on one cylinder, a step of the wheel apart. A step is wide
        // enough that the line beside the one being sung is still read, and the one beyond it has
        // already turned its face away. The radius follows from the step, so two lines standing
        // level would be one row apart, as the flat page has them.
        val step = 30f
        val radius = rowPx / sin(Math.toRadians(step.toDouble())).toFloat()
        // Farther lines first, so the line being sung is drawn over the ones turning past it.
        val order = (first..last).sortedByDescending { abs(it - roll) }
        for (i in order) {
            val line = lines[i]
            if (line.text.isBlank()) continue
            val distance = i - roll
            val turned = Math.toRadians((distance * step).toDouble()).toFloat()
            val face = cos(turned.toDouble()).toFloat()
            // Past the edge of the drum there is nothing to read.
            if (face <= 0.08f) continue
            val near = (1f - abs(distance) * 0.34f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .offset {
                        IntOffset(
                            0,
                            (centre + radius * sin(turned.toDouble()).toFloat() - rowPx / 2f).roundToInt(),
                        )
                    }
                    .height(rowHeight)
                    .graphicsLayer {
                        alpha = near
                        // The drum seen from in front: a line turning away is shorter on the page,
                        // and at the edge of the drum it is gone. The turn is drawn flat, not in 3D,
                        // so the picture of the design is the design.
                        scaleY = face
                    }
                    .pointerInput(line) { detectTapGestures { onSeek(line.startMs) } },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        line.text,
                        style = OdoLead,
                        color = { palette.white },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    glosses.getOrNull(i)?.takeIf { it.isNotBlank() }?.let { reading ->
                        BasicText(
                            reading,
                            style = OdoGloss,
                            color = { palette.white.copy(alpha = 0.82f) },
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                }
            }
        }
        // The window the drums turn inside: black at both ends of the page, so a line arrives out of
        // nothing and leaves into it, and the readout has no edge to bump against.
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(0f to palette.black, 0.6f to palette.black.copy(alpha = 0.55f), 1f to Color.Transparent)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(0f to Color.Transparent, 0.4f to palette.black.copy(alpha = 0.55f), 1f to palette.black)),
        )
    }
}

/** The song's clock, read every frame while it plays and once when it doesn't. */
@Composable
private fun rememberOdometerClock(positionNow: () -> Long, playing: Boolean): MutableLongState {
    val clock = remember { mutableLongStateOf(positionNow()) }
    LaunchedEffect(playing) {
        if (playing) {
            while (true) withFrameNanos { clock.longValue = positionNow() }
        } else {
            clock.longValue = positionNow()
        }
    }
    return clock
}

private val OdoLead = TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 38.sp, textAlign = TextAlign.Center)
private val OdoGloss = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 21.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
