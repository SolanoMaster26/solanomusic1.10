package com.music.solanomusic.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dresses the square cover as an object: a record on a turntable, a cassette or a little TV.
 * Everything is drawn inside the cover's own square, so the player's layout, gestures and
 * collapse animations see exactly the sleeve they always did.
 *
 * Skins: NONE, VINYL, CASSETTE, TV.
 */
internal object ArtworkSkin {
    const val NONE = "NONE"
    const val VINYL = "VINYL"
    const val CASSETTE = "CASSETTE"
    const val TV = "TV"
    fun active(skin: String) = skin == VINYL || skin == CASSETTE || skin == TV
}

/** Moving parts, held as State so only draw/graphics lambdas read them and nothing recomposes. */
@Stable
internal class SkinMotion(val spin: State<Float>, val arm: State<Float>, val fun_: State<Float>)

/**
 * Spin keeps going while playing and eases to a stop on pause. [lively] (the lyrics are open)
 * spins faster and makes the extras (arm wobble, TV flicker) move, so the small cover is
 * still doing something fun up there.
 */
@Composable
internal fun rememberSkinMotion(isPlaying: Boolean, lively: Boolean, reduceMotion: Boolean): SkinMotion {
    val speed by animateFloatAsState(
        targetValue = when {
            reduceMotion || !isPlaying -> 0f
            lively -> 300f
            else -> 100f
        },
        animationSpec = tween(900),
        label = "skinSpeed",
    )
    val arm = animateFloatAsState(
        targetValue = if (isPlaying) 0f else -70f,
        animationSpec = tween(900),
        label = "skinArm",
    )
    val liveliness = animateFloatAsState(if (lively && isPlaying && !reduceMotion) 1f else 0f, tween(400), label = "skinFun")
    val angle = remember { mutableFloatStateOf(0f) }
    val fx = remember { mutableFloatStateOf(0f) }
    val currentSpeed = rememberUpdatedState(speed)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    val v = currentSpeed.value
                    if (v > 0.5f) {
                        angle.floatValue = (angle.floatValue + v * dt) % 360f
                        fx.floatValue += dt
                    }
                }
                last = now
            }
        }
    }
    val funState = remember(liveliness, fx) {
        object : State<Float> {
            // Wobble in -1..1 scaled by how lively it is; reads both states at draw time.
            override val value: Float get() = sin(fx.floatValue * 9f) * liveliness.value
        }
    }
    return remember(angle, arm, funState) { SkinMotion(angle, arm, funState) }
}

/**
 * Shrinks, moves, clips and (for the record) turns the real cover into the skin's label or
 * screen. Apply before any drawing modifier on the cover.
 */
internal fun Modifier.skinCover(skin: String, motion: SkinMotion): Modifier = when (skin) {
    ArtworkSkin.VINYL -> graphicsLayer {
        scaleX = 0.42f; scaleY = 0.42f
        shape = CircleShape; clip = true
        rotationZ = motion.spin.value
    }
    ArtworkSkin.CASSETTE -> graphicsLayer {
        scaleX = 0.46f; scaleY = 0.46f
        translationY = -size.height * 0.15f
        shape = RoundedCornerShape(percent = 6); clip = true
    }
    ArtworkSkin.TV -> graphicsLayer {
        scaleX = 0.62f; scaleY = 0.62f
        translationX = -size.width * 0.06f
        translationY = -size.height * 0.04f
        shape = RoundedCornerShape(percent = 10); clip = true
    }
    else -> this
}

/** Everything that sits behind the cover. */
internal fun DrawScope.drawSkinBack(skin: String, motion: SkinMotion) {
    val s = size.minDimension
    when (skin) {
        ArtworkSkin.VINYL -> {
            drawRect(Color(0xFF16141A))
            val c = Offset(s / 2f, s / 2f)
            val r = s * 0.46f
            drawCircle(Color(0xFF0B0B0D), radius = r, center = c)
            // Grooves.
            var g = 0.26f
            while (g < 0.46f) {
                drawCircle(Color.White.copy(alpha = 0.05f), radius = s * g, center = c, style = Stroke(width = s * 0.002f))
                g += 0.018f
            }
            // A turning sheen is what makes the spin readable on a black disc.
            rotate(motion.spin.value, c) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent, 0.08f to Color.White.copy(alpha = 0.16f), 0.16f to Color.Transparent,
                        0.5f to Color.Transparent, 0.58f to Color.White.copy(alpha = 0.12f), 0.66f to Color.Transparent,
                        1f to Color.Transparent, center = c,
                    ),
                    radius = r, center = c,
                )
            }
        }
        ArtworkSkin.CASSETTE -> {
            drawRect(Color(0xFF1B1B1F))
            val pad = s * 0.05f
            drawRoundRect(
                Color(0xFF34343A), topLeft = Offset(pad, pad * 1.4f), size = Size(s - pad * 2, s - pad * 2.8f),
                cornerRadius = CornerRadius(s * 0.05f),
            )
            // Label paper behind the cover.
            drawRoundRect(
                Color(0xFFEDE6D6), topLeft = Offset(s * 0.12f, s * 0.12f), size = Size(s * 0.76f, s * 0.44f),
                cornerRadius = CornerRadius(s * 0.03f),
            )
        }
        ArtworkSkin.TV -> {
            drawRect(Color(0xFF14110F))
            drawRoundRect(
                Color(0xFF5B4636), topLeft = Offset(s * 0.04f, s * 0.12f), size = Size(s * 0.92f, s * 0.78f),
                cornerRadius = CornerRadius(s * 0.07f),
            )
            drawRoundRect(
                Color.Black, topLeft = Offset(s * 0.08f, s * 0.16f), size = Size(s * 0.66f, s * 0.64f),
                cornerRadius = CornerRadius(s * 0.05f),
            )
        }
    }
}

