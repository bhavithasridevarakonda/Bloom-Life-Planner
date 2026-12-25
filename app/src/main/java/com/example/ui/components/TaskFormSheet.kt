package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloomDateUtils
import com.example.data.BloomTask
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomCreamBg
import com.example.ui.theme.BloomErrorBg
import com.example.ui.theme.BloomErrorFg
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormSheet(
    editingTask: BloomTask?,
    defaultDateKey: String,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String?,
        category: TaskCategory,
        dueDate: String,
        priority: TaskPriority?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var description by remember(editingTask) { mutableStateOf(editingTask?.description ?: "") }
    var category by remember(editingTask) {
        mutableStateOf(editingTask?.taskCategory ?: TaskCategory.BIOLOGY)
    }
    var dueDate by remember(editingTask, defaultDateKey) {
        mutableStateOf(editingTask?.dueDate?.ifBlank { defaultDateKey } ?: defaultDateKey)
    }
    var priority by remember(editingTask) { mutableStateOf(editingTask?.taskPriority) }
    var showDatePicker by remember { mutableStateOf(false) }

    val todayKey = remember { BloomDateUtils.todayKey() }
    val tomorrowKey = remember { BloomDateUtils.addDays(todayKey, 1) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BloomCreamBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = if (editingTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineMedium,
                color = BloomTextMain,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Small steps make every study day bloom.",
                style = MaterialTheme.typography.bodyMedium,
                color = BloomTextMuted,
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BloomErrorBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = BloomErrorFg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Task title *") },
                placeholder = { Text("e.g., Review biology flashcards") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = BloomCardBorder,
                    focusedContainerColor = BloomCardSolid,
                    unfocusedContainerColor = BloomCardSolid,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Subject / Category",
                style = MaterialTheme.typography.labelLarge,
                color = BloomTextMain,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val formCategories = listOf(
                    TaskCategory.BIOLOGY,
                    TaskCategory.ENGLISH,
                    TaskCategory.MATHEMATICS,
                    TaskCategory.ART,
                    TaskCategory.PERSONAL,
                    TaskCategory.OTHER,
                )
                formCategories.forEach { option ->
                    val selected = option == category
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) option.bgColor else BloomCardSolid,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) option.fgColor.copy(alpha = 0.65f) else BloomCardBorder,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { category = option }
                            .testTag("cat_chip_${option.label.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = option.fgColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) option.fgColor else BloomTextMain,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Due Date *",
                style = MaterialTheme.typography.labelLarge,
                color = BloomTextMain,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BloomCardSolid,
                    border = BorderStroke(1.dp, BloomCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { showDatePicker = true }
                        .testTag("task_due_date_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Choose due date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = BloomDateUtils.formatSelectedDateHeading(dueDate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BloomTextMain,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickDateChip(label = "Today", selected = dueDate == todayKey) { dueDate = todayKey }
                QuickDateChip(label = "Tomorrow", selected = dueDate == tomorrowKey) { dueDate = tomorrowKey }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Pages to read, links, or gentle reminders...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = BloomCardBorder,
                    focusedContainerColor = BloomCardSolid,
                    unfocusedContainerColor = BloomCardSolid,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Priority (optional)",
                style = MaterialTheme.typography.labelLarge,
                color = BloomTextMain,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (priority == null) BloomSoftPinkContainer else BloomCardSolid,
                    border = BorderStroke(1.dp, if (priority == null) MaterialTheme.colorScheme.primary else BloomCardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { priority = null },
                ) {
                    Text(
                        text = "None",
                        style = MaterialTheme.typography.labelMedium,
                        color = BloomTextMain,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
                TaskPriority.entries.forEach { level ->
                    val selected = priority == level
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) level.bgColor else BloomCardSolid,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) level.fgColor.copy(alpha = 0.7f) else BloomCardBorder,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { priority = level },
                    ) {
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) level.fgColor else BloomTextMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BloomCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_task_button"),
                ) {
                    Text(text = stringResource(R.string.cancel), color = BloomTextMain)
                }
                Button(
                    onClick = { onSave(title, description.ifBlank { null }, category, dueDate, priority) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("save_task_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = BloomCardSolid,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (editingTask == null) stringResource(R.string.save_task) else "Update Task",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = BloomDateUtils.keyToUtcMillis(dueDate),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDate = BloomDateUtils.millisToKey(millis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) BloomSoftPinkContainer else BloomCardSolid,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else BloomCardBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else BloomTextMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}
