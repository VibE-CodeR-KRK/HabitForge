package com.example.habitforge.logic

object HabitTemplates {
    val quitTemplates: List<HabitTemplate> = listOf(
        HabitTemplate(
            id = "quit_smoking",
            name = "Quit smoking",
            emoji = "🚭",
            type = HabitType.QUIT,
            isPrivate = true,
            defaultReminderHour = 20,
            defaultReminderMinute = 0,
            description = "Track smoke-free clean days privately"
        ),
        HabitTemplate(
            id = "quit_drinking",
            name = "Quit drinking",
            emoji = "🚫",
            type = HabitType.QUIT,
            isPrivate = true,
            defaultReminderHour = 20,
            defaultReminderMinute = 30,
            description = "Track alcohol-free clean days privately"
        ),
        HabitTemplate(
            id = "quit_junk_food",
            name = "Quit junk food",
            emoji = "🥗",
            type = HabitType.QUIT,
            isPrivate = true,
            defaultReminderHour = 19,
            defaultReminderMinute = 0,
            description = "Stay on clean fuel and track private milestones"
        ),
        HabitTemplate(
            id = "quit_doomscrolling",
            name = "Quit doomscrolling",
            emoji = "📵",
            type = HabitType.QUIT,
            isPrivate = true,
            defaultReminderHour = 21,
            defaultReminderMinute = 30,
            description = "Protect your focus and quiet late-night feeds"
        )
    )

    val buildTemplates: List<HabitTemplate> = listOf(
        HabitTemplate(
            id = "build_study",
            name = "Study",
            emoji = "📚",
            type = HabitType.BUILD,
            isPrivate = false,
            defaultReminderHour = 18,
            defaultReminderMinute = 0,
            description = "Focused study session every day"
        ),
        HabitTemplate(
            id = "build_workout",
            name = "Work out",
            emoji = "💪",
            type = HabitType.BUILD,
            isPrivate = false,
            defaultReminderHour = 7,
            defaultReminderMinute = 30,
            description = "Move your body and build strength"
        ),
        HabitTemplate(
            id = "build_read",
            name = "Read",
            emoji = "📖",
            type = HabitType.BUILD,
            isPrivate = false,
            defaultReminderHour = 21,
            defaultReminderMinute = 0,
            description = "Read a few pages to wind down sharp"
        ),
        HabitTemplate(
            id = "build_sleep",
            name = "Sleep before midnight",
            emoji = "🌙",
            type = HabitType.BUILD,
            isPrivate = false,
            defaultReminderHour = 23,
            defaultReminderMinute = 0,
            description = "Lights out before 12:00 AM"
        ),
        HabitTemplate(
            id = "build_water",
            name = "Drink water",
            emoji = "💧",
            type = HabitType.BUILD,
            isPrivate = false,
            defaultReminderHour = 10,
            defaultReminderMinute = 0,
            description = "Hit your daily hydration goal"
        )
    )

    val allTemplates: List<HabitTemplate> = buildTemplates + quitTemplates

    val customEmojiOptions: List<String> = listOf(
        "🔥", "⚡", "🎯", "🧠", "💪", "📚", "📖", "💧",
        "🌙", "🏃", "🧘", "✍️", "🎸", "🍎", "🥗", "☕",
        "🧹", "💻", "🎨", "🛡️", "🚫", "🚭", "📵", "⏰"
    )
}
