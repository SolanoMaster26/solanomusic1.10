package com.music.solanomusic.data.themes

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/** An installed theme: its manifest and the folder its files live in. */
data class ThemePack(val manifest: ThemeManifest, val dir: File) {
    /** A file the manifest names, only if it really is inside the theme's folder. */
    fun file(path: String): File? {
        val target = File(dir, path)
        val inside = target.canonicalPath.startsWith(dir.canonicalPath + File.separator)
        return target.takeIf { inside && it.isFile }
    }
}

/** Installs theme zips and holds the one in use. */
object ThemePacks {
    private const val FOLDER = "theme_packs"
    private const val MANIFEST = "manifest.json"
    private const val MAX_ENTRIES = 200
    private const val MAX_FILE = 24L * 1024 * 1024
    private const val MAX_TOTAL = 48L * 1024 * 1024
    private const val MAX_MANIFEST = 256L * 1024
    private val allowed = setOf("json", "ttf", "otf", "png", "jpg", "jpeg", "webp")

    private val _active = MutableStateFlow<ThemePack?>(null)
    val active: StateFlow<ThemePack?> = _active.asStateFlow()

    private var loaded = false

    /** Reads the installed theme once. A broken one is ignored and the normal look stays. */
    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        _active.value = File(context.filesDir, FOLDER).listFiles()
            ?.filter { it.isDirectory && !it.name.endsWith(".tmp") }
            ?.maxByOrNull { it.name }
            ?.let { dir -> runCatching { read(dir) }.getOrNull() }
    }

    suspend fun install(context: Context, uri: Uri): Result<ThemePack> = withContext(Dispatchers.IO) {
        runCatching {
            val root = File(context.filesDir, FOLDER).apply { mkdirs() }
            // A new folder every time, so a cached font from the last install is never reused.
            val name = System.currentTimeMillis().toString()
            val temp = File(root, "$name.tmp")
            try {
                val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "No se pudo abrir el archivo" }
                input.use { unzip(it, temp) }
                read(temp) // Validate before replacing the theme in use.
                val target = File(root, name)
                check(temp.renameTo(target)) { "No se pudo guardar el tema" }
                val pack = read(target)
                root.listFiles()?.filter { it != target }?.forEach { it.deleteRecursively() }
                _active.value = pack
                pack
            } finally {
                temp.deleteRecursively()
            }
        }
    }

    /** Back to the app's own look. */
    fun remove(context: Context) {
        _active.value = null
        File(context.filesDir, FOLDER).deleteRecursively()
    }

    private fun read(dir: File): ThemePack {
        val file = File(dir, MANIFEST)
        require(file.isFile) { "El zip no trae manifest.json en la raíz" }
        require(file.length() <= MAX_MANIFEST) { "manifest.json es demasiado grande" }
        val pack = ThemePack(ThemeManifestParser.parse(file.readText()), dir)
        pack.manifest.files().forEach {
            require(pack.file(it) != null) { "Falta el archivo $it" }
        }
        return pack
    }

    private fun unzip(input: InputStream, dir: File) {
        dir.mkdirs()
        val base = dir.canonicalPath + File.separator
        var entries = 0
        var total = 0L
        ZipInputStream(input).use { zip ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val entry = zip.nextEntry ?: break
                require(++entries <= MAX_ENTRIES) { "El zip trae demasiados archivos" }
                if (entry.isDirectory) continue
                if (entry.name.substringAfterLast('.', "").lowercase() !in allowed) continue
                val target = File(dir, entry.name)
                require(target.canonicalPath.startsWith(base)) { "Ruta no permitida en el zip" }
                target.parentFile?.mkdirs()
                var size = 0L
                target.outputStream().use { out ->
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        size += read
                        total += read
                        require(size <= MAX_FILE && total <= MAX_TOTAL) { "El tema es demasiado grande" }
                        out.write(buffer, 0, read)
                    }
                }
            }
        }
    }
}
