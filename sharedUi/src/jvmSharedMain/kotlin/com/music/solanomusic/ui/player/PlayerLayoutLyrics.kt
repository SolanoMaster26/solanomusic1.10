package com.music.solanomusic.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.solanomusic.data.lyrics.LyricLine
import com.music.solanomusic.playback.PlaybackPosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The lyric-driven layouts (Flow, Poster, Lyrics stage), and the pieces the wheel shares with them.
 *
 * They read the lyrics through the player's own clock ([rememberLyricClock]) and the same
 * lines the usual strip shows ([LyricLine], already translated where the reader asked for it),
 * so what they say is always what the usual player would say. Like the other layouts here they
 * get plain values and slots: nothing in this file knows about the player's state.
 */

/** What a lyric layout needs from the player to say the current line. */
internal class LayoutLyrics(
    /** Empty when lyrics are switched off, still loading or missing; see [unavailable]. */
    val lines: List<LyricLine>,
    val trackKey: String,
    val playhead: LyricPlayhead,
    val isPlaying: Boolean,
    val unavailable: Boolean,
    val loadingText: String,
) {
    /** Stamped lines can follow the song. Plain text lyrics can only be read, not followed. */
    val synced: Boolean = lines.any { it.timeMs > 0L }

    val hasLines: Boolean get() = lines.isNotEmpty()
}

/** Previous / play / next, for the layouts that draw their own buttons instead of the transport row. */
internal class LayoutControls(
    val isPlaying: Boolean,
    val isLoading: Boolean,
    val previousEnabled: Boolean,
    val nextEnabled: Boolean,
    val onPrevious: () -> Unit,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
)

/**
 * The line being sung, as an index: -1 before the first stamp, or always for lyrics with no
 * stamps. A state, so reading it in composition recomposes once per line and not once per frame.
 */
@Composable
internal fun rememberLyricIndex(lyrics: LayoutLyrics): State<Int> {
    val lines = lyrics.lines
    val synced = lyrics.synced
    val clock = rememberLyricClock(lyrics.trackKey, lyrics.playhead, lyrics.isPlaying, synced)
    return remember(lines, synced, clock) {
        derivedStateOf {
            if (synced) lines.indexOfLast { it.timeMs <= clock.longValue } else -1
        }
    }
}

private const val NOTE = "\u266A"

/** The text of line [index]; a note for a gap or for the stretch before the first line. */
private fun LayoutLyrics.shownAt(index: Int): String =
    lines.getOrNull(index)?.text?.takeIf { it.isNotBlank() } ?: NOTE

// ------------------------------------------------------------------------------------- Flow

/**
 * The cover full-bleed behind everything, the current line big on top and the controls in a
 * column on the right. With no synced lyrics the song's name takes the line's place.
 */
@Composable
internal fun FlowLayout(
    title: String,
    artist: String,
    lyrics: LayoutLyrics,
    controls: LayoutControls,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier,
) {
    LayoutFrame(
        modifier = modifier,
        base = Color.Black,
        onToggleLyrics = onToggleLyrics,
        onToggleQueue = onToggleQueue,
        onOpenMenu = onOpenMenu,
        // Behind the status bar too, which is why it is not part of the content box.
        behind = {
            cover(Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.70f)),
                        ),
                    ),
            )
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Read here: the nested layouts below cannot reach this box's own scope.
            val lyricSize = (maxWidth.value * 0.095f).coerceIn(26f, 44f).sp
            val showName = lyrics.synced

            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 96.dp),
            ) {
                LyricOrTitle(lyrics, title, artist, TextAlign.Start, lyricSize, 5)
            }
            if (showName) {
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 96.dp, bottom = 20.dp),
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TransportGlyphButton(TransportShape.PREVIOUS, controls.onPrevious, controls.previousEnabled)
                PlayPauseGlyphButton(controls, 64.dp)
                TransportGlyphButton(TransportShape.NEXT, controls.onNext, controls.nextEnabled)
            }
        }
    }
}

// ----------------------------------------------------------------------------------- Poster

/** Room around the cover's circle for the progress ring. */
private val POSTER_RING_PAD = 26.dp

/**
 * The cover cut to a big circle, the current line big under it, and the song's progress as a ring
 * around the circle. Drag along the ring to move; the seek happens on release.
 */
