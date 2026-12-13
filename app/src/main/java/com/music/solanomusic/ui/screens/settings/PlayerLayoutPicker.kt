package com.music.solanomusic.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.settings.AppSettings
import com.music.solanomusic.data.themes.ThemePacks
import com.music.solanomusic.ui.player.PlayerLayout
import com.music.solanomusic.ui.player.PlayerLayoutPolicy

private fun PlayerLayout.labelRes(): Int = when (this) {
    PlayerLayout.DEFAULT -> R.string.player_layout_default
    PlayerLayout.FLOW -> R.string.player_layout_flow
    PlayerLayout.TURNTABLE -> R.string.player_layout_turntable
    PlayerLayout.POSTER -> R.string.player_layout_poster
    PlayerLayout.TIMELINE -> R.string.player_layout_timeline
    PlayerLayout.LYRICS_STAGE -> R.string.player_layout_lyrics_stage
    PlayerLayout.CLOCK -> R.string.player_layout_clock
    PlayerLayout.WHEEL -> R.string.player_layout_wheel
}

private fun PlayerLayout.descRes(): Int = when (this) {
    PlayerLayout.DEFAULT -> R.string.player_layout_desc_default
    PlayerLayout.FLOW -> R.string.player_layout_desc_flow
    PlayerLayout.TURNTABLE -> R.string.player_layout_desc_turntable
    PlayerLayout.POSTER -> R.string.player_layout_desc_poster
    PlayerLayout.TIMELINE -> R.string.player_layout_desc_timeline
    PlayerLayout.LYRICS_STAGE -> R.string.player_layout_desc_lyrics_stage
    PlayerLayout.CLOCK -> R.string.player_layout_desc_clock
    PlayerLayout.WHEEL -> R.string.player_layout_desc_wheel
}

/**
 * Player style picker: a strip of cards, the description of the selected one underneath the title.
 * With a theme that frames the cover (polaroid) only DEFAULT can be active; the stored choice is
 * kept and a hint says why.
 */
@Composable
fun PlayerLayoutPicker(modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val themeFramesCover = false
    val stored by AppSettings.playerLayout.collectAsStateWithLifecycle()
    val shown = PlayerLayoutPolicy.effective(PlayerLayout.from(stored), themeFramesCover)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.player_layout_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(shown.descRes()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlayerLayout.values().forEach { layout ->
                val enabled = layout.implemented && (!themeFramesCover || layout == PlayerLayout.DEFAULT)
                val isShown = layout == shown
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier
                        .width(88.dp)
                        .alpha(if (enabled) 1f else 0.45f)
                        .clickable(enabled = enabled) {
                            AppSettings.setPlayerLayout(layout.id)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 88.dp, height = 140.dp)
                            .clip(shape)
                            .background(Color(0xFF1C1C1E))
                            .then(
                                if (isShown) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                                else Modifier,
                            ),
                    ) {
                        LayoutPreview(layout, Modifier.matchParentSize())
                    }
                    Text(
                        stringResource(layout.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isShown) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!layout.implemented) {
                        Text(
                            stringResource(R.string.player_layout_soon),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (themeFramesCover) {
            Text(
                stringResource(R.string.player_layout_theme_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A few shapes that hint at each layout, drawn small so no preview images are needed. */
@Composable
private fun LayoutPreview(layout: PlayerLayout, modifier: Modifier) {
    val ink = Color.White.copy(alpha = 0.85f)
    val dim = Color.White.copy(alpha = 0.32f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun bar(x: Float, y: Float, bw: Float, c: Color) =
            drawRoundRect(c, Offset(x, y), Size(bw, h * 0.035f), CornerRadius(h * 0.02f))
        when (layout) {
            PlayerLayout.DEFAULT -> {
                drawRoundRect(dim, Offset(w * 0.2f, h * 0.14f), Size(w * 0.6f, w * 0.6f), CornerRadius(w * 0.06f))
                bar(w * 0.2f, h * 0.68f, w * 0.45f, ink)
                bar(w * 0.2f, h * 0.75f, w * 0.3f, dim)
            }
            PlayerLayout.FLOW -> {
                drawRect(brush = Brush.verticalGradient(listOf(dim, Color.Transparent)))
                bar(w * 0.14f, h * 0.78f, w * 0.5f, ink)
                bar(w * 0.14f, h * 0.85f, w * 0.35f, dim)
            }
            PlayerLayout.TURNTABLE -> {
                drawCircle(ink.copy(alpha = 0.22f), w * 0.34f, Offset(w * 0.5f, h * 0.34f))
                drawCircle(dim, w * 0.12f, Offset(w * 0.5f, h * 0.34f))
                drawLine(ink, Offset(w * 0.86f, h * 0.1f), Offset(w * 0.6f, h * 0.42f), w * 0.03f)
                bar(w * 0.2f, h * 0.76f, w * 0.5f, ink)
            }
            PlayerLayout.POSTER -> {
                drawCircle(dim, w * 0.62f, Offset(w * 0.7f, h * 0.0f))
                bar(w * 0.14f, h * 0.66f, w * 0.55f, ink)
                bar(w * 0.14f, h * 0.73f, w * 0.4f, ink)
            }
            PlayerLayout.TIMELINE -> {
                bar(w * 0.14f, h * 0.18f, w * 0.5f, ink)
                bar(w * 0.14f, h * 0.38f, w * 0.4f, ink)
                drawLine(ink, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), w * 0.015f)
                bar(w * 0.14f, h * 0.55f, w * 0.4f, dim)
            }
            PlayerLayout.LYRICS_STAGE -> {
                bar(w * 0.14f, h * 0.12f, w * 0.7f, ink)
                bar(w * 0.14f, h * 0.2f, w * 0.5f, dim)
                bar(w * 0.14f, h * 0.45f, w * 0.7f, ink)
                bar(w * 0.14f, h * 0.53f, w * 0.55f, dim)
            }
            PlayerLayout.CLOCK -> {
                drawRect(Color.Black)
                bar(w * 0.2f, h * 0.42f, w * 0.6f, dim)
                bar(w * 0.35f, h * 0.5f, w * 0.3f, dim)
                bar(w * 0.14f, h * 0.88f, w * 0.3f, ink)
            }
            PlayerLayout.WHEEL -> {
                drawRoundRect(dim, Offset(w * 0.1f, h * 0.08f), Size(w * 0.8f, h * 0.24f), CornerRadius(w * 0.06f))
                drawCircle(dim, w * 0.34f, Offset(w * 0.5f, h * 0.68f))
                drawCircle(Color.Black.copy(alpha = 0.45f), w * 0.12f, Offset(w * 0.5f, h * 0.68f))
            }
        }
    }
}