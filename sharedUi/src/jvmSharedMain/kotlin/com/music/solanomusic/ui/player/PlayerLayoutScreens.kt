package com.music.solanomusic.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.solanomusic.playback.PlaybackPosition
import com.music.solanomusic.ui.theme.stableStatusBarInsets
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-player layouts drawn over the usual player. The ones that need nothing but plain values live
 * here (Big clock, Timeline); the lyric-driven ones are in PlayerLayoutLyrics.kt (Flow, Poster,
 * Lyrics stage) and the click wheel in PlayerLayoutWheel.kt.
 *
 * The usual player keeps composing underneath, so lyrics, the queue and every drawer still work:
 * the caller hides this layer while lyrics or the queue are open. Which layout may draw at all is
 * decided by [PlayerLayoutPolicy], so a theme that frames the cover never reaches this file.
 *
 * Nothing here knows about songs or the player's state: it gets plain values and slots, so the
 * layouts stay small and the huge player screen only has to hand them over.
 */
@Composable
internal fun PlayerLayoutOverlay(
    layout: PlayerLayout,
    title: String,
    artist: String,
    position: PlaybackPosition,
    durationMs: Long,
    onSeekFraction: (Float) -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    /** The current lyric line and how to follow it; only the lyric-driven layouts read it. */
    lyrics: LayoutLyrics,
    /** Previous / play / next as plain callbacks, for the layouts that draw their own buttons. */
    controls: LayoutControls,
    /** The cover, drawn by the player's own cover composable at the size it is given. */
    cover: @Composable (Modifier) -> Unit,
    /** Previous / play / next, as the player draws them. */
    transport: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (layout) {
        PlayerLayout.CLOCK -> ClockLayout(
            title, artist, onToggleLyrics, onToggleQueue, onOpenMenu, cover, transport, modifier,
        )
        PlayerLayout.TIMELINE -> TimelineLayout(
            title, artist, position, durationMs, onSeekFraction,
            onToggleLyrics, onToggleQueue, onOpenMenu, cover, transport, modifier,
        )
        PlayerLayout.FLOW -> FlowLayout(
            title, artist, lyrics, controls,
            onToggleLyrics, onToggleQueue, onOpenMenu, cover, modifier,
        )
        PlayerLayout.POSTER -> PosterLayout(
            title, artist, position, durationMs, onSeekFraction, lyrics,
            onToggleLyrics, onToggleQueue, onOpenMenu, cover, transport, modifier,
        )
        PlayerLayout.LYRICS_STAGE -> LyricsStageLayout(
            title, artist, position, durationMs, lyrics,
            onToggleLyrics, onToggleQueue, onOpenMenu, cover, transport, modifier,
        )
        PlayerLayout.WHEEL -> WheelLayout(
            title, artist, position, durationMs, onSeekFraction, controls,
            onToggleLyrics, onToggleQueue, onOpenMenu, cover, modifier,
        )
        else -> Unit
    }
}

// ---------------------------------------------------------------------------------- Big clock

@Composable
private fun ClockLayout(
    title: String,
    artist: String,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    transport: @Composable () -> Unit,
    modifier: Modifier,
) {
    val now by rememberWallClock()
    val locale = Locale.getDefault()
    val time = remember(now, locale) { SimpleDateFormat("HH:mm", locale).format(Date(now)) }
    val date = remember(now, locale) { SimpleDateFormat("EEEE, d MMMM", locale).format(Date(now)) }

    LayoutFrame(modifier, Color.Black, onToggleLyrics, onToggleQueue, onOpenMenu) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Read here: inside the Column below the box's own scope is out of reach.
            val clockSize = (maxWidth.value * 0.30f).sp
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = time,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = clockSize,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = date,
                    color = Color.White.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InfoRow(title, artist, 56.dp, cover, Modifier.fillMaxWidth())
                transport()
            }
        }
    }
}

// ---------------------------------------------------------------------------------- Timeline

/** Where the dividing line sits, as a fraction of the screen, at the start and at the end of the song. */
private const val TIMELINE_TOP = 0.30f
private const val TIMELINE_BOTTOM = 0.72f

