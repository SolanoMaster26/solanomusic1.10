package com.music.solanomusic.data

/** Reading and writing M3U / M3U8 playlists. No Android types, so it can be unit tested. */
object M3u {
    data class Entry(val path: String, val label: String? = null, val seconds: Int = -1)

    fun parse(text: String): List<Entry> {
        val entries = mutableListOf<Entry>()
        var label: String? = null
        var seconds = -1
        text.removePrefix("\uFEFF").lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXTINF:") -> {
                    val info = line.removePrefix("#EXTINF:")
                    seconds = info.substringBefore(',').trim().substringBefore(' ').toIntOrNull() ?: -1
                    label = info.substringAfter(',', "").trim().ifEmpty { null }
                }
                line.startsWith("#") -> Unit
                else -> {
                    entries += Entry(line, label, seconds)
                    label = null
                    seconds = -1
                }
            }
        }
        return entries
    }

    fun write(entries: List<Entry>): String = buildString {
        append("#EXTM3U\n")
        entries.forEach { entry ->
            val label = entry.label.orEmpty().replace('\n', ' ').replace('\r', ' ')
            append("#EXTINF:").append(entry.seconds).append(',').append(label).append('\n')
            append(entry.path).append('\n')
        }
    }

    /**
     * Index in [paths] of the file [entry] points at, or -1. The file name must
     * match; among equal names the one sharing the most trailing folders wins,
     * so a playlist written on a PC still finds its songs on the phone.
     */
    fun match(entry: String, paths: List<String?>): Int {
        val wanted = segments(entry)
        if (wanted.isEmpty()) return -1
        var best = -1
        var bestScore = 0
        paths.forEachIndexed { index, path ->
            val have = segments(path ?: return@forEachIndexed)
            var score = 0
            while (score < minOf(wanted.size, have.size) &&
                wanted[wanted.size - 1 - score].equals(have[have.size - 1 - score], ignoreCase = true)
            ) score++
            if (score > bestScore) {
                best = index
                bestScore = score
            }
        }
        return best
    }

    private fun segments(path: String): List<String> {
        val plain = if (path.startsWith("file:", ignoreCase = true)) {
            // A literal '+' in a URI is a plus, not a space.
            runCatching {
                java.net.URLDecoder.decode(path.substring(5).replace("+", "%2B"), "UTF-8")
            }.getOrDefault(path)
        } else {
            path
        }
        return plain.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." && it != ".." }
    }
}
