// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.music.solanomusic.R
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/** Where Solano Volume (the PC's volume mixer) listens, remembered between sessions. */
object PcMixerStore {
    const val DEFAULT_PORT = 8765
    private const val PREFS = "pcaudio_mixer"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun host(context: Context): String? =
        prefs(context).getString("host", null)?.takeIf { it.isNotBlank() }

    fun port(context: Context): Int = prefs(context).getInt("port", DEFAULT_PORT)

    fun pin(context: Context): String = prefs(context).getString("pin", "") ?: ""

    fun save(context: Context, host: String, port: Int, pin: String) {
        prefs(context).edit()
            .putString("host", host)
            .putInt("port", port)
            .putString("pin", pin)
            .apply()
    }

    fun savePin(context: Context, pin: String) {
        prefs(context).edit().putString("pin", pin).apply()
    }
}

/**
 * The PC's volume mixer on the phone: the master volume, one bar per app that is making
 * sound, and the microphone. It talks to Solano Volume on the PC (its small web API, the
 * same one its web page uses) over a plain socket, because the
 * manifest refuses cleartext HTTP for the app's normal network stacks.
 *
 * With no address saved it looks for Solano Volume on the phone's own Wi-Fi subnet; the
 * address (and the optional PIN) can also be typed. Everything stops when the dialog closes.
 */
