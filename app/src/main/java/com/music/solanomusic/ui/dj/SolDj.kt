package com.music.solanomusic.ui.dj

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.music.solanomusic.data.YtMusicRepository
import com.music.solanomusic.data.model.SearchFilter
import com.music.solanomusic.data.model.SearchResult
import com.music.solanomusic.data.model.Song
import com.music.solanomusic.data.stats.ListeningStats
import com.music.solanomusic.data.stats.TrackEntry
import java.io.File
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Spanish unless the phone is in English. */
internal fun tr(es: String, en: String): String = if (Locale.getDefault().language == "en") en else es

// Tunables.
private const val DUCK = 0.25f              // music volume (times its own) while Sol talks
private const val BLOCK_SIZE = 4            // songs per block
private const val MOOD_CHANCE = 0.65f       // chance that a generic line comes from the chosen personality
private const val SPECIAL_CHANCE = 0.3f     // chance of a line about the day (holiday, weekend...) when there is one
private const val NAME_CHANCE = 0.15f       // chance of a line that uses the person's name, when one is set
private const val PAUSE_MIN_MS = 60_000L    // a pause at least this long earns a line when playing resumes
private const val SKIP_MS = 30_000L         // leaving a song before this counts as a skip
private const val SKIP_STREAK = 3           // skips in a row that make Sol change course
private const val SKIP_MEMORY_MS = 14L * 24 * 60 * 60 * 1000
private const val SKIP_MAX = 60
private const val REPEAT_PLAYS = 25         // plays from which Sol teases about a song

private enum class Voice { READY, MISSING }

/** What Sol will say, and the audio for it when Fish Audio made some. */
private class Spoken(val text: String, val file: File?)

private class Picked(val songs: List<Song>, val entries: Map<String, TrackEntry>)

/**
 * Sol, the DJ: picks blocks of songs from the listening history and talks over each one. One instance
 * lives for the whole process, so turning the phone does not stop it.
 */
