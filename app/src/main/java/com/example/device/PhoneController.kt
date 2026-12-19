package com.example.device

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.DeviceTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "PhoneController"

data class ActionResult(
    val executed: Boolean,
    val badge: String,
    val detail: String
)

class PhoneController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val torchCameraId: String? by lazy {
        try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query camera flash", e)
            null
        }
    }

    @Volatile
    private var torchEnabled: Boolean = false
    private var sosJob: Job? = null
    private var torchCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                torchEnabled = enabled
            }
        }
    }

    init {
        try {
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            cameraManager?.registerTorchCallback(torchCallback, mainHandler)
            torchCallbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "TorchCallback registration failed", e)
        }
    }

    fun release() {
        stopSos()
        if (torchCallbackRegistered) {
            try {
                cameraManager?.unregisterTorchCallback(torchCallback)
            } catch (_: Exception) {}
            torchCallbackRegistered = false
        }
    }

    fun hasFlashlight(): Boolean =
        torchCameraId != null || context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    fun isTorchOn(): Boolean = torchEnabled

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramTotalMb = memInfo.totalMem / (1024L * 1024L)
        val ramUsedMb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / (1024L * 1024L)

        val stat = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val storageTotalGb = if (stat != null) (stat.totalBytes / (1024f * 1024f * 1024f)) else 0f
        val storageUsedGb = if (stat != null) ((stat.totalBytes - stat.availableBytes) / (1024f * 1024f * 1024f)) else 0f

        val mediaVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val mediaMax = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val ringVol = audioManager?.getStreamVolume(AudioManager.STREAM_RING) ?: 0
        val ringMax = audioManager?.getStreamMaxVolume(AudioManager.STREAM_RING)?.coerceAtLeast(1) ?: 7
        val alarmVol = audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 0
        val alarmMax = audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM)?.coerceAtLeast(1) ?: 7
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            charging = charging,
            batteryTempC = tempTenths / 10f,
            ramUsedMb = ramUsedMb,
            ramTotalMb = ramTotalMb,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            mediaVolume = mediaVol,
            mediaMaxVolume = mediaMax,
            ringVolume = ringVol,
            ringMaxVolume = ringMax,
            alarmVolume = alarmVol,
            alarmMaxVolume = alarmMax,
            ringerMode = ringerMode,
            networkLabel = readNetworkLabel(),
            torchOn = torchEnabled,
            hasFlash = hasFlashlight(),
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        )
    }

    private fun readNetworkLabel(): String {
        val cm = connectivityManager ?: return "Unknown"
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }
    }

    fun stopSos() {
        sosJob?.cancel()
        sosJob = null
    }

    fun setTorch(enabled: Boolean): ActionResult {
        stopSos()
        val id = torchCameraId
            ?: return ActionResult(false, "Flashlight Unavailable", "No rear flash hardware detected.")
        return try {
            cameraManager?.setTorchMode(id, enabled)
            torchEnabled = enabled
            ActionResult(true, if (enabled) "Flashlight ON" else "Flashlight OFF", if (enabled) "Torch enabled." else "Torch disabled.")
        } catch (e: Exception) {
            Log.e(TAG, "setTorch failed", e)
            ActionResult(false, "Torch Error", e.localizedMessage ?: "Could not toggle flashlight.")
        }
    }

    fun startTorchSos(scope: CoroutineScope): ActionResult {
        val id = torchCameraId
            ?: return ActionResult(false, "Flashlight Unavailable", "No rear flash hardware detected.")
        stopSos()
        sosJob = scope.launch {
            val pattern = listOf(180L, 180L, 180L, 180L, 180L, 420L, 520L, 200L, 520L, 200L, 520L, 650L)
            try {
                repeat(4) {
                    if (!isActive) return@launch
                    var on = true
                    for (ms in pattern) {
                        if (!isActive) return@launch
                        cameraManager?.setTorchMode(id, on)
                        torchEnabled = on
                        delay(ms)
                        on = !on
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "SOS strobe interrupted", e)
            } finally {
                try {
                    cameraManager?.setTorchMode(id, false)
                    torchEnabled = false
                } catch (_: Exception) {}
            }
        }
        vibratePulse(280L)
        return ActionResult(true, "SOS Strobe Active", "Flashing emergency SOS pattern.")
    }

    fun setStreamVolumePercent(streamType: Int, percent: Int): ActionResult {
        val am = audioManager ?: return ActionResult(false, "Audio Unavailable", "AudioManager missing.")
        val clamped = percent.coerceIn(0, 100)
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val target = ((max * clamped) / 100f).toInt().coerceIn(0, max)
        return try {
            am.setStreamVolume(streamType, target, 0)
            val label = when (streamType) {
                AudioManager.STREAM_RING -> "Ring Volume"
                AudioManager.STREAM_ALARM -> "Alarm Volume"
                else -> "Media Volume"
            }
            ActionResult(true, "$label $clamped%", "Adjusted $label to $clamped%.")
        } catch (e: SecurityException) {
            openSettings("sound")
            ActionResult(false, "DND Access Needed", "Opened Sound Settings to change this volume.")
        } catch (e: Exception) {
            ActionResult(false, "Volume Error", e.localizedMessage ?: "Failed to adjust volume.")
        }
    }

    fun setRingerMode(modeKey: String): ActionResult {
        val am = audioManager ?: return ActionResult(false, "Audio Unavailable", "AudioManager missing.")
        val normalized = modeKey.lowercase().trim()
        val (targetMode, label) = when {
            normalized.contains("silent") || normalized.contains("mute") -> AudioManager.RINGER_MODE_SILENT to "Silent"
            normalized.contains("vibrate") -> AudioManager.RINGER_MODE_VIBRATE to "Vibrate"
            else -> AudioManager.RINGER_MODE_NORMAL to "Normal"
        }
        if (targetMode == AudioManager.RINGER_MODE_SILENT &&
            notificationManager?.isNotificationPolicyAccessGranted == false
        ) {
            return try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                ActionResult(false, "Grant DND Access", "Please allow Do Not Disturb access for Silent mode.")
            } catch (_: Exception) {
                ActionResult(false, "Silent Blocked", "Enable Do Not Disturb access in Settings.")
            }
        }
        return try {
            am.ringerMode = targetMode
            ActionResult(true, "Ringer: $label", "Phone ringer set to $label.")
        } catch (e: Exception) {
            ActionResult(false, "Ringer Error", e.localizedMessage ?: "Could not update ringer mode.")
        }
    }

    fun vibratePulse(durationMs: Long = 160L): ActionResult {
        return try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
                ActionResult(true, "Haptic Ping", "Phone vibrated.")
            } else {
                ActionResult(false, "No Vibrator", "Device has no vibration motor.")
            }
        } catch (e: Exception) {
            ActionResult(false, "Vibrate Error", e.localizedMessage ?: "Could not vibrate.")
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String): ActionResult {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Jarvis Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Alarm %02d:%02d".format(h, m), "Alarm requested for %02d:%02d.".format(h, m))
    }

    fun setTimer(minutes: Int, label: String): ActionResult {
        val secs = (minutes.coerceIn(1, 360) * 60)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, secs)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Jarvis Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Timer ${minutes}m", "Timer started for $minutes minutes.")
    }

    fun openDialer(rawNumber: String): ActionResult {
        val cleaned = rawNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val uri = if (cleaned.isNotEmpty()) Uri.parse("tel:$cleaned") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val badge = if (cleaned.isNotEmpty()) "Dial $cleaned" else "Dialer Opened"
        return startSafe(intent, badge, "Opened phone dialer.")
    }

    fun composeSms(number: String, body: String): ActionResult {
        val cleaned = number.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "SMS Ready", "Opened messaging composer.")
    }

    fun composeEmail(recipient: String, subjectOrBody: String): ActionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$recipient")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subjectOrBody.take(60))
            putExtra(Intent.EXTRA_TEXT, subjectOrBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Email Draft", "Opened email composer.")
    }

    fun openMaps(query: String): ActionResult {
        val encoded = Uri.encode(query.ifBlank { "nearby coffee" })
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(intent, "Maps Opened", "Searching maps for $query.")
    }

    fun webSearch(query: String): ActionResult {
        val clean = query.ifBlank { "today news" }
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, clean)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val firstTry = startSafe(searchIntent, "Web Search", "Searching for $clean.")
        if (firstTry.executed) return firstTry
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(clean)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(browserIntent, "Browser Search", "Opened search for $clean.")
    }

    fun openCamera(): ActionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(intent, "Camera Opened", "Launched system camera.")
    }

    fun createCalendarEvent(title: String, description: String): ActionResult {
        val startMs = System.currentTimeMillis() + 3600_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Jarvis Event" })
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + 3600_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Calendar Event", "Ready to save event in Calendar.")
    }

    fun shareText(text: String): ActionResult {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via Jarvis")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(chooser, "Share Sheet", "Opened Android share sheet.")
    }

    fun openSettings(key: String): ActionResult {
        val normalized = key.lowercase().trim()
        val (action, label) = when {
            normalized.contains("wifi") || normalized.contains("wi-fi") -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_WIFI to "Wi-Fi Panel"
                } else {
                    Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
                }
            }
            normalized.contains("bluetooth") || normalized == "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth"
            normalized.contains("sound") || normalized.contains("volume") -> Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            normalized.contains("display") || normalized.contains("bright") -> Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            normalized.contains("battery") -> Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Saver"
            normalized.contains("airplane") || normalized.contains("flight") -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode"
            normalized.contains("location") || normalized.contains("gps") -> Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location Settings"
            normalized.contains("notif") -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS to "DND / Alerts"
            else -> Settings.ACTION_SETTINGS to "Settings"
        }
        return startSafe(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), label, "Opened $label.")
    }

    fun searchYouTube(query: String): ActionResult {
        val clean = query.trim().ifBlank { "trending" }
        val appSearch = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", clean)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val firstTry = startSafe(appSearch, "YouTube: $clean", "Searching YouTube for $clean.")
        if (firstTry.executed) return firstTry
        val webYt = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(clean)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(webYt, "YouTube Web", "Opened YouTube search for $clean.")
    }

    fun sendWhatsApp(rawPhone: String, message: String): ActionResult {
        val digits = rawPhone.filter { it.isDigit() }
        val msg = message.trim()
        if (digits.isNotEmpty()) {
            val waUrl = "https://api.whatsapp.com/send?phone=$digits&text=${Uri.encode(msg)}"
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(waIntent, "WhatsApp Ready", "Opened WhatsApp chat for $digits.")
        }
        val shareWa = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, msg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val direct = startSafe(shareWa, "WhatsApp Message", "Opened WhatsApp with your message.")
        if (direct.executed) return direct
        val fallbackUrl = "https://api.whatsapp.com/send?text=${Uri.encode(msg)}"
        return startSafe(
            Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "WhatsApp Web",
            "Opened WhatsApp message composer."
        )
    }

    fun launchApp(appKey: String): ActionResult {
        val key = appKey.lowercase().trim()
        if (key.contains("setting")) return openSettings("main")
        if (key.contains("camera")) return openCamera()
        if (key.startsWith("youtube ") && key.removePrefix("youtube ").isNotBlank()) {
            val query = key.removePrefix("youtube ").trim()
            val ytSearch = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(ytSearch, "YouTube Search", "Opened YouTube search for $query.")
        }

        val target = when {
            key.contains("youtube") -> "com.google.android.youtube" to "https://m.youtube.com"
            key.contains("whatsapp") -> "com.whatsapp" to "https://api.whatsapp.com"
            key.contains("chrome") || key.contains("browser") -> "com.android.chrome" to "https://www.google.com"
            key.contains("map") -> "com.google.android.apps.maps" to "https://maps.google.com"
            key.contains("spotify") || key.contains("music") -> "com.spotify.music" to "https://open.spotify.com"
            key.contains("gmail") || key.contains("mail") -> "com.google.android.gm" to "https://mail.google.com"
            key.contains("clock") || key.contains("alarm") -> "com.google.android.deskclock" to null
            key.contains("calc") -> "com.google.android.calculator" to null
            key.contains("calendar") -> "com.google.android.calendar" to "https://calendar.google.com"
            key.contains("telegram") -> "org.telegram.messenger" to "https://web.telegram.org"
            key.contains("insta") -> "com.instagram.android" to "https://www.instagram.com"
            else -> return webSearch(appKey)
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(target.first)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(launchIntent, "Opened ${appKey.replaceFirstChar { it.uppercase() }}", "Launched ${appKey.replaceFirstChar { it.uppercase() }}.")
        }
        val fallbackUrl = target.second
        if (fallbackUrl != null) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(webIntent, "Opened Web App", "App not installed; opened in browser.")
        }
        return ActionResult(false, "App Not Found", "$appKey is not installed on this device.")
    }

    private fun startSafe(intent: Intent, badge: String, okDetail: String): ActionResult {
        return try {
            context.startActivity(intent)
            ActionResult(true, badge, okDetail)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No handler for intent ${intent.action}", e)
            ActionResult(false, "Not Supported", "No compatible app found for this action.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching intent ${intent.action}", e)
            ActionResult(false, "Action Failed", e.localizedMessage ?: "Unable to perform action.")
        }
    }
}
