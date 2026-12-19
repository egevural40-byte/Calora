package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.CaloraExtrasStore
import com.example.data.DateKeys
import com.example.notifications.CaloraNotificationScheduler
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Calora v2.0 smart home screen widget displaying:
 * - Remaining & consumed calories with vibrant circular progress ring
 * - Daily water intake
 * - Next scheduled meal or workout
 * - One-tap "+1 Bardak Su" and "Fotoğraf Ekle" actions
 */
class CaloraCalorieWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ADD_WATER) {
            val appCtx = context.applicationContext
            val extras = CaloraExtrasStore.init(appCtx).state.value
            val glassMl = extras.waterConfig.glassSizeMl
            CaloraExtrasStore.addWaterMl(appCtx, DateKeys.todayKey(), glassMl)
            updateAll(appCtx)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidgetInstance(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {

        const val ACTION_ADD_WATER = "com.example.calora.WIDGET_ADD_WATER"

        fun saveAndUpdate(context: Context, consumedCalories: Int, targetCalories: Int) {
            val appCtx = context.applicationContext
            CalorieWidgetStore.save(appCtx, consumedCalories, targetCalories)
            updateAll(appCtx)
        }

        fun updateAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, CaloraCalorieWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidgetInstance(appCtx, manager, id)
            }
        }

        private fun updateWidgetInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = CalorieWidgetStore.read(context)
            val extras = CaloraExtrasStore.init(context).state.value
            val todayKey = DateKeys.todayKey()
            val waterMl = extras.waterForDate(todayKey)
            val waterGoalMl = extras.waterConfig.dailyGoalMl
            val nextSummary = CaloraExtrasStore.resolveNextUpcomingSummary(extras)

            val consumed = snapshot.consumedCalories
            val target = snapshot.targetCalories
            val remaining = target - consumed
            val formatter = NumberFormat.getIntegerInstance(Locale("tr", "TR"))

            val remainingMain = when {
                remaining > 0 -> "${formatter.format(remaining)} kcal kaldı"
                remaining == 0 -> "Hedef tamam!"
                else -> "+${formatter.format(abs(remaining))} kcal üstü"
            }
            val consumedSub = "${formatter.format(consumed)} / ${formatter.format(target)} kcal"
            val waterText = "💧 ${formatter.format(waterMl)} / ${formatter.format(waterGoalMl)} ml"

            val views = RemoteViews(context.packageName, R.layout.widget_calora_calorie).apply {
                setTextViewText(R.id.widget_consumed_kcal, remainingMain)
                setTextViewText(R.id.widget_target_kcal, consumedSub)
                setTextViewText(R.id.widget_water_text, waterText)
                setTextViewText(R.id.widget_next_text, "⏰ $nextSummary")
                setImageViewBitmap(
                    R.id.widget_ring_image,
                    CalorieRingRenderer.render(consumed = consumed, target = target)
                )

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openAppPi = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_top_row, openAppPi)

                // Quick action: +1 Bardak Su
                val addWaterIntent = Intent(context, CaloraCalorieWidgetProvider::class.java).apply {
                    action = ACTION_ADD_WATER
                }
                val addWaterPi = PendingIntent.getBroadcast(
                    context,
                    101,
                    addWaterIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_btn_water, addWaterPi)

                // Quick action: Yemek Fotoğrafı Ekle
                val photoIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(
                        CaloraNotificationScheduler.EXTRA_OPEN_ACTION,
                        CaloraNotificationScheduler.OPEN_MEAL_PHOTO
                    )
                }
                val photoPi = PendingIntent.getActivity(
                    context,
                    102,
                    photoIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_btn_photo, photoPi)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
