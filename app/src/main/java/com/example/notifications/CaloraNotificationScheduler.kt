package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.CaloraExtrasStore
import com.example.data.WeekDayUtils
import com.example.data.WeeklyMealPlanItem
import com.example.data.WorkoutDayPlan
import java.util.Calendar
import kotlin.math.abs

object CaloraNotificationScheduler {

    const val CHANNEL_MEALS = "calora_meals"
    const val CHANNEL_WORKOUTS = "calora_workouts"
    const val CHANNEL_WATER = "calora_water"

    const val ACTION_MEAL_REMINDER = "com.example.calora.ACTION_MEAL_REMINDER"
    const val ACTION_WORKOUT_REMINDER = "com.example.calora.ACTION_WORKOUT_REMINDER"
    const val ACTION_WATER_REMINDER = "com.example.calora.ACTION_WATER_REMINDER"
    const val ACTION_ADD_WATER_FROM_NOTIF = "com.example.calora.ACTION_ADD_WATER_FROM_NOTIF"

    const val EXTRA_PLAN_ID = "extra_plan_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_WORKOUT_DAY = "extra_workout_day"
    const val EXTRA_OPEN_ACTION = "extra_open_action"
    const val OPEN_ACTIVE_WORKOUT = "open_active_workout"
    const val OPEN_MEAL_PHOTO = "open_meal_photo"

