package com.example.habitforge.repository

import android.content.Context
import com.example.habitforge.data.CompletionLogEntity
import com.example.habitforge.data.HabitBackupCodec
import com.example.habitforge.data.HabitDao
import com.example.habitforge.data.HabitEntity
import com.example.habitforge.data.HabitforgeBackupPayload
import com.example.habitforge.data.RelapseLogEntity
import com.example.habitforge.data.UserProgressEntity
import com.example.habitforge.data.XpAwardEntity
import com.example.habitforge.logic.CompletionResult
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.HabitTemplate
import com.example.habitforge.logic.HabitType
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.RelapseResult
import com.example.habitforge.logic.ThemeMode
import com.example.habitforge.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class ToggleCompletionOutcome(
    val completedNow: Boolean,
    val completionResult: CompletionResult?,
    val allCompletedToday: Boolean
)

class HabitRepository(
    private val context: Context,
    private val dao: HabitDao
) {
    val habitsFlow: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val completionLogsFlow: Flow<List<CompletionLogEntity>> = dao.observeAllCompletionLogs()
    val relapseLogsFlow: Flow<List<RelapseLogEntity>> = dao.observeAllRelapseLogs()
    val userProgressFlow: Flow<UserProgressEntity> = dao.observeUserProgress()
        .map { it ?: UserProgressEntity() }

    private fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    suspend fun ensureProgressRow(): UserProgressEntity {
        return dao.getUserProgressOnce() ?: UserProgressEntity().also {
            dao.upsertUserProgress(it)
        }
    }

    suspend fun addHabitFromTemplate(
        template: HabitTemplate,
        reminderHour: Int = template.defaultReminderHour,
        reminderMinute: Int = template.defaultReminderMinute
    ): Long {
        return addCustomHabit(
            name = template.name,
            emoji = template.emoji,
            type = template.type,
            isPrivate = template.isPrivate,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            reminderEnabled = true
        )
    }

    suspend fun addCustomHabit(
        name: String,
        emoji: String,
        type: HabitType,
        isPrivate: Boolean = type == HabitType.QUIT,
        reminderHour: Int,
        reminderMinute: Int,
        reminderEnabled: Boolean = true
    ): Long {
        val now = System.currentTimeMillis()
        val entity = HabitEntity(
            name = name.trim(),
            emoji = emoji.ifBlank { "🎯" },
            type = type.name,
            isPrivate = isPrivate || type == HabitType.QUIT,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            reminderEnabled = reminderEnabled,
            createdEpochDay = todayEpochDay(),
            quitStartedAtMillis = now
        )
        val id = dao.insertHabit(entity)
        ReminderScheduler.scheduleDailyReminder(
            context = context,
            habitId = id,
            hour = entity.reminderHour,
            minute = entity.reminderMinute,
            enabled = entity.reminderEnabled
        )
        return id
    }

    suspend fun updateHabitReminder(
        habitId: Long,
        hour: Int,
        minute: Int,
        enabled: Boolean
    ) {
        val existing = dao.getHabitById(habitId) ?: return
        val updated = existing.copy(
            reminderHour = hour.coerceIn(0, 23),
            reminderMinute = minute.coerceIn(0, 59),
            reminderEnabled = enabled
        )
        dao.updateHabit(updated)
        ReminderScheduler.scheduleDailyReminder(
            context = context,
            habitId = updated.id,
            hour = updated.reminderHour,
            minute = updated.reminderMinute,
            enabled = updated.reminderEnabled
        )
    }

    suspend fun updateHabitDetails(
        habitId: Long,
        name: String,
        emoji: String,
        isPrivate: Boolean
    ) {
        val existing = dao.getHabitById(habitId) ?: return
        val updated = existing.copy(
            name = name.trim().ifEmpty { existing.name },
            emoji = emoji.ifBlank { existing.emoji },
            isPrivate = if (existing.type == HabitType.QUIT.name) true else isPrivate
        )
        dao.updateHabit(updated)
    }

    suspend fun deleteHabit(habitId: Long) {
        ReminderScheduler.cancelReminder(context, habitId)
        dao.deleteHabitById(habitId)
    }

    suspend fun toggleHabitCompletedToday(habitId: Long): ToggleCompletionOutcome {
        val today = todayEpochDay()
        val now = System.currentTimeMillis()
        val habit = dao.getHabitById(habitId)
            ?: return ToggleCompletionOutcome(false, null, false)
        val alreadyDone = dao.isCompletedOnDay(habitId, today) > 0

        if (alreadyDone) {
            // Remove today's completion mark while strictly preserving total XP & level (XP never decreases).
            dao.deleteCompletionLog(habitId, today)
            return ToggleCompletionOutcome(
                completedNow = false,
                completionResult = null,
                allCompletedToday = false
            )
        }

        dao.insertCompletionLog(
            CompletionLogEntity(
                habitId = habitId,
                epochDay = today,
                completedAtMillis = now
            )
        )

        // Recalculate best streak for this habit
        val habitLogs = dao.getCompletionLogsForHabit(habitId).map { it.epochDay }.toSet()
        val allRelapses = dao.getAllRelapseLogsOnce()
            .filter { it.habitId == habitId }
            .map { it.epochDay }
            .toSet()
        val computedBest = HabitRules.calculateBestStreak(habitLogs, allRelapses)
        if (computedBest > habit.bestStreak) {
            dao.updateHabit(habit.copy(bestStreak = computedBest))
        }

        val allHabits = dao.getAllHabitsOnce()
        val allLogs = dao.getAllCompletionLogsOnce()
        val completedTodayIds = allLogs.filter { it.epochDay == today }.map { it.habitId }.toSet()
        val allDoneToday = allHabits.isNotEmpty() && allHabits.all { it.id in completedTodayIds }

        val progress = ensureProgressRow()
        val habitAwardKey = "habit_${habitId}_$today"
        val bonusAwardKey = "bonus_$today"
        val habitAlreadyAwarded = dao.getXpAward(habitAwardKey) != null
        val bonusAlreadyAwarded = dao.getXpAward(bonusAwardKey) != null ||
            progress.lastBonusEpochDay == today

        val result = HabitRules.evaluateCompletion(
            currentTotalXp = progress.totalXp,
            allCompletedToday = allDoneToday,
            habitXpAlreadyAwardedToday = habitAlreadyAwarded,
            bonusAlreadyAwardedToday = bonusAlreadyAwarded
        )

        if (result.xpGained > 0) {
            dao.insertXpAward(XpAwardEntity(habitAwardKey, result.xpGained, now))
        }
        if (result.bonusXpGained > 0) {
            dao.insertXpAward(XpAwardEntity(bonusAwardKey, result.bonusXpGained, now))
        }

        val updatedProgress = progress.copy(
            totalXp = result.newTotalXp,
            lastBonusEpochDay = if (result.bonusXpGained > 0) today else progress.lastBonusEpochDay,
            dailySweepCount = if (result.bonusXpGained > 0) progress.dailySweepCount + 1 else progress.dailySweepCount
        )
        dao.upsertUserProgress(updatedProgress)

        return ToggleCompletionOutcome(
            completedNow = true,
            completionResult = result,
            allCompletedToday = allDoneToday
        )
    }

    suspend fun logRelapse(habitId: Long, privateNote: String): RelapseResult {
        val today = todayEpochDay()
        val now = System.currentTimeMillis()
        val habit = dao.getHabitById(habitId)
        val progress = ensureProgressRow()

        if (habit != null) {
            dao.insertRelapseLog(
                RelapseLogEntity(
                    habitId = habit.id,
                    epochDay = today,
                    relapsedAtMillis = now,
                    note = privateNote.trim().take(500)
                )
            )
            // Remove today's completion log if present since user relapsed today.
            dao.deleteCompletionLog(habit.id, today)
            dao.updateHabit(
                habit.copy(
                    lastRelapseEpochDay = today,
                    quitStartedAtMillis = now
                )
            )
        }

        // XP and level strictly untouched on relapse.
        return HabitRules.evaluateRelapse(progress.totalXp)
    }

    suspend fun setPersonality(personality: Personality) {
        val current = ensureProgressRow()
        dao.upsertUserProgress(current.copy(personality = personality.name))
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        val current = ensureProgressRow()
        dao.upsertUserProgress(current.copy(themeMode = themeMode.name))
    }

    suspend fun setPrivacyLockEnabled(enabled: Boolean) {
        val current = ensureProgressRow()
        dao.upsertUserProgress(current.copy(privacyLockEnabled = enabled))
    }

    suspend fun exportBackupJson(): String {
        val payload = HabitforgeBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            habits = dao.getAllHabitsOnce(),
            completions = dao.getAllCompletionLogsOnce(),
            relapses = dao.getAllRelapseLogsOnce(),
            xpAwards = dao.getAllXpAwardsOnce(),
            userProgress = ensureProgressRow()
        )
        return HabitBackupCodec.encode(payload)
    }

    suspend fun importBackupJson(rawJson: String) {
        val payload = HabitBackupCodec.decode(rawJson)
        val existingHabits = dao.getAllHabitsOnce()
        existingHabits.forEach { ReminderScheduler.cancelReminder(context, it.id) }

        dao.replaceAllFromBackup(
            habits = payload.habits,
            completions = payload.completions,
            relapses = payload.relapses,
            xpAwards = payload.xpAwards,
            userProgress = payload.userProgress
        )

        payload.habits.forEach { habit ->
            ReminderScheduler.scheduleDailyReminder(
                context = context,
                habitId = habit.id,
                hour = habit.reminderHour,
                minute = habit.reminderMinute,
                enabled = habit.reminderEnabled
            )
        }
    }
}
