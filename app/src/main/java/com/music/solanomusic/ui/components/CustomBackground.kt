package com.music.solanomusic.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.music.solanomusic.data.settings.AppSettings
import java.io.File
import kotlin.math.max

/** Longest side a background is decoded to; more than any phone screen can show. */
private const val MAX_BACKGROUND_SIDE = 2048

/**
 * The user's own background, drawn behind the whole app: a still image, an animated GIF/WebP or
 * a short muted video looping (optionally only a chosen part of it). A dark scrim on top
 * ([AppSettings.customBackgroundDim]) keeps text readable. Draws nothing when no file is set.
 */
@Composable
fun CustomBackground(modifier: Modifier = Modifier) {
    val path by AppSettings.customBackgroundPath.collectAsStateWithLifecycle()
    val isVideo by AppSettings.customBackgroundVideo.collectAsStateWithLifecycle()
    val dim by AppSettings.customBackgroundDim.collectAsStateWithLifecycle()
    val startMs by AppSettings.customBackgroundStartMs.collectAsStateWithLifecycle()
    val endMs by AppSettings.customBackgroundEndMs.collectAsStateWithLifecycle()
    val file = path?.let(::File)?.takeIf { it.isFile } ?: return
    Box(modifier.fillMaxSize()) {
        if (isVideo) LoopingVideo(file, startMs, endMs) else AnimatedOrStillImage(file)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.9f))))
    }
}

@Composable
private fun AnimatedOrStillImage(file: File) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val decoded = remember(file.path) {
        runCatching {
            if (Build.VERSION.SDK_INT >= 28) {
                // ImageDecoder reads the EXIF turn and HEIC/AVIF, which phone cameras (Samsung's
                // especially) produce, and is told to shrink a 50 MP photo to screen size: drawing
                // a bitmap that big is what made some phones show nothing at all.
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    val longest = max(info.size.width, info.size.height)
                    if (longest > MAX_BACKGROUND_SIDE) {
                        val k = MAX_BACKGROUND_SIDE.toFloat() / longest
                        decoder.setTargetSize(
                            (info.size.width * k).toInt().coerceAtLeast(1),
                            (info.size.height * k).toInt().coerceAtLeast(1),
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, bounds)
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_BACKGROUND_SIDE) sample *= 2
                val bmp: Bitmap? = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
                bmp?.let { android.graphics.drawable.BitmapDrawable(null, it) }
            }
        }.getOrNull()
    } ?: return
    val animated = decoded as? AnimatedImageDrawable
    if (animated == null) {
        // A still goes through Compose itself, so it sits in the same layers as the pages.
        val bitmap = (decoded as? android.graphics.drawable.BitmapDrawable)?.bitmap?.asImageBitmap()
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            return
        }
    }
    DisposableEffect(decoded, lifecycle) {
        animated?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        // Only moves while the app is on screen.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> animated?.start()
                Lifecycle.Event.ON_STOP -> animated?.stop()
                else -> Unit
            }
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) animated?.start()
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            animated?.stop()
        }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageDrawable(decoded)
            }
        },
        update = {
            it.setImageDrawable(decoded)
            animated?.start()
        },
    )
}

@Composable
private fun LoopingVideo(file: File, startMs: Long, endMs: Long) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val player = remember(file.path) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ALL
            // No audio focus is ever requested: a muted backdrop must never interrupt the music.
        }
    }
    // Re-cut without rebuilding the player when the range slider moves.
    DisposableEffect(player, startMs, endMs) {
        val clip = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs.coerceAtLeast(0L))
            .apply { if (endMs > startMs) setEndPositionMs(endMs) }
            .build()
        player.setMediaItem(
            MediaItem.Builder().setUri(android.net.Uri.fromFile(file)).setClippingConfiguration(clip).build(),
        )
        player.prepare()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) player.play()
        onDispose { }
    }
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> player.play()
                Lifecycle.Event.ON_STOP -> player.pause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            player.release()
        }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            // A TextureView lives in the normal view tree, so Compose layers above it (and the
            // glass bars that sample the page) treat it like any other content. A SurfaceView
            // sits behind the window and disappears under every opaque layer.
            val view = TextureView(ctx)
            var videoSize = VideoSize.UNKNOWN
            fun crop() {
                val vw = videoSize.width.toFloat()
                val vh = videoSize.height.toFloat()
                val w = view.width.toFloat()
                val h = view.height.toFloat()
                if (vw <= 0f || vh <= 0f || w <= 0f || h <= 0f) return
                // Centre-crop: the video fills the view, overflowing on one axis.
                val scale = max(w / vw, h / vh)
                val m = Matrix()
                m.setScale(vw * scale / w, vh * scale / h, w / 2f, h / 2f)
                view.setTransform(m)
            }
            player.addListener(object : Player.Listener {
                override fun onVideoSizeChanged(size: VideoSize) {
                    videoSize = size
                    crop()
                }
            })
            view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> crop() }
            view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                    player.setVideoSurface(Surface(st))
                    crop()
                }
                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = crop()
                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                    player.clearVideoSurface()
                    return true
                }
                override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
            }
            view
        },
    )
}
