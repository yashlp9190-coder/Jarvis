package com.example.device

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import com.example.data.SystemAlertsConfig
import kotlin.math.sqrt

class JarvisEventMonitor(
    private val context: Context,
    private val onShake: () -> Unit,
    private val onSpeakAlert: (String) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private var config = SystemAlertsConfig()
    private var registeredReceiver = false
    private var registeredShake = false
    private var lastShakeMs = 0L
    private var lastCharging: Boolean? = null
    private var lastLowSpoken = false
    private var lastHighSpoken = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val pct = (level * 100) / scale
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                    val prevCharging = lastCharging
                    lastCharging = charging
                    if (config.chargerGreeting && prevCharging != null && prevCharging != charging) {
                        onSpeakAlert(
                            if (charging) "Charger connected. Battery is at $pct percent."
                            else "Charger disconnected. Battery is at $pct percent."
                        )
                    }
                    if (config.batteryVoiceAlert) {
                        if (!charging && pct <= config.lowBatteryPct && !lastLowSpoken) {
                            lastLowSpoken = true
                            onSpeakAlert("Battery alert! Battery is down to $pct percent. Please plug in your charger.")
                        } else if (pct > config.lowBatteryPct + 5) {
                            lastLowSpoken = false
                        }
                        if (charging && pct >= config.highBatteryPct && !lastHighSpoken) {
                            lastHighSpoken = true
                            onSpeakAlert("Battery reached $pct percent. You can unplug the charger now.")
                        } else if (pct < config.highBatteryPct - 5) {
                            lastHighSpoken = false
                        }
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> {
                    if (config.bluetoothGreeting && intent.getIntExtra("state", -1) == 1) {
                        onSpeakAlert("Headphones connected. Audio routed to headset.")
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    if (config.bluetoothGreeting) {
                        onSpeakAlert("Bluetooth device connected.")
                    }
                }
            }
        }
    }

    fun applyConfig(newConfig: SystemAlertsConfig) {
        config = newConfig
        val needReceiver = newConfig.batteryVoiceAlert || newConfig.chargerGreeting || newConfig.bluetoothGreeting
        if (needReceiver && !registeredReceiver) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_HEADSET_PLUG)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            registeredReceiver = true
        } else if (!needReceiver && registeredReceiver) {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            registeredReceiver = false
        }

        if (newConfig.shakeEnabled && !registeredShake) {
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (accel != null) {
                sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
                registeredShake = true
            }
        } else if (!newConfig.shakeEnabled && registeredShake) {
            sensorManager?.unregisterListener(this)
            registeredShake = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!config.shakeEnabled || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > 2.45f && now - lastShakeMs > 2200L) {
            lastShakeMs = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun release() {
        if (registeredReceiver) {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            registeredReceiver = false
        }
        if (registeredShake) {
            sensorManager?.unregisterListener(this)
            registeredShake = false
        }
    }
}
