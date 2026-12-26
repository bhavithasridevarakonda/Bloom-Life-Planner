package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BloomDateUtils
import com.example.notifications.WaterReminderSettings
import com.example.notifications.formatHistoryTimeLabel
import com.example.notifications.formatVolumeLabel
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomSuccessBg
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted
import com.example.ui.theme.CatGeneralBg
import com.example.ui.theme.CatGeneralFg
import com.example.ui.theme.DoodleGold
import com.example.ui.theme.WaterDeepBlue
import com.example.ui.theme.WaterLightAqua
import com.example.ui.theme.WaterMidBlue
import com.example.ui.theme.WaterSoftWash
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaterIntakeTrackerSection(
    settings: WaterReminderSettings,
    onAddGlass: () -> Unit,
    onRemoveGlass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        scale == 0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = settings.progressFraction,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
        },
        label = "waterProgress",
    )

    // Brief celebration bounce when the user logs a glass
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(settings.glassesToday) {
        if (!reducedMotion && settings.glassesToday > 0) {
            popScale.snapTo(1.07f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val percentage = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val remaining = (settings.dailyGoalGlasses - settings.glassesToday).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BloomCardSolid.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, WaterMidBlue.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("water_intake_tracker"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top row: animated liquid vessel + live progress stats + +/- quick stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AnimatedWaterVessel(
                    progress = animatedProgress,
                    goalReached = settings.goalReached,
                    reducedMotion = reducedMotion,
                    percentage = percentage,
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .clip(CircleShape)
                        .clickable(onClick = onAddGlass),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${settings.glassesToday} / ${settings.dailyGoalGlasses}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BloomTextMain,
                        )
                        Text(
                            text = "glasses",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BloomTextMuted,
                        )
                    }

                    Text(
                        text = "${formatVolumeLabel(settings.totalVolumeMlToday)} of ${formatVolumeLabel(settings.goalVolumeMl)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WaterDeepBlue,
                    )

                    if (settings.goalReached) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BloomSuccessBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = BloomSuccessFg,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Daily goal bloomed!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BloomSuccessFg,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "$remaining more glass${if (remaining == 1) "" else "es"} to reach your goal",
                            style = MaterialTheme.typography.bodySmall,
                            color = BloomTextMuted,
                        )
                    }

                    // Stepper controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WaterSoftWash,
                            border = BorderStroke(1.dp, WaterMidBlue.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = settings.glassesToday > 0, onClick = onRemoveGlass)
                                .testTag("water_remove_glass_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Undo one glass",
                                    tint = if (settings.glassesToday > 0) WaterDeepBlue else BloomTextMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (settings.goalReached) BloomSuccessFg else CatGeneralFg,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onAddGlass)
                                .testTag("water_add_glass_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Log one glass of water",
                                    tint = BloomCardSolid,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "1 glass",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BloomCardSolid,
                                )
                            }
                        }
                    }
                }
            }

            // Smoothly growing gradient progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(WaterSoftWash),
                ) {
                    val barBrush = Brush.horizontalGradient(
                        colors = if (settings.goalReached) {
                            listOf(WaterMidBlue, BloomSuccessFg)
                        } else {
                            listOf(WaterLightAqua, WaterMidBlue, WaterDeepBlue)
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(barBrush),
                    )
                }

                // Individual animated droplets when goal <= 12
                if (settings.dailyGoalGlasses <= 12) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(settings.dailyGoalGlasses) { index ->
                            val filled = index < settings.glassesToday
                            val dropletScale by animateFloatAsState(
                                targetValue = if (filled) 1f else 0.85f,
                                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                                label = "dropletScale$index",
                            )
                            Icon(
                                imageVector = if (filled) Icons.Rounded.WaterDrop else Icons.Outlined.WaterDrop,
                                contentDescription = null,
                                tint = if (filled) WaterMidBlue else WaterMidBlue.copy(alpha = 0.28f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = dropletScale
                                        scaleY = dropletScale
                                    },
                            )
                        }
                    }
                }
            }

            // Today's growing sip timestamps
            AnimatedVisibility(visible = settings.todayDrinkTimes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Today's log (${settings.todayDrinkTimes.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = BloomTextMuted,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        settings.todayDrinkTimes.reversed().forEach { hhmm ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WaterSoftWash,
                            ) {
                                Text(
                                    text = formatHistoryTimeLabel(hhmm),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaterDeepBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Growing 7-day hydration mini chart
            WeeklyWaterMiniChart(
                settings = settings,
                reducedMotion = reducedMotion,
            )
        }
    }
}

