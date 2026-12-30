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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Serif
import app.aether.core.lyrics.LyricsLine
import kotlin.math.abs
import kotlin.math.roundToInt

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

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val density = LocalDensity.current
        val rowHeight = 132.dp
        val rowPx = with(density) { rowHeight.toPx() }
        val centre = with(density) { maxHeight.toPx() } / 2f
        val first = (roll - 2.6f).toInt().coerceAtLeast(0)
        val last = (roll + 2.6f).toInt().coerceAtMost(lines.lastIndex)
        for (i in first..last) {
            val line = lines[i]
            if (line.text.isBlank()) continue
            val distance = i - roll
            val near = (1f - abs(distance) * 0.38f).coerceIn(0f, 1f)
            val scale = (1f - abs(distance) * 0.07f).coerceIn(0.74f, 1f)
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, (centre + distance * rowPx - rowPx / 2f).roundToInt()) }
                    .height(rowHeight)
                    .graphicsLayer {
                        alpha = near
                        scaleX = scale
                        scaleY = scale
                        // The drum's own turn: a line leaving tips away from the reader, the one
                        // arriving tips back toward it, as a mileometer's half-visible digit does.
                        rotationX = (-distance * 26f).coerceIn(-72f, 72f)
                        cameraDistance = 12f * density.density
                    }
                    .pointerInput(line) { detectTapGestures { onSeek(line.startMs) } },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    BasicText(
                        line.text,
                        style = OdoLead,
                        color = { Ink.White },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                Box(Modifier.weight(0.55f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    glosses.getOrNull(i)?.takeIf { it.isNotBlank() }?.let { reading ->
                        BasicText(
                            reading,
                            style = OdoGloss,
                            color = { Ink.White.copy(alpha = 0.82f) },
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
                .height(180.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(0f to Ink.Black, 0.55f to Ink.Black.copy(alpha = 0.72f), 1f to Color.Transparent)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(0f to Color.Transparent, 0.45f to Ink.Black.copy(alpha = 0.72f), 1f to Ink.Black)),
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
private val OdoGloss = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.W500, fontSize = 21.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
