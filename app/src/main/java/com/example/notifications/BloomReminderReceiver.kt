package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BloomReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            BloomReminderScheduler.ACTION_WATER_REMINDER -> {
                val settings = WaterReminderPrefs.load(context)
                if (!settings.enabled) return
                if (WaterReminderPrefs.isWithinActiveWindow(settings)) {
                    BloomNotifications.showWaterReminderNotification(context)
                }
                BloomReminderScheduler.scheduleNextWaterReminder(context, settings)
            }

            BloomReminderScheduler.ACTION_FOCUS_COMPLETE -> {
                val label = intent.getStringExtra(BloomReminderScheduler.EXTRA_DURATION_LABEL) ?: "focus"
                BloomNotifications.showFocusCompleteNotification(context, label)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                BloomNotifications.ensureChannels(context)
                val settings = WaterReminderPrefs.load(context)
                if (settings.enabled) {
                    BloomReminderScheduler.scheduleNextWaterReminder(context, settings)
                }
            }
        }
    }
}
