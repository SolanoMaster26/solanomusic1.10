package com.music.solanomusic.ui.dj

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.music.solanomusic.data.YtMusicRepository
import com.music.solanomusic.data.model.SearchFilter
import com.music.solanomusic.data.model.SearchResult
import com.music.solanomusic.data.model.Song
import com.music.solanomusic.data.settings.AppSettings
import com.music.solanomusic.data.spotify.SpotifyImporter
import com.music.solanomusic.data.spotify.SpotifyLibrary
import com.music.solanomusic.data.spotify.SpotifyPlaylist
import com.music.solanomusic.data.spotify.SpotifyTrack
import com.music.solanomusic.data.stats.ListeningStats
import com.music.solanomusic.data.stats.TrackEntry
import com.music.solanomusic.data.model.UserPlaylist
import com.music.solanomusic.playback.smart.AnalysisStore
import com.music.solanomusic.playback.smart.TrackAnalysis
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
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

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
private const val OUTRO_SPEECH_MIN_LEAD_MS = 8_000L
private const val OUTRO_SPEECH_BASE_LEAD_MS = 18_000L
private const val SPOTIFY_TRACK_PREFIX = "sol-spotify:"
private const val SOL_CATALOG_CACHE = "sol_dj_catalog.json"
private val SPEECH_NOISE_TAG = Regex(
    """\s*[\[(][^\])]*(?:official|video|lyrics?|audio|visuali[sz]er|remaster(?:ed)?|live|hd|4k|music video|topic)[^\])]*[\])]\s*""",
    RegexOption.IGNORE_CASE,
)
private val SPEECH_FEATURE_SUFFIX = Regex("""\s*(?:\(|\[)?\s*\b(?:feat\.?|ft\.?|featuring)\b.*$""", RegexOption.IGNORE_CASE)
private val SPEECH_OFFICIAL_SUFFIX = Regex(
    """\s*[-–|]\s*(?:official.*|lyrics?|audio|visuali[sz]er|remaster(?:ed)?.*|live(?: version)?.*|hd|4k).*$""",
    RegexOption.IGNORE_CASE,
)
private val SPEECH_SPACES = Regex("\\s{2,}")
private val NORMALIZE_MARKS = Regex("\\p{M}+")
private val NORMALIZE_NON_ALNUM = Regex("[^a-z0-9]+")

private enum class Voice { READY, MISSING }

/** What Sol will say, and the audio for it when Fish Audio made some. */
private class Spoken(val text: String, val file: File?)

private class Picked(val songs: List<Song>, val entries: Map<String, TrackEntry>)

/**
 * Sol, the DJ: picks blocks from listening history, Spotify playlists and mixes, and talks over each
 * one. Spotify tracks are matched to playable app songs on demand. One instance lives for the whole
 * process, so turning the phone does not stop it.
 */
