// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.ui.lock

import com.music.solanomusic.data.lyrics.LyricLine

/** The lines to draw around the one being sung. [current] is null before the first line. */
data class LyricWindow(
    val previous: String?,
    val current: String?,
    val next: List<String>,
)

/**
 * Picks what the lock-screen page shows at [positionMs]: the line being sung,
 * the one before it, and up to [ahead] after it. Gaps (instrumental breaks) are
 * skipped when looking around, and an empty [current] means "between lines".
 *
 * Pure, so it is tested without a device.
 */
fun lyricWindow(lines: List<LyricLine>, positionMs: Long, ahead: Int = 2): LyricWindow {
    if (lines.isEmpty()) return LyricWindow(null, null, emptyList())
    val index = lines.indexOfLast { it.timeMs <= positionMs }
    val current = lines.getOrNull(index)?.takeIf { !it.isGap }?.text
    val previous = lines.subList(0, (index).coerceAtLeast(0))
        .lastOrNull { !it.isGap }?.text
        ?.takeIf { index >= 0 }
    val next = lines.drop(index + 1).filter { !it.isGap }.take(ahead).map { it.text }
    return LyricWindow(previous, current, next)
}
