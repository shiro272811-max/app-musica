package app.aether.ui.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.aether.R
import app.aether.core.designsystem.component.Txt
import app.aether.core.designsystem.theme.Ink
import app.aether.core.designsystem.theme.Type
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * The roulette: a drum of covers down the right edge with a coral pointer aimed at the big one. Roll
 * it and the drum spins, slows, and lands on a song.
 *
 * Follows Mochy Music's gacha card (realidkroo/Mochy-Music, GPL-3.0), its geometry and its colour
 * field, brought to Síncopa's home. Not mounted on the home yet: it is shown in the off-screen shots
 * until Shiro says where it goes.
 */

// The drum's geometry, in points on a 527 tall card, scaled to whatever card it is drawn in.
private const val DesignHeight = 527f
private const val ItemSize = 187f
private const val FocusSize = 221f
private const val Pitch = 207f
private const val FocusGap = 17f
private const val CenterY = 230.5f
private const val Overhang = 28f
private const val CoverCorner = 25f
private const val PointerX = 120f
private const val PointerY = 236f
private const val PointerWidth = 68f
private const val PointerHeight = 75f

private const val MinRollMillis = 3500
private const val MaxRollMillis = 9000

// Quick off the mark, then a long slow-down so the last few covers crawl past the pointer.
private val RollEasing = CubicBezierEasing(0.15f, 0.45f, 0.2f, 1f)

private const val TopShadeEnd = 0.44f
private const val BottomShadeStart = 0.56f

private val PointerColor = Color(0xFFF0908D)
private val PipColor = Color(0xFF3C3C3C)

// The pink and lavender of the picture, until the covers' own colours are known.
private val DefaultTint = RuletaTint(light = Color(0xFFDEA0AC), deep = Color(0xFF7C82B4))

/** The two colours a cover gives the card: a lit one for the glow and a deep one for the wash. */
class RuletaTint(val light: Color, val deep: Color)

/**
 * A slot of the drum: a song, or a person. A person is drawn round, and landing on one plays their
 * music rather than a single song.
 */
class RuletaEntry(
    val art: ImageBitmap?,
    val title: String,
    val subtitle: String = "",
    val person: Boolean = false,
)

enum class RuletaPhase { Idle, Rolling, Landed }

/**
 * The drum's place, held outside the drawing so a roll survives the card leaving the screen. [roll]
 * counts the times it has been asked to spin; the card watches it.
 */
@Stable
class RuletaState(var count: Int = 0) {
    var reel by mutableFloatStateOf(0f)
    var phase by mutableStateOf(RuletaPhase.Idle)
    var kick by mutableFloatStateOf(0f)
    var pop by mutableFloatStateOf(1f)
    var burst by mutableFloatStateOf(0f)
    var result by mutableIntStateOf(-1)
    var roll by mutableIntStateOf(0)
    var spin by mutableFloatStateOf(0f)
}

/** How far a cover sits from the pointer, wrapped: 0 under it, ±1 one step away. */
internal fun reelDistance(index: Int, reel: Float, count: Int): Float {
    if (count <= 0) return 0f
    val half = count / 2f
    var d = index - reel
    while (d > half) d -= count
    while (d < -half) d += count
    return d
}

/**
 * The card. [covers] is one picture per song, in the drum's order; a null one draws as a blank sleeve
 * until its art arrives. [onPlay] takes the index the drum landed on.
 */
