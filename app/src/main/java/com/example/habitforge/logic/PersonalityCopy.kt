package com.example.habitforge.logic

object PersonalityCopy {
    fun reminderTitle(personality: Personality, habitName: String, isPrivate: Boolean, maskPrivate: Boolean): String {
        val visibleName = if (isPrivate && maskPrivate) "Private habit" else habitName
        return when (personality) {
            Personality.COACH -> "Daily check-in: $visibleName"
            Personality.HYPE -> "Time to level up: $visibleName!"
            Personality.CHILL -> "Gentle nudge: $visibleName"
        }
    }

    fun reminderBody(personality: Personality, streak: Int, isPrivate: Boolean, maskPrivate: Boolean): String {
        val streakSuffix = if (streak >= HabitRules.FLAME_STREAK_THRESHOLD) " ($streak-day streak alive)" else ""
        val target = if (isPrivate && maskPrivate) "your private goal" else "today's rep"
        return when (personality) {
            Personality.COACH -> "Lock in $target for +${HabitRules.XP_PER_COMPLETION} XP$streakSuffix."
            Personality.HYPE -> "Keep the forge blazing! Knock out $target for +${HabitRules.XP_PER_COMPLETION} XP$streakSuffix."
            Personality.CHILL -> "Whenever you're ready, check off $target for +${HabitRules.XP_PER_COMPLETION} XP$streakSuffix."
        }
    }

    fun completionMessage(personality: Personality, xpGained: Int, streak: Int): String {
        val xpPart = if (xpGained > 0) "+$xpGained XP" else "Checked in"
        val streakPart = if (streak >= HabitRules.FLAME_STREAK_THRESHOLD) " • $streak-day flame!" else ""
        return when (personality) {
            Personality.COACH -> "$xpPart logged. Solid execution$streakPart"
            Personality.HYPE -> "$xpPart! You are unstoppable$streakPart"
            Personality.CHILL -> "$xpPart. Nice and steady$streakPart"
        }
    }

    fun allDoneMessage(personality: Personality, bonusXp: Int): String {
        val bonusText = if (bonusXp > 0) " (+$bonusXp bonus XP)" else ""
        return when (personality) {
            Personality.COACH -> "Full sweep completed.$bonusText"
            Personality.HYPE -> "PERFECT DAY! Every habit crushed$bonusText"
            Personality.CHILL -> "Everything done for today. Take it easy$bonusText"
        }
    }

    fun levelUpMessage(personality: Personality, newLevel: Int): String {
        return when (personality) {
            Personality.COACH -> "Level $newLevel reached. Discipline compounds."
            Personality.HYPE -> "BOOM! Welcome to Level $newLevel!"
            Personality.CHILL -> "Level $newLevel unlocked. Smooth progress."
        }
    }

    fun relapseSupportLine(personality: Personality): String {
        return when (personality) {
            Personality.COACH -> "${HabitRules.NEUTRAL_RESET_MESSAGE} Your XP and level remain intact. Reset and keep moving."
            Personality.HYPE -> "${HabitRules.NEUTRAL_RESET_MESSAGE} Setbacks don't erase your XP or level. Back in the ring!"
            Personality.CHILL -> "${HabitRules.NEUTRAL_RESET_MESSAGE} No shame, no lost XP. Breathe and start fresh."
        }
    }

    fun previewLine(personality: Personality): String {
        return when (personality) {
            Personality.COACH -> "\"+10 XP logged. Solid execution.\""
            Personality.HYPE -> "\"BOOM! Welcome to Level 2!\""
            Personality.CHILL -> "\"Nice and steady. Take it easy.\""
        }
    }
}
