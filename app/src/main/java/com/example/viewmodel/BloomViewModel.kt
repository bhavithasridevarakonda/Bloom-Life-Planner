package com.example.viewmodel

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BloomDateUtils
import com.example.data.BloomRepository
import com.example.data.BloomTab
import com.example.data.BloomTask
import com.example.data.DoodleEvent
import com.example.data.DoodleKind
import com.example.data.FocusSession
import com.example.data.TaskCategory
import com.example.data.TaskFilter
import com.example.data.TaskPriority
import com.example.data.UiState
import com.example.notifications.BloomAccentTheme
import com.example.notifications.WaterReminderSettings
import com.example.notifications.formatDurationShort
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

class BloomViewModel(
    private val repository: BloomRepository,
    val currentUserId: String,
    initialWaterSettings: WaterReminderSettings = WaterReminderSettings(),
    private val onPersistWaterSettings: (updated: WaterReminderSettings, rescheduleAlarm: Boolean) -> Unit = { _, _ -> },
    private val onFocusAlarmSchedule: (triggerAtWallMs: Long, durationLabel: String) -> Unit = { _, _ -> },
    private val onFocusAlarmCancel: () -> Unit = {},
    private val onFocusCompletedNotify: (durationLabel: String) -> Unit = {},
) : ViewModel() {

    val tasksState: StateFlow<UiState<List<BloomTask>>> =
        repository.observeTasks(currentUserId)
            .map<List<BloomTask>, UiState<List<BloomTask>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing tasks", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Couldn't load your tasks right now."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val focusSessionsState: StateFlow<UiState<List<FocusSession>>> =
        repository.observeFocusSessions(currentUserId)
            .map<List<FocusSession>, UiState<List<FocusSession>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing focus sessions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Couldn't load focus history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _selectedTab = MutableStateFlow(BloomTab.TODAY)
    val selectedTab: StateFlow<BloomTab> = _selectedTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(BloomDateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _weekOffset = MutableStateFlow(0)
    val weekOffset: StateFlow<Int> = _weekOffset.asStateFlow()

    private val _todayFilter = MutableStateFlow(TaskFilter.ALL)
    val todayFilter: StateFlow<TaskFilter> = _todayFilter.asStateFlow()

    private val _plannerFilter = MutableStateFlow(TaskFilter.ALL)
    val plannerFilter: StateFlow<TaskFilter> = _plannerFilter.asStateFlow()

    private val _allTasksFilter = MutableStateFlow(TaskFilter.ALL)
    val allTasksFilter: StateFlow<TaskFilter> = _allTasksFilter.asStateFlow()

    private val _showTaskForm = MutableStateFlow(false)
    val showTaskForm: StateFlow<Boolean> = _showTaskForm.asStateFlow()

    private val _editingTask = MutableStateFlow<BloomTask?>(null)
    val editingTask: StateFlow<BloomTask?> = _editingTask.asStateFlow()

    private val _defaultFormDateKey = MutableStateFlow(BloomDateUtils.todayKey())
    val defaultFormDateKey: StateFlow<String> = _defaultFormDateKey.asStateFlow()

    private val _isSavingTask = MutableStateFlow(false)
    val isSavingTask: StateFlow<Boolean> = _isSavingTask.asStateFlow()

    private val _taskFormError = MutableStateFlow<String?>(null)
    val taskFormError: StateFlow<String?> = _taskFormError.asStateFlow()

    private val _deleteCandidate = MutableStateFlow<BloomTask?>(null)
    val deleteCandidate: StateFlow<BloomTask?> = _deleteCandidate.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Active completion doodle overlays keyed by task ID (only added on user toggle -> completed)
    private val _activeDoodles = MutableStateFlow<Map<String, DoodleEvent>>(emptyMap())
    val activeDoodles: StateFlow<Map<String, DoodleEvent>> = _activeDoodles.asStateFlow()
    private var lastDoodleKind: DoodleKind? = null
    private var doodleSeq: Long = 0L
    private var completionCountForCheer: Int = 0

    // Water reminder & custom focus prefs
    private val _waterSettings = MutableStateFlow(initialWaterSettings)
    val waterSettings: StateFlow<WaterReminderSettings> = _waterSettings.asStateFlow()

    // Drift-proof focus timer state (editable down to minutes & seconds)
    private val initialFocusSeconds = initialWaterSettings.customFocusSeconds.coerceIn(60, 180 * 60)
    private val _focusTargetTotalSeconds = MutableStateFlow(initialFocusSeconds)
    val focusTargetTotalSeconds: StateFlow<Int> = _focusTargetTotalSeconds.asStateFlow()

    private val _focusRemainingSeconds = MutableStateFlow(initialFocusSeconds)
    val focusRemainingSeconds: StateFlow<Int> = _focusRemainingSeconds.asStateFlow()

    private val _focusIsRunning = MutableStateFlow(false)
    val focusIsRunning: StateFlow<Boolean> = _focusIsRunning.asStateFlow()

    private val _focusHasStarted = MutableStateFlow(false)
    val focusHasStarted: StateFlow<Boolean> = _focusHasStarted.asStateFlow()

    private val _focusCompletedEvent = MutableStateFlow<Long?>(null)
    val focusCompletedEvent: StateFlow<Long?> = _focusCompletedEvent.asStateFlow()

    private var timerJob: Job? = null
    private var targetEndRealtimeMs: Long = 0L

    fun selectTab(tab: BloomTab) {
        _showSettings.value = false
        _selectedTab.value = tab
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftWeek(delta: Int) {
        _weekOffset.value += delta
    }

    fun jumpToToday() {
        _weekOffset.value = 0
        _selectedDateKey.value = BloomDateUtils.todayKey()
    }

    fun setTodayFilter(filter: TaskFilter) {
        _todayFilter.value = filter
    }

    fun setPlannerFilter(filter: TaskFilter) {
        _plannerFilter.value = filter
    }

    fun setAllTasksFilter(filter: TaskFilter) {
        _allTasksFilter.value = filter
    }

    fun openNewTaskForm(defaultDateKey: String = _selectedDateKey.value) {
        _editingTask.value = null
        _defaultFormDateKey.value = defaultDateKey
        _taskFormError.value = null
        _showTaskForm.value = true
    }

    fun openEditTaskForm(task: BloomTask) {
        _editingTask.value = task
        _defaultFormDateKey.value = task.dueDate
        _taskFormError.value = null
        _showTaskForm.value = true
    }

    fun closeTaskForm() {
        if (!_isSavingTask.value) {
            _showTaskForm.value = false
            _editingTask.value = null
            _taskFormError.value = null
        }
    }

    fun saveTask(
        title: String,
        description: String?,
        category: TaskCategory,
        dueDate: String,
        priority: TaskPriority?,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            _taskFormError.value = "Please give your task a title."
            return
        }
        if (trimmed.length > 120) {
            _taskFormError.value = "Keep the title under 120 characters."
            return
        }
        if (!description.isNullOrBlank() && description.trim().length > 500) {
            _taskFormError.value = "Description must be 500 characters or fewer."
            return
        }
        val existing = _editingTask.value
        _isSavingTask.value = true
        _taskFormError.value = null
        viewModelScope.launch {
            val result = if (existing == null) {
                repository.addTask(
                    userId = currentUserId,
                    title = trimmed,
                    description = description,
                    category = category,
                    dueDate = dueDate,
                    priority = priority,
                )
            } else {
                repository.updateTask(
                    userId = currentUserId,
                    taskId = existing.id,
                    title = trimmed,
                    description = description,
                    category = category,
                    dueDate = dueDate,
                    priority = priority,
                    completed = existing.completed,
                )
            }
            _isSavingTask.value = false
            result
                .onSuccess {
                    _showTaskForm.value = false
                    _editingTask.value = null
                    _selectedDateKey.value = dueDate
                    _toastMessage.value = if (existing == null) {
                        "Task added to your Bloom planner!"
                    } else {
                        "Task updated."
                    }
                }
                .onFailure { err ->
                    _taskFormError.value = err.localizedMessage ?: "Could not save task. Please try again."
                }
        }
    }

    fun toggleTaskCompletion(task: BloomTask) {
        val newCompleted = !task.completed
        if (newCompleted) {
            if (_waterSettings.value.doodlesEnabled) {
                triggerCompletionDoodle(task.id)
            }
            completionCountForCheer += 1
            if (completionCountForCheer == 1 || completionCountForCheer % 2 == 1) {
                _toastMessage.value = ENCOURAGING_MESSAGES.random()
            }
        } else {
            _activeDoodles.value = _activeDoodles.value - task.id
        }
        viewModelScope.launch {
            val result = repository.toggleTaskCompletion(currentUserId, task.id, newCompleted)
            result.onFailure { err ->
                _activeDoodles.value = _activeDoodles.value - task.id
                _toastMessage.value = err.localizedMessage ?: "Couldn't update task right now."
            }
        }
    }

    private fun triggerCompletionDoodle(taskId: String) {
        val candidates = DoodleKind.entries.filter { it != lastDoodleKind }
        val chosen = candidates[Random.nextInt(candidates.size)]
        lastDoodleKind = chosen
        val eventId = ++doodleSeq
        _activeDoodles.value = _activeDoodles.value + (taskId to DoodleEvent(eventId, chosen))
        viewModelScope.launch {
            delay(1650L)
            val current = _activeDoodles.value[taskId]
            if (current?.id == eventId) {
                _activeDoodles.value = _activeDoodles.value - taskId
            }
        }
    }

    fun requestDeleteTask(task: BloomTask) {
        _deleteCandidate.value = task
    }

    fun cancelDeleteTask() {
        _deleteCandidate.value = null
    }

    fun confirmDeleteTask() {
        val candidate = _deleteCandidate.value ?: return
        _deleteCandidate.value = null
        viewModelScope.launch {
            repository.deleteTask(currentUserId, candidate.id)
                .onSuccess {
                    _toastMessage.value = "Task removed."
                }
                .onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "Couldn't delete task."
                }
        }
    }

    fun consumeToastMessage() {
        _toastMessage.value = null
    }

    // --- Water reminder & app customization settings ---

    fun setWaterReminderEnabled(enabled: Boolean) {
        updateWaterSettings { it.copy(enabled = enabled) }
    }

    fun setWaterReminderInterval(intervalMinutes: Int) {
        updateWaterSettings { it.copy(intervalMinutes = intervalMinutes.coerceIn(15, 180)) }
    }

    fun setWaterReminderStartTime(hour: Int, minute: Int) {
        updateWaterSettings { it.copy(startHour = hour.coerceIn(0, 23), startMinute = minute.coerceIn(0, 59)) }
    }

    fun setWaterReminderEndTime(hour: Int, minute: Int) {
        updateWaterSettings { it.copy(endHour = hour.coerceIn(0, 23), endMinute = minute.coerceIn(0, 59)) }
    }

    fun setWaterDailyGoal(glasses: Int) {
        updateWaterSettings { it.copy(dailyGoalGlasses = glasses.coerceIn(1, 20)) }
    }

    fun setWaterGlassSizeMl(ml: Int) {
        updateWaterSettings { it.copy(glassSizeMl = ml.coerceIn(100, 1000)) }
    }

    fun setWaterSoundEnabled(enabled: Boolean) {
        updateWaterSettings { it.copy(soundEnabled = enabled) }
    }

    fun setWaterVibrationEnabled(enabled: Boolean) {
        updateWaterSettings { it.copy(vibrationEnabled = enabled) }
    }

    fun setFocusSoundEnabled(enabled: Boolean) {
        updateWaterSettings { it.copy(focusSoundEnabled = enabled) }
    }

    fun setGreetingName(name: String) {
        val cleaned = name.trim().ifBlank { "student" }.take(24)
        updateWaterSettings { it.copy(greetingName = cleaned) }
        _toastMessage.value = "Greeting updated to $cleaned."
    }

    fun setDoodlesEnabled(enabled: Boolean) {
        updateWaterSettings { it.copy(doodlesEnabled = enabled) }
    }

    fun setAccentTheme(theme: BloomAccentTheme) {
        updateWaterSettings { it.copy(accentTheme = theme) }
    }

    fun incrementWaterGlass() {
        val today = BloomDateUtils.todayKey()
        val nowTime = BloomDateUtils.currentTime24()
        val previousGoalReached = _waterSettings.value.let {
            it.glassesDateKey == today && it.goalReached
        }
        updateWaterSettings { current ->
            val isSameDay = current.glassesDateKey == today
            val baseCount = if (isSameDay) current.glassesToday else 0
            val baseTimes = if (isSameDay) current.todayDrinkTimes else emptyList()
            val newCount = baseCount + 1
            val updatedHistory = current.weeklyHistory.toMutableMap().apply {
                this[today] = newCount
            }
            current.copy(
                glassesToday = newCount,
                glassesDateKey = today,
                todayDrinkTimes = (baseTimes + nowTime).takeLast(40),
                weeklyHistory = updatedHistory,
            )
        }
        val current = _waterSettings.value
        _toastMessage.value = if (!previousGoalReached && current.goalReached) {
            "Daily water goal bloomed! ${current.glassesToday}/${current.dailyGoalGlasses} glasses!"
        } else {
            "Hydration check! ${current.glassesToday}/${current.dailyGoalGlasses} glasses today."
        }
    }

    fun decrementWaterGlass() {
        val today = BloomDateUtils.todayKey()
        updateWaterSettings { current ->
            val isSameDay = current.glassesDateKey == today
            val baseCount = if (isSameDay) current.glassesToday else 0
            if (baseCount <= 0) return@updateWaterSettings current
            val baseTimes = if (isSameDay) current.todayDrinkTimes else emptyList()
            val newCount = (baseCount - 1).coerceAtLeast(0)
            val updatedHistory = current.weeklyHistory.toMutableMap().apply {
                this[today] = newCount
            }
            current.copy(
                glassesToday = newCount,
                glassesDateKey = today,
                todayDrinkTimes = if (baseTimes.isNotEmpty()) baseTimes.dropLast(1) else emptyList(),
                weeklyHistory = updatedHistory,
            )
        }
    }

    fun resetTodayWater() {
        val today = BloomDateUtils.todayKey()
        updateWaterSettings { current ->
            val updatedHistory = current.weeklyHistory.toMutableMap().apply {
                this[today] = 0
            }
            current.copy(
                glassesToday = 0,
                glassesDateKey = today,
                todayDrinkTimes = emptyList(),
                weeklyHistory = updatedHistory,
            )
        }
        _toastMessage.value = "Today's water count reset."
    }

    private fun updateWaterSettings(transform: (WaterReminderSettings) -> WaterReminderSettings) {
        val previous = _waterSettings.value
        val updated = transform(previous)
        _waterSettings.value = updated
        // Only reschedule the AlarmManager timer when schedule-affecting fields change!
        val reschedule = !previous.scheduleEquals(updated)
        onPersistWaterSettings(updated, reschedule)
    }

    // --- Focus Timer (editable down to minutes & seconds, drift-proof) ---

    fun selectFocusDuration(minutes: Int) {
        setCustomFocusDuration(totalSeconds = minutes.coerceIn(1, 180) * 60)
    }

    fun setCustomFocusDuration(totalSeconds: Int) {
        if (_focusIsRunning.value) return
        val clamped = totalSeconds.coerceIn(10, 180 * 60)
        _focusTargetTotalSeconds.value = clamped
        _focusRemainingSeconds.value = clamped
        _focusHasStarted.value = false
        _focusCompletedEvent.value = null
        onFocusAlarmCancel()
        val updated = _waterSettings.value.copy(customFocusSeconds = clamped)
        _waterSettings.value = updated
        onPersistWaterSettings(updated, false)
    }

    fun startOrResumeFocus() {
        if (_focusIsRunning.value) return
        if (_focusRemainingSeconds.value <= 0) {
            _focusRemainingSeconds.value = _focusTargetTotalSeconds.value
        }
        _focusCompletedEvent.value = null
        _focusHasStarted.value = true
        _focusIsRunning.value = true
        val remainingMs = _focusRemainingSeconds.value * 1000L
        targetEndRealtimeMs = SystemClock.elapsedRealtime() + remainingMs
        val durationLabel = formatDurationShort(_focusTargetTotalSeconds.value)
        onFocusAlarmSchedule(System.currentTimeMillis() + remainingMs, durationLabel)

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusIsRunning.value) {
                val leftMs = targetEndRealtimeMs - SystemClock.elapsedRealtime()
                val leftSec = ((leftMs + 999L) / 1000L).coerceAtLeast(0L).toInt()
                _focusRemainingSeconds.value = leftSec
                if (leftSec <= 0) {
                    _focusIsRunning.value = false
                    _focusHasStarted.value = false
                    val finishedSeconds = _focusTargetTotalSeconds.value
                    val finishedMinutes = (finishedSeconds / 60f).roundToInt().coerceIn(1, 180)
                    onFocusAlarmCancel()
                    onFocusCompletedNotify(formatDurationShort(finishedSeconds))
                    _focusCompletedEvent.value = System.currentTimeMillis()
                    _toastMessage.value = "Beautiful work! You made time for yourself."
                    repository.recordFocusSession(
                        userId = currentUserId,
                        durationMinutes = finishedMinutes,
                        dateKey = BloomDateUtils.todayKey(),
                    )
                    break
                }
                delay(250L)
            }
        }
    }

    fun pauseFocus() {
        if (!_focusIsRunning.value) return
        val leftMs = targetEndRealtimeMs - SystemClock.elapsedRealtime()
        _focusRemainingSeconds.value = ((leftMs + 999L) / 1000L).coerceAtLeast(0L).toInt()
        _focusIsRunning.value = false
        timerJob?.cancel()
        onFocusAlarmCancel()
    }

    fun resetFocus() {
        timerJob?.cancel()
        onFocusAlarmCancel()
        _focusIsRunning.value = false
        _focusHasStarted.value = false
        _focusRemainingSeconds.value = _focusTargetTotalSeconds.value
        _focusCompletedEvent.value = null
    }

    fun dismissFocusCompleted() {
        _focusCompletedEvent.value = null
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val TAG = "BloomViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        val ENCOURAGING_MESSAGES = listOf(
            "Yay! One little win!",
            "Look at you blooming!",
            "Another task down!",
            "You're doing amazing!",
            "Little steps, big progress!",
        )
    }
}
