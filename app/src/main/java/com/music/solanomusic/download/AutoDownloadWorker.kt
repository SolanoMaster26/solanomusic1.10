package com.music.solanomusic.download

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.music.solanomusic.data.settings.AppSettings
import com.music.solanomusic.data.stats.ListeningStats
import com.music.solanomusic.data.stats.ReplayPeriod
import java.util.concurrent.TimeUnit

/** Once a day on Wi-Fi, saves the most played songs that are not on the device yet. */
class AutoDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!AppSettings.autoDownload.value) return Result.success()
        // Remembered so a download the listener deletes does not come back.
        val prefs = applicationContext.getSharedPreferences("auto_download", Context.MODE_PRIVATE)
        val done = prefs.getStringSet("done", emptySet()).orEmpty()
        val wanted = ListeningStats.summary(ReplayPeriod.ALL_TIME).songs
            .map { it.song }
            .filter { it.localUri == null && VIDEO_ID.matches(it.videoId) }
            .take(TOP)
            .filter { it.videoId !in done && it.videoId !in Downloads.saved.value }
        if (wanted.isEmpty()) return Result.success()
        val handled = Downloads.downloadNow(applicationContext, wanted, null)
        prefs.edit().putStringSet("done", done + handled).apply()
        return Result.success()
    }

    companion object {
        private const val WORK = "auto-download-top-songs"
        private const val TOP = 25
        private val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")

        /** Schedules or cancels the daily run to match the setting. */
        fun apply(context: Context, enabled: Boolean) {
            val manager = WorkManager.getInstance(context)
            if (!enabled) {
                manager.cancelUniqueWork(WORK)
                return
            }
            val request = PeriodicWorkRequestBuilder<AutoDownloadWorker>(24, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresBatteryNotLow(true)
                        .setRequiresStorageNotLow(true)
                        .build(),
                )
                .build()
            manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
