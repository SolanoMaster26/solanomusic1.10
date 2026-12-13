// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import android.app.AlertDialog
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.music.solanomusic.R
import com.music.solanomusic.playback.playBoundedContext
import com.music.solanomusic.playback.QueueSource
import com.music.solanomusic.playback.QueueShuffle
import com.music.solanomusic.playback.BoundedQueuePlanner
import com.music.solanomusic.data.model.PlaybackSourceType
import com.music.solanomusic.data.model.Song
import com.music.solanomusic.playback.PlaybackService
import com.music.solanomusic.playback.playSongs
import com.music.solanomusic.playback.toSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Handoff: moves what the phone is playing to a computer running ytm-rs (or
 * brings it back), and drives that computer's player. The PC plays from YouTube
 * itself, so only video ids travel. Uses the same discovery and pairing as
 * "connect to a PC".
 */
class HandoffActivity : ComponentActivity() {
    private class Target(val device: PcDevice, val host: String, val token: String)

    private var player: ListenableFuture<MediaController>? = null
    private var dialog: AlertDialog? = null
    private var discovery: PcDiscovery? = null
    private var polling: Job? = null
    private var remote: JSONObject = JSONObject()

    /** Opened from the output drawer's SolanoHandoff row: find the PC and link, no control panel. */
    private var quick = false
    private var choosing = false
    private var autoPick: Job? = null
    private var autoOff = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        quick = intent.getBooleanExtra(EXTRA_QUICK, false)
        if (quick && PcLink.linked) {
            // The row doubles as the way back: already linked, so tapping it again unlinks.
            PcLink.disconnect(resumeHere = true)
            finish()
            return
        }
        player = MediaController.Builder(this, SessionToken(this, ComponentName(this, PlaybackService::class.java))).buildAsync()
        if (Build.VERSION.SDK_INT >= 37 && applicationInfo.targetSdkVersion >= 37) {
            requestPermissions(arrayOf("android.permission.ACCESS_LOCAL_NETWORK"), 1)
        }
        pickPc()
    }

    override fun onDestroy() {
        discovery?.stop()
        dialog?.setOnDismissListener(null)
        dialog?.dismiss()
        player?.let(MediaController::releaseFuture)
        super.onDestroy()
    }

    private fun builder() = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)

    /** Swaps the dialog on screen without ending the activity. */
    private fun show(next: AlertDialog) {
        dialog?.setOnDismissListener(null)
        dialog?.dismiss()
        next.setOnDismissListener { finish() }
        dialog = next
        next.show()
    }

    private fun say(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun pickPc() {
        val found = ArrayList<PcDevice>()
        val names = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        val list = ListView(this).apply {
            adapter = names
            setOnItemClickListener { _, _, i, _ -> found.getOrNull(i)?.let(::choose) }
        }
        show(
            builder().setTitle(if (quick) R.string.handoff_searching else R.string.handoff_pick)
                .setView(list)
                .setNeutralButton(R.string.handoff_forget_pcs, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create(),
        )
        // Set after showing, so the button doesn't close the dialog (and the screen) itself.
        dialog?.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener { forgetList() }
        discovery = PcDiscovery(this, onChange = { devices ->
            found.clear()
            found.addAll(devices)
            names.clear()
            names.addAll(devices.map { it.name })
            if (quick) pickAlone(devices)
        }).also { it.start() }
    }

    /**
     * One PC in reach is the one to use: after a beat for a second to show up, go
     * straight to it. With several, the list stays for the listener to choose.
     */
    private fun pickAlone(devices: List<PcDevice>) {
        autoPick?.cancel()
        val only = devices.singleOrNull()
        if (only == null || autoOff) return
        autoPick = lifecycleScope.launch {
            delay(AUTO_PICK_MS)
            choose(only)
        }
    }

    private fun choose(device: PcDevice) {
        if (choosing) return
        choosing = true
        lifecycleScope.launch {
            val host = withContext(Dispatchers.IO) { PcControl.reachableHost(device) }
            if (host == null) {
                // No second try on its own; the list is still there to tap.
                choosing = false
                autoOff = true
                say(getString(R.string.handoff_unreachable))
                return@launch
            }
            discovery?.stop()
            val token = PcTokenStore.token(this@HandoffActivity, device.deviceId)
            if (token == null) askCode(device, host) else proceed(Target(device, host, token))
        }
    }

    /** Paired and reachable: link straight away from the drawer, or open the panel from the tile. */
    private fun proceed(target: Target) = if (quick) send(target) else control(target)

    private fun askCode(device: PcDevice, host: String) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(6))
            hint = "123456"
        }
        show(
            builder().setTitle(getString(R.string.pcaudio_code_title, device.name))
                .setMessage(R.string.pcaudio_code_hint)
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.pcaudio_code_ok, null)
                .create(),
        )
        // Set after showing, so a wrong code leaves the dialog open.
        dialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val phone = (Settings.Global.getString(contentResolver, "device_name") ?: Build.MODEL).take(48)
            val code = input.text.toString()
            lifecycleScope.launch {
                when (val r = withContext(Dispatchers.IO) { PcControl.pair(host, device.port, code, phone) }) {
                    is PcResult.Ok -> {
                        PcTokenStore.save(this@HandoffActivity, device.deviceId, r.value.token, device.name)
                        proceed(Target(device, host, r.value.token))
                    }
                    is PcResult.Fail -> say(getString(if (r.http == 429) R.string.pcaudio_code_locked else R.string.pcaudio_code_bad))
                }
            }
        }
    }

    private fun control(target: Target) {
        val pad = (16 * resources.displayMetrics.density).toInt()
        val now = TextView(this).apply { textSize = 16f }
        val seek = SeekBar(this)
        val volume = SeekBar(this).apply { max = 100 }
        val upcoming = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        var holding: View? = null

        fun button(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        }
        fun row(vararg views: View) = LinearLayout(this).apply {
            views.forEach { addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)) }
        }
        fun release(bar: SeekBar, action: String) = bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, value: Int, fromUser: Boolean) {}
            override fun onStartTrackingTouch(s: SeekBar) { holding = s }
            override fun onStopTrackingTouch(s: SeekBar) {
                holding = null
                press(target, action, s.progress)
            }
        })
        release(seek, "seek")
        release(volume, "volume")

        val list = ListView(this).apply {
            adapter = upcoming
            setOnItemClickListener { _, _, i, _ ->
                remote.optJSONArray("songs")?.optJSONObject(i)?.let { press(target, "jump", it.optInt("i"), it.optString("id")) }
            }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, 0)
            addView(row(button(getString(R.string.handoff_send)) { send(target) }, button(getString(R.string.handoff_take)) { take(target) }))
            addView(now)
            addView(seek)
            addView(row(button("⏮") { press(target, "prev") }, button("⏯") { press(target, "toggle") }, button("⏭") { press(target, "next") }))
            addView(row(button(getString(R.string.handoff_shuffle)) { press(target, "shuffle") }, button(getString(R.string.handoff_repeat)) { press(target, "repeat") }))
            addView(TextView(this@HandoffActivity).apply { setText(R.string.handoff_volume) })
            addView(volume)
            addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        show(builder().setTitle("Handoff · ${target.device.name}").setView(root).setNegativeButton(R.string.handoff_close, null).create())

        polling?.cancel()
        polling = lifecycleScope.launch {
            var drawn = ""
            while (true) {
                val state = fetch(target)
                if (state != null) {
                    remote = state
                    val songs = state.optJSONArray("songs") ?: JSONArray()
                    val first = songs.optJSONObject(0)
                    now.text = if (first == null) getString(R.string.handoff_idle) else "${first.optString("title")}\n${first.optString("artist")}"
                    if (holding !== seek) {
                        seek.max = state.optInt("duration")
                        seek.progress = state.optInt("position")
                    }
                    if (holding !== volume) volume.progress = state.optInt("volume")
                    // Only when it changed, so the list doesn't jump under a finger.
                    if (songs.toString() != drawn) {
                        drawn = songs.toString()
                        upcoming.clear()
                        for (i in 0 until songs.length()) {
                            val s = songs.getJSONObject(i)
                            upcoming.add("${s.optString("title")} · ${s.optString("artist")}")
                        }
                    }
                } else {
                    now.setText(R.string.handoff_unreachable)
                }
                delay(1_000)
            }
        }
    }

    /**
     * Every paired PC, reachable or not, to be forgotten: the PC doesn't have to be on.
     * Next time it is picked, it asks for the code again.
     */
    private fun forgetList() {
        val pcs = PcTokenStore.paired(this)
        if (pcs.isEmpty()) {
            say(getString(R.string.handoff_forget_none))
            return
        }
        discovery?.stop()
        autoPick?.cancel()
        show(
            builder().setTitle(R.string.handoff_forget_pcs)
                .setItems(pcs.map { it.second }.toTypedArray()) { _, i ->
                    val (deviceId, name) = pcs[i]
                    if (PcLink.state.value.name == name) PcLink.disconnect(resumeHere = false)
                    PcTokenStore.forget(this, deviceId)
                    say(getString(R.string.handoff_forget_done))
                    finish()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create(),
        )
    }

    /** One call to the PC; null on any failure. A 401 means it forgot this phone. */
    private suspend fun call(target: Target, method: String, path: String, body: JSONObject?): JSONObject? {
        val response = withContext(Dispatchers.IO) {
            runCatching {
                PcHttp.request(target.host, target.device.port, method, path, target.token, body?.toString(), maxResponse = MAX_QUEUE_BYTES)
            }.getOrNull()
        } ?: return null
        if (response.status == 401) {
            polling?.cancel()
            PcTokenStore.forget(this, target.device.deviceId)
            askCode(target.device, target.host)
        }
        if (response.status != 200) return null
        return runCatching { JSONObject(response.body) }.getOrNull()
    }

    private suspend fun fetch(target: Target) = call(target, "GET", "/player", null)

    private fun press(target: Target, action: String, value: Int? = null, id: String? = null) {
        lifecycleScope.launch {
            val body = JSONObject().put("a", action).putOpt("v", value).putOpt("id", id)
            if (call(target, "POST", "/player", body) == null) say(getString(R.string.handoff_failed))
        }
    }

    /**
     * Phone → PC: links the phone to the PC. From here the phone's own player
     * (app, notification, lock screen) drives the PC, and anything played on the
     * phone goes there, until the link is ended.
     */
    private fun send(target: Target) {
        lifecycleScope.launch {
            // The speaker lives in the playback service, which the controller is what brings
            // up: from the drawer this can run before it is there.
            runCatching { player?.await() }
            val link = PcTarget(target.device.name, target.device.deviceId, target.host, target.device.port, target.token)
            if (PcLink.connect(link)) polling?.cancel() else say(getString(R.string.handoff_failed))
            finish()
        }
    }

    /** PC → phone. */
    private fun take(target: Target) {
        if (PcLink.linked) {
            // The phone already holds the PC's queue: it picks up where the PC is.
            PcLink.disconnect(resumeHere = true)
            finish()
            return
        }
        lifecycleScope.launch {
            val phone = runCatching { player?.await() }.getOrNull() ?: return@launch
            val state = fetch(target)
            val list = call(target, "GET", "/queue", null)?.optJSONArray("songs")
            if (state == null || list == null || list.length() == 0) {
                say(getString(R.string.handoff_idle))
                return@launch
            }
            val songs = (0 until list.length()).map {
                val s = list.getJSONObject(it)
                val id = s.getString("id")
                Song(videoId = id, title = s.optString("title"), artist = s.optString("artist"), thumbnailUrl = s.optString("thumbnail").takeIf { it.startsWith("https://") } ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg")
            }
            press(target, "pause")
            // The order is the PC's; shuffling it again would lose it.
            QueueShuffle.disableForNextQueue()
            if (songs.size > BoundedQueuePlanner.MAX_PHYSICAL_CONTEXT) {
                phone.playBoundedContext(songs, 0, QueueSource("Handoff", PlaybackSourceType.QUEUE), null, shuffle = false)
            } else {
                phone.playSongs(songs, 0)
            }
            // The service may still be building the queue: seek once the song is in.
            repeat(50) {
                if (phone.currentMediaItem?.mediaId == songs.first().videoId) {
                    phone.seekTo(state.optLong("position") * 1000)
                    return@launch
                }
                delay(100)
            }
        }
    }

    companion object {
        /** Boolean extra: link to the PC straight from the output drawer. */
        const val EXTRA_QUICK = "quick"
        private const val MAX_QUEUE_BYTES = 1_500_000
        private const val AUTO_PICK_MS = 600L
    }
}
