// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.music.solanomusic.R
import com.music.solanomusic.data.model.Song
import com.music.solanomusic.playback.BoundedQueuePlanner
import com.music.solanomusic.playback.toMediaItem
import com.music.solanomusic.playback.cast.CastSink
import com.music.solanomusic.playback.cast.RemoteSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** [linked]: playing on a PC or waiting for the next song to send there. [active]: the PC is the speaker now. */
data class PcLinkState(val linked: Boolean = false, val active: Boolean = false, val name: String? = null)

/** A paired PC that is reachable right now. */
class PcTarget(val name: String, val deviceId: String, val host: String, val port: Int, val token: String)

/**
 * The door [HandoffActivity] uses to reach the speaker the playback service owns.
 * Everything here runs on the main thread.
 */
object PcLink {
    @Volatile internal var speaker: PcSpeaker? = null

    private val _state = MutableStateFlow(PcLinkState())

    /** What the output drawer needs to draw its SolanoHandoff row. */
    val state: StateFlow<PcLinkState> = _state.asStateFlow()

    internal fun publish(from: PcSpeaker?) {
        _state.value = if (from == null) PcLinkState() else PcLinkState(from.linked, from.active, from.linkedName)
    }

    /** Linked to a PC: either playing on it, or waiting for the next song to send there. */
    val linked: Boolean get() = speaker?.linked == true

    /** True while the PC is actually the speaker. */
    val active: Boolean get() = speaker?.active == true

    fun connect(target: PcTarget): Boolean = speaker?.let { it.connect(target); true } ?: false

    /** [resumeHere]: the phone carries on from the PC's place, playing if the PC was. */
    fun disconnect(resumeHere: Boolean) {
        speaker?.stop(resumeHere)
    }
}

/**
 * The PC (ytm-rs) as the speaker — the same model as Cast and the watch:
 *
 *  - the phone's player keeps the *queue* and is held stopped; the PC owns the
 *    *clock*, and the session player reports the PC's state in place of the
 *    phone's, so the app, the notification and the lock screen show what the
 *    PC is really doing;
 *  - the phone moving to another song (skip, a tap in the queue, something new
 *    from search) loads or jumps the PC to it;
 *  - the PC moving by itself (a song ended, or someone used the PC's own player)
 *    moves the phone's queue to the same song.
 *
 * Linking ([connect]) is what makes it feel native: until [stop], whatever the
 * phone plays goes to the PC. The PC is only told video ids; it streams from
 * YouTube itself. A song that is not from YouTube (a local file) can't move, so
 * it plays on the phone and the link waits for the next one that can.
 *
 * The PC is polled once a second (every 400 ms while a song is on its way);
 * commands go out in order on one worker. Main thread throughout.
 */
