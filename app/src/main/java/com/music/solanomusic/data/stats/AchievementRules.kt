// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.data.stats

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** What a badge is earned for. */
enum class AchievementKind { STREAK, GENRES, ALBUMS, EXPLORER }

/** One badge: [goal] is how far [kind]'s measure has to get. */
data class Achievement(val kind: AchievementKind, val goal: Int) {
    val id: String get() = "${kind.name.lowercase(Locale.ROOT)}_$goal"
}

/** Where one badge stands. [unlockedAt] is null while it is still locked. */
data class AchievementProgress(
    val achievement: Achievement,
    val current: Int,
    val unlockedAt: Long?,
)

/** What the badges are drawn from, already reduced out of the monthly files. */
class ListeningFacts(
    /** Days with at least [AchievementRules.MIN_DAY_MS] of listening. */
    val activeDays: Set<LocalDate>,
    val today: LocalDate,
    /** Album key -> distinct songs heard from it. */
    val songsPerAlbum: Map<String, Int>,
    /** Genres of the artists heard in each month. */
    val genresByMonth: Map<YearMonth, Set<String>>,
)

/**
 * The badges and the arithmetic behind them. No Android here: everything takes
 * plain values, so it runs under a JVM test.
 *
 * Albums: the stats keep which songs were heard from an album, not how many the
 * album has, so "a full album" means [ALBUM_MIN_SONGS] different songs from the
 * same one — most of any normal album, and it cannot be met by a single.
 */
object AchievementRules {

    /** Under a minute is the app left open, not a day of listening. */
    const val MIN_DAY_MS = 60_000L
    const val ALBUM_MIN_SONGS = 8

    val CATALOG: List<Achievement> =
        listOf(3, 7, 30, 100).map { Achievement(AchievementKind.STREAK, it) } +
            listOf(3, 6, 10).map { Achievement(AchievementKind.GENRES, it) } +
            listOf(3, 6).map { Achievement(AchievementKind.EXPLORER, it) } +
            listOf(1, 5, 10).map { Achievement(AchievementKind.ALBUMS, it) }

    /** The longest run of consecutive days, and the one that reaches today (or yesterday). */
    fun streaks(days: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (days.isEmpty()) return 0 to 0
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in days.sorted()) {
            run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
            if (run > longest) longest = run
            previous = day
        }
        // A day not yet listened to is not a broken streak: the run then ends yesterday.
        var cursor = if (today in days) today else today.minusDays(1)
        var current = 0
        while (cursor in days) {
            current++
            cursor = cursor.minusDays(1)
        }
        return longest to current
    }

    /** The most genres first heard in one month, not counting the very first month. */
    fun bestNewGenreMonth(byMonth: Map<YearMonth, Set<String>>): Int {
        val seen = HashSet<String>()
        var best = 0
        for ((index, month) in byMonth.keys.sorted().withIndex()) {
            val genres = byMonth.getValue(month)
            val fresh = genres.count { it !in seen }
            // The first month introduces everything the listener already liked.
            if (index > 0 && fresh > best) best = fresh
            seen += genres
        }
        return best
    }

    fun measure(facts: ListeningFacts): Map<AchievementKind, Int> = mapOf(
        AchievementKind.STREAK to streaks(facts.activeDays, facts.today).first,
        AchievementKind.GENRES to facts.genresByMonth.values.flatten().toSet().size,
        AchievementKind.EXPLORER to bestNewGenreMonth(facts.genresByMonth),
        AchievementKind.ALBUMS to facts.songsPerAlbum.values.count { it >= ALBUM_MIN_SONGS },
    )

    /** Reduces the monthly files to [ListeningFacts]. [genresOf] maps an artist to its genres. */
    fun factsFrom(
        buckets: List<StoredBucket>,
        today: LocalDate,
        genresOf: (String) -> List<String>,
    ): ListeningFacts {
        val dayMs = HashMap<LocalDate, Long>()
        val songs = HashMap<String, MutableSet<String>>()
        val genres = HashMap<YearMonth, MutableSet<String>>()
        buckets.forEach { bucket ->
            val month = runCatching { YearMonth.parse(bucket.month) }.getOrNull() ?: return@forEach
            bucket.days.forEach { (day, ms) ->
                runCatching { month.atDay(day) }.getOrNull()?.let { dayMs.merge(it, ms, Long::plus) }
            }
            bucket.tracks.forEach { track ->
                val album = track.album?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
                if (track.plays < 1) return@forEach
                val key = track.albumId?.takeIf { it.isNotBlank() }
                    ?: "${album.lowercase(Locale.ROOT)}|${track.artist.lowercase(Locale.ROOT)}"
                songs.getOrPut(key) { HashSet() } += track.id
            }
            bucket.artists.forEach { artist ->
                if (artist.plays < 1) return@forEach
                genres.getOrPut(month) { HashSet() } += genresOf(artist.name)
            }
        }
        return ListeningFacts(
            activeDays = dayMs.filterValues { it >= MIN_DAY_MS }.keys,
            today = today,
            songsPerAlbum = songs.mapValues { it.value.size },
            genresByMonth = genres,
        )
    }

    /** Pairs each badge with its progress; [unlocked] is what was already earned. */
    fun progress(
        measures: Map<AchievementKind, Int>,
        unlocked: Map<String, Long>,
        now: Long,
    ): List<AchievementProgress> = CATALOG.map { badge ->
        val current = measures[badge.kind] ?: 0
        val at = unlocked[badge.id] ?: now.takeIf { current >= badge.goal }
        AchievementProgress(badge, current, at)
    }
}
