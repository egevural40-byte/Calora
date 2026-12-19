package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.MealPhotoManager
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.CaloraExtrasStore
import com.example.data.DateKeys
import com.example.data.LocalTrackerRepository
import com.example.data.MealEntry
import com.example.data.MealExtra
import com.example.data.StepSensorManager
import com.example.data.TrackerRepository
import com.example.data.WeekDayUtils
import com.example.data.WeeklyMealPlanItem
import com.example.data.WorkoutDayPlan
import com.example.notifications.CaloraNotificationScheduler
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.FullDayCelebrationDialog
import com.example.ui.components.TactileButton
import com.example.ui.screens.ActiveWorkoutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.MealEditorSheet
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.StepsControlSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WaterReminderSheet
import com.example.ui.screens.WeightLogSheet
import com.example.ui.screens.WorkoutLogSheet
import com.example.ui.screens.WorkoutPlanScreen
import com.example.ui.theme.CaloraTheme
import com.example.ui.theme.CoralEnergy
import com.example.ui.theme.CoralEnergySoft
import com.example.viewmodel.ConfettiEvent
import com.example.viewmodel.TrackerUiState
import com.example.viewmodel.TrackerViewModel
import com.example.widget.CaloraCalorieWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

private const val APP_PREFS_NAME = "calora_app_prefs"
private const val KEY_LOCAL_MODE = "local_mode_enabled"

