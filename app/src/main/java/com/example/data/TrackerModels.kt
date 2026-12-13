package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

enum class MealType(val labelTr: String, val emojiTag: String) {
    BREAKFAST("Kahvaltı", "Sabah Enerjisi"),
    LUNCH("Öğle Yemeği", "Gün Ortası"),
    DINNER("Akşam Yemeği", "Hafif Final"),
    SNACK("Ara Öğün", "Kıvılcım Atıştırma");

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: SNACK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val heightCm: Double = 170.0,
    val startWeightKg: Double = 75.0,
    val targetWeightKg: Double = 68.0,
    val targetDays: Long = 60L,
    val goalStartDate: String = DateKeys.todayKey(),
    val dailyStepGoal: Long = 8000L,
    val customCalorieGoal: Long = 0L,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val weightKg: Double? = null,
    val workoutCompleted: Boolean = false,
    val workoutType: String = "",
    val workoutMinutes: Long = 0L,
    val sensorSteps: Long = 0L,
    val manualStepOffset: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalSteps: Int
        get() = max(0L, sensorSteps + manualStepOffset).toInt()
}

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val contents: String = "",
    val calories: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMealType(): MealType = MealType.fromRaw(mealType)
}

enum class BmiCategory(val labelTr: String, val tipTr: String) {
    UNDERWEIGHT("Zayıf", "Sağlıklı ve dengeli kalori fazlasıyla güçlenebilirsin."),
    NORMAL("Normal", "Harika dengedesin! Ritmini ve formunu korumaya devam et."),
    OVERWEIGHT("Fazla Kilolu", "Düzenli adımlar ve dengeli öğünlerle hedefine hızla yaklaşırsın."),
    OBESE("Obezite", "Her gün atacağın küçük ve istikrarlı adımlar büyük fark yaratır.")
}

data class CaloriePlan(
    val dailyTargetKcal: Int,
    val estimatedMaintenanceKcal: Int,
    val dailyDeltaKcal: Int,
    val isCustomOverride: Boolean,
    val isAggressivePace: Boolean
)

data class DayChainItem(
    val dateKey: String,
    val shortDayLabel: String,
    val dayNumber: String,
    val completedMissions: Int,
    val isToday: Boolean,
    val isSelected: Boolean
) {
    val hasStreakActivity: Boolean get() = completedMissions >= 2
    val isFullFireDay: Boolean get() = completedMissions >= 4
}

data class MissionProgress(
    val weightDone: Boolean,
    val mealsDone: Boolean,
    val workoutDone: Boolean,
    val stepsDone: Boolean
) {
    val completedCount: Int
        get() = listOf(weightDone, mealsDone, workoutDone, stepsDone).count { it }
    val xpEarned: Int
        get() = (if (weightDone) 25 else 0) +
            (if (mealsDone) 25 else 0) +
            (if (workoutDone) 30 else 0) +
            (if (stepsDone) 30 else 0) +
            (if (completedCount == 4) 40 else 0)
}

object DateKeys {
    private val keyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val shortDayTr = ThreadLocal.withInitial {
        SimpleDateFormat("EEE", Locale("tr", "TR"))
    }
    private val readableTr = ThreadLocal.withInitial {
        SimpleDateFormat("d MMMM EEEE", Locale("tr", "TR"))
    }
    private val shortDateTr = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM", Locale("tr", "TR"))
    }

    fun todayKey(): String = keyFormat.get()!!.format(Date())

    fun offsetFromToday(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return keyFormat.get()!!.format(cal.time)
    }

    fun parseDate(dateKey: String): Date? = runCatching {
        keyFormat.get()!!.parse(dateKey)
    }.getOrNull()

    fun formatReadableTr(dateKey: String): String {
        val date = parseDate(dateKey) ?: return dateKey
        return readableTr.get()!!.format(date)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("tr", "TR")) else it.toString() }
    }

    fun formatShortTr(dateKey: String): String {
        val date = parseDate(dateKey) ?: return dateKey
        return shortDateTr.get()!!.format(date)
    }

    fun shortWeekdayTr(dateKey: String): String {
        val date = parseDate(dateKey) ?: return ""
        return shortDayTr.get()!!.format(date)
            .replace(".", "")
            .take(3)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("tr", "TR")) else it.toString() }
    }

    fun dayNumber(dateKey: String): String = dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }

    fun daysBetween(startKey: String, endKey: String): Int {
        val start = parseDate(startKey) ?: return 0
        val end = parseDate(endKey) ?: return 0
        val diffMillis = end.time - start.time
        return (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
    }
}

object HealthMetricsCalculator {

    fun calculateBmi(weightKg: Double, heightCm: Double): Double {
        if (heightCm <= 0.0 || weightKg <= 0.0) return 0.0
        val heightM = heightCm / 100.0
        return weightKg / heightM.pow(2.0)
    }