@Composable
fun Ruleta(
    entries: List<RuletaEntry>,
    modifier: Modifier = Modifier,
    state: RuletaState = remember(entries.size) { RuletaState(entries.size) },
    onPlay: (RuletaEntry) -> Unit = {},
) {
    val count = entries.size
    val tints = remember(entries) { entries.map { it.art?.let(::tintOf) ?: DefaultTint } }
    val context = LocalContext.current
    val sounds = remember(context) { RuletaSounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }

    // The drum turns under the colours of the covers either side of the pointer, so the card changes
    // colour as it spins.
    val base = floor(state.reel).toInt()
    val between = state.reel - base
    fun tintAt(offset: Int): RuletaTint = if (count == 0) DefaultTint else tints[(base + offset).mod(count)]
    val here = tintAt(0)
    val next = tintAt(1)
    val lit = lerpColor(here.light, next.light, between)
    val deep = lerpColor(here.deep, next.deep, between)
    val above = lerpColor(tintAt(-1).light, here.light, between)
    val below = lerpColor(next.deep, tintAt(2).deep, between)

    LaunchedEffect(state.roll) {
        if (state.roll == 0 || count < 2) return@LaunchedEffect
        state.phase = RuletaPhase.Rolling
        state.result = -1
        val from = state.reel
        val steps = Random.nextInt(10, 17)
        val landing = (from.roundToInt() + steps).toFloat()
        val duration = Random.nextInt(MinRollMillis, MaxRollMillis + 1)
        coroutineScope {
            var last = floor(from)
            animate(from, landing, animationSpec = tween(duration, easing = RollEasing)) { v, _ ->
                state.reel = v
                state.spin = abs(v - last)
                val tick = floor(v)
                if (tick != last) {
                    last = tick
                    sounds.tick()
                    launch {
                        state.kick = 1f
                        animate(1f, 0f, animationSpec = spring(dampingRatio = 0.4f, stiffness = 900f)) { k, _ -> state.kick = k }
                    }
                }
            }
            state.spin = 0f
            state.reel = landing
            state.result = landing.roundToInt().mod(count)
            state.phase = RuletaPhase.Landed
            sounds.win()
            launch {
                state.pop = 1f
                animate(1f, 1.1f, animationSpec = tween(120)) { p, _ -> state.pop = p }
                animate(1.1f, 1f, animationSpec = spring(dampingRatio = 0.35f, stiffness = 320f)) { p, _ -> state.pop = p }
            }
            launch {
                state.burst = 0.001f
                animate(0.001f, 1f, animationSpec = tween(1100, easing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f))) { b, _ -> state.burst = b }
                state.burst = 0f
            }
            onPlay(entries[state.result])
        }
    }

    val shape = remember(count) { RoundedCornerShape(CoverCorner.dp) }

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val unit = maxHeight.value / DesignHeight
        val focus = (unit * FocusSize).dp

        RuletaField(lit = lit, deep = deep, above = above, below = below, time = 0f, burst = state.burst, modifier = Modifier.fillMaxSize())

        // The covers, one per song, tipped away from the middle like a drum.
        entries.forEachIndexed { index, entry ->
            val d = reelDistance(index, state.reel, count)
            val near = (1f - abs(d)).coerceIn(0f, 1f)
            val landed = if (near > 0.5f) state.pop else 1f
            val scale = (ItemSize + (FocusSize - ItemSize) * near) / FocusSize * landed
            val stretch = 1f + (state.spin / 120f).coerceAtMost(0.1f)
            val slots = d * Pitch + FocusGap * d.coerceIn(-1f, 1f)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (unit * Overhang).dp, y = (unit * CenterY).dp - focus / 2)
                    .size(focus)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale * stretch
                        transformOrigin = TransformOrigin(1f, 0.5f)
                        translationY = slots.dp.toPx()
                        rotationX = (-d * 18f).coerceIn(-50f, 50f)
                        cameraDistance = 14f * density
                        alpha = (2.7f - abs(d)).coerceIn(0f, 1f)
                    }
                    .clip(if (entry.person) RoundedCornerShape(50) else shape),
            ) {
                if (entry.art != null) {
                    Image(bitmap = entry.art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(Ink.White))
                }
                if (entry.person) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Ink.Black.copy(alpha = 0.18f)),
                    )
                }
            }
        }

        // The card's own shading at the top and foot, so the drum reads as a drum.
        Box(Modifier.fillMaxSize().drawBehind {
            val h = size.height
            drawRect(
                Brush.verticalGradient(
                    0f to Ink.Black.copy(alpha = 0.85f),
                    TopShadeEnd to Color.Transparent,
                ),
                size = androidx.compose.ui.geometry.Size(size.width, h * TopShadeEnd),
            )
            drawRect(
                Brush.verticalGradient(
                    BottomShadeStart to Color.Transparent,
                    1f to Ink.Black,
                ),
                topLeft = Offset(0f, h * BottomShadeStart),
                size = androidx.compose.ui.geometry.Size(size.width, h * (1f - BottomShadeStart)),
            )
        })

        // The pointer, knocked back by every cover that ticks past it.
        Canvas(
            Modifier
                .offset(x = (unit * (PointerX - PointerWidth / 2f)).dp, y = (unit * (PointerY - PointerHeight / 2f)).dp)
                .size(width = (unit * PointerWidth).dp, height = (unit * PointerHeight).dp)
                .graphicsLayer {
                    translationX = -state.kick * 7.dp.toPx()
                    rotationZ = -state.kick * 9f
                    val win = state.burst
                    val pop = if (win > 0f) 1f + 0.18f * sin(win * PI.toFloat()) else 1f
                    scaleX = pop
                    scaleY = pop
                },
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.06f, h * 0.08f)
                lineTo(w * 0.06f, h * 0.92f)
                lineTo(w * 0.94f, h * 0.5f)
                close()
            }
            drawPath(path, PointerColor)
            drawPath(path, PointerColor, style = Stroke(width = h * 0.1f, join = StrokeJoin.Round))
        }

        // The big cover is the roll key.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (unit * Overhang).dp, y = (unit * CenterY).dp - focus / 2)
                .size(focus)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = state.phase != RuletaPhase.Rolling,
                ) { state.roll++ },
        )

        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.62f).padding(start = 20.dp, bottom = 22.dp)) {
            Txt("AL AZAR", Type.Label, color = Ink.White.copy(alpha = 0.72f))
            Spacer(Modifier.size(6.dp))
            val rolling = state.phase == RuletaPhase.Rolling
            val landed = if (rolling) null else entries.getOrNull(state.result)?.let { entry ->
                if (entry.subtitle.isEmpty()) entry.title else entry.title + " - " + entry.subtitle
            }
            Txt(
                landed ?: "Una canción al azar",
                Type.Display,
                color = Ink.White,
                maxLines = 2,
            )
            Spacer(Modifier.size(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Ink.White.copy(alpha = if (rolling) 0.08f else 0.16f))
                    .clickable(enabled = !rolling) { state.roll++ }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                RuletaDie(spinning = rolling)
                Txt(if (rolling) "Girando" else "Girar", Type.LabelLarge, color = Ink.White.copy(alpha = if (rolling) 0.5f else 1f))
            }
        }
    }
}