    private const val WATER_REQUEST_CODE = 3001
    private const val PREFS_ALARM_IDS = "calora_scheduled_alarm_ids"
    private const val KEY_MEAL_CODES = "meal_codes"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_MEALS,
                "Öğün Hatırlatıcıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Haftalık yemek planına göre öğün saati bildirimleri"
            },
            NotificationChannel(
                CHANNEL_WORKOUTS,
                "Antrenman Hatırlatıcıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Kişisel antrenman saati geldiğinde bildirim gönderir"
            },
            NotificationChannel(
                CHANNEL_WATER,
                "Su İçme Hatırlatıcısı",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Düzenli aralıklarla su içme hatırlatması"
            }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun rescheduleAll(context: Context) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        val extras = CaloraExtrasStore.init(appCtx).state.value
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel previously tracked meal alarms
        val alarmPrefs = appCtx.getSharedPreferences(PREFS_ALARM_IDS, Context.MODE_PRIVATE)
        val oldCodes = alarmPrefs.getStringSet(KEY_MEAL_CODES, emptySet()).orEmpty()
        oldCodes.forEach { codeStr ->
            codeStr.toIntOrNull()?.let { code ->
                val pi = PendingIntent.getBroadcast(
                    appCtx,
                    code,
                    Intent(appCtx, CaloraReminderReceiver::class.java).setAction(ACTION_MEAL_REMINDER),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.cancel(pi)
            }
        }

        val newCodes = mutableSetOf<String>()
        extras.mealPlans.filter { it.reminderEnabled }.forEach { plan ->
            val code = mealRequestCode(plan.id)
            newCodes.add(code.toString())
            scheduleMealAlarm(appCtx, alarmManager, plan, code)
        }
        alarmPrefs.edit().putStringSet(KEY_MEAL_CODES, newCodes).apply()

        // Reschedule weekly workout alarms (days 1..7)
        WeekDayUtils.isoDays.forEach { day ->
            val code = 2000 + day
            val plan = extras.workoutForDay(day)
            val cancelPi = PendingIntent.getBroadcast(
                appCtx,
                code,
                Intent(appCtx, CaloraReminderReceiver::class.java).setAction(ACTION_WORKOUT_REMINDER),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(cancelPi)
            if (plan.reminderEnabled && plan.exercises.isNotEmpty()) {
                scheduleWorkoutAlarm(appCtx, alarmManager, plan, code)
            }
        }

        // Reschedule water alarm
        scheduleNextWaterReminder(appCtx)
    }

    fun scheduleNextWaterReminder(context: Context, fromNowMillis: Long = System.currentTimeMillis()) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val config = CaloraExtrasStore.init(appCtx).state.value.waterConfig

        val cancelIntent = Intent(appCtx, CaloraReminderReceiver::class.java).setAction(ACTION_WATER_REMINDER)
        val cancelPi = PendingIntent.getBroadcast(
            appCtx,
            WATER_REQUEST_CODE,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(cancelPi)
        if (!config.enabled) return

        val nextCal = computeNextWaterTrigger(
            fromNowMillis = fromNowMillis,
            intervalMinutes = config.intervalMinutes,
            startHour = config.startHour,
            endHour = config.endHour
        )
        val intent = Intent(appCtx, CaloraReminderReceiver::class.java).apply {
            action = ACTION_WATER_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            WATER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(alarmManager, nextCal.timeInMillis, pi)
    }

    fun computeNextWaterTrigger(
        fromNowMillis: Long,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int
    ): Calendar {
        val safeInterval = intervalMinutes.coerceIn(30, 360)
        val safeStart = startHour.coerceIn(5, 21)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)

        val cal = Calendar.getInstance().apply {
            timeInMillis = fromNowMillis
            add(Calendar.MINUTE, safeInterval)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour < safeStart) {
            cal.set(Calendar.HOUR_OF_DAY, safeStart)
            cal.set(Calendar.MINUTE, 0)
        } else if (hour > safeEnd || (hour == safeEnd && cal.get(Calendar.MINUTE) > 0)) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, safeStart)
            cal.set(Calendar.MINUTE, 0)
        }
        return cal
    }

    private fun scheduleMealAlarm(
        context: Context,
        alarmManager: AlarmManager,
        plan: WeeklyMealPlanItem,
        requestCode: Int
    ) {
        val triggerAt = nextWeeklyOccurrenceMillis(
            isoDay = plan.dayOfWeek,
            hour = plan.reminderHour,
            minute = plan.reminderMinute
        )
        val intent = Intent(context, CaloraReminderReceiver::class.java).apply {
            action = ACTION_MEAL_REMINDER
            putExtra(EXTRA_PLAN_ID, plan.id)
            putExtra(EXTRA_TITLE, "${plan.mealType.labelTr} Zamanı • ${plan.formattedTime()}")
            putExtra(
                EXTRA_BODY,
                if (plan.estimatedCalories > 0) "${plan.title} (~${plan.estimatedCalories} kcal)"
                else plan.title
            )
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(alarmManager, triggerAt, pi)
    }

    private fun scheduleWorkoutAlarm(
        context: Context,
        alarmManager: AlarmManager,
        plan: WorkoutDayPlan,
        requestCode: Int
    ) {
        val triggerAt = nextWeeklyOccurrenceMillis(
            isoDay = plan.dayOfWeek,
            hour = plan.reminderHour,
            minute = plan.reminderMinute
        )
        val title = plan.title.ifBlank { "Günün Antrenmanı" }
        val intent = Intent(context, CaloraReminderReceiver::class.java).apply {
            action = ACTION_WORKOUT_REMINDER
            putExtra(EXTRA_WORKOUT_DAY, plan.dayOfWeek)
            putExtra(EXTRA_TITLE, "Antrenman Zamanı • ${plan.formattedTime()}")
            putExtra(EXTRA_BODY, "$title (${plan.exercises.size} hareket) başlamaya hazır! Dokun ve setlere geç.")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(alarmManager, triggerAt, pi)
    }

    private fun setSafeAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun nextWeeklyOccurrenceMillis(isoDay: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, WeekDayUtils.calendarDayFromIso(isoDay))
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 10_000L) {
            target.add(Calendar.DAY_OF_YEAR, 7)
        }
        return target.timeInMillis
    }

    private fun mealRequestCode(planId: String): Int = 10_000 + (abs(planId.hashCode()) % 50_000)
}
