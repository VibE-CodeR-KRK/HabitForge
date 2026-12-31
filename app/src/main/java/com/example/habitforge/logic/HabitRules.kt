package com.example.habitforge.logic

import kotlin.math.floor

object HabitRules {
    const val XP_PER_COMPLETION = 10
    const val DAILY_ALL_COMPLETE_BONUS_XP = 25
    const val XP_PER_LEVEL = 100
    const val FLAME_STREAK_THRESHOLD = 3
    const val NEUTRAL_RESET_MESSAGE = "Day 0, start again."

    private val CLEAN_MILESTONES_DAYS = listOf(1L, 3L, 7L, 14L, 30L, 60L, 90L, 180L, 365L)

    fun calculateLevel(totalXp: Int): Int {
        val safeXp = totalXp.coerceAtLeast(0)
        return floor(safeXp / XP_PER_LEVEL.toDouble()).toInt() + 1
    }

    fun xpIntoCurrentLevel(totalXp: Int): Int {
        return totalXp.coerceAtLeast(0) % XP_PER_LEVEL
    }

    fun levelProgressFraction(totalXp: Int): Float {
        return xpIntoCurrentLevel(totalXp).toFloat() / XP_PER_LEVEL.toFloat()
    }

    fun didLevelUp(previousXp: Int, newXp: Int): Boolean {
        return calculateLevel(newXp) > calculateLevel(previousXp)
    }

    fun shouldShowFlame(streak: Int): Boolean {
        return streak >= FLAME_STREAK_THRESHOLD
    }

    /**
     * Calculates consecutive days completed ending at [todayEpochDay], or ending yesterday if today
     * has not been checked off yet. Any day on or before [lastRelapseEpochDay] does not count.
     */
    fun calculateStreak(
        completedEpochDays: Set<Long>,
        todayEpochDay: Long,
        lastRelapseEpochDay: Long? = null
    ): Int {
        if (completedEpochDays.isEmpty()) return 0
        if (lastRelapseEpochDay != null && lastRelapseEpochDay >= todayEpochDay) {
            return 0
        }

        val validDays = if (lastRelapseEpochDay != null) {
            completedEpochDays.filter { it > lastRelapseEpochDay }.toSet()
        } else {
            completedEpochDays
        }

        val startDay = when {
            todayEpochDay in validDays -> todayEpochDay
            (todayEpochDay - 1L) in validDays -> todayEpochDay - 1L
            else -> return 0
        }

        var streak = 0
        var cursor = startDay
        while (cursor in validDays) {
            streak++
            cursor--
        }
        return streak
    }

    /**
     * Longest historical streak of consecutive days without spanning across a relapse day.
     */
    fun calculateBestStreak(
        completedEpochDays: Set<Long>,
        relapseEpochDays: Set<Long> = emptySet()
    ): Int {
        if (completedEpochDays.isEmpty()) return 0
        val sorted = completedEpochDays.filter { it !in relapseEpochDays }.sorted()
        if (sorted.isEmpty()) return 0

        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val crossedRelapse = relapseEpochDays.any { it in (prev + 1)..curr }
            if (curr == prev + 1L && !crossedRelapse) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    /**
     * Returns true when a habit existed before yesterday and yesterday was missed (and today is not yet done).
     */
    fun wasStreakMissed(
        completedEpochDays: Set<Long>,
        todayEpochDay: Long,
        createdEpochDay: Long,
        lastRelapseEpochDay: Long? = null
    ): Boolean {
        if (todayEpochDay in completedEpochDays) return false
        if (lastRelapseEpochDay == todayEpochDay) return true
        val yesterday = todayEpochDay - 1L
        if (createdEpochDay > yesterday) return false
        return yesterday !in completedEpochDays && completedEpochDays.isNotEmpty()
    }

    /**
     * Evaluates XP & level progression on completing a habit today.
     * XP never decreases; duplicate awards for the same day are guarded by [habitXpAlreadyAwardedToday]
     * and [bonusAlreadyAwardedToday].
     */
    fun evaluateCompletion(
        currentTotalXp: Int,
        allCompletedToday: Boolean,
        habitXpAlreadyAwardedToday: Boolean = false,
        bonusAlreadyAwardedToday: Boolean = false
    ): CompletionResult {
        val safeCurrentXp = currentTotalXp.coerceAtLeast(0)
        val xpGained = if (habitXpAlreadyAwardedToday) 0 else XP_PER_COMPLETION
        val bonusXp = if (allCompletedToday && !bonusAlreadyAwardedToday) {
            DAILY_ALL_COMPLETE_BONUS_XP
        } else {
            0
        }
        val newTotalXp = safeCurrentXp + xpGained + bonusXp
        val previousLevel = calculateLevel(safeCurrentXp)
        val newLevel = calculateLevel(newTotalXp)
        return CompletionResult(
            xpGained = xpGained,
            bonusXpGained = bonusXp,
            newTotalXp = newTotalXp,
            previousLevel = previousLevel,
            newLevel = newLevel,
            leveledUp = newLevel > previousLevel
        )
    }

    /**
     * Evaluates a relapse on a quit habit. Streak resets to 0, total XP and level stay untouched.
     */
    fun evaluateRelapse(currentTotalXp: Int): RelapseResult {
        val safeXp = currentTotalXp.coerceAtLeast(0)
        return RelapseResult(
            newStreak = 0,
            totalXpUnchanged = safeXp,
            levelUnchanged = calculateLevel(safeXp),
            message = NEUTRAL_RESET_MESSAGE
        )
    }

    fun cleanElapsedDuration(quitStartedAtMillis: Long, nowMillis: Long): CleanDuration {
        val elapsedMillis = (nowMillis - quitStartedAtMillis).coerceAtLeast(0L)
        val totalMinutes = elapsedMillis / 60_000L
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L
        return CleanDuration(days = days, hours = hours, minutes = minutes)
    }

    fun nextCleanMilestoneDays(elapsedDays: Long): Long {
        val safeDays = elapsedDays.coerceAtLeast(0L)
        return CLEAN_MILESTONES_DAYS.firstOrNull { it > safeDays }
            ?: (((safeDays / 365L) + 1L) * 365L)
    }

    fun cleanMilestoneProgress(quitStartedAtMillis: Long, nowMillis: Long): Float {
        val elapsedMillis = (nowMillis - quitStartedAtMillis).coerceAtLeast(0L)
        val elapsedDays = elapsedMillis / 86_400_000L
        val targetDays = nextCleanMilestoneDays(elapsedDays)
        val previousMilestone = CLEAN_MILESTONES_DAYS.lastOrNull { it <= elapsedDays } ?: 0L
        val spanMillis = ((targetDays - previousMilestone).coerceAtLeast(1L)) * 86_400_000L
        val currentMillisInSpan = (elapsedMillis - (previousMilestone * 86_400_000L)).coerceAtLeast(0L)
        return (currentMillisInSpan.toFloat() / spanMillis.toFloat()).coerceIn(0f, 1f)
    }
}
