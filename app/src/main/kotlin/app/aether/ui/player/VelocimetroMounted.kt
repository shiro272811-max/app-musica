package app.aether.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import app.aether.core.designsystem.component.clock
import app.aether.core.model.HeardFormat
import app.aether.core.model.PlaybackState
import app.aether.core.model.Track

/**
 * The speedometer as the player wears it: the queue read off the real playback state, the song's
 * name under the dial, and the keys the player gives it. Nothing here invents a song: what is not
 * playing simply has no rows.
 *
 * The dial's own keys take the actions the player hands them; the shuffle, the heart, the queue and
 * the rest stay dark until the player wires them, which it does when this skin is turned on.
 */
@Composable
internal fun VelocimetroMounted(
    state: PlaybackState,
    positionMs: Long,
    modifier: Modifier = Modifier,
    art: ImageBitmap? = null,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onShuffle: () -> Unit = {},
    onLike: () -> Unit = {},
    onQueue: () -> Unit = {},
    onRepeat: () -> Unit = {},
    onMore: () -> Unit = {},
    lyric: String? = null,
) {
    val now = state.current
    val queue = state.queue
    // The song playing and the ones after it: what a queue is for.
    val from = if (state.index >= 0) maxOf(0, state.index - 1) else 0
    val rows = queue.drop(from).take(9).mapIndexed { offset, track ->
        val playing = state.index >= 0 && from + offset == state.index
        track.toRow(playing = playing, heard = if (playing) state.heard else null)
    }
    val duration = state.durationMs.takeIf { it > 0 } ?: now?.durationMs ?: 0L
    val progress = if (duration > 0) (positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val left = (duration - positionMs).coerceAtLeast(0L)
    VelocimetroScreen(
        rows = rows,
        progress = progress,
        elapsed = clock(positionMs),
        remaining = "-" + clock(left),
        modifier = modifier,
        art = art,
        onPrevious = onPrevious,
        onNext = onNext,
        nowTitle = now?.title,
        nowArtist = now?.artistLine?.takeIf { it.isNotBlank() },
        nowAlbum = now?.album?.title,
        nowLyric = lyric?.takeIf { it.isNotBlank() },
        // The play key is the widest on the band, as the picture has it.
        weights = listOf(1f, 1f, 1f, 1.7f, 1f, 1f, 1f),
        cell = { index ->
            val key = when (index) {
                0 -> VelocimetroKey.Shuffle
                1 -> VelocimetroKey.Like
                2 -> VelocimetroKey.Count
                3 -> if (state.pausable) VelocimetroKey.Pause else VelocimetroKey.Play
                4 -> VelocimetroKey.Queue
                5 -> VelocimetroKey.Repeat
                else -> VelocimetroKey.More
            }
            VelocimetroKeyView(
                key = key,
                count = queue.size,
                onClick = when (key) {
                    VelocimetroKey.Shuffle -> onShuffle
                    VelocimetroKey.Like -> onLike
                    VelocimetroKey.Count -> onQueue
                    VelocimetroKey.Play, VelocimetroKey.Pause -> onPlayPause
                    VelocimetroKey.Queue -> onQueue
                    VelocimetroKey.Repeat -> onRepeat
                    VelocimetroKey.More -> onMore
                },
            )
        },
    )
}

/** A song as a row of the queue: its name, who sings it, the format it plays at, and how long. */
private fun Track.toRow(playing: Boolean, heard: HeardFormat?): VelocimetroRow =
    VelocimetroRow(
        title = title,
        artist = artistLine,
        quality = quality(heard),
        time = clock(durationMs ?: 0L),
        cover = null,
        playing = playing,
    )
