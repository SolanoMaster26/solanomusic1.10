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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.solanomusic.data.themes.ThemeFloatingImage
import com.music.solanomusic.data.themes.ThemeManifestParser
import com.music.solanomusic.data.themes.ThemePack
import com.music.solanomusic.ui.player.PlayerSkin
import com.music.solanomusic.ui.player.PlayerSkinBackground
import com.music.solanomusic.ui.player.PlayerSkinLyrics
import java.io.File
import kotlin.math.max

/** The installed theme, or null for the app's own look. */
val LocalThemePack = staticCompositionLocalOf<ThemePack?> { null }

/** A "#RRGGBB" already checked by [ThemeManifestParser]. */
fun themeColor(value: String): Color = Color(ThemeManifestParser.argb(value))

// rememberThemeImage lives in ThemeImageLoading.kt (decodes off the main thread).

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

/** A gif or animated webp, playing for as long as it is on screen. Null for anything else. */
@Composable
private fun rememberThemeAnimated(file: File?): android.graphics.drawable.AnimatedImageDrawable? {
    if (file == null || android.os.Build.VERSION.SDK_INT < 28) return null
    if (file.extension.lowercase() !in setOf("gif", "webp")) return null
    val drawable = remember(file.path) {
        runCatching {
            android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(file))
        }.getOrNull() as? android.graphics.drawable.AnimatedImageDrawable
    }
    androidx.compose.runtime.DisposableEffect(drawable) {
        drawable?.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        drawable?.start()
        onDispose { drawable?.stop() }
    }
    return drawable
}

@Composable
private fun FloatingImage(item: ThemeFloatingImage, file: File?, areaWidth: Dp, areaHeight: Dp, animate: Boolean) {
    val animated = rememberThemeAnimated(file)
    val image = if (animated == null) rememberThemeImage(file, 768) else null
    if (animated == null && image == null) return
    val width = item.width.coerceIn(16, 320).dp
    val ratio = if (animated != null) {
        animated.intrinsicHeight.toFloat() / animated.intrinsicWidth.coerceAtLeast(1).toFloat()
    } else {
        image!!.height.toFloat() / image.width.toFloat()
    }
    val height = width * ratio
    val motion = if (animate) Modifier.themeMotion(item) else Modifier
    val placement = Modifier
        .offset(
            x = anchoredX(item, areaWidth, width),
            y = anchoredY(item, areaHeight, height),
        )
        .width(width)
        .then(motion)
        .graphicsLayer {
            alpha = item.opacity.coerceIn(0f, 1f)
            rotationZ = item.rotation
        }
    if (animated != null) {
        val frame = remember { androidx.compose.runtime.mutableStateOf(0L) }
        androidx.compose.runtime.LaunchedEffect(animated) {
            while (true) androidx.compose.runtime.withFrameNanos { frame.value = it }
        }
        androidx.compose.foundation.Canvas(placement.height(height)) {
            frame.value // read here, so every frame redraws the picture
            animated.setBounds(0, 0, size.width.toInt(), size.height.toInt())
            drawIntoCanvas { canvas -> animated.draw(canvas.nativeCanvas) }
        }
    } else if (image != null) {
        Image(bitmap = image, contentDescription = null, modifier = placement)
    }
}

/**
 * Where a picture's left edge goes. Without an anchor [ThemeFloatingImage.x] is the centre as a
 * fraction of the area; with one it is a margin in dp from the anchored edge.
 */
private fun anchoredX(item: ThemeFloatingImage, area: androidx.compose.ui.unit.Dp, width: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
    val a = item.anchor ?: return area * item.x.coerceIn(0f, 1f) - width / 2
    val margin = item.x.coerceIn(-400f, 400f).dp
    return when {
        a.endsWith("start") || a == "start" -> margin
        a.endsWith("end") || a == "end" -> area - width - margin
        else -> (area - width) / 2 + margin
    }
}

