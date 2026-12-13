// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.data.stats

import android.content.Context
import java.time.LocalDate

/**
 * Badges earned, remembered on this device.
 *
 * Kept apart from the listening files because those are pruned to the last
 * [KEEP_MONTHS][ListeningStats] months: a streak from two years ago must not
 * un-earn itself when its months are deleted.
 */
object Achievements {

    private const val PREFS = "pass"
    private const val PREFIX = "ach_"

    class Result(
        val items: List<AchievementProgress>,
        val newlyUnlocked: List<Achievement>,
        val currentStreak: Int,
        val genresKnown: Boolean,
    )

    /** Off the main thread: reads every month file. */
    suspend fun evaluate(context: Context): Result {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now()
        val facts = AchievementRules.factsFrom(ListeningStats.allBuckets(), today, ArtistFacts::genresFor)
        val stored = prefs.all
            .filterKeys { it.startsWith(PREFIX) }
            .mapNotNull { (key, value) -> (value as? Long)?.let { key.removePrefix(PREFIX) to it } }
            .toMap()
        val items = AchievementRules.progress(AchievementRules.measure(facts), stored, System.currentTimeMillis())
        val fresh = items.filter { it.unlockedAt != null && it.achievement.id !in stored }
        if (fresh.isNotEmpty()) {
            prefs.edit().apply { fresh.forEach { putLong(PREFIX + it.achievement.id, it.unlockedAt!!) } }.apply()
        }
        return Result(
            items = items,
            newlyUnlocked = fresh.map { it.achievement },
            currentStreak = AchievementRules.streaks(facts.activeDays, today).second,
            genresKnown = ArtistFacts.genresAvailable,
        )
    }
}