    fun bmiCategory(bmi: Double): BmiCategory = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 25.0 -> BmiCategory.NORMAL
        bmi < 30.0 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESE
    }

    fun calculateCaloriePlan(
        currentWeightKg: Double,
        heightCm: Double,
        targetWeightKg: Double,
        targetDays: Int,
        customCalorieGoal: Int
    ): CaloriePlan {
        // Balanced maintenance estimate based on weight & height (Mifflin-St Jeor neutral midpoint * 1.375)
        val bmrEstimate = (10.0 * currentWeightKg) + (6.25 * heightCm) - 180.0
        val maintenance = (bmrEstimate * 1.375).roundToInt().coerceIn(1450, 3400)

        val safeDays = targetDays.coerceAtLeast(1)
        val kgDiff = targetWeightKg - currentWeightKg // negative = losing weight
        val rawDailyDelta = ((kgDiff * 7700.0) / safeDays).roundToInt()
        val isAggressive = abs(rawDailyDelta) > 900

        if (customCalorieGoal > 0) {
            return CaloriePlan(
                dailyTargetKcal = customCalorieGoal.coerceIn(1000, 6000),
                estimatedMaintenanceKcal = maintenance,
                dailyDeltaKcal = customCalorieGoal - maintenance,
                isCustomOverride = true,
                isAggressivePace = isAggressive
            )
        }

        val clampedDelta = rawDailyDelta.coerceIn(-1000, 800)
        val recommended = (maintenance + clampedDelta).coerceIn(1200, 3800)
        return CaloriePlan(
            dailyTargetKcal = recommended,
            estimatedMaintenanceKcal = maintenance,
            dailyDeltaKcal = recommended - maintenance,
            isCustomOverride = false,
            isAggressivePace = isAggressive
        )
    }

    fun remainingGoalDays(goalStartDate: String, targetDays: Int, todayKey: String = DateKeys.todayKey()): Int {
        val elapsed = DateKeys.daysBetween(goalStartDate, todayKey).coerceAtLeast(0)
        return (targetDays - elapsed).coerceAtLeast(0)
    }

    fun evaluateMissions(
        log: DailyLog?,
        mealsForDay: List<MealEntry>,
        stepGoal: Int
    ): MissionProgress {
        val weightDone = log?.weightKg != null
        val mealsDone = mealsForDay.isNotEmpty()
        val workoutDone = log?.workoutCompleted == true
        val stepsDone = (log?.totalSteps ?: 0) >= stepGoal.coerceAtLeast(500)
        return MissionProgress(
            weightDone = weightDone,
            mealsDone = mealsDone,
            workoutDone = workoutDone,
            stepsDone = stepsDone
        )
    }

    fun computeCurrentStreak(
        logsByDate: Map<String, DailyLog>,
        mealsByDate: Map<String, List<MealEntry>>,
        stepGoal: Int
    ): Int {
        val today = DateKeys.todayKey()
        val todayMissions = evaluateMissions(logsByDate[today], mealsByDate[today].orEmpty(), stepGoal)
        var offset = if (todayMissions.completedCount >= 2) 0 else -1
        var streak = 0
        while (offset > -365) {
            val key = DateKeys.offsetFromToday(offset)
            val progress = evaluateMissions(logsByDate[key], mealsByDate[key].orEmpty(), stepGoal)
            if (progress.completedCount >= 2) {
                streak++
                offset--
            } else {
                break
            }
        }
        return streak
    }

    fun buildMascotMessage(
        name: String,
        missionProgress: MissionProgress,
        streakDays: Int,
        consumedKcal: Int,
        targetKcal: Int,
        steps: Int,
        stepGoal: Int
    ): Pair<String, String> {
        val greeting = if (name.isNotBlank()) name.trim().split(" ").first() else "Şampiyon"
        return when (missionProgress.completedCount) {
            4 -> "Alev Alev Yanıyorsun, $greeting!" to
                "Bugünün 4 görevini de harika tamamladın! ${streakDays.coerceAtLeast(1)} günlük serin parlıyor!"
            3 -> {
                val missing = when {
                    !missionProgress.weightDone -> "güncel kilonu kaydetmek"
                    !missionProgress.mealsDone -> "bir öğün eklemek"
                    !missionProgress.workoutDone -> "günlük sporunu işaretlemek"
                    else -> "adım hedefini tamamlamak"
                }
                "Zirveye Tek Adım Kaldı!" to
                    "Harika gidiyorsun $greeting! Konfetiyi patlatmak için sadece $missing kaldı."
            }
            2 -> "Serin Güvende, Ritmi Artır!" to
                "Bugünkü seriyi kaptın! Kalan 2 görevi de tamamla, tam alev ödülünü al."
            1 -> "Kıvılcım Çaktı, Devam Et!" to
                "Süper başlangıç $greeting! Bir görev daha tamamla ve bugünün alevli serisini kilitle."
            else -> {
                val stepHint = if (steps > 0) "Şimdiden $steps adım attın ($stepGoal hedefi)!" else "İlk göreve dokunarak günü ateşle!"
                "Hadi Başlayalım, $greeting!" to
                    "$stepHint Bugünkü hedefin $targetKcal kcal, Kıvılcım yanında!"
            }
        }
    }
}
