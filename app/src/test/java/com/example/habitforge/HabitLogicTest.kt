package com.example.habitforge

import com.example.habitforge.logic.BadgeId
import com.example.habitforge.logic.BadgeRules
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.HabitTemplates
import com.example.habitforge.logic.HabitType
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.PersonalityCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitLogicTest {

    @Test
    fun xpAwardPerCompletion_isTenXp_andNeverDecreases() {
        val first = HabitRules.evaluateCompletion(
            currentTotalXp = 0,
            allCompletedToday = false,
            habitXpAlreadyAwardedToday = false,
            bonusAlreadyAwardedToday = false
        )
        assertEquals(10, first.xpGained)
        assertEquals(0, first.bonusXpGained)
        assertEquals(10, first.newTotalXp)
        assertFalse(first.leveledUp)

        // Re-completing same habit today does not double-award
        val duplicate = HabitRules.evaluateCompletion(
            currentTotalXp = 10,
            allCompletedToday = false,
            habitXpAlreadyAwardedToday = true,
            bonusAlreadyAwardedToday = false
        )
        assertEquals(0, duplicate.xpGained)
        assertEquals(10, duplicate.newTotalXp)
    }

    @Test
    fun dailyAllCompleteBonus_awardsOncePerDay_andCanTriggerLevelUp() {
        val result = HabitRules.evaluateCompletion(
            currentTotalXp = 80,
            allCompletedToday = true,
            habitXpAlreadyAwardedToday = false,
            bonusAlreadyAwardedToday = false
        )
        assertEquals(10, result.xpGained)
        assertEquals(25, result.bonusXpGained)
        assertEquals(115, result.newTotalXp)
        assertEquals(1, result.previousLevel)
        assertEquals(2, result.newLevel)
        assertTrue(result.leveledUp)

        val secondBonusAttempt = HabitRules.evaluateCompletion(
            currentTotalXp = 115,
            allCompletedToday = true,
            habitXpAlreadyAwardedToday = false,
            bonusAlreadyAwardedToday = true
        )
        assertEquals(0, secondBonusAttempt.bonusXpGained)
        assertEquals(125, secondBonusAttempt.newTotalXp)
    }

    @Test
    fun levelCalculation_atBoundaries() {
        assertEquals(1, HabitRules.calculateLevel(0))
        assertEquals(1, HabitRules.calculateLevel(99))
        assertEquals(2, HabitRules.calculateLevel(100))
        assertEquals(2, HabitRules.calculateLevel(199))
        assertEquals(3, HabitRules.calculateLevel(200))
    }

    @Test
    fun streak_incrementsOnConsecutiveDays_andResetsOnMissedDay() {
        val today = 20_000L
        val threeDays = setOf(today - 2, today - 1, today)
        assertEquals(3, HabitRules.calculateStreak(threeDays, today))
        assertTrue(HabitRules.shouldShowFlame(3))

        // Still alive if yesterday done and today pending
        val pendingToday = setOf(today - 2, today - 1)
        assertEquals(2, HabitRules.calculateStreak(pendingToday, today))
        assertFalse(HabitRules.shouldShowFlame(2))

        // Missed yesterday resets current streak to 0
        val missedYesterday = setOf(today - 4, today - 3, today - 2)
        assertEquals(0, HabitRules.calculateStreak(missedYesterday, today))
        assertTrue(
            HabitRules.wasStreakMissed(
                completedEpochDays = missedYesterday,
                todayEpochDay = today,
                createdEpochDay = today - 10
            )
        )
    }

    @Test
    fun relapseOnQuitHabit_resetsStreak_andLeavesXpUnchanged() {
        val today = 20_000L
        val logs = setOf(today - 3, today - 2, today - 1)
        val streakAfterRelapse = HabitRules.calculateStreak(
            completedEpochDays = logs,
            todayEpochDay = today,
            lastRelapseEpochDay = today
        )
        assertEquals(0, streakAfterRelapse)

        val relapseResult = HabitRules.evaluateRelapse(currentTotalXp = 240)
        assertEquals(0, relapseResult.newStreak)
        assertEquals(240, relapseResult.totalXpUnchanged)
        assertEquals(3, relapseResult.levelUnchanged)
        assertEquals("Day 0, start again.", relapseResult.message)
    }

    @Test
    fun bestStreak_respectsRelapseBreaks() {
        val logs = setOf(1L, 2L, 3L, 4L, 5L)
        assertEquals(5, HabitRules.calculateBestStreak(logs))
        assertEquals(2, HabitRules.calculateBestStreak(logs, relapseEpochDays = setOf(3L)))
    }

    @Test
    fun templateDefaults_quitTemplatesAreMarkedPrivate_andBuildArePublic() {
        assertEquals(4, HabitTemplates.quitTemplates.size)
        assertTrue(HabitTemplates.quitTemplates.all { it.isPrivate && it.type == HabitType.QUIT })

        assertEquals(5, HabitTemplates.buildTemplates.size)
        assertTrue(HabitTemplates.buildTemplates.all { !it.isPrivate && it.type == HabitType.BUILD })
    }

    @Test
    fun cleanElapsedDuration_andMilestones_computeAccurately() {
        val start = 1_000_000L
        val now = start + (3L * 86_400_000L) + (5L * 3_600_000L) + (12L * 60_000L)
        val elapsed = HabitRules.cleanElapsedDuration(start, now)
        assertEquals(3L, elapsed.days)
        assertEquals(5L, elapsed.hours)
        assertEquals(12L, elapsed.minutes)
        assertEquals("3d 5h", elapsed.formattedCompact)
        assertEquals(7L, HabitRules.nextCleanMilestoneDays(elapsed.days))
    }

    @Test
    fun personalityCopy_masksPrivateHabitInReminders() {
        val title = PersonalityCopy.reminderTitle(
            personality = Personality.COACH,
            habitName = "Quit smoking",
            isPrivate = true,
            maskPrivate = true
        )
        assertFalse(title.contains("smoking", ignoreCase = true))
        assertTrue(title.contains("Private habit"))
    }

    @Test
    fun badgeRules_unlocksExpectedMilestones() {
        val badges = BadgeRules.evaluateBadges(
            totalCompletions = 10,
            bestOverallStreak = 7,
            bestQuitCleanDays = 7L,
            totalXp = 120,
            dailySweepCount = 1
        )
        val unlockedIds = badges.filter { it.isUnlocked }.map { it.id }.toSet()
        assertTrue(BadgeId.FIRST_SPARK in unlockedIds)
        assertTrue(BadgeId.ON_FIRE in unlockedIds)
        assertTrue(BadgeId.UNSTOPPABLE in unlockedIds)
        assertTrue(BadgeId.CLEAN_WEEK in unlockedIds)
        assertTrue(BadgeId.FULL_SWEEP in unlockedIds)
        assertTrue(BadgeId.CENTURY_XP in unlockedIds)
        assertFalse(BadgeId.IRON_FORGE in unlockedIds)
        assertFalse(BadgeId.MASTER_SMITH in unlockedIds)
    }
}
