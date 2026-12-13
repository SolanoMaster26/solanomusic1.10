package com.music.solanomusic.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.solanomusic.playback.PlaybackPosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** How much of the song one full turn of the finger covers. */
private const val WHEEL_TURN_MS = 60_000f

/** The inner button's share of the wheel's width. */
private const val WHEEL_CENTRE = 0.38f

private val WheelBody = Color(0xFF2B2B2E)
private val WheelRing = Color(0xFFF0F0F2)
private val WheelInk = Color(0xFF55555A)

/**
 * A click wheel: a small screen on top and a wheel under it. Turn a finger around the ring to move
 * through the song, one turn being a minute of it; the seek happens when the finger lifts. A tap
 * on the wheel's sides does what they say: the top opens the menu, left and right step, the
 * bottom and the middle play and pause.
 */
@Composable
internal fun WheelLayout(
    title: String,
    artist: String,
    position: PlaybackPosition,
    durationMs: Long,
    onSeekFraction: (Float) -> Unit,
    controls: LayoutControls,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier,
) {
    val liveFraction = if (durationMs > 0) {
        (position.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    // While a finger is turning the target is shown, and the seek happens on release.
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: liveFraction
    val liveNow by rememberUpdatedState(liveFraction)
    val seekNow by rememberUpdatedState(onSeekFraction)
    val durationNow by rememberUpdatedState(durationMs)
    val elapsed = layoutTime((shown * durationMs).toLong())
    val total = layoutTime(durationMs)

    LayoutFrame(modifier, WheelBody, onToggleLyrics, onToggleQueue, onOpenMenu) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wheel = minOf(maxWidth * 0.82f, maxHeight * 0.44f)

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = 84.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WheelScreen(title, artist, shown, elapsed, total, cover)
                Spacer(Modifier.weight(1f))
                ClickWheel(
                    diameter = wheel,
                    controls = controls,
                    onOpenMenu = onOpenMenu,
                    onTurnStart = { dragging = liveNow },
                    onTurn = { radians ->
                        val length = durationNow
                        if (length > 0L) {
                            val step = radians / (2f * PI.toFloat()) * (WHEEL_TURN_MS / length)
                            dragging = ((dragging ?: liveNow) + step).coerceIn(0f, 1f)
                        }
                    },
                    onTurnEnd = {
                        dragging?.let { seekNow(it) }
                        dragging = null
                    },
                    onTurnCancel = { dragging = null },
                )
            }
        }
    }
}

@Composable
private fun WheelScreen(
    title: String,
    artist: String,
    fraction: Float,
    elapsed: String,
    total: String,
    cover: @Composable (Modifier) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFE9EDF0))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            cover(Modifier.size(96.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color(0xFF111113),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist,
                    color = Color(0xFF55555A),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFFB9C0C6)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(Color(0xFF3478F6)),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = elapsed,
                color = Color(0xFF55555A),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = total,
                color = Color(0xFF55555A),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ClickWheel(
    diameter: Dp,
    controls: LayoutControls,
    onOpenMenu: () -> Unit,
    onTurnStart: () -> Unit,
    onTurn: (Float) -> Unit,
    onTurnEnd: () -> Unit,
    onTurnCancel: () -> Unit,
) {
    // The gesture below is keyed on nothing, so it reads the latest of these through state.
    val controlsNow by rememberUpdatedState(controls)
    val menuNow by rememberUpdatedState(onOpenMenu)
    val startNow by rememberUpdatedState(onTurnStart)
    val turnNow by rememberUpdatedState(onTurn)
    val endNow by rememberUpdatedState(onTurnEnd)
    val cancelNow by rememberUpdatedState(onTurnCancel)

    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(WheelRing)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val centre = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.width / 2f
                    // Only a finger that starts on the ring turns it; the middle button only taps.
                    val onRing = (down.position - centre).getDistance() > radius * WHEEL_CENTRE
                    var last = atan2(down.position.y - centre.y, down.position.x - centre.x)
                    var turning = false
                    val released = drag(down.id) { change ->
                        val point = change.position
                        val angle = atan2(point.y - centre.y, point.x - centre.x)
                        if (!turning && onRing &&
                            (point - down.position).getDistance() > viewConfiguration.touchSlop
                        ) {
                            turning = true
                            startNow()
                        }
                        if (turning) {
                            val half = PI.toFloat()
                            var step = angle - last
                            if (step > half) step -= 2f * half
                            if (step < -half) step += 2f * half
                            turnNow(step)
                            change.consume()
                        }
                        last = angle
                    }
                    if (turning) {
                        if (released) endNow() else cancelNow()
                    } else if (released) {
                        wheelTap(down.position - centre, radius, controlsNow, menuNow)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "MENU",
            color = WheelInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = diameter * 0.10f),
        )
        Canvas(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = diameter * 0.08f)
                .size(diameter * 0.12f)
                .alpha(if (controls.previousEnabled) 1f else 0.35f),
        ) { drawTransportGlyph(TransportShape.PREVIOUS, WheelInk) }
        Canvas(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = diameter * 0.08f)
                .size(diameter * 0.12f)
                .alpha(if (controls.nextEnabled) 1f else 0.35f),
        ) { drawTransportGlyph(TransportShape.NEXT, WheelInk) }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = diameter * 0.08f),
        ) {
            Canvas(Modifier.size(diameter * 0.1f)) { drawTransportGlyph(TransportShape.PLAY, WheelInk) }
            Canvas(Modifier.size(diameter * 0.1f)) { drawTransportGlyph(TransportShape.PAUSE, WheelInk) }
        }
        Box(
            Modifier
                .size(diameter * WHEEL_CENTRE)
                .clip(CircleShape)
                .background(WheelBody),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(diameter * 0.14f)) {
                drawTransportGlyph(
                    if (controls.isPlaying) TransportShape.PAUSE else TransportShape.PLAY,
                    Color.White,
                )
            }
        }
    }
}

/** A tap at [offset] from the wheel's centre, on a wheel of [radius]. */
private fun wheelTap(offset: Offset, radius: Float, controls: LayoutControls, openMenu: () -> Unit) {
    if (offset.getDistance() > radius) return
    if (offset.getDistance() < radius * WHEEL_CENTRE) {
        controls.onPlayPause()
        return
    }
    if (abs(offset.x) > abs(offset.y)) {
        if (offset.x < 0f) {
            if (controls.previousEnabled) controls.onPrevious()
        } else {
            if (controls.nextEnabled) controls.onNext()
        }
    } else if (offset.y < 0f) {
        openMenu()
    } else {
        controls.onPlayPause()
    }
}
