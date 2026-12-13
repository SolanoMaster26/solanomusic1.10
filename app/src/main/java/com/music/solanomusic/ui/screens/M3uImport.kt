package com.music.solanomusic.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.music.solanomusic.R
import kotlinx.coroutines.launch

/** Returns what to call when "Import M3U playlist" is tapped. */
@Composable
internal fun rememberM3uImport(): () -> Unit {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { importM3u(context, uri) }
                .onSuccess { (found, total) -> toast(context.getString(R.string.m3u_imported, found, total)) }
                .onFailure { toast(context.getString(R.string.m3u_failed)) }
        }
    }
    // "*/*": providers disagree on the MIME type of an .m3u file.
    fun pick() = picker.launch(arrayOf("*/*"))

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    // The songs are matched against the device library, which needs this.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pick() else toast(context.getString(R.string.m3u_failed))
    }
    return {
        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            pick()
        } else {
            permission.launch(audioPermission)
        }
    }
}
