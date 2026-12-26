package com.example.ui.screens

import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notifications.BloomAccentTheme
import com.example.notifications.WaterReminderPrefs
import com.example.notifications.WaterReminderSettings
import com.example.notifications.formatVolumeLabel
import com.example.ui.components.WaterTimeWindowButton
import com.example.ui.theme.BloomBerryRose
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomSuccessBg
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted
import com.example.ui.theme.CatGeneralBg
import com.example.ui.theme.CatGeneralFg
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.PriorityMediumBg
import com.example.ui.theme.PriorityMediumFg
import com.example.ui.theme.WaterDeepBlue
import com.example.ui.theme.WaterSoftWash
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    userEmail: String?,
    settings: WaterReminderSettings,
    nextWaterTriggerMs: Long,
    notificationsEnabled: Boolean,
    exactAlarmsAllowed: Boolean,
    onBack: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onTestWaterPing: () -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onWaterIntervalChange: (Int) -> Unit,
    onWaterStartTimeChange: (Int, Int) -> Unit,
    onWaterEndTimeChange: (Int, Int) -> Unit,
    onWaterDailyGoalChange: (Int) -> Unit,
    onWaterGlassSizeChange: (Int) -> Unit,
    onResetTodayWater: () -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onFocusSoundEnabledChange: (Boolean) -> Unit,
    onDefaultFocusMinutesChange: (Int) -> Unit,
    onGreetingNameChange: (String) -> Unit,
    onDoodlesEnabledChange: (Boolean) -> Unit,
    onAccentThemeChange: (BloomAccentTheme) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var nameDraft by remember(settings.greetingName) { mutableStateOf(settings.greetingName) }
    var showResetWaterConfirm by remember { mutableStateOf(false) }

    val goalPresets = listOf(6, 8, 10, 12)
    val glassSizes = listOf(200, 250, 300, 350, 500)
    val intervalPresets = listOf(15, 30, 45, 60, 90, 120)
    val focusPresets = listOf(15, 25, 45, 60)
    val currentFocusMins = (settings.customFocusSeconds / 60).coerceIn(1, 180)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Screen header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BloomTextMain,
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = BloomTextMain,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BloomTextMuted,
                    )
                }
            }
        }

        // 1. Notifications & Sound
        item {
            SettingsCard(
                title = "Notifications & Sound",
                icon = Icons.Outlined.NotificationsActive,
                iconTint = MaterialTheme.colorScheme.primary,
            ) {
                // Notification permission status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Notifications",
                            style = MaterialTheme.typography.titleSmall,
                            color = BloomTextMain,
                        )
                        Text(
                            text = if (notificationsEnabled) "Allowed on this device" else "Turn on to receive alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (notificationsEnabled) BloomSuccessFg else BloomErrorFg,
                        )
                    }
                    if (notificationsEnabled) {
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BloomCardBorder),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Manage", color = BloomTextMain, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = onRequestNotifications,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.enable_button), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Exact Alarm Reliability (Android 12+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AlarmOn,
                                    contentDescription = null,
                                    tint = if (exactAlarmsAllowed) BloomSuccessFg else PriorityMediumFg,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Exact Reminder Timing",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BloomTextMain,
                                )
                            }
                            Text(
                                text = if (exactAlarmsAllowed) {
                                    "Active — pings fire right on schedule"
                                } else {
                                    "Allow exact alarms so pings aren't delayed by battery saving"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = BloomTextMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (exactAlarmsAllowed) BloomSuccessBg else PriorityMediumBg,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenExactAlarmSettings)
                                .testTag("settings_exact_alarm_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = if (exactAlarmsAllowed) "Active" else "Allow",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (exactAlarmsAllowed) BloomSuccessFg else PriorityMediumFg,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))

                SettingsSwitchRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Water Ping Sound",
                    subtitle = "Play a notification chime every time a water reminder pings",
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundEnabledChange,
                    testTag = "settings_water_sound_switch",
                )

                SettingsSwitchRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Vibration",
                    subtitle = "Gentle vibration alongside reminders",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = onVibrationEnabledChange,
                    testTag = "settings_vibration_switch",
                )

                SettingsSwitchRow(
                    icon = Icons.Outlined.Timer,
                    title = "Focus Complete Sound",
                    subtitle = "Play a sound when your focus session finishes",
                    checked = settings.focusSoundEnabled,
                    onCheckedChange = onFocusSoundEnabledChange,
                    testTag = "settings_focus_sound_switch",
                )

                OutlinedButton(
                    onClick = onTestWaterPing,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, CatGeneralFg.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_test_ping_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = CatGeneralFg,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Send Test Water Ping",
                        style = MaterialTheme.typography.labelLarge,
                        color = CatGeneralFg,
                    )
                }
            }
        }

        // 2. Hydration Goals & Water Schedule
        item {
            SettingsCard(
                title = "Hydration Tracker & Schedule",
                icon = Icons.Outlined.WaterDrop,
                iconTint = WaterDeepBlue,
            ) {
                SettingsSwitchRow(
                    icon = Icons.Outlined.WaterDrop,
                    title = "Water Reminder Pings",
                    subtitle = if (settings.enabled) {
                        WaterReminderPrefs.formatNextReminderLabel(settings, nextWaterTriggerMs)
                    } else {
                        "Paused"
                    },
                    checked = settings.enabled,
                    onCheckedChange = onToggleWaterReminder,
                    testTag = "settings_water_enabled_switch",
                )

                // Daily goal stepper + quick presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Daily Water Goal",
                                style = MaterialTheme.typography.titleSmall,
                                color = BloomTextMain,
                            )
                            Text(
                                text = "${settings.dailyGoalGlasses} glasses (${formatVolumeLabel(settings.goalVolumeMl)}/day)",
                                style = MaterialTheme.typography.bodySmall,
                                color = BloomTextMuted,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = WaterSoftWash,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = settings.dailyGoalGlasses > 1) {
                                        onWaterDailyGoalChange(settings.dailyGoalGlasses - 1)
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Decrease daily goal",
                                        tint = WaterDeepBlue,
                                    )
                                }
                            }
                            Text(
                                text = "${settings.dailyGoalGlasses}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BloomTextMain,
                            )
                            Surface(
                                shape = CircleShape,
                                color = WaterSoftWash,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = settings.dailyGoalGlasses < 20) {
                                        onWaterDailyGoalChange(settings.dailyGoalGlasses + 1)
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Increase daily goal",
                                        tint = WaterDeepBlue,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        goalPresets.forEach { preset ->
                            SelectionChip(
                                label = "$preset",
                                selected = settings.dailyGoalGlasses == preset,
                                selectedBg = CatGeneralFg,
                                unselectedBg = WaterSoftWash,
                                unselectedFg = WaterDeepBlue,
                                onClick = { onWaterDailyGoalChange(preset) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))

                // Glass size selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Glass Size",
                        style = MaterialTheme.typography.titleSmall,
                        color = BloomTextMain,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        glassSizes.forEach { ml ->
                            SelectionChip(
                                label = "${ml} mL",
                                selected = settings.glassSizeMl == ml,
                                selectedBg = CatGeneralFg,
                                unselectedBg = WaterSoftWash,
                                unselectedFg = WaterDeepBlue,
                                onClick = { onWaterGlassSizeChange(ml) },
                            )
                        }
                    }
                }

                HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))

                // Interval & active window
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Reminder Interval",
                            style = MaterialTheme.typography.titleSmall,
                            color = BloomTextMain,
                        )
                        Text(
                            text = "Every ${settings.intervalMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = CatGeneralFg,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        intervalPresets.forEach { minutes ->
                            SelectionChip(
                                label = if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m",
                                selected = settings.intervalMinutes == minutes,
                                selectedBg = CatGeneralFg,
                                unselectedBg = WaterSoftWash,
                                unselectedFg = WaterDeepBlue,
                                onClick = { onWaterIntervalChange(minutes) },
                            )
                        }
                    }
                    Slider(
                        value = settings.intervalMinutes.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(15, 180)
                            if (snapped != settings.intervalMinutes) {
                                onWaterIntervalChange(snapped)
                            }
                        },
                        valueRange = 15f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = CatGeneralFg,
                            activeTrackColor = CatGeneralFg,
                            inactiveTrackColor = CatGeneralBg,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WaterTimeWindowButton(
                            label = "From",
                            timeText = settings.formattedStartTime(),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onWaterStartTimeChange(h, m) },
                                    settings.startHour,
                                    settings.startMinute,
                                    false,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        WaterTimeWindowButton(
                            label = "Until",
                            timeText = settings.formattedEndTime(),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onWaterEndTimeChange(h, m) },
                                    settings.endHour,
                                    settings.endMinute,
                                    false,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showResetWaterConfirm = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BloomCardBorder),
                    enabled = settings.glassesToday > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_water_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = if (settings.glassesToday > 0) BloomTextMain else BloomTextMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset Today's Water Count (${settings.glassesToday})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (settings.glassesToday > 0) BloomTextMain else BloomTextMuted.copy(alpha = 0.5f),
                    )
                }
            }
        }

        // 3. Focus Defaults
        item {
            SettingsCard(
                title = "Focus Timer Defaults",
                icon = Icons.Outlined.Timer,
                iconTint = MaterialTheme.colorScheme.secondary,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Default Length",
                        style = MaterialTheme.typography.titleSmall,
                        color = BloomTextMain,
                    )
                    Text(
                        text = "$currentFocusMins min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    focusPresets.forEach { mins ->
                        SelectionChip(
                            label = "${mins}m",
                            selected = currentFocusMins == mins,
                            selectedBg = MaterialTheme.colorScheme.primary,
                            unselectedBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            unselectedFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onDefaultFocusMinutesChange(mins) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Slider(
                    value = currentFocusMins.toFloat().coerceIn(1f, 120f),
                    onValueChange = { raw ->
                        val m = raw.roundToInt().coerceIn(1, 120)
                        if (m != currentFocusMins) onDefaultFocusMinutesChange(m)
                    },
                    valueRange = 1f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                )
            }
        }

        // 4. Personalize & Appearance
        item {
            SettingsCard(
                title = "Personalize",
                icon = Icons.Outlined.Palette,
                iconTint = MaterialTheme.colorScheme.primary,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Greeting Name",
                        style = MaterialTheme.typography.titleSmall,
                        color = BloomTextMain,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { if (it.length <= 24) nameDraft = it },
                            placeholder = { Text("student") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = BloomCardBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_greeting_name_input"),
                        )
                        Button(
                            onClick = { onGreetingNameChange(nameDraft) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("settings_greeting_save_button"),
                        ) {
                            Text("Save")
                        }
                    }
                }

                HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))

                SettingsSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Completion Doodles",
                    subtitle = "Show cute animated doodles when you finish a task",
                    checked = settings.doodlesEnabled,
                    onCheckedChange = onDoodlesEnabledChange,
                    testTag = "settings_doodles_switch",
                )

                HorizontalDivider(color = BloomCardBorder.copy(alpha = 0.7f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pastel Theme",
                        style = MaterialTheme.typography.titleSmall,
                        color = BloomTextMain,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BloomAccentTheme.entries.forEach { themeOption ->
                            val swatch = when (themeOption) {
                                BloomAccentTheme.BLUSH -> BloomBerryRose
                                BloomAccentTheme.LAVENDER -> LavenderPrimary
                                BloomAccentTheme.MINT -> MintPrimary
                            }
                            val selected = settings.accentTheme == themeOption
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) swatch.copy(alpha = 0.16f) else BloomCardSolid,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) swatch else BloomCardBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onAccentThemeChange(themeOption) }
                                    .testTag("settings_theme_${themeOption.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = themeOption.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BloomTextMain,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Account Card
        item {
            SettingsCard(
                title = "Account",
                icon = Icons.Outlined.PersonOutline,
                iconTint = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        val initial = userEmail?.firstOrNull()?.uppercaseChar()?.toString() ?: "B"
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Column {
                            Text(
                                text = "Signed in with Google",
                                style = MaterialTheme.typography.titleSmall,
                                color = BloomTextMain,
                            )
                            Text(
                                text = userEmail ?: "Private Bloom account",
                                style = MaterialTheme.typography.bodySmall,
                                color = BloomTextMuted,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BloomErrorFg.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = BloomErrorFg,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.sign_out),
                            style = MaterialTheme.typography.labelLarge,
                            color = BloomErrorFg,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    if (showResetWaterConfirm) {
        AlertDialog(
            onDismissRequest = { showResetWaterConfirm = false },
            containerColor = BloomCardSolid,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Reset today's water?", style = MaterialTheme.typography.titleLarge, color = BloomTextMain) },
            text = {
                Text(
                    "This clears today's ${settings.glassesToday} logged glasses and sip timestamps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BloomTextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetWaterConfirm = false
                        onResetTodayWater()
                    },
                ) {
                    Text("Reset", color = BloomErrorFg, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetWaterConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = BloomTextMain)
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BloomCardSurface,
        border = BorderStroke(1.dp, BloomCardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BloomTextMain,
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = BloomTextMain,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = BloomTextMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BloomCardSolid,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = BloomCardSolid,
                uncheckedTrackColor = BloomCardBorder,
                uncheckedBorderColor = BloomCardBorder,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SelectionChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    unselectedBg: Color,
    unselectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) selectedBg else unselectedBg,
        label = "settingsChipBg",
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) BloomCardSolid else unselectedFg,
            )
        }
    }
}
