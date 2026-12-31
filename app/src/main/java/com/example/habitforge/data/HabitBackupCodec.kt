package com.example.habitforge.data

import com.example.habitforge.logic.HabitType
import com.example.habitforge.logic.Personality
import com.example.habitforge.logic.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

data class HabitforgeBackupPayload(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val habits: List<HabitEntity>,
    val completions: List<CompletionLogEntity>,
    val relapses: List<RelapseLogEntity>,
    val xpAwards: List<XpAwardEntity>,
    val userProgress: UserProgressEntity
)

object HabitBackupCodec {
    private const val CURRENT_SCHEMA_VERSION = 1

    fun encode(payload: HabitforgeBackupPayload): String {
        val root = JSONObject()
        root.put("app", "Habitforge")
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAtMillis", payload.exportedAtMillis)

        val progressObj = JSONObject().apply {
            put("totalXp", payload.userProgress.totalXp.coerceAtLeast(0))
            if (payload.userProgress.lastBonusEpochDay != null) {
                put("lastBonusEpochDay", payload.userProgress.lastBonusEpochDay)
            } else {
                put("lastBonusEpochDay", JSONObject.NULL)
            }
            put("dailySweepCount", payload.userProgress.dailySweepCount.coerceAtLeast(0))
            put("personality", payload.userProgress.personality)
            put("themeMode", payload.userProgress.themeMode)
            put("privacyLockEnabled", payload.userProgress.privacyLockEnabled)
        }
        root.put("userProgress", progressObj)

        val habitsArray = JSONArray()
        for (h in payload.habits) {
            habitsArray.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("emoji", h.emoji)
                    put("type", h.type)
                    put("isPrivate", h.isPrivate)
                    put("reminderHour", h.reminderHour)
                    put("reminderMinute", h.reminderMinute)
                    put("reminderEnabled", h.reminderEnabled)
                    put("createdEpochDay", h.createdEpochDay)
                    put("quitStartedAtMillis", h.quitStartedAtMillis)
                    if (h.lastRelapseEpochDay != null) {
                        put("lastRelapseEpochDay", h.lastRelapseEpochDay)
                    } else {
                        put("lastRelapseEpochDay", JSONObject.NULL)
                    }
                    put("bestStreak", h.bestStreak)
                }
            )
        }
        root.put("habits", habitsArray)

        val completionsArray = JSONArray()
        for (c in payload.completions) {
            completionsArray.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("habitId", c.habitId)
                    put("epochDay", c.epochDay)
                    put("completedAtMillis", c.completedAtMillis)
                }
            )
        }
        root.put("completions", completionsArray)

        val relapsesArray = JSONArray()
        for (r in payload.relapses) {
            relapsesArray.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("habitId", r.habitId)
                    put("epochDay", r.epochDay)
                    put("relapsedAtMillis", r.relapsedAtMillis)
                    put("note", r.note)
                }
            )
        }
        root.put("relapses", relapsesArray)

        val awardsArray = JSONArray()
        for (a in payload.xpAwards) {
            awardsArray.put(
                JSONObject().apply {
                    put("awardKey", a.awardKey)
                    put("amount", a.amount)
                    put("awardedAtMillis", a.awardedAtMillis)
                }
            )
        }
        root.put("xpAwards", awardsArray)

        return root.toString(2)
    }

    fun decode(rawJson: String): HabitforgeBackupPayload {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        require(appName == "Habitforge") { "Not a Habitforge backup file." }

        val version = root.optInt("schemaVersion", -1)
        require(version == CURRENT_SCHEMA_VERSION) { "Unsupported backup schema version: $version" }

        val pObj = root.getJSONObject("userProgress")
        val personalityStr = pObj.optString("personality", Personality.COACH.name)
        val safePersonality = runCatching { Personality.valueOf(personalityStr) }
            .getOrDefault(Personality.COACH).name
        val themeStr = pObj.optString("themeMode", ThemeMode.DARK.name)
        val safeTheme = runCatching { ThemeMode.valueOf(themeStr) }
            .getOrDefault(ThemeMode.DARK).name

        val progress = UserProgressEntity(
            id = 1,
            totalXp = pObj.optInt("totalXp", 0).coerceAtLeast(0),
            lastBonusEpochDay = if (pObj.isNull("lastBonusEpochDay")) null else pObj.optLong("lastBonusEpochDay"),
            dailySweepCount = pObj.optInt("dailySweepCount", 0).coerceAtLeast(0),
            personality = safePersonality,
            themeMode = safeTheme,
            privacyLockEnabled = pObj.optBoolean("privacyLockEnabled", true)
        )

        val habits = mutableListOf<HabitEntity>()
        val hArr = root.getJSONArray("habits")
        val validHabitIds = mutableSetOf<Long>()
        for (i in 0 until hArr.length()) {
            val obj = hArr.getJSONObject(i)
            val id = obj.getLong("id")
            val rawName = obj.getString("name").trim()
            require(rawName.isNotEmpty()) { "Habit name cannot be empty." }
            val typeStr = obj.optString("type", HabitType.BUILD.name)
            val safeType = runCatching { HabitType.valueOf(typeStr) }
                .getOrDefault(HabitType.BUILD).name
            val hour = obj.optInt("reminderHour", 9).coerceIn(0, 23)
            val minute = obj.optInt("reminderMinute", 0).coerceIn(0, 59)
            validHabitIds.add(id)
            habits.add(
                HabitEntity(
                    id = id,
                    name = rawName.take(80),
                    emoji = obj.optString("emoji", "🎯").take(8),
                    type = safeType,
                    isPrivate = obj.optBoolean("isPrivate", safeType == HabitType.QUIT.name),
                    reminderHour = hour,
                    reminderMinute = minute,
                    reminderEnabled = obj.optBoolean("reminderEnabled", true),
                    createdEpochDay = obj.getLong("createdEpochDay"),
                    quitStartedAtMillis = obj.optLong("quitStartedAtMillis", System.currentTimeMillis()),
                    lastRelapseEpochDay = if (obj.isNull("lastRelapseEpochDay")) null else obj.optLong("lastRelapseEpochDay"),
                    bestStreak = obj.optInt("bestStreak", 0).coerceAtLeast(0)
                )
            )
        }

        val completions = mutableListOf<CompletionLogEntity>()
        val cArr = root.optJSONArray("completions") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val obj = cArr.getJSONObject(i)
            val habitId = obj.getLong("habitId")
            if (habitId in validHabitIds) {
                completions.add(
                    CompletionLogEntity(
                        id = obj.optLong("id", 0L),
                        habitId = habitId,
                        epochDay = obj.getLong("epochDay"),
                        completedAtMillis = obj.optLong("completedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val relapses = mutableListOf<RelapseLogEntity>()
        val rArr = root.optJSONArray("relapses") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val obj = rArr.getJSONObject(i)
            val habitId = obj.getLong("habitId")
            if (habitId in validHabitIds) {
                relapses.add(
                    RelapseLogEntity(
                        id = obj.optLong("id", 0L),
                        habitId = habitId,
                        epochDay = obj.getLong("epochDay"),
                        relapsedAtMillis = obj.optLong("relapsedAtMillis", System.currentTimeMillis()),
                        note = obj.optString("note", "").take(500)
                    )
                )
            }
        }

        val awards = mutableListOf<XpAwardEntity>()
        val aArr = root.optJSONArray("xpAwards") ?: JSONArray()
        for (i in 0 until aArr.length()) {
            val obj = aArr.getJSONObject(i)
            awards.add(
                XpAwardEntity(
                    awardKey = obj.getString("awardKey"),
                    amount = obj.optInt("amount", 0).coerceAtLeast(0),
                    awardedAtMillis = obj.optLong("awardedAtMillis", System.currentTimeMillis())
                )
            )
        }

        return HabitforgeBackupPayload(
            schemaVersion = version,
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            habits = habits,
            completions = completions,
            relapses = relapses,
            xpAwards = awards,
            userProgress = progress
        )
    }
}