@Composable
private fun TimelineLayout(
    title: String,
    artist: String,
    position: PlaybackPosition,
    durationMs: Long,
    onSeekFraction: (Float) -> Unit,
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
    // While a finger is on the line the target is shown, and the seek happens on release.
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: liveFraction
    val liveNow by rememberUpdatedState(liveFraction)
    val seekNow by rememberUpdatedState(onSeekFraction)
    val lineFraction = TIMELINE_TOP + (TIMELINE_BOTTOM - TIMELINE_TOP) * shown
    val elapsed = layoutTime((shown * durationMs).toLong())
    val total = layoutTime(durationMs)

    LayoutFrame(
        modifier = modifier,
        base = Color(0xFF1A1A1C),
        onToggleLyrics = onToggleLyrics,
        onToggleQueue = onToggleQueue,
        onOpenMenu = onOpenMenu,
        backdrop = {
            // The listened part, lighter. Drawn past the top edge too, so it also fills the status bar.
            val y = size.height * lineFraction
            drawRect(Color(0xFF2E2E30), Offset(0f, -4000f), Size(size.width, 4000f + y))
            drawRect(Color.White, Offset(0f, y - 1.dp.toPx()), Size(size.width, 2.dp.toPx()))
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val lineY = maxHeight * lineFraction
            val digits = (maxWidth.value * 0.2f).sp
            val digitsBox = maxWidth * 0.26f

            InfoRow(
                title, artist, 62.dp, cover,
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = 84.dp, start = 24.dp, end = 24.dp),
            )
            // Listened, sitting on the line; what the song lasts, hanging under it.
            Box(
                Modifier.offset(y = lineY - digitsBox).fillMaxWidth().height(digitsBox),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(
                    text = elapsed,
                    color = Color.White,
                    fontSize = digits,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(start = 24.dp),
                )
            }
            Box(
                Modifier.offset(y = lineY + 2.dp).fillMaxWidth().height(digitsBox),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = total,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = digits,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(start = 24.dp),
                )
            }
            // Drag up or down to move the line. Starts below the top strip, which stays free so the
            // player can still be pulled down from its handle.
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = maxHeight * 0.2f, bottom = maxHeight * 0.18f)
                    .pointerInput(Unit) {
                        val travel = size.height * 0.68f
                        detectVerticalDragGestures(
                            onDragStart = { dragging = liveNow },
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                dragging = ((dragging ?: liveNow) + dy / travel).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                dragging?.let { seekNow(it) }
                                dragging = null
                            },
                            onDragCancel = { dragging = null },
                        )
                    },
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            ) { transport() }
        }
    }
}

internal fun layoutTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

// ---------------------------------------------------------------------------------- Shared

/**
 * The page every layout sits on: its colour, the dismiss handle, the three top buttons and the
 * system-bar insets the usual player also respects. [backdrop] may draw past the content box,
 * to fill the status bar, and so may [behind], which is composed under the content box altogether
 * (a full-bleed cover).
 */
@Composable
internal fun LayoutFrame(
    modifier: Modifier,
    base: Color,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    backdrop: (DrawScope.() -> Unit)? = null,
    behind: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.background(base)) {
        if (behind != null) behind()
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(stableStatusBarInsets())
                .navigationBarsPadding()
                .then(if (backdrop != null) Modifier.drawBehind(backdrop) else Modifier),
        ) {
            content()
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .width(38.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.7f)),
            )
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LayoutGlyphButton(LayoutGlyph.LYRICS, onToggleLyrics)
                LayoutGlyphButton(LayoutGlyph.QUEUE, onToggleQueue)
                LayoutGlyphButton(LayoutGlyph.MORE, onOpenMenu)
            }
        }
    }
}

@Composable
internal fun InfoRow(
    title: String,
    artist: String,
    coverSize: Dp,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        cover(Modifier.size(coverSize).clip(RoundedCornerShape(coverSize * 0.2f)))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class LayoutGlyph { LYRICS, QUEUE, MORE }

/** A round button with a small drawn glyph, so no icon set is needed. */
@Composable
private fun LayoutGlyphButton(glyph: LayoutGlyph, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val ink = Color.White
            when (glyph) {
                LayoutGlyph.MORE -> {
                    for (i in 0..2) {
                        drawCircle(ink, w * 0.09f, Offset(w * (0.2f + 0.3f * i), w * 0.5f))
                    }
                }
                LayoutGlyph.QUEUE -> {
                    for (i in 0..2) {
                        val y = w * (0.25f + 0.25f * i)
                        drawCircle(ink, w * 0.07f, Offset(w * 0.1f, y))
                        drawLine(ink, Offset(w * 0.3f, y), Offset(w * 0.95f, y), w * 0.1f, StrokeCap.Round)
                    }
                }
                LayoutGlyph.LYRICS -> {
                    drawRoundRect(
                        ink, Offset(w * 0.05f, w * 0.1f), Size(w * 0.9f, w * 0.65f),
                        CornerRadius(w * 0.18f), style = Stroke(w * 0.1f),
                    )
                    drawLine(ink, Offset(w * 0.25f, w * 0.34f), Offset(w * 0.75f, w * 0.34f), w * 0.09f, StrokeCap.Round)
                    drawLine(ink, Offset(w * 0.25f, w * 0.52f), Offset(w * 0.6f, w * 0.52f), w * 0.09f, StrokeCap.Round)
                    drawLine(ink, Offset(w * 0.3f, w * 0.78f), Offset(w * 0.3f, w * 0.95f), w * 0.1f, StrokeCap.Round)
                }
            }
        }
    }
}

/** Wall-clock time, refreshed on the minute. */
@Composable
private fun rememberWallClock(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        val now = System.currentTimeMillis()
        value = now
        delay(60_000L - now % 60_000L + 50L)
    }
}
