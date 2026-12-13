package com.music.solanomusic.ui.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * What an installed theme changes in the player. The app builds it from the theme's manifest and
 * provides it through [LocalPlayerSkin]; every field left null keeps the player's own look.
 */
@Immutable
class PlayerSkin(
    /** Previous, play, next and the glyphs in the bottom row. */
    val buttonColor: Color? = null,
    /** A lit toggle, the like heart, the centre of a CLASSIC play button. */
    val accent: Color? = null,
    /** "PRISM", "RING" or "CLASSIC": how the play button is drawn. */
    val style: String? = null,
    /** "circle", "rounded" or "square": the play disc and the round glyph buttons. Null is a circle. */
    val buttonShape: String? = null,
    /** True paints a theme's button pictures in [buttonColor]; false keeps their own colours. */
    val tintImages: Boolean = false,
    /** Keyed "previous", "play", "pause", "next", "shuffle", "repeat", "repeatOne", "like", "liked". */
    val images: Map<String, ImageBitmap> = emptyMap(),
    val progressActive: Color? = null,
    val progressInactive: Color? = null,
    val progressStyle: String? = null,
    /** Pictures along the played and the unplayed part of the bar; they replace the two colours. */
    val progressActiveImage: ImageBitmap? = null,
    val progressInactiveImage: ImageBitmap? = null,
    /** The bar's height; null follows the style. */
    val progressHeight: Dp? = null,
    /** Paper strips behind the title and the artist line. */
    val titlePlate: PlayerSkinPlate? = null,
    val artistPlate: PlayerSkinPlate? = null,
    /** The bar behind the previous / play / next row. */
    val controls: PlayerSkinControls? = null,
    val background: PlayerSkinBackground? = null,
    /** The album art's corner radius. */
    val coverCorner: androidx.compose.ui.unit.Dp? = null,
    /** "rounded", "circle", "vinyl", "cassette" or "tv"; null leaves the choice to the player's own setting. */
    val coverShape: String? = null,
    /** Spins the cover while playing (the vinyl skin spins by itself). */
    val coverRotate: Boolean = false,
    /** Light around the cover in place of the dark drop shadow; null keeps the shadow. */
    val coverGlow: Color? = null,
    val coverGlowRadius: androidx.compose.ui.unit.Dp? = null,
    /** Cover size against the usual one, 0.7 to 1.15. */
    val coverScale: Float = 1f,
    /** A picture over the cover, and where the cover's window sits in it (fractions of the picture). */
    val coverFrame: ImageBitmap? = null,
    val coverFrameWindow: androidx.compose.ui.geometry.Rect? = null,
    /** Moves the cover from its usual place; the title and the controls stay where they are. */
    val coverOffsetX: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(0f),
    val coverOffsetY: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(0f),
    /** The play button alone; null takes [accent] or [buttonColor] as before. */
    val playColor: Color? = null,
    /** Drawn over the backdrop and under everything else in the player. */
    val stickers: (@Composable () -> Unit)? = null,
    /** Stickers marked "front": drawn over the cover and its frame, not under them. */
    val stickersFront: (@Composable () -> Unit)? = null,
    val lyrics: PlayerSkinLyrics? = null,
)

@Immutable
class PlayerSkinLyrics(
    val color: Color?,
    val image: ImageBitmap? = null,
    val stripImage: ImageBitmap? = null,
    val stripHeight: Dp = 72.dp,
    val stripPadStart: Dp = 44.dp,
    val stripPadEnd: Dp = 16.dp,
    val corners: androidx.compose.ui.unit.Dp,
    val top: androidx.compose.ui.unit.Dp,
    val bottom: androidx.compose.ui.unit.Dp,
    val start: androidx.compose.ui.unit.Dp,
    val end: androidx.compose.ui.unit.Dp,
)

/** The lyrics' own box: the room around them and the colour behind. Nothing without a theme. */
@Composable
internal fun Modifier.skinLyricsBox(): Modifier {
    val l = LocalPlayerSkin.current?.lyrics ?: return this
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(l.corners)
    return this
        .padding(start = l.start, top = l.top, end = l.end, bottom = l.bottom)
        .then(if (l.color != null) Modifier.clip(shape).background(l.color) else Modifier)
        .then(
            if (l.image != null) Modifier.drawBehind { drawStretched(l.image, 0f, 0f, size.width, size.height) } else Modifier,
        )
}

