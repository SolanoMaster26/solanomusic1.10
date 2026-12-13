package com.music.solanomusic.ui.dj

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import android.widget.Toast
import com.music.solanomusic.auth.EncryptedPrefs
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

private const val ENDPOINT = "https://api.fish.audio/v1/tts"
private const val MODEL = "s2.1-pro-free" // not verified against Fish Audio's model list
private const val TAG = "SolFish"

/** Sol's optional voice from Fish Audio, with the person's own key. The key is only ever stored encrypted. */
class FishVoice(private val context: Context) {
    private val prefs by lazy { EncryptedPrefs.openSecure(context, "sol_fish_voice") }
    private val inFlight = ConcurrentHashMap.newKeySet<HttpURLConnection>()

    val key: String get() = runCatching { prefs?.getString("key", "") }.getOrNull().orEmpty()
    val voiceId: String get() = runCatching { prefs?.getString("voice", "") }.getOrNull().orEmpty()
    val configured: Boolean get() = key.isNotEmpty()

    /** The audio file when it worked, or a short reason when it did not. */
    class Fetched(val file: File?, val error: String?)

    fun save(key: String, voiceId: String) {
        val store = prefs
        if (store == null) {
            Toast.makeText(
                context,
                tr("Este teléfono no pudo guardar la clave de forma segura", "This phone could not store the key securely"),
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        store.edit().putString("key", key.trim()).putString("voice", voiceId.trim()).apply()
    }

    /** Cuts every request in flight, so a cancelled job does not wait for the network. */
    fun cancelAll() {
        inFlight.forEach { runCatching { it.disconnect() } }
    }

    /** Downloads [text] as speech into the cache, without playing it. [name] keeps parallel files apart. */
    suspend fun fetch(text: String, name: String): Fetched {
        val safe = name.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40)
        val file = File(context.cacheDir, "sol_fish_${safe}_${text.hashCode()}.mp3")
        return try {
            val error = withContext(Dispatchers.IO) { download(text, file) }
            if (error == null) Fetched(file, null) else Fetched(null, error)
        } catch (e: CancellationException) {
            file.delete()
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed", e)
            // A disconnect() from stop() lands here as an IOException: stop being quiet about it.
            currentCoroutineContext().ensureActive()
            Fetched(null, if (e is IOException) tr("sin conexión", "no connection") else e.javaClass.simpleName)
        }
    }

    private fun download(text: String, file: File): String? {
        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        inFlight.add(connection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 8_000
            connection.readTimeout = 12_000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $key")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("model", MODEL)
            val body = JSONObject().put("text", text).put("format", "mp3")
            if (voiceId.isNotEmpty()) body.put("reference_id", voiceId)
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            return when (val code = connection.responseCode) {
                200 -> {
                    connection.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                    null
                }
                401 -> tr("clave incorrecta", "wrong key")
                402 -> tr("sin saldo", "no balance")
                429 -> tr("demasiados pedidos", "too many requests")
                else -> "error $code"
            }
        } finally {
            inFlight.remove(connection)
            connection.disconnect()
        }
    }

    /** Plays [file] and deletes it. Returns when the audio ends, or after 20 seconds. */
    suspend fun play(file: File) {
        val player = MediaPlayer()
        try {
            val done = CompletableDeferred<Unit>()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            player.setDataSource(file.path)
            player.setOnPreparedListener { it.start() }
            player.setOnCompletionListener { done.complete(Unit) }
            player.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "player error $what/$extra")
                done.complete(Unit)
                true
            }
            player.prepareAsync()
            withTimeoutOrNull(20_000) { done.await() }
        } finally {
            player.release()
            file.delete()
        }
    }
}