class SolDj private constructor(private val context: Context) : Player.Listener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var active by mutableStateOf(false)
        private set
    var starting by mutableStateOf(false)
        private set
    var preparingMusic by mutableStateOf(false)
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
    private var phoneVoiceReady = false
    private var job: Job? = null          // the block loop
    private var lineJob: Job? = null      // one line spoken over a song
    private var outroJob: Job? = null     // waits until the current song's outro to speak the next line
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
    private val requestQueue = ArrayDeque<TrackEntry>()
    private val statePrefs by lazy { context.getSharedPreferences("sol_dj_state", Context.MODE_PRIVATE) }
    private var persistentRequest: String? = statePrefs.getString("persistent_request", null)
    private val likedTrackIds = statePrefs.getStringSet("liked_track_ids", emptySet()).orEmpty().toMutableSet()
    private val spotifyLoadMutex = Mutex()
    private val spotifySourcesMutex = Mutex()
    private var spotifySourcesLoaded = false
    private var youtubeSourcesLoaded = false
    private var spotifyCatalogByPlaylist = emptyMap<String, List<TrackEntry>>()
    private val spotifyLoadedPlaylistIds = mutableSetOf<String>()
    private val spotifyTracks = mutableMapOf<String, SpotifyTrack>()
    private var youtubeCatalogByPlaylist = emptyMap<String, List<TrackEntry>>()
    private val youtubeLoadedPlaylistIds = mutableSetOf<String>()
    private val analysisStore = AnalysisStore { context.filesDir }
    private val analyses = mutableMapOf<String, TrackAnalysis?>()
    var spotifyPlaylistOptions by mutableStateOf<List<SpotifyPlaylist>>(emptyList())
        private set
    var spotifySourcesLoading by mutableStateOf(false)
        private set
    var sourceProgress by mutableStateOf("")
        private set
    var sourceCatalogLoading by mutableStateOf(false)
        private set
    var youtubePlaylistOptions by mutableStateOf<List<UserPlaylist>>(emptyList())
        private set
    var selectedSpotifySourceIds by mutableStateOf(statePrefs.getStringSet("spotify_sources", null)?.toSet())
        private set
    var selectedYoutubeSourceIds by mutableStateOf(statePrefs.getStringSet("youtube_sources", null)?.toSet())
        private set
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
    private var sourceWarmupJob: Job? = null

    /** Sol's personality and how much it talks; both are remembered between sessions. */
    var mood by mutableStateOf(SolMood.fromKey(statePrefs.getString("mood", null)))
        private set
    var chatter by mutableStateOf(SolChatter.fromKey(statePrefs.getString("chatter", null)))
        private set

    fun chooseMood(value: SolMood) {
        mood = value
        statePrefs.edit().putString("mood", value.key).apply()
    }

    /** Hands-free (chores) mode. Not saved: it switches off together with Sol. */
    var handsFree by mutableStateOf(false)
        private set

    var handsFreeEvery by mutableStateOf(
        statePrefs.getInt("hands_free_every", 3).takeIf { it in setOf(1, 3, 5) } ?: 3,
    )
        private set

    fun chooseHandsFree(value: Boolean) {
        handsFree = value
    }

    fun chooseHandsFreeEvery(value: Int) {
        if (value !in setOf(1, 3, 5)) return
        handsFreeEvery = value
        statePrefs.edit().putInt("hands_free_every", value).apply()
    }

    private fun blockSize(): Int = if (handsFree) handsFreeEvery else BLOCK_SIZE

    private var listenJob: Job? = null
    private var handsFreeSongsSincePrompt = 0

    /** A block ran out. In hands-free mode Sol asks first and listens for a few seconds. */
    private fun blockFinished() {
        if (!handsFree) {
            next(first = false)
            return
        }
        if (leaving || listenJob?.isActive == true) return
        // Pause before any prompt work starts. The Sol queue is installed as a
        // bounded batch by MainActivity, so the player cannot run into the
        // previous queue while speech recognition is opening.
        controller?.pause()
        listenJob = scope.launch {
            val question = tr("¿Sigo con esto o te cambio?", "Keep going or switch it up?")
            val spoken = withTimeoutOrNull(4_000) {
                prepare(question, "handsfree-${System.currentTimeMillis()}")
            } ?: Spoken(question, null)
            deliver(spoken, resume = false)
            if (!active) return@launch
            val heard = askByVoice()
            if (!active) return@launch
            val words = normalize(heard.orEmpty()).split(" ").filter { it.isNotBlank() }.toSet()
            val change = setOf("cambia", "cambiame", "cambialo", "otra", "otro", "distinto", "aburri", "aburrido", "change", "switch", "different")
            val keep = setOf("sigue", "sigo", "asi", "deja", "dejala", "continua", "keep", "stay")
            when {
                heard.isNullOrBlank() || words.any { it in keep } -> next(first = false)
                // Only short answers count as "switch": "pon otra de Queen" is a request.
                words.size <= 3 && words.any { it in change } -> {
                    persistentRequest = null
                    statePrefs.edit().remove("persistent_request").apply()
                    requestQueue.clear()
                    next(first = false, manualRequest = true)
                }
                else -> request(heard, onNotFound = { next(first = false) })
            }
        }
    }

    /** Opens the listening window and waits for the sentence. Null if nothing was heard. */
    private suspend fun askByVoice(): String? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val answer = CompletableDeferred<String?>()
        SolListenActivity.answer = answer
        return try {
            SolListenActivity.open(context)
            withTimeoutOrNull(14_000) { answer.await() }
        } finally {
            answer.cancel()
            SolListenActivity.answer = null
            SolListenActivity.dismiss(context)
        }
    }

    fun chooseChatter(value: SolChatter) {
        chatter = value
        statePrefs.edit().putString("chatter", value.key).apply()
    }

    suspend fun loadSpotifySources(forceRefresh: Boolean = false) = spotifySourcesMutex.withLock {
        if (spotifySourcesLoaded && youtubeSourcesLoaded) return@withLock
        spotifySourcesLoading = true
        sourceProgress = tr("Leyendo caché…", "Reading cache…")
        try {
            withContext(Dispatchers.IO) { loadCatalogCache() }
            if (!forceRefresh && spotifySourcesLoaded && youtubeSourcesLoaded) return@withLock
            val (library, home, youtube) = coroutineScope {
                val library = async { runCatching { SpotifyLibrary.playlists() } }
                val home = async { runCatching { SpotifyLibrary.home() } }
                val youtube = async { runCatching { YtMusicRepository.userPlaylists().getOrThrow() } }
                Triple(library.await(), home.await(), youtube.await())
            }
            if (library.isSuccess || home.isSuccess) {
                val updated = library.getOrDefault(emptyList()) +
                    home.getOrDefault(emptyList()).flatMap { it.playlists }
                spotifyPlaylistOptions = (if (library.isSuccess && home.isSuccess) updated else spotifyPlaylistOptions + updated)
                    .distinctBy { it.id }
                spotifySourcesLoaded = true
            }
            if (youtube.isSuccess) {
                val liked = UserPlaylist("LM", tr("Me gusta", "Liked Music"), "", null)
                youtubePlaylistOptions = (listOf(liked) + youtube.getOrDefault(emptyList()))
                    .distinctBy { it.playlistId }
                youtubeSourcesLoaded = true
            }
            withContext(Dispatchers.IO) { saveCatalogCache() }
        } finally {
            spotifySourcesLoading = false
            sourceProgress = ""
        }
    }

    /** Restore metadata and playlist listings between app launches; audio itself is still resolved on demand. */
    private fun loadCatalogCache() {
        val file = File(context.filesDir, SOL_CATALOG_CACHE)
        if (!file.isFile) return
        runCatching {
            val root = JSONObject(file.readText())
            val spotifySources = root.optJSONArray("spotifySources") ?: JSONArray()
            spotifyPlaylistOptions = (0 until spotifySources.length()).mapNotNull { index ->
                val row = spotifySources.optJSONObject(index) ?: return@mapNotNull null
                SpotifyPlaylist(
                    id = row.optString("id"),
                    name = row.optString("name"),
                    owner = row.optString("owner").takeIf(String::isNotBlank),
                    imageUrl = row.optString("image").takeIf(String::isNotBlank),
                ).takeIf { it.id.isNotBlank() }
            }
            val youtubeSources = root.optJSONArray("youtubeSources") ?: JSONArray()
            youtubePlaylistOptions = (0 until youtubeSources.length()).mapNotNull { index ->
                val row = youtubeSources.optJSONObject(index) ?: return@mapNotNull null
                UserPlaylist(
                    playlistId = row.optString("id"),
                    title = row.optString("title"),
                    subtitle = row.optString("subtitle"),
                    thumbnailUrl = row.optString("image").takeIf(String::isNotBlank),
                ).takeIf { it.playlistId.isNotBlank() }
            }
            val spotify = root.optJSONObject("spotifyTracks") ?: JSONObject()
            for (playlistId in spotify.keys()) {
                val rows = spotify.optJSONArray(playlistId) ?: continue
                val entries = ArrayList<TrackEntry>(rows.length())
                repeat(rows.length()) { index ->
                    val row = rows.optJSONObject(index) ?: return@repeat
                    val track = SpotifyTrack(
                        id = row.optString("id"),
                        title = row.optString("title"),
                        artist = row.optString("artist"),
                        album = row.optString("album").takeIf(String::isNotBlank),
                        durationMs = row.optInt("duration"),
                        imageUrl = row.optString("image").takeIf(String::isNotBlank),
                    )
                    if (track.id.isNotBlank()) {
                        val id = SPOTIFY_TRACK_PREFIX + track.id
                        spotifyTracks[id] = track
                        entries += TrackEntry(
                            id = id, title = track.title, artist = track.artist,
                            album = track.album, art = track.imageUrl, ms = track.durationMs.toLong(),
                        )
                    }
                }
                spotifyCatalogByPlaylist = spotifyCatalogByPlaylist + (playlistId to entries)
                spotifyLoadedPlaylistIds += playlistId
            }
            val youtube = root.optJSONObject("youtubeTracks") ?: JSONObject()
            for (playlistId in youtube.keys()) {
                val rows = youtube.optJSONArray(playlistId) ?: continue
                val entries = (0 until rows.length()).mapNotNull { index ->
                    val row = rows.optJSONObject(index) ?: return@mapNotNull null
                    val id = row.optString("id")
                    if (id.isBlank()) return@mapNotNull null
                    TrackEntry(
                        id = id, title = row.optString("title"), artist = row.optString("artist"),
                        album = row.optString("album").takeIf(String::isNotBlank),
                        artistId = row.optString("artistId").takeIf(String::isNotBlank),
                        art = row.optString("image").takeIf(String::isNotBlank),
                    )
                }
                youtubeCatalogByPlaylist = youtubeCatalogByPlaylist + (playlistId to entries)
                youtubeLoadedPlaylistIds += playlistId
            }
            spotifySourcesLoaded = spotifyPlaylistOptions.isNotEmpty()
            youtubeSourcesLoaded = youtubePlaylistOptions.isNotEmpty()
        }
    }

    private fun saveCatalogCache() {
        runCatching {
        val root = JSONObject()
        root.put("spotifySources", JSONArray().apply {
            spotifyPlaylistOptions.forEach { playlist ->
                put(JSONObject().put("id", playlist.id).put("name", playlist.name)
                    .put("owner", playlist.owner).put("image", playlist.imageUrl))
            }
        })
        root.put("youtubeSources", JSONArray().apply {
            youtubePlaylistOptions.forEach { playlist ->
                put(JSONObject().put("id", playlist.playlistId).put("title", playlist.title)
                    .put("subtitle", playlist.subtitle).put("image", playlist.thumbnailUrl))
            }
        })
        root.put("spotifyTracks", JSONObject().apply {
            spotifyCatalogByPlaylist.forEach { (playlistId, entries) ->
                put(playlistId, JSONArray().apply {
                    entries.forEach { entry ->
                        val track = spotifyTracks[entry.id] ?: return@forEach
                        put(JSONObject().put("id", track.id).put("title", track.title)
                            .put("artist", track.artist).put("album", track.album)
                            .put("duration", track.durationMs).put("image", track.imageUrl))
                    }
                })
            }
        })
        root.put("youtubeTracks", JSONObject().apply {
            youtubeCatalogByPlaylist.forEach { (playlistId, entries) ->
                put(playlistId, JSONArray().apply {
                    entries.forEach { entry ->
                        put(JSONObject().put("id", entry.id).put("title", entry.title)
                            .put("artist", entry.artist).put("album", entry.album)
                            .put("artistId", entry.artistId).put("image", entry.art))
                    }
                })
            }
        })
        val file = File(context.filesDir, SOL_CATALOG_CACHE)
        val temporary = File(context.filesDir, "$SOL_CATALOG_CACHE.tmp")
        temporary.writeText(root.toString())
        if (!temporary.renameTo(file)) {
            file.writeText(temporary.readText())
            temporary.delete()
        }
        }
    }

    fun isSpotifySourceEnabled(id: String): Boolean = selectedSpotifySourceIds?.contains(id) ?: true

    val allSpotifySourcesEnabled: Boolean
        get() = spotifyPlaylistOptions.isNotEmpty() && spotifyPlaylistOptions.all { isSpotifySourceEnabled(it.id) }

    val enabledSpotifySourceCount: Int
        get() = spotifyPlaylistOptions.count { isSpotifySourceEnabled(it.id) }

    fun setSpotifySourceEnabled(id: String, enabled: Boolean) {
        val allIds = spotifyPlaylistOptions.mapTo(linkedSetOf()) { it.id }
        val selected = (selectedSpotifySourceIds ?: allIds).toMutableSet()
        if (enabled) selected += id else selected -= id
        val saved = selected.takeUnless { it.containsAll(allIds) }
        selectedSpotifySourceIds = saved
        statePrefs.edit().apply {
            if (saved == null) remove("spotify_sources") else putStringSet("spotify_sources", saved)
        }.apply()
    }

    fun selectAllSpotifySources() {
        selectedSpotifySourceIds = null
        statePrefs.edit().remove("spotify_sources").apply()
    }

    fun isYoutubeSourceEnabled(id: String): Boolean = selectedYoutubeSourceIds?.contains(id) ?: true

    val allYoutubeSourcesEnabled: Boolean
        get() = youtubePlaylistOptions.isNotEmpty() && youtubePlaylistOptions.all { isYoutubeSourceEnabled(it.playlistId) }

    val enabledYoutubeSourceCount: Int
        get() = youtubePlaylistOptions.count { isYoutubeSourceEnabled(it.playlistId) }

    fun setYoutubeSourceEnabled(id: String, enabled: Boolean) {
        val allIds = youtubePlaylistOptions.mapTo(linkedSetOf()) { it.playlistId }
        val selected = (selectedYoutubeSourceIds ?: allIds).toMutableSet()
        if (enabled) selected += id else selected -= id
        val saved = selected.takeUnless { it.containsAll(allIds) }
        selectedYoutubeSourceIds = saved
        statePrefs.edit().apply {
            if (saved == null) remove("youtube_sources") else putStringSet("youtube_sources", saved)
        }.apply()
    }

    fun selectAllYoutubeSources() {
        selectedYoutubeSourceIds = null
        statePrefs.edit().remove("youtube_sources").apply()
    }

    fun refreshPlaylistSources() {
        spotifySourcesLoaded = false
        youtubeSourcesLoaded = false
        spotifyLoadedPlaylistIds.clear()
        youtubeLoadedPlaylistIds.clear()
        scope.launch { loadSpotifySources(forceRefresh = true) }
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
        if (starting) return
        starting = true
        // A fresh engine each time, so a voice just downloaded is seen. Do not make
        // music wait for Android's asynchronous TTS initialization.
        tts?.shutdown()
        tts = TextToSpeech(context) { status ->
            phoneVoiceReady = status == TextToSpeech.SUCCESS && phoneVoice() == Voice.READY
            // With Fish Audio set up, a missing phone voice only means there is no backup.
            if (!phoneVoiceReady && !fish.configured) {
                askVoice = true
                stop()
            }
        }
        start()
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
        listenJob?.cancel()
        job?.cancel()
        lineJob?.cancel()
        outroJob?.cancel()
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
        starting = false
        active = true
        skipStreak = 0
        sessionStart = System.currentTimeMillis()
        hoursSaid = 0
        pausedAt = 0L
        sessionArtists.clear()
        handsFreeSongsSincePrompt = 0
        // A request made while Sol was off is the first thing it plays.
        val pending = pendingRequest.takeIf { System.currentTimeMillis() - pendingAt < 120_000 }
        pendingRequest = null
        requestQueue.clear()
        pending?.let(requestQueue::addAll)
        warmSelectedSources()
        next(first = true)
    }

    fun stop() {
        active = false
        handsFree = false
        listenJob?.cancel()
        starting = false
        preparingMusic = false
        talking = false
        speakGen++
        job?.cancel()
        lineJob?.cancel()
        outroJob?.cancel()
        sourceWarmupJob?.cancel()
        sourceWarmupJob = null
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

    private fun next(
        first: Boolean,
        afterSkips: Boolean = false,
        manualRequest: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        // Two signals can ask for the next block at once; the second one is the same request.
        if (!first && !manualRequest && now - lastNext < 1_500) return
        lastNext = now
        val request = takeRequestBlock()
        handsFreeSongsSincePrompt = 0
        listenJob?.cancel()
        job?.cancel()
        lineJob?.cancel()
        outroJob?.cancel()
        clearPrepared()
        block = emptySet()
        order = emptyList()
        skipStreak = 0
        preparingMusic = true
        job = scope.launch {
            if (controller == null) {
                stop()
                return@launch
            }
            val persistent = persistentRequest
            val picked = when {
                request != null -> fromRequest(request)
                persistent != null -> refillPersistentRequest(persistent)
                else -> pick(quickStart = first)
            }
            if (picked == null) {
                preparingMusic = false
                toast(
                    if (persistent != null) {
                        tr("No encontré más canciones de ese estilo en tus fuentes", "I couldn't find more songs in that style in your sources")
                    } else {
                        tr("Sol necesita que escuches unas canciones más primero", "Sol needs you to listen to a few more songs first")
                    },
                )
                active = false
                return@launch
            }
            preparingMusic = false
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
            // The opening line is optional until Android's voice has initialized;
            // the first music block should start as soon as it is ready.
            if (!first || phoneVoiceReady || fish.configured) deliver(prepare(text, head.videoId), resume = false)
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

    /** Drain only one block; later blocks continue the same request before Sol resumes its mix. */
    private fun takeRequestBlock(): List<TrackEntry>? {
        if (requestQueue.isEmpty()) return null
        return buildList {
            repeat(minOf(blockSize(), requestQueue.size)) { add(requestQueue.removeFirst()) }
        }
    }

    /** Every song heard, one entry per song, with its plays added up. */
    private suspend fun history(): List<TrackEntry> =
        withContext(Dispatchers.Default) {
            // Fold month buckets as they are read instead of building a list for every
            // track ID. DJ selection only needs metadata and totals, not per-day maps.
            val merged = LinkedHashMap<String, TrackEntry>()
            for (bucket in ListeningStats.allBuckets()) {
                for (track in bucket.tracks) {
                    val previous = merged[track.id]
                    if (previous == null) {
                        merged[track.id] = track.copy(days = mutableMapOf())
                    } else {
                        val latest = if (track.last > previous.last) track else previous
                        merged[track.id] = latest.copy(
                            plays = previous.plays + track.plays,
                            days = mutableMapOf(),
                        )
                    }
                }
            }
            merged.values.filter { it.title.isNotBlank() }
        }

    /** Start filling the playlist cache without making Sol's first block wait for every playlist. */
    private fun warmSelectedSources() {
        if (sourceWarmupJob?.isActive == true) return
        sourceWarmupJob = scope.launch {
            runCatching { spotifyHistory() }
            runCatching { youtubeHistory() }
        }
    }

    private fun cachedSourceHistory(includeSpotify: Boolean = true): List<TrackEntry> {
        val spotifySelection = selectedSpotifySourceIds
        val youtubeSelection = selectedYoutubeSourceIds
        val spotify = if (includeSpotify) {
            spotifyPlaylistOptions
                .filter { spotifySelection == null || it.id in spotifySelection }
                .flatMap { spotifyCatalogByPlaylist[it.id].orEmpty() }
        } else emptyList()
        val youtube = youtubePlaylistOptions
            .filter { youtubeSelection == null || it.playlistId in youtubeSelection }
            .flatMap { youtubeCatalogByPlaylist[it.playlistId].orEmpty() }
        return (spotify + youtube).distinctBy { it.id }
    }

    /** Tracks from selected Spotify playlists, fetching their pages only when first needed. */
    private suspend fun spotifyHistory(): List<TrackEntry> = spotifyLoadMutex.withLock {
        loadSpotifySources()
        val selected = selectedSpotifySourceIds
        val playlists = spotifyPlaylistOptions.filter { selected == null || it.id in selected }
        if (playlists.isEmpty()) return@withLock emptyList()
        val missing = playlists.filter { it.id !in spotifyLoadedPlaylistIds }
        sourceCatalogLoading = missing.isNotEmpty()
        try {
        sourceProgress = tr("Spotify: 0/${missing.size} playlists", "Spotify: 0/${missing.size} playlists")
        val gate = Semaphore(3)
        var completed = 0
        val loaded = coroutineScope {
            missing.map { playlist ->
                async {
                    gate.withPermit {
                        val result = runCatching {
                            SpotifyLibrary.tracks(playlist.id) { page ->
                                sourceProgress = tr(
                                    "Spotify: ${playlist.name} · ${page.size} canciones",
                                    "Spotify: ${playlist.name} · ${page.size} songs",
                                )
                            }
                        }
                        completed++
                        sourceProgress = tr(
                            "Spotify: $completed/${missing.size} playlists",
                            "Spotify: $completed/${missing.size} playlists",
                        )
                        playlist to result
                    }
                }
            }.awaitAll()
        }
        for ((playlist, result) in loaded) {
            val tracks = result.getOrNull() ?: continue
            spotifyLoadedPlaylistIds += playlist.id
            spotifyCatalogByPlaylist = spotifyCatalogByPlaylist + (playlist.id to tracks.map { track ->
                val id = SPOTIFY_TRACK_PREFIX + track.id
                spotifyTracks[id] = track
                TrackEntry(
                    id = id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    art = track.imageUrl,
                    ms = track.durationMs.toLong(),
                )
            })
        }
        val result = playlists.flatMap { spotifyCatalogByPlaylist[it.id].orEmpty() }.distinctBy { it.id }
        sourceProgress = tr("Spotify listo · ${result.size} canciones", "Spotify ready · ${result.size} songs")
        withContext(Dispatchers.IO) { saveCatalogCache() }
        result
        } finally {
            sourceCatalogLoading = false
        }
    }

    /** The selected YouTube Music library playlists, including Liked Music. */
    private suspend fun youtubeHistory(): List<TrackEntry> = spotifyLoadMutex.withLock {
        loadSpotifySources()
        val selected = selectedYoutubeSourceIds
        val playlists = youtubePlaylistOptions.filter { selected == null || it.playlistId in selected }
        if (playlists.isEmpty()) return@withLock emptyList()
        val missing = playlists.filter { it.playlistId !in youtubeLoadedPlaylistIds }
        sourceCatalogLoading = missing.isNotEmpty()
        try {
        sourceProgress = tr("YouTube Music: 0/${missing.size} playlists", "YouTube Music: 0/${missing.size} playlists")
        val gate = Semaphore(3)
        var completed = 0
        val loaded = coroutineScope {
            missing.map { playlist ->
                async {
                    gate.withPermit {
                        val browseId = if (playlist.playlistId == "LM") "LM" else playlist.browseId
                        val result = runCatching { YtMusicRepository.playlistEntries(browseId).getOrThrow() }
                        completed++
                        sourceProgress = tr(
                            "YouTube Music: $completed/${missing.size} playlists",
                            "YouTube Music: $completed/${missing.size} playlists",
                        )
                        playlist to result
                    }
                }
            }.awaitAll()
        }
        for ((playlist, result) in loaded) {
            val tracks = result.getOrNull() ?: continue
            youtubeLoadedPlaylistIds += playlist.playlistId
            youtubeCatalogByPlaylist = youtubeCatalogByPlaylist + (playlist.playlistId to tracks.map { song ->
                TrackEntry(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    album = song.albumName,
                    artistId = song.artistId,
                    art = song.thumbnailUrl,
                )
            })
        }
        val result = playlists.flatMap { youtubeCatalogByPlaylist[it.playlistId].orEmpty() }.distinctBy { it.id }
        sourceProgress = tr("YouTube Music listo · ${result.size} canciones", "YouTube Music ready · ${result.size} songs")
        withContext(Dispatchers.IO) { saveCatalogCache() }
        result
        } finally {
            sourceCatalogLoading = false
        }
    }

    /** Hype leans into new radio tracks; Chill stays familiar, while other moods add a little discovery. */
    private fun discoverySlots(): Int = when (mood) {
        SolMood.HYPE -> 2
        SolMood.ROMANTIC -> 1
        SolMood.NORMAL -> if (Random.nextInt(4) == 0) 1 else 0
        SolMood.CHILL, SolMood.SARCASTIC -> 0
    }

    private suspend fun discoverFrom(seed: Song?, knownIds: Set<String>, limit: Int): List<TrackEntry> {
        if (seed == null || limit <= 0) return emptyList()
        val radio = YtMusicRepository.radio(seed.videoId).getOrNull().orEmpty()
        return radio
            .filter { it.videoId != seed.videoId && it.videoId !in knownIds }
            .distinctBy { it.videoId }
            .take(30)
            .shuffled()
            .take(limit)
            .map { song ->
                TrackEntry(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    artistId = song.artistId,
                    art = song.thumbnailUrl,
                )
            }
    }

    /** Spotify supplies metadata; resolve only the tracks Sol is about to play to app-playable songs. */
    private suspend fun makePicked(candidates: List<TrackEntry>, honorOrder: Boolean = false): Picked? {
        val size = blockSize()
        val resolved = mutableListOf<Pair<Song, TrackEntry>>()
        val resolveTarget = if (honorOrder || mood == SolMood.NORMAL || mood == SolMood.SARCASTIC) {
            size
        } else {
            minOf(candidates.distinctBy { it.id }.size, size * 2)
        }
        for (batch in candidates.distinctBy { it.id }.chunked(8)) {
            val matches = coroutineScope {
                batch.map { entry ->
                    async {
                        val spotifyTrack = spotifyTracks[entry.id]
                        val song = if (spotifyTrack == null) {
                            Song(
                                videoId = entry.id,
                                title = entry.title,
                                artist = entry.artist,
                                thumbnailUrl = entry.art,
                                artistId = entry.artistId,
                            )
                        } else {
                            runCatching { SpotifyImporter.matchTrack(spotifyTrack) }.getOrNull()
                        }
                        entry to song
                    }
                }.awaitAll()
            }
            for ((entry, song) in matches) {
                if (song != null && resolved.none { it.first.videoId == song.videoId }) {
                    resolved += song to entry
                }
                if (resolved.size >= resolveTarget) break
            }
            if (resolved.size >= resolveTarget) break
        }
        if (resolved.isEmpty()) return null
        val ranked = withContext(Dispatchers.IO) {
            resolved.map { pair -> pair to energyOf(pair.first.videoId) }
        }
        val ordered: List<Pair<Song, TrackEntry>> = if (honorOrder) {
            ranked.take(size).map { it.first }
        } else when (mood) {
            SolMood.HYPE -> ranked.sortedByDescending { (pair, energy) -> moodScore(energy, mood) }
                .take(size).sortedBy { (_, energy) -> energy ?: 0.5 }.map { it.first }
            SolMood.CHILL -> ranked.sortedByDescending { (_, energy) -> moodScore(energy, mood) }
                .take(size).sortedBy { (_, energy) -> energy ?: 0.5 }.map { it.first }
            SolMood.ROMANTIC -> ranked.sortedByDescending { (_, energy) -> moodScore(energy, mood) }
                .take(size).sortedBy { (_, energy) -> energy ?: 0.43 }.map { it.first }
            SolMood.NORMAL, SolMood.SARCASTIC -> ranked.shuffled().take(size).map { it.first }
        }
        return Picked(
            songs = ordered.map { it.first },
            entries = ordered.associate { (song, entry) -> song.videoId to entry },
        )
    }

    private fun energyOf(trackId: String): Double? {
        if (!analyses.containsKey(trackId)) analyses[trackId] = analysisStore.load(trackId)
        val analysis = analyses[trackId] ?: return null
        val curve = analysis.energyCurve.map { it.energy }.filter { it.isFinite() }
        val energy = curve.takeIf { it.isNotEmpty() }?.average()
        val bpm = analysis.bpm.takeIf { it in 40.0..220.0 }?.let { ((it - 40.0) / 180.0).coerceIn(0.0, 1.0) }
        return when {
            energy != null && bpm != null -> energy * 0.7 + bpm * 0.3
            energy != null -> energy
            bpm != null -> bpm
            else -> null
        }
    }

    private fun moodScore(energy: Double?, target: SolMood): Double {
        if (energy == null) return 0.5
        return when (target) {
            SolMood.HYPE -> energy
            SolMood.CHILL -> 1.0 - energy
            SolMood.ROMANTIC -> 1.0 - kotlin.math.abs(energy - 0.43)
            SolMood.NORMAL, SolMood.SARCASTIC -> energy
        }
    }

    private suspend fun pick(quickStart: Boolean = false): Picked? {
        val size = blockSize()
        val listened = history()
        var all = (listened + cachedSourceHistory(includeSpotify = !quickStart)).distinctBy { it.id }
        if (quickStart && all.isNotEmpty()) {
            // Start from tracks that are already playable. Spotify metadata needs a
            // YouTube match, so leave that lookup to a later block while the catalog warms.
            warmSelectedSources()
        } else if (all.size < size) {
            all = (listened + spotifyHistory() + youtubeHistory()).distinctBy { it.id }
        } else {
            warmSelectedSources()
        }
        if (all.isEmpty()) return null
        // Songs skipped lately stay out, unless that would leave too few to choose from.
        val skipped = recentSkips()
        val pool = all.filter { it.id !in skipped }.let { if (it.size >= size) it else all }
        val fresh = pool.filter { it.id !in usedSongs }.ifEmpty { pool }
        val monthAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        val forgotten = fresh.filter { it.plays >= 3 && it.last < monthAgo }.shuffled()
        val liked = fresh.filter { it.id in likedTrackIds }
        val lead = when {
            liked.isNotEmpty() && Random.nextBoolean() -> liked.shuffled()
            forgotten.isNotEmpty() && (0..2).random() == 0 -> forgotten
            else -> fresh.shuffled()
        }
        val first = lead.first()
        // A second song by the same artist gives the block some thread.
        val sameArtist = fresh.filter {
            it.id != first.id && it.artist.isNotBlank() && it.artist.equals(first.artist, ignoreCase = true)
        }.shuffled()
        val chosen: List<TrackEntry> =
            (listOf(first) + sameArtist.take(1) + lead.drop(1).take(1) + fresh.shuffled() + all.shuffled())
                .distinctBy { it.id }.take(size)
        val seed = currentId?.let(songs::get)
            ?: likedTrackIds.toList().asReversed().firstNotNullOfOrNull(songs::get)
            ?: fresh.firstOrNull()?.let {
            Song(videoId = it.id, title = it.title, artist = it.artist, thumbnailUrl = it.art, artistId = it.artistId)
        }
        val discovery = discoverFrom(seed, all.mapTo(HashSet()) { it.id }, discoverySlots())
        val picked = makePicked(discovery + chosen + fresh.shuffled() + all.shuffled()) ?: return null
        picked.entries.values.forEach { usedSongs.addLast(it.id) }
        while (usedSongs.size > 40) usedSongs.removeFirst()
        return picked
    }

    // --- Requests --------------------------------------------------------------------------------

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(NORMALIZE_MARKS, "")
            .replace(NORMALIZE_NON_ALNUM, " ")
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
                all.sortedByDescending { it.plays }.shuffled()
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
    fun request(text: String, onNotFound: () -> Unit = {}) {
        scope.launch {
            if (normalize(text).isBlank()) return@launch
            persistentRequest = text.trim()
            statePrefs.edit().putString("persistent_request", persistentRequest).apply()
            var found = matchRequest((history() + spotifyHistory() + youtubeHistory()).distinctBy { it.id }, text)
            if (found == null) {
                toast(tr("Buscando…", "Searching…"))
                found = searchOnline(text).ifEmpty { null }
            }
            if (found == null) {
                toast(tr("No encontré nada para eso", "I couldn't find anything for that"))
                onNotFound()
                return@launch
            }
            if (active) {
                requestQueue.clear()
                requestQueue.addAll(found)
                next(first = false, manualRequest = true)
            } else {
                pendingRequest = found
                pendingAt = System.currentTimeMillis()
                toggle()
            }
        }
    }

    /** Handles natural-language commands passed by Gemini through Android AppFunctions. */
    suspend fun assistantCommand(command: String): String {
        val normalized = normalize(command)
        if (normalized.isBlank()) return tr("No escuché qué quieres poner", "I didn't catch what you want to play")
        val current = currentId
        val response = when {
            listOf("activa a sol", "activa a mi sol", "enciende a mi sol", "enciende a sol", "activa sol", "enciende sol", "start sol").any {
                normalize(it) in normalized
            } -> {
                if (!active && !starting) toggle()
                tr("Sol ya está lista", "Sol is ready")
            }
            listOf("esa no", "siguiente cancion", "otra rola", "saltar", "no me gusta", "skip", "next song", "not this").any { normalize(it) in normalized } -> {
                if (current != null) markSkipped(current)
                if (active) next(first = false, afterSkips = true, manualRequest = true)
                tr("Va, la salto y sigo buscando algo parecido", "Okay, I'll skip it and look for something similar")
            }
            listOf("me gusto", "me encanta", "like this", "i like this").any { normalize(it) in normalized } -> {
                if (current != null) {
                    likedTrackIds += current
                    statePrefs.edit().putStringSet("liked_track_ids", likedTrackIds.toSet()).apply()
                }
                tr("Anotado, voy a tomar esta canción como referencia", "Got it, I'll use this song as a reference")
            }
            listOf("mas tranquilo", "mas calmado", "relajado", "chill", "calmer").any { normalize(it) in normalized } -> {
                chooseMood(SolMood.CHILL)
                restartPersistentRequest("chill")
                tr("Claro, bajo la energía y mantengo el estilo", "Sure, I'll lower the energy and keep the style")
            }
            listOf("sube la energia", "mas energia", "mas movido", "hype", "more energy").any { normalize(it) in normalized } -> {
                chooseMood(SolMood.HYPE)
                restartPersistentRequest("energético")
                tr("Va, subo la energía y mantengo el estilo", "Okay, I'll raise the energy and keep the style")
            }
            listOf("algo conocido", "mas conocido", "canciones conocidas", "something familiar").any { normalize(it) in normalized } -> {
                val query = persistentRequest?.let { "$it conocido" } ?: "mis canciones más escuchadas"
                request(query)
                tr("Buscaré primero entre tus canciones y playlists", "I'll look in your songs and playlists first")
            }
            else -> {
                val query = command
                    .replace(Regex("(?i)^\\s*(?:dile|decile|pidele|ask)\\s+(?:a\\s+)?(?:sol\\s+)?(?:que\\s+)?"), "")
                    .replace(Regex("(?i)^\\s*(?:ponme|pon|reproduce|busca|quiero escuchar|play|find)\\s+"), "")
                    .trim()
                    .ifBlank { command.trim() }
                request(query)
                tr(
                    "Va, buscaré $query primero en tus fuentes y mantendré ese estilo. Te aviso si no encuentro más.",
                    "Okay, I'll look for $query in your sources first and keep that style. I'll tell you if I run out.",
                )
            }
        }
        speakAssistant(response)
        return response
    }

    /** Replies in Sol's configured voice while returning a short result to Gemini. */
    private fun speakAssistant(text: String) {
        fun deliverReply() {
            scope.launch {
                val spoken = withTimeoutOrNull(4_000) {
                    prepare(text, "assistant-${System.currentTimeMillis()}")
                } ?: Spoken(text, null)
                deliver(spoken, resume = true)
            }
        }
        if (fish.configured || tts != null) {
            deliverReply()
        } else {
            tts = TextToSpeech(context) { status ->
                phoneVoiceReady = status == TextToSpeech.SUCCESS && phoneVoice() == Voice.READY
                if (phoneVoiceReady || fish.configured) deliverReply()
            }
        }
    }

    private fun restartPersistentRequest(adjustment: String) {
        val current = persistentRequest ?: return
        requestQueue.clear()
        scope.launch {
            val candidates = searchOnline("$current $adjustment")
                .filterNot { it.id in usedSongs }
            if (candidates.isNotEmpty()) {
                requestQueue.addAll(candidates)
                if (active) next(first = false, manualRequest = true)
            }
        }
    }

    private suspend fun refillPersistentRequest(query: String): Picked? {
        val size = blockSize()
        val allSources = (history() + spotifyHistory() + youtubeHistory()).distinctBy { it.id }
        val fromSources = matchRequest(allSources, query).orEmpty()
        val online = searchOnline(query)
        val seed = currentId?.let(songs::get)
        val related = discoverFrom(seed, allSources.mapTo(HashSet()) { it.id }, size * 2)
        val candidates = (fromSources + online + related)
            .distinctBy { it.id }
            .filterNot { it.id in usedSongs || it.id in recentSkips() }
        if (candidates.isEmpty()) return null
        val picked = makePicked(candidates.take(size * 3)) ?: return null
        picked.entries.values.forEach { usedSongs.addLast(it.id) }
        while (usedSongs.size > 40) usedSongs.removeFirst()
        return picked
    }

    /** A block from the request itself; unrelated history must not dilute a requested style. */
    private suspend fun fromRequest(asked: List<TrackEntry>): Picked? {
        val picked = makePicked(asked, honorOrder = true) ?: return null
        picked.entries.values.forEach { usedSongs.addLast(it.id) }
        while (usedSongs.size > 40) usedSongs.removeFirst()
        return picked
    }

    // --- What Sol says ---------------------------------------------------------------------------

    private fun lists(es: List<String>, en: List<String>): List<String> = if (english) en else es

    private fun artistKey(song: Song): String = song.artist.trim().lowercase()

    private fun cleanTitleForSpeech(raw: String): String = raw
        .replace(SPEECH_NOISE_TAG, " ")
        .replace(SPEECH_FEATURE_SUFFIX, "")
        .replace(SPEECH_OFFICIAL_SUFFIX, "")
        .replace(SPEECH_SPACES, " ")
        .trim(' ', '-', '–', '|', ',', '.', '(', ')', '[', ']')
        .ifBlank { raw.trim() }

    private fun cleanArtistForSpeech(raw: String): String = raw
        .replace(SPEECH_FEATURE_SUFFIX, "")
        .substringBefore(',')
        .substringBefore(" & ")
        .trim()
        .ifBlank { raw.trim() }

    private fun phrase(options: List<String>, song: Song, n: Long = 0, tiempo: String = ""): String {
        val pool = usable(options)
        val template = pool.filter { it !in usedPhrases }.ifEmpty { pool }.random()
        usedPhrases.addLast(template)
        while (usedPhrases.size > 40) usedPhrases.removeFirst()
        return template
            .replace("{nombre}", userName.trim())
            .replace("{artista}", cleanArtistForSpeech(song.artist))
            .replace("{cancion}", cleanTitleForSpeech(song.title))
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

    /** Prepare on entry, then talk over the outgoing song before any crossfade reaches its intro. */
    private fun scheduleOutroLine(currentTrackId: String, nextTrackId: String) {
        val ready = prepared[nextTrackId] ?: return
        outroJob?.cancel()
        outroJob = scope.launch {
            val player = controller ?: return@launch
            var leadMs = OUTRO_SPEECH_BASE_LEAD_MS
            while (active && currentId == currentTrackId) {
                if (AppSettings.smartMixInProgress.value) return@launch
                val duration = player.duration
                if (duration > 0L) {
                    val configuredFade = AppSettings.crossfadeSeconds.value * 1_000L
                    leadMs = maxOf(OUTRO_SPEECH_BASE_LEAD_MS, configuredFade + 20_000L)
                        .coerceAtMost((duration / 3).coerceAtLeast(OUTRO_SPEECH_MIN_LEAD_MS))
                    if (duration - player.currentPosition <= leadMs) break
                }
                delay(350)
            }
            if (!active || currentId != currentTrackId || AppSettings.smartMixInProgress.value) return@launch
            val spoken = withTimeoutOrNull(7_000) { ready.await() } ?: return@launch
            // Fish Audio may take a while; skip a late line instead of ducking the next intro.
            val duration = player.duration
            if (!active || currentId != currentTrackId || AppSettings.smartMixInProgress.value ||
                (duration > 0L && duration - player.currentPosition < 4_000L)
            ) return@launch
            prepared.remove(nextTrackId)
            lineJob?.cancel()
            lineJob = scope.launch { deliver(spoken, resume = true) }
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
        lineJob?.cancel()
        outroJob?.cancel()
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
        // Count every song the listener leaves, including a manual skip or a
        // move into their own queue. Pause on the transition before another
        // intro gets away from the hands-free prompt.
        if (handsFree && started && previous != null) {
            handsFreeSongsSincePrompt++
            if (handsFreeSongsSincePrompt >= handsFreeEvery) {
                handsFreeSongsSincePrompt = 0
                controller?.pause()
                blockFinished()
                return
            }
        }
        if (!handsFree && skipStreak >= SKIP_STREAK) {
            next(first = false, afterSkips = true)
            return
        }
        if (id in block) {
            started = true
            heard.add(id)
            val index = order.indexOf(id)
            prefetch(index + 1)
            order.getOrNull(index + 1)?.let { nextId -> scheduleOutroLine(id, nextId) }
        } else if (started) {
            // Past the block: keep going. Anything else means the person chose other music.
            if (handsFree) {
                // A manually selected song outside Sol's current selection is
                // still part of the listener's interval; keep Sol armed.
            } else if (heard.size >= block.size) blockFinished() else stop()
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
        if (active && playbackState == Player.STATE_ENDED && started) {
            blockFinished()
        }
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
                        "Escribe o di algo como «más de [artista]», «lo más escuchado», el nombre de una canción o «algo tranqui para estudiar». Sol busca en tu historial, tus playlists y mixes de Spotify y YouTube Music.",
                        "Type or say something like \"more of [artist]\", \"most played\", a song name or \"something chill to study\". Sol looks through your history, Spotify playlists and mixes, and YouTube Music.",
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
    LaunchedEffect(dj) { dj.loadSpotifySources() }
    val context = LocalContext.current
    val askMicrophone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) dj.chooseHandsFree(true)
    }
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
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Modo manos libres (lavar)", "Hands-free mode (chores)"))
                        Text(
                            tr(
                                "Sol pregunta cada ${dj.handsFreeEvery} canciones si sigue o cambia.",
                                "Sol asks whether to continue or switch every ${dj.handsFreeEvery} songs.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = dj.handsFree,
                        onCheckedChange = { wanted ->
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            if (wanted && !granted) askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
                            else dj.chooseHandsFree(wanted)
                        },
                    )
                }
                if (dj.handsFree) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Preguntar cada", "Ask every"), modifier = Modifier.padding(end = 8.dp))
                        listOf(1, 3, 5).forEach { count ->
                            Row(
                                Modifier.weight(1f).clickable { dj.chooseHandsFreeEvery(count) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = dj.handsFreeEvery == count,
                                    onClick = { dj.chooseHandsFreeEvery(count) },
                                )
                                Text(count.toString())
                            }
                        }
                    }
                }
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
                Text(
                    tr("Playlists y mixes de Spotify", "Spotify playlists and mixes"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 16.dp),
                )
                if (dj.sourceProgress.isNotBlank()) {
                    Text(dj.sourceProgress, style = MaterialTheme.typography.bodySmall)
                }
                when {
                    dj.spotifySourcesLoading -> Text(tr("Cargando Spotify…", "Loading Spotify…"))
                    dj.spotifyPlaylistOptions.isEmpty() -> Text(
                        tr("Conecta Spotify para elegir tus playlists y mixes.", "Connect Spotify to choose your playlists and mixes."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    else -> {
                        Text(
                            tr(
                                "${dj.enabledSpotifySourceCount} de ${dj.spotifyPlaylistOptions.size} fuentes activas",
                                "${dj.enabledSpotifySourceCount} of ${dj.spotifyPlaylistOptions.size} sources enabled",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            onClick = dj::selectAllSpotifySources,
                            enabled = !dj.allSpotifySourcesEnabled,
                        ) {
                            Text(if (dj.allSpotifySourcesEnabled) tr("Todas activadas", "All enabled") else tr("Usar todas", "Use all"))
                        }
                        dj.spotifyPlaylistOptions.forEach { playlist ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    dj.setSpotifySourceEnabled(
                                        playlist.id,
                                        !dj.isSpotifySourceEnabled(playlist.id),
                                    )
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = dj.isSpotifySourceEnabled(playlist.id),
                                    onCheckedChange = { dj.setSpotifySourceEnabled(playlist.id, it) },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    playlist.owner?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    tr("Playlists de YouTube Music", "YouTube Music playlists"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 16.dp),
                )
                when {
                    dj.spotifySourcesLoading -> Text(tr("Cargando playlists…", "Loading playlists…"))
                    dj.youtubePlaylistOptions.isEmpty() -> Text(
                        tr("Inicia sesión en YouTube Music para elegir tus playlists.", "Sign in to YouTube Music to choose your playlists."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    else -> {
                        Text(
                            tr(
                                "${dj.enabledYoutubeSourceCount} de ${dj.youtubePlaylistOptions.size} fuentes activas",
                                "${dj.enabledYoutubeSourceCount} of ${dj.youtubePlaylistOptions.size} sources enabled",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            onClick = dj::selectAllYoutubeSources,
                            enabled = !dj.allYoutubeSourcesEnabled,
                        ) {
                            Text(if (dj.allYoutubeSourcesEnabled) tr("Todas activadas", "All enabled") else tr("Usar todas", "Use all"))
                        }
                        dj.youtubePlaylistOptions.forEach { playlist ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    dj.setYoutubeSourceEnabled(
                                        playlist.playlistId,
                                        !dj.isYoutubeSourceEnabled(playlist.playlistId),
                                    )
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = dj.isYoutubeSourceEnabled(playlist.playlistId),
                                    onCheckedChange = {
                                        dj.setYoutubeSourceEnabled(playlist.playlistId, it)
                                    },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(playlist.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    playlist.subtitle.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    tr(
                        "Sol usa las fuentes marcadas al armar el próximo bloque; la canción actual no cambia.",
                        "Sol uses checked sources for its next block; the current song does not change.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(
                    onClick = dj::refreshPlaylistSources,
                    enabled = !dj.spotifySourcesLoading && !dj.sourceCatalogLoading,
                ) { Text(tr("Actualizar fuentes", "Refresh sources")) }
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
                            dj.starting -> tr("Iniciando Sol…", "Starting Sol…")
                            dj.preparingMusic -> tr("Buscando música…", "Finding music…")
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