internal class PcSpeaker(
    private val app: Context,
    private val scope: CoroutineScope,
    private val localPlayer: () -> Player?,
    /** False while Cast or the watch is the speaker. */
    private val canStart: () -> Boolean,
    private val onChanged: () -> Unit,
) : RemoteSpeaker {

    override var sink: CastSink? = null

    override var active = false
        private set

    /** Linked, but nothing playable on the phone yet: the next YouTube song goes to the PC. */
    private var armed: PcTarget? = null
    val linked: Boolean get() = active || armed != null

    /** The PC the link is with, for the output drawer. */
    val linkedName: String? get() = target?.name ?: armed?.name

    private var target: PcTarget? = null

    private class Row(val i: Int, val id: String)

    private class Status(
        val id: String,
        /** Null when the PC's answer doesn't say. */
        val playing: Boolean?,
        val positionMs: Long,
        val durationMs: Long,
        val volume: Int,
        /** What the PC holds, the playing song first. */
        val rows: List<Row>,
        /** elapsedRealtime when it arrived, to run the playhead on from. */
        val at: Long,
    )

    private var status: Status? = null
    private var wantsPlay = false
    private var finished = false

    /** A song is on its way to the PC and it hasn't shown it yet. */
    private var loading = false
    private var expectedId = ""
    private var loadingSince = 0L
    private var requestedPositionMs = 0L
    private var requestedAt = 0L

    /** The phone's queue changed under the PC's copy; the next move re-sends it whole. */
    private var queueDirty = false
    private var fails = 0
    private var empties = 0

    /** What the PC last said the position was, and how many answers in a row said the same. */
    private var lastRawPositionMs = -1L
    private var stuckPolls = 0

    /** The PC is playing something the phone's queue doesn't have: its queue is being fetched. */
    private var adoptingId: String? = null

    private var aheadJob: Job? = null
    private var commands: Channel<() -> Unit>? = null
    private var poller: Job? = null

    override val playWhenReady: Boolean get() = wantsPlay
    override val isPlaying: Boolean get() = active && !loading && !finished && (status?.playing ?: wantsPlay)

    override val playbackState: Int
        get() = when {
            loading -> Player.STATE_BUFFERING
            finished -> Player.STATE_ENDED
            else -> Player.STATE_READY
        }

    override val positionMs: Long
        get() {
            val s = status
            if (s == null || loading || SystemClock.elapsedRealtime() - requestedAt < SEEK_GRACE_MS) return requestedPositionMs
            if (s.playing == false) return s.positionMs
            val ran = SystemClock.elapsedRealtime() - s.at
            return (s.positionMs + ran).let { val d = knownDurationMs(); if (d > 0) it.coerceAtMost(d) else it }
        }

    override val durationMs: Long get() = knownDurationMs().takeIf { it > 0 } ?: C.TIME_UNSET

    /**
     * The song's length: the PC's word if it gave one, else what the phone already knows about
     * the same song. Without any length the seek bar has no scale and stops answering.
     */
    private fun knownDurationMs(): Long {
        val s = status ?: return 0L
        if (s.durationMs > 0) return s.durationMs
        val item = localPlayer()?.currentMediaItem?.takeIf { it.mediaId == s.id } ?: return 0L
        return item.mediaMetadata.durationMs?.takeIf { it > 0 }
            ?: localPlayer()?.duration?.takeIf { it != C.TIME_UNSET && it > 0 }
            ?: 0L
    }

    override val deviceVolume: Int get() = status?.volume ?: 0

    // ---- link / unlink --------------------------------------------------------

    /** Links to [t]. With a YouTube song on the phone it moves now; otherwise on the next one. */
    fun connect(t: PcTarget) {
        if (active && target?.deviceId == t.deviceId) return
        if (active) stop(resumeHere = false)
        if (!canStart()) {
            say(R.string.handoff_busy)
            return
        }
        val player = localPlayer() ?: return
        val item = player.currentMediaItem
        if (item != null && HandoffQueue.YOUTUBE_ID.matches(item.mediaId)) {
            begin(t, play = player.playWhenReady && player.playbackState != Player.STATE_ENDED)
        } else {
            armed = t
            say(R.string.handoff_armed, t.name)
            changed()
        }
    }

    private fun begin(t: PcTarget, play: Boolean) {
        val player = localPlayer() ?: return
        val item = player.currentMediaItem ?: return
        armed = null
        target = t
        active = true
        fails = 0
        empties = 0
        status = null
        queueDirty = false
        adoptingId = null
        val position = player.currentPosition.coerceAtLeast(0L)
        // The phone goes quiet first, so the two are never both audible — and
        // idle, not just paused, so it doesn't fetch every song the PC plays.
        player.pause()
        player.stop()
        startWorkers()
        load(item, position, play)
        sink?.onRemoteRouteChanged()
        say(R.string.handoff_playing_on, t.name)
        changed()
    }

    /**
     * Hands the music back to the phone at the PC's place and unlinks.
     * [resumeHere]: carry on playing here if the PC was playing.
     */
    fun stop(resumeHere: Boolean, tellPc: Boolean = true) {
        armed = null
        if (!active) {
            changed()
            return
        }
        val s = status
        val wasPlaying = wantsPlay
        val position = positionMs
        if (tellPc) post("/player", JSONObject().put("a", "pause"))
        endSession()
        localPlayer()?.let { player ->
            val index = s?.id?.takeIf { it.isNotEmpty() }?.let { indexOf(player, it) }
            if (index != null) player.seekTo(index, position) else player.seekTo(position)
            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) player.prepare()
            if (resumeHere && wasPlaying) player.play()
        }
    }

    /** The playing song can't be played by the PC: it plays here and the link waits. */
    private fun dropToPhone() {
        val t = target
        val play = wantsPlay
        post("/player", JSONObject().put("a", "pause"))
        endSession()
        armed = t
        changed()
        say(R.string.handoff_not_youtube)
        localPlayer()?.let { player ->
            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) player.prepare()
            if (play) player.play()
        }
    }

    private fun lost(forgetToken: Boolean, @StringRes message: Int) {
        if (forgetToken) target?.let { PcTokenStore.forget(app, it.deviceId) }
        say(message)
        stop(resumeHere = false, tellPc = false)
    }

    private fun endSession() {
        active = false
        poller?.cancel()
        poller = null
        aheadJob?.cancel()
        aheadJob = null
        // Closed, not cancelled: a last "pause" still on its way gets sent.
        commands?.close()
        commands = null
        target = null
        status = null
        loading = false
        finished = false
        wantsPlay = false
        sink?.onRemoteRouteChanged()
        sink?.onRemotePlaybackChanged()
        changed()
    }

    // ---- transport --------------------------------------------------------------

    override fun play() {
        if (!active) return
        val before = status?.playing ?: wantsPlay
        wantsPlay = true
        if (finished) {
            finished = false
            localPlayer()?.currentMediaItem?.let { load(it, 0L, play = true) }
            return
        }
        if (!loading && !before) post("/player", JSONObject().put("a", "toggle"))
        sink?.onRemotePlaybackChanged()
        changed()
    }

    override fun pause() {
        if (!active) return
        wantsPlay = false
        post("/player", JSONObject().put("a", "pause"))
        sink?.onRemotePlaybackChanged()
        changed()
    }

    override fun seekTo(positionMs: Long) {
        if (!active) return
        requestedPositionMs = positionMs.coerceAtLeast(0L)
        requestedAt = SystemClock.elapsedRealtime()
        post("/player", JSONObject().put("a", "seek").put("v", requestedPositionMs / 1000))
        sink?.onRemotePlaybackChanged()
        changed()
    }

    override fun setVolume(fraction: Float) {
        if (!active) return
        post("/player", JSONObject().put("a", "volume").put("v", (fraction.coerceIn(0f, 1f) * 100).roundToInt()))
    }

    override fun restoreQueueCurrent(item: MediaItem?, positionMs: Long, playWhenReady: Boolean): Boolean {
        if (!active) return false
        if (item == null) {
            post("/player", JSONObject().put("a", "pause"))
            wantsPlay = false
            finished = true
            sink?.onRemotePlaybackChanged()
            changed()
        } else {
            load(item, positionMs.coerceAtLeast(0L), playWhenReady)
        }
        return true
    }

    // ---- the phone's player moved -------------------------------------------------

    /**
     * Runs [block] so that whatever goes wrong while the PC is the speaker is logged and
     * ends here: these paths run on the main thread with no handler above them, and an
     * exception on one closes the whole app.
     */
    private inline fun guarded(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.e(TAG, "$what failed", e)
        }
    }

    override fun onLocalTransition(item: MediaItem?, reason: Int) = guarded("onLocalTransition") {
        transition(item, reason)
    }

    private fun transition(item: MediaItem?, reason: Int) {
        item ?: return
        if (!active) {
            // Linked and waiting: something new from search, a tap on a song.
            armed?.let { if (HandoffQueue.YOUTUBE_ID.matches(item.mediaId)) begin(it, play = true) }
            return
        }
        if (!HandoffQueue.YOUTUBE_ID.matches(item.mediaId)) {
            dropToPhone()
            return
        }
        // Already there: the PC moved first and this is the phone catching up,
        // or a queue edit that left the playing song alone.
        if (if (loading) item.mediaId == expectedId else item.mediaId == status?.id) return
        val row = status?.rows?.firstOrNull { it.id == item.mediaId }
        if (row != null && !queueDirty) {
            // The PC holds it: an instant jump.
            beginWaiting(item.mediaId)
            post("/player", JSONObject().put("a", "jump").put("v", row.i).put("id", row.id))
            if (!wantsPlay) post("/player", JSONObject().put("a", "pause"))
            sink?.onRemotePlaybackChanged()
            changed()
        } else {
            load(item, 0L, play = wantsPlay || reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        }
    }

    override fun onLocalQueueChanged() {
        if (!active) return
        // Edits come in bursts (a reorder, autoplay's refill): send once they settle.
        aheadJob?.cancel()
        aheadJob = scope.launch {
            delay(AHEAD_DELAY_MS)
            guarded("sendAhead") { sendAhead() }
        }
    }

    /**
     * Replaces what follows the playing song on the PC with the phone's queue, without
     * touching the song itself. A PC that doesn't know `POST /queue` (404) is left to
     * get the queue whole with the next move instead.
     */
    private fun sendAhead() {
        if (!active || loading) return
        val player = localPlayer() ?: return
        val s = status ?: return
        if (player.currentMediaItem?.mediaId != s.id) return
        val ahead = HandoffQueue.ahead(player)
        // The PC lists the next 19; when it lists all that is left, or what it lists is the
        // start of mine, there is nothing to say.
        val held = s.rows.drop(1).map { it.id }
        val mine = (0 until ahead.length()).map { ahead.getJSONObject(it).getString("id") }
        val same = if (held.size < PC_TELLS - 1) mine == held else mine.take(held.size) == held
        if (same) return
        val t = target ?: return
        val body = JSONObject().put("playing", s.id).put("songs", ahead).toString()
        commands?.trySend {
            val response = http(t, "POST", "/queue", body)
            if (response?.status != 200) scope.launch { if (target === t) queueDirty = true }
            if (response?.status == 401) scope.launch { if (target === t) lost(forgetToken = true, message = R.string.handoff_forgot) }
        }
        queueDirty = false
    }

    override fun onLocalRepeatChanged(repeatMode: Int) = Unit

    override fun onLocalStartedPlaying(player: Player) = guarded("onLocalStartedPlaying") {
        if (!active) {
            armed?.let { if (player.currentMediaItem != null) begin(it, play = true) }
        } else {
            player.pause()
            play()
        }
    }

    // ---- loading ----------------------------------------------------------------------

    private fun beginWaiting(id: String) {
        finished = false
        loading = true
        expectedId = id
        loadingSince = SystemClock.elapsedRealtime()
        requestedPositionMs = 0L
        requestedAt = loadingSince
    }

    /** Sends the playing song and what follows it, whole. */
    private fun load(item: MediaItem, positionMs: Long, play: Boolean) {
        val player = localPlayer() ?: return
        if (!HandoffQueue.YOUTUBE_ID.matches(item.mediaId)) {
            dropToPhone()
            return
        }
        val songs = HandoffQueue.rows(player)
        if (songs.length() == 0) {
            dropToPhone()
            return
        }
        wantsPlay = play
        queueDirty = false
        beginWaiting(item.mediaId)
        requestedPositionMs = positionMs
        post("/handoff", JSONObject().put("songs", songs).put("index", 0).put("position", positionMs / 1000))
        // The PC starts playing by itself; a paused phone must not end up playing there.
        if (!play) post("/player", JSONObject().put("a", "pause"))
        sink?.onRemotePlaybackChanged()
        changed()
    }

    // ---- the PC moved -------------------------------------------------------------------

    private fun onStatus(json: JSONObject) {
        if (!active) return
        val now = SystemClock.elapsedRealtime()
        val songs = json.optJSONArray("songs") ?: JSONArray()
        val rows = (0 until songs.length()).mapNotNull { n ->
            songs.optJSONObject(n)?.let { Row(it.optInt("i", n), it.optString("id")) }
        }
        // An answer that leaves position or duration out (or says null / NaN) is not a song
        // at 0:00: the playhead carries on from the last answer about the same song. Read as
        // 0 it showed 0:00 while the audio went on, until another song replaced the status.
        val playingId = rows.firstOrNull()?.id.orEmpty()
        val before = status?.takeIf { it.id == playingId && playingId.isNotEmpty() }
        if (before == null) { stuckPolls = 0; lastRawPositionMs = -1L }
        val position = json.optDouble("position", Double.NaN)
        val duration = json.optDouble("duration", Double.NaN)
        val saidPlaying = when {
            json.has("playing") -> json.optBoolean("playing")
            json.has("paused") -> !json.optBoolean("paused")
            else -> null
        }
        val reportedDurationMs = if (!duration.isNaN() && duration > 0.0) {
            (duration * 1000).toLong()
        } else {
            before?.durationMs ?: 0L
        }
        // Where the playhead would be had the PC said nothing new.
        val projectedMs = before?.let {
            if (it.playing == false) it.positionMs else (it.positionMs + (now - it.at))
        }?.let { p -> val d = reportedDurationMs.takeIf { it > 0 } ?: knownDurationMs(); if (d > 0) p.coerceAtMost(d) else p }
        val reportedPositionMs = if (!position.isNaN() && position >= 0.0) {
            val raw = (position * 1000).toLong()
            // The PC keeps answering the same position while the song plays, or snaps back to
            // 0:00 in the middle of it: its clock is stuck, the audio is not. After a few such
            // answers the phone runs the playhead itself until the PC's number moves again.
            val running = saidPlaying ?: wantsPlay
            stuckPolls = if (before != null && running && raw == lastRawPositionMs) stuckPolls + 1 else 0
            lastRawPositionMs = raw
            val d = reportedDurationMs.takeIf { it > 0 } ?: knownDurationMs()
            val snappedBack = projectedMs != null && running && raw < 1_000L && projectedMs > 5_000L &&
                (d <= 0 || projectedMs < d - 3_000L) && now - requestedAt >= SEEK_GRACE_MS
            if (projectedMs != null && (stuckPolls >= STUCK_POLLS || snappedBack)) projectedMs else raw
        } else {
            stuckPolls = 0
            projectedMs ?: 0L
        }
        val s = Status(
            id = playingId,
            playing = saidPlaying,
            positionMs = reportedPositionMs,
            durationMs = reportedDurationMs,
            volume = json.optInt("volume"),
            rows = rows,
            at = now,
        )

        if (loading) {
            if (s.id == expectedId) {
                loading = false
                requestedAt = 0L
                // A paused phone must not end up playing on the PC.
                if (!wantsPlay && s.playing == true) post("/player", JSONObject().put("a", "pause"))
            } else if (now - loadingSince > LOAD_TIMEOUT_MS) {
                loading = false
            } else {
                return
            }
        }

        Log.d(TAG, "status id=${s.id} playing=${s.playing} pos=${s.positionMs} dur=${s.durationMs} rows=${s.rows.size} loading=$loading")
        val volumeChanged = status?.let { it.volume != s.volume } ?: true
        status = s
        // The PC's word on play state wins — someone paused it on the PC itself.
        if (s.playing != null && s.id.isNotEmpty()) wantsPlay = s.playing

        if (s.id.isEmpty()) {
            // Nothing left on the PC. Twice in a row, so one odd answer doesn't end the music.
            if (++empties >= 2) onPcFinished()
        } else {
            empties = 0
            finished = false
            val player = localPlayer()
            if (player != null && player.currentMediaItem?.mediaId != s.id) {
                // The PC moved on by itself: the phone's queue follows. A song the phone's
                // queue doesn't have (something new played on the PC, or past what the phone
                // loaded) means taking the PC's queue over.
                val index = indexOf(player, s.id)
                if (index != null) player.seekTo(index, 0L) else adoptPcQueue(s.id)
            } else {
                adoptingId = null
            }
            // The phone stays quiet and idle while the PC plays. Something else (a preload, a
            // seek) can wake it, and it then tries to load the song and fails on its own.
            if (player != null && player.playbackState != Player.STATE_IDLE) {
                player.pause()
                player.stop()
            }
        }
        sink?.onRemotePlaybackChanged()
        if (volumeChanged) sink?.onRemoteVolumeChanged()
        changed()
    }

    /**
     * The PC plays [id] and the phone's queue has no such song: the phone's copy of the queue
     * becomes the PC's, left stopped (the PC owns the clock), so the app, the notification and
     * the lock screen show what is really playing. Once per song.
     */
    private fun adoptPcQueue(id: String) {
        val t = target ?: return
        if (adoptingId == id) return
        adoptingId = id
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) { http(t, "GET", "/queue", null) }
                if (!active || target !== t || status?.id != id) return@launch
                if (response?.status != 200) return@launch
                val list = runCatching { JSONObject(response.body).optJSONArray("songs") }.getOrNull() ?: return@launch
                val songs = (0 until list.length()).mapNotNull { n ->
                    val row = list.optJSONObject(n) ?: return@mapNotNull null
                    val rowId = row.optString("id").takeIf { HandoffQueue.YOUTUBE_ID.matches(it) } ?: return@mapNotNull null
                    Song(
                        videoId = rowId,
                        title = row.optString("title"),
                        artist = row.optString("artist"),
                        thumbnailUrl = row.optString("thumbnail").takeIf { it.startsWith("https://") }
                            ?: "https://i.ytimg.com/vi/$rowId/hqdefault.jpg",
                    )
                }.take(BoundedQueuePlanner.MAX_PHYSICAL_CONTEXT)
                val at = songs.indexOfFirst { it.videoId == id }
                val player = localPlayer() ?: return@launch
                if (at < 0 || player.currentMediaItem?.mediaId == id) return@launch
                player.setMediaItems(songs.map { it.toMediaItem() }, at, 0L)
                changed()
            } catch (e: Exception) {
                Log.e(TAG, "adoptPcQueue failed", e)
            }
        }
    }

    /** The PC ran out of what it holds; the phone's queue, if it has more, goes on. */
    private fun onPcFinished() {
        if (finished) return
        val player = localPlayer() ?: return
        if (player.hasNextMediaItem()) {
            wantsPlay = true
            player.seekToNextMediaItem()
        } else if (player.repeatMode == Player.REPEAT_MODE_ALL && player.mediaItemCount > 0) {
            wantsPlay = true
            player.seekTo(0, 0L)
        } else {
            wantsPlay = false
            finished = true
        }
    }

    // ---- talking to the PC -----------------------------------------------------------------

    private fun startWorkers() {
        val channel = Channel<() -> Unit>(Channel.UNLIMITED)
        commands = channel
        scope.launch(Dispatchers.IO) { for (command in channel) command() }
        poller?.cancel()
        poller = scope.launch { pollLoop() }
    }

    private suspend fun pollLoop() {
        while (currentCoroutineContext().isActive) {
            val t = target ?: return
            val response = withContext(Dispatchers.IO) { http(t, "GET", "/player", null) }
            if (!active || target !== t) return
            when {
                response?.status == 401 -> {
                    lost(forgetToken = true, message = R.string.handoff_forgot)
                    return
                }
                response?.status == 200 -> {
                    fails = 0
                    val json = runCatching { JSONObject(response.body) }.getOrNull()
                    if (json == null) {
                        Log.w(TAG, "GET /player: not JSON: ${response.body.take(200)}")
                    } else {
                        guarded("onStatus") { onStatus(json) }
                    }
                }
                ++fails >= MAX_FAILS -> {
                    lost(forgetToken = false, message = R.string.handoff_lost)
                    return
                }
            }
            // A song that never shows up on the PC must not hold the phone at 0:00 for good.
            if (loading && SystemClock.elapsedRealtime() - loadingSince > LOAD_TIMEOUT_MS) {
                loading = false
                sink?.onRemotePlaybackChanged()
                changed()
            }
            delay(if (loading) 400L else 1_000L)
        }
    }

    private fun post(path: String, body: JSONObject) {
        val t = target ?: return
        val text = body.toString()
        commands?.trySend {
            val response = http(t, "POST", path, text)
            if (response?.status == 401) {
                scope.launch { if (target === t) lost(forgetToken = true, message = R.string.handoff_forgot) }
            }
        }
    }

    private fun http(t: PcTarget, method: String, path: String, body: String?) = runCatching {
        PcHttp.request(t.host, t.port, method, path, t.token, body, maxResponse = MAX_RESPONSE_BYTES)
    }.getOrNull()

    private fun indexOf(player: Player, mediaId: String): Int? {
        val from = player.currentMediaItemIndex.coerceAtLeast(0)
        return (from until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == mediaId }
            ?: (0 until from).firstOrNull { player.getMediaItemAt(it).mediaId == mediaId }
    }

    private fun changed() {
        PcLink.publish(this)
        onChanged()
    }

    private fun say(@StringRes message: Int, vararg args: Any) =
        Toast.makeText(app, app.getString(message, *args), Toast.LENGTH_LONG).show()

    private companion object {
        const val TAG = "PcSpeaker"
        const val SEEK_GRACE_MS = 2_500L
        const val LOAD_TIMEOUT_MS = 8_000L
        const val MAX_FAILS = 10
        const val STUCK_POLLS = 3
        const val AHEAD_DELAY_MS = 700L

        /** How many songs `GET /player` lists: the playing one and 19 after it. */
        const val PC_TELLS = 20
        const val MAX_RESPONSE_BYTES = 1_500_000
    }
}
