package com.example.ime

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, event-driven thermal and power resource tier.
 * Uses zero background polling.
 */
enum class PerformanceTier {
    /** Full visual polish allowed by the user's AnimationMode. */
    NORMAL,

    /** Mild thermal pressure, power-save mode, or low-RAM device: dial down heavy sheen/motion. */
    CONSERVATIVE,

    /** Moderate/severe thermal pressure: prioritize snappy input & minimal GPU overhead. */
    CRITICAL;

    companion object {
        fun fromThermalStatus(thermalStatus: Int, powerSave: Boolean, isLowRam: Boolean): PerformanceTier {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> CRITICAL
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> CONSERVATIVE
                powerSave -> CONSERVATIVE
                isLowRam -> CONSERVATIVE
                else -> NORMAL
            }
        }
    }
}

/**
 * Observes Android thermal status (API 29+), battery saver mode, and low-RAM capabilities
 * to gracefully downgrade decorative animation/glass intensity under device pressure
 * while keeping key input instant. Never polls in the background and never forces refresh rates.
 */
class AdaptivePerformanceMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val isLowRamDevice: Boolean = runCatching { activityManager?.isLowRamDevice == true }.getOrDefault(false)

    private var currentThermalStatus: Int = 0
    private var started: Boolean = false

    private val _tier = MutableStateFlow(computeTier())
    val tier: StateFlow<PerformanceTier> = _tier.asStateFlow()

    private val thermalListener: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        PowerManager.OnThermalStatusChangedListener { status ->
            currentThermalStatus = status
            refresh()
        }
    } else null

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                refresh()
            }
        }
    }

    fun start() {
        if (started) return
        started = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                currentThermalStatus = powerManager?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
                val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
                if (listener != null) {
                    powerManager?.addThermalStatusListener(listener)
                }
            }
        }
        runCatching {
            val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(powerSaveReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(powerSaveReceiver, filter)
            }
        }
        refresh()
    }

    fun refresh() {
        _tier.value = computeTier()
    }

    fun stop() {
        if (!started) return
        started = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
                if (listener != null) {
                    powerManager?.removeThermalStatusListener(listener)
                }
            }
        }
        runCatching {
            appContext.unregisterReceiver(powerSaveReceiver)
        }
    }

    private fun computeTier(): PerformanceTier {
        val powerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        return PerformanceTier.fromThermalStatus(
            thermalStatus = currentThermalStatus,
            powerSave = powerSave,
            isLowRam = isLowRamDevice
        )
    }
}
