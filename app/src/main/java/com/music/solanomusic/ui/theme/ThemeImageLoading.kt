package com.music.solanomusic.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes [file] off the main thread so large backgrounds and gallery cards do not
 * hitch the UI. Returns null while loading or on failure.
 *
 * Prefer this over a synchronous remember { BitmapFactory... } in ThemeLayers.
 */
@Composable
fun rememberThemeImage(file: File?, maxSide: Int): ImageBitmap? {
    val path = file?.path
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, maxSide) {
        value = null
        if (path == null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * A gif or animated webp. When [play] is false the drawable is stopped so it
 * does not burn battery with reduce-animation on. Null for still images.
 */
@Composable
fun rememberThemeAnimated(
    file: File?,
    play: Boolean,
): android.graphics.drawable.AnimatedImageDrawable? {
    if (file == null || android.os.Build.VERSION.SDK_INT < 28) return null
    if (file.extension.lowercase() !in setOf("gif", "webp")) return null
    val drawable = remember(file.path) {
        runCatching {
            android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(file))
        }.getOrNull() as? android.graphics.drawable.AnimatedImageDrawable
    }
    DisposableEffect(drawable, play) {
        drawable?.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        if (play) drawable?.start() else drawable?.stop()
        onDispose { drawable?.stop() }
    }
    return drawable
}