/** The die on the roll key: a white rounded square showing five, tumbling while the drum spins. */
@Composable
private fun RuletaDie(spinning: Boolean) {
    var turn by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            while (true) {
                animate(turn, turn + 360f, animationSpec = tween(620, easing = androidx.compose.animation.core.LinearEasing)) { v, _ -> turn = v }
            }
        } else {
            val rest = (turn / 90f).roundToInt() * 90f
            animate(turn, rest, animationSpec = spring(dampingRatio = 0.45f, stiffness = 300f)) { v, _ -> turn = v }
        }
    }
    Canvas(Modifier.size(21.dp).graphicsLayer { rotationZ = turn }) {
        drawRoundRect(color = Ink.White, cornerRadius = CornerRadius(4.5.dp.toPx()))
        val pip = 2.1.dp.toPx()
        val near = size.width * 0.28f
        val far = size.width * 0.72f
        val mid = size.width / 2f
        listOf(
            Offset(near, near), Offset(far, near),
            Offset(mid, mid),
            Offset(near, far), Offset(far, far),
        ).forEach { drawCircle(color = PipColor, radius = pip, center = it) }
    }
}

/**
 * The card's colour: the wash, a light wandering under the words and the glow behind the big cover,
 * all tinted by the covers either side of the pointer so the card changes colour as the drum turns.
 * Gradients rather than one shader pass, the way Mochy draws it below Android 13.
 */