/**
 * The slot of the one-line lyric above the progress bar, drawn on the theme's picture and with
 * room kept for its tab and notch. Nothing without one.
 */
@Composable
internal fun Modifier.skinLyricsStripBox(): Modifier {
    val l = LocalPlayerSkin.current?.lyrics
    val image = l?.stripImage ?: return this
    return this
        .drawBehind { drawStretched(image, 0f, 0f, size.width, size.height) }
        .padding(start = l.stripPadStart, end = l.stripPadEnd)
}

/** Height of the one-line lyric slot: the player's own, or the theme's taller one. */
@Composable
internal fun skinLyricsStripHeight(own: Dp): Dp {
    val l = LocalPlayerSkin.current?.lyrics
    return if (l?.stripImage != null) maxOf(own, l.stripHeight) else own
}

/** A paper strip behind one line of text; it bleeds past the line by the padding on each side. */
@Immutable
class PlayerSkinPlate(
    val image: ImageBitmap,
    val textColor: Color?,
    val center: Boolean,
    val start: Dp,
    val end: Dp,
    val top: Dp,
    val bottom: Dp,
)

internal fun Modifier.skinPlate(plate: PlayerSkinPlate?): Modifier {
    if (plate == null) return this
    return drawBehind {
        drawStretched(
            plate.image,
            -plate.start.toPx(),
            -plate.top.toPx(),
            size.width + plate.start.toPx() + plate.end.toPx(),
            size.height + plate.top.toPx() + plate.bottom.toPx(),
        )
    }
}

/** The control bar: a picture, or a rounded box with a border and a hard offset shadow. */
@Immutable
class PlayerSkinControls(
    val image: ImageBitmap?,
    val color: Color?,
    val border: Color?,
    val borderWidth: Dp,
    val corners: Dp,
    val shadow: Color?,
    val shadowX: Dp,
    val shadowY: Dp,
    val height: Dp,
    val inset: Dp,
)

/** Drawn behind the transport row, centred on it, so a taller play button stands out of the bar. */
@Composable
internal fun Modifier.skinControlsBar(): Modifier {
    val c = LocalPlayerSkin.current?.controls ?: return this
    return drawBehind {
        val barH = c.height.toPx().coerceAtMost(size.height)
        val left = c.inset.toPx()
        val barW = (size.width - 2 * left).coerceAtLeast(0f)
        val top = (size.height - barH) / 2f
        if (c.image != null) {
            drawStretched(c.image, left, top, barW, barH)
        } else {
            val radius = CornerRadius(c.corners.toPx())
            if (c.shadow != null) {
                drawRoundRect(
                    color = c.shadow,
                    topLeft = Offset(left + c.shadowX.toPx(), top + c.shadowY.toPx()),
                    size = Size(barW, barH),
                    cornerRadius = radius,
                )
            }
            if (c.color != null) {
                drawRoundRect(color = c.color, topLeft = Offset(left, top), size = Size(barW, barH), cornerRadius = radius)
            }
            if (c.border != null) {
                val w = c.borderWidth.toPx()
                drawRoundRect(
                    color = c.border,
                    topLeft = Offset(left + w / 2f, top + w / 2f),
                    size = Size(barW - w, barH - w),
                    cornerRadius = radius,
                    style = Stroke(width = w),
                )
            }
        }
    }
}

/** [image] scaled to exactly the rectangle given, in pixels. */
internal fun DrawScope.drawStretched(image: ImageBitmap, left: Float, top: Float, width: Float, height: Float) {
    if (width <= 0f || height <= 0f) return
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

@Immutable
class PlayerSkinBackground(val color: Color, val image: ImageBitmap?, val dim: Float)

/** Null is the player's own look. */
val LocalPlayerSkin = staticCompositionLocalOf<PlayerSkin?> { null }

/** Replaces the artwork backdrop: a colour, and over it the theme's picture and its dim. */
@Composable
internal fun PlayerSkinBackdrop(background: PlayerSkinBackground) {
    Box(Modifier.fillMaxSize().background(background.color)) {
        if (background.image != null) {
            Image(
                bitmap = background.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(background.color.copy(alpha = background.dim.coerceIn(0f, 0.9f))))
        }
    }
}
