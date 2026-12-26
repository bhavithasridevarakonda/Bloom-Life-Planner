package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromBloom
import com.example.data.BloomDateUtils
import com.example.data.BloomRepository
import com.example.data.BloomTab
import com.example.notifications.BloomAccentTheme
import com.example.notifications.BloomNotifications
import com.example.notifications.BloomReminderScheduler
import com.example.notifications.WaterReminderPrefs
import com.example.ui.components.BloomBottomNavigation
import com.example.ui.components.BloomHeader
import com.example.ui.components.BloomNavigationRail
import com.example.ui.components.TaskFormSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.MyTasksScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.BloomCardSolid
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.BloomTheme
import com.example.ui.theme.bloomBackgroundColors
import com.example.viewmodel.BloomViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BloomNotifications.ensureChannels(this)
        setContent {
            BloomAppRoot()
        }
    }
}

@Composable
private fun BloomAppRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var currentTheme by remember {
        mutableStateOf(WaterReminderPrefs.load(context).accentTheme)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    BloomTheme(accentTheme = currentTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            key(user.uid) {
                BloomAuthenticatedApp(
                    currentUserId = user.uid,
                    userEmail = user.email,
                    onAccentThemeChanged = { currentTheme = it },
                )
            }
        }
    }
}

@Composable
private fun BloomAuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    onAccentThemeChanged: (BloomAccentTheme) -> Unit,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var notificationsEnabled by remember {
        mutableStateOf(BloomNotifications.hasNotificationPermission(appContext))
    }
    var exactAlarmsAllowed by remember {
        mutableStateOf(BloomReminderScheduler.canScheduleExactAlarms(appContext))
    }
    var nextWaterTriggerMs by remember {
        mutableLongStateOf(WaterReminderPrefs.loadNextTriggerTime(appContext))
    }

    val viewModel: BloomViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val initialWater = WaterReminderPrefs.load(app)
                BloomViewModel(
                    repository = BloomRepository(db),
                    currentUserId = currentUserId,
                    initialWaterSettings = initialWater,
                    onPersistWaterSettings = { updated, rescheduleAlarm ->
                        WaterReminderPrefs.save(app, updated)
                        if (rescheduleAlarm) {
                            if (updated.enabled) {
                                BloomReminderScheduler.scheduleNextWaterReminder(app, updated)
                            } else {
                                BloomReminderScheduler.cancelWaterReminder(app)
                            }
                            nextWaterTriggerMs = WaterReminderPrefs.loadNextTriggerTime(app)
                        }
                    },
                    onFocusAlarmSchedule = { triggerAtWallMs, durationLabel ->
                        BloomReminderScheduler.scheduleFocusCompleteAlarm(app, triggerAtWallMs, durationLabel)
                    },
                    onFocusAlarmCancel = {
                        BloomReminderScheduler.cancelFocusCompleteAlarm(app)
                    },
                    onFocusCompletedNotify = { durationLabel ->
                        BloomNotifications.showFocusCompleteNotification(app, durationLabel)
                    },
                )
            }
        },
    )

    var pendingWaterEnableAfterPermission by remember { mutableStateOf(false) }
    var pendingWaterTestAfterPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsEnabled = granted && BloomNotifications.hasNotificationPermission(appContext)
        if (granted) {
            BloomNotifications.ensureChannels(appContext)
            if (pendingWaterEnableAfterPermission) {
                viewModel.setWaterReminderEnabled(true)
            }
            if (pendingWaterTestAfterPermission) {
                BloomNotifications.showWaterReminderNotification(appContext, isTest = true)
            }
            scope.launch {
                snackbarHostState.showSnackbar("Notifications enabled! Bloom will gently remind you.")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notifications are off. You can enable them in Android Settings.")
            }
        }
        pendingWaterEnableAfterPermission = false
        pendingWaterTestAfterPermission = false
    }

    val openAppNotificationSettings: () -> Unit = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                openAppNotificationSettings()
            }
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsEnabled = BloomNotifications.hasNotificationPermission(appContext)
            if (!notificationsEnabled) {
                openAppNotificationSettings()
            }
        }
    }

    val handleToggleWaterReminder: (Boolean) -> Unit = { enable ->
        if (enable && !BloomNotifications.hasNotificationPermission(appContext)) {
            pendingWaterEnableAfterPermission = true
            requestNotifications()
        } else {
            viewModel.setWaterReminderEnabled(enable)
        }
    }

    val handleTestWaterReminder: () -> Unit = {
        if (!BloomNotifications.hasNotificationPermission(appContext)) {
            pendingWaterTestAfterPermission = true
            requestNotifications()
        } else {
            BloomNotifications.showWaterReminderNotification(appContext, isTest = true)
            scope.launch {
                val mode = if (viewModel.waterSettings.value.soundEnabled) "with sound" else "silently"
                snackbarHostState.showSnackbar("Test water ping sent $mode!")
            }
        }
    }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val focusSessionsState by viewModel.focusSessionsState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val weekOffset by viewModel.weekOffset.collectAsStateWithLifecycle()
    val todayFilter by viewModel.todayFilter.collectAsStateWithLifecycle()
    val plannerFilter by viewModel.plannerFilter.collectAsStateWithLifecycle()
    val allTasksFilter by viewModel.allTasksFilter.collectAsStateWithLifecycle()
    val showTaskForm by viewModel.showTaskForm.collectAsStateWithLifecycle()
    val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()
    val defaultFormDateKey by viewModel.defaultFormDateKey.collectAsStateWithLifecycle()
    val isSavingTask by viewModel.isSavingTask.collectAsStateWithLifecycle()
    val taskFormError by viewModel.taskFormError.collectAsStateWithLifecycle()
    val deleteCandidate by viewModel.deleteCandidate.collectAsStateWithLifecycle()
    val activeDoodles by viewModel.activeDoodles.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val waterSettings by viewModel.waterSettings.collectAsStateWithLifecycle()

    val focusTargetTotalSeconds by viewModel.focusTargetTotalSeconds.collectAsStateWithLifecycle()
    val focusRemainingSeconds by viewModel.focusRemainingSeconds.collectAsStateWithLifecycle()
    val focusIsRunning by viewModel.focusIsRunning.collectAsStateWithLifecycle()
    val focusHasStarted by viewModel.focusHasStarted.collectAsStateWithLifecycle()
    val focusCompletedEvent by viewModel.focusCompletedEvent.collectAsStateWithLifecycle()

    val weekDays = remember(weekOffset) { BloomDateUtils.weekDays(weekOffset) }

    LaunchedEffect(waterSettings.accentTheme) {
        onAccentThemeChanged(waterSettings.accentTheme)
    }

    // Refresh permission/alarm status whenever returning to the app (e.g., from Android Settings)
    DisposableEffect(lifecycleOwner, appContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = BloomNotifications.hasNotificationPermission(appContext)
                exactAlarmsAllowed = BloomReminderScheduler.canScheduleExactAlarms(appContext)
                val latest = WaterReminderPrefs.load(appContext)
                BloomReminderScheduler.ensureWaterReminderScheduled(appContext, latest)
                nextWaterTriggerMs = WaterReminderPrefs.loadNextTriggerTime(appContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeToastMessage()
    }

    // Back from secondary tabs returns to Today (Settings has its own BackHandler)
    BackHandler(enabled = !showSettings && selectedTab != BloomTab.TODAY) {
        viewModel.selectTab(BloomTab.TODAY)
    }

    val backgroundBrush = remember(waterSettings.accentTheme) {
        Brush.verticalGradient(
            colors = bloomBackgroundColors(waterSettings.accentTheme),
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(20.dp),
                        containerColor = BloomTextMain,
                        contentColor = BloomCardSolid,
                    )
                }
            },
            bottomBar = {
                if (!isExpanded && !showSettings) {
                    BloomBottomNavigation(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (isExpanded && !showSettings) {
                    BloomNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab,
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val contentModifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)

                    if (showSettings) {
                        SettingsScreen(
                            userEmail = userEmail,
                            settings = waterSettings,
                            nextWaterTriggerMs = nextWaterTriggerMs,
                            notificationsEnabled = notificationsEnabled,
                            exactAlarmsAllowed = exactAlarmsAllowed,
                            onBack = viewModel::closeSettings,
                            onRequestNotifications = requestNotifications,
                            onOpenNotificationSettings = openAppNotificationSettings,
                            onOpenExactAlarmSettings = openExactAlarmSettings,
                            onTestWaterPing = handleTestWaterReminder,
                            onToggleWaterReminder = handleToggleWaterReminder,
                            onWaterIntervalChange = viewModel::setWaterReminderInterval,
                            onWaterStartTimeChange = viewModel::setWaterReminderStartTime,
                            onWaterEndTimeChange = viewModel::setWaterReminderEndTime,
                            onWaterDailyGoalChange = viewModel::setWaterDailyGoal,
                            onWaterGlassSizeChange = viewModel::setWaterGlassSizeMl,
                            onResetTodayWater = viewModel::resetTodayWater,
                            onSoundEnabledChange = viewModel::setWaterSoundEnabled,
                            onVibrationEnabledChange = viewModel::setWaterVibrationEnabled,
                            onFocusSoundEnabledChange = viewModel::setFocusSoundEnabled,
                            onDefaultFocusMinutesChange = viewModel::selectFocusDuration,
                            onGreetingNameChange = viewModel::setGreetingName,
                            onDoodlesEnabledChange = viewModel::setDoodlesEnabled,
                            onAccentThemeChange = viewModel::setAccentTheme,
                            onSignOut = {
                                viewModel.closeSettings()
                                signOutFromBloom(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                )
                            },
                            modifier = contentModifier.weight(1f),
                        )
                    } else {
                        BloomHeader(
                            onNewTaskClick = { viewModel.openNewTaskForm() },
                            onSettingsClick = viewModel::openSettings,
                            modifier = contentModifier,
                        )

                        Crossfade(
                            targetState = selectedTab,
                            label = "tabCrossfade",
                            modifier = Modifier
                                .weight(1f)
                                .then(contentModifier),
                        ) { tab ->
                            when (tab) {
                                BloomTab.TODAY -> TodayScreen(
                                    tasksState = tasksState,
                                    selectedDateKey = selectedDateKey,
                                    weekDays = weekDays,
                                    filter = todayFilter,
                                    activeDoodles = activeDoodles,
                                    waterSettings = waterSettings,
                                    nextWaterTriggerMs = nextWaterTriggerMs,
                                    notificationsEnabled = notificationsEnabled,
                                    exactAlarmsAllowed = exactAlarmsAllowed,
                                    onRequestNotifications = requestNotifications,
                                    onOpenSettings = viewModel::openSettings,
                                    onToggleWaterReminder = handleToggleWaterReminder,
                                    onWaterIntervalChange = viewModel::setWaterReminderInterval,
                                    onWaterStartTimeChange = viewModel::setWaterReminderStartTime,
                                    onWaterEndTimeChange = viewModel::setWaterReminderEndTime,
                                    onAddWaterGlass = viewModel::incrementWaterGlass,
                                    onRemoveWaterGlass = viewModel::decrementWaterGlass,
                                    onTestWaterReminder = handleTestWaterReminder,
                                    onSelectDate = viewModel::selectDate,
                                    onPreviousWeek = { viewModel.shiftWeek(-1) },
                                    onNextWeek = { viewModel.shiftWeek(1) },
                                    onFilterSelected = viewModel::setTodayFilter,
                                    onToggleComplete = viewModel::toggleTaskCompletion,
                                    onEditTask = viewModel::openEditTaskForm,
                                    onOpenPlanner = { viewModel.selectTab(BloomTab.PLANNER) },
                                    onViewAllTasks = { viewModel.selectTab(BloomTab.TASKS) },
                                    onNewTask = { viewModel.openNewTaskForm(selectedDateKey) },
                                )

                                BloomTab.PLANNER -> PlannerScreen(
                                    tasksState = tasksState,
                                    selectedDateKey = selectedDateKey,
                                    weekDays = weekDays,
                                    filter = plannerFilter,
                                    activeDoodles = activeDoodles,
                                    onSelectDate = viewModel::selectDate,
                                    onPreviousWeek = { viewModel.shiftWeek(-1) },
                                    onNextWeek = { viewModel.shiftWeek(1) },
                                    onJumpToToday = viewModel::jumpToToday,
                                    onFilterSelected = viewModel::setPlannerFilter,
                                    onToggleComplete = viewModel::toggleTaskCompletion,
                                    onEditTask = viewModel::openEditTaskForm,
                                    onDeleteTask = viewModel::requestDeleteTask,
                                    onNewTaskForDate = { dateKey -> viewModel.openNewTaskForm(dateKey) },
                                )

                                BloomTab.TASKS -> MyTasksScreen(
                                    tasksState = tasksState,
                                    filter = allTasksFilter,
                                    activeDoodles = activeDoodles,
                                    onFilterSelected = viewModel::setAllTasksFilter,
                                    onToggleComplete = viewModel::toggleTaskCompletion,
                                    onEditTask = viewModel::openEditTaskForm,
                                    onDeleteTask = viewModel::requestDeleteTask,
                                    onNewTask = { viewModel.openNewTaskForm() },
                                )

                                BloomTab.FOCUS -> FocusScreen(
                                    targetTotalSeconds = focusTargetTotalSeconds,
                                    remainingSeconds = focusRemainingSeconds,
                                    isRunning = focusIsRunning,
                                    hasStarted = focusHasStarted,
                                    completedEventId = focusCompletedEvent,
                                    sessionsState = focusSessionsState,
                                    waterSettings = waterSettings,
                                    nextWaterTriggerMs = nextWaterTriggerMs,
                                    notificationsEnabled = notificationsEnabled,
                                    exactAlarmsAllowed = exactAlarmsAllowed,
                                    onRequestNotifications = requestNotifications,
                                    onOpenSettings = viewModel::openSettings,
                                    onSelectDuration = viewModel::selectFocusDuration,
                                    onSetCustomDuration = viewModel::setCustomFocusDuration,
                                    onStartOrResume = viewModel::startOrResumeFocus,
                                    onPause = viewModel::pauseFocus,
                                    onReset = viewModel::resetFocus,
                                    onToggleWaterReminder = handleToggleWaterReminder,
                                    onWaterIntervalChange = viewModel::setWaterReminderInterval,
                                    onWaterStartTimeChange = viewModel::setWaterReminderStartTime,
                                    onWaterEndTimeChange = viewModel::setWaterReminderEndTime,
                                    onAddWaterGlass = viewModel::incrementWaterGlass,
                                    onRemoveWaterGlass = viewModel::decrementWaterGlass,
                                    onTestWaterReminder = handleTestWaterReminder,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskForm) {
        TaskFormSheet(
            editingTask = editingTask,
            defaultDateKey = defaultFormDateKey,
            isSaving = isSavingTask,
            errorMessage = taskFormError,
            onDismiss = viewModel::closeTaskForm,
            onSave = viewModel::saveTask,
        )
    }

    deleteCandidate?.let { task ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteTask,
            containerColor = BloomCardSolid,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = stringResource(R.string.delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = BloomTextMain,
                )
            },
            text = {
                Text(
                    text = "\"${task.title}\" — ${stringResource(R.string.delete_confirm_body)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BloomTextMain.copy(alpha = 0.8f),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteTask) {
                    Text(
                        text = stringResource(R.string.delete),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteTask) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = BloomTextMain,
                    )
                }
            },
        )
    }
}