class SolDj private constructor(private val context: Context) : Player.Listener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var active by mutableStateOf(false)
        private set
    var talking by mutableStateOf(false)
        private set
    var askVoice by mutableStateOf(false)

    var askFish by mutableStateOf(false)
    var askRequest by mutableStateOf(false)
    var askStyle by mutableStateOf(false)
    val fish = FishVoice(context)

    var controller: MediaController? = null
    var play: (List<Song>) -> Unit = {}

    val english: Boolean get() = Locale.getDefault().language == "en"

    private var tts: TextToSpeech? = null
    private var job: Job? = null          // the block loop
    private var lineJob: Job? = null      // one line spoken over a song
    private var block = emptySet<String>()
    private var order = emptyList<String>()
    private var songs = emptyMap<String, Song>()
    private var entries = emptyMap<String, TrackEntry>()
    private var artistBase = emptyMap<String, Int>()
    private val sessionArtists = mutableMapOf<String, Int>()
    private val heard = mutableSetOf<String>()
    private var started = false
    private val usedSongs = ArrayDeque<String>()
    private val usedPhrases = ArrayDeque<String>()
    private val prepared = mutableMapOf<String, Deferred<Spoken>>()
    private val silent = mutableSetOf<String>()
    private var currentId: String? = null
    private var currentSince = 0L
    private var skipStreak = 0
    private var lastNext = 0L
    private var fishWarned = false
    private var speakGen = 0
    private var ducked = false
    private var pausedByUs = false
    private var restoreVolume = 1f
    private var pendingRequest: List<TrackEntry>? = null
    private var pendingAt = 0L

    private val statePrefs by lazy { context.getSharedPreferences("sol_dj_state", Context.MODE_PRIVATE) }

    /** Sol's personality and how much it talks; both are remembered between sessions. */
    var mood by mutableStateOf(SolMood.fromKey(statePrefs.getString("mood", null)))
        private set
    var chatter by mutableStateOf(SolChatter.fromKey(statePrefs.getString("chatter", null)))
        private set

    fun chooseMood(value: SolMood) {
        mood = value
        statePrefs.edit().putString("mood", value.key).apply()
    }

    fun chooseChatter(value: SolChatter) {
        chatter = value
        statePrefs.edit().putString("chatter", value.key).apply()
    }

    /** The regular lines, or now and then the lines of the chosen personality. */
    private fun moodOr(regular: List<String>): List<String> {
        if (mood == SolMood.NORMAL || Random.nextFloat() >= MOOD_CHANCE) return regular
        return moodLines(mood, english) ?: regular
    }

    /** What Sol calls the person; empty when not set. */
    var userName by mutableStateOf(statePrefs.getString("name", "").orEmpty())
        private set

    fun chooseName(value: String) {
        userName = value.take(30)
        statePrefs.edit().putString("name", userName.trim()).apply()
    }

    private var sessionStart = 0L
    private var hoursSaid = 0
    private var pausedAt = 0L
    private var leaving = false

    /** Without a name set, lines that use one are left out. */
    private fun usable(options: List<String>): List<String> =
        if (userName.isBlank()) options.filter { "{nombre}" !in it }.ifEmpty { options } else options

    /** A line with no song in it, for the goodbye and for when playing resumes. */
    private fun plain(options: List<String>): String {
        val pool = usable(options)
        val template = pool.filter { it !in usedPhrases }.ifEmpty { pool }.random()
        usedPhrases.addLast(template)
        while (usedPhrases.size > 40) usedPhrases.removeFirst()
        return template.replace("{nombre}", userName.trim())
    }

    /** Lines about today (holidays, weekend, Monday, Friday), or null on an ordinary day. */
    private fun specialLines(): List<String>? {
        val c = Calendar.getInstance()
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)
        return when {
            month == Calendar.DECEMBER && day in 24..25 -> lists(CHRISTMAS_ES, CHRISTMAS_EN)
            (month == Calendar.DECEMBER && day == 31) || (month == Calendar.JANUARY && day == 1) ->
                lists(NEWYEAR_ES, NEWYEAR_EN)
            month == Calendar.FEBRUARY && day == 14 -> lists(VALENTINE_ES, VALENTINE_EN)
            else -> when (c.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> lists(MONDAY_ES, MONDAY_EN)
                Calendar.FRIDAY -> lists(FRIDAY_ES, FRIDAY_EN)
                Calendar.SATURDAY, Calendar.SUNDAY -> lists(WEEKEND_ES, WEEKEND_EN)
                else -> null
            }
        }
    }

    fun toggle() {
        if (active) {
            // A second tap while Sol is saying goodbye cuts it short.
            if (leaving) stop() else goodbye()
            return
        }
        // A fresh engine each time, so a voice just downloaded is seen.
        tts?.shutdown()
        tts = TextToSpeech(context) { status ->
            val phoneVoice = status == TextToSpeech.SUCCESS && phoneVoice() == Voice.READY
            // With Fish Audio set up, a missing phone voice only means there is no backup.
            if (phoneVoice || fish.configured) start()
            else askVoice = true
        }
    }

    /** Whether the phone has an offline voice in Sol's language. */
    private fun phoneVoice(): Voice {
        val engine = tts ?: return Voice.MISSING
        val language = if (english) "en" else "es"
        val countries = if (english) listOf("US", "GB") else listOf("US", "MX", "ES")
        for (locale in countries.map { Locale(language, it) }) {
            if (engine.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) continue
            engine.language = locale
            val voices = runCatching { engine.voices }.getOrNull()
            val installed = voices.isNullOrEmpty() || voices.any {
                it.locale.language == language && !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
            }
            if (installed) return Voice.READY
        }
        return Voice.MISSING
    }

    fun downloadVoice() {
        askVoice = false
        val intents = listOf(
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent("com.android.settings.TTS_SETTINGS"),
        )
        val opened = intents.any {
            runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        }
        toast(
            if (opened) tr("Cuando termine la descarga, toca Sol otra vez", "When the download finishes, tap Sol again")
            else tr("Busca \"Texto a voz\" en Ajustes", "Look for \"Text-to-speech\" in Settings"),
        )
    }

    /** Says a short goodbye with the music turned down, then turns Sol off. */
    private fun goodbye() {
        leaving = true
        job?.cancel()
        lineJob?.cancel()
        clearPrepared()
        val text = plain(lists(BYE_ES, BYE_EN))
        job = scope.launch {
            try {
                val spoken = withTimeoutOrNull(4_000) { prepare(text, "bye") } ?: Spoken(text, null)
                deliver(spoken, resume = true)
            } finally {
                leaving = false
                if (active) stop()
            }
        }
    }

    private fun start() {
        active = true
        skipStreak = 0
        sessionStart = System.currentTimeMillis()
        hoursSaid = 0
        pausedAt = 0L
        sessionArtists.clear()
        // A request made while Sol was off is the first thing it plays.
        val pending = pendingRequest.takeIf { System.currentTimeMillis() - pendingAt < 120_000 }
        pendingRequest = null
        next(first = true, request = pending)
    }

    fun stop() {
        active = false
        talking = false
        speakGen++
        job?.cancel()
        lineJob?.cancel()
        fish.cancelAll()
        tts?.stop()
        clearPrepared()
        block = emptySet()
        order = emptyList()
        restoreMusic(resume = true)
    }

    private fun clearPrepared() {
        prepared.values.forEach { it.cancel() }
        prepared.clear()
        silent.clear()
        context.cacheDir.listFiles { f -> f.name.startsWith("sol_fish_") }?.forEach { it.delete() }
    }

    // --- Music under the voice -------------------------------------------------------------------

    private suspend fun fadeTo(target: Float) {
        val c = controller ?: return
        val from = c.volume
        for (step in 1..6) {
            c.volume = from + (target - from) * step / 6f
            delay(35)
        }
    }

    /** Lowers the music while Sol talks. Phones that cannot change the volume get a pause instead. */
    private suspend fun duckMusic() {
        val c = controller ?: return
        if (ducked || pausedByUs || !c.isPlaying) return
        if (c.isCommandAvailable(Player.COMMAND_SET_VOLUME)) {
            restoreVolume = c.volume
            ducked = true
            fadeTo(restoreVolume * DUCK)
        } else {
            c.pause()
            pausedByUs = true
        }
    }

    private fun restoreMusic(resume: Boolean) {
        if (ducked) {
            controller?.volume = restoreVolume
            ducked = false
        }
        if (pausedByUs) {
            pausedByUs = false
            if (resume) controller?.play()
        }
    }

    // --- Talking ---------------------------------------------------------------------------------

    /** Makes the audio for [text] ready (a download with Fish Audio, nothing with the phone's voice). */
    private suspend fun prepare(text: String, id: String): Spoken {
        if (!fish.configured) return Spoken(text, null)
        val result = fish.fetch(text, id)
        if (result.file != null) return Spoken(text, result.file)
        if (!fishWarned) {
            fishWarned = true
            toast(
                tr("Fish Audio falló (${result.error}). Uso la voz del teléfono.", "Fish Audio failed (${result.error}). Using the phone voice."),
            )
        }
        return Spoken(text, null)
    }

    /** Says it with the music turned down, then brings the music back. [resume] false when a new queue is about to start. */
    private suspend fun deliver(spoken: Spoken, resume: Boolean) {
        val gen = ++speakGen
        talking = true
        try {
            duckMusic()
            val file = spoken.file
            if (file != null) fish.play(file) else say(spoken.text)
            if (ducked) fadeTo(restoreVolume)
        } finally {
            // A newer line took over: leave the volume to it.
            if (gen == speakGen) {
                talking = false
                restoreMusic(resume)
            }
        }
    }

    private suspend fun say(text: String) {
        val engine = tts ?: return
        val done = CompletableDeferred<Unit>()
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { done.complete(Unit) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { done.complete(Unit) }
        })
        try {
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sol") == TextToSpeech.SUCCESS) {
                withTimeoutOrNull(15_000) { done.await() }
            }
        } catch (e: CancellationException) {
            engine.stop()
            throw e
        }
    }

    // --- Blocks ----------------------------------------------------------------------------------

    private fun next(first: Boolean, afterSkips: Boolean = false, request: List<TrackEntry>? = null) {
        val now = System.currentTimeMillis()
        // Two signals can ask for the next block at once; the second one is the same request.
        if (!first && request == null && now - lastNext < 1_500) return
        lastNext = now
        job?.cancel()
        lineJob?.cancel()
        clearPrepared()
        block = emptySet()
        order = emptyList()
        skipStreak = 0
        job = scope.launch {
            if (controller == null) {
                stop()
                return@launch
            }
            val picked = if (request != null) fromRequest(request) else pick()
            if (picked == null) {
                toast(tr("Sol necesita que escuches unas canciones más primero", "Sol needs you to listen to a few more songs first"))
                active = false
                return@launch
            }
            songs = picked.songs.associateBy { it.videoId }
            entries = picked.entries
            order = picked.songs.map { it.videoId }
            artistBase = sessionArtists.toMap()
            picked.songs.forEach { s -> sessionArtists.merge(artistKey(s), 1) { a, b -> a + b } }
            val head = picked.songs.first()
            val text = when {
                request != null -> phrase(lists(REQUEST_ES, REQUEST_EN), head)
                first -> phrase(lists(INTRO_ES, INTRO_EN), head)
                afterSkips -> phrase(lists(SKIPS_ES, SKIPS_EN), head)
                else -> lineFor(head.videoId)
            }
            deliver(prepare(text, head.videoId), resume = false)
            if (controller == null) {
                stop()
                return@launch
            }
            heard.clear()
            started = false
            block = order.toSet()
            play(picked.songs)
            prefetch(1)
        }
    }

    /** Every song heard, one entry per song, with its plays added up. */
    private suspend fun history(): List<TrackEntry> =
        ListeningStats.allBuckets().flatMap { it.tracks }.groupBy { it.id }.values.map { same ->
            val latest = same.maxBy { it.last }
            latest.copy(plays = same.sumOf { it.plays })
        }.filter { it.title.isNotBlank() }

    private suspend fun pick(): Picked? {
        val all = history()
        if (all.size < BLOCK_SIZE) return null
        // Songs skipped lately stay out, unless that would leave too few to choose from.
        val skipped = recentSkips()
        val pool = all.filter { it.id !in skipped }.let { if (it.size >= BLOCK_SIZE) it else all }
        val fresh = pool.filter { it.id !in usedSongs }.ifEmpty { pool }
        val monthAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        val favorites = fresh.sortedByDescending { it.plays }.take(30).shuffled()
        val forgotten = fresh.filter { it.plays >= 3 && it.last < monthAgo }.shuffled()
        val lead = when {
            forgotten.isNotEmpty() && (0..2).random() == 0 -> forgotten
            (0..1).random() == 0 -> favorites
            else -> fresh.shuffled()
        }
        val first = lead.first()
        // A second song by the same artist gives the block some thread.
        val sameArtist = fresh.filter {
            it.id != first.id && it.artist.isNotBlank() && it.artist.equals(first.artist, ignoreCase = true)
        }.shuffled()
        val chosen: List<TrackEntry> =
            (listOf(first) + sameArtist.take(1) + lead.drop(1).take(1) + fresh.shuffled() + all.shuffled())
                .distinctBy { it.id }.take(BLOCK_SIZE)
        chosen.forEach { usedSongs.addLast(it.id) }
        while (usedSongs.size > 40) usedSongs.removeFirst()
        val list = chosen.map {
            Song(videoId = it.id, title = it.title, artist = it.artist, thumbnailUrl = it.art, artistId = it.artistId)
        }
        return Picked(list, chosen.associateBy { it.id })
    }

    // --- Requests --------------------------------------------------------------------------------

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    /** What the person asked for, taken from their own history, or null when Sol did not get it. */
    private fun matchRequest(all: List<TrackEntry>, raw: String): List<TrackEntry>? {
        val q = " ${normalize(raw)} "
        if (q.isBlank()) return null
        val now = System.currentTimeMillis()
        // A song named in the request leads, followed by others of the same artist.
        // The title has to be most of what was said, so a song called "Hola" does not hijack a longer request.
        val words = q.trim().split(' ').size
        val titled = all.filter {
            val t = normalize(it.title)
            t.length >= 4 && " $t " in q && t.split(' ').size * 2 >= words
        }.maxByOrNull { it.title.length }
        if (titled != null) {
            val same = all.filter { it.id != titled.id && it.artist.equals(titled.artist, ignoreCase = true) }.shuffled()
            return listOf(titled) + same
        }
        // An artist named in the request: the longest name wins.
        val byArtist = all.filter { it.artist.isNotBlank() }.groupBy { normalize(it.artist) }
            .filterKeys { it.length >= 3 && " $it " in q }
        val artist = byArtist.keys.maxByOrNull { it.length }
        if (artist != null) return byArtist.getValue(artist).sortedByDescending { it.plays }.take(12).shuffled()
        fun has(vararg words: String) = words.any { it in q }
        return when {
            has("hace tiempo", "olvid", "no escucho", "forgot", "long time", "haven t heard", "in a while") ->
                all.filter { now - it.last > TimeUnit.DAYS.toMillis(30) }.shuffled().ifEmpty { null }
            has("mas escuchad", "favorit", "most played", "mas reproducid", "lo mejor") ->
                all.sortedByDescending { it.plays }.take(30).shuffled()
            has("recient", "ultim", "recent", "latest") ->
                all.sortedByDescending { it.last }.take(20).shuffled()
            has("sorprend", "azar", "random", "cualquiera", "surprise", "lo que sea", "whatever") ->
                all.shuffled()
            else -> null
        }
    }

    /**
     * What to type into YouTube Music for a request the history could not answer. A mood ("algo tranqui
     * para estudiar") becomes a query that finds music for it; anything else is the request without filler.
     */
    private fun searchQuery(raw: String): String {
        val q = " ${normalize(raw)} "
        fun has(vararg words: String) = words.any { it in q }
        val mood = when {
            has("estudi", "study", "concentr", "focus") -> "lofi study"
            has("tranqui", "relaj", "calm", "chill", "dormir", "sleep") -> "chill relax"
            has("fiesta", "party", "bailar", "dance") -> "fiesta reggaeton hits"
            has("ejercicio", "gym", "entren", "workout", "correr") -> "workout gym"
            has(" triste", " sad ", "llorar") -> "canciones tristes"
            has("feliz", "happy", "alegr") -> "happy upbeat songs"
            has("romant", " amor ", " love ") -> "canciones romanticas"
            has("manejar", "carretera", "road trip", "viaje") -> "road trip songs"
            else -> null
        }
        if (mood != null) return mood
        val filler = setOf(
            "pon", "ponme", "poner", "pone", "quiero", "escuchar", "algo", "de", "del", "la", "el", "los", "las",
            "un", "una", "unos", "unas", "musica", "cancion", "canciones", "tema", "temas", "dame", "mas", "play",
            "put", "some", "me", "i", "want", "to", "hear", "listen", "a", "an", "the", "of", "por", "favor",
            "please", "sol", "que", "suene",
        )
        val words = normalize(raw).split(' ').filter { it.isNotBlank() && it !in filler }
        return words.joinToString(" ").ifBlank { raw.trim() }
    }

    /** Songs from YouTube Music for [raw], as history-shaped entries so the rest of Sol treats them alike. */
    private suspend fun searchOnline(raw: String): List<TrackEntry> {
        val rows = runCatching { YtMusicRepository.search(searchQuery(raw), SearchFilter.SONGS).getOrNull() }
            .getOrNull().orEmpty()
        return rows.mapNotNull {
            when (it) {
                is SearchResult.TopTrack -> it.song
                is SearchResult.Track -> it.song
                is SearchResult.Browse -> null
            }
        }.distinctBy { it.videoId }.take(12).shuffled().map {
            TrackEntry(id = it.videoId, title = it.title, artist = it.artist, artistId = it.artistId, art = it.thumbnailUrl)
        }
    }

    /** A request typed or spoken by the person: first the listening history, then YouTube Music. */
    fun request(text: String) {
        scope.launch {
            if (normalize(text).isBlank()) return@launch
            var found = matchRequest(history(), text)
            if (found == null) {
                toast(tr("Buscando…", "Searching…"))
                found = searchOnline(text).ifEmpty { null }
            }
            if (found == null) {
                toast(tr("No encontré nada para eso", "I couldn't find anything for that"))
                return@launch
            }
            if (active) {
                next(first = false, request = found)
            } else {
                pendingRequest = found
                pendingAt = System.currentTimeMillis()
                toggle()
            }
        }
    }

    /** A block that starts with what was asked for and fills up with the rest of the history. */
    private suspend fun fromRequest(asked: List<TrackEntry>): Picked? {
        val all = history()
        if (all.size < BLOCK_SIZE) return null
        val chosen = (asked + all.shuffled()).distinctBy { it.id }.take(BLOCK_SIZE)
        chosen.forEach { usedSongs.addLast(it.id) }
        while (usedSongs.size > 40) usedSongs.removeFirst()
        val list = chosen.map {
            Song(videoId = it.id, title = it.title, artist = it.artist, thumbnailUrl = it.art, artistId = it.artistId)
        }
        return Picked(list, chosen.associateBy { it.id })
    }

    // --- What Sol says ---------------------------------------------------------------------------

    private fun lists(es: List<String>, en: List<String>): List<String> = if (english) en else es

    private fun artistKey(song: Song): String = song.artist.trim().lowercase()

    private fun phrase(options: List<String>, song: Song, n: Long = 0, tiempo: String = ""): String {
        val pool = usable(options)
        val template = pool.filter { it !in usedPhrases }.ifEmpty { pool }.random()
        usedPhrases.addLast(template)
        while (usedPhrases.size > 40) usedPhrases.removeFirst()
        return template
            .replace("{nombre}", userName.trim())
            .replace("{artista}", song.artist)
            .replace("{cancion}", song.title)
            .replace("{n}", n.toString())
            .replace("{tiempo}", tiempo)
    }

    private fun ago(ms: Long): String {
        val days = (ms / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(1)
        return if (days < 60) tr("$days días", "$days days") else {
            val months = days / 30
            tr("$months meses", "$months months")
        }
    }

    /** A line for the song with [id], chosen from what is known about it. */
    private fun lineFor(id: String): String {
        val song = songs[id] ?: return ""
        val entry = entries[id]
        val index = order.indexOf(id).coerceAtLeast(0)
        val key = artistKey(song)
        val artistCount = (artistBase[key] ?: 0) + order.take(index + 1).count { other ->
            songs[other]?.let { artistKey(it) } == key
        }
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        // An hour (or two, or three) of listening together gets a line of its own, once.
        val hoursIn = ((now - sessionStart) / TimeUnit.HOURS.toMillis(1)).toInt()
        if (sessionStart > 0 && hoursIn > hoursSaid) {
            hoursSaid = hoursIn
            val spent = if (hoursIn == 1) tr("una hora", "one hour") else tr("$hoursIn horas", "$hoursIn hours")
            return phrase(lists(SESSION_ES, SESSION_EN), song, 0, spent)
        }
        val special = specialLines()
        val list: List<String>
        var n = 0L
        var tiempo = ""
        when {
            entry != null && entry.plays >= REPEAT_PLAYS && Random.nextFloat() < 0.6f -> {
                list = lists(REPEATED_ES, REPEATED_EN)
                n = entry.plays.toLong()
            }
            artistCount >= 3 -> {
                list = lists(SAME_ARTIST_ES, SAME_ARTIST_EN)
                n = artistCount.toLong()
            }
            entry != null && entry.plays >= 3 && now - entry.last > TimeUnit.DAYS.toMillis(30) -> {
                tiempo = ago(now - entry.last)
                list = if (Random.nextBoolean()) lists(LONG_AGO_ES, LONG_AGO_EN) else lists(FORGOTTEN_ES, FORGOTTEN_EN)
            }
            special != null && Random.nextFloat() < SPECIAL_CHANCE -> list = special
            (hour >= 23 || hour <= 4) && Random.nextFloat() < 0.25f -> list = lists(NIGHT_ES, NIGHT_EN)
            hour in 5..9 && Random.nextFloat() < 0.25f -> list = lists(MORNING_ES, MORNING_EN)
            userName.isNotBlank() && Random.nextFloat() < NAME_CHANCE -> list = lists(NAME_ES, NAME_EN)
            entry != null && entry.plays >= 10 -> list = moodOr(lists(FAVORITE_ES, FAVORITE_EN))
            else -> list = moodOr(lists(OTHER_ES, OTHER_EN))
        }
        return phrase(list, song, n, tiempo)
    }

    /** Gets the line for the song at [index] ready ahead of time, so it starts the moment the song does. */
    private fun prefetch(index: Int) {
        val id = order.getOrNull(index) ?: return
        if (id in prepared || id in silent) return
        if (Random.nextFloat() > chatter.chance) {
            silent.add(id)
            return
        }
        val text = lineFor(id)
        prepared[id] = scope.async { prepare(text, id) }
    }

    private fun speakLine(id: String) {
        // The line of the song that just ended must not run over this one, even if this one has none.
        lineJob?.cancel()
        val ready = prepared.remove(id) ?: return
        lineJob = scope.launch {
            val spoken = ready.await()
            // Too late if the person already moved on.
            if (!active || currentId != id) return@launch
            deliver(spoken, resume = true)
        }
    }

    // --- Skips -----------------------------------------------------------------------------------

    private fun recentSkips(): Set<String> {
        val cutoff = System.currentTimeMillis() - SKIP_MEMORY_MS
        return statePrefs.getStringSet("skips", emptySet()).orEmpty().mapNotNull { entry ->
            val at = entry.substringBefore('|').toLongOrNull() ?: return@mapNotNull null
            if (at >= cutoff) entry.substringAfter('|') else null
        }.toSet()
    }

    private fun markSkipped(id: String) {
        val cutoff = System.currentTimeMillis() - SKIP_MEMORY_MS
        val kept = statePrefs.getStringSet("skips", emptySet()).orEmpty().filter { entry ->
            (entry.substringBefore('|').toLongOrNull() ?: 0L) >= cutoff && entry.substringAfter('|') != id
        }
        val updated = (kept + "${System.currentTimeMillis()}|$id").sortedDescending().take(SKIP_MAX).toSet()
        statePrefs.edit().putStringSet("skips", updated).apply()
    }

    // --- Player ----------------------------------------------------------------------------------

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val id = mediaItem?.mediaId ?: return
        val now = System.currentTimeMillis()
        val previous = currentId
        val played = now - currentSince
        currentId = id
        currentSince = now
        if (!active || block.isEmpty()) return
        if (previous != null && previous in block &&
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK && played < SKIP_MS
        ) {
            markSkipped(previous)
            skipStreak++
        } else if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            skipStreak = 0
        }
        if (skipStreak >= SKIP_STREAK) {
            next(first = false, afterSkips = true)
            return
        }
        if (id in block) {
            started = true
            heard.add(id)
            val index = order.indexOf(id)
            if (index > 0) speakLine(id)
            prefetch(index + 1)
        } else if (started) {
            // Past the block: keep going. Anything else means the person chose other music.
            if (heard.size >= block.size) next(first = false) else stop()
        }
    }

    /** A line when the person comes back after a pause. Pauses the system or Sol itself makes are ignored. */
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!active || leaving || talking || pausedByUs) return
        if (reason != Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) return
        val now = System.currentTimeMillis()
        if (!playWhenReady) {
            pausedAt = now
            return
        }
        val gap = if (pausedAt > 0) now - pausedAt else 0L
        pausedAt = 0L
        if (gap < PAUSE_MIN_MS || chatter == SolChatter.OFF || Random.nextBoolean()) return
        val text = plain(lists(RESUME_ES, RESUME_EN))
        lineJob?.cancel()
        lineJob = scope.launch {
            val spoken = withTimeoutOrNull(4_000) { prepare(text, "resume") } ?: Spoken(text, null)
            if (!active || controller?.playWhenReady != true) return@launch
            deliver(spoken, resume = true)
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (active && playbackState == Player.STATE_ENDED && started) next(first = false)
    }

    private fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    companion object {
        @Volatile private var instance: SolDj? = null

        fun get(context: Context): SolDj = instance ?: synchronized(this) {
            instance ?: SolDj(context.applicationContext).also { instance = it }
        }
    }
}

