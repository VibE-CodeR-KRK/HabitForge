package com.example.habitforge.logic

object BadgeRules {
    fun evaluateBadges(
        totalCompletions: Int,
        bestOverallStreak: Int,
        bestQuitCleanDays: Long,
        totalXp: Int,
        dailySweepCount: Int
    ): List<BadgeProgress> {
        val level = HabitRules.calculateLevel(totalXp)
        return listOf(
            BadgeProgress(
                id = BadgeId.FIRST_SPARK,
                title = "First Spark",
                description = "Complete your first habit",
                iconEmoji = "✨",
                isUnlocked = totalCompletions >= 1,
                progressLabel = "${totalCompletions.coerceAtMost(1)}/1"
            ),
            BadgeProgress(
                id = BadgeId.ON_FIRE,
                title = "On Fire",
                description = "Reach a 3-day flame streak",
                iconEmoji = "🔥",
                isUnlocked = bestOverallStreak >= 3,
                progressLabel = "${bestOverallStreak.coerceAtMost(3)}/3d"
            ),
            BadgeProgress(
                id = BadgeId.UNSTOPPABLE,
                title = "Unstoppable",
                description = "Hold a 7-day habit streak",
                iconEmoji = "⚡",
                isUnlocked = bestOverallStreak >= 7,
                progressLabel = "${bestOverallStreak.coerceAtMost(7)}/7d"
            ),
            BadgeProgress(
                id = BadgeId.IRON_FORGE,
                title = "Iron Forge",
                description = "Hold a 30-day habit streak",
                iconEmoji = "🛡️",
                isUnlocked = bestOverallStreak >= 30,
                progressLabel = "${bestOverallStreak.coerceAtMost(30)}/30d"
            ),
            BadgeProgress(
                id = BadgeId.CLEAN_WEEK,
                title = "Clean Slate",
                description = "Reach 7 clean days on a quit habit",
                iconEmoji = "🌿",
                isUnlocked = bestQuitCleanDays >= 7L,
                progressLabel = "${bestQuitCleanDays.coerceAtMost(7L)}/7d"
            ),
            BadgeProgress(
                id = BadgeId.FULL_SWEEP,
                title = "Full Sweep",
                description = "Finish all daily habits in one day",
                iconEmoji = "🏆",
                isUnlocked = dailySweepCount >= 1,
                progressLabel = "${dailySweepCount.coerceAtMost(1)}/1"
            ),
            BadgeProgress(
                id = BadgeId.CENTURY_XP,
                title = "Century XP",
                description = "Earn 100 XP (Level 2)",
                iconEmoji = "💎",
                isUnlocked = totalXp >= 100,
                progressLabel = "${totalXp.coerceAtMost(100)}/100 XP"
            ),
            BadgeProgress(
                id = BadgeId.MASTER_SMITH,
                title = "Master Smith",
                description = "Reach Level 6 (500 XP)",
                iconEmoji = "👑",
                isUnlocked = level >= 6,
                progressLabel = "${totalXp.coerceAtMost(500)}/500 XP"
            )
        )
    }
}
