package com.music.solanomusic.data.looks

import android.content.Context
import com.music.solanomusic.data.settings.AppSettings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read-only client for Prism's public community index. It sends no device data. */
object CommunityLooks {
    private const val INDEX = "https://raw.githubusercontent.com/Yigder/Prism/main/themes/index.json"
    private const val MAX_BYTES = 1024 * 1024
    private const val MAX_LOOK_FILE = 8 * 1024 * 1024 + 64 * 1024
    private const val MAX_AGE = 6L * 60 * 60 * 1000

    suspend fun load(context: Context, refresh: Boolean = false): List<Look> = withContext(Dispatchers.IO) {
        val cache = java.io.File(context.cacheDir, "prism-community-looks.json")
        if (!refresh && cache.isFile && System.currentTimeMillis() - cache.lastModified() < MAX_AGE) {
            parse(cache.readText())
        } else {
            try {
                val conn = (URL(INDEX).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/json")
                }
                val text = try {
                    val c = conn
                    if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
                    c.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            require(out.size() <= MAX_BYTES) { "Index too large" }
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                } finally {
                    conn.disconnect()
                }
                val result = parse(text)
                cache.parentFile?.mkdirs()
                cache.writeText(text)
                result
            } catch (error: Exception) {
                if (cache.isFile) parse(cache.readText()) else throw error
            }
        }
    }

    /** Fetches a community bundle when the gallery entry offers one, then imports its verified assets. */
    suspend fun fetch(context: Context, look: Look): Look = withContext(Dispatchers.IO) {
        val file = look.galleryFile ?: return@withContext look
        val bytes = getBytes("https://raw.githubusercontent.com/Yigder/Prism/main/themes/$file", MAX_LOOK_FILE.toLong())
        val loaded = importPrismlook(context, ByteArrayInputStream(bytes))
        loaded.copy(id = look.id, name = look.name, note = look.note, galleryFile = file)
    }

    /** Imports Prism's zip format (look.txt + hash-named assets) with size and SHA-1 checks. */
    suspend fun importPrismlook(context: Context, input: InputStream): Look = withContext(Dispatchers.IO) {
        var total = 0
        var look: Look? = null
        val assets = HashMap<String, ByteArray>()
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val bytes = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = zip.read(buffer)
                    if (n < 0) break
                    total += n
                    require(total <= MAX_LOOK_FILE) { "Prism look file exceeds 8 MB" }
                    bytes.write(buffer, 0, n)
                }
                val name = entry.name
                when {
                    name == "look.txt" -> look = LookCode.decode(bytes.toByteArray().decodeToString())
                    name.startsWith("assets/") -> name.removePrefix("assets/").takeIf(HASH::matches)?.let {
                        assets[it] = bytes.toByteArray()
                    }
                }
            }
        }
        val decoded = requireNotNull(look) { "The archive does not contain a valid Prism look" }
        val backdropHashes = Backgrounds.parse(decoded.values[Look.BACKDROPS]).values.mapNotNull(Backgrounds::assetOf)
        val required = (backdropHashes + listOfNotNull(decoded.font)).toSet()
        val directory = java.io.File(context.filesDir, "looks/assets")
        var fontPath: String? = null
        required.forEach { hash ->
            val bytes = assets[hash] ?: return@forEach
            if (sha1(bytes) != hash) return@forEach
            directory.mkdirs()
            val file = java.io.File(directory, hash)
            file.writeBytes(bytes)
            if (hash == decoded.font) fontPath = file.absolutePath
        }
        if (fontPath != null) AppSettings.setCustomFontPath(fontPath)
        decoded
    }

    /** Writes a compatible .prismlook bundle, including the current look's verified hash assets. */
    suspend fun writePrismlook(context: Context, look: Look, output: java.io.OutputStream) = withContext(Dispatchers.IO) {
        val backdropHashes = Backgrounds.parse(look.values[Look.BACKDROPS]).values.mapNotNull(Backgrounds::assetOf)
        val hashes = (backdropHashes + listOfNotNull(look.font)).toSet()
        val assetsDirectory = java.io.File(context.filesDir, "looks/assets")
        val files = hashes.mapNotNull { hash ->
            val file = java.io.File(assetsDirectory, hash).takeIf { HASH.matches(hash) && it.isFile } ?: return@mapNotNull null
            if (sha1(file.readBytes()) != hash) return@mapNotNull null
            hash to file
        }
        require(look.font == null || files.any { it.first == look.font }) { "The look's custom font asset is missing" }
        require(files.sumOf { it.second.length() } <= 8L * 1024 * 1024) { "Look assets exceed Prism's 8 MB limit" }
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("look.txt"))
            zip.write(LookCode.encode(look).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            files.forEach { (hash, file) ->
                zip.putNextEntry(ZipEntry("assets/$hash"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun getBytes(url: String, max: Long): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        return try {
            require(connection.responseCode in 200..299) { "Community server returned HTTP ${connection.responseCode}" }
            val body = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    body.write(buffer, 0, n)
                    require(body.size().toLong() <= max) { "Downloaded file is too large" }
                }
            }
            body.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

    private fun sha1(bytes: ByteArray): String = MessageDigest.getInstance("SHA-1")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    private val HASH = Regex("[0-9a-f]{40}")

    private fun parse(text: String): List<Look> {
        val root = JSONObject(text)
        require(root.optInt("format", 1) <= 1) { "Unsupported gallery format" }
        val entries = root.optJSONArray("looks") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return buildList {
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val id = entry.optString("id")
                if (!id.matches(Regex("[a-z0-9][a-z0-9-]{0,39}")) || !seen.add(id)) continue
                val look = LookCode.decode(entry.optString("code")) ?: continue
                val title = entry.optString("name", look.name)
                    .filterNot(Char::isISOControl).trim().take(Look.MAX_NAME).ifBlank { look.name }
                val author = entry.optString("by").filter { it.isLetterOrDigit() || it in "-_ ." }.take(39)
                val note = entry.optString("note").filterNot(Char::isISOControl).take(80)
                val file = entry.optString("file").takeIf { it == "$id.prismlook" }
                add(look.copy(
                    id = "community-$id",
                    name = title,
                    note = listOfNotNull(author.takeIf(String::isNotBlank)?.let { "by $it" }, note.takeIf(String::isNotBlank)).joinToString(" · "),
                    galleryFile = file,
                ))
            }
        }
    }
}
