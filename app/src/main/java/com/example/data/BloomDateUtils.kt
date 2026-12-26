package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object BloomDateUtils {
    private const val DATE_KEY_PATTERN = "yyyy-MM-dd"

    private fun keyFormat(): SimpleDateFormat =
        SimpleDateFormat(DATE_KEY_PATTERN, Locale.US).apply { isLenient = false }

    fun todayKey(): String = keyFormat().format(Date())

    fun parseKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat().parse(dateKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun toKey(cal: Calendar): String = keyFormat().format(cal.time)

    fun addDays(dateKey: String, days: Int): String {
        val cal = parseKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return toKey(cal)
    }

    fun millisToKey(millis: Long): String {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = millis
        val local = Calendar.getInstance().apply {
            set(Calendar.YEAR, utc.get(Calendar.YEAR))
            set(Calendar.MONTH, utc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return toKey(local)
    }

    fun keyToUtcMillis(dateKey: String): Long {
        val local = parseKey(dateKey)
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, local.get(Calendar.YEAR))
            set(Calendar.MONTH, local.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, local.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** Returns the 7 date keys (Mon..Sun) for the week offset relative to today's week. */
    fun weekDays(weekOffset: Int): List<String> {
        val cal = parseKey(todayKey())
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, diffFromMonday + weekOffset * 7)
        return (0..6).map { offset ->
            val day = cal.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, offset)
            toKey(day)
        }
    }

    fun dayShortName(dateKey: String): String =
        SimpleDateFormat("EEE", Locale.getDefault()).format(parseKey(dateKey).time)

    fun dayNumber(dateKey: String): String =
        parseKey(dateKey).get(Calendar.DAY_OF_MONTH).toString()

    fun formatMonthYear(dateKey: String): String =
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(parseKey(dateKey).time)

    fun formatSelectedDateHeading(dateKey: String): String {
        val today = todayKey()
        val tomorrow = addDays(today, 1)
        val pretty = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(parseKey(dateKey).time)
        return when (dateKey) {
            today -> "Today · $pretty"
            tomorrow -> "Tomorrow · $pretty"
            else -> pretty
        }
    }

    fun formatShortDate(dateKey: String): String {
        val today = todayKey()
        val tomorrow = addDays(today, 1)
        return when (dateKey) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(parseKey(dateKey).time)
        }
    }

    fun currentTime24(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    fun recentDayKeys(days: Int = 7, endDateKey: String = todayKey()): List<String> =
        ((days - 1) downTo 0).map { offset -> addDays(endDateKey, -offset) }

    fun dynamicGreeting(name: String = "student"): String {
        val safeName = name.trim().ifBlank { "student" }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning, $safeName."
            in 12..16 -> "Good afternoon, $safeName."
            in 17..21 -> "Good evening, $safeName."
            else -> "Hello, $safeName."
        }
    }
}
