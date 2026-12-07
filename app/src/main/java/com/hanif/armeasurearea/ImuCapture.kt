package com.hanif.armeasurearea

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/** Native sensor units and monotonic sensor timestamps, without invented pose estimates. */
data class ImuSample(val timeNanos: Long, val type: Int, val x: Float, val y: Float, val z: Float)

class ImuCapture(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val samples = ArrayDeque<ImuSample>()
    private val sensors = listOfNotNull(
        manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
        manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    )

    fun start() {
        stop()
        sensors.forEach { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }
    fun stop() {
        manager.unregisterListener(this)
        synchronized(samples) { samples.clear() }
    }
    override fun onSensorChanged(event: SensorEvent) {
        val v = event.values
        if (v.size < 3) return
        synchronized(samples) {
            if (samples.size >= 1024) samples.removeFirst()
            samples.addLast(ImuSample(event.timestamp, event.sensor.type, v[0], v[1], v[2]))
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    fun snapshot(): List<ImuSample> = synchronized(samples) { samples.toList() }
}
