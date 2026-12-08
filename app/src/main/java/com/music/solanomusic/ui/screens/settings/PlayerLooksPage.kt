package com.music.solanomusic.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.music.solanomusic.ui.player.RAINBOW_COLORS
import com.music.solanomusic.ui.player.ThinSlider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.settings.AppSettings

@Composable
fun PlayerLooksPage(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val haptics = LocalHapticFeedback.current
    val transport by AppSettings.transportStyle.collectAsStateWithLifecycle()
    val scrubber by AppSettings.scrubberStyle.collectAsStateWithLifecycle()
    val colorMode by AppSettings.scrubberColorMode.collectAsStateWithLifecycle()
    val barColor by AppSettings.scrubberColor.collectAsStateWithLifecycle()
    val buttonColor by AppSettings.playerButtonColor.collectAsStateWithLifecycle()
    val skin by AppSettings.artworkSkin.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.artwork_skin), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceCard(
            options = listOf("NONE", "VINYL", "CASSETTE", "TV"),
            labels = listOf(R.string.artwork_skin_none, R.string.artwork_skin_vinyl, R.string.artwork_skin_cassette, R.string.artwork_skin_tv),
            selected = skin,
            onSelect = { AppSettings.setArtworkSkin(it); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
        Text(stringResource(R.string.transport_style), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceCard(
            options = listOf("PRISM", "CLASSIC", "RING"),
            labels = listOf(R.string.transport_prism, R.string.transport_classic, R.string.transport_ring),
            selected = transport,
            onSelect = { AppSettings.setTransportStyle(it); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
        Text(stringResource(R.string.player_button_color), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ColorChooser(selected = buttonColor, onSelect = { AppSettings.setPlayerButtonColor(it) }, allowDefault = true)

        Text(stringResource(R.string.scrubber_style), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val styles = listOf(
            "THREAD" to R.string.scrubber_thread, "BOLD" to R.string.scrubber_bold,
            "INDICATOR" to R.string.scrubber_indicator, "WAVEFORM" to R.string.scrubber_waveform,
            "RIBBONS" to R.string.scrubber_ribbons, "THIN" to R.string.scrubber_thin,
            "PILL" to R.string.scrubber_pill, "CLASSIC" to R.string.scrubber_classic,
        )
        styles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (id, label) ->
                    ScrubberStyleCard(
                        id = id, label = stringResource(label), selected = scrubber == id,
                        colorMode = colorMode, color = barColor,
                        modifier = Modifier.weight(1f),
                        onClick = { AppSettings.setScrubberStyle(id); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                    )
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }

        Text(stringResource(R.string.scrubber_color), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceCard(
            options = listOf("DEFAULT", "RAINBOW", "CUSTOM"),
            labels = listOf(R.string.scrubber_color_default, R.string.scrubber_color_rainbow, R.string.scrubber_color_custom),
            selected = colorMode,
            onSelect = { AppSettings.setScrubberColorMode(it); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
        if (colorMode == "CUSTOM") {
            ColorChooser(selected = barColor, onSelect = { AppSettings.setScrubberColor(it) })
        }
    }
}

/** A card showing the real progress bar at 55% in its own style, so the choice is what you get. */
@Composable
private fun ScrubberStyleCard(
    id: String,
    label: String,
    selected: Boolean,
    colorMode: String,
    color: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(if (selected) 2.dp else 0.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C1822)).padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val tall = id == "WAVEFORM" || id == "RIBBONS"
            ThinSlider(
                value = 0.55f,
                onValueChange = {},
                style = id,
                gradient = if (colorMode == "RAINBOW") RAINBOW_COLORS else null,
                activeColor = if (colorMode == "CUSTOM") Color(color) else Color.White.copy(alpha = 0.92f),
                idleHeight = when (id) { "PILL" -> 8.dp; "CLASSIC" -> 4.dp; "BOLD" -> 8.dp; "WAVEFORM" -> 28.dp; "RIBBONS" -> 34.dp; else -> 3.dp },
                activeHeight = when (id) { "PILL" -> 8.dp; "CLASSIC" -> 4.dp; "BOLD" -> 8.dp; "WAVEFORM" -> 28.dp; "RIBBONS" -> 34.dp; else -> 3.dp },
                modifier = if (tall) Modifier else Modifier,
            )
        }
        Text(label, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ChoiceCard(options: List<String>, labels: List<Int>, selected: String, onSelect: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        options.forEachIndexed { index, value ->
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(value) }.padding(horizontal = 14.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(labels[index]), Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
                if (value == selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
