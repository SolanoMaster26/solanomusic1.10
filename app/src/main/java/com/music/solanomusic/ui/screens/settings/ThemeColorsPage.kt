package com.music.solanomusic.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.settings.AppSettings
import com.music.solanomusic.data.settings.AppFont
import com.music.solanomusic.data.settings.ThemeMode

/**
 * Theme & colours page: mode, pure black, colour source, accent presets.
 * Writes into the Look-compatible fields added in Patch 1.
 */
@Composable
fun ThemeColorsPage(
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val haptics = LocalHapticFeedback.current
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val pureBlack by AppSettings.pureBlack.collectAsStateWithLifecycle()
    val colorSource by AppSettings.colorSource.collectAsStateWithLifecycle()
    val accent by AppSettings.accentColor.collectAsStateWithLifecycle()
    val contrast by AppSettings.textContrast.collectAsStateWithLifecycle()
    val textScale by AppSettings.textScale.collectAsStateWithLifecycle()
    val textWeight by AppSettings.textWeight.collectAsStateWithLifecycle()
    val textSpacing by AppSettings.textSpacing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val customFontPath by AppSettings.customFontPath.collectAsStateWithLifecycle()
    val bgPath by AppSettings.customBackgroundPath.collectAsStateWithLifecycle()
    val bgDim by AppSettings.customBackgroundDim.collectAsStateWithLifecycle()
    val bgIsVideo by AppSettings.customBackgroundVideo.collectAsStateWithLifecycle()
    val bgStart by AppSettings.customBackgroundStartMs.collectAsStateWithLifecycle()
    val bgEnd by AppSettings.customBackgroundEndMs.collectAsStateWithLifecycle()
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val saved = runCatching { importCustomBackground(context, uri) }.getOrNull()
            if (saved == null) {
                Toast.makeText(context, R.string.custom_background_invalid, Toast.LENGTH_LONG).show()
            } else {
                AppSettings.setCustomBackground(saved.first.path, saved.second)
            }
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val saved = runCatching { importCustomFont(context, uri) }.getOrNull()
            if (saved == null) {
                Toast.makeText(context, R.string.custom_font_invalid, Toast.LENGTH_LONG).show()
            } else {
                AppSettings.setCustomFontPath(saved.path)
                AppSettings.setAppFont(AppFont.CUSTOM)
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SectionTitle(stringResource(R.string.theme))
        SegmentedRow(
            options = ThemeMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.titlecase() } },
            selectedIndex = ThemeMode.entries.indexOf(theme).coerceAtLeast(0),
            onSelect = {
                AppSettings.setThemeMode(ThemeMode.entries[it])
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )
        if (theme == ThemeMode.DARK || theme == ThemeMode.SYSTEM) {
            ToggleRow(
                title = stringResource(R.string.pure_black),
                subtitle = stringResource(R.string.pure_black_subtitle),
                checked = pureBlack,
                onCheckedChange = {
                    AppSettings.setPureBlack(it)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
        }

        SectionTitle(stringResource(R.string.accent_from))
        val sources = listOf("ARTWORK", "CUSTOM", "SYSTEM")
        val sourceLabels = listOf(
            stringResource(R.string.color_source_artwork),
            stringResource(R.string.color_source_custom),
            stringResource(R.string.color_source_system),
        )
        SegmentedRow(
            options = sourceLabels,
            selectedIndex = sources.indexOf(colorSource.uppercase()).coerceAtLeast(0),
            onSelect = {
                AppSettings.setColorSource(sources[it])
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        if (colorSource.equals("CUSTOM", ignoreCase = true)) {
            SectionTitle(stringResource(R.string.accent_color))
            AccentPalette(
                selected = accent,
                onSelect = {
                    AppSettings.setAccentColor(it)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
            // Any colour, not just the presets.
            ColorChooser(selected = accent, onSelect = { AppSettings.setAccentColor(it) })
        }

        SectionTitle(stringResource(R.string.custom_background))
        OutlinedButton(
            onClick = { bgPicker.launch(arrayOf("image/*", "video/*")) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.custom_background_pick)) }
        if (!bgPath.isNullOrBlank()) {
            Text(stringResource(R.string.custom_background_dim), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(value = bgDim, onValueChange = AppSettings::setCustomBackgroundDim, valueRange = 0f..0.9f)
            if (bgIsVideo) {
                VideoTrimPicker(
                    path = bgPath!!,
                    startMs = bgStart,
                    endMs = bgEnd,
                    onChange = AppSettings::setCustomBackgroundRange,
                )
            }
            OutlinedButton(
                onClick = {
                    val old = AppSettings.customBackgroundPath.value
                    AppSettings.setCustomBackground(null, false)
                    old?.let { java.io.File(it).delete() }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.custom_background_remove)) }
        }

        SectionTitle(stringResource(R.string.custom_font))
        OutlinedButton(
            onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.custom_font_pick)) }
        if (!customFontPath.isNullOrBlank()) {
            Text(
                text = java.io.File(customFontPath!!).name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    AppSettings.setAppFont(AppFont.DEFAULT)
                    AppSettings.setCustomFontPath(null)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.custom_font_remove)) }
        }

        SectionTitle(stringResource(R.string.text_contrast))
        SegmentedRow(
            options = listOf(stringResource(R.string.contrast_normal), stringResource(R.string.contrast_high)),
            selectedIndex = if (contrast.equals("HIGH", ignoreCase = true)) 1 else 0,
            onSelect = {
                AppSettings.setTextContrast(if (it == 1) "HIGH" else "NORMAL")
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )
        SectionTitle(stringResource(R.string.text_size))
        Slider(
            value = textScale,
            onValueChange = AppSettings::setTextScale,
            valueRange = 0.85f..1.25f,
            steps = 7,
        )
        SectionTitle(stringResource(R.string.text_weight))
        val weights = listOf("NORMAL", "MEDIUM", "BOLD")
        SegmentedRow(
            options = listOf(stringResource(R.string.weight_normal), stringResource(R.string.weight_medium), stringResource(R.string.weight_bold)),
            selectedIndex = weights.indexOf(textWeight).coerceAtLeast(0),
            onSelect = { AppSettings.setTextWeight(weights[it]); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
        SectionTitle(stringResource(R.string.text_spacing))
        val spacings = listOf("TIGHT", "NORMAL", "LOOSE")
        SegmentedRow(
            options = listOf(stringResource(R.string.spacing_tight), stringResource(R.string.spacing_normal), stringResource(R.string.spacing_loose)),
            selectedIndex = spacings.indexOf(textSpacing).coerceAtLeast(0),
            onSelect = { AppSettings.setTextSpacing(spacings[it]); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )

        Text(
            text = stringResource(R.string.theme_colors_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

/**
 * Picks which part of a video background loops. The file's length is read once; while a handle is
 * dragged only the local values move, and the cut is saved (and the video re-cut) on release, so
 * the player is not rebuilt on every pixel of the drag.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun VideoTrimPicker(path: String, startMs: Long, endMs: Long, onChange: (Long, Long) -> Unit) {
    val durationMs by androidx.compose.runtime.produceState(0L, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val r = android.media.MediaMetadataRetriever()
                try {
                    r.setDataSource(path)
                    r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                } finally {
                    r.release()
                }
            }.getOrDefault(0L)
        }
    }
    if (durationMs <= 1000L) return
    val full = durationMs.toFloat()
    val savedEnd = if (endMs <= 0L) durationMs else endMs.coerceAtMost(durationMs)
    var range by androidx.compose.runtime.remember(startMs, endMs, durationMs) {
        androidx.compose.runtime.mutableStateOf(startMs.coerceIn(0L, durationMs).toFloat()..savedEnd.toFloat())
    }
    Text(
        text = stringResource(R.string.custom_background_trim),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    androidx.compose.material3.RangeSlider(
        value = range,
        onValueChange = { new ->
            // Never shorter than a second: a loop that short is just a flicker.
            val minGap = 1000f
            range = if (new.endInclusive - new.start < minGap) range else new
        },
        onValueChangeFinished = {
            val s = range.start.toLong()
            val e = range.endInclusive.toLong()
            // Reaching the very end again means "to the end", so a re-encoded file stays whole.
            onChange(s, if (e >= durationMs - 50) 0L else e)
        },
        valueRange = 0f..full,
    )
    Text(
        text = stringResource(R.string.custom_background_trim_range, formatClock(range.start.toLong()), formatClock(range.endInclusive.toLong())),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else Color.Transparent,
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private val AccentPresets = listOf(
    0xFFFFFFFF.toInt(),
    0xFFFA2D48.toInt(), // BitChord red
    0xFF7C4DFF.toInt(), // Prism purple
    0xFFE0A15A.toInt(), // Vinyl gold
    0xFFB79CFF.toInt(), // Soft lilac
    0xFF8A5A3B.toInt(), // Paper brown
    0xFFC62828.toInt(), // Holiday red
    0xFF2BB0ED.toInt(), // Sky
    0xFF34C759.toInt(), // Green
    0xFFFF9F0A.toInt(), // Orange
)

@Composable
private fun AccentPalette(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // wrap manually in two rows via Column of Rows would be nicer; keep simple
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentPresets.chunked(5).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { color ->
                    val isSelected = selected == color
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .then(
                                if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape),
                            )
                            .clickable { onSelect(color) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (androidx.core.graphics.ColorUtils.calculateLuminance(color) > 0.5)
                                    Color.Black else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Copies a picked .ttf/.otf into the app's own storage and returns it, or null if the file is
 * not a font. The first four bytes are checked because Compose loads a font lazily, and a bad
 * file would only fail later, while drawing text.
 */
private fun importCustomFont(context: android.content.Context, uri: android.net.Uri): java.io.File? {
    val dir = java.io.File(context.filesDir, "fonts").apply { mkdirs() }
    dir.listFiles()?.forEach { if (it.name.startsWith("custom_")) it.delete() }
    val out = java.io.File(dir, "custom_" + System.currentTimeMillis() + ".ttf")
    context.contentResolver.openInputStream(uri)?.use { input ->
        out.outputStream().use { input.copyTo(it) }
    } ?: return null
    val magic = out.inputStream().use { s -> ByteArray(4).also { s.read(it) } }
    val tag = String(magic, Charsets.ISO_8859_1)
    val ok = tag == "OTTO" || tag == "true" || tag == "ttcf" ||
        (magic[0].toInt() == 0 && magic[1].toInt() == 1 && magic[2].toInt() == 0 && magic[3].toInt() == 0)
    if (!ok || out.length() < 1024) { out.delete(); return null }
    // The header can be right on a file Android still cannot read. Loading it here means a bad
    // font is refused now, rather than saved and then silently drawn in the default face.
    val loads = runCatching { android.graphics.Typeface.createFromFile(out) }.getOrNull() != null
    if (!loads) { out.delete(); return null }
    return out
}

/** Largest background accepted; a looping video this size is already a lot to keep decoding. */
private const val MAX_BACKGROUND_BYTES = 60L * 1024 * 1024

/**
 * Copies a picked image, GIF, WebP or video into app storage. Returns the file and whether it
 * is a video, or null when it is not a usable background.
 */
private fun importCustomBackground(context: android.content.Context, uri: android.net.Uri): Pair<java.io.File, Boolean>? {
    var mime = context.contentResolver.getType(uri).orEmpty()
    if (!mime.startsWith("video/") && !mime.startsWith("image/")) {
        // Some gallery providers (Samsung's among them) answer with no type, or a generic one.
        // The file's name says what it is.
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull().orEmpty()
        mime = when (name.substringAfterLast('.', "").lowercase()) {
            "mp4", "m4v", "mov", "webm", "mkv", "3gp" -> "video/mp4"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "png" -> "image/png"
            "jpg", "jpeg", "heic", "heif", "avif" -> "image/jpeg"
            else -> mime
        }
    }
    val video = mime.startsWith("video/")
    if (!video && !mime.startsWith("image/")) return null
    val ext = when {
        video -> "mp4"
        mime == "image/gif" -> "gif"
        mime == "image/webp" -> "webp"
        mime == "image/png" -> "png"
        else -> "jpg"
    }
    val dir = java.io.File(context.filesDir, "backgrounds").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val out = java.io.File(dir, "bg_" + System.currentTimeMillis() + "." + ext)
    var total = 0L
    context.contentResolver.openInputStream(uri)?.use { input ->
        out.outputStream().use { o ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > MAX_BACKGROUND_BYTES) { o.close(); out.delete(); return null }
                o.write(buf, 0, n)
            }
        }
    } ?: return null
    if (total < 64) { out.delete(); return null }
    return out to video
}
