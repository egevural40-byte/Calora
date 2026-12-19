package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local device-backed [TrackerDataSource] persisted in [SharedPreferences] so Calora works
 * completely offline without requiring cloud authentication.
 */
class LocalTrackerRepository(context: Context) : TrackerDataSource {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    private val profileFlow = MutableStateFlow<UserProfile?>(readProfile())
    private val logsFlow = MutableStateFlow<List<DailyLog>>(readLogs())
    private val mealsFlow = MutableStateFlow<List<MealEntry>>(readMeals())

    override fun observeProfile(userId: String): Flow<UserProfile?> = profileFlow

    override fun observeDailyLogs(userId: String): Flow<List<DailyLog>> =
        logsFlow.map { list -> list.sortedBy { it.dateKey } }

    override fun observeMeals(userId: String): Flow<List<MealEntry>> =
        mealsFlow.map { list -> list.sortedByDescending { it.id } }

    override suspend fun saveProfile(
        userId: String,
        displayName: String,
        heightCm: Double,
        startWeightKg: Double,
        targetWeightKg: Double,
        targetDays: Int,
        goalStartDate: String,
        dailyStepGoal: Int,
        customCalorieGoal: Int,
        existingProfile: UserProfile?
    ): Result<Unit> = runCatching {
        synchronized(lock) {
            val profile = UserProfile(
                id = "main",
                userId = userId,
                displayName = displayName.trim().take(80),
                heightCm = heightCm.coerceIn(80.0, 250.0),
                startWeightKg = startWeightKg.coerceIn(20.0, 350.0),
                targetWeightKg = targetWeightKg.coerceIn(20.0, 350.0),
                targetDays = targetDays.coerceIn(1, 1095).toLong(),
                goalStartDate = goalStartDate,
                dailyStepGoal = dailyStepGoal.coerceIn(500, 100000).toLong(),
                customCalorieGoal = customCalorieGoal.coerceIn(0, 10000).toLong(),
                onboardingCompleted = true
            )
            writeProfile(profile)
            profileFlow.value = profile
        }
    }

    override suspend fun saveDailyWeight(
        userId: String,
        dateKey: String,
        weightKg: Double,
        existingLog: DailyLog?
    ): Result<Unit> = runCatching {
        val safeWeight = weightKg.coerceIn(20.0, 350.0)
        upsertLog(dateKey) { current ->
            (current ?: DailyLog(id = dateKey, userId = userId, dateKey = dateKey)).copy(
                weightKg = safeWeight
            )
        }
    }

    override suspend fun saveDailyWorkout(
        userId: String,
        dateKey: String,
        completed: Boolean,
        workoutType: String,
        workoutMinutes: Int,
        existingLog: DailyLog?
    ): Result<Unit> = runCatching {
        val safeType = workoutType.trim().take(40)
        val safeMinutes = workoutMinutes.coerceIn(0, 600).toLong()
        upsertLog(dateKey) { current ->
            (current ?: DailyLog(id = dateKey, userId = userId, dateKey = dateKey)).copy(
                workoutCompleted = completed,
                workoutType = safeType,
                workoutMinutes = safeMinutes
            )
        }
    }

    override suspend fun saveSteps(
        userId: String,
        dateKey: String,
        sensorSteps: Int,
        manualStepOffset: Int,
        existingLog: DailyLog?
    ): Result<Unit> = runCatching {
        val safeSensor = sensorSteps.coerceIn(0, 250000).toLong()
        val safeManual = manualStepOffset.coerceIn(-250000, 250000).toLong()
        upsertLog(dateKey) { current ->
            (current ?: DailyLog(id = dateKey, userId = userId, dateKey = dateKey)).copy(
                sensorSteps = safeSensor,
                manualStepOffset = safeManual
            )
        }
    }