@Composable
private fun AnimatedWaterVessel(
    progress: Float,
    goalReached: Boolean,
    reducedMotion: Boolean,
    percentage: Int,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "waterWaves")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )
    val bubbleDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bubbleDrift",
    )

    val phase = if (reducedMotion) 0f else wavePhase
    val drift = if (reducedMotion) 0.5f else bubbleDrift

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 3.dp.toPx()
            val radius = (minOf(w, h) / 2f) - strokePx

            // Soft circular background glass
            drawCircle(
                color = WaterSoftWash,
                radius = radius,
                center = center,
            )

            val circlePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = center.x - radius,
                        top = center.y - radius,
                        right = center.x + radius,
                        bottom = center.y + radius,
                    ),
                )
            }

            val clamped = progress.coerceIn(0f, 1f)
            if (clamped > 0.01f) {
                clipPath(circlePath) {
                    val waterTopY = (center.y + radius) - (radius * 2f * clamped)
                    val amplitude = (if (clamped >= 0.98f) 2f else 5.dp.toPx())

                    // Back wave (lighter aqua)
                    val backWave = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, waterTopY)
                        var x = 0f
                        while (x <= w + 4f) {
                            val rel = x / w
                            val y = waterTopY + sin(rel * 2f * PI.toFloat() + phase + 1.4f) * (amplitude * 0.85f)
                            lineTo(x, y)
                            x += 4f
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        path = backWave,
                        color = WaterLightAqua.copy(alpha = 0.72f),
                    )

                    // Front wave (gradient blue)
                    val frontWave = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, waterTopY)
                        var x = 0f
                        while (x <= w + 4f) {
                            val rel = x / w
                            val y = waterTopY + sin(rel * 2f * PI.toFloat() + phase) * amplitude
                            lineTo(x, y)
                            x += 4f
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        path = frontWave,
                        brush = Brush.verticalGradient(
                            colors = if (goalReached) {
                                listOf(WaterMidBlue.copy(alpha = 0.9f), BloomSuccessFg.copy(alpha = 0.88f))
                            } else {
                                listOf(WaterMidBlue.copy(alpha = 0.88f), WaterDeepBlue.copy(alpha = 0.92f))
                            },
                            startY = waterTopY,
                            endY = center.y + radius,
                        ),
                    )

                    // Gentle rising bubbles inside liquid
                    val bubbleCount = if (goalReached) 4 else 3
                    for (i in 0 until bubbleCount) {
                        val offsetFraction = (drift + i * 0.31f) % 1f
                        val bx = center.x + ((i - 1.2f) * radius * 0.35f) + sin(phase + i) * 2.dp.toPx()
                        val by = (center.y + radius) - offsetFraction * (radius * 2f * clamped * 0.9f)
                        if (by > waterTopY + 3.dp.toPx()) {
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - offsetFraction) * 0.55f),
                                radius = (2.2f + (i % 2) * 1.1f).dp.toPx(),
                                center = Offset(bx, by),
                            )
                        }
                    }
                }
            }

            // Crisp outer glass ring
            drawCircle(
                color = if (goalReached) BloomSuccessFg.copy(alpha = 0.65f) else WaterMidBlue.copy(alpha = 0.45f),
                radius = radius,
                center = center,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            // Subtle specular highlight arc on top-left
            drawArc(
                color = Color.White.copy(alpha = 0.7f),
                startAngle = 200f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(center.x - radius + 6.dp.toPx(), center.y - radius + 6.dp.toPx()),
                size = Size((radius - 6.dp.toPx()) * 2f, (radius - 6.dp.toPx()) * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (percentage >= 52) Color.White else WaterDeepBlue,
            )
            Text(
                text = if (goalReached) "Goal!" else "today",
                style = MaterialTheme.typography.labelSmall,
                color = if (percentage >= 45) Color.White.copy(alpha = 0.92f) else BloomTextMuted,
            )
        }
    }
}

@Composable
private fun WeeklyWaterMiniChart(
    settings: WaterReminderSettings,
    reducedMotion: Boolean,
) {
    val todayKey = remember { BloomDateUtils.todayKey() }
    val days = remember(todayKey) { BloomDateUtils.recentDayKeys(7, todayKey) }
    val goal = settings.dailyGoalGlasses.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "7-day hydration growth",
                style = MaterialTheme.typography.labelSmall,
                color = BloomTextMuted,
            )
            if (settings.goalReached) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = DoodleGold,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { dayKey ->
                val isToday = dayKey == todayKey
                val count = if (isToday) settings.glassesToday else (settings.weeklyHistory[dayKey] ?: 0)
                val targetRatio = (count.toFloat() / goal).coerceIn(0f, 1f)
                val barFraction by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)
                    },
                    label = "dayBar$dayKey",
                )
                val shortDay = remember(dayKey) { BloomDateUtils.dayShortName(dayKey).take(1) }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = if (count > 0) count.toString() else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) WaterDeepBlue else BloomTextMuted,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(WaterSoftWash),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barH = (size.height * barFraction).coerceAtLeast(if (count > 0) 4.dp.toPx() else 0f)
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = when {
                                        count >= goal -> BloomSuccessFg
                                        isToday -> WaterMidBlue
                                        else -> WaterLightAqua
                                    },
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH),
                                    cornerRadius = CornerRadius(size.width / 2f, size.width / 2f),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = shortDay,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (isToday) WaterDeepBlue else BloomTextMuted,
                    )
                }
            }
        }
    }
}
