package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MealExtra(
    val mealId: String,
    val photoPath: String? = null,
    val portionText: String = "",
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val loggedTimeText: String = "",
    val fromPlanSlotId: String? = null
)

data class MealExtrasInput(
    val photoPath: String? = null,
    val portionText: String = "",
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val loggedTimeText: String = "",
    val linkedPlanSlotId: String? = null
)

data class WeeklyMealPlanItem(
    val id: String,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val mealType: MealType,
    val title: String,
    val estimatedCalories: Int,
    val reminderHour: Int,
    val reminderMinute: Int,
    val reminderEnabled: Boolean = true
) {
    fun formattedTime(): String =
        String.format(Locale.US, "%02d:%02d", reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
}

data class PlannedExercise(
    val id: String,
    val name: String,
    val sets: Int = 3,
    val targetValue: Int = 10,
    val isTimedSeconds: Boolean = false,
    val restSeconds: Int = 45
) {
    fun targetLabel(): String = if (isTimedSeconds) "$targetValue sn" else "$targetValue tekrar"
}

data class WorkoutDayPlan(
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val title: String = "",
    val reminderHour: Int = 18,
    val reminderMinute: Int = 30,
    val reminderEnabled: Boolean = false,
    val exercises: List<PlannedExercise> = emptyList()
) {
    fun formattedTime(): String =
        String.format(Locale.US, "%02d:%02d", reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
}

data class WaterReminderConfig(
    val dailyGoalMl: Int = 2500,
    val glassSizeMl: Int = 250,
    val enabled: Boolean = true,
    val intervalMinutes: Int = 120,
    val startHour: Int = 9,
    val endHour: Int = 22
)

data class CaloraExtrasState(
    val mealExtras: Map<String, MealExtra> = emptyMap(),
    val mealPlans: List<WeeklyMealPlanItem> = emptyList(),
    val completedPlanSlotsByDate: Map<String, Set<String>> = emptyMap(),
    val workoutPlans: Map<Int, WorkoutDayPlan> = emptyMap(),
    val waterByDate: Map<String, Int> = emptyMap(),
    val waterConfig: WaterReminderConfig = WaterReminderConfig(),
    val darkModeEnabled: Boolean = false,
    val geminiApiKey: String = ""
) {
    fun waterForDate(dateKey: String): Int = waterByDate[dateKey] ?: 0
    fun completedSlotsForDate(dateKey: String): Set<String> = completedPlanSlotsByDate[dateKey].orEmpty()
    fun plansForDay(dayOfWeek: Int): List<WeeklyMealPlanItem> =
        mealPlans
            .filter { it.dayOfWeek == dayOfWeek }
            .sortedWith(compareBy({ it.reminderHour }, { it.reminderMinute }, { it.mealType.ordinal }))

    fun workoutForDay(dayOfWeek: Int): WorkoutDayPlan =
        workoutPlans[dayOfWeek] ?: WorkoutDayPlan(dayOfWeek = dayOfWeek)
}

object WeekDayUtils {
    val isoDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7)

    fun isoDayFromCalendar(cal: Calendar): Int = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun calendarDayFromIso(isoDay: Int): Int = when (isoDay) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        7 -> Calendar.SUNDAY
        else -> Calendar.MONDAY
    }

    fun todayIsoDayOfWeek(): Int = isoDayFromCalendar(Calendar.getInstance())

    fun isoDayFromDateKey(dateKey: String): Int {
        val date = DateKeys.parseDate(dateKey) ?: return todayIsoDayOfWeek()
        val cal = Calendar.getInstance().apply { time = date }
        return isoDayFromCalendar(cal)
    }

    fun shortLabelTr(isoDay: Int): String = when (isoDay) {
        1 -> "Pzt"
        2 -> "Sal"
        3 -> "Çar"
        4 -> "Per"
        5 -> "Cum"
        6 -> "Cmt"
        7 -> "Paz"
        else -> "Pzt"
    }

    fun fullLabelTr(isoDay: Int): String = when (isoDay) {
        1 -> "Pazartesi"
        2 -> "Salı"
        3 -> "Çarşamba"
        4 -> "Perşembe"
        5 -> "Cuma"
        6 -> "Cumartesi"
        7 -> "Pazar"
        else -> "Pazartesi"
    }

    fun currentTimeText(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    fun defaultMealTime(mealType: MealType): Pair<Int, Int> = when (mealType) {
        MealType.BREAKFAST -> 8 to 30
        MealType.LUNCH -> 13 to 0
        MealType.SNACK -> 16 to 30
        MealType.DINNER -> 19 to 30
    }
}
