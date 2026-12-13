package com.music.solanomusic.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.solanomusic.R
import com.music.solanomusic.data.LocalMediaRepository
import com.music.solanomusic.data.M3u
import com.music.solanomusic.data.OfflinePlaylists
import com.music.solanomusic.ui.components.PAGE_GUTTER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Import and export of the device playlists, under "New playlist". */
@Composable
internal fun M3uRows(tint: Color) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { importM3u(context, uri) }
                .onSuccess { (found, total) -> toast(context.getString(R.string.m3u_imported, found, total)) }
                .onFailure { toast(context.getString(R.string.m3u_failed)) }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { exportM3u(context, tree) }
                .onSuccess { toast(context.getString(R.string.m3u_exported, it)) }
                .onFailure { toast(context.getString(R.string.m3u_failed)) }
        }
    }

    Column {
        @Composable
        fun action(label: String, onClick: () -> Unit) = Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = tint,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = PAGE_GUTTER, vertical = 12.dp),
        )
        // "*/*": providers disagree on the MIME type of an .m3u file.
        action(stringResource(R.string.m3u_import)) { importer.launch(arrayOf("*/*")) }
        action(stringResource(R.string.m3u_export)) { exporter.launch(null) }
    }
}

/** Returns how many entries were found on the device, and how many there were. */
internal suspend fun importM3u(context: Context, uri: Uri): Pair<Int, Int> = withContext(Dispatchers.IO) {
    val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
    // .m3u8 is UTF-8; old .m3u files from Windows are often Latin-1.
    val utf8 = bytes.toString(Charsets.UTF_8)
    val entries = M3u.parse(if ('\uFFFD' in utf8) bytes.toString(Charsets.ISO_8859_1) else utf8)
    val library = LocalMediaRepository.getLocalMusic(context)
    val paths = library.map { it.localPath }
    val songs = entries.mapNotNull { library.getOrNull(M3u.match(it.path, paths)) }
    require(songs.isNotEmpty())
    val name = context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
        ?.substringBeforeLast('.') ?: "M3U"
    OfflinePlaylists.create(name, songs)
    songs.size to entries.size
}

private suspend fun exportM3u(context: Context, tree: Uri): Int = withContext(Dispatchers.IO) {
    val folder = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val playlists = OfflinePlaylists.playlists.value.filter { it.songs.isNotEmpty() }
    var written = 0
    playlists.forEach { playlist ->
        val entries = playlist.songs.mapNotNull { song ->
            val path = song.localPath ?: return@mapNotNull null
            M3u.Entry(path, "${song.artist} - ${song.title}")
        }
        if (entries.isEmpty()) return@forEach
        val name = playlist.title.replace(Regex("""[\\/:*?"<>|]"""), "_") + ".m3u8"
        val file = DocumentsContract.createDocument(
            context.contentResolver, folder, "audio/x-mpegurl", name,
        )!!
        context.contentResolver.openOutputStream(file)!!.use { it.write(M3u.write(entries).toByteArray()) }
        written++
    }
    written
}
