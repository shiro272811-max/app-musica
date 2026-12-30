package app.aether.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.aether.core.designsystem.component.Glyph
import app.aether.core.designsystem.component.Icon
import app.aether.core.designsystem.theme.LocalSincopaTheme
import app.aether.core.designsystem.theme.Type

/** The keys the dial's band carries, in the order the picture has them. */
internal enum class VelocimetroKey { Shuffle, Like, Count, Play, Pause, Queue, Repeat, More }

/**
 * One key on the band. [count] is what the dial's number says: how many songs are waiting, as a
 * speedometer shows what the trip still holds.
 */
@Composable
internal fun VelocimetroKeyView(key: VelocimetroKey, count: Int, onClick: () -> Unit) {
    val palette = LocalSincopaTheme.current.palette
    val soft = { palette.white.copy(alpha = 0.86f) }
    Box(
        Modifier.fillMaxSize().clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            VelocimetroKey.Shuffle -> Icon(Glyph.Shuffle, color = soft, size = 19.dp)
            VelocimetroKey.Like -> Icon(Glyph.Heart, color = soft, size = 20.dp)
            VelocimetroKey.Count -> BasicText(count.toString(), style = Type.Title, color = soft)
            VelocimetroKey.Play -> Icon(Glyph.Play, color = { palette.white }, size = 26.dp)
            VelocimetroKey.Pause -> Icon(Glyph.Pause, color = { palette.white }, size = 26.dp)
            VelocimetroKey.Queue -> Icon(Glyph.Queue, color = soft, size = 20.dp)
            VelocimetroKey.Repeat -> Icon(Glyph.Repeat, color = soft, size = 19.dp)
            VelocimetroKey.More -> Icon(Glyph.More, color = soft, size = 20.dp)
        }
    }
}
