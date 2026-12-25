package com.example.notifications

import android.content.Context
import com.example.data.BloomDateUtils
import java.util.Calendar
import java.util.Locale

data class WaterReminderSettings(
    val enabled: Boolean = false,
    val intervalMinutes: Int = 60,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 21,
    val endMinute: Int = 0,
    val glassesToday: Int = 0,
    val glassesDateKey: String = BloomDateUtils.todayKey(),
    val customFocusSeconds: Int = 25 * 60,
) {
    val startTotalMinutes: Int get() = startHour * 60 + startMinute
    val endTotalMinutes: Int get() = endHour * 60 + endMinute

    fun formattedStartTime(): String = formatClockTime(startHour, startMinute)
    fun formattedEndTime(): String = formatClockTime(endHour, endMinute)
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
    private const val KEY_CUSTOM_FOCUS_SEC = "custom_focus_sec"

    fun load(context: Context): WaterReminderSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = BloomDateUtils.todayKey()
        val storedDate = prefs.getString(KEY_GLASSES_DATE, today) ?: today
        val glasses = if (storedDate == today) prefs.getInt(KEY_GLASSES, 0) else 0
        return WaterReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            intervalMinutes = prefs.getInt(KEY_INTERVAL_MIN, 60).coerceIn(15, 180),
            startHour = prefs.getInt(KEY_START_HOUR, 8).coerceIn(0, 23),
            startMinute = prefs.getInt(KEY_START_MIN, 0).coerceIn(0, 59),
            endHour = prefs.getInt(KEY_END_HOUR, 21).coerceIn(0, 23),
            endMinute = prefs.getInt(KEY_END_MIN, 0).coerceIn(0, 59),
            glassesToday = glasses,
            glassesDateKey = today,
            customFocusSeconds = prefs.getInt(KEY_CUSTOM_FOCUS_SEC, 25 * 60).coerceIn(60, 180 * 60),
        )
    }

    fun save(context: Context, settings: WaterReminderSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putInt(KEY_INTERVAL_MIN, settings.intervalMinutes.coerceIn(15, 180))
            .putInt(KEY_START_HOUR, settings.startHour.coerceIn(0, 23))
            .putInt(KEY_START_MIN, settings.startMinute.coerceIn(0, 59))
            .putInt(KEY_END_HOUR, settings.endHour.coerceIn(0, 23))
            .putInt(KEY_END_MIN, settings.endMinute.coerceIn(0, 59))
            .putInt(KEY_GLASSES, settings.glassesToday.coerceAtLeast(0))
            .putString(KEY_GLASSES_DATE, settings.glassesDateKey)
            .putInt(KEY_CUSTOM_FOCUS_SEC, settings.customFocusSeconds.coerceIn(60, 180 * 60))
            .apply()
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

    fun formatNextReminderLabel(settings: WaterReminderSettings): String {
        if (!settings.enabled) return "Off"
        val nextMs = nextTriggerTimeMillis(settings)
        val cal = Calendar.getInstance().apply { timeInMillis = nextMs }
        val todayCal = Calendar.getInstance()
        val isTomorrow = cal.get(Calendar.DAY_OF_YEAR) != todayCal.get(Calendar.DAY_OF_YEAR) ||
            cal.get(Calendar.YEAR) != todayCal.get(Calendar.YEAR)
        val clock = formatClockTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return if (isTomorrow) "Tomorrow, $clock" else "Next at $clock"
    }
}
