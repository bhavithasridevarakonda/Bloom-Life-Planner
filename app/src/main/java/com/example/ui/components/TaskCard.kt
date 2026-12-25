package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.BloomDateUtils
import com.example.data.BloomTask
import com.example.data.DoodleEvent
import com.example.data.TaskCategory
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomDustyPink
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun TaskCard(
    task: BloomTask,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier,
    showDueDate: Boolean = false,
    showActions: Boolean = false,
    doodleEvent: DoodleEvent? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val category = task.taskCategory
    val priority = task.taskPriority
    val contentAlpha by animateFloatAsState(
        targetValue = if (task.completed) 0.68f else 1f,
        label = "taskAlpha",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.completed) 1.0f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkScale",
    )
    val checkBg by animateColorAsState(
        targetValue = if (task.completed) MaterialTheme.colorScheme.primary else BloomCardSolid,
        label = "checkBg",
    )
    val checkBorder by animateColorAsState(
        targetValue = if (task.completed) MaterialTheme.colorScheme.primary else BloomDustyPink,
        label = "checkBorder",
    )

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_card_${task.id}"),
            shape = RoundedCornerShape(22.dp),
            color = if (task.completed) BloomSoftPinkContainer.copy(alpha = 0.36f) else BloomCardSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (task.completed) BloomCardBorder.copy(alpha = 0.65f) else BloomCardBorder,
            ),
            shadowElevation = if (task.completed) 0.dp else 1.5.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = if (showActions) 4.dp else 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 48dp accessible touch target checkbox
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Checkbox,
                            onClick = onToggleComplete,
                        )
                        .testTag("task_checkbox_${task.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .scale(checkScale)
                            .clip(CircleShape)
                            .background(checkBg)
                            .border(width = 2.dp, color = checkBorder, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (task.completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Mark incomplete",
                                tint = BloomCardSolid,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(contentAlpha)
                        .clickable(enabled = onEdit != null) { onEdit?.invoke() },
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (task.completed) BloomTextMuted else BloomTextMain,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!task.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = BloomTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CategoryPill(category = category)

                        if (priority != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = priority.bgColor,
                            ) {
                                Text(
                                    text = priority.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = priority.fgColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (showDueDate && task.dueDate.isNotBlank()) {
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

                if (showActions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.testTag("edit_task_${task.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit task",
                                    tint = BloomTextMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("delete_task_${task.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete task",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating non-blocking cute completion doodle
        if (doodleEvent != null) {
            CompletionDoodle(
                event = doodleEvent,
                size = 46.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 12.dp, y = (-12).dp)
                    .zIndex(2f),
            )
        }
    }
}

@Composable
fun CategoryPill(
    category: TaskCategory,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = category.bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = category.fgColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = category.label,
                style = MaterialTheme.typography.labelSmall,
                color = category.fgColor,
            )
        }
    }
}
