package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BmiCategory
import com.example.data.CaloriePlan
import com.example.data.DailyLog
import com.example.data.DateKeys
import com.example.data.DayChainItem
import com.example.data.HealthMetricsCalculator
import com.example.data.MealEntry
import com.example.data.MealType
import com.example.data.MissionProgress
import com.example.data.TrackerDataSource
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

sealed interface TrackerUiState {
    data object Loading : TrackerUiState
    data class Error(val message: String) : TrackerUiState
    data class Ready(
        val profile: UserProfile?,
        val selectedDateKey: String,
        val selectedLog: DailyLog?,
        val selectedMeals: List<MealEntry>,
        val allLogs: List<DailyLog>,
        val allMeals: List<MealEntry>,
        val missionProgress: MissionProgress,
        val streakDays: Int,
        val last7DaysChain: List<DayChainItem>,
        val latestWeightKg: Double,
        val previousWeightKg: Double?,
        val currentBmi: Double,
        val targetBmi: Double,
        val bmiCategory: BmiCategory,
        val caloriePlan: CaloriePlan,
        val consumedCalories: Int,
        val remainingGoalDays: Int,
        val mascotTitle: String,
        val mascotMessage: String
    ) : TrackerUiState
}

sealed interface ConfettiEvent {
    data class MissionBurst(val label: String, val xpGain: Int) : ConfettiEvent
    data class FullDayCelebration(val streakDays: Int, val totalXp: Int) : ConfettiEvent
}

