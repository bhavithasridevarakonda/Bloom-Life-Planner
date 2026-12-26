package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object BloomNotifications {
    // Versioned channel IDs so devices that cached older IMPORTANCE_DEFAULT channels receive sound-enabled HIGH alerts.
    const val CHANNEL_FOCUS_SOUND = "bloom_focus_sound_v2"
    const val CHANNEL_FOCUS_SILENT = "bloom_focus_silent_v2"
    const val CHANNEL_WATER_SOUND = "bloom_water_sound_v2"
    const val CHANNEL_WATER_VIBRATE = "bloom_water_vibrate_v2"
    const val CHANNEL_WATER_SILENT = "bloom_water_silent_v2"

    private const val NOTIF_ID_FOCUS = 1001
    private const val NOTIF_ID_WATER = 2002

    private val WATER_VIBRATION_PATTERN = longArrayOf(0L, 220L, 140L, 220L)
    private val FOCUS_VIBRATION_PATTERN = longArrayOf(0L, 280L, 160L, 280L)

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val soundAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val focusSoundChannel = NotificationChannel(
                CHANNEL_FOCUS_SOUND,
                context.getString(R.string.notif_channel_focus_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_focus_desc)
                setSound(defaultSoundUri, soundAttrs)
                enableVibration(true)
                vibrationPattern = FOCUS_VIBRATION_PATTERN
                enableLights(true)
            }

            val focusSilentChannel = NotificationChannel(
                CHANNEL_FOCUS_SILENT,
                "${context.getString(R.string.notif_channel_focus_name)} (Silent)",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_focus_desc)
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = FOCUS_VIBRATION_PATTERN
            }

            val waterSoundChannel = NotificationChannel(
                CHANNEL_WATER_SOUND,
                context.getString(R.string.notif_channel_water_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_water_desc)
                setSound(defaultSoundUri, soundAttrs)
                enableVibration(true)
                vibrationPattern = WATER_VIBRATION_PATTERN
                enableLights(true)
            }

            val waterVibrateChannel = NotificationChannel(
                CHANNEL_WATER_VIBRATE,
                "${context.getString(R.string.notif_channel_water_name)} (Vibrate)",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_water_desc)
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = WATER_VIBRATION_PATTERN
            }

            val waterSilentChannel = NotificationChannel(
                CHANNEL_WATER_SILENT,
                "${context.getString(R.string.notif_channel_water_name)} (Silent)",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_water_desc)
                setSound(null, null)
                enableVibration(false)
            }

            manager.createNotificationChannel(focusSoundChannel)
            manager.createNotificationChannel(focusSilentChannel)
            manager.createNotificationChannel(waterSoundChannel)
            manager.createNotificationChannel(waterVibrateChannel)
            manager.createNotificationChannel(waterSilentChannel)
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
        val settings = WaterReminderPrefs.load(context)
        val channelId = if (settings.focusSoundEnabled) CHANNEL_FOCUS_SOUND else CHANNEL_FOCUS_SILENT
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_bloom)
            .setContentTitle("Focus session complete")
            .setContentText("Beautiful work on your $durationLabel session! Take a gentle stretch.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Beautiful work on your $durationLabel focus session! Take a gentle stretch and celebrate this little win."),
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (settings.focusSoundEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, NOTIF_ID_FOCUS))

        if (settings.focusSoundEnabled) {
            builder.setSound(defaultSoundUri)
            if (settings.vibrationEnabled) {
                builder.setVibrate(FOCUS_VIBRATION_PATTERN)
            }
        } else if (settings.vibrationEnabled) {
            builder.setVibrate(FOCUS_VIBRATION_PATTERN)
        }

        val notifManager = NotificationManagerCompat.from(context)
        runCatching {
            // Cancel before re-posting so Android always triggers a fresh ping sound and banner.
            notifManager.cancel(NOTIF_ID_FOCUS)
            notifManager.notify(NOTIF_ID_FOCUS, builder.build())
        }
    }

    fun showWaterReminderNotification(context: Context, isTest: Boolean = false) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val settings = WaterReminderPrefs.load(context)
        val channelId = when {
            settings.soundEnabled -> CHANNEL_WATER_SOUND
            settings.vibrationEnabled -> CHANNEL_WATER_VIBRATE
            else -> CHANNEL_WATER_SILENT
        }
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val progressLine = if (settings.goalReached) {
            "Daily goal reached (${settings.glassesToday}/${settings.dailyGoalGlasses} glasses)! Keep glowing with a sip."
        } else {
            "Progress: ${settings.glassesToday}/${settings.dailyGoalGlasses} glasses (${formatVolumeLabel(settings.totalVolumeMlToday)}) today."
        }

        val title = if (isTest) "Bloom water ping test" else "Time for a sip of water"
        val body = if (isTest) {
            "Sound ping is working! $progressLine"
        } else {
            "Pause for a refreshing sip. $progressLine"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_bloom)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(
                if (settings.soundEnabled || settings.vibrationEnabled) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, NOTIF_ID_WATER))

        if (settings.soundEnabled) {
            builder.setSound(defaultSoundUri)
        }
        if (settings.vibrationEnabled) {
            builder.setVibrate(WATER_VIBRATION_PATTERN)
        }

        val notifManager = NotificationManagerCompat.from(context)
        runCatching {
            // Cancel before re-posting so every ping rings with sound and pops up reliably.
            notifManager.cancel(NOTIF_ID_WATER)
            notifManager.notify(NOTIF_ID_WATER, builder.build())
        }
    }
}
