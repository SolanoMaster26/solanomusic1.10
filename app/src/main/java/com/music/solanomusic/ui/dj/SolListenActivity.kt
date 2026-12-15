package com.music.solanomusic.ui.dj

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.lifecycle.lifecycleScope
import com.music.solanomusic.R
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A small window over the lock screen that hears one sentence for Sol and closes. Android only
 * lets an app use the microphone while it has something visible, hence an activity.
 */
class SolListenActivity : ComponentActivity() {
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        dismiss(this)
        val pending = answer
        if (pending == null || pending.isCompleted) {
            finish()
            return
        }
        pending.invokeOnCompletion { runOnUiThread { finish() } }
        setContent { Text(tr("Te escucho…", "Listening…"), color = Color.White) }
    }

    override fun onResume() {
        super.onResume()
        val pending = answer ?: return
        if (listening || pending.isCompleted) return
        listening = true
        lifecycleScope.launch {
            delay(300)
            pending.complete(listenOnce(10_000))
        }
    }

    private suspend fun listenOnce(timeoutMs: Long): String? {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return null
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        try {
            return withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<String?> { cont ->
                    recognizer.setRecognitionListener(object : RecognitionListener {
                        override fun onResults(results: Bundle?) {
                            val text = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                            if (cont.isActive) cont.resume(text)
                        }

                        override fun onError(error: Int) {
                            Log.w("SolListen", "recognizer error $error")
                            if (cont.isActive) cont.resume(null)
                        }

                        override fun onReadyForSpeech(params: Bundle?) {}
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {}
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    val language = if (Locale.getDefault().language == "en") "en-US" else "es-MX"
                    recognizer.startListening(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
                            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2_000L),
                    )
                }
            }
        } finally {
            recognizer.cancel()
            recognizer.destroy()
        }
    }

    companion object {
        private const val CHANNEL = "sol_listen"
        private const val NOTIF_ID = 7732

        var answer: CompletableDeferred<String?>? = null

        /** Same way the lock-screen lyrics open: a direct start plus a full-screen notification. */
        fun open(context: Context) {
            val intent = Intent(context, SolListenActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            runCatching { context.startActivity(intent) }
                .onFailure { Log.w("SolListen", "startActivity failed", it) }
            runCatching {
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Sol", NotificationManager.IMPORTANCE_HIGH).apply {
                        setSound(null, null)
                        enableVibration(false)
                    },
                )
                val pending = PendingIntent.getActivity(
                    context, 1, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                manager.cancel(NOTIF_ID)
                manager.notify(
                    NOTIF_ID,
                    NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_notification_logo)
                        .setContentTitle("Sol")
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setFullScreenIntent(pending, true)
                        .setTimeoutAfter(12_000)
                        .build(),
                )
            }.onFailure { Log.w("SolListen", "full-screen intent failed", it) }
        }

        fun dismiss(context: Context) {
            context.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        }
    }
}
