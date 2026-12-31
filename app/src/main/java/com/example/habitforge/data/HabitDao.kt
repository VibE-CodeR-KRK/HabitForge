package com.example.habitforge.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY type ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY type ASC, id ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :habitId LIMIT 1")
    suspend fun getHabitById(habitId: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    // Completion logs
    @Query("SELECT * FROM completion_logs")
    fun observeAllCompletionLogs(): Flow<List<CompletionLogEntity>>

    @Query("SELECT * FROM completion_logs")
    suspend fun getAllCompletionLogsOnce(): List<CompletionLogEntity>

    @Query("SELECT * FROM completion_logs WHERE habitId = :habitId")
    suspend fun getCompletionLogsForHabit(habitId: Long): List<CompletionLogEntity>

    @Query("SELECT COUNT(*) FROM completion_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun isCompletedOnDay(habitId: Long, epochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletionLog(log: CompletionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletionLogs(logs: List<CompletionLogEntity>)

    @Query("DELETE FROM completion_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteCompletionLog(habitId: Long, epochDay: Long)

    @Query("DELETE FROM completion_logs")
    suspend fun clearCompletionLogs()

    // Relapse logs (private, on-device only)
    @Query("SELECT * FROM relapse_logs ORDER BY relapsedAtMillis DESC")
    fun observeAllRelapseLogs(): Flow<List<RelapseLogEntity>>

    @Query("SELECT * FROM relapse_logs ORDER BY relapsedAtMillis DESC")
    suspend fun getAllRelapseLogsOnce(): List<RelapseLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelapseLog(log: RelapseLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelapseLogs(logs: List<RelapseLogEntity>)

    @Query("DELETE FROM relapse_logs")
    suspend fun clearRelapseLogs()

    // XP ledger (prevents double-awarding on uncheck/recheck while XP never decreases)
    @Query("SELECT * FROM xp_awards")
    suspend fun getAllXpAwardsOnce(): List<XpAwardEntity>

    @Query("SELECT * FROM xp_awards WHERE awardKey = :key LIMIT 1")
    suspend fun getXpAward(key: String): XpAwardEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertXpAward(award: XpAwardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpAwards(awards: List<XpAwardEntity>)

    @Query("DELETE FROM xp_awards")
    suspend fun clearXpAwards()

    // User progress & settings
    @Query("SELECT * FROM user_progress WHERE id = 1")
    fun observeUserProgress(): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE id = 1")
    suspend fun getUserProgressOnce(): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProgress(progress: UserProgressEntity)

    @Transaction
    suspend fun replaceAllFromBackup(
        habits: List<HabitEntity>,
        completions: List<CompletionLogEntity>,
        relapses: List<RelapseLogEntity>,
        xpAwards: List<XpAwardEntity>,
        userProgress: UserProgressEntity
    ) {
        clearXpAwards()
        clearRelapseLogs()
        clearCompletionLogs()
        clearHabits()
        insertHabits(habits)
        insertCompletionLogs(completions)
        insertRelapseLogs(relapses)
        insertXpAwards(xpAwards)
        upsertUserProgress(userProgress)
    }
}