class TrackerViewModel(
    private val repository: TrackerDataSource,
    private val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateKeys.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _confettiEvents = MutableSharedFlow<ConfettiEvent>(extraBufferCapacity = 4)
    val confettiEvents: SharedFlow<ConfettiEvent> = _confettiEvents.asSharedFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var lastSyncedSensorSteps: Pair<String, Int>? = null

    val uiState: StateFlow<TrackerUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeDailyLogs(currentUserId),
        repository.observeMeals(currentUserId),
        _selectedDateKey
    ) { profile, logs, meals, selectedDate ->
        buildReadyState(profile, logs, meals, selectedDate) as TrackerUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tracker state", rootError)
            emit(TrackerUiState.Error(rootError.localizedMessage ?: "Veriler yüklenirken bir hata oluştu."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = TrackerUiState.Loading
        )

    private fun buildReadyState(
        profile: UserProfile?,
        logs: List<DailyLog>,
        meals: List<MealEntry>,
        selectedDate: String
    ): TrackerUiState.Ready {
        val logsByDate = logs.associateBy { it.dateKey }
        val mealsByDate = meals.groupBy { it.dateKey }

        val selectedLog = logsByDate[selectedDate]
        val selectedMeals = mealsByDate[selectedDate].orEmpty()
        val stepGoal = (profile?.dailyStepGoal ?: 8000L).toInt().coerceAtLeast(500)

        val missionProgress = HealthMetricsCalculator.evaluateMissions(
            log = selectedLog,
            mealsForDay = selectedMeals,
            stepGoal = stepGoal
        )

        val streakDays = HealthMetricsCalculator.computeCurrentStreak(
            logsByDate = logsByDate,
            mealsByDate = mealsByDate,
            stepGoal = stepGoal
        )

        val today = DateKeys.todayKey()
        val last7DaysChain = (-6..0).map { offset ->
            val key = DateKeys.offsetFromToday(offset)
            val progress = HealthMetricsCalculator.evaluateMissions(
                log = logsByDate[key],
                mealsForDay = mealsByDate[key].orEmpty(),
                stepGoal = stepGoal
            )
            DayChainItem(
                dateKey = key,
                shortDayLabel = DateKeys.shortWeekdayTr(key),
                dayNumber = DateKeys.dayNumber(key),
                completedMissions = progress.completedCount,
                isToday = key == today,
                isSelected = key == selectedDate
            )
        }

        val weightLogs = logs.filter { it.weightKg != null }.sortedBy { it.dateKey }
        val latestWeightKg = selectedLog?.weightKg
            ?: weightLogs.lastOrNull()?.weightKg
            ?: profile?.startWeightKg
            ?: 75.0
        val previousWeightKg = weightLogs
            .filter { it.dateKey < selectedDate }
            .lastOrNull()?.weightKg

        val heightCm = profile?.heightCm ?: 170.0
        val targetWeightKg = profile?.targetWeightKg ?: 68.0
        val targetDays = (profile?.targetDays ?: 60L).toInt()
        val goalStartDate = profile?.goalStartDate?.ifBlank { today } ?: today
        val customCalorie = (profile?.customCalorieGoal ?: 0L).toInt()

        val currentBmi = HealthMetricsCalculator.calculateBmi(latestWeightKg, heightCm)
        val targetBmi = HealthMetricsCalculator.calculateBmi(targetWeightKg, heightCm)
        val bmiCategory = HealthMetricsCalculator.bmiCategory(currentBmi)

        val remainingDays = HealthMetricsCalculator.remainingGoalDays(goalStartDate, targetDays, today)
        val caloriePlan = HealthMetricsCalculator.calculateCaloriePlan(
            currentWeightKg = latestWeightKg,
            heightCm = heightCm,
            targetWeightKg = targetWeightKg,
            targetDays = remainingDays.coerceAtLeast(1),
            customCalorieGoal = customCalorie
        )

        val consumedCalories = selectedMeals.sumOf { it.calories }.toInt()
        val (mascotTitle, mascotMessage) = HealthMetricsCalculator.buildMascotMessage(
            name = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName,
            missionProgress = missionProgress,
            streakDays = streakDays,
            consumedKcal = consumedCalories,
            targetKcal = caloriePlan.dailyTargetKcal,
            steps = selectedLog?.totalSteps ?: 0,
            stepGoal = stepGoal
        )

        return TrackerUiState.Ready(
            profile = profile,
            selectedDateKey = selectedDate,
            selectedLog = selectedLog,
            selectedMeals = selectedMeals,
            allLogs = logs,
            allMeals = meals,
            missionProgress = missionProgress,
            streakDays = streakDays,
            last7DaysChain = last7DaysChain,
            latestWeightKg = latestWeightKg,
            previousWeightKg = previousWeightKg,
            currentBmi = currentBmi,
            targetBmi = targetBmi,
            bmiCategory = bmiCategory,
            caloriePlan = caloriePlan,
            consumedCalories = consumedCalories,
            remainingGoalDays = remainingDays,
            mascotTitle = mascotTitle,
            mascotMessage = mascotMessage
        )
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun completeOnboardingOrUpdateGoals(
        displayName: String,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        targetDays: Int,
        dailyStepGoal: Int,
        customCalorieGoal: Int,
        resetGoalStartDate: Boolean
    ) {
        val ready = uiState.value as? TrackerUiState.Ready
        val existingProfile = ready?.profile
        val today = DateKeys.todayKey()
        val goalStartDate = if (existingProfile == null || resetGoalStartDate) {
            today
        } else {
            existingProfile.goalStartDate.ifBlank { today }
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(
                userId = currentUserId,
                displayName = displayName.ifBlank { defaultDisplayName },
                heightCm = heightCm,
                startWeightKg = existingProfile?.startWeightKg ?: currentWeightKg,
                targetWeightKg = targetWeightKg,
                targetDays = targetDays,
                goalStartDate = goalStartDate,
                dailyStepGoal = dailyStepGoal,
                customCalorieGoal = customCalorieGoal,
                existingProfile = existingProfile
            )

            if (result.isSuccess) {
                // On initial onboarding, also log today's starting weight so the weight chart & mission start immediately!
                if (existingProfile == null) {
                    val todayLog = ready?.allLogs?.firstOrNull { it.dateKey == today }
                    repository.saveDailyWeight(currentUserId, today, currentWeightKg, todayLog)
                    _confettiEvents.tryEmit(ConfettiEvent.MissionBurst("Hedefin Hazır!", 25))
                } else {
                    _snackbarMessages.tryEmit("Hedeflerin güncellendi!")
                    _confettiEvents.tryEmit(ConfettiEvent.MissionBurst("Hedef Güncellendi!", 15))
                }
            } else {
                _snackbarMessages.tryEmit("Hedefler kaydedilemedi. Lütfen tekrar dene.")
            }
            _isSaving.value = false
        }
    }

    fun logWeight(weightKg: Double) {
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val before = ready.missionProgress
        val dateKey = ready.selectedDateKey

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDailyWeight(
                userId = currentUserId,
                dateKey = dateKey,
                weightKg = weightKg,
                existingLog = ready.selectedLog
            )
            if (result.isSuccess) {
                emitCelebrationIfProgressed(
                    before = before,
                    after = before.copy(weightDone = true),
                    streakDays = ready.streakDays,
                    burstLabel = "Kilo Kaydedildi! +25 XP",
                    xpGain = 25
                )
            } else {
                _snackbarMessages.tryEmit("Kilo kaydedilirken bir hata oluştu.")
            }
            _isSaving.value = false
        }
    }

    fun saveWorkout(completed: Boolean, workoutType: String, workoutMinutes: Int) {
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val before = ready.missionProgress
        val dateKey = ready.selectedDateKey

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDailyWorkout(
                userId = currentUserId,
                dateKey = dateKey,
                completed = completed,
                workoutType = workoutType,
                workoutMinutes = workoutMinutes,
                existingLog = ready.selectedLog
            )
            if (result.isSuccess) {
                if (completed) {
                    emitCelebrationIfProgressed(
                        before = before,
                        after = before.copy(workoutDone = true),
                        streakDays = ready.streakDays,
                        burstLabel = "Spor Tamamlandı! +30 XP",
                        xpGain = 30
                    )
                } else {
                    _snackbarMessages.tryEmit("Spor kaydı güncellendi.")
                }
            } else {
                _snackbarMessages.tryEmit("Spor durumu kaydedilemedi.")
            }
            _isSaving.value = false
        }
    }

    fun addOrUpdateMeal(
        editingMealId: String?,
        mealType: MealType,
        contents: String,
        calories: Int,
        onSavedMealId: ((String) -> Unit)? = null
    ) {
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val before = ready.missionProgress
        val dateKey = ready.selectedDateKey

        viewModelScope.launch {
            _isSaving.value = true
            if (editingMealId.isNullOrBlank()) {
                val result = repository.addMeal(currentUserId, dateKey, mealType, contents, calories)
                if (result.isSuccess) {
                    val newId = result.getOrNull().orEmpty()
                    if (newId.isNotBlank()) {
                        onSavedMealId?.invoke(newId)
                    }
                    emitCelebrationIfProgressed(
                        before = before,
                        after = before.copy(mealsDone = true),
                        streakDays = ready.streakDays,
                        burstLabel = "Öğün Eklendi! +25 XP",
                        xpGain = 25
                    )
                } else {
                    _snackbarMessages.tryEmit("Öğün kaydedilemedi.")
                }
            } else {
                val result = repository.updateMeal(currentUserId, editingMealId, mealType, contents, calories)
                if (result.isSuccess) {
                    onSavedMealId?.invoke(editingMealId)
                    _snackbarMessages.tryEmit("Öğün güncellendi.")
                } else {
                    _snackbarMessages.tryEmit("Öğün kaydedilemedi.")
                }
            }
            _isSaving.value = false
        }
    }

    fun deleteMeal(mealId: String, onDeleted: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val result = repository.deleteMeal(currentUserId, mealId)
            if (result.isSuccess) {
                onDeleted?.invoke(mealId)
            } else {
                _snackbarMessages.tryEmit("Öğün silinemedi.")
            }
        }
    }

    fun adjustManualSteps(deltaSteps: Int) {
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val existingLog = ready.selectedLog
        val currentSensor = (existingLog?.sensorSteps ?: 0L).toInt()
        val currentManual = (existingLog?.manualStepOffset ?: 0L).toInt()
        val newTotal = (currentSensor + currentManual + deltaSteps).coerceIn(0, 250000)
        val newManual = newTotal - currentSensor
        commitStepsUpdate(ready, currentSensor, newManual, celebrateIfGoalHit = deltaSteps > 0)
    }

    fun setExactTotalSteps(targetTotalSteps: Int) {
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val existingLog = ready.selectedLog
        val currentSensor = (existingLog?.sensorSteps ?: 0L).toInt()
        val clampedTotal = targetTotalSteps.coerceIn(0, 250000)
        val newManual = clampedTotal - currentSensor
        commitStepsUpdate(ready, currentSensor, newManual, celebrateIfGoalHit = true)
    }

    fun onHardwareSensorStepsChanged(dateKey: String, sensorSteps: Int) {
        val prev = lastSyncedSensorSteps
        if (prev != null && prev.first == dateKey && abs(prev.second - sensorSteps) < 10) {
            return
        }
        val ready = uiState.value as? TrackerUiState.Ready ?: return
        val logForDate = ready.allLogs.firstOrNull { it.dateKey == dateKey }
        val existingSensor = (logForDate?.sensorSteps ?: 0L).toInt()
        if (sensorSteps <= existingSensor) return

        lastSyncedSensorSteps = dateKey to sensorSteps
        val manualOffset = (logForDate?.manualStepOffset ?: 0L).toInt()
        val stepGoal = (ready.profile?.dailyStepGoal ?: 8000L).toInt()
        val before = HealthMetricsCalculator.evaluateMissions(
            log = logForDate,
            mealsForDay = ready.allMeals.filter { it.dateKey == dateKey },
            stepGoal = stepGoal
        )
        val totalAfter = (sensorSteps + manualOffset).coerceAtLeast(0)

        viewModelScope.launch {
            val result = repository.saveSteps(currentUserId, dateKey, sensorSteps, manualOffset, logForDate)
            if (result.isSuccess && !before.stepsDone && totalAfter >= stepGoal && dateKey == ready.selectedDateKey) {
                emitCelebrationIfProgressed(
                    before = before,
                    after = before.copy(stepsDone = true),
                    streakDays = ready.streakDays,
                    burstLabel = "Adım Hedefi Tamam! +30 XP",
                    xpGain = 30
                )
            }
        }
    }

    private fun commitStepsUpdate(
        ready: TrackerUiState.Ready,
        sensorSteps: Int,
        manualOffset: Int,
        celebrateIfGoalHit: Boolean
    ) {
        val before = ready.missionProgress
        val stepGoal = (ready.profile?.dailyStepGoal ?: 8000L).toInt()
        val totalAfter = (sensorSteps + manualOffset).coerceAtLeast(0)

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveSteps(
                userId = currentUserId,
                dateKey = ready.selectedDateKey,
                sensorSteps = sensorSteps,
                manualStepOffset = manualOffset,
                existingLog = ready.selectedLog
            )
            if (result.isSuccess && celebrateIfGoalHit && totalAfter >= stepGoal) {
                emitCelebrationIfProgressed(
                    before = before,
                    after = before.copy(stepsDone = true),
                    streakDays = ready.streakDays,
                    burstLabel = "Adım Hedefi Tamam! +30 XP",
                    xpGain = 30
                )
            } else if (result.isFailure) {
                _snackbarMessages.tryEmit("Adım sayısı kaydedilemedi.")
            }
            _isSaving.value = false
        }
    }

    private fun emitCelebrationIfProgressed(
        before: MissionProgress,
        after: MissionProgress,
        streakDays: Int,
        burstLabel: String,
        xpGain: Int
    ) {
        if (before.completedCount < 4 && after.completedCount == 4) {
            val updatedStreak = if (before.completedCount < 2) streakDays + 1 else streakDays.coerceAtLeast(1)
            _confettiEvents.tryEmit(
                ConfettiEvent.FullDayCelebration(
                    streakDays = updatedStreak,
                    totalXp = after.xpEarned
                )
            )
        } else {
            _confettiEvents.tryEmit(ConfettiEvent.MissionBurst(burstLabel, xpGain))
        }
    }

    private companion object {
        const val TAG = "TrackerVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