private fun anchoredY(item: ThemeFloatingImage, area: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
    val a = item.anchor ?: return area * item.y.coerceIn(0f, 1f) - height / 2
    val margin = item.y.coerceIn(-400f, 400f).dp
    return when {
        a.startsWith("top") -> margin
        a.startsWith("bottom") -> area - height - margin
        else -> (area - height) / 2 + margin
    }
}

/** The player's stickers: the theme's pictures over its backdrop, behind the controls. */
@Composable
fun ThemePlayerStickers(items: List<ThemeFloatingImage>, pack: ThemePack, animate: Boolean) {
    if (items.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        for (item in items) {
            FloatingImage(item, pack.file(item.image), maxWidth, maxHeight, animate)
        }
    }
}

@Composable
private fun Modifier.themeMotion(item: ThemeFloatingImage): Modifier {
    if (item.animate !in setOf("float", "drift", "pulse", "spin", "sway")) return this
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
            // A slow rock back and forth: amount is the angle each way, in degrees.
            "sway" -> rotationZ = phase * amount
        }
    }
}

/** What the installed theme changes in the player, or null for the player's own look. */
@Composable
fun rememberPlayerSkin(pack: ThemePack?): PlayerSkin? = remember(pack) {
    val spec = pack?.manifest?.player ?: return@remember null
    fun load(path: String, maxSide: Int): ImageBitmap? = pack.file(path)?.let { file ->
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }.getOrNull()
    }
    fun plate(p: com.music.solanomusic.data.themes.ThemePlate): com.music.solanomusic.ui.player.PlayerSkinPlate? =
        load(p.image, 2048)?.let { image ->
            com.music.solanomusic.ui.player.PlayerSkinPlate(
                image = image,
                textColor = p.textColor?.let(::themeColor),
                center = p.center,
                start = p.padStart.coerceIn(0, 80).dp,
                end = p.padEnd.coerceIn(0, 80).dp,
                top = p.padTop.coerceIn(0, 40).dp,
                bottom = p.padBottom.coerceIn(0, 40).dp,
            )
        }
    val buttons = spec.buttons
    val stickers: (@Composable () -> Unit)? = if (spec.stickers.isEmpty()) {
        null
    } else {
        @Composable { ThemePlayerStickers(spec.stickers.filter { !it.front }, pack, animate = true) }
    }
    // Stickers marked "front" go over the cover and its frame (see NowPlayingScreen).
    val stickersFront: (@Composable () -> Unit)? = spec.stickers.filter { it.front }.takeIf { it.isNotEmpty() }?.let { items ->
        @Composable { ThemePlayerStickers(items, pack, animate = true) }
    }
    PlayerSkin(
        buttonColor = buttons?.color?.let(::themeColor),
        accent = buttons?.accent?.let(::themeColor),
        style = buttons?.style,
        buttonShape = buttons?.shape,
        tintImages = buttons?.tint == true,
        images = buttons?.byRole().orEmpty().mapNotNull { (role, path) -> load(path, 256)?.let { role to it } }.toMap(),
        progressActive = spec.progress?.active?.let(::themeColor),
        progressInactive = spec.progress?.inactive?.let(::themeColor),
        progressStyle = spec.progress?.style,
        progressActiveImage = spec.progress?.activeImage?.let { load(it, 2048) },
        progressInactiveImage = spec.progress?.inactiveImage?.let { load(it, 2048) },
        progressHeight = spec.progress?.height?.coerceIn(4, 40)?.dp,
        titlePlate = spec.plates?.title?.let(::plate),
        artistPlate = spec.plates?.artist?.let(::plate),
        controls = spec.controls?.let { c ->
            com.music.solanomusic.ui.player.PlayerSkinControls(
                image = c.image?.let { load(it, 2048) },
                color = c.color?.let(::themeColor),
                border = c.border?.let(::themeColor),
                borderWidth = c.borderWidth.coerceIn(0, 12).dp,
                corners = c.corners.coerceIn(0, 60).dp,
                shadow = c.shadow?.let(::themeColor),
                shadowX = c.shadowX.coerceIn(-24, 24).dp,
                shadowY = c.shadowY.coerceIn(-24, 24).dp,
                height = c.height.coerceIn(40, 120).dp,
                inset = c.inset.coerceIn(0, 120).dp,
            )
        },
        coverCorner = spec.cover?.corners?.let { it.coerceIn(0, 120).dp },
        coverShape = spec.cover?.shape,
        coverRotate = spec.cover?.rotate == true,
        coverGlow = spec.cover?.glow?.let(::themeColor),
        coverGlowRadius = spec.cover?.glowRadius?.coerceIn(0, 40)?.dp,
        coverScale = (spec.cover?.scale ?: 1f).coerceIn(0.4f, 1.15f),
        coverFrame = spec.cover?.frame?.let { load(it.image, 2048) },
        coverOffsetX = (spec.cover?.offsetX ?: 0).coerceIn(-200, 200).dp,
        coverOffsetY = (spec.cover?.offsetY ?: 0).coerceIn(-200, 200).dp,
        coverFrameWindow = spec.cover?.frame?.let { androidx.compose.ui.geometry.Rect(it.left, it.top, it.right, it.bottom) },
        playColor = buttons?.playColor?.let(::themeColor),
        stickers = stickers,
        stickersFront = stickersFront,
        lyrics = spec.lyrics?.let { l ->
            PlayerSkinLyrics(
                color = l.color?.let(::themeColor)?.copy(alpha = l.opacity.coerceIn(0f, 1f)),
                image = l.image?.let { load(it, 2048) },
                stripImage = l.stripImage?.let { load(it, 2048) },
                stripHeight = l.stripHeight.coerceIn(24, 140).dp,
                stripPadStart = l.stripPadStart.coerceIn(0, 200).dp,
                stripPadEnd = l.stripPadEnd.coerceIn(0, 200).dp,
                corners = l.corners.coerceIn(0, 48).dp,
                top = l.top.coerceIn(0, 400).dp,
                bottom = l.bottom.coerceIn(0, 400).dp,
                start = l.start.coerceIn(0, 200).dp,
                end = l.end.coerceIn(0, 200).dp,
            )
        },
        background = spec.background?.let { bg ->
            PlayerSkinBackground(
                color = themeColor(bg.color),
                image = bg.image?.let { load(it, 2048) },
                dim = bg.dim,
            )
        },
    )
}

