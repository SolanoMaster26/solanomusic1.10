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
    /** Stable key for lists and the active-id preference. */
    val key: String get() = dir.name

    /** A file the manifest names, only if it really is inside the theme's folder. */
    fun file(path: String): File? {
        val target = File(dir, path)
        val inside = target.canonicalPath.startsWith(dir.canonicalPath + File.separator)
        return target.takeIf { inside && it.isFile }
    }

    /**
     * Best image for a gallery card: explicit preview in the zip, else the
     * background image, else null (the card shows a colour block).
     */
    fun previewFile(): File? {
        val preview = file("preview.png") ?: file("preview.webp") ?: file("preview.jpg")
        if (preview != null) return preview
        return manifest.background?.image?.let { file(it) }
    }
}

/** Installs theme zips, keeps every pack, and tracks which one is active. */
object ThemePacks {
    private const val FOLDER = "theme_packs"
    private const val MANIFEST = "manifest.json"
    private const val ACTIVE_ID = "theme_packs_active_id"
    /** Stored as the active id when the user chose the app's own look. */
    private const val NONE = ""
    private const val MAX_PACKS = 24
    private const val MAX_ENTRIES = 200
    private const val MAX_FILE = 24L * 1024 * 1024
    private const val MAX_TOTAL = 48L * 1024 * 1024
    private const val MAX_MANIFEST = 256L * 1024
    private val allowed = setOf("json", "ttf", "otf", "png", "jpg", "jpeg", "webp", "gif")

    private val _installed = MutableStateFlow<List<ThemePack>>(emptyList())
    val installed: StateFlow<List<ThemePack>> = _installed.asStateFlow()

    private val _active = MutableStateFlow<ThemePack?>(null)
    val active: StateFlow<ThemePack?> = _active.asStateFlow()

    private var loaded = false

    /** Reads every installed pack once. Broken folders are skipped. */
    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        // The themes that ship inside the app; only the first time, so a deleted one stays deleted.
        runCatching { BuiltInThemes.ensureInstalled(context) }
        val root = File(context.filesDir, FOLDER)
        val packs = root.listFiles()
            ?.filter { it.isDirectory && !it.name.endsWith(".tmp") }
            ?.mapNotNull { dir -> runCatching { read(dir) }.getOrNull() }
            ?.sortedBy { it.manifest.name.lowercase() }
            .orEmpty()
        _installed.value = packs
        val prefs = context.getSharedPreferences("theme_packs", Context.MODE_PRIVATE)
        val activeId = prefs.getString(ACTIVE_ID, null)
        _active.value = when (activeId) {
            // Never chosen: before the gallery only one theme could be installed, and it was in
            // use. Keep that one; the bundled themes alone never switch the look on by themselves.
            null -> packs.filterNot { it.key.startsWith("builtin-") }.maxByOrNull { it.key }
            NONE -> null
            else -> packs.firstOrNull { it.key == activeId }
        }
    }

    /** Make [pack] the one in use, or clear the look when null. */
    fun setActive(context: Context, pack: ThemePack?) {
        _active.value = pack
        context.getSharedPreferences("theme_packs", Context.MODE_PRIVATE)
            .edit()
            .putString(ACTIVE_ID, pack?.key ?: NONE)
            .apply()
    }

    suspend fun install(context: Context, uri: Uri): Result<ThemePack> = withContext(Dispatchers.IO) {
        runCatching {
            val root = File(context.filesDir, FOLDER).apply { mkdirs() }
            val current = root.listFiles()?.count { it.isDirectory && !it.name.endsWith(".tmp") } ?: 0
            require(current < MAX_PACKS) { "Ya hay $MAX_PACKS temas instalados; borra uno antes" }
            // A new folder every time, so a cached font from the last install is never reused.
            val name = System.currentTimeMillis().toString()
            val temp = File(root, "$name.tmp")
            try {
                val input = requireNotNull(context.contentResolver.openInputStream(uri)) {
                    "No se pudo abrir el archivo"
                }
                input.use { unzip(it, temp) }
                read(temp) // Validate before committing.
                val target = File(root, name)
                check(temp.renameTo(target)) { "No se pudo guardar el tema" }
                val pack = read(target)
                // Keep every other pack. If the new zip reuses an id, drop the previous folder.
                val sameId = _installed.value.filter { it.manifest.id == pack.manifest.id && it.key != pack.key }
                sameId.forEach { it.dir.deleteRecursively() }
                val packs = (root.listFiles()
                    ?.filter { it.isDirectory && !it.name.endsWith(".tmp") }
                    ?.mapNotNull { dir -> runCatching { read(dir) }.getOrNull() }
                    ?: emptyList())
                    .sortedBy { it.manifest.name.lowercase() }
                _installed.value = packs
                setActive(context, pack)
                pack
            } finally {
                temp.deleteRecursively()
            }
        }
    }

    /** Delete one pack. If it was active, go back to the normal look. */
    fun remove(context: Context, pack: ThemePack) {
        pack.dir.deleteRecursively()
        val remaining = _installed.value.filter { it.key != pack.key }
        _installed.value = remaining
        if (_active.value?.key == pack.key) {
            setActive(context, null)
        }
    }

    /** Back to the app's own look and drop every installed pack. */
    fun removeAll(context: Context) {
        _active.value = null
        _installed.value = emptyList()
        File(context.filesDir, FOLDER).deleteRecursively()
        context.getSharedPreferences("theme_packs", Context.MODE_PRIVATE)
            .edit().remove(ACTIVE_ID).apply()
    }

    /** Prefer [remove] or [removeAll]. Kept so older call sites still compile. */
    fun remove(context: Context) = removeAll(context)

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
