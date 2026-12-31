package com.example.habitforge.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habitforge.data.RelapseLogEntity
import com.example.habitforge.logic.CleanDuration
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.HabitTemplate
import com.example.habitforge.logic.HabitType
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.PersonalityCopy
import com.example.habitforge.logic.ThemeMode
import com.example.habitforge.repository.HabitRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitCardState(
    val id: Long,
    val name: String,
    val emoji: String,
    val type: HabitType,
    val isPrivate: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val reminderEnabled: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedToday: Boolean,
    val showFlame: Boolean,
    val wasMissedReset: Boolean,
    val quitStartedAtMillis: Long,
    val cleanDuration: CleanDuration,
    val nextMilestoneDays: Long,
    val cleanMilestoneProgress: Float,
    val relapseHistory: List<RelapseLogEntity>
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val buildHabits: List<HabitCardState> = emptyList(),
    val quitHabits: List<HabitCardState> = emptyList(),
    val totalXp: Int = 0,
    val level: Int = 1,
    val xpInLevel: Int = 0,
    val levelProgress: Float = 0f,
    val doneToday: Int = 0,
    val totalToday: Int = 0,
    val allDoneBonusClaimed: Boolean = false,
    val personality: Personality = Personality.COACH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val privacyLockEnabled: Boolean = true,
    val levelUpBannerMessage: String? = null,
    val toastMessage: String? = null,
    val neutralResetBanner: String? = null
) {
    val allHabits: List<HabitCardState> get() = buildHabits + quitHabits
    val todayFraction: Float
        get() = if (totalToday == 0) 0f else doneToday.toFloat() / totalToday.toFloat()
}

private data class TransientHomeAlerts(
    val levelUpBannerMessage: String? = null,
    val toastMessage: String? = null,
    val neutralResetBanner: String? = null
)

class HomeViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val alerts = MutableStateFlow(TransientHomeAlerts())

    // Ticks every 60 seconds so quit-habit clean durations stay accurate without wasting battery
    private val clockTickMillis = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.habitsFlow,
        repository.completionLogsFlow,
        repository.relapseLogsFlow,
        repository.userProgressFlow,
        combine(alerts, clockTickMillis) { a, t -> a to t }
    ) { habits, completions, relapses, progress, (transient, nowMillis) ->
        val today = LocalDate.now().toEpochDay()
        val completionsByHabit = completions.groupBy { it.habitId }
        val relapsesByHabit = relapses.groupBy { it.habitId }

        val personality = runCatching { Personality.valueOf(progress.personality) }
            .getOrDefault(Personality.COACH)
        val themeMode = runCatching { ThemeMode.valueOf(progress.themeMode) }
            .getOrDefault(ThemeMode.DARK)

        val cards = habits.map { entity ->
            val hLogs = completionsByHabit[entity.id].orEmpty().map { it.epochDay }.toSet()
            val hRelapses = relapsesByHabit[entity.id].orEmpty()
            val streak = HabitRules.calculateStreak(
                completedEpochDays = hLogs,
                todayEpochDay = today,
                lastRelapseEpochDay = entity.lastRelapseEpochDay
            )
            val best = maxOf(
                entity.bestStreak,
                HabitRules.calculateBestStreak(hLogs, hRelapses.map { it.epochDay }.toSet())
            )
            val type = runCatching { HabitType.valueOf(entity.type) }.getOrDefault(HabitType.BUILD)
            val cleanDuration = HabitRules.cleanElapsedDuration(entity.quitStartedAtMillis, nowMillis)
            val nextMilestone = HabitRules.nextCleanMilestoneDays(cleanDuration.days)
            val milestoneProgress = HabitRules.cleanMilestoneProgress(entity.quitStartedAtMillis, nowMillis)
            HabitCardState(
                id = entity.id,
                name = entity.name,
                emoji = entity.emoji,
                type = type,
                isPrivate = entity.isPrivate || type == HabitType.QUIT,
                reminderHour = entity.reminderHour,
                reminderMinute = entity.reminderMinute,
                reminderEnabled = entity.reminderEnabled,
                currentStreak = streak,
                bestStreak = best,
                completedToday = today in hLogs,
                showFlame = HabitRules.shouldShowFlame(streak),
                wasMissedReset = HabitRules.wasStreakMissed(
                    completedEpochDays = hLogs,
                    todayEpochDay = today,
                    createdEpochDay = entity.createdEpochDay,
                    lastRelapseEpochDay = entity.lastRelapseEpochDay
                ),
                quitStartedAtMillis = entity.quitStartedAtMillis,
                cleanDuration = cleanDuration,
                nextMilestoneDays = nextMilestone,
                cleanMilestoneProgress = milestoneProgress,
                relapseHistory = hRelapses
            )
        }

        val buildCards = cards.filter { it.type == HabitType.BUILD }
        val quitCards = cards.filter { it.type == HabitType.QUIT }
        val doneCount = cards.count { it.completedToday }
        val hasMissedReset = cards.any { it.wasMissedReset }

        HomeUiState(
            isLoading = false,
            buildHabits = buildCards,
            quitHabits = quitCards,
            totalXp = progress.totalXp,
            level = HabitRules.calculateLevel(progress.totalXp),
            xpInLevel = HabitRules.xpIntoCurrentLevel(progress.totalXp),
            levelProgress = HabitRules.levelProgressFraction(progress.totalXp),
            doneToday = doneCount,
            totalToday = cards.size,
            allDoneBonusClaimed = progress.lastBonusEpochDay == today,
            personality = personality,
            themeMode = themeMode,
            privacyLockEnabled = progress.privacyLockEnabled,
            levelUpBannerMessage = transient.levelUpBannerMessage,
            toastMessage = transient.toastMessage,
            neutralResetBanner = transient.neutralResetBanner
                ?: if (hasMissedReset) HabitRules.NEUTRAL_RESET_MESSAGE else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleHabitToday(habitId: Long) {
        viewModelScope.launch {
            val outcome = repository.toggleHabitCompletedToday(habitId)
            val currentPersonality = uiState.value.personality
            if (outcome.completedNow && outcome.completionResult != null) {
                val res = outcome.completionResult
                val streak = uiState.value.allHabits
                    .firstOrNull { it.id == habitId }
                    ?.currentStreak?.plus(1) ?: 1
                val msg = if (outcome.allCompletedToday && res.bonusXpGained > 0) {
                    PersonalityCopy.allDoneMessage(currentPersonality, res.bonusXpGained)
                } else {
                    PersonalityCopy.completionMessage(currentPersonality, res.totalXpGained, streak)
                }
                alerts.update {
                    it.copy(
                        toastMessage = msg,
                        levelUpBannerMessage = if (res.leveledUp) {
                            PersonalityCopy.levelUpMessage(currentPersonality, res.newLevel)
                        } else it.levelUpBannerMessage
                    )
                }
            } else if (!outcome.completedNow) {
                alerts.update {
                    it.copy(toastMessage = "Unchecked today. XP stays intact.")
                }
            }
        }
    }

    fun addFromTemplate(template: HabitTemplate, reminderHour: Int, reminderMinute: Int) {
        viewModelScope.launch {
            repository.addHabitFromTemplate(template, reminderHour, reminderMinute)
            alerts.update { it.copy(toastMessage = "${template.emoji} ${template.name} added.") }
        }
    }

    fun addCustomHabit(
        name: String,
        emoji: String,
        type: HabitType,
        reminderHour: Int,
        reminderMinute: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCustomHabit(
                name = name,
                emoji = emoji,
                type = type,
                isPrivate = type == HabitType.QUIT,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                reminderEnabled = true
            )
            alerts.update { it.copy(toastMessage = "$emoji ${name.trim()} added.") }
        }
    }

    fun logRelapse(habitId: Long, privateNote: String) {
        viewModelScope.launch {
            val result = repository.logRelapse(habitId, privateNote)
            val support = PersonalityCopy.relapseSupportLine(uiState.value.personality)
            alerts.update {
                it.copy(
                    neutralResetBanner = result.message,
                    toastMessage = support
                )
            }
        }
    }

    fun updateReminder(habitId: Long, hour: Int, minute: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateHabitReminder(habitId, hour, minute, enabled)
            alerts.update { it.copy(toastMessage = "Reminder updated.") }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
            alerts.update { it.copy(toastMessage = "Habit removed.") }
        }
    }

    fun togglePrivacyLock() {
        val next = !uiState.value.privacyLockEnabled
        viewModelScope.launch {
            repository.setPrivacyLockEnabled(next)
        }
    }

    fun dismissLevelUpBanner() {
        alerts.update { it.copy(levelUpBannerMessage = null) }
    }

    fun clearToast() {
        alerts.update { it.copy(toastMessage = null) }
    }

    fun dismissResetBanner() {
        alerts.update { it.copy(neutralResetBanner = null) }
    }

    class Factory(private val repository: HabitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
