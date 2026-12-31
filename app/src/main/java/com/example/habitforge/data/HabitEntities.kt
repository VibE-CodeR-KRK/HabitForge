package com.example.habitforge.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.habitforge.logic.HabitType
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.ThemeMode

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val emoji: String,
    val type: String = HabitType.BUILD.name,
    val isPrivate: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val reminderEnabled: Boolean = true,
    val createdEpochDay: Long,
    val quitStartedAtMillis: Long,
    val lastRelapseEpochDay: Long? = null,
    val bestStreak: Int = 0
)

@Entity(
    tableName = "completion_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class CompletionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val completedAtMillis: Long
)

@Entity(
    tableName = "relapse_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId"])]
)
data class RelapseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val relapsedAtMillis: Long,
    val note: String = ""
)

@Entity(tableName = "xp_awards")
data class XpAwardEntity(
    @PrimaryKey val awardKey: String,
    val amount: Int,
    val awardedAtMillis: Long
)

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val lastBonusEpochDay: Long? = null,
    val dailySweepCount: Int = 0,
    val personality: String = Personality.COACH.name,
    val themeMode: String = ThemeMode.DARK.name,
    val privacyLockEnabled: Boolean = true
)
