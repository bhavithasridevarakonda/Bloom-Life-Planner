package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object BloomReminderScheduler {
    const val ACTION_WATER_REMINDER = "com.example.action.WATER_REMINDER"
    const val ACTION_FOCUS_COMPLETE = "com.example.action.FOCUS_COMPLETE"
    const val EXTRA_DURATION_LABEL = "extra_duration_label"

    private const val REQUEST_WATER = 4001
    private const val REQUEST_FOCUS = 4002

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    private fun waterPendingIntent(context: Context, flags: Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE): PendingIntent? {
        val intent = Intent(context, BloomReminderReceiver::class.java).apply {
            action = ACTION_WATER_REMINDER
        }
        return PendingIntent.getBroadcast(context, REQUEST_WATER, intent, flags)
    }

    private fun focusPendingIntent(context: Context, durationLabel: String): PendingIntent {
        val intent = Intent(context, BloomReminderReceiver::class.java).apply {
            action = ACTION_FOCUS_COMPLETE
            putExtra(EXTRA_DURATION_LABEL, durationLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_FOCUS,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Only schedules if the reminder is enabled and no future water alarm is currently pending. */
    fun ensureWaterReminderScheduled(context: Context, settings: WaterReminderSettings) {
        if (!settings.enabled) {
            cancelWaterReminder(context)
            return
        }
        val storedNext = WaterReminderPrefs.loadNextTriggerTime(context)
        val existing = waterPendingIntent(
            context,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null && storedNext > System.currentTimeMillis()) {
            return
        }
        scheduleNextWaterReminder(context, settings)
    }

    fun scheduleNextWaterReminder(context: Context, settings: WaterReminderSettings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = waterPendingIntent(context) ?: return
        alarmManager.cancel(pendingIntent)
        if (!settings.enabled) {
            WaterReminderPrefs.saveNextTriggerTime(context, 0L)
            return
        }

        val triggerAtMs = WaterReminderPrefs.nextTriggerTimeMillis(settings)
        WaterReminderPrefs.saveNextTriggerTime(context, triggerAtMs)
        scheduleAlarmBestEffort(context, alarmManager, triggerAtMs, pendingIntent)
    }

    fun cancelWaterReminder(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        waterPendingIntent(context)?.let { alarmManager.cancel(it) }
        WaterReminderPrefs.saveNextTriggerTime(context, 0L)
    }

    fun scheduleFocusCompleteAlarm(
        context: Context,
        triggerAtWallMs: Long,
        durationLabel: String,
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = focusPendingIntent(context, durationLabel)
        alarmManager.cancel(pendingIntent)
        scheduleAlarmBestEffort(context, alarmManager, triggerAtWallMs, pendingIntent)
    }

    fun cancelFocusCompleteAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(focusPendingIntent(context, ""))
    }

    private fun scheduleAlarmBestEffort(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent,
    ) {
        if (canScheduleExactAlarms(context)) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent,
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent,
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent,
            )
        }
    }
}
