package com.example.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import kotlin.math.abs

data class TiltReading(
    val x: Float = 0f,
    val y: Float = 0f,
)

data class BatteryReading(
    val isCharging: Boolean = false,
    val level: Float = 0.8f,
)

/**
 * Real hardware tilt monitor using DisplayManager rotation exclusively for axis remapping.
 */
class TiltMonitor(
    private val context: Context,
    private val onTilt: (TiltReading) -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val sensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var smoothX = 0f
    private var smoothY = 0f
    private var registered = false

    fun start() {
        if (registered || sensor == null || sensorManager == null) return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        registered = true
    }

    fun stop() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size < 2) return
        val rawX = event.values[0] / SensorManager.GRAVITY_EARTH
        val rawY = event.values[1] / SensorManager.GRAVITY_EARTH
        if (!rawX.isFinite() || !rawY.isFinite()) return
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

        val (mappedX, mappedY) = when (rotation) {
            Surface.ROTATION_90 -> -rawY to rawX
            Surface.ROTATION_180 -> rawX to -rawY
            Surface.ROTATION_270 -> rawY to -rawX
            else -> -rawX to rawY
        }

        val targetX = mappedX.coerceIn(-1f, 1f)
        val targetY = mappedY.coerceIn(-1f, 1f)
        smoothX += (targetX - smoothX) * 0.14f
        smoothY += (targetY - smoothY) * 0.14f

        if (abs(smoothX) > 0.002f || abs(smoothY) > 0.002f) {
            onTilt(TiltReading(x = smoothX, y = smoothY))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/**
 * Observes real device battery level and charging status via sticky ACTION_BATTERY_CHANGED intent.
 */
class BatteryMonitor(
    private val context: Context,
    private val onUpdate: (BatteryReading) -> Unit,
) {
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent != null) onUpdate(parseIntent(intent))
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.let { onUpdate(parseIntent(it)) }
        registered = true
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun parseIntent(intent: Intent): BatteryReading {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val fraction = if (level >= 0) (level.toFloat() / scale.toFloat()).coerceIn(0f, 1f) else 0.8f
        return BatteryReading(isCharging = isCharging, level = fraction)
    }
}
