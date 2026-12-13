// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.solanomusic.R
import com.music.solanomusic.data.stats.Achievement
import com.music.solanomusic.data.stats.AchievementKind
import com.music.solanomusic.data.stats.AchievementRules
import com.music.solanomusic.data.stats.Achievements
import com.music.solanomusic.data.stats.ListeningStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val BadgeGold = Color(0xFFF5C451)

private fun emojiOf(kind: AchievementKind): String = when (kind) {
    AchievementKind.STREAK -> "\uD83D\uDD25"
    AchievementKind.GENRES -> "\uD83C\uDFA7"
    AchievementKind.ALBUMS -> "\uD83D\uDCBF"
    AchievementKind.EXPLORER -> "\uD83E\uDDED"
}

/** The badges of the SolanoMusic Pass, with how far along each one is. */
@Composable
internal fun PassAchievements() {
    val context = LocalContext.current
    // Another device's listening arriving can finish a badge, so redo it when it does.
    val peers by ListeningStats.peerRevision.collectAsState()
    var result by remember { mutableStateOf<Achievements.Result?>(null) }

    LaunchedEffect(peers) {
        val evaluated = withContext(Dispatchers.IO) { Achievements.evaluate(context) }
        result = evaluated
        evaluated.newlyUnlocked.forEach { badge ->
            Toast.makeText(
                context,
                context.getString(R.string.pass_ach_unlocked, titleOf(context, badge)),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val shown = result ?: return
    val footer = buildString {
        append(stringResource(R.string.pass_ach_footer))
        if (!shown.genresKnown) append(' ').append(stringResource(R.string.pass_ach_genres_off))
    }
    SettingsGroup(
        header = stringResource(R.string.pass_ach_header),
        footer = footer,
    ) {
        SettingsRow(
            title = stringResource(R.string.pass_ach_streak_now),
            value = context.resources.getQuantityString(
                R.plurals.pass_ach_days,
                shown.currentStreak,
                shown.currentStreak,
            ),
        )
        shown.items.forEach { item ->
            RowDivider()
            val earned = item.unlockedAt != null
            SettingsRow(
                title = titleOf(context, item.achievement),
                subtitle = descriptionOf(context, item.achievement),
                iconContent = {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .then(
                                if (earned) Modifier.background(BadgeGold, CircleShape)
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = emojiOf(item.achievement.kind),
                            fontSize = 17.sp,
                            modifier = Modifier.alpha(if (earned) 1f else 0.35f),
                        )
                    }
                },
                value = if (earned) "\u2713" else "${item.current.coerceAtMost(item.achievement.goal)}/${item.achievement.goal}",
            )
        }
    }
}

private fun titleOf(context: android.content.Context, badge: Achievement): String {
    val goal = badge.goal
    return when (badge.kind) {
        AchievementKind.STREAK -> context.getString(R.string.pass_ach_streak_title, goal)
        AchievementKind.GENRES -> context.getString(R.string.pass_ach_genres_title, goal)
        AchievementKind.EXPLORER -> context.getString(R.string.pass_ach_explorer_title, goal)
        AchievementKind.ALBUMS -> context.resources.getQuantityString(R.plurals.pass_ach_albums_title, goal, goal)
    }
}

private fun descriptionOf(context: android.content.Context, badge: Achievement): String {
    val goal = badge.goal
    return when (badge.kind) {
        AchievementKind.STREAK -> context.getString(R.string.pass_ach_streak_desc, goal)
        AchievementKind.GENRES -> context.getString(R.string.pass_ach_genres_desc, goal)
        AchievementKind.EXPLORER -> context.getString(R.string.pass_ach_explorer_desc, goal)
        AchievementKind.ALBUMS -> context.getString(R.string.pass_ach_albums_desc, AchievementRules.ALBUM_MIN_SONGS)
    }
}
