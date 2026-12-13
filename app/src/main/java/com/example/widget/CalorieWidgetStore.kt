package com.example.widget

import android.content.Context
import java.util.Calendar
import java.util.Locale

data class CalorieWidgetSnapshot(
    val consumedCalories: Int,
    val targetCalories: Int,
    val dateKey: String
)

/**
 * Lightweight [SharedPreferences] store for the Calora home screen widget.
 * Automatically resets consumed calories to 0 when the calendar day rolls over.
 */
object CalorieWidgetStore {

    private const val PREFS_NAME = "calora_widget_prefs"
    private const val KEY_CONSUMED = "consumed_calories"
    private const val KEY_TARGET = "target_calories"
    private const val KEY_DATE = "date_key"
    const val DEFAULT_TARGET_KCAL = 2000

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun save(context: Context, consumedCalories: Int, targetCalories: Int) {
        val safeConsumed = consumedCalories.coerceAtLeast(0)
        val safeTarget = targetCalories.coerceIn(500, 10000)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CONSUMED, safeConsumed)
            .putInt(KEY_TARGET, safeTarget)
            .putString(KEY_DATE, todayDateKey())
            .apply()
    }

    fun read(context: Context): CalorieWidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayDateKey()
        val savedDate = prefs.getString(KEY_DATE, "") ?: ""
        val target = prefs.getInt(KEY_TARGET, DEFAULT_TARGET_KCAL).coerceIn(500, 10000)
        val consumed = if (savedDate == today) {
            prefs.getInt(KEY_CONSUMED, 0).coerceAtLeast(0)
        } else {
            0
        }
        return CalorieWidgetSnapshot(
            consumedCalories = consumed,
            targetCalories = target,
            dateKey = today
        )
    }
}
