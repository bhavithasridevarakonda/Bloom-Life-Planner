package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object BloomReminderScheduler {
    const val ACTION_WATER_REMINDER = "com.example.action.WATER_REMINDER"
    const val ACTION_FOCUS_COMPLETE = "com.example.action.FOCUS_COMPLETE"
    const val EXTRA_DURATION_LABEL = "extra_duration_label"

    private const val REQUEST_WATER = 4001
    private const val REQUEST_FOCUS = 4002

    private fun waterPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BloomReminderReceiver::class.java).apply {
            action = ACTION_WATER_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_WATER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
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

    fun scheduleNextWaterReminder(context: Context, settings: WaterReminderSettings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = waterPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        if (!settings.enabled) return

        val triggerAtMs = WaterReminderPrefs.nextTriggerTimeMillis(settings)
        // Use inexact Doze-friendly alarm (no restricted exact-alarm permission needed).
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent,
        )
    }

    fun cancelWaterReminder(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(waterPendingIntent(context))
    }

    fun scheduleFocusCompleteAlarm(
        context: Context,
        triggerAtWallMs: Long,
        durationLabel: String,
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = focusPendingIntent(context, durationLabel)
        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtWallMs,
            pendingIntent,
        )
    }

    fun cancelFocusCompleteAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(focusPendingIntent(context, ""))
    }
}
