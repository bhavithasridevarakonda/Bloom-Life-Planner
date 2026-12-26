package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BloomDateUtils
import com.example.data.DoodleEvent
import com.example.data.DoodleKind
import com.example.data.FocusSession
import com.example.data.UiState
import com.example.notifications.WaterReminderSettings
import com.example.notifications.formatDurationShort
import com.example.ui.components.CompletionDoodle
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.WaterReminderCard
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomDustyPink
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomLavender
import com.example.ui.theme.BloomLavenderContainer
import com.example.ui.theme.BloomPetalTint
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomSuccessBg
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted
import kotlin.math.roundToInt

@Composable
fun FocusScreen(
    targetTotalSeconds: Int,
    remainingSeconds: Int,
    isRunning: Boolean,
    hasStarted: Boolean,
    completedEventId: Long?,
    sessionsState: UiState<List<FocusSession>>,
    waterSettings: WaterReminderSettings,
    nextWaterTriggerMs: Long,
    notificationsEnabled: Boolean,
    exactAlarmsAllowed: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSetCustomDuration: (totalSeconds: Int) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onWaterIntervalChange: (Int) -> Unit,
    onWaterStartTimeChange: (Int, Int) -> Unit,
    onWaterEndTimeChange: (Int, Int) -> Unit,
    onAddWaterGlass: () -> Unit,
    onRemoveWaterGlass: () -> Unit,
    onTestWaterReminder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEditTimerDialog by remember { mutableStateOf(false) }

    val safeTotalSeconds = targetTotalSeconds.coerceAtLeast(1)
    val progressFraction = (remainingSeconds.toFloat() / safeTotalSeconds.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "focusArc",
    )

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedTime = "%02d:%02d".format(mins, secs)

    val sliderMinutes = (targetTotalSeconds / 60f).coerceIn(1f, 120f)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_focus_blossom)
    } else {
        null
    }

    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val todayKey = BloomDateUtils.todayKey()
    val todayMinutes = sessions.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.displayMedium,
                    color = BloomTextMain,
                )
                Text(
                    text = stringResource(R.string.focus_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = BloomTextMuted,
                )
            }
        }

        if (!notificationsEnabled) {
            item {
                NotificationPermissionBanner(onEnableClick = onRequestNotifications)
            }
        }

        // Main serene timer card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                color = BloomCardSurface,
                border = BorderStroke(1.dp, BloomCardBorder),
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsyncImage(
                        model = R.drawable.img_focus_blossom,
                        contentDescription = "Pastel teacup, pink hourglass, and blooming sprout illustration",
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Editable Timer Bar (slider + quick presets + exact Edit button)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = BloomPetalTint,
                        border = BorderStroke(1.dp, BloomCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editable_timer_bar"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Set Timer",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BloomTextMain,
                                    )
                                    Text(
                                        text = if (isRunning) "Pause to edit duration" else "Slide or tap edit to customize",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BloomTextMuted,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BloomSoftPinkContainer,
                                        modifier = Modifier
                                            .clickable(enabled = !isRunning) { showEditTimerDialog = true },
                                    ) {
                                        Text(
                                            text = formatDurationShort(targetTotalSeconds),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { showEditTimerDialog = true },
                                        enabled = !isRunning,
                                        modifier = Modifier.testTag("edit_timer_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit focus timer",
                                            tint = if (isRunning) BloomTextMuted.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            Slider(
                                value = sliderMinutes,
                                onValueChange = { raw ->
                                    val minsSnapped = raw.roundToInt().coerceIn(1, 120)
                                    onSetCustomDuration(minsSnapped * 60)
                                },
                                enabled = !isRunning,
                                valueRange = 1f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = BloomSoftPinkContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("focus_timer_slider"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(15, 25, 45).forEach { minutes ->
                                    val selected = targetTotalSeconds == minutes * 60
                                    val bg by animateColorAsState(
                                        targetValue = if (selected) BloomSoftPinkContainer else BloomCardSolid,
                                        label = "durBg",
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = bg,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else BloomCardBorder,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isRunning) { onSelectDuration(minutes) }
                                            .testTag("duration_${minutes}_chip"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$minutes min",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else BloomTextMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Radial pastel countdown ring (tappable to edit when paused/idle)
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .clickable(enabled = !isRunning) { showEditTimerDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        val ringPrimary = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 14.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = BloomSoftPinkContainer.copy(alpha = 0.65f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(BloomDustyPink, ringPrimary, BloomLavender, BloomDustyPink),
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.displayLarge,
                                color = BloomTextMain,
                                modifier = Modifier.testTag("focus_countdown_text"),
                            )
                            Text(
                                text = when {
                                    completedEventId != null -> "Session complete"
                                    isRunning -> "Stay gentle & focused"
                                    hasStarted -> "Paused · tap to edit"
                                    else -> "Tap to edit time"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = BloomTextMuted,
                            )
                        }

                        if (completedEventId != null) {
                            CompletionDoodle(
                                event = DoodleEvent(completedEventId, DoodleKind.SPARKLES),
                                size = 58.dp,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                    }

                    AnimatedVisibility(visible = completedEventId != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = BloomSuccessBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.focus_complete_msg),
                                style = MaterialTheme.typography.titleSmall,
                                color = BloomSuccessFg,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { if (isRunning) onPause() else onStartOrResume() },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 52.dp)
                                .testTag("focus_start_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isRunning -> "Pause"
                                    hasStarted -> "Resume"
                                    else -> "Start Focus"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedButton(
                            onClick = onReset,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BloomCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("focus_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = BloomTextMain,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelLarge,
                                color = BloomTextMain,
                            )
                        }
                    }
                }
            }
        }

        // Water Intake Reminder Bar & Animated Tracker right below Focus timer
        item {
            WaterReminderCard(
                settings = waterSettings,
                nextTriggerAtMs = nextWaterTriggerMs,
                exactAlarmsAllowed = exactAlarmsAllowed,
                onToggleEnabled = onToggleWaterReminder,
                onIntervalChange = onWaterIntervalChange,
                onStartTimeChange = onWaterStartTimeChange,
                onEndTimeChange = onWaterEndTimeChange,
                onAddGlass = onAddWaterGlass,
                onRemoveGlass = onRemoveWaterGlass,
                onTestReminder = onTestWaterReminder,
                onOpenSettings = onOpenSettings,
            )
        }

        // Session history card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BloomCardSurface,
                border = BorderStroke(1.dp, BloomCardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Focus Sessions",
                                style = MaterialTheme.typography.titleMedium,
                                color = BloomTextMain,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BloomLavenderContainer,
                        ) {
                            Text(
                                text = "$todayMinutes min today",
                                style = MaterialTheme.typography.labelSmall,
                                color = BloomTextMain,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (sessions.isEmpty()) {
                        Text(
                            text = "Completed focus sessions will bloom here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BloomTextMuted,
                        )
                    } else {
                        sessions.take(5).forEach { session ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BloomPetalTint)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${session.durationMinutes} minute focus session",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BloomTextMain,
                                )
                                Text(
                                    text = BloomDateUtils.formatShortDate(session.dateKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BloomTextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditTimerDialog) {
        EditTimerDialog(
            initialSeconds = targetTotalSeconds,
            onDismiss = { showEditTimerDialog = false },
            onApply = { newSeconds ->
                onSetCustomDuration(newSeconds)
                showEditTimerDialog = false
            },
        )
    }
}

@Composable
private fun EditTimerDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit,
) {
    var minutesText by remember { mutableStateOf((initialSeconds / 60).toString()) }
    var secondsText by remember { mutableStateOf((initialSeconds % 60).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BloomCardSolid,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.edit_timer_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BloomTextMain,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Set any length between 10 seconds and 180 minutes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BloomTextMuted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { input ->
                            if (input.length <= 3 && input.all { it.isDigit() }) {
                                minutesText = input
                                errorText = null
                            }
                        },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = BloomCardBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_timer_minutes_input"),
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { input ->
                            if (input.length <= 2 && input.all { it.isDigit() }) {
                                secondsText = input
                                errorText = null
                            }
                        },
                        label = { Text("Seconds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = BloomCardBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_timer_seconds_input"),
                    )
                }

                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BloomErrorBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = BloomErrorFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = minutesText.toIntOrNull() ?: 0
                    val s = secondsText.toIntOrNull() ?: 0
                    when {
                        s !in 0..59 -> errorText = "Seconds must be between 0 and 59."
                        m > 180 || (m == 180 && s > 0) -> errorText = "Maximum focus time is 180 minutes."
                        m * 60 + s < 10 -> errorText = "Minimum focus time is 10 seconds."
                        else -> onApply(m * 60 + s)
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("edit_timer_apply_button"),
            ) {
                Text(stringResource(R.string.edit_timer_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = BloomTextMain)
            }
        },
    )
}
