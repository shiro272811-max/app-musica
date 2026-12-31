package app.aether.ui.home

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.aether.core.designsystem.art.rememberArtBitmap
import app.aether.ui.common.LocalContainer
import app.aether.core.model.Track

/**
 * The roulette on the home: the drum of the songs just played and of the people behind them, the way
 * Mochy opens its own page. Landing on a song plays it; landing on a person plays their music.
 *
 * The DJ's voice goes here, between the landing and the song: it says what came out, the music ducks
 * under it, and it comes back up as the sentence ends. Until the voice is chosen the drum plays
 * straight away.
 */
@Composable
fun RuletaCard(modifier: Modifier = Modifier) {
    val container = LocalContainer.current
    val recent by remember(container) { container.library.recent(RuletaPool) }.collectAsStateWithLifecycle(emptyList())

    val plan = remember(recent) { ruletaPlan(recent) }
    val entries = plan.map { slot ->
        RuletaEntry(
            art = rememberArtBitmap(slot.art, RuletaArtPx),
            title = slot.title,
            subtitle = slot.subtitle,
            person = slot.person,
        )
    }
    val state = remember(entries.size) { RuletaState(entries.size) }

    Ruleta(
        entries = entries,
        modifier = modifier,
        state = state,
        onPlay = { entry ->
            val slot = plan.getOrNull(entries.indexOf(entry)) ?: return@Ruleta
            if (slot.person) {
                // A person: their songs, from what the phone already knows, starting somewhere else
                // each time so two rolls never open the same way.
                val theirs = ruletaSongsBy(slot.name, recent)
                if (theirs.isNotEmpty()) {
                    val start = (0 until theirs.size).random()
                    container.playback.play(theirs, start)
                }
            } else {
                val song = slot.track ?: return@Ruleta
                val queue = plan.mapNotNull { it.track }
                val index = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                container.playback.play(queue, index)
            }
        },
    )
}

/** One slot of the drum, before its picture is loaded: a song, or a person. */
internal class RuletaSlot(
    val track: Track?,
    val art: String?,
    val title: String,
    val subtitle: String,
    val person: Boolean,
    val name: String,
)

/** How many songs the drum draws from. */
private const val RuletaPool = 24

/** How big a cover is asked for: the big one, at a phone's density. */
private const val RuletaArtPx = 544

/**
 * The drum's slots: the songs just played, and the people behind them set among them, so the pointer
 * lands on a person now and then. A song is taken out when the same one would come twice.
 */
internal fun ruletaPlan(recent: List<Track>): List<RuletaSlot> {
    val songs = recent.filter { it.available }.distinctBy { it.id }.take(8)
    val people = songs.mapNotNull { it.artists.firstOrNull() }
        .distinctBy { it.name }
        .take(3)
        .map { artist ->
            // The person's picture is the cover of one of their songs: the app has no portrait of
            // them here, and a blank circle would be worse than their own sleeve.
            val from = songs.firstOrNull { s -> s.artists.any { it.name == artist.name } }
            RuletaSlot(
                track = null,
                art = from?.artwork?.url(RuletaArtPx),
                title = artist.name,
                subtitle = "",
                person = true,
                name = artist.name,
            )
        }
    if (songs.isEmpty()) return emptyList()
    val slots = mutableListOf<RuletaSlot>()
    var next = 0
    for ((i, song) in songs.withIndex()) {
        slots += RuletaSlot(
            track = song,
            art = song.artwork.url(RuletaArtPx),
            title = song.title,
            subtitle = song.artists.joinToString(", ") { it.name },
            person = false,
            name = song.title,
        )
        // A person after every third song, while there are people left.
        if (i % 3 == 2 && next < people.size) slots += people[next++]
    }
    return slots
}

/** Every song the phone already knows by [name], newest first, without repeats. */
internal fun ruletaSongsBy(name: String, recent: List<Track>): List<Track> =
    recent.filter { track -> track.available && track.artists.any { it.name == name } }
        .distinctBy { it.id }
