package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BloomDateUtils
import com.example.data.BloomTask
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomLavenderContainer
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun WeekCalendar(
    weekDays: List<String>,
    selectedDateKey: String,
    tasks: List<BloomTask>,
    onSelectDate: (String) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = BloomDateUtils.todayKey()
    val monthYearLabel = BloomDateUtils.formatMonthYear(
        if (selectedDateKey in weekDays) selectedDateKey else weekDays.firstOrNull() ?: today,
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BloomCardSurface,
        border = BorderStroke(1.dp, BloomCardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthYearLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = BloomTextMain,
                    modifier = Modifier.padding(start = 6.dp),
                )
                Row {
                    IconButton(
                        onClick = onPreviousWeek,
                        modifier = Modifier.testTag("week_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous week",
                            tint = BloomTextMain,
                        )
                    }
                    IconButton(
                        onClick = onNextWeek,
                        modifier = Modifier.testTag("week_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next week",
                            tint = BloomTextMain,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                weekDays.forEach { dateKey ->
                    val isSelected = dateKey == selectedDateKey
                    val isToday = dateKey == today
                    val dayTasks = tasks.filter { it.dueDate == dateKey }
                    val hasTasks = dayTasks.isNotEmpty()
                    val allDone = hasTasks && dayTasks.all { it.completed }

                    val bgColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> BloomSoftPinkContainer
                            else -> Color.Transparent
                        },
                        label = "dayBg",
                    )
                    val textColor = when {
                        isSelected -> BloomCardSolid
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> BloomTextMain
                    }
                    val subColor = when {
                        isSelected -> BloomCardSolid.copy(alpha = 0.85f)
                        else -> BloomTextMuted
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .clickable { onSelectDate(dateKey) }
                            .padding(vertical = 8.dp)
                            .testTag("day_cell_$dateKey"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = BloomDateUtils.dayShortName(dateKey).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = BloomDateUtils.dayNumber(dateKey),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = textColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !hasTasks -> Color.Transparent
                                        isSelected -> BloomCardSolid
                                        allDone -> BloomSuccessFg
                                        else -> MaterialTheme.colorScheme.secondary
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}