@Composable
fun rememberSolDj(controller: MediaController?, play: (List<Song>) -> Unit): SolDj {
    val context = LocalContext.current.applicationContext
    val dj = remember { SolDj.get(context) }
    val latestPlay by rememberUpdatedState(play)
    SideEffect { dj.play = { latestPlay(it) } }
    DisposableEffect(controller) {
        dj.controller = controller
        controller?.addListener(dj)
        onDispose {
            controller?.removeListener(dj)
            if (dj.controller === controller) dj.controller = null
        }
    }
    // Leaving the screen only lets go of the app; Sol itself carries on until stopped.
    DisposableEffect(Unit) { onDispose { dj.play = {} } }
    return dj
}

@Composable
private fun FishDialog(fish: FishVoice, close: () -> Unit) {
    var key by remember { mutableStateOf(fish.key) }
    var voice by remember { mutableStateOf(fish.voiceId) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(tr("Voz de Sol (Fish Audio)", "Sol's voice (Fish Audio)")) },
        text = {
            Column {
                Text(
                    tr(
                        "Pega tu clave y el ID de la voz. Deja la clave vacía para usar la voz del teléfono.",
                        "Paste your key and the voice ID. Leave the key empty to use the phone's voice.",
                    ),
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(tr("Clave (API key)", "Key (API key)")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                OutlinedTextField(
                    value = voice,
                    onValueChange = { voice = it },
                    label = { Text(tr("ID de la voz", "Voice ID")) },
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { fish.save(key, voice); close() }) { Text(tr("Guardar", "Save")) } },
        dismissButton = { TextButton(onClick = close) { Text(tr("Cancelar", "Cancel")) } },
    )
}

@Composable
private fun SolOrb(dj: SolDj, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val breath by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "breath",
    )
    val talk by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(320), RepeatMode.Reverse),
        label = "talk",
    )
    val glow by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "glow",
    )
    val core = MaterialTheme.colorScheme.primary
    val rim = MaterialTheme.colorScheme.tertiary
    val on = dj.active
    val talking = dj.talking
    val scale = if (talking) talk else if (on) breath else 0.85f
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        // Halo: breathes while Sol is on, almost gone while it is off.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(rim.copy(alpha = if (on) glow else 0.12f), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        val body = radius * 0.62f * scale
        drawCircle(
            brush = Brush.radialGradient(
                listOf(core.copy(alpha = if (on) 1f else 0.55f), rim.copy(alpha = if (on) 0.85f else 0.35f)),
                center = Offset(center.x - body * 0.25f, center.y - body * 0.3f),
                radius = body * 1.4f,
            ),
            radius = body,
            center = center,
        )
        // A ring that pulses outward while Sol talks.
        if (talking) {
            drawCircle(
                color = core.copy(alpha = 0.35f),
                radius = body * 1.25f,
                center = center,
                style = Stroke(width = 3.dp.toPx()),
            )
        }
    }
}