/**
 * Draws the settings pages with the theme's own settings colours. The pages read the usual
 * Material roles, so recolouring the roles is enough; nothing inside them has to know.
 */
@Composable
fun SettingsSkin(content: @Composable () -> Unit) {
    val spec = LocalThemePack.current?.manifest?.settings
    if (spec == null) {
        content()
        return
    }
    val base = MaterialTheme.colorScheme
    fun pick(value: String?, fallback: Color) = value?.let(::themeColor) ?: fallback
    val scheme = base.copy(
        background = pick(spec.background, base.background),
        onBackground = pick(spec.title, base.onBackground),
        onSurface = pick(spec.title, base.onSurface),
        surfaceVariant = pick(spec.group, base.surfaceVariant),
        onSurfaceVariant = pick(spec.subtitle, base.onSurfaceVariant),
        outline = pick(spec.divider, base.outline),
        primary = pick(spec.accent, base.primary),
    )
    MaterialTheme(colorScheme = scheme, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        val page = spec.background?.let(::themeColor)
        Box(if (page != null) Modifier.fillMaxSize().background(page) else Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalSettingsSpec provides spec) { content() }
        }
    }
}

/** The settings colours that the Material roles do not carry: header, icon and group corners. */
val LocalSettingsSpec = staticCompositionLocalOf<com.music.solanomusic.data.themes.ThemeSettingsSpec?> { null }
