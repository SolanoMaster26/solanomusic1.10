// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import androidx.media3.common.Player
import com.music.solanomusic.data.model.QueueTier
import com.music.solanomusic.data.model.Song
import com.music.solanomusic.playback.BoundedContextRequests
import com.music.solanomusic.playback.QueueShuffle
import com.music.solanomusic.playback.toSong
import org.json.JSONArray
import org.json.JSONObject

/** What the phone's queue looks like to the PC: only YouTube video ids travel. */
internal object HandoffQueue {
    val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")
    const val MAX_BODY = 500_000
    const val MAX_SONGS = 2000

    /** The playing song and everything after it, as the rows `POST /handoff` takes. */
    fun rows(phone: Player): JSONArray {
        val songs = JSONArray()
        var size = 0
        for (song in fromHere(phone)) {
            if (!YOUTUBE_ID.matches(song.videoId)) continue
            // The PC can always rebuild this from the id; it's sent so it needn't guess.
            val art = song.thumbnailUrl?.takeIf { it.startsWith("https://") && it.length <= 200 }
                ?: "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"
            val row = JSONObject().put("id", song.videoId).put("title", song.title.take(60)).put("artist", song.artist.take(40))
                .put("thumbnail", art)
            size += row.toString().toByteArray().size + 1
            if (songs.length() >= MAX_SONGS || size > MAX_BODY) break
            songs.put(row)
        }
        return songs
    }

    /** Only what follows the playing song, for `POST /queue`. */
    fun ahead(phone: Player): JSONArray {
        val rows = rows(phone)
        return JSONArray().also { for (i in 1 until rows.length()) it.put(rows.get(i)) }
    }

    /**
     * The playing song and everything after it. A long playlist is only partly
     * loaded in the player; the rest comes from the list it was started from.
     */
    fun fromHere(phone: Player): List<Song> {
        val loaded = (phone.currentMediaItemIndex until phone.mediaItemCount).map { phone.getMediaItemAt(it).toSong() }
        val full = BoundedContextRequests.snapshot.value?.songs ?: return loaded
        val upcoming = loaded.filter { it.queueTier == QueueTier.CONTEXT }
        val ids = full.mapTo(HashSet()) { it.videoId }
        // An old list left over from another queue doesn't count.
        if (upcoming.isEmpty() || upcoming.any { it.videoId !in ids }) return loaded
        val rest = if (QueueShuffle.enabled.value) {
            val seen = (0 until phone.mediaItemCount).mapTo(HashSet()) { phone.getMediaItemAt(it).mediaId }
            full.filter { it.videoId !in seen }.shuffled()
        } else {
            full.drop(full.indexOfLast { it.videoId == upcoming.last().videoId } + 1)
        }
        // AutoPlay's suggestions go after the playlist, not in the middle of it.
        val (auto, own) = loaded.partition { it.queueTier == QueueTier.AUTOPLAY }
        return own + rest + auto
    }
}
