package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSurface
import com.example.ui.theme.BloomDustyPink
import com.example.ui.theme.BloomLavender
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomSuccessBg
import com.example.ui.theme.BloomSuccessFg
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTextMuted

@Composable
fun ProgressCard(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
) {
    val percentage = if (totalCount > 0) (completedCount * 100) / totalCount else 0
    val targetFraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "progressFraction",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = BloomCardSurface,
        border = BorderStroke(1.dp, BloomCardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Daily Progress",
                        style = MaterialTheme.typography.titleMedium,
                        color = BloomTextMain,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            totalCount == 0 -> "No tasks scheduled yet"
                            completedCount == totalCount -> "All done for today!"
                            else -> "$completedCount of $totalCount tasks completed"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = BloomTextMuted,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (totalCount > 0 && completedCount == totalCount) BloomSuccessBg else BloomSoftPinkContainer)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (totalCount == 0) "—" else "$percentage%",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (totalCount > 0 && completedCount == totalCount) BloomSuccessFg else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(BloomSoftPinkContainer.copy(alpha = 0.65f)),
            ) {
                if (animatedFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(BloomDustyPink, MaterialTheme.colorScheme.primary, BloomLavender),
                                ),
                            ),
                    )
                }
            }
        }
    }
}
