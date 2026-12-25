package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.TaskFilter
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun TaskFilters(
    selectedFilter: TaskFilter,
    allCount: Int,
    todoCount: Int,
    doneCount: Int,
    onFilterSelected: (TaskFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TaskFilter.entries.forEach { filter ->
            val isSelected = filter == selectedFilter
            val count = when (filter) {
                TaskFilter.ALL -> allCount
                TaskFilter.TODO -> todoCount
                TaskFilter.DONE -> doneCount
            }
            val bg by animateColorAsState(
                targetValue = if (isSelected) BloomSoftPinkContainer else BloomCardSolid.copy(alpha = 0.8f),
                label = "filterBg",
            )
            val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else BloomCardBorder
            val fgColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else BloomTextMuted

            Surface(
                shape = RoundedCornerShape(50),
                color = bg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onFilterSelected(filter) }
                    .testTag("filter_${filter.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) BloomTextMain else fgColor,
                    )
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                    )
                }
            }
        }
    }
}
