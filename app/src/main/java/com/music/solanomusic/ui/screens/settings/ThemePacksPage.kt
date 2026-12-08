package com.music.solanomusic.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.themes.ThemePacks
import kotlinx.coroutines.launch

/** Install a theme zip, or go back to the normal look. */
@Composable
fun ThemePacksPage(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pack by ThemePacks.active.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val app = context.applicationContext
        scope.launch {
            ThemePacks.install(app, uri).onFailure {
                Toast.makeText(app, app.getString(R.string.theme_pack_failed, it.message.orEmpty()), Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val current = pack?.manifest
        Text(
            text = if (current == null) {
                stringResource(R.string.theme_pack_none)
            } else {
                stringResource(R.string.theme_pack_active, current.name, current.author)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        OutlinedButton(
            onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.theme_pack_install)) }
        if (current != null) {
            OutlinedButton(
                onClick = { ThemePacks.remove(context.applicationContext) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.theme_pack_remove)) }
        }
    }
}
