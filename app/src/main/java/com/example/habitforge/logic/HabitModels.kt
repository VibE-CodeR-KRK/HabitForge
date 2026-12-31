package com.example.habitforge.logic

enum class HabitType {
    BUILD,
    QUIT
}

enum class Personality(val displayName: String, val subtitle: String) {
    COACH("Coach", "Calm, disciplined, steady focus"),
    HYPE("Hype", "High energy, loud celebrations"),
    CHILL("Chill", "Relaxed, low-pressure encouragement")
}

enum class ThemeMode(val displayName: String) {
    DARK("Obsidian Dark"),
    LIGHT("Forge Light")
}

data class HabitTemplate(
    val id: String,
    val name: String,
    val emoji: String,
    val type: HabitType,
    val isPrivate: Boolean,
    val defaultReminderHour: Int,
    val defaultReminderMinute: Int,
    val description: String
)

data class CompletionResult(
    val xpGained: Int,
    val bonusXpGained: Int,
    val newTotalXp: Int,
    val previousLevel: Int,
    val newLevel: Int,
    val leveledUp: Boolean
) {
    val totalXpGained: Int get() = xpGained + bonusXpGained
}

data class RelapseResult(
    val newStreak: Int,
    val totalXpUnchanged: Int,
    val levelUnchanged: Int,
    val message: String
)

data class CleanDuration(
    val days: Long,
    val hours: Long,
    val minutes: Long
) {
    val formattedCompact: String
        get() = when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
}

data class DailyBarPoint(
    val epochDay: Long,
    val label: String,
    val completedCount: Int,
    val totalCount: Int,
    val isToday: Boolean,
    val isFullSweep: Boolean
)

enum class BadgeId {
    FIRST_SPARK,
    ON_FIRE,
    UNSTOPPABLE,
    IRON_FORGE,
    CLEAN_WEEK,
    CENTURY_XP,
    MASTER_SMITH,
    FULL_SWEEP
}

data class BadgeProgress(
    val id: BadgeId,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val isUnlocked: Boolean,
    val progressLabel: String
)
