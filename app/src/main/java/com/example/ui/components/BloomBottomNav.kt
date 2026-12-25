package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BloomTab
import com.example.ui.theme.BloomCardBorder
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomSoftPinkContainer
import com.example.ui.theme.BloomTextMuted

private fun BloomTab.icon(selected: Boolean): ImageVector = when (this) {
    BloomTab.TODAY -> if (selected) Icons.Filled.WbSunny else Icons.Outlined.WbSunny
    BloomTab.PLANNER -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    BloomTab.TASKS -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
    BloomTab.FOCUS -> if (selected) Icons.Filled.Timer else Icons.Outlined.Timer
}

@Composable
fun BloomBottomNavigation(
    selectedTab: BloomTab,
    onSelectTab: (BloomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .background(BloomCardSolid.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        androidx.compose.material3.HorizontalDivider(
            thickness = 1.dp,
            color = BloomCardBorder.copy(alpha = 0.7f),
        )
        NavigationBar(
            containerColor = BloomCardSolid.copy(alpha = 0.94f),
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
        BloomTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon(isSelected),
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp),
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = BloomTextMuted,
                    unselectedTextColor = BloomTextMuted,
                    indicatorColor = BloomSoftPinkContainer,
                ),
                modifier = Modifier.testTag("nav_${tab.route}"),
            )
        }
        }
    }
}

@Composable
fun BloomNavigationRail(
    selectedTab: BloomTab,
    onSelectTab: (BloomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)),
        containerColor = BloomCardSolid.copy(alpha = 0.88f),
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            BloomLogoFlower(size = 30.dp)
            Spacer(modifier = Modifier.height(12.dp))
        },
    ) {
        BloomTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon(isSelected),
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp),
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = BloomTextMuted,
                    unselectedTextColor = BloomTextMuted,
                    indicatorColor = BloomSoftPinkContainer,
                ),
                modifier = Modifier.testTag("rail_${tab.route}"),
            )
        }
    }
}
