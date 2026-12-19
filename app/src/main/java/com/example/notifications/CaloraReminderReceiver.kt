package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CaloraExtrasStore
import com.example.data.DateKeys
import com.example.widget.CaloraCalorieWidgetProvider
import kotlin.math.abs

class CaloraReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        CaloraNotificationScheduler.ensureChannels(appCtx)

        when (intent.action) {
            CaloraNotificationScheduler.ACTION_ADD_WATER_FROM_NOTIF -> {
                val extras = CaloraExtrasStore.init(appCtx).state.value
                val delta = extras.waterConfig.glassSizeMl
                CaloraExtrasStore.addWaterMl(appCtx, DateKeys.todayKey(), delta)
                CaloraCalorieWidgetProvider.updateAll(appCtx)
                NotificationManagerCompat.from(appCtx).cancel(WATER_NOTIF_ID)
            }

            CaloraNotificationScheduler.ACTION_MEAL_REMINDER -> {
                val title = intent.getStringExtra(CaloraNotificationScheduler.EXTRA_TITLE) ?: "Öğün Zamanı!"
                val body = intent.getStringExtra(CaloraNotificationScheduler.EXTRA_BODY) ?: "Planındaki öğünü kaydet."
                val planId = intent.getStringExtra(CaloraNotificationScheduler.EXTRA_PLAN_ID).orEmpty()
                val notifId = 10_000 + (abs(planId.hashCode()) % 50_000)
                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(
                        CaloraNotificationScheduler.EXTRA_OPEN_ACTION,
                        CaloraNotificationScheduler.OPEN_MEAL_PHOTO
                    )
                }
                val contentPi = PendingIntent.getActivity(
                    appCtx,
                    notifId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                postNotification(
                    context = appCtx,
                    channelId = CaloraNotificationScheduler.CHANNEL_MEALS,
                    notificationId = notifId,
                    title = title,
                    body = body,
                    contentIntent = contentPi
                )
                CaloraNotificationScheduler.rescheduleAll(appCtx)
            }

            CaloraNotificationScheduler.ACTION_WORKOUT_REMINDER -> {
                val day = intent.getIntExtra(CaloraNotificationScheduler.EXTRA_WORKOUT_DAY, 1)
                val title = intent.getStringExtra(CaloraNotificationScheduler.EXTRA_TITLE) ?: "Antrenman Zamanı!"
                val body = intent.getStringExtra(CaloraNotificationScheduler.EXTRA_BODY) ?: "Bugünkü antrenmana başla."
                val notifId = 2000 + day
                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(
                        CaloraNotificationScheduler.EXTRA_OPEN_ACTION,
                        CaloraNotificationScheduler.OPEN_ACTIVE_WORKOUT
                    )
                    putExtra(CaloraNotificationScheduler.EXTRA_WORKOUT_DAY, day)
                }
                val contentPi = PendingIntent.getActivity(
                    appCtx,
                    notifId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                postNotification(
                    context = appCtx,
                    channelId = CaloraNotificationScheduler.CHANNEL_WORKOUTS,
                    notificationId = notifId,
                    title = title,
                    body = body,
                    contentIntent = contentPi
                )
                CaloraNotificationScheduler.rescheduleAll(appCtx)
            }

            CaloraNotificationScheduler.ACTION_WATER_REMINDER -> {
                val extras = CaloraExtrasStore.init(appCtx).state.value
                val todayWater = extras.waterForDate(DateKeys.todayKey())
                val goal = extras.waterConfig.dailyGoalMl
                val glass = extras.waterConfig.glassSizeMl
                if (todayWater < goal) {
                    val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentPi = PendingIntent.getActivity(
                        appCtx,
                        WATER_NOTIF_ID,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val addWaterIntent = Intent(appCtx, CaloraReminderReceiver::class.java).apply {
                        action = CaloraNotificationScheduler.ACTION_ADD_WATER_FROM_NOTIF
                    }
                    val addWaterPi = PendingIntent.getBroadcast(
                        appCtx,
                        WATER_NOTIF_ID + 1,
                        addWaterIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val body = "Bugün $todayWater / $goal ml içtin. +1 bardak ($glass ml) su içme zamanı!"
                    postNotification(
                        context = appCtx,
                        channelId = CaloraNotificationScheduler.CHANNEL_WATER,
                        notificationId = WATER_NOTIF_ID,
                        title = "Su İçme Zamanı 💧",
                        body = body,
                        contentIntent = contentPi,
                        actionLabel = "+1 Bardak İçtim",
                        actionIntent = addWaterPi
                    )
                }
                CaloraNotificationScheduler.scheduleNextWaterReminder(appCtx)
            }
        }
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        contentIntent: PendingIntent,
        actionLabel: String? = null,
        actionIntent: PendingIntent? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
        if (!actionLabel.isNullOrBlank() && actionIntent != null) {
            builder.addAction(0, actionLabel, actionIntent)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    private companion object {
        const val WATER_NOTIF_ID = 3001
    }
}