    override suspend fun addMeal(
        userId: String,
        dateKey: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<String> = runCatching {
        val safeContents = contents.trim().take(300)
        require(safeContents.isNotEmpty()) { "Öğün içeriği boş bırakılamaz." }
        val safeCalories = calories.coerceIn(0, 10000).toLong()
        synchronized(lock) {
            val id = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val entry = MealEntry(
                id = id,
                userId = userId,
                dateKey = dateKey,
                mealType = mealType.name,
                contents = safeContents,
                calories = safeCalories
            )
            val updated = listOf(entry) + mealsFlow.value
            writeMeals(updated)
            mealsFlow.value = updated
            id
        }
    }

    override suspend fun updateMeal(
        userId: String,
        mealId: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<Unit> = runCatching {
        require(mealId.isNotBlank()) { "Öğün kimliği geçersiz." }
        val safeContents = contents.trim().take(300)
        require(safeContents.isNotEmpty()) { "Öğün içeriği boş bırakılamaz." }
        val safeCalories = calories.coerceIn(0, 10000).toLong()
        synchronized(lock) {
            val updated = mealsFlow.value.map { meal ->
                if (meal.id == mealId) {
                    meal.copy(
                        mealType = mealType.name,
                        contents = safeContents,
                        calories = safeCalories
                    )
                } else {
                    meal
                }
            }
            writeMeals(updated)
            mealsFlow.value = updated
        }
    }

    override suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> = runCatching {
        require(mealId.isNotBlank()) { "Öğün kimliği geçersiz." }
        synchronized(lock) {
            val updated = mealsFlow.value.filterNot { it.id == mealId }
            writeMeals(updated)
            mealsFlow.value = updated
        }
    }

    private fun upsertLog(dateKey: String, transform: (DailyLog?) -> DailyLog) {
        synchronized(lock) {
            val currentList = logsFlow.value.toMutableList()
            val index = currentList.indexOfFirst { it.dateKey == dateKey }
            val existing = if (index >= 0) currentList[index] else null
            val next = transform(existing)
            if (index >= 0) {
                currentList[index] = next
            } else {
                currentList.add(next)
            }
            writeLogs(currentList)
            logsFlow.value = currentList
        }
    }

    private fun readProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            UserProfile(
                id = obj.optString("id", "main"),
                userId = obj.optString("userId", "local_user"),
                displayName = obj.optString("displayName", ""),
                heightCm = obj.optDouble("heightCm", 170.0),
                startWeightKg = obj.optDouble("startWeightKg", 75.0),
                targetWeightKg = obj.optDouble("targetWeightKg", 68.0),
                targetDays = obj.optLong("targetDays", 60L),
                goalStartDate = obj.optString("goalStartDate", DateKeys.todayKey()),
                dailyStepGoal = obj.optLong("dailyStepGoal", 8000L),
                customCalorieGoal = obj.optLong("customCalorieGoal", 0L),
                onboardingCompleted = obj.optBoolean("onboardingCompleted", false)
            )
        }.getOrNull()
    }

    private fun writeProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("id", profile.id)
            put("userId", profile.userId)
            put("displayName", profile.displayName)
            put("heightCm", profile.heightCm)
            put("startWeightKg", profile.startWeightKg)
            put("targetWeightKg", profile.targetWeightKg)
            put("targetDays", profile.targetDays)
            put("goalStartDate", profile.goalStartDate)
            put("dailyStepGoal", profile.dailyStepGoal)
            put("customCalorieGoal", profile.customCalorieGoal)
            put("onboardingCompleted", profile.onboardingCompleted)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun readLogs(): List<DailyLog> {
        val raw = prefs.getString(KEY_LOGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val dateKey = obj.optString("dateKey", "")
                    if (dateKey.isNotEmpty()) {
                        add(
                            DailyLog(
                                id = obj.optString("id", dateKey),
                                userId = obj.optString("userId", "local_user"),
                                dateKey = dateKey,
                                weightKg = if (obj.has("weightKg") && !obj.isNull("weightKg")) {
                                    obj.getDouble("weightKg")
                                } else null,
                                workoutCompleted = obj.optBoolean("workoutCompleted", false),
                                workoutType = obj.optString("workoutType", ""),
                                workoutMinutes = obj.optLong("workoutMinutes", 0L),
                                sensorSteps = obj.optLong("sensorSteps", 0L),
                                manualStepOffset = obj.optLong("manualStepOffset", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeLogs(logs: List<DailyLog>) {
        val arr = JSONArray()
        logs.forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("userId", log.userId)
                    put("dateKey", log.dateKey)
                    if (log.weightKg != null) put("weightKg", log.weightKg) else put("weightKg", JSONObject.NULL)
                    put("workoutCompleted", log.workoutCompleted)
                    put("workoutType", log.workoutType)
                    put("workoutMinutes", log.workoutMinutes)
                    put("sensorSteps", log.sensorSteps)
                    put("manualStepOffset", log.manualStepOffset)
                }
            )
        }
        prefs.edit().putString(KEY_LOGS, arr.toString()).apply()
    }

    private fun readMeals(): List<MealEntry> {
        val raw = prefs.getString(KEY_MEALS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id", "")
                    if (id.isNotEmpty()) {
                        add(
                            MealEntry(
                                id = id,
                                userId = obj.optString("userId", "local_user"),
                                dateKey = obj.optString("dateKey", ""),
                                mealType = obj.optString("mealType", MealType.BREAKFAST.name),
                                contents = obj.optString("contents", ""),
                                calories = obj.optLong("calories", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeMeals(meals: List<MealEntry>) {
        val arr = JSONArray()
        meals.forEach { meal ->
            arr.put(
                JSONObject().apply {
                    put("id", meal.id)
                    put("userId", meal.userId)
                    put("dateKey", meal.dateKey)
                    put("mealType", meal.mealType)
                    put("contents", meal.contents)
                    put("calories", meal.calories)
                }
            )
        }
        prefs.edit().putString(KEY_MEALS, arr.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "calora_local_store"
        const val KEY_PROFILE = "profile_json"
        const val KEY_LOGS = "daily_logs_json"
        const val KEY_MEALS = "meals_json"
    }
}
