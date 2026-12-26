package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BloomDateUtils
import com.example.data.BloomTask
import com.example.data.DoodleEvent
import com.example.data.TaskFilter
import com.example.data.UiState
import com.example.notifications.WaterReminderSettings
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyState
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.ProgressCard
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskFilters
import com.example.ui.components.WaterReminderCard
import com.example.ui.components.WeekCalendar
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomLavenderContainer
import com.example.ui.theme.BloomPetalTint
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun TodayScreen(
    tasksState: UiState<List<BloomTask>>,
    selectedDateKey: String,
    weekDays: List<String>,
    filter: TaskFilter,
    activeDoodles: Map<String, DoodleEvent>,
    waterSettings: WaterReminderSettings,
    nextWaterTriggerMs: Long,
    notificationsEnabled: Boolean,
    exactAlarmsAllowed: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onWaterIntervalChange: (Int) -> Unit,
    onWaterStartTimeChange: (Int, Int) -> Unit,
    onWaterEndTimeChange: (Int, Int) -> Unit,
    onAddWaterGlass: () -> Unit,
    onRemoveWaterGlass: () -> Unit,
    onTestWaterReminder: () -> Unit,
    onSelectDate: (String) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onFilterSelected: (TaskFilter) -> Unit,
    onToggleComplete: (BloomTask) -> Unit,
    onEditTask: (BloomTask) -> Unit,
    onOpenPlanner: () -> Unit,
    onViewAllTasks: () -> Unit,
    onNewTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = remember(waterSettings.greetingName) {
        BloomDateUtils.dynamicGreeting(waterSettings.greetingName)
    }
    val todayKey = remember { BloomDateUtils.todayKey() }
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()

    val selectedDayTasks = remember(allTasks, selectedDateKey) {
        allTasks.filter { it.dueDate == selectedDateKey }
    }
    val completedDayCount = selectedDayTasks.count { it.completed }
    val todoDayCount = selectedDayTasks.size - completedDayCount
    val filteredDayTasks = remember(selectedDayTasks, filter) {
        when (filter) {
            TaskFilter.ALL -> selectedDayTasks
            TaskFilter.TODO -> selectedDayTasks.filter { !it.completed }
            TaskFilter.DONE -> selectedDayTasks.filter { it.completed }
        }
    }
    val upcomingTasks = remember(allTasks, todayKey) {
        allTasks
            .filter { !it.completed && it.dueDate > todayKey }
            .sortedBy { it.dueDate }
            .take(5)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Welcome card
        item {
            WelcomeStudyCard(
                greeting = greeting,
                onOpenPlanner = onOpenPlanner,
            )
        }

        if (!notificationsEnabled) {
            item {
                NotificationPermissionBanner(onEnableClick = onRequestNotifications)
            }
        }

        // Week at a glance
        item {
            WeekCalendar(
                weekDays = weekDays,
                selectedDateKey = selectedDateKey,
                tasks = allTasks,
                onSelectDate = onSelectDate,
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek,
            )
        }

        // Dynamic Daily Progress
        item {
            ProgressCard(
                completedCount = completedDayCount,
                totalCount = selectedDayTasks.size,
            )
        }

        // Water Intake Reminder Bar & Animated Tracker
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

        // Section Header + Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (selectedDateKey == todayKey) "Today's Tasks" else BloomDateUtils.formatSelectedDateHeading(selectedDateKey),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BloomTextMain,
                )
                TaskFilters(
                    selectedFilter = filter,
                    allCount = selectedDayTasks.size,
                    todoCount = todoDayCount,
                    doneCount = completedDayCount,
                    onFilterSelected = onFilterSelected,
                )
            }
        }

        when (tasksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = BloomErrorBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = tasksState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BloomErrorFg,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredDayTasks.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (selectedDayTasks.isEmpty()) {
                                stringResource(R.string.empty_day_title)
                            } else {
                                "No matching tasks here"
                            },
                            subtitle = if (selectedDayTasks.isEmpty()) {
                                stringResource(R.string.empty_day_body)
                            } else {
                                "Try switching filters to view the rest of your day."
                            },
                            actionLabel = if (selectedDayTasks.isEmpty()) "+ Add Task" else null,
                            onActionClick = if (selectedDayTasks.isEmpty()) onNewTask else null,
                        )
                    }
                } else {
                    items(filteredDayTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            doodleEvent = activeDoodles[task.id],
                            onToggleComplete = { onToggleComplete(task) },
                            onEdit = { onEditTask(task) },
                        )
                    }
                }
            }
        }

        // Coming Up section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            UpcomingTasksCard(
                upcomingTasks = upcomingTasks,
                onViewAll = onViewAllTasks,
                onTaskClick = onEditTask,
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WelcomeStudyCard(
    greeting: String,
    onOpenPlanner: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_welcome_study)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, BloomCardBorder),
        shadowElevation = 3.dp,
        color = BloomCardSolid,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(BloomPetalTint, BloomLavenderContainer.copy(alpha = 0.55f), BloomCardSolid),
                    ),
                )
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1.25f)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BloomSoftPinkContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineLarge,
                        color = BloomTextMain,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.welcome_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BloomTextMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenPlanner,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_planner_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.open_planner),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                AsyncImage(
                    model = R.drawable.img_welcome_study,
                    contentDescription = "Pastel books, flowers, and stationery illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier
                        .weight(0.85f)
                        .size(118.dp)
                        .clip(RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun UpcomingTasksCard(
    upcomingTasks: List<BloomTask>,
    onViewAll: () -> Unit,
    onTaskClick: (BloomTask) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BloomCardSurface,
        border = BorderStroke(1.dp, BloomCardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Coming Up",
                    style = MaterialTheme.typography.titleLarge,
                    color = BloomTextMain,
                )
                TextButton(
                    onClick = onViewAll,
                    modifier = Modifier.testTag("view_all_tasks_button"),
                ) {
                    Text(
                        text = stringResource(R.string.view_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (upcomingTasks.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No upcoming tasks scheduled after today. Enjoy the calm!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BloomTextMuted,
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    upcomingTasks.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(BloomPetalTint)
                                .clickable { onTaskClick(task) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BloomTextMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CategoryPill(category = task.taskCategory)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            tint = BloomTextMuted,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = BloomDateUtils.formatShortDate(task.dueDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BloomTextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
