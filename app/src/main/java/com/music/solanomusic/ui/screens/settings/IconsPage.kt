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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.solanomusic.R
import com.music.solanomusic.data.settings.AppSettings

/**
 * Icons page: pack, weight, fill, rounded, like-star.
 * Values match Prism LookIcons / Patch 1 AppSettings fields.
 */
@Composable
fun IconsPage(
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val haptics = LocalHapticFeedback.current
    val pack by AppSettings.iconPack.collectAsStateWithLifecycle()
    val weight by AppSettings.iconWeight.collectAsStateWithLifecycle()
    val fill by AppSettings.iconFill.collectAsStateWithLifecycle()
    val rounded by AppSettings.iconRounded.collectAsStateWithLifecycle()
    val likeStar by AppSettings.iconLikeStar.collectAsStateWithLifecycle()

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
        SectionLabel(stringResource(R.string.icon_pack))
        ChoiceList(
            options = listOf("PRISM", "CLASSIC", "SF"),
            labels = listOf(
                stringResource(R.string.icon_pack_prism),
                stringResource(R.string.icon_pack_classic),
                stringResource(R.string.icon_pack_sf),
            ),
            selected = pack.uppercase(),
            onSelect = {
                AppSettings.setIconPack(it)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        SectionLabel(stringResource(R.string.icon_weight))
        ChoiceList(
            options = listOf("THIN", "REGULAR", "BOLD"),
            labels = listOf(
                stringResource(R.string.icon_weight_thin),
                stringResource(R.string.icon_weight_regular),
                stringResource(R.string.icon_weight_bold),
            ),
            selected = weight.uppercase(),
            onSelect = {
                AppSettings.setIconWeight(it)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        SectionLabel(stringResource(R.string.icon_fill))
        ChoiceList(
            options = listOf("OUTLINE", "DUOTONE", "FILLED"),
            labels = listOf(
                stringResource(R.string.icon_fill_outline),
                stringResource(R.string.icon_fill_duotone),
                stringResource(R.string.icon_fill_filled),
            ),
            selected = fill.uppercase(),
            onSelect = {
                AppSettings.setIconFill(it)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        ToggleCard(
            title = stringResource(R.string.icon_rounded),
            subtitle = stringResource(R.string.icon_rounded_subtitle),
            checked = rounded,
            onCheckedChange = {
                AppSettings.setIconRounded(it)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        ToggleCard(
            title = stringResource(R.string.icon_like_star),
            subtitle = stringResource(R.string.icon_like_star_subtitle),
            checked = likeStar,
            onCheckedChange = {
                AppSettings.setIconLikeStar(it)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
        )

        Text(
            text = stringResource(R.string.icons_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ChoiceList(
    options: List<String>,
    labels: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        options.forEachIndexed { index, value ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 14.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            val isSelected = value.equals(selected, ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(value) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = labels.getOrElse(index) { value },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleCard(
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
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
