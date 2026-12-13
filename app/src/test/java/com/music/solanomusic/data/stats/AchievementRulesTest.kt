package com.music.solanomusic.data.stats

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class AchievementRulesTest {

    private fun days(vararg iso: String) = iso.map(LocalDate::parse).toSet()
    private val today = LocalDate.parse("2026-12-13")

    @Test fun streakCountsConsecutiveDays() {
        val (longest, current) = AchievementRules.streaks(
            days("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13"),
            today,
        )
        assertEquals(4, current)
        assertEquals(4, longest)
    }

    @Test fun streakSurvivesUntilTodayIsOver() {
        val (_, current) = AchievementRules.streaks(days("2026-12-11", "2026-12-12"), today)
        assertEquals(2, current)
    }

    @Test fun streakBrokenByAMissedDay() {
        val (longest, current) = AchievementRules.streaks(days("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-11"), today)
        assertEquals(3, longest)
        assertEquals(0, current)
    }

    @Test fun streakCrossesMonthAndYearBoundaries() {
        val (longest, _) = AchievementRules.streaks(days("2026-12-30", "2026-12-31", "2027-01-01"), LocalDate.parse("2027-01-02"))
        assertEquals(3, longest)
    }

    @Test fun emptyStreak() {
        assertEquals(0 to 0, AchievementRules.streaks(emptySet(), today))
    }

    @Test fun firstMonthIsNotDiscovery() {
        val byMonth = mapOf(
            YearMonth.of(2026, 9) to setOf("rock", "pop", "jazz", "salsa"),
            YearMonth.of(2026, 10) to setOf("rock", "pop", "folk"),
            YearMonth.of(2026, 11) to setOf("rock", "folk", "metal", "punk", "blues"),
        )
        assertEquals(3, AchievementRules.bestNewGenreMonth(byMonth))
    }

    private fun bucket(month: String, days: Map<Int, Long> = emptyMap(), tracks: List<TrackEntry> = emptyList(), artists: List<NameEntry> = emptyList()) =
        StoredBucket(month = month, tracks = tracks, artists = artists, days = days)

    private fun song(id: String, album: String?, albumId: String? = null, plays: Int = 1) =
        TrackEntry(id = id, album = album, albumId = albumId, artist = "Artist", plays = plays)

    @Test fun shortDaysDoNotCount() {
        val facts = AchievementRules.factsFrom(
            listOf(bucket("2026-12", days = mapOf(1 to 59_999L, 2 to 60_000L))), today
        ) { emptyList() }
        assertEquals(setOf(LocalDate.parse("2026-12-02")), facts.activeDays)
    }

    @Test fun daysFromTwoDevicesAreAdded() {
        val facts = AchievementRules.factsFrom(
            listOf(bucket("2026-12", days = mapOf(5 to 40_000L)), bucket("2026-12", days = mapOf(5 to 40_000L))), today
        ) { emptyList() }
        assertEquals(1, facts.activeDays.size)
    }

    @Test fun albumNeedsEightDistinctSongsAcrossMonths() {
        val a = (1..5).map { song("s$it", "Album", "ALB1") }
        val b = (4..8).map { song("s$it", "Album", "ALB1") } // s4, s5 repeat
        val single = listOf(song("x1", "Single", "ALB2"))
        val facts = AchievementRules.factsFrom(
            listOf(bucket("2026-10", tracks = a + single), bucket("2026-11", tracks = b)), today
        ) { emptyList() }
        assertEquals(8, facts.songsPerAlbum["ALB1"])
        assertEquals(1, AchievementRules.measure(facts)[AchievementKind.ALBUMS])
    }

    @Test fun unplayedAndAlbumlessTracksAreIgnored() {
        val tracks = (1..9).map { song("s$it", null) } + (1..9).map { song("p$it", "Skipped", plays = 0) }
        val facts = AchievementRules.factsFrom(listOf(bucket("2026-12", tracks = tracks)), today) { emptyList() }
        assertEquals(0, AchievementRules.measure(facts)[AchievementKind.ALBUMS])
    }

    @Test fun genresComeFromArtistsHeard() {
        val genres = mapOf("a" to listOf("rock", "pop"), "b" to listOf("jazz"))
        val facts = AchievementRules.factsFrom(
            listOf(bucket("2026-12", artists = listOf(NameEntry(name = "a", plays = 1), NameEntry(name = "b", plays = 0)))), today
        ) { genres[it].orEmpty() }
        assertEquals(2, AchievementRules.measure(facts)[AchievementKind.GENRES])
    }

    @Test fun earnedBadgeStaysEarnedWhenDataIsGone() {
        val progress = AchievementRules.progress(
            measures = mapOf(AchievementKind.STREAK to 0),
            unlocked = mapOf("streak_7" to 123L),
            now = 999L,
        )
        assertEquals(123L, progress.first { it.achievement.id == "streak_7" }.unlockedAt)
        assertEquals(null, progress.first { it.achievement.id == "streak_30" }.unlockedAt)
    }

    @Test fun reachingTheGoalUnlocksNow() {
        val progress = AchievementRules.progress(mapOf(AchievementKind.STREAK to 7), emptyMap(), now = 999L)
        assertEquals(999L, progress.first { it.achievement.id == "streak_7" }.unlockedAt)
        assertEquals(999L, progress.first { it.achievement.id == "streak_3" }.unlockedAt)
        assertEquals(null, progress.first { it.achievement.id == "streak_30" }.unlockedAt)
    }
}
