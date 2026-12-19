package com.example.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.SensorTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2

class SensorHudEngine(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    private val _telemetry = MutableStateFlow(SensorTelemetry())
    val telemetry: StateFlow<SensorTelemetry> = _telemetry.asStateFlow()

    private var active = false
    private var gpsListening = false

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, accelValues, 0, 3)
                    hasAccel = true
                    val rollDeg = Math.toDegrees(atan2(event.values[0].toDouble(), event.values[2].toDouble())).toFloat()
                    val pitchDeg = Math.toDegrees(atan2(event.values[1].toDouble(), event.values[2].toDouble())).toFloat()
                    _telemetry.value = _telemetry.value.copy(
                        tiltXDeg = rollDeg.coerceIn(-90f, 90f),
                        tiltYDeg = pitchDeg.coerceIn(-90f, 90f),
                        hasAccelerometer = true
                    )
                    updateCompass()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, magValues, 0, 3)
                    hasMag = true
                    _telemetry.value = _telemetry.value.copy(hasMagnetometer = true)
                    updateCompass()
                }
                Sensor.TYPE_LIGHT -> {
                    _telemetry.value = _telemetry.value.copy(
                        lightLux = event.values[0].coerceAtLeast(0f),
                        hasLightSensor = true
                    )
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = LocationListener { location ->
        val speedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
        _telemetry.value = _telemetry.value.copy(
            speedKmh = speedKmh.coerceAtLeast(0f),
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            latitude = location.latitude,
            longitude = location.longitude,
            gpsActive = true
        )
    }

    private fun updateCompass() {
        if (!hasAccel || !hasMag) return
        val r = FloatArray(9)
        val i = FloatArray(9)
        if (SensorManager.getRotationMatrix(r, i, accelValues, magValues)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            _telemetry.value = _telemetry.value.copy(azimuthDeg = deg)
        }
    }

    fun startSensors() {
        if (active) return
        active = true
        val sm = sensorManager ?: return
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val light = sm.getDefaultSensor(Sensor.TYPE_LIGHT)

        _telemetry.value = _telemetry.value.copy(
            hasAccelerometer = accel != null,
            hasMagnetometer = mag != null,
            hasLightSensor = light != null
        )

        accel?.let { sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI) }
        mag?.let { sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI) }
        light?.let { sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    fun startGpsSpeed() {
        if (!hasLocationPermission() || gpsListening) return
        val lm = locationManager ?: return
        try {
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> return
            }
            lm.getLastKnownLocation(provider)?.let { loc ->
                _telemetry.value = _telemetry.value.copy(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitudeMeters = if (loc.hasAltitude()) loc.altitude else null,
                    speedKmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f,
                    gpsActive = true
                )
            }
            lm.requestLocationUpdates(provider, 1200L, 1f, locationListener, android.os.Looper.getMainLooper())
            gpsListening = true
        } catch (_: Exception) {
            gpsListening = false
        }
    }

    @SuppressLint("MissingPermission")
    fun getLastLocationOrNull(): Location? {
        if (!hasLocationPermission()) return null
        val lm = locationManager ?: return null
        return try {
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) {
            null
        }
    }

    fun stopAll() {
        if (active) {
            try {
                sensorManager?.unregisterListener(sensorListener)
            } catch (_: Exception) {}
            active = false
        }
        if (gpsListening) {
            try {
                locationManager?.removeUpdates(locationListener)
            } catch (_: Exception) {}
            gpsListening = false
        }
    }
}