class PcMixer(
    private val activity: Activity,
    private val onClosed: () -> Unit,
) {
    private class Row(
        val key: String,
        val label: TextView,
        val number: TextView,
        val mute: TextView,
        val seek: SeekBar,
        val root: View,
    ) {
        var touching = false
        var muted = false
    }

    private val main = Handler(Looper.getMainLooper())
    private val poller: ExecutorService = Executors.newSingleThreadExecutor()
    private val sender: ExecutorService = Executors.newSingleThreadExecutor()
    private val inFlight = AtomicInteger(0)
    private var scanPool: ExecutorService? = null

    private lateinit var dialog: AlertDialog
    private lateinit var status: TextView
    private lateinit var content: LinearLayout

    private val rows = LinkedHashMap<String, Row>()
    private val lastSent = HashMap<String, Long>()
    private var appsSignature: String? = null
    private var closed = false
    private var generation = 0 // bumped whenever the target changes; stale replies are dropped
    private var addressDialog: AlertDialog? = null

    private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()

    fun show() {
        status = TextView(activity).apply { setPadding(0, dp(4), 0, dp(8)) }
        content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(activity).apply { addView(content) }
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(status)
            addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(340)))
        }
        dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.pcmixer_title)
            .setView(root)
            .setNeutralButton(R.string.pcmixer_change_pc, null)
            .setPositiveButton(R.string.pcmixer_close, null)
            .setOnDismissListener { release(); onClosed() }
            .create()
        dialog.show()
        // Set after show(): a listener given to the builder would also close the dialog.
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { askAddress() }

        if (PcMixerStore.host(activity) != null) poll() else scan()
    }

    fun dismiss() {
        if (::dialog.isInitialized && dialog.isShowing) dialog.dismiss()
    }

    /** Idempotent: stops the polling, the scan and any pending send. */
    fun release() {
        if (closed) return
        closed = true
        generation++
        main.removeCallbacksAndMessages(null)
        addressDialog?.setOnDismissListener(null)
        addressDialog?.dismiss()
        addressDialog = null
        scanPool?.shutdownNow()
        poller.shutdownNow()
        sender.shutdownNow()
    }

    // ---- finding the PC

    /** The first three numbers of the phone's Wi-Fi address (a /24 is what home networks use). */
    private fun localPrefix(): String? {
        return try {
            val found = ArrayList<Pair<Boolean, String>>()
            for (nif in NetworkInterface.getNetworkInterfaces()) {
                if (!nif.isUp || nif.isLoopback) continue
                for (address in nif.inetAddresses) {
                    if (address is Inet4Address && address.isSiteLocalAddress) {
                        val parts = address.hostAddress?.split('.') ?: continue
                        if (parts.size == 4) {
                            found.add((nif.name?.startsWith("wlan") == true) to parts.take(3).joinToString("."))
                        }
                    }
                }
            }
            (found.firstOrNull { it.first } ?: found.firstOrNull())?.second
        } catch (_: Exception) {
            null
        }
    }

    /** True when [host] answers like Solano Volume (a 401 means it wants the PIN, which is still it). */
    private fun looksLikeMixer(host: String, port: Int, timeoutMs: Int): Boolean = try {
        val r = MixerHttp.request(host, port, "GET", "/api/state", null, null, timeoutMs)
        (r.status == 200 && r.body.contains("\"master\"")) || (r.status == 401 && r.body.contains("pin"))
    } catch (_: Exception) {
        false
    }

    private fun scan() {
        if (closed) return
        val prefix = localPrefix()
        if (prefix == null) {
            status.setText(R.string.pcmixer_not_found)
            askAddress()
            return
        }
        val mine = ++generation
        val port = PcMixerStore.port(activity)
        status.setText(R.string.pcmixer_searching)
        val pool = Executors.newFixedThreadPool(48)
        scanPool?.shutdownNow()
        scanPool = pool
        Thread({
            val found = AtomicReference<String?>(null)
            val latch = CountDownLatch(254)
            for (n in 1..254) {
                pool.execute {
                    try {
                        val host = "$prefix.$n"
                        if (found.get() == null && looksLikeMixer(host, port, 500)) found.compareAndSet(null, host)
                    } catch (_: Exception) {
                    } finally {
                        latch.countDown()
                    }
                }
            }
            try {
                latch.await(15, TimeUnit.SECONDS)
            } catch (_: InterruptedException) {
            }
            pool.shutdownNow()
            main.post {
                if (closed || mine != generation) return@post
                val host = found.get()
                if (host != null) {
                    PcMixerStore.save(activity, host, port, PcMixerStore.pin(activity))
                    poll()
                } else {
                    status.setText(R.string.pcmixer_not_found)
                    askAddress()
                }
            }
        }, "pcmixer-scan").start()
    }

    private fun parseAddress(text: String): Pair<String, Int>? {
        val clean = text.trim().removePrefix("http://").trimEnd('/')
        if (clean.isEmpty()) return null
        val colon = clean.lastIndexOf(':')
        if (colon < 0) return clean to PcMixerStore.DEFAULT_PORT
        val port = clean.substring(colon + 1).toIntOrNull() ?: return null
        val host = clean.substring(0, colon)
        if (host.isEmpty() || port !in 1..65535) return null
        return host to port
    }

    /** Type the PC's address (and the PIN, if one is set in Solano Volume), or search for it again. */
    private fun askAddress() {
        if (closed || addressDialog != null) return
        val saved = PcMixerStore.host(activity)
        val prefill = saved?.let { "$it:${PcMixerStore.port(activity)}" } ?: ""
        val addressField = EditText(activity).apply {
            setSingleLine()
            setHint(R.string.pcmixer_address_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(prefill)
        }
        val pinField = EditText(activity).apply {
            setSingleLine()
            setHint(R.string.pcmixer_pin_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(PcMixerStore.pin(activity))
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(addressField)
            addView(pinField)
        }
        val ask = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.pcmixer_address_title)
            .setMessage(R.string.pcmixer_address_body)
            .setView(box)
            .setPositiveButton(R.string.pcmixer_save, null)
            .setNeutralButton(R.string.pcmixer_search, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        ask.setOnDismissListener { addressDialog = null }
        addressDialog = ask
        ask.show()
        ask.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val parsed = parseAddress(addressField.text.toString())
            if (parsed == null) {
                Toast.makeText(activity, R.string.pcmixer_address_invalid, Toast.LENGTH_SHORT).show()
            } else {
                PcMixerStore.save(activity, parsed.first, parsed.second, pinField.text.toString().trim())
                ask.dismiss()
                restart()
            }
        }
        ask.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            ask.dismiss()
            scan()
        }
    }

    /** Asked after a 401: the PC wants a PIN and the saved one is missing or wrong. */
    private fun askPin() {
        if (closed || addressDialog != null) return
        status.setText(R.string.pcmixer_pin_needed)
        val pinField = EditText(activity).apply {
            setSingleLine()
            setHint(R.string.pcmixer_pin_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(pinField)
        }
        val ask = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.pcmixer_pin_title)
            .setView(box)
            .setPositiveButton(R.string.pcmixer_save) { _, _ ->
                PcMixerStore.savePin(activity, pinField.text.toString().trim())
                restart()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        ask.setOnDismissListener { addressDialog = null }
        addressDialog = ask
        ask.show()
    }

    private fun restart() {
        generation++
        rows.clear()
        appsSignature = null
        content.removeAllViews()
        poll()
    }

    // ---- polling

    private fun poll() {
        if (closed) return
        val host = PcMixerStore.host(activity) ?: return
        val port = PcMixerStore.port(activity)
        val pin = PcMixerStore.pin(activity)
        val mine = generation
        try {
            poller.execute {
                val reply = try {
                    MixerHttp.request(host, port, "GET", "/api/state", pin.ifEmpty { null }, null, 2_500)
                } catch (_: Exception) {
                    null
                }
                main.post { if (!closed && mine == generation) onState(host, reply) }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
        }
    }

    private fun scheduleNext(delayMs: Long) {
        val mine = generation
        main.postDelayed({ if (!closed && mine == generation) poll() }, delayMs)
    }

    private fun onState(host: String, reply: MixerHttp.Response?) {
        when {
            reply == null -> {
                status.text = activity.getString(R.string.pcmixer_unreachable, host)
                scheduleNext(3_000)
            }
            reply.status == 401 -> askPin()
            reply.status == 200 -> {
                try {
                    render(JSONObject(reply.body))
                    status.text = activity.getString(R.string.pcmixer_connected, host)
                } catch (_: Exception) {
                    status.text = activity.getString(R.string.pcmixer_unreachable, host)
                }
                scheduleNext(1_500)
            }
            else -> {
                status.text = activity.getString(R.string.pcmixer_unreachable, host)
                scheduleNext(3_000)
            }
        }
    }

    // ---- drawing

    private fun render(state: JSONObject) {
        val master = state.getJSONObject("master")
        val mic = state.getJSONObject("mic")
        val apps = state.getJSONArray("apps")
        val names = ArrayList<String>()
        for (i in 0 until apps.length()) names.add(apps.getJSONObject(i).getString("name"))
        val signature = names.joinToString("|")
        if ((signature != appsSignature || rows.isEmpty()) && rows.values.none { it.touching }) {
            rebuild(names)
            appsSignature = signature
        }
        rows["master"]?.let { update(it, master.optDouble("vol", 0.0), master.optBoolean("muted", false)) }
        rows["mic"]?.let { update(it, mic.optDouble("vol", 0.0), mic.optBoolean("muted", false)) }
        for (i in 0 until apps.length()) {
            val app = apps.getJSONObject(i)
            rows["app:" + app.getString("name")]?.let {
                update(it, app.optDouble("vol", 0.0), app.optBoolean("muted", false))
            }
        }
    }

    private fun update(row: Row, volume: Double, muted: Boolean) {
        if (row.touching) return
        val percent = Math.round(volume * 100).toInt().coerceIn(0, 100)
        row.seek.progress = percent
        row.number.text = percent.toString()
        row.muted = muted
        row.mute.text = if (muted) "\uD83D\uDD07" else "\uD83D\uDD0A"
        row.root.alpha = if (muted) 0.55f else 1f
    }

    private fun rebuild(appNames: List<String>) {
        rows.clear()
        content.removeAllViews()
        section(R.string.pcmixer_output)
        addRow("master", activity.getString(R.string.pcmixer_master), "/api/master", null)
        section(R.string.pcmixer_apps)
        if (appNames.isEmpty()) {
            content.addView(TextView(activity).apply {
                setText(R.string.pcmixer_no_apps)
                alpha = 0.7f
                setPadding(0, dp(6), 0, dp(6))
            })
        }
        for (name in appNames) addRow("app:$name", name, "/api/app", name)
        section(R.string.pcmixer_mic)
        addRow("mic", activity.getString(R.string.pcmixer_mic), "/api/mic", null)
    }

    private fun section(titleRes: Int) {
        content.addView(TextView(activity).apply {
            setText(titleRes)
            textSize = 12f
            alpha = 0.7f
            setPadding(0, dp(14), 0, dp(2))
        })
    }

    /** [path] is the API route; [appName] is only for the per-app route, which says which app. */
    private fun addRow(key: String, title: String, path: String, appName: String?) {
        val mute = TextView(activity).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            minWidth = dp(44)
            minHeight = dp(40)
        }
        val label = TextView(activity).apply {
            text = title
            textSize = 15f
            setSingleLine()
        }
        val number = TextView(activity).apply { alpha = 0.7f }
        val seek = SeekBar(activity).apply { max = 100 }
        val top = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(mute)
            addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(number)
        }
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            addView(top)
            addView(seek, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val row = Row(key, label, number, mute, seek, root)

        fun body(): JSONObject = JSONObject().apply { if (appName != null) put("name", appName) }

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                row.number.text = progress.toString()
                if (fromUser) throttled(key) { post(path, body().put("vol", progress / 100.0)) }
            }

            override fun onStartTrackingTouch(bar: SeekBar) {
                row.touching = true
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                row.touching = false
                post(path, body().put("vol", bar.progress / 100.0))
            }
        })
        mute.setOnClickListener {
            row.muted = !row.muted
            row.mute.text = if (row.muted) "\uD83D\uDD07" else "\uD83D\uDD0A"
            row.root.alpha = if (row.muted) 0.55f else 1f
            post(path, body().put("muted", row.muted))
        }
        rows[key] = row
        content.addView(root)
    }

    // ---- sending

    /** Runs [send] at most every 80 ms while a bar is being dragged; the last value is sent on release. */
    private fun throttled(key: String, send: () -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (now - (lastSent[key] ?: 0L) >= 80L) {
            lastSent[key] = now
            send()
        }
    }

    private fun post(path: String, body: JSONObject) {
        if (closed || inFlight.get() > 4) return
        val host = PcMixerStore.host(activity) ?: return
        val port = PcMixerStore.port(activity)
        val pin = PcMixerStore.pin(activity)
        val json = body.toString()
        inFlight.incrementAndGet()
        try {
            sender.execute {
                try {
                    MixerHttp.request(host, port, "POST", path, pin.ifEmpty { null }, json, 2_000)
                } catch (_: Exception) {
                } finally {
                    inFlight.decrementAndGet()
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            inFlight.decrementAndGet()
        }
    }
}

/**
 * Minimal HTTP client over a raw socket for Solano Volume's API (cleartext HTTP is refused by
 * the manifest for the normal stacks). It sends the PIN
 * in the `X-Pin` header, which is what Solano Volume reads; no change is needed on the PC.
 */
internal object MixerHttp {
    class Response(val status: Int, val body: String)

    private const val MAX_RESPONSE = 64 * 1024

    /** Never put the PIN in an exception message or a log line. */
    fun request(
        host: String,
        port: Int,
        method: String,
        path: String,
        pin: String? = null,
        json: String? = null,
        timeoutMs: Int = 4_000,
    ): Response {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            socket.soTimeout = timeoutMs
            val body = (json ?: "").toByteArray(Charsets.UTF_8)
            val head = buildString {
                append(method).append(' ').append(path).append(" HTTP/1.1\r\n")
                append("Host: ").append(host).append(':').append(port).append("\r\n")
                append("Connection: close\r\n")
                append("Accept: application/json\r\n")
                if (!pin.isNullOrEmpty()) append("X-Pin: ").append(pin).append("\r\n")
                if (json != null || method == "POST") {
                    append("Content-Type: application/json\r\n")
                    append("Content-Length: ").append(body.size).append("\r\n")
                }
                append("\r\n")
            }
            val out = socket.getOutputStream()
            out.write(head.toByteArray(Charsets.UTF_8))
            if (body.isNotEmpty()) out.write(body)
            out.flush()
            return parse(socket.getInputStream())
        }
    }

    private fun parse(input: InputStream): Response {
        val raw = ByteArrayOutputStream()
        val buffer = ByteArray(2048)
        var headerEnd = -1
        while (headerEnd < 0) {
            val n = input.read(buffer)
            if (n < 0) break
            raw.write(buffer, 0, n)
            if (raw.size() > MAX_RESPONSE) throw IOException("response too large")
            headerEnd = indexOfHeaderEnd(raw.toByteArray())
        }
        val bytes = raw.toByteArray()
        if (headerEnd < 0) throw IOException("bad response")
        val header = String(bytes, 0, headerEnd, Charsets.ISO_8859_1)
        val status = header.lineSequence().first().split(' ').getOrNull(1)?.toIntOrNull()
            ?: throw IOException("bad status line")
        val length = header.lineSequence()
            .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
            ?.substringAfter(':')?.trim()?.toIntOrNull()
        val body = ByteArrayOutputStream()
        body.write(bytes, headerEnd + 4, bytes.size - headerEnd - 4)
        while (length == null || body.size() < length) {
            val n = input.read(buffer)
            if (n < 0) break
            body.write(buffer, 0, n)
            if (body.size() > MAX_RESPONSE) throw IOException("response too large")
        }
        return Response(status, body.toString(Charsets.UTF_8.name()))
    }

    private fun indexOfHeaderEnd(data: ByteArray): Int {
        for (i in 0..data.size - 4) {
            if (data[i] == '\r'.code.toByte() && data[i + 1] == '\n'.code.toByte() &&
                data[i + 2] == '\r'.code.toByte() && data[i + 3] == '\n'.code.toByte()
            ) return i
        }
        return -1
    }
}
