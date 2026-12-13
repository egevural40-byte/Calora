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
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Cal AI-inspired crisp white & navy home screen calorie widget showing today's
 * consumed calories, remaining calories toward the daily target, and a progress ring.
 */
class CaloraCalorieWidgetProvider : AppWidgetProvider() {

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
            val consumed = snapshot.consumedCalories
            val target = snapshot.targetCalories
            val remaining = target - consumed
            val ratio = consumed.toFloat() / target.coerceAtLeast(1).toFloat()

            val formatter = NumberFormat.getIntegerInstance(Locale("tr", "TR"))
            val consumedText = formatter.format(consumed)
            val targetText = "/ ${formatter.format(target)} kcal"

            val remainingText = when {
                remaining > 0 -> "${formatter.format(remaining)} kcal kaldı"
                remaining == 0 -> "Tam hedeftesin!"
                else -> "+${formatter.format(abs(remaining))} kcal hedef üstü"
            }

            val motivationText = when {
                consumed == 0 -> "Güne başla"
                ratio < 0.5f -> "Harika gidiyorsun"
                ratio < 0.85f -> "Ritmin çok iyi"
                ratio < 1.0f -> "Hedefe çok yakınsın"
                else -> "Günlük hedef tamam!"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_calora_calorie).apply {
                setTextViewText(R.id.widget_status_text, motivationText)
                setTextViewText(R.id.widget_consumed_kcal, consumedText)
                setTextViewText(R.id.widget_target_kcal, targetText)
                setTextViewText(R.id.widget_remaining_pill, remainingText)
                setImageViewBitmap(
                    R.id.widget_ring_image,
                    CalorieRingRenderer.render(consumed = consumed, target = target)
                )

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
