package com.example.notifications

import android.content.Context
import com.example.data.BloomDateUtils
import java.util.Calendar
import java.util.Locale

enum class BloomAccentTheme(val label: String) {
    BLUSH("Blush"),
    LAVENDER("Lavender"),
    MINT("Mint");

    companion object {
        fun fromName(raw: String?): BloomAccentTheme =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BLUSH
    }
}

data class WaterReminderSettings(
    val enabled: Boolean = false,
    val intervalMinutes: Int = 60,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 21,
    val endMinute: Int = 0,
    val glassesToday: Int = 0,
    val glassesDateKey: String = BloomDateUtils.todayKey(),
    val dailyGoalGlasses: Int = 8,
    val glassSizeMl: Int = 250,
    val todayDrinkTimes: List<String> = emptyList(),
    val weeklyHistory: Map<String, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val focusSoundEnabled: Boolean = true,
    val customFocusSeconds: Int = 25 * 60,
    val greetingName: String = "student",
    val doodlesEnabled: Boolean = true,
    val accentTheme: BloomAccentTheme = BloomAccentTheme.BLUSH,
) {
    val startTotalMinutes: Int get() = startHour * 60 + startMinute
    val endTotalMinutes: Int get() = endHour * 60 + endMinute

    val totalVolumeMlToday: Int get() = glassesToday * glassSizeMl
    val goalVolumeMl: Int get() = dailyGoalGlasses * glassSizeMl
    val progressFraction: Float
        get() = if (dailyGoalGlasses <= 0) 0f else (glassesToday.toFloat() / dailyGoalGlasses).coerceIn(0f, 1f)
    val goalReached: Boolean get() = glassesToday >= dailyGoalGlasses && dailyGoalGlasses > 0

    fun formattedStartTime(): String = formatClockTime(startHour, startMinute)
    fun formattedEndTime(): String = formatClockTime(endHour, endMinute)

    fun scheduleEquals(other: WaterReminderSettings): Boolean =
        enabled == other.enabled &&
            intervalMinutes == other.intervalMinutes &&
            startHour == other.startHour &&
            startMinute == other.startMinute &&
            endHour == other.endHour &&
            endMinute == other.endMinute
}

fun formatClockTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
}

fun formatHistoryTimeLabel(hhmm: String): String {
    val parts = hhmm.split(":")
    if (parts.size != 2) return hhmm
    val h = parts[0].toIntOrNull() ?: return hhmm
    val m = parts[1].toIntOrNull() ?: return hhmm
    return formatClockTime(h.coerceIn(0, 23), m.coerceIn(0, 59))
}

fun formatVolumeLabel(ml: Int): String =
    if (ml >= 1000) {
        val liters = ml / 1000f
        if (ml % 1000 == 0) {
            String.format(Locale.getDefault(), "%.0f L", liters)
        } else {
            String.format(Locale.getDefault(), "%.2f L", liters).trimEnd('0').trimEnd('.')
                .let { if (it.endsWith(" L")) it else "$it L" }
        }
    } else {
        "$ml mL"
    }

fun formatDurationShort(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(1)
    val mins = safe / 60
    val secs = safe % 60
    return if (secs == 0) "$mins min" else String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}

object WaterReminderPrefs {
    private const val PREFS_NAME = "bloom_reminders_prefs"
    private const val KEY_ENABLED = "water_enabled"
    private const val KEY_INTERVAL_MIN = "water_interval_min"
    private const val KEY_START_HOUR = "water_start_hour"
    private const val KEY_START_MIN = "water_start_min"
    private const val KEY_END_HOUR = "water_end_hour"
    private const val KEY_END_MIN = "water_end_min"
    private const val KEY_GLASSES = "water_glasses"
    private const val KEY_GLASSES_DATE = "water_glasses_date"
    private const val KEY_DAILY_GOAL = "water_daily_goal"
    private const val KEY_GLASS_SIZE_ML = "water_glass_size_ml"
    private const val KEY_TODAY_DRINK_TIMES = "water_today_drink_times"
    private const val KEY_WEEKLY_HISTORY = "water_weekly_history"
    private const val KEY_SOUND_ENABLED = "water_sound_enabled"
    private const val KEY_VIBRATION_ENABLED = "water_vibration_enabled"
    private const val KEY_FOCUS_SOUND_ENABLED = "focus_sound_enabled"
    private const val KEY_CUSTOM_FOCUS_SEC = "custom_focus_sec"
    private const val KEY_GREETING_NAME = "greeting_name"
    private const val KEY_DOODLES_ENABLED = "doodles_enabled"
    private const val KEY_ACCENT_THEME = "accent_theme"
    private const val KEY_NEXT_TRIGGER_MS = "water_next_trigger_ms"

