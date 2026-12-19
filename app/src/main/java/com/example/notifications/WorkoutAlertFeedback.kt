package com.example.notifications

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Plays a crisp audio + vibration cue when a workout rest countdown hits 0.
 */
object WorkoutAlertFeedback {

    fun playRestDoneAlert(context: Context) {
        vibrateDoublePulse(context.applicationContext)
        playChime(context.applicationContext)
    }

    @Suppress("DEPRECATION")
    private fun vibrateDoublePulse(context: Context) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 220, 140, 260)
                    val amplitudes = intArrayOf(0, 255, 0, 255)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator.vibrate(longArrayOf(0, 220, 140, 260), -1)
                }
            }
        }
    }

    private fun playChime(context: Context) {
        val playedTone = runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 95)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
            Thread {
                runCatching { Thread.sleep(500) }
                runCatching { tone.release() }
            }.start()
            true
        }.getOrDefault(false)

        if (!playedTone) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(context, uri)
                ringtone?.play()
            }
        }
    }
}