@Composable
private fun RequestDialog(dj: SolDj, close: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val context = LocalContext.current
    // The phone's own speech screen does the listening, so the app needs no microphone permission.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!heard.isNullOrBlank()) {
            dj.request(heard)
            close()
        }
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(tr("Pedirle a Sol", "Ask Sol")) },
        text = {
            Column {
                Text(
                    tr(
                        "Escribe o di algo como «más de [artista]», «lo más escuchado», el nombre de una canción o «algo tranqui para estudiar». Sol busca primero en tu historial y, si no está, en YouTube Music.",
                        "Type or say something like \"more of [artist]\", \"most played\", a song name or \"something chill to study\". Sol looks in your history first and then in YouTube Music.",
                    ),
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(tr("Tu pedido", "Your request")) },
                    singleLine = true,
                )
                TextButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                        runCatching { launcher.launch(intent) }.onFailure {
                            Toast.makeText(
                                context,
                                tr("Este teléfono no tiene reconocimiento de voz", "This phone has no speech recognition"),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                ) { Text(tr("Hablar", "Speak")) }
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { dj.request(text); close() }) { Text(tr("Pedir", "Ask")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(tr("Cancelar", "Cancel")) } },
    )
}

@Composable
private fun StyleDialog(dj: SolDj, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(tr("Estilo de Sol", "Sol's style")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = dj.userName,
                    onValueChange = dj::chooseName,
                    label = { Text(tr("Tu nombre (opcional)", "Your name (optional)")) },
                    singleLine = true,
                )
                Text(
                    tr("Personalidad", "Personality"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
                SolMood.values().forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { dj.chooseMood(option) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = dj.mood == option, onClick = { dj.chooseMood(option) })
                        Text(tr(option.es, option.en))
                    }
                }
                Text(
                    tr("Cuánto habla entre canciones", "How much it talks between songs"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
                SolChatter.values().forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { dj.chooseChatter(option) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = dj.chatter == option, onClick = { dj.chooseChatter(option) })
                        Text(tr(option.es, option.en))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(tr("Listo", "Done")) } },
    )
}

