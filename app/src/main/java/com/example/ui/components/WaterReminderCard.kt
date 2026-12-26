package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notifications.WaterReminderPrefs
import com.example.notifications.WaterReminderSettings
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted
import com.example.ui.theme.CatGeneralBg
import com.example.ui.theme.CatGeneralFg
import com.example.ui.theme.PriorityMediumBg
import com.example.ui.theme.PriorityMediumFg
import kotlin.math.roundToInt

@Composable
fun WaterReminderCard(
    settings: WaterReminderSettings,
    nextTriggerAtMs: Long,
    exactAlarmsAllowed: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onStartTimeChange: (hour: Int, minute: Int) -> Unit,
    onEndTimeChange: (hour: Int, minute: Int) -> Unit,
    onAddGlass: () -> Unit,
    onRemoveGlass: () -> Unit,
    onTestReminder: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val nextLabel = WaterReminderPrefs.formatNextReminderLabel(settings, nextTriggerAtMs)
    val intervalPresets = listOf(15, 30, 45, 60, 90, 120)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("water_reminder_card"),
        shape = RoundedCornerShape(26.dp),
        color = CatGeneralBg.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, CatGeneralFg.copy(alpha = 0.18f)),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row with water icon + schedule summary + switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BloomCardSolid),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        tint = CatGeneralFg,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.water_reminder_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BloomTextMain,
                    )
                    Text(
                        text = if (settings.enabled) {
                            "Every ${settings.intervalMinutes} min · ${settings.formattedStartTime()} – ${settings.formattedEndTime()}"
                        } else {
                            "Off · tap switch to schedule hydration pings"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BloomTextMuted,
                    )
                }

                Switch(
                    checked = settings.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BloomCardSolid,
                        checkedTrackColor = CatGeneralFg,
                        uncheckedThumbColor = BloomCardSolid,
                        uncheckedTrackColor = CatGeneralFg.copy(alpha = 0.25f),
                        uncheckedBorderColor = CatGeneralFg.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.testTag("water_reminder_switch"),
                )
            }

            // Animated water intake progress tracker
            WaterIntakeTrackerSection(
                settings = settings,
                onAddGlass = onAddGlass,
                onRemoveGlass = onRemoveGlass,
            )

            // Prompt user if exact alarms aren't permitted yet on Android 12+ so pings arrive on time
            AnimatedVisibility(visible = settings.enabled && !exactAlarmsAllowed) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PriorityMediumBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("water_exact_alarm_hint"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = PriorityMediumFg,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tap to allow exact alarm timing in Settings so pings arrive right on time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PriorityMediumFg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Always-accessible reminder bar controls so user can pick when to get reminded
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BloomCardSolid.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, CatGeneralFg.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Remind me every",
                            style = MaterialTheme.typography.labelLarge,
                            color = BloomTextMain,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CatGeneralBg,
                        ) {
                            Text(
                                text = "${settings.intervalMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = CatGeneralFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Quick interval pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        intervalPresets.forEach { minutes ->
                            val selected = settings.intervalMinutes == minutes
                            val pillBg = animateColorAsState(
                                targetValue = if (selected) CatGeneralFg else CatGeneralBg.copy(alpha = 0.7f),
                                label = "waterIntervalBg",
                            ).value
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = pillBg,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onIntervalChange(minutes) }
                                    .testTag("water_interval_${minutes}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = if (minutes >= 60 && minutes % 60 == 0) {
                                            "${minutes / 60}h"
                                        } else {
                                            "${minutes}m"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) BloomCardSolid else CatGeneralFg,
                                    )
                                }
                            }
                        }
                    }

                    // Smooth custom interval slider (15..180 min in 5-min steps)
                    Slider(
                        value = settings.intervalMinutes.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(15, 180)
                            if (snapped != settings.intervalMinutes) {
                                onIntervalChange(snapped)
                            }
                        },
                        valueRange = 15f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = CatGeneralFg,
                            activeTrackColor = CatGeneralFg,
                            inactiveTrackColor = CatGeneralBg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("water_interval_slider"),
                    )

                    // Active time window pickers ("when to get reminded")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WaterTimeWindowButton(
                            label = "From",
                            timeText = settings.formattedStartTime(),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onStartTimeChange(h, m) },
                                    settings.startHour,
                                    settings.startMinute,
                                    false,
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("water_start_time_button"),
                        )
                        WaterTimeWindowButton(
                            label = "Until",
                            timeText = settings.formattedEndTime(),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onEndTimeChange(h, m) },
                                    settings.endHour,
                                    settings.endMinute,
                                    false,
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("water_end_time_button"),
                        )
                    }
                }
            }

            // Bottom strip: next scheduled ping + sound badge + Test Ping button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = CatGeneralFg,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (settings.soundEnabled) "Sound ping ON" else "Silent mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = CatGeneralFg,
                        )
                    }
                    Text(
                        text = if (settings.enabled) nextLabel else "Switch on for scheduled pings",
                        style = MaterialTheme.typography.bodySmall,
                        color = BloomTextMuted,
                    )
                }

                OutlinedButton(
                    onClick = onTestReminder,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, CatGeneralFg.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("water_test_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = "Send test water reminder",
                        tint = CatGeneralFg,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.water_reminder_test_ping),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatGeneralFg,
                    )
                }
            }
        }
    }
}

@Composable
fun WaterTimeWindowButton(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CatGeneralBg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, BloomCardBorder.copy(alpha = 0.8f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = CatGeneralFg,
                modifier = Modifier.size(16.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = BloomTextMuted,
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleSmall,
                    color = BloomTextMain,
                )
            }
        }
    }
}
