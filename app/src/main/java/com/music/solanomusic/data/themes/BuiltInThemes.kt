package com.music.solanomusic.data.themes

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object BuiltInThemes {
    private const val ASSET_DIR = "themes/builtin"
    private const val FLAG = "builtin_themes_v1"

    fun ensureInstalled(context: Context, force: Boolean = false) {
        val prefs = context.getSharedPreferences("theme_packs", Context.MODE_PRIVATE)
        if (!force && prefs.getBoolean(FLAG, false)) return
        val root = File(context.filesDir, "theme_packs").apply { mkdirs() }
        val existingIds = root.listFiles()
            ?.filter { it.isDirectory && !it.name.endsWith(".tmp") }
            ?.mapNotNull { dir ->
                runCatching {
                    ThemeManifestParser.parse(File(dir, "manifest.json").readText()).id
                }.getOrNull()
            }
            ?.toSet()
            .orEmpty()

        val names = runCatching { context.assets.list(ASSET_DIR)?.toList().orEmpty() }.getOrDefault(emptyList())
        for (name in names) {
            if (!name.endsWith(".json")) continue
            val text = runCatching {
                context.assets.open("$ASSET_DIR/$name").bufferedReader().readText()
            }.getOrNull() ?: continue
            val manifest = runCatching { ThemeManifestParser.parse(text) }.getOrNull() ?: continue
            if (manifest.id in existingIds && !force) continue
            val dir = File(root, "builtin-${manifest.id}")
            dir.mkdirs()
            File(dir, "manifest.json").writeText(text)
        }
        prefs.edit().putBoolean(FLAG, true).apply()
    }

    suspend fun exportZip(context: Context, manifestJson: String, outFile: File): File =
        withContext(Dispatchers.IO) {
            outFile.parentFile?.mkdirs()
            ZipOutputStream(outFile.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifestJson.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            outFile
        }
}
