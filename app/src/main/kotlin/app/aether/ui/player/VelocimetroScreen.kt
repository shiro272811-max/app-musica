package app.aether.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.theme.LocalSincopaTheme
import app.aether.core.designsystem.theme.Type

/** One song waiting its turn, as the speedometer's page has it above the dial. */
internal data class VelocimetroRow(
    val title: String,
    val artist: String,
    val quality: String? = null,
    val time: String,
    val cover: ImageBitmap? = null,
    /** The song playing now, which the queue marks so the eye finds it again after scrolling. */
    val playing: Boolean = false,
)

/**
 * The speedometer's page: the songs coming up, in their rows, over the dial with its arc of keys.
 * The rows run behind the dial's band, so the queue is the page and the dial stands in front of it,
 * as the picture Shiro sent has it.
 */
@Composable
internal fun VelocimetroScreen(
    rows: List<VelocimetroRow>,
    progress: Float,
    elapsed: String,
    remaining: String,
    modifier: Modifier = Modifier,
    art: ImageBitmap? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    weights: List<Float> = List(8) { 1f },
    cell: @Composable (index: Int) -> Unit = {},
) {
    val palette = LocalSincopaTheme.current.palette
    BoxWithConstraints(modifier.fillMaxSize().background(palette.black)) {
        val edge = 20.dp
        val rowHeight = 64.dp
        val gap = 10.dp
        // The queue lives in the strip above the band's crown and nowhere else: the list is cut at
        // that line and its last row fades into the dark, so no row can ever show beside or under
        // the band, where a stray time or a cut number would be all that was left of it.
        val crown = maxHeight * VelocimetroGeometry.TopOfHeight
        Box(
            Modifier
                .fillMaxWidth()
                .height(crown)
                .clipToBounds(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = (-14).dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = edge),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                rows.forEach { row -> RowOf(row, rowHeight) }
            }
            // The rows go into the dark rather than being sliced by the band.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(72.dp)
                    .background(Brush.verticalGradient(0f to Color.Transparent, 1f to palette.black)),
            )
        }
        // The dial stands over the queue: the rows slide behind its band and are lost in the dark.
        Box(Modifier.fillMaxSize()) {
            VelocimetroFace(
                progress = progress,
                elapsed = elapsed,
                remaining = remaining,
                art = art,
                onPrevious = onPrevious,
                onNext = onNext,
                weights = weights,
                cell = cell,
            )
        }
        // Nothing is drawn below the band on purpose: the keys the dial owns stand in its middle.
    }
}

/** A song's row: its cover, its name and artist, the quality it plays at, and how long it is. */
@Composable
private fun RowOf(row: VelocimetroRow, height: androidx.compose.ui.unit.Dp) {
    val palette = LocalSincopaTheme.current.palette
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.white.copy(alpha = if (row.playing) 0.10f else 0.045f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover = row.cover
        Box(
            Modifier
                .size(height - 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.white.copy(alpha = 0.06f)),
        ) {
            if (cover != null) {
                androidx.compose.foundation.Image(
                    bitmap = cover,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        // The song playing carries the theme's one colour at its edge, and nothing else does.
        if (row.playing) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.signal),
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            BasicText(row.title, style = Type.Title, color = { palette.white }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(row.artist, style = Type.Meta, color = { palette.grey }, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        row.quality?.let { quality ->
            BasicText(quality, style = Type.Micro, color = { palette.grey })
            Spacer(Modifier.width(10.dp))
        }
        BasicText(row.time, style = Type.Meta, color = { palette.grey })
    }
}
