package com.example.basededatos

import android.app.Activity
import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate

/** Observa la iluminación mientras cualquier pantalla de StudyPulse está visible. */
class StudyPulseApplication : Application(), Application.ActivityLifecycleCallbacks, SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null
    private var resumedActivities = 0
    private var isDark = false
    private var lastAppliedMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
        isDark = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_DARK, false)
        applyTheme()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityResumed(activity: Activity) {
        resumedActivities++
        if (resumedActivities == 1) lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onActivityPaused(activity: Activity) {
        resumedActivities = (resumedActivities - 1).coerceAtLeast(0)
        if (resumedActivities == 0) sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val lux = event?.values?.firstOrNull() ?: return
        // Histéresis para evitar parpadeos cerca del umbral.
        val newDark = when {
            lux < 25f -> true
            lux > 45f -> false
            else -> isDark
        }
        if (newDark != isDark) {
            isDark = newDark
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_DARK, isDark).apply()
            applyTheme()
        }
    }

    private fun applyTheme() {
        val target = if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (target != lastAppliedMode) {
            lastAppliedMode = target
            AppCompatDelegate.setDefaultNightMode(target)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    companion object {
        private const val PREFS = "study_pulse_ambient_theme"
        private const val KEY_DARK = "dark_mode"
    }
}
