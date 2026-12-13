package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.stepBaselineDataStore by preferencesDataStore(name = "alevadim_step_baseline")

class StepSensorManager(context: Context) {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val keyDate = stringPreferencesKey("baseline_date")
    private val keyBaseline = longPreferencesKey("baseline_value")

    private val _todaySensorSteps = MutableStateFlow(0)
    val todaySensorSteps: StateFlow<Int> = _todaySensorSteps.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    val hasHardwareSensor: Boolean
        get() = stepSensor != null

    fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private var onStepsUpdated: ((String, Int) -> Unit)? = null

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val totalSinceBoot = event?.values?.firstOrNull()?.toLong() ?: return
            val today = DateKeys.todayKey()
            scope.launch {
                val prefs = appContext.stepBaselineDataStore.data.first()
                val storedDate = prefs[keyDate]
                val storedBaseline = prefs[keyBaseline]

                val effectiveBaseline = if (
                    storedDate != today ||
                    storedBaseline == null ||
                    totalSinceBoot < storedBaseline
                ) {
                    appContext.stepBaselineDataStore.edit { editPrefs ->
                        editPrefs[keyDate] = today
                        editPrefs[keyBaseline] = totalSinceBoot
                    }
                    totalSinceBoot
                } else {
                    storedBaseline
                }

                val dailySteps = (totalSinceBoot - effectiveBaseline).coerceAtLeast(0L).toInt()
                if (dailySteps != _todaySensorSteps.value) {
                    _todaySensorSteps.value = dailySteps
                    onStepsUpdated?.invoke(today, dailySteps)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start(onUpdate: (dateKey: String, sensorSteps: Int) -> Unit) {
        onStepsUpdated = onUpdate
        if (stepSensor == null || !hasActivityRecognitionPermission()) {
            _isListening.value = false
            return
        }
        if (!_isListening.value) {
            val registered = sensorManager?.registerListener(
                sensorListener,
                stepSensor,
                SensorManager.SENSOR_DELAY_UI
            ) == true
            _isListening.value = registered
        }
    }

    fun stop() {
        if (_isListening.value) {
            sensorManager?.unregisterListener(sensorListener)
            _isListening.value = false
        }
        onStepsUpdated = null
    }
}