@Composable
internal fun PosterLayout(
    title: String,
    artist: String,
    position: PlaybackPosition,
    durationMs: Long,
    onSeekFraction: (Float) -> Unit,
    lyrics: LayoutLyrics,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    transport: @Composable () -> Unit,
    modifier: Modifier,
) {
    val liveFraction = if (durationMs > 0) {
        (position.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: liveFraction
    val liveNow by rememberUpdatedState(liveFraction)
    val seekNow by rememberUpdatedState(onSeekFraction)
    val elapsed = layoutTime((shown * durationMs).toLong())
    val total = layoutTime(durationMs)

    LayoutFrame(modifier, Color(0xFF101012), onToggleLyrics, onToggleQueue, onOpenMenu) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val disc = minOf(maxWidth * 0.68f, maxHeight * 0.34f)
            val lyricSize = (maxWidth.value * 0.085f).coerceIn(24f, 38f).sp
            val showName = lyrics.synced

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = 84.dp, bottom = 16.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(disc + POSTER_RING_PAD * 2)
                        .pointerInput(disc) {
                            val centre = Offset(size.width / 2f, size.height / 2f)
                            // Anywhere from just inside the cover's edge out to the ring.
                            val reach = size.width / 2f - POSTER_RING_PAD.toPx() - 12.dp.toPx()
                            var active = false
                            detectDragGestures(
                                onDragStart = { start ->
                                    active = (start - centre).getDistance() >= reach
                                    if (active) dragging = ringFraction(start, centre)
                                },
                                onDrag = { change, _ ->
                                    if (active) {
                                        change.consume()
                                        val before = dragging ?: liveNow
                                        dragging = unwrapped(before, ringFraction(change.position, centre))
                                    }
                                },
                                onDragEnd = {
                                    if (active) dragging?.let { seekNow(it) }
                                    dragging = null
                                    active = false
                                },
                                onDragCancel = {
                                    dragging = null
                                    active = false
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    cover(Modifier.size(disc).clip(CircleShape))
                    Canvas(Modifier.fillMaxSize()) {
                        val ringRadius = size.minDimension / 2f - POSTER_RING_PAD.toPx() + 13.dp.toPx()
                        val centre = Offset(size.width / 2f, size.height / 2f)
                        val topLeft = Offset(centre.x - ringRadius, centre.y - ringRadius)
                        val box = Size(ringRadius * 2f, ringRadius * 2f)
                        val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(Color.White.copy(alpha = 0.18f), -90f, 360f, false, topLeft, box, style = stroke)
                        drawArc(Color.White, -90f, 360f * shown, false, topLeft, box, style = stroke)
                        val angle = ((-90f + 360f * shown) * PI / 180.0).toFloat()
                        drawCircle(
                            Color.White,
                            8.dp.toPx(),
                            Offset(centre.x + ringRadius * cos(angle), centre.y + ringRadius * sin(angle)),
                        )
                    }
                }
                Text(
                    text = "$elapsed / $total",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LyricOrTitle(lyrics, title, artist, TextAlign.Center, lyricSize, 4)
                }
                if (showName) {
                    Text(
                        text = "$title \u00B7 $artist",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                transport()
            }
        }
    }
}

/** 0 at twelve o'clock, growing clockwise to 1. */
private fun ringFraction(point: Offset, centre: Offset): Float {
    val turn = (2.0 * PI).toFloat()
    val angle = atan2(point.x - centre.x, -(point.y - centre.y))
    return (if (angle < 0f) angle + turn else angle) / turn
}

/**
 * Keeps a drag that crosses twelve o'clock from jumping to the other end: a step of more than
 * half the ring is the finger going past the top, so it stops at the end it was heading for.
 */
private fun unwrapped(before: Float, next: Float): Float = when {
    next - before > 0.5f -> 0f
    before - next > 0.5f -> 1f
    else -> next
}

// ------------------------------------------------------------------------------ Lyrics stage

/**
 * The lyrics take the whole stage: every line, the one being sung lit and the rest fading with
 * distance, scrolled to keep it near the top third. The cover and the controls stay small.
 */
@Composable
internal fun LyricsStageLayout(
    title: String,
    artist: String,
    position: PlaybackPosition,
    durationMs: Long,
    lyrics: LayoutLyrics,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    transport: @Composable () -> Unit,
    modifier: Modifier,
) {
    LayoutFrame(modifier, Color(0xFF0E0E10), onToggleLyrics, onToggleQueue, onOpenMenu) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val lyricSize = (maxWidth.value * 0.08f).coerceIn(24f, 36f).sp

            StageLyrics(
                lyrics, title, artist, lyricSize,
                Modifier
                    .fillMaxSize()
                    .padding(top = 150.dp, bottom = 124.dp),
            )
            InfoRow(
                title, artist, 44.dp, cover,
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = 84.dp, start = 24.dp, end = 24.dp),
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StageProgress(position, durationMs)
                transport()
            }
        }
    }
}

/** A thin line of progress. Its own composable, so the twice-a-second reading recomposes only it. */
@Composable
private fun StageProgress(position: PlaybackPosition, durationMs: Long) {
    val fraction = if (durationMs > 0) {
        (position.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f)),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(Color.White),
        )
    }
}

