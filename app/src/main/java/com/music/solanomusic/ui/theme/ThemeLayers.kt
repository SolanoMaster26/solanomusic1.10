package com.music.solanomusic.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.solanomusic.data.themes.ThemeFloatingImage
import com.music.solanomusic.data.themes.ThemeManifestParser
import com.music.solanomusic.data.themes.ThemePack
import java.io.File
import kotlin.math.max

/** The installed theme, or null for the app's own look. */
val LocalThemePack = staticCompositionLocalOf<ThemePack?> { null }

/** A "#RRGGBB" already checked by [ThemeManifestParser]. */
fun themeColor(value: String): Color = Color(ThemeManifestParser.argb(value))

@Composable
fun rememberThemeImage(file: File?, maxSide: Int): ImageBitmap? = remember(file?.path, maxSide) {
    file?.let {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(it.path, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
            BitmapFactory.decodeFile(it.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }.getOrNull()
    }
}

/** The theme's background image with its dim. Draws nothing without one. */
@Composable
fun ThemeBackground() {
    val pack = LocalThemePack.current ?: return
    val spec = pack.manifest.background ?: return
    val image = rememberThemeImage(pack.file(spec.image), 2048) ?: return
    Box(Modifier.fillMaxSize()) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        val shade = themeColor(pack.manifest.colors.background)
        Box(Modifier.fillMaxSize().background(shade.copy(alpha = spec.dim.coerceIn(0f, 0.9f))))
    }
}

/** The theme's floating images of one layer. None of them takes touches. */
@Composable
fun ThemeFloating(front: Boolean, animate: Boolean) {
    val pack = LocalThemePack.current ?: return
    val items = pack.manifest.floating.filter { it.front == front }
    if (items.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        for (item in items) {
            FloatingImage(item, pack.file(item.image), maxWidth, maxHeight, animate)
        }
    }
}

@Composable
private fun FloatingImage(item: ThemeFloatingImage, file: File?, areaWidth: Dp, areaHeight: Dp, animate: Boolean) {
    val image = rememberThemeImage(file, 768) ?: return
    val width = item.width.coerceIn(16, 320).dp
    val height = width * (image.height.toFloat() / image.width.toFloat())
    val motion = if (animate) Modifier.themeMotion(item) else Modifier
    Image(
        bitmap = image,
        contentDescription = null,
        modifier = Modifier
            .offset(
                x = areaWidth * item.x.coerceIn(0f, 1f) - width / 2,
                y = areaHeight * item.y.coerceIn(0f, 1f) - height / 2,
            )
            .width(width)
            .then(motion)
            .graphicsLayer {
                alpha = item.opacity.coerceIn(0f, 1f)
                rotationZ = item.rotation
            },
    )
}

@Composable
private fun Modifier.themeMotion(item: ThemeFloatingImage): Modifier {
    if (item.animate !in setOf("float", "drift", "pulse", "spin")) return this
    val spin = item.animate == "spin"
    val transition = rememberInfiniteTransition(label = "themeMotion")
    val phase by transition.animateFloat(
        initialValue = if (spin) 0f else -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = item.duration.coerceIn(400, 60_000),
                easing = if (spin) LinearEasing else FastOutSlowInEasing,
            ),
            repeatMode = if (spin) RepeatMode.Restart else RepeatMode.Reverse,
        ),
        label = "themePhase",
    )
    val amount = item.amount.coerceIn(0f, 48f)
    // Read inside the layer block, so a frame redraws without recomposing.
    return graphicsLayer {
        when (item.animate) {
            "float" -> translationY = phase * amount.dp.toPx()
            "drift" -> translationX = phase * amount.dp.toPx()
            "pulse" -> {
                val scale = 1f + phase * amount / 100f
                scaleX = scale
                scaleY = scale
            }
            "spin" -> rotationZ = phase * 360f
        }
    }
}
