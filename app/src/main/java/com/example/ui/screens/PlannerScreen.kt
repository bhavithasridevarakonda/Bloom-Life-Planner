package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloomDateUtils
import com.example.data.BloomTask
import com.example.data.DoodleEvent
import com.example.data.TaskFilter
import com.example.data.UiState
import com.example.ui.components.EmptyState
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskFilters
import com.example.ui.components.WeekCalendar
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun PlannerScreen(
    tasksState: UiState<List<BloomTask>>,
    selectedDateKey: String,
    weekDays: List<String>,
    filter: TaskFilter,
    activeDoodles: Map<String, DoodleEvent>,
    onSelectDate: (String) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToToday: () -> Unit,
    onFilterSelected: (TaskFilter) -> Unit,
    onToggleComplete: (BloomTask) -> Unit,
    onEditTask: (BloomTask) -> Unit,
    onDeleteTask: (BloomTask) -> Unit,
    onNewTaskForDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayKey = remember { BloomDateUtils.todayKey() }
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val dayTasks = remember(allTasks, selectedDateKey) {
        allTasks.filter { it.dueDate == selectedDateKey }
    }
    val completedCount = dayTasks.count { it.completed }
    val todoCount = dayTasks.size - completedCount
    val filteredTasks = remember(dayTasks, filter) {
        when (filter) {
            TaskFilter.ALL -> dayTasks
            TaskFilter.TODO -> dayTasks.filter { !it.completed }
            TaskFilter.DONE -> dayTasks.filter { it.completed }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Planner",
                    style = MaterialTheme.typography.displayMedium,
                    color = BloomTextMain,
                )
                Text(
                    text = stringResource(R.string.planner_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = BloomTextMuted,
                )
            }
        }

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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = BloomDateUtils.formatSelectedDateHeading(selectedDateKey),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BloomTextMain,
                    modifier = Modifier.weight(1f),
                )
                if (selectedDateKey != todayKey) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BloomSoftPinkContainer,
                        border = BorderStroke(1.dp, BloomCardBorder),
                    ) {
                        TextButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.testTag("jump_to_today_button"),
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }

        item {
            TaskFilters(
                selectedFilter = filter,
                allCount = dayTasks.size,
                todoCount = todoCount,
                doneCount = completedCount,
                onFilterSelected = onFilterSelected,
            )
        }

        when (tasksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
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
                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (dayTasks.isEmpty()) "A calm, open day" else "No tasks match this filter",
                            subtitle = if (dayTasks.isEmpty()) {
                                "Schedule a task for ${BloomDateUtils.formatShortDate(selectedDateKey)} to keep things organized."
                            } else {
                                "Switch back to All to see everything planned for this date."
                            },
                            actionLabel = if (dayTasks.isEmpty()) "+ Add for this day" else null,
                            onActionClick = if (dayTasks.isEmpty()) {
                                { onNewTaskForDate(selectedDateKey) }
                            } else {
                                null
                            },
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            doodleEvent = activeDoodles[task.id],
                            showActions = true,
                            onToggleComplete = { onToggleComplete(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) },
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