@Composable
fun SolDjButton(dj: SolDj, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Looked up by name, so it does not depend on the package the R class lives in. 0 = no picture.
    val avatar = remember { context.resources.getIdentifier("sol_dj_avatar", "drawable", context.packageName) }
    val scheme = MaterialTheme.colorScheme
    val on = dj.active
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        color = scheme.surfaceVariant.copy(alpha = 0.94f),
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, if (on) scheme.primary.copy(alpha = 0.6f) else scheme.outlineVariant),
    ) {
        Row(Modifier.padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            // Picture and text: tap to turn Sol on or off.
            Row(
                Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = dj::toggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    SolOrb(dj, Modifier.fillMaxSize())
                    if (avatar != 0) {
                        Image(
                            painter = painterResource(avatar),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(46.dp).clip(CircleShape).alpha(if (on) 1f else 0.55f),
                        )
                    }
                }
                Column(Modifier.padding(start = 2.dp, end = 6.dp).widthIn(min = 96.dp)) {
                    Text("Sol DJ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            dj.talking -> tr("Hablando…", "Talking…")
                            on -> tr("Al aire · toca para parar", "On air · tap to stop")
                            else -> tr("Toca para encender", "Tap to turn on")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = { dj.askRequest = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Search, contentDescription = tr("Pedirle a Sol", "Ask Sol"))
            }
            IconButton(onClick = { dj.askStyle = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Face, contentDescription = tr("Estilo de Sol", "Sol's style"))
            }
            IconButton(onClick = { dj.askFish = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Settings, contentDescription = tr("Voz de Sol", "Sol's voice"))
            }
        }
    }
    if (dj.askRequest) RequestDialog(dj) { dj.askRequest = false }
    if (dj.askStyle) StyleDialog(dj) { dj.askStyle = false }
    if (dj.askFish) FishDialog(dj.fish) { dj.askFish = false }
    if (dj.askVoice) {
        AlertDialog(
            onDismissRequest = { dj.askVoice = false },
            title = { Text(if (dj.english) "Missing English voice" else "Falta la voz en español") },
            text = {
                Text(
                    if (dj.english) "Sol could not find an English voice on your phone. Download it?"
                    else "Sol no encontró una voz en español en tu teléfono. ¿Quieres descargarla?",
                )
            },
            confirmButton = { TextButton(onClick = dj::downloadVoice) { Text(tr("Descargar", "Download")) } },
            dismissButton = { TextButton(onClick = { dj.askVoice = false }) { Text(tr("Ahora no", "Not now")) } },
        )
    }
}
