package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatArtBg
import com.example.ui.theme.CatArtFg
import com.example.ui.theme.CatBiologyBg
import com.example.ui.theme.CatBiologyFg
import com.example.ui.theme.CatEnglishBg
import com.example.ui.theme.CatEnglishFg
import com.example.ui.theme.CatGeneralBg
import com.example.ui.theme.CatGeneralFg
import com.example.ui.theme.CatMathBg
import com.example.ui.theme.CatMathFg
import com.example.ui.theme.CatPersonalBg
import com.example.ui.theme.CatPersonalFg
import com.example.ui.theme.PriorityHighBg
import com.example.ui.theme.PriorityHighFg
import com.example.ui.theme.PriorityLowBg
import com.example.ui.theme.PriorityLowFg
import com.example.ui.theme.PriorityMediumBg
import com.example.ui.theme.PriorityMediumFg
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class BloomTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val category: String = TaskCategory.GENERAL.label,
    val dueDate: String = "",
    val priority: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val taskCategory: TaskCategory
        get() = TaskCategory.fromLabel(category)

    val taskPriority: TaskPriority?
        get() = TaskPriority.fromLabel(priority)
}

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val durationMinutes: Long = 25L,
    val dateKey: String = "",
    val completed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TaskCategory(
    val label: String,
    val bgColor: Color,
    val fgColor: Color,
    val icon: ImageVector,
) {
    BIOLOGY("Biology", CatBiologyBg, CatBiologyFg, Icons.Outlined.Biotech),
    ENGLISH("English", CatEnglishBg, CatEnglishFg, Icons.Outlined.MenuBook),
    MATHEMATICS("Mathematics", CatMathBg, CatMathFg, Icons.Outlined.Calculate),
    ART("Art", CatArtBg, CatArtFg, Icons.Outlined.Palette),
    PERSONAL("Personal", CatPersonalBg, CatPersonalFg, Icons.Outlined.FavoriteBorder),
    GENERAL("General", CatGeneralBg, CatGeneralFg, Icons.Outlined.PushPin),
    OTHER("Other", CatGeneralBg, CatGeneralFg, Icons.Outlined.AutoAwesome);

    companion object {
        fun fromLabel(raw: String?): TaskCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class TaskPriority(
    val label: String,
    val bgColor: Color,
    val fgColor: Color,
) {
    LOW("Low", PriorityLowBg, PriorityLowFg),
    MEDIUM("Medium", PriorityMediumBg, PriorityMediumFg),
    HIGH("High", PriorityHighBg, PriorityHighFg);

    companion object {
        fun fromLabel(raw: String?): TaskPriority? =
            if (raw.isNullOrBlank()) null
            else entries.firstOrNull { it.label.equals(raw, ignoreCase = true) }
    }
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODO("To Do"),
    DONE("Done"),
}

enum class BloomTab(val route: String, val label: String) {
    TODAY("today", "Today"),
    PLANNER("planner", "Planner"),
    TASKS("tasks", "My Tasks"),
    FOCUS("focus", "Focus"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DoodleKind {
    FLOWER,
    STAR,
    HEART,
    CLOUD,
    SPROUT,
    BUTTERFLY,
    SPARKLES,
    DAISY,
}

data class DoodleEvent(
    val id: Long,
    val kind: DoodleKind,
)