private data class PendingLaunchAction(
    val action: String,
    val workoutDay: Int = WeekDayUtils.todayIsoDayOfWeek(),
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {

    private val pendingActionFlow = MutableStateFlow<PendingLaunchAction?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CaloraExtrasStore.init(this)
        CaloraNotificationScheduler.ensureChannels(this)
        CaloraNotificationScheduler.rescheduleAll(this)
        handleIncomingIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val extras by CaloraExtrasStore.state.collectAsStateWithLifecycle()
            LaunchedEffect(extras.darkModeEnabled) {
                if (extras.darkModeEnabled) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }
            CaloraTheme(darkTheme = extras.darkModeEnabled) {
                val pendingAction by pendingActionFlow.collectAsStateWithLifecycle()
                CaloraRoot(
                    pendingAction = pendingAction,
                    onConsumePendingAction = { pendingActionFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.getStringExtra(CaloraNotificationScheduler.EXTRA_OPEN_ACTION) ?: return
        val workoutDay = intent.getIntExtra(
            CaloraNotificationScheduler.EXTRA_WORKOUT_DAY,
            WeekDayUtils.todayIsoDayOfWeek()
        )
        pendingActionFlow.value = PendingLaunchAction(action = action, workoutDay = workoutDay)
        intent.removeExtra(CaloraNotificationScheduler.EXTRA_OPEN_ACTION)
    }
}

private enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    TODAY(R.string.nav_today, Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, "nav_today"),
    MEALS(R.string.nav_meals, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_meals"),
    WORKOUT(R.string.nav_workout, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workout"),
    PROGRESS(R.string.nav_progress, Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Filled.ShowChart, "nav_progress"),
    GOALS(R.string.nav_goals, Icons.Filled.Flag, Icons.Outlined.Flag, "nav_goals")
}

@Composable
private fun CaloraRoot(
    pendingAction: PendingLaunchAction?,
    onConsumePendingAction: () -> Unit
) {
    val context = LocalContext.current
    val appPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)
    }
    var localModeEnabled by remember {
        mutableStateOf(appPrefs.getBoolean(KEY_LOCAL_MODE, false))
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user != null) {
        key("firebase_${user.uid}") {
            AuthenticatedTrackerHost(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                useLocalStorage = false,
                pendingAction = pendingAction,
                onConsumePendingAction = onConsumePendingAction,
                onExitLocalMode = {
                    appPrefs.edit().putBoolean(KEY_LOCAL_MODE, false).apply()
                    localModeEnabled = false
                }
            )
        }
    } else if (localModeEnabled) {
        key("local_user") {
            AuthenticatedTrackerHost(
                currentUserId = "local_user",
                userDisplayName = "",
                userEmail = null,
                useLocalStorage = true,
                pendingAction = pendingAction,
                onConsumePendingAction = onConsumePendingAction,
                onExitLocalMode = {
                    appPrefs.edit().putBoolean(KEY_LOCAL_MODE, false).apply()
                    localModeEnabled = false
                }
            )
        }
    } else {
        AuthScreen(
            onAuthSuccess = {
                appPrefs.edit().putBoolean(KEY_LOCAL_MODE, false).apply()
                localModeEnabled = false
            },
            onContinueLocally = {
                appPrefs.edit().putBoolean(KEY_LOCAL_MODE, true).apply()
                localModeEnabled = true
            }
        )
    }
}

@Composable
private fun AuthenticatedTrackerHost(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    useLocalStorage: Boolean,
    pendingAction: PendingLaunchAction?,
    onConsumePendingAction: () -> Unit,
    onExitLocalMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val stepSensorManager = remember(context) { StepSensorManager(context) }
    val extras by CaloraExtrasStore.state.collectAsStateWithLifecycle()

    val viewModel: TrackerViewModel = viewModel(
        key = "${if (useLocalStorage) "local" else "cloud"}_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dataSource = if (useLocalStorage) {
                    LocalTrackerRepository(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    TrackerRepository(db)
                }
                TrackerViewModel(
                    repository = dataSource,
                    currentUserId = currentUserId,
                    defaultDisplayName = userDisplayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val sensorActive by stepSensorManager.isListening.collectAsStateWithLifecycle()

    var hasSensorPermission by remember {
        mutableStateOf(stepSensorManager.hasActivityRecognitionPermission())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            CaloraNotificationScheduler.rescheduleAll(context)
        }
    }

    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSensorPermission = granted || stepSensorManager.hasActivityRecognitionPermission()
        if (hasSensorPermission) {
            stepSensorManager.start { dateKey, steps ->
                viewModel.onHardwareSensorStepsChanged(dateKey, steps)
            }
        }
    }

    val requestStepPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            hasSensorPermission = true
            stepSensorManager.start { dateKey, steps ->
                viewModel.onHardwareSensorStepsChanged(dateKey, steps)
            }
        }
    }

    DisposableEffect(currentUserId, hasSensorPermission) {
        if (hasSensorPermission && stepSensorManager.hasHardwareSensor) {
            stepSensorManager.start { dateKey, steps ->
                viewModel.onHardwareSensorStepsChanged(dateKey, steps)
            }
        }
        onDispose {
            stepSensorManager.stop()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var confettiTriggerKey by remember { mutableIntStateOf(0) }
    var confettiBanner by remember { mutableStateOf<String?>(null) }
    var fullDayCelebration by remember { mutableStateOf<ConfettiEvent.FullDayCelebration?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.confettiEvents.collect { event ->
            when (event) {
                is ConfettiEvent.MissionBurst -> {
                    confettiBanner = event.label
                    confettiTriggerKey++
                }
                is ConfettiEvent.FullDayCelebration -> {
                    fullDayCelebration = event
                }
            }
        }
    }

    when (val state = uiState) {
        TrackerUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = CoralEnergy, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Verilerin yükleniyor…",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        is TrackerUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Bağlantı Sorunu",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CoralEnergy
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    TactileButton(
                        text = stringResource(R.string.action_sign_out),
                        onClick = {
                            onExitLocalMode()
                            signOutUser(credentialManager, scope)
                        }
                    )
                }
            }
        }

        is TrackerUiState.Ready -> {
            val todayKey = DateKeys.todayKey()
            val todayConsumed = state.allMeals
                .filter { it.dateKey == todayKey }
                .sumOf { it.calories }
                .toInt()
            val dailyTarget = state.caloriePlan.dailyTargetKcal
            val todayWaterMl = extras.waterForDate(state.selectedDateKey)

            // Sync widget with calories, water, and upcoming meal/workout whenever any of them change.
            LaunchedEffect(todayConsumed, dailyTarget, extras.waterByDate, extras.mealPlans, extras.workoutPlans, extras.completedPlanSlotsByDate) {
                CaloraCalorieWidgetProvider.saveAndUpdate(
                    context = context.applicationContext,
                    consumedCalories = todayConsumed,
                    targetCalories = dailyTarget
                )
            }

            if (state.profile == null || !state.profile.onboardingCompleted) {
                OnboardingScreen(
                    defaultDisplayName = userDisplayName,
                    isSaving = isSaving,
                    onSubmit = { name, height, weight, targetWeight, days, stepGoal ->
                        viewModel.completeOnboardingOrUpdateGoals(
                            displayName = name,
                            heightCm = height,
                            currentWeightKg = weight,
                            targetWeightKg = targetWeight,
                            targetDays = days,
                            dailyStepGoal = stepGoal,
                            customCalorieGoal = 0,
                            resetGoalStartDate = true
                        )
                    }
                )
            } else {
                var selectedTab by remember { mutableStateOf(AppTab.TODAY) }
                var showWeightSheet by remember { mutableStateOf(false) }
                var showMealSheet by remember { mutableStateOf(false) }
                var editingMeal by remember { mutableStateOf<MealEntry?>(null) }
                var prefillPlanItem by remember { mutableStateOf<WeeklyMealPlanItem?>(null) }
                var autoLaunchPhoto by remember { mutableStateOf(false) }
                var showWorkoutSheet by remember { mutableStateOf(false) }
                var showStepsSheet by remember { mutableStateOf(false) }
                var showWaterSheet by remember { mutableStateOf(false) }
                var activeWorkoutPlan by remember { mutableStateOf<WorkoutDayPlan?>(null) }

                // Handle deep links from notifications & home screen widget
                LaunchedEffect(pendingAction?.nonce) {
                    val req = pendingAction ?: return@LaunchedEffect
                    when (req.action) {
                        CaloraNotificationScheduler.OPEN_MEAL_PHOTO -> {
                            selectedTab = AppTab.MEALS
                            editingMeal = null
                            prefillPlanItem = null
                            autoLaunchPhoto = true
                            showMealSheet = true
                        }
                        CaloraNotificationScheduler.OPEN_ACTIVE_WORKOUT -> {
                            val plan = extras.workoutForDay(req.workoutDay)
                            selectedTab = AppTab.WORKOUT
                            if (plan.exercises.isNotEmpty()) {
                                activeWorkoutPlan = plan
                            }
                        }
                    }
                    onConsumePendingAction()
                }

                // Active full-screen interactive workout mode overrides the tabbed layout
                val runningPlan = activeWorkoutPlan
                if (runningPlan != null) {
                    BackHandler { activeWorkoutPlan = null }
                    ActiveWorkoutScreen(
                        dayPlan = runningPlan,
                        onClose = { activeWorkoutPlan = null },
                        onWorkoutFinished = { title, elapsedMins ->
                            viewModel.selectDate(todayKey)
                            viewModel.saveWorkout(true, title, elapsedMins)
                        }
                    )
                    return@AuthenticatedTrackerHost
                }

                BackHandler(enabled = selectedTab != AppTab.TODAY) {
                    selectedTab = AppTab.TODAY
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { selectedTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes), maxLines = 1) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = CoralEnergy,
                                                    selectedTextColor = CoralEnergy,
                                                    indicatorColor = CoralEnergySoft
                                                ),
                                                modifier = Modifier.testTag(tab.tag)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                        Spacer(Modifier.height(12.dp))
                                        AppTab.entries.forEach { tab ->
                                            val selected = selectedTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectedTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = stringResource(tab.titleRes)
                                                    )
                                                },
                                                label = { Text(stringResource(tab.titleRes)) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = CoralEnergy,
                                                    selectedTextColor = CoralEnergy,
                                                    indicatorColor = CoralEnergySoft
                                                ),
                                                modifier = Modifier.testTag(tab.tag)
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (selectedTab) {
                                        AppTab.TODAY -> TodayScreen(
                                            state = state,
                                            sensorActive = sensorActive,
                                            waterMl = todayWaterMl,
                                            waterGoalMl = extras.waterConfig.dailyGoalMl,
                                            glassSizeMl = extras.waterConfig.glassSizeMl,
                                            onAddWater = { delta ->
                                                CaloraExtrasStore.addWaterMl(context, state.selectedDateKey, delta)
                                                CaloraCalorieWidgetProvider.updateAll(context)
                                            },
                                            onOpenWaterSettings = { showWaterSheet = true },
                                            onSelectDate = viewModel::selectDate,
                                            onOpenWeightSheet = { showWeightSheet = true },
                                            onOpenMealSheet = {
                                                editingMeal = null
                                                prefillPlanItem = null
                                                autoLaunchPhoto = false
                                                showMealSheet = true
                                            },
                                            onOpenWorkoutSheet = { showWorkoutSheet = true },
                                            onOpenStepsSheet = { showStepsSheet = true }
                                        )

                                        AppTab.MEALS -> MealsScreen(
                                            state = state,
                                            extras = extras,
                                            onSelectDate = viewModel::selectDate,
                                            onAddMealClick = { openPhoto ->
                                                editingMeal = null
                                                prefillPlanItem = null
                                                autoLaunchPhoto = openPhoto
                                                showMealSheet = true
                                            },
                                            onEditMealClick = { meal ->
                                                editingMeal = meal
                                                prefillPlanItem = null
                                                autoLaunchPhoto = false
                                                showMealSheet = true
                                            },
                                            onDeleteMealClick = { mealId ->
                                                val photoPath = extras.mealExtras[mealId]?.photoPath
                                                viewModel.deleteMeal(mealId) {
                                                    CaloraExtrasStore.deleteMealExtra(context, mealId)
                                                    MealPhotoManager.deletePhotoFileIfExists(photoPath)
                                                }
                                            },
                                            onCompletePlanSlotWithTick = { slot ->
                                                viewModel.addOrUpdateMeal(
                                                    editingMealId = null,
                                                    mealType = slot.mealType,
                                                    contents = slot.title,
                                                    calories = slot.estimatedCalories
                                                ) { newMealId ->
                                                    CaloraExtrasStore.saveMealExtra(
                                                        context,
                                                        MealExtra(
                                                            mealId = newMealId,
                                                            loggedTimeText = WeekDayUtils.currentTimeText(),
                                                            fromPlanSlotId = slot.id
                                                        )
                                                    )
                                                    CaloraExtrasStore.setPlanSlotCompleted(context, state.selectedDateKey, slot.id, true)
                                                }
                                            },
                                            onCompletePlanSlotWithPhoto = { slot ->
                                                editingMeal = null
                                                prefillPlanItem = slot
                                                autoLaunchPhoto = true
                                                showMealSheet = true
                                            },
                                            onSaveMealPlan = { planItem ->
                                                CaloraExtrasStore.upsertMealPlan(context, planItem)
                                                ensureNotificationPermission()
                                                CaloraNotificationScheduler.rescheduleAll(context)
                                                CaloraCalorieWidgetProvider.updateAll(context)
                                            },
                                            onDeleteMealPlan = { planId ->
                                                CaloraExtrasStore.deleteMealPlan(context, planId)
                                                CaloraNotificationScheduler.rescheduleAll(context)
                                                CaloraCalorieWidgetProvider.updateAll(context)
                                            }
                                        )

                                        AppTab.WORKOUT -> WorkoutPlanScreen(
                                            extras = extras,
                                            onSaveDayPlan = { plan ->
                                                CaloraExtrasStore.saveWorkoutDayPlan(context, plan)
                                                if (plan.reminderEnabled) {
                                                    ensureNotificationPermission()
                                                }
                                                CaloraNotificationScheduler.rescheduleAll(context)
                                                CaloraCalorieWidgetProvider.updateAll(context)
                                            },
                                            onStartWorkout = { plan ->
                                                activeWorkoutPlan = plan
                                            }
                                        )

                                        AppTab.PROGRESS -> ProgressScreen(state = state)

                                        AppTab.GOALS -> GoalsScreen(
                                            state = state,
                                            userEmail = userEmail,
                                            isSaving = isSaving,
                                            hasHardwareSensor = stepSensorManager.hasHardwareSensor,
                                            hasSensorPermission = hasSensorPermission,
                                            sensorActive = sensorActive,
                                            onRequestSensorPermission = requestStepPermission,
                                            darkModeEnabled = extras.darkModeEnabled,
                                            onToggleDarkMode = { CaloraExtrasStore.setDarkMode(context, it) },
                                            geminiApiKey = extras.geminiApiKey,
                                            onSaveGeminiApiKey = { CaloraExtrasStore.setGeminiApiKey(context, it) },
                                            onOpenWaterSettings = { showWaterSheet = true },
                                            waterGoalSummary = "${extras.waterConfig.dailyGoalMl} ml / gün • Her ${extras.waterConfig.intervalMinutes} dk",
                                            onSaveGoals = { name, h, tw, days, stepGoal, customCal, reset ->
                                                viewModel.completeOnboardingOrUpdateGoals(
                                                    displayName = name,
                                                    heightCm = h,
                                                    currentWeightKg = state.latestWeightKg,
                                                    targetWeightKg = tw,
                                                    targetDays = days,
                                                    dailyStepGoal = stepGoal,
                                                    customCalorieGoal = customCal,
                                                    resetGoalStartDate = reset
                                                )
                                            },
                                            onSignOut = {
                                                stepSensorManager.stop()
                                                onExitLocalMode()
                                                signOutUser(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        ConfettiBurstOverlay(
                            triggerKey = confettiTriggerKey,
                            bannerText = confettiBanner,
                            onFinished = {
                                confettiBanner = null
                                confettiTriggerKey = 0
                            }
                        )
                    }
                }

                // Bottom Sheets
                val dateLabel = DateKeys.formatReadableTr(state.selectedDateKey)

                if (showWeightSheet) {
                    WeightLogSheet(
                        currentWeightKg = state.latestWeightKg,
                        targetWeightKg = state.profile.targetWeightKg,
                        dateLabel = dateLabel,
                        onDismiss = { showWeightSheet = false },
                        onSave = viewModel::logWeight
                    )
                }

                if (showMealSheet) {
                    MealEditorSheet(
                        editingMeal = editingMeal,
                        existingExtra = editingMeal?.let { extras.mealExtras[it.id] },
                        prefillPlanItem = prefillPlanItem,
                        savedGeminiApiKey = extras.geminiApiKey,
                        autoLaunchPhotoPicker = autoLaunchPhoto,
                        dateLabel = dateLabel,
                        onSaveGeminiApiKey = { CaloraExtrasStore.setGeminiApiKey(context, it) },
                        onDismiss = {
                            showMealSheet = false
                            editingMeal = null
                            prefillPlanItem = null
                            autoLaunchPhoto = false
                        },
                        onSave = { type, contents, kcal, extraInput ->
                            viewModel.addOrUpdateMeal(editingMeal?.id, type, contents, kcal) { savedMealId ->
                                CaloraExtrasStore.saveMealExtra(
                                    context,
                                    MealExtra(
                                        mealId = savedMealId,
                                        photoPath = extraInput.photoPath,
                                        portionText = extraInput.portionText,
                                        proteinG = extraInput.proteinG,
                                        carbsG = extraInput.carbsG,
                                        fatG = extraInput.fatG,
                                        loggedTimeText = extraInput.loggedTimeText,
                                        fromPlanSlotId = extraInput.linkedPlanSlotId
                                    )
                                )
                                extraInput.linkedPlanSlotId?.let { slotId ->
                                    CaloraExtrasStore.setPlanSlotCompleted(context, state.selectedDateKey, slotId, true)
                                }
                            }
                        }
                    )
                }

                if (showWorkoutSheet) {
                    WorkoutLogSheet(
                        currentlyCompleted = state.selectedLog?.workoutCompleted == true,
                        currentType = state.selectedLog?.workoutType.orEmpty(),
                        currentMinutes = (state.selectedLog?.workoutMinutes ?: 0L).toInt(),
                        dateLabel = dateLabel,
                        onDismiss = { showWorkoutSheet = false },
                        onSave = viewModel::saveWorkout
                    )
                }

                if (showStepsSheet) {
                    StepsControlSheet(
                        totalSteps = state.selectedLog?.totalSteps ?: 0,
                        sensorSteps = (state.selectedLog?.sensorSteps ?: 0L).toInt(),
                        stepGoal = state.profile.dailyStepGoal.toInt(),
                        hasHardwareSensor = stepSensorManager.hasHardwareSensor,
                        hasPermission = hasSensorPermission,
                        sensorActive = sensorActive,
                        onRequestPermission = requestStepPermission,
                        onAdjustDelta = viewModel::adjustManualSteps,
                        onSetExactSteps = viewModel::setExactTotalSteps,
                        onDismiss = { showStepsSheet = false }
                    )
                }

                if (showWaterSheet) {
                    WaterReminderSheet(
                        config = extras.waterConfig,
                        onDismiss = { showWaterSheet = false },
                        onSave = { config ->
                            CaloraExtrasStore.updateWaterConfig(context, config)
                            if (config.enabled) ensureNotificationPermission()
                            CaloraNotificationScheduler.scheduleNextWaterReminder(context)
                            CaloraCalorieWidgetProvider.updateAll(context)
                        }
                    )
                }

                fullDayCelebration?.let { celebration ->
                    FullDayCelebrationDialog(
                        streakDays = celebration.streakDays,
                        totalXp = celebration.totalXp,
                        onDismiss = { fullDayCelebration = null }
                    )
                }
            }
        }
    }
}
