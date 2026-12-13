package com.example

import android.Manifest
import android.content.Context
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.DateKeys
import com.example.data.LocalTrackerRepository
import com.example.data.MealEntry
import com.example.data.StepSensorManager
import com.example.data.TrackerRepository
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.FullDayCelebrationDialog
import com.example.ui.components.TactileButton
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.MealEditorSheet
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.StepsControlSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeightLogSheet
import com.example.ui.screens.WorkoutLogSheet
import com.example.ui.theme.CaloraTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimarySoft
import com.example.ui.theme.RoyalBlue
import com.example.viewmodel.ConfettiEvent
import com.example.viewmodel.TrackerUiState
import com.example.viewmodel.TrackerViewModel
import com.example.widget.CaloraCalorieWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val APP_PREFS_NAME = "calora_app_prefs"
private const val KEY_LOCAL_MODE = "local_mode_enabled"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            CaloraTheme {
                CaloraRoot()
            }
        }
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
    PROGRESS(R.string.nav_progress, Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Filled.ShowChart, "nav_progress"),
    GOALS(R.string.nav_goals, Icons.Filled.Flag, Icons.Outlined.Flag, "nav_goals")
}

@Composable
private fun CaloraRoot() {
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
    onExitLocalMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val stepSensorManager = remember(context) { StepSensorManager(context) }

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
                    CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(44.dp))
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
                        color = NavyPrimary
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
            // Keep the home screen calorie widget synchronized with today's calories & daily target.
            val todayKey = DateKeys.todayKey()
            val todayConsumed = state.allMeals
                .filter { it.dateKey == todayKey }
                .sumOf { it.calories }
                .toInt()
            val dailyTarget = state.caloriePlan.dailyTargetKcal
            LaunchedEffect(todayConsumed, dailyTarget) {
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
                var showWorkoutSheet by remember { mutableStateOf(false) }
                var showStepsSheet by remember { mutableStateOf(false) }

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
                                                label = { Text(stringResource(tab.titleRes)) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = NavyPrimary,
                                                    selectedTextColor = NavyPrimary,
                                                    indicatorColor = NavyPrimarySoft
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
                                                    selectedIconColor = NavyPrimary,
                                                    selectedTextColor = NavyPrimary,
                                                    indicatorColor = NavyPrimarySoft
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
                                            onSelectDate = viewModel::selectDate,
                                            onOpenWeightSheet = { showWeightSheet = true },
                                            onOpenMealSheet = {
                                                editingMeal = null
                                                showMealSheet = true
                                            },
                                            onOpenWorkoutSheet = { showWorkoutSheet = true },
                                            onOpenStepsSheet = { showStepsSheet = true }
                                        )

                                        AppTab.MEALS -> MealsScreen(
                                            state = state,
                                            onAddMealClick = {
                                                editingMeal = null
                                                showMealSheet = true
                                            },
                                            onEditMealClick = { meal ->
                                                editingMeal = meal
                                                showMealSheet = true
                                            },
                                            onDeleteMealClick = viewModel::deleteMeal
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

                        // Global celebratory confetti bursts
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
                        dateLabel = dateLabel,
                        onDismiss = {
                            showMealSheet = false
                            editingMeal = null
                        },
                        onSave = { type, contents, kcal ->
                            viewModel.addOrUpdateMeal(editingMeal?.id, type, contents, kcal)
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
