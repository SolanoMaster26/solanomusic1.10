package com.music.solanomusic.data.themes

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Remote gallery of theme zips. Default source is a public GitHub raw index;
 * override with [setIndexUrl] if you host your own solano-temas repo.
 *
 * Index shape (JSON array):
 * [
 *   { "id": "...", "name": "...", "author": "...", "description": "...",
 *     "preview": "previews/x.webp", "zip": "zips/x.zip", "dark": true }
 * ]
 */
object ThemeCatalog {
    private const val DEFAULT_INDEX =
        "https://raw.githubusercontent.com/SolanoMaster26/solano-temas/main/index.json"
    private const val MAX_INDEX = 512 * 1024
    private const val MAX_ZIP = 20L * 1024 * 1024
    private const val MAX_PREVIEW = 2L * 1024 * 1024
    private const val CACHE_AGE_MS = 6L * 60 * 60 * 1000

    @Volatile
    private var indexUrl: String = DEFAULT_INDEX

    fun setIndexUrl(url: String) {
        indexUrl = url.trim().ifEmpty { DEFAULT_INDEX }
    }

    data class Entry(
        val id: String,
        val name: String,
        val author: String,
        val description: String,
        val previewUrl: String?,
        val zipUrl: String,
        val dark: Boolean,
    )

    suspend fun load(context: Context, refresh: Boolean = false): List<Entry> = withContext(Dispatchers.IO) {
        val cache = File(context.cacheDir, "theme-catalog-index.json")
        if (!refresh && cache.isFile && System.currentTimeMillis() - cache.lastModified() < CACHE_AGE_MS) {
            return@withContext parse(cache.readText())
        }
        try {
            val text = getText(indexUrl, MAX_INDEX)
            cache.parentFile?.mkdirs()
            cache.writeText(text)
            parse(text)
        } catch (e: Exception) {
            if (cache.isFile) parse(cache.readText()) else throw e
        }
    }

    suspend fun install(context: Context, entry: Entry): Result<ThemePack> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = getBytes(entry.zipUrl, MAX_ZIP)
            val tmp = File(context.cacheDir, "theme-dl-${entry.id}.zip")
            tmp.writeBytes(bytes)
            try {
                val uri = android.net.Uri.fromFile(tmp)
                ThemePacks.install(context, uri).getOrThrow()
            } finally {
                tmp.delete()
            }
        }
    }

    suspend fun previewFile(context: Context, entry: Entry): File? = withContext(Dispatchers.IO) {
        val url = entry.previewUrl ?: return@withContext null
        val dir = File(context.cacheDir, "theme-previews").apply { mkdirs() }
        val ext = url.substringAfterLast('.').let { if (it.length in 3..4) ".$it" else ".img" }
        val target = File(dir, entry.id + ext)
        if (target.isFile && target.length() > 0) return@withContext target
        runCatching {
            target.writeBytes(getBytes(url, MAX_PREVIEW))
            target
        }.getOrNull()
    }

    private fun parse(text: String): List<Entry> {
        val base = indexUrl.substringBeforeLast('/') + "/"
        val arr = JSONArray(text)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val zip = o.optString("zip").ifBlank { continue }
                val preview = o.optString("preview").takeIf { it.isNotBlank() }
                add(
                    Entry(
                        id = id,
                        name = o.optString("name").ifBlank { id },
                        author = o.optString("author"),
                        description = o.optString("description"),
                        previewUrl = preview?.let { if (it.startsWith("http")) it else base + it },
                        zipUrl = if (zip.startsWith("http")) zip else base + zip,
                        dark = o.optBoolean("dark", true),
                    ),
                )
            }
        }
    }

    private fun getText(url: String, max: Int): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    require(out.size() <= max) { "Index too large" }
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun getBytes(url: String, max: Long): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 30000
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    require(total <= max) { "File too large" }
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }
}
