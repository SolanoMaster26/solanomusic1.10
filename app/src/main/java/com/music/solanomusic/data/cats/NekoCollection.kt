// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.data.cats

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.music.solanomusic.MainActivity
import com.music.solanomusic.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** A small, local-only collection of Android Neko inspired visitors. */
internal object NekoCollection {
    private const val PREFS = "sol_neko_collection"
    private const val ENABLED = "enabled"
    private const val CATS = "cats"
    private const val PENDING = "pending"
    const val WORK_NAME = "neko_random_visitors"
    const val CHANNEL_ID = "neko_visitors"
    const val ACTION_COLLECT = "com.music.solanomusic.action.COLLECT_NEKO"
    const val EXTRA_ID = "neko_id"
    const val EXTRA_VARIANT = "neko_variant"

    val names = listOf(
        "Naranjito", "Moka", "Nube", "Mantequilla", "Sombra",
        "Canela", "Trueno", "Luna", "Chispa", "Café",
        "Pistacho", "Copito", "Tizón", "Miel", "Bowie",
        "Pixel", "Frijolito", "Cometa", "Calcetines", "Sol",
    )

    data class Cat(val variant: Int, val count: Int)

    fun enabled(context: Context) = prefs(context).getBoolean(ENABLED, false)

    fun collection(context: Context): Map<Int, Cat> {
        val encoded = prefs(context).getString(CATS, "[]") ?: "[]"
        val array = runCatching { JSONArray(encoded) }.getOrDefault(JSONArray())
        return buildMap {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val variant = item.optInt("variant", -1)
                if (variant in names.indices) put(variant, Cat(variant, item.optInt("count", 1).coerceAtLeast(1)))
            }
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(ENABLED, enabled).apply()
        val manager = WorkManager.getInstance(context)
        if (enabled) schedule(context, Random.nextLong(1, 9))
        else manager.cancelUniqueWork(WORK_NAME)
    }

    fun pending(context: Context): Pair<String, Int>? {
        val pending = pendingMap(context)
        val id = pending.keys().asSequence().firstOrNull() ?: return null
        val variant = pending.optInt(id, -1).takeIf { it in names.indices } ?: return null
        return id to variant
    }

    fun setPending(context: Context, id: String, variant: Int) {
        prefs(context).edit().putString(PENDING, pendingMap(context).put(id, variant).toString()).apply()
    }

    fun collect(context: Context, id: String, variant: Int): Boolean {
        val pending = pendingMap(context)
        if (pending.optInt(id, -1) != variant) return false
        val cats = collection(context).toMutableMap()
        val old = cats[variant]
        cats[variant] = Cat(variant, (old?.count ?: 0) + 1)
        val array = JSONArray()
        cats.values.sortedBy { it.variant }.forEach { cat ->
            array.put(JSONObject().put("variant", cat.variant).put("count", cat.count))
        }
        pending.remove(id)
        prefs(context).edit().putString(CATS, array.toString()).putString(PENDING, pending.toString()).apply()
        return true
    }

    fun clearPending(context: Context, id: String) {
        val pending = pendingMap(context)
        pending.remove(id)
        prefs(context).edit().putString(PENDING, pending.toString()).apply()
    }

    fun schedule(context: Context, hours: Long = Random.nextLong(6, 9)) {
        if (!enabled(context)) return
        val request = OneTimeWorkRequestBuilder<NekoVisitorWorker>()
            .setInitialDelay(hours, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun pendingMap(context: Context): JSONObject {
        val encoded = prefs(context).getString(PENDING, "{}") ?: "{}"
        return runCatching { JSONObject(encoded) }.getOrDefault(JSONObject())
    }
}

/** An OS-managed timer; the next visit is randomized to roughly 3–4 times a day. */
internal class NekoVisitorWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        if (!NekoCollection.enabled(applicationContext)) return Result.success()
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            NekoCollection.schedule(applicationContext)
            return Result.success()
        }
        val id = java.util.UUID.randomUUID().toString()
        val variant = Random.nextInt(NekoCollection.names.size)
        NekoCollection.setPending(applicationContext, id, variant)
        if (!showArrival(applicationContext, id, variant)) NekoCollection.clearPending(applicationContext, id)
        NekoCollection.schedule(applicationContext)
        return Result.success()
    }

    private fun showArrival(context: Context, id: String, variant: Int): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(NekoCollection.CHANNEL_ID, "Visitas de gatos", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val collect = PendingIntent.getBroadcast(
            context, id.hashCode(), Intent(context, NekoCollectReceiver::class.java)
                .setAction(NekoCollection.ACTION_COLLECT)
                .putExtra(NekoCollection.EXTRA_ID, id)
                .putExtra(NekoCollection.EXTRA_VARIANT, variant),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, NekoCollection.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle("¡Un gato visitó a Sol!")
            .setContentText("${NekoCollection.names[variant]} está esperando que lo colecciones.")
            .setContentIntent(open)
            .addAction(0, "Coleccionar", collect)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .build()
        return runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), notification); true }.getOrDefault(false)
    }
}

/** The notification action adds the visitor to the local collection. */
internal class NekoCollectReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NekoCollection.ACTION_COLLECT) return
        val id = intent.getStringExtra(NekoCollection.EXTRA_ID) ?: return
        val variant = intent.getIntExtra(NekoCollection.EXTRA_VARIANT, -1)
        if (NekoCollection.collect(context, id, variant)) {
            NotificationManagerCompat.from(context).cancel(id.hashCode())
            val notification = NotificationCompat.Builder(context, NekoCollection.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle("¡Gato coleccionado!")
                .setContentText("${NekoCollection.names[variant]} ya está en tu colección.")
                .setAutoCancel(true)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify((id.hashCode() xor 0x4E454B4F), notification) }
        }
    }
}