/** Everything that sits in front of the cover. */
internal fun DrawScope.drawSkinFront(skin: String, motion: SkinMotion) {
    val s = size.minDimension
    when (skin) {
        ArtworkSkin.VINYL -> {
            val c = Offset(s / 2f, s / 2f)
            // Label rim and spindle.
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = s * 0.21f, center = c, style = Stroke(width = s * 0.006f))
            drawCircle(Color(0xFF16141A), radius = s * 0.016f, center = c)
            // Tonearm: base, arm and headshell, swinging off the record when paused.
            val pivot = Offset(s * 0.86f, s * 0.14f)
            val wobble = motion.fun_.value * 1.6f
            drawCircle(Color(0xFF8A8A92), radius = s * 0.06f, center = pivot)
            drawCircle(Color(0xFF3A3A40), radius = s * 0.03f, center = pivot)
            rotate(motion.arm.value + wobble, pivot) {
                val tip = Offset(s * 0.62f, s * 0.42f)
                drawLine(Color(0xFFD7D7DC), pivot, tip, strokeWidth = s * 0.016f, cap = StrokeCap.Round)
                drawRoundRect(
                    Color(0xFFB9B9C0), topLeft = Offset(tip.x - s * 0.03f, tip.y - s * 0.012f),
                    size = Size(s * 0.06f, s * 0.04f), cornerRadius = CornerRadius(s * 0.01f),
                )
            }
        }
        ArtworkSkin.CASSETTE -> {
            // Tape window with two reels and a few screws.
            drawRoundRect(
                Color(0xFF111114), topLeft = Offset(s * 0.22f, s * 0.62f), size = Size(s * 0.56f, s * 0.2f),
                cornerRadius = CornerRadius(s * 0.1f),
            )
            val left = Offset(s * 0.36f, s * 0.72f)
            val right = Offset(s * 0.64f, s * 0.72f)
            for (centre in listOf(left, right)) {
                drawCircle(Color(0xFFD9D9DE), radius = s * 0.065f, center = centre)
                rotate(motion.spin.value, centre) {
                    for (i in 0 until 6) {
                        val a = i * (PI / 3.0)
                        drawLine(
                            Color(0xFF111114), centre,
                            Offset(centre.x + (cos(a) * s * 0.055f).toFloat(), centre.y + (sin(a) * s * 0.055f).toFloat()),
                            strokeWidth = s * 0.012f,
                        )
                    }
                }
                drawCircle(Color(0xFF111114), radius = s * 0.016f, center = centre)
            }
            drawLine(Color(0xFF5A4636), Offset(left.x, left.y + s * 0.065f), Offset(right.x, right.y + s * 0.065f), strokeWidth = s * 0.006f)
            for (p in listOf(Offset(0.1f, 0.1f), Offset(0.9f, 0.1f), Offset(0.1f, 0.86f), Offset(0.9f, 0.86f))) {
                drawCircle(Color(0xFF8A8A92), radius = s * 0.012f, center = Offset(p.x * s, p.y * s))
            }
        }
        ArtworkSkin.TV -> {
            // Scanlines that crawl while it plays, and a glare across the glass.
            val top = s * 0.16f
            val bottom = s * 0.80f
            val left = s * 0.08f
            val right = s * 0.74f
            var y = top + (motion.spin.value / 360f) * s * 0.02f
            while (y < bottom) {
                drawLine(Color.Black.copy(alpha = 0.16f), Offset(left, y), Offset(right, y), strokeWidth = s * 0.004f)
                y += s * 0.02f
            }
            drawRoundRect(
                Color.White.copy(alpha = 0.06f + 0.05f * motion.fun_.value.coerceAtLeast(0f)),
                topLeft = Offset(left, top), size = Size(s * 0.66f, s * 0.22f), cornerRadius = CornerRadius(s * 0.05f),
            )
            // Knobs, speaker slots, antenna.
            drawCircle(Color(0xFF2A211A), radius = s * 0.045f, center = Offset(s * 0.855f, s * 0.28f))
            drawCircle(Color(0xFF2A211A), radius = s * 0.045f, center = Offset(s * 0.855f, s * 0.43f))
            drawLine(Color(0xFFE7D8C4), Offset(s * 0.855f, s * 0.28f), Offset(s * 0.855f + s * 0.02f, s * 0.25f), strokeWidth = s * 0.008f, cap = StrokeCap.Round)
            for (i in 0 until 4) {
                val yy = s * 0.55f + i * s * 0.04f
                drawLine(Color(0xFF2A211A), Offset(s * 0.8f, yy), Offset(s * 0.91f, yy), strokeWidth = s * 0.012f, cap = StrokeCap.Round)
            }
            val ant = s * 0.12f
            drawLine(Color(0xFFBDBDC4), Offset(s * 0.5f, ant), Offset(s * 0.36f, s * 0.02f), strokeWidth = s * 0.008f, cap = StrokeCap.Round)
            drawLine(Color(0xFFBDBDC4), Offset(s * 0.5f, ant), Offset(s * 0.64f, s * 0.02f), strokeWidth = s * 0.008f, cap = StrokeCap.Round)
        }
    }
}