@Composable
private fun RuletaField(lit: Color, deep: Color, above: Color, below: Color, time: Float, burst: Float, modifier: Modifier) {
    Box(
        modifier.drawBehind {
            val w = size.width
            val h = size.height
            val t = time
            // The deep colour fills the card and lightens towards the top right; the light sways so the
            // card never sits still.
            val sway = sin(t * 0.35f) * w * 0.12f
            drawRect(
                Brush.linearGradient(
                    listOf(lerpColor(deep, lit, 0.55f), lerpColor(deep, lit, 0.22f), deep),
                    start = Offset(w * 0.85f + sway, 0f),
                    end = Offset(w * 0.15f - sway, h),
                ),
            )
            // The colours of the covers either side of the pointer, drifting through the middle band.
            val bloomA = Offset(w * (0.30f + 0.16f * sin(t * 0.17f + 0.7f)), h * (0.40f + 0.08f * cos(t * 0.23f)))
            drawCircle(
                Brush.radialGradient(listOf(above.copy(alpha = 0.62f), Color.Transparent), center = bloomA, radius = w * 0.68f),
                radius = w * 0.68f,
                center = bloomA,
            )
            val bloomB = Offset(w * (0.72f + 0.12f * sin(t * 0.13f + 2.1f)), h * (0.64f + 0.07f * sin(t * 0.29f + 0.4f)))
            drawCircle(
                Brush.radialGradient(listOf(below.copy(alpha = 0.55f), Color.Transparent), center = bloomB, radius = w * 0.72f),
                radius = w * 0.72f,
                center = bloomB,
            )
            // A second light wandering on the left, under the words.
            val wanderX = w * (0.18f + 0.08f * sin(t * 0.23f))
            val wanderY = h * (0.55f + 0.1f * sin(t * 0.31f + 1.3f))
            val wanderR = w * 0.7f
            drawCircle(
                Brush.radialGradient(
                    listOf(lit.copy(alpha = 0.32f), lit.copy(alpha = 0.1f), Color.Transparent),
                    center = Offset(wanderX, wanderY),
                    radius = wanderR,
                ),
                radius = wanderR,
                center = Offset(wanderX, wanderY),
            )
            // The glow behind the big cover: breathing at rest, flaring on a win.
            val unit = h / DesignHeight
            val focusPx = unit * FocusSize
            val overhangPx = unit * Overhang
            val glowX = w + overhangPx - focusPx / 2f
            val glowY = unit * CenterY + sin(t * 0.8f) * focusPx * 0.04f
            val flare = if (burst > 0f) sin(burst * PI.toFloat()) * 0.55f else 0f
            val glowR = focusPx * (1.05f + 0.05f * sin(t * 1.4f) + flare)
            drawCircle(
                Brush.radialGradient(
                    listOf(lit.copy(alpha = 0.75f), lit.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(glowX, glowY),
                    radius = glowR,
                ),
                radius = glowR,
                center = Offset(glowX, glowY),
            )
            // The win: a ring that leaves the winner and fades as it grows.
            if (burst > 0f && burst < 1f) {
                drawCircle(
                    color = lerpColor(lit, Color.White, 0.5f).copy(alpha = (1f - burst) * 0.9f),
                    radius = focusPx * (0.55f + burst * 1.1f),
                    center = Offset(glowX, glowY),
                    style = Stroke(width = (1f - burst) * 10.dp.toPx() + 1.dp.toPx()),
                )
            }
        },
    )
}

/** [a] and [b] mixed, [f] 0 for the first and 1 for the second. */
private fun lerpColor(a: Color, b: Color, f: Float): Color {
    val t = f.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t,
    )
}

/**
 * A cover's two colours, read from a tiny grid of its pixels: the brightest saturated one for the
 * glow, the deepest for the wash. Worked out on the phone, nothing sent anywhere.
 */
internal fun tintOf(cover: ImageBitmap): RuletaTint {
    val bitmap = cover.asAndroidBitmap()
    val stepX = (bitmap.width / 12).coerceAtLeast(1)
    val stepY = (bitmap.height / 12).coerceAtLeast(1)
    var bestLight = -1f
    var bestDeep = -1f
    var light = DefaultTint.light
    var deep = DefaultTint.deep
    val hsv = FloatArray(3)
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val c = bitmap.getPixel(x, y)
            android.graphics.Color.colorToHSV(c, hsv)
            val score = hsv[1] * 0.65f + hsv[2] * 0.35f
            if (hsv[2] > 0.35f && score > bestLight) {
                bestLight = score
                val lit = hsv.copyOf()
                lit[1] = lit[1].coerceAtMost(0.8f)
                lit[2] = lit[2].coerceIn(0.78f, 1f)
                light = Color(android.graphics.Color.HSVToColor(lit))
            }
            if (hsv[2] < 0.75f && score > bestDeep) {
                bestDeep = score
                val deepHsv = hsv.copyOf()
                deepHsv[1] = deepHsv[1].coerceAtMost(0.85f)
                deepHsv[2] = deepHsv[2].coerceIn(0.28f, 0.5f)
                deep = Color(android.graphics.Color.HSVToColor(deepHsv))
            }
            x += stepX
        }
        y += stepY
    }
    return RuletaTint(light = light, deep = deep)
}

/**
 * The card's own sounds: the tick a cover makes going past the pointer, and the one it makes when it
 * lands. Short, kept in the pool so a roll can retrigger them, and silent on a phone that will not
 * make a pool at all.
 */
private class RuletaSounds(context: Context) {
    private val pool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }.getOrNull()
    private val tickId: Int = runCatching { pool?.load(context, R.raw.ruleta_tick, 1) ?: 0 }.getOrDefault(0)
    private val winId: Int = runCatching { pool?.load(context, R.raw.ruleta_win, 1) ?: 0 }.getOrDefault(0)

    fun tick() {
        runCatching { pool?.play(tickId, 0.5f, 0.5f, 1, 0, 1f) }
    }

    fun win() {
        runCatching { pool?.play(winId, 0.85f, 0.85f, 1, 0, 1f) }
    }

    fun release() {
        runCatching { pool?.release() }
    }
}
