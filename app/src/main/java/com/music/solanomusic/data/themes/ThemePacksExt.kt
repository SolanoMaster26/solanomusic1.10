package com.music.solanomusic.data.themes

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Helpers layered on ThemePacks. */
object ThemePacksExt {
    suspend fun installFromFile(context: Context, file: File): ThemePack = withContext(Dispatchers.IO) {
        val uri = android.net.Uri.fromFile(file)
        ThemePacks.install(context, uri).getOrThrow()
    }
}
