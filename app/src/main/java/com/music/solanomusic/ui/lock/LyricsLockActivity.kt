// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.ui.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.solanomusic.R
import com.music.solanomusic.playback.LyricsFeed
import com.music.solanomusic.playback.rememberMediaController
import com.music.solanomusic.playback.rememberPlayerState
import kotlinx.coroutines.delay

/**
 * Synced lyrics, large, on a black page that stays visible over the lock screen.
 *
 * Started by the listener from Settings, or by the playback service when the
 * screen goes off (needs "display over other apps"). It then stays on top.
 * It shows the lyrics only — no queue, no library — and a secure lock screen
 * still guards everything else: leaving this page needs the phone unlocked.
 *
 * Black rather than the cover's colours: on an OLED panel unlit pixels cost
 * nothing, and the screen stays on for as long as a song plays.
 */
class LyricsLockActivity : ComponentActivity() {

    /** Unlocking the phone puts the page away, so the next lock can bring it back. */
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        isOpen = true
        // The fallback notification has done its job once the page is up.
        getSystemService(android.app.NotificationManager::class.java).cancel(NOTIF_ID)
        // Low brightness, like an always-on display.
        window.attributes = window.attributes.apply { screenBrightness = 0.12f }
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        setContent { LockLyricsPage(onClose = { finish() }) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        runCatching { getSystemService(android.app.NotificationManager::class.java).cancel(NOTIF_ID) }
    }

    override fun onResume() {
        super.onResume()
        isResumed = true
        lastShownAt = SystemClock.elapsedRealtime()
    }

    override fun onPause() {
        isResumed = false
        lastShownAt = SystemClock.elapsedRealtime()
        super.onPause()
    }

    override fun onDestroy() {
        isOpen = false
        isResumed = false
        runCatching { unregisterReceiver(unlockReceiver) }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "lock_lyrics"
        const val NOTIF_ID = 7731

        /**
         * Fallback for when Android refuses a background start (Android 15+/16, One UI):
         * a full-screen-intent notification, which the system does put over the lock screen.
         * On Android 14+ the user must allow "full-screen notifications" for the app.
         */
        fun postFullScreen(context: Context) {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            nm.createNotificationChannel(
                android.app.NotificationChannel(
                    CHANNEL,
                    "Lyrics on lock screen",
                    android.app.NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                },
            )
            val pi = android.app.PendingIntent.getActivity(
                context,
                0,
                Intent(context, LyricsLockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = androidx.core.app.NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle("Lyrics")
                .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setShowWhen(false)
                .setTimeoutAfter(10_000)
                .build()
            // Cancel first so a retry is a fresh post, which is what makes the system fire it again.
            nm.cancel(NOTIF_ID)
            nm.notify(NOTIF_ID, n)
        }

        /** True while the page exists, shown or behind a dark screen. */
        var isOpen = false
            private set

        /** True only while the page is the resumed, visible activity. */
        @Volatile
        var isResumed = false
            private set

        @Volatile
        private var lastShownAt = 0L

        /**
         * True when the page was on screen a moment ago (or still is): the person turned the
         * screen off with the lyrics up, so it must not be pulled back on.
         * A stale page left in the background does not count.
         */
        fun wasShowingJustNow(): Boolean =
            isResumed || (SystemClock.elapsedRealtime() - lastShownAt) < 2_000L

        fun open(context: Context) {
            context.startActivity(
                Intent(context, LyricsLockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }
}

@Composable
private fun LockLyricsPage(onClose: () -> Unit) {
    val activity = LocalContext.current as ComponentActivity
    val controller = rememberMediaController()
    val state = rememberPlayerState(controller)
    val feed by LyricsFeed.current.collectAsState()
    // The feed belongs to whatever the service last loaded; only trust it for this track.
    val lines = if (feed.videoId == state.song?.videoId) feed.lines else emptyList()

    // The screen is held on only while a song plays, so a pause lets it sleep.
    DisposableEffect(state.isPlaying) {
        if (state.isPlaying) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Between the player's readings the position is carried forward on the clock.
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.position, state.isPlaying) {
        while (true) {
            val sample = state.position
            val elapsed = if (state.isPlaying) (System.nanoTime() - sample.sampledAtNanos) / 1_000_000L else 0L
            now = sample.positionMs + elapsed.coerceAtLeast(0L)
            delay(150)
        }
    }
    val window = lyricWindow(lines, now)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp),
    ) {
        Column(Modifier.align(Alignment.TopStart).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        state.song?.title.orEmpty(),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        state.song?.artist.orEmpty(),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "\u2715",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 20.sp,
                    modifier = Modifier.clickable(onClick = onClose).padding(12.dp),
                )
            }
        }

        Column(
            Modifier.align(Alignment.Center).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (lines.isEmpty()) {
                Text(
                    stringResource(R.string.lock_lyrics_none),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                window.previous?.let { Line(it, Color.White.copy(alpha = 0.35f), 18) }
                Line(window.current.orEmpty().ifEmpty { "\u266A" }, Color.White, 30, FontWeight.Bold)
                window.next.forEachIndexed { i, text ->
                    Line(text, Color.White.copy(alpha = if (i == 0) 0.5f else 0.3f), 18)
                }
            }
        }

        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Control("\u23EE", enabled = state.hasPrevious) { controller?.seekToPrevious() }
            Control(if (state.isPlaying) "\u23F8" else "\u25B6") {
                controller?.let { if (it.isPlaying) it.pause() else it.play() }
            }
            Control("\u23ED", enabled = state.hasNext) { controller?.seekToNext() }
        }
    }
}

@Composable
private fun Line(text: String, color: Color, size: Int, weight: FontWeight = FontWeight.Medium) {
    Text(
        text = text,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        textAlign = TextAlign.Center,
        lineHeight = (size * 1.25f).sp,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Control(glyph: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        glyph,
        color = Color.White.copy(alpha = if (enabled) 0.9f else 0.25f),
        fontSize = 28.sp,
        modifier = Modifier
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    )
}
