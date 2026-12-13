// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.crash

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import com.music.solanomusic.BuildConfig
import com.music.solanomusic.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A crash report kept on this device, shareable with one tap on the next launch.
 *
 * ## What it does
 *
 * Installs itself as the process's default uncaught-exception handler, writes the
 * stack trace (with the device and build it came from) to a small text file under
 * `filesDir/crash/`, and then hands the exception on to whoever was installed
 * before it, so the system's own crash handling still runs. The next time the
 * app opens, [offerShare] asks whether to share that file.
 *
 * ## What it does not do
 *
 *  - Nothing is uploaded. The file leaves the device only when the listener picks
 *    an app in the share sheet.
 *  - It does not see native crashes (SIGSEGV in a codec, say) or ANRs: those never
 *    reach a Java handler. Those still need `adb logcat` or the system's own
 *    "app stopped" report.
 *
 * The playback service lives in this process, so its crashes land here too.
 */
object CrashLog {

    private const val DIRECTORY = "crash"
    private const val PREFS = "crash_log"
    private const val KEY_ACKNOWLEDGED = "acknowledged"
    private const val FILE_PREFIX = "crash-"
    private const val FILE_SUFFIX = ".txt"
    private const val KEEP = 5

    /** A trace is a few KB; this only stops a pathological message from filling the disk. */
    private const val MAX_CHARS = 60_000

    @Volatile
    private var installed = false

    /** Call first thing in `Application.onCreate`, before anything that could crash. */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Writing must never replace the crash with a different one.
            runCatching { write(app, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    // ── Writing ─────────────────────────────────────────────────────────────

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val directory = File(context.filesDir, DIRECTORY).apply { mkdirs() }
        val now = System.currentTimeMillis()
        File(directory, "$FILE_PREFIX$now$FILE_SUFFIX").writeText(report(now, thread.name, error))
        directory.listFiles()
            ?.filter { it.name.startsWith(FILE_PREFIX) }
            ?.sortedByDescending { timeOf(it) }
            ?.drop(KEEP)
            ?.forEach { it.delete() }
    }

    private fun report(timeMs: Long, threadName: String, error: Throwable): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT).format(Date(timeMs))
        val header = buildString {
            appendLine("SolanoMusic crash report")
            appendLine("Time: $stamp")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})${if (BuildConfig.DEBUG) " debug" else ""}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thread: $threadName")
            appendLine()
        }
        return redact(header + error.stackTraceToString()).take(MAX_CHARS)
    }

    private val SECRET = Regex(
        "(?i)(cookie|authorization|bearer|token|sapisid|api[_-]?key|secret|password)([\"'=:\\s]+)[^\\s\"',;&]{6,}",
    )
    private val SECRET_PARAM = Regex("(?i)([?&](?:key|token|sig|signature|auth|access_token)=)[^&\\s]+")

    /**
     * A stack trace's message is whatever the failing code put in it, and for a
     * network error that can be a whole request line. The report is meant to be
     * pasted into an issue, so anything shaped like a credential is blanked first.
     */
    internal fun redact(text: String): String =
        text.replace(SECRET, "$1$2<redacted>").replace(SECRET_PARAM, "$1<redacted>")

    // ── Reading ─────────────────────────────────────────────────────────────

    private fun timeOf(file: File): Long =
        file.name.removePrefix(FILE_PREFIX).removeSuffix(FILE_SUFFIX).toLongOrNull() ?: 0L

    /** The newest report the listener has not yet seen, or null. */
    fun pending(context: Context): File? {
        val seen = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_ACKNOWLEDGED, 0L)
        return File(context.filesDir, DIRECTORY).listFiles()
            ?.filter { it.name.startsWith(FILE_PREFIX) && timeOf(it) > seen }
            ?.maxByOrNull { timeOf(it) }
    }

    private fun acknowledge(context: Context, report: File) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_ACKNOWLEDGED, timeOf(report)).apply()
    }

    // ── Sharing ─────────────────────────────────────────────────────────────

    /**
     * On a fresh launch after a crash: asks whether to share the report.
     * Nothing is shown when there is none. Either answer marks it seen; the file
     * itself stays until newer reports push it out of the last [KEEP].
     */
    fun offerShare(activity: androidx.appcompat.app.AppCompatActivity) {
        val report = pending(activity) ?: return
        acknowledge(activity, report)
        AlertDialog.Builder(activity)
            .setTitle(R.string.crash_title)
            .setMessage(R.string.crash_message)
            .setPositiveButton(R.string.crash_share) { _, _ -> share(activity, report) }
            .setNegativeButton(R.string.crash_dismiss, null)
            .show()
    }

    private fun share(context: Context, report: File) {
        runCatching {
            // cache/shared/ is the folder the FileProvider already exposes (see
            // @xml/file_paths); the files dir is deliberately not.
            val shared = File(context.cacheDir, "shared").apply { mkdirs() }
            val copy = File(shared, "solanomusic-crash-${timeOf(report)}.txt")
            report.copyTo(copy, overwrite = true)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SolanoMusic ${BuildConfig.VERSION_NAME} crash report")
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, context.getString(R.string.crash_share)).apply {
                    if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }
}