@Composable
private fun StageLyrics(
    lyrics: LayoutLyrics,
    title: String,
    artist: String,
    fontSize: TextUnit,
    modifier: Modifier,
) {
    if (!lyrics.hasLines) {
        Box(modifier, contentAlignment = Alignment.Center) {
            LyricOrTitle(lyrics, title, artist, TextAlign.Center, fontSize, 3)
        }
        return
    }
    val index by rememberLyricIndex(lyrics)
    val list = rememberLazyListState()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val anchor = with(density) { (maxHeight * 0.3f).roundToPx() }
        val tail = maxHeight
        LaunchedEffect(index, anchor) {
            if (lyrics.synced && index >= 0) list.animateScrollToItem(index, -anchor)
        }
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(bottom = tail),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(lyrics.lines) { position, line ->
                StageLine(
                    text = line.text,
                    distance = if (lyrics.synced) abs(position - index) else 0,
                    fontSize = fontSize,
                )
            }
        }
    }
}

@Composable
private fun StageLine(text: String, distance: Int, fontSize: TextUnit) {
    val target = when (distance) {
        0 -> 1f
        1 -> 0.55f
        2 -> 0.4f
        else -> 0.28f
    }
    val alpha by animateFloatAsState(targetValue = target, animationSpec = tween(300), label = "stageLine")
    Text(
        text = text.ifBlank { NOTE },
        color = Color.White.copy(alpha = alpha),
        fontSize = fontSize,
        lineHeight = fontSize * 1.15f,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

// ---------------------------------------------------------------------------------- Shared

/**
 * The current line big, or — with no synced lyrics to follow — the song's own name in its place,
 * so a layout built around the lyrics is never empty.
 */
@Composable
internal fun LyricOrTitle(
    lyrics: LayoutLyrics,
    title: String,
    artist: String,
    textAlign: TextAlign,
    fontSize: TextUnit,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    val index by rememberLyricIndex(lyrics)
    if (lyrics.synced) {
        Crossfade(
            targetState = index,
            modifier = modifier,
            animationSpec = tween(220),
            label = "layoutLyric",
        ) { shownIndex ->
            Text(
                text = lyrics.shownAt(shownIndex),
                color = Color.White,
                fontSize = fontSize,
                lineHeight = fontSize * 1.12f,
                fontWeight = FontWeight.Bold,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val side = if (textAlign == TextAlign.Center) {
            Alignment.CenterHorizontally
        } else {
            Alignment.Start
        }
        Column(modifier, horizontalAlignment = side) {
            Text(
                text = title,
                color = Color.White,
                fontSize = fontSize,
                lineHeight = fontSize * 1.12f,
                fontWeight = FontWeight.Bold,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal enum class TransportShape { PREVIOUS, PLAY, PAUSE, NEXT }

/** Previous / play / pause / next, drawn in the current draw scope's whole size. */
internal fun DrawScope.drawTransportGlyph(glyph: TransportShape, ink: Color) {
    val w = size.width
    val h = size.height
    when (glyph) {
        TransportShape.PLAY -> drawPath(
            Path().apply {
                moveTo(w * 0.25f, h * 0.15f)
                lineTo(w * 0.85f, h * 0.5f)
                lineTo(w * 0.25f, h * 0.85f)
                close()
            },
            ink,
        )
        TransportShape.PAUSE -> {
            drawRoundRect(ink, Offset(w * 0.2f, h * 0.15f), Size(w * 0.22f, h * 0.7f), CornerRadius(w * 0.05f))
            drawRoundRect(ink, Offset(w * 0.58f, h * 0.15f), Size(w * 0.22f, h * 0.7f), CornerRadius(w * 0.05f))
        }
        TransportShape.NEXT -> {
            drawPath(
                Path().apply {
                    moveTo(w * 0.12f, h * 0.2f)
                    lineTo(w * 0.68f, h * 0.5f)
                    lineTo(w * 0.12f, h * 0.8f)
                    close()
                },
                ink,
            )
            drawRoundRect(ink, Offset(w * 0.74f, h * 0.2f), Size(w * 0.13f, h * 0.6f), CornerRadius(w * 0.03f))
        }
        TransportShape.PREVIOUS -> {
            drawPath(
                Path().apply {
                    moveTo(w * 0.88f, h * 0.2f)
                    lineTo(w * 0.32f, h * 0.5f)
                    lineTo(w * 0.88f, h * 0.8f)
                    close()
                },
                ink,
            )
            drawRoundRect(ink, Offset(w * 0.13f, h * 0.2f), Size(w * 0.13f, h * 0.6f), CornerRadius(w * 0.03f))
        }
    }
}

/** A round button with a drawn transport glyph, so no icon set is needed. */
@Composable
internal fun TransportGlyphButton(
    glyph: TransportShape,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 56.dp,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.42f)) { drawTransportGlyph(glyph, Color.White) }
    }
}

/** Play or pause, or a spinner while the stream resolves, when a play glyph would be a lie. */
@Composable
internal fun PlayPauseGlyphButton(controls: LayoutControls, size: Dp) {
    if (controls.isLoading) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(size * 0.45f),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        }
    } else {
        TransportGlyphButton(
            glyph = if (controls.isPlaying) TransportShape.PAUSE else TransportShape.PLAY,
            onClick = controls.onPlayPause,
            size = size,
        )
    }
}
