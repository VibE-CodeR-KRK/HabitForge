package com.example.habitforge.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.habitforge.data.HabitforgeDatabase
import com.example.habitforge.logic.HabitRules
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.PersonalityCopy
import java.time.LocalDate

class HabitReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val habitId = inputData.getLong(ReminderScheduler.KEY_HABIT_ID, -1L)
        if (habitId <= 0L) return Result.success()

        val dao = HabitforgeDatabase.getInstance(applicationContext).habitDao()
        val habit = dao.getHabitById(habitId) ?: return Result.success()
        if (!habit.reminderEnabled) return Result.success()

        // Always re-schedule the next day's reminder first so tomorrow is covered
        ReminderScheduler.scheduleDailyReminder(
            context = applicationContext,
            habitId = habit.id,
            hour = habit.reminderHour,
            minute = habit.reminderMinute,
            enabled = true
        )

        val todayEpochDay = LocalDate.now().toEpochDay()
        val alreadyDoneToday = dao.isCompletedOnDay(habit.id, todayEpochDay) > 0
        if (alreadyDoneToday) {
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val progress = dao.getUserProgressOnce()
        val personality = runCatching {
            Personality.valueOf(progress?.personality ?: Personality.COACH.name)
        }.getOrDefault(Personality.COACH)
        val maskPrivate = progress?.privacyLockEnabled ?: true

        val logs = dao.getCompletionLogsForHabit(habit.id)
        val streak = HabitRules.calculateStreak(
            completedEpochDays = logs.map { it.epochDay }.toSet(),
            todayEpochDay = todayEpochDay,
            lastRelapseEpochDay = habit.lastRelapseEpochDay
        )

        ReminderScheduler.ensureNotificationChannel(applicationContext)

        val title = PersonalityCopy.reminderTitle(
            personality = personality,
            habitName = habit.name,
            isPrivate = habit.isPrivate,
            maskPrivate = maskPrivate
        )
        val body = PersonalityCopy.reminderBody(
            personality = personality,
            streak = streak,
            isPrivate = habit.isPrivate,
            maskPrivate = maskPrivate
        )

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            habit.id.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_habitforge_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVisibility(
                if (habit.isPrivate) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify((habit.id % Int.MAX_VALUE).toInt(), notification)
        }

        return Result.success()
    }
}
