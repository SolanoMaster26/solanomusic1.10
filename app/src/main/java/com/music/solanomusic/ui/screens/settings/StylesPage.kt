package com.music.solanomusic.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.themes.ThemePack
import com.music.solanomusic.data.themes.ThemePacks
import com.music.solanomusic.ui.theme.rememberThemeImage
import com.music.solanomusic.ui.theme.themeColor

/**
 * "Styles": the installed themes as a row of cards to swipe through, the way the player's own
 * styles are chosen. The first card is the app's normal look. Set makes the card in view the
 * active one; Edit opens the theme hub, where a theme can be customised.
 */
@Composable
fun StylesPage(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onEdit: () -> Unit = {},
) {
    val context = LocalContext.current
    val packs by ThemePacks.installed.collectAsStateWithLifecycle()
    val active by ThemePacks.active.collectAsStateWithLifecycle()
    // null stands for the normal look, always the first card.
    val cards: List<ThemePack?> = remember(packs) { listOf<ThemePack?>(null) + packs }
    val pager = rememberPagerState(pageCount = { cards.size })
    // Opens on the style in use.
    LaunchedEffect(Unit) {
        val index = cards.indexOfFirst { it?.key == active?.key }.coerceAtLeast(0)
        pager.scrollToPage(index)
    }
    val current = cards.getOrNull(pager.currentPage)
    val isActive = current?.key == active?.key

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding() + 8.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 56.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            StyleCard(pack = cards[page], selected = cards[page]?.key == active?.key)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(cards.size) { i ->
                Box(
                    Modifier
                        .size(if (i == pager.currentPage) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (i == pager.currentPage) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        ),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.styles_edit))
            }
            Button(
                onClick = {
                    ThemePacks.setActive(context.applicationContext, current)
                    Toast.makeText(
                        context,
                        context.getString(R.string.styles_applied, current?.manifest?.name ?: context.getString(R.string.styles_default)),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                enabled = !isActive,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(if (isActive) R.string.styles_in_use else R.string.styles_set)) }
        }
    }
}

@Composable
private fun StyleCard(pack: ThemePack?, selected: Boolean) {
    val shape = RoundedCornerShape(28.dp)
    val preview = rememberThemeImage(pack?.previewFile(), maxSide = 768)
    val fallback = pack?.let { runCatching { themeColor(it.manifest.colors.background) }.getOrNull() }
        ?: MaterialTheme.colorScheme.surfaceVariant
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .weight(1f)
                .aspectRatio(0.56f, matchHeightConstraintsFirst = true)
                .clip(shape)
                .background(fallback)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) {
                Image(bitmap = preview, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(26.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = pack?.manifest?.name ?: stringResource(R.string.styles_default),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = pack?.manifest?.author?.takeIf { it.isNotBlank() } ?: stringResource(R.string.styles_default_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
