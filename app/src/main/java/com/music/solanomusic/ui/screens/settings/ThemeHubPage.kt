package com.music.solanomusic.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.themes.BuiltInThemes
import com.music.solanomusic.data.themes.ThemeCatalog
import com.music.solanomusic.data.themes.ThemeEditorState
import com.music.solanomusic.data.themes.ThemePack
import com.music.solanomusic.data.themes.ThemePacks
import com.music.solanomusic.data.themes.ThemePacksExt
import com.music.solanomusic.ui.theme.rememberThemeImage
import com.music.solanomusic.ui.theme.themeColor
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ThemeHubPage(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.theme_tab_mine),
        stringResource(R.string.theme_tab_download),
        stringResource(R.string.theme_tab_edit),
    )
    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            tabs.forEachIndexed { i, title ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
            }
        }
        val pad = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp)
        when (tab) {
            0 -> MyThemesTab(pad)
            1 -> DownloadThemesTab(pad)
            else -> EditThemeTab(pad)
        }
    }
}

@Composable
private fun MyThemesTab(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packs by ThemePacks.installed.collectAsStateWithLifecycle()
    val active by ThemePacks.active.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val app = context.applicationContext
        scope.launch {
            ThemePacks.install(app, uri).onFailure {
                Toast.makeText(app, app.getString(R.string.theme_pack_failed, it.message.orEmpty()), Toast.LENGTH_LONG).show()
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(contentPadding)) {
        Text(
            text = if (active == null) stringResource(R.string.theme_pack_none)
            else stringResource(R.string.theme_pack_active, active!!.manifest.name, active!!.manifest.author),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        OutlinedButton(
            onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.theme_pack_install)) }
        if (packs.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { ThemePacks.setActive(context.applicationContext, null) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.theme_pack_remove)) }
        }
        Spacer(Modifier.height(16.dp))
        if (packs.isEmpty()) {
            Text(stringResource(R.string.theme_pack_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(148.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(packs, key = { it.key }) { pack ->
                    ThemePackCard(
                        pack = pack,
                        selected = active?.key == pack.key,
                        onSelect = { ThemePacks.setActive(context.applicationContext, pack) },
                        onDelete = { ThemePacks.remove(context.applicationContext, pack) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadThemesTab(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<ThemeCatalog.Entry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf<String?>(null) }
    fun reload(refresh: Boolean) {
        loading = true
        error = null
        scope.launch {
            runCatching { ThemeCatalog.load(context.applicationContext, refresh) }
                .onSuccess { entries = it; loading = false }
                .onFailure { error = it.message; loading = false }
        }
    }
    LaunchedEffect(Unit) { reload(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(contentPadding)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.theme_tab_download), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.theme_catalog_refresh),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { reload(true) },
            )
        }
        Spacer(Modifier.height(12.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null && entries.isEmpty() -> Text(
                stringResource(R.string.theme_catalog_failed, error.orEmpty()),
                color = MaterialTheme.colorScheme.error,
            )
            entries.isEmpty() -> Text(stringResource(R.string.theme_catalog_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(148.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(entries, key = { it.id }) { entry ->
                    CatalogCard(
                        entry = entry,
                        busy = installing == entry.id,
                        onInstall = {
                            installing = entry.id
                            scope.launch {
                                ThemeCatalog.install(context.applicationContext, entry)
                                    .onSuccess {
                                        Toast.makeText(context, context.getString(R.string.theme_catalog_installed, entry.name), Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure {
                                        Toast.makeText(context, context.getString(R.string.theme_pack_failed, it.message.orEmpty()), Toast.LENGTH_LONG).show()
                                    }
                                installing = null
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(entry: ThemeCatalog.Entry, busy: Boolean, onInstall: () -> Unit) {
    val context = LocalContext.current
    var previewFile by remember(entry.id) { mutableStateOf<File?>(null) }
    LaunchedEffect(entry.id) { previewFile = ThemeCatalog.previewFile(context.applicationContext, entry) }
    val preview = rememberThemeImage(previewFile, 512)
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(enabled = !busy, onClick = onInstall)
            .padding(bottom = 8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .background(if (entry.dark) Color(0xFF14141C) else Color(0xFFF0F0F5)),
        ) {
            if (preview != null) Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            IconButton(onClick = onInstall, enabled = !busy, modifier = Modifier.align(Alignment.BottomEnd)) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Download, stringResource(R.string.theme_catalog_install))
            }
        }
        Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        if (entry.author.isNotBlank()) {
            Text(entry.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp))
        }
    }
}

@Composable
private fun ThemePackCard(pack: ThemePack, selected: Boolean, onSelect: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val preview = rememberThemeImage(pack.previewFile(), maxSide = 512)
    val fallback = runCatching { themeColor(pack.manifest.colors.background) }.getOrElse { MaterialTheme.colorScheme.surfaceVariant }
    Column(
        Modifier
            .clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onSelect)
            .padding(bottom = 8.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.2f).background(fallback)) {
            if (preview != null) Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.BottomEnd).size(36.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    stringResource(R.string.theme_pack_delete),
                    tint = Color.White.copy(0.9f),
                    modifier = Modifier.background(Color.Black.copy(0.35f), RoundedCornerShape(8.dp)).padding(4.dp).size(18.dp),
                )
            }
        }
        Text(pack.manifest.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        if (pack.manifest.author.isNotBlank()) {
            Text(pack.manifest.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp))
        }
    }
}

@Composable
private fun EditThemeTab(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(ThemeEditorState()) }
    var status by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.theme_tab_edit), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(state.name, { state = state.copy(name = it) }, label = { Text(stringResource(R.string.theme_edit_name)) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.author, { state = state.copy(author = it) }, label = { Text(stringResource(R.string.theme_edit_author)) }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.theme_edit_dark), modifier = Modifier.weight(1f))
            Switch(checked = state.dark, onCheckedChange = { state = state.copy(dark = it) })
        }
        OutlinedTextField(state.accent, { state = state.copy(accent = it, playColor = it, progressActive = it, coverGlow = it) }, label = { Text(stringResource(R.string.theme_edit_accent)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.background, { state = state.copy(background = it) }, label = { Text(stringResource(R.string.theme_edit_background)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.surface, { state = state.copy(surface = it) }, label = { Text(stringResource(R.string.theme_edit_surface)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.text, { state = state.copy(text = it, buttonColor = it) }, label = { Text(stringResource(R.string.theme_edit_text)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text(stringResource(R.string.theme_edit_cover_shape))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("circle", "rounded", "vinyl").forEach { shape ->
                OutlinedButton(onClick = { state = state.copy(coverShape = shape, coverRotate = shape == "circle" || shape == "vinyl") }) {
                    Text(shape)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.theme_edit_rotate), modifier = Modifier.weight(1f))
            Switch(checked = state.coverRotate, onCheckedChange = { state = state.copy(coverRotate = it) })
        }
        Text(stringResource(R.string.theme_edit_scale, "%.2f".format(state.coverScale)))
        Slider(value = state.coverScale, onValueChange = { state = state.copy(coverScale = it) }, valueRange = 0.7f..1.15f)
        Text(stringResource(R.string.theme_edit_glow_radius, state.coverGlowRadius))
        Slider(value = state.coverGlowRadius.toFloat(), onValueChange = { state = state.copy(coverGlowRadius = it.toInt()) }, valueRange = 0f..40f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(state.corners.dp))
                .background(runCatching { themeColor(state.background) }.getOrElse { Color.Black })
                .padding(12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(if (state.coverShape == "circle") 24.dp else 10.dp))
                    .background(runCatching { themeColor(state.accent) }.getOrElse { Color.Magenta }),
            )
            Text(state.name, color = runCatching { themeColor(state.text) }.getOrElse { Color.White }, modifier = Modifier.padding(start = 60.dp))
        }
        Button(
            onClick = {
                scope.launch {
                    runCatching {
                        val json = state.toManifestJson()
                        com.music.solanomusic.data.themes.ThemeManifestParser.parse(json)
                        val dir = File(context.cacheDir, "theme-export").apply { mkdirs() }
                        val zip = File(dir, state.id + ".zip")
                        BuiltInThemes.exportZip(context, json, zip)
                        ThemePacksExt.installFromFile(context.applicationContext, zip)
                        status = context.getString(R.string.theme_edit_saved, state.name)
                    }.onFailure {
                        status = context.getString(R.string.theme_pack_failed, it.message.orEmpty())
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.theme_edit_save)) }
        status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(24.dp))
    }
}
