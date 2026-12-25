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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloomTask
import com.example.data.DoodleEvent
import com.example.data.TaskFilter
import com.example.data.UiState
import com.example.ui.components.EmptyState
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskFilters
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomLavenderContainer
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomSuccessBg
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun MyTasksScreen(
    tasksState: UiState<List<BloomTask>>,
    filter: TaskFilter,
    activeDoodles: Map<String, DoodleEvent>,
    onFilterSelected: (TaskFilter) -> Unit,
    onToggleComplete: (BloomTask) -> Unit,
    onEditTask: (BloomTask) -> Unit,
    onDeleteTask: (BloomTask) -> Unit,
    onNewTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTasks = remember(tasksState) {
        ((tasksState as? UiState.Success)?.data.orEmpty())
            .sortedWith(compareBy({ it.dueDate }, { it.completed }, { it.title.lowercase() }))
    }
    val completedCount = allTasks.count { it.completed }
    val todoCount = allTasks.size - completedCount
    val filteredTasks = remember(allTasks, filter) {
        when (filter) {
            TaskFilter.ALL -> allTasks
            TaskFilter.TODO -> allTasks.filter { !it.completed }
            TaskFilter.DONE -> allTasks.filter { it.completed }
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
                    text = "My Tasks",
                    style = MaterialTheme.typography.displayMedium,
                    color = BloomTextMain,
                )
                Text(
                    text = stringResource(R.string.tasks_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = BloomTextMuted,
                )
            }
        }

        // All Tasks summary card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BloomCardSurface,
                border = BorderStroke(1.dp, BloomCardBorder),
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "All Tasks",
                        style = MaterialTheme.typography.titleLarge,
                        color = BloomTextMain,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryStatPill(
                            label = "Total",
                            value = allTasks.size.toString(),
                            bg = BloomLavenderContainer,
                            fg = BloomTextMain,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStatPill(
                            label = "To Do",
                            value = todoCount.toString(),
                            bg = BloomSoftPinkContainer,
                            fg = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStatPill(
                            label = "Done",
                            value = completedCount.toString(),
                            bg = BloomSuccessBg,
                            fg = BloomSuccessFg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            TaskFilters(
                selectedFilter = filter,
                allCount = allTasks.size,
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
                            title = if (allTasks.isEmpty()) {
                                stringResource(R.string.empty_tasks_title)
                            } else {
                                "Nothing in this filter yet"
                            },
                            subtitle = if (allTasks.isEmpty()) {
                                stringResource(R.string.empty_tasks_body)
                            } else {
                                "Try selecting another filter to see your tasks."
                            },
                            actionLabel = if (allTasks.isEmpty()) "+ New Task" else null,
                            onActionClick = if (allTasks.isEmpty()) onNewTask else null,
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            doodleEvent = activeDoodles[task.id],
                            showDueDate = true,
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

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = bg,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = fg,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.85f),
            )
        }
    }
}
