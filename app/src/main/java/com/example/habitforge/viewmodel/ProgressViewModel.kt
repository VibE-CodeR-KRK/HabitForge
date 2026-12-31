package com.example.habitforge.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habitforge.logic.BadgeProgress
import com.example.habitforge.logic.BadgeRules
import com.example.habitforge.logic.DailyBarPoint
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.HabitType
import com.example.habitforge.repository.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class HabitBestStreakItem(
    val id: Long,
    val name: String,
    val emoji: String,
    val isPrivate: Boolean,
    val type: HabitType,
    val currentStreak: Int,
    val bestStreak: Int,
    val showFlame: Boolean
)

data class ProgressUiState(
    val isLoading: Boolean = true,
    val totalXp: Int = 0,
    val level: Int = 1,
    val totalCompletions: Int = 0,
    val bestOverallStreak: Int = 0,
    val dailySweepCount: Int = 0,
    val privacyLockEnabled: Boolean = true,
    val weeklyBars: List<DailyBarPoint> = emptyList(),
    val habitStreaks: List<HabitBestStreakItem> = emptyList(),
    val badges: List<BadgeProgress> = emptyList()
)

class ProgressViewModel(
    repository: HabitRepository
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        repository.habitsFlow,
        repository.completionLogsFlow,
        repository.relapseLogsFlow,
        repository.userProgressFlow
    ) { habits, completions, relapses, progress ->
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val nowMillis = System.currentTimeMillis()
        val completionsByDay = completions.groupBy { it.epochDay }
        val completionsByHabit = completions.groupBy { it.habitId }
        val relapsesByHabit = relapses.groupBy { it.habitId }

        val bars = (6 downTo 0).map { offset ->
            val dayDate = today.minusDays(offset.toLong())
            val epoch = dayDate.toEpochDay()
            val count = completionsByDay[epoch]?.map { it.habitId }?.toSet()?.size ?: 0
            val activeTotal = habits.count { it.createdEpochDay <= epoch }.coerceAtLeast(count)
            DailyBarPoint(
                epochDay = epoch,
                label = dayDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                completedCount = count,
                totalCount = activeTotal,
                isToday = epoch == todayEpoch,
                isFullSweep = activeTotal > 0 && count >= activeTotal
            )
        }

        val streakItems = habits.map { entity ->
            val hLogs = completionsByHabit[entity.id].orEmpty().map { it.epochDay }.toSet()
            val hRelapses = relapsesByHabit[entity.id].orEmpty().map { it.epochDay }.toSet()
            val current = HabitRules.calculateStreak(hLogs, todayEpoch, entity.lastRelapseEpochDay)
            val best = maxOf(entity.bestStreak, HabitRules.calculateBestStreak(hLogs, hRelapses))
            val type = runCatching { HabitType.valueOf(entity.type) }.getOrDefault(HabitType.BUILD)
            HabitBestStreakItem(
                id = entity.id,
                name = entity.name,
                emoji = entity.emoji,
                isPrivate = entity.isPrivate || type == HabitType.QUIT,
                type = type,
                currentStreak = current,
                bestStreak = best,
                showFlame = HabitRules.shouldShowFlame(current) || HabitRules.shouldShowFlame(best)
            )
        }.sortedByDescending { it.bestStreak }

        val bestQuitDays = habits
            .filter { it.type == HabitType.QUIT.name }
            .maxOfOrNull { HabitRules.cleanElapsedDuration(it.quitStartedAtMillis, nowMillis).days }
            ?: 0L

        val bestOverall = streakItems.maxOfOrNull { it.bestStreak } ?: 0
        val badges = BadgeRules.evaluateBadges(
            totalCompletions = completions.size,
            bestOverallStreak = bestOverall,
            bestQuitCleanDays = bestQuitDays,
            totalXp = progress.totalXp,
            dailySweepCount = progress.dailySweepCount
        )

        ProgressUiState(
            isLoading = false,
            totalXp = progress.totalXp,
            level = HabitRules.calculateLevel(progress.totalXp),
            totalCompletions = completions.size,
            bestOverallStreak = bestOverall,
            dailySweepCount = progress.dailySweepCount,
            privacyLockEnabled = progress.privacyLockEnabled,
            weeklyBars = bars,
            habitStreaks = streakItems,
            badges = badges
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState()
    )

    class Factory(private val repository: HabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProgressViewModel(repository) as T
        }
    }
}