    fun load(context: Context): WaterReminderSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = BloomDateUtils.todayKey()
        val storedDate = prefs.getString(KEY_GLASSES_DATE, today) ?: today
        val isSameDay = storedDate == today
        val glasses = if (isSameDay) prefs.getInt(KEY_GLASSES, 0).coerceAtLeast(0) else 0
        val drinkTimesRaw = if (isSameDay) prefs.getString(KEY_TODAY_DRINK_TIMES, "").orEmpty() else ""
        val drinkTimes = drinkTimesRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        val historyRaw = prefs.getString(KEY_WEEKLY_HISTORY, "").orEmpty()
        val parsedHistory = parseWeeklyHistory(historyRaw).toMutableMap()
        if (glasses > 0) {
            parsedHistory[today] = glasses
        }

        return WaterReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            intervalMinutes = prefs.getInt(KEY_INTERVAL_MIN, 60).coerceIn(15, 180),
            startHour = prefs.getInt(KEY_START_HOUR, 8).coerceIn(0, 23),
            startMinute = prefs.getInt(KEY_START_MIN, 0).coerceIn(0, 59),
            endHour = prefs.getInt(KEY_END_HOUR, 21).coerceIn(0, 23),
            endMinute = prefs.getInt(KEY_END_MIN, 0).coerceIn(0, 59),
            glassesToday = glasses,
            glassesDateKey = today,
            dailyGoalGlasses = prefs.getInt(KEY_DAILY_GOAL, 8).coerceIn(1, 20),
            glassSizeMl = prefs.getInt(KEY_GLASS_SIZE_ML, 250).coerceIn(100, 1000),
            todayDrinkTimes = drinkTimes,
            weeklyHistory = pruneHistory(parsedHistory, today),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            focusSoundEnabled = prefs.getBoolean(KEY_FOCUS_SOUND_ENABLED, true),
            customFocusSeconds = prefs.getInt(KEY_CUSTOM_FOCUS_SEC, 25 * 60).coerceIn(10, 180 * 60),
            greetingName = prefs.getString(KEY_GREETING_NAME, "student").orEmpty().ifBlank { "student" },
            doodlesEnabled = prefs.getBoolean(KEY_DOODLES_ENABLED, true),
            accentTheme = BloomAccentTheme.fromName(prefs.getString(KEY_ACCENT_THEME, BloomAccentTheme.BLUSH.name)),
        )
    }

    fun save(context: Context, settings: WaterReminderSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = settings.glassesDateKey.ifBlank { BloomDateUtils.todayKey() }
        val updatedHistory = pruneHistory(
            settings.weeklyHistory.toMutableMap().apply {
                this[today] = settings.glassesToday.coerceAtLeast(0)
            },
            today,
        )
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putInt(KEY_INTERVAL_MIN, settings.intervalMinutes.coerceIn(15, 180))
            .putInt(KEY_START_HOUR, settings.startHour.coerceIn(0, 23))
            .putInt(KEY_START_MIN, settings.startMinute.coerceIn(0, 59))
            .putInt(KEY_END_HOUR, settings.endHour.coerceIn(0, 23))
            .putInt(KEY_END_MIN, settings.endMinute.coerceIn(0, 59))
            .putInt(KEY_GLASSES, settings.glassesToday.coerceAtLeast(0))
            .putString(KEY_GLASSES_DATE, today)
            .putInt(KEY_DAILY_GOAL, settings.dailyGoalGlasses.coerceIn(1, 20))
            .putInt(KEY_GLASS_SIZE_ML, settings.glassSizeMl.coerceIn(100, 1000))
            .putString(KEY_TODAY_DRINK_TIMES, settings.todayDrinkTimes.takeLast(40).joinToString(","))
            .putString(KEY_WEEKLY_HISTORY, serializeWeeklyHistory(updatedHistory))
            .putBoolean(KEY_SOUND_ENABLED, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION_ENABLED, settings.vibrationEnabled)
            .putBoolean(KEY_FOCUS_SOUND_ENABLED, settings.focusSoundEnabled)
            .putInt(KEY_CUSTOM_FOCUS_SEC, settings.customFocusSeconds.coerceIn(10, 180 * 60))
            .putString(KEY_GREETING_NAME, settings.greetingName.trim().ifBlank { "student" }.take(24))
            .putBoolean(KEY_DOODLES_ENABLED, settings.doodlesEnabled)
            .putString(KEY_ACCENT_THEME, settings.accentTheme.name)
            .apply()
    }

    fun saveNextTriggerTime(context: Context, triggerAtMs: Long) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_NEXT_TRIGGER_MS, triggerAtMs).apply()
    }

    fun loadNextTriggerTime(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_NEXT_TRIGGER_MS, 0L)
    }

    private fun parseWeeklyHistory(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val key = parts[0].trim()
                val count = parts[1].trim().toIntOrNull()
                if (key.isNotEmpty() && count != null && count >= 0) {
                    result[key] = count
                }
            }
        }
        return result
    }

    private fun serializeWeeklyHistory(history: Map<String, Int>): String =
        history.entries.joinToString(",") { "${it.key}:${it.value}" }

    private fun pruneHistory(history: Map<String, Int>, todayKey: String): Map<String, Int> {
        val validKeys = BloomDateUtils.recentDayKeys(7, todayKey).toSet()
        return history.filterKeys { it in validKeys }
    }

    fun isWithinActiveWindow(settings: WaterReminderSettings, timeMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = settings.startTotalMinutes
        val end = settings.endTotalMinutes
        return when {
            start == end -> true // 24-hour window
            start < end -> nowMins in start..end
            else -> nowMins >= start || nowMins <= end // Overnight window
        }
    }

    /** Returns the next timestamp (epoch ms) strictly in the future inside the user's active window. */
    fun nextTriggerTimeMillis(
        settings: WaterReminderSettings,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long {
        val intervalMs = settings.intervalMinutes.coerceIn(15, 180) * 60_000L
        val candidateMs = nowMillis + intervalMs
        if (isWithinActiveWindow(settings, candidateMs)) {
            return candidateMs
        }
        // Outside active window: move to the next occurrence of startHour:startMinute
        val nextStart = Calendar.getInstance().apply {
            timeInMillis = candidateMs
            set(Calendar.HOUR_OF_DAY, settings.startHour)
            set(Calendar.MINUTE, settings.startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (nextStart.timeInMillis <= nowMillis) {
            nextStart.add(Calendar.DAY_OF_YEAR, 1)
        }
        return nextStart.timeInMillis
    }

    fun formatNextReminderLabel(settings: WaterReminderSettings, storedNextMs: Long = 0L): String {
        if (!settings.enabled) return "Off"
        val now = System.currentTimeMillis()
        val nextMs = if (storedNextMs > now) storedNextMs else nextTriggerTimeMillis(settings, now)
        val cal = Calendar.getInstance().apply { timeInMillis = nextMs }
        val todayCal = Calendar.getInstance()
        val isTomorrow = cal.get(Calendar.DAY_OF_YEAR) != todayCal.get(Calendar.DAY_OF_YEAR) ||
            cal.get(Calendar.YEAR) != todayCal.get(Calendar.YEAR)
        val clock = formatClockTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return if (isTomorrow) "Tomorrow, $clock" else "Next at $clock"
    }
}
