package com.music.solanomusic.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.looks.BuiltInLooks
import com.music.solanomusic.data.looks.CommunityLooks
import com.music.solanomusic.data.looks.Look
import com.music.solanomusic.data.looks.LookApplicator
import com.music.solanomusic.data.looks.LookCode
import com.music.solanomusic.data.looks.LookValue
import com.music.solanomusic.data.settings.AppSettings
import kotlinx.coroutines.launch

/**
 * Gallery of built-in Looks + paste a Prism PRISMLOOK1: code.
 * Applies theme, colours and icons via [LookApplicator].
 */
@Composable
fun LooksPage(
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val activeId by AppSettings.activeLookId.collectAsStateWithLifecycle()
    val activeName by AppSettings.activeLookName.collectAsStateWithLifecycle()
    var community by remember { mutableStateOf<List<Look>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var galleryError by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Look?>(null) }
    var loadingLook by remember { mutableStateOf(false) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open selected file")
                stream.use { CommunityLooks.importPrismlook(context, it) }
            }.onSuccess { preview = it }
                .onFailure { Toast.makeText(context, context.getString(R.string.looks_import_failed), Toast.LENGTH_LONG).show() }
        }
    }
    val fileExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri) ?: error("Cannot write selected file")
                output.use { CommunityLooks.writePrismlook(context, LookApplicator.snapshot(AppSettings), it) }
            }.onFailure { Toast.makeText(context, context.getString(R.string.looks_export_failed), Toast.LENGTH_LONG).show() }
        }
    }

    suspend fun loadGallery(refresh: Boolean) {
        loading = true
        galleryError = false
        runCatching { CommunityLooks.load(context, refresh) }
            .onSuccess { community = it }
            .onFailure { galleryError = true }
        loading = false
    }
    LaunchedEffect(Unit) { loadGallery(refresh = false) }

    preview?.let { look ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(look.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (look.note.isNotBlank()) Text(look.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${look.values.size} appearance settings · ${look.icons.pack} icons")
                    Text("${stringResource(R.string.looks_preview_theme)}: ${LookValue.text(look.values["theme_mode"]) ?: "—"}")
                    Text("${stringResource(R.string.looks_preview_player)}: ${LookValue.text(look.values["player_theme"]) ?: LookValue.text(look.values["player_background"]) ?: "—"}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    LookApplicator.apply(look, AppSettings)
                    preview = null
                    Toast.makeText(context, context.getString(R.string.looks_imported, look.name), Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.looks_apply)) }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text(stringResource(R.string.looks_cancel)) } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.looks_active, activeName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = {
                        val text = clipboard.getText()?.text
                        val look = text?.let { LookCode.decode(it) }
                        if (look != null) {
                            LookApplicator.apply(look, AppSettings)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Toast.makeText(
                                context,
                                context.getString(R.string.looks_imported, look.name),
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.looks_import_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.looks_paste_code))
                }
                TextButton(onClick = {
                    val code = LookCode.encode(LookApplicator.snapshot(AppSettings))
                    clipboard.setText(AnnotatedString(code))
                    Toast.makeText(context, context.getString(R.string.looks_code_copied), Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.looks_copy_code))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.looks_import_file))
                }
                TextButton(onClick = { fileExporter.launch("My Look.prismlook") }) {
                    Text(stringResource(R.string.looks_export_file))
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.looks_built_in),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
        }

        items(BuiltInLooks.all, key = { it.id }) { look ->
            LookCard(
                look = look,
                selected = look.id == activeId || (activeId.isBlank() && look.id == "bitchord"),
                onClick = {
                    LookApplicator.apply(look, AppSettings)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.looks_community), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { scope.launch { loadGallery(refresh = true) } }) { Text(stringResource(R.string.looks_refresh)) }
            }
        }
        if (loading && community.isEmpty()) item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
        if (galleryError && community.isEmpty()) item {
            Text(stringResource(R.string.looks_gallery_offline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(community, key = { it.id }) { look ->
            LookCard(look = look, selected = look.id == activeId, onClick = {
                if (look.galleryFile == null) preview = look else scope.launch {
                    loadingLook = true
                    runCatching { CommunityLooks.fetch(context, look) }
                        .onSuccess { preview = it }
                        .onFailure { Toast.makeText(context, context.getString(R.string.looks_import_failed), Toast.LENGTH_LONG).show() }
                    loadingLook = false
                }
            })
        }

        item {
            if (loadingLook) Text(stringResource(R.string.looks_loading_file), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Text(
                text = stringResource(R.string.looks_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun LookCard(
    look: Look,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val accent = look.values["accent"]?.let { tagged ->
        tagged.removePrefix("i:").toIntOrNull()?.let { Color(it) }
    } ?: MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = look.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (look.note.isNotBlank()) {
                Text(
                    text = look.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "Icons: ${look.icons.pack} · ${look.icons.fill}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = stringResource(R.string.selected),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
