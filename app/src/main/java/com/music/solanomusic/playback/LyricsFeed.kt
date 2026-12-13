// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.playback

import com.music.solanomusic.data.lyrics.LyricLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The lyrics [PlaybackService] has loaded for the track it is playing, handed to
 * screens in the same process — the lock-screen lyrics page reads them from here
 * instead of looking the song up a second time.
 *
 * Empty [lines] means none are known yet, there are none, or synced lyrics are off.
 */
object LyricsFeed {

    data class Snapshot(val videoId: String? = null, val lines: List<LyricLine> = emptyList())

    private val _current = MutableStateFlow(Snapshot())
    val current: StateFlow<Snapshot> = _current.asStateFlow()

    fun publish(videoId: String?, lines: List<LyricLine>?) {
        _current.value = Snapshot(videoId, lines.orEmpty())
    }
}
