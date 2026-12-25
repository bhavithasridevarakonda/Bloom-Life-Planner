package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object BloomNotifications {
    const val CHANNEL_FOCUS = "bloom_focus_channel"
    const val CHANNEL_WATER = "bloom_water_channel"

    private const val NOTIF_ID_FOCUS = 1001
    private const val NOTIF_ID_WATER = 2002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                context.getString(R.string.notif_channel_focus_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_focus_desc)
                enableVibration(true)
            }
            val waterChannel = NotificationChannel(
                CHANNEL_WATER,
                context.getString(R.string.notif_channel_water_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_water_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(focusChannel)
            manager.createNotificationChannel(waterChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showFocusCompleteNotification(context: Context, durationLabel: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_bloom)
            .setContentTitle("Focus session complete")
            .setContentText("Beautiful work on your $durationLabel session! Take a gentle stretch.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Beautiful work on your $durationLabel focus session! Take a gentle stretch and celebrate this little win."),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, NOTIF_ID_FOCUS))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_FOCUS, notification)
        }
    }

    fun showWaterReminderNotification(context: Context, isTest: Boolean = false) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val title = if (isTest) "Bloom water reminder preview" else "Time for a sip of water"
        val body = if (isTest) {
            "Your gentle hydration reminders are all set!"
        } else {
            "Pause for a moment, drink some water, and keep blooming."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_WATER)
            .setSmallIcon(R.drawable.ic_stat_bloom)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, NOTIF_ID_WATER))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_WATER, notification)
        }
    }
}
