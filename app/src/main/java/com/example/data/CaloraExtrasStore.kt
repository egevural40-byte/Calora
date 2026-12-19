package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * Persistent companion store for Calora v2.0 features (meal photos & macros, weekly meal plan,
 * completed plan slots, custom weekly workouts, water intake & reminder config, theme, AI key).
 *
 * Kept separate from Firestore documents so existing cloud schemas and firestore.rules remain
 * 100% intact and untouched.
 */
object CaloraExtrasStore {

    const val PREFS_NAME = "calora_extras_store"
    private const val KEY_MEAL_EXTRAS = "meal_extras_json"
    private const val KEY_MEAL_PLANS = "meal_plans_json"
    private const val KEY_COMPLETED_SLOTS = "completed_plan_slots_json"
    private const val KEY_WORKOUT_PLANS = "workout_plans_json"
    private const val KEY_WATER_BY_DATE = "water_by_date_json"
    private const val KEY_WATER_CONFIG = "water_config_json"
    private const val KEY_DARK_MODE = "dark_mode_enabled"
    private const val KEY_GEMINI_KEY = "gemini_api_key"

    private val lock = Any()
    @Volatile
    private var prefs: SharedPreferences? = null
    @Volatile
    private var listenerRegistered = false

    private val _state = MutableStateFlow(CaloraExtrasState())
    val state: StateFlow<CaloraExtrasState> = _state.asStateFlow()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        synchronized(lock) {
            prefs?.let { _state.value = readAll(it) }
        }
    }

    fun init(context: Context): CaloraExtrasStore {
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(lock) {
            if (prefs == null) {
                prefs = appPrefs
                _state.value = readAll(appPrefs)
            }
            if (!listenerRegistered) {
                appPrefs.registerOnSharedPreferenceChangeListener(prefListener)
                listenerRegistered = true
            }
        }
        return this
    }

    fun reload(context: Context) {
        init(context)
        synchronized(lock) {
            prefs?.let { _state.value = readAll(it) }
        }
    }

    private fun requirePrefs(context: Context): SharedPreferences {
        init(context)
        return checkNotNull(prefs)
    }

    fun saveMealExtra(context: Context, extra: MealExtra) {
        val p = requirePrefs(context)
        synchronized(lock) {
            val current = _state.value.mealExtras.toMutableMap()
            current[extra.mealId] = extra
            p.edit().putString(KEY_MEAL_EXTRAS, encodeMealExtras(current)).apply()
            _state.value = _state.value.copy(mealExtras = current)
        }
    }

    fun deleteMealExtra(context: Context, mealId: String) {
        val p = requirePrefs(context)
        synchronized(lock) {
            if (!_state.value.mealExtras.containsKey(mealId)) return
            val current = _state.value.mealExtras.toMutableMap()
            current.remove(mealId)
            p.edit().putString(KEY_MEAL_EXTRAS, encodeMealExtras(current)).apply()
            _state.value = _state.value.copy(mealExtras = current)
        }
    }

    fun upsertMealPlan(context: Context, item: WeeklyMealPlanItem): WeeklyMealPlanItem {
        val p = requirePrefs(context)
        val normalized = if (item.id.isBlank()) {
            item.copy(id = "mp_${UUID.randomUUID().toString().take(10)}")
        } else {
            item
        }
        synchronized(lock) {
            val current = _state.value.mealPlans.toMutableList()
            val idx = current.indexOfFirst { it.id == normalized.id }
            if (idx >= 0) {
                current[idx] = normalized
            } else {
                current.add(normalized)
            }
            p.edit().putString(KEY_MEAL_PLANS, encodeMealPlans(current)).apply()
            _state.value = _state.value.copy(mealPlans = current)
        }
        return normalized
    }

    fun deleteMealPlan(context: Context, planId: String) {
        val p = requirePrefs(context)
        synchronized(lock) {
            val current = _state.value.mealPlans.filterNot { it.id == planId }
            p.edit().putString(KEY_MEAL_PLANS, encodeMealPlans(current)).apply()
            _state.value = _state.value.copy(mealPlans = current)
        }
    }

    fun setPlanSlotCompleted(context: Context, dateKey: String, planId: String, completed: Boolean) {
        val p = requirePrefs(context)
        synchronized(lock) {
            val map = _state.value.completedPlanSlotsByDate.toMutableMap()
            val set = map[dateKey].orEmpty().toMutableSet()
            if (completed) set.add(planId) else set.remove(planId)
            map[dateKey] = set
            p.edit().putString(KEY_COMPLETED_SLOTS, encodeCompletedSlots(map)).apply()
            _state.value = _state.value.copy(completedPlanSlotsByDate = map)
        }
    }

    fun saveWorkoutDayPlan(context: Context, plan: WorkoutDayPlan) {
        val p = requirePrefs(context)
        synchronized(lock) {
            val map = _state.value.workoutPlans.toMutableMap()
            map[plan.dayOfWeek] = plan
            p.edit().putString(KEY_WORKOUT_PLANS, encodeWorkoutPlans(map)).apply()
            _state.value = _state.value.copy(workoutPlans = map)
        }
    }

    fun addWaterMl(context: Context, dateKey: String, deltaMl: Int): Int {
        val p = requirePrefs(context)
        return synchronized(lock) {
            val map = _state.value.waterByDate.toMutableMap()
            val next = ((map[dateKey] ?: 0) + deltaMl).coerceIn(0, 15000)
            map[dateKey] = next
            p.edit().putString(KEY_WATER_BY_DATE, encodeWaterByDate(map)).apply()
            _state.value = _state.value.copy(waterByDate = map)
            next
        }
    }

    fun setWaterMl(context: Context, dateKey: String, totalMl: Int) {
        val p = requirePrefs(context)
        synchronized(lock) {
            val map = _state.value.waterByDate.toMutableMap()
            map[dateKey] = totalMl.coerceIn(0, 15000)
            p.edit().putString(KEY_WATER_BY_DATE, encodeWaterByDate(map)).apply()
            _state.value = _state.value.copy(waterByDate = map)
        }
    }

    fun updateWaterConfig(context: Context, config: WaterReminderConfig) {
        val p = requirePrefs(context)
        val safe = config.copy(
            dailyGoalMl = config.dailyGoalMl.coerceIn(500, 10000),
            glassSizeMl = config.glassSizeMl.coerceIn(100, 1000),
            intervalMinutes = config.intervalMinutes.coerceIn(30, 360),
            startHour = config.startHour.coerceIn(5, 21),
            endHour = config.endHour.coerceIn(config.startHour.coerceIn(5, 21) + 1, 23)
        )
        synchronized(lock) {
            p.edit().putString(KEY_WATER_CONFIG, encodeWaterConfig(safe)).apply()
            _state.value = _state.value.copy(waterConfig = safe)
        }
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        val p = requirePrefs(context)
        synchronized(lock) {
            p.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
            _state.value = _state.value.copy(darkModeEnabled = enabled)
        }
    }

    fun setGeminiApiKey(context: Context, key: String) {
        val p = requirePrefs(context)
        val trimmed = key.trim()
        synchronized(lock) {
            p.edit().putString(KEY_GEMINI_KEY, trimmed).apply()
            _state.value = _state.value.copy(geminiApiKey = trimmed)
        }
    }

    fun resolveNextUpcomingSummary(
        context: Context,
        nowCal: Calendar = Calendar.getInstance()
    ): String {
        init(context)
        return resolveNextUpcomingSummary(_state.value, nowCal)
    }

    fun resolveNextUpcomingSummary(
        extras: CaloraExtrasState,
        nowCal: Calendar = Calendar.getInstance()
    ): String {
        val todayIso = WeekDayUtils.isoDayFromCalendar(nowCal)
        val todayKey = String.format(
            java.util.Locale.US,
            "%04d-%02d-%02d",
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH) + 1,
            nowCal.get(Calendar.DAY_OF_MONTH)
        )
        val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val completedSlots = extras.completedSlotsForDate(todayKey)

        data class UpcomingItem(val minuteOfDay: Int, val label: String)

        val candidates = mutableListOf<UpcomingItem>()

        extras.plansForDay(todayIso)
            .filterNot { completedSlots.contains(it.id) }
            .forEach { plan ->
                val minute = plan.reminderHour * 60 + plan.reminderMinute
                candidates.add(
                    UpcomingItem(
                        minuteOfDay = minute,
                        label = "${plan.formattedTime()} ${plan.mealType.labelTr}: ${plan.title}"
                    )
                )
            }

        val workout = extras.workoutForDay(todayIso)
        if (workout.exercises.isNotEmpty()) {
            val minute = workout.reminderHour * 60 + workout.reminderMinute
            val title = workout.title.ifBlank { "Antrenman (${workout.exercises.size} hareket)" }
            candidates.add(
                UpcomingItem(
                    minuteOfDay = minute,
                    label = "${workout.formattedTime()} Spor: $title"
                )
            )
        }

        val upcoming = candidates.filter { it.minuteOfDay >= nowMinutes - 15 }
            .minByOrNull { it.minuteOfDay }
            ?: candidates.minByOrNull { it.minuteOfDay }

        return upcoming?.label ?: "Öğün veya antrenman planla"
    }

    private fun readAll(p: SharedPreferences): CaloraExtrasState = CaloraExtrasState(
        mealExtras = decodeMealExtras(p.getString(KEY_MEAL_EXTRAS, null)),
        mealPlans = decodeMealPlans(p.getString(KEY_MEAL_PLANS, null)),
        completedPlanSlotsByDate = decodeCompletedSlots(p.getString(KEY_COMPLETED_SLOTS, null)),
        workoutPlans = decodeWorkoutPlans(p.getString(KEY_WORKOUT_PLANS, null)),
        waterByDate = decodeWaterByDate(p.getString(KEY_WATER_BY_DATE, null)),
        waterConfig = decodeWaterConfig(p.getString(KEY_WATER_CONFIG, null)),
        darkModeEnabled = p.getBoolean(KEY_DARK_MODE, false),
        geminiApiKey = p.getString(KEY_GEMINI_KEY, "").orEmpty()
    )

    internal fun encodeMealExtras(map: Map<String, MealExtra>): String {
        val obj = JSONObject()
        map.forEach { (id, extra) ->
            obj.put(
                id,
                JSONObject().apply {
                    put("mealId", extra.mealId)
                    if (extra.photoPath != null) put("photoPath", extra.photoPath)
                    put("portionText", extra.portionText)
                    put("proteinG", extra.proteinG)
                    put("carbsG", extra.carbsG)
                    put("fatG", extra.fatG)
                    put("loggedTimeText", extra.loggedTimeText)
                    if (extra.fromPlanSlotId != null) put("fromPlanSlotId", extra.fromPlanSlotId)
                }
            )
        }
        return obj.toString()
    }

    internal fun decodeMealExtras(raw: String?): Map<String, MealExtra> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, MealExtra>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                result[key] = MealExtra(
                    mealId = item.optString("mealId", key),
                    photoPath = item.optString("photoPath", "").ifBlank { null },
                    portionText = item.optString("portionText", ""),
                    proteinG = item.optInt("proteinG", 0),
                    carbsG = item.optInt("carbsG", 0),
                    fatG = item.optInt("fatG", 0),
                    loggedTimeText = item.optString("loggedTimeText", ""),
                    fromPlanSlotId = item.optString("fromPlanSlotId", "").ifBlank { null }
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    internal fun encodeMealPlans(list: List<WeeklyMealPlanItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dayOfWeek", item.dayOfWeek)
                    put("mealType", item.mealType.name)
                    put("title", item.title)
                    put("estimatedCalories", item.estimatedCalories)
                    put("reminderHour", item.reminderHour)
                    put("reminderMinute", item.reminderMinute)
                    put("reminderEnabled", item.reminderEnabled)
                }
            )
        }
        return arr.toString()
    }

    internal fun decodeMealPlans(raw: String?): List<WeeklyMealPlanItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    if (id.isBlank()) continue
                    add(
                        WeeklyMealPlanItem(
                            id = id,
                            dayOfWeek = obj.optInt("dayOfWeek", 1).coerceIn(1, 7),
                            mealType = MealType.fromRaw(obj.optString("mealType")),
                            title = obj.optString("title", ""),
                            estimatedCalories = obj.optInt("estimatedCalories", 0).coerceAtLeast(0),
                            reminderHour = obj.optInt("reminderHour", 12).coerceIn(0, 23),
                            reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59),
                            reminderEnabled = obj.optBoolean("reminderEnabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCompletedSlots(map: Map<String, Set<String>>): String {
        val obj = JSONObject()
        map.forEach { (dateKey, slots) ->
            val arr = JSONArray()
            slots.forEach { arr.put(it) }
            obj.put(dateKey, arr)
        }
        return obj.toString()
    }

    private fun decodeCompletedSlots(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Set<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val arr = obj.optJSONArray(dateKey) ?: continue
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "")
                    if (id.isNotBlank()) set.add(id)
                }
                result[dateKey] = set
            }
            result
        }.getOrDefault(emptyMap())
    }

    internal fun encodeWorkoutPlans(map: Map<Int, WorkoutDayPlan>): String {
        val obj = JSONObject()
        map.forEach { (day, plan) ->
            val exArr = JSONArray()
            plan.exercises.forEach { ex ->
                exArr.put(
                    JSONObject().apply {
                        put("id", ex.id)
                        put("name", ex.name)
                        put("sets", ex.sets)
                        put("targetValue", ex.targetValue)
                        put("isTimedSeconds", ex.isTimedSeconds)
                        put("restSeconds", ex.restSeconds)
                    }
                )
            }
            obj.put(
                day.toString(),
                JSONObject().apply {
                    put("dayOfWeek", plan.dayOfWeek)
                    put("title", plan.title)
                    put("reminderHour", plan.reminderHour)
                    put("reminderMinute", plan.reminderMinute)
                    put("reminderEnabled", plan.reminderEnabled)
                    put("exercises", exArr)
                }
            )
        }
        return obj.toString()
    }

    internal fun decodeWorkoutPlans(raw: String?): Map<Int, WorkoutDayPlan> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, WorkoutDayPlan>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                val day = item.optInt("dayOfWeek", key.toIntOrNull() ?: 1).coerceIn(1, 7)
                val exArr = item.optJSONArray("exercises") ?: JSONArray()
                val exercises = buildList(exArr.length()) {
                    for (i in 0 until exArr.length()) {
                        val exObj = exArr.optJSONObject(i) ?: continue
                        val id = exObj.optString("id", "ex_$i")
                        val name = exObj.optString("name", "")
                        if (name.isBlank()) continue
                        add(
                            PlannedExercise(
                                id = id,
                                name = name,
                                sets = exObj.optInt("sets", 3).coerceIn(1, 20),
                                targetValue = exObj.optInt("targetValue", 10).coerceIn(1, 600),
                                isTimedSeconds = exObj.optBoolean("isTimedSeconds", false),
                                restSeconds = exObj.optInt("restSeconds", 45).coerceIn(5, 600)
                            )
                        )
                    }
                }
                result[day] = WorkoutDayPlan(
                    dayOfWeek = day,
                    title = item.optString("title", ""),
                    reminderHour = item.optInt("reminderHour", 18).coerceIn(0, 23),
                    reminderMinute = item.optInt("reminderMinute", 30).coerceIn(0, 59),
                    reminderEnabled = item.optBoolean("reminderEnabled", false),
                    exercises = exercises
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeWaterByDate(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (dateKey, ml) -> obj.put(dateKey, ml) }
        return obj.toString()
    }

    private fun decodeWaterByDate(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                result[dateKey] = obj.optInt(dateKey, 0).coerceAtLeast(0)
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeWaterConfig(config: WaterReminderConfig): String = JSONObject().apply {
        put("dailyGoalMl", config.dailyGoalMl)
        put("glassSizeMl", config.glassSizeMl)
        put("enabled", config.enabled)
        put("intervalMinutes", config.intervalMinutes)
        put("startHour", config.startHour)
        put("endHour", config.endHour)
    }.toString()

    private fun decodeWaterConfig(raw: String?): WaterReminderConfig {
        if (raw.isNullOrBlank()) return WaterReminderConfig()
        return runCatching {
            val obj = JSONObject(raw)
            WaterReminderConfig(
                dailyGoalMl = obj.optInt("dailyGoalMl", 2500).coerceIn(500, 10000),
                glassSizeMl = obj.optInt("glassSizeMl", 250).coerceIn(100, 1000),
                enabled = obj.optBoolean("enabled", true),
                intervalMinutes = obj.optInt("intervalMinutes", 120).coerceIn(30, 360),
                startHour = obj.optInt("startHour", 9).coerceIn(5, 21),
                endHour = obj.optInt("endHour", 22).coerceIn(6, 23)
            )
        }.getOrDefault(WaterReminderConfig())
    }
}
